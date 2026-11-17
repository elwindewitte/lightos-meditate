package com.thelightphone.meditate

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.LightViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Owns the editable settings on the config screen and persists them to DataStore. */
class ConfigViewModel(
    private val dataStore: DataStore<Preferences>,
) : LightViewModel<Unit>() {

    private val _settings = MutableStateFlow(MeditationSettings())
    val settings: StateFlow<MeditationSettings> = _settings.asStateFlow()

    /** The latest settings — used when starting a session. */
    val current: MeditationSettings get() = _settings.value

    // Whether the user has changed a setting since this view model was made.
    private var edited = false

    // Load once: this view model lives as long as the setup screen, and every change
    // after that is already in _settings. A load that finishes after the user's first
    // tap is dropped rather than undoing the tap.
    init {
        viewModelScope.launch {
            val saved = dataStore.loadSettings()
            if (!edited) _settings.value = saved
        }
    }

    fun changeMode(dir: Int) = apply(
        current.copy(mode = MeditationSettings.MODES.step(current.mode, dir)),
    )

    fun changeDuration(dir: Int) = apply(
        current.copy(durationMinutes = MeditationSettings.DURATIONS.step(current.durationMinutes, dir)),
    )

    fun changeInterval(dir: Int) = apply(
        current.copy(intervalMinutes = MeditationSettings.INTERVALS.step(current.intervalMinutes, dir)),
    )

    fun changeBreathSeconds(dir: Int) = apply(
        current.copy(breathSeconds = MeditationSettings.BREATH_SECONDS.step(current.breathSeconds, dir)),
    )

    @Suppress("UNUSED_PARAMETER")
    fun toggleBreathCues(dir: Int) = apply(
        current.copy(breathCues = !current.breathCues),
    )

    // Saved on the main thread so the saves reach DataStore in tap order (DataStore does
    // its own file work off the main thread).
    private fun apply(new: MeditationSettings) {
        edited = true
        _settings.value = new
        viewModelScope.launch { dataStore.saveSettings(new) }
    }
}
