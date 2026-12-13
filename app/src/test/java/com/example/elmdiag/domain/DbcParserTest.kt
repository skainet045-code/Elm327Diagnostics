package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DbcParserTest {
    @Test
    fun parsesMessageAndCommonSignalDefinitions() {
        val result = DbcParser.parse(
            """
            BO_ 256 EngineData: 8 ECU
             SG_ VehicleSpeed : 0|16@1+ (0.01,0) [0|655.35] "km/h" ECU
             SG_ EngineTemp : 16|8@1+ (1,-40) [-40|215] "degC" ECU
            """.trimIndent()
        )
        assertTrue(result.warnings.isEmpty())
        val message = result.messages.single()
        assertEquals(256L, message.id)
        assertEquals("EngineData", message.name)
        assertEquals(2, message.signals.size)
        assertEquals(100.0, message.signals[0].decode(byteArrayOf(0x10, 0x27, 0x50, 0, 0, 0, 0, 0))!!, 0.0001)
        assertEquals(40.0, message.signals[1].decode(byteArrayOf(0x10, 0x27, 0x50, 0, 0, 0, 0, 0))!!, 0.0001)
    }

    @Test
    fun decodesBigEndianAndSignedSignals() {
        val result = DbcParser.parse(
            """
            BO_ 100 SignedData: 3 ECU
             SG_ BigEndian : 7|8@0+ (1,0) [0|255] "raw" ECU
             SG_ BigEndian16 : 7|16@0+ (1,0) [0|65535] "raw" ECU
             SG_ SignedLittle : 16|8@1- (1,0) [-128|127] "raw" ECU
            """.trimIndent()
        )
        val signals = result.messages.single().signals
        val payload = byteArrayOf(0xA5.toByte(), 0x5A, 0xFF.toByte())
        assertEquals(0xA5.toDouble(), signals[0].decode(payload)!!, 0.0)
        assertEquals(0xA55A.toDouble(), signals[1].decode(payload)!!, 0.0)
        assertEquals(-1.0, signals[2].decode(payload)!!, 0.0)
    }

    @Test
    fun rejectsSignalWhenPayloadIsTooShort() {
        val result = DbcParser.parse(
            """BO_ 1 Tiny: 1 ECU
                SG_ TooWide : 0|16@1+ (1,0) [0|65535] "" ECU""".trimIndent()
        )
        val signal = result.messages.single().signals.single()
        assertNull(signal.decode(byteArrayOf(0x01)))
    }

    @Test
    fun malformedDefinitionsProduceWarningsInsteadOfInventingSignals() {
        val result = DbcParser.parse("SG_ Orphan : 0|8@1+ (1,0) [0|255] \"raw\" ECU\nBO_ x Broken: 8 ECU")
        assertTrue(result.messages.isEmpty())
        assertEquals(2, result.warnings.size)
    }
}
