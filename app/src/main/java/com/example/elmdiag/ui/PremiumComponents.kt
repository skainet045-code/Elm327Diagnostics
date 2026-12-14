package com.example.elmdiag.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.elmdiag.domain.CustomPidDefinition
import kotlinx.coroutines.delay

@Composable
internal fun NightshiftNavGlyph(tab: AppTab, tint: Color) {
    Canvas(Modifier.size(22.dp)) {
        val stroke = 1.8.dp.toPx()
        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        when (tab) {
            AppTab.OVERVIEW -> {
                val p = Path().apply {
                    moveTo(size.width * 0.12f, size.height * 0.55f)
                    lineTo(size.width * 0.23f, size.height * 0.38f)
                    quadraticTo(size.width * 0.27f, size.height * 0.32f, size.width * 0.37f, size.height * 0.32f)
                    lineTo(size.width * 0.63f, size.height * 0.32f)
                    quadraticTo(size.width * 0.73f, size.height * 0.32f, size.width * 0.77f, size.height * 0.38f)
                    lineTo(size.width * 0.88f, size.height * 0.55f)
                    lineTo(size.width * 0.88f, size.height * 0.72f)
                    lineTo(size.width * 0.12f, size.height * 0.72f)
                    close()
                }
                drawPath(p, tint, style = Stroke(stroke, cap = StrokeCap.Round))
                drawLine(tint, androidx.compose.ui.geometry.Offset(size.width * 0.27f, size.height * 0.55f), androidx.compose.ui.geometry.Offset(size.width * 0.73f, size.height * 0.55f), strokeWidth = stroke)
                drawCircle(tint, 1.7.dp.toPx(), androidx.compose.ui.geometry.Offset(size.width * 0.28f, size.height * 0.73f))
                drawCircle(tint, 1.7.dp.toPx(), androidx.compose.ui.geometry.Offset(size.width * 0.72f, size.height * 0.73f))
            }
            AppTab.DATA -> {
                drawArc(tint, 135f, 270f, false, androidx.compose.ui.geometry.Offset(size.width * 0.12f, size.height * 0.12f), androidx.compose.ui.geometry.Size(size.width * 0.76f, size.height * 0.76f), style = Stroke(stroke, cap = StrokeCap.Round))
                drawLine(tint, center, androidx.compose.ui.geometry.Offset(size.width * 0.69f, size.height * 0.34f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawCircle(tint, 1.8.dp.toPx(), center)
            }
            AppTab.FAULTS -> {
                val p = Path().apply {
                    moveTo(center.x, size.height * 0.10f)
                    lineTo(size.width * 0.91f, size.height * 0.84f)
                    lineTo(size.width * 0.09f, size.height * 0.84f)
                    close()
                }
                drawPath(p, tint, style = Stroke(stroke, cap = StrokeCap.Round))
                drawLine(tint, androidx.compose.ui.geometry.Offset(center.x, size.height * 0.35f), androidx.compose.ui.geometry.Offset(center.x, size.height * 0.59f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawCircle(tint, 1.2.dp.toPx(), androidx.compose.ui.geometry.Offset(center.x, size.height * 0.70f))
            }
            AppTab.SESSIONS -> {
                for (i in 0..2) {
                    val y = size.height * (0.27f + i * 0.24f)
                    drawCircle(tint, 1.4.dp.toPx(), androidx.compose.ui.geometry.Offset(size.width * 0.18f, y))
                    drawLine(tint, androidx.compose.ui.geometry.Offset(size.width * 0.34f, y), androidx.compose.ui.geometry.Offset(size.width * 0.84f, y), strokeWidth = stroke, cap = StrokeCap.Round)
                }
            }
            AppTab.SERVICE -> {
                drawCircle(tint, size.width * 0.24f, center, style = Stroke(stroke))
                drawCircle(tint, size.width * 0.08f, center)
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    val inner = size.width * 0.31f
                    val outer = size.width * 0.43f
                    drawLine(
                        tint,
                        androidx.compose.ui.geometry.Offset(center.x + kotlin.math.cos(angle).toFloat() * inner, center.y + kotlin.math.sin(angle).toFloat() * inner),
                        androidx.compose.ui.geometry.Offset(center.x + kotlin.math.cos(angle).toFloat() * outer, center.y + kotlin.math.sin(angle).toFloat() * outer),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
internal fun NightshiftSectionTitle(title: String, accent: Color = TorqmaxPalette.champagne) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Box(
            Modifier.width(3.dp).height(25.dp)
                .background(accent, RoundedCornerShape(4.dp))
        )
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = TorqmaxPalette.ivory,
            letterSpacing = 0.25.sp
        )
        Box(
            Modifier.weight(1f).height(1.dp)
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.48f), TorqmaxPalette.borderSubtle.copy(alpha = 0.12f))))
        )
    }
}

@Composable
internal fun NightshiftPageHero(
    eyebrow: String, title: String, subtitle: String, metricValue: String,
    metricLabel: String, connected: Boolean, accent: Color,
    connectionDetail: String? = null, onMetricClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.34f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            TorqmaxPalette.surfaceRaised,
                            TorqmaxPalette.surface,
                            TorqmaxPalette.backgroundElevated
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = 17.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    eyebrow,
                    color = accent,
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.15.sp,
                    fontFamily = FontFamily.Monospace
                )
                Surface(
                    color = if (connected) Color(0xFF082B3A) else Color(0xFF30230C),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(
                        1.dp,
                        (if (connected) TorqmaxPalette.success else TorqmaxPalette.warning).copy(alpha = 0.28f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(6.dp).background(
                                if (connected) TorqmaxPalette.success else TorqmaxPalette.warning,
                                RoundedCornerShape(50)
                            )
                        )
                        Text(
                            if (connected) "АДАПТЕР ONLINE" else "АДАПТЕР OFFLINE",
                            color = if (connected) TorqmaxPalette.success else TorqmaxPalette.warning,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
            Text(title, color = TorqmaxPalette.ivory, style = MaterialTheme.typography.headlineSmall)
            Text(subtitle, color = TorqmaxPalette.muted, style = MaterialTheme.typography.bodySmall)
            HorizontalDivider(color = accent.copy(alpha = 0.22f), thickness = 1.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        if (connected) "АДАПТЕР ПОДКЛЮЧЁН" else "ПОДКЛЮЧИТЕ ДИАГНОСТИЧЕСКИЙ АДАПТЕР",
                        color = if (connected) TorqmaxPalette.success else TorqmaxPalette.warning,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        if (connected) "Канал связи активен" else "Ожидание соединения",
                        color = TorqmaxPalette.subdued,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Surface(
                    modifier = Modifier.clickable(onClick = onMetricClick).testTag("page_hero_metric"),
                    color = TorqmaxPalette.background.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
                        horizontalAlignment = androidx.compose.ui.Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            metricValue,
                            color = TorqmaxPalette.champagneBright,
                            style = MaterialTheme.typography.headlineSmall,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(metricLabel, color = accent, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            connectionDetail?.let { detail ->
                Text(detail, color = TorqmaxPalette.warning, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
internal fun PremiumTelemetryPanel(
    readings: Map<String, com.example.elmdiag.domain.ObdReading>,
    updatedAtMillis: Map<String, Long> = emptyMap(),
    latencyMillis: Map<String, Long> = emptyMap(),
    pollingCycleDurationMillis: Long? = null,
    pollingCycleRequestCount: Int = 0,
    onReadingClick: (com.example.elmdiag.domain.ObdReading) -> Unit = {},
    onCountClick: () -> Unit = {},
    nowMillisOverride: Long? = null,
    staleAfterMillis: Long = 5_000L,
    displayPids: Set<String>? = null,
) {
    val accent = TorqmaxPalette.champagne
    var nowMillis by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    val effectiveNowMillis = nowMillisOverride ?: nowMillis
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val orderedReadings = readings.values
        .filter { displayPids == null || it.pid.uppercase().padStart(2, '0') in displayPids }
        .sortedWith(
        compareBy<com.example.elmdiag.domain.ObdReading> {
            when (it.pid.uppercase().padStart(2, '0')) {
                "0C" -> 0
                "0D" -> 1
                "05" -> 2
                "42" -> 3
                "04" -> 4
                "11" -> 5
                else -> 10
            }
        }.thenBy { it.name }
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "ИЗМЕРИТЕЛЬНЫЕ КАНАЛЫ  /  LIVE DATA",
                    color = accent,
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.2.sp
                )
                Text(
                    "Текущие параметры ЭБУ",
                    color = TorqmaxPalette.ivory,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                "${orderedReadings.size} PID",
                modifier = Modifier.clickable(onClick = onCountClick).testTag("telemetry_count"),
                color = TorqmaxPalette.muted,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace
            )
        }
        if (pollingCycleDurationMillis != null) {
            Row(
                modifier = Modifier.testTag("telemetry_polling_cycle"),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    "Цикл опроса:",
                    color = TorqmaxPalette.muted,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    "${pollingCycleDurationMillis} мс",
                    modifier = Modifier.testTag("telemetry_polling_cycle_duration"),
                    color = TorqmaxPalette.muted,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace
                )
                Text("•", color = TorqmaxPalette.muted, style = MaterialTheme.typography.labelSmall)
                Text(
                    "запросов: $pollingCycleRequestCount",
                    modifier = Modifier.testTag("telemetry_polling_cycle_requests"),
                    color = TorqmaxPalette.muted,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
            border = BorderStroke(1.dp, TorqmaxPalette.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .background(TorqmaxPalette.surfaceRaised)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text("ПАРАМЕТР", modifier = Modifier.weight(1f), color = TorqmaxPalette.muted, style = MaterialTheme.typography.labelSmall)
                    Text("ЗНАЧЕНИЕ", color = TorqmaxPalette.muted, style = MaterialTheme.typography.labelSmall)
                }
                if (orderedReadings.isEmpty()) {
                    Text(
                        "Ожидание данных от ЭБУ. Подключите адаптер и включите зажигание.",
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        color = TorqmaxPalette.muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    orderedReadings.forEachIndexed { index, reading ->
                        val timestamp = updatedAtMillis[reading.pid]
                        val freshness = telemetryFreshness(timestamp, effectiveNowMillis, staleAfterMillis)
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable { onReadingClick(reading) }
                                .testTag("telemetry_pid_${reading.pid.uppercase().padStart(2, '0')}")
                                .background(if (index % 2 == 0) TorqmaxPalette.surface else TorqmaxPalette.surfaceRaised.copy(alpha = 0.52f))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(reading.name, color = TorqmaxPalette.ivory, style = MaterialTheme.typography.bodyMedium)
                                Text("PID ${reading.pid.uppercase().padStart(2, '0')}", color = TorqmaxPalette.subdued, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        timestamp?.let { "Обновлено ${java.text.DateFormat.getTimeInstance().format(java.util.Date(it))}" }
                                            ?: "Время обновления неизвестно",
                                        color = TorqmaxPalette.muted,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    latencyMillis[reading.pid]?.let { latency ->
                                        Text(
                                            "Отклик ${latency} мс",
                                            modifier = Modifier.testTag("telemetry_latency_${reading.pid.uppercase().padStart(2, '0')}"),
                                            color = TorqmaxPalette.subdued,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.widthIn(min = 88.dp),
                                horizontalAlignment = androidx.compose.ui.Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (freshness == TelemetryFreshness.STALE) {
                                    Surface(
                                        modifier = Modifier.testTag("telemetry_stale_${reading.pid.uppercase().padStart(2, '0')}"),
                                        color = TorqmaxPalette.warning.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(5.dp),
                                        border = BorderStroke(1.dp, TorqmaxPalette.warning.copy(alpha = 0.42f))
                                    ) {
                                        Text(
                                            "УСТАРЕЛО",
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
                                            color = TorqmaxPalette.warning,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                val animatedValue by animateFloatAsState(
                                    targetValue = reading.value.toFloat(),
                                    animationSpec = androidx.compose.animation.core.tween(durationMillis = 275),
                                    label = "telemetry-${reading.pid}"
                                )
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Text(
                                        "%.1f".format(animatedValue),
                                        modifier = Modifier.testTag("telemetry_value_${reading.pid.uppercase().padStart(2, '0')}"),
                                        color = TorqmaxPalette.champagneBright,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    if (reading.unit.isNotBlank()) {
                                        Text(
                                            reading.unit,
                                            color = accent,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                        if (index != orderedReadings.lastIndex) {
                            androidx.compose.material3.HorizontalDivider(color = TorqmaxPalette.borderSubtle, thickness = 0.5.dp)
                        }
                    }
                }
            }
        }
        Text(
            "Отображаются только значения, полученные в ответах ЭБУ. Недоступные параметры не подменяются расчётными данными.",
            color = TorqmaxPalette.muted,
            style = MaterialTheme.typography.bodySmall
        )
    }
}



@Composable
internal fun CustomPidEditorDialog(onDismiss: () -> Unit, onSave: (CustomPidDefinition) -> Unit) {
    var name by remember { mutableStateOf("") }
    var request by remember { mutableStateOf("22F190") }
    var response by remember { mutableStateOf("62F190") }
    var formula by remember { mutableStateOf("(A*256+B)/10") }
    var unit by remember { mutableStateOf("") }
    var header by remember { mutableStateOf("") }
    var make by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var engine by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый пользовательский PID") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Только read-only запросы. Пример: 22F190 / 62F190 / (A*256+B)/10",
                    style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                OutlinedTextField(name, { name = it }, label = { Text("Название") }, singleLine = true)
                OutlinedTextField(request, { request = it }, label = { Text("HEX-запрос (без пробелов)") }, singleLine = true)
                OutlinedTextField(response, { response = it }, label = { Text("Префикс положительного ответа") }, singleLine = true)
                OutlinedTextField(formula, { formula = it }, label = { Text("Формула") }, singleLine = true)
                OutlinedTextField(unit, { unit = it }, label = { Text("Единица измерения") }, singleLine = true)
                OutlinedTextField(header, { header = it }, label = { Text("Адрес ECU (необязательно)") }, singleLine = true)
                OutlinedTextField(make, { make = it }, label = { Text("Марка (необязательно)") }, singleLine = true)
                OutlinedTextField(model, { model = it }, label = { Text("Модель (необязательно)") }, singleLine = true)
                OutlinedTextField(engine, { engine = it }, label = { Text("Двигатель (необязательно)") }, singleLine = true)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val definition = CustomPidDefinition(
                    id = "custom-" + java.util.UUID.randomUUID().toString(),
                    name = name.trim(),
                    request = request.filterNot(Char::isWhitespace).uppercase(),
                    responsePrefix = response.filterNot(Char::isWhitespace).uppercase(),
                    formula = formula.trim(),
                    unit = unit.trim(),
                    header = header.trim().takeIf { it.isNotEmpty() }?.uppercase(),
                    make = make.trim().takeIf { it.isNotEmpty() },
                    model = model.trim().takeIf { it.isNotEmpty() },
                    engine = engine.trim().takeIf { it.isNotEmpty() }
                )
                error = definition.validate()
                if (error == null) onSave(definition)
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}


@Composable
internal fun TerminalLogRow(line: TerminalLine) {
    val command = line.isCommand
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.Top
    ) {
        Text(
            java.text.DateFormat.getTimeInstance(java.text.DateFormat.MEDIUM)
                .format(java.util.Date(line.timestampMillis)),
            modifier = Modifier.testTag("terminal_timestamp"),
            color = TorqmaxPalette.subdued,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace
        )
        Text(
            if (command) "TX" else "RX",
            color = if (command) TorqmaxPalette.champagne else TorqmaxPalette.success,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace
        )
        Text(
            line.text,
            modifier = Modifier.weight(1f),
            color = if (command) TorqmaxPalette.champagneBright else TorqmaxPalette.success,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
