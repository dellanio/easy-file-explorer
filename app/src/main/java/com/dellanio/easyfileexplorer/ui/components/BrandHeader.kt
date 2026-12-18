package com.dellanio.easyfileexplorer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.dellanio.easyfileexplorer.ui.theme.EasyTheme

/** The app's mark: the launcher folder with its red "used" tick, drawn in the theme's ink. */
@Composable
fun LogoMark(modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onBackground
    val accent = EasyTheme.colors.accent
    Canvas(modifier.size(40.dp, 28.dp)) {
        // Launcher artwork is 48 x 33 units; scale it into this box.
        val k = size.width / 48f
        val r = 4f * k
        val tab = Path().apply {
            moveTo(r, 0f); lineTo(18f * k, 0f); lineTo(23f * k, 5f * k); lineTo(23f * k, 12f * k); lineTo(0f, 12f * k); lineTo(0f, r)
            quadraticTo(0f, 0f, r, 0f); close()
        }
        drawPath(tab, ink)
        drawRoundRect(ink, Offset(0f, 5f * k), Size(48f * k, 28f * k), CornerRadius(r, r))
        drawRect(accent, Offset(22f * k, 12f * k), Size(4f * k, 14f * k))
    }
}

/** Logo and "EasyFileExplorer" wordmark at the top of the first screen. */
@Composable
fun BrandHeader(modifier: Modifier = Modifier) {
    Row(modifier.semantics(mergeDescendants = true) { heading() }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LogoMark()
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Easy") }
                withStyle(SpanStyle(fontWeight = FontWeight.Medium)) { append("File") }
                withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = MaterialTheme.colorScheme.onSurfaceVariant)) { append("Explorer") }
            },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
