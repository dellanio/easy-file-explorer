package com.dellanio.easyfileexplorer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dellanio.easyfileexplorer.ui.theme.EasyTheme

/** Proportion as a row of thin ticks (the reference's timeline), with a red marker at the boundary. */
@Composable
fun TickBar(fraction: Float, modifier: Modifier = Modifier, ticks: Int = 48, height: Dp = 18.dp, marker: Boolean = true) {
    val f = fraction.coerceIn(0f, 1f)
    val ink = EasyTheme.colors.tickOn
    val track = EasyTheme.colors.track
    val red = EasyTheme.colors.accent
    Canvas(modifier.fillMaxWidth().height(height)) {
        val step = size.width / (ticks - 1)
        val on = (f * (ticks - 1)).toInt()
        for (i in 0 until ticks) {
            val x = i * step
            val tall = i % 4 == 0
            val top = if (tall) 0f else size.height * 0.3f
            drawLine(
                if (i <= on && f > 0f) ink else track, Offset(x, top), Offset(x, size.height),
                strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round,
            )
        }
        if (marker && f > 0f) {
            val x = f * size.width
            drawLine(red, Offset(x, -2.dp.toPx()), Offset(x, size.height + 2.dp.toPx()), 2.5.dp.toPx(), StrokeCap.Round)
        }
    }
}
