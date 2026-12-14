package com.example.elmdiag.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CarRepair
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsBluetooth
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.elmdiag.data.DetectedLinkProtocol
import com.example.elmdiag.ui.ElmUiState
import com.example.elmdiag.ui.components.TorqmaxChartSeries
import com.example.elmdiag.ui.components.TorqmaxTelemetryChart
import com.example.elmdiag.ui.TorqmaxPalette

/**
 * Dashboard presentation backed only by the current ElmUiState.
 * It intentionally does not synthesize sensor readings or ECU status.
 */
@Composable
fun HomeScreen(
    state: ElmUiState,
    onSettingsClick: () -> Unit,
    onGarageClick: () -> Unit,
    onLiveDataClick: () -> Unit,
    onErrorsClick: () -> Unit,
    onToolsClick: () -> Unit,
    onRunHealthCheck: () -> Unit,
    onToggleRecording: () -> Unit,
    onScanVehicleSystems: () -> Unit,
    onReadVehicleEcuPassport: (String) -> Unit,
    onReadM74EcuPassport: () -> Unit,
    onSelectDiagnosticProfile: (String) -> Unit,
    onAutoDetectEcu: () -> Unit,
    onReconnectClick: () -> Unit
) {
    var showDomesticEcuPicker by remember { mutableStateOf(false) }
    var selectedDomesticMake by remember { mutableStateOf("ВАЗ / Lada") }
    var selectedDomesticSystem by remember { mutableStateOf("Двигатель") }
    var selectedModule by remember { mutableStateOf<HomeModule?>(null) }
    val modules = listOf(
        HomeModule("D", "Двигатель", "Параметры и ошибки двигателя"),
        HomeModule("T", "Трансмиссия", "Диагностика коробки передач"),
        HomeModule("A", "ABS", "Тормозная система"),
        HomeModule("P", "ЭУР", "Электроусилитель рулевого управления"),
        HomeModule("B", "Электропакет", "ЦБКЭ и кузовная электроника")
    )
    val troubleCodesKnown = state.troubleCodeModesRead.isNotEmpty()
    val readinessCount = state.readiness?.monitors?.size ?: 0
    val readinessComplete = state.readiness?.monitors?.count { it.complete } ?: 0
    val connectionTitle = when {
        !state.connected -> "Нет подключения"
        state.reconnecting -> "Восстановление связи"
        state.busy -> "Выполняется операция"
        state.ecuResponding == true -> "ЭБУ на связи"
        state.ecuResponding == false -> "ЭБУ не отвечает"
        else -> "Адаптер подключён"
    }
    val connectionColor = when {
        !state.connected || state.ecuResponding == false -> TorqmaxPalette.warning
        state.busy || state.reconnecting || state.ecuResponding == null -> TorqmaxPalette.champagneBright
        else -> TorqmaxPalette.success
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TorqmaxPalette.background)
            .testTag("home_dashboard_list"),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp, top = 12.dp, end = 16.dp, bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "ДИАГНОСТИКА",
                        color = TorqmaxPalette.ivory,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("home_product_title")
                    )
                    Text(
                        "СИСТЕМА ДИАГНОСТИКИ АВТОМОБИЛЯ",
                        color = TorqmaxPalette.muted,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp
                    )
                }
                Surface(
                    onClick = onGarageClick,
                    shape = CircleShape,
                    color = TorqmaxPalette.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
                ) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CarRepair, contentDescription = "Гараж", tint = TorqmaxPalette.ivory)
                    }
                }
                Surface(
                    onClick = onSettingsClick,
                    shape = CircleShape,
                    color = TorqmaxPalette.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
                ) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Settings, contentDescription = "Настройки", tint = TorqmaxPalette.ivory)
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ВЫБОР ОТЕЧЕСТВЕННОГО АВТОМОБИЛЯ И ЭБУ", color = TorqmaxPalette.champagneBright, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        state.diagnosticProfiles.firstOrNull { it.id == state.selectedDiagnosticProfileId }?.name ?: "Стандартный OBD-II",
                        color = TorqmaxPalette.ivory, fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                    )
                    Text("ВАЗ / Lada • ГАЗ • УАЗ. Выбор профиля не означает, что ЭБУ уже обнаружен.", color = TorqmaxPalette.muted, fontSize = 11.sp)
                    Button(onClick = { showDomesticEcuPicker = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Марка и блок управления")
                    }
                    Button(onClick = onAutoDetectEcu, enabled = state.connected && !state.busy, modifier = Modifier.fillMaxWidth()) {
                        Text("Автоопределение ЭБУ")
                    }
                    val selectedProfile = state.diagnosticProfiles.firstOrNull { it.id == state.selectedDiagnosticProfileId }
                    Text(
                        when {
                            selectedProfile == null -> "Профиль не найден"
                            selectedProfile.verified -> "ПРОФИЛЬ ПРОВЕРЕН • ${selectedProfile.protocol.uppercase()}"
                            else -> "Профиль выбран • ${selectedProfile.protocol.uppercase()} • ожидается ответ ЭБУ"
                        },
                        color = if (selectedProfile?.verified == true) TorqmaxPalette.success else TorqmaxPalette.warning,
                        fontSize = 10.sp
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(TorqmaxPalette.surfaceRaised, TorqmaxPalette.surface)
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CarRepair,
                            contentDescription = null,
                            tint = TorqmaxPalette.champagneBright,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            "СТАТУС ПОДКЛЮЧЕНИЯ",
                            color = TorqmaxPalette.muted,
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                connectionTitle,
                                color = connectionColor,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                state.connectionLabel ?: "Подключите адаптер ELM327",
                                color = TorqmaxPalette.muted,
                                fontSize = 13.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(
                                    connectionColor,
                                    CircleShape
                                )
                        )
                    }
                    if (state.connected && state.ecuResponding == false) {
                        Text(
                            "Адаптер подключён • ожидание ответа ЭБУ",
                            color = TorqmaxPalette.warning,
                            fontSize = 12.sp
                        )
                    } else if (state.connected && state.ecuResponding == true) {
                        Text("Ответ ЭБУ получен", color = TorqmaxPalette.success, fontSize = 12.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        StatusChip(
                            text = if (state.connected) "АДАПТЕР ONLINE" else "АДАПТЕР OFFLINE",
                            color = if (state.connected) TorqmaxPalette.success else TorqmaxPalette.muted
                        )
                        StatusChip(
                            text = when (state.ecuResponding) {
                                true -> "ЭБУ ONLINE"
                                false -> "НЕТ ОТВЕТА ЭБУ"
                                null -> "ОЖИДАЕТСЯ ОТВЕТ ЭБУ"
                            },
                            color = when (state.ecuResponding) {
                                true -> TorqmaxPalette.success
                                false -> TorqmaxPalette.warning
                                null -> TorqmaxPalette.muted
                            }
                        )
                        StatusChip(
                            text = "${state.readings.size} PID",
                            color = TorqmaxPalette.champagneBright
                        )
                    }
                    Button(
                        onClick = onReconnectClick,
                        enabled = !state.connected && !state.busy,
                        modifier = Modifier.fillMaxWidth().testTag("home_reconnect_action"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            when {
                                state.busy -> "Подключение…"
                                state.connected -> "Адаптер подключён"
                                else -> "Подключиться заново"
                            }
                        )
                    }
                    Text(
                        "K-Line (ВАЗ / ГАЗ / УАЗ): рекомендуется ELM327 v1.5 на PIC18F25K80 — Bluetooth, Wi-Fi или USB.",
                        color = TorqmaxPalette.muted,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        item {
            val now = System.currentTimeMillis()
            val metrics = listOf(
                DashboardMetric("ОБОРОТЫ", (state.readings["VAZ_KWP_RPM"] ?: state.readings["0C"])?.value, "об/мин",
                    state.readingUpdatedAtMillis["VAZ_KWP_RPM"] ?: state.readingUpdatedAtMillis["0C"], now, 0),
                DashboardMetric("СКОРОСТЬ", state.readings["0D"]?.value, "км/ч", state.readingUpdatedAtMillis["0D"], now, 0),
                DashboardMetric("ТЕМПЕРАТУРА ОЖ", (state.readings["VAZ_KWP_COOLANT"] ?: state.readings["05"])?.value, "°C",
                    state.readingUpdatedAtMillis["VAZ_KWP_COOLANT"] ?: state.readingUpdatedAtMillis["05"], now, 1),
                DashboardMetric("НАПРЯЖЕНИЕ АКБ",
                    (state.readings["VAZ_KWP_VOLTAGE"] ?: state.readings["42"])?.value, "В",
                    state.readingUpdatedAtMillis["VAZ_KWP_VOLTAGE"] ?: state.readingUpdatedAtMillis["42"], now, 1)
            )
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    metrics.take(2).forEach { metric ->
                        DashboardMetricCard(metric, Modifier.weight(1f))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    metrics.drop(2).forEach { metric ->
                        DashboardMetricCard(metric, Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            val chartPids = listOf("0C", "0D", "05", "0F", "11", "42")
                .filter { pid -> state.readings.containsKey(pid) }
                .take(4)
            val chartSeries = chartPids.map { pid ->
                TorqmaxChartSeries(
                    key = state.readings[pid]?.name ?: "PID $pid",
                    samples = state.liveHistory.mapNotNull { sample ->
                        sample.values[pid]?.let { sample.timestampMillis to it }
                    }
                )
            }
            val secondaryReadings = state.readings.values
                .filterNot { it.pid in setOf("0C", "0D", "05", "42") }
                .sortedBy { it.pid }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
            ) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("ТЕКУЩАЯ ТЕЛЕМЕТРИЯ", color = TorqmaxPalette.champagneBright, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("Один поток • реальные ответы ЭБУ", color = TorqmaxPalette.muted, fontSize = 11.sp)
                        }
                        Text(state.liveHistory.size.toString() + " отсчётов", color = TorqmaxPalette.muted, fontSize = 10.sp)
                    }
                    if (chartSeries.isEmpty() || chartSeries.none { it.samples.size >= 2 }) {
                        Text(
                            if (!state.connected) "График недоступен: адаптер не подключён."
                            else if (state.ecuResponding != true) "График ожидает подтверждённого ответа ЭБУ."
                            else "Накопление реальных отсчётов. Для графика нужны минимум две точки.",
                            color = TorqmaxPalette.muted, fontSize = 12.sp
                        )
                    } else {
                        TorqmaxTelemetryChart(chartSeries = chartSeries, chartHeight = 190.dp, eventMarkers = state.telemetryEventMarkers)
                        Text(chartPids.joinToString("  •  ") { pid -> state.readings[pid]?.name ?: "PID $pid" }, color = TorqmaxPalette.muted, fontSize = 10.sp)
                    }
                    androidx.compose.material3.HorizontalDivider(color = TorqmaxPalette.border)
                    Text("ОСТАЛЬНЫЕ ПАРАМЕТРЫ", color = TorqmaxPalette.muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    if (secondaryReadings.isEmpty()) {
                        Text("Другие параметры пока не получены от ЭБУ.", color = TorqmaxPalette.subdued, fontSize = 11.sp)
                    } else {
                        secondaryReadings.forEach { reading ->
                            val updatedAt = state.readingUpdatedAtMillis[reading.pid]
                            val age = updatedAt?.let { (System.currentTimeMillis() - it).coerceAtLeast(0L) }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(reading.name, color = TorqmaxPalette.ivory, fontSize = 12.sp)
                                    Text("PID " + reading.pid, color = TorqmaxPalette.subdued, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                }
                                Text("%.2f %s".format(reading.value, reading.unit), color = if (age == null || age >= 15_000L) TorqmaxPalette.warning else TorqmaxPalette.ivory, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                Text(age?.let { if (it < 2_000L) "LIVE" else (it / 1_000L).toString() + "с" } ?: "—", color = TorqmaxPalette.muted, fontSize = 9.sp)
                            }
                        }
                    }
                    state.kwpRawParameterResponse?.let { raw ->
                        androidx.compose.material3.HorizontalDivider(color = TorqmaxPalette.border)
                        Text("M74 • RAW 21 01", color = TorqmaxPalette.champagneBright, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(raw, color = TorqmaxPalette.ivory, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                    TextButton(onClick = onLiveDataClick, modifier = Modifier.align(Alignment.End)) { Text("Все датчики и графики") }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("СХЕМА МОДУЛЕЙ АВТОМОБИЛЯ", color = TorqmaxPalette.champagne, fontSize = 10.sp, letterSpacing = 1.2.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        modules.take(2).forEach { module ->
                            ModuleTile(module, Modifier.weight(1f), state) { selectedModule = module }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        modules.drop(2).forEach { module ->
                            ModuleTile(module, Modifier.weight(1f), state) { selectedModule = module }
                        }
                    }
                    Text(
                        "Нажмите блок для диагностики. Роль ECU подтверждается данными автомобиля, а не угадывается по CAN-адресу.",
                        color = TorqmaxPalette.muted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        item {
            Surface(
                onClick = onSettingsClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = TorqmaxPalette.surfaceRaised,
                border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(42.dp).background(
                            TorqmaxPalette.champagne.copy(alpha = 0.14f),
                            RoundedCornerShape(13.dp)
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.SettingsBluetooth,
                            contentDescription = null,
                            tint = TorqmaxPalette.champagneBright
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            if (state.connected) "Настройки подключения" else "Подключить адаптер ELM327",
                            color = TorqmaxPalette.ivory,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Bluetooth · Wi-Fi · USB и параметры связи",
                            color = TorqmaxPalette.muted,
                            fontSize = 11.sp
                        )
                    }
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = null,
                        tint = TorqmaxPalette.champagneBright
                    )
                }
            }
        }

        item {
            Text(
                "БЫСТРЫЙ ДОСТУП",
                color = TorqmaxPalette.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardTile(
                    modifier = Modifier.weight(1f),
                    title = "Данные",
                    subtitle = "${state.readings.size} параметров",
                    icon = Icons.Default.Speed,
                    color = TorqmaxPalette.champagneBright,
                    onClick = onLiveDataClick
                )
                DashboardTile(
                    modifier = Modifier.weight(1f),
                    title = "Ошибки",
                    subtitle = if (troubleCodesKnown) "${state.troubleCodes.size} кодов" else "Не проверено",
                    icon = Icons.Default.ErrorOutline,
                    color = if (state.troubleCodes.isNotEmpty()) TorqmaxPalette.danger else TorqmaxPalette.success,
                    onClick = onErrorsClick
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardTile(
                    modifier = Modifier.weight(1f),
                    title = "Проверка ЭБУ",
                    subtitle = state.healthScanMessage,
                    icon = Icons.Default.CheckCircle,
                    color = TorqmaxPalette.success,
                    onClick = onRunHealthCheck
                )
                DashboardTile(
                    modifier = Modifier.weight(1f).testTag("home_tools_action"),
                    title = "Инструменты",
                    subtitle = "Диагностика и сервис",
                    icon = Icons.Default.Tune,
                    color = TorqmaxPalette.warning,
                    onClick = onToolsClick
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardTile(
                    modifier = Modifier.weight(1f),
                    title = if (state.isRecording) "Остановить запись" else "Запись сеанса",
                    subtitle = if (state.isRecording) "Идёт сохранение телеметрии" else "Сохранить поездку и измерения",
                    icon = Icons.Default.Bolt,
                    color = if (state.isRecording) TorqmaxPalette.danger else TorqmaxPalette.champagneBright,
                    onClick = onToggleRecording
                )
                DashboardTile(
                    modifier = Modifier.weight(1f),
                    title = "Сканировать системы",
                    subtitle = state.vehicleSystemScanMessage,
                    icon = Icons.Default.CarRepair,
                    color = TorqmaxPalette.warning,
                    onClick = onScanVehicleSystems
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("ИДЕНТИФИКАЦИЯ ЭБУ", color = TorqmaxPalette.champagneBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    val identification = state.ecuIdentification
                    val hasIdentity = state.vehicleVin != null || identification != null ||
                        state.kwpEcuIdentificationAscii != null || state.kwpEcuIdentificationRaw != null
                    val ecuVoltage = state.readings["VAZ_KWP_VOLTAGE"] ?: state.readings["42"]
                    if (!hasIdentity) {
                        Text(
                            if (state.connected) "Паспорт ЭБУ считывается автоматически после подключения. Если блок не поддерживает стандартный паспорт, поля останутся пустыми."
                            else "Подключите адаптер для автоматического чтения паспорта ЭБУ.",
                            color = TorqmaxPalette.muted,
                            fontSize = 12.sp
                        )
                    } else {
                        state.vehicleVin?.let { Text("VIN: $it", color = TorqmaxPalette.ivory, fontSize = 12.sp) }
                        identification?.ecuName?.let { Text("Имя ЭБУ: $it", color = TorqmaxPalette.ivory, fontSize = 12.sp) }
                        identification?.calibrationIds?.forEach { Text("Calibration ID: $it", color = TorqmaxPalette.ivory, fontSize = 12.sp) }
                        identification?.calibrationVerificationNumbers?.forEach { Text("CVN: $it", color = TorqmaxPalette.ivory, fontSize = 12.sp) }
                        identification?.partNumbers?.forEach { Text("Номер блока: $it", color = TorqmaxPalette.ivory, fontSize = 12.sp) }
                        identification?.softwareVersions?.forEach { Text("Версия ПО: $it", color = TorqmaxPalette.ivory, fontSize = 12.sp) }
                        if (state.vehicleVin == null) {
                            identification?.vinCandidates?.forEach { Text("Кандидат VIN: $it", color = TorqmaxPalette.muted, fontSize = 11.sp) }
                        }
                        state.kwpEcuIdentificationAscii?.let { Text("Паспорт ВАЗ KWP2000: $it", color = TorqmaxPalette.success, fontSize = 12.sp) }
                        state.kwpEcuIdentificationRaw?.let {
                            Text("HEX: $it", color = TorqmaxPalette.muted, fontSize = 10.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                        }
                    }
                    ecuVoltage?.let {
                        Text(
                            "Напряжение АКБ: %.1f %s".format(it.value, it.unit),
                            color = TorqmaxPalette.ivory,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = TorqmaxPalette.champagneBright)
                        Text(
                            "Готовность систем",
                            color = TorqmaxPalette.ivory,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 9.dp)
                        )
                    }
                    when {
                        state.readiness == null -> Text(
                            "Данные мониторов готовности пока не получены",
                            color = TorqmaxPalette.muted,
                            fontSize = 12.sp
                        )
                        readinessCount == 0 -> Text(
                            "ЭБУ не сообщил поддерживаемые мониторы",
                            color = TorqmaxPalette.muted,
                            fontSize = 12.sp
                        )
                        else -> Text(
                            "$readinessComplete из $readinessCount мониторов готовы",
                            color = TorqmaxPalette.ivory,
                            fontSize = 13.sp
                        )
                    }
                    Text(
                        if (state.healthScanCompletedAtMillis == null) "Комплексная проверка не завершена" else state.healthScanMessage,
                        color = TorqmaxPalette.muted,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }

    if (showDomesticEcuPicker) {
        val makeKey = when (selectedDomesticMake) {
            "ВАЗ / Lada" -> "vaz"
            "ГАЗ" -> "gaz"
            "УАЗ" -> "uaz"
            else -> ""
        }
        val profilesForMake = state.diagnosticProfiles
            .filter { makeKey in it.makes && it.system == selectedDomesticSystem }
            .distinctBy { it.id }
        AlertDialog(
            onDismissRequest = { showDomesticEcuPicker = false },
            title = { Text("Марка и блок управления") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().height(440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ВАЗ / Lada", "ГАЗ", "УАЗ").forEach { make ->
                        Button(onClick = { selectedDomesticMake = make }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (selectedDomesticMake == make) "✓ $make" else make)
                        }
                    }
                    Text("СИСТЕМА АВТОМОБИЛЯ", color = TorqmaxPalette.champagneBright, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    listOf("Двигатель", "ABS", "ЭУР", "Электропакет", "SRS", "Климат").forEach { system ->
                        TextButton(onClick = { selectedDomesticSystem = system }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (selectedDomesticSystem == system) "● $system" else system)
                        }
                    }
                    Text("ДОСТУПНЫЕ ПРОФИЛИ", color = TorqmaxPalette.champagneBright, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    profilesForMake.forEach { profile ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onSelectDiagnosticProfile(profile.id)
                                showDomesticEcuPicker = false
                            },
                            colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surfaceRaised),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (profile.id == state.selectedDiagnosticProfileId) TorqmaxPalette.champagneBright else TorqmaxPalette.border
                            )
                        ) {
                            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(profile.name, color = TorqmaxPalette.ivory, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("${profile.protocol.uppercase()} • ${if (profile.verified) "ПРОВЕРЕН" else "КАНДИДАТ / НЕ ВЕРИФИЦИРОВАН"}", color = if (profile.verified) TorqmaxPalette.success else TorqmaxPalette.warning, fontSize = 9.sp)
                            }
                        }
                    }
                    if (profilesForMake.isEmpty()) {
                        Text("Профиль для выбранной системы пока не добавлен.", color = TorqmaxPalette.muted, fontSize = 12.sp)
                    }
                    Text("Автоопределение: M74 KWP — паспорт 21 80 после 50 81; CAN/UDS — F187/F190 только на адресах, ранее подтверждённых сканированием ECU; иначе используется базовая идентификация OBD-II. Неподтверждённые CAN-ID не угадываются.", color = TorqmaxPalette.muted, fontSize = 11.sp)
                }
            },
            confirmButton = { TextButton(onClick = { showDomesticEcuPicker = false }) { Text("Закрыть") } }
        )
    }

    selectedModule?.let { module ->
        val isM74Kwp = module.code == "D" &&
            state.selectedDiagnosticProfileId == "lada-m74-kwp2000" &&
            (state.detectedLinkProtocol == DetectedLinkProtocol.KWP2000_FAST_INIT ||
                state.detectedLinkProtocol == DetectedLinkProtocol.KWP2000_5_BAUD)
        val moduleEcus = state.vehicleSystemScanResults.filter { module.matchesEcu(it.candidate.displayName) }
        val canScan = state.detectedLinkProtocol == DetectedLinkProtocol.CAN_11BIT_500K ||
            state.detectedLinkProtocol == DetectedLinkProtocol.CAN_11BIT_250K
        AlertDialog(
            onDismissRequest = { selectedModule = null },
            title = { Text("${module.code}  /  ${module.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Выберите подтверждённый блок. Приложение не присваивает роль ECU только по номеру адреса.",
                        color = TorqmaxPalette.muted,
                        fontSize = 12.sp
                    )
                    if (isM74Kwp) {
                        Button(
                            onClick = onReadM74EcuPassport,
                            enabled = state.connected && !state.busy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Паспорт ЭБУ ВАЗ • KWP 21 80")
                        }
                        state.kwpEcuIdentificationAscii?.let {
                            Text(it, color = TorqmaxPalette.success, fontSize = 12.sp)
                        }
                        state.kwpEcuIdentificationRaw?.let {
                            Text(it, color = TorqmaxPalette.muted, fontSize = 10.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                        }
                    } else if (moduleEcus.isNotEmpty()) {
                        moduleEcus.forEach { ecu ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surfaceRaised),
                                border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
                            ) {
                                Column(Modifier.fillMaxWidth().padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(ecu.candidate.displayName, color = TorqmaxPalette.ivory, fontSize = 12.sp)
                                    Text(
                                        "0x${ecu.candidate.requestCanId} → 0x${ecu.candidate.responseCanId} • DTC: ${ecu.dtcs.size}",
                                        color = TorqmaxPalette.champagne,
                                        fontSize = 10.sp,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                    )
                                    ecu.dtcs.take(4).forEach { dtc ->
                                        Text(dtc.code, color = TorqmaxPalette.warning, fontSize = 11.sp)
                                    }
                                    state.vehicleEcuPassports[ecu.candidate.requestCanId].orEmpty().forEach { (did, raw) ->
                                        Text("$did: $raw", color = TorqmaxPalette.muted, fontSize = 10.sp)
                                    }
                                    TextButton(
                                        onClick = { onReadVehicleEcuPassport(ecu.candidate.requestCanId) },
                                        enabled = state.connected && !state.busy
                                    ) { Text("Прочитать паспорт ECU") }
                                }
                            }
                        }
                    } else {
                        Text(
                            if (canScan) "Подтверждённые ECU ещё не найдены. Выполните безопасное сканирование CAN 11 бит."
                            else "Для этого протокола нет подтверждённой процедуры автоматического поиска этого блока.",
                            color = TorqmaxPalette.muted,
                            fontSize = 12.sp
                        )
                        if (canScan) {
                            Button(
                                onClick = onScanVehicleSystems,
                                enabled = state.connected && !state.busy,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Сканировать ECU") }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedModule = null }) { Text("Закрыть") }
            }
        )
    }
}

private data class DashboardMetric(
    val title: String,
    val value: Double?,
    val unit: String,
    val updatedAtMillis: Long?,
    val nowMillis: Long,
    val precision: Int
)

@Composable
private fun DashboardMetricCard(metric: DashboardMetric, modifier: Modifier = Modifier) {
    val ageMillis = metric.updatedAtMillis?.let { (metric.nowMillis - it).coerceAtLeast(0L) }
    val ageLabel = when {
        ageMillis == null -> "НЕТ ДАННЫХ ОТ ЭБУ"
        ageMillis < 2_000L -> "ОБНОВЛЕНО СЕЙЧАС"
        ageMillis < 60_000L -> "ОБНОВЛЕНО ${ageMillis / 1_000L} С НАЗАД"
        else -> "УСТАРЕВШЕЕ • ${ageMillis / 60_000L} МИН НАЗАД"
    }
    val isStale = ageMillis != null && ageMillis >= 15_000L
    val valueColor = when {
        metric.value == null -> TorqmaxPalette.subdued
        isStale -> TorqmaxPalette.warning
        else -> TorqmaxPalette.ivory
    }
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                metric.title,
                color = TorqmaxPalette.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.35.sp,
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (metric.value != null) {
                    Text(
                        when (metric.precision) {
                            1 -> "%.1f".format(metric.value)
                            else -> "%.0f".format(metric.value)
                        },
                        color = valueColor,
                        fontSize = 29.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                } else {
                    Text(
                        "Нет данных",
                        color = TorqmaxPalette.subdued,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
                Text(
                    metric.unit,
                    color = TorqmaxPalette.muted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Text(
                ageLabel,
                color = if (isStale) TorqmaxPalette.warning else TorqmaxPalette.subdued,
                fontSize = 8.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

private data class HomeModule(val code: String, val title: String, val subtitle: String)

@Composable
private fun ModuleTile(module: HomeModule, modifier: Modifier, state: ElmUiState, onClick: () -> Unit) {
    val discovered = state.vehicleSystemScanResults.any { module.matchesEcu(it.candidate.displayName) }
    val (status, statusColor) = when {
        module.code == "D" && state.ecuResponding == true -> "ЭБУ ОТВЕЧАЕТ" to TorqmaxPalette.success
        module.code == "D" && state.ecuResponding == false -> "НЕТ ОТВЕТА" to TorqmaxPalette.danger
        discovered -> "ЭБУ ОБНАРУЖЕН" to TorqmaxPalette.success
        !state.connected -> "АДАПТЕР OFFLINE" to TorqmaxPalette.muted
        else -> "НЕ ПРОВЕРЕН" to TorqmaxPalette.warning
    }
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surfaceRaised),
        border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(module.code, color = TorqmaxPalette.champagneBright, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Box(Modifier.size(7.dp).background(statusColor, CircleShape))
            }
            Text(module.title, color = TorqmaxPalette.ivory, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(module.subtitle, color = TorqmaxPalette.muted, fontSize = 10.sp, maxLines = 2)
            StatusChip(status, statusColor)
        }
    }
}

private fun HomeModule.matchesEcu(displayName: String): Boolean {
    val name = displayName.lowercase()
    return when (code) {
        "D" -> listOf("двиг", "engine", "ecm", "pcm", "мотор").any { token -> name.contains(token) }
        "T" -> listOf("трансм", "transmission", "tcm", "gear").any { token -> name.contains(token) }
        "A" -> listOf("abs", "торм", "brake", "esp").any { token -> name.contains(token) }
        "P" -> listOf("эур", "eps", "steer", "рулев").any { token -> name.contains(token) }
        "B" -> listOf("электропакет", "цбкэ", "bcm", "body", "кузов").any { token -> name.contains(token) }
        else -> false
    }
}

@Composable
private fun StatusChip(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(50),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.28f))
    ) {
        Text(
            text,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun DashboardTile(
    modifier: Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(23.dp))
            Text(title, color = TorqmaxPalette.ivory, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                color = TorqmaxPalette.muted,
                fontSize = 11.sp,
                maxLines = 2
            )
        }
    }
}


@Composable
private fun OptitronGauge(
    title: String,
    value: String,
    unit: String,
    fraction: Float,
    modifier: Modifier = Modifier
) {
    val hasReading = value != "—"
    val animated by animateFloatAsState(
        targetValue = if (hasReading) fraction else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 220f),
        label = "telemetry-meter"
    )
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title,
                color = TorqmaxPalette.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.55.sp
            )
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    value,
                    color = if (hasReading) TorqmaxPalette.ivory else TorqmaxPalette.subdued,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
                Text(unit, color = TorqmaxPalette.muted, fontSize = 11.sp,
                    modifier = Modifier.padding(bottom = 4.dp))
            }
            Canvas(Modifier.fillMaxWidth().height(4.dp)) {
                val radius = 2.dp.toPx()
                drawRoundRect(
                    color = TorqmaxPalette.border,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius)
                )
                if (hasReading) {
                    drawRoundRect(
                        color = TorqmaxPalette.champagneBright,
                        size = androidx.compose.ui.geometry.Size(size.width * animated, size.height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius)
                    )
                }
            }
            if (!hasReading) {
                Text("Нет данных от ЭБУ", color = TorqmaxPalette.subdued, fontSize = 10.sp)
            }
        }
    }
}
