package com.example.elmdiag.domain

/**
 * Safety policy for future ECU-specific active tests.
 *
 * This module only validates/serializes a procedure contract. It intentionally does not send
 * diagnostic traffic. A live executor must additionally implement a watchdog, periodic
 * TesterPresent and unconditional return-control-to-ECU in its transport lifecycle.
 */
enum class DiagnosticControlProtocol { KWP2000, UDS }
enum class RequiredEngineState { ANY, RUNNING, STOPPED }

data class VehicleSafetySnapshot(
    val speedKph: Double?,
    val engineRunning: Boolean?,
    val ignitionOn: Boolean?,
    val parkingBrakeApplied: Boolean?,
    val transmissionSecured: Boolean?
)

data class DiagnosticSafetyRequirements(
    val requiredEngineState: RequiredEngineState,
    val requireZeroSpeed: Boolean = true,
    val requireParkingBrake: Boolean = true,
    val requireSecuredTransmission: Boolean = true,
    val requireIgnitionOn: Boolean = true
)

data class DiagnosticSafetyDecision(val allowed: Boolean, val reasons: List<String>)

object DiagnosticProcedureSafety {
    fun evaluate(
        profile: DiagnosticProfile,
        capability: String,
        physicalEcuAddressVerified: Boolean,
        vehicle: VehicleSafetySnapshot,
        requirements: DiagnosticSafetyRequirements
    ): DiagnosticSafetyDecision {
        val reasons = mutableListOf<String>()
        if (!profile.verified || profile.evidence.isNullOrBlank()) reasons += "Профиль ЭБУ не подтверждён"
        if (capability !in profile.capabilities) reasons += "Профиль не разрешает эту операцию"
        if (!physicalEcuAddressVerified) reasons += "Физический адрес ЭБУ не подтверждён"
        if (requirements.requireZeroSpeed) {
            val speed = vehicle.speedKph
            if (speed == null || !speed.isFinite() || speed > 0.5 || speed < 0.0) reasons += "Требуется подтверждённая скорость 0 км/ч"
        }
        if (requirements.requireParkingBrake && vehicle.parkingBrakeApplied != true) reasons += "Не подтверждён стояночный тормоз"
        if (requirements.requireSecuredTransmission && vehicle.transmissionSecured != true) reasons += "Не подтверждено безопасное положение трансмиссии"
        if (requirements.requireIgnitionOn && vehicle.ignitionOn != true) reasons += "Зажигание должно быть включено"
        when (requirements.requiredEngineState) {
            RequiredEngineState.RUNNING -> if (vehicle.engineRunning != true) reasons += "Двигатель должен работать"
            RequiredEngineState.STOPPED -> if (vehicle.engineRunning != false) reasons += "Двигатель должен быть остановлен"
            RequiredEngineState.ANY -> Unit
        }
        return DiagnosticSafetyDecision(reasons.isEmpty(), reasons)
    }
}

/**
 * Declarative, bounded control request. No I/O is performed by this type.
 * KWP2000: 30 + localIdentifier + controlParameter + optional data.
 * UDS: 2F + two-byte DID + controlParameter + optional data.
 */
data class ActuatorControlContract(
    val protocol: DiagnosticControlProtocol,
    val identifier: String,
    val activationParameter: String,
    val activationData: String = "",
    val releaseParameter: String = "00",
    val testerPresentIntervalMs: Long = 1_750,
    val maxHoldDurationMs: Long = 30_000
) {
    init {
        val idLength = if (protocol == DiagnosticControlProtocol.KWP2000) 2 else 4
        require(identifier.matches(Regex("[0-9A-Fa-f]{$idLength}"))) { "Invalid control identifier" }
        require(activationParameter.matches(Regex("[0-9A-Fa-f]{2}")) && activationParameter != "00") {
            "Activation parameter must be a non-zero byte"
        }
        require(activationData.length % 2 == 0 && activationData.matches(Regex("[0-9A-Fa-f]*"))) {
            "Activation data must be hexadecimal bytes"
        }
        require(releaseParameter.equals("00", ignoreCase = true)) { "Return-control parameter must be 00" }
        require(testerPresentIntervalMs in 1_500L..2_000L) { "TesterPresent interval must be 1500..2000 ms" }
        require(maxHoldDurationMs in 1L..30_000L) { "Active test hold is limited to 30 seconds" }
    }

    val activationRequest: String
        get() = (if (protocol == DiagnosticControlProtocol.KWP2000) "30" else "2F") +
            identifier.uppercase() + activationParameter.uppercase() + activationData.uppercase()

    val returnControlRequest: String
        get() = (if (protocol == DiagnosticControlProtocol.KWP2000) "30" else "2F") +
            identifier.uppercase() + releaseParameter.uppercase()

    val testerPresentRequest: String = "3E00"
}
