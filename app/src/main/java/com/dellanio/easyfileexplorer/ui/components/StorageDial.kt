package com.dellanio.easyfileexplorer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dellanio.easyfileexplorer.ui.theme.EasyTheme
import kotlin.math.cos
import kotlin.math.sin

private const val START_DEG = 135f
private const val SWEEP_DEG = 270f

/**
 * Ruler dial from the reference: ticks around a 270° arc, the used part in ink, the rest on the track,
 * and one red marker where "used" ends. The center shows the big number with a small unit.
 */
@Composable
fun StorageDial(
    usedFraction: Float,
    bigNumber: String,
    unit: String,
    caption: String,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
    ticks: Int = 72,
) {
    val f = usedFraction.coerceIn(0f, 1f)
    val ink = EasyTheme.colors.tickOn
    val track = EasyTheme.colors.track
    val red = EasyTheme.colors.accent
    Box(
        modifier.aspectRatio(1f).semantics { contentDescription = accessibilityLabel },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            val usedTicks = (f * (ticks - 1)).toInt()
            for (i in 0 until ticks) {
                val deg = START_DEG + SWEEP_DEG * i / (ticks - 1)
                val rad = Math.toRadians(deg.toDouble())
                val major = i % 6 == 0
                val outer = r * 0.98f
                val inner = r * (if (major) 0.84f else 0.89f)
                val dir = Offset(cos(rad).toFloat(), sin(rad).toFloat())
                drawLine(
                    color = if (i <= usedTicks) ink else track,
                    start = c + dir * inner, end = c + dir * outer,
                    strokeWidth = (if (major) 2.5f else 1.6f).dp.toPx(), cap = StrokeCap.Round,
                )
            }
            val mRad = Math.toRadians((START_DEG + SWEEP_DEG * f).toDouble())
            val mDir = Offset(cos(mRad).toFloat(), sin(mRad).toFloat())
            drawLine(red, c + mDir * (r * 0.76f), c + mDir * r, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(red, radius = 4.dp.toPx(), center = c + mDir * (r * 0.74f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row {
                Text(
                    bigNumber, style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.alignByBaseline(),
                )
                Text(
                    unit, style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline().padding(start = 3.dp),
                )
            }
            Text(
                caption, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
