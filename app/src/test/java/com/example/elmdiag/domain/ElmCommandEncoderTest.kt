package com.example.elmdiag.domain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ElmCommandEncoderTest {
    @Test
    fun appendsExactlyOneCarriageReturn() {
        assertArrayEquals(
            byteArrayOf(0x30, 0x31, 0x30, 0x31, 0x0D),
            ElmCommandEncoder.encode("  0101  ")
        )
    }

    @Test
    fun doesNotAppendLineFeedOrLiteralBackslashSequence() {
        val encoded = ElmCommandEncoder.encode("ATZ")
        assertEquals(4, encoded.size)
        assertEquals(0x0D, encoded.last().toInt() and 0xFF)
        assertEquals(-1, encoded.indexOf(0x0A.toByte()))
        assertEquals(-1, encoded.indexOf('\\'.code.toByte()))
    }

    @Test
    fun rejectsEmbeddedCommandTerminators() {
        assertThrows(IllegalArgumentException::class.java) {
            ElmCommandEncoder.encode("0100\rATZ")
        }
        assertThrows(IllegalArgumentException::class.java) {
            ElmCommandEncoder.encode("0100\nATZ")
        }
    }

    @Test
    fun rejectsNonAsciiAndControlCharacters() {
        assertThrows(IllegalArgumentException::class.java) {
            ElmCommandEncoder.encode("0100\u0000")
        }
        assertThrows(IllegalArgumentException::class.java) {
            ElmCommandEncoder.encode("ATЖ")
        }
    }

    @Test
    fun rejectsBlankCommand() {
        assertThrows(IllegalArgumentException::class.java) {
            ElmCommandEncoder.encode("  \t ")
        }
    }
}
