package com.example.elmdiag.domain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class IsoTpReassemblerTest {
    @Test fun reassemblesPduAcrossFirstAndConsecutiveFrames() {
        val payload = ByteArray(20) { (it + 1).toByte() }
        val frames = IsoTpFrameCodec.segment(payload)
        val reassembler = IsoTpReassembler()

        val started = reassembler.accept(frames[0])
        require(started is IsoTpReassembler.Event.Started)
        assertEquals(20, started.totalLength)
        assertTrue(reassembler.isInProgress)

        val progress = reassembler.accept(frames[1])
        require(progress is IsoTpReassembler.Event.Progress)
        assertEquals(13, progress.receivedBytes)

        val complete = reassembler.accept(frames[2])
        require(complete is IsoTpReassembler.Event.Complete)
        assertArrayEquals(payload, complete.payload)
        assertFalse(reassembler.isInProgress)
    }

    @Test
    fun reassemblesVendorPublishedIsoTpMode09VinTrace() {
        // OBDLink FRPM manual, ISO 15765 example with ATH1/ATCAF1 (section 12):
        // 7E8 10 14 49 02 01 31 47 31 / 7E8 21 4A 43 35 34 34 34 52 /
        // 7E8 22 37 32 35 32 33 36 37. The CAN ID is stripped before reassembly.
        fun bytes(hex: String) = hex.split(" ").map { it.toInt(16).toByte() }.toByteArray()
        val reassembler = IsoTpReassembler()

        val started = reassembler.accept(bytes("10 14 49 02 01 31 47 31"))
        assertTrue(started is IsoTpReassembler.Event.Started)
        val first = reassembler.accept(bytes("21 4A 43 35 34 34 34 52"))
        assertTrue(first is IsoTpReassembler.Event.Progress)
        val complete = reassembler.accept(bytes("22 37 32 35 32 33 36 37"))
        assertTrue(complete is IsoTpReassembler.Event.Complete)
        assertArrayEquals(
            bytes("49 02 01 31 47 31 4A 43 35 34 34 34 52 37 32 35 32 33 36 37"),
            (complete as IsoTpReassembler.Event.Complete).payload
        )
    }

    @Test fun rejectsUnexpectedSequenceAndResetsTransfer() {
        val reassembler = IsoTpReassembler()
        reassembler.accept(IsoTpFrameCodec.encodeFirst(12, byteArrayOf(1, 2, 3, 4, 5, 6)))

        assertThrows(IllegalArgumentException::class.java) {
            reassembler.accept(IsoTpFrameCodec.encodeConsecutive(2, byteArrayOf(7, 8, 9, 10, 11, 12)))
        }
        assertFalse(reassembler.isInProgress)
    }

    @Test fun rejectsConsecutiveFrameWithoutFirstFrame() {
        val reassembler = IsoTpReassembler()
        assertThrows(IllegalStateException::class.java) {
            reassembler.accept(IsoTpFrameCodec.encodeConsecutive(1, byteArrayOf(1)))
        }
    }

    @Test fun trimsFinalFramePaddingToDeclaredPduLength() {
        val reassembler = IsoTpReassembler()
        reassembler.accept(IsoTpFrameCodec.encodeFirst(9, byteArrayOf(1, 2, 3, 4, 5, 6)))
        val complete = reassembler.accept(IsoTpFrameCodec.encodeConsecutive(1, byteArrayOf(7, 8, 9, 0x55, 0x55)))
        require(complete is IsoTpReassembler.Event.Complete)
        assertArrayEquals(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9), complete.payload)
    }

    @Test fun rejectsPduAboveConfiguredMaximum() {
        val reassembler = IsoTpReassembler(maxPduLength = 32)
        assertThrows(IllegalArgumentException::class.java) {
            reassembler.accept(IsoTpFrameCodec.encodeFirst(33, byteArrayOf(1, 2, 3, 4, 5, 6)))
        }
        assertFalse(reassembler.isInProgress)
    }
    @Test fun reassemblesAcrossSequenceNumberRollover() {
        val payload = ByteArray(120) { it.toByte() }
        val reassembler = IsoTpReassembler()
        val frames = IsoTpFrameCodec.segment(payload)
        var completed: IsoTpReassembler.Event.Complete? = null

        frames.forEach { frame ->
            val event = reassembler.accept(frame)
            if (event is IsoTpReassembler.Event.Complete) completed = event
        }

        assertArrayEquals(payload, completed?.payload)
        assertFalse(reassembler.isInProgress)
    }

}
