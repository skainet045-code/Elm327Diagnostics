package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccelerationRunEngineTest {
    @Test
    fun startsOnlyAfterObservedFullStopAndInterpolatesTargetTimes() {
        val engine = AccelerationRunEngine()

        engine.addSpeedSample(500L, 15.0)
        assertFalse(engine.snapshot().isRunning)

        engine.addSpeedSample(1_000L, 0.0)
        engine.addSpeedSample(2_000L, 40.0)
        val result = engine.addSpeedSample(3_000L, 80.0)
        val completed = engine.addSpeedSample(4_000L, 120.0)

        assertEquals(1_500L, result.timeTo60Millis)
        assertEquals(2_000L, result.timeTo80Millis)
        assertEquals(2_500L, completed.timeTo100Millis)
        assertTrue(completed.isComplete)
        assertFalse(completed.isRunning)
    }

    @Test
    fun ignoresOutOfOrderAndInvalidSpeedSamples() {
        val engine = AccelerationRunEngine()
        engine.addSpeedSample(1_000L, 0.0)
        engine.addSpeedSample(2_000L, 20.0)
        val before = engine.snapshot()

        val afterOutOfOrder = engine.addSpeedSample(1_500L, 100.0)
        val afterInvalid = engine.addSpeedSample(3_000L, Double.NaN)

        assertEquals(before, afterOutOfOrder)
        assertEquals(before, afterInvalid)
    }

    @Test
    fun longTelemetryGapAbortsRunInsteadOfInterpolatingAcrossMissingSamples() {
        val engine = AccelerationRunEngine()
        engine.addSpeedSample(1_000L, 0.0)
        engine.addSpeedSample(2_000L, 20.0)

        val afterGap = engine.addSpeedSample(6_000L, 80.0)

        assertFalse(afterGap.isRunning)
        assertEquals(null, afterGap.timeTo60Millis)
        assertEquals(null, afterGap.timeTo80Millis)
    }

    @Test
    fun resetClearsRunAndAllowsAnotherLaunch() {
        val engine = AccelerationRunEngine()
        engine.addSpeedSample(1_000L, 0.0)
        engine.addSpeedSample(2_000L, 20.0)
        engine.reset()
        engine.addSpeedSample(3_000L, 0.0)
        val restarted = engine.addSpeedSample(4_000L, 10.0)

        assertTrue(restarted.isRunning)
        assertEquals(null, restarted.timeTo60Millis)
    }
}
