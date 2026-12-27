package dev.tvhome.launcher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme

val Obsidian = Color(0xFF0B0D10)
val Charcoal = Color(0xFF14181F)
val Elevated = Color(0xFF1C222C)
val Ink = Color(0xFFE8EEF7)
val Muted = Color(0xFF9AA6B8)
val Accent = Color(0xFF8FB4FF)
val FocusGlow = Color(0x668FB4FF)
val Danger = Color(0xFFFF8A80)

private val TvColors = darkColorScheme(
    primary = Accent,
    onPrimary = Obsidian,
    background = Obsidian,
    onBackground = Ink,
    surface = Charcoal,
    onSurface = Ink,
    surfaceVariant = Elevated,
    onSurfaceVariant = Muted,
    border = Color(0x33E8EEF7),
)

private val TvTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 34.sp,
        letterSpacing = (-0.4).sp,
        color = Ink,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        color = Ink,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        color = Ink,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = Ink,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        color = Muted,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        color = Ink,
    ),
)

@Composable
fun TvHomeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TvColors,
        typography = TvTypography,
        content = content,
    )
}
