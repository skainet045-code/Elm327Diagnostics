package com.example.elmdiag.ui

internal enum class TelemetryFreshness {
    FRESH,
    STALE,
    UNKNOWN
}

internal fun telemetryFreshness(
    updatedAtMillis: Long?,
    nowMillis: Long,
    staleAfterMillis: Long = 5_000L
): TelemetryFreshness {
    if (updatedAtMillis == null || updatedAtMillis <= 0L) return TelemetryFreshness.UNKNOWN
    if (nowMillis < updatedAtMillis) return TelemetryFreshness.UNKNOWN
    return if (nowMillis - updatedAtMillis > staleAfterMillis) {
        TelemetryFreshness.STALE
    } else {
        TelemetryFreshness.FRESH
    }
}
