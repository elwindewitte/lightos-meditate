package com.thelightphone.meditate.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.thelightphone.meditate.MeditationMode
import com.thelightphone.meditate.RunningUi
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightFullscreenModal
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp

@Composable
fun RunningContent(
    ui: RunningUi,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
) {
    if (ui.finished) {
        LightFullscreenModal(message = completionMessage(ui), onClose = onStop)
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LightTopBar(
            center = LightTopBarCenter.Text(if (ui.paused) "Paused" else ui.settings.mode.label),
            modifier = Modifier.padding(bottom = 0.5f.gridUnitsAsDp()),
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (ui.settings.mode == MeditationMode.BREATHE && ui.breathPhase != null) {
                BreathingRing(
                    phase = ui.breathPhase,
                    phaseLeftMs = ui.phaseLeftMs,
                    paused = ui.paused,
                    timeText = formatTime(ui.remainingSeconds),
                )
            } else {
                FocusRing(
                    remainingSeconds = ui.remainingSeconds,
                    totalSeconds = ui.settings.durationMinutes * 60,
                    intervalMinutes = ui.settings.intervalMinutes,
                )
            }
        }

        LightBottomBar(
            items = listOf(
                LightBarButton.Text(text = "STOP", onClick = onStop),
                if (ui.paused) {
                    LightBarButton.Text(text = "RESUME", onClick = onResume)
                } else {
                    LightBarButton.Text(text = "PAUSE", onClick = onPause)
                },
            ),
        )
    }
}

private fun completionMessage(ui: RunningUi): String {
    val activity = when (ui.settings.mode) {
        MeditationMode.FOCUS -> "focus"
        MeditationMode.BREATHE -> "breathing"
    }
    return "Session complete\n${ui.settings.durationMinutes} min of $activity"
}

fun formatTime(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
