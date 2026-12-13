package com.example.elmdiag.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.elmdiag.data.RecordedSession
import com.example.elmdiag.ui.MainViewModel
import com.example.elmdiag.ui.TerminalLogRow
import com.example.elmdiag.ui.TorqmaxPalette
import java.text.DateFormat
import java.util.Date

@Composable
fun LogScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<RecordedSession?>(null) }
    var customerSession by remember { mutableStateOf<RecordedSession?>(null) }
    var customerPlate by remember { mutableStateOf("") }
    var customerContact by remember { mutableStateOf("") }
    var customerComplaint by remember { mutableStateOf("") }
    var exportMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshSavedSessions()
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
                    onCustomerClick = {
                        customerSession = session
                        customerPlate = session.licensePlate.orEmpty()
                        customerContact = session.customerContact.orEmpty()
                        customerComplaint = session.customerComplaint.orEmpty()
                    },
                    onExportPdf = {
                        viewModel.exportSessionReport(session.id) { report ->
                            runCatching {
                                com.example.elmdiag.data.ReportFileSharer.shareBytes(
                                    context = context,
                                    fileName = "torqmax-session-${session.id}.pdf",
                                    mimeType = "application/pdf",
                                    content = com.example.elmdiag.data.SessionPdfExporter.toPdf(report)
                                )
                            }.onSuccess {
                                exportMessage = "PDF подготовлен для отправки"
                            }.onFailure { error ->
                                exportMessage = "Ошибка PDF: ${error.message}"
                            }
                        }
                    },
                    onExport = {
                        viewModel.exportSessionCsv(session.id) { csv ->
                            runCatching {
                                com.example.elmdiag.data.ReportFileSharer.shareBytes(
                                    context = context,
                                    fileName = "torqmax-session-${session.id}.csv",
                                    mimeType = "text/csv",
                                    content = csv.toByteArray(Charsets.UTF_8)
                                )
                            }.onSuccess {
                                exportMessage = "CSV подготовлен для отправки"
                            }.onFailure { error ->
                                exportMessage = "Ошибка экспорта CSV: ${error.message}"
                            }
                        }
                    },
                    onDelete = { pendingDelete = session }
                )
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
                        OutlinedButton(onClick = viewModel::closeSavedSession) {
                            Text("Закрыть сеанс")
                        }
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
                    state.logs.takeLast(20).asReversed().forEachIndexed { index, line ->
                        TerminalLogRow(line)
                        if (index != minOf(state.logs.size, 20) - 1) {
                            HorizontalDivider(color = TorqmaxPalette.border)
                        }
                    }
                    TextButton(onClick = viewModel::clearLogs) {
                        Text("Очистить журнал адаптера")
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

    customerSession?.let { session ->
        AlertDialog(
            onDismissRequest = { customerSession = null },
            title = { Text("Карточка клиента • сеанс №${session.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = customerPlate, onValueChange = { customerPlate = it }, label = { Text("Госномер авто") }, singleLine = true)
                    OutlinedTextField(value = customerContact, onValueChange = { customerContact = it }, label = { Text("Имя / контакт клиента") }, singleLine = true)
                    OutlinedTextField(value = customerComplaint, onValueChange = { customerComplaint = it }, label = { Text("Жалоба при обращении") }, minLines = 2)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateSessionCustomerCard(
                        session.id,
                        com.example.elmdiag.data.SessionCustomerCard(customerPlate, customerContact, customerComplaint)
                    )
                    customerSession = null
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { customerSession = null }) { Text("Отмена") } }
        )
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
    onCustomerClick: () -> Unit,
    onExport: () -> Unit,
    onExportPdf: () -> Unit,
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
                TextButton(onClick = onCustomerClick) { Text("Клиент") }
                TextButton(onClick = onExport) { Text("CSV") }
                TextButton(onClick = onExportPdf) { Text("PDF") }
                TextButton(onClick = onDelete) { Text("Удалить") }
            }
        }
    }
}
