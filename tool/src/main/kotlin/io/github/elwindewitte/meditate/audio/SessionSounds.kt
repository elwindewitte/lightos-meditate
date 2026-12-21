package io.github.elwindewitte.meditate.audio

import com.thelightphone.sdk.LightVibrationUsage
import com.thelightphone.sdk.LightVibrationWaveform
import com.thelightphone.sdk.LightVibrator
import com.thelightphone.sdk.VibrationAmplitude
import com.thelightphone.sdk.audio.LightAudio
import com.thelightphone.sdk.audio.LightAudioItem
import com.thelightphone.sdk.audio.LightAudioPlayback
import com.thelightphone.sdk.audio.LightAudioPlayer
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
 * That session also puts playback buttons on the lock screen, and the meditation follows
 * them: [onPaused], [onResumed] and [onStopped]. A pause doesn't say where it came from. The
 * SDK pauses when headphones or Bluetooth disconnect or another app starts playing, and
 * those pause the meditation too. Being refused the sound in the first place is not a pause:
 * the session runs on without it, still vibrating, and each bell tries again.
 *
 * The SDK allows one detached player at a time and doesn't clear a screen away when Android
 * destroys its activity, so a session can outlive its screen. See [endLeftover].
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
    /** Time into the session, standing still while it's paused. */
    private val elapsedMs: () -> Long,
    private val onPaused: () -> Unit,
    private val onResumed: () -> Unit,
    /** The stop button on the lock screen was pressed. */
    private val onStopped: () -> Unit,
) {

    private val player: LightAudioPlayer

    private var protectedUntilMs = 0L
    // What the last play() queued, to tell it apart from the sound before it.
    private var lastId: String? = null
    private var buzzJob: Job? = null
    private var released = false
    // When the silent bed queued by the last play() should end, or null outside a session
    // (before the start bell, and from the end bell on).
    private var silenceUntilMs: Long? = null
    // When the player last started, on the session's clock. The player says it's playing before
    // the phone has agreed, so stopping again at once means the sound was refused, not paused.
    private var askedAtMs = 0L

    init {
        endLeftover()
        player = audio.newPlayer(LightPlayerSpec(playback = LightAudioPlayback.Detached))
        current = this
        scope.launch {
            player.playWhenReady.collect { wanted ->
                if (silenceUntilMs == null) return@collect
                if (wanted) {
                    onResumed()
                    askedAtMs = elapsedMs()
                } else if (elapsedMs() - askedAtMs > REFUSED_WITHIN_MS) {
                    onPaused()
                }
            }
        }
        scope.launch {
            player.playbackState.collect { state ->
                val until = silenceUntilMs ?: return@collect
                when (state) {
                    // Without an error, this is someone pressing stop.
                    LightPlaybackState.Idle -> if (player.error.value == null) onStopped()
                    // The bed ran out early: someone skipped ahead. Lay it again.
                    LightPlaybackState.Ended -> player.setMediaQueue(silence(until - elapsedMs()))
                    else -> Unit
                }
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
     * Plays [sound], followed by silence covering [silenceAfterMs], the rest of the session. Returns false if
     * it was skipped to protect a ringing bell.
     */
    fun play(sound: Sound, silenceAfterMs: Long = 0L): Boolean {
        if (released) return false
        val now = elapsedMs()
        if (sound.isCue && now < protectedUntilMs) return false
        protectedUntilMs = if (sound.protectMs == Long.MAX_VALUE) Long.MAX_VALUE else now + sound.protectMs

        silenceUntilMs = if (silenceAfterMs > 0L) now + silenceAfterMs else null
        lastId = sound.asset
        if (usable) {
            player.setMediaQueue(listOf(sound.item()) + silence(silenceAfterMs))
            player.play()
        }
        if (vibrationEnabled) sound.buzz?.let(::buzz)
        return true
    }

    /** Pauses the session, as the lock screen's button does. Does nothing outside one. */
    fun pause() {
        if (silenceUntilMs == null) return
        // Not left to the player: if it was refused it isn't playing, and wouldn't report a pause.
        onPaused()
        if (usable) player.pause()
    }

    /** Carries on after a pause, from the point in the sound where it stopped. */
    fun resume() {
        if (silenceUntilMs == null) return
        onResumed()
        if (usable) player.play()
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
                player.playbackState.first { it == LightPlaybackState.Ended || it == LightPlaybackState.Idle }
            }
        }
    }

    /** Ends playback and empties the queue, so LightOS stops showing it as now playing. */
    fun stop() {
        silenceUntilMs = null
        if (!usable) return
        player.stop()
        player.setMediaQueue(emptyList())
    }

    /** Stops all sound and frees the player. Idempotent. */
    fun release() {
        if (released) return
        stop()
        released = true
        if (current === this) current = null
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

    companion object {
        private var current: SessionSounds? = null

        /**
         * Ends a session whose screen is gone. Android can destroy the activity while the
         * playback service keeps the session going; nothing on screen can control it then,
         * and it holds the only detached player.
         */
        fun endLeftover() {
            val leftover = current ?: return
            leftover.onStopped() // pops its screen, which normally releases it
            leftover.release()
        }

        private const val SILENCE_MS = 60_000L // length of sounds/silence.wav
        private const val START_GRACE_MS = 3_000L
        private const val REFUSED_WITHIN_MS = 500L
        private const val CONNECT_MS = 3_000L
        private const val TITLE = "Meditate"
        // Measured on the emulator: the player reports playing ~65-90 ms after play().
        private const val AUDIO_START_LAG_MS = 90L
        private val SILENCE = LightAudioItem(
            source = LightAudioSource.AssetSource("sounds/silence.wav"),
            metadata = LightMediaMetadata(title = TITLE),
        )
    }
}
