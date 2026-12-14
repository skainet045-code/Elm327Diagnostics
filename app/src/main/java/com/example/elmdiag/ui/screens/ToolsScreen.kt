package com.example.elmdiag.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CarRepair
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.elmdiag.ui.MainViewModel
import com.example.elmdiag.domain.CustomPidDefinition
import com.example.elmdiag.domain.OpenDiagFeatureCatalog
import com.example.elmdiag.domain.OpenDiagFeatureStatus
import com.example.elmdiag.data.EcuSystemCatalog
import com.example.elmdiag.data.EcuSystemFamily
import com.example.elmdiag.ui.theme.AccentBlue
import com.example.elmdiag.ui.theme.AppBackground
import com.example.elmdiag.ui.theme.CardBorder
import com.example.elmdiag.ui.theme.CardSurface
import com.example.elmdiag.ui.theme.PrimaryText
import com.example.elmdiag.ui.theme.SecondaryText
import com.example.elmdiag.ui.theme.StatusError
import com.example.elmdiag.ui.theme.StatusSuccess
import com.example.elmdiag.ui.theme.StatusWarning

private data class ToolAction(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun ToolsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToErrors: () -> Unit,
    onNavigateToReadiness: () -> Unit,
    onNavigateToOverview: () -> Unit,
    onNavigateToSessions: () -> Unit,
    onAdapterClick: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var showSafetyInfo by remember { mutableStateOf(false) }
    var showAdaptationInfo by remember { mutableStateOf(false) }
    var showResetConfirmation by remember { mutableStateOf(false) }
    var showUdsTools by remember { mutableStateOf(false) }
    var showTerminal by remember { mutableStateOf(false) }
    var showTerminalCommandConfirmation by remember { mutableStateOf(false) }
    var showProtocolNotes by remember { mutableStateOf<String?>(null) }
    var udsCanId by remember { mutableStateOf("7E0") }
    var udsDid by remember { mutableStateOf("F190") }
    var udsRawDtc by remember { mutableStateOf("000000") }
    var udsRecordNumber by remember { mutableStateOf("01") }
    var terminalCommand by remember { mutableStateOf("ATI") }
    var showBatteryTools by remember { mutableStateOf(false) }
    var showCustomPidTools by remember { mutableStateOf(false) }
    var showDiagnosticProfiles by remember { mutableStateOf(false) }
    var showOpenDiagCatalog by remember { mutableStateOf(false) }
    var openDiagSearch by remember { mutableStateOf("") }
    var showSystemCatalog by remember { mutableStateOf(false) }
    var systemSearch by remember { mutableStateOf("") }
    var customPidId by remember { mutableStateOf("") }
    var customPidName by remember { mutableStateOf("") }
    var customPidRequest by remember { mutableStateOf("010C") }
    var customPidPrefix by remember { mutableStateOf("410C") }
    var customPidFormula by remember { mutableStateOf("A*256+B") }
    var customPidUnit by remember { mutableStateOf("rpm") }
    val context = LocalContext.current
    val customPidImportJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Не удалось открыть JSON")
        }.onSuccess(viewModel::importCustomPidsJson)
            .onFailure { showProtocolNotes = "Импорт пользовательских PID завершился ошибкой: ${it.message}" }
    }
    val customPidImportCsv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Не удалось открыть CSV")
        }.onSuccess(viewModel::importCustomPidsTorqueCsv)
            .onFailure { showProtocolNotes = "Импорт Torque CSV завершился ошибкой: ${it.message}" }
    }
    val customPidExport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(viewModel.exportCustomPidsJson()) } ?: error("Не удалось открыть файл")
        }.onFailure { showProtocolNotes = "Экспорт пользовательских PID завершился ошибкой: ${it.message}" }
    }

    val actions = listOf(
        ToolAction("Паспорт ЭБУ", "Идентификация блока и VIN", Icons.Filled.Memory, AccentBlue),
        ToolAction("Исполнительные механизмы", "Проверка доступных процедур", Icons.Filled.CarRepair, StatusWarning),
        ToolAction("Тесты мониторов и ДК", "Кислородные датчики • Mode 05/06", Icons.Filled.Checklist, AccentBlue),
        ToolAction("Терминал AT / KWP", "Ручной обмен с адаптером и ЭБУ", Icons.Filled.Info, AccentBlue),
        ToolAction("История сессий", "Просмотр и сравнение поездок", Icons.Filled.Info, AccentBlue),
        ToolAction("Экспорт PDF / CSV", "Отчёты сохранённых сеансов", Icons.Filled.Checklist, AccentBlue),
        ToolAction("Коды ошибок", "Чтение сохранённых DTC", Icons.Filled.WarningAmber, StatusError),
        ToolAction("Готовность систем", "Мониторы OBD-II", Icons.Filled.Checklist, StatusSuccess),
        ToolAction("Стоп-кадр", "Снимок параметров ошибки", Icons.Filled.CarRepair, StatusWarning),
        ToolAction("Адаптер", "Настройки подключения и проверка ELM327", Icons.Filled.BatteryChargingFull, AccentBlue),
        ToolAction("Обучение и адаптации", "Доступные процедуры автомобиля", Icons.Filled.Checklist, StatusWarning),
        ToolAction("Ожидающие ошибки • Mode 07", "Ожидающие DTC", Icons.Filled.WarningAmber, StatusWarning),
        ToolAction("Постоянные ошибки • Mode 0A", "Постоянные DTC", Icons.Filled.WarningAmber, StatusError),
        ToolAction("Тесты O₂ • Mode 05", "Результаты кислородных датчиков", Icons.Filled.Checklist, AccentBlue),
        ToolAction("Тесты мониторов • Mode 06", "Результаты бортовых тестов", Icons.Filled.Checklist, AccentBlue),
        ToolAction("Информация авто • Mode 09", "VIN, CALID, CVN и имя ЭБУ", Icons.Filled.Memory, AccentBlue),
        ToolAction("Данные CAN / UDS", "Подтверждённые параметры • read-only", Icons.Filled.Memory, AccentBlue),
        ToolAction("Сброс ошибок • Mode 04", "Только после отдельного подтверждения", Icons.Filled.WarningAmber, StatusWarning),
        ToolAction("Проверка перед покупкой", "VIN, readiness, pending/permanent DTC", Icons.Filled.Checklist, AccentBlue),
        ToolAction("Тест аккумулятора", "Покой, пуск и зарядка", Icons.Filled.BatteryChargingFull, AccentBlue),
        ToolAction("Сканирование ЭБУ", "Поиск отвечающих OBD powertrain ECU", Icons.Filled.Memory, AccentBlue),
        ToolAction("Пользовательские PID", "Импорт JSON/Torque CSV и экспорт", Icons.Filled.Info, AccentBlue),
        ToolAction("Профили ЭБУ", "Выбор и статус проверки профиля", Icons.Filled.Memory, AccentBlue),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = PrimaryText)
            }
            Text(
                text = "Инструменты",
                color = PrimaryText,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).testTag("tools_screen_title")
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f).testTag("tools_actions_grid"),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(actions) { action ->
                ToolCard(
                    action = action,
                    enabled = !state.busy
                ) {
                    when (action.title) {
                        "Коды ошибок" -> {
                            onNavigateToErrors()
                            viewModel.readTroubleCodes()
                        }
                        "Готовность систем" -> {
                            viewModel.readReadiness()
                            onNavigateToReadiness()
                        }
                        "Паспорт ЭБУ" -> {
                            onNavigateToOverview()
                            viewModel.autoDetectDomesticEcu()
                        }
                        "Тесты мониторов и ДК" -> onNavigateToErrors()
                        "История сессий", "Экспорт PDF / CSV" -> onNavigateToSessions()
                        "Стоп-кадр" -> {
                            onNavigateToErrors()
                            viewModel.readFreezeFrame()
                        }
                        "Адаптер" -> onAdapterClick()
                        "Обучение и адаптации" -> showAdaptationInfo = true
                        "Исполнительные механизмы" -> showSafetyInfo = true
                        "Журнал диагностики" -> onNavigateToSessions()
                        "Ожидающие ошибки • Mode 07" -> { onNavigateToErrors(); viewModel.readPendingTroubleCodes() }
                        "Постоянные ошибки • Mode 0A" -> { onNavigateToErrors(); viewModel.readPermanentTroubleCodes() }
                        "Тесты O₂ • Mode 05" -> { onNavigateToErrors(); viewModel.readMode05() }
                        "Тесты мониторов • Mode 06" -> { onNavigateToErrors(); viewModel.readMode06() }
                        "Информация авто • Mode 09" -> { onNavigateToOverview(); viewModel.readVehicleInfo() }
                        "Данные CAN / UDS" -> showUdsTools = true
                        "Терминал AT / KWP" -> showTerminal = true
                        "Сброс ошибок • Mode 04" -> showResetConfirmation = true
                        "Проверка перед покупкой" -> viewModel.runPrePurchaseInspection()
                        "Тест аккумулятора" -> showBatteryTools = true
                        "Сканирование ЭБУ" -> viewModel.scanPowertrainEcus()
                        "Пользовательские PID" -> showCustomPidTools = true
                        "Профили ЭБУ" -> showDiagnosticProfiles = true
                    }
                }
            }
        }

    if (state.powertrainEcus.isNotEmpty()) {
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("ОТВЕТЧИКИ OBD POWERTRAIN • ${state.powertrainEcus.size}", color = AccentBlue, fontWeight = FontWeight.Bold)
                state.powertrainEcus.forEach { ecu ->
                    Text("ECU ${ecu.address} • PID bitmap: ${ecu.supportedPids.sorted().joinToString()}", color = PrimaryText, fontSize = 11.sp)
                }
            }
        }
    }

    if (state.prePurchaseInspection != null) {
        val inspection = state.prePurchaseInspection!!
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("ПРОВЕРКА ПЕРЕД ПОКУПКОЙ • ${inspection.verdict}", color = AccentBlue, fontWeight = FontWeight.Bold)
                Text("VIN: ${inspection.vin ?: "не получен"} • Проверок: ${inspection.supportedChecks.size}", color = PrimaryText, fontSize = 12.sp)
                Text("Пробег после сброса: ${inspection.distanceSinceClearKm?.let { "$it км" } ?: "нет данных"} • Время после запуска: ${inspection.engineRunTimeMinutes?.let { "$it мин" } ?: "нет данных"}", color = SecondaryText, fontSize = 11.sp)
                if (inspection.pendingCodes.isNotEmpty()) Text("Pending: ${inspection.pendingCodes.joinToString()}", color = StatusWarning, fontSize = 11.sp)
                if (inspection.permanentCodes.isNotEmpty()) Text("Permanent: ${inspection.permanentCodes.joinToString()}", color = StatusError, fontSize = 11.sp)
                inspection.warnings.forEach { Text("• $it", color = StatusWarning, fontSize = 10.sp) }
            }
        }
    }
    }

    if (showBatteryTools) {
        AlertDialog(
            onDismissRequest = { showBatteryTools = false },
            title = { Text("Тест аккумулятора") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(state.batteryTestMessage)
                    Text("Источник: ${state.batteryTest.voltageSource ?: "не определён"}", fontSize = 11.sp)
                    Text("Покой: ${state.batteryTest.restingVoltage?.let { "%.2f V".format(it) } ?: "—"}")
                    Text("Пуск, минимум: ${state.batteryTest.crankingMinimumVoltage?.let { "%.2f V".format(it) } ?: "—"}")
                    Text("Зарядка: ${state.batteryTest.chargingVoltage?.let { "%.2f V".format(it) } ?: "—"}")
                    Text("Оценка ориентировочная. Для этапа пуска нужен помощник; не отвлекайтесь от безопасного управления автомобилем.")
                }
            },
            confirmButton = {
                Column {
                    TextButton(onClick = { viewModel.captureBatteryStage("rest") }, enabled = state.connected && !state.busy) { Text("Измерить покой") }
                    TextButton(onClick = { viewModel.captureBatteryStage("crank") }, enabled = state.connected && !state.busy) { Text("Записать пуск (10 с)") }
                    TextButton(onClick = { viewModel.captureBatteryStage("idle") }, enabled = state.connected && !state.busy) { Text("Измерить зарядку") }
                    TextButton(onClick = { showBatteryTools = false }) { Text("Закрыть") }
                }
            },
            dismissButton = {}
        )
    }

    if (showDiagnosticProfiles) {
        AlertDialog(
            onDismissRequest = { showDiagnosticProfiles = false },
            title = { Text("Профили отечественных ЭБУ • ${state.diagnosticProfiles.count { profile -> profile.makes.any { make -> make.lowercase().let { it.contains("vaz") || it.contains("lada") || it.contains("gaz") || it.contains("uaz") || it.contains("domestic") } } }}") },
            text = {
                Column(Modifier.heightIn(max = 450.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Непроверенные профили доступны для выбора и просмотра. Автоматические OEM-запросы выполняются только для профилей с явно реализованной процедурой; статус проверки не скрывает карточки и сырые ответы.")
                    state.diagnosticProfiles.filter { profile -> profile.makes.any { make -> make.lowercase().let { it.contains("vaz") || it.contains("lada") || it.contains("gaz") || it.contains("uaz") || it.contains("domestic") } } }.forEach { profile ->
                        Column(Modifier.fillMaxWidth().clickable { viewModel.selectDiagnosticProfile(profile.id) }.padding(vertical = 5.dp)) {
                            Text("${if (profile.id == state.selectedDiagnosticProfileId) "✓ " else ""}${profile.name}", color = PrimaryText, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text("${profile.makes.joinToString().uppercase()} • ${profile.system} • ${profile.protocol.uppercase()} • ${if (profile.verified) "проверен" else "не проверен на физическом авто"} • ${profile.parameters.size} параметров", color = if (profile.verified) StatusSuccess else StatusWarning, fontSize = 10.sp)
                            Text(profile.description, color = SecondaryText, fontSize = 10.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDiagnosticProfiles = false }) { Text("Закрыть") } },
            dismissButton = {}
        )
    }

    if (showCustomPidTools) {
        AlertDialog(
            onDismissRequest = { showCustomPidTools = false },
            title = { Text("Пользовательские PID • ${state.customPids.size}") },
            text = {
                Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Создание и редактирование пользовательских запросов. Разрешены только read-only сервисы.")
                    OutlinedTextField(value = customPidId, onValueChange = { customPidId = it.take(64) }, label = { Text("ID") }, singleLine = true)
                    OutlinedTextField(value = customPidName, onValueChange = { customPidName = it.take(80) }, label = { Text("Название") }, singleLine = true)
                    OutlinedTextField(value = customPidRequest, onValueChange = { customPidRequest = it.uppercase().filter { ch -> ch in "0123456789ABCDEF" }.take(12) }, label = { Text("Запрос HEX") }, singleLine = true)
                    OutlinedTextField(value = customPidPrefix, onValueChange = { customPidPrefix = it.uppercase().filter { ch -> ch in "0123456789ABCDEF" }.take(12) }, label = { Text("Префикс ответа HEX") }, singleLine = true)
                    OutlinedTextField(value = customPidFormula, onValueChange = { customPidFormula = it.take(160) }, label = { Text("Формула (A, B, C...)") }, singleLine = true)
                    OutlinedTextField(value = customPidUnit, onValueChange = { customPidUnit = it.take(24) }, label = { Text("Единица") }, singleLine = true)
                    TextButton(onClick = {
                        viewModel.saveCustomPid(CustomPidDefinition(
                            id = customPidId.trim(), name = customPidName.trim(), request = customPidRequest,
                            responsePrefix = customPidPrefix, formula = customPidFormula, unit = customPidUnit
                        ))
                    }, enabled = customPidId.isNotBlank() && customPidName.isNotBlank()) { Text("Сохранить / обновить PID") }
                    state.customPids.forEach { pid ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text("${pid.name} • ${pid.request} → ${pid.responsePrefix} • ${pid.unit}", fontSize = 11.sp)
                            state.customPidValues[pid.id]?.let { Text("Последнее значение: $it ${pid.unit}", fontSize = 10.sp, color = AccentBlue) }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = {
                                    customPidId = pid.id; customPidName = pid.name; customPidRequest = pid.request
                                    customPidPrefix = pid.responsePrefix; customPidFormula = pid.formula; customPidUnit = pid.unit
                                }) { Text("Изменить") }
                                TextButton(onClick = { viewModel.readCustomPid(pid.id) }, enabled = state.connected && !state.busy) { Text("Считать") }
                                TextButton(onClick = { viewModel.deleteCustomPid(pid.id) }) { Text("Удалить") }
                            }
                        }
                    }
                    TextButton(onClick = { customPidImportJson.launch(arrayOf("application/json", "text/*")) }) { Text("Импорт JSON") }
                    TextButton(onClick = { customPidImportCsv.launch(arrayOf("text/csv", "text/*")) }) { Text("Импорт Torque CSV") }
                    TextButton(onClick = { customPidExport.launch("torqmax-custom-pids.json") }) { Text("Экспорт JSON") }
                    TextButton(onClick = { showCustomPidTools = false }) { Text("Закрыть") }
                }
            },
            confirmButton = {},
            dismissButton = {}
        )
    }

    if (showResetConfirmation) {
        AlertDialog(
            onDismissRequest = { showResetConfirmation = false },
            title = { Text("Сбросить ошибки Mode 04?") },
            text = { Text("Команда удаляет сохранённые и ожидающие emissions DTC, может удалить стоп-кадр и сбросить readiness-мониторы. Постоянные Mode 0A коды не очищаются. Сохраните отчёт до сброса. Выполняйте только на неподвижном автомобиле при включённом зажигании и заглушённом двигателе.") },
            confirmButton = { TextButton(onClick = { showResetConfirmation = false; viewModel.clearStoredAndPendingCodes() }, enabled = state.connected && !state.busy) { Text("Подтвердить Mode 04") } },
            dismissButton = { TextButton(onClick = { showResetConfirmation = false }) { Text("Отмена") } }
        )
    }
    if (showUdsTools) {
        AlertDialog(
            onDismissRequest = { showUdsTools = false },
            title = { Text("CAN / UDS — чтение данных") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Только CAN 11 бит. Укажите физический CAN ID ЭБУ из документации; адрес не подбирается автоматически.")
                    OutlinedTextField(value = udsCanId, onValueChange = { udsCanId = it.uppercase().filter { ch -> ch in "0123456789ABCDEF" }.take(3) }, label = { Text("CAN ID запроса (например, 7E0)") }, singleLine = true)
                    OutlinedTextField(value = udsDid, onValueChange = { udsDid = it.uppercase().filter { ch -> ch in "0123456789ABCDEF" }.take(4) }, label = { Text("DID (например, F190)") }, singleLine = true)
                    Text(state.udsDiagnosticMessage ?: "Ответы появятся в карточке заводских параметров на экране «Датчики».")
                    state.udsVin?.let { Text("VIN: $it") }
                    state.udsDtcCount?.let { info ->
                        Text("DTC format: ${info.formatIdentifier?.label ?: "неизвестный"} (0x${info.rawFormatIdentifier.toString(16).uppercase().padStart(2, '0')}) • количество: ${info.count} • status mask: 0x${info.statusAvailabilityMask.toString(16).uppercase().padStart(2, '0')}")
                    }
                    state.udsDtcRecords.forEach { Text(it.toString(), fontSize = 11.sp) }
                    OutlinedTextField(value = udsRawDtc, onValueChange = { udsRawDtc = it.uppercase().filter { ch -> ch in "0123456789ABCDEF" }.take(6) }, label = { Text("Raw DTC (6 HEX)") }, singleLine = true)
                    OutlinedTextField(value = udsRecordNumber, onValueChange = { udsRecordNumber = it.uppercase().filter { ch -> ch in "0123456789ABCDEF" }.take(2) }, label = { Text("Номер записи (HEX)") }, singleLine = true)
                    state.udsSnapshotIdentification.forEach { record ->
                        Text("Стоп-кадр: ${record.code} • raw=${record.rawCode} • запись=0x${record.recordNumber.toString(16).uppercase().padStart(2, '0')}", fontSize = 11.sp)
                    }
                    state.udsDtcSnapshot?.let { Text("Стоп-кадр ${it.code}: запись=${it.recordNumber?.let { number -> "0x${number.toString(16).uppercase().padStart(2, '0')}" } ?: "нет данных"} • DID=${it.identifierCount ?: "нет"} • raw=${it.rawDataHex}", fontSize = 11.sp) }
                    state.udsDtcExtendedData?.let { Text("Extended data ${it.code}: ${it.recordNumber?.let { number -> "0x${number.toString(16).uppercase()}" } ?: "нет данных"} • raw=${it.rawDataHex}", fontSize = 11.sp) }
                    state.udsExtendedRecordSupport?.let { support -> Text("DTC с поддержкой расширенных данных: ${support.dtcs.joinToString { it.code }}", fontSize = 11.sp) }
                }
            },
            confirmButton = {
                Column {
                    TextButton(onClick = { viewModel.readUdsVin(udsCanId) }, enabled = state.connected && !state.busy && udsCanId.length in 1..3) { Text("Прочитать VIN F190") }
                    TextButton(onClick = { viewModel.readUdsDtcCount(udsCanId) }, enabled = state.connected && !state.busy && udsCanId.length == 3) { Text("Формат и количество DTC 19 01") }
                    TextButton(onClick = { viewModel.readUdsTroubleCodes(udsCanId) }, enabled = state.connected && !state.busy && udsCanId.length in 1..3) { Text("Прочитать DTC 19 02") }
                    TextButton(onClick = { viewModel.readUdsDataIdentifier(udsCanId, udsDid) }, enabled = state.connected && !state.busy && udsCanId.length in 1..3 && udsDid.length == 4) { Text("Прочитать DID $udsDid") }
                    TextButton(onClick = { viewModel.readUdsSnapshotIdentification(udsCanId) }, enabled = state.connected && !state.busy && udsCanId.length == 3) { Text("Список стоп-кадров 19 03") }
                    TextButton(onClick = { viewModel.readUdsDtcSnapshot(udsCanId, udsRawDtc, udsRecordNumber.toIntOrNull(16) ?: 1) }, enabled = state.connected && !state.busy && udsCanId.length == 3 && udsRawDtc.length == 6 && udsRecordNumber.length == 2) { Text("Прочитать стоп-кадр 19 04") }
                    TextButton(onClick = { viewModel.readUdsDtcExtendedData(udsCanId, udsRawDtc, udsRecordNumber.toIntOrNull(16) ?: 1) }, enabled = state.connected && !state.busy && udsCanId.length == 3 && udsRawDtc.length == 6 && udsRecordNumber.length == 2) { Text("Расширенные данные 19 06") }
                    TextButton(onClick = { viewModel.readUdsExtendedRecordSupport(udsCanId, udsRecordNumber.toIntOrNull(16) ?: 1) }, enabled = state.connected && !state.busy && udsCanId.length == 3 && udsRecordNumber.length == 2) { Text("Поддержка записи 19 1A") }
                    TextButton(onClick = { viewModel.scanVehicleSystems() }, enabled = state.connected && !state.busy) { Text("Сканировать стандартные адреса") }
                    TextButton(onClick = { showUdsTools = false }) { Text("Закрыть") }
                }
            },
            dismissButton = {}
        )
    }
    if (showSystemCatalog) {
        val families = EcuSystemFamily.values().filter { family ->
            val query = systemSearch.trim()
            query.isBlank() || listOf(family.title, family.description, family.typicalProtocols)
                .any { it.contains(query, ignoreCase = true) } || family.typicalOperations().any { it.contains(query, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { showSystemCatalog = false },
            title = { Text("Системы и электронные блоки") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text("Каталог возможных систем автомобиля. Наличие блока не подтверждено, пока он не ответил на диагностический запрос и не идентифицирован.", color = SecondaryText, fontSize = 12.sp)
                    OutlinedTextField(value = systemSearch, onValueChange = { systemSearch = it }, label = { Text("Поиск системы или функции") }, singleLine = true)
                    families.forEach { family ->
                        Column(Modifier.fillMaxWidth().background(CardSurface, RoundedCornerShape(10.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(family.title, color = PrimaryText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(family.description, color = SecondaryText, fontSize = 11.sp)
                            Text("Протоколы: ${family.typicalProtocols}", color = AccentBlue, fontSize = 10.sp)
                            family.typicalOperations().forEach { operation ->
                                Text("• $operation", color = SecondaryText, fontSize = 10.sp)
                            }
                        }
                    }
                    if (families.isEmpty()) Text("Система не найдена", color = SecondaryText)
                }
            },
            confirmButton = { TextButton(onClick = { showSystemCatalog = false }) { Text("Закрыть") } },
            containerColor = CardSurface
        )
    }

    if (showOpenDiagCatalog) {
        val filteredFeatures = OpenDiagFeatureCatalog.features.filter { feature ->
            val query = openDiagSearch.trim()
            query.isBlank() || listOf(feature.title, feature.system, feature.description, feature.details)
                .any { it.contains(query, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { showOpenDiagCatalog = false },
            title = { Text("Функции OpenDiag Mobile + Pro") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Функциональная матрица TORQMAX. Статус относится к реализации приложения, а не гарантирует поддержку конкретного автомобиля или адаптера.", color = SecondaryText, fontSize = 12.sp)
                    OutlinedTextField(
                        value = openDiagSearch,
                        onValueChange = { openDiagSearch = it },
                        label = { Text("Поиск функции или системы") },
                        singleLine = true
                    )
                    filteredFeatures.forEach { feature ->
                        val statusText = when (feature.status) {
                            OpenDiagFeatureStatus.AVAILABLE -> "РЕАЛИЗОВАНО"
                            OpenDiagFeatureStatus.PROFILE_REQUIRED -> "НУЖЕН ПРОФИЛЬ ЭБУ"
                            OpenDiagFeatureStatus.HARDWARE_REQUIRED -> "НУЖЕН СОВМЕСТИМЫЙ АДАПТЕР"
                            OpenDiagFeatureStatus.NOT_IMPLEMENTED -> "ЕЩЁ НЕ РЕАЛИЗОВАНО"
                        }
                        val statusColor = when (feature.status) {
                            OpenDiagFeatureStatus.AVAILABLE -> StatusSuccess
                            OpenDiagFeatureStatus.PROFILE_REQUIRED, OpenDiagFeatureStatus.HARDWARE_REQUIRED -> StatusWarning
                            OpenDiagFeatureStatus.NOT_IMPLEMENTED -> StatusError
                        }
                        Column(Modifier.fillMaxWidth().background(CardSurface, RoundedCornerShape(10.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(feature.title, color = PrimaryText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("${feature.system} • ${feature.editionLabel}", color = AccentBlue, fontSize = 10.sp)
                            Text(statusText, color = statusColor, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            Text(feature.description, color = SecondaryText, fontSize = 11.sp)
                            Text(feature.details, color = SecondaryText, fontSize = 10.sp)
                        }
                    }
                    if (filteredFeatures.isEmpty()) Text("Ничего не найдено", color = SecondaryText)
                }
            },
            confirmButton = { TextButton(onClick = { showOpenDiagCatalog = false }) { Text("Закрыть") } },
            containerColor = CardSurface
        )
    }

    if (showTerminal) {
        AlertDialog(
            onDismissRequest = { showTerminal = false },
            title = { Text("Терминал AT / KWP") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = terminalCommand,
                        onValueChange = { terminalCommand = it.uppercase().filter { ch -> ch in "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ@. " }.take(64) },
                        label = { Text("AT-команда или HEX-запрос, например 21 01") },
                        singleLine = true
                    )
                    Text("HEX-команды передаются как введены. Сбросы и управляющие сервисы требуют отдельного подтверждения.")
                    Text("Последние ответы находятся в журнале диагностики.")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val service = terminalCommand.filterNot(Char::isWhitespace).take(2)
                    if (service in setOf("11", "14", "2E", "2F", "30", "31", "34", "36", "37")) {
                        showTerminalCommandConfirmation = true
                    } else {
                        viewModel.executeManualReadOnlyCommand(terminalCommand)
                        showTerminal = false
                    }
                }, enabled = state.connected && !state.busy && terminalCommand.isNotBlank()) { Text("Отправить") }
            },
            dismissButton = { TextButton(onClick = { showTerminal = false }) { Text("Закрыть") } }
        )
    }
    if (showTerminalCommandConfirmation) {
        AlertDialog(
            onDismissRequest = { showTerminalCommandConfirmation = false },
            title = { Text("Подтвердить диагностическую команду?") },
            text = { Text("Команда ${terminalCommand.trim()} может изменить состояние ЭБУ, очистить ошибки или запустить процедуру. Убедитесь, что автомобиль надёжно зафиксирован, стояночный тормоз включён, а процедура подтверждена документацией именно этого ЭБУ.") },
            confirmButton = {
                TextButton(onClick = {
                    showTerminalCommandConfirmation = false
                    showTerminal = false
                    viewModel.executeManualReadOnlyCommand(terminalCommand)
                }, enabled = state.connected && !state.busy) { Text("Отправить команду") }
            },
            dismissButton = { TextButton(onClick = { showTerminalCommandConfirmation = false }) { Text("Отмена") } }
        )
    }
    showProtocolNotes?.let { note ->
        AlertDialog(onDismissRequest = { showProtocolNotes = null }, title = { Text("Экспериментальный режим") }, text = { Text(note) }, confirmButton = { TextButton(onClick = { showProtocolNotes = null }) { Text("Понятно") } })
    }

    if (showAdaptationInfo) {
        AlertDialog(
            onDismissRequest = { showAdaptationInfo = false },
            title = { Text("Обучение и адаптации") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Подготовка автомобиля", fontWeight = FontWeight.SemiBold)
                    Text("1. Автомобиль надёжно зафиксирован, коробка в P/N или нейтрали, стояночный тормоз включён.")
                    Text("2. Зажигание включено, двигатель заглушён. Перед любой процедурой требуется подтверждённое актуальное значение RPM = 0.")
                    Text("3. Температура охлаждающей жидкости должна соответствовать заводской процедуре; условие выше 75 °C применимо не ко всем блокам.")
                    Text("4. Поддержка адаптации дросселя, ДПКВ, ЭУР и трансмиссии ВАЗ/Lada, ГАЗ и УАЗ зависит от точного номера ЭБУ и версии ПО.")
                    Text(
                        "Запуск команд сброса и обучения пока недоступен: в приложении нет проверенных OEM-процедур для выбранного блока. Не выполняйте адаптацию по универсальной инструкции.",
                        color = StatusWarning
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAdaptationInfo = false }) { Text("Понятно") }
            },
            containerColor = CardSurface,
            titleContentColor = PrimaryText,
            textContentColor = SecondaryText
        )
    }

    if (showSafetyInfo) {
        AlertDialog(
            onDismissRequest = { showSafetyInfo = false },
            title = { Text("Исполнительные механизмы • ВАЗ / ГАЗ / УАЗ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Подготовлены группы сервисных операций. Доступность определяется точным номером ЭБУ, версией ПО и подтверждённой заводской процедурой.")
                    listOf("Вентилятор охлаждения — тест включения / выключения", "Бензонасос — проверка реле", "Реле и клапаны — адресные тесты", "Сброс обучения ЭБУ — сервисная процедура").forEach { item ->
                        Column(Modifier.fillMaxWidth().background(CardSurface, RoundedCornerShape(8.dp)).padding(9.dp)) {
                            Text(item, color = PrimaryText, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text("НЕДОСТУПНО: нет подтверждённой команды для выбранного ЭБУ", color = StatusWarning, fontSize = 10.sp)
                        }
                    }
                    Text("Не отправляются универсальные или предположительные команды. Включение тестов потребует профиля с проверенными условиями запуска, таймером, аварийной остановкой и явным подтверждением диагноста.", color = StatusWarning, fontSize = 11.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { showSafetyInfo = false }) {
                    Text("Понятно")
                }
            },
            containerColor = CardSurface,
            titleContentColor = PrimaryText,
            textContentColor = SecondaryText
        )
    }
}

@Composable
private fun ToolCard(
    action: ToolAction,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 164.dp)
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(action.tint.copy(alpha = if (enabled) 0.14f else 0.06f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    action.icon,
                    contentDescription = null,
                    tint = action.tint.copy(alpha = if (enabled) 1f else 0.45f),
                    modifier = Modifier.size(23.dp)
                )
            }
            Column {
                Text(
                    text = action.title,
                    color = PrimaryText.copy(alpha = if (enabled) 1f else 0.55f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 17.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = action.subtitle,
                    color = SecondaryText,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
