package com.example.elmdiag.domain

/**
 * Decodes the explicitly catalogued scalar KWP2000 expressions.
 *
 * The byte offset is measured in bytes from the start of the normalized response
 * supplied by the caller. This decoder does not infer headers, ECU addressing,
 * protocol support, or response layout.
 */
object Kwp2000PidDecoder {
    /**
     * Decodes one scalar value from a complete hexadecimal KWP2000 response.
     *
     * Only the formulas present in the reference catalogue are accepted. Unknown
     * expressions, malformed hex, negative offsets, truncated values, and
     * non-finite results are rejected with null. ASCII whitespace may separate
     * bytes; every other non-hexadecimal character is rejected.
     */
    fun decode(formula: String, response: String, byteOffset: Int): Double? {
        if (byteOffset < 0) return null
        if (response.any { !it.isWhitespace() && it !in '0'..'9' && it.uppercaseChar() !in 'A'..'F' }) {
            return null
        }

        val bytes = response.filterNot { it.isWhitespace() }.uppercase()
        if (bytes.isEmpty() || bytes.length % 2 != 0) return null

        fun byteAt(index: Int): Int? {
            if (index < 0 || index > (bytes.length / 2) - 1) return null
            return bytes.substring(index * 2, index * 2 + 2).toIntOrNull(16)
        }

        val a = byteAt(byteOffset) ?: return null
        val b = byteAt(byteOffset + 1)
        val word = b?.let { a * 256 + it }

        val value = when (formula) {
            "A * B / 5" -> (a * (b ?: return null)) / 5.0
            "signed(A) * 0.5" -> (if (a >= 0x80) a - 0x100 else a) * 0.5
            "5.2 + A * 0.05" -> 5.2 + a * 0.05
            "((A * 256) + B) / 125" -> (word ?: return null) / 125.0
            "((A * 256) + B) / 10" -> (word ?: return null) / 10.0
            "((A * 256) + B) / 50" -> (word ?: return null) / 50.0
            "A * 0.005" -> a * 0.005
            "((A * 256) + B) / 32768" -> (word ?: return null) / 32768.0
            else -> return null
        }
        return value.takeIf { it.isFinite() }
    }
}
