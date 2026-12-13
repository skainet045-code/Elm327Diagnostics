package com.example.elmdiag.data

import android.annotation.SuppressLint
import android.Manifest
import android.content.pm.PackageManager
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import com.example.elmdiag.domain.ElmTransport
import com.example.elmdiag.domain.ElmCommandEncoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import java.net.SocketTimeoutException
import java.io.IOException
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * BLE UART transport supporting Nordic UART, common ELM327 FFF0/FFE0 profiles,
 * and property-based discovery for adapters with undocumented UUIDs.
 */
@SuppressLint("MissingPermission")
class BluetoothBleTransport(
    private val context: Context,
    private val device: BluetoothDevice,
    private val serviceUuid: UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E"),
    private val writeUuid: UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E"),
    private val notifyUuid: UUID = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E")
) : ElmTransport {
    @Volatile private var gatt: BluetoothGatt? = null
    @Volatile private var writer: BluetoothGattCharacteristic? = null
    @Volatile private var notifier: BluetoothGattCharacteristic? = null
    @Volatile private var negotiatedMtu: Int = BleMtuPolicy.DEFAULT_MTU
    private val commandMutex = Mutex()

    private companion object {
        const val CONNECT_TIMEOUT_MILLIS = 20_000L
    }
    private val responseLock = Object()
    private val response = StringBuilder()
    @Volatile private var promptReceived = false
    private var writeFailure: String? = null

    private fun requireConnectPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            throw SecurityException("Bluetooth connect permission is required")
        }
    }

    private fun enableNotifications(
        activeGatt: BluetoothGatt,
        rx: BluetoothGattCharacteristic,
        continuation: CancellableContinuation<Unit>
    ) {
        if (gatt !== activeGatt || !continuation.isActive) return
        val cccd = rx.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"))
        if (cccd == null) {
            continuation.resumeWithException(IllegalStateException("BLE notification descriptor missing"))
            return
        }
        val enableValue = when {
            rx.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0 ->
                BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            rx.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0 ->
                BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
            else -> {
                continuation.resumeWithException(IllegalStateException("BLE response characteristic cannot notify or indicate"))
                return
            }
        }
        if (!activeGatt.setCharacteristicNotification(rx, true)) {
            continuation.resumeWithException(IllegalStateException("Could not enable BLE notifications locally"))
            return
        }
        val queued = if (Build.VERSION.SDK_INT >= 33) {
            activeGatt.writeDescriptor(cccd, enableValue) == BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            cccd.value = enableValue
            @Suppress("DEPRECATION")
            activeGatt.writeDescriptor(cccd)
        }
        if (!queued && continuation.isActive) {
            continuation.resumeWithException(IllegalStateException("Could not enable BLE notifications on adapter"))
        }
    }

    override suspend fun connect() = withContext(Dispatchers.IO) {
        requireConnectPermission()
        disconnect()
        try {
            // Bound GATT connection and service discovery for adapters that never callback.
            withTimeout(CONNECT_TIMEOUT_MILLIS) {
                suspendCancellableCoroutine<Unit> { continuation ->
            val callback = object : BluetoothGattCallback() {
                override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                    // A delayed callback from a previous connection must not mutate
                    // the state of a newer GATT session owned by this transport.
                    if (gatt !== g) {
                        runCatching { g.close() }
                        return
                    }
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        if (gatt === g) {
                            writer = null
                            notifier = null
                            gatt = null
                        }
                        synchronized(responseLock) { responseLock.notifyAll() }
                        runCatching { g.close() }
                        if (continuation.isActive) {
                            continuation.resumeWithException(
                                IllegalStateException("BLE connection failed with GATT status $status")
                            )
                        }
                        return
                    }
                    when (newState) {
                        BluetoothProfile.STATE_CONNECTED -> {
                            // Once setup has completed, later state callbacks must not
                            // restart service discovery on an established connection.
                            if (continuation.isActive && !g.discoverServices()) {
                                continuation.resumeWithException(
                                    IllegalStateException("Could not start BLE service discovery")
                                )
                            }
                        }
                        BluetoothProfile.STATE_DISCONNECTED -> {
                            writer = null
                            notifier = null
                            gatt = null
                            synchronized(responseLock) { responseLock.notifyAll() }
                            runCatching { g.close() }
                            if (continuation.isActive) {
                                continuation.resumeWithException(
                                    IllegalStateException("BLE adapter disconnected during setup")
                                )
                            }
                        }
                    }
                }

                override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                    if (gatt !== g) {
                        runCatching { g.close() }
                        return
                    }
                    if (!continuation.isActive) return
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        if (continuation.isActive) {
                            continuation.resumeWithException(
                                IllegalStateException("BLE service discovery failed: $status")
                            )
                        }
                        return
                    }
                    val discovered = g.services.orEmpty().flatMap { service ->
                        service.characteristics.orEmpty().map { characteristic ->
                            BleGattCharacteristicDescriptor(
                                serviceUuid = service.uuid,
                                characteristicUuid = characteristic.uuid,
                                properties = characteristic.properties
                            )
                        }
                    }
                    val profile = BleGattProfileSelector.select(
                        discovered,
                        preferredServiceUuid = serviceUuid,
                        preferredWriteUuid = writeUuid,
                        preferredNotifyUuid = notifyUuid
                    )
                    if (profile == null) {
                        if (continuation.isActive) {
                            continuation.resumeWithException(
                                IllegalStateException("No BLE UART profile found: need a Notify/Indicate characteristic and a Write/WriteWithoutResponse characteristic")
                            )
                        }
                        return
                    }
                    val service = g.getService(profile.serviceUuid)
                    val tx = service?.getCharacteristic(profile.writeUuid)
                    val rx = service?.getCharacteristic(profile.notifyUuid)
                    if (tx == null || rx == null) {
                        if (continuation.isActive) {
                            continuation.resumeWithException(
                                IllegalStateException("Selected BLE UART characteristics disappeared during discovery")
                            )
                        }
                        return
                    }
                    writer = tx
                    notifier = rx
                    negotiatedMtu = BleMtuPolicy.DEFAULT_MTU
                    // MTU negotiation is asynchronous. Enable notifications only after the
                    // callback (or immediately fall back if the platform rejects the request).
                    if (g.requestMtu(BleMtuPolicy.REQUESTED_MTU)) return
                    enableNotifications(g, rx, continuation)
                }

                override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
                    if (gatt !== g) return
                    negotiatedMtu = BleMtuPolicy.effectiveMtu(
                        requestAccepted = true,
                        callbackSucceeded = status == BluetoothGatt.GATT_SUCCESS,
                        negotiatedMtu = mtu
                    )
                    val rx = notifier ?: return
                    enableNotifications(g, rx, continuation)
                }

                override fun onDescriptorWrite(
                    g: BluetoothGatt,
                    descriptor: BluetoothGattDescriptor,
                    status: Int
                ) {
                    if (gatt !== g) {
                        runCatching { g.close() }
                        return
                    }
                    if (descriptor.uuid != UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")) return
                    if (!continuation.isActive) return
                    if (status == BluetoothGatt.GATT_SUCCESS) {
                        continuation.resume(Unit)
                    } else {
                        continuation.resumeWithException(
                            IllegalStateException("BLE notification setup failed: $status")
                        )
                    }
                }

                override fun onCharacteristicWrite(
                    g: BluetoothGatt,
                    characteristic: BluetoothGattCharacteristic,
                    status: Int
                ) {
                    if (gatt !== g) return
                    if (characteristic.uuid != writer?.uuid || status == BluetoothGatt.GATT_SUCCESS) return
                    synchronized(responseLock) {
                        writeFailure = "BLE command write failed: GATT status $status"
                        responseLock.notifyAll()
                    }
                }

                private fun appendNotification(source: BluetoothGatt, bytes: ByteArray) {
                    synchronized(responseLock) {
                        // A callback from a GATT instance that has already been replaced
                        // must never contribute bytes to the active command response.
                        if (gatt !== source) return
                        bytes.toString(Charsets.US_ASCII).forEach { char ->
                            if (char == '>') promptReceived = true else response.append(char)
                        }
                        responseLock.notifyAll()
                    }
                }

                @Suppress("DEPRECATION")
                override fun onCharacteristicChanged(
                    g: BluetoothGatt,
                    characteristic: BluetoothGattCharacteristic
                ) {
                    if (characteristic.uuid != notifier?.uuid) return
                    characteristic.value?.let { appendNotification(g, it) }
                }

                override fun onCharacteristicChanged(
                    g: BluetoothGatt,
                    characteristic: BluetoothGattCharacteristic,
                    value: ByteArray
                ) {
                    if (characteristic.uuid != notifier?.uuid) return
                    appendNotification(g, value)
                }
            }

            val created = device.connectGatt(
                context,
                false,
                callback,
                BluetoothDevice.TRANSPORT_LE
            )
            val activeGatt = checkNotNull(created) {
                "Android could not create a BLE GATT connection"
            }
            gatt = activeGatt
            continuation.invokeOnCancellation {
                if (gatt === activeGatt) {
                    writer = null
                    notifier = null
                    gatt = null
                }
                runCatching { activeGatt.disconnect() }
                runCatching { activeGatt.close() }
            }
                }
            }
        } catch (timeout: TimeoutCancellationException) {
            withContext(NonCancellable) { disconnect() }
            throw SocketTimeoutException("BLE connection timed out during GATT discovery; check adapter power and UART profile")
                .also { it.initCause(timeout) }
        } catch (error: Exception) {
            // Service lookup, notification setup, and platform GATT calls can fail
            // after connectGatt has already allocated a native connection.
            withContext(NonCancellable) { disconnect() }
            throw error
        }
    }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        val old = gatt
        gatt = null
        writer = null
        notifier = null
        negotiatedMtu = BleMtuPolicy.DEFAULT_MTU
        synchronized(responseLock) {
            promptReceived = false
            writeFailure = null
            response.setLength(0)
            responseLock.notifyAll()
        }
        runCatching { old?.disconnect() }
        runCatching { old?.close() }
        Unit
    }

    override fun isConnected(): Boolean = gatt != null && writer != null

    override suspend fun sendCommand(cmd: String): String = commandMutex.withLock {
        withContext(Dispatchers.IO) {
            requireConnectPermission()
            require(cmd.isNotBlank()) { "Command must not be blank" }
            val activeGatt = gatt ?: error("BLE adapter is not connected")
            val characteristic = writer ?: error("BLE write characteristic unavailable")
            synchronized(responseLock) {
                response.setLength(0)
                promptReceived = false
                writeFailure = null
            }

            val writeType = when {
                characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE != 0 ->
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0 ->
                    BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                else -> error("BLE command characteristic is not writable")
            }
            val bytes = ElmCommandEncoder.encode(cmd)
            val queued = if (Build.VERSION.SDK_INT >= 33) {
                activeGatt.writeCharacteristic(characteristic, bytes, writeType) == BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                characteristic.writeType = writeType
                @Suppress("DEPRECATION")
                characteristic.value = bytes
                @Suppress("DEPRECATION")
                activeGatt.writeCharacteristic(characteristic)
            }
            check(queued) { "BLE command write could not be queued" }

            val deadline = System.nanoTime() + 8_000_000_000L
            var failure: String? = null
            var result: String? = null
            var disconnected = false
            val coroutineContext = currentCoroutineContext()
            try {
                synchronized(responseLock) {
                    while (!promptReceived && writeFailure == null &&
                        gatt === activeGatt && System.nanoTime() < deadline
                    ) {
                        responseLock.wait(100)
                        // Object.wait is blocking; explicitly observe coroutine cancellation
                        // after each short wait rather than waiting for the full command timeout.
                        coroutineContext.ensureActive()
                    }
                    failure = writeFailure
                    if (promptReceived && failure == null) {
                        result = response.toString()
                    } else {
                        disconnected = gatt !== activeGatt
                        // A late notification after a failed/expired command could otherwise
                        // be mistaken for the next command's response. Retire this GATT.
                        if (gatt === activeGatt) {
                            gatt = null
                            writer = null
                            notifier = null
                        }
                        response.setLength(0)
                        promptReceived = false
                        writeFailure = null
                    }
                }
            } catch (cancelled: CancellationException) {
                synchronized(responseLock) {
                    if (gatt === activeGatt) {
                        gatt = null
                        writer = null
                        notifier = null
                    }
                    response.setLength(0)
                    promptReceived = false
                    writeFailure = null
                    responseLock.notifyAll()
                }
                runCatching { activeGatt.disconnect() }
                runCatching { activeGatt.close() }
                throw cancelled
            }
            if (failure != null || result == null) {
                runCatching { activeGatt.disconnect() }
                runCatching { activeGatt.close() }
                if (failure != null) throw IOException(failure)
                if (disconnected) throw IOException("BLE adapter disconnected during command")
                throw SocketTimeoutException("BLE ELM327 response timed out; connection closed")
            }
            result!!
        }
    }
}
