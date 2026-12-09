package com.example.elmdiag.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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

    LaunchedEffect(state.logs.size) {
        if (state.logs.isNotEmpty()) terminalState.animateScrollToItem(state.logs.lastIndex)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            state = terminalState,
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("ELM327 Diagnostics", style = MaterialTheme.typography.headlineMedium)
                Text(
                    if (state.connected) "Connected • Wi-Fi TCP" else "Not connected",
                    color = if (state.connected) Color(0xFF2EAD65) else MaterialTheme.colorScheme.error
                )
                Text(
                    "Live OBD-II data is informational. Read values only while the vehicle is safely parked.",
                    style = MaterialTheme.typography.bodySmall
                )
                if (state.connected) {
                    Text(
                        "ECU-reported supported PIDs: ${state.supportedPids.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = state.ip,
                    onValueChange = viewModel::updateIp,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Adapter IP address") },
                    singleLine = true,
                    enabled = !state.connected && !state.busy
                )
            }
            item {
                OutlinedTextField(
                    value = state.port,
                    onValueChange = viewModel::updatePort,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("TCP port") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    enabled = !state.connected && !state.busy
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { if (state.connected) viewModel.disconnect() else viewModel.connect() },
                        enabled = !state.busy,
                        modifier = Modifier.weight(1f)
                    ) { Text(if (state.connected) "Disconnect" else "Connect Wi-Fi") }
                    Button(
                        onClick = viewModel::testAtz,
                        enabled = state.connected && !state.busy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Test ATZ") }
                }
                if (state.busy) CircularProgressIndicator()
            }
            item {
                Text("Live dashboard", style = MaterialTheme.typography.titleLarge)
                Text(state.dashboardMessage, style = MaterialTheme.typography.bodySmall)
            }
            if (state.readings.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No sensor readings yet. Connect to a compatible OBD-II ECU; unsupported PIDs remain unavailable rather than being shown as zero.",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(state.readings.values.sortedBy { it.pid }, key = { it.pid }) { reading ->
                    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(reading.name, style = MaterialTheme.typography.titleMedium)
                                Text("PID ${reading.pid}", style = MaterialTheme.typography.labelSmall)
                            }
                            Text(
                                "${"%.1f".format(reading.value)} ${reading.unit}",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Diagnostic trouble codes", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = viewModel::readTroubleCodes, enabled = state.connected && !state.busy) {
                        Text("Read Mode 03")
                    }
                }
                if (state.troubleCodes.isEmpty()) {
                    Text("No codes loaded. This is not confirmation that the vehicle has no faults.", style = MaterialTheme.typography.bodySmall)
                }
            }
            items(state.troubleCodes, key = { it.code }) { trouble ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(trouble.code, style = MaterialTheme.typography.titleMedium)
                        if (trouble.description.isNotBlank()) Text(trouble.description)
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Terminal", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = viewModel::clearLogs) { Text("Clear") }
                }
            }
            if (state.logs.isEmpty()) {
                item { Text("ELM327 command and response log appears here", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                itemsIndexed(state.logs) { _, line ->
                    Text(
                        text = line.text,
                        color = if (line.isCommand) Color(0xFF62D6FF) else Color(0xFFB8E994),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Text("Open source • v0.2.0 • Generic OBD-II coverage", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
