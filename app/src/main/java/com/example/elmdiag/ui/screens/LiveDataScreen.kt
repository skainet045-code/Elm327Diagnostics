package com.example.elmdiag.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.elmdiag.domain.ObdReading
import com.example.elmdiag.ui.ElmUiState
import com.example.elmdiag.ui.LiveSample
import com.example.elmdiag.ui.MainViewModel
import com.example.elmdiag.ui.components.TorqmaxChartSeries
import com.example.elmdiag.ui.components.TorqmaxTelemetryChart
import com.example.elmdiag.ui.components.OptitronGauge
import com.example.elmdiag.ui.components.TelemetryChartCanvas
import com.example.elmdiag.ui.theme.AccentBlue
import com.example.elmdiag.ui.theme.AccentCyan
import com.example.elmdiag.ui.theme.AppBackground
import com.example.elmdiag.ui.theme.CardBorder
import com.example.elmdiag.ui.theme.CardSurface
import com.example.elmdiag.ui.theme.PrimaryText
import com.example.elmdiag.ui.theme.SecondaryText
import java.text.DecimalFormat

private enum class LiveDataTab(val title: String) {
    BASIC("Основные"),
    ADVANCED("Расширенные"),
    CHART("График")
}

@Composable
fun LiveDataScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val hostView = LocalView.current
    DisposableEffect(hostView, state.connected) {
        hostView.keepScreenOn = state.connected
        onDispose { hostView.keepScreenOn = false }
    }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val selectedTab = LiveDataTab.values()[selectedTabIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = PrimaryText)
            }
            Text(
                text = "Живые данные",
                color = PrimaryText,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .background(if (state.connected) CardSurface else CardSurface, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (state.connected) "ONLINE" else "OFFLINE",
                    color = if (state.connected) AccentCyan else SecondaryText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardSurface, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LiveDataTab.values().forEachIndexed { index, tab ->
                val selected = selectedTabIndex == index
                Surface(
                    onClick = { selectedTabIndex = index },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) AccentBlue else CardSurface
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.title,
                            color = if (selected) PrimaryText else SecondaryText,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                LiveDataTab.BASIC -> ReadingList(state = state, advanced = false)
                LiveDataTab.ADVANCED -> ReadingList(state = state, advanced = true)
                LiveDataTab.CHART -> ReadingChart(state = state, onToggleRecording = { viewModel.setRecording(!state.isRecording) })
            }
        }

        Spacer(Modifier.height(12.dp))

        if (state.isRecording) {
            Button(
                onClick = { viewModel.setRecording(false) },
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CardSurface, contentColor = StatusRed),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Stop, contentDescription = null)
                Text("Остановить запись", modifier = Modifier.padding(start = 8.dp))
            }
        } else {
            OutlinedButton(
                onClick = { viewModel.setRecording(true) },
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                enabled = !state.busy,
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Text("Записать лог", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun ReadingList(state: ElmUiState, advanced: Boolean) {
    val readings = remember(state.readings, advanced) {
        state.readings.values
            .filter { advanced || !it.pid.startsWith("vaz_kwp_", ignoreCase = true) }
            .sortedWith(compareBy<ObdReading> { it.name.lowercase() }.thenBy { it.pid })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (advanced) {
            item { FactoryProtocolDataCard(state) }
        } else if (readings.isNotEmpty()) {
            item { DigitalCockpitPanel(readings) }
        }
        if (readings.isEmpty()) {
            item { EmptyReadings(connected = state.connected) }
        } else {
            items(readings, key = { it.pid }) { reading ->
                ReadingCard(
                    reading = reading,
                    advanced = advanced,
                    updatedAt = state.readingUpdatedAtMillis[reading.pid],
                    latencyMs = state.readingLatencyMillis[reading.pid]
                )
            }
        }
    }
}

@Composable
private fun ReadingCard(
    reading: ObdReading,
    advanced: Boolean,
    updatedAt: Long?,
    latencyMs: Long?
) {
    val numberFormat = remember { DecimalFormat("#,##0.##") }
    val voltageFormat = remember { DecimalFormat("0.0") }
    val isVoltage = reading.pid == "42" || reading.name.contains("напряж", ignoreCase = true)
    val formattedValue = (if (isVoltage) voltageFormat else numberFormat).format(reading.value)
    var showReference by remember(reading.pid) { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardSurface, RoundedCornerShape(16.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .background(AccentCyan, CircleShape)
            )
            Text(
                text = reading.name.ifBlank { "Параметр OBD" },
                color = PrimaryText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f).padding(start = 11.dp)
            )
            if (reading.normalRangeText.isNotBlank() || reading.diagnosticHint.isNotBlank()) {
                TextButton(onClick = { showReference = true }) {
                    Text("?", color = AccentBlue, fontWeight = FontWeight.Bold)
                }
            }
            Text(
                text = formattedValue + reading.unit.let { if (it.isBlank()) "" else " $it" },
                color = AccentCyan,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        }
        val secondaryText = reading.secondaryValue?.let { value ->
            listOfNotNull(
                reading.secondaryName?.takeIf { it.isNotBlank() },
                numberFormat.format(value) + reading.secondaryUnit?.let { if (it.isBlank()) "" else " $it" }.orEmpty()
            ).joinToString(": ")
        } ?: reading.secondaryUnavailableText
        secondaryText?.let { text ->
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(text = text, color = SecondaryText, fontSize = 12.sp)
            }
        }
        if (advanced) {
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    if (reading.name.contains("ATRV", ignoreCase = true)) "ATRV • Адаптер" else "PID ${reading.pid}",
                    color = SecondaryText,
                    fontSize = 11.sp
                )
                latencyMs?.let { Text("${it} мс", color = SecondaryText, fontSize = 11.sp) }
                updatedAt?.let {
                    Text("Обновлено ${formatAge(it)}", color = SecondaryText, fontSize = 11.sp)
                }
            }
        }
    }
    if (showReference) {
        AlertDialog(
            onDismissRequest = { showReference = false },
            title = { Text("Справка: ${reading.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ориентир на прогретом холостом ходу", fontWeight = FontWeight.SemiBold)
                    Text(reading.normalRangeText.ifBlank { "Для этого PID универсальный диапазон не задан." })
                    Text("Как интерпретировать", fontWeight = FontWeight.SemiBold)
                    Text(reading.diagnosticHint.ifBlank { "Сопоставляйте значение с другими датчиками и документацией автомобиля." })
                    Text(
                        "Это общие ориентиры, а не заводские допуски. Значения зависят от двигателя, температуры, высоты над уровнем моря, нагрузки и стратегии ЭБУ.",
                        color = SecondaryText
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showReference = false }) { Text("Понятно") } }
        )
    }
}

@Composable
private fun DigitalCockpitPanel(readings: List<ObdReading>) {
    val specs = listOf(
        Triple("ОБОРОТЫ", "0C", 8_000.0),
        Triple("СКОРОСТЬ", "0D", 240.0),
        Triple("ОЖ", "05", 140.0),
        Triple("НАПРЯЖЕНИЕ", "42", 18.0),
        Triple("НАГРУЗКА", "04", 100.0),
    )
    val available = specs.mapNotNull { spec ->
        readings.firstOrNull { it.pid == spec.second }?.let { spec to it }
    }
    if (available.isEmpty()) return
    Column(
        modifier = Modifier.fillMaxWidth()
            .background(CardSurface, RoundedCornerShape(16.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("DIGITAL COCKPIT", color = AccentBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            available.forEach { (spec, reading) ->
                OptitronGauge(
                    title = spec.first,
                    value = reading.value.toFloat(),
                    minValue = 0f,
                    maxValue = spec.third.toFloat(),
                    unit = reading.unit,
                    normalRange = when (reading.pid) {
                        "05" -> 0f..100f
                        "42" -> 11.8f..15.0f
                        else -> null
                    },
                    warningAbove = if (reading.pid == "05") 100f else if (reading.pid == "42") 15.0f else null,
                    criticalAbove = if (reading.pid == "05") 105f else if (reading.pid == "42") 15.5f else null,
                    modifier = Modifier.size(width = 178.dp, height = 190.dp),
                    accent = if ((reading.pid == "05" && reading.value > 105.0) || (reading.pid == "42" && reading.value > 15.5)) StatusRed else AccentCyan
                )
            }
        }
        Text(
            "КРАСНАЯ ЗОНА: ОЖ >105 °C • НАПРЯЖЕНИЕ <11,8 V ИЛИ >15,0 V",
            color = SecondaryText,
            fontSize = 9.sp,
        )
    }
}

@Composable
private fun CircularGaugeCard(
    label: String,
    reading: ObdReading,
    maximum: Double,
) {
    val critical = when (reading.pid) {
        "05" -> reading.value > 105.0
        "42" -> reading.value < 11.8 || reading.value > 15.0
        else -> false
    }
    val valueColor = if (critical) StatusRed else AccentCyan
    val progress by animateFloatAsState(
        targetValue = (reading.value / maximum).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350),
        label = "cockpit-${reading.pid}",
    )
    val valueText = if (reading.pid == "42") "%.1f".format(reading.value) else "%.0f".format(reading.value)
    Surface(
        modifier = Modifier.size(width = 126.dp, height = 156.dp),
        color = AppBackground,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(label, color = SecondaryText, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val inset = 8.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    val topLeft = Offset(inset, inset)
                    val stroke = 9.dp.toPx()
                    drawArc(CardBorder, 135f, 270f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    if (reading.pid == "05") {
                        drawArc(StatusRed.copy(alpha = .55f), 337.5f, 67.5f, false, topLeft, arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round))
                    } else if (reading.pid == "42") {
                        drawArc(StatusRed.copy(alpha = .55f), 135f, 177f, false, topLeft, arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round))
                        drawArc(StatusRed.copy(alpha = .55f), 360f, 45f, false, topLeft, arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                    drawArc(valueColor, 135f, 270f * progress, false, topLeft, arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(valueText, color = PrimaryText, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(reading.unit, color = SecondaryText, fontSize = 9.sp, maxLines = 1)
                }
            }
            Text(
                if (critical) "КРИТИЧЕСКОЕ ЗНАЧЕНИЕ" else if (reading.pid == "05" || reading.pid == "42") "ВНЕ КРАСНОЙ ЗОНЫ" else "ПОРОГ НЕ ЗАДАН",
                color = valueColor,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FactoryProtocolDataCard(state: ElmUiState) {
    val hasFactoryData = state.factoryProtocolDefinitions.isNotEmpty() ||
        state.kwpRawParameterResponse != null || state.kwpEcuIdentificationRaw != null ||
        state.udsRawResponse != null || state.udsDecodedPayload != null ||
        state.vehicleEcuPassports.isNotEmpty()
    Column(
        modifier = Modifier.fillMaxWidth()
            .background(CardSurface, RoundedCornerShape(16.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("ЗАВОДСКИЕ ПАРАМЕТРЫ • KWP2000 / UDS", color = AccentBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        if (!hasFactoryData) {
            Text(
                "Сырые ответы и заводские параметры появятся после выбора совместимого профиля и получения ответа ЭБУ.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }
        state.factoryProtocolDefinitions.forEach { definition ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    definition.name,
                    color = PrimaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "${definition.protocol} • ${definition.command} • ECU ${definition.ecuHeader}" +
                        definition.unit.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty(),
                    color = SecondaryText,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    when (definition.decoderStatus) {
                        "implemented_in_app" -> "Декодер реализован; значение появится только после валидного ответа ЭБУ."
                        "planned" -> "Ожидает проверки формулы на совместимом ЭБУ; значение не подменяется расчётом."
                        else -> "Декодирование пока не реализовано."
                    },
                    color = SecondaryText,
                    fontSize = 10.sp
                )
            }
        }
        state.kwpRawParameterResponse?.let { RawProtocolValue("KWP2000 • 21 01 • RAW HEX", it) }
        state.kwpEcuIdentificationRaw?.let { RawProtocolValue("KWP2000 • 21 80", it) }
        state.udsRawResponse?.let { RawProtocolValue("UDS • RAW", it) }
        state.udsDecodedPayload?.let { RawProtocolValue("UDS • DECODED", it) }
        state.vehicleEcuPassports.forEach { (address, identifiers) ->
            identifiers.forEach { (did, raw) ->
                RawProtocolValue("ECU $address • DID $did", raw)
            }
        }
    }
}

@Composable
private fun RawProtocolValue(label: String, raw: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = SecondaryText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Text(raw, color = PrimaryText, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun ReadingChart(state: ElmUiState, onToggleRecording: () -> Unit) {
    val availablePids = remember(state.liveHistory, state.readings) {
        (state.readings.keys + state.liveHistory.flatMap { it.values.keys }).distinct().sorted()
    }
    val pid = availablePids.firstOrNull()
    val points = remember(state.liveHistory, pid) {
        if (pid == null) emptyList() else state.liveHistory.mapNotNull { sample ->
            sample.values[pid]?.let { sample.timestampMillis to it }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardSurface, RoundedCornerShape(16.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = pid?.let { state.readings[it]?.name ?: "PID $it" } ?: "Нет данных для графика",
                color = PrimaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Отсчётов: ${state.liveHistory.size}",
                color = SecondaryText,
                fontSize = 10.sp,
                maxLines = 1,
                softWrap = false
            )
            TextButton(
                onClick = onToggleRecording,
                enabled = !state.busy,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp)
            ) {
                Text(if (state.isRecording) "Стоп" else "Запись", maxLines = 1, softWrap = false, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        if (points.size < 2) {
            Text(
                "График появится после накопления истории измерений.",
                color = SecondaryText,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(110.dp))
        } else {
            val values = points.map { it.second }
            val minValue = values.minOrNull() ?: 0.0
            val maxValue = values.maxOrNull() ?: 0.0
            TorqmaxTelemetryChart(
                chartSeries = listOf(TorqmaxChartSeries(pid ?: "telemetry", points)),
                chartHeight = 170.dp,
            )
            TelemetryChartCanvas(
                values = values.map { it.toFloat() },
                referenceValue = state.readings[pid]?.normalRangeText?.let(::parseNormalRangeMidpoint),
                accent = AccentCyan,
            )
            Text(
                text = "Мин. ${formatNumber(minValue)}  •  Макс. ${formatNumber(maxValue)}",
                color = SecondaryText,
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.height(18.dp))
        Text("НЕСКОЛЬКО ГРАФИКОВ", color = AccentBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text("Выберите до шести параметров. Каждый график получает собственную шкалу значений.",
            color = SecondaryText, fontSize = 12.sp)
        val availablePids = state.readings.keys.sorted()
        var selectedPids by remember { mutableStateOf(emptySet<String>()) }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            availablePids.forEach { availablePid ->
                val reading = state.readings[availablePid]
                FilterChip(
                    selected = availablePid in selectedPids,
                    onClick = {
                        selectedPids = if (availablePid in selectedPids) selectedPids - availablePid
                        else if (selectedPids.size < 6) selectedPids + availablePid else selectedPids
                    },
                    enabled = availablePid in selectedPids || selectedPids.size < 6,
                    label = { Text(reading?.name ?: "PID $availablePid", maxLines = 1) },
                )
            }
        }
        selectedPids.forEach { selectedPid ->
            val reading = state.readings[selectedPid]
            val samples = state.liveHistory.mapNotNull { sample ->
                sample.values[selectedPid]?.let { sample.timestampMillis to it }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    (reading?.name ?: "PID $selectedPid") + " • " + reading?.unit.orEmpty(),
                    color = PrimaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                TorqmaxTelemetryChart(
                    chartSeries = listOf(TorqmaxChartSeries(selectedPid, samples)),
                    chartHeight = 145.dp,
                )
            }
        }
    }
}

@Composable
private fun EmptyReadings(connected: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardSurface, RoundedCornerShape(16.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (connected) "Ожидание данных ЭБУ" else "Нет подключения к адаптеру",
            color = PrimaryText,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = if (connected) "Параметры появятся после получения ответов от блока управления."
            else "Подключите ELM327 и установите связь с автомобилем.",
            color = SecondaryText,
            fontSize = 12.sp
        )
    }
}

private fun parseNormalRangeMidpoint(text: String): Float? {
    val match = Regex("""(-?\d+(?:[.,]\d+)?)\s*[–-]\s*(-?\d+(?:[.,]\d+)?)""").find(text) ?: return null
    val lower = match.groupValues[1].replace(',', '.').toFloatOrNull() ?: return null
    val upper = match.groupValues[2].replace(',', '.').toFloatOrNull() ?: return null
    return ((lower + upper) / 2f).takeIf { lower <= upper }
}

private fun formatAge(timestampMillis: Long): String {
    val ageSeconds = ((System.currentTimeMillis() - timestampMillis).coerceAtLeast(0L)) / 1_000L
    return when {
        ageSeconds < 2 -> "сейчас"
        ageSeconds < 60 -> "${ageSeconds} с назад"
        else -> "${ageSeconds / 60} мин назад"
    }
}

private fun formatNumber(value: Double): String = DecimalFormat("#,##0.##").format(value)

private val StatusRed = androidx.compose.ui.graphics.Color(0xFFFF3D00)
