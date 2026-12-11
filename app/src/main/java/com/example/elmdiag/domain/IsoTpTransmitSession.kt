package com.example.elmdiag.domain

/**
 * Deterministic sender-side ISO-TP state machine for Classical CAN, normal addressing.
 *
 * The owner supplies monotonic microsecond timestamps and performs CAN I/O. This class
 * never sleeps, starts timers, retries frames, selects CAN IDs, or touches an adapter.
 * Call [begin], send its returned frame, feed received FC frames to [acceptFlowControl],
 * and poll [nextConsecutiveFrame] at/after the returned STmin deadline.
 */
class IsoTpTransmitSession(
    private val flowControlTimeoutMicros: Long = 1_000_000,
    private val maxWaitFrames: Int = 3
) {
    enum class State { IDLE, AWAITING_FLOW_CONTROL, READY, COMPLETE, FAILED }

    private var payload: ByteArray? = null
    private var offset = 0
    private var sequenceNumber = 1
    private var blockSize = 0
    private var sentInBlock = 0
    private var separationTimeMicros = 0
    private var nextFrameDueMicros = 0L
    private var deadlineMicros = 0L
    private var waitFrames = 0

    var state: State = State.IDLE
        private set

    init {
        require(flowControlTimeoutMicros > 0) { "Flow Control timeout must be positive" }
        require(maxWaitFrames >= 0) { "Maximum WAIT frame count cannot be negative" }
    }

    /** Returns one SF or the initial FF. Multi-frame transfer then awaits FC. */
    fun begin(pdu: ByteArray, nowMicros: Long): ByteArray {
        check(state == State.IDLE) { "Session can only be started once; create a new session" }
        require(pdu.size in 1..IsoTpFrameCodec.MAX_12_BIT_PDU_LENGTH) {
            "PDU length must be 1..4095 bytes"
        }
        payload = pdu.copyOf()
        if (pdu.size <= 7) {
            state = State.COMPLETE
            return IsoTpFrameCodec.encodeSingle(pdu)
        }
        offset = 6
        deadlineMicros = nowMicros + flowControlTimeoutMicros
        state = State.AWAITING_FLOW_CONTROL
        return IsoTpFrameCodec.encodeFirst(pdu.size, pdu.copyOfRange(0, 6))
    }

    /**
     * Consumes one FC frame. WAIT refreshes the FC timeout but is bounded by maxWaitFrames.
     * CTS configures BS/STmin; OVERFLOW aborts the transfer.
     */
    fun acceptFlowControl(frameData: ByteArray, nowMicros: Long): State {
        check(state == State.AWAITING_FLOW_CONTROL) { "Flow Control is not expected in state $state" }
        val frame = IsoTpFrameCodec.decode(frameData) as? IsoTpFrameCodec.Frame.FlowControl
            ?: throw IllegalArgumentException("Expected ISO-TP Flow Control frame")
        when (frame.status) {
            IsoTpFrameCodec.FlowStatus.CONTINUE_TO_SEND -> {
                val stMin = frame.separationTimeMicros
                    ?: fail("Reserved STmin encoding")
                blockSize = frame.blockSize
                sentInBlock = 0
                separationTimeMicros = stMin
                nextFrameDueMicros = nowMicros
                waitFrames = 0
                state = State.READY
            }
            IsoTpFrameCodec.FlowStatus.WAIT -> {
                waitFrames++
                if (waitFrames > maxWaitFrames) fail("Maximum WAIT frame count exceeded")
                deadlineMicros = nowMicros + flowControlTimeoutMicros
            }
            IsoTpFrameCodec.FlowStatus.OVERFLOW -> fail("Receiver reported Flow Control Overflow")
        }
        return state
    }

    /** Returns the next CF when due, or null while waiting for STmin/another FC. */
    fun nextConsecutiveFrame(nowMicros: Long): ByteArray? {
        check(state == State.READY || state == State.AWAITING_FLOW_CONTROL) {
            "No Consecutive Frame is available in state $state"
        }
        if (state != State.READY || nowMicros < nextFrameDueMicros) return null
        val data = checkNotNull(payload)
        val end = minOf(offset + 7, data.size)
        val frame = IsoTpFrameCodec.encodeConsecutive(sequenceNumber, data.copyOfRange(offset, end))
        offset = end
        sequenceNumber = (sequenceNumber + 1) and 0x0F
        sentInBlock++

        if (offset == data.size) {
            state = State.COMPLETE
        } else if (blockSize != 0 && sentInBlock >= blockSize) {
            deadlineMicros = nowMicros + flowControlTimeoutMicros
            state = State.AWAITING_FLOW_CONTROL
        } else {
            nextFrameDueMicros = nowMicros + separationTimeMicros
        }
        return frame
    }

    /** Call with a monotonic clock while awaiting FC; returns true when timed out. */
    fun checkTimeout(nowMicros: Long): Boolean {
        if (state == State.AWAITING_FLOW_CONTROL && nowMicros >= deadlineMicros) {
            state = State.FAILED
            payload = null
            return true
        }
        return false
    }

    private fun fail(message: String): Nothing {
        state = State.FAILED
        payload = null
        throw IllegalStateException(message)
    }
}
