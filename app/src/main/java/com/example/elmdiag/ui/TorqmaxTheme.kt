package com.example.elmdiag.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * TORQMAX premium graphite visual system.
 * Neutral graphite surfaces, restrained champagne accent and semantic status colors.
 */
object TorqmaxPalette {
    val background = Color(0xFF101214)
    val backgroundElevated = Color(0xFF0C0E10)
    val surface = Color(0xFF191D21)
    val surfaceRaised = Color(0xFF23282D)
    val surfaceVariant = Color(0xFF2A3036)
    val border = Color(0xFF343B42)
    val borderSubtle = Color(0xFF293037)
    val champagne = Color(0xFFD6B77A)
    val champagneBright = Color(0xFFE7CB91)
    val bronze = Color(0xFFB88C50)
    val ivory = Color(0xFFF3F1EC)
    val muted = Color(0xFFA0A7AE)
    val subdued = Color(0xFF858D95)
    val success = Color(0xFF62C995)
    val warning = Color(0xFFE6B566)
    val danger = Color(0xFFE47777)
    val information = Color(0xFF9BB9C8)
}

@Composable
fun TorqmaxTheme(content: @Composable () -> Unit) {
    val typography = Typography().copy(
        displayLarge = TextStyle(fontSize = 44.sp, lineHeight = 50.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.4).sp),
        headlineLarge = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.7).sp),
        headlineMedium = TextStyle(fontSize = 23.sp, lineHeight = 29.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.45).sp, fontFeatureSettings = "tnum"),
        headlineSmall = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp, fontFeatureSettings = "tnum"),
        titleLarge = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
        titleMedium = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold),
        titleSmall = TextStyle(fontSize = 13.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold),
        bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 23.sp, fontWeight = FontWeight.Normal),
        bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
        bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal),
        labelLarge = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.25.sp),
        labelMedium = TextStyle(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.25.sp),
        labelSmall = TextStyle(fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.65.sp)
    )
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = TorqmaxPalette.champagne,
            onPrimary = Color(0xFF211A0E),
            secondary = TorqmaxPalette.information,
            onSecondary = Color(0xFF10191E),
            tertiary = TorqmaxPalette.bronze,
            background = TorqmaxPalette.background,
            onBackground = TorqmaxPalette.ivory,
            surface = TorqmaxPalette.surface,
            onSurface = TorqmaxPalette.ivory,
            surfaceVariant = TorqmaxPalette.surfaceVariant,
            onSurfaceVariant = TorqmaxPalette.muted,
            outline = TorqmaxPalette.border,
            error = TorqmaxPalette.danger
        ),
        typography = typography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(20.dp),
            extraLarge = RoundedCornerShape(24.dp)
        ),
        content = content
    )
}
