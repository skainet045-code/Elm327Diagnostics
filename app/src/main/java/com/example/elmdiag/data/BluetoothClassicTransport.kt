package com.example.elmdiag.data

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import com.example.elmdiag.domain.ElmTransport
import com.example.elmdiag.domain.ElmCommandEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.net.SocketTimeoutException
import java.util.UUID

/** RFCOMM/SPP transport for Bluetooth Classic ELM327 adapters. */
class BluetoothClassicTransport(
    private val device: BluetoothDevice,
    private val readTimeoutMs: Int = 8_000
) : ElmTransport {
    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    @Volatile private var socket: BluetoothSocket? = null
    private val connectionLock = Any()
    private var input: BufferedInputStream? = null
    private var output: BufferedOutputStream? = null

    override suspend fun connect() = withContext(Dispatchers.IO) {
        disconnectInternal()
        // Creating the RFCOMM socket can perform a permission-checked Binder call;
        // keep it off the main thread along with the blocking connect operation.
        val candidate = device.createRfcommSocketToServiceRecord(SPP_UUID)
        try {
            suspendCancellableCoroutine<Unit> { continuation ->
                    // Closing the candidate from the cancellation handler interrupts a
                    // blocking RFCOMM connect instead of leaving it alive in the IO pool.
                    continuation.invokeOnCancellation {
                        synchronized(connectionLock) {
                            if (socket === candidate) {
                                socket = null
                                input = null
                                output = null
                            }
                            runCatching { candidate.close() }
                        }
                    }
                    try {
                        candidate.connect()
                        synchronized(connectionLock) {
                            if (!continuation.isActive) {
                                runCatching { candidate.close() }
                                return@suspendCancellableCoroutine
                            }
                            socket = candidate
                            input = BufferedInputStream(candidate.inputStream)
                            output = BufferedOutputStream(candidate.outputStream)
                        }
                        continuation.resume(Unit)
                    } catch (error: Throwable) {
                        runCatching { candidate.close() }
                        if (continuation.isActive) continuation.resumeWithException(error)
                    }
                }
        } catch (error: Throwable) {
            synchronized(connectionLock) {
                if (socket === candidate) {
                    socket = null
                    input = null
                    output = null
                }
                runCatching { candidate.close() }
            }
            throw error
        }
    }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        disconnectInternal()
    }

    override fun isConnected(): Boolean = socket?.isConnected == true

    override suspend fun sendCommand(cmd: String): String = withContext(Dispatchers.IO) {
        require(cmd.isNotBlank()) { "Command must not be empty" }
        check(isConnected()) { "Bluetooth Classic adapter is not connected" }

        val writer = output ?: error("Output stream unavailable")
        val reader = input ?: error("Input stream unavailable")

        try {
            writer.write(ElmCommandEncoder.encode(cmd))
            writer.flush()

            val response = StringBuilder()
            val startedAt = System.currentTimeMillis()
            val coroutineContext = currentCoroutineContext()
            while (System.currentTimeMillis() - startedAt < readTimeoutMs) {
                coroutineContext.ensureActive()
                if (reader.available() == 0) {
                    Thread.sleep(15)
                    coroutineContext.ensureActive()
                    continue
                }

                val next = reader.read()
                if (next < 0) error("Bluetooth adapter disconnected")
                if (next.toChar() == '>') return@withContext response.toString()
                response.append(next.toChar())
            }

            throw SocketTimeoutException("Timed out waiting for ELM327 prompt (>)")
        } catch (error: Throwable) {
            // A failed command leaves the RFCOMM stream state uncertain. Close it so
            // the caller cannot mistake a half-dead socket for a usable connection.
            disconnectInternal()
            throw error
        }
    }

    private fun disconnectInternal() {
        synchronized(connectionLock) {
            val oldSocket = socket
            socket = null
            input = null
            output = null
            runCatching { oldSocket?.close() }
        }
    }
}
