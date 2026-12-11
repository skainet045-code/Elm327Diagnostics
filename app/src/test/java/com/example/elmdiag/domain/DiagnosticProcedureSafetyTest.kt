package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticProcedureSafetyTest {
    private val verifiedProfile = DiagnosticProfile(
        id = "verified-test", name = "Test ECU", protocol = "uds", description = "fixture",
        parameters = emptyList(), verified = true, evidence = "bench fixture",
        capabilities = setOf("read-only", "actuator-control")
    )
    private val safeVehicle = VehicleSafetySnapshot(
        speedKph = 0.0, engineRunning = false, ignitionOn = true,
        parkingBrakeApplied = true, transmissionSecured = true
    )
    private val safeRequirements = DiagnosticSafetyRequirements(RequiredEngineState.STOPPED)

    @Test fun activeTestRequiresVerifiedProfileAndPhysicalAddress() {
        assertTrue(DiagnosticProcedureSafety.evaluate(
            verifiedProfile, "actuator-control", true, safeVehicle, safeRequirements
        ).allowed)
        assertFalse(DiagnosticProcedureSafety.evaluate(
            verifiedProfile.copy(verified = false), "actuator-control", true, safeVehicle, safeRequirements
        ).allowed)
        assertFalse(DiagnosticProcedureSafety.evaluate(
            verifiedProfile, "actuator-control", false, safeVehicle, safeRequirements
        ).allowed)
    }

    @Test fun activeTestRequiresKnownStationarySecuredVehicle() {
        val moving = safeVehicle.copy(speedKph = 2.0)
        val decision = DiagnosticProcedureSafety.evaluate(
            verifiedProfile, "actuator-control", true, moving, safeRequirements
        )
        assertFalse(decision.allowed)
        assertTrue(decision.reasons.any { it.contains("0 км/ч") })
        assertFalse(DiagnosticProcedureSafety.evaluate(
            verifiedProfile, "actuator-control", true, safeVehicle.copy(speedKph = null), safeRequirements
        ).allowed)
    }

    @Test fun udsAndKwpControlContractsIncludeReleaseAndTesterPresent() {
        val uds = ActuatorControlContract(DiagnosticControlProtocol.UDS, "F40D", "03", "01")
        assertEquals("2FF40D0301", uds.activationRequest)
        assertEquals("2FF40D00", uds.returnControlRequest)
        assertEquals("3E00", uds.testerPresentRequest)
        val kwp = ActuatorControlContract(DiagnosticControlProtocol.KWP2000, "03", "03", "01")
        assertEquals("30030301", kwp.activationRequest)
        assertEquals("300300", kwp.returnControlRequest)
        assertEquals(1_750L, kwp.testerPresentIntervalMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsafeTesterPresentInterval() {
        ActuatorControlContract(DiagnosticControlProtocol.UDS, "F40D", "03", testerPresentIntervalMs = 2_500)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsLongActiveHold() {
        ActuatorControlContract(DiagnosticControlProtocol.UDS, "F40D", "03", maxHoldDurationMs = 60_000)
    }
}
