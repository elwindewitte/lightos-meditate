package com.thelightphone.meditate.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.thelightphone.sdk.ui.LightIcon
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

/**
 * A settings row: a left chevron, a centered label-over-value, and a right chevron.
 * Tapping a chevron steps the value (the caller wraps around).
 */
@Composable
fun StepperRow(
    label: String,
    value: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 0.75f.gridUnitsAsDp()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LightIcon(
            icon = LightIcons.BACK,
            contentDescription = "Previous",
            modifier = Modifier
                .lightClickable(onClick = onPrev)
                .padding(horizontal = 1f.gridUnitsAsDp()),
        )

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LightText(
                text = label,
                variant = LightTextVariant.Detail,
                lighten = true,
                align = TextAlign.Center,
            )
            LightText(
                text = value,
                variant = LightTextVariant.Heading,
                align = TextAlign.Center,
            )
        }

        LightIcon(
            icon = LightIcons.ARROW_RIGHT,
            contentDescription = "Next",
            modifier = Modifier
                .lightClickable(onClick = onNext)
                .padding(horizontal = 1f.gridUnitsAsDp()),
        )
    }
}
