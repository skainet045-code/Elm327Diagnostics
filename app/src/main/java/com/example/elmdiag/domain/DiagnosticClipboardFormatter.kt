package com.example.elmdiag.domain

data class DiagnosticClipboardCode(
    val mode: Int,
    val code: String,
    val description: String
)

/** Stable, testable plain-text formatting shared by copy and share actions. */
object DiagnosticClipboardFormatter {
    fun formatErrorReport(
        profileName: String,
        adapterOnline: Boolean,
        modesRead: Set<Int>,
        codes: List<DiagnosticClipboardCode>,
        freezeFrameLines: List<String> = emptyList(),
        vin: String? = null,
        ecuPassport: String? = null,
        generatedAtMillis: Long
    ): String = buildString {
        appendLine("АВТОСКАН РФ — ОТЧЁТ ОШИБОК")
        appendLine("Профиль ЭБУ: $profileName")
        appendLine("Статус адаптера: ${if (adapterOnline) "ONLINE" else "OFFLINE"}")
        appendLine("Прочитанные режимы DTC: ${modesRead.sorted().joinToString().ifBlank { "нет подтверждённых режимов" }}")
        if (codes.isEmpty()) appendLine("Коды ошибок: не получены / отсутствуют в прочитанных режимах")
        codes.sortedWith(compareBy<DiagnosticClipboardCode> { it.mode }.thenBy { it.code }).forEach {
            appendLine("Mode ${it.mode.toString(16).uppercase().padStart(2, '0')} • ${it.code} • ${it.description.ifBlank { "расшифровка отсутствует" }}")
        }
        if (freezeFrameLines.isNotEmpty()) {
            appendLine("СТОП-КАДР")
            freezeFrameLines.forEach { appendLine(it) }
        }
        ecuPassport?.takeIf { it.isNotBlank() }?.let { appendLine("Паспорт KWP: $it") }
        vin?.takeIf { it.isNotBlank() }?.let { appendLine("VIN: $it") }
        appendLine("Создано (Unix ms): $generatedAtMillis")
    }

    fun formatTimestampedLog(entries: List<Pair<Long, String>>): String =
        entries.joinToString("\n") { (timestamp, line) -> "$timestamp  $line" }
}
