package com.example.elmdiag.domain

/**
 * Read-only dashboard presets. Keys are canonical runtime reading identifiers; a preset
 * never causes an unsupported PID or OEM request to be sent.
 */
enum class DiagnosticPreset(val title: String, val readingKeys: List<String>) {
    ENGINE_START("Запуск двигателя", listOf("0C", "42", "05", "0A")),
    FUEL_TRIM("Топливная система и смесь", listOf("06", "07", "14", "15", "1F", "04")),
    INTAKE_AIR("Впуск и воздух", listOf("10", "0B", "11", "0F")),
    IGNITION("Зажигание и цилиндры", listOf("0E")),
    ALL_ACTIVE("Все активные датчики", emptyList());

    /** Only standard Mode 01 PIDs are returned; OEM-only signals are never guessed. */
    fun prioritize(availableKeys: Set<String>): List<String> =
        if (this == ALL_ACTIVE) availableKeys.sorted()
        else readingKeys.filter { it in availableKeys }
}

enum class EcuPassportFamily(val label: String) {
    LADA_M74("ВАЗ / Итэлма M74 / M74.5"),
    BOSCH_M797_OR_ME1797("Bosch M7.9.7 / ME17.9.7"),
    JANVAR_72("Январь 7.2"),
    M86("Итэлма M86"),
    MIKAS("Микас 11 / 12"),
    UNKNOWN("Семейство не определено")
}

/**
 * Heuristic passport-prefix match only. A prefix is not a unique ECU identity and must not
 * enable OEM commands or byte layouts without confirming the complete part/software number.
 */
object EcuPassportFamilyClassifier {
    fun classify(passport: String?): EcuPassportFamily {
        val normalized = passport?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
            ?: return EcuPassportFamily.UNKNOWN
        return when {
            normalized.startsWith("I48") || normalized.startsWith("I4") -> EcuPassportFamily.LADA_M74
            normalized.startsWith("B1") || normalized.startsWith("B5") -> EcuPassportFamily.BOSCH_M797_OR_ME1797
            normalized.startsWith("A2") || normalized.startsWith("I2") -> EcuPassportFamily.JANVAR_72
            normalized.startsWith("I7") -> EcuPassportFamily.M86
            normalized.startsWith("M11") || normalized.startsWith("M12") -> EcuPassportFamily.MIKAS
            else -> EcuPassportFamily.UNKNOWN
        }
    }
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
