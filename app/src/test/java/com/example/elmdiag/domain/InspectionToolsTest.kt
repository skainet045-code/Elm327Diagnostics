package com.example.elmdiag.domain

import org.junit.Assert.*
import org.junit.Test

class InspectionToolsTest {
    @Test fun parsesDistanceAndRuntimeSinceClear() {
        assertEquals(258, InspectionObdParser.distanceSinceClear("41 31 01 02"))
        assertEquals(600, InspectionObdParser.runtimeSinceClearMinutes("41 4E 02 58"))
    }

    @Test fun parsesEcuVoltagePid42InMillivolts() {
        assertEquals(14.2, InspectionObdParser.voltagePid42("41 42 37 78")!!, 0.001)
        assertNull(InspectionObdParser.voltagePid42("NO DATA"))
    }

    @Test fun batteryVerdictRequiresAllThreeStages() {
        assertEquals("Измерения неполные", BatteryTestResult(12.6, null, null).verdict())
        assertTrue(BatteryTestResult(11.8, 9.1, 14.1).verdict().contains("разряженная"))
        assertTrue(BatteryTestResult(12.6, 10.2, 15.4).verdict().contains("перенапряжение"))
    }

    @Test fun readinessWithIncompleteMonitorsIsFlaggedAsSuspiciousNotProofOfReset() {
        val status = ReadinessStatus(false, 0, byteArrayOf(0, 0, 0))
        val result = PrePurchaseInspection(readiness = status)
        assertFalse(result.suspiciousReset)
    }
}
