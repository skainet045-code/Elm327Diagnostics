package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class M74TelemetryDecoderTest {
    @Test
    fun parsesTheDocumentedSixtyTwoByteM74VectorWithoutChangingRawBytes() {
        val vector = "6101008B009D0E18001302030055000002650050807C4EFF7B584122016521000001B76615000000005B0264002EFCD40038A10022011D0802D73A67"

        val bytes = M74TelemetryDecoder.parseRawResponse(vector)

        assertEquals(60, bytes?.size)
        assertEquals(M74TelemetryByte(0, "61", 0x61), bytes?.first())
        assertEquals(M74TelemetryByte(1, "01", 0x01), bytes?.get(1))
        assertEquals(M74TelemetryByte(59, "67", 0x67), bytes?.last())
        assertEquals(vector, bytes?.joinToString("") { it.hex })
    }

    @Test
    fun stripsElmStatusNoiseBeforeParsingM74Vector() {
        val vector = "BUSINIT:OK6101008B009D0E18001302030055000002650050807C4EFF7B584122016521000001B76615000000005B0264002EFCD40038A10022011D0802D73A67>"

        assertEquals(60, M74TelemetryDecoder.parseRawResponse(vector)?.size)
    }

    @Test
    fun rejectsWrongLengthOrNonM74Response() {
        assertNull(M74TelemetryDecoder.parseRawResponse("6101AABB"))
        assertNull(M74TelemetryDecoder.parseRawResponse("6201008B009D0E18001302030055000002650050807C4EFF7B584122016521000001B76615000000005B0264002EFCD40038A10022011D0802D73A67"))
    }
}
