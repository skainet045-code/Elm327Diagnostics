package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelemetryBlackBoxTest {
    @Test
    fun recordsThirtySecondsBeforeAndAfterTemperatureTrigger() {
        val recorder = TelemetryBlackBox()
        (0L..20_000L step 10_000L).forEach { time ->
            assertTrue(recorder.addFrame(TelemetryFrame(time, mapOf("05" to 90.0))).isEmpty())
        }
        assertTrue(
            recorder.addFrame(TelemetryFrame(30_000L, mapOf("05" to 107.0))).isEmpty()
        )
        assertEquals(1, recorder.pendingEventCount())
        assertTrue(recorder.addFrame(TelemetryFrame(40_000L, mapOf("05" to 108.0))).isEmpty())
        assertTrue(recorder.addFrame(TelemetryFrame(50_000L, mapOf("05" to 109.0))).isEmpty())

        val completed = recorder.addFrame(TelemetryFrame(60_000L, mapOf("05" to 105.0)))
        assertEquals(1, completed.size)
        val event = completed.single()
        assertEquals(setOf(AutoRecordTrigger.COOLANT_OVER_TEMPERATURE), event.triggers)
        assertEquals(30_000L, event.triggeredAtMillis)
        assertEquals(3, event.preEventSampleCount)
        assertEquals(3, event.postEventSampleCount)
        assertEquals((0L..60_000L step 10_000L).toList(), event.samples.map { it.timestampMillis })
        assertTrue(event.samples.filter { it.timestampMillis > event.triggeredAtMillis }
            .all { it.timestampMillis > event.triggeredAtMillis })
        assertEquals(0, recorder.pendingEventCount())
    }

    @Test
    fun recordsNewDtcAndOnlyTriggersAgainAfterCodeWasClearedAndReturned() {
        val recorder = TelemetryBlackBox(preEventMillis = 0L, postEventMillis = 10_000L, historyMillis = 10_000L)
        assertTrue(recorder.addFrame(TelemetryFrame(1_000, emptyMap())).isEmpty())
        assertTrue(recorder.addFrame(TelemetryFrame(2_000, emptyMap(), setOf("p0171"))).isEmpty())
        val first = recorder.addFrame(TelemetryFrame(12_000, emptyMap(), setOf("P0171")))
        assertEquals(setOf("P0171"), first.single().triggerDtcCodes)
        assertEquals(setOf(AutoRecordTrigger.NEW_DTC), first.single().triggers)

        assertTrue(recorder.addFrame(TelemetryFrame(13_000, emptyMap())).isEmpty())
        assertTrue(recorder.addFrame(TelemetryFrame(14_000, emptyMap(), setOf("P0171"))).isEmpty())
        assertEquals(1, recorder.pendingEventCount())
    }

    @Test
    fun voltageThresholdIsEdgeTriggeredAndMissingValuesDoNotBecomeZero() {
        val recorder = TelemetryBlackBox(preEventMillis = 0L, postEventMillis = 1_000L, historyMillis = 1_000L)
        assertTrue(recorder.addFrame(TelemetryFrame(1_000, emptyMap())).isEmpty())
        assertTrue(recorder.addFrame(TelemetryFrame(2_000, mapOf("42" to 11.4))).isEmpty())
        val event = recorder.addFrame(TelemetryFrame(3_000, mapOf("42" to 11.3))).single()
        assertEquals(setOf(AutoRecordTrigger.LOW_SYSTEM_VOLTAGE), event.triggers)
        assertEquals(11.4, event.samples.first { it.timestampMillis == 2_000L }.readings["42"]!!, 0.0)
    }

    @Test
    fun ringHistoryIsBoundedByAgeAndSampleCount() {
        val recorder = TelemetryBlackBox(historyMillis = 60_000, preEventMillis = 30_000, postEventMillis = 30_000, maxSamples = 3)
        (1L..5L).forEach { second ->
            recorder.addFrame(TelemetryFrame(second * 1_000, mapOf("0C" to second.toDouble())))
        }
        assertEquals(3, recorder.bufferedSampleCount())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOutOfOrderFrames() {
        val recorder = TelemetryBlackBox()
        recorder.addFrame(TelemetryFrame(2_000, emptyMap()))
        recorder.addFrame(TelemetryFrame(1_000, emptyMap()))
    }

    @Test
    fun clearDropsHistoryPendingEventsAndTriggerEdgeState() {
        val recorder = TelemetryBlackBox(preEventMillis = 0, postEventMillis = 1_000, historyMillis = 1_000)
        recorder.addFrame(TelemetryFrame(1_000, mapOf("05" to 110.0)))
        assertEquals(1, recorder.pendingEventCount())
        recorder.clear()
        assertEquals(0, recorder.pendingEventCount())
        assertEquals(0, recorder.bufferedSampleCount())
        assertTrue(recorder.addFrame(TelemetryFrame(1_000, mapOf("05" to 110.0))).isEmpty())
    }
}
