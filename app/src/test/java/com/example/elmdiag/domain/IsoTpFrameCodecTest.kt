package com.example.elmdiag.domain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class IsoTpFrameCodecTest {
    @Test fun decodesSingleFrameAndExcludesPadding() {
        val frame = IsoTpFrameCodec.decode(hex("03 22 F1 90 AA BB CC DD"))
        require(frame is IsoTpFrameCodec.Frame.Single)
        assertArrayEquals(hex("22 F1 90"), frame.payload)
    }

    @Test fun decodesFirstAndConsecutiveFrames() {
        val first = IsoTpFrameCodec.decode(hex("10 14 62 F1 90 31 4A 34"))
        require(first is IsoTpFrameCodec.Frame.First)
        assertEquals(20, first.totalLength)
        assertArrayEquals(hex("62 F1 90 31 4A 34"), first.initialPayload)

        val consecutive = IsoTpFrameCodec.decode(hex("2F 47 58"))
        require(consecutive is IsoTpFrameCodec.Frame.Consecutive)
        assertEquals(15, consecutive.sequenceNumber)
        assertArrayEquals(hex("47 58"), consecutive.payload)
    }

    @Test fun decodesFlowControlAndStMinUnits() {
        val frame = IsoTpFrameCodec.decode(hex("30 08 F3"))
        require(frame is IsoTpFrameCodec.Frame.FlowControl)
        assertEquals(IsoTpFrameCodec.FlowStatus.CONTINUE_TO_SEND, frame.status)
        assertEquals(8, frame.blockSize)
        assertEquals(300, frame.separationTimeMicros)
        assertEquals(127_000, IsoTpFrameCodec.decodeStMinMicros(0x7F))
        assertNull(IsoTpFrameCodec.decodeStMinMicros(0x80))
    }

    @Test fun segmentsLongPayloadAndWrapsSequenceNumber() {
        val payload = ByteArray(120) { it.toByte() }
        val frames = IsoTpFrameCodec.segment(payload)
        val first = IsoTpFrameCodec.decode(frames.first())
        require(first is IsoTpFrameCodec.Frame.First)
        assertEquals(120, first.totalLength)
        assertEquals(18, frames.size)
        val last = IsoTpFrameCodec.decode(frames.last())
        require(last is IsoTpFrameCodec.Frame.Consecutive)
        assertEquals(1, last.sequenceNumber)
    }

    @Test fun rejectsTruncatedAndReservedFrames() {
        assertThrows(IllegalArgumentException::class.java) { IsoTpFrameCodec.decode(hex("00 11")) }
        assertThrows(IllegalArgumentException::class.java) { IsoTpFrameCodec.decode(hex("10 05 01 02")) }
        assertThrows(IllegalArgumentException::class.java) { IsoTpFrameCodec.decode(hex("33 00 00")) }
        assertThrows(IllegalArgumentException::class.java) {
            IsoTpFrameCodec.encodeFlowControl(IsoTpFrameCodec.FlowStatus.CONTINUE_TO_SEND, 0, 0x80)
        }
    }

    private fun hex(value: String): ByteArray =
        value.split(Regex("\\s+")).map { it.toInt(16).toByte() }.toByteArray()
}
