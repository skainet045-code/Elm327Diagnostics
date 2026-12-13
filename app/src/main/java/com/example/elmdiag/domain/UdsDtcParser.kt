package com.example.elmdiag.domain

/** Parser for positive UDS ReadDTCInformation (0x19) responses. */
object UdsDtcParser {
    /**
     * Parses the payload portion of a positive 59 02 response.
     * ELM327 CAF mode should be enabled so ISO-TP framing is removed by the adapter.
     */
    fun parse(rawResponse: String): List<UdsDtcRecord> = parseDtcRecords(rawResponse, "5902")

    /** ReadDTCInformation subfunction 0x03: report DTC snapshot identification records. */
    fun parseSnapshotIdentification(rawResponse: String): List<UdsDtcSnapshotIdentification> {
        val payload = responsePayload(rawResponse, "5903") ?: return emptyList()
        // Unlike subfunctions 0x02 and 0x0A, 0x03 has no status-availability
        // mask: the response is a sequence of 3-byte DTC + 1-byte record number.
        // responsePayload retains the 59 03 marker; strip those two bytes
        // before validating the repeated four-byte DTC/record-number entries.
        if (payload.length < 4 || (payload.length - 4) % 8 != 0) return emptyList()

        val records = mutableListOf<UdsDtcSnapshotIdentification>()
        var offset = 4
        while (offset < payload.length) {
            val rawDtc = payload.substring(offset, offset + 6)
            val recordNumber = payload.substring(offset + 6, offset + 8).toIntOrNull(16)
                ?: return emptyList()
            if (rawDtc != "000000") {
                records += UdsDtcSnapshotIdentification(
                    code = decodeDtc(rawDtc),
                    rawCode = rawDtc,
                    recordNumber = recordNumber
                )
            }
            offset += 8
        }
        return records
    }

    /**
     * ReadDTCInformation 0x1A (ISO 14229-1): response header is the DTC status-
     * availability mask followed by the echoed extended-data record number.
     * Remaining bytes are repeated 3-byte DTC + 1-byte status tuples.
     */
    fun parseSupportedExtendedDataRecord(rawResponse: String): UdsDtcExtendedRecordSupport? {
        val payload = responsePayload(rawResponse, "591A") ?: return null
        if (payload.length < 8 || (payload.length - 8) % 8 != 0) return null
        val availabilityMask = payload.substring(4, 6).toIntOrNull(16) ?: return null
        val recordNumber = payload.substring(6, 8).toIntOrNull(16) ?: return null
        val records = mutableListOf<UdsDtcRecord>()
        var offset = 8
        while (offset < payload.length) {
            val rawDtc = payload.substring(offset, offset + 6)
            val status = payload.substring(offset + 6, offset + 8).toIntOrNull(16) ?: return null
            if (rawDtc != "000000") {
                records += UdsDtcRecord(
                    code = decodeDtc(rawDtc),
                    rawCode = rawDtc,
                    statusByte = status,
                    testFailed = status and 0x01 != 0,
                    testFailedThisOperationCycle = status and 0x02 != 0,
                    pending = status and 0x04 != 0,
                    confirmed = status and 0x08 != 0,
                    testNotCompletedSinceLastClear = status and 0x10 != 0,
                    testFailedSinceLastClear = status and 0x20 != 0,
                    testNotCompletedThisOperationCycle = status and 0x40 != 0,
                    warningIndicatorRequested = status and 0x80 != 0
                )
            }
            offset += 8
        }
        return UdsDtcExtendedRecordSupport(
            statusAvailabilityMask = availabilityMask,
            recordNumber = recordNumber,
            dtcs = records
        )
    }

    /** ReadDTCInformation subfunction 0x0A: report supported DTCs. */
    fun parseSupportedDtc(rawResponse: String): List<UdsDtcRecord> =
        parseDtcRecords(rawResponse, "590A")

    private fun parseDtcRecords(rawResponse: String, marker: String): List<UdsDtcRecord> {
        val payload = responsePayload(rawResponse, marker) ?: return emptyList()
        // The response marker is followed by the mandatory one-byte status-
        // availability mask, then zero or more 3-byte DTC + 1-byte status records.
        // DTCFormatIdentifier and DTCCount belong to subfunction 0x01, not 0x02/0x0A.
        if (payload.length < 6) return emptyList()
        val recordsHex = payload.length - 6
        if (recordsHex % 8 != 0) return emptyList()

        val records = mutableListOf<UdsDtcRecord>()
        var offset = 6
        while (offset < payload.length) {
            val dtcHex = payload.substring(offset, offset + 6)
            val status = payload.substring(offset + 6, offset + 8).toIntOrNull(16)
                ?: return emptyList()
            if (dtcHex != "000000") {
                records += UdsDtcRecord(
                    code = decodeDtc(dtcHex),
                    rawCode = dtcHex,
                    statusByte = status,
                    testFailed = status and 0x01 != 0,
                    testFailedThisOperationCycle = status and 0x02 != 0,
                    pending = status and 0x04 != 0,
                    confirmed = status and 0x08 != 0,
                    testNotCompletedSinceLastClear = status and 0x10 != 0,
                    testFailedSinceLastClear = status and 0x20 != 0,
                    testNotCompletedThisOperationCycle = status and 0x40 != 0,
                    warningIndicatorRequested = status and 0x80 != 0
                )
            }
            offset += 8
        }
        return records
    }

    /**
     * Parses 59 04: DTC (3 bytes), status, snapshot record number,
     * number of DIDs, then ECU-defined DID/value bytes.
     * Snapshot values remain opaque because DID lengths/semantics are ECU-specific.
     */
    fun parseSnapshot(rawResponse: String): UdsDtcSnapshot? {
        val payload = responsePayload(rawResponse, "5904") ?: return null
        // DTCAndStatusRecord is mandatory. Record number, identifier count and
        // snapshot data are conditional on a snapshot being available.
        if (payload.length < 12) return null
        val rawDtc = payload.substring(4, 10)
        val status = payload.substring(10, 12).toIntOrNull(16) ?: return null
        if (payload.length == 12) {
            return UdsDtcSnapshot(
                code = decodeDtc(rawDtc),
                rawCode = rawDtc,
                statusByte = status,
                recordNumber = null,
                identifierCount = null,
                rawDataHex = ""
            )
        }
        if (payload.length < 16 || (payload.length - 16) % 2 != 0) return null
        val recordNumber = payload.substring(12, 14).toIntOrNull(16) ?: return null
        val identifierCount = payload.substring(14, 16).toIntOrNull(16) ?: return null
        val rawDataHex = payload.substring(16)
        // Each identifier contributes a 2-byte DID and at least one data byte.
        if (rawDataHex.length < identifierCount * 6) return null
        return UdsDtcSnapshot(
            code = decodeDtc(rawDtc),
            rawCode = rawDtc,
            statusByte = status,
            recordNumber = recordNumber,
            identifierCount = identifierCount,
            rawDataHex = rawDataHex
        )
    }

    /**
     * Parses 59 06: DTC (3 bytes), status, extended-data record number,
     * followed by ECU-defined bytes. The data is intentionally not decoded.
     */
    fun parseExtendedData(rawResponse: String): UdsDtcExtendedData? {
        val payload = responsePayload(rawResponse, "5906") ?: return null
        // DTCAndStatusRecord is mandatory; record number and OEM data are conditional.
        if (payload.length < 12) return null
        val rawDtc = payload.substring(4, 10)
        val status = payload.substring(10, 12).toIntOrNull(16) ?: return null
        if (payload.length == 12) {
            return UdsDtcExtendedData(
                code = decodeDtc(rawDtc),
                rawCode = rawDtc,
                statusByte = status,
                recordNumber = null,
                rawDataHex = ""
            )
        }
        if (payload.length < 14 || (payload.length - 14) % 2 != 0) return null
        val recordNumber = payload.substring(12, 14).toIntOrNull(16) ?: return null
        return UdsDtcExtendedData(
            code = decodeDtc(rawDtc),
            rawCode = rawDtc,
            statusByte = status,
            recordNumber = recordNumber,
            rawDataHex = payload.substring(14)
        )
    }

    private fun responsePayload(rawResponse: String, marker: String): String? {
        val hex = rawResponse.uppercase().filter { it in "0123456789ABCDEF" }
        val start = hex.indexOf(marker)
        if (start < 0) return null
        val next = hex.indexOf(marker, start + marker.length)
        return hex.substring(start, if (next >= 0) next else hex.length)
    }

    private fun decodeDtc(hex: String): String {
        if (hex.length != 6 || hex.any { it !in "0123456789ABCDEF" }) return hex
        val first = hex.substring(0, 2).toInt(16)
        val system = when ((first shr 6) and 0x03) {
            0 -> 'P'
            1 -> 'C'
            2 -> 'B'
            else -> 'U'
        }
        val digit = (first shr 4) and 0x03
        return system.toString() + digit.toString() + hex.substring(1, 2) + hex.substring(2)
    }
}

data class UdsDtcRecord(
    val code: String,
    val rawCode: String,
    val statusByte: Int,
    val testFailed: Boolean,
    val testFailedThisOperationCycle: Boolean,
    val pending: Boolean,
    val confirmed: Boolean,
    val testNotCompletedSinceLastClear: Boolean,
    val testFailedSinceLastClear: Boolean,
    val testNotCompletedThisOperationCycle: Boolean,
    val warningIndicatorRequested: Boolean
)

data class UdsDtcSnapshotIdentification(
    val code: String,
    val rawCode: String,
    val recordNumber: Int
)

data class UdsDtcSnapshot(
    val code: String,
    val rawCode: String,
    val statusByte: Int,
    val recordNumber: Int?,
    val identifierCount: Int?,
    val rawDataHex: String
)

data class UdsDtcExtendedData(
    val code: String,
    val rawCode: String,
    val statusByte: Int,
    val recordNumber: Int?,
    val rawDataHex: String
)

data class UdsDtcExtendedRecordSupport(
    val statusAvailabilityMask: Int,
    val recordNumber: Int,
    val dtcs: List<UdsDtcRecord>
)
