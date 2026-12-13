package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class J1939Dm1ParserTest {
    @Test fun parsesLampStatesAndOneDtc() {
        // CM=1 selects a legacy conversion; raw DTC bytes are retained without modern SPN/FMI decoding.
        val parsed = J1939Dm1Parser.parse("1B 00 39 30 05 87")
        assertEquals(0, parsed?.malfunctionIndicatorLamp)
        assertEquals(1, parsed?.redStopLamp)
        assertEquals(2, parsed?.amberWarningLamp)
        assertEquals(3, parsed?.protectLamp)
        assertEquals(0, parsed?.lampFlashStatus)
        assertEquals(listOf(J1939Dtc(null, null, 1, 7, "39300587")), parsed?.dtcs)
    }

    @Test fun parsesMultipleDtcRecords() {
        val parsed = J1939Dm1Parser.parse("00 00 01 00 01 03 08 06 00 01")
        assertEquals(
            listOf(J1939Dtc(1, 1, 0, 3, "01000103"), J1939Dtc(1544, 0, 0, 1, "08060001")),
            parsed?.dtcs
        )
    }

    @Test
    fun decodesPublishedJ1939Dm1ReferenceTraceSpn639Fmi14() {
        // Published DM1 sample: CAN ID 18FECA01, data 43 FF 7F 02 0E 01 FF FF.
        // The DTC bytes encode SPN 639, FMI 14, CM 0, occurrence count 1.
        val parsed = J1939Dm1Parser.parse("43 FF 7F 02 0E 01 FF FF")
        assertEquals(1, parsed?.malfunctionIndicatorLamp)
        assertEquals(0, parsed?.redStopLamp)
        assertEquals(0, parsed?.amberWarningLamp)
        assertEquals(3, parsed?.protectLamp)
        assertEquals(0xFF, parsed?.lampFlashStatus)
        assertEquals(listOf(J1939Dtc(639, 14, 0, 1, "7F020E01")), parsed?.dtcs)
    }

    @Test
    fun ignoresZeroDtcRecordInPublishedNoActiveFaultDm1Trace() {
        // Published no-fault DM1 example: lamp status 00 FF, zero DTC bytes, CAN padding FF FF.
        val parsed = J1939Dm1Parser.parse("03 FF 00 00 00 00 FF FF")
        assertEquals(3, parsed?.protectLamp)
        assertEquals(emptyList<J1939Dtc>(), parsed?.dtcs)
    }

    @Test fun acceptsTwoByteLampOnlyMessage() {
        val parsed = J1939Dm1Parser.parse("00 00")
        assertEquals(emptyList<J1939Dtc>(), parsed?.dtcs)
    }

    @Test fun ignoresJ1939FillerRecordsAfterLampBytes() {
        assertEquals(emptyList<J1939Dtc>(), J1939Dm1Parser.parse("00 00 FF FF FF FF FF FF")?.dtcs)
    }

    @Test fun acceptsDtcRecordWithTrailingCanPadding() {
        val parsed = J1939Dm1Parser.parse("00 00 39 30 05 87 FF FF")
        assertEquals(listOf(J1939Dtc(null, null, 1, 7, "39300587")), parsed?.dtcs)
    }

    @Test fun rejectsMalformedOrIncompletePayloads() {
        listOf("", "0", "GG", "00", "00 00 01", "00 00 01 02 03").forEach {
            assertNull(J1939Dm1Parser.parse(it))
        }
    }
}
