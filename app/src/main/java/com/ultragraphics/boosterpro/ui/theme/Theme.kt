package com.ultragraphics.boosterpro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object NeonColors {
    val Obsidian = Color(0xFF05060A)
    val SurfaceDark = Color(0xFF0C101A)
    val CardSurface = Color(0xFF111726)
    val CardElevated = Color(0xFF172033)
    val BorderDim = Color(0xFF23304A)

    val CyanNeon = Color(0xFF00D4FF)
    val BlueNeon = Color(0xFF2979FF)
    val RedNeon = Color(0xFFFF2A5F)
    val RedGlow = Color(0xFFFF1744)
    val SafeEmerald = Color(0xFF00E676)
    val AmberWarn = Color(0xFFFFB300)

    val TextPrimary = Color(0xFFF3F6FF)
    val TextSecondary = Color(0xFF9EB0D0)
    val TextMuted = Color(0xFF6B7B99)
}

private val GamingDarkScheme = darkColorScheme(
    primary = NeonColors.CyanNeon,
    onPrimary = NeonColors.Obsidian,
    primaryContainer = Color(0xFF082E3F),
    onPrimaryContainer = NeonColors.CyanNeon,
    secondary = NeonColors.RedNeon,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3E0A1D),
    onSecondaryContainer = NeonColors.RedNeon,
    tertiary = NeonColors.BlueNeon,
    background = NeonColors.Obsidian,
    onBackground = NeonColors.TextPrimary,
    surface = NeonColors.SurfaceDark,
    onSurface = NeonColors.TextPrimary,
    surfaceVariant = NeonColors.CardSurface,
    onSurfaceVariant = NeonColors.TextSecondary,
    outline = NeonColors.BorderDim,
    error = NeonColors.RedGlow
)

private val GamingTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        letterSpacing = 0.6.sp,
        color = NeonColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        letterSpacing = 0.4.sp,
        color = NeonColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        color = NeonColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        color = NeonColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        color = NeonColors.TextSecondary
    ),
    bodySmall = TextStyle(
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        color = NeonColors.TextMuted
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 0.7.sp,
        fontFamily = FontFamily.Monospace
    )
)

@Composable
fun UltraGraphicsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GamingDarkScheme,
        typography = GamingTypography,
        content = content
    )
}
