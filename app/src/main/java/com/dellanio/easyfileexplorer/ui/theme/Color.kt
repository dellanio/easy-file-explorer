package com.dellanio.easyfileexplorer.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Palette from DESIGN.md: cool gray ground, white cards, near-black ink, one red accent.
object Palette {
    val Ground = Color(0xFFEEEFF1)
    val Card = Color(0xFFFFFFFF)
    val Ink = Color(0xFF111111)
    val InkSoft = Color(0xFF5F6066)      // secondary text, 5.9:1 on white
    val Hairline = Color(0xFFDDDEE2)
    val Track = Color(0xFFE4E5E9)        // pills, unused ticks
    val Red = Color(0xFFE5322D)
    val RedDeep = Color(0xFFC4201B)      // red text on white, 5.6:1

    val NightGround = Color(0xFF0E0E10)
    val NightCard = Color(0xFF1A1A1D)
    val NightInk = Color(0xFFF2F2F3)
    val NightInkSoft = Color(0xFFA3A4AA)
    val NightHairline = Color(0xFF2C2C31)
    val NightTrack = Color(0xFF2A2A2F)
    val NightRed = Color(0xFFFF5A52)
}

val LightScheme = lightColorScheme(
    primary = Palette.Ink, onPrimary = Palette.Card,
    primaryContainer = Palette.Track, onPrimaryContainer = Palette.Ink,
    secondary = Palette.InkSoft, onSecondary = Palette.Card,
    secondaryContainer = Palette.Track, onSecondaryContainer = Palette.Ink,
    tertiary = Palette.Red, onTertiary = Palette.Card,
    background = Palette.Ground, onBackground = Palette.Ink,
    surface = Palette.Card, onSurface = Palette.Ink,
    surfaceVariant = Palette.Track, onSurfaceVariant = Palette.InkSoft,
    surfaceContainerLowest = Palette.Card, surfaceContainerLow = Palette.Card,
    surfaceContainer = Palette.Card, surfaceContainerHigh = Palette.Card,
    surfaceContainerHighest = Palette.Track,
    outline = Palette.Hairline, outlineVariant = Palette.Hairline,
    error = Palette.RedDeep, onError = Palette.Card,
)

val DarkScheme = darkColorScheme(
    primary = Palette.NightInk, onPrimary = Palette.NightGround,
    primaryContainer = Palette.NightTrack, onPrimaryContainer = Palette.NightInk,
    secondary = Palette.NightInkSoft, onSecondary = Palette.NightGround,
    secondaryContainer = Palette.NightTrack, onSecondaryContainer = Palette.NightInk,
    tertiary = Palette.NightRed, onTertiary = Palette.NightGround,
    background = Palette.NightGround, onBackground = Palette.NightInk,
    surface = Palette.NightCard, onSurface = Palette.NightInk,
    surfaceVariant = Palette.NightTrack, onSurfaceVariant = Palette.NightInkSoft,
    surfaceContainerLowest = Palette.NightCard, surfaceContainerLow = Palette.NightCard,
    surfaceContainer = Palette.NightCard, surfaceContainerHigh = Palette.NightCard,
    surfaceContainerHighest = Palette.NightTrack,
    outline = Palette.NightHairline, outlineVariant = Palette.NightHairline,
    error = Palette.NightRed, onError = Palette.NightGround,
)

/** Colors the Material roles do not name: the accent marker and the tick track. */
@Immutable
data class EasyColors(val accent: Color, val accentText: Color, val track: Color, val tickOn: Color)

val LightEasyColors = EasyColors(Palette.Red, Palette.RedDeep, Palette.Track, Palette.Ink)
val DarkEasyColors = EasyColors(Palette.NightRed, Palette.NightRed, Palette.NightTrack, Palette.NightInk)

val LocalEasyColors = staticCompositionLocalOf { LightEasyColors }
