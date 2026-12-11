package com.example.elmdiag.data

import com.example.elmdiag.domain.ElmTransport
import com.example.elmdiag.domain.ElmCommandEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException

class WifiElmTransport(
    private val host: String = DEFAULT_HOST,
    private val port: Int = DEFAULT_PORT,
    private val connectTimeoutMs: Int = 5_000,
    private val readTimeoutMs: Int = 8_000
) : ElmTransport {

    companion object {
        const val DEFAULT_HOST = "192.168.0.10"
        const val DEFAULT_PORT = 35000
        private const val PROMPT = '>'
    }

    @Volatile private var socket: Socket? = null
    private var input: BufferedInputStream? = null
    private var output: BufferedOutputStream? = null

    override suspend fun connect() = withContext(Dispatchers.IO) {
        require(host.isNotBlank()) { "IP address must not be empty" }
        require(port in 1..65535) { "Port must be between 1 and 65535" }
        disconnectInternal()

        val candidate = Socket()
        try {
            candidate.connect(InetSocketAddress(host, port), connectTimeoutMs)
            currentCoroutineContext().ensureActive()
            // Short socket reads let coroutine cancellation be observed promptly.
            candidate.soTimeout = minOf(readTimeoutMs, 100)
            candidate.tcpNoDelay = true
            input = BufferedInputStream(candidate.getInputStream())
            output = BufferedOutputStream(candidate.getOutputStream())
            socket = candidate
        } catch (error: Exception) {
            runCatching { candidate.close() }
            throw error
        }
    }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        disconnectInternal()
    }

    override fun isConnected(): Boolean {
        val current = socket
        return current != null && current.isConnected && !current.isClosed
    }

    override suspend fun sendCommand(cmd: String): String = withContext(Dispatchers.IO) {
        require(cmd.isNotBlank()) { "Command must not be empty" }
        check(isConnected()) { "ELM327 is not connected" }

        val writer = output ?: error("Output stream is unavailable")
        val reader = input ?: error("Input stream is unavailable")

        try {
            writer.write(ElmCommandEncoder.encode(cmd))
            writer.flush()

            val response = StringBuilder()
            val coroutineContext = currentCoroutineContext()
            val deadline = System.nanoTime() + readTimeoutMs * 1_000_000L
            while (true) {
                coroutineContext.ensureActive()
                val next = try {
                    reader.read()
                } catch (timeout: SocketTimeoutException) {
                    coroutineContext.ensureActive()
                    if (System.nanoTime() >= deadline) {
                        throw SocketTimeoutException("Timed out waiting for ELM327 prompt (>). Check adapter IP, port and Wi-Fi connection.")
                    }
                    continue
                }
                if (next == -1) error("ELM327 closed the connection")
                val char = next.toChar()
                if (char == PROMPT) break
                response.append(char)
            }
            response.toString()
        } catch (error: SocketTimeoutException) {
            disconnectInternal()
            throw SocketTimeoutException("Timed out waiting for ELM327 prompt (>). Check adapter IP, port and Wi-Fi connection.")
        } catch (error: Exception) {
            disconnectInternal()
            throw error
        }
    }

    private fun disconnectInternal() {
        val oldSocket = socket
        socket = null
        input = null
        output = null
        runCatching { oldSocket?.close() }
    }
}
