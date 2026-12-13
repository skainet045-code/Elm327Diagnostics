package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Kwp2000PidDecoderTest {
    @Test fun decodesAllCataloguedScalarFormulas() {
        assertEquals(-1.0, Kwp2000PidDecoder.decode("signed(A) * 0.5", "FE", 0)!!, 0.000001)
        assertEquals(6.0, Kwp2000PidDecoder.decode("5.2 + A * 0.05", "10", 0)!!, 0.000001)
        assertEquals(8.0, Kwp2000PidDecoder.decode("((A * 256) + B) / 125", "03 E8", 0)!!, 0.000001)
        assertEquals(100.0, Kwp2000PidDecoder.decode("((A * 256) + B) / 10", "03E8", 0)!!, 0.000001)
        assertEquals(20.0, Kwp2000PidDecoder.decode("((A * 256) + B) / 50", "03 E8", 0)!!, 0.000001)
        assertEquals(0.64, Kwp2000PidDecoder.decode("A * 0.005", "80", 0)!!, 0.000001)
        assertEquals(0.5, Kwp2000PidDecoder.decode("((A * 256) + B) / 32768", "40 00", 0)!!, 0.000001)
    }

    @Test
    fun decodesPublishedKwp2000ReadDataByLocalIdentifierTrace() {
        // Published KWP2000 example: request 21 07, response 61 07 01 F1 10.
        // Formula type 0x01: X0 * X1 / 5 = 0xF1 * 0x10 / 5 = 771.2 rpm.
        assertEquals(771.2, Kwp2000PidDecoder.decode("A * B / 5", "61 07 01 F1 10", 3)!!, 0.000001)
    }

    @Test fun appliesByteOffsetToResponsePayload() {
        assertEquals(8.0, Kwp2000PidDecoder.decode("((A * 256) + B) / 125", "C1 01 03 E8", 2)!!, 0.000001)
        assertEquals(5.2, Kwp2000PidDecoder.decode("5.2 + A * 0.05", "00 00", 0)!!, 0.000001)
    }

    @Test fun rejectsUnknownFormulaAndInvalidOffsets() {
        assertNull(Kwp2000PidDecoder.decode("A + B", "0102", 0))
        assertNull(Kwp2000PidDecoder.decode("A * 0.005", "80", -1))
        assertNull(Kwp2000PidDecoder.decode("A * 0.005", "80", 1))
    }

    @Test fun rejectsMalformedAndTruncatedResponses() {
        assertNull(Kwp2000PidDecoder.decode("((A * 256) + B) / 125", "03", 0))
        assertNull(Kwp2000PidDecoder.decode("A * 0.005", "F", 0))
        assertNull(Kwp2000PidDecoder.decode("A * 0.005", "GG", 0))
    }
}
