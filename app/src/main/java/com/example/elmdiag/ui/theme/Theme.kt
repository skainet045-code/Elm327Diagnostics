package com.example.elmdiag.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val Elm327DarkColorScheme = darkColorScheme(
    primary = AccentBlue,
    onPrimary = PrimaryText,
    secondary = AccentCyan,
    onSecondary = AppBackground,
    tertiary = StatusSuccess,
    background = AppBackground,
    onBackground = PrimaryText,
    surface = CardSurface,
    onSurface = PrimaryText,
    surfaceVariant = CardBorder,
    onSurfaceVariant = SecondaryText,
    error = StatusError,
    onError = PrimaryText,
    outline = CardBorder
)

@Composable
fun Elm327DiagnosticsTheme(
    content: @Composable () -> Unit
) {
    val base = Typography()
    val tabular = base.copy(
        displayLarge = base.displayLarge.copy(fontFeatureSettings = "tnum"),
        displayMedium = base.displayMedium.copy(fontFeatureSettings = "tnum"),
        displaySmall = base.displaySmall.copy(fontFeatureSettings = "tnum"),
        headlineLarge = base.headlineLarge.copy(fontFeatureSettings = "tnum"),
        headlineMedium = base.headlineMedium.copy(fontFeatureSettings = "tnum"),
        headlineSmall = base.headlineSmall.copy(fontFeatureSettings = "tnum"),
        titleLarge = base.titleLarge.copy(fontFeatureSettings = "tnum"),
        titleMedium = base.titleMedium.copy(fontFeatureSettings = "tnum"),
        titleSmall = base.titleSmall.copy(fontFeatureSettings = "tnum"),
        bodyLarge = base.bodyLarge.copy(fontFeatureSettings = "tnum"),
        bodyMedium = base.bodyMedium.copy(fontFeatureSettings = "tnum"),
        bodySmall = base.bodySmall.copy(fontFeatureSettings = "tnum"),
        labelLarge = base.labelLarge.copy(fontFeatureSettings = "tnum"),
        labelMedium = base.labelMedium.copy(fontFeatureSettings = "tnum"),
        labelSmall = base.labelSmall.copy(fontFeatureSettings = "tnum")
    )
    MaterialTheme(
        colorScheme = Elm327DarkColorScheme,
        typography = tabular,
        content = content
    )
}
