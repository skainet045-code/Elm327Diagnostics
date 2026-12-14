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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.elmdiag.domain.ObdReading
import com.example.elmdiag.domain.DiagnosticPreset
import com.example.elmdiag.domain.VehicleElectricalSystem
import com.example.elmdiag.domain.VehicleElectricalSystemDetector
import com.example.elmdiag.domain.EcuPassportFamilyClassifier
import com.example.elmdiag.domain.M74TelemetryDecoder
import com.example.elmdiag.domain.M74ReferenceRanges
import com.example.elmdiag.domain.M74RangeStatus
import androidx.compose.ui.graphics.Color
import com.example.elmdiag.ui.ElmUiState
import com.example.elmdiag.ui.LiveSample
import com.example.elmdiag.ui.MainViewModel
import com.example.elmdiag.ui.parseAtrvVoltage
import com.example.elmdiag.ui.components.TorqmaxChartSeries
import com.example.elmdiag.ui.components.TorqmaxTelemetryChart
import com.example.elmdiag.ui.theme.AccentBlue
import com.example.elmdiag.ui.theme.AccentCyan
import com.example.elmdiag.ui.theme.AppBackground
import com.example.elmdiag.ui.theme.CardBorder
import com.example.elmdiag.ui.theme.CardSurface
import com.example.elmdiag.ui.theme.PrimaryText
import com.example.elmdiag.ui.theme.SecondaryText
import java.text.DecimalFormat

private enum class LiveDataViewMode(val title: String) { CARDS("Карточки"), TABLE("Список"), MULTI_CHART("Графики") }

private enum class LiveDataTab(val title: String) {
    BASIC("Параметры"),
    ADVANCED("Заводские")
}

@Composable
fun LiveDataScreen(
    viewModel: MainViewModel,
    favoriteSensorPids: Set<String>,
    onToggleFavoriteSensor: (String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var selectedViewMode by remember { mutableStateOf(LiveDataViewMode.CARDS) }
    var selectedPreset by remember { mutableStateOf(DiagnosticPreset.ALL_ACTIVE) }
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

        Spacer(Modifier.height(10.dp))

        Text("ДИАГНОСТИЧЕСКИЕ НАБОРЫ", color = AccentBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("live_diagnostic_presets"),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DiagnosticPreset.values().forEach { preset ->
                FilterChip(
                    selected = selectedPreset == preset,
                    onClick = {
                        selectedPreset = preset
                        viewModel.setDiagnosticPreset(preset)
                    },
                    enabled = state.connected && !state.busy,
                    label = { Text(preset.title, maxLines = 1) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth()
                .background(CardSurface, RoundedCornerShape(14.dp))
                .padding(4.dp)
                .testTag("live_data_view_modes"),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LiveDataViewMode.values().forEach { mode ->
                Surface(
                    onClick = { selectedViewMode = mode },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedViewMode == mode) AccentBlue else CardSurface
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            mode.title,
                            color = if (selectedViewMode == mode) PrimaryText else SecondaryText,
                            fontSize = 12.sp,
                            fontWeight = if (selectedViewMode == mode) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            when (selectedViewMode) {
                LiveDataViewMode.CARDS -> ReadingList(
                    state = state,
                    advanced = selectedTab == LiveDataTab.ADVANCED,
                    favoritePids = favoriteSensorPids,
                    onToggleFavorite = onToggleFavoriteSensor
                )
                LiveDataViewMode.TABLE -> ReadingEngineeringTable(
                    state = state,
                    favorites = favoriteSensorPids,
                    onToggleFavorite = onToggleFavoriteSensor,
                    onReset = viewModel::resetSessionMinMax
                )
                LiveDataViewMode.MULTI_CHART -> ReadingChart(
                    state = state,
                    favoritePids = favoriteSensorPids,
                    onToggleRecording = { viewModel.setRecording(!state.isRecording) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (state.isRecording) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.addTelemetryEventMarker() },
                    modifier = Modifier.weight(1f).testTag("telemetry_add_event_marker"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Метка события", fontSize = 12.sp)
                }
                Button(
                    onClick = { viewModel.setRecording(false) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = CardSurface, contentColor = StatusRed),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = null)
                    Text("Остановить", modifier = Modifier.padding(start = 6.dp), fontSize = 12.sp)
                }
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
private fun ReadingEngineeringTable(
    state: ElmUiState,
    favorites: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onReset: () -> Unit
) {
    val groups = remember(state.readings, favorites) {
        fun groupFor(reading: ObdReading): String {
            val pid = reading.pid.uppercase()
            return when {
                pid.startsWith("VAZ_KWP_") || pid.startsWith("KWP_") -> "Заводские М74"
                reading.name.contains("температур", true) || reading.name.contains("напряж", true) || pid in setOf("05", "0F", "42", "46") -> "Напряжение / Температура"
                pid in setOf("04", "06", "07", "0B", "10", "2C", "2E", "2F", "32") -> "Топливо / Воздух"
                pid in setOf("0E", "14", "15", "16", "17", "18", "19", "1A", "1B", "1C", "1D", "1E") -> "Зажигание"
                else -> "Двигатель"
            }
        }
        val ordered = listOf("Избранное", "Двигатель", "Топливо / Воздух", "Зажигание", "Напряжение / Температура", "Заводские М74")
        val all = state.readings.values.sortedBy { it.pid }
        buildList {
            ordered.forEach { group ->
                val values = when (group) {
                    "Избранное" -> all.filter { it.pid in favorites }
                    else -> all.filter { groupFor(it) == group && it.pid !in favorites }
                }
                if (values.isNotEmpty()) add(group to values)
            }
        }
    }
    val number = remember { DecimalFormat("#,##0.##") }
    Column(
        modifier = Modifier.fillMaxSize().testTag("live_engineering_table")
            .background(CardSurface, RoundedCornerShape(16.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("ПАРАМЕТР • ЗНАЧЕНИЕ • ЕД. ИЗМ.", color = AccentBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Нажмите ★, чтобы закрепить датчик сверху", color = SecondaryText, fontSize = 10.sp)
            }
            TextButton(onClick = onReset) { Text("Сброс Min/Max") }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Параметр", color = SecondaryText, fontSize = 10.sp, modifier = Modifier.weight(1.2f))
            Text("Значение", color = SecondaryText, fontSize = 10.sp, modifier = Modifier.weight(.7f))
            Text("Ед. изм.", color = SecondaryText, fontSize = 10.sp, modifier = Modifier.weight(.48f))
            Text("Норма ХХ", color = SecondaryText, fontSize = 10.sp, modifier = Modifier.weight(.82f))
        }
        androidx.compose.material3.HorizontalDivider(color = CardBorder)
        if (state.readings.isEmpty()) {
            Text(if (state.connected) "Ожидание подтверждённых показаний ЭБУ…" else "Подключите адаптер для получения данных.", color = SecondaryText, fontSize = 12.sp, modifier = Modifier.padding(vertical = 18.dp))
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                groups.forEach { (group, readings) ->
                    item(key = "group_$group") {
                        Text(group.uppercase(), color = AccentBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 5.dp))
                    }
                    items(readings, key = { it.pid }) { reading ->
                        val favorite = reading.pid in favorites
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    onToggleFavorite(reading.pid)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(if (favorite) Icons.Filled.Star else Icons.Filled.StarBorder, contentDescription = if (favorite) "Убрать из избранного" else "В избранное", tint = if (favorite) AccentBlue else SecondaryText, modifier = Modifier.size(17.dp))
                            }
                            Column(modifier = Modifier.weight(1.2f)) {
                                Text(reading.name, color = PrimaryText, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                Text("PID ${reading.pid}", color = SecondaryText, fontSize = 9.sp)
                            }
                            Text(number.format(reading.value), color = m74ReadingColor(reading.pid, reading.value), fontSize = 12.sp, modifier = Modifier.weight(.7f))
                            Text(reading.unit, color = PrimaryText, fontSize = 10.sp, modifier = Modifier.weight(.48f))
                            Text(M74ReferenceRanges.forPid(reading.pid)?.display() ?: reading.normalRangeText.ifBlank { "не задана" }, color = SecondaryText, fontSize = 9.sp, modifier = Modifier.weight(.82f))
                        }
                        androidx.compose.material3.HorizontalDivider(color = CardBorder.copy(alpha = .55f))
                    }
                }
            }
        }
        M74RawByteDumpTable(state.kwpRawParameterResponse)
    }
}

@Composable
private fun M74RawByteDumpTable(rawResponse: String?) {
    val bytes = remember(rawResponse) {
        rawResponse?.let(M74TelemetryDecoder::parseRawResponse)
    } ?: return

    var expanded by remember(rawResponse) { mutableStateOf(true) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardSurface, RoundedCornerShape(16.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .padding(12.dp)
            .testTag("m74_raw_byte_table"),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "СЫРОЙ ОТВЕТ М74 • ${bytes.size} БАЙТОВ [00..${"%02d".format(bytes.last().index)}]",
                    color = AccentBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text("61 01 • исходные HEX и DEC значения", color = SecondaryText, fontSize = 9.sp)
            }
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Свернуть" else "Показать байты")
            }
        }
        if (expanded) {
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Text("Байт", color = SecondaryText, fontSize = 10.sp, modifier = Modifier.weight(1f))
                Text("HEX", color = SecondaryText, fontSize = 10.sp, modifier = Modifier.weight(1f))
                Text("DEC", color = SecondaryText, fontSize = 10.sp, modifier = Modifier.weight(1f))
            }
            androidx.compose.material3.HorizontalDivider(color = CardBorder)
            bytes.forEach { byte ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text("[%02d]".format(byte.index), color = PrimaryText, fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                    Text(byte.hex, color = AccentCyan, fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                    Text(byte.decimal.toString(), color = PrimaryText, fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ReadingList(
    state: ElmUiState,
    advanced: Boolean,
    favoritePids: Set<String>,
    onToggleFavorite: (String) -> Unit
) {
    val readings = remember(state.readings, advanced, favoritePids) {
        state.readings.values.sortedWith(
            compareBy<ObdReading> { if (it.pid in favoritePids) 0 else 1 }
                .thenBy { it.name.lowercase() }
                .thenBy { it.pid }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("live_readings_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (advanced) {
            item { FactoryProtocolDataCard(state) }
        } else {
            item { DigitalCockpitPanel(readings, isTwentyFourVolt = VehicleElectricalSystemDetector.fromAdapterVoltage(state.adapterDiagnostics?.supplyVoltage?.let(::parseAtrvVoltage)) == VehicleElectricalSystem.TWENTY_FOUR_VOLT) }
        }
        if (readings.isEmpty()) {
            item { EmptyReadings(connected = state.connected) }
        } else {
            items(readings, key = { it.pid }) { reading ->
                ReadingCard(
                    reading = reading,
                    advanced = advanced,
                    updatedAt = state.readingUpdatedAtMillis[reading.pid],
                    latencyMs = state.readingLatencyMillis[reading.pid],
                    favorite = reading.pid in favoritePids,
                    onToggleFavorite = { onToggleFavorite(reading.pid) }
                )
            }
        }
        item { M74RawByteDumpTable(state.kwpRawParameterResponse) }
    }
}


private fun m74ReadingColor(pid: String, value: Double): Color = when (M74ReferenceRanges.status(pid, value)) {
    M74RangeStatus.NORMAL, null -> AccentCyan
    M74RangeStatus.WARNING -> Color(0xFFFFC107)
    M74RangeStatus.CRITICAL -> StatusRed
}

@Composable
private fun ReadingCard(
    reading: ObdReading,
    advanced: Boolean,
    updatedAt: Long?,
    latencyMs: Long?,
    favorite: Boolean,
    onToggleFavorite: () -> Unit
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
            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                Icon(
                    if (favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = if (favorite) "Убрать из избранного" else "В избранное",
                    tint = if (favorite) AccentBlue else SecondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (reading.normalRangeText.isNotBlank() || reading.diagnosticHint.isNotBlank()) {
                TextButton(onClick = { showReference = true }) {
                    Text("?", color = AccentBlue, fontWeight = FontWeight.Bold)
                }
            }
            Text(
                text = formattedValue + reading.unit.let { if (it.isBlank()) "" else " $it" },
                color = m74ReadingColor(reading.pid, reading.value),
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        }
        M74ReferenceRanges.forPid(reading.pid)?.let { range ->
            Text("Норма ХХ: ${range.display()} (справочный ориентир)", color = SecondaryText, fontSize = 10.sp, modifier = Modifier.padding(top = 5.dp))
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
private fun DigitalCockpitPanel(readings: List<ObdReading>, isTwentyFourVolt: Boolean) {
    // M74 factory KWP readings share the same StateFlow as OBD-II, but use OEM IDs.
    // Keep speed on the standard PID until a byte offset is verified for this ECU layout.
    val specs = listOf(
        Triple("ОБОРОТЫ", listOf("0C", "VAZ_KWP_RPM"), 8_000.0),
        Triple("СКОРОСТЬ", listOf("0D"), 240.0),
        Triple("ОЖ", listOf("05", "VAZ_KWP_COOLANT"), 140.0),
        Triple("НАПРЯЖЕНИЕ", listOf("42", "VAZ_KWP_VOLTAGE"), 18.0),
        Triple("МРВ", listOf("VAZ_KWP_MAF"), 25.0),
        Triple("ДПДЗ", listOf("VAZ_KWP_THROTTLE"), 100.0),
        Triple("УОЗ", listOf("VAZ_KWP_IGNITION"), 40.0),
        Triple("ДТВ", listOf("VAZ_KWP_INTAKE_TEMP"), 80.0),
        Triple("НАГРУЗКА", listOf("04"), 100.0),
    )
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
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            specs.forEach { spec ->
                val reading = readings.firstOrNull { it.pid in spec.second }
                if (reading == null) {
                    UnavailableGaugeCard(spec.first)
                } else {
                    CircularGaugeCard(
                        label = spec.first,
                        reading = reading,
                        minimum = if ((reading.pid == "42" || reading.pid == "VAZ_KWP_VOLTAGE") && isTwentyFourVolt) 18.0 else 0.0,
                        maximum = if ((reading.pid == "42" || reading.pid == "VAZ_KWP_VOLTAGE") && isTwentyFourVolt) 32.0 else spec.third,
                        isTwentyFourVolt = isTwentyFourVolt,
                    )
                }
            }
        }
        Text(
            if (isTwentyFourVolt) "24V • ШКАЛА 18–32 V • НОРМА 24,0–28,4 V" else "12V • КРАСНАЯ ЗОНА: ОЖ >105 °C • НАПРЯЖЕНИЕ <11,8 V ИЛИ >15,0 V",
            color = SecondaryText,
            fontSize = 9.sp,
        )
    }
}

@Composable
private fun UnavailableGaugeCard(label: String) {
    Surface(
        modifier = Modifier.size(width = 126.dp, height = 156.dp),
        color = AppBackground,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(label, color = SecondaryText, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Нет данных", color = SecondaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text("Н/Д", color = SecondaryText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Text("НЕТ ОТВЕТА ЭБУ", color = SecondaryText, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun CircularGaugeCard(
    label: String,
    reading: ObdReading,
    minimum: Double = 0.0,
    maximum: Double,
    isTwentyFourVolt: Boolean = false,
) {
    val critical = when (reading.pid) {
        "05", "VAZ_KWP_COOLANT" -> reading.value > 105.0
        "42", "VAZ_KWP_VOLTAGE" -> if (isTwentyFourVolt) reading.value < 24.0 || reading.value > 28.4 else reading.value < 11.8 || reading.value > 15.0
        else -> false
    }
    val valueColor = if (critical) StatusRed else AccentCyan
    val progress by animateFloatAsState(
        targetValue = ((reading.value - minimum) / (maximum - minimum)).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350),
        label = "cockpit-${reading.pid}",
    )
    val valueText = when (reading.pid) {
        "42", "VAZ_KWP_VOLTAGE", "VAZ_KWP_MAF", "VAZ_KWP_COOLANT", "VAZ_KWP_INTAKE_TEMP" -> "%.1f".format(reading.value)
        "14", "15", "16", "17" -> "%.2f".format(reading.value)
        else -> "%.0f".format(reading.value)
    }
    Surface(
        modifier = Modifier.size(width = 126.dp, height = 156.dp),
        color = AppBackground,
        shape = RoundedCornerShape(16.dp),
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
                    if (reading.pid == "05" || reading.pid == "VAZ_KWP_COOLANT") {
                        drawArc(StatusRed.copy(alpha = .55f), 337.5f, 67.5f, false, topLeft, arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round))
                    } else if (reading.pid == "42" || reading.pid == "VAZ_KWP_VOLTAGE") {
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
                if (critical) "КРИТИЧЕСКОЕ ЗНАЧЕНИЕ" else if (reading.pid in setOf("05", "42", "VAZ_KWP_COOLANT", "VAZ_KWP_VOLTAGE")) "ВНЕ КРАСНОЙ ЗОНЫ" else "ПОРОГ НЕ ЗАДАН",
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
        state.vehicleEcuPassports.isNotEmpty() ||
        state.vehicleVin != null || state.ecuIdentification != null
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
        state.vehicleVin?.let { RawProtocolValue("OBD-II / UDS • VIN", it) }
        state.ecuIdentification?.let { identity ->
            identity.ecuName?.let { RawProtocolValue("MODE 09 • ECU NAME", it) }
            identity.calibrationIds.forEach { RawProtocolValue("MODE 09 • CALID", it) }
            identity.calibrationVerificationNumbers.forEach { RawProtocolValue("MODE 09 • CVN", it) }
            identity.partNumbers.forEach { RawProtocolValue("ECU • PART NUMBER", it) }
            identity.softwareVersions.forEach { RawProtocolValue("ECU • SOFTWARE", it) }
        }
        state.kwpEcuIdentificationAscii?.let { passport ->
            val candidate = EcuPassportFamilyClassifier.classify(passport)
            Text(
                "Кандидат семейства по префиксу: ${candidate.label}. Это предварительная подсказка; сверяйте полный номер ЭБУ и ПО.",
                color = SecondaryText,
                fontSize = 11.sp
            )
        }
        state.kwpRawParameterResponse?.let { raw ->
            RawProtocolValue("KWP2000 • 21 01 • RAW HEX", raw)
            M74RawByteTable(raw)
        }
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
private fun M74RawByteTable(raw: String) {
    val bytes = remember(raw) { M74TelemetryDecoder.parseRawResponse(raw) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text("М74 • ВСЕ БАЙТЫ ОТВЕТА 61 01 (" + (bytes?.size?.toString() ?: "не получено") + ")", color = AccentBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        if (bytes == null) {
            Text("Ожидается полный ответ 61 01 длиной 60 или 62 байта. Сырой ответ сохранён выше.", color = SecondaryText, fontSize = 10.sp)
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Байт", Modifier.weight(1f), color = SecondaryText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("HEX", Modifier.weight(1f), color = SecondaryText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("DEC", Modifier.weight(1f), color = SecondaryText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            bytes.forEach { byte ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("[%02d]".format(byte.index), Modifier.weight(1f), color = SecondaryText, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Text(byte.hex, Modifier.weight(1f), color = PrimaryText, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Text(byte.decimal.toString(), Modifier.weight(1f), color = PrimaryText, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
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
private fun ReadingChart(
    state: ElmUiState,
    favoritePids: Set<String>,
    onToggleRecording: () -> Unit
) {
    val availablePids = remember(state.liveHistory, state.readings, favoritePids) {
        (state.readings.keys + state.liveHistory.flatMap { it.values.keys }).distinct()
            .sortedWith(compareBy<String> { if (it in favoritePids) 0 else 1 }.thenBy { it })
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
            .testTag("live_readings_chart")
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
                eventMarkers = state.telemetryEventMarkers,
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
        val availablePids = state.readings.keys.sortedWith(
            compareBy<String> { if (it in favoritePids) 0 else 1 }.thenBy { it }
        )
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
                    eventMarkers = state.telemetryEventMarkers,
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
