package com.example.elmdiag.domain

/**
 * Read-only dashboard presets. Keys are canonical runtime reading identifiers; a preset
 * never causes an unsupported PID or OEM request to be sent.
 */
enum class DiagnosticPreset(val title: String, val readingKeys: List<String>) {
    ENGINE_START("Запуск двигателя", listOf("0C", "42", "05", "0A", "immobilizer.status")),
    FUEL_TRIM("Топливная система и смесь", listOf("06", "07", "14", "15", "1F", "04")),
    INTAKE_AIR("Впуск и воздух", listOf("10", "0B", "11", "RXX", "0F")),
    IGNITION("Зажигание и цилиндры", listOf("0E", "misfire.cylinder.1", "misfire.cylinder.2", "misfire.cylinder.3", "misfire.cylinder.4", "knock.status")),
    ALL_ACTIVE("Все активные датчики", emptyList());

    fun prioritize(availableKeys: Set<String>): List<String> =
        if (this == ALL_ACTIVE) availableKeys.sorted()
        else readingKeys.filter { it in availableKeys }
}

/** Per-session extrema for real, finite sensor samples only. */
data class MinMaxReading(val current: Double, val minimum: Double, val maximum: Double)

class SessionMinMaxTracker {
    private val values = linkedMapOf<String, MinMaxReading>()

    fun record(key: String, value: Double): MinMaxReading? {
        if (key.isBlank() || !value.isFinite()) return null
        val previous = values[key]
        return MinMaxReading(
            current = value,
            minimum = previous?.minimum?.let { minOf(it, value) } ?: value,
            maximum = previous?.maximum?.let { maxOf(it, value) } ?: value
        ).also { values[key] = it }
    }

    fun snapshot(): Map<String, MinMaxReading> = values.toMap()

    fun reset() = values.clear()
}

enum class VehicleElectricalSystem(val minimumDisplayVolts: Double, val maximumDisplayVolts: Double,
                                   val normalMinimumVolts: Double, val normalMaximumVolts: Double) {
    TWELVE_VOLT(0.0, 18.0, 12.2, 14.8),
    TWENTY_FOUR_VOLT(18.0, 32.0, 24.0, 28.4)
}

object VehicleElectricalSystemDetector {
    fun fromAdapterVoltage(volts: Double?): VehicleElectricalSystem? {
        if (volts == null || !volts.isFinite() || volts < 0.0) return null
        return if (volts > 18.0) VehicleElectricalSystem.TWENTY_FOUR_VOLT
        else VehicleElectricalSystem.TWELVE_VOLT
    }
}

enum class SafetyCommandCategory { DTC_CLEAR, ECU_RESET, ADAPTATION, ACTUATOR_TEST }

sealed interface SafetyGateResult {
    data object Allowed : SafetyGateResult
    data class Blocked(val reason: String) : SafetyGateResult
}

/**
 * Fail-closed gate for commands that can erase evidence or alter ECU state.
 * Unknown/stale RPM is not treated as a stopped engine.
 */
object DiagnosticSafetyGate {
    const val ENGINE_RUNNING_WARNING =
        "Для безопасного выполнения заглушите двигатель и включите зажигание"
    const val RPM_UNAVAILABLE_WARNING =
        "Не удалось подтвердить остановку двигателя: проверьте актуальные обороты"

    fun evaluate(category: SafetyCommandCategory, rpm: Double?): SafetyGateResult {
        // All categories share the same engine-stopped precondition; category is retained
        // so call sites must classify the operation explicitly before requesting a gate.
        when (category) {
            SafetyCommandCategory.DTC_CLEAR,
            SafetyCommandCategory.ECU_RESET,
            SafetyCommandCategory.ADAPTATION,
            SafetyCommandCategory.ACTUATOR_TEST -> Unit
        }
        if (rpm == null || !rpm.isFinite() || rpm < 0.0) {
            return SafetyGateResult.Blocked(RPM_UNAVAILABLE_WARNING)
        }
        return if (rpm > 0.0) SafetyGateResult.Blocked(ENGINE_RUNNING_WARNING)
        else SafetyGateResult.Allowed
    }
}

enum class TelemetryMarkerKind { MANUAL, NEW_DTC }

data class TelemetryEventMarker(
    val timestampMillis: Long,
    val kind: TelemetryMarkerKind,
    val label: String,
    val dtcCode: String? = null
) {
    init {
        require(timestampMillis >= 0L)
        require(label.isNotBlank())
        require(dtcCode == null || dtcCode.matches(Regex("[PBCU][0-3][0-9A-F]{3}")))
    }
}
