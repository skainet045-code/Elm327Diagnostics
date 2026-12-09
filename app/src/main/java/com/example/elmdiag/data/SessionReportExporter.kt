package com.example.elmdiag.data

data class SessionMetric(
    val pid: String,
    val sampleCount: Int,
    val minimum: Double,
    val average: Double,
    val maximum: Double,
    val first: Double = minimum,
    val last: Double = maximum,
    val change: Double = last - first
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
    ): SessionReport = SessionReport(session, vehicle, SessionAnalyzer.analyze(samples))
}
