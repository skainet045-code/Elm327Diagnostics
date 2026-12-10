package com.example.elmdiag.domain

/** Decodes the 17-character VIN returned by UDS ReadDataByIdentifier F190. */
object UdsVinParser {
    fun parse(rawResponse: String): String? {
        val compact = rawResponse.uppercase().filter { it in "0123456789ABCDEF" }
        val marker = compact.indexOf("62F190")
        if (marker < 0) return null
        val payloadStart = marker + 6
        val payload = compact.substring(payloadStart, (payloadStart + 34).coerceAtMost(compact.length))
        if (payload.length != 34) return null
        val bytes = payload.chunked(2).mapNotNull { it.toIntOrNull(16) }
        if (bytes.size != 17) return null
        val vin = bytes.map { it.toChar() }.joinToString("")
        if (vin.length != 17 || vin.any { it !in 'A'..'Z' && it !in '0'..'9' }) return null
        return vin
    }
}
