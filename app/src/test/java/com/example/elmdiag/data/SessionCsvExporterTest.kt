package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionCsvExporterTest {
    @Test fun exportsUnionOfPidColumnsInStableOrder() {
        val csv = SessionCsvExporter.toCsv(
            listOf(
                SessionSample(1_000L, mapOf("0D" to 0.0, "0C" to 850.0)),
                SessionSample(2_000L, mapOf("0C" to 1_000.0))
            )
        )
        assertEquals(
            "timestamp_epoch_ms,PID_0C,PID_0D\n1000,850.0,0.0\n2000,1000.0,\n",
            csv
        )
    }

    @Test fun quotesPidHeadersContainingCsvControlCharacters() {
        val pid = "0C," + '\\r' + '\\n' + "\\\"x"
        val csv = SessionCsvExporter.toCsv(
            listOf(SessionSample(3_000L, mapOf(pid to 12.0)))
        )
        val expectedHeader = "timestamp_epoch_ms," + "\\\"PID_0C," + '\\r' + '\\n' + "\\\"\\\"x\\\""
        assertEquals(expectedHeader + "\\n3000,12.0\\n", csv)
    }

    @Test fun exportsEmptySessionWithTimestampColumn() {
        assertEquals("timestamp_epoch_ms\n", SessionCsvExporter.toCsv(emptyList()))
    }
}
