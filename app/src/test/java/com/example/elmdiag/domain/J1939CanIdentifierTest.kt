package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class J1939CanIdentifierTest {
    @Test
    fun decodesPdu2Dm1IdentifierAndRetainsGroupExtension() {
        // Priority 3, PGN 0xFECA (DM1), source address 0x80.
        val decoded = J1939CanIdentifier.decode(0x0CFECA80L)
        assertEquals(3, decoded?.priority)
        assertEquals(0, decoded?.reservedBit)
        assertEquals(0, decoded?.dataPage)
        assertEquals(0xFE, decoded?.pduFormat)
        assertEquals(0xCA, decoded?.pduSpecific)
        assertEquals(0x80, decoded?.sourceAddress)
        assertNull(decoded?.destinationAddress)
        assertEquals(65226, decoded?.parameterGroupNumber)
    }

    @Test
    fun decodesPdu1DestinationAndClearsDestinationFromPgn() {
        // Request PGN 0xEA00, destination 0xF9, source 0xF1.
        val decoded = J1939CanIdentifier.decode(0x18EAF9F1L)
        assertEquals(6, decoded?.priority)
        assertEquals(0xEA, decoded?.pduFormat)
        assertEquals(0xF9, decoded?.pduSpecific)
        assertEquals(0xF9, decoded?.destinationAddress)
        assertEquals(0xF1, decoded?.sourceAddress)
        assertEquals(0xEA00, decoded?.parameterGroupNumber)
    }

    @Test
    fun retainsReservedAndDataPageBitsInPgn() {
        // Reserved=1, data page=1, PF=0xEF (PDU1), PS=0x23.
        val decoded = J1939CanIdentifier.decode(0x03EFE123L)
        assertEquals(1, decoded?.reservedBit)
        assertEquals(1, decoded?.dataPage)
        assertEquals(0x23, decoded?.destinationAddress)
        assertEquals(0x3EF00, decoded?.parameterGroupNumber)
    }

    @Test
    fun rejectsIdentifiersOutside29BitRange() {
        assertNull(J1939CanIdentifier.decode(-1L))
        assertNull(J1939CanIdentifier.decode(0x20000000L))
        assertNull(J1939CanIdentifier.decode(0xFFFFFFFFL))
    }

    @Test
    fun decodesBoundaryPduFormats() {
        val pdu1 = J1939CanIdentifier.decode(0x00EF0102L)
        val pdu2 = J1939CanIdentifier.decode(0x00F00102L)
        assertEquals(0xEF00, pdu1?.parameterGroupNumber)
        assertEquals(0x01, pdu1?.destinationAddress)
        assertEquals(0xF001, pdu2?.parameterGroupNumber)
        assertNull(pdu2?.destinationAddress)
    }
}
