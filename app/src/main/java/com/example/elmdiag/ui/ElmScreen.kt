package com.example.elmdiag.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun ElmScreen(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsState()
    val terminalState = rememberLazyListState()
    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LaunchedEffect(state.logs.size) {
        if (state.logs.isNotEmpty()) terminalState.animateScrollToItem(state.logs.lastIndex)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("ELM327 Diagnostics", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                if (state.connected) "Connected" else "Not connected",
                color = if (state.connected) Color(0xFF2EAD65) else MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                val permissions = if (Build.VERSION.SDK_INT >= 31) {
                    arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
                } else {
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                }
                bluetoothPermissionLauncher.launch(permissions)
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Grant Bluetooth permissions")
            }
            Text(
                "Bluetooth Classic uses SPP; BLE currently supports Nordic UART service UUIDs.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = state.ip,
                onValueChange = viewModel::updateIp,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Adapter IP address") },
                singleLine = true,
                enabled = !state.connected && !state.busy
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.port,
                onValueChange = viewModel::updatePort,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("TCP port") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = !state.connected && !state.busy
            )
            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { if (state.connected) viewModel.disconnect() else viewModel.connect() },
                    enabled = !state.busy,
                    modifier = Modifier.weight(1f)
                ) { Text(if (state.connected) "Disconnect" else "Connect (Wi-Fi)") }
                Button(
                    onClick = viewModel::testAtz,
                    enabled = state.connected && !state.busy,
                    modifier = Modifier.weight(1f)
                ) { Text("Test (ATZ)") }
            }

            if (state.busy) {
                Spacer(Modifier.height(8.dp))
                CircularProgressIndicator()
            }

            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Terminal", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = viewModel::clearLogs) { Text("Clear") }
            }
            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF101820))
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    state = terminalState,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (state.logs.isEmpty()) item {
                        Text("ELM327 command and response log appears here", color = Color.LightGray)
                    }
                    itemsIndexed(state.logs) { _, line ->
                        Text(
                            text = line.text,
                            color = if (line.isCommand) Color(0xFF62D6FF) else Color(0xFFB8E994),
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Open source • v0.2.0", style = MaterialTheme.typography.labelSmall)
        }
    }
}
