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
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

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
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                runCatching { context.unregisterReceiver(this) }
                if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                    if (cont.isActive) cont.resume(Unit)
                } else if (cont.isActive) {
                    cont.resumeWithException(SecurityException("USB permission denied"))
                }
            }
        }

        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(ACTION).setPackage(context.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.requestPermission(device, pendingIntent)
        cont.invokeOnCancellation { runCatching { context.unregisterReceiver(receiver) } }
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

    override suspend fun sendCommand(cmd: String): String = withContext(Dispatchers.IO) {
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
            val startedAt = System.currentTimeMillis()

            while (System.currentTimeMillis() - startedAt < READ_TIMEOUT_MS) {
                val count = currentPort.read(buffer, READ_CHUNK_TIMEOUT_MS)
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
        } catch (error: Throwable) {
            disconnectInternal()
            throw error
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
