package com.example.elmdiag.domain

import org.junit.Assert.*
import org.junit.Test

class InspectionToolsTest {
    @Test fun parsesDistanceAndRuntimeSinceClear() {
        assertEquals(258, InspectionObdParser.distanceSinceClear("41 31 01 02"))
        assertEquals(600, InspectionObdParser.runtimeSinceEngineStartMinutes("41 4E 02 58"))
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

    @Test fun batteryAndChargingVerdictsUseAgreedThresholds() {
        assertTrue(BatteryTestResult(12.6, 9.6, 14.0).verdict().contains("АКБ: норма"))
        assertTrue(BatteryTestResult(12.6, 9.5, 14.0).verdict().contains("подзарядить"))
        assertTrue(BatteryTestResult(12.6, 8.49, 14.0).verdict().contains("критическое состояние"))
        assertTrue(BatteryTestResult(12.6, 10.0, 13.39).verdict().contains("недозаряд"))
        assertTrue(BatteryTestResult(12.6, 10.0, 13.5).verdict().contains("пограничное"))
        assertTrue(BatteryTestResult(12.6, 10.0, 13.6).verdict().contains("генератор: норма"))
        assertTrue(BatteryTestResult(12.6, 10.0, 14.5).verdict().contains("генератор: норма"))
        assertTrue(BatteryTestResult(12.6, 10.0, 14.8).verdict().contains("пограничное"))
        assertTrue(BatteryTestResult(12.6, 10.0, 14.81).verdict().contains("перезаряд"))
    }

    @Test fun readinessWithIncompleteMonitorsIsFlaggedAsSuspiciousNotProofOfReset() {
        val clean = PrePurchaseInspection(readiness = ReadinessStatus(false, 0, "00 00 00"))
        val incomplete = PrePurchaseInspection(readiness = ReadinessStatus(false, 0, "00 01 00"))
        assertFalse(clean.suspiciousReset)
        assertTrue(incomplete.suspiciousReset)
    }
}
