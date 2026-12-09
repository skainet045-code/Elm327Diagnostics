package com.example.elmdiag.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.elmdiag.data.WifiElmTransport
import com.example.elmdiag.domain.ElmExchange
import com.example.elmdiag.domain.ElmProtocol
import com.example.elmdiag.domain.ElmTransport
import com.example.elmdiag.domain.ObdParser
import com.example.elmdiag.domain.ObdReading
import com.example.elmdiag.domain.PidDefinition
import com.example.elmdiag.domain.TroubleCode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    val logs: List<TerminalLine> = emptyList(),
    val readings: Map<String, ObdReading> = emptyMap(),
    val troubleCodes: List<TroubleCode> = emptyList(),
    val dashboardMessage: String = "Connect to an OBD-II adapter to read live data"
)

class MainViewModel : ViewModel() {
    private val _state = MutableStateFlow(ElmUiState())
    val state: StateFlow<ElmUiState> = _state.asStateFlow()

    private var transport: ElmTransport? = null
    private var protocol: ElmProtocol? = null
    private var catalog: List<PidDefinition> = emptyList()
    private var pollingJob: Job? = null

    fun setPidCatalog(definitions: List<PidDefinition>) {
        catalog = definitions
        log("PID catalog loaded: ${definitions.size} definitions")
    }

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
            _state.update { it.copy(busy = true, dashboardMessage = "Connecting…") }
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
                _state.update { it.copy(dashboardMessage = "Reading supported live parameters") }
                startPolling()
            } catch (error: Exception) {
                runCatching { newTransport.disconnect() }
                transport = null
                protocol = null
                _state.update { it.copy(connected = false, dashboardMessage = "Connection failed") }
                log("Connection/initialization failed: ${error.message ?: error::class.simpleName}")
            } finally {
                _state.update { it.copy(busy = false, connected = transport?.isConnected() == true) }
            }
        }
    }

    private fun startPolling() {
        pollingJob?.cancel()
        val activeProtocol = protocol ?: return
        val definitions = catalog
        if (definitions.isEmpty()) {
            _state.update { it.copy(dashboardMessage = "PID catalog unavailable; check app assets") }
            return
        }
        val parser = ObdParser(definitions)
        pollingJob = viewModelScope.launch {
            while (transport?.isConnected() == true) {
                for (definition in definitions) {
                    if (transport?.isConnected() != true) break
                    try {
                        val exchange = activeProtocol.execute("01${definition.pid}")
                        logExchange(exchange)
                        val parsed = parser.parseMode01("41${definition.pid}${exchange.response}")
                        parsed.forEach { reading ->
                            _state.update { old ->
                                old.copy(readings = old.readings + (reading.pid to reading))
                            }
                        }
                    } catch (error: Exception) {
                        log("PID ${definition.pid} unavailable: ${error.message ?: error::class.simpleName}")
                    }
                    delay(150)
                }
                delay(1_000)
            }
            _state.update { it.copy(connected = transport?.isConnected() == true) }
        }
    }

    fun readTroubleCodes() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Connect to an adapter before reading DTCs")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                val exchange = activeProtocol.execute("03")
                logExchange(exchange)
                val codes = ObdParser(catalog).parseMode03("43${exchange.response}")
                _state.update {
                    it.copy(
                        troubleCodes = codes,
                        dashboardMessage = if (codes.isEmpty()) "No stored generic DTCs reported by ECU" else "${codes.size} trouble code(s) reported"
                    )
                }
            } catch (error: Exception) {
                log("DTC read failed: ${error.message ?: error::class.simpleName}")
            } finally {
                _state.update { it.copy(busy = false) }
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
        pollingJob?.cancel()
        pollingJob = null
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
                _state.update {
                    it.copy(connected = false, readings = emptyMap(), dashboardMessage = "Adapter disconnected")
                }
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
        pollingJob?.cancel()
        val oldTransport = transport
        transport = null
        protocol = null
        oldTransport?.let { viewModelScope.launch { runCatching { it.disconnect() } } }
        super.onCleared()
    }
}
