package com.example.elmdiag

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import com.example.elmdiag.ui.ElmScreen
import com.example.elmdiag.ui.MainViewModel
import com.example.elmdiag.data.PidCatalogLoader

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { viewModel.setPidCatalog(PidCatalogLoader(applicationContext).load()) }
            .onFailure { android.util.Log.e("Elm327Diagnostics", "PID catalog load failed", it) }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                ElmScreen(viewModel)
            }
        }
    }
}
