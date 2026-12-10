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
    fun parsesSnapshotEnvelopeAndKeepsEcuDataRaw() {
        val snapshot = UdsDtcParser.parseSnapshot("5904FFD300010881020F1234AABB")
        assertEquals("U130001", snapshot?.code)
        assertEquals(0xFF, snapshot?.statusAvailabilityMask)
        assertEquals(0x08, snapshot?.statusByte)
        assertEquals(0x02, snapshot?.recordNumber)
        assertEquals(0x0F, snapshot?.identifierCount)
        assertEquals("1234AABB", snapshot?.rawDataHex)
    }

    @Test
    fun handlesMissingAndMalformedSnapshotRecords() {
        assertEquals(null, UdsDtcParser.parseSnapshot("5904"))
        assertEquals(null, UdsDtcParser.parseSnapshot("5904FFD300010802"))
    }

    @Test
    fun parsesExtendedDataEnvelopeWithoutGuessingItsMeaning() {
        val data = UdsDtcParser.parseExtendedData("5906FFD30001088127A0")
        assertEquals("U130001", data?.code)
        assertEquals(0xFF, data?.statusAvailabilityMask)
        assertEquals(0x08, data?.statusByte)
        assertEquals(0x81, data?.recordNumber)
        assertEquals("27A0", data?.rawDataHex)
    }

    @Test
    fun rejectsTruncatedExtendedDataEnvelope() {
        assertEquals(null, UdsDtcParser.parseExtendedData("5906FFD3000108"))
    }

    @Test
    fun parsesSupportedDtcResponseWithAvailabilityMask() {
        val records = UdsDtcParser.parseSupportedDtc("590AFF0000010801234504")
        assertEquals(2, records.size)
        assertEquals("P000001", records[0].code)
        assertEquals("P012345", records[1].code)
        assertTrue(records[1].pending)
    }

    @Test
    fun ignoresNegativeAndUnrelatedResponses() {
        assertTrue(UdsDtcParser.parse("7F1978").isEmpty())
        assertTrue(UdsDtcParser.parse("NO DATA").isEmpty())
    }
}
