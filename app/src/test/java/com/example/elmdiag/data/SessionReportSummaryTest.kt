package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionReportSummaryTest {
    @Test fun aggregatesEachPidAcrossSparseSamples() {
        val summary = SessionReportSummary.from(
            listOf(
                SessionSample(1_000L, mapOf("0C" to 800.0, "0D" to 0.0)),
                SessionSample(2_000L, mapOf("0C" to 1_000.0)),
                SessionSample(3_000L, mapOf("0C" to 900.0, "0D" to 20.0))
            )
        )
        assertEquals(listOf("0C", "0D"), summary.map { it.pid })
        assertEquals(900.0, summary[0].average, 0.001)
        assertEquals(800.0, summary[0].minimum, 0.001)
        assertEquals(1_000.0, summary[0].maximum, 0.001)
        assertEquals(900.0, summary[0].latest, 0.001)
        assertEquals(2, summary[1].count)
        assertEquals(10.0, summary[1].average, 0.001)
    }

    @Test fun ignoresNonFiniteValuesAndEmptyMetrics() {
        val summary = SessionReportSummary.from(
            listOf(SessionSample(1L, mapOf("0C" to Double.NaN, "0D" to 42.0)))
        )
        assertEquals(1, summary.size)
        assertEquals("0D", summary.single().pid)
        assertEquals(42.0, summary.single().latest, 0.001)
        assertEquals(emptyList<SessionMetricSummary>(), SessionReportSummary.from(emptyList()))
    }
}
