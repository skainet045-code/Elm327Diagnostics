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
 * An electric-blue automotive diagnostic palette: deep navy surfaces,
 * cool white typography and luminous cyan accents. Status colors stay semantic.
 */
object TorqmaxPalette {
    val background = Color(0xFF0A0F16)
    val backgroundElevated = Color(0xFF0D1420)
    val surface = Color(0xFF121B28)
    val surfaceRaised = Color(0xFF19283A)
    val surfaceVariant = Color(0xFF223246)
    val border = Color(0xFF29394D)
    val borderSubtle = Color(0xFF29394D)
    val champagne = Color(0xFF65AFFF)
    val champagneBright = Color(0xFF83C0FF)
    val bronze = Color(0xFF65AFFF)
    val ivory = Color(0xFFFFFFFF)
    val muted = Color(0xFFA0AEC0)
    val subdued = Color(0xFFA0AEC0)
    val success = Color(0xFF00E676)
    val warning = Color(0xFFFFAB00)
    val danger = Color(0xFFFF1744)
    val information = Color(0xFF00E5FF)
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
            medium = RoundedCornerShape(13.dp),
            large = RoundedCornerShape(17.dp),
            extraLarge = RoundedCornerShape(22.dp)
        ),
        content = content
    )
}
