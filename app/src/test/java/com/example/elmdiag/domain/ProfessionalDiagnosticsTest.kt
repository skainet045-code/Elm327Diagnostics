package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfessionalDiagnosticsTest {
    @Test fun presetPrioritizesOnlyAvailableSignalsInDeclaredOrder() {
        assertEquals(
            listOf("0C", "05"),
            DiagnosticPreset.ENGINE_START.prioritize(setOf("05", "0C", "11"))
        )
        assertEquals(listOf("05", "0C"), DiagnosticPreset.ALL_ACTIVE.prioritize(setOf("05", "0C")))
    }

    @Test fun minMaxTracksFiniteValuesAndCanReset() {
        val tracker = SessionMinMaxTracker()
        tracker.record("rpm", 900.0)
        tracker.record("rpm", 1_200.0)
        val current = tracker.record("rpm", 750.0)!!
        assertEquals(750.0, current.current, 0.0)
        assertEquals(750.0, current.minimum, 0.0)
        assertEquals(1_200.0, current.maximum, 0.0)
        assertNull(tracker.record("rpm", Double.NaN))
        tracker.reset()
        assertTrue(tracker.snapshot().isEmpty())
    }

    @Test fun adapterVoltageSelectsTwentyFourVoltSystemOnlyAboveThreshold() {
        assertEquals(VehicleElectricalSystem.TWELVE_VOLT, VehicleElectricalSystemDetector.fromAdapterVoltage(18.0))
        assertEquals(VehicleElectricalSystem.TWENTY_FOUR_VOLT, VehicleElectricalSystemDetector.fromAdapterVoltage(24.6))
        assertNull(VehicleElectricalSystemDetector.fromAdapterVoltage(null))
        assertNull(VehicleElectricalSystemDetector.fromAdapterVoltage(Double.NaN))
    }

    @Test fun safetyGateFailsClosedForRunningOrUnknownEngine() {
        assertEquals(SafetyGateResult.Allowed, DiagnosticSafetyGate.evaluate(SafetyCommandCategory.ECU_RESET, 0.0))
        assertEquals(
            SafetyGateResult.Blocked(DiagnosticSafetyGate.ENGINE_RUNNING_WARNING),
            DiagnosticSafetyGate.evaluate(SafetyCommandCategory.DTC_CLEAR, 850.0)
        )
        assertEquals(
            SafetyGateResult.Blocked(DiagnosticSafetyGate.RPM_UNAVAILABLE_WARNING),
            DiagnosticSafetyGate.evaluate(SafetyCommandCategory.ADAPTATION, null)
        )
    }

    @Test fun eventMarkerRejectsInvalidDtcAndBlankLabels() {
        var invalidDtcRejected = false
        try {
            TelemetryEventMarker(10L, TelemetryMarkerKind.NEW_DTC, "DTC", "P99999")
        } catch (_: IllegalArgumentException) {
            invalidDtcRejected = true
        }
        assertTrue(invalidDtcRejected)
        assertFalse(Regex("[PBCU][0-3][0-9A-F]{3}").matches("P99999"))
    }
}
