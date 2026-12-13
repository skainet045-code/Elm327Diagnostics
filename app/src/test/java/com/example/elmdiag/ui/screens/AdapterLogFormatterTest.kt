package com.example.elmdiag.ui.screens

import com.example.elmdiag.ui.TerminalLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdapterLogFormatterTest {
    @Test
    fun exportsEveryEntryInChronologicalOrderWithTimeAndDirection() {
        val lines = listOf(
            TerminalLine("> ATSP5", isCommand = true, timestampMillis = 1_000L),
            TerminalLine("< OK", timestampMillis = 2_000L),
            TerminalLine("Connection established", timestampMillis = 3_000L)
        )

        val exported = formatAdapterLogExport(lines)
        val rows = exported.lines()

        assertEquals(3, rows.size)
        assertTrue(rows[0].matches(Regex("\\d{2}:\\d{2}:\\d{2}  TX >  ATSP5")))
        assertTrue(rows[1].matches(Regex("\\d{2}:\\d{2}:\\d{2}  RX <  OK")))
        assertTrue(rows[2].matches(Regex("\\d{2}:\\d{2}:\\d{2}  LOG  Connection established")))
    }

    @Test
    fun emptyLogExportsEmptyText() {
        assertEquals("", formatAdapterLogExport(emptyList()))
    }

    @Test
    fun exportIncludesEntriesBeyondTheInitialVisibleHundred() {
        val lines = (0 until 250).map { index ->
            TerminalLine("< RX-$index", timestampMillis = index.toLong())
        }

        val exported = formatAdapterLogExport(lines)

        assertEquals(250, exported.lines().size)
        assertTrue(exported.contains("RX-0"))
        assertTrue(exported.contains("RX-249"))
        assertTrue(exported.indexOf("RX-0") < exported.indexOf("RX-249"))
    }
}
