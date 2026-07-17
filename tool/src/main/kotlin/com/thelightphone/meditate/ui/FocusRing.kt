package com.thelightphone.meditate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.gridUnitsAsDp

// Matches the breathing ring's expanded size: 22 units (880px) on the LP3's 40px grid.
private const val RING_DIAMETER_UNITS = 22f

/**
 * Focus-mode ring: a fixed 880px circle that doubles as a session-progress indicator.
 * A single thin arc starts as a full ring and unwinds anti-clockwise from the top as the
 * session runs down. The remaining time sits centered inside, mirroring the breathe screen,
 * with the count of interval chimes still to come below it (when the chime is enabled).
 */
@Composable
fun FocusRing(
    remainingSeconds: Int,
    totalSeconds: Int,
    intervalMinutes: Int,
) {
    val diameterPx = with(LocalDensity.current) { RING_DIAMETER_UNITS.gridUnitsAsDp().toPx() }
    val ringColor = LightThemeTokens.colors.content
    val remainingFraction = if (totalSeconds > 0) {
        (remainingSeconds.toFloat() / totalSeconds).coerceIn(0f, 1f)
    } else {
        0f
    }
    val chimesLeft = chimesRemaining(remainingSeconds, totalSeconds, intervalMinutes)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = diameterPx / 2f
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(diameterPx, diameterPx)

            // A single thin arc, anchored at 12 o'clock, whose far end recedes
            // anti-clockwise as the session runs down.
            if (remainingFraction > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * remainingFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LightText(
                text = formatTime(remainingSeconds),
                variant = LightTextVariant.Title,
                maxLines = 1,
            )
            if (chimesLeft != null) {
                LightText(
                    text = chimesLabel(chimesLeft),
                    variant = LightTextVariant.Heading,
                    modifier = Modifier.padding(top = 0.5f.gridUnitsAsDp()),
                )
            }
        }
    }
}

/**
 * Interval chimes still to come, matching the running loop: one at each interval boundary
 * strictly inside the session (the closing bell at the end is not an interval chime).
 * Returns null when the chime is disabled.
 */
private fun chimesRemaining(remainingSeconds: Int, totalSeconds: Int, intervalMinutes: Int): Int? {
    val intervalSeconds = intervalMinutes * 60
    if (intervalSeconds <= 0 || totalSeconds <= 0) return null
    val elapsed = (totalSeconds - remainingSeconds).coerceAtLeast(0)
    val firstFutureBoundary = elapsed / intervalSeconds + 1
    val lastBoundary = if (totalSeconds % intervalSeconds == 0) {
        totalSeconds / intervalSeconds - 1
    } else {
        totalSeconds / intervalSeconds
    }
    return (lastBoundary - firstFutureBoundary + 1).coerceAtLeast(0)
}

private fun chimesLabel(count: Int): String =
    if (count == 1) "1 chime" else "$count chimes"
