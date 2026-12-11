package com.example.elmdiag.domain

/**
 * Extracts the data-record bytes from a positive UDS ReadDataByIdentifier response.
 * The returned value is raw hexadecimal payload: decoding its meaning requires the
 * vehicle/ECU-specific DID definition and byte layout.
 */
object UdsDataIdentifierParser {
    fun parseAscii(rawResponse: String, did: String): String? {
        val payload = parsePayload(rawResponse, did) ?: return null
        val bytes = payload.split(Regex("\\s+")).mapNotNull { it.toIntOrNull(16) }
        if (bytes.isEmpty()) return null
        val value = bytes.map { it.toChar() }.joinToString("").trim { it.code == 0 || it.isWhitespace() }
        return value.takeIf { it.isNotBlank() && it.all { ch -> ch.code in 0x20..0x7E } }
    }

    fun parsePayload(rawResponse: String, did: String): String? {
        val normalizedDid = did.trim().uppercase()
        if (!normalizedDid.matches(Regex("[0-9A-F]{4}"))) return null
        val hex = rawResponse.uppercase().filter { it in "0123456789ABCDEF" }
        val marker = hex.indexOf("62$normalizedDid")
        if (marker < 0) return null
        val payloadStart = marker + 6
        if (payloadStart >= hex.length) return null
        val payload = hex.substring(payloadStart)
        return payload.takeIf { it.isNotBlank() && it.length % 2 == 0 }
            ?.chunked(2)?.joinToString(" ")
    }
}
