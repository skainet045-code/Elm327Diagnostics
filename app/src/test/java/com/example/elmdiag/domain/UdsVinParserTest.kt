package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UdsVinParserTest {
    @Test fun decodesVinAfterUdsPositiveResponse() {
        assertEquals("1HGCM82633A004352", UdsVinParser.parse("7E8 10 14 62 F1 90 31 48 47 43 4D 38 32 36 33 33 41 30 30 34 33 35 32"))
    }

    @Test fun rejectsMissingMarkerShortPayloadAndNonVinCharacters() {
        assertNull(UdsVinParser.parse("7F 22 31"))
        assertNull(UdsVinParser.parse("62F190314847"))
        assertNull(UdsVinParser.parse("62F19020202020202020202020202020202020"))
    }
}
