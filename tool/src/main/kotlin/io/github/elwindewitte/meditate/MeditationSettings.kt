package io.github.elwindewitte.meditate

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

enum class MeditationMode(val label: String) {
    FOCUS("Focus"),
    BREATHE("Breathe"),
}

/** The four equal phases of box breathing, in order. */
enum class BreathPhase(val label: String) {
    INHALE("In"),
    HOLD_IN("Hold"),
    EXHALE("Out"),
    HOLD_OUT("Hold"),
}

/** All user-configurable options for a session. */
data class MeditationSettings(
    val mode: MeditationMode = MeditationMode.FOCUS,
    val durationMinutes: Int = 10,
    val intervalMinutes: Int = 0, // 0 == off
    val breathSeconds: Int = 4,   // seconds per box-breathing phase
    val breathCues: Boolean = true,
) {
    companion object {
        val DURATIONS = listOf(3, 5, 10, 15, 20, 30, 45, 60)
        val INTERVALS = listOf(0, 1, 2, 5, 10)
        val BREATH_SECONDS = listOf(2, 3, 4, 5, 6)
        val MODES = MeditationMode.entries

        // Each stepper row shows only its value (no caption), so each value names what
        // it sets (e.g. "10 min session", "5 min chimes", "4 sec breaths").
        fun durationLabel(min: Int) = "$min min session"
        fun intervalLabel(min: Int) = if (min == 0) "No chimes" else "$min min chimes"
        fun breathLabel(sec: Int) = "$sec sec breaths"
        fun cuesLabel(on: Boolean) = if (on) "Cues on" else "Cues off"
    }
}

/** Move to the neighbouring option in a preset list, wrapping around. */
fun <T> List<T>.step(current: T, dir: Int): T {
    if (isEmpty()) return current
    val i = indexOf(current).coerceAtLeast(0)
    val next = ((i + dir) % size + size) % size
    return this[next]
}

internal object MeditationKeys {
    val MODE = stringPreferencesKey("mode")
    val DURATION = intPreferencesKey("duration_minutes")
    val INTERVAL = intPreferencesKey("interval_minutes")
    val BREATH_SECONDS = intPreferencesKey("breath_seconds")
    val BREATH_CUES = booleanPreferencesKey("breath_cues")
}

suspend fun DataStore<Preferences>.loadSettings(): MeditationSettings {
    val prefs = data.first()
    val default = MeditationSettings()
    val mode = prefs[MeditationKeys.MODE]
        ?.let { name -> runCatching { MeditationMode.valueOf(name) }.getOrNull() }
        ?: default.mode
    return MeditationSettings(
        mode = mode,
        durationMinutes = prefs[MeditationKeys.DURATION] ?: default.durationMinutes,
        intervalMinutes = prefs[MeditationKeys.INTERVAL] ?: default.intervalMinutes,
        breathSeconds = prefs[MeditationKeys.BREATH_SECONDS] ?: default.breathSeconds,
        breathCues = prefs[MeditationKeys.BREATH_CUES] ?: default.breathCues,
    )
}

suspend fun DataStore<Preferences>.saveSettings(settings: MeditationSettings) {
    edit { prefs ->
        prefs[MeditationKeys.MODE] = settings.mode.name
        prefs[MeditationKeys.DURATION] = settings.durationMinutes
        prefs[MeditationKeys.INTERVAL] = settings.intervalMinutes
        prefs[MeditationKeys.BREATH_SECONDS] = settings.breathSeconds
        prefs[MeditationKeys.BREATH_CUES] = settings.breathCues
    }
}
