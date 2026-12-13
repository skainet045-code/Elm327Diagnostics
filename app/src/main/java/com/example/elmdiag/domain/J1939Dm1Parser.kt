package com.example.elmdiag.domain

/**
 * Decoded J1939 DM1 active-diagnostic-trouble-code entry.
 *
 * The payload must already be reassembled from the J1939 transport protocol when
 * it spans multiple CAN frames. This parser does not perform CAN/TP reassembly.
 */
data class J1939Dtc(
    val spn: Int,
    val fmi: Int,
    val conversionMethod: Int,
    val occurrenceCount: Int
)

/** Lamp status bytes are retained raw because lamp semantics are bit-coded by J1939. */
data class J1939Dm1Message(
    val malfunctionIndicatorLamp: Int,
    val redStopLamp: Int,
    val amberWarningLamp: Int,
    val protectLamp: Int,
    val lampFlashStatus: Int,
    val dtcs: List<J1939Dtc>
)

/**
 * Conservative SAE J1939 PGN 65226 (DM1) payload parser.
 *
 * Input is payload data only (not CAN identifier or PGN). DM1 starts with two
 * lamp-status bytes followed by zero or more four-byte DTC records.
 */
object J1939Dm1Parser {
    fun parse(payloadHex: String): J1939Dm1Message? {
        val normalized = payloadHex.uppercase().replace(Regex("[\\s,;:-]"), "")
        if (normalized.isEmpty() || normalized.length % 2 != 0 ||
            !normalized.matches(Regex("[0-9A-F]+")) || normalized.length < 4) return null

        val bytes = normalized.chunked(2).map { it.toInt(16) }
        val dtcPayload = bytes.drop(2).toMutableList()
        // A single-frame CAN DM1 is padded to eight bytes with 0xFF. Remove only
        // the trailing pad needed to restore four-byte DTC record alignment.
        while (dtcPayload.size % 4 != 0 && dtcPayload.lastOrNull() == 0xFF) {
            dtcPayload.removeAt(dtcPayload.lastIndex)
        }
        if (dtcPayload.size % 4 != 0) return null

        val lamp1 = bytes[0]
        val lamp2 = bytes[1]
        val dtcs = dtcPayload.chunked(4).filterNot { record -> record.all { it == 0xFF } }.map { record ->
            // J1939-73 packs SPN[18:16] in byte 3 bits 7..5 and FMI in bits 4..0.
            val spn = record[0] or (record[1] shl 8) or ((record[2] and 0xE0) shl 11)
            val fmi = record[2] and 0x1F
            // CM is the most significant bit; OC occupies the lower seven bits.
            val conversionMethod = (record[3] shr 7) and 0x01
            val occurrenceCount = record[3] and 0x7F
            J1939Dtc(spn, fmi, conversionMethod, occurrenceCount)
        }
        return J1939Dm1Message(
            malfunctionIndicatorLamp = (lamp1 shr 6) and 0x03,
            redStopLamp = (lamp1 shr 4) and 0x03,
            amberWarningLamp = (lamp1 shr 2) and 0x03,
            protectLamp = lamp1 and 0x03,
            lampFlashStatus = lamp2,
            dtcs = dtcs
        )
    }
}
