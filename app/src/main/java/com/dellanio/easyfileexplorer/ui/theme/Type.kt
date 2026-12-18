package com.dellanio.easyfileexplorer.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.dellanio.easyfileexplorer.R

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private fun style(size: Int, weight: FontWeight, line: Int, tracking: Double = 0.0, tabular: Boolean = false) =
    TextStyle(
        fontFamily = Inter, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp,
        letterSpacing = tracking.em, fontFeatureSettings = if (tabular) "tnum" else null,
    )

/** Material roles, Inter throughout; display sizes carry the big numerals of the reference. */
val EasyTypography = Typography(
    displayLarge = style(72, FontWeight.SemiBold, 76, -0.035, tabular = true),
    displayMedium = style(56, FontWeight.SemiBold, 60, -0.03, tabular = true),
    displaySmall = style(40, FontWeight.SemiBold, 44, -0.025, tabular = true),
    headlineLarge = style(30, FontWeight.SemiBold, 36, -0.02),
    headlineMedium = style(26, FontWeight.SemiBold, 32, -0.015),
    headlineSmall = style(22, FontWeight.SemiBold, 28, -0.01),
    titleLarge = style(20, FontWeight.SemiBold, 26, -0.01),
    titleMedium = style(16, FontWeight.SemiBold, 22),
    titleSmall = style(14, FontWeight.SemiBold, 20),
    bodyLarge = style(16, FontWeight.Normal, 24),
    bodyMedium = style(14, FontWeight.Normal, 20),
    bodySmall = style(12, FontWeight.Normal, 16),
    labelLarge = style(14, FontWeight.Medium, 20),
    labelMedium = style(12, FontWeight.Medium, 16, tabular = true),
    labelSmall = style(11, FontWeight.Medium, 14, 0.02, tabular = true),
)
