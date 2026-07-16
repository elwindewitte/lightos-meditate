package com.thelightphone.meditate

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SimpleLightScreen
import kotlinx.coroutines.Dispatchers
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

    override fun onScreenShow(screen: SimpleLightScreen<Unit>) {
        super.onScreenShow(screen)
        viewModelScope.launch(Dispatchers.IO) {
            _settings.value = dataStore.loadSettings()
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

    private fun apply(new: MeditationSettings) {
        _settings.value = new
        viewModelScope.launch(Dispatchers.IO) { dataStore.saveSettings(new) }
    }
}
