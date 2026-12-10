package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UdsDataIdentifierParserTest {
    @Test fun extractsPayloadAfterPositiveResponseAndDid() {
        assertEquals("31 32 33 34 35 36", UdsDataIdentifierParser.parsePayload("62F190313233343536", "F190"))
    }

    @Test fun findsPayloadAfterElmIsoTpHeader() {
        assertEquals("01 02 A0", UdsDataIdentifierParser.parsePayload("10 09 62 F1 90 01 02 A0", "F190"))
    }

    @Test fun rejectsNegativeMalformedAndUnmatchedResponses() {
        assertNull(UdsDataIdentifierParser.parsePayload("7F 22 31", "F190"))
        assertNull(UdsDataIdentifierParser.parsePayload("62F1910102", "F190"))
        assertNull(UdsDataIdentifierParser.parsePayload("62F19001", "ZZZZ"))
    }
}
