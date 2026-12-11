package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class J1939DiagnosticMessageRouterTest {
    @Test
    fun routesDm1PgnToProductionPayloadParser() {
        val result = J1939DiagnosticMessageRouter.parse(
            identifier = 0x0CFECA80L,
            payloadHex = "00 00 FF FF FF FF FF FF"
        )
        assertEquals(J1939DiagnosticRouteStatus.DECODED, result.status)
        assertEquals(65226, result.pgn)
        assertEquals(0x80, result.sourceAddress)
        assertEquals("DM1", result.acronym)
        assertNotNull(result.message)
        assertEquals(emptyList<J1939Dtc>(), result.message?.payload?.dtcs)
    }

    @Test
    fun identifiesDm2WithoutClaimingItIsImplemented() {
        val result = J1939DiagnosticMessageRouter.parse(
            identifier = 0x0CFECB80L,
            payloadHex = "0000"
        )
        assertEquals(J1939DiagnosticRouteStatus.KNOWN_BUT_UNSUPPORTED, result.status)
        assertEquals(65227, result.pgn)
        assertEquals("DM2", result.acronym)
        assertNull(result.message)
    }

    @Test
    fun leavesUnknownPgnUnparsed() {
        val result = J1939DiagnosticMessageRouter.parse(
            identifier = 0x0CF00480L,
            payloadHex = "0000000000000000"
        )
        assertEquals(J1939DiagnosticRouteStatus.UNKNOWN_PGN, result.status)
        assertEquals(0xF004, result.pgn)
        assertNull(result.message)
    }

    @Test
    fun reportsInvalidIdentifierAndDm1PayloadSeparately() {
        val invalidId = J1939DiagnosticMessageRouter.parse(-1L, "0000")
        assertEquals(J1939DiagnosticRouteStatus.INVALID_IDENTIFIER, invalidId.status)

        val invalidPayload = J1939DiagnosticMessageRouter.parse(0x0CFECA80L, "XYZ")
        assertEquals(J1939DiagnosticRouteStatus.INVALID_PAYLOAD, invalidPayload.status)
        assertEquals("DM1", invalidPayload.acronym)
    }
}
