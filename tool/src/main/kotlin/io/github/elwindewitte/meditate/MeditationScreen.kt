package io.github.elwindewitte.meditate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import io.github.elwindewitte.meditate.audio.SessionSounds
import io.github.elwindewitte.meditate.ui.ConfigContent
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens

/** Initial screen: pick settings, then navigate to a [RunningScreen] session. */
@InitialScreen
class MeditationScreen(sealedActivity: SealedLightActivity) :
    LightScreen<Unit, ConfigViewModel>(sealedActivity) {

    // The tool was opened afresh. A session from an earlier activity may still be playing.
    init {
        SessionSounds.endLeftover()
    }

    override val viewModelClass: Class<ConfigViewModel>
        get() = ConfigViewModel::class.java

    override fun createViewModel(): ConfigViewModel =
        ConfigViewModel(lightContext.dataStore)

    @Composable
    override fun Content() {
        val settings by viewModel.settings.collectAsState()
        val themeColors by LightThemeController.colors.collectAsState()

        LightTheme(colors = themeColors) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                ConfigContent(
                    settings = settings,
                    onChangeMode = viewModel::changeMode,
                    onChangeDuration = viewModel::changeDuration,
                    onChangeInterval = viewModel::changeInterval,
                    onChangeBreathSeconds = viewModel::changeBreathSeconds,
                    onToggleBreathCues = viewModel::toggleBreathCues,
                    onStart = start@{
                        if (!viewModel.loaded.value) return@start
                        val session = viewModel.current
                        navigateTo({ activity -> RunningScreen(activity, session) })
                    },
                )
            }
        }
    }
}
