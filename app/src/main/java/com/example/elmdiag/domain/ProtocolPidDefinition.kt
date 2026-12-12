package com.example.elmdiag.domain

/**
 * One protocol-specific diagnostic parameter from protocol-pids.json.
 *
 * Decoder availability is separate from vehicle validation: a catalog entry may
 * have a usable formula while remaining planned until its ECU payload layout is
 * verified against a real response.
 */
data class ProtocolPidDefinition(
    val id: String,
    val protocol: String,
    val ecuHeader: String,
    val command: String,
    val byteOffset: Int?,
    val name: String,
    val unit: String,
    val description: String,
    val formula: String,
    val decoderKind: String,
    val decoderStatus: String
) {
    /** Runs the catalogued scalar expression without implying ECU validation. */
    fun decodeExpression(response: String): Double? {
        if (decoderKind != "expression") return null
        val offset = byteOffset ?: return null
        return Kwp2000PidDecoder.decode(formula, response, offset)
    }
}
