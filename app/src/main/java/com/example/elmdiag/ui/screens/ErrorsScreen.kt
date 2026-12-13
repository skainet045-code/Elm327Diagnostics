package com.example.elmdiag.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.elmdiag.domain.DiagnosticOperatingPoint
import com.example.elmdiag.domain.DiagnosticRuleEngine
import com.example.elmdiag.domain.DiagnosticRuleInput
import com.example.elmdiag.ui.MainViewModel
import com.example.elmdiag.data.VehicleReferenceCatalog
import com.example.elmdiag.ui.theme.AccentBlue
import com.example.elmdiag.ui.theme.AppBackground
import com.example.elmdiag.ui.theme.CardBorder
import com.example.elmdiag.ui.theme.CardSurface
import com.example.elmdiag.ui.theme.PrimaryText
import com.example.elmdiag.ui.theme.SecondaryText
import com.example.elmdiag.ui.theme.StatusError
import com.example.elmdiag.ui.theme.StatusSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ErrorsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val referenceContext = LocalContext.current
    val activeVehicle = state.savedVehicles.firstOrNull { it.id == state.activeVehicleId }
    val brandDtcByCode = remember(referenceContext, activeVehicle?.make) {
        activeVehicle?.make?.let { make ->
            runCatching { VehicleReferenceCatalog(referenceContext).loadDtc(make).associateBy { it.code } }
                .getOrDefault(emptyMap())
        }.orEmpty()
    }
    var showClearConfirmation by remember { mutableStateOf(false) }
    val currentLocale = LocalLocale.current.platformLocale
    val hasReadDtc = state.troubleCodeModesRead.isNotEmpty()
    val hasCompletedScan = state.healthScanCompletedAtMillis != null
    val hasVerifiedResult = hasReadDtc || hasCompletedScan
    val hasErrors = state.troubleCodes.isNotEmpty()
    val analysisNow = System.currentTimeMillis()
    val freshReadings = state.readings.filter { (pid, _) ->
        val updatedAt = state.readingUpdatedAtMillis[pid] ?: 0L
        updatedAt > 0L && analysisNow - updatedAt in 0L..15_000L
    }
    val currentRpm = freshReadings["0C"]?.value
    val currentIdlePoint = currentRpm?.takeIf { it in 400.0..1_200.0 }?.let {
        DiagnosticOperatingPoint(readings = freshReadings, rpm = it)
    }
    val diagnosticInsights = DiagnosticRuleEngine.analyze(
        DiagnosticRuleInput(troubleCodes = state.troubleCodes, idle = currentIdlePoint)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = PrimaryText)
            }
            Text(
                "Ошибки",
                color = PrimaryText,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { viewModel.runHealthCheck() },
                enabled = state.connected && !state.busy
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Проверить ошибки", tint = AccentBlue)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (hasVerifiedResult && !hasErrors) VerifiedNoErrorsCard()
                    else if (hasErrors) ErrorSummaryCard(count = state.troubleCodes.size)
                    else NotCheckedCard(connected = state.connected, busy = state.busy)
                    if (hasErrors) {
                        Button(
                            onClick = { showClearConfirmation = true },
                            enabled = state.connected && !state.busy,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("Очистить ошибки") }
                    }
                }
            }

            if (diagnosticInsights.isNotEmpty()) {
                item {
                    DiagnosticInsightsCard(insights = diagnosticInsights)
                }
            }

            state.freezeFrame?.let { freezeFrame ->
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "СТОП-КАДР • MODE 02",
                                color = SecondaryText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp
                            )
                            freezeFrame.triggerCode?.let { trigger ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Триггерный DTC", color = SecondaryText, fontSize = 12.sp)
                                    Spacer(Modifier.weight(1f))
                                    Text(trigger.code, color = StatusError, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                if (trigger.description.isNotBlank()) {
                                    Text(trigger.description, color = SecondaryText, fontSize = 12.sp)
                                }
                            }
                            if (freezeFrame.readings.isEmpty()) {
                                Text(
                                    "ЭБУ вернул запись стоп-кадра без декодированных параметров.",
                                    color = SecondaryText,
                                    fontSize = 13.sp
                                )
                            } else {
                                freezeFrame.readings.forEach { reading ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(reading.name, color = PrimaryText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                            Text("PID ${reading.pid}", color = SecondaryText, fontSize = 10.sp)
                                        }
                                        Text(
                                            "${String.format(currentLocale, "%.2f", reading.value)} ${reading.unit}".trim(),
                                            color = PrimaryText,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "ТЕСТЫ ВНУТРЕННИХ МОНИТОРОВ • MODE 06",
                                    color = SecondaryText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    "ПАМЯТЬ ОШИБОК",
                                    color = PrimaryText,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            TextButton(
                                onClick = { viewModel.readMode06() },
                                enabled = state.connected && !state.busy
                            ) {
                                Text("Считать")
                            }
                        }
                        if (state.mode06Results.isEmpty()) {
                            Text(
                                "Не считано — доступность тестов зависит от ЭБУ.",
                                color = SecondaryText,
                                fontSize = 12.sp
                            )
                        } else {
                            Text(
                                "Сырые стандартизированные значения; единицы и масштабирование не предполагаются без проверенного профиля ЭБУ.",
                                color = SecondaryText,
                                fontSize = 11.sp
                            )
                            state.mode06Results.forEach { result ->
                                Column(
                                    modifier = Modifier.fillMaxWidth()
                                        .background(AppBackground, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Монитор ${result.monitorId.toString(16).uppercase().padStart(2, '0')} • тест ${result.testId.toString(16).uppercase().padStart(2, '0')}",
                                            color = PrimaryText,
                                            fontSize = 12.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            if (result.passed) "В НОРМЕ" else "ВНЕ ДИАПАЗОНА",
                                            color = if (result.passed) StatusSuccess else StatusError,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Text(
                                        "Значение: ${result.measuredValue} • Диапазон: ${result.minimumLimit}–${result.maximumLimit} • UASID: ${result.unitAndScalingId.toString(16).uppercase().padStart(2, '0')}",
                                        color = SecondaryText,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (hasErrors) {
                item {
                    Text(
                        "НАЙДЕННЫЕ КОДЫ",
                        color = SecondaryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }
                val groupedCodes = state.troubleCodes.groupBy { code ->
                    when {
                        code.code.startsWith("C") -> "ABS / тормозная система"
                        code.code.startsWith("B") -> "Подушки и кузовная электроника"
                        code.code.startsWith("P07") -> "АКПП / трансмиссия"
                        code.code.startsWith("P") -> "Двигатель"
                        else -> "Сеть и другие системы"
                    }
                }
                groupedCodes.forEach { (groupName, codes) ->
                    item(key = "dtc-group-$groupName") {
                        Text(groupName.uppercase(), color = SecondaryText, fontSize = 11.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp,
                            modifier = Modifier.padding(top = 4.dp))
                    }
                    items(codes, key = { "${it.mode}-${it.code}" }) { troubleCode ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CardSurface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusError)
                                    Text(troubleCode.code, color = PrimaryText, fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(start = 10.dp).weight(1f))
                                    Text("Режим ${troubleCode.mode}", color = SecondaryText, fontSize = 11.sp)
                                }
                                val brandEntry = brandDtcByCode[troubleCode.code.uppercase(Locale.ROOT)]
                                val resolvedDescription = brandEntry?.let { entry ->
                                    buildString {
                                        append(entry.title)
                                        if (entry.explanation.isNotBlank()) append(". ").append(entry.explanation)
                                        if (entry.causes.isNotBlank()) append(" Возможные причины: ").append(entry.causes)
                                        if (entry.checks.isNotBlank()) append(" Проверить: ").append(entry.checks)
                                    }
                                } ?: troubleCode.description
                                if (resolvedDescription.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(resolvedDescription, color = SecondaryText, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardSurface, RoundedCornerShape(14.dp))
                        .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Text("Последняя проверка", color = SecondaryText, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        state.healthScanCompletedAtMillis?.let(::formatCheckTime)
                            ?: if (hasReadDtc) "Коды считаны; время комплексной проверки не зафиксировано"
                            else "Проверка ещё не выполнялась",
                        color = PrimaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (state.healthScanMessage.isNotBlank() && hasCompletedScan) {
                        Spacer(Modifier.height(6.dp))
                        Text(state.healthScanMessage, color = SecondaryText, fontSize = 12.sp)
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { viewModel.runHealthCheck() },
                    enabled = state.connected && !state.busy,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Text(
                        if (state.busy) "Проверка выполняется…" else "Запустить проверку",
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }
    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("Очистить память ошибок?") },
            text = { Text("ЭБУ получит стандартную команду OBD-II Mode 04. Она может удалить сохранённые и ожидающие DTC, стоп-кадр и данные готовности мониторов. Постоянные DTC не удаляются этой командой. После подтверждения приложение повторно опросит ЭБУ.") },
            confirmButton = {
                TextButton(onClick = {
                    showClearConfirmation = false
                    viewModel.clearStoredAndPendingCodes()
                }, enabled = state.connected && !state.busy) {
                    Text("Подтвердить сброс", color = StatusError)
                }
            },
            dismissButton = { TextButton(onClick = { showClearConfirmation = false }) { Text("Отмена") } }
        )
    }

}

@Composable
private fun DiagnosticInsightsCard(
    insights: List<com.example.elmdiag.domain.DiagnosticRuleInsight>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                "ЭКСПЕРТНЫЙ АНАЛИЗ • ЛОКАЛЬНЫЕ ПРАВИЛА",
                color = AccentBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            )
            insights.forEachIndexed { index, insight ->
                if (index > 0) {
                    androidx.compose.material3.HorizontalDivider(color = CardBorder)
                }
                Text(insight.title, color = PrimaryText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Оценка совпадения признаков: ${insight.confidencePercent}% • не является вероятностью отказа",
                    color = SecondaryText,
                    fontSize = 11.sp
                )
                Text(insight.likelyCause, color = PrimaryText, fontSize = 13.sp)
                if (insight.evidence.isNotEmpty()) {
                    Text("ДАННЫЕ", color = SecondaryText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    insight.evidence.forEach { Text("• $it", color = SecondaryText, fontSize = 12.sp) }
                }
                Text("ЧТО ПРОВЕРИТЬ", color = SecondaryText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                insight.recommendedChecks.forEachIndexed { checkIndex, check ->
                    Text("${checkIndex + 1}. $check", color = PrimaryText, fontSize = 12.sp)
                }
                Text(
                    "Коды: ${insight.relatedCodes.joinToString()}",
                    color = SecondaryText,
                    fontSize = 11.sp
                )
            }
            Text(
                "Анализ использует только свежие показания. Для сравнения ХХ и нагрузки нужна запись обоих режимов; гипотеза требует проверки измерениями.",
                color = SecondaryText,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun VerifiedNoErrorsCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardSurface, RoundedCornerShape(20.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 20.dp, vertical = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .background(Color(0x2222DD88), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StatusSuccess, modifier = Modifier.size(48.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text("Коды не найдены", color = PrimaryText, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Text("В успешно опрошенных режимах DTC коды неисправностей не получены. Это не подтверждает отсутствие ошибок во всех системах автомобиля.", color = SecondaryText, fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))
        Text("ОПРОШЕННЫЕ РЕЖИМЫ БЕЗ КОДОВ", color = StatusSuccess, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
    }
}

@Composable
private fun ErrorSummaryCard(count: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardSurface, RoundedCornerShape(20.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusError, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(12.dp))
        Text("Обнаружены ошибки", color = PrimaryText, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text("Кодов неисправностей: $count", color = StatusError, fontSize = 14.sp)
    }
}

@Composable
private fun NotCheckedCard(connected: Boolean, busy: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardSurface, RoundedCornerShape(20.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.Warning, contentDescription = null, tint = SecondaryText, modifier = Modifier.size(42.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            if (busy) "Проверка выполняется" else "Проверка ещё не проводилась",
            color = PrimaryText,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(7.dp))
        Text(
            if (!connected) "Подключите адаптер ELM327 для чтения кодов ЭБУ."
            else "Пустой список кодов не означает отсутствие ошибок, пока ЭБУ не был опрошен.",
            color = SecondaryText,
            fontSize = 13.sp
        )
    }
}

private fun formatCheckTime(timestampMillis: Long): String =
    SimpleDateFormat("dd.MM.yyyy • HH:mm", Locale.getDefault()).format(Date(timestampMillis))
