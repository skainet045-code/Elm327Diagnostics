package com.example.elmdiag.domain

/**
 * Connects raw Classical CAN frames to the receive-side ISO-TP ECU router.
 *
 * The ECU response-to-request identifier map must be configured explicitly when
 * constructing [IsoTpReceiveRouter]. This bridge sends any resulting Flow Control
 * frame through the raw CAN transport using that configured reverse identifier.
 *
 * The owner controls connection lifecycle, collection/cancellation, and transport
 * timeout policy. This class does not add guessed CAN IDs, timers, retransmission,
 * or ELM327 support.
 */
class IsoTpCanReceiveBridge(
    private val transport: RawCanTransport,
    private val router: IsoTpReceiveRouter
) {
    /** Processes one received frame and transmits its Flow Control response if due. */
    suspend fun accept(frame: CanFrame): IsoTpReceiveRouter.RoutedResult {
        check(transport.isConnected()) { "Raw CAN transport is not connected" }
        require(frame.isExtendedId == router.isExtendedId) {
            "CAN identifier width does not match the configured ISO-TP route"
        }
        val result = router.accept(frame.identifier, frame.data)
        result.flowControlResponse?.let { flowControl ->
            transport.sendFrame(
                CanFrame(
                    identifier = result.flowControlCanId,
                    data = flowControl,
                    isExtendedId = router.isExtendedId
                )
            )
        }
        return result
    }

    /** Collects frames until disconnect completes the Flow or the caller cancels. */
    suspend fun receive(onResult: suspend (IsoTpReceiveRouter.RoutedResult) -> Unit) {
        check(transport.isConnected()) { "Raw CAN transport is not connected" }
        transport.incomingFrames.collect { frame ->
            onResult(accept(frame))
        }
    }
}
