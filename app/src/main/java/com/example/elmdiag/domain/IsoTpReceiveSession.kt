package com.example.elmdiag.domain

/**
 * Receive-side ISO-TP policy wrapper. It couples PDU reassembly with the FC frames
 * that the caller must transmit on the reverse CAN identifier.
 *
 * No CAN I/O, address routing, timers, or WAIT-frame scheduling occurs here.
 */
class IsoTpReceiveSession(
    private val maxPduLength: Int = IsoTpFrameCodec.MAX_12_BIT_PDU_LENGTH,
    private val receiveBlockSize: Int = 0,
    private val receiveStMinRaw: Int = 0
) {
    data class Result(
        val event: IsoTpReassembler.Event?,
        /** FC frame bytes to send to the peer, or null when no FC is due. */
        val flowControlResponse: ByteArray?
    )

    private val reassembler = IsoTpReassembler(maxPduLength)
    private var consecutiveFramesInBlock = 0

    init {
        require(receiveBlockSize in 0..255) { "Receive block size must be 0..255" }
        require(receiveStMinRaw in 0..255 && IsoTpFrameCodec.decodeStMinMicros(receiveStMinRaw) != null) {
            "Reserved or invalid receive STmin"
        }
    }

    val isInProgress: Boolean
        get() = reassembler.isInProgress

    fun reset() {
        reassembler.reset()
        consecutiveFramesInBlock = 0
    }

    fun accept(classicCanData: ByteArray): Result {
        val decoded = IsoTpFrameCodec.decode(classicCanData)
        if (decoded is IsoTpFrameCodec.Frame.First &&
            decoded.totalLength > maxPduLength
        ) {
            reset()
            return Result(
                event = null,
                flowControlResponse = IsoTpFrameCodec.encodeFlowControl(
                    IsoTpFrameCodec.FlowStatus.OVERFLOW, 0, 0
                )
            )
        }

        val event = reassembler.accept(classicCanData)
        return when (event) {
            is IsoTpReassembler.Event.Started -> {
                consecutiveFramesInBlock = 0
                Result(event, continueToSend())
            }
            is IsoTpReassembler.Event.Progress -> {
                consecutiveFramesInBlock++
                val response = if (receiveBlockSize > 0 &&
                    consecutiveFramesInBlock >= receiveBlockSize
                ) {
                    consecutiveFramesInBlock = 0
                    continueToSend()
                } else null
                Result(event, response)
            }
            is IsoTpReassembler.Event.Complete -> {
                consecutiveFramesInBlock = 0
                Result(event, null)
            }
            null -> Result(null, null)
        }
    }

    private fun continueToSend(): ByteArray = IsoTpFrameCodec.encodeFlowControl(
        IsoTpFrameCodec.FlowStatus.CONTINUE_TO_SEND,
        receiveBlockSize,
        receiveStMinRaw
    )
}
