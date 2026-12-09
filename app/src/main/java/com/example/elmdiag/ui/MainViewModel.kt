package com.example.elmdiag.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.elmdiag.data.WifiElmTransport
import com.example.elmdiag.domain.ElmExchange
import com.example.elmdiag.domain.ElmProtocol
import com.example.elmdiag.domain.ElmTransport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TerminalLine(val text: String, val isCommand: Boolean = false)

data class ElmUiState(
    val ip: String = WifiElmTransport.DEFAULT_HOST,
    val port: String = WifiElmTransport.DEFAULT_PORT.toString(),
    val connected: Boolean = false,
    val busy: Boolean = false,
    val logs: List<TerminalLine> = emptyList()
)

class MainViewModel : ViewModel() {
    private val _state = MutableStateFlow(ElmUiState())
    val state: StateFlow<ElmUiState> = _state.asStateFlow()

    private var transport: ElmTransport? = null
    private var protocol: ElmProtocol? = null

    fun updateIp(value: String) = _state.update { it.copy(ip = value) }
    fun updatePort(value: String) = _state.update { it.copy(port = value) }

    fun connect() {
        val current = _state.value
        if (current.busy || current.connected) return
        val portNumber = current.port.toIntOrNull()
        if (current.ip.isBlank() || portNumber == null || portNumber !in 1..65535) {
            log("Invalid IP address or TCP port")
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val newTransport = WifiElmTransport(current.ip.trim(), portNumber)
            try {
                newTransport.connect()
                transport = newTransport
                val newProtocol = ElmProtocol(newTransport)
                protocol = newProtocol
                _state.update { it.copy(connected = true) }
                log("Connected to ${current.ip.trim()}:$portNumber")
                newProtocol.initialize().forEach(::logExchange)
                log("Adapter initialization completed")
            } catch (error: Exception) {
                runCatching { newTransport.disconnect() }
                transport = null
                protocol = null
                _state.update { it.copy(connected = false) }
                log("Connection/initialization failed: ${error.message ?: error::class.simpleName}")
            } finally {
                _state.update { it.copy(busy = false, connected = transport?.isConnected() == true) }
            }
        }
    }

    fun testAtz() {
        if (_state.value.busy) return
        val activeProtocol = protocol
        if (activeProtocol == null) {
            log("Connect to an adapter first")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                logExchange(activeProtocol.testAtz())
            } catch (error: Exception) {
                log("ATZ failed: ${error.message ?: error::class.simpleName}")
                _state.update { it.copy(connected = transport?.isConnected() == true) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    fun disconnect() {
        if (_state.value.busy) return
        viewModelScope.launch {
            val oldTransport = transport
            transport = null
            protocol = null
            try {
                oldTransport?.disconnect()
                log("Disconnected")
            } catch (error: Exception) {
                log("Disconnect error: ${error.message}")
            } finally {
                _state.update { it.copy(connected = false) }
            }
        }
    }

    fun clearLogs() = _state.update { it.copy(logs = emptyList()) }

    private fun logExchange(exchange: ElmExchange) {
        log("> ${exchange.command}", command = true)
        log("< ${exchange.response}")
    }

    private fun log(message: String, command: Boolean = false) {
        _state.update {
            it.copy(logs = (it.logs + TerminalLine(message, command)).takeLast(500))
        }
    }

    override fun onCleared() {
        val oldTransport = transport
        transport = null
        protocol = null
        // Closing a socket is safe even if a command is currently waiting for a response.
        oldTransport?.let { viewModelScope.launch { runCatching { it.disconnect() } } }
        super.onCleared()
    }
}
