package com.example.elmdiag.domain

/**
 * ISO 15765-2 Classical CAN frame codec.
 *
 * This is a stateless codec, not a CAN transport: it does not schedule Flow Control,
 * handle addressing, timers, retransmission, CAN I/O, reassembly, or CAN FD.
 * ELM327 adapters normally perform ISO-TP internally; use this only with a future
 * raw-frame CAN VCI implementation.
 */
object IsoTpFrameCodec {
    const val MAX_CLASSIC_CAN_DATA_BYTES = 8
    const val MAX_12_BIT_PDU_LENGTH = 0x0FFF

    enum class FlowStatus(val value: Int) {
        CONTINUE_TO_SEND(0),
        WAIT(1),
        OVERFLOW(2);

        companion object {
            fun fromValue(value: Int): FlowStatus? = values().firstOrNull { it.value == value }
        }
    }

    sealed class Frame {
        data class Single(val payload: ByteArray) : Frame()
        data class First(val totalLength: Int, val initialPayload: ByteArray) : Frame()
        data class Consecutive(val sequenceNumber: Int, val payload: ByteArray) : Frame()
        data class FlowControl(
            val status: FlowStatus,
            val blockSize: Int,
            val stMinRaw: Int,
            /** Null means the received STmin encoding is reserved. */
            val separationTimeMicros: Int?
        ) : Frame()
    }

    fun decode(data: ByteArray): Frame {
        require(data.isNotEmpty()) { "ISO-TP frame is empty" }
        require(data.size <= MAX_CLASSIC_CAN_DATA_BYTES) { "Classical CAN data length exceeds 8 bytes" }
        val pci = data[0].toInt() and 0xFF
        return when (pci ushr 4) {
            0 -> {
                val length = pci and 0x0F
                require(length in 1..7) { "Invalid Classical CAN Single Frame length" }
                require(data.size >= length + 1) { "Truncated Single Frame" }
                Frame.Single(data.copyOfRange(1, length + 1))
            }
            1 -> {
                require(data.size >= 3) { "Truncated First Frame" }
                val length = ((pci and 0x0F) shl 8) or (data[1].toInt() and 0xFF)
                require(length in 8..MAX_12_BIT_PDU_LENGTH) { "Invalid 12-bit First Frame length" }
                val initial = data.copyOfRange(2, data.size)
                require(initial.isNotEmpty() && initial.size < length) { "Invalid First Frame payload length" }
                Frame.First(length, initial)
            }
            2 -> {
                require(data.size >= 2) { "Truncated Consecutive Frame" }
                Frame.Consecutive(pci and 0x0F, data.copyOfRange(1, data.size))
            }
            3 -> {
                require(data.size >= 3) { "Truncated Flow Control frame" }
                val statusValue = pci and 0x0F
                val status = FlowStatus.fromValue(statusValue)
                    ?: throw IllegalArgumentException("Reserved Flow Status: $statusValue")
                val stMin = data[2].toInt() and 0xFF
                Frame.FlowControl(status, data[1].toInt() and 0xFF, stMin, decodeStMinMicros(stMin))
            }
            else -> throw IllegalArgumentException("Reserved ISO-TP PCI type: ${pci ushr 4}")
        }
    }

    fun encodeSingle(payload: ByteArray): ByteArray {
        require(payload.size in 1..7) { "Single Frame payload must contain 1..7 bytes" }
        return byteArrayOf(payload.size.toByte()) + payload
    }

    fun encodeFirst(totalLength: Int, initialPayload: ByteArray): ByteArray {
        require(totalLength in 8..MAX_12_BIT_PDU_LENGTH) { "PDU length must be 8..4095" }
        require(initialPayload.size in 1..6 && initialPayload.size < totalLength) {
            "First Frame must contain 1..6 initial payload bytes"
        }
        return byteArrayOf(
            (0x10 or ((totalLength ushr 8) and 0x0F)).toByte(),
            (totalLength and 0xFF).toByte()
        ) + initialPayload
    }

    fun encodeConsecutive(sequenceNumber: Int, payload: ByteArray): ByteArray {
        require(sequenceNumber in 0..15) { "Sequence number must be 0..15" }
        require(payload.size in 1..7) { "Consecutive Frame payload must contain 1..7 bytes" }
        return byteArrayOf((0x20 or sequenceNumber).toByte()) + payload
    }

    fun encodeFlowControl(status: FlowStatus, blockSize: Int, stMinRaw: Int): ByteArray {
        require(blockSize in 0..255) { "Block size must be a byte" }
        require(stMinRaw in 0..255 && decodeStMinMicros(stMinRaw) != null) {
            "Reserved or invalid STmin encoding"
        }
        return byteArrayOf((0x30 or status.value).toByte(), blockSize.toByte(), stMinRaw.toByte())
    }

    /** STmin in microseconds; null denotes a reserved encoding. */
    fun decodeStMinMicros(value: Int): Int? = when (value) {
        in 0x00..0x7F -> value * 1_000
        in 0xF1..0xF9 -> (value - 0xF0) * 100
        else -> null
    }

    /** Creates FF + CF frames; caller is responsible for FC exchange and timing. */
    fun segment(payload: ByteArray): List<ByteArray> {
        require(payload.size in 8..MAX_12_BIT_PDU_LENGTH) { "Multi-frame payload must be 8..4095 bytes" }
        val result = mutableListOf<ByteArray>()
        result += encodeFirst(payload.size, payload.copyOfRange(0, 6))
        var offset = 6
        var sequence = 1
        while (offset < payload.size) {
            val end = minOf(offset + 7, payload.size)
            result += encodeConsecutive(sequence, payload.copyOfRange(offset, end))
            offset = end
            sequence = (sequence + 1) and 0x0F
        }
        return result
    }
}
