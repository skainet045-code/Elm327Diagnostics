package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UdsDtcParserTest {
    @Test
    fun parsesMultipleDtcRecordsAndAllStatusBits() {
        val records = UdsDtcParser.parse("5902FF000001FF0123452D")
        assertEquals(2, records.size)
        assertEquals("P000001", records[0].code)
        assertTrue(records[0].testFailed)
        assertTrue(records[0].testFailedThisOperationCycle)
        assertTrue(records[0].pending)
        assertTrue(records[0].confirmed)
        assertTrue(records[0].testNotCompletedSinceLastClear)
        assertTrue(records[0].testFailedSinceLastClear)
        assertTrue(records[0].testNotCompletedThisOperationCycle)
        assertTrue(records[0].warningIndicatorRequested)
        assertEquals("P012345", records[1].code)
        assertTrue(records[1].pending)
        assertTrue(records[1].confirmed)
        assertFalse(records[1].warningIndicatorRequested)
    }

    @Test
    fun acceptsAValidResponseWithNoDtcRecords() {
        assertTrue(UdsDtcParser.parse("5902FF").isEmpty())
        assertTrue(UdsDtcParser.parse("5902FF00000000").isEmpty())
    }

    @Test
    fun rejectsTruncatedRecordsInsteadOfReturningPartialResults() {
        assertTrue(UdsDtcParser.parse("5902FF0000010").isEmpty())
        assertTrue(UdsDtcParser.parse("5902FF000001").isEmpty())
    }

    @Test
    fun ignoresNegativeAndUnrelatedResponses() {
        assertTrue(UdsDtcParser.parse("7F1978").isEmpty())
        assertTrue(UdsDtcParser.parse("NO DATA").isEmpty())
    }
}
