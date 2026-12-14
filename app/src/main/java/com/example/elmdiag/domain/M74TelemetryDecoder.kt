package com.example.elmdiag.domain

/**
 * Lossless byte view of the positive M74 KWP2000 21 01 response.
 * The decoder exposes the complete payload and only applies sensor formulas to the
 * exact 60-byte layout represented by the supplied live-vehicle reference vector.
 */
data class M74TelemetryByte(
    val index: Int,
    val hex: String,
    val decimal: Int
)

data class M74TelemetryValue(
    val pid: String,
    val name: String,
    val value: Double,
    val unit: String
)

object M74TelemetryDecoder {
    private const val VERIFIED_RESPONSE_LENGTH = 60

    /**
     * Returns all bytes of the verified 60-byte 61 01 response, or null for any other
     * service/length. Other payload lengths need their own validated layout. Shared
     * KWP normalization removes ELM status chatter.
     */
    fun parseRawResponse(response: String): List<M74TelemetryByte>? {
        val hex = normalizeKwpResponseHex(response)
        if (!hex.startsWith("6101") || hex.length % 2 != 0 ||
            hex.length / 2 != VERIFIED_RESPONSE_LENGTH
        ) return null

        return hex.chunked(2).mapIndexed { index, pair ->
            val value = pair.toIntOrNull(16) ?: return null
            M74TelemetryByte(index = index, hex = pair, decimal = value)
        }
    }

    /** Decode verified live values from each positive M74 21 01 response. */
    fun decodeLiveReadings(response: String): List<M74TelemetryValue>? {
        val bytes = parseRawResponse(response) ?: return null
        fun u16(highIndex: Int, lowIndex: Int): Int =
            (bytes[highIndex].decimal shl 8) or bytes[lowIndex].decimal

        val signedIgnition = bytes[23].decimal.toByte().toInt()
        return listOf(
            M74TelemetryValue("VAZ_KWP_RPM", "Обороты двигателя", u16(6, 7) / 4.0, "об/мин"),
            M74TelemetryValue("VAZ_KWP_COOLANT", "Температура охлаждающей жидкости", u16(10, 11) * 0.1, "°C"),
            M74TelemetryValue("VAZ_KWP_VOLTAGE", "Напряжение бортсети", u16(12, 13) * 0.1, "В"),
            M74TelemetryValue("VAZ_KWP_MAF", "Массовый расход воздуха", u16(16, 17) * 0.01, "кг/ч"),
            M74TelemetryValue("VAZ_KWP_THROTTLE", "Положение дроссельной заслонки", u16(8, 9) * 0.1, "%"),
            M74TelemetryValue("VAZ_KWP_INTAKE_TEMP", "Температура воздуха на впуске", u16(18, 19) * 0.1, "°C"),
            M74TelemetryValue("VAZ_KWP_IGNITION", "Угол опережения зажигания", signedIgnition * 0.5, "° ПКВ")
        )
    }
}
