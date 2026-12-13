package com.example.elmdiag.data

/** Stable, spreadsheet-friendly CSV export for recorded ECU samples. */
object SessionCsvExporter {
    fun toCsv(samples: List<SessionSample>, dataSource: String = "REAL_ECU"): String {
        val safeSource = dataSource.takeIf { it == "DEMO_SIMULATION" } ?: "REAL_ECU"
        val pids = samples.flatMap { it.values.keys }.distinct().sorted()
        return buildString {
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

    /** CSV export for a saved diagnostic-only journal entry (no fabricated PID samples). */
    fun toDiagnosticCsv(snapshot: SessionDiagnosticSnapshot): String = buildString {
        append("# source=DIAGNOSTIC_ONLY\\n")
        val header = listOf(
            "record_type", "captured_at_epoch_ms", "vin", "ecu_part_number",
            "ecu_software_version", "dtc_code", "conclusion", "module", "status"
        )
        append(header.joinToString(",") { escape(it) })
        append('\\n')
        val common = listOf(
            snapshot.capturedAtMillis.toString(),
            snapshot.vin.orEmpty(),
            snapshot.ecuPartNumber.orEmpty(),
            snapshot.ecuSoftwareVersion.orEmpty()
        )
        val records = if (snapshot.dtcCodes.isEmpty()) listOf("") else snapshot.dtcCodes
        records.forEach { code ->
            val fields = listOf("diagnostic") + common + listOf(code, snapshot.mainConclusion, "", "")
            append(fields.joinToString(",") { escape(it) })
            append('\\n')
        }
        snapshot.moduleStatuses.forEach { (module, status) ->
            val fields = listOf("module_status") + common + listOf("", snapshot.mainConclusion, module, status)
            append(fields.joinToString(",") { escape(it) })
            append('\\n')
        }
    }

    private fun escape(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + value.replace("\"", "\"\"") + "\"" else value
}
