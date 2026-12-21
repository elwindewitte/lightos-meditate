package com.thelightphone.meditate.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.thelightphone.meditate.BreathPhase
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.designVerticalPxToSp
import com.thelightphone.sdk.ui.gridUnitsAsDp
import kotlinx.coroutines.withContext

// Resting sizes snap to the LP3's 40px grid: 15 units (600px) contracted, 22 units
// (880px) expanded. The animation eases the diameter between these two endpoints.
private const val MIN_DIAMETER_UNITS = 15f
private const val MAX_DIAMETER_UNITS = 22f

// The SDK's Title style (115) crowds the contracted ring and Subtitle (52) is lost in the
// expanded one, so the phase label is Title at a size in between.
private const val PHASE_TEXT_SIZE = 80f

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
    phaseLeftMs: Long,
    paused: Boolean,
    timeText: String,
) {
    val density = LocalDensity.current
    val minDiameterPx = with(density) { MIN_DIAMETER_UNITS.gridUnitsAsDp().toPx() }
    val maxDiameterPx = with(density) { MAX_DIAMETER_UNITS.gridUnitsAsDp().toPx() }

    val diameter = remember { Animatable(minDiameterPx) }

    // Re-run whenever the phase changes: ease the ring toward the phase's target diameter
    // over the time left in it. Holds snap to their endpoint. Pausing cancels the
    // animation, which leaves the ring where it is.
    LaunchedEffect(phase, paused) {
        if (paused) return@LaunchedEffect
        withContext(FullDurationScale) {
            val durationMs = phaseLeftMs.toInt()
            when (phase) {
                BreathPhase.INHALE -> diameter.animateTo(maxDiameterPx, tween(durationMs, easing = EaseInOut))
                BreathPhase.EXHALE -> diameter.animateTo(minDiameterPx, tween(durationMs, easing = EaseInOut))
                BreathPhase.HOLD_IN -> diameter.snapTo(maxDiameterPx)
                BreathPhase.HOLD_OUT -> diameter.snapTo(minDiameterPx)
            }
        }
    }

    val ringColor = LightThemeTokens.colors.content

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = ringColor,
                radius = diameter.value / 2f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(
                text = phase.label,
                style = LightThemeTokens.typography.title.copy(
                    color = ringColor,
                    fontSize = PHASE_TEXT_SIZE.designVerticalPxToSp(),
                    lineHeight = (PHASE_TEXT_SIZE * 1.1f).designVerticalPxToSp(),
                ),
                maxLines = 1,
            )
            LightText(
                text = timeText,
                variant = LightTextVariant.Heading,
                modifier = Modifier.padding(top = 0.5f.gridUnitsAsDp()),
            )
        }
    }
}
