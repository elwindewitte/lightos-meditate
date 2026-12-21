package io.github.elwindewitte.meditate

import android.os.SystemClock
import androidx.lifecycle.viewModelScope
import io.github.elwindewitte.meditate.audio.SessionSounds
import io.github.elwindewitte.meditate.audio.Sound
import com.thelightphone.sdk.LightVibrator
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.audio.LightAudio
import com.thelightphone.sdk.refreshHapticsEnabled
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.coroutineContext

/** Snapshot of an in-progress session for the running UI. */
data class RunningUi(
    val settings: MeditationSettings,
    val remainingSeconds: Int,
    val breathPhase: BreathPhase?, // null in Focus mode
    val finished: Boolean = false,
    val paused: Boolean = false,
    /** How long the breathing ring has to finish this phase: all of it, or what was left at a pause. */
    val phaseLeftMs: Long = 0L,
)

/**
 * Runs a single session: the master clock, bells, box-breathing phases and breath
 * cues, all driven off a [SessionClock]. Owns the [SessionSounds] and releases it in
 * [onCleared] (which the SDK calls when this screen is popped).
 *
 * The session runs on the main thread because the audio player is bound to it; the
 * loop only does a little arithmetic every [TICK_MS].
 */
class RunningViewModel(
    private val settings: MeditationSettings,
    audio: LightAudio,
    vibrator: LightVibrator,
    /** Ends the session: the user pressed stop on the lock screen. */
    onStopped: () -> Unit,
) : LightViewModel<Unit>() {

    private val clock = SessionClock(SystemClock::elapsedRealtime)
    private val paused = MutableStateFlow(false)
    private val sounds = SessionSounds(
        audio = audio,
        vibrator = vibrator,
        scope = viewModelScope,
        elapsedMs = clock::elapsedMs,
        onPaused = {
            clock.pause()
            paused.value = true
        },
        onResumed = {
            clock.resume()
            paused.value = false
        },
        onStopped = onStopped,
    )
    private var sessionJob: Job? = null

    private val _ui = MutableStateFlow(
        RunningUi(
            settings = settings,
            remainingSeconds = settings.durationMinutes * 60,
            breathPhase = if (settings.mode == MeditationMode.BREATHE) BreathPhase.INHALE else null,
            phaseLeftMs = settings.breathSeconds * 1000L,
        ),
    )
    val ui: StateFlow<RunningUi> = _ui.asStateFlow()

    // Keeps the screen awake from the start bell until the end bell has rung out.
    private val _keepScreenOn = MutableStateFlow(true)
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    override fun onScreenShow(screen: SimpleLightScreen<Unit>) {
        super.onScreenShow(screen)
        if (sessionJob == null) {
            sessionJob = viewModelScope.launch { runSession() }
        }
    }

    fun pause() = sounds.pause()

    /** Carries on with a paused session. */
    fun resume() = sounds.resume()

    // No onAppPause override: when the screen sleeps the session keeps running, and
    // the playback service behind SessionSounds keeps the tool from being frozen.

    private var leaveJob: Job? = null

    /**
     * Calls [leave] once the session has finished and its end bell has rung out (at once
     * if both have happened), so leaving never cuts the bell off, and a session that ends
     * while the tool is in the background is gone when the user comes back.
     * [cancelLeave] undoes it.
     */
    fun leaveWhenFinished(leave: () -> Unit) {
        leaveJob?.cancel()
        leaveJob = viewModelScope.launch {
            ui.first { it.finished }
            keepScreenOn.first { !it }
            leave()
        }
    }

    fun cancelLeave() {
        leaveJob?.cancel()
        leaveJob = null
    }

    override fun onCleared() {
        super.onCleared()
        sessionJob?.cancel()
        sounds.release()
    }

    private suspend fun runSession() {
        val totalMs = settings.durationMinutes * 60_000L
        val breathe = settings.mode == MeditationMode.BREATHE
        // Interval bells are a Focus setting; Breathe hides the row, so ignore what's saved.
        val intervalMs = if (breathe) 0L else settings.intervalMinutes * 60_000L
        val phaseMs = settings.breathSeconds * 1000L
        val cycleMs = phaseMs * 4

        // Bell vibrations follow the user's LightOS haptics setting. Wait briefly for
        // it before the start bell; if LightOS doesn't answer in time, vibrate.
        sounds.vibrationEnabled = withTimeoutOrNull(HAPTICS_LOOKUP_MS) { refreshHapticsEnabled() } ?: true
        sounds.awaitReady()
        clock.resume()

        var lastIntervalIndex = 0L
        // Seed to INHALE: the first inhale's cue is part of the start bell.
        var lastPhase: BreathPhase? = if (breathe) BreathPhase.INHALE else null
        var phaseLeftMs = phaseMs

        val cues = breathe && settings.breathCues
        sounds.play(Sound.startBell(if (cues) settings.breathSeconds else null), silenceAfterMs = totalMs)

        while (coroutineContext.isActive) {
            val elapsed = clock.elapsedMs()
            if (elapsed >= totalMs) break

            if (paused.value) {
                if (breathe) phaseLeftMs = phaseMs - elapsed % phaseMs
                _ui.value = _ui.value.copy(paused = true, phaseLeftMs = phaseLeftMs)
                paused.first { !it }
                continue
            }

            val remainingMs = totalMs - elapsed
            val remaining = ((remainingMs + 999L) / 1000L).toInt() // ceil to whole seconds

            if (intervalMs > 0L) {
                val index = elapsed / intervalMs
                if (index > lastIntervalIndex) {
                    lastIntervalIndex = index
                    sounds.play(Sound.INTERVAL_BELL, silenceAfterMs = remainingMs)
                }
            }

            var phase: BreathPhase? = null
            if (breathe) {
                phase = BreathPhase.entries[((elapsed % cycleMs) / phaseMs).toInt()]
                if (phase != lastPhase) {
                    if (settings.breathCues) {
                        when (phase) {
                            BreathPhase.INHALE -> sounds.play(Sound.BREATH_IN, silenceAfterMs = remainingMs)
                            BreathPhase.EXHALE -> sounds.play(Sound.BREATH_OUT, silenceAfterMs = remainingMs)
                            else -> Unit
                        }
                    }
                    lastPhase = phase
                    phaseLeftMs = phaseMs
                }
            }

            _ui.value = RunningUi(settings, remaining, phase, phaseLeftMs = phaseLeftMs)
            delay(TICK_MS)
        }

        sounds.play(Sound.END_BELL)
        _ui.value = RunningUi(
            settings = settings,
            remainingSeconds = 0,
            breathPhase = if (breathe) BreathPhase.HOLD_OUT else null,
            finished = true,
        )
        // The completion page stays until it's closed or the tool is left; after the
        // end bell, let the screen sleep as usual.
        sounds.awaitQuiet(maxMs = END_BELL_MAX_MS)
        sounds.stop()
        _keepScreenOn.value = false
    }

    companion object {
        private const val TICK_MS = 100L
        private const val HAPTICS_LOOKUP_MS = 500L
        private const val END_BELL_MAX_MS = 18_000L // chime_end.wav is ~13.4s
    }
}
