package com.example.elmdiag.data

/** Stable, spreadsheet-friendly CSV export for recorded ECU samples. */
object SessionCsvExporter {
    fun toCsv(samples: List<SessionSample>, dataSource: String = "REAL_ECU"): String {
        val safeSource = dataSource.takeIf { it == "DEMO_SIMULATION" } ?: "REAL_ECU"
        val pids = samples.flatMap { it.values.keys }.distinct().sorted()
        return buildString {
            append("# АВТОСКАН РФ — Диагностика ВАЗ / ГАЗ / УАЗ\n")
            append("# source=$safeSource\n")
            append((listOf("timestamp_epoch_ms") + pids.map { "PID_" + it }).joinToString(",") { escape(it) })
            append('\n')
            samples.forEach { sample ->
                val fields = listOf(sample.timestampMillis.toString()) + pids.map { pid ->
                    sample.values[pid]?.takeIf { it.isFinite() }?.let { String.format(java.util.Locale.US, "%.2f", it) }.orEmpty()
                }
                append(fields.joinToString(",") { escape(it) })
                append('\n')
            }
        }
    }

    private fun escape(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + value.replace("\"", "\"\"") + "\"" else value
}
