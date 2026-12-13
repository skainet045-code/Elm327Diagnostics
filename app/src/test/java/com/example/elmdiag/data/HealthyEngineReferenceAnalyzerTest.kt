package com.example.elmdiag.data

import org.junit.Assert.*
import org.junit.Test

class HealthyEngineReferenceAnalyzerTest {
    private val values = mapOf("05" to 90.0, "0C" to 800.0, "06" to 0.0, "07" to -2.0, "42" to 14.2, "10" to 3.2, "0E" to 8.0, "0D" to 0.0)
    private val units = mapOf("05" to "°C", "0C" to "rpm", "06" to "%", "07" to "%", "42" to "V", "10" to "g/s", "0E" to "°")

    @Test fun capturesOnlyWarmStationaryIdleWithRequiredActualPids() {
        assertNotNull(HealthyEngineReferenceAnalyzer.capture(1, 100, values, units, 0.0))
        assertNull(HealthyEngineReferenceAnalyzer.capture(1, 100, values, units, 5.0))
        assertNull(HealthyEngineReferenceAnalyzer.capture(1, 100, values - "42", units, 0.0))
        assertNull(HealthyEngineReferenceAnalyzer.capture(1, 100, values, units, null))
        assertNull(HealthyEngineReferenceAnalyzer.capture(1, 100, values + ("05" to 45.0), units, 0.0))
    }

    @Test fun comparesAbsoluteAndRelativeChangesWithoutInventingMissingValues() {
        val reference = requireNotNull(HealthyEngineReferenceAnalyzer.capture(1, 100, values, units, 0.0))
        val deltas = HealthyEngineReferenceAnalyzer.compare(reference, mapOf("05" to 95.0, "06" to 0.0), units)
        assertEquals(2, deltas.size)
        assertEquals(5.0, deltas.first { it.pid == "05" }.absoluteDelta, 0.0001)
        assertEquals(5.5555, deltas.first { it.pid == "05" }.percentDelta!!, 0.001)
        assertNull(deltas.first { it.pid == "06" }.percentDelta)
    }
}
