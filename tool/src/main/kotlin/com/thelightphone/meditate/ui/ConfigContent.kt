package com.thelightphone.meditate.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.thelightphone.meditate.MeditationMode
import com.thelightphone.meditate.MeditationSettings
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp

@Composable
fun ConfigContent(
    settings: MeditationSettings,
    onChangeMode: (Int) -> Unit,
    onChangeDuration: (Int) -> Unit,
    onChangeInterval: (Int) -> Unit,
    onChangeBreathSeconds: (Int) -> Unit,
    onToggleBreathCues: (Int) -> Unit,
    onStart: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LightTopBar(
            center = LightTopBarCenter.Text("Meditate"),
            modifier = Modifier.padding(bottom = 0.5f.gridUnitsAsDp()),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 1f.gridUnitsAsDp()),
        ) {
            StepperRow(
                label = "Mode",
                value = settings.mode.label,
                onPrev = { onChangeMode(-1) },
                onNext = { onChangeMode(1) },
            )
            StepperRow(
                label = "Duration",
                value = MeditationSettings.durationLabel(settings.durationMinutes),
                onPrev = { onChangeDuration(-1) },
                onNext = { onChangeDuration(1) },
            )

            when (settings.mode) {
                MeditationMode.FOCUS -> {
                    StepperRow(
                        label = "Interval chime",
                        value = MeditationSettings.intervalLabel(settings.intervalMinutes),
                        onPrev = { onChangeInterval(-1) },
                        onNext = { onChangeInterval(1) },
                    )
                }

                MeditationMode.BREATHE -> {
                    StepperRow(
                        label = "Breath length",
                        value = MeditationSettings.breathLabel(settings.breathSeconds),
                        onPrev = { onChangeBreathSeconds(-1) },
                        onNext = { onChangeBreathSeconds(1) },
                    )
                    StepperRow(
                        label = "Breath cues",
                        value = MeditationSettings.cuesLabel(settings.breathCues),
                        onPrev = { onToggleBreathCues(-1) },
                        onNext = { onToggleBreathCues(1) },
                    )
                }
            }
        }

        LightBottomBar(
            items = listOf(
                LightBarButton.Text(text = "START", onClick = onStart),
            ),
        )
    }
}
