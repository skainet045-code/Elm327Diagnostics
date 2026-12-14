package com.example.elmdiag.ui.screens

import android.widget.Toast
import android.content.Intent
import androidx.core.content.FileProvider

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.elmdiag.data.RecordedSession
import com.example.elmdiag.data.SessionReport
import com.example.elmdiag.domain.TelemetryEventMarker
import com.example.elmdiag.domain.DiagnosticClipboardFormatter
import com.example.elmdiag.ui.components.TorqmaxChartSeries
import com.example.elmdiag.ui.components.TorqmaxTelemetryChart
import com.example.elmdiag.ui.MainViewModel
import com.example.elmdiag.ui.TerminalLogRow
import com.example.elmdiag.ui.TorqmaxPalette
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun LogScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var exportMessage by remember { mutableStateOf<String?>(null) }
    val copyAdapterLog: () -> Unit = {
        val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val text = state.logs.joinToString("\n") { line ->
            val time = formatter.format(Date(line.timestampMillis))
            val payload = when {
                line.isCommand -> "TX > " + line.text.removePrefix("> ").trim()
                line.text.trimStart().startsWith("<") -> "RX < " + line.text.trim().removePrefix("<").trim()
                else -> "INFO " + line.text
            }
            "$time $payload"
        }
        if (text.isNotBlank()) {
            clipboard.setText(AnnotatedString(text))
            Toast.makeText(context, "Журнал скопирован в буфер обмена", Toast.LENGTH_SHORT).show()
        }
    }
    var pendingCsvContent by remember { mutableStateOf("") }
    var pendingPdfReport by remember { mutableStateOf<SessionReport?>(null) }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) runCatching { context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(pendingCsvContent) } }
            .onFailure { exportMessage = "Ошибка сохранения CSV: ${it.message}" }
    }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val report = pendingPdfReport
        if (uri != null && report != null) runCatching {
            val pdf = android.graphics.pdf.PdfDocument()
            try {
                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK; textSize = 11f }
                val bold = android.graphics.Paint(paint).apply { typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD); textSize = 15f }
                val lines = buildList {
                    add("TORQMAX • ОТЧЁТ ДИАГНОСТИКИ" to true)
                    add("Сеанс #${report.session.id} • ${DateFormat.getDateTimeInstance().format(Date(report.session.startedAtMillis))}" to false)
                    add("Автомобиль: ${report.vehicle?.displayName ?: "не привязан"}" to false)
                    add("VIN: ${report.session.vin ?: "не указан"}" to false)
                    add("Отсчётов: ${report.session.sampleCount}" to false)
                    add("СВОДКА PID" to true)
                    report.metrics.forEach { add("PID ${it.pid}: N=${it.sampleCount}, min=${it.minimum}, avg=${it.average}, max=${it.maximum}" to false) }
                    report.diagnosticSnapshot?.let { snap ->
                        add("ДИАГНОСТИКА" to true)
                        add("DTC: ${snap.dtcCodes.joinToString().ifBlank { "нет в считанных режимах" }}" to false)
                        add(snap.mainConclusion to false)
                        snap.moduleStatuses.forEach { (name, status) -> add("$name: $status" to false) }
                    }
                    add("Создано: ${DateFormat.getDateTimeInstance().format(Date())}" to false)
                    add("Показаны только измеренные значения; отсутствие записи не означает отсутствие неисправности." to false)
                }
                var pageNo = 1
                var page = pdf.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, pageNo).create())
                var y = 48f
                lines.forEach { (line, heading) ->
                    if (y > 790f) { pdf.finishPage(page); pageNo++; page = pdf.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, pageNo).create()); y = 48f }
                    page.canvas.drawText(line.take(105), 40f, y, if (heading) bold else paint)
                    y += if (heading) 28f else 19f
                }
                pdf.finishPage(page)
                context.contentResolver.openOutputStream(uri)?.use { pdf.writeTo(it) } ?: error("Не удалось открыть файл PDF")
            } finally { pdf.close() }
        }.onSuccess { exportMessage = "PDF-отчёт сохранён" }.onFailure { exportMessage = "Ошибка сохранения PDF: ${it.message}" }
    }
    var visibleAdapterLogCount by remember { mutableStateOf(100) }
    var pendingDelete by remember { mutableStateOf<RecordedSession?>(null) }
    var selectedMarker by remember { mutableStateOf<TelemetryEventMarker?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshSavedSessions()
    }
    LaunchedEffect(state.selectedSessionId) {
        selectedMarker = null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TorqmaxPalette.background)
            .testTag("torqmax_session_log"),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 18.dp, top = 14.dp, end = 18.dp, bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                TextButton(onClick = onBack, modifier = Modifier.testTag("session_log_back")) {
                    Text("‹  ГЛАВНАЯ", color = TorqmaxPalette.champagneBright)
                }
                Text(
                    "03  /  DRIVE HISTORY",
                    color = TorqmaxPalette.champagne,
                    fontSize = 10.sp,
                    letterSpacing = 1.4.sp
                )
                Text(
                    "Журнал диагностики",
                    color = TorqmaxPalette.ivory,
                    fontSize = 24.sp
                )
                Text(
                    "Сохранённые сеансы, реальные отсчёты ЭБУ и журнал обмена с адаптером.",
                    color = TorqmaxPalette.muted,
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = if (state.connected) TorqmaxPalette.success.copy(alpha = 0.14f) else TorqmaxPalette.surfaceRaised,
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (state.connected) TorqmaxPalette.success.copy(alpha = 0.55f) else TorqmaxPalette.border
                        )
                    ) {
                        Text(
                            if (state.connected) "АДАПТЕР ONLINE" else "АДАПТЕР OFFLINE",
                            color = if (state.connected) TorqmaxPalette.success else TorqmaxPalette.muted,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(
                        onClick = copyAdapterLog,
                        enabled = state.logs.isNotEmpty(),
                        modifier = Modifier.testTag("copy_all_adapter_log_top")
                    ) {
                        Text("⧉ Скопировать журнал")
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val directory = java.io.File(context.cacheDir, "connection-logs").apply { mkdirs() }
                                val file = java.io.File(directory, "avtoscan-rf-adapter-log.txt")
                                file.writeText(state.logs.joinToString("\n") { "${Date(it.timestampMillis)}  ${it.text}" })
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    putExtra(Intent.EXTRA_SUBJECT, "АВТОСКАН РФ — журнал TX/RX")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Поделиться журналом TX/RX"))
                            }.onFailure { Toast.makeText(context, "Не удалось подготовить TXT: ${it.message}", Toast.LENGTH_LONG).show() }
                        },
                        enabled = state.logs.isNotEmpty()
                    ) {
                        Text("Поделиться .txt")
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("АРХИВ ИЗМЕРЕНИЙ", color = TorqmaxPalette.champagne, fontSize = 10.sp, letterSpacing = 1.2.sp)
                    Text(
                        "${state.savedSessions.size} сохранённых сеансов",
                        color = TorqmaxPalette.ivory,
                        fontSize = 20.sp
                    )
                    Text(
                        "Записи содержат только значения, фактически полученные от ЭБУ.",
                        color = TorqmaxPalette.muted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (state.savedSessions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("session_history_empty"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surfaceRaised),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text("NO RECORDINGS YET", color = TorqmaxPalette.champagne, fontSize = 10.sp, letterSpacing = 1.3.sp)
                        Text("История пока пуста", color = TorqmaxPalette.ivory, fontSize = 20.sp)
                        Text(
                            "Подключите адаптер и включите запись параметров. Завершённые сеансы появятся здесь.",
                            color = TorqmaxPalette.muted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(state.savedSessions, key = { it.id }) { session ->
                SessionCard(
                    session = session,
                    selected = state.selectedSessionId == session.id,
                    onOpen = { viewModel.openSavedSession(session.id) },
                    onExport = {
                        viewModel.exportSessionCsv(session.id) { csv ->
                            pendingCsvContent = csv
                            csvLauncher.launch("torqmax-session-${session.id}.csv")
                            clipboard.setText(AnnotatedString(csv))
                        }
                    },
                    onExportPdf = {
                        viewModel.exportSessionReport(session.id) { report ->
                            pendingPdfReport = report
                            pdfLauncher.launch("torqmax-session-${session.id}.pdf")
                        }
                    },
                    onCompare = { viewModel.compareSavedSessions(session.id) },
                    canCompare = state.selectedSessionId != null && state.selectedSessionId != session.id,
                    onDelete = { pendingDelete = session }
                )
            }
        }


        if (state.comparisonSessionId != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("session_comparison_details"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.35f))
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("СРАВНЕНИЕ СЕАНСОВ", color = TorqmaxPalette.champagne, fontSize = 10.sp)
                        Text("Основной: #${state.selectedSessionId} • сравнение: #${state.comparisonSessionId}", color = TorqmaxPalette.ivory)
                        Text("Отсчётов: ${state.selectedSessionSamples.size} / ${state.comparisonSessionSamples.size}", color = TorqmaxPalette.muted, fontSize = 12.sp)
                        val primary = state.selectedSessionSamples.lastOrNull()?.values.orEmpty()
                        val secondary = state.comparisonSessionSamples.lastOrNull()?.values.orEmpty()
                        (primary.keys intersect secondary.keys).sorted().take(12).forEach { pid ->
                            val a = primary[pid] ?: return@forEach
                            val b = secondary[pid] ?: return@forEach
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("PID $pid", color = TorqmaxPalette.muted, fontSize = 12.sp)
                                Text("%.2f → %.2f (Δ %.2f)".format(b, a, a - b), color = TorqmaxPalette.ivory, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                        TextButton(onClick = viewModel::clearSessionComparison) { Text("Закрыть сравнение") }
                    }
                }
            }
        }

        if (state.selectedSessionId != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("selected_session_details"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text("ОТКРЫТЫЙ СЕАНС", color = TorqmaxPalette.champagne, fontSize = 10.sp, letterSpacing = 1.2.sp)
                        Text("Отсчётов: ${state.selectedSessionSamples.size}", color = TorqmaxPalette.ivory, fontSize = 16.sp)
                        state.selectedSessionSamples.lastOrNull()?.let { sample ->
                            Text(
                                "Последний отсчёт • " + DateFormat.getTimeInstance().format(Date(sample.timestampMillis)),
                                color = TorqmaxPalette.muted,
                                fontSize = 11.sp
                            )
                            sample.values.entries.take(6).forEach { (pid, value) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("PID $pid", color = TorqmaxPalette.muted, fontSize = 12.sp)
                                    Text("%.2f".format(value), color = TorqmaxPalette.champagneBright, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                                }
                            }
                        }
                        if (state.selectedSessionEventMarkers.isNotEmpty()) {
                            HorizontalDivider(color = TorqmaxPalette.border)
                            Text("МЕТКИ СОБЫТИЙ • ${state.selectedSessionEventMarkers.size}", color = TorqmaxPalette.champagne, fontSize = 10.sp)
                            state.selectedSessionEventMarkers.forEach { marker ->
                                TextButton(
                                    onClick = { selectedMarker = marker },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        DateFormat.getTimeInstance().format(Date(marker.timestampMillis)) +
                                            " • " + marker.label,
                                        color = if (selectedMarker == marker) TorqmaxPalette.champagneBright else TorqmaxPalette.ivory,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            selectedMarker?.let { marker ->
                                val nearest = state.selectedSessionSamples.minByOrNull {
                                    abs(it.timestampMillis - marker.timestampMillis)
                                }
                                Text(
                                    "Переход к событию • ${DateFormat.getTimeInstance().format(Date(marker.timestampMillis))}",
                                    color = TorqmaxPalette.champagneBright, fontSize = 11.sp
                                )
                                nearest?.values?.entries?.take(6)?.forEach { (pid, value) ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("PID $pid", color = TorqmaxPalette.muted, fontSize = 11.sp)
                                        Text("%.2f".format(value), color = TorqmaxPalette.ivory, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                        val chartPid = state.selectedSessionSamples.firstOrNull()?.values?.keys?.firstOrNull()
                        if (chartPid != null) {
                            TorqmaxTelemetryChart(
                                chartSeries = listOf(
                                    TorqmaxChartSeries(
                                        chartPid,
                                        state.selectedSessionSamples.mapNotNull { sample ->
                                            sample.values[chartPid]?.let { sample.timestampMillis to it }
                                        }
                                    )
                                ),
                                eventMarkers = state.selectedSessionEventMarkers,
                                chartHeight = 170.dp
                            )
                        }
                        OutlinedButton(onClick = {
                            selectedMarker = null
                            viewModel.closeSavedSession()
                        }) {
                            Text("Закрыть сеанс")
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("session_recording_controls"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface)
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (state.isRecording) "ЗАПИСЬ ТЕЛЕМЕТРИИ АКТИВНА" else "ЗАПИСЬ ДИАГНОСТИЧЕСКОЙ СЕССИИ", color = if (state.isRecording) TorqmaxPalette.success else TorqmaxPalette.champagne, fontSize = 10.sp)
                    Text("Параметры сохраняются локально в историю сессий. События DTC и ручные метки привязываются ко времени.", color = TorqmaxPalette.muted, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.setRecording(!state.isRecording) },
                            enabled = !state.busy && (state.isRecording || state.connected),
                            modifier = Modifier.weight(1f)
                        ) { Text(if (state.isRecording) "Остановить запись" else "Начать запись") }
                        TextButton(
                            onClick = { viewModel.addTelemetryEventMarker() },
                            enabled = state.isRecording && !state.busy,
                            modifier = Modifier.weight(1f)
                        ) { Text("Метка события") }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("ЖУРНАЛ АДАПТЕРА", color = TorqmaxPalette.champagne, fontSize = 11.sp, letterSpacing = 1.2.sp)
                Text("${state.logs.size} событий", color = TorqmaxPalette.muted, fontSize = 11.sp)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val directory = java.io.File(context.cacheDir, "connection-logs").apply { mkdirs() }
                            val file = java.io.File(directory, "torqmax-adapter-log.txt")
                            file.writeText(state.logs.joinToString("\n") { "${Date(it.timestampMillis)}  ${it.text}" })
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_SUBJECT, "TORQMAX — журнал адаптера")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Поделиться журналом адаптера"))
                        }.onFailure { Toast.makeText(context, "Не удалось подготовить TXT: ${it.message}", Toast.LENGTH_LONG).show() }
                    },
                    enabled = state.logs.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) { Text("Поделиться .txt") }
            }
            if (state.logs.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        "Обмен с адаптером пока не выполнялся.",
                        modifier = Modifier.padding(14.dp),
                        color = TorqmaxPalette.muted,
                        fontSize = 12.sp
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().background(TorqmaxPalette.surface, RoundedCornerShape(16.dp)).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                            state.logs.takeLast(visibleAdapterLogCount).asReversed().forEachIndexed { index, line ->
                                TerminalLogRow(line)
                                if (index != minOf(state.logs.size, visibleAdapterLogCount) - 1) {
                                    HorizontalDivider(color = TorqmaxPalette.border)
                                }
                            }
                        }
                    }
                    if (state.logs.size > visibleAdapterLogCount) {
                        TextButton(onClick = { visibleAdapterLogCount += 100 }) {
                            Text("Показать ещё 100 (${state.logs.size - visibleAdapterLogCount} осталось)")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = copyAdapterLog,
                            enabled = state.logs.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("⧉ Скопировать журнал")
                        }
                        TextButton(onClick = viewModel::clearLogs) {
                            Text("Очистить журнал адаптера")
                        }
                    }
                }
            }
        }

        exportMessage?.let { message ->
            item {
                Text(message, color = TorqmaxPalette.success, fontSize = 12.sp)
            }
        }
        item { Spacer(Modifier.height(6.dp)) }
    }

    pendingDelete?.let { session ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Удалить сеанс?") },
            text = { Text("Запись и её отсчёты будут удалены из локального архива.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSavedSession(session.id)
                    pendingDelete = null
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun SessionCard(
    session: RecordedSession,
    selected: Boolean,
    onOpen: () -> Unit,
    onExport: () -> Unit,
    onExportPdf: () -> Unit,
    onCompare: () -> Unit,
    canCompare: Boolean,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("session_card_${session.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) TorqmaxPalette.champagne.copy(alpha = 0.5f) else TorqmaxPalette.border
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                        .format(Date(session.startedAtMillis)),
                    color = TorqmaxPalette.ivory,
                    fontSize = 13.sp
                )
                Surface(
                    color = if (session.endedAtMillis == null) TorqmaxPalette.warning.copy(alpha = 0.14f) else TorqmaxPalette.success.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        if (session.endedAtMillis == null) "ЗАПИСЬ" else "ЗАВЕРШЁН",
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        color = if (session.endedAtMillis == null) TorqmaxPalette.warning else TorqmaxPalette.success,
                        fontSize = 9.sp
                    )
                }
            }
            Text("Отсчётов: ${session.sampleCount}", color = TorqmaxPalette.champagneBright, fontSize = 14.sp)
            Text(
                session.vin?.takeIf { it.isNotBlank() }?.let { "VIN  $it" } ?: "VIN не указан",
                color = TorqmaxPalette.muted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Button(onClick = onOpen) { Text(if (selected) "Открыт" else "Открыть") }
                TextButton(onClick = onExport) { Text("CSV") }
                TextButton(onClick = onExportPdf) { Text("PDF") }
                if (canCompare) TextButton(onClick = onCompare) { Text("Сравнить") }
                TextButton(onClick = onDelete) { Text("Удалить") }
            }
        }
    }
}
