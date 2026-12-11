package com.example.elmdiag.domain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class J1939TpBamReassemblerTest {
    private val reassembler = J1939TpBamReassembler()
    private val cm80 = 0x1CECFF80L
    private val dt80 = 0x1CEBFF80L

    @Test
    fun reassemblesBamAndPreservesTargetPgnAndPayload() {
        val started = reassembler.accept(cm80, bam(length = 9, packets = 2), 100)
        assertEquals(
            J1939TpBamEvent.Started(0x80, J1939DiagnosticMessageRouter.DM1_PGN, 9, 2),
            started
        )
        val progress = reassembler.accept(dt80, byteArrayOf(1, 1, 2, 3, 4, 5, 6, 7), 150)
        assertEquals(J1939TpBamEvent.Progress(0x80, 65226, 7, 9), progress)

        val complete = reassembler.accept(
            dt80,
            byteArrayOf(2, 8, 9, -1, -1, -1, -1, -1),
            200
        ) as J1939TpBamEvent.Complete
        assertEquals(65226, complete.message.parameterGroupNumber)
        assertEquals(0x80, complete.message.sourceAddress)
        assertEquals(0xFF, complete.message.destinationAddress)
        assertArrayEquals(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9), complete.message.payload)
        assertEquals(0, reassembler.activeSessionCount())
    }


    @Test
    fun completedDm1BamPayloadFeedsProductionParserUnchanged() {
        reassembler.accept(cm80, bam(length = 10, packets = 2), 0)
        reassembler.accept(
            dt80,
            byteArrayOf(1, 0, 0, 1, 0, 0, 2, 0),
            10
        )
        val complete = reassembler.accept(
            dt80,
            byteArrayOf(2, 0, 0, 0, -1, -1, -1, -1),
            20
        ) as J1939TpBamEvent.Complete

        val routed = J1939DiagnosticMessageRouter.parse(complete.message)
        assertEquals(J1939DiagnosticRouteStatus.DECODED, routed.status)
        assertEquals(65226, routed.pgn)
        assertEquals(0x80, routed.sourceAddress)
        assertEquals(2, routed.message?.payload?.dtcs?.size)
        assertEquals(1, routed.message?.payload?.dtcs?.get(0)?.spn)
        assertEquals(2, routed.message?.payload?.dtcs?.get(1)?.spn)
    }

    @Test
    fun ignoresFramesOutsideTransportProtocol() {
        assertEquals(
            J1939TpBamEvent.Ignored,
            reassembler.accept(0x0CF00480L, ByteArray(3), 0)
        )
    }

    @Test
    fun rejectsInvalidBamLengthAndPacketCount() {
        assertEquals(
            J1939TpBamRejectReason.INVALID_ANNOUNCEMENT,
            (reassembler.accept(cm80, bam(length = 8, packets = 2), 0) as J1939TpBamEvent.Rejected).reason
        )
        assertEquals(
            J1939TpBamRejectReason.INVALID_ANNOUNCEMENT,
            (reassembler.accept(cm80, bam(length = 9, packets = 3), 0) as J1939TpBamEvent.Rejected).reason
        )
        assertEquals(
            J1939TpBamRejectReason.INVALID_ANNOUNCEMENT,
            (reassembler.accept(cm80, bam(length = 9, packets = 2, targetPgn = 0x00FECA + 1), 0) as J1939TpBamEvent.Rejected).reason
        )
    }


    @Test
    fun rejectsDestinationSpecificBamAndDoesNotPretendToSupportRtsCts() {
        val destinationSpecific = reassembler.accept(
            0x1CEC0180L,
            bam(length = 9, packets = 2),
            0
        ) as J1939TpBamEvent.Rejected
        assertEquals(J1939TpBamRejectReason.BAM_REQUIRES_GLOBAL_DESTINATION, destinationSpecific.reason)

        val rts = bam(length = 9, packets = 2).also { it[0] = 0x10.toByte() }
        val unsupported = reassembler.accept(cm80, rts, 0) as J1939TpBamEvent.Rejected
        assertEquals(J1939TpBamRejectReason.UNSUPPORTED_CONNECTION_MANAGEMENT, unsupported.reason)
    }

    @Test
    fun rejectsDuplicateAndExcessConcurrentSessions() {
        val bounded = J1939TpBamReassembler(maxConcurrentSessions = 1)
        assertTrue(bounded.accept(cm80, bam(length = 9, packets = 2), 0) is J1939TpBamEvent.Started)
        assertEquals(
            J1939TpBamRejectReason.SESSION_ALREADY_ACTIVE,
            (bounded.accept(cm80, bam(length = 9, packets = 2), 1) as J1939TpBamEvent.Rejected).reason
        )
        assertEquals(
            J1939TpBamRejectReason.SESSION_LIMIT_REACHED,
            (bounded.accept(0x1CECFF81L, bam(length = 9, packets = 2), 1) as J1939TpBamEvent.Rejected).reason
        )
    }

    @Test
    fun rejectsOrphanAndOutOfOrderDataPackets() {
        assertEquals(
            J1939TpBamRejectReason.NO_ACTIVE_SESSION,
            (reassembler.accept(dt80, dataPacket(1), 0) as J1939TpBamEvent.Rejected).reason
        )
        reassembler.accept(cm80, bam(length = 9, packets = 2), 0)
        assertEquals(
            J1939TpBamRejectReason.UNEXPECTED_SEQUENCE,
            (reassembler.accept(dt80, dataPacket(2), 10) as J1939TpBamEvent.Rejected).reason
        )
        assertEquals(0, reassembler.activeSessionCount())
    }

    @Test
    fun isolatesConcurrentSessionsBySourceAddress() {
        reassembler.accept(cm80, bam(length = 9, packets = 2), 0)
        reassembler.accept(0x1CECFF81L, bam(length = 9, packets = 2), 0)
        assertEquals(2, reassembler.activeSessionCount())
        reassembler.accept(dt80, dataPacket(1), 10)
        assertEquals(2, reassembler.activeSessionCount())
        reassembler.accept(0x1CEBFF81L, dataPacket(1), 10)
        assertEquals(2, reassembler.activeSessionCount())
    }

    @Test
    fun expiresOnlyInactiveSessions() {
        reassembler.accept(cm80, bam(length = 9, packets = 2), 0)
        reassembler.accept(0x1CECFF81L, bam(length = 9, packets = 2), 500)
        assertEquals(listOf(0x80), reassembler.expire(751))
        assertEquals(1, reassembler.activeSessionCount())
        val timedOut = reassembler.accept(0x1CEBFF81L, dataPacket(1), 1_251)
        assertEquals(
            J1939TpBamRejectReason.SESSION_TIMEOUT,
            (timedOut as J1939TpBamEvent.Rejected).reason
        )
    }

    @Test
    fun rejectsNonFfFinalPacketPadding() {
        reassembler.accept(cm80, bam(length = 9, packets = 2), 0)
        reassembler.accept(dt80, dataPacket(1), 10)
        val invalid = byteArrayOf(2, 8, 9, 0, -1, -1, -1, -1)
        assertEquals(
            J1939TpBamRejectReason.INVALID_FINAL_PACKET_PADDING,
            (reassembler.accept(dt80, invalid, 20) as J1939TpBamEvent.Rejected).reason
        )
        assertTrue(reassembler.activeSessionCount() == 0)
    }

    private fun bam(length: Int, packets: Int, targetPgn: Int = 0x00FECA): ByteArray = byteArrayOf(
        0x20, length.toByte(), (length shr 8).toByte(), packets.toByte(),
        -1, targetPgn.toByte(), (targetPgn shr 8).toByte(), (targetPgn shr 16).toByte()
    )

    private fun dataPacket(sequence: Int): ByteArray = byteArrayOf(
        sequence.toByte(), 1, 2, 3, 4, 5, 6, 7
    )
}
