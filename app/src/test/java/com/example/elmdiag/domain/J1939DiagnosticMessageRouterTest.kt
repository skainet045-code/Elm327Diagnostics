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
    fun preservesPdu1DestinationWhenPgnIsUnknown() {
        val result = J1939DiagnosticMessageRouter.parse(
            identifier = 0x18EAF9F1L,
            payloadHex = "not-even-parsed"
        )
        assertEquals(J1939DiagnosticRouteStatus.UNKNOWN_PGN, result.status)
        assertEquals(0xEA00, result.pgn)
        assertEquals(0xF1, result.sourceAddress)
        assertEquals(0xF9, result.destinationAddress)
    }

    @Test
    fun reportsInvalidIdentifierAndDm1PayloadSeparately() {
        val invalidId = J1939DiagnosticMessageRouter.parse(-1L, "0000")
        assertEquals(J1939DiagnosticRouteStatus.INVALID_IDENTIFIER, invalidId.status)
        val oversizedId = J1939DiagnosticMessageRouter.parse(0x20000000L, "0000")
        assertEquals(J1939DiagnosticRouteStatus.INVALID_IDENTIFIER, oversizedId.status)

        val invalidPayload = J1939DiagnosticMessageRouter.parse(0x0CFECA80L, "XYZ")
        assertEquals(J1939DiagnosticRouteStatus.INVALID_PAYLOAD, invalidPayload.status)
        assertEquals("DM1", invalidPayload.acronym)
    }

    @Test
    fun routerPgnConstantsStayInSyncWithCanonicalDiagnosticIndex() {
        val stream = javaClass.getResourceAsStream("/diagnostic-messages.json")
            ?: error("Canonical J1939 diagnostic message index is missing from test resources")
        val json = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val messages = extractMessageObjects(json)
        val indexed = messages.associate { message ->
            val acronymValue = message.substringAfter("\"acronym\"", "")
                .substringAfter(':', "").trim()
            val acronym = acronymValue.takeIf { it.startsWith('"') }
                ?.drop(1)?.substringBefore('"') ?: error("Missing J1939 acronym")
            val pgnValue = message.substringAfter("\"pgn\"", "")
                .substringAfter(':', "").trim().takeWhile { it.isDigit() }
            val pgn = pgnValue.toIntOrNull() ?: error("Missing J1939 PGN")
            acronym to pgn
        }

        assertEquals(setOf("DM1", "DM2"), indexed.keys)
        assertEquals(indexed["DM1"], J1939DiagnosticMessageRouter.DM1_PGN)
        assertEquals(indexed["DM2"], J1939DiagnosticMessageRouter.DM2_PGN)
    }

    private fun extractMessageObjects(json: String): List<String> {
        val messagesKey = json.indexOf("\"messages\"")
        if (messagesKey < 0) error("Missing messages array")
        val arrayStart = json.indexOf('[', messagesKey)
        if (arrayStart < 0) error("Missing messages array")
        val result = mutableListOf<String>()
        var depth = 0
        var objectStart = -1
        var inString = false
        var escaped = false
        for (index in arrayStart + 1 until json.length) {
            val char = json[index]
            if (inString) {
                if (escaped) escaped = false
                else if (char.code == 92) escaped = true
                else if (char == '"') inString = false
            } else when (char) {
                '"' -> inString = true
                '{' -> {
                    if (depth == 0) objectStart = index
                    depth++
                }
                '}' -> {
                    depth--
                    if (depth == 0 && objectStart >= 0) {
                        result += json.substring(objectStart, index + 1)
                        objectStart = -1
                    }
                }
                ']' -> if (depth == 0) return result
            }
        }
        error("Unterminated messages array")
    }

}
