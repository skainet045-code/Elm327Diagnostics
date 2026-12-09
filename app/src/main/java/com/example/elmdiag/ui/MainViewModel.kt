package com.example.elmdiag.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.elmdiag.data.WifiElmTransport
import com.example.elmdiag.data.SessionStore
import com.example.elmdiag.data.VehicleProfile
import com.example.elmdiag.data.RecordedSession
import com.example.elmdiag.data.SessionSample
import com.example.elmdiag.data.SessionCsvExporter
import com.example.elmdiag.data.SessionReport
import com.example.elmdiag.data.SessionReportExporter
import com.example.elmdiag.domain.EcuIdentification
import com.example.elmdiag.domain.AdapterDiagnostics
import com.example.elmdiag.domain.ElmExchange
import com.example.elmdiag.domain.ElmProtocol
import com.example.elmdiag.domain.ElmTransport
import com.example.elmdiag.domain.ObdParser
import com.example.elmdiag.domain.Mode06TestResult
import com.example.elmdiag.domain.ObdReading
import com.example.elmdiag.domain.ReadinessStatus
import com.example.elmdiag.domain.FreezeFrameSnapshot
import com.example.elmdiag.domain.PidDefinition
import com.example.elmdiag.domain.TroubleCode
import com.example.elmdiag.domain.DtcCatalog
import com.example.elmdiag.domain.EcuPidSupport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TerminalLine(val text: String, val isCommand: Boolean = false)
data class LiveSample(val timestampMillis: Long, val values: Map<String, Double>)

data class ElmUiState(
    val ip: String = WifiElmTransport.DEFAULT_HOST,
    val port: String = WifiElmTransport.DEFAULT_PORT.toString(),
    val connected: Boolean = false,
    val busy: Boolean = false,
    val logs: List<TerminalLine> = emptyList(),
    val readings: Map<String, ObdReading> = emptyMap(),
    val troubleCodes: List<TroubleCode> = emptyList(),
    val vehicleVin: String? = null,
    val ecuIdentification: EcuIdentification? = null,
    val readiness: ReadinessStatus? = null,
    val freezeFrame: FreezeFrameSnapshot? = null,
    val mode06Results: List<Mode06TestResult> = emptyList(),
    val adapterDiagnostics: AdapterDiagnostics? = null,
    val savedSessions: List<RecordedSession> = emptyList(),
    val savedVehicles: List<VehicleProfile> = emptyList(),
    val activeVehicleId: Long? = null,
    val selectedSessionId: Long? = null,
    val selectedChartPid: String? = null,
    val selectedSessionSamples: List<SessionSample> = emptyList(),
    val isRecording: Boolean = false,
    val liveHistory: List<LiveSample> = emptyList(),
    val supportedPids: Set<String> = emptySet(),
    val powertrainEcus: List<EcuPidSupport> = emptyList(),
    val powertrainEcuScanMessage: String? = null,
    val dashboardMessage: String = "Connect to an OBD-II adapter to read live data"
)

class MainViewModel : ViewModel() {
    private val _state = MutableStateFlow(ElmUiState())
    val state: StateFlow<ElmUiState> = _state.asStateFlow()

    private var transport: ElmTransport? = null
    private var protocol: ElmProtocol? = null
    private var catalog: List<PidDefinition> = emptyList()
    private var pollingJob: Job? = null
    private var sessionStore: SessionStore? = null
    private var garagePreferences: SharedPreferences? = null
    @Volatile private var activeSessionId: Long? = null

    fun initializeSessionStore(context: Context) {
        if (sessionStore != null) return
        val appContext = context.applicationContext
        val store = SessionStore(appContext)
        sessionStore = store
        garagePreferences = appContext.getSharedPreferences("garage_preferences", Context.MODE_PRIVATE)
        viewModelScope.launch {
            val (vehicles, sessions) = withContext(Dispatchers.IO) {
                store.closeInterruptedSessions(System.currentTimeMillis())
                store.listVehicles() to store.listSessions()
            }
            val savedSelection = garagePreferences?.getLong("active_vehicle_id", -1L)?.takeIf { id -> vehicles.any { it.id == id } }
            val selectedVin = vehicles.firstOrNull { it.id == savedSelection }?.vin?.takeIf { it.isNotBlank() }
            _state.update {
                it.copy(savedVehicles = vehicles, savedSessions = sessions, activeVehicleId = savedSelection, vehicleVin = selectedVin)
            }
        }
    }

    fun saveVehicle(profile: VehicleProfile) {
        val store = sessionStore ?: return
        viewModelScope.launch {
            try {
                val id = withContext(Dispatchers.IO) { store.saveVehicle(profile) }
                val vehicles = withContext(Dispatchers.IO) { store.listVehicles() }
                garagePreferences?.edit()?.putLong("active_vehicle_id", id)?.apply()
                _state.update { it.copy(savedVehicles = vehicles, activeVehicleId = id, vehicleVin = profile.vin.takeIf { it.isNotBlank() }) }
                log("Vehicle profile saved: " + profile.displayName)
            } catch (error: Exception) {
                log("Could not save vehicle profile: " + (error.message ?: "unknown error"))
            }
        }
    }

    fun selectVehicle(vehicleId: Long?) {
        garagePreferences?.edit()?.apply {
            if (vehicleId == null) remove("active_vehicle_id") else putLong("active_vehicle_id", vehicleId)
        }?.apply()
        _state.update { it.copy(activeVehicleId = vehicleId, vehicleVin = null) }
        val vehicle = _state.value.savedVehicles.firstOrNull { it.id == vehicleId }
        if (vehicle?.vin?.isNotBlank() == true) {
            _state.update { it.copy(vehicleVin = vehicle.vin) }
        }
    }

    fun deleteVehicle(vehicleId: Long) {
        val store = sessionStore ?: return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { store.deleteVehicle(vehicleId) }
                val vehicles = withContext(Dispatchers.IO) { store.listVehicles() }
                val wasActive = _state.value.activeVehicleId == vehicleId
                if (wasActive) garagePreferences?.edit()?.remove("active_vehicle_id")?.apply()
                _state.update {
                    it.copy(
                        savedVehicles = vehicles,
                        activeVehicleId = if (wasActive) null else it.activeVehicleId,
                        vehicleVin = if (wasActive) null else it.vehicleVin
                    )
                }
            } catch (error: Exception) {
                log("Could not delete vehicle profile: " + (error.message ?: "unknown error"))
            }
        }
    }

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
        connectWithTransport(
            WifiElmTransport(current.ip.trim(), portNumber),
            "Wi-Fi TCP (${current.ip.trim()}:$portNumber)"
        )
    }

    /** Connects any supported transport through the same ELM protocol and OBD pipeline. */
    fun connectWithTransport(selectedTransport: ElmTransport, label: String) {
        if (_state.value.busy || _state.value.connected) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, dashboardMessage = "Connecting via $label…") }
            try {
                selectedTransport.connect()
                transport = selectedTransport
                val newProtocol = ElmProtocol(selectedTransport)
                protocol = newProtocol
                _state.update { it.copy(connected = true) }
                log("Connected via $label")
                newProtocol.initialize().forEach(::logExchange)
                log("Adapter initialization completed")

                val parser = ObdParser(catalog)
                val supported = discoverSupportedPids(newProtocol, parser)
                _state.update { it.copy(supportedPids = supported) }
                val pollable = catalog.filter { it.pid.uppercase().padStart(2, '0') in supported }
                if (pollable.isEmpty()) {
                    _state.update {
                        it.copy(dashboardMessage = "ECU did not report any catalogued generic PIDs as supported")
                    }
                    log("No catalogued Mode 01 PIDs were reported as supported")
                } else {
                    _state.update {
                        it.copy(dashboardMessage = "Reading ${pollable.size} supported live parameters")
                    }
                    log("ECU supports ${supported.size} standard PIDs; polling ${pollable.size} catalogued sensors")
                    startPolling(newProtocol, parser, pollable)
                }
            } catch (error: Exception) {
                runCatching { selectedTransport.disconnect() }
                transport = null
                protocol = null
                _state.update { it.copy(connected = false, dashboardMessage = "Connection failed") }
                log("Connection/initialization failed: ${error.message ?: error::class.simpleName}")
            } finally {
                _state.update { it.copy(busy = false, connected = transport?.isConnected() == true) }
            }
        }
    }

    private suspend fun discoverSupportedPids(activeProtocol: ElmProtocol, parser: ObdParser): Set<String> {
        val supported = linkedSetOf<String>()
        val first = activeProtocol.execute("0100")
        logExchange(first)
        supported += parser.parseSupportedPids(first.response, "00")
        if ("20" in supported) {
            val second = activeProtocol.execute("0120")
            logExchange(second)
            supported += parser.parseSupportedPids(second.response, "20")
        }
        if ("40" in supported) {
            val third = activeProtocol.execute("0140")
            logExchange(third)
            supported += parser.parseSupportedPids(third.response, "40")
        }
        return supported
    }

    private fun startPolling(
        activeProtocol: ElmProtocol,
        parser: ObdParser,
        definitions: List<PidDefinition>
    ) {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (transport?.isConnected() == true) {
                val sampleValues = linkedMapOf<String, Double>()
                for (definition in definitions) {
                    if (transport?.isConnected() != true) break
                    try {
                        val exchange = activeProtocol.execute("01${definition.pid}")
                        logExchange(exchange)
                        parser.parseMode01(exchange.response).forEach { reading ->
                            sampleValues[reading.pid] = reading.value
                            _state.update { old ->
                                val selectedPid = when {
                                    old.selectedChartPid == null -> reading.pid
                                    reading.pid == "0C" && old.selectedChartPid != "0C" -> "0C"
                                    else -> old.selectedChartPid
                                }
                                old.copy(
                                    readings = old.readings + (reading.pid to reading),
                                    selectedChartPid = selectedPid
                                )
                            }
                        }
                    } catch (error: Exception) {
                        log("PID ${definition.pid} unavailable: ${error.message ?: error::class.simpleName}")
                    }
                    delay(150)
                }
                if (sampleValues.isNotEmpty()) {
                    val sample = LiveSample(System.currentTimeMillis(), sampleValues)
                    var shouldPersist = false
                    _state.update { old ->
                        if (old.isRecording) {
                            shouldPersist = true
                            old.copy(liveHistory = (old.liveHistory + sample).takeLast(300))
                        } else old
                    }
                    val sessionId = activeSessionId
                    val store = sessionStore
                    if (shouldPersist && sessionId != null && store != null) {
                        viewModelScope.launch(Dispatchers.IO) {
                            runCatching { store.appendSample(sessionId, sample.timestampMillis, sample.values) }
                                .onFailure { log("Session sample could not be saved: ${it.message}") }
                        }
                    }
                }
                delay(1_000)
            }
            _state.update { it.copy(connected = transport?.isConnected() == true) }
        }
    }

    /** Reads the standardized VIN when the ECU supports Mode 09 PID 02. */
    /** Reads generic Mode 09 VIN and optional calibration/CVN/ECU-name records. */
    fun readVehicleInfo() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Connect to an adapter before reading vehicle information")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, dashboardMessage = "Reading ECU identity…") }
            try {
                val parser = ObdParser(catalog)
                val vinExchange = activeProtocol.execute("0902")
                logExchange(vinExchange)
                val vin = parser.parseVinMode09(vinExchange.response)

                suspend fun optionalPid(command: String): String {
                    return try {
                        activeProtocol.execute(command).also(::logExchange).response
                    } catch (error: Exception) {
                        log("Mode 09 PID \${command.takeLast(2)} unavailable: " + (error.message ?: "unsupported"))
                        ""
                    }
                }
                val calibrationResponse = optionalPid("0904")
                val cvnResponse = optionalPid("0906")
                val ecuNameResponse = optionalPid("090A")
                val identity = EcuIdentification(
                    calibrationIds = parser.parseMode09CalibrationIds(calibrationResponse),
                    calibrationVerificationNumbers = parser.parseMode09Cvns(cvnResponse),
                    ecuName = parser.parseMode09EcuName(ecuNameResponse)
                )
                _state.update { current ->
                    current.copy(
                        vehicleVin = vin,
                        ecuIdentification = identity.takeIf {
                            it.calibrationIds.isNotEmpty() ||
                                it.calibrationVerificationNumbers.isNotEmpty() ||
                                it.ecuName != null
                        },
                        dashboardMessage = if (vin == null && identity.calibrationIds.isEmpty() &&
                            identity.calibrationVerificationNumbers.isEmpty() && identity.ecuName == null)
                            "ECU did not provide generic Mode 09 identification records"
                        else "ECU identification data updated"
                    )
                }
                val selectedVehicleId = _state.value.activeVehicleId
                val selectedVehicle = _state.value.savedVehicles.firstOrNull { it.id == selectedVehicleId }
                if (vin != null && selectedVehicle != null) {
                    if (selectedVehicle.vin.isBlank()) {
                        withContext(Dispatchers.IO) { sessionStore?.updateVehicleVin(selectedVehicle.id, vin) }
                        _state.update { current ->
                            current.copy(savedVehicles = current.savedVehicles.map { if (it.id == selectedVehicle.id) it.copy(vin = vin) else it })
                        }
                    } else if (selectedVehicle.vin != vin) {
                        log("VIN mismatch: connected vehicle does not match the selected garage profile")
                    }
                }
            } catch (error: Exception) {
                log("Mode 09 identification read failed: " + (error.message ?: error::class.simpleName))
                _state.update { it.copy(dashboardMessage = "ECU identification could not be read") }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** Reads generic OBD-II readiness summary (Mode 01 PID 01). */
    fun readReadiness() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) { log("Connect to an adapter before reading readiness"); return }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, dashboardMessage = "Reading emissions readiness…") }
            try {
                val exchange = activeProtocol.execute("0101")
                logExchange(exchange)
                val status = ObdParser(catalog).parseReadiness(exchange.response)
                _state.update { it.copy(readiness = status, dashboardMessage = if (status == null) "ECU did not return a valid readiness response" else "Readiness status updated") }
            } catch (error: Exception) {
                log("Readiness read failed: " + (error.message ?: error::class.simpleName))
                _state.update { it.copy(dashboardMessage = "Readiness status could not be read") }
            } finally { _state.update { it.copy(busy = false) } }
        }
    }


    /** Reads generic on-board monitor test results (Mode 06). Values remain raw absent verified ECU scaling. */
    fun readMode06() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Connect to an adapter before reading Mode 06 monitor tests")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, dashboardMessage = "Reading on-board monitor tests…") }
            try {
                val exchange = activeProtocol.execute("06")
                logExchange(exchange)
                val results = ObdParser(catalog).parseMode06(exchange.response)
                _state.update {
                    it.copy(
                        mode06Results = results,
                        dashboardMessage = if (results.isEmpty()) "No valid Mode 06 monitor records returned" else "Loaded ${results.size} Mode 06 monitor test(s)"
                    )
                }
            } catch (error: Exception) {
                log("Mode 06 read failed: ${error.message ?: error::class.simpleName}")
                _state.update { it.copy(dashboardMessage = "Monitor test results could not be read") }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /**
     * Discovers responders to the standardized functional OBD-II PID 00 request.
     * This is a powertrain/emissions ECU scan, not a full-vehicle module scan.
     */
    fun scanPowertrainEcus() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Connect to an adapter before scanning OBD-II ECU responders")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, powertrainEcuScanMessage = "Scanning generic OBD-II responders…") }
            try {
                val exchanges = activeProtocol.executeSequence(
                    commands = listOf("ATH1", "0100"),
                    cleanupCommand = "ATH0"
                )
                exchanges.forEach(::logExchange)
                val response = exchanges.firstOrNull { it.command == "0100" }?.response.orEmpty()
                val responders = ObdParser(catalog).parseEcuPidSupport(response)
                _state.update {
                    it.copy(
                        powertrainEcus = responders,
                        powertrainEcuScanMessage = if (responders.isEmpty()) {
                            "No individual ECU headers were returned. The adapter/ECU may not expose responder IDs; this does not mean no other vehicle modules exist."
                        } else {
                            "Found ${responders.size} generic OBD-II powertrain responder(s). This scan does not cover ABS, SRS, body or other OEM modules."
                        }
                    )
                }
            } catch (error: Exception) {
                log("OBD-II ECU responder scan failed: ${error.message ?: error::class.simpleName}")
                _state.update { it.copy(powertrainEcuScanMessage = "ECU responder scan failed") }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** Reads adapter identity, negotiated protocol and adapter-reported supply voltage. */
    fun readAdapterDiagnostics() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Connect to an adapter before running adapter diagnostics")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, dashboardMessage = "Checking adapter…") }
            try {
                val version = activeProtocol.execute("ATI")
                val description = activeProtocol.execute("ATDP")
                val number = activeProtocol.execute("ATDPN")
                val voltage = activeProtocol.execute("ATRV")
                listOf(version, description, number, voltage).forEach(::logExchange)
                _state.update {
                    it.copy(
                        adapterDiagnostics = AdapterDiagnostics(
                            elmVersion = version.response.ifBlank { "Not reported" },
                            protocolDescription = description.response.ifBlank { "Not reported" },
                            protocolNumber = number.response.ifBlank { "Not reported" },
                            supplyVoltage = voltage.response.ifBlank { "Not reported" },
                            measuredAtMillis = System.currentTimeMillis()
                        ),
                        dashboardMessage = "Adapter self-check completed"
                    )
                }
            } catch (error: Exception) {
                log("Adapter self-check failed: " + (error.message ?: error::class.simpleName))
                _state.update { it.copy(dashboardMessage = "Adapter self-check failed") }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** Clears generic stored/pending emissions DTCs after an explicit user confirmation. */
    fun clearStoredAndPendingCodes() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Connect to an adapter before requesting a Mode 04 reset")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, dashboardMessage = "Requesting emissions diagnostic reset…") }
            try {
                val exchange = activeProtocol.execute("04")
                logExchange(exchange)
                val acknowledged = ObdParser(catalog).parseClearDtcAcknowledgement(exchange.response)
                if (acknowledged) {
                    _state.update { current ->
                        current.copy(
                            troubleCodes = current.troubleCodes.filterNot { it.mode == 3 || it.mode == 7 },
                            freezeFrame = null,
                            readiness = null,
                            mode06Results = emptyList(),
                            dashboardMessage = "ECU acknowledged Mode 04 reset. Permanent DTCs are retained; readiness monitors may need a drive cycle."
                        )
                    }
                    log("ECU acknowledged Mode 04 reset; permanent DTCs were retained")
                } else {
                    _state.update { it.copy(dashboardMessage = "ECU did not acknowledge the Mode 04 reset; no local fault data was cleared") }
                    log("Mode 04 reset was not acknowledged")
                }
            } catch (error: Exception) {
                log("Mode 04 reset failed: " + (error.message ?: error::class.simpleName))
                _state.update { it.copy(dashboardMessage = "Mode 04 reset failed") }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** Reads the ECU's generic Mode 02 freeze-frame (frame 00). */
    fun readFreezeFrame() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Connect to an adapter before reading freeze-frame data")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, dashboardMessage = "Reading freeze-frame data…") }
            try {
                val parser = ObdParser(catalog)
                val dtcExchange = activeProtocol.execute("0202")
                logExchange(dtcExchange)
                val triggerCode = parser.parseFreezeFrameDtc(dtcExchange.response)?.let(DtcCatalog::enrich)
                val definitions = catalog.filter { it.pid.uppercase().padStart(2, '0') in _state.value.supportedPids }
                val readings = mutableListOf<ObdReading>()
                for (definition in definitions) {
                    val command = "02" + definition.pid.uppercase().padStart(2, '0') + "00"
                    try {
                        val exchange = activeProtocol.execute(command)
                        logExchange(exchange)
                        parser.parseMode02Reading(exchange.response, definition)?.let(readings::add)
                    } catch (error: Exception) {
                        log("Freeze-frame PID ${definition.pid} unavailable: ${error.message ?: error::class.simpleName}")
                    }
                }
                val snapshot = if (triggerCode != null || readings.isNotEmpty()) FreezeFrameSnapshot(triggerCode, readings) else null
                _state.update {
                    it.copy(freezeFrame = snapshot, dashboardMessage = if (snapshot == null)
                        "No valid generic Mode 02 freeze-frame data was returned" else "Freeze-frame data updated")
                }
            } catch (error: Exception) {
                log("Mode 02 freeze-frame read failed: ${error.message ?: error::class.simpleName}")
                _state.update { it.copy(dashboardMessage = "Freeze-frame data could not be read") }
            } finally { _state.update { it.copy(busy = false) } }
        }
    }

    fun readTroubleCodes() = readTroubleCodesForMode(3)

    fun readPendingTroubleCodes() = readTroubleCodesForMode(7)

    fun readPermanentTroubleCodes() = readTroubleCodesForMode(10)

    private fun readTroubleCodesForMode(mode: Int) {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Connect to an adapter before reading DTCs")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                val exchange = activeProtocol.execute(mode.toString(16).uppercase().padStart(2, '0'))
                logExchange(exchange)
                val parser = ObdParser(catalog)
                val codes = when (mode) {
                    3 -> parser.parseMode03(exchange.response)
                    7 -> parser.parseMode07(exchange.response)
                    10 -> parser.parseMode0A(exchange.response)
                    else -> emptyList()
                }.map(DtcCatalog::enrich)
                _state.update { current ->
                    val retained = current.troubleCodes.filterNot { it.mode == mode }
                    current.copy(
                        troubleCodes = retained + codes,
                        dashboardMessage = if (codes.isEmpty()) {
                            "ECU returned no Mode $mode generic DTCs; this does not rule out other faults"
                        } else {
                            "${codes.size} Mode $mode generic trouble code(s) reported"
                        }
                    )
                }
            } catch (error: Exception) {
                log("Mode $mode DTC read failed: ${error.message ?: error::class.simpleName}")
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
            val sessionId = activeSessionId
            activeSessionId = null
            try {
                if (sessionId != null) {
                    sessionStore?.let { store ->
                        withContext(Dispatchers.IO) { store.finishSession(sessionId, System.currentTimeMillis()) }
                    }
                }
                oldTransport?.disconnect()
                log("Disconnected")
            } catch (error: Exception) {
                log("Disconnect error: ${error.message}")
            } finally {
                _state.update {
                    it.copy(
                        connected = false,
                        readings = emptyMap(),
                        supportedPids = emptySet(),
                        powertrainEcus = emptyList(),
                        powertrainEcuScanMessage = null,
                        troubleCodes = emptyList(),
                        vehicleVin = null,
                        readiness = null,
                        freezeFrame = null,
                        mode06Results = emptyList(),
                        adapterDiagnostics = null,
                        isRecording = false,
                        dashboardMessage = "Adapter disconnected"
                    )
                }
            }
            refreshSavedSessions()
        }
    }

    fun setRecording(enabled: Boolean) {
        if (enabled) {
            if (_state.value.isRecording || _state.value.busy) return
            val store = sessionStore
            if (store == null) {
                log("Local session storage is not initialized")
                return
            }
            viewModelScope.launch {
                _state.update { it.copy(busy = true) }
                try {
                    val startedAt = System.currentTimeMillis()
                    val current = _state.value
                    val selectedVehicle = current.savedVehicles.firstOrNull { it.id == current.activeVehicleId }
                    val sessionVin = current.vehicleVin ?: selectedVehicle?.vin?.takeIf { it.isNotBlank() }
                    val vehicleMatches = selectedVehicle == null || selectedVehicle.vin.isBlank() ||
                        current.vehicleVin.isNullOrBlank() || selectedVehicle.vin == current.vehicleVin
                    val sessionVehicleId = current.activeVehicleId.takeIf { vehicleMatches }
                    val id = withContext(Dispatchers.IO) { store.startSession(startedAt, sessionVin, sessionVehicleId) }
                    activeSessionId = id
                    _state.update { it.copy(isRecording = true, busy = false, liveHistory = emptyList()) }
                    log("Live data recording started • session #" + id)
                    refreshSavedSessions()
                } catch (error: Exception) {
                    _state.update { it.copy(busy = false, isRecording = false) }
                    log("Could not start recording session: " + (error.message ?: "unknown error"))
                }
            }
        } else {
            val id = activeSessionId
            activeSessionId = null
            _state.update { it.copy(isRecording = false) }
            if (id != null) {
                val store = sessionStore
                viewModelScope.launch {
                    try {
                        if (store != null) withContext(Dispatchers.IO) {
                            store.finishSession(id, System.currentTimeMillis())
                        }
                        refreshSavedSessions()
                    } catch (error: Exception) {
                        log("Could not finish recording session: " + (error.message ?: "unknown error"))
                    }
                }
            }
            log("Live data recording paused")
        }
    }

    fun refreshSavedSessions() {
        val store = sessionStore ?: return
        viewModelScope.launch {
            val sessions = withContext(Dispatchers.IO) { store.listSessions() }
            _state.update { it.copy(savedSessions = sessions) }
        }
    }

    fun openSavedSession(sessionId: Long) {
        val store = sessionStore ?: return
        viewModelScope.launch {
            try {
                val samples = withContext(Dispatchers.IO) { store.loadSamples(sessionId) }
                _state.update { it.copy(selectedSessionId = sessionId, selectedSessionSamples = samples) }
            } catch (error: Exception) {
                log("Could not open saved session: " + (error.message ?: "unknown error"))
            }
        }
    }

    fun closeSavedSession() = _state.update { it.copy(selectedSessionId = null, selectedSessionSamples = emptyList()) }

    fun deleteSavedSession(sessionId: Long) {
        if (activeSessionId == sessionId) {
            log("Pause recording before deleting the active session")
            return
        }
        val store = sessionStore ?: return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { store.deleteSession(sessionId) }
                _state.update {
                    if (it.selectedSessionId == sessionId) it.copy(
                        savedSessions = it.savedSessions.filterNot { session -> session.id == sessionId },
                        selectedSessionId = null,
                        selectedSessionSamples = emptyList()
                    ) else it.copy(savedSessions = it.savedSessions.filterNot { session -> session.id == sessionId })
                }
            } catch (error: Exception) {
                log("Could not delete saved session: " + (error.message ?: "unknown error"))
            }
        }
    }

    fun exportSessionCsv(sessionId: Long, onReady: (String) -> Unit) {
        val store = sessionStore ?: return
        viewModelScope.launch {
            try {
                val samples = withContext(Dispatchers.IO) { store.loadSamples(sessionId) }
                val csv = SessionCsvExporter.toCsv(samples)
                onReady(csv)
            } catch (error: Exception) {
                log("CSV export failed: " + (error.message ?: "unknown error"))
            }
        }
    }

    fun exportSessionReport(sessionId: Long, onReady: (SessionReport) -> Unit) {
        val store = sessionStore ?: return
        val session = _state.value.savedSessions.firstOrNull { it.id == sessionId } ?: return
        val vehicle = _state.value.savedVehicles.firstOrNull { it.id == session.vehicleId }
        viewModelScope.launch {
            try {
                val samples = withContext(Dispatchers.IO) { store.loadSamples(sessionId) }
                onReady(SessionReportExporter.build(session, vehicle, samples))
            } catch (error: Exception) {
                log("PDF report preparation failed: " + (error.message ?: "unknown error"))
            }
        }
    }

    fun selectChartPid(pid: String) {
        _state.update { it.copy(selectedChartPid = pid.uppercase()) }
    }

    fun clearLiveHistory() = _state.update { it.copy(liveHistory = emptyList()) }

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
        oldTransport?.let { adapter ->
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { adapter.disconnect() }
            }
        }
        super.onCleared()
    }
}
