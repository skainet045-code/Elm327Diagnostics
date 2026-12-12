package com.example.elmdiag.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Main application entry point.
 *
 * ElmScreen already contains the five functional diagnostic sections.
 * Reusing it keeps adapter connection, polling, fault-code and session
 * workflows intact while the visual system is updated.
 */
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    ElmScreen(viewModel = viewModel, modifier = modifier)
}
