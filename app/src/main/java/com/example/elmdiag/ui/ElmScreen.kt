package com.example.elmdiag.ui

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Handler
import android.os.Looper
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.elmdiag.data.BluetoothBleTransport
import com.example.elmdiag.data.BluetoothClassicTransport
import com.example.elmdiag.data.UsbElmTransport
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class TransportChoice(val title: String) {
    WIFI("Wi-Fi"), CLASSIC("Bluetooth Classic"), BLE("Bluetooth LE"), USB("USB")
}

@Composable
fun ElmScreen(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val terminalState = rememberLazyListState()
    var selectedTransport by remember { mutableStateOf(TransportChoice.WIFI) }
    var selectedBluetooth by remember { mutableStateOf<BluetoothDevice?>(null) }
    var selectedUsb by remember { mutableStateOf<UsbDevice?>(null) }
    var scanActive by remember { mutableStateOf(false) }
    var deviceMessage by remember { mutableStateOf("") }
    val classicDevices = remember { mutableStateListOf<BluetoothDevice>() }
    val bleDevices = remember { mutableStateListOf<BluetoothDevice>() }
    val usbManager = remember(context) { context.getSystemService(Context.USB_SERVICE) as UsbManager }
    val bluetoothAdapter = remember(context) {
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    }
    val activeScanner = remember { mutableStateOf<BluetoothLeScanner?>(null) }
    val activeScanCallback = remember { mutableStateOf<ScanCallback?>(null) }

    fun stopBleScan() {
        val scanner = activeScanner.value
        val callback = activeScanCallback.value
        if (scanner != null && callback != null) {
            runCatching { scanner.stopScan(callback) }
        }
        activeScanner.value = null
        activeScanCallback.value = null
        scanActive = false
    }

    fun loadClassicDevices() {
        try {
            classicDevices.clear()
            classicDevices.addAll(bluetoothAdapter?.bondedDevices?.toList().orEmpty())
            selectedBluetooth = classicDevices.firstOrNull()
            deviceMessage = if (classicDevices.isEmpty()) {
                "No paired Bluetooth devices. Pair your ELM327 in Android Bluetooth settings first."
            } else {
                "Select a paired adapter."
            }
        } catch (error: SecurityException) {
            deviceMessage = "Bluetooth permission is required to list paired devices."
        }
    }

    fun startBleScan() {
        val scanner = bluetoothAdapter?.bluetoothLeScanner
        if (scanner == null) {
            deviceMessage = "Bluetooth LE scanning is unavailable on this device."
            return
        }
        bleDevices.clear()
        selectedBluetooth = null
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                Handler(Looper.getMainLooper()).post {
                    val device = result.device
                    if (bleDevices.none { it.address == device.address }) {
                        bleDevices.add(device)
                        if (selectedBluetooth == null) selectedBluetooth = device
                    }
                }
            }

            override fun onScanFailed(errorCode: Int) {
                Handler(Looper.getMainLooper()).post {
                    deviceMessage = "BLE scan failed (code $errorCode)."
                    scanActive = false
                }
            }
        }
        try {
            scanner.startScan(callback)
            activeScanner.value = scanner
            activeScanCallback.value = callback
            scanActive = true
            deviceMessage = "Scanning for BLE adapters for 12 seconds…"
            scope.launch {
                delay(12_000)
                if (activeScanCallback.value === callback) {
                    stopBleScan()
                    deviceMessage = if (bleDevices.isEmpty()) {
                        "No BLE devices found. This app currently supports BLE adapters exposing Nordic UART Service."
                    } else {
                        "Scan complete. Select your adapter."
                    }
                }
            }
        } catch (error: SecurityException) {
            deviceMessage = "Bluetooth scan permission was denied."
        } catch (error: Exception) {
            deviceMessage = "Could not start BLE scan: ${error.message}"
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            when (selectedTransport) {
                TransportChoice.CLASSIC -> loadClassicDevices()
                TransportChoice.BLE -> startBleScan()
                else -> Unit
            }
        } else {
            deviceMessage = "Permission denied. Enable the required permission in Android settings to use this transport."
        }
    }

    fun requestTransportAccess() {
        val required = when {
            Build.VERSION.SDK_INT >= 31 && selectedTransport == TransportChoice.CLASSIC ->
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT)
            Build.VERSION.SDK_INT >= 31 && selectedTransport == TransportChoice.BLE ->
                arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
            Build.VERSION.SDK_INT < 31 && selectedTransport == TransportChoice.BLE ->
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
            else -> emptyArray()
        }
        val missing = required.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        } else {
            when (selectedTransport) {
                TransportChoice.CLASSIC -> loadClassicDevices()
                TransportChoice.BLE -> startBleScan()
                else -> Unit
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopBleScan() }
    }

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
                    if (state.connected) "Connected" else "Not connected",
                    color = if (state.connected) Color(0xFF2EAD65) else MaterialTheme.colorScheme.error
                )
                Text(
                    "Generic OBD-II readings are informational. Diagnose only while safely parked.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            item {
                Text("Connection type", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TransportChoice.entries.forEach { choice ->
                        FilterChip(
                            selected = selectedTransport == choice,
                            onClick = {
                                if (!state.connected && !state.busy) {
                                    stopBleScan()
                                    selectedTransport = choice
                                    deviceMessage = ""
                                    selectedBluetooth = null
                                    selectedUsb = null
                                }
                            },
                            label = { Text(choice.title) },
                            enabled = !state.connected && !state.busy
                        )
                    }
                }
            }
            if (selectedTransport == TransportChoice.WIFI) {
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
            }
            if (selectedTransport == TransportChoice.CLASSIC) {
                item {
                    Text("Bluetooth Classic uses SPP/RFCOMM. Pair the adapter in Android settings first.")
                    Button(onClick = ::requestTransportAccess, enabled = !state.connected && !state.busy) {
                        Text("Load paired devices")
                    }
                }
                items(classicDevices, key = { it.address }) { device ->
                    val label = try { device.name ?: device.address } catch (_: SecurityException) { device.address }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                        RadioButton(selected = selectedBluetooth?.address == device.address, onClick = { selectedBluetooth = device })
                        Column {
                            Text(label)
                            Text(device.address, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (selectedTransport == TransportChoice.BLE) {
                item {
                    Text("BLE currently supports adapters exposing the Nordic UART Service (NUS) profile.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = ::requestTransportAccess, enabled = !scanActive && !state.connected && !state.busy) {
                            Text("Scan BLE devices")
                        }
                        if (scanActive) {
                            TextButton(onClick = ::stopBleScan) { Text("Stop scan") }
                        }
                    }
                }
                items(bleDevices, key = { it.address }) { device ->
                    val label = try { device.name ?: device.address } catch (_: SecurityException) { device.address }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        RadioButton(selected = selectedBluetooth?.address == device.address, onClick = { selectedBluetooth = device })
                        Column {
                            Text(label)
                            Text(device.address, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (selectedTransport == TransportChoice.USB) {
                item {
                    Text("Connect a USB host-compatible serial adapter. Permission is requested when connecting.")
                    Button(
                        onClick = {
                            selectedUsb = null
                            val devices = usbManager.deviceList.values.toList()
                            selectedUsb = devices.firstOrNull()
                            deviceMessage = if (devices.isEmpty()) "No USB devices attached." else "Select a USB serial adapter."
                        },
                        enabled = !state.connected && !state.busy
                    ) { Text("Refresh USB devices") }
                }
                items(usbManager.deviceList.values.toList(), key = { it.deviceId }) { device ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        RadioButton(selected = selectedUsb?.deviceId == device.deviceId, onClick = { selectedUsb = device })
                        Column {
                            Text(device.productName ?: "USB device ${device.deviceId}")
                            Text("VID ${device.vendorId} • PID ${device.productId}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (deviceMessage.isNotBlank()) {
                item { Text(deviceMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            when (selectedTransport) {
                                TransportChoice.WIFI -> viewModel.connect()
                                TransportChoice.CLASSIC -> {
                                    val device = selectedBluetooth
                                    if (device == null) deviceMessage = "Select a paired Bluetooth adapter."
                                    else viewModel.connectWithTransport(
                                        BluetoothClassicTransport(device),
                                        "Bluetooth Classic ${device.address}"
                                    )
                                }
                                TransportChoice.BLE -> {
                                    val device = selectedBluetooth
                                    if (device == null) deviceMessage = "Scan and select a BLE adapter first."
                                    else viewModel.connectWithTransport(
                                        BluetoothBleTransport(context, device),
                                        "Bluetooth LE ${device.address}"
                                    )
                                }
                                TransportChoice.USB -> {
                                    val device = selectedUsb
                                    if (device == null) deviceMessage = "Refresh USB devices and select an adapter first."
                                    else viewModel.connectWithTransport(
                                        UsbElmTransport(context, device),
                                        "USB serial"
                                    )
                                }
                            }
                        },
                        enabled = !state.busy && !state.connected,
                        modifier = Modifier.weight(1f)
                    ) { Text("Connect") }
                    Button(
                        onClick = viewModel::disconnect,
                        enabled = state.connected && !state.busy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Disconnect") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = viewModel::testAtz, enabled = state.connected && !state.busy) { Text("Test ATZ") }
                    TextButton(onClick = viewModel::readTroubleCodes, enabled = state.connected && !state.busy) { Text("Stored DTCs") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = viewModel::readPendingTroubleCodes, enabled = state.connected && !state.busy) { Text("Pending (07)") }
                    TextButton(onClick = viewModel::readPermanentTroubleCodes, enabled = state.connected && !state.busy) { Text("Permanent (0A)") }
                }
                if (state.busy) CircularProgressIndicator()
            }
            item {
                Text("Live dashboard", style = MaterialTheme.typography.titleLarge)
                Text(state.dashboardMessage, style = MaterialTheme.typography.bodySmall)
                if (state.connected) {
                    Text("ECU-reported supported PIDs: ${state.supportedPids.size}", style = MaterialTheme.typography.labelSmall)
                }
            }
            if (state.readings.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No sensor readings yet. Unsupported PIDs are not displayed as zero. Generic OBD-II coverage depends on the vehicle ECU.",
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
                            Text("${"%.1f".format(reading.value)} ${reading.unit}", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
            item {
                Text("Diagnostic trouble codes", style = MaterialTheme.typography.titleLarge)
                if (state.troubleCodes.isEmpty()) {
                    Text("No codes loaded. This does not confirm that the vehicle has no faults.", style = MaterialTheme.typography.bodySmall)
                }
            }
            items(state.troubleCodes, key = { "${it.mode}-${it.code}" }) { trouble ->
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
                Text("Open source • Generic OBD-II • v0.2.0", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
