package com.thelightphone.meditate

import androidx.lifecycle.viewModelScope
import com.thelightphone.meditate.audio.ToneEngine
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SimpleLightScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext

/** Snapshot of an in-progress session for the running UI. */
data class RunningUi(
    val settings: MeditationSettings,
    val remainingSeconds: Int,
    val breathPhase: BreathPhase?, // null in Focus mode
    val finished: Boolean = false,
)

/**
 * Runs a single session: the master clock, interval chimes, box-breathing phases and
 * breath cues, all driven off wall-clock time. Owns the [ToneEngine] and releases it in
 * [onCleared] (which the SDK calls when this screen is popped).
 */
class RunningViewModel(
    private val settings: MeditationSettings,
) : LightViewModel<Unit>() {

    private val toneEngine = ToneEngine()
    private var sessionJob: Job? = null

    private val _ui = MutableStateFlow(
        RunningUi(
            settings = settings,
            remainingSeconds = settings.durationMinutes * 60,
            breathPhase = if (settings.mode == MeditationMode.BREATHE) BreathPhase.INHALE else null,
        ),
    )
    val ui: StateFlow<RunningUi> = _ui.asStateFlow()

    // Flips to true when the screen should pop back to config (session finished or paused).
    private val _exit = MutableStateFlow(false)
    val exit: StateFlow<Boolean> = _exit.asStateFlow()

    override fun onScreenShow(screen: SimpleLightScreen<Unit>) {
        super.onScreenShow(screen)
        if (sessionJob == null) {
            sessionJob = viewModelScope.launch(Dispatchers.Default) { runSession() }
        }
    }

    override fun onAppPause() {
        super.onAppPause()
        // Screen sleeping backgrounds the tool; end the session cleanly (stop audio) and
        // return to config on resume rather than desync the clock.
        sessionJob?.cancel()
        toneEngine.release()
        _exit.value = true
    }

    override fun onCleared() {
        super.onCleared()
        sessionJob?.cancel()
        toneEngine.release()
    }

    private suspend fun runSession() {
        val totalMs = settings.durationMinutes * 60_000L
        val intervalMs = settings.intervalMinutes * 60_000L
        val phaseMs = settings.breathSeconds * 1000L
        val cycleMs = phaseMs * 4
        val breathe = settings.mode == MeditationMode.BREATHE
        val startAt = System.currentTimeMillis()

        var lastIntervalIndex = 0L
        // Seed to INHALE so the opening bell — not a duplicate cue — marks the first inhale.
        var lastPhase: BreathPhase? = if (breathe) BreathPhase.INHALE else null

        toneEngine.playChime() // gentle bell to begin

        while (coroutineContext.isActive) {
            val elapsed = System.currentTimeMillis() - startAt
            if (elapsed >= totalMs) break

            val remaining = ((totalMs - elapsed + 999L) / 1000L).toInt() // ceil to whole seconds

            if (intervalMs > 0L) {
                val index = elapsed / intervalMs
                if (index > lastIntervalIndex) {
                    lastIntervalIndex = index
                    toneEngine.playChime()
                }
            }

            var phase: BreathPhase? = null
            if (breathe) {
                phase = BreathPhase.entries[((elapsed % cycleMs) / phaseMs).toInt()]
                if (phase != lastPhase) {
                    if (settings.breathCues) {
                        when (phase) {
                            BreathPhase.INHALE -> toneEngine.playInhaleCue()
                            BreathPhase.EXHALE -> toneEngine.playExhaleCue()
                            else -> Unit
                        }
                    }
                    lastPhase = phase
                }
            }

            _ui.value = RunningUi(settings, remaining, phase)
            delay(TICK_MS)
        }

        toneEngine.playChime() // closing bell
        _ui.value = RunningUi(
            settings = settings,
            remainingSeconds = 0,
            breathPhase = if (breathe) BreathPhase.HOLD_OUT else null,
            finished = true,
        )
        delay(FINISHED_LINGER_MS)
        _exit.value = true
    }

    companion object {
        private const val TICK_MS = 100L
        private const val FINISHED_LINGER_MS = 4_000L
    }
}
