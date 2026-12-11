package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionAnalyzerTest {
    @Test fun summarizesActualValuesAndIgnoresMissingSamples() {
        val result = SessionAnalyzer.analyze(listOf(
            SessionSample(2000, mapOf("0C" to 2200.0, "0D" to 40.0)),
            SessionSample(1000, mapOf("0C" to 800.0)),
            SessionSample(3000, mapOf("0C" to 1600.0, "0D" to 60.0))
        )).associateBy { it.pid }

        val rpm = result.getValue("0C")
        assertEquals(3, rpm.sampleCount)
        assertEquals(800.0, rpm.minimum, 0.0)
        assertEquals(4600.0 / 3.0, rpm.average, 0.000001)
        assertEquals(2200.0, rpm.maximum, 0.0)
        assertEquals(800.0, rpm.first, 0.0)
        assertEquals(1600.0, rpm.last, 0.0)

        val speed = result.getValue("0D")
        assertEquals(2, speed.sampleCount)
        assertEquals(40.0, speed.first, 0.0)
        assertEquals(60.0, speed.last, 0.0)
    }

    @Test fun emptyAndNonFiniteSamplesProduceNoMetrics() {
        assertTrue(SessionAnalyzer.analyze(emptyList()).isEmpty())
        assertTrue(SessionAnalyzer.analyze(listOf(
            SessionSample(1, mapOf("0C" to Double.NaN))
        )).isEmpty())
    }
}
