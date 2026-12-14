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
 * АВТОСКАН РФ visual system.
 *
 * A graphite automotive diagnostic palette with high-contrast electric-blue accents.
 * Status colors remain semantic and readable on dark surfaces.
 */
object TorqmaxPalette {
    val background = Color(0xFF0C1015)
    val backgroundElevated = Color(0xFF121820)
    val surface = Color(0xFF191F28)
    val surfaceRaised = Color(0xFF232C37)
    val surfaceVariant = Color(0xFF2D3947)
    val border = Color(0xFF3A4655)
    val borderSubtle = Color(0xFF2D3947)
    val champagne = Color(0xFF49B6FF)
    val champagneBright = Color(0xFF8BD4FF)
    val bronze = Color(0xFF65AFFF)
    val ivory = Color(0xFFF3F6FA)
    val muted = Color(0xFFA4AFBD)
    val subdued = Color(0xFFA4AFBD)
    val success = Color(0xFF00E676)
    val warning = Color(0xFFFFAB00)
    val danger = Color(0xFFFF1744)
    val information = Color(0xFF8BD4FF)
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
            onPrimary = Color(0xFF00182B),
            secondary = TorqmaxPalette.information,
            onSecondary = Color(0xFF001827),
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
            extraSmall = RoundedCornerShape(6.dp),
            small = RoundedCornerShape(9.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(16.dp),
            extraLarge = RoundedCornerShape(16.dp)
        ),
        content = content
    )
}
