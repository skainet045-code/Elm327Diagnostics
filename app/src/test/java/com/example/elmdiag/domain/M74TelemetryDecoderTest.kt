package com.example.elmdiag.domain

import org.junit.Assert.*
import org.junit.Test

class M74TelemetryDecoderTest {
    private val realTrace = "6101008B009D0E18001302030055000002650050807C4EFF7B584122016521000001B76615000000005B0264002EFCD40038A10022011D0802D73A67"

    @Test fun decodesRealM74PositiveResponseAndPreservesEveryByte() {
        val decoded = M74TelemetryDecoder.decode(realTrace)!!
        assertEquals(60, decoded.responseLength)
        assertEquals(58, decoded.payloadLength)
        assertEquals(0x61, decoded.bytes[0])
        assertEquals(0x01, decoded.bytes[1])
        assertEquals(listOf(0x00, 0x8B, 0x00, 0x9D), decoded.statusBytes)
        assertEquals(60, decoded.bytes.size)
        assertEquals(0x67, decoded.bytes.last())
    }

    @Test fun exposesTemperatureAndSignedIgnitionCandidatesWithExplicitOffsets() {
        val decoded = M74TelemetryDecoder.decode(realTrace)!!
        assertTrue(decoded.candidates.any { it.offsets == "06" && it.value == -26.0 && it.unit == "°C" })
        assertTrue(decoded.candidates.any { it.offsets == "07" && it.value == -16.0 && it.unit == "°C" })
        assertTrue(decoded.candidates.any { it.offsets == "13" && it.value == 45.0 && it.unit == "°C" })
        assertTrue(decoded.candidates.any { it.offsets == "23" && it.value == -0.5 && it.unit == "° ПКВ" })
        assertTrue(decoded.candidates.any { it.offsets == "24" && it.value == 61.5 && it.unit == "° ПКВ" })
    }

    @Test fun acceptsDocumented62ByteFrameButRejectsMalformedOrWrongService() {
        val extended = realTrace + "0000"
        assertEquals(62, M74TelemetryDecoder.decode(extended)!!.responseLength)
        assertNull(M74TelemetryDecoder.decode(realTrace.dropLast(2)))
        assertNull(M74TelemetryDecoder.decode(realTrace + "00"))
        assertNull(M74TelemetryDecoder.decode("6201" + realTrace.drop(4)))
        assertNull(M74TelemetryDecoder.decode("61 01 GG"))
    }
}
