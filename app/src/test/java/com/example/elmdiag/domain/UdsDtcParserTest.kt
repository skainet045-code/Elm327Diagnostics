package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UdsDtcParserTest {
    @Test
    fun parsesDtcCountAndAllStandardFormatIdentifiers() {
        val cases = listOf(
            0x00 to UdsDtcFormatIdentifier.SAE_J2012_DA_00,
            0x01 to UdsDtcFormatIdentifier.ISO_14229_1,
            0x02 to UdsDtcFormatIdentifier.SAE_J1939_73,
            0x03 to UdsDtcFormatIdentifier.ISO_11992_4,
            0x04 to UdsDtcFormatIdentifier.SAE_J2012_DA_04
        )
        cases.forEach { (format, expected) ->
            val response = "5901FF" + format.toString(16).uppercase().padStart(2, '0') + "0123"
            val parsed = UdsDtcParser.parseNumberOfDtcByStatusMask(response)
            assertEquals(0xFF, parsed?.statusAvailabilityMask)
            assertEquals(expected, parsed?.formatIdentifier)
            assertEquals(0x0123, parsed?.count)
        }
    }

    @Test
    fun preservesUnknownFormatIdentifierAndRejectsMalformedCountResponses() {
        val unknown = UdsDtcParser.parseNumberOfDtcByStatusMask("5901FF7E0001")
        assertEquals(0x7E, unknown?.rawFormatIdentifier)
        assertEquals(null, unknown?.formatIdentifier)
        assertEquals(null, UdsDtcParser.parseNumberOfDtcByStatusMask("5901FF01"))
        assertEquals(null, UdsDtcParser.parseNumberOfDtcByStatusMask("5901FF01000100"))
        assertEquals(null, UdsDtcParser.parseNumberOfDtcByStatusMask("7F1911"))
    }

    @Test
    fun decodesThreeByteSaEJ2012DtcOnlyWhenEcuFormatWasReported() {
        val format00 = UdsDtcParser.parse(
            "5902FF92341108",
            UdsDtcFormatIdentifier.SAE_J2012_DA_00
        ).single()
        assertEquals("B1234-11", format00.code)
        assertEquals("923411", format00.rawCode)

        val format04 = UdsDtcParser.parse(
            "5902FF92341108",
            UdsDtcFormatIdentifier.SAE_J2012_DA_04
        ).single()
        assertEquals("923411", format04.code)

        val j1939 = UdsDtcParser.parse(
            "5902FF7F020E01",
            UdsDtcFormatIdentifier.SAE_J1939_73
        ).single()
        assertEquals("SPN 639 FMI 14", j1939.code)
        assertEquals("7F020E", j1939.rawCode)

        val iso14229 = UdsDtcParser.parse(
            "5902FF92341108",
            UdsDtcFormatIdentifier.ISO_14229_1
        ).single()
        assertEquals("923411", iso14229.code)

        val unknownFormat = UdsDtcParser.parse("5902FF92341108")
        assertEquals("923411", unknownFormat.single().code)
    }

    @Test
    fun parsesMultipleDtcRecordsAndAllStatusBits() {
        val records = UdsDtcParser.parse("5902FF000001FF0123452D")
        assertEquals(2, records.size)
        assertEquals("000001", records[0].code)
        assertTrue(records[0].testFailed)
        assertTrue(records[0].testFailedThisOperationCycle)
        assertTrue(records[0].pending)
        assertTrue(records[0].confirmed)
        assertTrue(records[0].testNotCompletedSinceLastClear)
        assertTrue(records[0].testFailedSinceLastClear)
        assertTrue(records[0].testNotCompletedThisOperationCycle)
        assertTrue(records[0].warningIndicatorRequested)
        assertEquals("012345", records[1].code)
        assertTrue(records[1].pending)
        assertTrue(records[1].confirmed)
        assertFalse(records[1].warningIndicatorRequested)
    }

    @Test
    fun acceptsAValidResponseWithNoDtcRecords() {
        // 0x02 returns only the availability mask when no DTC matches.
        assertTrue(UdsDtcParser.parse("5902FF").isEmpty())
    }

    @Test
    fun rejectsTruncatedRecordsInsteadOfReturningPartialResults() {
        assertTrue(UdsDtcParser.parse("5902FF0000010").isEmpty())
        assertTrue(UdsDtcParser.parse("5902FF000001").isEmpty())
    }

    @Test
    fun parsesSnapshotEnvelopeAndKeepsEcuDataRaw() {
        val snapshot = UdsDtcParser.parseSnapshot("5904D300010881020F1234AABBCC")
        assertEquals("D30001", snapshot?.code)
        assertEquals(0x08, snapshot?.statusByte)
        assertEquals(0x81, snapshot?.recordNumber)
        assertEquals(0x02, snapshot?.identifierCount)
        assertEquals("0F1234AABBCC", snapshot?.rawDataHex)
    }

    @Test
    fun handlesSnapshotStatusWithoutStoredSnapshotData() {
        val noSnapshot = UdsDtcParser.parseSnapshot("5904D30001FF")
        assertEquals("D30001", noSnapshot?.code)
        assertEquals(0xFF, noSnapshot?.statusByte)
        assertEquals(null, noSnapshot?.recordNumber)
        assertEquals(null, noSnapshot?.identifierCount)
        assertEquals("", noSnapshot?.rawDataHex)
        assertEquals(null, UdsDtcParser.parseSnapshot("5904"))
        assertEquals(null, UdsDtcParser.parseSnapshot("5904D300010802"))
        assertEquals(null, UdsDtcParser.parseSnapshot("5904D300010881020F1234AABB"))
    }

    @Test
    fun parsesExtendedDataEnvelopeWithoutGuessingItsMeaning() {
        val data = UdsDtcParser.parseExtendedData("5906D30001088127A0")
        assertEquals("D30001", data?.code)
        assertEquals(0x08, data?.statusByte)
        assertEquals(0x81, data?.recordNumber)
        assertEquals("27A0", data?.rawDataHex)
    }

    @Test
    fun acceptsDtcStatusWhenNoExtendedDataIsStoredAndRejectsMalformedEnvelope() {
        val noData = UdsDtcParser.parseExtendedData("5906D3000108")
        assertEquals("D30001", noData?.code)
        assertEquals(0x08, noData?.statusByte)
        assertEquals(null, noData?.recordNumber)
        assertEquals("", noData?.rawDataHex)
        assertEquals(null, UdsDtcParser.parseExtendedData("5906D30001FF0"))
    }

    @Test
    fun parsesSnapshotIdentificationRecords() {
        // 0x03 has no availability-mask byte: each record is DTC (3 bytes) + record number.
        val records = UdsDtcParser.parseSnapshotIdentification("590312345601AABBCC02")
        assertEquals(2, records.size)
        assertEquals("123456", records[0].code)
        assertEquals(0x01, records[0].recordNumber)
        assertEquals("AABBCC", records[1].code)
        assertEquals(0x02, records[1].recordNumber)
    }

    @Test
    fun acceptsEmptySnapshotIdentificationAndRejectsTruncatedRecords() {
        assertTrue(UdsDtcParser.parseSnapshotIdentification("5903").isEmpty())
        assertTrue(UdsDtcParser.parseSnapshotIdentification("590312345601AABBCC").isEmpty())
    }

    @Test
    fun parsesSupportedExtendedDataRecordWithAvailabilityMaskAndEchoedRecordNumber() {
        val emptySupport = UdsDtcParser.parseSupportedExtendedDataRecord("591AFF90")
        assertEquals(0xFF, emptySupport?.statusAvailabilityMask)
        assertEquals(0x90, emptySupport?.recordNumber)
        assertTrue(emptySupport?.dtcs?.isEmpty() == true)

        val support = UdsDtcParser.parseSupportedExtendedDataRecord("591AFF90000001FF0123452D")
        assertEquals(0xFF, support?.statusAvailabilityMask)
        assertEquals(0x90, support?.recordNumber)
        assertEquals(2, support?.dtcs?.size)
        assertEquals("000001", support?.dtcs?.get(0)?.code)
        assertTrue(support?.dtcs?.get(0)?.confirmed == true)
        assertEquals("012345", support?.dtcs?.get(1)?.code)
    }

    @Test
    fun rejectsMalformedSupportedExtendedDataRecord() {
        assertEquals(null, UdsDtcParser.parseSupportedExtendedDataRecord("591A"))
        assertEquals(null, UdsDtcParser.parseSupportedExtendedDataRecord("591AFF"))
        assertEquals(null, UdsDtcParser.parseSupportedExtendedDataRecord("591AFF90AA"))
    }

    @Test
    fun parsesSupportedDtcResponseWithAvailabilityMask() {
        val records = UdsDtcParser.parseSupportedDtc("590AFF0000010801234504")
        assertEquals(2, records.size)
        assertEquals("000001", records[0].code)
        assertEquals("012345", records[1].code)
        assertTrue(records[1].pending)
    }

    @Test
    fun ignoresNegativeAndUnrelatedResponses() {
        assertTrue(UdsDtcParser.parse("7F1978").isEmpty())
        assertTrue(UdsDtcParser.parse("NO DATA").isEmpty())
    }
}
