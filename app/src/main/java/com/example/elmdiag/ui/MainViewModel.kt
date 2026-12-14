package com.example.elmdiag.ui

import android.media.AudioManager
import android.media.ToneGenerator
import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.text.DateFormat
import java.util.Date
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.elmdiag.data.WifiElmTransport
import com.example.elmdiag.data.AdapterProtocolClassifier
import com.example.elmdiag.data.AdapterIdentityClassifier
import com.example.elmdiag.data.DetectedLinkProtocol
import com.example.elmdiag.data.SessionStore
import com.example.elmdiag.data.StoredAdapterLog
import com.example.elmdiag.data.VehicleProfile
import com.example.elmdiag.data.RecordedSession
import com.example.elmdiag.data.SessionSample
import com.example.elmdiag.data.SessionCsvExporter
import com.example.elmdiag.data.SessionReport
import com.example.elmdiag.data.SessionReportExporter
import com.example.elmdiag.data.CustomPidStore
import com.example.elmdiag.data.DiagnosticProfileLoader
import com.example.elmdiag.data.ProtocolPidCatalogLoader
import com.example.elmdiag.domain.DiagnosticProfile
import com.example.elmdiag.domain.DiagnosticPreset
import com.example.elmdiag.domain.MinMaxReading
import com.example.elmdiag.domain.TelemetryEventMarker
import com.example.elmdiag.domain.TelemetryMarkerKind
import com.example.elmdiag.domain.DiagnosticSafetyGate
import com.example.elmdiag.domain.SafetyCommandCategory
import com.example.elmdiag.domain.SafetyGateResult
import com.example.elmdiag.domain.CustomPidDefinition
import com.example.elmdiag.domain.AdapterDiagnostics
import com.example.elmdiag.domain.ElmAdapterCompatibilityClassifier
import com.example.elmdiag.domain.ElmAdapterCompatibilityResult
import com.example.elmdiag.domain.ElmExchange
import com.example.elmdiag.domain.ElmProtocol
import com.example.elmdiag.domain.isM74KwpSessionEstablished
import com.example.elmdiag.domain.AdapterTimingProfile
import com.example.elmdiag.data.SecurePreferences
import com.example.elmdiag.data.DrivingToolsStore
import com.example.elmdiag.data.AccelerationRecords
import com.example.elmdiag.data.TripComputerSettings
import com.example.elmdiag.domain.ElmTransport
import com.example.elmdiag.domain.ObdParser
import com.example.elmdiag.domain.Mode06TestResult
import com.example.elmdiag.domain.Mode05OxygenSensorTestResult
import com.example.elmdiag.domain.ObdReading
import com.example.elmdiag.domain.M74TelemetryDecoder
import com.example.elmdiag.domain.ReadinessStatus
import com.example.elmdiag.domain.InspectionObdParser
import com.example.elmdiag.domain.HvBatterySnapshot
import com.example.elmdiag.domain.PrePurchaseInspection
import com.example.elmdiag.domain.BatteryTestResult
import com.example.elmdiag.domain.FreezeFrameSnapshot
import com.example.elmdiag.domain.PidDefinition
import com.example.elmdiag.domain.ProtocolPidDefinition
import com.example.elmdiag.domain.TroubleCode
import com.example.elmdiag.domain.DtcCatalog
import com.example.elmdiag.domain.UdsDiagnosticClient
import com.example.elmdiag.domain.VehicleSystemScan
import com.example.elmdiag.domain.VehicleEcuScanResult
import com.example.elmdiag.domain.UdsDtcParser
import com.example.elmdiag.domain.UdsDtcSnapshot
import com.example.elmdiag.domain.UdsDtcSnapshotIdentification
import com.example.elmdiag.domain.UdsDataIdentifierParser
import com.example.elmdiag.domain.EcuIdentification
import com.example.elmdiag.domain.EcuPidSupport
import com.example.elmdiag.domain.J1939Dm1Message
import com.example.elmdiag.domain.J1939Dm1Parser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

data class TerminalLine(val text: String, val isCommand: Boolean = false, val timestampMillis: Long = System.currentTimeMillis())

private sealed interface AdapterLogWrite {
    data class Append(val entry: StoredAdapterLog) : AdapterLogWrite
    data object Clear : AdapterLogWrite
}
data class LiveSample(val timestampMillis: Long, val values: Map<String, Double>)

data class SessionVoltageReading(
    val value: Double,
    val source: String,
    val sampledAtMillis: Long
)

enum class TelemetryDataSource(val csvTag: String) {
    REAL_ECU("REAL_ECU"),
    DEMO_SIMULATION("DEMO_SIMULATION")
}

private data class PidSupportDiscoveryResult(
    val supportedPids: Set<String>,
    val baseBitmapAvailable: Boolean,
    val ecuLinkFailure: Boolean = false,
    val noDataResponse: Boolean = false,
    val initialResponse: String = ""
)

data class ElmUiState(
    val ip: String = WifiElmTransport.DEFAULT_HOST,
    val port: String = WifiElmTransport.DEFAULT_PORT.toString(),
    val elmProtocolSelection: String = "0",
    val elmCommandDelayMs: Int = 200,
    val elmResetDelayMs: Int = 1_000,
    val elmCloneCompatibilityMode: Boolean = false,
    val adapterTimingProfile: AdapterTimingProfile = AdapterTimingProfile.STANDARD,
    val connectionFailure: String? = null,
    val lastDiagnosticError: String? = null,
    val dataSource: TelemetryDataSource = TelemetryDataSource.REAL_ECU,
    val connected: Boolean = false,
    /** Human-readable active adapter/transport label shared by every connection type. */
    val connectionLabel: String? = null,
    val reconnecting: Boolean = false,
    val reconnectAttempt: Int = 0,
    /** ECU response is independent from adapter transport state; null means not yet verified. */
    val ecuResponding: Boolean? = null,
    val detectedLinkProtocol: DetectedLinkProtocol? = null,
    val busy: Boolean = false,
    val logs: List<TerminalLine> = emptyList(),
    val readings: Map<String, ObdReading> = emptyMap(),
    /** Session-scoped extrema for successfully decoded real telemetry samples. */
    val minMaxReadings: Map<String, MinMaxReading> = emptyMap(),
    val isPureElectricVehicle: Boolean = false,
    val hvBatterySnapshot: HvBatterySnapshot? = null,
    val readingUpdatedAtMillis: Map<String, Long> = emptyMap(),
    /** Measured adapter round-trip time for the most recent response of each PID. */
    val readingLatencyMillis: Map<String, Long> = emptyMap(),
    /** Duration and request count for the last completed sequential polling cycle. */
    val pollingCycleDurationMillis: Long? = null,
    val pollingCycleRequestCount: Int = 0,
    val pollingCycleCompletedAtMillis: Long? = null,
    val troubleCodes: List<TroubleCode> = emptyList(),
    val troubleCodeModesRead: Set<Int> = emptySet(),
    val vehicleVin: String? = null,
    val ecuIdentification: EcuIdentification? = null,
    val kwpEcuIdentificationRaw: String? = null,
    val kwpEcuIdentificationAscii: String? = null,
    val kwpRawParameterResponse: String? = null,
    val factoryProtocolDefinitions: List<ProtocolPidDefinition> = emptyList(),
    val readiness: ReadinessStatus? = null,
    val freezeFrame: FreezeFrameSnapshot? = null,
    val mode05Results: List<Mode05OxygenSensorTestResult> = emptyList(),
    val mode06Results: List<Mode06TestResult> = emptyList(),
    val adapterDiagnostics: AdapterDiagnostics? = null,
    val adapterCompatibility: ElmAdapterCompatibilityResult? = null,
    val savedSessions: List<RecordedSession> = emptyList(),
    val savedVehicles: List<VehicleProfile> = emptyList(),
    val customPids: List<CustomPidDefinition> = emptyList(),
    val customPidValues: Map<String, Double> = emptyMap(),
    val activeVehicleId: Long? = null,
    val selectedSessionId: Long? = null,
    val selectedChartPid: String? = null,
    val selectedSessionSamples: List<SessionSample> = emptyList(),
    val comparisonSessionId: Long? = null,
    val comparisonSessionSamples: List<SessionSample> = emptyList(),
    val isRecording: Boolean = false,
    val liveHistory: List<LiveSample> = emptyList(),
    val latestLiveSample: LiveSample? = null,
    val latestSessionVoltage: SessionVoltageReading? = null,
    val accelerationRecords: AccelerationRecords = AccelerationRecords(),
    val tripComputerSettings: TripComputerSettings = TripComputerSettings(),
    val telemetryEventMarkers: List<TelemetryEventMarker> = emptyList(),
    val selectedSessionEventMarkers: List<TelemetryEventMarker> = emptyList(),
    val supportedPids: Set<String> = emptySet(),
    val diagnosticProfiles: List<DiagnosticProfile> = emptyList(),
    val selectedDiagnosticProfileId: String = DiagnosticProfileLoader.DEFAULT_PROFILE_ID,
    val powertrainEcus: List<EcuPidSupport> = emptyList(),
    val vehicleSystemScanResults: List<VehicleEcuScanResult> = emptyList(),
    val vehicleSystemScanMessage: String = "Полное сканирование систем ещё не выполнялось",
    val vehicleEcuPassports: Map<String, Map<String, String>> = emptyMap(),
    val powertrainEcuScanMessage: String? = null,
    val dashboardMessage: String = "Подключите адаптер OBD-II для чтения текущих параметров",
    val healthScanMessage: String = "Комплексная проверка ещё не выполнялась",
    val healthScanCompletedAtMillis: Long? = null,
    val udsDiagnosticMessage: String? = null,
    val udsRawResponse: String? = null,
    val udsDecodedPayload: String? = null,
    val udsVin: String? = null,
    val udsDtcRecords: List<com.example.elmdiag.domain.UdsDtcRecord> = emptyList(),
    val udsDtcCount: com.example.elmdiag.domain.UdsDtcCount? = null,
    val udsDtcFormatCanId: String? = null,
    val udsSnapshotIdentification: List<UdsDtcSnapshotIdentification> = emptyList(),
    val udsDtcSnapshot: UdsDtcSnapshot? = null,
    val udsDtcExtendedData: com.example.elmdiag.domain.UdsDtcExtendedData? = null,
    val udsExtendedRecordSupport: com.example.elmdiag.domain.UdsDtcExtendedRecordSupport? = null,
    val j1939Dm1Message: J1939Dm1Message? = null,
    val prePurchaseInspection: com.example.elmdiag.domain.PrePurchaseInspection? = null,
    val batteryTest: com.example.elmdiag.domain.BatteryTestResult = com.example.elmdiag.domain.BatteryTestResult(),
    val batteryTestMessage: String = "Измерения ещё не выполнялись"
)

internal fun parseJ1939Dm1Response(response: String): J1939Dm1Message? {
    val compact = response.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
    val headerIndex = compact.indexOf("18FECA00")
    if (headerIndex < 0) return null
    val afterHeader = compact.substring(headerIndex + 8)
    if (afterHeader.length < 10) return null
    val dataLength = afterHeader.take(2).toIntOrNull(16) ?: return null
    if (dataLength !in 4..8 || afterHeader.length < 2 + dataLength * 2) return null
    return J1939Dm1Parser.parse(afterHeader.substring(2, 2 + dataLength * 2))
}

/** Only ECU/adapter NO DATA replies count as missing PID samples; link failures are classified separately. */
internal fun isElmNoDataResponse(response: String): Boolean {
    val compact = response.uppercase().filterNot(Char::isWhitespace)
    return compact.contains("NODATA")
}

internal fun isElmLinkFailureResponse(response: String): Boolean {
    val compact = response.uppercase().filterNot(Char::isWhitespace)
    return compact.contains("UNABLETOCONNECT") ||
        (compact.contains("BUSINIT") && compact.contains("ERROR"))
}

/**
 * Temporary adapter/bus backpressure. These replies are not evidence that an ECU
 * does not support a PID and must not enter the session's unsupported-PID set.
 */
internal fun elmAdapterBackpressureDelayMs(response: String): Long {
    val compact = response.uppercase().filterNot(Char::isWhitespace)
    return when {
        compact.contains("BUFFERFULL") -> 100L
        compact.contains("CANERROR") -> 250L
        else -> 0L
    }
}

/**
 * Adaptive inter-request pacing for slow ISO 9141-2 / ISO 14230-4 links.
 * Timeouts/NO DATA increase the gap; quick valid replies gradually reduce it.
 */
/**
 * Parses the ELM ATRV adapter-supply response (for example "12.6V").
 * This is adapter/battery voltage, not ECU-reported Mode 01 PID 42.
 */
internal fun parseAtrvVoltage(response: String): Double? {
    val compact = response.trim().uppercase().replace(',', '.')
    if (compact.isBlank() || compact.contains("NODATA") || compact.contains("ERROR") || compact == "?") return null
    val match = Regex("""(?:^|\s)(\d{1,2}(?:\.\d{1,3})?)\s*V?\s*$""").find(compact) ?: return null
    return match.groupValues[1].toDoubleOrNull()?.takeIf { it in 0.0..40.0 }
}

internal fun decodeKwpPassportAscii(response: String): String? {
    val compact = response.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
    val marker = compact.indexOf("6180")
    if (marker < 0 || compact.length < marker + 6) return null
    val payload = compact.substring(marker + 4)
    if (payload.length % 2 != 0) return null
    val decoded = payload.chunked(2).mapNotNull { it.toIntOrNull(16) }
        .filter { it in 0x20..0x7E }.map { it.toChar() }.joinToString("").trim()
    return decoded.takeIf { it.isNotBlank() }
}

internal fun parseMode02SupportedPids(response: String): Set<String>? {
    val compact = response.uppercase().filterNot(Char::isWhitespace)
    val marker = compact.indexOf("4200")
    if (marker < 0 || compact.length < marker + 12) return null
    val bitmap = compact.substring(marker + 4, marker + 12).toLongOrNull(16) ?: return null
    return buildSet {
        for (bit in 0 until 32) {
            if ((bitmap and (1L shl (31 - bit))) != 0L) {
                add((bit + 1).toString(16).uppercase().padStart(2, '0'))
            }
        }
    }
}

internal fun nextKLinePollingDelayMs(
    currentDelayMs: Long,
    responseLatencyMillis: Long?,
    noData: Boolean
): Long {
    val bounded = currentDelayMs.coerceIn(30L, 50L)
    return when {
        noData || responseLatencyMillis == null -> (bounded + 5L).coerceAtMost(50L)
        responseLatencyMillis >= 250L -> (bounded + 5L).coerceAtMost(50L)
        responseLatencyMillis <= 120L -> (bounded - 2L).coerceAtLeast(30L)
        else -> bounded
    }
}

/** Removes a failed live sample so stale values cannot masquerade as current telemetry. */
internal fun ElmUiState.withoutLiveReading(pid: String): ElmUiState {
    val key = if (pid.startsWith("CPID:", ignoreCase = true)) pid else pid.uppercase().padStart(2, '0')
    val customId = key.takeIf { it.startsWith("CPID:", ignoreCase = true) }?.substringAfter(':')
    return copy(
        readings = readings - key,
        readingUpdatedAtMillis = readingUpdatedAtMillis - key,
        readingLatencyMillis = readingLatencyMillis - key,
        customPidValues = if (customId == null) customPidValues else customPidValues - customId
    )
}

class MainViewModel : ViewModel() {
    private companion object { const val MAX_ADAPTER_LOG_EVENTS = 50_000 }
    private val adapterLogWrites = Channel<AdapterLogWrite>(Channel.UNLIMITED)
    @Volatile private var adapterLogClearRequested = false
    private val _state = MutableStateFlow(ElmUiState())
    val state: StateFlow<ElmUiState> = _state.asStateFlow()

    private var transport: ElmTransport? = null
    private var protocol: ElmProtocol? = null
    /** Immutable vehicle diagnostic profile snapshot for the active adapter session. */
    @Volatile private var activeDiagnosticProfile: DiagnosticProfile? = null
    @Volatile private var pid42AtrvFallbackRequired: Boolean = false
    private var catalog: List<PidDefinition> = emptyList()
    @Volatile private var protocolPidCatalog: List<ProtocolPidDefinition> = emptyList()
    private var pollingJob: Job? = null
    private var healthScanJob: Job? = null
    /** Atomic guard is set synchronously before launching the one-shot pre-purchase scan. */
    private val prePurchaseCheckRunning = AtomicBoolean(false)
    /** Prevents a second 7E0–7E7 sweep before the first coroutine has started. */
    private val vehicleSystemScanRunning = AtomicBoolean(false)
    /** Enforces a one-second quiet window between consecutive UDS address sweeps. */
    private val lastVehicleSystemScanStartedNanos = AtomicLong(0L)
    private var connectionJob: Job? = null
    private var reconnectJob: Job? = null
    @Volatile private var connectingTransport: ElmTransport? = null
    private data class PollingPrioritySnapshot(
        val pids: List<String>,
        val onlyPriority: Boolean,
        val backgroundIntervalMs: Long,
        val activeMode: String?
    )

    @Volatile private var preferredPollingPids: List<String> = emptyList()
    private var drivingToolPollingBackup: PollingPrioritySnapshot? = null
    @Volatile private var activeDrivingToolMode: String? = null
    @Volatile private var priorityPollingOnly: Boolean = false
    @Volatile private var backgroundPollingIntervalMs: Long = 0L
    private var sessionStore: SessionStore? = null
    private var customPidStore: CustomPidStore? = null
    private var drivingToolsStore: DrivingToolsStore? = null
    private var garagePreferences: SharedPreferences? = null
    @Volatile private var toneGenerator: ToneGenerator? = null
    @Volatile private var activeSessionId: Long? = null

    fun initializeSessionStore(context: Context) {
        if (sessionStore != null) return
        val appContext = context.applicationContext
        toneGenerator = runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70) }.getOrNull()
        val store = SessionStore(appContext)
        sessionStore = store
        val drivingStore = DrivingToolsStore(appContext)
        drivingToolsStore = drivingStore
        viewModelScope.launch {
            drivingStore.preferences.collect { saved ->
                _state.update { current ->
                    current.copy(
                        accelerationRecords = saved.accelerationRecords,
                        tripComputerSettings = saved.tripComputerSettings
                    )
                }
            }
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val restored = runCatching { store.loadAdapterLogs() }
                .onFailure { error -> android.util.Log.e("TORQMAX", "Unable to restore adapter log", error) }
                .getOrDefault(emptyList())
            withContext(Dispatchers.Main.immediate) {
                if (!adapterLogClearRequested && restored.isNotEmpty()) {
                    _state.update { current ->
                        current.copy(logs = (restored.map { TerminalLine(it.text, it.isCommand, it.timestampMillis) } + current.logs).takeLast(MAX_ADAPTER_LOG_EVENTS))
                    }
                }
            }

            // Drain adjacent append events together. A Clear command is a strict
            // ordering barrier: persist preceding appends, clear, then process later appends.
            for (write in adapterLogWrites) {
                when (write) {
                    is AdapterLogWrite.Append -> {
                        val batch = ArrayList<StoredAdapterLog>(100)
                        batch += write.entry
                        var clearAfterBatch = false
                        while (batch.size < 100) {
                            val next = adapterLogWrites.tryReceive().getOrNull() ?: break
                            when (next) {
                                is AdapterLogWrite.Append -> batch += next.entry
                                AdapterLogWrite.Clear -> {
                                    clearAfterBatch = true
                                    break
                                }
                            }
                        }
                        runCatching { store.appendAdapterLogs(batch) }
                            .onFailure { error -> android.util.Log.e("TORQMAX", "Unable to persist adapter log batch", error) }
                        if (clearAfterBatch) {
                            runCatching { store.clearAdapterLogs() }
                                .onFailure { error -> android.util.Log.e("TORQMAX", "Unable to clear adapter log", error) }
                        }
                    }
                    AdapterLogWrite.Clear -> runCatching { store.clearAdapterLogs() }
                        .onFailure { error -> android.util.Log.e("TORQMAX", "Unable to clear adapter log", error) }
                }
            }
        }
        val customStore = CustomPidStore(appContext)
        customPidStore = customStore
        val diagnosticProfiles = DiagnosticProfileLoader(appContext).load()
        protocolPidCatalog = runCatching { ProtocolPidCatalogLoader(appContext).load() }
            .onFailure { error -> log("Не удалось загрузить каталог KWP/UDS: ${error.message ?: "ошибка формата"}") }
            .getOrDefault(emptyList())
        _state.update { it.copy(customPids = customStore.load(), factoryProtocolDefinitions = protocolPidCatalog) }
        garagePreferences = SecurePreferences.open(appContext, "garage_preferences")
        val prefs = garagePreferences!!
        _state.update {
            it.copy(
                elmProtocolSelection = prefs.getString("elm_protocol_selection", "0")?.takeIf { value -> value in "0".."9" } ?: "0",
                elmCommandDelayMs = prefs.getInt("elm_command_delay_ms", 200).coerceIn(0, 5_000),
                elmResetDelayMs = prefs.getInt("elm_reset_delay_ms", 1_000).coerceIn(0, 10_000),
                elmCloneCompatibilityMode = prefs.getBoolean("elm_clone_compatibility_mode", false),
                adapterTimingProfile = AdapterTimingProfile.fromName(prefs.getString("adapter_timing_profile", AdapterTimingProfile.STANDARD.name)),
                diagnosticProfiles = diagnosticProfiles,
                selectedDiagnosticProfileId = prefs.getString("diagnostic_profile_id", DiagnosticProfileLoader.DEFAULT_PROFILE_ID)
                    ?.takeIf { id -> diagnosticProfiles.any { it.id == id } } ?: DiagnosticProfileLoader.DEFAULT_PROFILE_ID
            )
        }
        viewModelScope.launch {
            val (vehicles, sessions) = withContext(Dispatchers.IO) {
                store.closeInterruptedSessions(System.currentTimeMillis())
                store.listVehicles() to store.listSessions()
            }
            val savedSelection = garagePreferences?.getLong("active_vehicle_id", -1L)?.takeIf { id -> vehicles.any { it.id == id } }
            val selectedVin = vehicles.firstOrNull { it.id == savedSelection }?.vin?.takeIf { it.isNotBlank() }
            val profileKey = "diagnostic_profile_id_${savedSelection ?: "default"}"
            val storedProfileId = garagePreferences?.getString(profileKey, null)
                ?.takeIf { id -> id != DiagnosticProfileLoader.DEFAULT_PROFILE_ID && diagnosticProfiles.any { it.id == id } }
            val selectedVehicle = vehicles.firstOrNull { it.id == savedSelection }
            val selectedProfileId = storedProfileId ?: inferDiagnosticProfileId(selectedVehicle, diagnosticProfiles)
            _state.update {
                it.copy(
                    savedVehicles = vehicles,
                    savedSessions = sessions,
                    activeVehicleId = savedSelection,
                    vehicleVin = selectedVin,
                    selectedDiagnosticProfileId = selectedProfileId,
                    isPureElectricVehicle = vehicles.firstOrNull { it.id == savedSelection }?.isPureElectric == true,
                    hvBatterySnapshot = null
                )
            }
        }
    }

    private fun playDiagnosticTone(success: Boolean) {
        val tone = if (success) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK
        runCatching { toneGenerator?.startTone(tone, 120) }
    }

    fun selectDiagnosticProfile(profileId: String) {
        val profile = _state.value.diagnosticProfiles.firstOrNull { it.id == profileId } ?: return
        val previousProfile = activeDiagnosticProfile
        val vehicleKey = _state.value.activeVehicleId?.toString() ?: "default"
        garagePreferences?.edit { putString("diagnostic_profile_id_$vehicleKey", profile.id) }
        _state.update { it.copy(selectedDiagnosticProfileId = profile.id) }
        log("Профиль диагностики: ${profile.name}.")
        if (_state.value.connected && profile.id != previousProfile?.id) {
            applyDiagnosticProfileToActiveConnection(profile, previousProfile)
        }
    }

    /**
     * Only M74 has a confirmed vehicle-specific KWP setup. Unverified templates
     * must never cause guessed OEM commands to be sent to a connected ECU.
     */
    private fun applyDiagnosticProfileToActiveConnection(
        profile: DiagnosticProfile,
        previousProfile: DiagnosticProfile?
    ) {
        val activeProtocol = protocol ?: return
        if (profile.id == "lada-m74-kwp2000" || previousProfile?.id == "lada-m74-kwp2000") {
            pollingJob?.cancel()
        }
        viewModelScope.launch {
            try {
                if (profile.id == "lada-m74-kwp2000") {
                    activeDiagnosticProfile = profile
                    _state.update {
                        it.copy(
                            ecuResponding = null,
                            supportedPids = emptySet(),
                            readings = emptyMap(),
                            readingUpdatedAtMillis = emptyMap(),
                            readingLatencyMillis = emptyMap(),
                            kwpEcuIdentificationRaw = null,
                            kwpEcuIdentificationAscii = null,
                            dashboardMessage = "Применяем профиль M74 и открываем KWP-сессию…"
                        )
                    }
                    log("Смена профиля на M74: ATSP5 → ATSH8110F1 → 1081. Запросы 21 80/21 01 — только после 50 81.")
                    val setup = activeProtocol.reinitializeM74KwpSession()
                    setup.forEach(::logExchange)
                    val sessionReply = setup.lastOrNull { it.command == "1081" }?.response.orEmpty()
                        .uppercase().filterNot(Char::isWhitespace)
                    if (!isM74KwpSessionEstablished(sessionReply)) {
                        log("Сессия M74 не подтверждена ответом 50 81; запросы 21 80 и 21 01 не отправлены.")
                        _state.update { it.copy(ecuResponding = false, dashboardMessage = "Сессия M74 не подтверждена ответом 50 81") }
                        if (sessionReply.startsWith("7F10")) fallbackM74ToStandardObd(activeProtocol)
                        return@launch
                    }
                    playDiagnosticTone(success = true)
                    log("Смена профиля: получен 50 81, KWP-сессия M74 подтверждена.")
                    _state.update { it.copy(ecuResponding = true, dashboardMessage = "M74 KWP2000: сессия подтверждена") }
                    delay(250L)
                    val parameters = activeProtocol.execute("2101")
                    logExchange(parameters)
                    val parametersConfirmed = parameters.response.uppercase().filterNot(Char::isWhitespace).startsWith("6101")
                    log(if (parametersConfirmed) "M74 21 01 подтверждён; сырой ответ сохранён без неподтверждённых формул."
                        else "M74 21 01 не подтверждён; ответ оставлен в журнале без интерпретации.")
                    // M74 K-Line profile requires at least 250 ms between OEM service requests.
                    delay(250L)
                    val passport = activeProtocol.execute("2180")
                    logExchange(passport)
                    val passportResponse = passport.response.uppercase().filterNot(Char::isWhitespace)
                    val passportRaw = passportResponse.takeIf { it.contains("6180") }
                        ?.chunked(2)?.joinToString(" ")
                    val passportAscii = decodeKwpPassportAscii(passport.response)
                    _state.update { it.copy(kwpRawParameterResponse = parameters.response, kwpEcuIdentificationRaw = passportRaw, kwpEcuIdentificationAscii = passportAscii) }
                    if (passportResponse.startsWith("7F21")) {
                        val nrc = passportResponse.take(6).takeLast(2)
                        log("ЭБУ отклонил 21 80 (NRC $nrc); это отказ службы паспорта, а не отмена подтверждённой сессии 50 81.")
                    } else if (passportAscii != null) {
                        log("Паспорт M74: $passportAscii")
                    } else {
                        log("21 80 не вернул декодируемый паспорт; продолжаем с отдельной проверкой 21 01.")
                    }
                    startM74KwpPolling(activeProtocol, parametersConfirmed)
                } else if (previousProfile?.id == "lada-m74-kwp2000") {
                    log("Для выбранного профиля нет проверенной процедуры OEM-инициализации. Возвращаем адаптер к стандартному OBD-II.")
                    fallbackM74ToStandardObd(activeProtocol)
                    activeDiagnosticProfile = null
                } else {
                    activeDiagnosticProfile = null
                    log("Профиль ${profile.name} сохранён. Это непроверенный шаблон: OEM-команды автоматически не отправляются.")
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                log("Не удалось применить профиль ${profile.name}: ${error.message ?: "ошибка адаптера"}")
                _state.update { it.copy(ecuResponding = false, dashboardMessage = "Не удалось применить профиль диагностики") }
            }
        }
    }

    fun saveVehicle(profile: VehicleProfile) {
        val store = sessionStore ?: return
        viewModelScope.launch {
            try {
                val id = withContext(Dispatchers.IO) { store.saveVehicle(profile) }
                val vehicles = withContext(Dispatchers.IO) { store.listVehicles() }
                val inferredProfileId = inferDiagnosticProfileId(profile, _state.value.diagnosticProfiles)
                garagePreferences?.edit {
                    putLong("active_vehicle_id", id)
                    putString("diagnostic_profile_id_$id", inferredProfileId)
                }
                _state.update {
                    it.copy(
                        savedVehicles = vehicles,
                        activeVehicleId = id,
                        vehicleVin = profile.vin.takeIf { it.isNotBlank() },
                        selectedDiagnosticProfileId = inferredProfileId,
                        isPureElectricVehicle = profile.isPureElectric,
                        hvBatterySnapshot = null
                    )
                }
                log("Профиль автомобиля сохранён: " + profile.displayName)
                if (_state.value.connected && inferredProfileId != activeDiagnosticProfile?.id) {
                    val selectedProfile = _state.value.diagnosticProfiles.firstOrNull { it.id == inferredProfileId }
                    if (selectedProfile != null) applyDiagnosticProfileToActiveConnection(selectedProfile, activeDiagnosticProfile)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                log("Не удалось сохранить профиль автомобиля: " + (error.message ?: "неизвестная ошибка"))
            }
        }
    }

    fun selectVehicle(vehicleId: Long?) {
        garagePreferences?.edit {
            if (vehicleId == null) remove("active_vehicle_id") else putLong("active_vehicle_id", vehicleId)
        }
        val profileKey = "diagnostic_profile_id_${vehicleId ?: "default"}"
        val storedProfileId = garagePreferences?.getString(profileKey, null)
            ?.takeIf { id -> id != DiagnosticProfileLoader.DEFAULT_PROFILE_ID && _state.value.diagnosticProfiles.any { it.id == id } }
        val vehicle = _state.value.savedVehicles.firstOrNull { it.id == vehicleId }
        val profileId = storedProfileId ?: inferDiagnosticProfileId(vehicle, _state.value.diagnosticProfiles)
        _state.update {
            it.copy(activeVehicleId = vehicleId, vehicleVin = null, selectedDiagnosticProfileId = profileId,
                isPureElectricVehicle = vehicle?.isPureElectric == true, hvBatterySnapshot = null)
        }
        if (vehicle?.vin?.isNotBlank() == true) {
            _state.update { it.copy(vehicleVin = vehicle.vin) }
        }
        if (_state.value.connected && profileId != activeDiagnosticProfile?.id) {
            val selectedProfile = _state.value.diagnosticProfiles.firstOrNull { it.id == profileId }
            if (selectedProfile != null) applyDiagnosticProfileToActiveConnection(selectedProfile, activeDiagnosticProfile)
        }
    }

    private fun inferDiagnosticProfileId(vehicle: VehicleProfile?, profiles: List<DiagnosticProfile>): String {
        if (vehicle == null) return DiagnosticProfileLoader.DEFAULT_PROFILE_ID
        val identity = listOf(vehicle.make, vehicle.model, vehicle.engine, vehicle.name)
            .joinToString(" ").lowercase()
        val candidate = when {
            (identity.contains("lada") || identity.contains("ваз") || identity.contains("vaz")) &&
                (identity.contains("kalina") || identity.contains("калина")) -> "lada-m74-kwp2000"
            identity.contains("volkswagen") || identity.contains("vw") ||
                identity.contains("audi") || identity.contains("skoda") || identity.contains("seat") -> "vag-uds"
            identity.contains("toyota") || identity.contains("lexus") -> "toyota-lexus-can"
            identity.contains("hyundai") || identity.contains("kia") -> "hyundai-kia-can"
            identity.contains("renault") -> "renault-can"
            identity.contains("chery") -> "chery-uds-template"
            identity.contains("geely") -> "geely-uds-template"
            identity.contains("haval") -> "haval-uds-template"
            identity.contains("exeed") -> "exeed-uds-template"
            identity.contains("omoda") -> "omoda-uds-template"
            identity.contains("changan") -> "changan-uds-template"
            else -> DiagnosticProfileLoader.DEFAULT_PROFILE_ID
        }
        return candidate.takeIf { id -> profiles.any { it.id == id } } ?: DiagnosticProfileLoader.DEFAULT_PROFILE_ID
    }
    fun deleteVehicle(vehicleId: Long) {
        val store = sessionStore ?: return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { store.deleteVehicle(vehicleId) }
                val vehicles = withContext(Dispatchers.IO) { store.listVehicles() }
                val wasActive = _state.value.activeVehicleId == vehicleId
                if (wasActive) garagePreferences?.edit { remove("active_vehicle_id") }
                _state.update {
                    it.copy(
                        savedVehicles = vehicles,
                        activeVehicleId = if (wasActive) null else it.activeVehicleId,
                        vehicleVin = if (wasActive) null else it.vehicleVin,
                        selectedDiagnosticProfileId = if (wasActive) DiagnosticProfileLoader.DEFAULT_PROFILE_ID else it.selectedDiagnosticProfileId
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                log("Не удалось удалить профиль автомобиля: " + (error.message ?: "неизвестная ошибка"))
            }
        }
    }

    fun saveCustomPid(definition: CustomPidDefinition) {
        val error = definition.validate()
        if (error != null) {
            log(error)
            return
        }
        val store = customPidStore ?: run {
            log("Хранилище пользовательских PID ещё не инициализировано")
            return
        }
        val updated = _state.value.customPids.filterNot { it.id == definition.id } + definition
        try {
            store.save(updated)
            _state.update { it.copy(customPids = updated.sortedBy { pid -> pid.name.lowercase() }) }
            log("Пользовательский PID сохранён: ${definition.name}. Доступен в локальном профиле.")
        } catch (error: Exception) {
            log("Не удалось сохранить пользовательский PID: ${error.message ?: "ошибка"}")
        }
    }

    fun readCustomPid(id: String) {
        val definition = _state.value.customPids.firstOrNull { it.id == id } ?: return
        if (definition.validate() != null) {
            log("Пользовательский PID содержит некорректные параметры")
            return
        }
        if (definition.header != null) {
            log("Чтение PID с отдельным адресом ECU пока отключено: безопасное переключение и восстановление адреса ещё не реализованы")
            return
        }
        val activeProtocol = protocol
        if (_state.value.connected.not() || activeProtocol == null) {
            log("Подключите адаптер перед чтением пользовательского PID")
            return
        }
        viewModelScope.launch {
            try {
                val exchange = activeProtocol.execute(definition.request.uppercase())
                logExchange(exchange)
                val value = com.example.elmdiag.domain.CustomPidEngine.decode(definition, exchange.response)
                if (value == null) {
                    log("Ответ не соответствует префиксу/формуле PID «${definition.name}»")
                } else {
                    _state.update { it.copy(customPidValues = it.customPidValues + (id to value)) }
                    log("Пользовательский PID ${definition.name}: ${"%.3f".format(value)} ${definition.unit}")
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                log("Ошибка чтения пользовательского PID: ${error.message ?: "неизвестная ошибка"}")
            }
        }
    }

    fun exportCustomPidsJson(): String = customPidStore?.exportJson() ?: "[]"

    fun importCustomPidsTorqueCsv(raw: String) {
        val store = customPidStore ?: return log("Хранилище пользовательских PID ещё не инициализировано")
        try {
            val imported = store.importTorqueCsv(raw)
            _state.update { it.copy(customPids = imported.sortedBy { pid -> pid.name.lowercase() }) }
            log("Импортировано PID из Torque CSV: " + imported.size)
        } catch (error: Exception) {
            log("Импорт Torque CSV отклонён: " + (error.message ?: "неверный формат"))
        }
    }
    fun importCustomPidsJson(raw: String) {
        val store = customPidStore ?: run {
            log("Хранилище пользовательских PID ещё не инициализировано")
            return
        }
        try {
            val imported = store.importJson(raw)
            _state.update { it.copy(customPids = imported.sortedBy { pid -> pid.name.lowercase() }) }
            log("Импортировано пользовательских PID: ${imported.size}. Команды записи и кодирования не принимаются.")
        } catch (error: Exception) {
            log("Импорт PID отклонён: ${error.message ?: "неверный формат"}")
        }
    }

    fun deleteCustomPid(id: String) {
        val store = customPidStore ?: return
        val updated = _state.value.customPids.filterNot { it.id == id }
        try {
            store.save(updated)
            _state.update { it.copy(customPids = updated) }
            log("Пользовательский PID удалён")
        } catch (error: Exception) {
            log("Не удалось удалить пользовательский PID: ${error.message ?: "ошибка"}")
        }
    }

    fun setPidCatalog(definitions: List<PidDefinition>) {
        catalog = definitions
        log("Загружено параметров PID: ${definitions.size}")
    }

    fun setPriorityPids(
        pids: Set<String>,
        onlyPriority: Boolean = false,
        backgroundIntervalMs: Long = 0L
    ) {
        preferredPollingPids = pids.map { it.uppercase().padStart(2, '0') }.distinct().take(8)
        priorityPollingOnly = onlyPriority
        backgroundPollingIntervalMs = backgroundIntervalMs.coerceAtLeast(0L)
    }

    /** Prioritize only the real ECU PIDs needed by a driving tool, restoring the user's polling setup on exit. */
    fun setDrivingToolPolling(mode: String) {
        if (drivingToolPollingBackup == null) {
            drivingToolPollingBackup = PollingPrioritySnapshot(
                pids = preferredPollingPids,
                onlyPriority = priorityPollingOnly,
                backgroundIntervalMs = backgroundPollingIntervalMs,
                activeMode = activeDrivingToolMode
            )
        }
        val pids = when (mode) {
            "acceleration" -> setOf("0D")
            "trip" -> setOf("0C", "0D", "5E", "10")
            "hud" -> setOf("0C", "0D", "05")
            else -> emptySet()
        }
        if (pids.isNotEmpty()) setPriorityPids(pids, onlyPriority = true)
        activeDrivingToolMode = mode
        _state.update { it.copy(latestSessionVoltage = null) }
    }

    fun restoreDrivingToolPolling() {
        val backup = drivingToolPollingBackup ?: return
        preferredPollingPids = backup.pids
        priorityPollingOnly = backup.onlyPriority
        backgroundPollingIntervalMs = backup.backgroundIntervalMs
        activeDrivingToolMode = backup.activeMode
        drivingToolPollingBackup = null
        _state.update { it.copy(latestSessionVoltage = null) }
    }

    /** Select a read-only preset using only PIDs confirmed by the active ECU support bitmap. */
    fun setDiagnosticPreset(preset: DiagnosticPreset) {
        val current = _state.value
        val available = current.supportedPids.map { it.uppercase().padStart(2, '0') }.toSet()
        val selected = preset.prioritize(available)
        setPriorityPids(
            pids = selected.toSet(),
            onlyPriority = preset != DiagnosticPreset.ALL_ACTIVE,
            backgroundIntervalMs = if (preset == DiagnosticPreset.ALL_ACTIVE) 0L else 30_000L
        )
        log(
            if (preset == DiagnosticPreset.ALL_ACTIVE) "Опрос всех подтверждённых PID восстановлен"
            else "Диагностический набор «${preset.title}»: подтверждено PID ${selected.size} из ${preset.readingKeys.size}. OEM-сигналы не подменяются стандартными PID."
        )
    }

    fun addTelemetryEventMarker(label: String = "Ручная метка события") {
        val sessionId = activeSessionId
        if (!_state.value.isRecording || sessionId == null) {
            log("Метка доступна только во время активной записи сеанса")
            return
        }
        val marker = TelemetryEventMarker(
            timestampMillis = System.currentTimeMillis(),
            kind = TelemetryMarkerKind.MANUAL,
            label = label.trim().ifBlank { "Ручная метка события" }
        )
        _state.update { it.copy(telemetryEventMarkers = it.telemetryEventMarkers + marker) }
        val store = sessionStore ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { store.appendEventMarker(sessionId, marker) }
                .onFailure { log("Не удалось сохранить метку события: ${it.message}") }
        }
        log("Метка события добавлена в запись")
    }

    private fun recordNewDtcEvents(codes: List<TroubleCode>) {
        if (!_state.value.isRecording || activeSessionId == null) return
        val knownCodes = _state.value.troubleCodes.map { it.code }.toSet()
        codes.map { it.code.uppercase() }.distinct().filter { it.matches(Regex("[PBCU][0-3][0-9A-F]{3}")) && it !in knownCodes }.forEach { code ->
            val sessionId = activeSessionId ?: return@forEach
            val marker = TelemetryEventMarker(
                timestampMillis = System.currentTimeMillis(),
                kind = TelemetryMarkerKind.NEW_DTC,
                label = "Новая ошибка $code",
                dtcCode = code
            )
            val alreadyMarked = _state.value.telemetryEventMarkers.any { it.dtcCode == code }
            if (!alreadyMarked) {
                _state.update { it.copy(telemetryEventMarkers = it.telemetryEventMarkers + marker) }
                sessionStore?.let { store ->
                    viewModelScope.launch(Dispatchers.IO) {
                        runCatching { store.appendEventMarker(sessionId, marker) }
                            .onFailure { log("Не удалось сохранить метку DTC $code: ${it.message}") }
                    }
                }
                log("В записи добавлена автоматическая метка DTC $code")
            }
        }
    }

    fun resetSessionMinMax() {
        _state.update { it.copy(minMaxReadings = emptyMap()) }
    }

    fun updateIp(value: String) = _state.update { it.copy(ip = value) }
    fun updatePort(value: String) = _state.update { it.copy(port = value) }

    fun updateElmProtocolSelection(value: String) {
        if (value !in "0".."9" || _state.value.connected || _state.value.busy) return
        garagePreferences?.edit { putString("elm_protocol_selection", value) }
        _state.update { it.copy(elmProtocolSelection = value) }
    }

    fun updateElmCommandDelay(value: String) {
        val parsed = value.toIntOrNull()?.takeIf { it in 0..5_000 } ?: return
        garagePreferences?.edit { putInt("elm_command_delay_ms", parsed) }
        _state.update { it.copy(elmCommandDelayMs = parsed) }
    }

    fun updateElmResetDelay(value: String) {
        val parsed = value.toIntOrNull()?.takeIf { it in 0..10_000 } ?: return
        garagePreferences?.edit { putInt("elm_reset_delay_ms", parsed) }
        _state.update { it.copy(elmResetDelayMs = parsed) }
    }

    fun updateAdapterTimingProfile(profile: AdapterTimingProfile) {
        if (_state.value.connected || _state.value.busy) return
        garagePreferences?.edit { putString("adapter_timing_profile", profile.name) }
        _state.update { it.copy(adapterTimingProfile = profile) }
    }

    fun updateElmCloneCompatibilityMode(enabled: Boolean) {
        if (_state.value.connected || _state.value.busy) return
        garagePreferences?.edit { putBoolean("elm_clone_compatibility_mode", enabled) }
        _state.update { it.copy(elmCloneCompatibilityMode = enabled) }
    }

    /** Starts a clearly labelled software-only ELM/ECU demonstration session. */
    fun startDemoMode() {
        if (_state.value.busy || _state.value.connected) return
        val selectedVehicle = _state.value.savedVehicles.firstOrNull { it.id == _state.value.activeVehicleId }
        val evDemo = selectedVehicle?.isPureElectric == true
        val demo = com.example.elmdiag.data.VirtualElmTransport(
            profile = if (evDemo) com.example.elmdiag.data.VirtualEcuProfile.HYBRID_EV_DEMO
                else com.example.elmdiag.data.VirtualEcuProfile.MODERN_CAN_UDS,
            cloneVersion = com.example.elmdiag.data.VirtualElmCloneVersion.V1_5
        )
        updateElmProtocolSelection("6")
        val label = if (evDemo) "Демо • BEV / HV • виртуальный адаптер" else "Демо • CAN / UDS • виртуальный адаптер"
        connectWithDemoTransport(demo, label, protocolSelectionOverride = "6")
    }

    fun connect() {
        val current = _state.value
        if (current.busy || current.connected) return
        val portNumber = current.port.toIntOrNull()
        if (current.ip.isBlank() || portNumber == null || portNumber !in 1..65535) {
            log("Неверный IP-адрес или TCP-порт")
            return
        }
        connectWithTransport(
            WifiElmTransport(current.ip.trim(), portNumber),
            "Wi-Fi TCP (${current.ip.trim()}:$portNumber)"
        )
    }

    /** Connects any supported transport through the same ELM protocol and OBD pipeline. */
    fun connectWithTransport(
        selectedTransport: ElmTransport,
        label: String,
        protocolSelectionOverride: String? = null
    ) = connectWithTransportInternal(selectedTransport, label, protocolSelectionOverride, explicitDemoMode = false)

    internal fun connectWithDemoTransport(
        selectedTransport: ElmTransport,
        label: String,
        protocolSelectionOverride: String? = null
    ) = connectWithTransportInternal(selectedTransport, label, protocolSelectionOverride, explicitDemoMode = true)

    private fun connectWithTransportInternal(
        selectedTransport: ElmTransport,
        label: String,
        protocolSelectionOverride: String?,
        explicitDemoMode: Boolean
    ) {
        if (_state.value.busy || _state.value.connected) return
        val isVirtualTransport = selectedTransport is com.example.elmdiag.data.VirtualElmTransport
        if (isVirtualTransport != explicitDemoMode) {
            log(if (isVirtualTransport) "Симулятор заблокирован: виртуальный адаптер доступен только после явного выбора Демо-режима" else "Демо-режим требует виртуальный адаптер; реальный транспорт не может запускать симуляцию")
            return
        }
        val sessionDataSource = if (explicitDemoMode) TelemetryDataSource.DEMO_SIMULATION else TelemetryDataSource.REAL_ECU
        pid42AtrvFallbackRequired = false
        connectingTransport = selectedTransport
        connectionJob = viewModelScope.launch {
            var adapterResponded = false
            var m74KwpSessionActive = false
            var m74FallbackToObd = false
            _state.update { it.copy(busy = true, connectionFailure = null, dataSource = sessionDataSource, readings = emptyMap(), readingUpdatedAtMillis = emptyMap(), readingLatencyMillis = emptyMap(), customPidValues = emptyMap(), liveHistory = emptyList(), latestLiveSample = null, latestSessionVoltage = null, minMaxReadings = emptyMap(), hvBatterySnapshot = null, connectionLabel = label, ecuResponding = null, detectedLinkProtocol = null, j1939Dm1Message = null, dashboardMessage = "Подключение через $label…") }
            try {
                selectedTransport.connect()
                transport = selectedTransport
                val connectionSettings = _state.value
                val selectedVehicle = connectionSettings.savedVehicles.firstOrNull { it.id == connectionSettings.activeVehicleId }
                val evDemoTransport = selectedTransport as? com.example.elmdiag.data.VirtualElmTransport
                val isPureEvSession = selectedVehicle?.isPureElectric == true ||
                    evDemoTransport?.profile == com.example.elmdiag.data.VirtualEcuProfile.HYBRID_EV_DEMO
                _state.update {
                    it.copy(
                        isPureElectricVehicle = isPureEvSession,
                        hvBatterySnapshot = evDemoTransport?.currentHvBatterySnapshot(),
                        readings = emptyMap(),
                        readingUpdatedAtMillis = emptyMap(),
                        readingLatencyMillis = emptyMap()
                    )
                }
                val selectedProfile = connectionSettings.diagnosticProfiles.firstOrNull {
                    it.id == connectionSettings.selectedDiagnosticProfileId
                }
                activeDiagnosticProfile = selectedProfile
                val effectiveProtocol = protocolSelectionOverride ?: selectedProfile?.elmProtocolSelection
                    ?: connectionSettings.elmProtocolSelection
                val compatibilityDelay = if (connectionSettings.elmCloneCompatibilityMode && connectionSettings.adapterTimingProfile == AdapterTimingProfile.STANDARD) 100 else 0
                val profileDelay = connectionSettings.adapterTimingProfile.interRequestDelayMs
                val effectiveCommandDelay = profileDelay?.toInt() ?: maxOf(connectionSettings.elmCommandDelayMs, selectedProfile?.commandDelayMs ?: 0, compatibilityDelay)
                val effectiveResetDelay = maxOf(connectionSettings.elmResetDelayMs, selectedProfile?.resetDelayMs ?: 0)
                val newProtocol = ElmProtocol(
                    selectedTransport,
                    protocolSelection = effectiveProtocol,
                    commandDelayMs = effectiveCommandDelay.toLong(),
                    resetDelayMs = effectiveResetDelay.toLong(),
                    profileInitializationCommands = selectedProfile?.initializationCommands.orEmpty(),
                    defaultHeader = selectedProfile?.defaultHeader,
                    timingProfile = connectionSettings.adapterTimingProfile
                )
                protocol = newProtocol
                _state.update { it.copy(connected = true) }
                log("Подключено через $label")
                val initializationExchanges = newProtocol.initialize()
                adapterResponded = initializationExchanges.firstOrNull { it.command == "ATZ" }?.response
                    ?.let { response ->
                        val normalized = response.uppercase().filterNot(Char::isWhitespace)
                        normalized.isNotBlank() && normalized !in setOf("?", "ERROR", "NODATA")
                    } == true
                initializationExchanges.forEach { exchange ->
                    logExchange(exchange)
                    if (exchange.command == "ATCFC1" && exchange.response == "?") {
                        log("Адаптер не распознаёт ATCFC1: аппаратный Flow Control недоступен. Старый чип оставлен в штатном режиме; подключение не прерывается.")
                    } else if (com.example.elmdiag.domain.isElmSoftResponse(exchange.response)) {
                        log("Необязательная команда ${exchange.command} вернула «${exchange.response}»; подключение продолжается.")
                    }
                }
                if (selectedProfile?.id == "lada-m74-kwp2000") {
                    val sessionExchange = newProtocol.startM74KwpSession()
                    logExchange(sessionExchange)
                    val sessionResponse = sessionExchange.response.uppercase().filterNot(Char::isWhitespace)
                    m74KwpSessionActive = isM74KwpSessionEstablished(sessionResponse)
                    if (m74KwpSessionActive) {
                        log("KWP2000 StartDiagnosticSession подтверждена положительным ответом 50 81.")
                    } else if (sessionResponse.startsWith("7F10")) {
                        log("ЭБУ отклонил 10 81 (ответ 7F 10 …). Выполняется переход на стандартный OBD-II без разрыва транспорта.")
                        newProtocol.fallbackToStandardObd().forEach(::logExchange)
                        m74FallbackToObd = true
                        activeDiagnosticProfile = null
                        _state.update { it.copy(selectedDiagnosticProfileId = DiagnosticProfileLoader.DEFAULT_PROFILE_ID) }
                    } else {
                        log("Положительный ответ 50 81 не подтверждён; заводские запросы M74 не отправляются.")
                    }
                }
                if (connectionSettings.elmCloneCompatibilityMode) {
                    log("Режим совместимости с клонами ELM327 v2.1 включён: пауза между командами не менее 100 мс.")
                }
                log("Инициализация адаптера завершена (ATSP${effectiveProtocol}); профиль: ${selectedProfile?.name ?: "без профиля"}")
                if (selectedProfile?.protocol == "kwp2000") {
                    log("Для K-Line применены профильные интервалы команд: ${effectiveCommandDelay} мс, сброс: ${effectiveResetDelay} мс.")
                }
                if (selectedProfile?.defaultHeader == null) {
                    log("Адрес ATSH не задан: используется штатная адресация адаптера, неподтверждённый адрес ЭБУ не подставлялся.")
                }

                // Detect the link protocol before probing services: J1939 is not OBD-II Mode 01.
                val protocolNumberExchange = newProtocol.execute("ATDPN")
                logExchange(protocolNumberExchange)
                val detectedProtocol = AdapterProtocolClassifier.assess(protocolNumberExchange.response).linkProtocol
                _state.update { it.copy(detectedLinkProtocol = detectedProtocol) }
                if (selectedProfile?.protocol == "kwp2000" && selectedProfile.id != "lada-m74-kwp2000" &&
                    detectedProtocol in setOf(
                        DetectedLinkProtocol.KWP2000_5_BAUD,
                        DetectedLinkProtocol.KWP2000_FAST_INIT
                    )
                ) {
                    log("Профиль ${selectedProfile.name}: подтверждён только транспорт KWP2000; неподтверждённые OEM-команды 21 01/21 80 не отправляются. Проверим стандартный OBD-II 0100.")
                } else if (selectedProfile?.protocol == "kwp2000" && !m74FallbackToObd &&
                    detectedProtocol !in setOf(DetectedLinkProtocol.KWP2000_5_BAUD, DetectedLinkProtocol.KWP2000_FAST_INIT)) {
                    log("Профиль ${selectedProfile.name} выбран, но физический протокол KWP2000 не подтверждён (${detectedProtocol}); заводские KWP-команды не отправлялись")
                }
                if (detectedProtocol == DetectedLinkProtocol.J1939_29BIT_250K) {
                    _state.update {
                        it.copy(
                            supportedPids = emptySet(),
                            readings = emptyMap(),
                            readingUpdatedAtMillis = emptyMap(),
                            readingLatencyMillis = emptyMap(),
                            j1939Dm1Message = null,
                            ecuResponding = false,
                            dashboardMessage = "Обнаружен транспорт вне профиля АВТОСКАН РФ; диагностика не запускалась"
                        )
                    }
                    log("Обнаружен транспорт вне профиля АВТОСКАН РФ; диагностические команды не отправлялись.")
                } else if (selectedProfile?.protocol == "kwp2000" && !m74FallbackToObd && detectedProtocol in setOf(
                        DetectedLinkProtocol.KWP2000_5_BAUD,
                        DetectedLinkProtocol.KWP2000_FAST_INIT
                    )) {
                    _state.update {
                        it.copy(
                            supportedPids = emptySet(),
                            readings = emptyMap(),
                            readingUpdatedAtMillis = emptyMap(),
                            readingLatencyMillis = emptyMap(),
                            dashboardMessage = "Активен профиль ${selectedProfile.name} • KWP2000; стандартный опрос Mode 01 отключён"
                        )
                    }
                    log("Профиль KWP2000 привязан к текущей сессии; стандартный опрос PID 01xx не запускается")
                    if (selectedProfile.id == "lada-m74-kwp2000" && m74KwpSessionActive) {
                        // Keep both OEM reads in the confirmed KWP session and respect K-Line pacing.
                        delay(250L)
                        val parameters = newProtocol.execute("2101")
                        logExchange(parameters)
                        val parametersConfirmed = parameters.response.uppercase().filterNot(Char::isWhitespace).startsWith("6101")
                        if (parametersConfirmed) {
                            log("M74 21 01: получен положительный ответ; подтверждённые формулы передаются в M74TelemetryDecoder и живые показания.")
                        } else {
                            log("M74 21 01: положительный ответ 61 01 не подтверждён.")
                        }
                        delay(250L)
                        val passport = newProtocol.execute("2180")
                        logExchange(passport)
                        val passportRaw = passport.response.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
                            .takeIf { it.contains("6180") }?.chunked(2)?.joinToString(" ")
                        val passportAscii = decodeKwpPassportAscii(passport.response)
                        _state.update { it.copy(kwpRawParameterResponse = parameters.response, kwpEcuIdentificationRaw = passportRaw, kwpEcuIdentificationAscii = passportAscii) }
                        if (passportAscii != null) log("Паспорт ЭБУ M74 (ASCII из 61 80): $passportAscii")
                        else log("Ответ 61 80 получен без безопасно декодируемой печатной ASCII-строки.")
                        startM74KwpPolling(newProtocol, parametersConfirmed)
                    } else {
                        // Only M74 has a verified OEM 21 01/21 80 session profile.
                        // Other KWP profiles may use standard OBD services, so probe 0100
                        // and poll only the PIDs positively advertised by that ECU.
                        val parser = ObdParser(catalog)
                        val discovery = discoverSupportedPids(newProtocol, parser)
                        _state.update {
                            it.copy(
                                supportedPids = discovery.supportedPids,
                                ecuResponding = when {
                                    discovery.baseBitmapAvailable -> true
                                    discovery.ecuLinkFailure -> false
                                    parser.parseNegativeResponse(discovery.initialResponse) != null -> true
                                    else -> null
                                },
                                dashboardMessage = when {
                                    discovery.baseBitmapAvailable -> "KWP2000 • стандартный OBD-II: ${discovery.supportedPids.size} подтверждённых PID"
                                    discovery.ecuLinkFailure -> "KWP2000 активен, но адаптер не установил связь с ЭБУ."
                                    discovery.noDataResponse -> "ЭБУ вернул NO DATA на 0100; состояние связи не подтверждено. OEM-опрос не выполнялся."
                                    else -> "KWP2000 активен; карта стандартных PID 0100 не подтверждена. OEM-опрос не выполнялся."
                                }
                            )
                        }
                        if (discovery.baseBitmapAvailable) {
                            val pollable = catalog.filter {
                                it.pid.uppercase().padStart(2, '0') in discovery.supportedPids
                            }
                            if (pollable.isNotEmpty()) startPolling(newProtocol, parser, pollable)
                        } else {
                            log("Стандартный OBD-II 0100 не подтвердил PID; 21 01/21 80 для этого профиля не отправлялись.")
                        }
                    }
                } else {
                val parser = ObdParser(catalog)
                val discovery = discoverSupportedPids(newProtocol, parser)
                if (discovery.baseBitmapAvailable) playDiagnosticTone(success = true)
                val supported = if (isPureEvSession) discovery.supportedPids.filter { it == "0D" }.toSet() else discovery.supportedPids
                if (isPureEvSession) log("BEV-профиль: датчики ДВС исключены; разрешён только подтверждённый PID скорости 0D.")
                _state.update {
                    val ecuResponse = when {
                        discovery.baseBitmapAvailable -> true
                        discovery.ecuLinkFailure -> false
                        parser.parseNegativeResponse(discovery.initialResponse) != null -> true
                        else -> null
                    }
                    it.copy(supportedPids = supported, ecuResponding = ecuResponse)
                }
                if (discovery.ecuLinkFailure) {
                    _state.update {
                        it.copy(
                            connectionFailure = "Адаптер подключён, но не установил связь с ЭБУ. Проверьте зажигание, разъём OBD-II и профиль подключения.",
                            ecuResponding = false,
                            readings = emptyMap(),
                            readingUpdatedAtMillis = emptyMap(),
                            readingLatencyMillis = emptyMap(),
                            dashboardMessage = "Адаптер исправен, но блок управления двигателя не отвечает. Убедитесь, что включено зажигание (приборы горят)"
                        )
                    }
                    log("ELM327 доступен, но не установил связь с ЭБУ на запросе 0100; автоматический опрос PID не запускался")
                } else if (discovery.noDataResponse) {
                    _state.update {
                        it.copy(
                            ecuResponding = null,
                            readings = emptyMap(),
                            readingUpdatedAtMillis = emptyMap(),
                            readingLatencyMillis = emptyMap(),
                            dashboardMessage = "ЭБУ вернул NO DATA на запрос 0100. Карта PID не подтверждена; повторите проверку при включённом зажигании."
                        )
                    }
                    log("ЭБУ вернул NO DATA на запрос 0100; пробные PID не отправлялись, состояние связи остаётся неподтверждённым.")
                } else {
                val canProtocols = setOf(
                    com.example.elmdiag.data.DetectedLinkProtocol.CAN_11BIT_500K,
                    com.example.elmdiag.data.DetectedLinkProtocol.CAN_29BIT_500K,
                    com.example.elmdiag.data.DetectedLinkProtocol.CAN_11BIT_250K,
                    com.example.elmdiag.data.DetectedLinkProtocol.CAN_29BIT_250K
                )
                // The responder parser expects CAN arbitration IDs; do not run it on K-Line/KWP.
                if (discovery.baseBitmapAvailable && detectedProtocol in canProtocols) {
                    discoverPowertrainResponders(newProtocol, parser)
                } else {
                    val reason = when {
                        !discovery.baseBitmapAvailable -> "карта 0100 не получена"
                        detectedProtocol == com.example.elmdiag.data.DetectedLinkProtocol.KWP2000_FAST_INIT ||
                            detectedProtocol == com.example.elmdiag.data.DetectedLinkProtocol.KWP2000_5_BAUD ||
                            detectedProtocol == com.example.elmdiag.data.DetectedLinkProtocol.ISO9141_2 ->
                            "обнаружен K-Line/KWP; CAN-сканирование неприменимо"
                        else -> "протокол CAN не подтверждён"
                    }
                    _state.update { it.copy(powertrainEcus = emptyList(), powertrainEcuScanMessage = "Поиск CAN-ответчиков пропущен: $reason") }
                    log("Поиск CAN-ответчиков пропущен: $reason")
                }
                val fallbackPids = if (isPureEvSession) setOf("0D") else setOf("0C", "0D", "05", "11", "04", "0F", "10")
                val supportedPollable = catalog.filter {
                    it.pid.uppercase().padStart(2, '0') in supported &&
                        (!isPureEvSession || it.pid.equals("0D", ignoreCase = true))
                }
                // A failed 0100 probe is not a valid all-zero capability bitmap.
                // Only in that case use a conservative one-time fallback probe set.
                val pollable = if (discovery.ecuLinkFailure) {
                    // A missing ECU link is not an empty capability bitmap. Do not send
                    // speculative fallback PID requests while the adapter has no ECU link.
                    emptyList()
                } else if (discovery.baseBitmapAvailable) {
                    supportedPollable
                } else {
                    val candidates = catalog.filter {
                        it.pid.uppercase().padStart(2, '0') in fallbackPids
                    }
                    probeFallbackPids(newProtocol, parser, candidates)
                }
                if (discovery.ecuLinkFailure) {
                    // Keep the explicit adapter/ECU diagnosis set above and stop here.
                    log("Автоматический опрос PID пропущен: связь адаптера с ЭБУ не установлена")
                } else if (pollable.isEmpty()) {
                    val message = if (discovery.baseBitmapAvailable) {
                        "ЭБУ не сообщил поддерживаемые стандартные PID"
                    } else {
                        "Карта PID не получена; безопасные основные параметры для проверки отсутствуют"
                    }
                    _state.update { it.copy(dashboardMessage = message) }
                    log(if (discovery.baseBitmapAvailable) {
                        "Получена корректная карта PID: поддерживаемых параметров для опроса нет; автоматический опрос остановлен"
                    } else {
                        "Не удалось получить карту 0100 PID. Не считаем это нулевой поддержкой и не запускаем неподтверждённый опрос"
                    })
                } else {
                    _state.update {
                        it.copy(dashboardMessage = if (discovery.baseBitmapAvailable) {
                            "Чтение подтверждённых параметров: ${pollable.size}"
                        } else {
                            "Карта PID недоступна; проверяем ограниченный набор параметров: ${pollable.size}"
                        })
                    }
                    log(if (discovery.baseBitmapAvailable) {
                        "Карта PID получена: ${supported.size} поддерживаемых PID; опрос: ${pollable.size}"
                    } else {
                        "Карта поддерживаемых PID не получена; пробный опрос ограничен безопасным набором из ${pollable.size} PID"
                    })
                    startPolling(newProtocol, parser, pollable)
                }
                }
                }

            } catch (error: CancellationException) {
                // Do not swallow coroutine cancellation: ViewModel shutdown and future
                // connection lifecycle operations must be able to stop this attempt cleanly.
                withContext(NonCancellable) {
                    runCatching { selectedTransport.disconnect() }
                }
                if (transport === selectedTransport) {
                    transport = null
                    protocol = null
                }
                _state.update {
                    it.copy(
                        connected = transport?.isConnected() == true,
                        connectionLabel = if (transport?.isConnected() == true) it.connectionLabel else null,
                        detectedLinkProtocol = null,
                        dashboardMessage = "Подключение отменено"
                    )
                }
                throw error
            } catch (error: Exception) {
                runCatching { selectedTransport.disconnect() }
                if (transport === selectedTransport) {
                    transport = null
                    protocol = null
                }
                _state.update {
                    it.copy(
                        connected = transport?.isConnected() == true,
                        connectionLabel = null,
                        detectedLinkProtocol = null,
                        dashboardMessage = if (adapterResponded) {
                            "Адаптер исправен, но блок управления двигателя не отвечает. Убедитесь, что включено зажигание (приборы горят)"
                        } else {
                            "Проверьте, вставлен ли адаптер в разъем OBD-II и включен ли Bluetooth/Wi-Fi"
                        }
                    )
                }
                val failure = error.message ?: error::class.simpleName ?: "неизвестная ошибка"
                _state.update { it.copy(connectionFailure = "Не удалось подключиться: $failure. Проверьте зажигание, разъём OBD-II, питание адаптера и выбранный профиль.") }
                log("Ошибка подключения/инициализации: $failure")
            } finally {
                if (connectingTransport === selectedTransport) connectingTransport = null
                val isConnected = transport === selectedTransport && selectedTransport.isConnected()
                _state.update { it.copy(busy = false, connected = isConnected) }
                // Read adapter supply voltage automatically after a successful connection.
                // The diagnostic routine runs in its own coroutine and shares the protocol mutex
                // with live polling, so it cannot interleave ELM commands.
                if (isConnected && _state.value.detectedLinkProtocol != DetectedLinkProtocol.J1939_29BIT_250K) {
                    readAdapterDiagnostics()
                }
            }
        }
    }

    /** Probe a small fallback set once; only positively decoded PIDs enter the live polling loop. */
    private suspend fun probeFallbackPids(
        activeProtocol: ElmProtocol,
        parser: ObdParser,
        candidates: List<PidDefinition>
    ): List<PidDefinition> {
        val responsive = mutableListOf<PidDefinition>()
        for (definition in candidates) {
            if (transport?.isConnected() != true) break
            val pid = definition.pid.uppercase().padStart(2, '0')
            val exchange = activeProtocol.execute("01$pid")
            logExchange(exchange)
            if (parser.parseMode01(exchange.response).isNotEmpty()) {
                responsive += definition
                continue
            }
            if (isElmLinkFailureResponse(exchange.response)) {
                log("Пробный опрос PID $pid остановлен: адаптер не установил связь с ЭБУ")
                break
            }
            if (isElmNoDataResponse(exchange.response)) {
                log("PID $pid не ответил на однократную проверку и исключён из текущего сеанса")
                continue
            }
            val negative = parser.parseNegativeResponse(exchange.response)
            if (negative != null && negative.rejectedService == 0x01 &&
                negative.code in setOf(0x11, 0x12, 0x31)
            ) {
                log("PID $pid отклонён ЭБУ (NRC %02X); PID исключён из текущего сеанса".format(negative.code))
            }
        }
        return responsive
    }

    private suspend fun discoverSupportedPids(
        activeProtocol: ElmProtocol,
        parser: ObdParser
    ): PidSupportDiscoveryResult {
        val supported = linkedSetOf<String>()
        val first = activeProtocol.execute("0100")
        logExchange(first)
        // A transport can stay connected to the ELM adapter while the adapter has no
        // physical link to the ECU. Do not treat UNABLE TO CONNECT as an empty PID map
        // and do not continue with speculative PID requests in that state.
        if (isElmLinkFailureResponse(first.response)) {
            log("Адаптер не установил связь с ЭБУ на запросе 0100: ${first.response.trim()}")
            return PidSupportDiscoveryResult(emptySet(), false, ecuLinkFailure = true, initialResponse = first.response)
        }
        if (isElmNoDataResponse(first.response)) {
            log("ЭБУ вернул NODATA на запрос 0100; карта PID не подтверждена")
            return PidSupportDiscoveryResult(emptySet(), false, noDataResponse = true, initialResponse = first.response)
        }
        val baseBitmapAvailable = parser.hasSupportedPidBitmap(first.response, "00")
        if (baseBitmapAvailable) {
            supported += parser.parseSupportedPids(first.response, "00")
        } else {
            log("Ответ на 0100 не содержит корректную карту PID; проверка возможностей ЭБУ не подтверждена")
        }
        // Each valid bitmap advertises whether the next 0x20 PID range exists.
        listOf("20", "40", "60", "80", "A0", "C0", "E0").forEach { base ->
            if (base in supported) {
                val exchange = activeProtocol.execute("01$base")
                logExchange(exchange)
                supported += parser.parseSupportedPids(exchange.response, base)
            }
        }
        return PidSupportDiscoveryResult(supported, baseBitmapAvailable, initialResponse = first.response)
    }

    /** Raw-only M74 acquisition loop. No unverified 61 01 byte offsets are interpreted. */
    private fun startM74KwpPolling(activeProtocol: ElmProtocol, initiallyConfirmed: Boolean) {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            var consecutiveNoData = 0
            var consecutiveLinkFailures = 0
            var parameterConfirmed = initiallyConfirmed
            var sessionRecoveryAttempted = false
            var catalogPreviewLogged = false
            var lastKeepAliveAt = System.currentTimeMillis()
            while (transport?.isConnected() == true) {
                try {
                    var sample = activeProtocol.execute("2101")
                    logExchange(sample)
                    _state.update { it.copy(kwpRawParameterResponse = sample.response) }
                    var response = sample.response.uppercase().filterNot(Char::isWhitespace)
                    if (response.startsWith("7F2111")) {
                        if (sessionRecoveryAttempted) {
                            log("ЭБУ повторно отклонил 21 01 (NRC 7F 21 11) после восстановления 10 81; опрос M74 остановлен.")
                            _state.update { it.copy(ecuResponding = false, dashboardMessage = "ЭБУ отклоняет 21 01; KWP-опрос остановлен") }
                            return@launch
                        }
                        sessionRecoveryAttempted = true
                        log("ЭБУ вернул NRC 7F 21 11. Однократно восстанавливаем профильную сессию M74 и проверяем 50 81.")
                        val recovery = activeProtocol.reinitializeM74KwpSession()
                        recovery.forEach(::logExchange)
                        val sessionReply = recovery.lastOrNull { it.command == "1081" }?.response.orEmpty()
                            .uppercase().filterNot(Char::isWhitespace)
                        if (!isM74KwpSessionEstablished(sessionReply)) {
                            log("Восстановление после 7F 21 11 не подтверждено ответом 50 81; KWP-опрос остановлен.")
                            _state.update { it.copy(ecuResponding = false, dashboardMessage = "Не удалось восстановить сессию M74") }
                            return@launch
                        }
                        lastKeepAliveAt = System.currentTimeMillis()
                        sample = activeProtocol.execute("2101")
                        logExchange(sample)
                        _state.update { it.copy(kwpRawParameterResponse = sample.response) }
                        response = sample.response.uppercase().filterNot(Char::isWhitespace)
                        if (response.startsWith("7F2111")) {
                            log("Повторный NRC 7F 21 11 после подтверждённой сессии 50 81; повторные попытки запрещены, опрос остановлен.")
                            _state.update { it.copy(ecuResponding = false, dashboardMessage = "ЭБУ отклоняет 21 01 после входа в сессию") }
                            return@launch
                        }
                    }
                    when {
                        response.startsWith("6101") -> {
                            parameterConfirmed = true
                            consecutiveNoData = 0
                            consecutiveLinkFailures = 0
                            // Recovery is limited to one attempt for this polling session.
                            // Do not reset the guard on a successful sample: repeated NRCs
                            // must not trigger an endless ATPC/ATSP5/session-reopen loop.
                            val m74Definitions = protocolPidCatalog.filter {
                                it.protocol == "KWP2000" &&
                                    it.ecuHeader == "8110F1" &&
                                    it.command == "2101" &&
                                    it.decoderKind == "expression"
                            }
                            val liveDefinitions = m74Definitions.filter { it.decoderStatus == "implemented_in_app" }
                            val catalogReadings = liveDefinitions.mapNotNull { definition ->
                                definition.decodeExpression(response)?.let { value ->
                                    ObdReading(
                                        pid = definition.id,
                                        name = definition.name,
                                        value = value,
                                        unit = definition.unit
                                    )
                                }
                            }
                            // The verified M74 profile values are merged into the same StateFlow
                            // collection consumed by both live-data presentations.
                            val verifiedM74Readings = M74TelemetryDecoder.decodeLiveReadings(response)
                                .orEmpty()
                                .map { value ->
                                    ObdReading(
                                        pid = value.pid,
                                        name = value.name,
                                        value = value.value,
                                        unit = value.unit
                                    )
                                }
                            val liveReadings = (catalogReadings + verifiedM74Readings)
                                .distinctBy { it.pid }
                            if (liveReadings.isNotEmpty()) {
                                val updatedAt = System.currentTimeMillis()
                                _state.update { current ->
                                    current.copy(
                                        ecuResponding = true,
                                        readings = current.readings + liveReadings.associateBy { it.pid },
                                        readingUpdatedAtMillis = current.readingUpdatedAtMillis +
                                            liveReadings.associate { it.pid to updatedAt }
                                    )
                                }
                            } else {
                                _state.update { it.copy(ecuResponding = true) }
                            }
                            if (!catalogPreviewLogged) {
                                val decodableReferences = m74Definitions.count { it.decodeExpression(response) != null }
                                log(
                                    "Каталог M74 KWP: ${m74Definitions.size} формул 21 01, " +
                                        "${decodableReferences} декодируются на текущем ответе, " +
                                        "${catalogReadings.size + verifiedM74Readings.size} передаются в live-показания. " +
                                        "Записи со статусом planned не публикуются как датчики."
                                )
                                catalogPreviewLogged = true
                            }
                        }
                        isElmLinkFailureResponse(response) -> {
                            consecutiveNoData = 0
                            consecutiveLinkFailures++
                            log("M74 KWP: адаптер сообщил потерю связи с ЭБУ; ответ не засчитывается как NODATA.")
                            if (consecutiveLinkFailures >= 2) {
                                _state.update {
                                    it.copy(
                                        ecuResponding = false,
                                        latestLiveSample = null,
                                        latestSessionVoltage = null,
                                        readings = emptyMap(),
                                        readingUpdatedAtMillis = emptyMap(),
                                        readingLatencyMillis = emptyMap(),
                                        dashboardMessage = "Адаптер подключён, но связь с ЭБУ потеряна. Проверьте зажигание и соединение OBD-II."
                                    )
                                }
                                log("Опрос M74 остановлен после двух последовательных ошибок связи ELM327.")
                                return@launch
                            }
                        }
                        isElmNoDataResponse(response) -> {
                            consecutiveLinkFailures = 0
                            if (parameterConfirmed) {
                                consecutiveNoData++
                                log("M74 21 01 вернул NODATA ($consecutiveNoData/3); подтверждённые параметры не удаляются.")
                            } else {
                                log("M74 21 01 вернул NODATA, но положительный 61 01 ещё не был подтверждён; автоматическое восстановление не запускается.")
                            }
                        }
                        else -> {
                            consecutiveNoData = 0
                            consecutiveLinkFailures = 0
                        }
                    }
                    if (consecutiveNoData >= 3) {
                        log("Три последовательных NODATA на запросе 21 01: восстановление M74 (ATPC → ATSP5 → ATSH 81 10 F1 → 10 81).")
                        val recovery = activeProtocol.reinitializeM74KwpSession()
                        recovery.forEach(::logExchange)
                        val sessionReply = recovery.lastOrNull { it.command == "1081" }?.response.orEmpty()
                            .uppercase().filterNot(Char::isWhitespace)
                        if (isM74KwpSessionEstablished(sessionReply)) {
                            consecutiveNoData = 0
                            lastKeepAliveAt = System.currentTimeMillis()
                            log("Сессия M74 восстановлена; продолжаем чтение 21 01 без удаления списка параметров.")
                        } else if (sessionReply.startsWith("7F10")) {
                            log("ЭБУ отклонил повторный вход 10 81; плавный переход на стандартный OBD-II.")
                            fallbackM74ToStandardObd(activeProtocol)
                            return@launch
                        } else {
                            log("После реинициализации нет подтверждения 50 81; заводские запросы приостановлены.")
                            _state.update { it.copy(ecuResponding = false, dashboardMessage = "KWP-сессия M74 не восстановлена; проверьте зажигание и питание ЭБУ") }
                            return@launch
                        }
                    }
                    val now = System.currentTimeMillis()
                    if (parameterConfirmed && now - lastKeepAliveAt >= 2_000L) {
                        val keepAlive = activeProtocol.execute("3E00")
                        logExchange(keepAlive)
                        lastKeepAliveAt = now
                    }
                    delay(1_000L)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    log("Ошибка чтения M74 KWP2000: " + (error.message ?: error::class.simpleName))
                    delay(1_000L)
                }
            }
        }
    }

    private suspend fun fallbackM74ToStandardObd(activeProtocol: ElmProtocol) {
        activeProtocol.fallbackToStandardObd().forEach(::logExchange)
        activeDiagnosticProfile = null
        _state.update {
            it.copy(
                selectedDiagnosticProfileId = DiagnosticProfileLoader.DEFAULT_PROFILE_ID,
                kwpEcuIdentificationRaw = null,
                kwpEcuIdentificationAscii = null,
                dashboardMessage = "ЭБУ отклонил заводскую сессию M74; проверяем стандартный OBD-II без разрыва соединения"
            )
        }
        val detected = activeProtocol.execute("ATDPN")
        logExchange(detected)
        val link = AdapterProtocolClassifier.assess(detected.response).linkProtocol
        _state.update { it.copy(detectedLinkProtocol = link) }
        val parser = ObdParser(catalog)
        val discovery = discoverSupportedPids(activeProtocol, parser)
        _state.update {
            it.copy(
                supportedPids = discovery.supportedPids,
                ecuResponding = when {
                    discovery.baseBitmapAvailable -> true
                    discovery.ecuLinkFailure -> false
                    parser.parseNegativeResponse(discovery.initialResponse) != null -> true
                    else -> null
                },
                dashboardMessage = when {
                    discovery.baseBitmapAvailable -> "Стандартный OBD-II активен: ${discovery.supportedPids.size} подтверждённых PID"
                    discovery.ecuLinkFailure -> "Адаптер подключён, но связь с ЭБУ не установлена."
                    discovery.noDataResponse -> "ЭБУ вернул NO DATA на 0100; состояние связи не подтверждено."
                    else -> "Стандартная карта OBD-II не получена"
                }
            )
        }
        if (discovery.baseBitmapAvailable) {
            val pollable = catalog.filter { it.pid.uppercase().padStart(2, '0') in discovery.supportedPids }
            if (pollable.isNotEmpty()) startPolling(activeProtocol, parser, pollable)
        } else {
            log("После отката на OBD-II карта 0100 не подтверждена; неподтверждённые PID не опрашиваются.")
        }
    }

    private fun startPolling(
        activeProtocol: ElmProtocol,
        parser: ObdParser,
        definitions: List<PidDefinition>
    ) {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            val definitionsByPid = definitions.associateBy { it.pid.uppercase().padStart(2, '0') }
            val defaultFastPids = listOf("0C", "0D", "05", "11", "04", "0F", "10")
            var backgroundCursor = 0
            var lastBackgroundPollAtMillis = 0L
            var customPidCursor = 0
            val lastCustomPidFailureLogAt = mutableMapOf<String, Long>()
            val lastFailureLogAt = mutableMapOf<String, Long>()
            var ecuLinkUnavailable = false
            var consecutiveConfirmedNoData = 0
            var consecutiveLinkFailures = 0
            var lastHudVoltagePollAtMillis = 0L
            var recoveredThisCycle = false
            val usesSlowKLine = _state.value.detectedLinkProtocol in setOf(
                DetectedLinkProtocol.ISO9141_2,
                DetectedLinkProtocol.KWP2000_5_BAUD,
                DetectedLinkProtocol.KWP2000_FAST_INIT
            )
            // Start in the requested 30–50 ms K-Line pacing window and adapt per ECU response.
            var kLineInterCommandDelayMs = 40L
            // Keep raw ECU replies visible when the adapter is connected but parsing yields no readings.
            val lastUnparsedResponseLogAt = mutableMapOf<String, Long>()
            // Rejected PIDs are owned by ElmProtocol and live exactly as long as this session.

            while (transport?.isConnected() == true && !ecuLinkUnavailable) {
                val pollingCycleStartedAtNanos = System.nanoTime()
                (transport as? com.example.elmdiag.data.VirtualElmTransport)?.takeIf { _state.value.dataSource == TelemetryDataSource.DEMO_SIMULATION }?.currentHvBatterySnapshot()?.let { snapshot ->
                    _state.update { it.copy(hvBatterySnapshot = snapshot) }
                }
                var pollingCycleRequestCount = 0
                val sampleValues = linkedMapOf<String, Double>()
                val updatedReadings = linkedMapOf<String, ObdReading>()
                // Keep the core engine values at the head of every cycle.
                // User favorites and chart selection follow the core engine values.
                val requestedPriority = if (priorityPollingOnly) preferredPollingPids else defaultFastPids.take(4) + preferredPollingPids
                val fastPids = (requestedPriority + listOfNotNull(_state.value.selectedChartPid))
                    .distinct().filterNot { activeProtocol.isPidUnsupported(it) }
                    .mapNotNull { definitionsByPid[it] }.take(if (priorityPollingOnly) 8 else 4)
                val fastPidSet = fastPids.map { it.pid.uppercase().padStart(2, '0') }.toSet()
                val backgroundDefinitions = definitions.filterNot {
                    it.pid.uppercase().padStart(2, '0') in fastPidSet || activeProtocol.isPidUnsupported(it.pid)
                }
                if (backgroundDefinitions.isNotEmpty()) {
                    backgroundCursor %= backgroundDefinitions.size
                }
                // Rotate up to three background PIDs per cycle while keeping four primary gauges at the front.
                val backgroundNow = System.currentTimeMillis()
                val backgroundDue = backgroundPollingIntervalMs == 0L ||
                    backgroundNow - lastBackgroundPollAtMillis >= backgroundPollingIntervalMs
                val backgroundCount = if (priorityPollingOnly || !backgroundDue) 0 else minOf(3, backgroundDefinitions.size)
                val backgroundBatch = if (backgroundCount == 0) {
                    emptyList()
                } else {
                    (0 until backgroundCount).map { offset ->
                        backgroundDefinitions[(backgroundCursor + offset) % backgroundDefinitions.size]
                    }.also {
                        backgroundCursor = (backgroundCursor + backgroundCount) % backgroundDefinitions.size
                        lastBackgroundPollAtMillis = backgroundNow
                    }
                }

                for (definition in fastPids + backgroundBatch) {
                    if (transport?.isConnected() != true) break
                    val pid = definition.pid.uppercase().padStart(2, '0')
                    var measuredResponseLatencyMillis: Long? = null
                    var receivedNoData = false
                    var adapterBackpressureDelayMillis = 0L
                    try {
                        val requestStartedAtNanos = System.nanoTime()
                        pollingCycleRequestCount++
                        val exchange = activeProtocol.execute("01$pid")
                        val responseLatencyMillis = ((System.nanoTime() - requestStartedAtNanos) / 1_000_000L).coerceAtLeast(0L)
                        measuredResponseLatencyMillis = responseLatencyMillis
                        val parsedReadings = parser.parseMode01(exchange.response)
                        adapterBackpressureDelayMillis = elmAdapterBackpressureDelayMs(exchange.response)
                        if (parsedReadings.isEmpty() && adapterBackpressureDelayMillis > 0L) {
                            consecutiveConfirmedNoData = 0
                            consecutiveLinkFailures = 0
                            _state.update { old -> old.withoutLiveReading(pid) }
                            val now = System.currentTimeMillis()
                            val lastLogged = lastUnparsedResponseLogAt[pid] ?: 0L
                            if (now - lastLogged >= 15_000L) {
                                val kind = if (adapterBackpressureDelayMillis == 100L) "BUFFER FULL" else "CAN ERROR"
                                log("$kind при чтении PID $pid: PID не заблокирован; пауза перед следующим запросом.")
                                lastUnparsedResponseLogAt[pid] = now
                            }
                            continue
                        }
                        val negative = if (parsedReadings.isEmpty()) parser.parseNegativeResponse(exchange.response) else null
                        if (negative != null) {
                            _state.update { it.copy(ecuResponding = true) }
                        }
                        val compactResponse = exchange.response.uppercase().filterNot(Char::isWhitespace)
                        val explicitNegative = negative != null
                        // NODATA is a transient K-Line session-loss signal, not PID rejection.
                        val adapterNoData = compactResponse == "?"
                        if (parsedReadings.isEmpty() && (explicitNegative || adapterNoData)) {
                            consecutiveConfirmedNoData = 0
                            consecutiveLinkFailures = 0
                            val reason = negative?.let { "NRC %02X".format(it.code) } ?: exchange.response.trim().ifBlank { "пустой ответ" }
                            log("PID $pid заблокирован менеджером ELM327 до разрыва соединения: $reason")
                            _state.update { old -> old.withoutLiveReading(pid) }
                            continue
                        }
                        if (parsedReadings.isEmpty()) {
                            val now = System.currentTimeMillis()
                            val response = exchange.response
                            val ecuHasNoData = isElmNoDataResponse(response)
                            receivedNoData = ecuHasNoData
                            if (isElmLinkFailureResponse(response)) {
                                consecutiveLinkFailures++
                                consecutiveConfirmedNoData = 0
                                receivedNoData = false
                                if (consecutiveLinkFailures >= 2) {
                                    ecuLinkUnavailable = true
                                    _state.update {
                                        it.copy(
                                            ecuResponding = false,
                                            latestLiveSample = null,
                                            latestSessionVoltage = null,
                                            readings = emptyMap(),
                                            readingUpdatedAtMillis = emptyMap(),
                                            readingLatencyMillis = emptyMap(),
                                            dashboardMessage = "Адаптер подключён, но не может установить связь с ЭБУ. Проверьте зажигание и соединение OBD-II."
                                        )
                                    }
                                    log("Опрос остановлен после двух последовательных ошибок связи ELM327: UNABLE TO CONNECT / BUS INIT ERROR")
                                    break
                                }
                            } else {
                                consecutiveLinkFailures = 0
                            }
                            if (ecuHasNoData) {
                                if (pid in _state.value.supportedPids && _state.value.detectedLinkProtocol == DetectedLinkProtocol.KWP2000_FAST_INIT) {
                                    consecutiveConfirmedNoData++
                                    if (consecutiveConfirmedNoData >= 3) {
                                        log("Три подтверждённых PID подряд вернули NODATA: восстановление KWP2000 (ATPC, ATSP5, 0100)")
                                        try {
                                            val recovery = activeProtocol.reinitializeKwpSession()
                                            recovery.forEach(::logExchange)
                                            val bitmap = recovery.lastOrNull { it.command == "0100" }?.response.orEmpty()
                                            if (parser.hasSupportedPidBitmap(bitmap, "00")) {
                                                val refreshed = parser.parseSupportedPids(bitmap, "00")
                                                _state.update { it.copy(supportedPids = it.supportedPids + refreshed, ecuResponding = true, dashboardMessage = "Связь с ЭБУ восстановлена; продолжаем опрос подтверждённых PID") }
                                                log("Сессия KWP2000 восстановлена. Подтверждённые PID сохранены, чёрный список сброшен.")
                                                consecutiveConfirmedNoData = 0
                                                recoveredThisCycle = true
                                            } else {
                                                log("После реинициализации не получена корректная карта 0100; прежняя карта PID сохранена.")
                                                val linkFailure = isElmLinkFailureResponse(bitmap)
                                                _state.update {
                                                    it.copy(
                                                        ecuResponding = if (linkFailure) false else null,
                                                        latestLiveSample = null,
                                                        latestSessionVoltage = null,
                                                        dashboardMessage = if (linkFailure) {
                                                            "После восстановления KWP связь с ЭБУ не установлена."
                                                        } else {
                                                            "После восстановления KWP ЭБУ не подтвердил карту 0100; состояние связи не подтверждено."
                                                        }
                                                    )
                                                }
                                                ecuLinkUnavailable = true
                                            }
                                        } catch (recoveryError: Exception) {
                                            log("Ошибка восстановления KWP2000: " + (recoveryError.message ?: "ошибка адаптера"))
                                            _state.update {
                                                it.copy(
                                                    ecuResponding = null,
                                                    latestLiveSample = null,
                                                    latestSessionVoltage = null,
                                                    dashboardMessage = "Не удалось восстановить KWP-сессию; состояние связи с ЭБУ не подтверждено."
                                                )
                                            }
                                            ecuLinkUnavailable = true
                                        }
                                        break
                                    }
                                } else {
                                    consecutiveConfirmedNoData = 0
                                }
                                // A missing RPM reply is not proof that every other sensor
                                // is unavailable. Remove only the PID that failed this cycle.
                                _state.update { old ->
                                    old.copy(
                                        readings = old.readings - pid,
                                        readingUpdatedAtMillis = old.readingUpdatedAtMillis - pid,
                                        readingLatencyMillis = old.readingLatencyMillis - pid
                                    )
                                }
                            } else {
                                consecutiveConfirmedNoData = 0
                                // A malformed/negative/empty reply is not a fresh measurement.
                                _state.update { old -> old.withoutLiveReading(pid) }
                                val lastLogged = lastUnparsedResponseLogAt[pid] ?: 0L
                                if (now - lastLogged >= 15_000L) {
                                    val raw = response.ifBlank { "<пустой ответ>" }.take(120)
                                    val negative = parser.parseNegativeResponse(response)
                                    if (negative != null) {
                                        val service = "%02X".format(negative.rejectedService)
                                        val nrc = "%02X".format(negative.code)
                                        val meaning = parser.describeNegativeResponse(negative.code)
                                        log("PID $pid: ЭБУ отклонил запрос службы $service (NRC $nrc — $meaning): $raw")
                                    } else {
                                        log("PID $pid: ответ ЭБУ не распознан парсером: $raw")
                                    }
                                    lastUnparsedResponseLogAt[pid] = now
                                }
                            }
                        }
                        if (parsedReadings.isNotEmpty()) {
                            consecutiveConfirmedNoData = 0
                            consecutiveLinkFailures = 0
                            _state.update { it.copy(ecuResponding = true) }
                        }
                        // Engine-off is not ECU-off: ignition-on vehicles can still provide
                        // coolant/intake temperature, throttle, voltage, fuel level and other
                        // live PIDs while RPM is exactly zero. Preserve every valid ECU sample.
                        parsedReadings.forEach { reading ->
                            sampleValues[reading.pid] = reading.value
                            updatedReadings[reading.pid] = reading
                        }
                        // Publish each completed ECU response immediately instead of waiting
                        // for the entire multi-PID polling batch to finish. A real 0 RPM value
                        // is displayed as zero; it must not suppress unrelated valid readings.
                        if (parsedReadings.isNotEmpty()) {
                            _state.update { old ->
                                val selectedPid = old.selectedChartPid
                                    ?: parsedReadings.firstOrNull()?.pid
                                old.copy(
                                    readings = old.readings + parsedReadings.associateBy { it.pid },
                                    readingUpdatedAtMillis = old.readingUpdatedAtMillis +
                                        parsedReadings.associate { it.pid to System.currentTimeMillis() },
                                    readingLatencyMillis = old.readingLatencyMillis +
                                        parsedReadings.associate { it.pid to responseLatencyMillis },
                                    selectedChartPid = selectedPid
                                )
                            }
                        }
                    } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                                consecutiveConfirmedNoData = 0
                                consecutiveLinkFailures = 0
                                // Do not leave the previous successful value on screen after a failed read.
                        _state.update { old -> old.withoutLiveReading(pid) }
                        val now = System.currentTimeMillis()
                        val lastLogged = lastFailureLogAt[pid] ?: 0L
                        if (now - lastLogged >= 15_000L) {
                            log("PID $pid временно недоступен: ${error.message ?: error::class.simpleName}")
                            lastFailureLogAt[pid] = now
                        }
                    } finally {
                        if (usesSlowKLine) {
                            kLineInterCommandDelayMs = nextKLinePollingDelayMs(
                                kLineInterCommandDelayMs,
                                measuredResponseLatencyMillis,
                                receivedNoData
                            )
                            delay(maxOf(
                                kLineInterCommandDelayMs,
                                if (_state.value.elmCloneCompatibilityMode) 100L else 0L
                            ))
                        }
                        if (adapterBackpressureDelayMillis > 0L) {
                            delay(adapterBackpressureDelayMillis)
                        }
                    }
                }

                if (recoveredThisCycle) continue
                if (ecuLinkUnavailable) break

                // Poll at most one user-defined read-only PID per cycle. This shares the
                // serialized ELM command channel with standard telemetry and avoids flooding
                // slower adapters. ECU-specific headers remain excluded until safe restoration
                // of the adapter's addressing state is implemented.
                val selectedDiagnosticProfile = activeDiagnosticProfile
                val detected = _state.value.detectedLinkProtocol
                val profileProtocolMatches = when (selectedDiagnosticProfile?.protocol) {
                    "kwp2000" -> detected in setOf(
                        DetectedLinkProtocol.KWP2000_5_BAUD,
                        DetectedLinkProtocol.KWP2000_FAST_INIT
                    )
                    "uds" -> detected in setOf(
                        DetectedLinkProtocol.CAN_11BIT_500K,
                        DetectedLinkProtocol.CAN_29BIT_500K,
                        DetectedLinkProtocol.CAN_11BIT_250K,
                        DetectedLinkProtocol.CAN_29BIT_250K
                    )
                    else -> false
                }
                val profileDefinitions = if (profileProtocolMatches) {
                    selectedDiagnosticProfile?.let { profile ->
                        profile.parameters.map { it.toCustomPidDefinition(profile.id) }
                    }.orEmpty()
                } else emptyList()
                val combustionPidSet = setOf("03", "04", "05", "06", "07", "08", "09", "0A", "0C", "0F", "10", "11") + (0x14..0x1B).map { "%02X".format(it) }
                val customDefinitions = (_state.value.customPids.filter { it.header == null } +
                    profileDefinitions.filter { it.header == null || selectedDiagnosticProfile?.restoreHeader != null })
                    .filterNot { definition ->
                        _state.value.isPureElectricVehicle && definition.request.startsWith("01", ignoreCase = true) &&
                            definition.request.drop(2).uppercase() in combustionPidSet
                    }
                if (transport?.isConnected() == true && customDefinitions.isNotEmpty()) {
                    customPidCursor %= customDefinitions.size
                    val customDefinition = customDefinitions[customPidCursor]
                    customPidCursor = (customPidCursor + 1) % customDefinitions.size
                    try {
                        pollingCycleRequestCount++
                        val profileHeader = customDefinition.header?.takeIf {
                            customDefinition.id.startsWith("PROFILE:")
                        }
                        val response = if (profileHeader != null) {
                            val restoreHeader = selectedDiagnosticProfile?.restoreHeader
                                ?: error("Для OEM-заголовка не задан restoreHeader")
                            val sequence = activeProtocol.executeSequence(
                                commands = listOf("ATSH$profileHeader", customDefinition.request.uppercase()),
                                cleanupCommand = "ATSH$restoreHeader"
                            )
                            sequence.forEach(::logExchange)
                            sequence.firstOrNull { it.command.equals(customDefinition.request, ignoreCase = true) }
                                ?.response.orEmpty()
                        } else {
                            activeProtocol.execute(customDefinition.request.uppercase()).also(::logExchange).response
                        }
                        val value = com.example.elmdiag.domain.CustomPidEngine.decode(
                            customDefinition, response
                        )
                        if (value != null && value.isFinite()) {
                            val sampleKey = "CPID:" + customDefinition.id
                            sampleValues[sampleKey] = value
                            val reading = ObdReading(
                                pid = sampleKey,
                                name = customDefinition.name,
                                value = value,
                                unit = customDefinition.unit
                            )
                            updatedReadings[sampleKey] = reading
                            _state.update { old ->
                                old.copy(
                                    customPidValues = old.customPidValues + (customDefinition.id to value),
                                    readings = old.readings + (sampleKey to reading),
                                    readingUpdatedAtMillis = old.readingUpdatedAtMillis + (sampleKey to System.currentTimeMillis())
                                )
                            }
                        } else {
                            val sampleKey = "CPID:" + customDefinition.id
                            _state.update { old -> old.withoutLiveReading(sampleKey) }
                            val now = System.currentTimeMillis()
                            val lastLogged = lastCustomPidFailureLogAt[customDefinition.id] ?: 0L
                            if (now - lastLogged >= 30_000L) {
                                log("Пользовательский PID «" + customDefinition.name + "»: ответ не соответствует префиксу/формуле")
                                lastCustomPidFailureLogAt[customDefinition.id] = now
                            }
                        }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        val sampleKey = "CPID:" + customDefinition.id
                        _state.update { old -> old.withoutLiveReading(sampleKey) }
                        val now = System.currentTimeMillis()
                        val lastLogged = lastCustomPidFailureLogAt[customDefinition.id] ?: 0L
                        if (now - lastLogged >= 30_000L) {
                            log("Пользовательский PID «" + customDefinition.name + "» временно недоступен: " + (error.message ?: error::class.simpleName))
                            lastCustomPidFailureLogAt[customDefinition.id] = now
                        }
                    }
                }

                if (updatedReadings.isNotEmpty() || sampleValues.isNotEmpty()) {
                    val sample = LiveSample(System.currentTimeMillis(), sampleValues)
                    var shouldPersist = false
                    _state.update { old ->
                        val selectedPid = old.selectedChartPid
                            ?: updatedReadings.keys.firstOrNull()
                        shouldPersist = old.isRecording && sampleValues.isNotEmpty()
                        old.copy(
                            readings = old.readings + updatedReadings,
                            readingUpdatedAtMillis = old.readingUpdatedAtMillis + updatedReadings.keys.associateWith { sample.timestampMillis },
                            selectedChartPid = selectedPid,
                            minMaxReadings = old.minMaxReadings + sampleValues.mapNotNull { (key, value) ->
                                if (!value.isFinite()) null else {
                                    val previous = old.minMaxReadings[key]
                                    key to MinMaxReading(
                                        current = value,
                                        minimum = previous?.minimum?.let { minOf(it, value) } ?: value,
                                        maximum = previous?.maximum?.let { maxOf(it, value) } ?: value
                                    )
                                }
                            }.toMap(),
                            latestLiveSample = sample,
                            liveHistory = if (shouldPersist) {
                                (old.liveHistory + sample).takeLast(300)
                            } else old.liveHistory
                        )
                    }
                    val sessionId = activeSessionId
                    val store = sessionStore
                    if (shouldPersist && sessionId != null && store != null) {
                        viewModelScope.launch(Dispatchers.IO) {
                            runCatching { store.appendSample(sessionId, sample.timestampMillis, sample.values) }
                                .onFailure { log("Не удалось сохранить отсчёт сеанса: ${it.message}") }
                        }
                    }
                } else {
                    // Do not keep showing an old ECU sample as if it were current after a no-data cycle.
                    _state.update { it.copy(latestLiveSample = null) }
                }

                val voltagePollNow = System.currentTimeMillis()
                if (activeDrivingToolMode == "hud" &&
                    voltagePollNow - lastHudVoltagePollAtMillis >= 3_000L
                ) {
                    lastHudVoltagePollAtMillis = voltagePollNow
                    val voltage = readSessionVoltage(activeProtocol)
                    if (activeDrivingToolMode == "hud") {
                        val sampledAt = System.currentTimeMillis()
                        _state.update { current ->
                            current.copy(
                                latestSessionVoltage = voltage?.let {
                                    SessionVoltageReading(it.first, it.second, sampledAt)
                                }
                            )
                        }
                    }
                }

                val pollingCycleDurationMillis =
                    ((System.nanoTime() - pollingCycleStartedAtNanos) / 1_000_000L).coerceAtLeast(0L)
                _state.update {
                    it.copy(
                        pollingCycleDurationMillis = pollingCycleDurationMillis,
                        pollingCycleRequestCount = pollingCycleRequestCount,
                        pollingCycleCompletedAtMillis = System.currentTimeMillis()
                    )
                }

                // The ECU response time is the natural pacing mechanism; keep only a short
                // idle gap instead of sleeping after every PID and again after every full scan.
                delay(if (_state.value.elmCloneCompatibilityMode) 100L else 25L)
            }
            val disconnectedTransport = transport
            if (disconnectedTransport != null && !disconnectedTransport.isConnected()) {
                // Keep the transport instance: all supported implementations own enough
                // endpoint/device configuration to open a fresh socket/session on connect().
                val lostLabel = _state.value.connectionLabel ?: "адаптер"
                transport = null
                protocol = null
                runCatching { disconnectedTransport.disconnect() }
                val interruptedSessionId = activeSessionId
                activeSessionId = null
                if (interruptedSessionId != null) {
                    sessionStore?.let { store ->
                        runCatching {
                            withContext(Dispatchers.IO) {
                                store.finishSession(interruptedSessionId, System.currentTimeMillis())
                            }
                        }.onFailure {
                            log("Не удалось завершить сеанс после потери связи: ${it.message}")
                        }
                    }
                }
                _state.update {
                    it.copy(
                        connected = false,
                        latestLiveSample = null,
                        latestSessionVoltage = null,
                        connectionLabel = lostLabel,
                        ecuResponding = null,
                        readings = emptyMap(),
                        readingUpdatedAtMillis = emptyMap(),
                            readingLatencyMillis = emptyMap(),
                        isRecording = false,
                        reconnecting = true,
                        reconnectAttempt = 0,
                        dashboardMessage = "Связь потеряна. Запускаем восстановление подключения…"
                    )
                }
                playDiagnosticTone(success = false)
                log("Связь с адаптером потеряна; опрос остановлен, сеанс закрыт. Запускаю переподключение")
                refreshSavedSessions()
                scheduleAutomaticReconnect(disconnectedTransport, lostLabel)
            } else {
                _state.update { it.copy(connected = transport?.isConnected() == true) }
            }
        }
    }

    /**
     * Reopens the same selected adapter after an unexpected transport-level disconnect.
     * ECU no-data responses do not enter this path; only a dead transport does.
     */
    private fun scheduleAutomaticReconnect(lostTransport: ElmTransport, label: String) {
        if (reconnectJob?.isActive == true) return
        reconnectJob = viewModelScope.launch {
            val retryDelays = listOf(1_000L, 2_000L, 4_000L, 8_000L, 16_000L)
            for ((index, waitMillis) in retryDelays.withIndex()) {
                delay(waitMillis)
                if (_state.value.connected || transport != null) {
                    _state.update { it.copy(reconnecting = false, reconnectAttempt = 0) }
                    return@launch
                }
                val attempt = index + 1
                _state.update {
                    it.copy(
                        reconnecting = true,
                        reconnectAttempt = attempt,
                        connectionLabel = label,
                        dashboardMessage = "Повторное подключение ($attempt/5) через $label…"
                    )
                }
                log("Попытка переподключения $attempt/5 через $label")
                connectWithTransport(lostTransport, label)
                connectionJob?.join()
                if (_state.value.connected && lostTransport.isConnected()) {
                    _state.update {
                        it.copy(
                            reconnecting = false,
                            reconnectAttempt = 0,
                            dashboardMessage = "Соединение восстановлено через $label"
                        )
                    }
                    log("Соединение восстановлено через $label")
                    return@launch
                }
            }
            _state.update {
                it.copy(
                    reconnecting = false,
                    reconnectAttempt = 0,
                    connectionLabel = null,
                    dashboardMessage = "Не удалось восстановить связь. Проверьте адаптер и подключитесь вручную."
                )
            }
            log("Автоматическое переподключение не удалось после 5 попыток")
        }
    }

    /**
     * Manual read-only UDS probe for a known 11-bit CAN physical request ID.
     * The address must come from reliable vehicle documentation; no address is guessed.
     */
    fun readUdsVin(requestCanId: String) = runUdsRead(requestCanId, "VIN (DID F190)", "F190")

    fun readUdsTroubleCodes(requestCanId: String) = runUdsRead(requestCanId, "DTC (service 19)")

    /** Reads DTCFormatIdentifier and count from the ECU before any format-specific interpretation. */
    fun readUdsDtcCount(requestCanId: String, statusMask: Int = 0xFF) {
        if (!ensureManualUdsCanLink()) return
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Для чтения формата DTC подключите адаптер и дождитесь завершения текущей операции")
            return
        }
        if (statusMask !in 0x00..0xFF) {
            log("Маска статусов DTC должна быть в диапазоне 00..FF")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(
                busy = true,
                udsDiagnosticMessage = "Чтение формата DTC и количества неисправностей UDS 19 01…",
                udsRawResponse = null,
                udsDtcCount = null,
                udsDtcFormatCanId = null
            ) }
            try {
                val result = UdsDiagnosticClient(activeProtocol, requestCanId.trim()).readDtcCount(statusMask)
                val info = if (result.positiveResponse) {
                    com.example.elmdiag.domain.UdsDtcParser.parseNumberOfDtcByStatusMask(result.rawResponse)
                } else null
                log("UDS TX: ${result.request} • CAN ${requestCanId.trim().uppercase()}")
                log("UDS RX: ${result.rawResponse.ifBlank { "<пустой ответ>" }}")
                val message = when {
                    info != null -> "UDS 19 01: ${info.count} DTC • формат ${info.formatIdentifier?.label ?: "неизвестный (0x${info.rawFormatIdentifier.toString(16).uppercase().padStart(2, '0')})"}"
                    result.negativeResponseCode != null -> "UDS 19 01: NRC 0x${result.negativeResponseCode.toString(16).uppercase().padStart(2, '0')}"
                    else -> "ЭБУ не вернул корректный ответ 59 01"
                }
                _state.update { it.copy(udsDiagnosticMessage = message, udsRawResponse = result.rawResponse, udsDtcCount = info, udsDtcFormatCanId = info?.formatIdentifier?.let { requestCanId.trim().uppercase() }) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = error.message ?: error::class.simpleName ?: "ошибка"
                log("UDS 19 01: $message")
                _state.update { it.copy(udsDiagnosticMessage = "Не удалось прочитать формат DTC: $message", udsRawResponse = null, udsDtcCount = null, udsDtcFormatCanId = null) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }


    private fun udsDtcFormatFor(requestCanId: String): com.example.elmdiag.domain.UdsDtcFormatIdentifier? {
        val current = _state.value
        return current.udsDtcCount?.takeIf {
            current.udsDtcFormatCanId == requestCanId.trim().uppercase()
        }?.formatIdentifier
    }

    /** Reads the ECU's 0x19/0x03 index so available snapshot records can be shown beside DTCs. */
    fun readUdsSnapshotIdentification(requestCanId: String) {
        if (!ensureManualUdsCanLink()) return
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Для чтения стоп-кадров подключите адаптер и дождитесь завершения текущей операции")
            return
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    busy = true,
                    udsDiagnosticMessage = "Чтение списка стоп-кадров UDS…",
                    udsRawResponse = null,
                    udsSnapshotIdentification = emptyList(),
                    udsDtcSnapshot = null,
                    udsDtcExtendedData = null
                )
            }
            try {
                val result = UdsDiagnosticClient(activeProtocol, requestCanId.trim()).readSnapshotIdentification()
                val records = if (result.positiveResponse) {
                    com.example.elmdiag.domain.UdsDtcParser.parseSnapshotIdentification(result.rawResponse, udsDtcFormatFor(requestCanId))
                } else emptyList()
                log("UDS TX: ${result.request} • CAN ${requestCanId.trim().uppercase()}")
                log("UDS RX: ${result.rawResponse.ifBlank { "<пустой ответ>" }}")
                val message = when {
                    result.positiveResponse -> "UDS 19 03: найдено записей стоп-кадра — ${records.size}"
                    result.negativeResponseCode != null -> "UDS 19 03: NRC 0x${result.negativeResponseCode.toString(16).uppercase().padStart(2, '0')}"
                    else -> "UDS 19 03: нет распознанного положительного ответа"
                }
                _state.update {
                    it.copy(
                        udsDiagnosticMessage = message,
                        udsRawResponse = result.rawResponse,
                        udsSnapshotIdentification = records,
                        udsDtcSnapshot = null
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = error.message ?: error::class.simpleName ?: "ошибка"
                log("UDS 19 03: $message")
                _state.update {
                    it.copy(
                        udsDiagnosticMessage = "Не удалось прочитать список стоп-кадров: $message",
                        udsRawResponse = null,
                        udsSnapshotIdentification = emptyList(),
                        udsDtcSnapshot = null
                    )
                }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** Reads one explicitly advertised snapshot record; its ECU-specific values remain raw. */
    fun readUdsDtcSnapshot(requestCanId: String, rawDtc: String, recordNumber: Int) {
        if (!ensureManualUdsCanLink()) return
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Для чтения стоп-кадра подключите адаптер и дождитесь завершения текущей операции")
            return
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    busy = true,
                    udsDiagnosticMessage = "Чтение стоп-кадра ${rawDtc.uppercase()} / ${recordNumber.toString(16).uppercase().padStart(2, '0')}…",
                    udsRawResponse = null,
                    udsDtcSnapshot = null,
                    udsDtcExtendedData = null
                )
            }
            try {
                val result = UdsDiagnosticClient(activeProtocol, requestCanId.trim())
                    .readDtcSnapshot(rawDtc, recordNumber)
                val snapshot = if (result.positiveResponse) {
                    com.example.elmdiag.domain.UdsDtcParser.parseSnapshot(result.rawResponse, udsDtcFormatFor(requestCanId))
                } else null
                log("UDS TX: ${result.request} • CAN ${requestCanId.trim().uppercase()}")
                log("UDS RX: ${result.rawResponse.ifBlank { "<пустой ответ>" }}")
                val message = when {
                    snapshot != null && snapshot.recordNumber != null -> "Стоп-кадр ${snapshot.code}: получено DID — ${snapshot.identifierCount}; значения не декодированы"
                    snapshot != null -> "Для DTC ${snapshot.code} стоп-кадр не сохранён; получен статус DTC"
                    result.negativeResponseCode != null -> "Чтение стоп-кадра: NRC 0x${result.negativeResponseCode.toString(16).uppercase().padStart(2, '0')}"
                    else -> "ЭБУ не вернул распознаваемый стоп-кадр"
                }
                _state.update {
                    it.copy(
                        udsDiagnosticMessage = message,
                        udsRawResponse = result.rawResponse,
                        udsDtcSnapshot = snapshot
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = error.message ?: error::class.simpleName ?: "ошибка"
                log("UDS 19 04: $message")
                _state.update {
                    it.copy(
                        udsDiagnosticMessage = "Не удалось прочитать стоп-кадр: $message",
                        udsRawResponse = null,
                        udsDtcSnapshot = null
                    )
                }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** Reads one explicitly selected UDS extended-data record; payload stays opaque without ECU metadata. */
    fun readUdsDtcExtendedData(requestCanId: String, rawDtc: String, recordNumber: Int) {
        if (!ensureManualUdsCanLink()) return
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Для чтения расширенных данных подключите адаптер и дождитесь завершения текущей операции")
            return
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    busy = true,
                    udsDiagnosticMessage = "Чтение расширенных данных ${rawDtc.uppercase()} / ${recordNumber.toString(16).uppercase().padStart(2, '0')}…",
                    udsRawResponse = null,
                    udsDtcExtendedData = null
                )
            }
            try {
                val result = UdsDiagnosticClient(activeProtocol, requestCanId.trim())
                    .readDtcExtendedData(rawDtc, recordNumber)
                val data = if (result.positiveResponse) {
                    com.example.elmdiag.domain.UdsDtcParser.parseExtendedData(result.rawResponse, udsDtcFormatFor(requestCanId))
                } else null
                log("UDS TX: ${result.request} • CAN ${requestCanId.trim().uppercase()}")
                log("UDS RX: ${result.rawResponse.ifBlank { "<пустой ответ>" }}")
                val message = when {
                    data != null && data.recordNumber != null -> "Расширенные данные ${data.code}: запись 0x${data.recordNumber.toString(16).uppercase().padStart(2, '0')} получена; формат OEM"
                    data != null -> "Для DTC ${data.code} расширенные данные не сохранены; получен статус DTC"
                    result.negativeResponseCode != null -> "Чтение расширенных данных: NRC 0x${result.negativeResponseCode.toString(16).uppercase().padStart(2, '0')}"
                    else -> "ЭБУ не вернул распознаваемые расширенные данные"
                }
                _state.update {
                    it.copy(
                        udsDiagnosticMessage = message,
                        udsRawResponse = result.rawResponse,
                        udsDtcExtendedData = data
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = error.message ?: error::class.simpleName ?: "ошибка"
                log("UDS 19 06: $message")
                _state.update {
                    it.copy(
                        udsDiagnosticMessage = "Не удалось прочитать расширенные данные: $message",
                        udsRawResponse = null,
                        udsDtcExtendedData = null
                    )
                }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** Discover DTCs that advertise support for the requested extended-data record (UDS 0x19/0x1A). */
    fun readUdsExtendedRecordSupport(requestCanId: String, recordNumber: Int) {
        if (!ensureManualUdsCanLink()) return
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Для поиска поддерживаемых расширенных записей подключите адаптер и дождитесь завершения текущей операции")
            return
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    busy = true,
                    udsDiagnosticMessage = "Поиск DTC для записи 0x${recordNumber.toString(16).uppercase().padStart(2, '0')}…",
                    udsRawResponse = null,
                    udsExtendedRecordSupport = null
                )
            }
            try {
                val result = UdsDiagnosticClient(activeProtocol, requestCanId.trim())
                    .readSupportedDtcExtendedDataRecord(recordNumber)
                val support = if (result.positiveResponse) {
                    com.example.elmdiag.domain.UdsDtcParser.parseSupportedExtendedDataRecord(result.rawResponse, udsDtcFormatFor(requestCanId))
                } else null
                log("UDS TX: ${result.request} • CAN ${requestCanId.trim().uppercase()}")
                log("UDS RX: ${result.rawResponse.ifBlank { "<пустой ответ>" }}")
                val message = when {
                    support != null -> "ЭБУ вернул список DTC, поддерживающих расширенные данные: ${support.dtcs.size}"
                    result.negativeResponseCode != null -> "Поиск расширенной записи: NRC 0x${result.negativeResponseCode.toString(16).uppercase().padStart(2, '0')} (возможно, ЭБУ не поддерживает 19 1A)"
                    else -> "ЭБУ не вернул распознаваемый список поддерживаемых DTC"
                }
                _state.update {
                    it.copy(
                        udsDiagnosticMessage = message,
                        udsRawResponse = result.rawResponse,
                        udsExtendedRecordSupport = support
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = error.message ?: error::class.simpleName ?: "ошибка"
                log("UDS 19 1A: $message")
                _state.update {
                    it.copy(
                        udsDiagnosticMessage = "Не удалось получить список поддерживаемых DTC: $message",
                        udsRawResponse = null,
                        udsExtendedRecordSupport = null
                    )
                }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** Reads a caller-supplied, documented UDS DID using read-only service 0x22. */
    fun readUdsDataIdentifier(requestCanId: String, did: String) = runUdsRead(requestCanId, "DID ${did.trim().uppercase()}", did.trim())

    private fun ensureManualUdsCanLink(): Boolean {
        val detected = _state.value.detectedLinkProtocol
        if (detected == DetectedLinkProtocol.CAN_11BIT_500K) return true
        val reason = when (detected) {
            DetectedLinkProtocol.KWP2000_FAST_INIT,
            DetectedLinkProtocol.KWP2000_5_BAUD,
            DetectedLinkProtocol.ISO9141_2 -> "обнаружен K-Line/KWP"
            null, DetectedLinkProtocol.UNKNOWN -> "протокол не определён"
            else -> "текущий режим не совместим с CAN 11 бит / 500 кбит/с"
        }
        val message = "UDS по CAN 11/500 отключён: $reason. Нужен подтверждённый CAN-протокол и известный физический ID ЭБУ."
        log(message)
        _state.update { it.copy(udsDiagnosticMessage = message, udsRawResponse = null) }
        return false
    }

    private fun runUdsRead(requestCanId: String, operation: String, dataIdentifier: String? = null) {
        if (!ensureManualUdsCanLink()) return
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Для UDS-запроса подключите адаптер и дождитесь завершения текущей операции")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, udsDiagnosticMessage = "Выполняется $operation…", udsRawResponse = null, udsDecodedPayload = null, udsVin = null, udsDtcRecords = emptyList(), udsSnapshotIdentification = emptyList(), udsDtcSnapshot = null, udsDtcExtendedData = null) }
            try {
                val client = UdsDiagnosticClient(activeProtocol, requestCanId.trim())
                val result = when {
                    dataIdentifier != null -> client.readDataByIdentifier(dataIdentifier)
                    operation.startsWith("VIN") -> client.readDataByIdentifier("F190")
                    else -> client.readTroubleCodes()
                }
                log("UDS TX: ${result.request} • CAN ${requestCanId.trim().uppercase()}")
                log("UDS RX: ${result.rawResponse.ifBlank { "<пустой ответ>" }}")
                val dtcRecords = if (operation.startsWith("DTC")) com.example.elmdiag.domain.UdsDtcParser.parse(result.rawResponse, udsDtcFormatFor(requestCanId)) else emptyList()
                val effectiveDid = dataIdentifier ?: if (operation.startsWith("VIN")) "F190" else null
                val decodedPayload = effectiveDid?.let { UdsDataIdentifierParser.parsePayload(result.rawResponse, it) }
                val vin = if (effectiveDid?.equals("F190", ignoreCase = true) == true) InspectionObdParser.udsVin(result.rawResponse) else null
                val message = when {
                    result.positiveResponse -> "$operation: положительный ответ ЭБУ"
                    result.negativeResponseCode != null -> "$operation: NRC 0x${result.negativeResponseCode.toString(16).uppercase().padStart(2, '0')}" + (com.example.elmdiag.domain.UdsNegativeResponseCatalog.describe(result.negativeResponseCode)?.let { " • $it" } ?: " • неизвестный код ответа")
                    else -> "$operation: нет распознанного положительного ответа"
                }
                _state.update { current ->
                    val identity = current.ecuIdentification ?: EcuIdentification()
                    val updatedIdentity = when (effectiveDid?.uppercase()) {
                        "F187" -> identity.copy(partNumbers = listOfNotNull(UdsDataIdentifierParser.parseAscii(result.rawResponse, "F187")))
                        "F189" -> identity.copy(softwareVersions = listOfNotNull(UdsDataIdentifierParser.parseAscii(result.rawResponse, "F189")))
                        "F190" -> identity.copy(vinCandidates = listOfNotNull(vin))
                        else -> identity
                    }
                    current.copy(udsDiagnosticMessage = message, udsRawResponse = result.rawResponse,
                        udsDecodedPayload = decodedPayload, udsVin = vin, udsDtcRecords = dtcRecords,
                        ecuIdentification = if (effectiveDid?.uppercase() in setOf("F187", "F189", "F190")) updatedIdentity else current.ecuIdentification,
                        vehicleVin = vin ?: current.vehicleVin)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = error.message ?: error::class.simpleName ?: "ошибка"
                log("UDS $operation: $message")
                _state.update { it.copy(udsDiagnosticMessage = "UDS-запрос не выполнен: $message", udsRawResponse = null, udsDecodedPayload = null, udsVin = null, udsDtcRecords = emptyList()) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** Reads the standardized VIN when the ECU supports Mode 09 PID 02. */
    /** Reads generic Mode 09 VIN and optional calibration/CVN/ECU-name records. */
    fun readVehicleInfo() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Для чтения данных автомобиля подключите адаптер")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, ecuIdentification = null, dashboardMessage = "Чтение идентификаторов ЭБУ…") }
            try {
                val parser = ObdParser(catalog)
                val vinExchange = activeProtocol.execute("0902")
                logExchange(vinExchange)
                val vinCandidates = parser.parseMode09Vins(vinExchange.response)
                val vin = vinCandidates.singleOrNull()

                suspend fun optionalPid(command: String): String {
                    return try {
                        activeProtocol.execute(command).also(::logExchange).response
                    } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                        log("PID Mode 09 ${command.takeLast(2)} недоступен: " + (error.message ?: "не поддерживается"))
                        ""
                    }
                }
                val calibrationResponse = optionalPid("0904")
                val cvnResponse = optionalPid("0906")
                val ecuNameResponse = optionalPid("090A")
                val identity = EcuIdentification(
                    calibrationIds = parser.parseMode09CalibrationIds(calibrationResponse),
                    calibrationVerificationNumbers = parser.parseMode09Cvns(cvnResponse),
                    ecuName = parser.parseMode09EcuName(ecuNameResponse),
                    vinCandidates = vinCandidates
                )
                _state.update { current ->
                    current.copy(
                        vehicleVin = vin,
                        ecuIdentification = identity.takeIf {
                            it.calibrationIds.isNotEmpty() ||
                                it.calibrationVerificationNumbers.isNotEmpty() ||
                                it.ecuName != null || it.vinCandidates.isNotEmpty()
                        },
                        dashboardMessage = when {
                            vinCandidates.size > 1 -> "ЭБУ вернул несколько VIN; автоматический выбор отключён"
                            vin == null && identity.calibrationIds.isEmpty() &&
                                identity.calibrationVerificationNumbers.isEmpty() && identity.ecuName == null ->
                                "ЭБУ не вернул идентификационные записи Mode 09"
                            else -> "Данные идентификации ЭБУ обновлены"
                        }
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
                val detectedProtocol = _state.value.detectedLinkProtocol
                if (activeDiagnosticProfile?.id == "lada-m74-kwp2000" &&
                    detectedProtocol in setOf(DetectedLinkProtocol.KWP2000_FAST_INIT, DetectedLinkProtocol.KWP2000_5_BAUD)
                ) {
                    val passportExchanges = activeProtocol.readM74KwpEcuPassport()
                    passportExchanges.forEach(::logExchange)
                    val sessionReply = passportExchanges.lastOrNull { it.command == "1081" }?.response.orEmpty()
                        .uppercase().filterNot(Char::isWhitespace)
                    val parameters = passportExchanges.firstOrNull { it.command == "2101" }
                    val passport = passportExchanges.firstOrNull { it.command == "2180" }
                    if (isM74KwpSessionEstablished(sessionReply) && parameters != null && passport != null) {
                        val compact = passport.response.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
                        val raw = compact.takeIf { it.contains("6180") }?.chunked(2)?.joinToString(" ")
                        val ascii = decodeKwpPassportAscii(passport.response)
                        _state.update {
                            it.copy(
                                kwpRawParameterResponse = parameters.response,
                                kwpEcuIdentificationRaw = raw,
                                kwpEcuIdentificationAscii = ascii,
                                dashboardMessage = if (raw != null) "Mode 09 и паспорт ВАЗ KWP2000 обновлены" else "Ответ 21 80 получен без подтверждённой структуры паспорта"
                            )
                        }
                    } else {
                        log("Чтение 21 01/21 80 пропущено: сессия 10 81 не подтверждена ответом 50 81")
                    }
                }
            } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                log("Ошибка чтения идентификаторов Mode 09: " + (error.message ?: error::class.simpleName))
                _state.update { it.copy(dashboardMessage = "Не удалось прочитать идентификаторы ЭБУ") }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }


    /**
     * Evidence-based domestic ECU identification. M74 KWP uses its confirmed session;
     * CAN/UDS probes only the conventional engine request ID 7E0. No unknown address is scanned.
     */
    fun autoDetectDomesticEcu() {
        val snapshot = _state.value
        val activeProtocol = protocol
        if (activeProtocol == null || !snapshot.connected) {
            log("Автоопределение ЭБУ: сначала подключите адаптер")
            return
        }
        if (snapshot.busy) return
        when {
            snapshot.selectedDiagnosticProfileId == "lada-m74-kwp2000" &&
                snapshot.detectedLinkProtocol in setOf(DetectedLinkProtocol.KWP2000_FAST_INIT, DetectedLinkProtocol.KWP2000_5_BAUD) -> readKwpEcuPassport()
            snapshot.detectedLinkProtocol in setOf(DetectedLinkProtocol.CAN_11BIT_500K, DetectedLinkProtocol.CAN_11BIT_250K) -> {
                val confirmedEcus = snapshot.vehicleSystemScanResults
                if (confirmedEcus.isEmpty()) {
                    log("Автоопределение UDS: сначала сканируем CAN-адреса; паспортные DID не отправляются на непроверенные адреса.")
                    scanVehicleSystems()
                    return
                }
                val protocolNumber = if (snapshot.detectedLinkProtocol == DetectedLinkProtocol.CAN_11BIT_250K) "8" else "6"
                viewModelScope.launch {
                    _state.update { it.copy(busy = true, dashboardMessage = "Чтение UDS F187 / F190 на ${confirmedEcus.size} подтверждённых ЭБУ…") }
                    val passports = linkedMapOf<String, Map<String, String>>()
                    try {
                        confirmedEcus.forEach { ecu ->
                            val requestId = ecu.candidate.requestCanId
                            val values = linkedMapOf<String, String>()
                            val client = UdsDiagnosticClient(activeProtocol, requestId, protocolSelection = protocolNumber, restoreProtocolSelection = protocolNumber)
                            listOf("F187", "F190").forEach { did ->
                                try {
                                    val result = client.readDataByIdentifier(did)
                                    log("UDS TX $requestId: 22$did")
                                    log("UDS RX ${ecu.candidate.responseCanId}: ${result.rawResponse.ifBlank { "<нет ответа>" }}")
                                    if (result.positiveResponse) values[did] = result.rawResponse
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: Exception) {
                                    log("UDS $requestId DID $did: ${error.message ?: "нет ответа"}")
                                }
                            }
                            if (values.isNotEmpty()) passports[requestId] = values
                        }
                        val message = if (passports.isEmpty()) "Положительных ответов F187/F190 нет на ранее подтверждённых CAN-адресах."
                            else "Паспорта UDS получены: " + passports.keys.joinToString()
                        _state.update { it.copy(vehicleEcuPassports = it.vehicleEcuPassports + passports, dashboardMessage = message, udsDiagnosticMessage = message) }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        log("Автоопределение UDS: ${error.message ?: error::class.simpleName}")
                        _state.update { it.copy(dashboardMessage = "Не удалось выполнить автоопределение UDS") }
                    } finally {
                        _state.update { it.copy(busy = false) }
                    }
                }
            }
            snapshot.detectedLinkProtocol in setOf(DetectedLinkProtocol.KWP2000_FAST_INIT, DetectedLinkProtocol.KWP2000_5_BAUD) -> {
                log("Автоопределение KWP: для этого ЭБУ нет подтверждённой процедуры паспорта. Запросы 21 xx не отправлялись.")
                _state.update { it.copy(dashboardMessage = "KWP обнаружен; паспорт доступен только для подтверждённого профиля M74") }
            }
            else -> readVehicleInfo()
        }
    }
    /** Read raw KWP 21 01 data and the 21 80 passport only on the selected M74 profile. */
    fun readKwpEcuPassport() {
        val activeProtocol = protocol
        val detected = _state.value.detectedLinkProtocol
        if (detected != com.example.elmdiag.data.DetectedLinkProtocol.KWP2000_FAST_INIT && detected != com.example.elmdiag.data.DetectedLinkProtocol.KWP2000_5_BAUD) {
            log("Запрос 21 80 доступен только при обнаруженном KWP2000"); return
        }
        if (activeProtocol == null || _state.value.busy) return
        if (activeDiagnosticProfile?.id != "lada-m74-kwp2000") {
            log("Паспорт 21 80 доступен только для явно выбранного профиля ВАЗ M74 KWP2000")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, kwpEcuIdentificationRaw = null, dashboardMessage = "Вход в сессию KWP2000 10 81…") }
            try {
                // Session entry and 21 80 are atomic: the 21 01 poller and TesterPresent
                // cannot interleave between 10 81 and the passport request.
                val exchanges = activeProtocol.readM74KwpEcuPassport()
                exchanges.forEach(::logExchange)
                val sessionReply = exchanges.lastOrNull { it.command == "1081" }?.response.orEmpty()
                    .uppercase().filterNot(Char::isWhitespace)
                if (!isM74KwpSessionEstablished(sessionReply)) {
                    log("Паспорт 21 80 не отправлен: ЭБУ не подтвердил сессию 10 81 ответом 50 81")
                    _state.update { it.copy(dashboardMessage = "Сессия ВАЗ KWP2000 не подтверждена; паспорт не запрашивался") }
                    return@launch
                }
                val parameterExchange = exchanges.firstOrNull { it.command == "2101" }
                val exchange = exchanges.firstOrNull { it.command == "2180" }
                if (parameterExchange == null || exchange == null) {
                    log("Сессия подтверждена, но ответ на запрос паспорта 21 80 отсутствует")
                    _state.update { it.copy(dashboardMessage = "Паспорт ЭБУ не получен") }
                    return@launch
                }
                val compact = exchange.response.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
                val raw = compact.takeIf { it.contains("6180") }?.chunked(2)?.joinToString(" ")
                val ascii = decodeKwpPassportAscii(exchange.response)
                _state.update { it.copy(kwpRawParameterResponse = parameterExchange.response, kwpEcuIdentificationRaw = raw, kwpEcuIdentificationAscii = ascii, dashboardMessage = if (raw != null) "Ответы KWP2000 21 01 и 21 80 получены; паспорт показан без догадки о структуре" else "Ответ 21 01 получен; структура паспорта 21 80 не подтверждена") }
                if (ascii != null) log("Паспорт ЭБУ KWP2000 (ASCII): $ascii")
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) {
                log("Ошибка чтения паспорта KWP2000: " + (error.message ?: error::class.simpleName))
                _state.update { it.copy(dashboardMessage = "Не удалось прочитать паспорт KWP2000") }
            } finally { _state.update { it.copy(busy = false) } }
        }
    }

    /** Reads generic OBD-II readiness summary (Mode 01 PID 01). */
    fun readReadiness() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) { log("Для проверки готовности подключите адаптер"); return }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, readiness = null, dashboardMessage = "Чтение готовности экологических систем…") }
            try {
                val exchange = activeProtocol.execute("0101")
                logExchange(exchange)
                val status = ObdParser(catalog).parseReadiness(exchange.response)
                _state.update { it.copy(readiness = status, dashboardMessage = if (status == null) "ЭБУ не вернул корректный ответ о готовности систем" else "Статус готовности обновлён") }
            } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                log("Ошибка чтения готовности систем: " + (error.message ?: error::class.simpleName))
                _state.update { it.copy(dashboardMessage = "Не удалось прочитать статус готовности") }
            } finally { _state.update { it.copy(busy = false) } }
        }
    }


    /**
     * Runs one coordinated generic OBD-II health check. Commands are serialized through
     * the active protocol and each optional service can fail independently without
     * aborting the rest of the report.
     */
    fun runHealthCheck() {
        if (healthScanJob?.isActive == true) return
        val activeProtocol = protocol
        if (activeProtocol == null || !_state.value.connected || _state.value.busy) {
            log("Для комплексной диагностики подключите адаптер и дождитесь завершения текущей операции")
            return
        }
        healthScanJob = viewModelScope.launch {
            val parser = ObdParser(catalog)
            var completed = 0
            val total = 7
            _state.update {
                it.copy(
                    busy = true,
                    healthScanMessage = "Подготовка диагностического сеанса…",
                    healthScanCompletedAtMillis = null,
                    troubleCodes = emptyList(),
                    troubleCodeModesRead = emptySet(),
                    readiness = null,
                    freezeFrame = null,
                    mode05Results = emptyList(),
                    mode06Results = emptyList(),
                    ecuIdentification = null,
                    adapterDiagnostics = null,
                    powertrainEcus = emptyList(),
                    powertrainEcuScanMessage = null
                )
            }
            suspend fun request(command: String): String? {
                return try {
                    activeProtocol.execute(command).also(::logExchange).response
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    log("Команда $command недоступна: ${error.message ?: error::class.simpleName}")
                    null
                }
            }
            fun stage(label: String) {
                completed += 1
                val message = "Этап $completed/$total • $label"
                _state.update { it.copy(dashboardMessage = message, healthScanMessage = message) }
            }
            try {
                val linkProbe = request("0100")
                val hasPositivePidBitmapResponse = linkProbe?.let { parser.hasSupportedPidBitmap(it, "00") } == true
                if (hasPositivePidBitmapResponse) {
                    _state.update { it.copy(supportedPids = parser.parseSupportedPids(linkProbe.orEmpty(), "00")) }
                }
                val negativeProbe = linkProbe?.let(parser::parseNegativeResponse)
                val linkFailure = linkProbe?.let(::isElmLinkFailureResponse) == true
                val noData = linkProbe?.let(::isElmNoDataResponse) == true
                _state.update { current ->
                    current.copy(ecuResponding = when {
                        hasPositivePidBitmapResponse || negativeProbe != null -> true
                        linkFailure -> false
                        else -> null
                    })
                }
                if (!hasPositivePidBitmapResponse) {
                    val message = when {
                        linkFailure -> "ЭБУ не отвечает: адаптер подключён, но не установил связь с блоком управления. Проверьте зажигание и OBD-II."
                        noData -> "ЭБУ вернул NO DATA на запрос 0100. Состояние связи не подтверждено; повторите проверку при включённом зажигании."
                        linkProbe == null -> "Не получен ответ на запрос 0100 (ошибка или таймаут). Состояние ЭБУ не подтверждено."
                        else -> "Адаптер подключён, но ЭБУ не подтвердил корректный ответ на запрос 0100"
                    }
                    _state.update {
                        it.copy(
                            dashboardMessage = message,
                            healthScanMessage = message,
                            healthScanCompletedAtMillis = null
                        )
                    }
                    log("Комплексная диагностика остановлена: ЭБУ не вернул положительный ответ 41 00 на запрос 0100")
                    return@launch
                }
                stage("готовность систем")
                request("0101")?.let { response ->
                    _state.update { it.copy(readiness = parser.parseReadiness(response)) }
                }

                stage("коды неисправностей")
                val modeCodes = linkedMapOf<Int, List<TroubleCode>>()
                listOf(3, 7, 10).forEach { mode ->
                    request(mode.toString(16).uppercase().padStart(2, '0'))?.let { response ->
                        val codes = when (mode) {
                            3 -> parser.parseMode03(response)
                            7 -> parser.parseMode07(response)
                            else -> parser.parseMode0A(response)
                        }.map(DtcCatalog::enrich)
                        val compact = response.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
                        val positiveService = when (mode) { 3 -> "43"; 7 -> "47"; else -> "4A" }
                        if (codes.isNotEmpty() || compact.contains(positiveService + "0000")) {
                            modeCodes[mode] = codes
                        }
                    }
                }
                if (modeCodes.isNotEmpty()) {
                    recordNewDtcEvents(modeCodes.values.flatten())
                    _state.update { current ->
                        current.copy(
                            troubleCodes = current.troubleCodes.filterNot { it.mode in modeCodes.keys } + modeCodes.values.flatten(),
                            troubleCodeModesRead = current.troubleCodeModesRead + modeCodes.keys
                        )
                    }
                }

                var skipMode09 = false
                stage("стоп-кадр")
                val hasStoredCodes = modeCodes[3]?.isNotEmpty() == true
                if (!hasStoredCodes) {
                    skipMode09 = true
                    log("Mode 02 пропущен: Mode 03 не подтвердил сохранённые DTC")
                    _state.update { it.copy(freezeFrame = null) }
                } else {
                    val mode02Map = request("0200")
                    val mode02Bitmap = mode02Map?.let(::parseMode02SupportedPids)
                    if (mode02Bitmap == null || "02" !in mode02Bitmap) {
                        skipMode09 = true
                        log("Mode 02 пропущен: карта 0200 отсутствует/неподдержана или PID 02 не заявлен")
                        _state.update { it.copy(freezeFrame = null) }
                    } else {
                        val frameDtcResponse = request("0202")
                        val trigger = frameDtcResponse?.let(parser::parseFreezeFrameDtc)?.let(DtcCatalog::enrich)
                        if (trigger == null) {
                            skipMode09 = true
                            log("Стоп-кадр пуст или 0202 не вернул корректный ответ; остальные 02xx пропущены")
                            _state.update { it.copy(freezeFrame = null) }
                        } else {
                            val snapshotPids = setOf("04", "05", "0C", "0D", "0F", "11", "42")
                            val definitions = catalog.filter {
                                val pid = it.pid.uppercase().padStart(2, '0')
                                pid in snapshotPids && pid in mode02Bitmap && pid in _state.value.supportedPids
                            }
                            val snapshotReadings = mutableListOf<ObdReading>()
                            definitions.forEach { definition ->
                                val pid = definition.pid.uppercase().padStart(2, '0')
                                request("02" + pid + "00")?.let { readingResponse ->
                                    parser.parseMode02Reading(readingResponse, definition)?.let(snapshotReadings::add)
                                }
                            }
                            _state.update { it.copy(freezeFrame = FreezeFrameSnapshot(trigger, snapshotReadings)) }
                        }
                    }
                }

                stage("бортовые тесты")
                request("05")?.let { response -> _state.update { it.copy(mode05Results = parser.parseMode05(response)) } }
                request("06")?.let { response -> _state.update { it.copy(mode06Results = parser.parseMode06(response)) } }

                stage("идентификация автомобиля")
                if (skipMode09) {
                    log("Mode 09 пропущен: стоп-кадр Mode 02 не подтверждён; дополнительные 09xx запросы не отправляются")
                } else {
                    val vinResponse = request("0902")
                    val candidates = vinResponse?.let(parser::parseMode09Vins).orEmpty()
                    if (candidates.isEmpty()) {
                        log("Mode 09: 0902 не вернул VIN; дополнительные 09xx запросы пропущены")
                    } else {
                    val vin = candidates.singleOrNull()
                    val calibration = request("0904").orEmpty()
                    val cvn = request("0906").orEmpty()
                    val ecuName = request("090A").orEmpty()
                    val identity = EcuIdentification(
                        calibrationIds = parser.parseMode09CalibrationIds(calibration),
                        calibrationVerificationNumbers = parser.parseMode09Cvns(cvn),
                        ecuName = parser.parseMode09EcuName(ecuName),
                        vinCandidates = candidates
                    )
                    _state.update { current ->
                        current.copy(
                            vehicleVin = vin,
                            ecuIdentification = identity.takeIf {
                                it.calibrationIds.isNotEmpty() || it.calibrationVerificationNumbers.isNotEmpty() ||
                                    it.ecuName != null || it.vinCandidates.isNotEmpty()
                            }
                        )
                    }
                    val selectedVehicle = _state.value.savedVehicles.firstOrNull {
                        it.id == _state.value.activeVehicleId
                    }
                    if (vin != null && selectedVehicle != null) {
                        if (selectedVehicle.vin.isBlank()) {
                            withContext(Dispatchers.IO) { sessionStore?.updateVehicleVin(selectedVehicle.id, vin) }
                            _state.update { current ->
                                current.copy(savedVehicles = current.savedVehicles.map {
                                    if (it.id == selectedVehicle.id) it.copy(vin = vin) else it
                                })
                            }
                        } else if (selectedVehicle.vin != vin) {
                            log("VIN подключённого автомобиля не совпадает с активным профилем гаража")
                        }
                    }
                    }
                }

                stage("самопроверка адаптера")
                val version = request("ATI")
                val description = request("ATDP")
                val number = request("ATDPN")
                val voltage = request("ATRV")
                if (version != null || description != null || number != null || voltage != null) {
                    val assessment = AdapterProtocolClassifier.assess(number.orEmpty())
                    _state.update {
                        it.copy(adapterDiagnostics = AdapterDiagnostics(
                            elmVersion = version.orEmpty().ifBlank { "Не сообщается" },
                            protocolDescription = description.orEmpty().ifBlank { "Не сообщается" },
                            protocolNumber = number.orEmpty().ifBlank { "Не сообщается" },
                            supplyVoltage = voltage.orEmpty().ifBlank { "Не сообщается" },
                            measuredAtMillis = System.currentTimeMillis(),
                            protocolAssessment = assessment.explanation,
                            adapterCapabilities = assessment.capabilities
                        ))
                    }
                }

                stage("поиск отвечающих OBD-II ЭБУ")
                try {
                    val exchanges = activeProtocol.executeSequence(
                        commands = listOf("ATH1", "0100"),
                        cleanupCommand = "ATH0"
                    )
                    exchanges.forEach(::logExchange)
                    val response = exchanges.firstOrNull { it.command == "0100" }?.response.orEmpty()
                    _state.update { it.copy(powertrainEcus = parser.parseEcuPidSupport(response)) }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    log("Поиск отвечающих OBD-II ЭБУ не выполнен: ${error.message ?: error::class.simpleName}")
                }

                val timestamp = System.currentTimeMillis()
                val completedState = _state.value
                val dtcSummary = if (completedState.troubleCodeModesRead.isEmpty()) {
                    "DTC не подтверждены: Mode 03/07/0A не вернули положительный ответ"
                } else {
                    val confirmedModes = completedState.troubleCodeModesRead
                        .sorted()
                        .joinToString("/") { "%02X".format(it) }
                    "DTC: ${completedState.troubleCodes.size} • подтверждены режимы: $confirmedModes"
                }
                val resultMessage = "Проверка завершена • $dtcSummary • ${DateFormat.getDateTimeInstance().format(Date(timestamp))}"
                _state.update {
                    it.copy(
                        busy = false,
                        healthScanMessage = resultMessage,
                        healthScanCompletedAtMillis = timestamp,
                        dashboardMessage = "Комплексная диагностика завершена"
                    )
                }
                log("Комплексная проверка OBD-II завершена; $dtcSummary")
            } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                val message = "Проверка завершилась с ошибкой: ${error.message ?: error::class.simpleName}"
                _state.update { it.copy(healthScanMessage = message, dashboardMessage = message) }
                log(message)
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }


    /** One-shot read-only pre-purchase scan. Unsupported services remain explicitly unverified. */
    fun runPrePurchaseInspection() {
        val activeProtocol = protocol
        if (activeProtocol == null) {
            log("Подключите адаптер для проверки перед покупкой")
            return
        }
        if (_state.value.busy || !prePurchaseCheckRunning.compareAndSet(false, true)) {
            log("Проверка перед покупкой уже выполняется; повторный запуск пропущен")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, prePurchaseInspection = null, dashboardMessage = "Проверка перед покупкой…") }
            val parser = ObdParser(catalog)
            val checks = linkedSetOf<String>()
            val warnings = mutableListOf<String>()
            var vin: String? = null
            var readiness: ReadinessStatus? = null
            var distance: Int? = null
            var runtime: Int? = null
            var pending = emptyList<TroubleCode>()
            var permanent = emptyList<TroubleCode>()
            suspend fun read(command: String): String? = try {
                activeProtocol.execute(command).also(::logExchange).response
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { warnings += "$command: ${error.message ?: "нет ответа"}"; null }
            try {
                read("0902")?.let { response ->
                    vin = parser.parseMode09Vins(response).singleOrNull()
                    if (vin != null) checks += "VIN OBD-II"
                }
                if (_state.value.detectedLinkProtocol in setOf(DetectedLinkProtocol.CAN_11BIT_500K, DetectedLinkProtocol.CAN_29BIT_500K, DetectedLinkProtocol.CAN_11BIT_250K, DetectedLinkProtocol.CAN_29BIT_250K)) {
                    read("22F190")?.let { response ->
                        val compact = response.uppercase().filterNot(Char::isWhitespace)
                        if (compact.contains("62F190")) checks += "VIN UDS"
                        val udsVin = InspectionObdParser.udsVin(response)
                        if (udsVin != null) vin = udsVin
                    }
                }
                read("0101")?.let { response ->
                    val compact = response.uppercase().filterNot(Char::isWhitespace)
                    if (compact.contains("4101")) checks += "Готовность мониторов"
                    readiness = parser.parseReadiness(response)
                }
                read("0131")?.let { response ->
                    distance = InspectionObdParser.distanceSinceClear(response)
                    if (distance != null) checks += "Пробег после сброса"
                }
                read("014E")?.let { response ->
                    runtime = InspectionObdParser.runtimeSinceEngineStartMinutes(response)
                    if (runtime != null) checks += "Время работы после сброса"
                }
                read("07")?.let { response ->
                    pending = parser.parseMode07(response).map(DtcCatalog::enrich)
                    if (response.uppercase().filterNot(Char::isWhitespace).contains("47")) checks += "Ожидающие DTC (07)"
                }
                read("0A")?.let { response ->
                    permanent = parser.parseMode0A(response).map(DtcCatalog::enrich)
                    if (response.uppercase().filterNot(Char::isWhitespace).contains("4A")) checks += "Постоянные DTC (0A)"
                }
                if (readiness == null) warnings += "Статус мониторов не получен"
                if (distance == null) warnings += "PID 31 не поддерживается или не вернул данные"
                if (runtime == null) warnings += "PID 4E не поддерживается или не вернул данные"
                val result = PrePurchaseInspection(vin, readiness, distance, runtime, pending.map { it.code }, permanent.map { it.code }, checks, warnings)
                _state.update { it.copy(prePurchaseInspection = result, vehicleVin = vin ?: it.vehicleVin, dashboardMessage = result.verdict) }
                log("Проверка перед покупкой: ${result.verdict}. Поддержано проверок: ${checks.size}")
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { log("Ошибка проверки перед покупкой: ${error.message ?: "неизвестная ошибка"}") }
            finally {
                prePurchaseCheckRunning.set(false)
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /**
     * Single voltage source for battery tests. Once PID 42 is rejected in this
     * ElmProtocol session, never issue 0142 again; read adapter voltage via ATRV.
     */
    private suspend fun readSessionVoltage(activeProtocol: ElmProtocol): Pair<Double, String>? {
        if (!pid42AtrvFallbackRequired && !activeProtocol.isPidUnsupported("42")) {
            val response = runCatching {
                activeProtocol.execute("0142").also(::logExchange).response
            }.getOrNull()
            val ecuVoltage = response?.let(InspectionObdParser::voltagePid42)
            if (ecuVoltage != null) return ecuVoltage to "PID 42 (ЭБУ)"
            if (activeProtocol.isPidUnsupported("42")) {
                pid42AtrvFallbackRequired = true
                log("ЭБУ явно отклонил PID 42; тест АКБ переключён на ATRV до конца сессии, повторный 0142 отключён.")
            }
        }
        val atrv = runCatching {
            activeProtocol.execute("ATRV").also(::logExchange).response
        }.getOrNull()
        val adapterVoltage = atrv?.let(::parseAtrvVoltage)
        return adapterVoltage?.let { it to "ATRV (напряжение адаптера/бортсети)" }
    }

    /** Captures resting/idle voltage, or samples the cranking transient for 10 seconds. */
    fun captureBatteryStage(stage: String) {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy || stage !in setOf("rest", "crank", "idle")) {
            if (activeProtocol == null) log("Подключите адаптер для теста АКБ")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, batteryTestMessage = when(stage) { "rest" -> "Измерение напряжения покоя…"; "crank" -> "Запустите двигатель: измеряется просадка напряжения…"; else -> "Измерение зарядки на холостом ходу…" }) }
            try {
                suspend fun voltage(): Pair<Double, String>? = readSessionVoltage(activeProtocol)
                val samples = mutableListOf<Double>()
                var source: String? = null
                if (stage == "crank") {
                    val deadline = System.nanoTime() + 10_000_000_000L
                    while (System.nanoTime() < deadline && transport?.isConnected() == true) {
                        voltage()?.let { (value, label) -> samples += value; source = label }
                        delay(250)
                    }
                } else {
                    voltage()?.let { (value, label) -> samples += value; source = label }
                }
                if (samples.isEmpty()) {
                    _state.update { it.copy(batteryTestMessage = "Напряжение не получено. Проверьте поддержку PID 42 и адаптер.") }
                } else if (stage == "crank" && samples.size < 2) {
                    _state.update { current ->
                        current.copy(
                            batteryTest = current.batteryTest.copy(crankingMinimumVoltage = null),
                            batteryTestMessage = "Для оценки пусковой просадки нужно не менее двух отсчётов. Получен один; повторите этап пуска."
                        )
                    }
                } else {
                    val current = _state.value.batteryTest
                    val updated = when (stage) {
                        "rest" -> current.copy(restingVoltage = samples.average(), voltageSource = source)
                        "crank" -> current.copy(crankingMinimumVoltage = samples.minOrNull(), voltageSource = source)
                        else -> current.copy(chargingVoltage = samples.average(), voltageSource = source)
                    }
                    _state.update { it.copy(batteryTest = updated, batteryTestMessage = updated.verdict()) }
                }
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { _state.update { it.copy(batteryTestMessage = "Ошибка измерения: ${error.message ?: "неизвестная ошибка"}") } }
            finally { _state.update { it.copy(busy = false) } }
        }
    }

    /** Reads legacy oxygen-sensor monitor results (Mode 05); many CAN ECUs use Mode 06 instead. */
    fun readMode05() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Для чтения тестов кислородных датчиков Mode 05 подключите адаптер")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, mode05Results = emptyList(), dashboardMessage = "Чтение тестов кислородных датчиков…") }
            try {
                val exchange = activeProtocol.execute("05")
                logExchange(exchange)
                val results = ObdParser(catalog).parseMode05(exchange.response)
                _state.update {
                    it.copy(
                        mode05Results = results,
                        dashboardMessage = if (results.isEmpty()) "ЭБУ не вернул записи Mode 05 (для многих CAN ЭБУ это ожидаемо)" else "Получено тестов кислородных датчиков: ${results.size}"
                    )
                }
            } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                log("Ошибка чтения Mode 05: ${error.message ?: error::class.simpleName}")
                _state.update { it.copy(dashboardMessage = "Не удалось прочитать тесты кислородных датчиков") }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** Reads generic on-board monitor test results (Mode 06). Values remain raw absent verified ECU scaling. */
    fun readMode06() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Для чтения тестов Mode 06 подключите адаптер")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, mode06Results = emptyList(), dashboardMessage = "Чтение тестов бортовых мониторов…") }
            try {
                val exchange = activeProtocol.execute("06")
                logExchange(exchange)
                val results = ObdParser(catalog).parseMode06(exchange.response)
                _state.update {
                    it.copy(
                        mode06Results = results,
                        dashboardMessage = if (results.isEmpty()) "Корректные записи Mode 06 не получены" else "Получено тестов Mode 06: ${results.size}"
                    )
                }
            } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                log("Ошибка чтения Mode 06: ${error.message ?: error::class.simpleName}")
                _state.update { it.copy(dashboardMessage = "Не удалось прочитать результаты тестов мониторов") }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /**
     * Discovers responders to the standardized functional OBD-II PID 00 request.
     * This is a powertrain/emissions ECU scan, not a full-vehicle module scan.
     */
    private suspend fun discoverPowertrainResponders(
        activeProtocol: ElmProtocol,
        parser: ObdParser
    ) {
        _state.update {
            it.copy(
                powertrainEcus = emptyList(),
                powertrainEcuScanMessage = "Поиск отвечающих блоков двигателя OBD-II…"
            )
        }
        try {
            val exchanges = activeProtocol.executeSequence(
                commands = listOf("ATH1", "0100"),
                cleanupCommand = "ATH0"
            )
            exchanges.forEach(::logExchange)
            val response = exchanges.firstOrNull { it.command == "0100" }?.response.orEmpty()
            val responders = parser.parseEcuPidSupport(response)
            _state.update {
                it.copy(
                    powertrainEcus = responders,
                    powertrainEcuScanMessage = if (responders.isEmpty()) {
                        "Идентификаторы отдельных ЭБУ не получены. Это не означает отсутствие других блоков автомобиля."
                    } else {
                        "Найдено ответчиков силового агрегата OBD-II: ${responders.size}. Поиск не охватывает ABS, SRS и фирменные блоки."
                    }
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            log("Автопоиск ответчиков OBD-II недоступен: ${error.message ?: error::class.simpleName}")
            _state.update {
                it.copy(powertrainEcuScanMessage = "Автопоиск ответчиков OBD-II недоступен для этого адаптера")
            }
        }
    }

    /**
     * Read-only UDS scan of the standard 11-bit OBD physical address candidates.
     * This does not discover manufacturer-specific ABS/SRS/BCM addresses.
     */
    fun scanVehicleSystems() {
        val activeProtocol = protocol
        if (activeProtocol == null) {
            log("Для сканирования систем подключите адаптер")
            return
        }
        if (_state.value.busy || !vehicleSystemScanRunning.compareAndSet(false, true)) {
            log("Сканирование UDS уже выполняется; повторный запуск пропущен")
            return
        }
        val protocolNumber = when (_state.value.detectedLinkProtocol) {
            DetectedLinkProtocol.CAN_11BIT_500K -> "6"
            DetectedLinkProtocol.CAN_11BIT_250K -> "8"
            else -> null
        }
        val selected = protocolNumber?.let(VehicleSystemScan::protocolSelectionFor11BitCan)
        if (selected == null) {
            vehicleSystemScanRunning.set(false)
            val message = "Сканирование UDS доступно только при подтверждённом CAN 11 бит / 500 или 250 кбит/с."
            _state.update { it.copy(vehicleSystemScanMessage = message, vehicleSystemScanResults = emptyList()) }
            log(message)
            return
        }
        val scanStartedAtNanos = System.nanoTime()
        val previousScanStartedAtNanos = lastVehicleSystemScanStartedNanos.get()
        if (previousScanStartedAtNanos != 0L &&
            scanStartedAtNanos - previousScanStartedAtNanos < 1_000_000_000L
        ) {
            vehicleSystemScanRunning.set(false)
            log("Повторное сканирование UDS пропущено: выдержите не менее 1 секунды между запусками")
            return
        }
        lastVehicleSystemScanStartedNanos.set(scanStartedAtNanos)
        viewModelScope.launch {
            _state.update { it.copy(busy = true, vehicleSystemScanResults = emptyList(),
                vehicleSystemScanMessage = "Проверка физических адресов 7E0–7E7…") }
            val found = mutableListOf<VehicleEcuScanResult>()
            var checked = 0
            try {
                for (candidate in VehicleSystemScan.candidates) {
                    try {
                        val result = UdsDiagnosticClient(
                            activeProtocol, candidate.requestCanId,
                            protocolSelection = selected, restoreProtocolSelection = selected
                        ).readTroubleCodes()
                        checked++
                        log("UDS TX ${candidate.requestCanId}: ${result.request}")
                        log("UDS RX ${candidate.responseCanId}: ${result.rawResponse.ifBlank { "<нет ответа>" }}")
                        if (result.positiveResponse) {
                            found += VehicleEcuScanResult(candidate, UdsDtcParser.parse(result.rawResponse), result.rawResponse)
                            _state.update { it.copy(vehicleSystemScanResults = found.toList(),
                                vehicleSystemScanMessage = "Проверено $checked из 8 адресов • найдено ответчиков: ${found.size}") }
                        }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        log("Адрес ${candidate.requestCanId}: ${error.message ?: "нет ответа"}")
                    }
                }
                val message = if (found.isEmpty()) {
                    "Положительных ответов UDS 19 02 нет. Это не доказывает отсутствие ABS/SRS/BCM и других ECU."
                } else {
                    "Проверено $checked из 8 адресов • UDS-ответчиков: ${found.size}. Назначение блоков не определяется одним CAN ID."
                }
                _state.update { it.copy(vehicleSystemScanResults = found, vehicleSystemScanMessage = message) }
            } finally {
                vehicleSystemScanRunning.set(false)
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** Reads only public/read-only UDS identification DIDs from a confirmed responding ECU. */
    fun readVehicleEcuPassport(requestCanId: String) {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.vehicleSystemScanResults.none { it.candidate.requestCanId == requestCanId } || _state.value.busy) return
        val protocolNumber = when (_state.value.detectedLinkProtocol) {
            DetectedLinkProtocol.CAN_11BIT_500K -> "6"
            DetectedLinkProtocol.CAN_11BIT_250K -> "8"
            else -> return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val values = linkedMapOf<String, String>()
            try {
                listOf("F187", "F189", "F190", "F191").forEach { did ->
                    try {
                        val response = UdsDiagnosticClient(activeProtocol, requestCanId,
                            protocolSelection = protocolNumber, restoreProtocolSelection = protocolNumber)
                            .readDataByIdentifier(did)
                        if (response.positiveResponse) values[did] = response.rawResponse
                    } catch (error: CancellationException) { throw error }
                    catch (error: Exception) { log("DID $did: ${error.message ?: "нет ответа"}") }
                }
                _state.update { it.copy(vehicleEcuPassports = it.vehicleEcuPassports + (requestCanId to values)) }
            } finally { _state.update { it.copy(busy = false) } }
        }
    }

    fun scanPowertrainEcus() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Для поиска отвечающих ЭБУ OBD-II подключите адаптер")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                discoverPowertrainResponders(activeProtocol, ObdParser(catalog))
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** Reads adapter identity, reported settings and negotiated protocol without changing adapter state. */
    fun readAdapterDiagnostics() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Для проверки адаптера подключите его")
            return
        }
        val ecuLinkFailureMessage = _state.value.dashboardMessage.takeIf {
            it.contains("ЭБУ не отвечает", ignoreCase = true) ||
                it.contains("блок управления двигателя не отвечает", ignoreCase = true)
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    busy = true,
                    adapterDiagnostics = null,
                    adapterCompatibility = null,
                    dashboardMessage = ecuLinkFailureMessage ?: "Проверка адаптера…"
                )
            }
            try {
                // One atomic sequence prevents PID polling from interleaving; cleanup restores the user's protocol selection.
                val snapshot = _state.value
                val selectedProfileProtocol = snapshot.diagnosticProfiles
                    .firstOrNull { it.id == snapshot.selectedDiagnosticProfileId }?.protocol
                val restoreProtocol = if (selectedProfileProtocol.equals("kwp2000", ignoreCase = true)) {
                    "5"
                } else {
                    snapshot.elmProtocolSelection.takeIf { it.matches(Regex("[0-9]")) } ?: "0"
                }
                val m74SessionActive = activeDiagnosticProfile?.id == "lada-m74-kwp2000"
                val exchanges = activeProtocol.executeSequence(
                    listOf("ATDPN", "ATI", "AT@1", "ATAL", "ATPPS", "ATDP", "ATRV", "ATSP5"),
                    cleanupCommands = if (m74SessionActive) {
                        // Reapply the ECU address and re-enter the diagnostic session after ATSP5.
                        listOf("ATSH8110F1", "1081")
                    } else {
                        listOf("ATSP$restoreProtocol")
                    },
                    cleanupDelayMs = if (m74SessionActive) 250L else 0L
                )
                exchanges.forEach(::logExchange)
                val responses = exchanges.associate { it.command.uppercase() to it.response }
                val version = responses["ATI"].orEmpty()
                val adapterDescription = responses["AT@1"].orEmpty()
                val longMessages = responses["ATAL"].orEmpty()
                val programmableParameters = responses["ATPPS"].orEmpty()
                val description = responses["ATDP"].orEmpty()
                val number = responses["ATDPN"].orEmpty()
                val voltage = responses["ATRV"].orEmpty()
                val compatibility = ElmAdapterCompatibilityClassifier.assess(version, longMessages, programmableParameters)
                val assessment = AdapterProtocolClassifier.assess(number)
                val identity = AdapterIdentityClassifier.assess(
                    version,
                    adapterDescription,
                    _state.value.connectionLabel.orEmpty()
                )
                _state.update {
                    it.copy(
                        adapterCompatibility = compatibility,
                        adapterDiagnostics = AdapterDiagnostics(
                            elmVersion = version.ifBlank { "Не сообщается" },
                            protocolDescription = description.ifBlank { "Не сообщается" },
                            protocolNumber = number.ifBlank { "Не сообщается" },
                            supplyVoltage = voltage.ifBlank { "Не сообщается" },
                            measuredAtMillis = System.currentTimeMillis(),
                            protocolAssessment = assessment.explanation,
                            adapterCapabilities = assessment.capabilities,
                            adapterDescription = adapterDescription.ifBlank { "Не сообщается" },
                            programmableParameters = programmableParameters.ifBlank { "Не сообщаются" },
                            adapterIdentity = identity.identity,
                            transportChip = identity.transportChip,
                            compatibilityWarnings = identity.warnings,
                            documentedCompatibilitySummary = identity.documentedProfile?.let { profile ->
                                "${profile.model}: ELM327 AT=${profile.supportsElm327AtCommandSet}, ST=${profile.supportsExtendedStCommandSet}, MS/SW-CAN=${profile.supportsMsCanAndSwCan}"
                            },
                            documentedProtocols = identity.documentedProfile?.documentedProtocols?.toList().orEmpty(),
                            documentedCompatibilityEvidence = identity.documentedProfile?.evidence
                        ),
                        detectedLinkProtocol = assessment.linkProtocol,
                        dashboardMessage = ecuLinkFailureMessage ?: "Самопроверка адаптера завершена"
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                log("Ошибка самопроверки адаптера: " + (error.message ?: error::class.simpleName))
                _state.update { it.copy(dashboardMessage = "Не удалось проверить адаптер") }
            } finally {
                _state.update { it.copy(busy = false) }
                // Automatically read standardized Mode 09 identity on CAN after the
                // adapter self-check. M74 KWP identity is acquired in its confirmed
                // 10 81 -> 50 81 session path during connection.
                if (_state.value.detectedLinkProtocol in setOf(
                        DetectedLinkProtocol.CAN_11BIT_500K,
                        DetectedLinkProtocol.CAN_29BIT_500K,
                        DetectedLinkProtocol.CAN_11BIT_250K,
                        DetectedLinkProtocol.CAN_29BIT_250K
                    )
                ) {
                    readVehicleInfo()
                }
            }
        }
    }

    /** Clears generic stored/pending emissions DTCs after an explicit user confirmation. */
    fun clearStoredAndPendingCodes() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Для сброса Mode 04 подключите адаптер")
            return
        }
        val snapshot = _state.value
        val rpmTimestamp = snapshot.readingUpdatedAtMillis["0C"]
        val rpmIsFresh = rpmTimestamp != null && System.currentTimeMillis() - rpmTimestamp in 0L..3_000L
        val rpm = snapshot.readings["0C"]?.value.takeIf { rpmIsFresh }
        when (val gate = DiagnosticSafetyGate.evaluate(SafetyCommandCategory.DTC_CLEAR, rpm)) {
            SafetyGateResult.Allowed -> Unit
            is SafetyGateResult.Blocked -> {
                log(gate.reason)
                _state.update { it.copy(dashboardMessage = gate.reason) }
                return
            }
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, dashboardMessage = "Запрос сброса экологических ошибок…") }
            try {
                val exchange = activeProtocol.execute("04")
                logExchange(exchange)
                val acknowledged = ObdParser(catalog).parseClearDtcAcknowledgement(exchange.response)
                if (acknowledged) {
                    _state.update { current ->
                        current.copy(
                            troubleCodes = current.troubleCodes.filterNot { it.mode == 3 || it.mode == 7 },
                            troubleCodeModesRead = current.troubleCodeModesRead - setOf(3, 7),
                            // These Mode 01 counters are reset by Mode 04; avoid showing pre-clear values.
                            readings = current.readings - setOf("21", "30", "31", "4D", "4E"),
                            freezeFrame = null,
                            readiness = null,
                            mode05Results = emptyList(),
                            mode06Results = emptyList(),
                            dashboardMessage = "ЭБУ подтвердил сброс Mode 04. Постоянные ошибки сохранены; для готовности мониторов может потребоваться поездка."
                        )
                    }
                    log("ЭБУ подтвердил сброс Mode 04; постоянные ошибки сохранены")
                } else {
                    _state.update { it.copy(dashboardMessage = "ЭБУ не подтвердил сброс Mode 04; локальные данные об ошибках не очищены") }
                    log("Сброс Mode 04 не подтверждён ЭБУ")
                }
            } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                log("Ошибка сброса Mode 04: " + (error.message ?: error::class.simpleName))
                _state.update { it.copy(dashboardMessage = "Ошибка сброса Mode 04") }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** Reads the ECU's generic Mode 02 freeze-frame (frame 00). */
    fun readFreezeFrame() {
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Для чтения стоп-кадра подключите адаптер")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, freezeFrame = null, dashboardMessage = "Чтение данных стоп-кадра…") }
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
                    } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                        log("PID ${definition.pid} в стоп-кадре недоступен: ${error.message ?: error::class.simpleName}")
                    }
                }
                val snapshot = if (triggerCode != null || readings.isNotEmpty()) FreezeFrameSnapshot(triggerCode, readings) else null
                _state.update {
                    it.copy(freezeFrame = snapshot, dashboardMessage = if (snapshot == null)
                        "Корректные данные стоп-кадра Mode 02 не получены" else "Данные стоп-кадра обновлены")
                }
            } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                log("Ошибка чтения стоп-кадра Mode 02: ${error.message ?: error::class.simpleName}")
                _state.update { it.copy(dashboardMessage = "Не удалось прочитать стоп-кадр") }
            } finally { _state.update { it.copy(busy = false) } }
        }
    }

    fun readTroubleCodes() = readTroubleCodesForMode(3)

    fun readPendingTroubleCodes() = readTroubleCodesForMode(7)

    fun readPermanentTroubleCodes() = readTroubleCodesForMode(10)

    /** Read stored, pending and permanent DTC modes in one serialized pass. */
    fun readAllTroubleCodes() {
        val snapshot = _state.value
        val activeProtocol = protocol
        if (snapshot.selectedDiagnosticProfileId == "lada-m74-kwp2000" &&
            snapshot.detectedLinkProtocol in setOf(
                DetectedLinkProtocol.KWP2000_FAST_INIT,
                DetectedLinkProtocol.KWP2000_5_BAUD
            )
        ) {
            val notice = "DTC: для профиля M74 KWP2000 пока нет подтверждённой процедуры чтения ошибок. OBD Mode 03/07/0A не отправлялись."
            log(notice)
            _state.update { it.copy(dashboardMessage = notice) }
            return
        }
        if (activeProtocol == null || snapshot.busy) {
            log("Для чтения всех кодов ошибок подключите адаптер и дождитесь завершения текущей операции")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, dashboardMessage = "Чтение сохранённых, ожидающих и постоянных DTC…") }
            val parser = ObdParser(catalog)
            val readModes = linkedSetOf<Int>()
            val collected = mutableListOf<TroubleCode>()
            try {
                for (mode in listOf(3, 7, 10)) {
                    try {
                        val command = mode.toString(16).uppercase().padStart(2, '0')
                        val exchange = activeProtocol.execute(command)
                        logExchange(exchange)
                        val codes = when (mode) {
                            3 -> parser.parseMode03(exchange.response)
                            7 -> parser.parseMode07(exchange.response)
                            else -> parser.parseMode0A(exchange.response)
                        }.map(DtcCatalog::enrich)
                        val compact = exchange.response.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
                        val positiveService = when (mode) { 3 -> "43"; 7 -> "47"; else -> "4A" }
                        if (codes.isNotEmpty() || compact.contains(positiveService + "0000")) {
                            readModes += mode
                            collected += codes
                        }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        log("Ошибка чтения Mode $mode: ${error.message ?: error::class.simpleName}")
                    }
                }
                recordNewDtcEvents(collected)
                _state.update { current ->
                    current.copy(
                        troubleCodes = current.troubleCodes.filterNot { it.mode in readModes } + collected,
                        troubleCodeModesRead = current.troubleCodeModesRead + readModes,
                        dashboardMessage = "Прочитано режимов DTC: ${readModes.size}/3 • кодов: ${collected.size}"
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                log("Ошибка комплексного чтения DTC: ${error.message ?: error::class.simpleName}")
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    private fun readTroubleCodesForMode(mode: Int) {
        val snapshot = _state.value
        val activeProtocol = protocol
        if (snapshot.selectedDiagnosticProfileId == "lada-m74-kwp2000" &&
            snapshot.detectedLinkProtocol in setOf(
                DetectedLinkProtocol.KWP2000_FAST_INIT,
                DetectedLinkProtocol.KWP2000_5_BAUD
            )
        ) {
            val notice = "DTC: для профиля M74 KWP2000 не подтверждён режим чтения $mode; запрос не отправлен."
            log(notice)
            _state.update { it.copy(dashboardMessage = notice) }
            return
        }
        if (activeProtocol == null || snapshot.busy) {
            log("Для чтения кодов ошибок подключите адаптер")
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
                recordNewDtcEvents(codes)
                val compact = exchange.response.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
                val positiveService = when (mode) { 3 -> "43"; 7 -> "47"; 10 -> "4A"; else -> "" }
                val confirmedResponse = codes.isNotEmpty() || compact.contains(positiveService + "0000")
                _state.update { current ->
                    val retained = current.troubleCodes.filterNot { it.mode == mode }
                    current.copy(
                        troubleCodes = retained + codes,
                        troubleCodeModesRead = if (confirmedResponse) current.troubleCodeModesRead + mode else current.troubleCodeModesRead,
                        dashboardMessage = if (codes.isEmpty()) {
                            "ЭБУ не вернул общие коды ошибок Mode $mode; это не исключает другие неисправности"
                        } else {
                            "Получено общих кодов ошибок Mode $mode: ${codes.size}"
                        }
                    )
                }
            } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                log("Ошибка чтения кодов Mode $mode: ${error.message ?: error::class.simpleName}")
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /**
     * Expert terminal entry accepts complete byte-aligned HEX services. The UI
     * requires a per-command confirmation for reset/write/actuator service IDs.
     */
    fun executeManualReadOnlyCommand(rawCommand: String) {
        val command = rawCommand.uppercase().filterNot(Char::isWhitespace)
        // Expert terminal accepts adapter AT commands (including ATSH/ATSP) and
        // complete byte-aligned diagnostic payloads. Risky ECU services are confirmed
        // per command in the UI before they reach the adapter.
        val adapterCommand = Regex("AT[A-Z0-9@.]{0,30}").matches(command)
        val diagnosticHex = Regex("(?:[0-9A-F]{2}){1,32}").matches(command)
        if (!(adapterCommand || diagnosticHex)) {
            log("Терминал: введите AT-команду или HEX-последовательность целыми байтами (1–32 байта)")
            return
        }
        val activeProtocol = protocol
        if (activeProtocol == null || _state.value.busy) {
            log("Терминал: подключите адаптер и дождитесь завершения текущей операции")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                val exchange = activeProtocol.execute(command)
                logExchange(exchange)
                _state.update { it.copy(dashboardMessage = "Терминал: получен ответ на $command") }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                log("Терминал $command: ${error.message ?: error::class.simpleName}")
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    fun testAtz() {
        if (_state.value.busy) return
        val activeProtocol = protocol
        if (activeProtocol == null) {
            log("Сначала подключите адаптер")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                logExchange(activeProtocol.testAtz())
            } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                log("Ошибка ATZ: ${error.message ?: error::class.simpleName}")
                _state.update { it.copy(connected = transport?.isConnected() == true) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    fun disconnect() {
        // Disconnect is an emergency stop for an active operation, not an action
        // that should be rejected merely because the UI is busy.
        reconnectJob?.cancel()
        reconnectJob = null
        connectionJob?.cancel()
        connectionJob = null
        connectingTransport = null
        pollingJob?.cancel()
        pollingJob = null
        val oldTransport = transport
        transport = null
        protocol = null
        activeDiagnosticProfile = null
        val sessionId = activeSessionId
        activeSessionId = null
        viewModelScope.launch {
            try {
                // Close the transport before disk/session cleanup so blocked adapter
                // commands are interrupted promptly.
                oldTransport?.disconnect()
                if (sessionId != null) {
                    sessionStore?.let { store ->
                        withContext(Dispatchers.IO) { store.finishSession(sessionId, System.currentTimeMillis()) }
                    }
                }
                log("Соединение разорвано")
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                log("Ошибка отключения: ${error.message}")
            } finally {
                _state.update {
                    it.copy(
                        busy = false,
                        connected = false,
                        reconnecting = false,
                        reconnectAttempt = 0,
                        connectionLabel = null,
                        ecuResponding = null,
                        detectedLinkProtocol = null,
                        j1939Dm1Message = null,
                        latestLiveSample = null,
                        latestSessionVoltage = null,
                        readings = emptyMap(),
                        readingUpdatedAtMillis = emptyMap(),
                            readingLatencyMillis = emptyMap(),
                        supportedPids = emptySet(),
                        powertrainEcus = emptyList(),
                        powertrainEcuScanMessage = null,
                        troubleCodes = emptyList(),
                        troubleCodeModesRead = emptySet(),
                        vehicleVin = null,
                        ecuIdentification = null,
                        readiness = null,
                        freezeFrame = null,
                        mode06Results = emptyList(),
                        adapterDiagnostics = null,
                        isRecording = false,
                        dashboardMessage = "Адаптер отключён"
                    )
                }
            }
            refreshSavedSessions()
        }
    }

    fun saveBestAccelerationRecord(targetKmh: Int, elapsedMillis: Long) {
        if (targetKmh !in setOf(60, 80, 100) || elapsedMillis <= 0L) return
        val store = drivingToolsStore ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { store.saveBestAccelerationRecord(targetKmh, elapsedMillis) }
                .onFailure { log("Не удалось сохранить рекорд разгона: ${it.message}") }
        }
    }

    fun updateTripComputerSettings(settings: TripComputerSettings) {
        if (!settings.fuelPriceRublesPerUnit.isFinite() || settings.fuelPriceRublesPerUnit < 0.0 ||
            !settings.fuelFlowCorrectionFactor.isFinite() || settings.fuelFlowCorrectionFactor !in 0.1..3.0
        ) return
        _state.update { it.copy(tripComputerSettings = settings) }
        val store = drivingToolsStore ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { store.saveTripComputerSettings(settings) }
                .onFailure { log("Не удалось сохранить настройки борткомпьютера: ${it.message}") }
        }
    }

    fun setRecording(enabled: Boolean) {
        if (enabled) {
            if (_state.value.isRecording || _state.value.busy) return
            val store = sessionStore
            if (store == null) {
                log("Локальное хранилище сеансов не инициализировано")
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
                    val id = withContext(Dispatchers.IO) { store.startSession(startedAt, sessionVin, sessionVehicleId, current.dataSource.csvTag) }
                    activeSessionId = id
                    _state.update { it.copy(isRecording = true, busy = false, liveHistory = emptyList(), minMaxReadings = emptyMap(), telemetryEventMarkers = emptyList()) }
                    log("Запись параметров начата • сеанс №" + id)
                    refreshSavedSessions()
                } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                    _state.update { it.copy(busy = false, isRecording = false) }
                    log("Не удалось начать запись сеанса: " + (error.message ?: "неизвестная ошибка"))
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
                    } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                        log("Не удалось завершить сеанс записи: " + (error.message ?: "неизвестная ошибка"))
                    }
                }
            }
            log("Запись параметров приостановлена")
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
                val (samples, markers) = withContext(Dispatchers.IO) {
                    store.loadSamples(sessionId) to store.loadEventMarkers(sessionId)
                }
                _state.update {
                    it.copy(
                        selectedSessionId = sessionId,
                        selectedSessionSamples = samples,
                        selectedSessionEventMarkers = markers,
                        comparisonSessionId = null,
                        comparisonSessionSamples = emptyList()
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                log("Не удалось открыть сохранённый сеанс: " + (error.message ?: "неизвестная ошибка"))
            }
        }
    }

    fun compareSavedSessions(sessionId: Long) {
        val primaryId = _state.value.selectedSessionId ?: return
        if (sessionId == primaryId) return
        val store = sessionStore ?: return
        viewModelScope.launch {
            try {
                val samples = withContext(Dispatchers.IO) { store.loadSamples(sessionId) }
                _state.update {
                    if (it.selectedSessionId == primaryId) it.copy(
                        comparisonSessionId = sessionId,
                        comparisonSessionSamples = samples
                    ) else it
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                log("Не удалось загрузить сеанс для сравнения: " + (error.message ?: "неизвестная ошибка"))
            }
        }
    }

    fun clearSessionComparison() = _state.update {
        it.copy(comparisonSessionId = null, comparisonSessionSamples = emptyList())
    }

    fun closeSavedSession() = _state.update {
        it.copy(selectedSessionId = null, selectedSessionSamples = emptyList(), selectedSessionEventMarkers = emptyList(),
            comparisonSessionId = null, comparisonSessionSamples = emptyList())
    }

    fun deleteSavedSession(sessionId: Long) {
        if (activeSessionId == sessionId) {
            log("Перед удалением активного сеанса остановите запись")
            return
        }
        val store = sessionStore ?: return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { store.deleteSession(sessionId) }
                _state.update {
                    val remaining = it.savedSessions.filterNot { session -> session.id == sessionId }
                    if (it.selectedSessionId == sessionId) it.copy(
                        savedSessions = remaining,
                        selectedSessionId = null,
                        selectedSessionSamples = emptyList(),
                        selectedSessionEventMarkers = emptyList(),
                        comparisonSessionId = null,
                        comparisonSessionSamples = emptyList()
                    ) else if (it.comparisonSessionId == sessionId) it.copy(
                        savedSessions = remaining,
                        comparisonSessionId = null,
                        comparisonSessionSamples = emptyList()
                    ) else it.copy(savedSessions = remaining)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                log("Не удалось удалить сохранённый сеанс: " + (error.message ?: "неизвестная ошибка"))
            }
        }
    }

    fun exportSessionCsv(sessionId: Long, onReady: (String) -> Unit) {
        val store = sessionStore ?: return
        viewModelScope.launch {
            try {
                val samples = withContext(Dispatchers.IO) { store.loadSamples(sessionId) }
                val source = _state.value.savedSessions.firstOrNull { it.id == sessionId }?.dataSource ?: TelemetryDataSource.REAL_ECU.csvTag
                val csv = SessionCsvExporter.toCsv(samples, source)
                onReady(csv)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                log("Не удалось экспортировать CSV: " + (error.message ?: "неизвестная ошибка"))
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
                val snapshotState = _state.value
                val correlation = com.example.elmdiag.domain.DtcCorrelationEngine.analyze(snapshotState.troubleCodes, snapshotState.readings).firstOrNull()
                val snapshot = com.example.elmdiag.data.SessionDiagnosticSnapshot(
                    vin = snapshotState.vehicleVin ?: session.vin,
                    ecuPartNumber = snapshotState.ecuIdentification?.partNumbers?.firstOrNull(),
                    ecuSoftwareVersion = snapshotState.ecuIdentification?.softwareVersions?.firstOrNull(), calibrationDate = null,
                    dtcCodes = snapshotState.troubleCodes.map { it.code }.distinct().sorted(),
                    mainConclusion = correlation?.summary ?: if (snapshotState.troubleCodes.isEmpty()) "В считанном списке OBD-II нет кодов; это не подтверждает проверку ABS, SRS или АКПП." else "Обнаружены коды: " + snapshotState.troubleCodes.joinToString { it.code } + ". Проверьте расшифровку и первичные причины.",
                    moduleStatuses = mapOf(
                        "Двигатель (OBD-II)" to if (snapshotState.troubleCodeModesRead.isNotEmpty()) "Проверен: режимы " + snapshotState.troubleCodeModesRead.sorted().joinToString() else "Не проверен",
                        "АКПП" to "Не проверен отдельным запросом к TCM", "ABS" to "Не проверен", "SRS" to "Не проверен"
                    ), capturedAtMillis = System.currentTimeMillis()
                )
                onReady(SessionReportExporter.build(session, vehicle, samples, snapshot))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                log("Не удалось подготовить PDF-отчёт: " + (error.message ?: "неизвестная ошибка"))
            }
        }
    }

    fun selectChartPid(pid: String) {
        _state.update { it.copy(selectedChartPid = pid.uppercase()) }
    }

    fun clearLiveHistory() = _state.update { it.copy(liveHistory = emptyList()) }

    fun clearLogs() {
        adapterLogClearRequested = true
        _state.update { it.copy(logs = emptyList()) }
        adapterLogWrites.trySend(AdapterLogWrite.Clear)
    }

    /** Returns a bounded, privacy-filtered support log suitable for sharing with the developer. */
    fun connectionSupportLog(): String {
        val snapshot = _state.value
        val privacyFiltered = com.example.elmdiag.domain.SupportLogRedactor
            .redact(snapshot.logs.joinToString("\n") { it.text })
            .takeLast(300_000)
        return buildString {
            appendLine("АВТОСКАН РФ • журнал подключения")
            appendLine("Время: ${DateFormat.getDateTimeInstance().format(Date())}")
            appendLine("Адаптер: ${com.example.elmdiag.domain.SupportLogRedactor.redact(snapshot.connectionLabel ?: "не определён")}")
            appendLine("Причина: ${com.example.elmdiag.domain.SupportLogRedactor.redact(snapshot.connectionFailure ?: "не указана")}")
            appendLine("Профиль таймингов: ${snapshot.adapterTimingProfile.title}")
            appendLine("--- События сеанса (VIN, IP и MAC замаскированы) ---")
            append(privacyFiltered)
        }
    }

    /** Builds a privacy-redacted support report with device, profile and in-memory TX/RX history. */
    fun developerSupportReport(appVersion: String, deviceModel: String, androidVersion: String): String {
        val snapshot = _state.value
        val vehicle = snapshot.savedVehicles.firstOrNull { it.id == snapshot.activeVehicleId }
        val selectedProfile = snapshot.diagnosticProfiles.firstOrNull { it.id == snapshot.selectedDiagnosticProfileId }
        val rawLog = snapshot.logs.joinToString("\n") { line ->
            when {
                line.isCommand -> "TX > " + line.text.removePrefix("> ").trim()
                line.text.trimStart().startsWith("<") -> "RX < " + line.text.trim().removePrefix("<").trim()
                else -> "INFO " + line.text
            }
        }
        val safeLog = com.example.elmdiag.domain.SupportLogRedactor.redact(rawLog)
        val adapterVerdict = snapshot.adapterCompatibility?.message
            ?: snapshot.adapterDiagnostics?.adapterIdentity
            ?: "Тест адаптера ещё не выполнялся"
        return buildString {
            appendLine("АВТОСКАН РФ — отчёт для разработчика")
            appendLine("Версия приложения: $appVersion")
            appendLine("Телефон: $deviceModel")
            appendLine("Android: $androidVersion")
            appendLine("Подключение: ${com.example.elmdiag.domain.SupportLogRedactor.redact(snapshot.connectionLabel ?: "не подключено")}")
            appendLine("Автомобиль: ${vehicle?.displayName ?: "не выбран"}")
            appendLine("Профиль ЭБУ: ${selectedProfile?.name ?: snapshot.selectedDiagnosticProfileId}")
            appendLine("Вердикт адаптера: $adapterVerdict")
            appendLine("Напряжение адаптера: ${snapshot.adapterDiagnostics?.supplyVoltage ?: "нет данных"}")
            appendLine("Время отчёта: ${DateFormat.getDateTimeInstance().format(Date())}")
            appendLine("--- ЖУРНАЛ TX / RX ---")
            append(safeLog.ifBlank { "Журнал пока пуст" })
        }
    }

    private fun logExchange(exchange: ElmExchange) {
        log("> ${exchange.command}", command = true)
        log("< ${exchange.response}")
    }

    fun clearDiagnosticError() {
        _state.update { it.copy(lastDiagnosticError = null) }
    }

    private fun log(message: String, command: Boolean = false) {
        val line = TerminalLine(message, command)
        val lower = message.lowercase()
        val looksLikeError = listOf("ошибка", "не удалось", "исключение", "exception", "failed", "timeout")
            .any(lower::contains)
        _state.update {
            it.copy(
                logs = (it.logs + line).takeLast(MAX_ADAPTER_LOG_EVENTS),
                lastDiagnosticError = if (looksLikeError) message else it.lastDiagnosticError
            )
        }
        adapterLogWrites.trySend(AdapterLogWrite.Append(StoredAdapterLog(line.timestampMillis, line.text, line.isCommand)))
    }

    override fun onCleared() {
        adapterLogWrites.close()
        runCatching { toneGenerator?.release() }
        toneGenerator = null
        pollingJob?.cancel()
        val oldTransport = transport
        transport = null
        protocol = null
        oldTransport?.let { adapter ->
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { adapter.disconnect() }
            }
        }
    }
}
