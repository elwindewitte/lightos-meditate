package io.github.elwindewitte.meditate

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

    // Whether the saved settings have loaded. Until then taps and START are ignored, so a
    // tap can't save the defaults over the saved settings or start a default session.
    // The load takes a few milliseconds.
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    // Load once: this view model lives as long as the setup screen, and every change
    // after that is already in _settings.
    init {
        viewModelScope.launch {
            _settings.value = dataStore.loadSettings()
            _loaded.value = true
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
        if (!_loaded.value) return
        _settings.value = new
        viewModelScope.launch { dataStore.saveSettings(new) }
    }
}
