package com.example.elmdiag.data

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.ByteArrayOutputStream
import java.text.DateFormat
import java.util.Date

/** Creates a compact PDF exclusively from values stored in the selected diagnostic session. */
object SessionPdfExporter {
    fun toPdf(report: SessionReport): ByteArray {
        val session = report.session
        val lines = buildList {
            add("TORQMAX • ОТЧЁТ ДИАГНОСТИКИ" to true)
            add("Сеанс №${session.id}" to false)
            add("Начало: ${DateFormat.getDateTimeInstance().format(Date(session.startedAtMillis))}" to false)
            add("Окончание: ${session.endedAtMillis?.let { DateFormat.getDateTimeInstance().format(Date(it)) } ?: "Сеанс не завершён"}" to false)
            add("Автомобиль: ${report.vehicle?.displayName ?: "не привязан"}" to false)
            add("Госномер: ${session.licensePlate?.takeIf { it.isNotBlank() } ?: "не указан"}" to false)
            add("Клиент: ${session.customerContact?.takeIf { it.isNotBlank() } ?: "не указан"}" to false)
            add("Жалоба: ${session.customerComplaint?.takeIf { it.isNotBlank() } ?: "не указана"}" to false)
            add("Сервис: ${report.branding.serviceName.ifBlank { "не указан" }}" to false)
            add("Диагност: ${report.branding.diagnosticianName.ifBlank { "не указан" }}" to false)
            add("VIN: ${session.vin ?: "не указан"}" to false)
            add("Отсчётов: ${session.sampleCount}" to false)
            report.diagnosticSnapshot?.let { snapshot ->
                add("" to false)
                add("СНИМОК ДИАГНОСТИКИ" to true)
                add("Номер ЭБУ: ${snapshot.ecuPartNumber ?: "не получен"}" to false)
                add("Версия ПО: ${snapshot.ecuSoftwareVersion ?: "не получена"}" to false)
                add("DTC: ${snapshot.dtcCodes.ifEmpty { listOf("не зарегистрированы в считанном списке") }.joinToString()}" to false)
                snapshot.moduleStatuses.forEach { (name, status) -> add("$name: $status" to false) }
                add("Вывод: ${snapshot.mainConclusion}" to false)
            }
            add("" to false)
            add("СВОДКА ПАРАМЕТРОВ" to true)
            if (report.metrics.isEmpty()) add("В сеансе нет корректных отсчётов." to false)
            report.metrics.forEach { metric ->
                add("PID ${metric.pid} • N=${metric.sampleCount} • MIN=${"%.2f".format(metric.minimum)} • AVG=${"%.2f".format(metric.average)} • MAX=${"%.2f".format(metric.maximum)}" to false)
            }
            add("" to false)
            add("Отчёт содержит только данные, сохранённые приложением в этом сеансе. Отсутствующие параметры не синтезируются." to false)
        }
        val document = PdfDocument()
        try {
            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
            var y = 52f
            fun nextPage() {
                document.finishPage(page)
                pageNumber += 1
                page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
                y = 52f
            }
            lines.forEach { (line, heading) ->
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.BLACK
                    textSize = if (heading) 16f else 10.5f
                    typeface = Typeface.create("sans-serif", if (heading) Typeface.BOLD else Typeface.NORMAL)
                }
                val wrapped = if (line.isBlank()) listOf("") else buildList {
                    var current = ""
                    line.split(Regex("\\s+")).forEach { word ->
                        val candidate = if (current.isEmpty()) word else "$current $word"
                        if (current.isNotEmpty() && paint.measureText(candidate) > 515f) {
                            add(current)
                            current = word
                        } else current = candidate
                    }
                    if (current.isNotEmpty()) add(current)
                }
                wrapped.forEach { text ->
                    val height = if (heading) 28f else 17f
                    if (y + height > 790f) nextPage()
                    if (text.isNotEmpty()) page.canvas.drawText(text, 40f, y, paint)
                    y += height
                }
            }
            document.finishPage(page)
            return ByteArrayOutputStream().use { output ->
                document.writeTo(output)
                output.toByteArray()
            }
        } finally {
            document.close()
        }
    }
}
