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

data class SessionDiagnosticSnapshot(
    val vin: String?, val ecuPartNumber: String?, val ecuSoftwareVersion: String?, val calibrationDate: String?,
    val dtcCodes: List<String>, val mainConclusion: String, val moduleStatuses: Map<String, String>, val capturedAtMillis: Long
)

data class ReportBranding(
    val serviceName: String = "",
    val diagnosticianName: String = ""
)

data class SessionReport(
    val session: RecordedSession, val vehicle: VehicleProfile?, val metrics: List<SessionMetric>,
    val diagnosticSnapshot: SessionDiagnosticSnapshot? = null,
    val branding: ReportBranding = ReportBranding()
)

/** Builds a factual report summary from persisted ECU samples; no missing values are synthesized. */
object SessionReportExporter {
    fun build(
        session: RecordedSession,
        vehicle: VehicleProfile?,
        samples: List<SessionSample>, diagnosticSnapshot: SessionDiagnosticSnapshot? = null,
        branding: ReportBranding = ReportBranding()
    ): SessionReport = SessionReport(session, vehicle, SessionAnalyzer.analyze(samples), diagnosticSnapshot, branding)
}
