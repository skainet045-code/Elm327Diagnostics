package com.example.elmdiag

import android.os.Bundle
import android.app.Service
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.example.elmdiag.ui.theme.Elm327DiagnosticsTheme
import com.example.elmdiag.ui.MainScreen
import com.example.elmdiag.ui.MainViewModel
import com.example.elmdiag.data.PidCatalogLoader
import com.example.elmdiag.BuildConfig
import ru.rustore.sdk.pay.RuStorePayClient
import ru.rustore.sdk.pay.model.SdkTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleRuStoreIntent(intent)
        window.statusBarColor = android.graphics.Color.rgb(17, 17, 15)
        window.navigationBarColor = android.graphics.Color.rgb(12, 12, 10)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        viewModel.initializeSessionStore(applicationContext)
        runCatching { viewModel.setPidCatalog(PidCatalogLoader(applicationContext).load()) }
            .onFailure { error -> if (BuildConfig.ENABLE_DIAGNOSTIC_LOGS) android.util.Log.e("Elm327Diagnostics", "PID catalog load failed", error) }
        setContent {
            val connectionState by viewModel.state.collectAsState()
            LaunchedEffect(connectionState.connected) {
                if (connectionState.connected) {
                    ContextCompat.startForegroundService(
                        this@MainActivity,
                        Intent(this@MainActivity, ConnectionKeepAliveService::class.java)
                    )
                } else {
                    stopService(Intent(this@MainActivity, ConnectionKeepAliveService::class.java))
                }
            }
            Elm327DiagnosticsTheme {
                MainScreen(viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleRuStoreIntent(intent)
    }

    private fun handleRuStoreIntent(intent: Intent) {
        if (BuildConfig.RUSTORE_CONSOLE_APP_ID.isBlank()) return
        runCatching {
            RuStorePayClient.instance.getIntentInteractor()
                .proceedIntent(intent, sdkTheme = SdkTheme.DARK)
        }.onFailure { error ->
            android.util.Log.w("TORQMAX", "RuStore payment return intent could not be processed", error)
        }
    }
}


/**
 * Keeps the process responsive during an active OBD session using the connected-device foreground-service type.
 * The service deliberately does not own the transport; MainViewModel remains the
 * single owner of the connection and command lifecycle.
 */
class ConnectionKeepAliveService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Подключение OBD", NotificationManager.IMPORTANCE_LOW)
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("TORQMAX OBD")
            .setContentText("Связь с диагностическим адаптером активна")
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        val powerManager = getSystemService(PowerManager::class.java)
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "$packageName:ObdSession").apply {
            setReferenceCounted(false)
            acquire(12 * 60 * 60 * 1000L)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "obd_connection"
        private const val NOTIFICATION_ID = 3271
    }
}
