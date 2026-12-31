package com.pornweb.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Core obsidian & liquid glass palette (backward-compatible token names)
val PwBg = Color(0xFF06070B)
val PwSurface = Color(0xFF10131C)
val PwSurfaceHigh = Color(0xFF181D2B)
val PwAccent = Color(0xFFFFAA2B)
val PwAccentDim = Color(0xFFE07A00)
val PwAccentGlow = Color(0xFFFFC766)
val PwOnBg = Color(0xFFF6F8FC)
val PwMuted = Color(0xFF94A0B4)
val PwPlaceholder = Color(0xFF191E2C)

// Liquid Glass optical tokens
val PwGlassTint = Color(0xFF121622)
val PwGlassElevatedTint = Color(0xFF191F2E)
val PwGlassBorderBright = Color(0x5CFFFFFF)
val PwGlassBorderMid = Color(0x28FFFFFF)
val PwGlassBorderSubtle = Color(0x16FFFFFF)
val PwSuccess = Color(0xFF34D399)
val PwWarning = Color(0xFFFBBF24)
val PwDanger = Color(0xFFFF6B6B)

private val DarkColors = darkColorScheme(
    primary = PwAccent,
    onPrimary = Color(0xFF1A0E00),
    secondary = PwAccentGlow,
    onSecondary = Color(0xFF1A0E00),
    background = PwBg,
    onBackground = PwOnBg,
    surface = PwSurface,
    onSurface = PwOnBg,
    surfaceVariant = PwSurfaceHigh,
    onSurfaceVariant = PwMuted,
    outline = Color(0x33FFFFFF),
    outlineVariant = Color(0x1AFFFFFF),
    error = PwDanger
)

private val PwTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        letterSpacing = (-0.5).sp,
        color = PwOnBg
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = (-0.3).sp,
        color = PwOnBg
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        letterSpacing = (-0.2).sp,
        color = PwOnBg
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        letterSpacing = (-0.1).sp,
        color = PwOnBg
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = PwOnBg
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = PwMuted
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.1.sp
    )
)

@Composable
fun PornWebTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = PwTypography,
        content = content
    )
}
