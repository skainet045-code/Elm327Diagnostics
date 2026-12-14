package com.example.elmdiag.domain

enum class M74RangeStatus { NORMAL, WARNING, CRITICAL }

data class M74ReferenceRange(
    val minimum: Double,
    val maximum: Double,
    val unit: String,
    val warningMargin: Double
) {
    fun contains(value: Double): Boolean = value in minimum..maximum
    fun status(value: Double): M74RangeStatus {
        if (contains(value)) return M74RangeStatus.NORMAL
        val distance = if (value < minimum) minimum - value else value - maximum
        return if (distance <= warningMargin) M74RangeStatus.WARNING else M74RangeStatus.CRITICAL
    }

    private fun format(value: Double, fractional: Boolean): String =
        if (fractional) value.toBigDecimal().setScale(1).toPlainString() else value.toInt().toString()

    fun display(): String {
        // Keep a consistent precision across both ends of a range (e.g. 8.5–11.0).
        val fractional = minimum % 1.0 != 0.0 || maximum % 1.0 != 0.0
        return "${format(minimum, fractional)}–${format(maximum, fractional)} $unit"
    }
}

/** Warm-engine idle reference bands; informational, not OEM calibration limits. */
object M74ReferenceRanges {
    private val ranges = mapOf(
        "VAZ_KWP_RPM" to M74ReferenceRange(800.0, 880.0, "об/мин", 40.0),
        "VAZ_KWP_COOLANT" to M74ReferenceRange(85.0, 102.0, "°C", 5.0),
        "VAZ_KWP_VOLTAGE" to M74ReferenceRange(13.6, 14.4, "В", 0.3),
        "VAZ_KWP_MAF" to M74ReferenceRange(8.5, 11.0, "кг/ч", 0.5),
        "VAZ_KWP_THROTTLE" to M74ReferenceRange(0.0, 0.0, "%", 0.5),
        "VAZ_KWP_IGNITION" to M74ReferenceRange(6.0, 14.0, "° ПКВ", 2.0)
    )

    fun forPid(pid: String): M74ReferenceRange? = ranges[pid.uppercase()]
    fun status(pid: String, value: Double): M74RangeStatus? = forPid(pid)?.status(value)
}
