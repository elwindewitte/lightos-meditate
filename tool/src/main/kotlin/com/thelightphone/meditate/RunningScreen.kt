package com.thelightphone.meditate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import com.thelightphone.meditate.ui.RunningContent
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.audio.DefaultLightAudio
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens

/**
 * An active session, then its completion page. Popped (returning to config) when the
 * user taps STOP or closes the completion page, presses the hardware back button, or
 * leaves the tool (or the screen sleeps) after the session has finished. Popping
 * destroys the ViewModel, which releases audio.
 */
class RunningScreen(
    sealedActivity: SealedLightActivity,
    private val settings: MeditationSettings,
) : LightScreen<Unit, RunningViewModel>(sealedActivity) {

    private val audio = DefaultLightAudio(sealedActivity)
    private val vibrator = sealedActivity.vibrator

    override val viewModelClass: Class<RunningViewModel>
        get() = RunningViewModel::class.java

    override fun createViewModel(): RunningViewModel = RunningViewModel(settings, audio, vibrator)

    // Once a finished session has been left, coming back starts at the setup screen.
    // The pop waits for the end bell to ring out, since popping releases the player.
    // (A session still running when the tool is left keeps going.)
    override fun onAppPause() {
        super.onAppPause()
        if (viewModel.ui.value.finished) viewModel.leaveWhenQuiet { goBack() }
    }

    // Back before the end bell has rung out: stay on the completion page.
    override fun willShow() {
        super.willShow()
        viewModel.cancelLeave()
    }

    @Composable
    override fun Content() {
        val ui by viewModel.ui.collectAsState()
        val keepScreenOn by viewModel.keepScreenOn.collectAsState()
        val themeColors by LightThemeController.colors.collectAsState()

        LightTheme(colors = themeColors) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background)
                    .then(if (keepScreenOn) Modifier.keepScreenOn() else Modifier),
            ) {
                RunningContent(ui = ui, onStop = { goBack() })
            }
        }
    }
}
