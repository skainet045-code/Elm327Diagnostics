package com.example.elmdiag.domain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class IsoTpTransmitSessionTest {
    @Test fun sendsSingleFrameWithoutFlowControl() {
        val session = IsoTpTransmitSession()
        val frame = session.begin(byteArrayOf(0x22, 0xF1.toByte(), 0x90.toByte()), 0)
        assertArrayEquals(byteArrayOf(0x03, 0x22, 0xF1.toByte(), 0x90.toByte()), frame)
        assertEquals(IsoTpTransmitSession.State.COMPLETE, session.state)
    }

    @Test fun waitsForFlowControlAndHonorsBlockSizeAndStmin() {
        val payload = ByteArray(30) { it.toByte() }
        val session = IsoTpTransmitSession()
        val first = session.begin(payload, 100)
        assertEquals(IsoTpTransmitSession.State.AWAITING_FLOW_CONTROL, session.state)
        assertArrayEquals(payload.copyOfRange(0, 6), IsoTpFrameCodec.decode(first).let {
            (it as IsoTpFrameCodec.Frame.First).initialPayload
        })
        assertNull(session.nextConsecutiveFrame(100))
        session.acceptFlowControl(byteArrayOf(0x30, 0x02, 0x02), 200)
        // STmin constrains spacing between Consecutive Frames, not the first CF after FC.
        assertNull(session.nextConsecutiveFrame(199))
        val cf1 = session.nextConsecutiveFrame(200)!!
        assertEquals(1, (IsoTpFrameCodec.decode(cf1) as IsoTpFrameCodec.Frame.Consecutive).sequenceNumber)
        assertNull(session.nextConsecutiveFrame(2_199))
        val cf2 = session.nextConsecutiveFrame(2_200)!!
        assertEquals(2, (IsoTpFrameCodec.decode(cf2) as IsoTpFrameCodec.Frame.Consecutive).sequenceNumber)
        assertEquals(IsoTpTransmitSession.State.AWAITING_FLOW_CONTROL, session.state)
        assertNull(session.nextConsecutiveFrame(10_000))
        session.acceptFlowControl(byteArrayOf(0x30, 0x00, 0x00), 10_001)
        while (session.state == IsoTpTransmitSession.State.READY) {
            session.nextConsecutiveFrame(10_001)
        }
        assertEquals(IsoTpTransmitSession.State.COMPLETE, session.state)
    }

    @Test fun handlesWaitAndRejectsWaitLimitAndOverflow() {
        val pdu = ByteArray(10)
        val waiting = IsoTpTransmitSession(maxWaitFrames = 1)
        waiting.begin(pdu, 0)
        waiting.acceptFlowControl(byteArrayOf(0x31, 0, 0), 10)
        assertEquals(IsoTpTransmitSession.State.AWAITING_FLOW_CONTROL, waiting.state)
        assertThrows(IllegalStateException::class.java) {
            waiting.acceptFlowControl(byteArrayOf(0x31, 0, 0), 20)
        }
        assertEquals(IsoTpTransmitSession.State.FAILED, waiting.state)

        val overflow = IsoTpTransmitSession()
        overflow.begin(pdu, 0)
        assertThrows(IllegalStateException::class.java) {
            overflow.acceptFlowControl(byteArrayOf(0x32, 0, 0), 1)
        }
        assertEquals(IsoTpTransmitSession.State.FAILED, overflow.state)
    }

    @Test fun transmitterSequenceNumberRollsOverAfterFifteen() {
        val payload = ByteArray(120) { it.toByte() }
        val session = IsoTpTransmitSession()
        session.begin(payload, 0)
        session.acceptFlowControl(byteArrayOf(0x30, 0x00, 0x00), 0)
        val sequenceNumbers = mutableListOf<Int>()
        while (session.state == IsoTpTransmitSession.State.READY) {
            val frame = session.nextConsecutiveFrame(0)!!
            sequenceNumbers += (IsoTpFrameCodec.decode(frame) as IsoTpFrameCodec.Frame.Consecutive).sequenceNumber
        }
        assertEquals((1..15).toList() + listOf(0, 1), sequenceNumbers)
        assertEquals(IsoTpTransmitSession.State.COMPLETE, session.state)
    }

    @Test fun decodesSubMillisecondStminForTransmitPacing() {
        val session = IsoTpTransmitSession()
        session.begin(ByteArray(15), 0)
        session.acceptFlowControl(byteArrayOf(0x30, 0x00, 0xF1.toByte()), 10)
        assertTrue(session.nextConsecutiveFrame(10) != null)
        assertNull(session.nextConsecutiveFrame(109))
        assertTrue(session.nextConsecutiveFrame(110) != null)
        assertEquals(IsoTpTransmitSession.State.COMPLETE, session.state)
    }

    @Test fun timesOutWaitingForFlowControl() {
        val session = IsoTpTransmitSession(flowControlTimeoutMicros = 500)
        session.begin(ByteArray(8), 1_000)
        assertFalse(session.checkTimeout(1_499))
        assertTrue(session.checkTimeout(1_500))
        assertEquals(IsoTpTransmitSession.State.FAILED, session.state)
    }

    @Test fun rejectsReservedStminAndRepeatedStart() {
        val session = IsoTpTransmitSession()
        session.begin(ByteArray(8), 0)
        assertThrows(IllegalStateException::class.java) { session.begin(ByteArray(8), 1) }
        assertThrows(IllegalStateException::class.java) {
            session.acceptFlowControl(byteArrayOf(0x30, 0, 0x80.toByte()), 1)
        }
        assertEquals(IsoTpTransmitSession.State.FAILED, session.state)
    }
}
