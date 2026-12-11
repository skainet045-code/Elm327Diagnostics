package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionComparisonAnalyzerTest {
    @Test fun comparesAveragesAndPercentChangeUsingActualSamples() {
        val result = SessionComparisonAnalyzer.compare(
            listOf(SessionSample(1, mapOf("0C" to 800.0, "0D" to 40.0)),
                SessionSample(2, mapOf("0C" to 1000.0))),
            listOf(SessionSample(3, mapOf("0C" to 1200.0, "0D" to 60.0)))
        ).associateBy { it.pid }
        val rpm = result.getValue("0C")
        assertEquals(900.0, rpm.beforeAverage!!, 0.0)
        assertEquals(1200.0, rpm.afterAverage!!, 0.0)
        assertEquals(300.0, rpm.difference!!, 0.0)
        assertEquals(100.0 / 3.0, rpm.percentChange!!, 0.000001)
        assertEquals(2, rpm.beforeSampleCount)
        assertEquals(1, rpm.afterSampleCount)
    }

    @Test fun missingPidAndZeroBaselineRemainExplicitlyUnavailable() {
        val result = SessionComparisonAnalyzer.compare(
            listOf(SessionSample(1, mapOf("0C" to 0.0))),
            listOf(SessionSample(2, mapOf("0D" to 20.0)))
        ).associateBy { it.pid }
        assertNull(result.getValue("0C").afterAverage)
        assertNull(result.getValue("0C").difference)
        assertNull(result.getValue("0D").beforeAverage)
        assertNull(result.getValue("0D").percentChange)
    }

    @Test fun ignoresNonFiniteSamples() {
        val result = SessionComparisonAnalyzer.compare(
            listOf(SessionSample(1, mapOf("0C" to Double.NaN))),
            listOf(SessionSample(2, mapOf("0C" to 100.0)))
        ).single()
        assertNull(result.beforeAverage)
        assertNull(result.difference)
    }
}
