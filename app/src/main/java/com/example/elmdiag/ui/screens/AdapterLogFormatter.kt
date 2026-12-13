package com.example.elmdiag.ui.screens

import com.example.elmdiag.ui.TerminalLine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exports the complete in-memory adapter log, not only the currently visible LazyColumn window.
 * Entries retain their original chronological order and raw message text.
 */
internal fun formatAdapterLogExport(lines: List<TerminalLine>): String {
    if (lines.isEmpty()) return ""
    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return lines.joinToString(separator = "\n") { line ->
        val (direction, message) = when {
            line.isCommand || line.text.startsWith(">") ->
                "TX >" to line.text.removePrefix(">").trimStart()
            line.text.startsWith("<") ->
                "RX <" to line.text.removePrefix("<").trimStart()
            else -> "LOG" to line.text
        }
        "${timeFormat.format(Date(line.timestampMillis))}  $direction  $message"
    }
}
