package com.example.elmdiag.data

data class SessionMetric(
    val pid: String,
    val sampleCount: Int,
    val minimum: Double,
    val average: Double,
    val maximum: Double
)

data class SessionReport(
    val session: RecordedSession,
    val vehicle: VehicleProfile?,
    val metrics: List<SessionMetric>
)

/** Builds a factual report summary from persisted ECU samples; no missing values are synthesized. */
object SessionReportExporter {
    fun build(
        session: RecordedSession,
        vehicle: VehicleProfile?,
        samples: List<SessionSample>
    ): SessionReport {
        val pids = samples.flatMap { it.values.keys }.distinct().sorted()
        val metrics = pids.mapNotNull { pid ->
            val values = samples.mapNotNull { it.values[pid] }
            if (values.isEmpty()) null else SessionMetric(
                pid = pid,
                sampleCount = values.size,
                minimum = values.minOrNull() ?: return@mapNotNull null,
                average = values.average(),
                maximum = values.maxOrNull() ?: return@mapNotNull null
            )
        }
        return SessionReport(session, vehicle, metrics)
    }
}
