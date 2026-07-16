package com.thelightphone.meditate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.thelightphone.meditate.ui.RunningContent
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens

/**
 * An active session. Popped (returning to config) when the user taps STOP, presses the
 * hardware back button, or the session finishes. Popping destroys the ViewModel, which
 * releases audio.
 */
class RunningScreen(
    sealedActivity: SealedLightActivity,
    private val settings: MeditationSettings,
) : LightScreen<Unit, RunningViewModel>(sealedActivity) {

    override val viewModelClass: Class<RunningViewModel>
        get() = RunningViewModel::class.java

    override fun createViewModel(): RunningViewModel = RunningViewModel(settings)

    @Composable
    override fun Content() {
        val ui by viewModel.ui.collectAsState()
        val exit by viewModel.exit.collectAsState()
        val themeColors by LightThemeController.colors.collectAsState()

        // The VM asks to leave when the session finishes or the app is paused.
        LaunchedEffect(exit) {
            if (exit) goBack()
        }

        LightTheme(colors = themeColors) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                RunningContent(ui = ui, onStop = { goBack() })
            }
        }
    }
}
