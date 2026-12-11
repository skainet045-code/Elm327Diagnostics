package com.example.elmdiag.domain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class IsoTpReceiveRouterTest {
    @Test
    fun keepsInterleavedEcuTransfersIsolatedAndRoutesFlowControl() {
        val router = IsoTpReceiveRouter(mapOf(0x7E8 to 0x7E0, 0x7E9 to 0x7E1))
        val ecuA = ByteArray(17) { (it + 1).toByte() }
        val ecuB = ByteArray(20) { (it + 41).toByte() }
        val framesA = IsoTpFrameCodec.segment(ecuA)
        val framesB = IsoTpFrameCodec.segment(ecuB)

        val firstA = router.accept(0x7E8, framesA[0])
        val firstB = router.accept(0x7E9, framesB[0])
        assertEquals(0x7E0, firstA.flowControlCanId)
        assertEquals(0x7E1, firstB.flowControlCanId)
        assertEquals(IsoTpFrameCodec.FlowStatus.CONTINUE_TO_SEND,
            (IsoTpFrameCodec.decode(firstA.flowControlResponse!!) as IsoTpFrameCodec.Frame.FlowControl).status)

        router.accept(0x7E8, framesA[1])
        router.accept(0x7E9, framesB[1])
        val completeA = router.accept(0x7E8, framesA[2]).event as IsoTpReassembler.Event.Complete
        val completeB = router.accept(0x7E9, framesB[2]).event as IsoTpReassembler.Event.Complete
        assertArrayEquals(ecuA, completeA.payload)
        assertArrayEquals(ecuB, completeB.payload)
    }

    @Test
    fun rejectsFramesFromUnconfiguredCanIdentifiers() {
        val router = IsoTpReceiveRouter(mapOf(0x7E8 to 0x7E0))
        assertThrows(IllegalArgumentException::class.java) {
            router.accept(0x7E9, byteArrayOf(0x01, 0x41))
        }
    }

    @Test
    fun malformedTransferOnOneEcuDoesNotResetAnotherEcu() {
        val router = IsoTpReceiveRouter(mapOf(0x7E8 to 0x7E0, 0x7E9 to 0x7E1))
        val ecuB = ByteArray(10) { it.toByte() }
        val framesB = IsoTpFrameCodec.segment(ecuB)
        router.accept(0x7E8, IsoTpFrameCodec.encodeFirst(10, byteArrayOf(1, 2, 3, 4, 5, 6)))
        router.accept(0x7E9, framesB[0])

        assertThrows(IllegalArgumentException::class.java) {
            router.accept(0x7E8, IsoTpFrameCodec.encodeConsecutive(2, byteArrayOf(1, 2, 3, 4)))
        }
        val completed = router.accept(0x7E9, framesB[1]).event as IsoTpReassembler.Event.Complete
        assertArrayEquals(ecuB, completed.payload)
    }

    @Test
    fun validatesConfiguredElevenBitCanIds() {
        assertThrows(IllegalArgumentException::class.java) { IsoTpReceiveRouter(mapOf(0x800 to 0x7E0)) }
        assertThrows(IllegalArgumentException::class.java) { IsoTpReceiveRouter(emptyMap()) }
    }
}
