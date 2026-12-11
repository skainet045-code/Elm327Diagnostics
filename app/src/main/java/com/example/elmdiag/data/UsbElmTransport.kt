package com.example.elmdiag.data

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.*
import android.hardware.usb.*
import android.os.Build
import com.example.elmdiag.domain.ElmTransport
import com.example.elmdiag.domain.ElmCommandEncoder
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import java.util.concurrent.atomic.AtomicBoolean

/** USB serial transport for CH340, FTDI and CP210x adapters. */
class UsbElmTransport(
    private val context: Context,
    private val selectedDevice: UsbDevice? = null,
    private val baudRate: Int = 38400
) : ElmTransport {
    companion object {
        private const val ACTION = "com.example.elmdiag.USB_PERMISSION"
        private const val WRITE_TIMEOUT_MS = 2_000
        private const val READ_TIMEOUT_MS = 8_000
        private const val READ_CHUNK_TIMEOUT_MS = 250
    }

    private val manager = context.getSystemService(Context.USB_SERVICE) as UsbManager

    @Volatile private var port: UsbSerialPort? = null
    @Volatile private var connection: UsbDeviceConnection? = null
    private val commandMutex = Mutex()

    override suspend fun connect() = withContext(Dispatchers.IO) {
        disconnectInternal()

        val driver = UsbSerialProber.getDefaultProber().findAllDrivers(manager)
            .firstOrNull { selectedDevice == null || it.device.deviceId == selectedDevice.deviceId }
            ?: error("No supported USB serial adapter found")

        if (!manager.hasPermission(driver.device)) requestPermission(driver.device)

        val opened = manager.openDevice(driver.device) ?: error("Could not open USB adapter")
        try {
            val serialPort = driver.ports.firstOrNull() ?: error("USB serial port unavailable")
            serialPort.open(opened)
            serialPort.setParameters(
                baudRate,
                8,
                UsbSerialPort.STOPBITS_1,
                UsbSerialPort.PARITY_NONE
            )
            connection = opened
            port = serialPort
        } catch (error: Throwable) {
            runCatching { opened.close() }
            throw error
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private suspend fun requestPermission(device: UsbDevice) = suspendCancellableCoroutine { cont ->
        val filter = IntentFilter(ACTION)
        val receiverRegistered = AtomicBoolean(false)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                unregisterReceiver()
                if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                    if (cont.isActive) cont.resume(Unit)
                } else if (cont.isActive) {
                    cont.resumeWithException(SecurityException("USB permission denied"))
                }
            }

            private fun unregisterReceiver() {
                if (receiverRegistered.compareAndSet(true, false)) {
                    runCatching { context.unregisterReceiver(this) }
                }
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(receiver, filter)
            }
            receiverRegistered.set(true)
            cont.invokeOnCancellation {
                if (receiverRegistered.compareAndSet(true, false)) {
                    runCatching { context.unregisterReceiver(receiver) }
                }
            }

            // A device-specific request code prevents simultaneous permission
            // requests from reusing the same PendingIntent token.
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                device.deviceId,
                Intent(ACTION).setPackage(context.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            manager.requestPermission(device, pendingIntent)
        } catch (error: Exception) {
            if (receiverRegistered.compareAndSet(true, false)) {
                runCatching { context.unregisterReceiver(receiver) }
            }
            if (cont.isActive) cont.resumeWithException(error)
        }
    }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        disconnectInternal()
    }

    override fun isConnected(): Boolean {
        val currentPort = port ?: return false
        val currentConnection = connection ?: return false
        return runCatching { currentConnection.fileDescriptor >= 0 && currentPort.isOpen }
            .getOrDefault(false)
    }

    override suspend fun sendCommand(cmd: String): String = commandMutex.withLock {
        withContext(Dispatchers.IO) {
            require(cmd.isNotBlank()) { "Command must not be empty" }
            check(isConnected()) { "USB ELM327 adapter is not connected" }

            val currentPort = port ?: error("USB serial port unavailable")
            try {
                currentPort.write(
                    ElmCommandEncoder.encode(cmd),
                    WRITE_TIMEOUT_MS
                )

                val buffer = ByteArray(256)
                val response = StringBuilder()
                val startedAt = System.nanoTime()
                val coroutineContext = currentCoroutineContext()

                while (System.nanoTime() - startedAt < READ_TIMEOUT_MS * 1_000_000L) {
                    val count = currentPort.read(buffer, READ_CHUNK_TIMEOUT_MS)
                    coroutineContext.ensureActive()
                    if (count <= 0) continue

                    val chunk = String(buffer, 0, count, Charsets.US_ASCII)
                    val promptIndex = chunk.indexOf('>')
                    if (promptIndex >= 0) {
                        response.append(chunk.substring(0, promptIndex))
                        return@withContext response.toString()
                    }
                    response.append(chunk)
                }

                throw java.net.SocketTimeoutException(
                    "Timed out waiting for ELM327 prompt (>) over USB"
                )
            } catch (error: Exception) {
                // A cancelled or failed read can leave a partial response in the
                // serial stream. Retire the connection rather than leak it into
                // the next AT command.
                disconnectInternal()
                throw error
            }
        }
    }

    private fun disconnectInternal() {
        val oldPort = port
        val oldConnection = connection
        port = null
        connection = null
        runCatching { oldPort?.close() }
        runCatching { oldConnection?.close() }
    }
}
