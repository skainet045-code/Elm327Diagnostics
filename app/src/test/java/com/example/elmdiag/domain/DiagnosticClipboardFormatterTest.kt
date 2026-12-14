package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticClipboardFormatterTest {
    @Test
    fun formatsErrorReportWithProfileModesFreezeFrameAndVehicleIdentity() {
        val report = DiagnosticClipboardFormatter.formatErrorReport(
            profileName = "ВАЗ / Lada — М74 KWP2000",
            adapterOnline = true,
            modesRead = setOf(3, 7),
            codes = listOf(
                DiagnosticClipboardCode(3, "P0301", "Пропуски воспламенения, цилиндр 1"),
                DiagnosticClipboardCode(7, "P0171", "Система слишком бедная")
            ),
            freezeFrameLines = listOf("Обороты двигателя: 867 об/мин", "Температура ОЖ: 66.9 °C"),
            vin = "XTA00000000000000",
            ecuPassport = "М74 21126",
            generatedAtMillis = 123456L
        )

        assertTrue(report.contains("Профиль ЭБУ: ВАЗ / Lada — М74 KWP2000"))
        assertTrue(report.contains("Прочитанные режимы DTC: 3, 7"))
        assertTrue(report.contains("P0301 • Пропуски воспламенения"))
        assertTrue(report.contains("СТОП-КАДР"))
        assertTrue(report.contains("VIN: XTA00000000000000"))
        assertTrue(report.contains("Создано (Unix ms): 123456"))
    }

    @Test
    fun formatsEveryTimestampedLogLineOnItsOwnLine() {
        val formatted = DiagnosticClipboardFormatter.formatTimestampedLog(
            listOf(100L to "> 2101", 125L to "< 6101AABB")
        )

        assertEquals("100  > 2101\n125  < 6101AABB", formatted)
    }
}
