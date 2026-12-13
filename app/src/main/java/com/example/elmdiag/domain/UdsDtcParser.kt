package com.example.elmdiag.domain

/** Parser for positive UDS ReadDTCInformation (0x19) responses. */
object UdsDtcParser {
    /** Parses 59 01: status availability mask, DTC format identifier, and 16-bit count. */
    fun parseNumberOfDtcByStatusMask(rawResponse: String): UdsDtcCount? {
        val payload = responsePayload(rawResponse, "5901") ?: return null
        // 59 01 + DTCSAM (1) + DTCFormatIdentifier (1) + DTCCount (2).
        if (payload.length != 12) return null
        val availabilityMask = payload.substring(4, 6).toIntOrNull(16) ?: return null
        val formatValue = payload.substring(6, 8).toIntOrNull(16) ?: return null
        val count = payload.substring(8, 12).toIntOrNull(16) ?: return null
        return UdsDtcCount(availabilityMask, UdsDtcFormatIdentifier.fromValue(formatValue), formatValue, count)
    }

    /**
     * Parses the payload portion of a positive 59 02 response.
     * ELM327 CAF mode should be enabled so ISO-TP framing is removed by the adapter.
     */
    fun parse(rawResponse: String, formatIdentifier: UdsDtcFormatIdentifier? = null): List<UdsDtcRecord> =
        parseDtcRecords(rawResponse, "5902", formatIdentifier)

    /** ReadDTCInformation subfunction 0x03: report DTC snapshot identification records. */
    fun parseSnapshotIdentification(rawResponse: String, formatIdentifier: UdsDtcFormatIdentifier? = null): List<UdsDtcSnapshotIdentification> {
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
                    code = decodeDtc(rawDtc, formatIdentifier),
                    rawCode = rawDtc,
                    recordNumber = recordNumber
                )
            }
            offset += 8
        }
        return records
    }

    /**
     * ReadDTCInformation 0x1A: positive response contains the DTC status-
     * availability mask, the echoed extended-data record number, then
     * repeated 3-byte DTC + 1-byte status entries.
     */
    fun parseSupportedExtendedDataRecord(rawResponse: String, formatIdentifier: UdsDtcFormatIdentifier? = null): UdsDtcExtendedRecordSupport? {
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
                    code = decodeDtc(rawDtc, formatIdentifier),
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
    fun parseSupportedDtc(rawResponse: String, formatIdentifier: UdsDtcFormatIdentifier? = null): List<UdsDtcRecord> =
        parseDtcRecords(rawResponse, "590A", formatIdentifier)

    private fun parseDtcRecords(rawResponse: String, marker: String, formatIdentifier: UdsDtcFormatIdentifier?): List<UdsDtcRecord> {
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
                    code = decodeDtc(dtcHex, formatIdentifier),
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
    fun parseSnapshot(rawResponse: String, formatIdentifier: UdsDtcFormatIdentifier? = null): UdsDtcSnapshot? {
        val payload = responsePayload(rawResponse, "5904") ?: return null
        // DTCAndStatusRecord is mandatory. Record number, identifier count and
        // snapshot data are conditional on a snapshot being available.
        if (payload.length < 12) return null
        val rawDtc = payload.substring(4, 10)
        val status = payload.substring(10, 12).toIntOrNull(16) ?: return null
        if (payload.length == 12) {
            return UdsDtcSnapshot(
                code = decodeDtc(rawDtc, formatIdentifier),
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
            code = decodeDtc(rawDtc, formatIdentifier),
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
    fun parseExtendedData(rawResponse: String, formatIdentifier: UdsDtcFormatIdentifier? = null): UdsDtcExtendedData? {
        val payload = responsePayload(rawResponse, "5906") ?: return null
        // DTCAndStatusRecord is mandatory; record number and OEM data are conditional.
        if (payload.length < 12) return null
        val rawDtc = payload.substring(4, 10)
        val status = payload.substring(10, 12).toIntOrNull(16) ?: return null
        if (payload.length == 12) {
            return UdsDtcExtendedData(
                code = decodeDtc(rawDtc, formatIdentifier),
                rawCode = rawDtc,
                statusByte = status,
                recordNumber = null,
                rawDataHex = ""
            )
        }
        if (payload.length < 14 || (payload.length - 14) % 2 != 0) return null
        val recordNumber = payload.substring(12, 14).toIntOrNull(16) ?: return null
        return UdsDtcExtendedData(
            code = decodeDtc(rawDtc, formatIdentifier),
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

    /**
     * A 3-byte UDS DTC is not self-describing. Keep the ECU's raw identifier until
     * its DTCFormatIdentifier has been read and mapped to a supported format.
     * Guessing SAE J2012 P/C/B/U here can silently mislabel OEM-defined codes.
     */
    private fun decodeDtc(hex: String, formatIdentifier: UdsDtcFormatIdentifier?): String =
        formatIdentifier?.formatDtc(hex) ?: hex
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


/** UDS DTCFormatIdentifier values defined by ISO 14229-1. Unknown values are retained raw. */
enum class UdsDtcFormatIdentifier(val value: Int, val label: String) {
    // Only format 00 is decoded here using the ISO 15031-6 / SAE J2012 layout.
    // Format 04 follows ISO 27145-2 and remains raw until its separate layout is implemented.
    SAE_J2012_DA_00(0x00, "SAE J2012-DA DTC format 00"),
    ISO_14229_1(0x01, "ISO 14229-1 DTC format"),
    SAE_J1939_73(0x02, "SAE J1939-73 DTC format"),
    ISO_11992_4(0x03, "ISO 11992-4 DTC format"),
    SAE_J2012_DA_04(0x04, "SAE J2012-DA DTC format 04 (ISO 27145-2)");

    /** Decodes only formats with a documented, implemented byte layout. */
    fun formatDtc(rawHex: String): String? {
        val normalized = rawHex.uppercase()
        if (!normalized.matches(Regex("[0-9A-F]{6}"))) return null
        val high = normalized.substring(0, 2).toInt(16)
        val middle = normalized.substring(2, 4)
        val low = normalized.substring(4, 6).toInt(16)
        return when (this) {
            SAE_J2012_DA_00 -> {
                val system = listOf("P", "C", "B", "U")[(high ushr 6) and 0x03]
                val digit2 = (high ushr 4) and 0x03
                val digit3 = high and 0x0F
                "$system$digit2${digit3.toString(16).uppercase()}$middle-${normalized.substring(4, 6)}"
            }
            SAE_J1939_73 -> {
                val spn = high or (middle.toInt(16) shl 8) or ((low and 0xE0) shl 11)
                val fmi = low and 0x1F
                "SPN $spn FMI $fmi"
            }
            else -> null
        }
    }

    companion object {
        fun fromValue(value: Int): UdsDtcFormatIdentifier? = values().firstOrNull { it.value == value }
    }
}

/** Count response from UDS 0x19/0x01. */
data class UdsDtcCount(
    val statusAvailabilityMask: Int,
    val formatIdentifier: UdsDtcFormatIdentifier?,
    val rawFormatIdentifier: Int,
    val count: Int
)
