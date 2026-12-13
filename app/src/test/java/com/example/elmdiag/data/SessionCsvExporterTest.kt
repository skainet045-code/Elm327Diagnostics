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
            "# source=REAL_ECU\ntimestamp_epoch_ms,PID_0C,PID_0D\n1000,850.00,0.00\n2000,1000.00,\n",
            csv
        )
    }

    @Test fun quotesPidHeadersContainingCsvControlCharacters() {
        val pid = "0C," + '\r' + '\n' + "\"x"
        val csv = SessionCsvExporter.toCsv(
            listOf(SessionSample(3_000L, mapOf(pid to 12.0)))
        )
        val expectedHeader = "# source=REAL_ECU\ntimestamp_epoch_ms," + "\"PID_0C," + '\r' + '\n' + "\"\"x\""
        assertEquals(expectedHeader + "\n3000,12.00\n", csv)
    }

    @Test fun roundsValuesAndMarksDemoSource() {
        val csv = SessionCsvExporter.toCsv(
            listOf(SessionSample(4_000L, mapOf("0C" to 11.764705882352942))),
            "DEMO_SIMULATION"
        )
        assertEquals("# source=DEMO_SIMULATION\ntimestamp_epoch_ms,PID_0C\n4000,11.76\n", csv)
    }

    @Test fun exportsEmptySessionWithTimestampColumn() {
        assertEquals("# source=REAL_ECU\ntimestamp_epoch_ms\n", SessionCsvExporter.toCsv(emptyList()))
    }
    @Test fun exportsDiagnosticOnlySnapshotWithoutInventingPidSamples() {
        val csv = SessionCsvExporter.toDiagnosticCsv(
            SessionDiagnosticSnapshot(
                vin = "XTA00000000000000",
                ecuPartNumber = null,
                ecuSoftwareVersion = null,
                calibrationDate = null,
                dtcCodes = listOf("P0301"),
                mainConclusion = "Обнаружен код P0301",
                moduleStatuses = mapOf("ABS" to "Не проверен"),
                capturedAtMillis = 5_000L
            )
        )
        assertEquals(true, csv.contains("# source=DIAGNOSTIC_ONLY"))
        assertEquals(true, csv.contains("P0301"))
        assertEquals(true, csv.contains("Обнаружен код P0301"))
        assertEquals(true, csv.contains("ABS"))
        assertEquals(false, csv.contains("PID_"))
    }

}
