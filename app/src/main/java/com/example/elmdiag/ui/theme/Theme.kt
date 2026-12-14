package com.example.elmdiag.ui.theme

import androidx.compose.runtime.Composable
import com.example.elmdiag.ui.TorqmaxTheme

/**
 * Application theme entry point retained for existing call sites.
 * All screens now share the same graphite/champagne palette, typography and 16dp card shape.
 */
@Composable
fun Elm327DiagnosticsTheme(
    content: @Composable () -> Unit
) {
    TorqmaxTheme(content = content)
}
