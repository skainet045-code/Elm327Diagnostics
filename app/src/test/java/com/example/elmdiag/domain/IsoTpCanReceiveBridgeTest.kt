package com.example.elmdiag.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class IsoTpCanReceiveBridgeTest {
    private class FakeRawCanTransport(
        override val incomingFrames: Flow<CanFrame> = flowOf()
    ) : RawCanTransport {
        val sentFrames = mutableListOf<CanFrame>()
        private var connected = false

        override fun isConnected(): Boolean = connected
        override suspend fun connect() { connected = true }
        override suspend fun disconnect() { connected = false }

        override suspend fun sendFrame(frame: CanFrame) {
            check(connected) { "Fake raw CAN transport is not connected" }
            sentFrames += frame
        }
    }

    @Test
    fun firstFrameSendsFlowControlOnExplicitReverseCanId() = runBlocking {
        val transport = FakeRawCanTransport()
        transport.connect()
        val bridge = IsoTpCanReceiveBridge(
            transport,
            IsoTpReceiveRouter(mapOf(0x7E8 to 0x7E0))
        )
        val firstFrame = IsoTpFrameCodec.encodeFirst(
            totalLength = 10,
            initialPayload = byteArrayOf(0x01, 0x02, 0x03, 0x04, 0x05, 0x06)
        )

        val result = bridge.accept(CanFrame(0x7E8, firstFrame))

        assertEquals(0x7E8, result.responseCanId)
        assertEquals(0x7E0, result.flowControlCanId)
        assertEquals(1, transport.sentFrames.size)
        assertEquals(0x7E0, transport.sentFrames.single().identifier)
        assertArrayEquals(
            IsoTpFrameCodec.encodeFlowControl(IsoTpFrameCodec.FlowStatus.CONTINUE_TO_SEND, 0, 0),
            transport.sentFrames.single().data
        )
    }

    @Test
    fun singleFrameCompletesWithoutSendingFlowControl() = runBlocking {
        val transport = FakeRawCanTransport()
        transport.connect()
        val bridge = IsoTpCanReceiveBridge(
            transport,
            IsoTpReceiveRouter(mapOf(0x7E8 to 0x7E0))
        )

        val result = bridge.accept(
            CanFrame(0x7E8, IsoTpFrameCodec.encodeSingle(byteArrayOf(0x41, 0x0C)))
        )

        assertTrue(result.event is IsoTpReassembler.Event.Complete)
        assertTrue(transport.sentFrames.isEmpty())
    }

    @Test
    fun receiveLoopRoutesIncomingFramesAndEmitsReassembledPdu() = runBlocking {
        val payload = byteArrayOf(0x41, 0x0C, 0x1A.toByte(), 0xF8.toByte(), 0x00, 0x00, 0x00, 0x00)
        val frames = IsoTpFrameCodec.segment(payload)
        val transport = FakeRawCanTransport(
            flowOf(CanFrame(0x7E8, frames[0]), CanFrame(0x7E8, frames[1]))
        )
        transport.connect()
        val bridge = IsoTpCanReceiveBridge(
            transport,
            IsoTpReceiveRouter(mapOf(0x7E8 to 0x7E0))
        )
        val events = mutableListOf<IsoTpReceiveRouter.RoutedResult>()

        bridge.receive { events += it }

        assertEquals(2, events.size)
        assertTrue(events.last().event is IsoTpReassembler.Event.Complete)
        assertArrayEquals(payload, (events.last().event as IsoTpReassembler.Event.Complete).payload)
        assertEquals(1, transport.sentFrames.size)
        assertEquals(0x7E0, transport.sentFrames.single().identifier)
    }

    @Test
    fun rejectsFramesWhenTransportIsDisconnected() {
        val transport = FakeRawCanTransport()
        val bridge = IsoTpCanReceiveBridge(
            transport,
            IsoTpReceiveRouter(mapOf(0x7E8 to 0x7E0))
        )
        assertThrows(IllegalStateException::class.java) {
            runBlocking {
                bridge.accept(
                    CanFrame(0x7E8, IsoTpFrameCodec.encodeSingle(byteArrayOf(0x41, 0x0C)))
                )
            }
        }
    }

    @Test
    fun routesExtended29BitIsoTpAndSendsFlowControlOnExplicitReverseId() = runBlocking {
        val transport = FakeRawCanTransport()
        transport.connect()
        val bridge = IsoTpCanReceiveBridge(
            transport,
            IsoTpReceiveRouter(
                responseToRequestCanIds = mapOf(0x18DAF110 to 0x18DA10F1),
                isExtendedId = true
            )
        )
        val firstFrame = IsoTpFrameCodec.encodeFirst(
            totalLength = 10,
            initialPayload = byteArrayOf(0x01, 0x02, 0x03, 0x04, 0x05, 0x06)
        )
        val result = bridge.accept(CanFrame(0x18DAF110, firstFrame, isExtendedId = true))

        assertEquals(0x18DA10F1, result.flowControlCanId)
        assertEquals(1, transport.sentFrames.size)
        assertEquals(0x18DA10F1, transport.sentFrames.single().identifier)
        assertTrue(transport.sentFrames.single().isExtendedId)
    }

    @Test
    fun rejectsIdentifierWidthMismatchAgainstConfiguredIsoTpRoute() {
        runBlocking {
            val transport = FakeRawCanTransport()
            transport.connect()
            val bridge = IsoTpCanReceiveBridge(
                transport,
                IsoTpReceiveRouter(mapOf(0x7E8 to 0x7E0))
            )
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    bridge.accept(
                        CanFrame(0x18DAF110, byteArrayOf(0x01, 0x41), isExtendedId = true)
                    )
                }
            }
        }
    }

    @Test
    fun frameValidatesIdentifierWidthAndClassicalPayloadLength() {
        assertThrows(IllegalArgumentException::class.java) {
            CanFrame(identifier = 0x800, data = byteArrayOf(0x01))
        }
        assertThrows(IllegalArgumentException::class.java) {
            CanFrame(identifier = 0x20000000, data = byteArrayOf(0x01), isExtendedId = true)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CanFrame(identifier = 0x7E8, data = ByteArray(9))
        }
    }
}
