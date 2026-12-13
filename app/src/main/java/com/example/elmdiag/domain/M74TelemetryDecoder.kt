package com.example.elmdiag.domain

/** Parsed M74 KWP2000 21 01 response. Candidate offsets are intentionally labelled:
 * the supplied vehicle trace is 60 bytes total, while some documentation describes 62.
 * Until a calibrated trace proves each field, this decoder exposes hypotheses and every
 * original byte instead of silently presenting guesses as verified sensor values.
 */
data class M74CandidateValue(
    val name: String,
    val offsets: String,
    val rawHex: String,
    val value: Double,
    val unit: String,
    val formula: String
)

data class M74TelemetrySnapshot(
    val bytes: List<Int>,
    val candidates: List<M74CandidateValue>,
    val statusBytes: List<Int>
) {
    val responseLength: Int get() = bytes.size
    val payloadLength: Int get() = (bytes.size - 2).coerceAtLeast(0)
}

object M74TelemetryDecoder {
    /**
     * Accepts a normalized positive 61 01 response of 60 or 62 bytes.
     * Returns null for wrong service/identifier, malformed hex, or truncated frames.
     */
    fun decode(response: String): M74TelemetrySnapshot? {
        val compact = response.filterNot(Char::isWhitespace).uppercase()
        if (compact.length % 2 != 0 || (compact.length != 60 * 2 && compact.length != 62 * 2)) return null
        if (compact.any { it !in '0'..'9' && it !in 'A'..'F' }) return null
        val bytes = compact.chunked(2).map { it.toInt(16) }
        if (bytes[0] != 0x61 || bytes[1] != 0x01) return null
        fun u8(i: Int): Int? = bytes.getOrNull(i)
        fun u16(i: Int): Int? {
            val hi = u8(i) ?: return null
            val lo = u8(i + 1) ?: return null
            return (hi shl 8) or lo
        }
        fun signed(i: Int): Int? = u8(i)?.let { if (it >= 0x80) it - 0x100 else it }
        fun candidate(name: String, offset: String, raw: Int, value: Double, unit: String, formula: String) =
            M74CandidateValue(name, offset, if (offset.contains("-")) "%02X %02X".format((raw shr 8) and 0xFF, raw and 0xFF) else "%02X".format(raw), value, unit, formula)

        val values = mutableListOf<M74CandidateValue>()
        listOf(6, 7, 13, 16).forEach { offset ->
            u8(offset)?.let { raw ->
                values += candidate("Температурный канал (калибровка)", "%02d".format(offset), raw, raw - 40.0, "°C", "byte[$offset] − 40")
            }
        }
        u16(10)?.let { raw -> values += candidate("ДПДЗ, 16-битный кандидат", "10–11", raw, raw * 0.1, "%", "uint16[10..11] × 0.1") }
        u8(10)?.let { raw -> values += candidate("ДПДЗ, 8-битный кандидат", "10", raw, raw * 0.5, "%", "byte[10] × 0.5") }
        u16(14)?.let { raw ->
            values += candidate("Обороты, кандидат A", "14–15", raw, raw.toDouble(), "об/мин", "uint16[14..15]")
            values += candidate("Обороты, кандидат A / 4", "14–15", raw, raw / 4.0, "об/мин", "uint16[14..15] ÷ 4")
        }
        u16(16)?.let { raw ->
            values += candidate("Обороты, кандидат B", "16–17", raw, raw.toDouble(), "об/мин", "uint16[16..17]")
            values += candidate("Обороты, кандидат B / 4", "16–17", raw, raw / 4.0, "об/мин", "uint16[16..17] ÷ 4")
        }
        u8(21)?.let { raw -> values += candidate("Скорость, кандидат A", "21", raw, raw.toDouble(), "км/ч", "byte[21]") }
        u8(22)?.let { raw -> values += candidate("Скорость, кандидат B", "22", raw, raw.toDouble(), "км/ч", "byte[22]") }
        u8(20)?.let { raw ->
            values += candidate("Напряжение, кандидат по 0x80 из контрольного лога", "20", raw, raw * 0.05, "В", "byte[20] × 0.05")
            values += candidate("Напряжение, кандидат по 0x80 + 5.2", "20", raw, 5.2 + raw * 0.05, "В", "5.2 + byte[20] × 0.05")
            values += candidate("Напряжение, кандидат по 0x80 × 0.1", "20", raw, raw * 0.1, "В", "byte[20] × 0.1")
        }
        u8(26)?.let { raw ->
            values += candidate("Напряжение, кандидат A", "26", raw, raw * 0.05, "В", "byte[26] × 0.05")
            values += candidate("Напряжение, кандидат A + 5.2", "26", raw, 5.2 + raw * 0.05, "В", "5.2 + byte[26] × 0.05")
            values += candidate("Напряжение, кандидат A × 0.1", "26", raw, raw * 0.1, "В", "byte[26] × 0.1")
        }
        u8(27)?.let { raw ->
            values += candidate("Напряжение, кандидат B", "27", raw, raw * 0.05, "В", "byte[27] × 0.05")
            values += candidate("Напряжение, кандидат B + 5.2", "27", raw, 5.2 + raw * 0.05, "В", "5.2 + byte[27] × 0.05")
            values += candidate("Напряжение, кандидат B × 0.1", "27", raw, raw * 0.1, "В", "byte[27] × 0.1")
        }
        listOf(23, 24).forEach { offset ->
            signed(offset)?.let { raw ->
                values += candidate("УОЗ, кандидат", "%02d".format(offset), raw and 0xFF, raw * 0.5, "° ПКВ", "int8(byte[$offset]) × 0.5")
            }
        }
        u16(21)?.let { raw -> values += candidate("ДМРВ, кандидат", "21–22", raw, raw * 0.1, "кг/ч", "uint16[21..22] × 0.1") }
        u16(23)?.let { raw ->
            values += candidate("Часовой расход топлива, кандидат", "23–24", raw, raw * 0.01, "л/ч", "uint16[23..24] × 0.01")
            values += candidate("Часовой расход топлива, альтернатива", "23–24", raw, raw / 50.0, "л/ч", "uint16[23..24] ÷ 50")
        }
        u16(9)?.let { raw -> values += candidate("Коэффициент коррекции впрыска (каталог)", "09–10", raw, raw / 32768.0, "коэфф.", "uint16[9..10] ÷ 32768") }

        return M74TelemetrySnapshot(bytes, values, (2..5).mapNotNull(::u8))
    }
}
