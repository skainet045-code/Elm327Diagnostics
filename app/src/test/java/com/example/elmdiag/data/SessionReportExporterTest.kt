package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class SessionReportExporterTest {
    @Test fun summarizesOnlySamplesActuallyRecordedForEachPid() {
        val session = RecordedSession(7, 1_000L, 3_000L, "1M8GDM9AXKP042788", 3, 2L)
        val vehicle = VehicleProfile(2L, "Daily car", "Example", "Model", "2020")
        val report = SessionReportExporter.build(
            session,
            vehicle,
            listOf(
                SessionSample(1_000L, mapOf("0C" to 700.0, "0D" to 0.0)),
                SessionSample(2_000L, mapOf("0C" to 800.0)),
                SessionSample(3_000L, mapOf("0C" to 900.0, "0D" to 20.0))
            )
        )
        assertEquals(session, report.session)
        assertEquals(vehicle, report.vehicle)
        assertEquals(2, report.metrics.size)
        val rpm = report.metrics.first { it.pid == "0C" }
        assertEquals(3, rpm.sampleCount)
        assertEquals(700.0, rpm.minimum, 0.001)
        assertEquals(800.0, rpm.average, 0.001)
        assertEquals(900.0, rpm.maximum, 0.001)
        val speed = report.metrics.first { it.pid == "0D" }
        assertEquals(2, speed.sampleCount)
        assertEquals(0.0, speed.minimum, 0.001)
        assertEquals(10.0, speed.average, 0.001)
        assertEquals(20.0, speed.maximum, 0.001)
    }

    @Test fun emptySessionProducesNoSensorMetrics() {
        val report = SessionReportExporter.build(
            RecordedSession(1, 100L, 200L, null, 0),
            null,
            emptyList()
        )
        assertNotNull(report)
        assertEquals(0, report.metrics.size)
    }
}
