package io.github.elwindewitte.meditate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import io.github.elwindewitte.meditate.ui.RunningContent
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.audio.DefaultLightAudio
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens

/**
 * An active session, then its completion page. Popped (returning to config) when the
 * user taps STOP (here or on the lock screen) or closes the completion page, presses the
 * hardware back button, or leaves the tool (or the screen sleeps) after the session has
 * finished. Popping destroys the ViewModel, which releases audio.
 */
class RunningScreen(
    sealedActivity: SealedLightActivity,
    private val settings: MeditationSettings,
) : LightScreen<Unit, RunningViewModel>(sealedActivity) {

    private val audio = DefaultLightAudio(sealedActivity)
    private val vibrator = sealedActivity.vibrator

    override val viewModelClass: Class<RunningViewModel>
        get() = RunningViewModel::class.java

    override fun createViewModel(): RunningViewModel =
        RunningViewModel(settings, audio, vibrator, onStopped = { goBack() })

    // Once a finished session has been left, coming back starts at the setup screen.
    // A session still running when the tool is left keeps going, and is popped once it
    // finishes. The pop waits for the end bell to ring out, since popping releases the
    // player.
    override fun onAppPause() {
        super.onAppPause()
        viewModel.leaveWhenFinished { goBack() }
    }

    // Back before the session has finished and rung out: stay.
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
                    .then(if (keepScreenOn && !ui.paused) Modifier.keepScreenOn() else Modifier),
            ) {
                RunningContent(
                    ui = ui,
                    onPause = viewModel::pause,
                    onResume = viewModel::resume,
                    onStop = { goBack() },
                )
            }
        }
    }
}
