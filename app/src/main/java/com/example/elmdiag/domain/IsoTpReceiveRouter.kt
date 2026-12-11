package com.example.elmdiag.domain

/**
 * Routes Classical CAN ISO-TP receive traffic into independent ECU conversations.
 *
 * The mapping is explicit: each physical response CAN ID is paired with the request
 * CAN ID on which its Flow Control frames must be transmitted. No identifiers are
 * inferred, scanned, or synthesized. The owner remains responsible for CAN I/O,
 * timestamps, timeouts, and sending the returned Flow Control frame.
 */
class IsoTpReceiveRouter(
    responseToRequestCanIds: Map<Int, Int>,
    private val maxPduLength: Int = IsoTpFrameCodec.MAX_12_BIT_PDU_LENGTH,
    private val receiveBlockSize: Int = 0,
    private val receiveStMinRaw: Int = 0
) {
    data class RoutedResult(
        val responseCanId: Int,
        val flowControlCanId: Int,
        val event: IsoTpReassembler.Event?,
        val flowControlResponse: ByteArray?
    )

    private val responseToRequestCanIds = responseToRequestCanIds.toMap()
    private val sessions: Map<Int, IsoTpReceiveSession>

    init {
        require(this.responseToRequestCanIds.isNotEmpty()) {
            "At least one explicit ECU response-to-request CAN ID mapping is required"
        }
        this.responseToRequestCanIds.forEach { (responseId, requestId) ->
            require(responseId in 0x000..0x7FF) { "ECU response CAN ID must be an 11-bit identifier" }
            require(requestId in 0x000..0x7FF) { "ECU request CAN ID must be an 11-bit identifier" }
        }
        sessions = this.responseToRequestCanIds.mapValues {
            IsoTpReceiveSession(maxPduLength, receiveBlockSize, receiveStMinRaw)
        }
    }

    /** Routes one frame by its received CAN ID and returns the explicit FC transmit ID. */
    @Synchronized
    fun accept(responseCanId: Int, classicCanData: ByteArray): RoutedResult {
        require(responseCanId in 0x000..0x7FF) { "Received CAN ID must be an 11-bit identifier" }
        val session = sessions[responseCanId]
            ?: throw IllegalArgumentException(
                "No ISO-TP ECU route is configured for response CAN ID 0x" +
                    responseCanId.toString(16).uppercase()
            )
        val result = session.accept(classicCanData)
        return RoutedResult(
            responseCanId = responseCanId,
            flowControlCanId = checkNotNull(responseToRequestCanIds[responseCanId]),
            event = result.event,
            flowControlResponse = result.flowControlResponse
        )
    }

    @Synchronized
    fun reset(responseCanId: Int) {
        val session = sessions[responseCanId]
            ?: throw IllegalArgumentException("No ISO-TP ECU route is configured for response CAN ID")
        session.reset()
    }

    @Synchronized
    fun resetAll() {
        sessions.values.forEach(IsoTpReceiveSession::reset)
    }
}
