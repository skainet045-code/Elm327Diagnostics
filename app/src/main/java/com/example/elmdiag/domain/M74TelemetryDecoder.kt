package com.example.elmdiag.domain

/**
 * Lossless byte view of the documented M74 21 01 positive response.
 * No sensor scaling is inferred here: offsets/formulas require a verified ECU definition.
 */
data class M74TelemetryByte(
    val index: Int,
    val hex: String,
    val decimal: Int
)

object M74TelemetryDecoder {
    private val acceptedResponseLengths = setOf(60, 62)

    /**
     * Returns all 62 response bytes, including 61 01, or null for any other frame.
     * ELM status chatter and whitespace are removed by the shared KWP normalizer.
     */
    fun parseRawResponse(response: String): List<M74TelemetryByte>? {
        val hex = normalizeKwpResponseHex(response)
        if (!hex.startsWith("6101") || hex.length / 2 !in acceptedResponseLengths || hex.length % 2 != 0) return null
        return hex.chunked(2).mapIndexed { index, pair ->
            val value = pair.toIntOrNull(16) ?: return null
            M74TelemetryByte(index = index, hex = pair, decimal = value)
        }
    }
}
