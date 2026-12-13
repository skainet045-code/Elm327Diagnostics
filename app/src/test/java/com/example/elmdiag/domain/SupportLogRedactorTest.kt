package com.example.elmdiag.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupportLogRedactorTest {
    private val vin = "1HGCM82633A004352"

    private fun vinHex(): String = vin.toByteArray(Charsets.US_ASCII).joinToString("") {
        (it.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0')
    }

    @Test
    fun redactsMode09VinBytesInCompactAndSpacedResponses() {
        val hex = vinHex()
        val spaced = hex.chunked(2).joinToString(" ")
        val compactResult = SupportLogRedactor.redact("0902 -> 490201$hex")
        val spacedResult = SupportLogRedactor.redact("0902 -> 49 02 01 $spaced")

        assertTrue(compactResult.contains("[VIN скрыт]"))
        assertTrue(spacedResult.contains("[VIN скрыт]"))
        assertFalse(compactResult.contains(hex))
        assertFalse(spacedResult.contains(hex))
    }

    @Test
    fun redactsUdsF190VinBytes() {
        val hex = vinHex()
        val redacted = SupportLogRedactor.redact("22F190 -> 62F190$hex")

        assertTrue(redacted.contains("[VIN скрыт]"))
        assertFalse(redacted.contains(hex))
    }

    @Test
    fun redactsPlainVinIpAndMacButPreservesOrdinaryDiagnosticHex() {
        val redacted = SupportLogRedactor.redact(
            "VIN=$vin IP=192.168.0.10 MAC=AA:BB:CC:DD:EE:FF DTC=5902FF000001FF"
        )

        assertFalse(redacted.contains(vin))
        assertFalse(redacted.contains("192.168.0.10"))
        assertFalse(redacted.contains("AA:BB:CC:DD:EE:FF"))
        assertTrue(redacted.contains("DTC=5902FF000001FF"))
        assertTrue(redacted.contains("[VIN скрыт]"))
        assertTrue(redacted.contains("[IP скрыт]"))
        assertTrue(redacted.contains("[MAC скрыт]"))
    }
}
