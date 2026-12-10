package com.example.elmdiag.domain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class IsoTpReceiveSessionTest {
    @Test fun sendsInitialAndPerBlockFlowControl() {
        val payload = ByteArray(20) { (it + 1).toByte() }
        val frames = IsoTpFrameCodec.segment(payload)
        val session = IsoTpReceiveSession(receiveBlockSize = 1, receiveStMinRaw = 0xF2)

        val first = session.accept(frames[0])
        assertTrue(first.event is IsoTpReassembler.Event.Started)
        val firstFc = IsoTpFrameCodec.decode(first.flowControlResponse!!)
            as IsoTpFrameCodec.Frame.FlowControl
        assertEquals(IsoTpFrameCodec.FlowStatus.CONTINUE_TO_SEND, firstFc.status)
        assertEquals(1, firstFc.blockSize)
        assertEquals(200, firstFc.separationTimeMicros)

        val second = session.accept(frames[1])
        assertTrue(second.event is IsoTpReassembler.Event.Progress)
        assertTrue(second.flowControlResponse != null)

        val third = session.accept(frames[2])
        assertTrue(third.event is IsoTpReassembler.Event.Complete)
        assertArrayEquals(payload, (third.event as IsoTpReassembler.Event.Complete).payload)
        assertNull(third.flowControlResponse)
        assertFalse(session.isInProgress)
    }

    @Test fun respondsWithOverflowWhenPduExceedsConfiguredMaximum() {
        val session = IsoTpReceiveSession(maxPduLength = 16)
        val result = session.accept(IsoTpFrameCodec.encodeFirst(17, byteArrayOf(1, 2, 3, 4, 5, 6)))
        val fc = IsoTpFrameCodec.decode(result.flowControlResponse!!)
            as IsoTpFrameCodec.Frame.FlowControl
        assertEquals(IsoTpFrameCodec.FlowStatus.OVERFLOW, fc.status)
        assertNull(result.event)
        assertFalse(session.isInProgress)
    }

    @Test fun validatesConfiguredFlowControlParameters() {
        assertThrows(IllegalArgumentException::class.java) {
            IsoTpReceiveSession(receiveBlockSize = 256)
        }
        assertThrows(IllegalArgumentException::class.java) {
            IsoTpReceiveSession(receiveStMinRaw = 0x80)
        }
    }
}
