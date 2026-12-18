package com.dellanio.easyfileexplorer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.dellanio.easyfileexplorer.ui.theme.EasyTheme

/**
 * Dot matrix from the reference: [filled] dots out of [columns] x [rows] are drawn in [color],
 * the rest on the track. Filled dots run row by row from the top left.
 */
@Composable
fun DotGrid(filled: Int, modifier: Modifier = Modifier, columns: Int = 10, rows: Int = 4, color: Color = EasyTheme.colors.tickOn) {
    val track = EasyTheme.colors.track
    Canvas(modifier.aspectRatio(columns.toFloat() / rows)) {
        val cell = size.width / columns
        val radius = cell * 0.22f
        for (row in 0 until rows) for (col in 0 until columns) {
            val idx = row * columns + col
            drawCircle(
                if (idx < filled) color else track, radius,
                Offset(col * cell + cell / 2, row * cell + cell / 2),
            )
        }
    }
}
