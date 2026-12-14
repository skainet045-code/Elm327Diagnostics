package com.example.elmdiag.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.elmdiag.data.TripComputerSettings
import com.example.elmdiag.domain.AccelerationRunEngine
import com.example.elmdiag.domain.FuelRateSource
import com.example.elmdiag.domain.TripComputerEngine
import com.example.elmdiag.domain.TripComputerInput
import com.example.elmdiag.domain.TripFuelType
import com.example.elmdiag.ui.MainViewModel
import com.example.elmdiag.ui.TelemetryDataSource
import com.example.elmdiag.ui.theme.AccentBlue
import com.example.elmdiag.ui.theme.AppBackground
import com.example.elmdiag.ui.theme.CardSurface
import com.example.elmdiag.ui.theme.PrimaryText
import com.example.elmdiag.ui.theme.SecondaryText
import com.example.elmdiag.ui.theme.StatusError
import com.example.elmdiag.ui.theme.StatusWarning
import java.util.Locale


@Composable
fun BatteryTestDialog(viewModel: MainViewModel, onDismiss: () -> Unit) {
    val state by viewModel.state.collectAsState()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = AppBackground) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("ТЕСТ АККУМУЛЯТОРА И ГЕНЕРАТОРА", color = AccentBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(state.batteryTestMessage, color = PrimaryText, fontSize = 14.sp)
                Text("Источник: ${state.batteryTest.voltageSource ?: "не определён"}", color = SecondaryText, fontSize = 11.sp)
                MetricCard("Напряжение покоя", state.batteryTest.restingVoltage?.let { "%.2f В".format(Locale.US, it) } ?: "—")
                MetricCard("Минимум при пуске", state.batteryTest.crankingMinimumVoltage?.let { "%.2f В".format(Locale.US, it) } ?: "—")
                MetricCard("Зарядка на ХХ", state.batteryTest.chargingVoltage?.let { "%.2f В".format(Locale.US, it) } ?: "—")
                Text(
                    "Порог АКБ по минимуму при пуске: ≥9,6 В — норма; 8,5–9,5 В — подзарядить; ниже 8,5 В — критично. Генератор: 13,6–14,5 В — норма; ниже 13,4 В — недозаряд; выше 14,8 В — перезаряд. Промежутки — пограничные.",
                    color = SecondaryText,
                    fontSize = 11.sp
                )
                Text(
                    "Для этапа пуска нужен помощник. Не отвлекайтесь от безопасного управления автомобилем; измерение через ELM327 может не поймать очень короткий провал напряжения.",
                    color = StatusWarning,
                    fontSize = 11.sp
                )
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.captureBatteryStage("rest") }, enabled = state.connected && !state.busy, modifier = Modifier.weight(1f)) { Text("Покой") }
                    OutlinedButton(onClick = { viewModel.captureBatteryStage("crank") }, enabled = state.connected && !state.busy, modifier = Modifier.weight(1f)) { Text("Пуск • 10 с") }
                    OutlinedButton(onClick = { viewModel.captureBatteryStage("idle") }, enabled = state.connected && !state.busy, modifier = Modifier.weight(1f)) { Text("Зарядка") }
                }
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Закрыть") }
            }
        }
    }
}

@Composable
fun AccelerationTimerDialog(viewModel: MainViewModel, onDismiss: () -> Unit) {
    val state by viewModel.state.collectAsState()
    DisposableEffect(viewModel) {
        viewModel.setDrivingToolPolling("acceleration")
        onDispose { viewModel.restoreDrivingToolPolling() }
    }
    val engine = remember { AccelerationRunEngine() }
    var snapshot by remember { mutableStateOf(engine.snapshot()) }
    var savedTargets by remember { mutableStateOf(emptySet<Int>()) }
    val sample = state.latestLiveSample

    LaunchedEffect(sample?.timestampMillis, state.connected, state.dataSource) {
        if (state.connected && state.dataSource == TelemetryDataSource.REAL_ECU && sample != null) {
            val speed = sample.values["0D"]
            if (speed != null) {
                val previous = snapshot
                val next = engine.addSpeedSample(sample.timestampMillis, speed)
                if (previous.isRunning && !next.isRunning && !next.isComplete &&
                    next.timeTo60Millis == null && next.timeTo80Millis == null
                ) {
                    savedTargets = emptySet()
                }
                snapshot = next
                listOf(60 to next.timeTo60Millis, 80 to next.timeTo80Millis, 100 to next.timeTo100Millis)
                    .forEach { (target, time) ->
                        if (time != null && target !in savedTargets) {
                            viewModel.saveBestAccelerationRecord(target, time)
                            savedTargets = savedTargets + target
                        }
                    }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = AppBackground) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("ЗАМЕР РАЗГОНА", color = AccentBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(
                    when {
                        !state.connected -> "Подключите адаптер и дождитесь данных ЭБУ"
                        state.dataSource != TelemetryDataSource.REAL_ECU -> "Замер доступен только по реальным данным ЭБУ"
                        snapshot.isComplete -> "Замер 0–100 км/ч завершён"
                        sample?.values?.get("0D") == null -> "Нет свежего PID 0D от ЭБУ"
                        snapshot.isRunning -> "Идёт замер по скорости ЭБУ"
                        else -> "Ожидание полной остановки и начала движения"
                    },
                    color = SecondaryText,
                    fontSize = 13.sp
                )
                Text(
                    "Скорость: " + sample?.values?.get("0D")?.takeIf { state.connected && state.dataSource == TelemetryDataSource.REAL_ECU }?.let { "%.1f км/ч".format(Locale.US, it) }.orEmpty().ifBlank { "нет данных" },
                    color = PrimaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                listOf(
                    Triple("0–60 км/ч", snapshot.timeTo60Millis, state.accelerationRecords.zeroTo60Millis),
                    Triple("0–80 км/ч", snapshot.timeTo80Millis, state.accelerationRecords.zeroTo80Millis),
                    Triple("0–100 км/ч", snapshot.timeTo100Millis, state.accelerationRecords.zeroTo100Millis)
                ).forEach { (label, current, best) ->
                    Card(colors = CardDefaults.cardColors(containerColor = CardSurface), shape = RoundedCornerShape(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(label, color = PrimaryText, fontWeight = FontWeight.SemiBold)
                                Text("Рекорд: ${formatSeconds(best)}", color = SecondaryText, fontSize = 11.sp)
                            }
                            Text(formatSeconds(current), color = AccentBlue, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text(
                    "Автостарт фиксируется только после полученного от ЭБУ значения скорости не выше 1 км/ч. При отсутствии PID 0D время не рассчитывается.",
                    color = SecondaryText,
                    fontSize = 11.sp
                )
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            engine.reset()
                            snapshot = engine.snapshot()
                            savedTargets = emptySet()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Сброс / новый замер") }
                    Button(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Закрыть") }
                }
            }
        }
    }
}

@Composable
fun TripComputerDialog(viewModel: MainViewModel, onDismiss: () -> Unit) {
    val state by viewModel.state.collectAsState()
    DisposableEffect(viewModel) {
        viewModel.setDrivingToolPolling("trip")
        onDispose { viewModel.restoreDrivingToolPolling() }
    }
    val engine = remember { TripComputerEngine() }
    var snapshot by remember { mutableStateOf(engine.snapshot()) }
    val settings = state.tripComputerSettings
    var fuelMenuExpanded by remember { mutableStateOf(false) }
    var fuelPriceText by remember(settings.fuelPriceRublesPerUnit) {
        mutableStateOf(settings.fuelPriceRublesPerUnit.toString())
    }
    var correctionText by remember(settings.fuelFlowCorrectionFactor) {
        mutableStateOf(settings.fuelFlowCorrectionFactor.toString())
    }
    val sample = state.latestLiveSample
    val hasRealSample = state.connected && state.dataSource == TelemetryDataSource.REAL_ECU && sample != null
    val hasFuelRateSample = hasRealSample && sample?.values?.containsKey("5E") == true
    val hasMafSample = hasRealSample && sample?.values?.containsKey("10") == true
    val hasFuelFlowSample = hasFuelRateSample || hasMafSample
    val hasSpeedSample = hasRealSample && sample?.values?.containsKey("0D") == true

    LaunchedEffect(settings.fuelPriceRublesPerUnit, settings.fuelFlowCorrectionFactor) {
        engine.setFuelPriceRublesPerUnit(settings.fuelPriceRublesPerUnit)
        engine.setFuelFlowCorrectionFactor(settings.fuelFlowCorrectionFactor)
        snapshot = engine.snapshot()
    }
    LaunchedEffect(sample?.timestampMillis, state.connected, state.dataSource) {
        if (state.connected && state.dataSource == TelemetryDataSource.REAL_ECU && sample != null) {
            val values = sample.values
            if (values.containsKey("0D") || values.containsKey("0C") || values.containsKey("10") || values.containsKey("5E")) {
                snapshot = engine.addSample(
                    TripComputerInput(
                        timestampMillis = sample.timestampMillis,
                        speedKmh = values["0D"],
                        rpm = values["0C"],
                        mafGramsPerSecond = values["10"],
                        fuelRateLitersPerHour = values["5E"]
                    )
                )
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = AppBackground) {
            Column(
                modifier = Modifier.fillMaxSize().padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("БОРТОВОЙ КОМПЬЮТЕР", color = AccentBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (state.connected && state.dataSource == TelemetryDataSource.REAL_ECU && sample != null) {
                        when (snapshot.fuelRateSource) {
                            FuelRateSource.FUEL_RATE_PID -> "Расход по Fuel Rate ЭБУ (PID 5E)"
                            FuelRateSource.MAF -> "Расход рассчитан по MAF (PID 10)"
                            else -> "Нет данных Fuel Rate (PID 5E) и MAF (PID 10): расход не рассчитывается"
                        }
                    } else "Ожидание реальных данных ЭБУ",
                    color = SecondaryText,
                    fontSize = 11.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        OutlinedButton(onClick = { fuelMenuExpanded = true }) { Text(settings.fuelType.title) }
                        DropdownMenu(expanded = fuelMenuExpanded, onDismissRequest = { fuelMenuExpanded = false }) {
                            TripFuelType.values().forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type.title) },
                                    onClick = { fuelMenuExpanded = false; viewModel.updateTripComputerSettings(settings.copy(fuelType = type)) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = fuelPriceText,
                        onValueChange = { fuelPriceText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(10) },
                        label = { Text("Цена, ${settings.fuelType.priceUnit}") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = correctionText,
                        onValueChange = { correctionText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(6) },
                        label = { Text("Коэффициент") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Text("Коэффициент задаётся по калибровке автомобиля/ГБО; значение по умолчанию 1,0 не является подтверждённой поправкой.", color = SecondaryText, fontSize = 10.sp)
                Button(
                    onClick = {
                        val price = fuelPriceText.replace(',', '.').toDoubleOrNull()
                        val correction = correctionText.replace(',', '.').toDoubleOrNull()
                        if (price != null && price >= 0.0 && correction != null && correction in 0.1..3.0) {
                            viewModel.updateTripComputerSettings(
                                TripComputerSettings(settings.fuelType, price, correction)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Сохранить топливо и коэффициент") }

                val volumeUnit = if (settings.fuelType.priceUnit.endsWith("м³")) "м³" else "л"
                val rateUnit = "$volumeUnit/ч"
                val consumptionUnit = "$volumeUnit/100 км"
                MetricGridRow(
                    labelA = "Мгновенный расход",
                    valueA = formatMetric(snapshot.instantaneousFuelRateLitersPerHour.takeIf { hasFuelFlowSample }, 2, rateUnit),
                    labelB = "Расход в движении",
                    valueB = formatMetric(snapshot.instantaneousConsumptionLitersPer100Km.takeIf { hasFuelFlowSample && hasSpeedSample }, 2, consumptionUnit)
                )
                MetricGridRow(
                    labelA = "Средний расход",
                    valueA = formatMetric(snapshot.averageConsumptionLitersPer100Km, 2, consumptionUnit),
                    labelB = "Средняя скорость",
                    valueB = formatMetric(snapshot.averageSpeedKmh, 1, "км/ч")
                )
                MetricGridRow(
                    labelA = "Дистанция",
                    valueA = formatMetric(snapshot.tripDistanceKm, 2, "км"),
                    labelB = "Топливо",
                    valueB = formatMetric(snapshot.fuelUsedLiters, 3, volumeUnit)
                )
                MetricGridRow(
                    labelA = "Стоимость поездки",
                    valueA = formatMetric(snapshot.tripCostRubles, 2, "₽"),
                    labelB = "Время работы двигателя",
                    valueB = "${snapshot.engineRunningSeconds} с"
                )
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { engine.resetTrip(); snapshot = engine.snapshot() },
                        modifier = Modifier.weight(1f)
                    ) { Text("Сбросить поездку") }
                    Button(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Закрыть") }
                }
            }
        }
    }
}

@Composable
fun HudDialog(viewModel: MainViewModel, onDismiss: () -> Unit) {
    val state by viewModel.state.collectAsState()
    DisposableEffect(viewModel) {
        viewModel.setDrivingToolPolling("hud")
        onDispose { viewModel.restoreDrivingToolPolling() }
    }
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    DisposableEffect(activity) {
        val previousOrientation = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        onDispose {
            if (previousOrientation != null) activity?.requestedOrientation = previousOrientation
        }
    }

    val sample = state.latestLiveSample
    val realEcu = state.connected && state.dataSource == TelemetryDataSource.REAL_ECU
    val values = if (realEcu) sample?.values.orEmpty() else emptyMap()
    val rpm = values["0C"]
    val speed = values["0D"]
    val coolant = values["05"]
    val voltageReading = if (realEcu) state.latestSessionVoltage else null
    val voltage = voltageReading?.value
    val voltageSource = when {
        voltageReading == null -> "В • нет данных"
        voltageReading.source.contains("ATRV", ignoreCase = true) -> "В • ATRV (бортсеть)"
        else -> "В • PID 42 (ЭБУ)"
    }
    val warnings = buildList {
        if (coolant != null && coolant > 105.0) add("ВЫСОКАЯ ТЕМПЕРАТУРА ОЖ")
        if (voltage != null && voltage < 12.0) {
            add(
                if (voltageReading?.source?.contains("ATRV", ignoreCase = true) == true) {
                    "НИЗКОЕ НАПРЯЖЕНИЕ БОРТСЕТИ"
                } else {
                    "НИЗКОЕ НАПРЯЖЕНИЕ ЭБУ"
                }
            )
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window ?: activity?.window
        DisposableEffect(dialogWindow) {
            val controller = dialogWindow?.let { WindowCompat.getInsetsController(it, it.decorView) }
            val barsVisible = dialogWindow?.decorView?.let {
                ViewCompat.getRootWindowInsets(it)?.isVisible(WindowInsetsCompat.Type.systemBars())
            } ?: true
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
            onDispose {
                if (barsVisible) controller?.show(WindowInsetsCompat.Type.systemBars())
                else controller?.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        Surface(modifier = Modifier.fillMaxSize().background(AppBackground), color = AppBackground) {
            Column(
                modifier = Modifier.fillMaxSize().padding(22.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("АВТОСКАН РФ • HUD", color = AccentBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onDismiss) { Text("ВЫХОД") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HudMetric("ОБОРОТЫ", rpm?.let { "%.0f".format(Locale.US, it) } ?: "—", "об/мин", Modifier.weight(1f))
                    HudMetric("СКОРОСТЬ", speed?.let { "%.0f".format(Locale.US, it) } ?: "—", "км/ч", Modifier.weight(1f))
                    HudMetric("ОЖ", coolant?.let { "%.0f".format(Locale.US, it) } ?: "—", "°C", Modifier.weight(1f))
                    HudMetric("НАПРЯЖЕНИЕ", voltage?.let { "%.1f".format(Locale.US, it) } ?: "—", voltageSource, Modifier.weight(1f))
                }
                if (!realEcu || (values.isEmpty() && voltage == null)) {
                    Text("Нет свежих данных реального ЭБУ", color = SecondaryText, fontSize = 13.sp)
                } else if (warnings.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        warnings.forEach { Text("⚠ $it", color = StatusError, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                    }
                } else if (values.isEmpty()) {
                    Text("Доступно только напряжение; остальные PID не получены.", color = SecondaryText, fontSize = 12.sp)
                } else {
                    Text("Критические пороги не превышены по доступным данным. Отсутствующие PID не подменяются.", color = SecondaryText, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun MetricGridRow(labelA: String, valueA: String, labelB: String, valueB: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        MetricCard(labelA, valueA, Modifier.weight(1f))
        MetricCard(labelB, valueB, Modifier.weight(1f))
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = CardSurface), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, color = SecondaryText, fontSize = 10.sp)
            Text(value, color = PrimaryText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HudMetric(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = CardSurface), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = SecondaryText, fontSize = 10.sp)
            Text(value, color = PrimaryText, fontSize = 34.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(unit, color = AccentBlue, fontSize = 12.sp)
        }
    }
}

private fun formatMetric(value: Double?, digits: Int, unit: String): String =
    value?.takeIf { it.isFinite() }?.let { String.format(Locale.US, "%.${digits}f %s", it, unit) } ?: "—"

private fun formatSeconds(value: Long?): String =
    value?.let { String.format(Locale.US, "%.1f с", it / 1_000.0) } ?: "—"

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
