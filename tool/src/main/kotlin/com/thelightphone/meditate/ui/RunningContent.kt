package com.thelightphone.meditate.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import com.thelightphone.meditate.MeditationMode
import com.thelightphone.meditate.RunningUi
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.designVerticalPxToSp
import com.thelightphone.sdk.ui.gridUnitsAsDp

@Composable
fun RunningContent(
    ui: RunningUi,
    onStop: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LightTopBar(
            center = LightTopBarCenter.Text("Meditate"),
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
                    breathSeconds = ui.settings.breathSeconds,
                    timeText = formatTime(ui.remainingSeconds),
                )
            } else {
                BigText(text = formatTime(ui.remainingSeconds), scale = 0.75f)
            }
        }

        LightBottomBar(
            items = listOf(
                LightBarButton.Text(text = "STOP", onClick = onStop),
            ),
        )
    }
}

/** Large, high-contrast text derived from the theme's `title` style. */
@Composable
fun BigText(text: String, scale: Float) {
    Text(
        text = text,
        style = bigTitleStyle(scale),
        color = LightThemeTokens.colors.content,
    )
}

@Composable
fun bigTitleStyle(scale: Float): TextStyle {
    val base = LightThemeTokens.typography.title
    return base.copy(
        fontSize = (base.fontSize.value * scale).designVerticalPxToSp(),
        lineHeight = (base.fontSize.value * scale * 1.05f).designVerticalPxToSp(),
    )
}

fun formatTime(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
