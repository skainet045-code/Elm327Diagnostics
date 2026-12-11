package com.example.elmdiag.ui

import org.junit.Assert.assertEquals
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
    fun marksMissingOrFutureTimestampsUnknown() {
        assertEquals(TelemetryFreshness.UNKNOWN, telemetryFreshness(null, 10_000L))
        assertEquals(TelemetryFreshness.UNKNOWN, telemetryFreshness(11_000L, 10_000L))
    }
}
