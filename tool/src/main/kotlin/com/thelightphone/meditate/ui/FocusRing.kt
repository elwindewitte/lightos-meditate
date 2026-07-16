package com.thelightphone.meditate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
 * A thin track shows the full circle; a thicker arc fills clockwise from the top as the
 * session elapses. The remaining time sits centered inside, mirroring the breathe screen.
 */
@Composable
fun FocusRing(
    remainingSeconds: Int,
    totalSeconds: Int,
) {
    val diameterPx = with(LocalDensity.current) { RING_DIAMETER_UNITS.gridUnitsAsDp().toPx() }
    val ringColor = LightThemeTokens.colors.content
    val progress = if (totalSeconds > 0) {
        (1f - remainingSeconds.toFloat() / totalSeconds).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = diameterPx / 2f
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(diameterPx, diameterPx)

            // Track: the full circle, thin.
            drawCircle(
                color = ringColor,
                radius = radius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            // Progress: a thicker arc from 12 o'clock, growing clockwise with elapsed time.
            if (progress > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        LightText(
            text = formatTime(remainingSeconds),
            variant = LightTextVariant.Title,
            maxLines = 1,
        )
    }
}
