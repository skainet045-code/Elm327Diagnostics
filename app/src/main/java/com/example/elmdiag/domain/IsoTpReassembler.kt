package com.example.elmdiag.domain

/**
 * Stateful receive-side ISO-TP reassembler for Classical CAN normal-addressed payloads.
 *
 * A caller must route frames by CAN identifier/address before passing them here and
 * must send the appropriate Flow Control frame after [Event.Started]. This class
 * intentionally does not perform I/O, timers, padding validation, or FC scheduling.
 */
class IsoTpReassembler(
    private val maxPduLength: Int = IsoTpFrameCodec.MAX_12_BIT_PDU_LENGTH
) {
    sealed class Event {
        data class Complete(val payload: ByteArray) : Event()
        data class Started(val totalLength: Int, val receivedBytes: Int) : Event()
        data class Progress(val totalLength: Int, val receivedBytes: Int) : Event()
    }

    private data class Transfer(
        val totalLength: Int,
        val payload: ByteArray,
        var receivedBytes: Int,
        var nextSequenceNumber: Int
    )

    @Volatile
    private var transfer: Transfer? = null

    val isInProgress: Boolean
        get() = transfer != null

    init {
        require(maxPduLength in 8..IsoTpFrameCodec.MAX_12_BIT_PDU_LENGTH) {
            "Maximum PDU length must be 8..4095"
        }
    }

    @Synchronized
    fun reset() {
        transfer = null
    }

    @Synchronized
    fun accept(classicCanData: ByteArray): Event = when (val frame = IsoTpFrameCodec.decode(classicCanData)) {
        is IsoTpFrameCodec.Frame.Single -> {
            reset()
            Event.Complete(frame.payload)
        }
        is IsoTpFrameCodec.Frame.First -> {
            if (frame.totalLength > maxPduLength) {
                reset()
                throw IllegalArgumentException("ISO-TP PDU exceeds configured maximum")
            }
            val buffer = ByteArray(frame.totalLength)
            frame.initialPayload.copyInto(buffer)
            transfer = Transfer(
                totalLength = frame.totalLength,
                payload = buffer,
                receivedBytes = frame.initialPayload.size,
                nextSequenceNumber = 1
            )
            Event.Started(frame.totalLength, frame.initialPayload.size)
        }
        is IsoTpFrameCodec.Frame.Consecutive -> {
            val active = transfer ?: throw IllegalStateException("Consecutive Frame received without First Frame")
            if (frame.sequenceNumber != active.nextSequenceNumber) {
                reset()
                throw IllegalArgumentException("Unexpected ISO-TP sequence number")
            }
            val remaining = active.totalLength - active.receivedBytes
            val count = minOf(remaining, frame.payload.size)
            frame.payload.copyInto(active.payload, active.receivedBytes, 0, count)
            active.receivedBytes += count
            active.nextSequenceNumber = (active.nextSequenceNumber + 1) and 0x0F
            if (active.receivedBytes == active.totalLength) {
                val completed = active.payload.copyOf()
                reset()
                Event.Complete(completed)
            } else {
                Event.Progress(active.totalLength, active.receivedBytes)
            }
        }
        is IsoTpFrameCodec.Frame.FlowControl ->
            throw IllegalArgumentException("Flow Control frame cannot be reassembled as a received PDU")
    }
}
