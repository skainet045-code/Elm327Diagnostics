package com.example.elmdiag.ui

import com.example.elmdiag.domain.ObdReading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelemetryFreshnessTest {
    @Test
    fun marksRecentSamplesFresh() {
        assertEquals(
            TelemetryFreshness.FRESH,
            telemetryFreshness(updatedAtMillis = 10_000L, nowMillis = 14_000L)
        )
    }

    @Test
    fun marksSamplesOlderThanFiveSecondsStale() {
        assertEquals(
            TelemetryFreshness.STALE,
            telemetryFreshness(updatedAtMillis = 10_000L, nowMillis = 15_001L)
        )
    }

    @Test
    fun exactFiveSecondBoundaryRemainsFresh() {
        assertEquals(
            TelemetryFreshness.FRESH,
            telemetryFreshness(updatedAtMillis = 10_000L, nowMillis = 15_000L)
        )
    }

    @Test
    fun marksMissingOrInvalidTimestampsUnknown() {
        assertEquals(TelemetryFreshness.UNKNOWN, telemetryFreshness(null, 10_000L))
        assertEquals(TelemetryFreshness.UNKNOWN, telemetryFreshness(0L, 10_000L))
        assertEquals(TelemetryFreshness.UNKNOWN, telemetryFreshness(-1L, 10_000L))
        assertEquals(TelemetryFreshness.UNKNOWN, telemetryFreshness(11_000L, 10_000L))
    }

    @Test
    fun removesFailedStandardPidAndItsFreshnessMetadataOnly() {
        val rpm = ObdReading(pid = "0C", name = "Обороты", value = 850.0, unit = "об/мин")
        val speed = ObdReading(pid = "0D", name = "Скорость", value = 0.0, unit = "км/ч")
        val state = ElmUiState(
            readings = mapOf("0C" to rpm, "0D" to speed),
            readingUpdatedAtMillis = mapOf("0C" to 1_000L, "0D" to 2_000L),
            readingLatencyMillis = mapOf("0C" to 120L, "0D" to 90L)
        )

        val updated = state.withoutLiveReading("c")

        assertFalse(updated.readings.containsKey("0C"))
        assertEquals(speed, updated.readings["0D"])
        assertFalse(updated.readingUpdatedAtMillis.containsKey("0C"))
        assertEquals(2_000L, updated.readingUpdatedAtMillis["0D"])
        assertFalse(updated.readingLatencyMillis.containsKey("0C"))
        assertEquals(90L, updated.readingLatencyMillis["0D"])
    }

    @Test
    fun removesFailedCustomPidValueAndKeepsOtherCustomValues() {
        val state = ElmUiState(
            readings = mapOf(
                "CPID:boost" to ObdReading("CPID:boost", "Наддув", 1.2, "бар"),
                "CPID:load" to ObdReading("CPID:load", "Нагрузка", 45.0, "%")
            ),
            readingUpdatedAtMillis = mapOf("CPID:boost" to 1_000L, "CPID:load" to 2_000L),
            readingLatencyMillis = mapOf("CPID:boost" to 150L, "CPID:load" to 140L),
            customPidValues = mapOf("boost" to 1.2, "load" to 45.0)
        )

        val updated = state.withoutLiveReading("CPID:boost")

        assertFalse(updated.readings.containsKey("CPID:boost"))
        assertFalse(updated.readingUpdatedAtMillis.containsKey("CPID:boost"))
        assertFalse(updated.readingLatencyMillis.containsKey("CPID:boost"))
        assertFalse(updated.customPidValues.containsKey("boost"))
        assertTrue(updated.customPidValues.containsKey("load"))
        assertEquals(45.0, updated.customPidValues["load"]!!, 0.0)
    }
}
