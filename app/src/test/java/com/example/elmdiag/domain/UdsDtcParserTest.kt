package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UdsDtcParserTest {
    @Test fun parsesMultipleDtcRecordsAndStatusBits() {
        val records = UdsDtcParser.parse("5902FF000001090123452D")
        assertEquals(2, records.size)
        assertEquals("P000001", records[0].code)
        assertTrue(records[0].confirmed)
        assertTrue(records[0].testFailed)
        assertEquals("P012345", records[1].code)
        assertTrue(records[1].pending)
    }

    @Test fun ignoresZeroPaddingAndReturnsEmptyForNegativeOrMalformedResponses() {
        assertTrue(UdsDtcParser.parse("5902FF00000000").isEmpty())
        assertTrue(UdsDtcParser.parse("7F1978").isEmpty())
        assertTrue(UdsDtcParser.parse("NO DATA").isEmpty())
    }
}
