package io.github.elwindewitte.meditate.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant

/**
 * The time left as mm:ss, in equal-width digits so it doesn't shift every second. The colon is
 * its own text because Akkurat's equal-width colon is as wide as a digit, which leaves a gap.
 */
@Composable
fun TimeLeft(
    totalSeconds: Int,
    variant: LightTextVariant,
    modifier: Modifier = Modifier,
) {
    Row(modifier) {
        LightText("%02d".format(totalSeconds / 60), variant, monospace = true, maxLines = 1)
        LightText(":", variant, maxLines = 1)
        LightText("%02d".format(totalSeconds % 60), variant, monospace = true, maxLines = 1)
    }
}
