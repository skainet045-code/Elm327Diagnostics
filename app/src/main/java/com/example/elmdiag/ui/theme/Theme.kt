package com.example.elmdiag.ui.theme

import androidx.compose.material3.MaterialTheme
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
    MaterialTheme(
        colorScheme = Elm327DarkColorScheme,
        content = content
    )
}
