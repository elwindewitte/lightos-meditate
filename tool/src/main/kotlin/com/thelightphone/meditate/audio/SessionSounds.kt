package com.thelightphone.meditate.audio

import android.os.SystemClock
import com.thelightphone.sdk.LightVibrationUsage
import com.thelightphone.sdk.LightVibrationWaveform
import com.thelightphone.sdk.LightVibrator
import com.thelightphone.sdk.VibrationAmplitude
import com.thelightphone.sdk.audio.LightAudio
import com.thelightphone.sdk.audio.LightAudioItem
import com.thelightphone.sdk.audio.LightAudioSource
import com.thelightphone.sdk.audio.LightMediaMetadata
import com.thelightphone.sdk.audio.LightPlayerSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/** Every sound the tool makes, bundled under `assets/sounds/`. */
enum class Sound(
    val asset: String,
    val title: String,
    /** How long this sound may not be cut off by a [Sound.isCue] sound. */
    val protectMs: Long,
    /** Vibration felt with the sound, lined up with its strikes. Bells only. */
    val buzz: LightVibrationWaveform? = null,
) {
    START_BELL("sounds/chime_low.wav", "Start", protectMs = 6_000L, buzz = strikes(200)),
    // Breathe with cues: the start bell with the opening breath cues mixed in, one file
    // per breath length, since the player can't layer a cue over the ringing bell. Each
    // holds every cue that starts while the bell rings; the live cues they stand in for
    // are skipped (protectMs = file length) and the next one follows the file.
    START_BELL_BREATHE_2S("sounds/chime_low_breathe_2s.wav", "Start", protectMs = 11_350L, buzz = strikes(200)),
    START_BELL_BREATHE_3S("sounds/chime_low_breathe_3s.wav", "Start", protectMs = 11_350L, buzz = strikes(200)),
    START_BELL_BREATHE_4S("sounds/chime_low_breathe_4s.wav", "Start", protectMs = 11_350L, buzz = strikes(200)),
    START_BELL_BREATHE_5S("sounds/chime_low_breathe_5s.wav", "Start", protectMs = 12_420L, buzz = strikes(200)),
    START_BELL_BREATHE_6S("sounds/chime_low_breathe_6s.wav", "Start", protectMs = 11_350L, buzz = strikes(200)),
    INTERVAL_BELL("sounds/chime_high.wav", "Interval", protectMs = 4_000L, buzz = strikes(150)),
    // chime_end.wav strikes at 0s, 1s and 2s, each softer than the last.
    END_BELL("sounds/chime_end.wav", "End", protectMs = Long.MAX_VALUE, buzz = strikes(200, 170, 145)),
    BREATH_IN("sounds/breath_in.wav", "In", protectMs = 0L),
    BREATH_OUT("sounds/breath_out.wav", "Out", protectMs = 0L),
    ;

    val isCue: Boolean get() = this == BREATH_IN || this == BREATH_OUT

    companion object {
        /** The start bell, with the opening breath cues mixed in when there are cues. */
        fun startBell(breathSeconds: Int?): Sound = when (breathSeconds) {
            2 -> START_BELL_BREATHE_2S
            3 -> START_BELL_BREATHE_3S
            4 -> START_BELL_BREATHE_4S
            5 -> START_BELL_BREATHE_5S
            6 -> START_BELL_BREATHE_6S
            else -> START_BELL
        }
    }
}

/** One [STRIKE_BUZZ_MS] pulse per strike, a second apart, at the given strengths. */
private fun strikes(vararg amplitudes: Int): LightVibrationWaveform {
    val durations = amplitudes.indices.flatMap { i ->
        if (i == amplitudes.lastIndex) listOf(STRIKE_BUZZ_MS) else listOf(STRIKE_BUZZ_MS, 1_000L - STRIKE_BUZZ_MS)
    }.map { it.milliseconds }
    val levels = amplitudes.indices.flatMap { i ->
        if (i == amplitudes.lastIndex) listOf(amplitudes[i]) else listOf(amplitudes[i], 0)
    }.map(::VibrationAmplitude)
    return LightVibrationWaveform(durations, levels)
}

private const val STRIKE_BUZZ_MS = 250L

/**
 * Plays a session's bells and breath cues through one SDK [LightAudio] player.
 *
 * Why one player: every SDK player takes audio focus, so a second player would pause
 * the first rather than mix with it. Instead sounds never need to overlap: Focus mode
 * only rings bells (a minute or more apart) and Breathe mode only has the start bell
 * before its cues. A cue arriving while a bell is still in its [Sound.protectMs]
 * window is skipped, so a bell is never chopped off mid-ring.
 *
 * Why the silence: each sound is queued ahead of a silent bed that runs to the end of
 * the session. Keeping the audio pipeline busy is what keeps the phone awake enough
 * to ring the next bell on time once the screen sleeps.
 *
 * The SDK pauses the player when headphones or Bluetooth disconnect. That would stop
 * the silence too, so it is started again ([resumeSilence]); the sound that was
 * playing stays cut off rather than carrying on through the speaker.
 *
 * Bells also vibrate ([Sound.buzz]) as alarm vibrations, so they're felt with the
 * screen off too. Turn that off with [vibrationEnabled].
 *
 * All calls must come from the main thread (the player is bound to it).
 */
class SessionSounds(
    audio: LightAudio,
    private val vibrator: LightVibrator,
    private val scope: CoroutineScope,
) {

    private val player = audio.newPlayer(LightPlayerSpec())
    private var protectedUntilMs = 0L
    // What the last play() queued, to tell it apart from the sound before it.
    private var lastTitle: String? = null
    private var lastQueueSize = 0
    private var buzzJob: Job? = null
    private var released = false
    // When the silent bed queued by the last play() should end.
    private var silenceUntilMs = 0L
    private var silenceResumed = false

    init {
        // Only the SDK or another app turns this off mid-session; we never pause.
        scope.launch {
            player.playWhenReady.collect { wanted -> if (!wanted) resumeSilence() }
        }
    }

    /** Whether bells vibrate. Follows the user's LightOS haptics setting. */
    var vibrationEnabled: Boolean = true

    /**
     * Plays [sound], followed by silence covering [silenceAfterMs]. Returns false if
     * it was skipped to protect a ringing bell.
     */
    fun play(sound: Sound, silenceAfterMs: Long = 0L): Boolean {
        if (released) return false
        val now = SystemClock.elapsedRealtime()
        if (sound.isCue && now < protectedUntilMs) return false
        protectedUntilMs = if (sound.protectMs == Long.MAX_VALUE) Long.MAX_VALUE else now + sound.protectMs

        silenceUntilMs = now + silenceAfterMs
        silenceResumed = false
        val queue = listOf(sound.item()) + silence(silenceAfterMs)
        lastTitle = sound.title
        lastQueueSize = queue.size
        player.setMediaQueue(queue)
        player.play()
        if (vibrationEnabled) sound.buzz?.let(::buzz)
        return true
    }

    /**
     * Restarts the silent bed after something paused the player, so the next bell is
     * still on time with the screen off. At most once per sound: the pause may also mean
     * another app started playing, and taking audio focus back from it every time would
     * make that app unusable until the session ends.
     */
    private fun resumeSilence() {
        val leftMs = silenceUntilMs - SystemClock.elapsedRealtime()
        if (released || silenceResumed || leftMs <= 0L) return
        silenceResumed = true
        protectedUntilMs = 0L // no bell is ringing any more
        player.setMediaQueue(silence(leftMs))
        player.play()
    }

    /** Enough silent items to cover [ms]. */
    private fun silence(ms: Long): List<LightAudioItem> =
        List(((ms + SILENCE_MS - 1) / SILENCE_MS).toInt().coerceAtLeast(0)) { SILENCE }

    /**
     * Suspends until the sound that is playing now has played to its end — or, if it
     * never starts (e.g. audio focus was refused), until a short grace period passes.
     *
     * "Started" means the player holds this queue and is playing, so a "playing" left
     * over from the sound before doesn't count. "Not playing" alone isn't the end: the
     * player also stops briefly while it loads a new sound. So the end is "not playing,
     * with the position at the end of a known length".
     */
    suspend fun awaitQuiet(maxMs: Long) {
        if (released) return
        withTimeoutOrNull(maxMs) {
            val started = withTimeoutOrNull(START_GRACE_MS) {
                combine(player.isPlaying, player.queue) { playing, queue ->
                    playing && queue.size == lastQueueSize && queue.firstOrNull()?.metadata?.title == lastTitle
                }.first { it }
            }
            if (started != null) {
                combine(player.isPlaying, player.positionMs, player.durationMs) { playing, position, duration ->
                    !playing && duration > 0L && position >= duration - END_SLACK_MS
                }.first { it }
            }
        }
    }

    /** Stops all sound and frees the player. Idempotent. */
    fun release() {
        if (released) return
        released = true
        buzzJob?.cancel()
        vibrator.cancel()
        player.release()
    }

    // The player takes a moment to start sounding; buzz when the strike is heard.
    private fun buzz(waveform: LightVibrationWaveform) {
        buzzJob?.cancel()
        buzzJob = scope.launch {
            delay(AUDIO_START_LAG_MS)
            vibrator.vibrate(waveform, LightVibrationUsage.Alarm)
        }
    }

    private fun Sound.item() = LightAudioItem(
        source = LightAudioSource.AssetSource(asset),
        metadata = LightMediaMetadata(title = title),
    )

    private companion object {
        const val SILENCE_MS = 60_000L // length of sounds/silence.wav
        const val START_GRACE_MS = 3_000L
        // How near its end a stopped sound counts as finished.
        const val END_SLACK_MS = 500L
        // Measured on the emulator: the player reports playing ~65-90 ms after play().
        const val AUDIO_START_LAG_MS = 90L
        val SILENCE = LightAudioItem(
            source = LightAudioSource.AssetSource("sounds/silence.wav"),
            metadata = LightMediaMetadata(title = "Silence"),
        )
    }
}
