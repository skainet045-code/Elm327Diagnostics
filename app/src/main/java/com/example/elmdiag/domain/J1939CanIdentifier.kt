package com.example.elmdiag.domain

/**
 * Decoded 29-bit J1939 extended CAN identifier.
 *
 * This value describes identifier fields only. It does not validate address claims,
 * establish an ECU identity, or decode the application payload.
 */
data class J1939CanIdentifier(
    val priority: Int,
    val reservedBit: Int,
    val dataPage: Int,
    val pduFormat: Int,
    val pduSpecific: Int,
    val sourceAddress: Int,
    /** Null for PDU2 (broadcast/group-extension) identifiers. */
    val destinationAddress: Int?,
    /** 18-bit PGN; the PS byte is zeroed for PDU1 identifiers. */
    val parameterGroupNumber: Int
) {
    companion object {
        private const val MAX_EXTENDED_CAN_ID = 0x1FFFFFFF

        /**
         * Decode a 29-bit extended identifier, or return null for an out-of-range value.
         *
         * PDU1 (PF < 240) uses PS as destination address and clears it in the PGN.
         * PDU2 (PF >= 240) treats PS as the group extension and retains it in the PGN.
         */
        fun decode(identifier: Long): J1939CanIdentifier? {
            if (identifier !in 0L..MAX_EXTENDED_CAN_ID.toLong()) return null
            val id = identifier.toInt()
            val priority = (id ushr 26) and 0x07
            val reserved = (id ushr 25) and 0x01
            val dataPage = (id ushr 24) and 0x01
            val pduFormat = (id ushr 16) and 0xFF
            val pduSpecific = (id ushr 8) and 0xFF
            val sourceAddress = id and 0xFF
            val isPdu1 = pduFormat < 240
            val pgn = (reserved shl 17) or
                (dataPage shl 16) or
                (pduFormat shl 8) or
                if (isPdu1) 0 else pduSpecific

            return J1939CanIdentifier(
                priority = priority,
                reservedBit = reserved,
                dataPage = dataPage,
                pduFormat = pduFormat,
                pduSpecific = pduSpecific,
                sourceAddress = sourceAddress,
                destinationAddress = if (isPdu1) pduSpecific else null,
                parameterGroupNumber = pgn
            )
        }
    }
}
