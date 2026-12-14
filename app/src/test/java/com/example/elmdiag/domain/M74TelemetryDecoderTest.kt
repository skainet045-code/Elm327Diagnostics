package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class M74TelemetryDecoderTest {
    private val liveVehicleVector =
        "6101018B00B10D8C0008029D0088000003A5007580084EFF80004100008000000001D86D0000000000560308002A0172FFCFAB202201010000023A67"

    @Test
    fun decodesVerifiedLiveVehicleM74VectorAndPreservesRawBytes() {
        val bytes = M74TelemetryDecoder.parseRawResponse(liveVehicleVector)
        val readings = M74TelemetryDecoder.decodeLiveReadings(liveVehicleVector).orEmpty().associateBy { it.pid }

        assertEquals(60, bytes?.size)
        assertEquals(M74TelemetryByte(0, "61", 0x61), bytes?.first())
        assertEquals(M74TelemetryByte(1, "01", 0x01), bytes?.get(1))
        assertEquals(M74TelemetryByte(59, "67", 0x67), bytes?.last())
        assertEquals(liveVehicleVector, bytes?.joinToString("") { it.hex })

        assertEquals(867.0, readings.getValue("VAZ_KWP_RPM").value, 0.001)
        assertEquals(66.9, readings.getValue("VAZ_KWP_COOLANT").value, 0.001)
        assertEquals(13.6, readings.getValue("VAZ_KWP_VOLTAGE").value, 0.001)
        assertEquals(9.33, readings.getValue("VAZ_KWP_MAF").value, 0.001)
        assertEquals(0.8, readings.getValue("VAZ_KWP_THROTTLE").value, 0.001)
        assertEquals(11.7, readings.getValue("VAZ_KWP_INTAKE_TEMP").value, 0.001)
        assertEquals(-0.5, readings.getValue("VAZ_KWP_IGNITION").value, 0.001)
    }

    @Test
    fun rejectsUnverified62ByteLayout() {
        val unverifiedLength = liveVehicleVector + "0000"
        assertNull(M74TelemetryDecoder.parseRawResponse(unverifiedLength))
        assertNull(M74TelemetryDecoder.decodeLiveReadings(unverifiedLength))
    }

    @Test
    fun stripsElmStatusNoiseBeforeDecodingM74Vector() {
        val noisy = "BUSINIT:OK$liveVehicleVector>"

        assertEquals(7, M74TelemetryDecoder.decodeLiveReadings(noisy)?.size)
    }

    @Test
    fun rejectsWrongLengthOrNonM74Response() {
        assertNull(M74TelemetryDecoder.parseRawResponse("6101AABB"))
        assertNull(M74TelemetryDecoder.decodeLiveReadings("6201008B009D0E18001302030055000002650050807C4EFF7B584122016521000001B76615000000005B0264002EFCD40038A10022011D0802D73A67"))
    }
}
