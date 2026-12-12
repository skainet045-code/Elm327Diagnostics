package com.example.elmdiag.domain

/**
 * Read-only discovery of ECUs that answer the standardized functional OBD-II
 * Mode 01 PID 00 request on an 11-bit ISO 15765-4 link.
 *
 * This is intentionally not presented as a complete vehicle-module scan:
 * emission-related OBD responders do not enumerate every ABS, SRS, BCM, HVAC,
 * transmission or EV controller. ECU roles must come from a verified vehicle
 * profile or OEM documentation, never from a guessed CAN address.
 *
 * The ELM command group is serialized with normal polling and always attempts
 * to restore automatic protocol selection, clear the receive filter and turn
 * headers off, including when the request fails or the caller is cancelled.
 */
class EcuDiscoveryClient(
    private val protocol: ElmProtocol,
    private val parser: ObdParser,
    private val protocolSelection: String = "6"
) {
    init {
        require(protocolSelection == "6" || protocolSelection == "8") {
            "Standard functional discovery currently supports only 11-bit CAN protocol 6 or 8"
        }
    }

    /**
     * Sends 0100 to the standardized functional request address 7DF and returns
     * only responders whose complete Mode 01 PID-support bitmap was decoded.
     *
     * Response headers are essential here: without them, ECU identities cannot
     * be recovered from a functional request. ATAL is not needed for this
     * four-byte bitmap response; multi-frame transfers are handled by the
     * dedicated ISO-TP layer for services that actually require them.
     */
    suspend fun scanStandardObdResponders(): EcuDiscoveryResult {
        val exchanges = protocol.executeSequence(
            commands = listOf(
                "ATSP$protocolSelection",
                "ATCAF1",
                "ATH1",
                "ATS0",
                "ATSH7DF",
                "0100"
            ),
            cleanupCommands = listOf(
                "ATAR",
                "ATH0",
                "ATSP0"
            )
        )
        val response = exchanges.firstOrNull { it.command == "0100" }?.response.orEmpty()
        return EcuDiscoveryResult(
            protocolSelection = protocolSelection,
            responders = parser.parseEcuPidSupport(response),
            rawResponse = response,
            exchanges = exchanges
        )
    }
}

/** Result of a generic OBD-II discovery request; it does not assert ECU system roles. */
data class EcuDiscoveryResult(
    val protocolSelection: String,
    val responders: List<EcuPidSupport>,
    val rawResponse: String,
    val exchanges: List<ElmExchange>
) {
    /** True only when at least one ECU returned a valid supported-PID bitmap. */
    val foundResponders: Boolean get() = responders.isNotEmpty()
}
