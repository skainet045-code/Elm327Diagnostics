package com.example.elmdiag.domain

/**
 * Pure receive-side reassembler for J1939-21 BAM (broadcast) transport.
 *
 * Callers provide already separated Classical CAN frame bytes and a monotonic
 * timestamp. This class performs no CAN I/O, timer scheduling, address claiming,
 * or RTS/CTS flow control. It deliberately does not implement ETP.
 */
data class J1939TransportedMessage(
    val sourceAddress: Int,
    val destinationAddress: Int,
    val parameterGroupNumber: Int,
    val payload: ByteArray
)

enum class J1939TpBamRejectReason {
    INVALID_IDENTIFIER,
    INVALID_FRAME_LENGTH,
    INVALID_SOURCE_ADDRESS,
    BAM_REQUIRES_GLOBAL_DESTINATION,
    INVALID_ANNOUNCEMENT,
    UNSUPPORTED_CONNECTION_MANAGEMENT,
    SESSION_LIMIT_REACHED,
    SESSION_ALREADY_ACTIVE,
    NO_ACTIVE_SESSION,
    UNEXPECTED_SEQUENCE,
    INVALID_FINAL_PACKET_PADDING,
    SESSION_TIMEOUT
}

sealed class J1939TpBamEvent {
    data object Ignored : J1939TpBamEvent()
    data class Started(val sourceAddress: Int, val parameterGroupNumber: Int, val totalBytes: Int, val packetCount: Int) : J1939TpBamEvent()
    data class Progress(val sourceAddress: Int, val parameterGroupNumber: Int, val receivedBytes: Int, val totalBytes: Int) : J1939TpBamEvent()
    data class Complete(val message: J1939TransportedMessage) : J1939TpBamEvent()
    data class Rejected(val reason: J1939TpBamRejectReason) : J1939TpBamEvent()
}

/**
 * Reassembles BAM sessions keyed by source address.
 *
 * The 750 ms default inactivity timeout is configurable and should be validated
 * against the target network/adapter profile; no wall-clock is read internally.
 */
class J1939TpBamReassembler(
    private val maxConcurrentSessions: Int = 8,
    private val timeoutMillis: Long = 750L
) {
    private data class Session(
        val sourceAddress: Int,
        val targetPgn: Int,
        val totalBytes: Int,
        val packetCount: Int,
        val payload: ByteArray,
        var receivedBytes: Int = 0,
        var nextSequence: Int = 1,
        var lastActivityMillis: Long
    )

    private val sessions = mutableMapOf<Int, Session>()

    init {
        require(maxConcurrentSessions in 1..32)
        require(timeoutMillis > 0)
    }

    @Synchronized
    fun activeSessionCount(): Int = sessions.size

    @Synchronized
    fun reset() {
        sessions.clear()
    }

    /** Remove sessions whose inactivity exceeds the configured timeout. */
    @Synchronized
    fun expire(nowMillis: Long): List<Int> {
        val expired = sessions.values
            .filter { nowMillis - it.lastActivityMillis > timeoutMillis }
            .map { it.sourceAddress }
        expired.forEach(sessions::remove)
        return expired
    }

    /**
     * Accept one 29-bit J1939 identifier and its eight-byte Classical CAN payload.
     * [nowMillis] must come from a monotonic clock supplied by the transport layer.
     */
    @Synchronized
    fun accept(identifier: Long, data: ByteArray, nowMillis: Long): J1939TpBamEvent {
        val decoded = J1939CanIdentifier.decode(identifier)
            ?: return J1939TpBamEvent.Rejected(J1939TpBamRejectReason.INVALID_IDENTIFIER)
        if (decoded.parameterGroupNumber != TP_CM_PGN &&
            decoded.parameterGroupNumber != TP_DT_PGN
        ) {
            return J1939TpBamEvent.Ignored
        }
        if (data.size != 8) {
            return J1939TpBamEvent.Rejected(J1939TpBamRejectReason.INVALID_FRAME_LENGTH)
        }
        if (decoded.sourceAddress !in 0..253) {
            return J1939TpBamEvent.Rejected(J1939TpBamRejectReason.INVALID_SOURCE_ADDRESS)
        }

        return when (decoded.parameterGroupNumber) {
            TP_CM_PGN -> acceptConnectionManagement(decoded, data, nowMillis)
            TP_DT_PGN -> acceptDataTransfer(decoded, data, nowMillis)
            else -> J1939TpBamEvent.Ignored
        }
    }

    private fun acceptConnectionManagement(
        identifier: J1939CanIdentifier,
        data: ByteArray,
        nowMillis: Long
    ): J1939TpBamEvent {
        if (identifier.destinationAddress != GLOBAL_ADDRESS) {
            return J1939TpBamEvent.Rejected(J1939TpBamRejectReason.BAM_REQUIRES_GLOBAL_DESTINATION)
        }
        if ((data[0].toInt() and 0xFF) != BAM_CONTROL) {
            return J1939TpBamEvent.Rejected(J1939TpBamRejectReason.UNSUPPORTED_CONNECTION_MANAGEMENT)
        }

        val totalBytes = u8(data[1]) or (u8(data[2]) shl 8)
        val packetCount = u8(data[3])
        val reserved = u8(data[4])
        val targetPgn = u8(data[5]) or (u8(data[6]) shl 8) or (u8(data[7]) shl 16)
        val expectedPackets = (totalBytes + TP_DT_DATA_BYTES - 1) / TP_DT_DATA_BYTES

        if (totalBytes !in MIN_TP_PAYLOAD_BYTES..MAX_TP_PAYLOAD_BYTES ||
            packetCount != expectedPackets ||
            packetCount !in 2..255 ||
            reserved != 0xFF ||
            !isValidTargetPgn(targetPgn)
        ) {
            return J1939TpBamEvent.Rejected(J1939TpBamRejectReason.INVALID_ANNOUNCEMENT)
        }
        if (sessions.containsKey(identifier.sourceAddress)) {
            return J1939TpBamEvent.Rejected(J1939TpBamRejectReason.SESSION_ALREADY_ACTIVE)
        }
        if (sessions.size >= maxConcurrentSessions) {
            return J1939TpBamEvent.Rejected(J1939TpBamRejectReason.SESSION_LIMIT_REACHED)
        }

        sessions[identifier.sourceAddress] = Session(
            sourceAddress = identifier.sourceAddress,
            targetPgn = targetPgn,
            totalBytes = totalBytes,
            packetCount = packetCount,
            payload = ByteArray(totalBytes),
            lastActivityMillis = nowMillis
        )
        return J1939TpBamEvent.Started(identifier.sourceAddress, targetPgn, totalBytes, packetCount)
    }

    private fun acceptDataTransfer(
        identifier: J1939CanIdentifier,
        data: ByteArray,
        nowMillis: Long
    ): J1939TpBamEvent {
        if (identifier.destinationAddress != GLOBAL_ADDRESS) {
            return J1939TpBamEvent.Rejected(J1939TpBamRejectReason.BAM_REQUIRES_GLOBAL_DESTINATION)
        }
        val session = sessions[identifier.sourceAddress]
            ?: return J1939TpBamEvent.Rejected(J1939TpBamRejectReason.NO_ACTIVE_SESSION)

        if (nowMillis - session.lastActivityMillis > timeoutMillis) {
            sessions.remove(identifier.sourceAddress)
            return J1939TpBamEvent.Rejected(J1939TpBamRejectReason.SESSION_TIMEOUT)
        }

        val sequence = u8(data[0])
        if (sequence != session.nextSequence || sequence > session.packetCount) {
            sessions.remove(identifier.sourceAddress)
            return J1939TpBamEvent.Rejected(J1939TpBamRejectReason.UNEXPECTED_SEQUENCE)
        }

        val remaining = session.totalBytes - session.receivedBytes
        val copyCount = minOf(TP_DT_DATA_BYTES, remaining)
        if (copyCount < TP_DT_DATA_BYTES) {
            for (index in 1 + copyCount until data.size) {
                if (u8(data[index]) != 0xFF) {
                    sessions.remove(identifier.sourceAddress)
                    return J1939TpBamEvent.Rejected(J1939TpBamRejectReason.INVALID_FINAL_PACKET_PADDING)
                }
            }
        }
        data.copyInto(session.payload, session.receivedBytes, 1, 1 + copyCount)
        session.receivedBytes += copyCount
        session.nextSequence++
        session.lastActivityMillis = nowMillis

        if (session.receivedBytes == session.totalBytes) {
            sessions.remove(identifier.sourceAddress)
            return J1939TpBamEvent.Complete(
                J1939TransportedMessage(
                    sourceAddress = session.sourceAddress,
                    destinationAddress = GLOBAL_ADDRESS,
                    parameterGroupNumber = session.targetPgn,
                    payload = session.payload.copyOf()
                )
            )
        }
        return J1939TpBamEvent.Progress(
            session.sourceAddress, session.targetPgn, session.receivedBytes, session.totalBytes
        )
    }

    private fun isValidTargetPgn(pgn: Int): Boolean {
        if (pgn !in 0..MAX_PGN) return false
        val pduFormat = (pgn ushr 8) and 0xFF
        val pduSpecific = pgn and 0xFF
        // PDU1 PGNs encode destination separately; the low PGN byte is reserved zero.
        return pduFormat >= 240 || pduSpecific == 0
    }

    private fun u8(value: Byte): Int = value.toInt() and 0xFF

    companion object {
        const val TP_CM_PGN = 60416
        const val TP_DT_PGN = 60160
        const val BAM_CONTROL = 0x20
        const val GLOBAL_ADDRESS = 0xFF
        const val MIN_TP_PAYLOAD_BYTES = 9
        const val MAX_TP_PAYLOAD_BYTES = 1785
        const val TP_DT_DATA_BYTES = 7
        const val MAX_PGN = 0x3FFFF
    }
}
