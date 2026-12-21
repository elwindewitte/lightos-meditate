package com.thelightphone.meditate.audio

import android.os.SystemClock
import com.thelightphone.sdk.LightVibrationUsage
import com.thelightphone.sdk.LightVibrationWaveform
import com.thelightphone.sdk.LightVibrator
import com.thelightphone.sdk.VibrationAmplitude
import com.thelightphone.sdk.audio.LightAudio
import com.thelightphone.sdk.audio.LightAudioItem
import com.thelightphone.sdk.audio.LightAudioPlayback
import com.thelightphone.sdk.audio.LightAudioPlayerAvailability
import com.thelightphone.sdk.audio.LightAudioSource
import com.thelightphone.sdk.audio.LightMediaMetadata
import com.thelightphone.sdk.audio.LightPlaybackState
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
    /** How long this sound may not be cut off by a [Sound.isCue] sound. */
    val protectMs: Long,
    /** Vibration felt with the sound, lined up with its strikes. Bells only. */
    val buzz: LightVibrationWaveform? = null,
) {
    START_BELL("sounds/chime_low.wav", protectMs = 6_000L, buzz = strikes(200)),
    // Breathe with cues: the start bell with the opening breath cues mixed in, one file
    // per breath length, since the player can't layer a cue over the ringing bell. Each
    // holds every cue that starts while the bell rings; the live cues they stand in for
    // are skipped (protectMs = file length) and the next one follows the file.
    START_BELL_BREATHE_2S("sounds/chime_low_breathe_2s.wav", protectMs = 11_350L, buzz = strikes(200)),
    START_BELL_BREATHE_3S("sounds/chime_low_breathe_3s.wav", protectMs = 11_350L, buzz = strikes(200)),
    START_BELL_BREATHE_4S("sounds/chime_low_breathe_4s.wav", protectMs = 11_350L, buzz = strikes(200)),
    START_BELL_BREATHE_5S("sounds/chime_low_breathe_5s.wav", protectMs = 12_420L, buzz = strikes(200)),
    START_BELL_BREATHE_6S("sounds/chime_low_breathe_6s.wav", protectMs = 11_350L, buzz = strikes(200)),
    INTERVAL_BELL("sounds/chime_high.wav", protectMs = 4_000L, buzz = strikes(150)),
    // chime_end.wav strikes at 0s, 1s and 2s, each softer than the last.
    END_BELL("sounds/chime_end.wav", protectMs = Long.MAX_VALUE, buzz = strikes(200, 170, 145)),
    BREATH_IN("sounds/breath_in.wav", protectMs = 0L),
    BREATH_OUT("sounds/breath_out.wav", protectMs = 0L),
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
 * Why detached: LightOS freezes a tool about ten seconds after the screen goes off, and a
 * frozen tool can't ring. A detached player plays from a foreground service, which is
 * exempt, but only while it is playing. So each sound is queued ahead of a silent bed
 * that runs to the end of the session.
 *
 * The service outlives this object unless told to stop, hence [stop] in [release]. It also
 * publishes a media session, so LightOS may show [TITLE] as now playing.
 *
 * The SDK pauses the player when headphones or Bluetooth disconnect, and LightOS can pause
 * it too. That would stop the silence, so it is started again ([resumeSilence]); the sound
 * that was playing stays cut off rather than carrying on through the speaker.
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
    /** Playback was stopped from outside, i.e. with the stop button on the lock screen. */
    private val onStopped: () -> Unit,
) {

    private val player = audio.newPlayer(LightPlayerSpec(playback = LightAudioPlayback.Detached))
    private var protectedUntilMs = 0L
    // What the last play() queued, to tell it apart from the sound before it.
    private var lastId: String? = null
    private var buzzJob: Job? = null
    private var released = false
    // When the silent bed queued by the last play() should end.
    private var silenceUntilMs = 0L
    private var silenceResumed = false

    init {
        // Only LightOS, the SDK or another app turns this off mid-session; we never pause.
        scope.launch {
            player.playWhenReady.collect { wanted -> if (!wanted) resumeSilence() }
        }
        // Idle mid-session without an error is someone pressing stop; our own stop() clears
        // silenceUntilMs first.
        scope.launch {
            player.playbackState.collect { state ->
                val midSession = silenceUntilMs > SystemClock.elapsedRealtime()
                if (state == LightPlaybackState.Idle && midSession && player.error.value == null) onStopped()
            }
        }
    }

    /** Whether bells vibrate. Follows the user's LightOS haptics setting. */
    var vibrationEnabled: Boolean = true

    /**
     * Waits for the playback service, so the session clock doesn't start before its bell
     * can sound. Gives up after a moment: calls made before it connects are kept for it.
     */
    suspend fun awaitReady() {
        withTimeoutOrNull(CONNECT_MS) { player.awaitReady() }
    }

    // The player throws if used after the service refused it. A session without sound still
    // keeps time and vibrates, which beats closing the tool.
    private val usable: Boolean
        get() = !released && player.availability.value != LightAudioPlayerAvailability.Refused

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
        lastId = sound.asset
        if (usable) {
            player.setMediaQueue(listOf(sound.item()) + silence(silenceAfterMs))
            player.play()
        }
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
        if (!usable || silenceResumed || leftMs <= 0L) return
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
     * over from the sound before doesn't count.
     */
    suspend fun awaitQuiet(maxMs: Long) {
        if (!usable) return
        withTimeoutOrNull(maxMs) {
            val started = withTimeoutOrNull(START_GRACE_MS) {
                combine(player.isPlaying, player.queue) { playing, queue ->
                    playing && queue.firstOrNull()?.id == lastId
                }.first { it }
            }
            if (started != null) {
                player.playbackState.first { it == LightPlaybackState.Ended }
            }
        }
    }

    /** Ends playback and empties the queue, so LightOS stops showing it as now playing. */
    fun stop() {
        silenceUntilMs = 0L
        if (!usable) return
        player.stop()
        player.setMediaQueue(emptyList())
    }

    /** Stops all sound and frees the player. Idempotent. */
    fun release() {
        if (released) return
        stop()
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
        metadata = LightMediaMetadata(title = TITLE),
        id = asset,
    )

    private companion object {
        const val SILENCE_MS = 60_000L // length of sounds/silence.wav
        const val START_GRACE_MS = 3_000L
        const val CONNECT_MS = 3_000L
        const val TITLE = "Meditate"
        // Measured on the emulator: the player reports playing ~65-90 ms after play().
        const val AUDIO_START_LAG_MS = 90L
        val SILENCE = LightAudioItem(
            source = LightAudioSource.AssetSource("sounds/silence.wav"),
            metadata = LightMediaMetadata(title = TITLE),
        )
    }
}
