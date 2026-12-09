package com.example.elmdiag

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.elmdiag.ui.ElmScreen
import com.example.elmdiag.ui.MainViewModel
import com.example.elmdiag.data.PidCatalogLoader

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.initializeSessionStore(applicationContext)
        runCatching { viewModel.setPidCatalog(PidCatalogLoader(applicationContext).load()) }
            .onFailure { android.util.Log.e("Elm327Diagnostics", "PID catalog load failed", it) }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFF62D6FF),
                onPrimary = Color(0xFF00212B),
                secondary = Color(0xFFFFB454),
                onSecondary = Color(0xFF2A1700),
                background = Color(0xFF090D12),
                onBackground = Color(0xFFE6F1F5),
                surface = Color(0xFF111A22),
                onSurface = Color(0xFFE6F1F5),
                surfaceVariant = Color(0xFF1B2933),
                onSurfaceVariant = Color(0xFF9BB0BC),
                outline = Color(0xFF263744),
                error = Color(0xFFFF6B6B)
            ), shapes = Shapes(
                extraSmall = RoundedCornerShape(8.dp),
                small = RoundedCornerShape(12.dp),
                medium = RoundedCornerShape(18.dp),
                large = RoundedCornerShape(24.dp),
                extraLarge = RoundedCornerShape(30.dp)
            )) {
                ElmScreen(viewModel)
            }
        }
    }
}
