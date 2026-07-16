package com.thelightphone.meditate.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.thelightphone.meditate.BreathPhase
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.gridUnitsAsDp
import kotlinx.coroutines.withContext

private const val MIN_SCALE = 0.5f
private const val MAX_SCALE = 0.92f

/**
 * LightOS runs with the system animator duration scale at 0 (no OS-level animations), which
 * would make Compose's [Animatable.animateTo] complete instantly — the ring would jump
 * instead of breathe. This forces our in-app animation to run at full duration regardless.
 */
private val FullDurationScale = object : MotionDurationScale {
    override val scaleFactor: Float = 1f
}

/**
 * The breathing circle from the design. It **expands on inhale** and contracts on exhale;
 * during holds it stays put. The phase label ("In" / "Hold" / "Out") and the remaining
 * time sit centered inside the ring.
 */
@Composable
fun BreathingRing(
    phase: BreathPhase,
    breathSeconds: Int,
    timeText: String,
) {
    val scale = remember { Animatable(MIN_SCALE) }

    // Re-run whenever the phase (or cadence) changes: ease the ring toward the phase's
    // target size over exactly one phase's duration. Holds snap to their endpoint.
    LaunchedEffect(phase, breathSeconds) {
        withContext(FullDurationScale) {
            val durationMs = breathSeconds * 1000
            when (phase) {
                BreathPhase.INHALE -> scale.animateTo(MAX_SCALE, tween(durationMs, easing = EaseInOut))
                BreathPhase.EXHALE -> scale.animateTo(MIN_SCALE, tween(durationMs, easing = EaseInOut))
                BreathPhase.HOLD_IN -> scale.snapTo(MAX_SCALE)
                BreathPhase.HOLD_OUT -> scale.snapTo(MIN_SCALE)
            }
        }
    }

    val ringColor = LightThemeTokens.colors.content

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (size.minDimension / 2f) * scale.value
            drawCircle(
                color = ringColor,
                radius = radius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = phase.label,
                style = bigTitleStyle(scale = 0.42f),
                color = ringColor,
            )
            LightText(
                text = timeText,
                variant = LightTextVariant.Heading,
                modifier = Modifier.padding(top = 0.5f.gridUnitsAsDp()),
            )
        }
    }
}
