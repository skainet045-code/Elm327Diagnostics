package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class J1939Dm1ParserTest {
    @Test fun parsesLampStatesAndOneDtc() {
        // SPN 12345 = 0x03039; FMI 5; CM 1; occurrence count 7.
        val parsed = J1939Dm1Parser.parse("1B 00 39 30 28 0F")
        assertEquals(3, parsed?.malfunctionIndicatorLamp)
        assertEquals(2, parsed?.redStopLamp)
        assertEquals(1, parsed?.amberWarningLamp)
        assertEquals(0, parsed?.protectLamp)
        assertEquals(0, parsed?.lampFlashStatus)
        assertEquals(listOf(J1939Dtc(12345, 5, 1, 7)), parsed?.dtcs)
    }

    @Test fun parsesMultipleDtcRecords() {
        val parsed = J1939Dm1Parser.parse("00 00 01 00 08 06 08 06 00 02")
        assertEquals(
            listOf(J1939Dtc(1, 1, 0, 3), J1939Dtc(1544, 0, 0, 1)),
            parsed?.dtcs
        )
    }

    @Test fun acceptsTwoByteLampOnlyMessage() {
        val parsed = J1939Dm1Parser.parse("00 00")
        assertEquals(emptyList<J1939Dtc>(), parsed?.dtcs)
    }

    @Test fun ignoresJ1939FillerRecordsAfterLampBytes() {
        assertEquals(emptyList<J1939Dtc>(), J1939Dm1Parser.parse("00 00 FF FF FF FF FF FF")?.dtcs)
    }

    @Test fun acceptsDtcRecordWithTrailingCanPadding() {
        val parsed = J1939Dm1Parser.parse("00 00 39 30 28 0F FF FF")
        assertEquals(listOf(J1939Dtc(12345, 5, 1, 7)), parsed?.dtcs)
    }

    @Test fun rejectsMalformedOrIncompletePayloads() {
        listOf("", "0", "GG", "00", "00 00 01", "00 00 01 02 03").forEach {
            assertNull(J1939Dm1Parser.parse(it))
        }
    }
}
