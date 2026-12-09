package com.example.elmdiag.data

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.ByteArrayOutputStream
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import com.example.elmdiag.domain.PidDefinition

data class SessionMetricSummary(
    val pid: String,
    val name: String,
    val unit: String,
    val count: Int,
    val minimum: Double,
    val maximum: Double,
    val average: Double,
    val latest: Double
)

/** Deterministic aggregation of recorded ECU samples for reports and comparisons. */
object SessionReportSummary {
    fun from(samples: List<SessionSample>, definitions: List<PidDefinition> = emptyList()): List<SessionMetricSummary> {
        val pids = samples.flatMap { it.values.keys }.distinct().sorted()
        return pids.mapNotNull { pid ->
            val values = samples.mapNotNull { it.values[pid] }.filter { it.isFinite() }
            if (values.isEmpty()) null else {
                val definition = definitions.firstOrNull { it.pid.equals(pid, ignoreCase = true) }
                SessionMetricSummary(
                pid = pid,
                name = definition?.name ?: "PID $pid",
                unit = definition?.unit.orEmpty(),
                count = values.size,
                minimum = values.minOrNull() ?: return@mapNotNull null,
                maximum = values.maxOrNull() ?: return@mapNotNull null,
                average = values.average(),
                latest = values.last()
            )
            }
        }
    }
}

/** Creates a printable, multi-page PDF report from actual recorded ECU samples. */
object SessionPdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val LEFT = 42f
    private const val BOTTOM = 790f

    fun create(session: RecordedSession, samples: List<SessionSample>, vehicle: VehicleProfile? = null, definitions: List<PidDefinition> = emptyList()): ByteArray {
        val document = PdfDocument()
        val output = ByteArrayOutputStream()
        var pageNumber = 0
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, ++pageNumber).create())
        var y = 52f
        var canvas = page.canvas
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(20, 35, 45)
            textSize = 21f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(20, 35, 45)
            textSize = 13f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(45, 58, 68)
            textSize = 10.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(100, 115, 125)
            textSize = 9f
        }
        fun nextPage() {
            document.finishPage(page)
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, ++pageNumber).create())
            canvas = page.canvas
            y = 52f
        }
        fun write(text: String, paint: Paint = bodyPaint, spacing: Float = 18f) {
            if (y > BOTTOM) nextPage()
            canvas.drawText(text.take(100), LEFT, y, paint)
            y += spacing
        }
        fun section(text: String) {
            y += 8f
            write(text, headingPaint, 22f)
        }

        write("ELM327 DIAGNOSTIC REPORT", titlePaint, 32f)
        write("Session #${session.id}", headingPaint)
        write("Vehicle: ${vehicle?.displayName ?: "Not linked"}")
        write("Vehicle VIN: ${session.vin ?: "Not available"}")
        write("Started: ${DateFormat.getDateTimeInstance().format(Date(session.startedAtMillis))}")
        val ended = session.endedAtMillis
        write("Finished: ${ended?.let { DateFormat.getDateTimeInstance().format(Date(it)) } ?: "Session still open"}")
        val duration = max(0L, (ended ?: samples.lastOrNull()?.timestampMillis ?: session.startedAtMillis) - session.startedAtMillis)
        write("Duration: ${duration / 60_000} min • Samples: ${samples.size}")
        section("RECORDED SENSOR SUMMARY")
        write("PID       Samples       Minimum       Average       Maximum       Latest", headingPaint, 20f)
        val metrics = SessionReportSummary.from(samples, definitions)
        if (metrics.isEmpty()) write("No valid sensor samples were recorded.")
        metrics.forEach { metric ->
            write("${metric.pid} • ${metric.name} ${if (metric.unit.isBlank()) "" else "(${metric.unit})"}", headingPaint, 17f)
            val row = String.format(Locale.US, "N=%d   MIN=%.3f   AVG=%.3f   MAX=%.3f   LAST=%.3f",
                metric.count, metric.minimum, metric.average, metric.maximum, metric.latest)
            write(row, bodyPaint, 17f)
        }
        section("DATA AND COMPATIBILITY NOTES")
        write("Values are readings returned by the connected ECU and parsed by generic OBD-II PID definitions.")
        write("Availability, accuracy, units and update rates depend on the vehicle ECU and diagnostic adapter.")
        write("This report is not an OEM health certificate and does not replace professional inspection.")
        write("Generated locally on device: ${DateFormat.getDateTimeInstance().format(Date(System.currentTimeMillis()))}", mutedPaint)
        document.finishPage(page)
        document.writeTo(output)
        document.close()
        return output.toByteArray()
    }
}
