package com.example.elmdiag.data

/** Stable, spreadsheet-friendly CSV export for recorded ECU samples. */
object SessionCsvExporter {
    fun toCsv(samples: List<SessionSample>): String {
        val pids = samples.flatMap { it.values.keys }.distinct().sorted()
        return buildString {
            append((listOf("timestamp_epoch_ms") + pids.map { "PID_" + it }).joinToString(",") { escape(it) })
            append('\n')
            samples.forEach { sample ->
                val fields = listOf(sample.timestampMillis.toString()) + pids.map { sample.values[it]?.toString().orEmpty() }
                append(fields.joinToString(",") { escape(it) })
                append('\n')
            }
        }
    }

    private fun escape(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + value.replace("\"", "\"\"") + "\"" else value
}
