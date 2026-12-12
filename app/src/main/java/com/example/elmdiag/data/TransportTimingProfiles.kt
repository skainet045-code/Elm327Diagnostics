package com.example.elmdiag.data

/** Independent polling cadences for dashboard, background and user-defined telemetry groups. */
enum class PollingRateProfile(
    val title: String,
    val priorityIntervalMillis: Long,
    val backgroundIntervalMillis: Long,
    val customIntervalMillis: Long
) {
    /** Preserves the existing behavior: every group is eligible on every completed cycle. */
    RESPONSIVE("Максимум", 0L, 0L, 0L),
    BALANCED("Баланс", 250L, 1_000L, 2_000L),
    ECONOMY("Эконом", 750L, 3_000L, 5_000L)
}

/** Command-response deadline shared by Wi-Fi, Bluetooth Classic, BLE and USB transports. */
enum class AdapterTimeoutProfile(
    val title: String,
    val responseTimeoutMillis: Int
) {
    QUICK("5 сек", 5_000),
    STANDARD("8 сек", 8_000),
    PATIENT("15 сек", 15_000)
}

internal fun isPollingGroupDue(
    nowMillis: Long,
    lastPollMillis: Long?,
    intervalMillis: Long
): Boolean {
    if (lastPollMillis == null || intervalMillis <= 0L) return true
    if (nowMillis < lastPollMillis) return false
    return nowMillis - lastPollMillis >= intervalMillis
}
