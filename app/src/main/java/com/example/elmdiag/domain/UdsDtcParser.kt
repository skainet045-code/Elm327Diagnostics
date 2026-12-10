package com.example.elmdiag.domain

/** Parser for UDS ReadDTCInformation (0x19 0x02) positive responses. */
object UdsDtcParser {
    fun parse(rawResponse: String): List<UdsDtcRecord> {
        val hex = rawResponse.uppercase().filter { it in "0123456789ABCDEF" }
        val marker = hex.indexOf("5902")
        if (marker < 0 || hex.length < marker + 14) return emptyList()
        var offset = marker + 6 // 59 02 + DTC status availability mask
        val records = mutableListOf<UdsDtcRecord>()
        while (offset + 8 <= hex.length) {
            val dtcHex = hex.substring(offset, offset + 6)
            val status = hex.substring(offset + 6, offset + 8).toIntOrNull(16) ?: break
            if (dtcHex != "000000") {
                records += UdsDtcRecord(
                    code = decodeDtc(dtcHex),
                    rawCode = dtcHex,
                    statusByte = status,
                    confirmed = status and 0x08 != 0,
                    pending = status and 0x04 != 0,
                    testFailed = status and 0x01 != 0,
                    warningIndicatorRequested = status and 0x80 != 0
                )
            }
            offset += 8
        }
        return records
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
    val confirmed: Boolean,
    val pending: Boolean,
    val testFailed: Boolean,
    val warningIndicatorRequested: Boolean
)
