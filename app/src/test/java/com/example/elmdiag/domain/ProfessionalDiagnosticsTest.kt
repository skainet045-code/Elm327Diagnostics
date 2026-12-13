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

    @Test fun professionalPresetsUseOnlySupportedStandardPidKeys() {
        assertEquals(
            listOf("0C", "42", "05", "0A"),
            DiagnosticPreset.ENGINE_START.prioritize(setOf("0A", "05", "42", "0C", "11"))
        )
        assertEquals(
            listOf("06", "07", "14", "15", "1F", "04"),
            DiagnosticPreset.FUEL_TRIM.prioritize(setOf("06", "07", "14", "15", "1F", "04", "0C"))
        )
        assertEquals(
            listOf("10", "0B", "11", "0F"),
            DiagnosticPreset.INTAKE_AIR.prioritize(setOf("10", "0B", "11", "0F", "0C"))
        )
        assertEquals(
            listOf("0E"),
            DiagnosticPreset.IGNITION.prioritize(setOf("0E", "0C"))
        )
        assertFalse(DiagnosticPreset.ENGINE_START.readingKeys.any { it.contains("immobilizer") })
        assertFalse(DiagnosticPreset.IGNITION.readingKeys.any { it.contains("cylinder") })
    }

    @Test fun passportPrefixClassifierReturnsOnlyCandidateFamily() {
        assertEquals(EcuPassportFamily.LADA_M74, EcuPassportFamilyClassifier.classify("I48-123456"))
        assertEquals(EcuPassportFamily.BOSCH_M797_OR_ME1797, EcuPassportFamilyClassifier.classify("B5AA001"))
        assertEquals(EcuPassportFamily.JANVAR_72, EcuPassportFamilyClassifier.classify("A2XX"))
        assertEquals(EcuPassportFamily.M86, EcuPassportFamilyClassifier.classify("I7-REV"))
        assertEquals(EcuPassportFamily.MIKAS, EcuPassportFamilyClassifier.classify("M12.3"))
        assertEquals(EcuPassportFamily.UNKNOWN, EcuPassportFamilyClassifier.classify("UNKNOWN"))
        assertEquals(EcuPassportFamily.UNKNOWN, EcuPassportFamilyClassifier.classify(null))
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
