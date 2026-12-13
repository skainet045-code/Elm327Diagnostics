package com.example.elmdiag.domain

/**
 * Read-only UDS access over an ELM327 CAN/ISO-TP link.
 *
 * This is a transport primitive, not a vehicle database: callers must supply a documented
 * physical ECU request ID and a known-good return-to-default header. It deliberately exposes
 * only read services (0x22 and 0x19); actuator tests, resets, security access and programming
 * require separately validated vehicle/ECU procedures.
 */
class UdsDiagnosticClient(
    private val protocol: ElmProtocol,
    private val requestCanId: String,
    private val restoreCanId: String = "7DF",
    private val protocolSelection: String = "6",
    private val restoreProtocolSelection: String = "0"
) {
    init {
        requireCanId(requestCanId)
        requireCanId(restoreCanId)
        require(protocolSelection in "0".."9")
        require(restoreProtocolSelection in "0".."9")
    }

    /** Read a UDS Data Identifier (service 0x22), e.g. F190 for VIN. */
    suspend fun readDataByIdentifier(did: String): UdsReadResult {
        val normalized = did.trim().uppercase()
        require(normalized.matches(Regex("[0-9A-F]{4}"))) { "DID must be exactly four hexadecimal digits" }
        return executeRead("22$normalized", 0x62, "22$normalized")
    }

    /** Read DTC count and the ECU-reported DTCFormatIdentifier (service 0x19/0x01). */
    suspend fun readDtcCount(statusMask: Int = 0xFF): UdsReadResult {
        require(statusMask in 0x00..0xFF) { "DTC status mask must be one byte" }
        val mask = statusMask.toString(16).uppercase().padStart(2, '0')
        return executeRead("1901$mask", 0x59, "1901")
    }

    /** Read DTC information (service 0x19, subfunction 0x02, status mask 0xFF). */
    suspend fun readTroubleCodes(): UdsReadResult =
        executeRead("1902FF", 0x59, "1902")

    /** Read the ECU's DTC-to-snapshot-record index (0x19 0x03). */
    suspend fun readSnapshotIdentification(): UdsReadResult =
        executeRead("1903", 0x59, "1903")

    /** Read the ECU's supported DTC list (0x19 0x0A). */
    suspend fun readSupportedTroubleCodes(): UdsReadResult =
        executeRead("190A", 0x59, "190A")

    /** Read one ECU snapshot record for a six-digit DTC and record number (0x19 0x04). */
    suspend fun readDtcSnapshot(dtc: String, recordNumber: Int): UdsReadResult {
        val code = normalizeDtc(dtc)
        require(recordNumber in 0x01..0xFE) { "A single snapshot record must be in 0x01..0xFE; 0x00 is reserved and 0xFF requests multiple records" }
        val request = "1904$code" + recordNumber.toString(16).uppercase().padStart(2, '0')
        return executeRead(request, 0x59, "5904$code")
    }

    /** Read one ECU extended-data record for a six-digit DTC (0x19 0x06). */
    suspend fun readDtcExtendedData(dtc: String, recordNumber: Int): UdsReadResult {
        val code = normalizeDtc(dtc)
        require(recordNumber in 0x01..0xEF) { "A single extended-data record must be in 0x01..0xEF; 0xF0..0xFD are reserved and 0xFE/0xFF request multiple records" }
        val request = "1906$code" + recordNumber.toString(16).uppercase().padStart(2, '0')
        return executeRead(request, 0x59, "5906$code")
    }

    /** ReadDTCInformation 0x1A: list DTCs supporting the requested extended-data record. */
    suspend fun readSupportedDtcExtendedDataRecord(recordNumber: Int): UdsReadResult {
        require(recordNumber in 0x01..0xEF) {
            "Extended-data record number must be in 0x01..0xEF"
        }
        val recordHex = recordNumber.toString(16).uppercase().padStart(2, '0')
        val request = "191A$recordHex"
        return executeRead(request, 0x59, "591A") { compact ->
            val responseStart = compact.indexOf("591A")
            responseStart >= 0 &&
                compact.length >= responseStart + 8 &&
                compact.substring(responseStart + 6, responseStart + 8) == recordHex
        }
    }

    private fun normalizeDtc(dtc: String): String {
        val normalized = dtc.trim().uppercase()
        require(normalized.matches(Regex("[0-9A-F]{6}"))) {
            "DTC must be exactly six hexadecimal digits (raw UDS format)"
        }
        return normalized
    }

    private suspend fun executeRead(
        request: String,
        positiveService: Int,
        echoPrefix: String,
        positiveResponseMatcher: ((String) -> Boolean)? = null
    ): UdsReadResult {
        val exchanges = protocol.executeSequence(
            commands = listOf(
                "ATSP$protocolSelection", // caller selects the detected 11-bit CAN speed
                "ATCAF1",                // ELM handles ISO-TP formatting and flow control
                "ATSH$requestCanId",
                request
            ),
            cleanupCommands = listOf("ATSH$restoreCanId", "ATSP$restoreProtocolSelection")
        )
        val response = exchanges.getOrNull(3)?.response.orEmpty().uppercase()
        val compact = response.filter { it in "0123456789ABCDEF" }
        val positiveHex = positiveService.toString(16).uppercase().padStart(2, '0')
        val prefix = positiveHex + echoPrefix.uppercase().drop(2)
        // Payload bytes may legitimately contain 0x7F. Only treat a service-level
        // negative response as NRC, and never let payload data override a positive reply.
        val positiveResponseMatched = positiveResponseMatcher?.invoke(compact) ?: compact.contains(prefix)
        if (positiveResponseMatched) return UdsReadResult(request, response, true)
        val negativePrefix = "7F" + request.take(2).uppercase()
        val negative = compact.indexOf(negativePrefix)
        if (negative >= 0 && compact.length >= negative + 6) {
            val service = compact.substring(negative + 2, negative + 4).toInt(16)
            val nrc = compact.substring(negative + 4, negative + 6).toInt(16)
            return UdsReadResult(request, response, false, negativeResponseService = service, negativeResponseCode = nrc)
        }
        return UdsReadResult(request, response, false)
    }

    private fun requireCanId(value: String) {
        require(value.matches(Regex("[0-9A-Fa-f]{3}"))) {
            "CAN identifier must be an 11-bit, three-digit hexadecimal ID"
        }
    }
}

data class UdsReadResult(
    val request: String,
    val rawResponse: String,
    val positiveResponse: Boolean,
    val negativeResponseService: Int? = null,
    val negativeResponseCode: Int? = null
) {
    /** NRC 0x78 means the ECU has not finished processing; it is not a final rejection. */
    val responsePending: Boolean
        get() = negativeResponseCode == 0x78
}
