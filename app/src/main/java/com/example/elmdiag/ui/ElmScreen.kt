package com.example.elmdiag.ui

import com.example.elmdiag.ui.screens.HomeScreen
import com.example.elmdiag.ui.screens.LiveDataScreen
import com.example.elmdiag.ui.screens.ErrorsScreen
import com.example.elmdiag.ui.screens.LogScreen
import com.example.elmdiag.ui.screens.ToolsScreen
import com.example.elmdiag.ui.screens.SettingsScreen


import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.Color as AndroidColor
import java.text.DateFormat
import java.util.Date
import com.example.elmdiag.data.DetectedLinkProtocol
import com.example.elmdiag.data.SessionAnalyzer
import com.example.elmdiag.data.SessionComparisonAnalyzer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.core.content.edit
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.elmdiag.data.BluetoothBleTransport
import com.example.elmdiag.data.BluetoothClassicTransport
import com.example.elmdiag.data.VirtualElmTransport
import com.example.elmdiag.data.VirtualEcuProfile
import com.example.elmdiag.data.VirtualElmCloneVersion
import com.example.elmdiag.data.VirtualElmFaultMode
import com.example.elmdiag.data.UsbElmTransport
import com.example.elmdiag.data.VehicleProfile
import com.example.elmdiag.data.RussianVehicleCatalog
import com.example.elmdiag.data.GlobalVehicleCatalog
import com.example.elmdiag.data.EcuSystemCatalog
import com.example.elmdiag.data.elm327Access
import com.example.elmdiag.data.VehicleSensorCatalog
import com.example.elmdiag.data.SensorAccess
import com.example.elmdiag.data.SessionReport
import com.example.elmdiag.domain.DtcCatalog
import com.example.elmdiag.domain.VehicleSystemScan
import com.example.elmdiag.domain.CustomPidDefinition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class AppTab { OVERVIEW, DATA, FAULTS, SESSIONS, SERVICE }
private enum class DashboardPreset(val title: String, val pids: Set<String>?) {
    DAILY("Ежедневно", setOf("05", "0C", "0D", "42")),
    DIAGNOSTICS("Диагностика", setOf("05", "0C", "0D", "0F", "11", "42", "43", "44", "46", "49", "4A")),
    SPORT("Спорт", setOf("04", "0C", "0D", "11", "10", "42")),
    WORKSHOP("Мастерская", null)
}
private enum class UiLanguage(val code: String) { RU("RU"), EN("EN"), DE("DE") }
private fun tr(ru: String, language: UiLanguage): String {
    if (language == UiLanguage.RU) return ru
    val en = mapOf("Ежедневно" to "Daily", "Диагностика" to "Diagnostics", "Спорт" to "Sport", "Мастерская" to "Workshop", "ПАНЕЛЬ БЫСТРОГО ДОСТУПА" to "QUICK ACCESS DASHBOARD", "ПРОФИЛЬ АВТОМОБИЛЯ АКТИВЕН" to "ACTIVE VEHICLE PROFILE", "ВАШ АВТОМОБИЛЬ • ВАШИ ДАННЫЕ" to "YOUR VEHICLE • YOUR DATA", "ТОЧНОСТЬ • ТЕЛЕМЕТРИЯ ЭБУ В РЕАЛЬНОМ ВРЕМЕНИ" to "PRECISION • LIVE ECU TELEMETRY", "АДАПТЕР ПОДКЛЮЧЁН" to "ADAPTER CONNECTED", "АДАПТЕР НЕ ПОДКЛЮЧЁН" to "ADAPTER NOT CONNECTED", "ВЫПОЛНЯЕТСЯ" to "WORKING", "ЭБУ ОТВЕЧАЕТ" to "ECU RESPONDING", "ЭБУ НЕ ОТВЕЧАЕТ" to "ECU NOT RESPONDING", "ОТВЕТ ЭБУ НЕ ПРОВЕРЕН" to "ECU RESPONSE NOT VERIFIED", "СИСТЕМА ГОТОВА" to "SYSTEM READY", "ОЖИДАНИЕ АДАПТЕРА" to "WAITING FOR ADAPTER", "＋  ДОБАВИТЬ АВТОМОБИЛЬ" to "＋  ADD VEHICLE", "ГОД" to "YEAR", "ДВИГАТЕЛЬ" to "ENGINE", "ЭБУ ПОДКЛЮЧЁН" to "ECU CONNECTED", "параметров доступны" to "parameters available","ДИАГНОСТИКА И ОШИБКИ" to "DIAGNOSTICS & FAULTS", "ЖУРНАЛ И ОТЧЁТЫ" to "SESSION LOG & REPORTS", "ИНСТРУМЕНТЫ И СЕРВИС" to "TOOLS & SERVICE", "ОБЗОР" to "OVERVIEW", "АДАПТЕР НЕ ПОДКЛЮЧЁН • ПЕРЕЙДИТЕ ВО ВКЛАДКУ «АВТО»" to "ADAPTER DISCONNECTED • OPEN THE GARAGE TAB", "Универсальные данные OBD-II носят справочный характер. Выполняйте диагностику только на безопасно припаркованном автомобиле." to "Generic OBD-II data is informational. Perform diagnostics only when the vehicle is safely parked.", "БЫСТРЫЙ ДОСТУП" to "QUICK ACCESS", "Живые данные" to "Live data", "Журнал" to "Session log", "Инструменты" to "Tools", "Автомобиль не выбран. Сохраните профиль, чтобы привязывать VIN и историю диагностики." to "No vehicle selected. Save a profile to link its VIN and diagnostic history.", "Данные автомобиля не указаны" to "Vehicle details not provided", "VIN не сохранён" to "VIN not saved", "Системы автомобиля: " to "Vehicle system candidates: ", "Скрыть системы и блоки" to "Hide systems and ECUs", "Показать системы и блоки" to "Show systems and ECUs", "Это перечень систем для проверки, а не список найденных ЭБУ. Наличие каждого блока определяется сканированием конкретного автомобиля." to "This is a checklist of possible systems, not detected ECUs. Each module must be confirmed by scanning the actual vehicle.", "НЕ ПРОВЕРЕН" to "NOT VERIFIED", "Выбран" to "Selected", "Выбрать" to "Select", "семейств-кандидатов" to "candidate families", "Выбран: " to "Selected: ", "Сохранённые ошибки" to "Stored faults", "Ожидающие ошибки (07)" to "Pending faults (07)", "Постоянные ошибки (0A)" to "Permanent faults (0A)", "Проверка адаптера" to "Adapter check", "Считать VIN (09)" to "Read VIN (09)", "Готовность систем (01)" to "System readiness (01)", "Стоп-кадр (02)" to "Freeze frame (02)", "Тесты O₂ (05)" to "O₂ tests (05)", "Тесты мониторов (06)" to "Monitor tests (06)",  "Показываются только параметры, реально доступные от ЭБУ. Избранные датчики располагаются первыми." to "Only parameters actually available from the ECU are shown. Favorite sensors appear first.", "Обзор" to "Overview", "Авто" to "Garage", "Данные" to "Dashboard", "Ошибки" to "Diagnostics", "Журнал" to "Logs", "Инструменты" to "Tools", "Сеансы" to "Sessions", "Сервис" to "Service", "ELM327 Диагностика" to "ELM327 Diagnostics", "Тип подключения" to "Connection", "Выберите способ соединения телефона с адаптером ELM327. Bluetooth, USB и Wi-Fi — это интерфейсы связи, а не протоколы автомобиля." to "Choose how the phone connects to the ELM327 adapter: Bluetooth, USB, or Wi-Fi. This is the phone-to-adapter link, not the vehicle diagnostic protocol.", "Найти адаптеры" to "Find adapters", "Подключить" to "Connect", "Отключить" to "Disconnect", "ГАРАЖ АВТОМОБИЛЕЙ" to "VEHICLE GARAGE", "Добавить автомобиль" to "Add vehicle", "Сохраните марку, модель и данные двигателя — приложение привяжет к профилю VIN и историю диагностики." to "Save the make, model and engine details to link the VIN and diagnostic history to this profile.", "САМОПРОВЕРКА АДАПТЕРА" to "ADAPTER SELF-TEST", "ГОТОВНОСТЬ ЭКОЛОГИЧЕСКИХ СИСТЕМ" to "EMISSIONS READINESS", "ДАННЫЕ АВТОМОБИЛЯ" to "LIVE VEHICLE DATA", "БЫСТРЫЙ ДОСТУП • ИЗБРАННЫЕ ДАТЧИКИ" to "QUICK ACCESS • FAVORITE SENSORS", "Здесь будут ваши основные показатели" to "Your key readings will appear here", "Добавьте датчики в избранное ниже. На панели отображаются только значения, реально полученные от ЭБУ." to "Add sensors to favorites below. Only values actually received from the ECU appear here.", "ИСТОРИЯ СЕАНСОВ" to "SESSION HISTORY", "СТОП-КАДР • MODE 02" to "FREEZE FRAME • MODE 02", "ТЕСТЫ ВНУТРЕННИХ МОНИТОРОВ • MODE 06" to "ON-BOARD TESTS • MODE 06", "ПАМЯТЬ ОШИБОК" to "FAULT MEMORY", "ТЕРМИНАЛ ELM" to "ELM TERMINAL", "Записать параметры" to "Record data", "Приостановить запись" to "Pause recording", "Очистить график" to "Clear chart", "Открыть" to "Open", "Удалить" to "Delete", "Экспорт CSV" to "Export CSV", "Отчёт PDF" to "PDF report", "Отмена" to "Cancel", "Сохранить автомобиль" to "Save vehicle", "Подтвердить сброс" to "Confirm reset", "Сброс Mode 04 может удалить сохранённые и ожидающие коды неисправностей системы выбросов, данные стоп-кадра и сбросить мониторы готовности. Приложение не очищает постоянные коды неисправностей. Выполняйте сброс только при включённом зажигании и выключенном двигателе, на безопасно припаркованном автомобиле; предварительно сохраните нужные диагностические данные." to "The Mode 04 reset can erase stored and pending emissions DTCs and freeze-frame data, and reset readiness monitors. This app does not clear permanent DTCs. Perform the reset only with the ignition ON and engine OFF, with the vehicle safely parked; save any diagnostic data you need beforehand.")
    val de = mapOf("Ежедневно" to "Alltag", "Диагностика" to "Diagnose", "Спорт" to "Sport", "Мастерская" to "Werkstatt", "ПАНЕЛЬ БЫСТРОГО ДОСТУПА" to "SCHNELLZUGRIFF-DASHBOARD", "ПРОФИЛЬ АВТОМОБИЛЯ АКТИВЕН" to "FAHRZEUGPROFIL AKTIV", "ВАШ АВТОМОБИЛЬ • ВАШИ ДАННЫЕ" to "IHR FAHRZEUG • IHRE DATEN", "ТОЧНОСТЬ • ТЕЛЕМЕТРИЯ ЭБУ В РЕАЛЬНОМ ВРЕМЕНИ" to "PRÄZISION • ECU-LIVE-TELEMETRIE", "АДАПТЕР ПОДКЛЮЧЁН" to "ADAPTER VERBUNDEN", "АДАПТЕР НЕ ПОДКЛЮЧЁН" to "ADAPTER NICHT VERBUNDEN", "ВЫПОЛНЯЕТСЯ" to "WIRD AUSGEFÜHRT", "ЭБУ ОТВЕЧАЕТ" to "STEUERGERÄT ANTWORTET", "ЭБУ НЕ ОТВЕЧАЕТ" to "STEUERGERÄT ANTWORTET NICHT", "ОТВЕТ ЭБУ НЕ ПРОВЕРЕН" to "STEUERGERÄT-ANTWORT NICHT GEPRÜFT", "СИСТЕМА ГОТОВА" to "SYSTEM BEREIT", "ОЖИДАНИЕ АДАПТЕРА" to "WARTE AUF ADAPTER", "＋  ДОБАВИТЬ АВТОМОБИЛЬ" to "＋  FAHRZEUG HINZUFÜGEN", "ГОД" to "JAHR", "ДВИГАТЕЛЬ" to "MOTOR", "ЭБУ ПОДКЛЮЧЁН" to "STEUERGERÄT VERBUNDEN", "параметров доступны" to "Parameter verfügbar","ДИАГНОСТИКА И ОШИБКИ" to "DIAGNOSE & FEHLER", "ЖУРНАЛ И ОТЧЁТЫ" to "SITZUNGEN & BERICHTE", "ИНСТРУМЕНТЫ И СЕРВИС" to "WERKZEUGE & SERVICE", "ОБЗОР" to "ÜBERSICHT", "АДАПТЕР НЕ ПОДКЛЮЧЁН • ПЕРЕЙДИТЕ ВО ВКЛАДКУ «АВТО»" to "ADAPTER GETRENNT • FAHRZEUG-TAB ÖFFNEN", "Универсальные данные OBD-II носят справочный характер. Выполняйте диагностику только на безопасно припаркованном автомобиле." to "Allgemeine OBD-II-Daten dienen zur Orientierung. Diagnose nur bei sicher abgestelltem Fahrzeug durchführen.", "БЫСТРЫЙ ДОСТУП" to "SCHNELLZUGRIFF", "Живые данные" to "Live-Daten", "Журнал" to "Sitzungen", "Инструменты" to "Werkzeuge", "Автомобиль не выбран. Сохраните профиль, чтобы привязывать VIN и историю диагностики." to "Kein Fahrzeug ausgewählt. Speichern Sie ein Profil, um VIN und Diagnoseverlauf zuzuordnen.", "Данные автомобиля не указаны" to "Keine Fahrzeugdaten angegeben", "VIN не сохранён" to "VIN nicht gespeichert", "Системы автомобиля: " to "Fahrzeugsystem-Kandidaten: ", "Скрыть системы и блоки" to "Systeme und Steuergeräte ausblenden", "Показать системы и блоки" to "Systeme und Steuergeräte anzeigen", "Это перечень систем для проверки, а не список найденных ЭБУ. Наличие каждого блока определяется сканированием конкретного автомобиля." to "Dies ist eine Prüfliste möglicher Systeme, keine Liste erkannter Steuergeräte. Jedes Modul muss am Fahrzeug gescannt werden.", "НЕ ПРОВЕРЕН" to "NICHT GEPRÜFT", "Выбран" to "Ausgewählt", "Выбрать" to "Auswählen", "семейств-кандидатов" to "Systemfamilien-Kandidaten", "Выбран: " to "Ausgewählt: ", "Сохранённые ошибки" to "Gespeicherte Fehler", "Ожидающие ошибки (07)" to "Ausstehende Fehler (07)", "Постоянные ошибки (0A)" to "Permanente Fehler (0A)", "Проверка адаптера" to "Adapterprüfung", "Считать VIN (09)" to "VIN lesen (09)", "Готовность систем (01)" to "Systembereitschaft (01)", "Стоп-кадр (02)" to "Momentaufnahme (02)", "Тесты O₂ (05)" to "O₂-Tests (05)", "Тесты мониторов (06)" to "Monitor-Tests (06)",  "Показываются только параметры, реально доступные от ЭБУ. Избранные датчики располагаются первыми." to "Es werden nur tatsächlich vom Steuergerät unterstützte Werte angezeigt. Favoriten stehen zuerst.", "Обзор" to "Übersicht", "Авто" to "Fahrzeug", "Данные" to "Live-Daten", "Ошибки" to "Diagnose", "Журнал" to "Protokolle", "Инструменты" to "Werkzeuge", "Сеансы" to "Sitzungen", "Сервис" to "Service", "ELM327 Диагностика" to "ELM327-Diagnose", "Тип подключения" to "Verbindung", "Выберите способ соединения телефона с адаптером ELM327. Bluetooth, USB и Wi-Fi — это интерфейсы связи, а не протоколы автомобиля." to "Wählen Sie, wie das Telefon den ELM327-Adapter verbindet: Bluetooth, USB oder WLAN. Dies ist die Telefon-Adapter-Verbindung, nicht das Fahrzeug-Diagnoseprotokoll.", "Найти адаптеры" to "Adapter suchen", "Подключить" to "Verbinden", "Отключить" to "Trennen", "ГАРАЖ АВТОМОБИЛЕЙ" to "FAHRZEUG-GARAGE", "Добавить автомобиль" to "Fahrzeug hinzufügen", "Сохраните марку, модель и данные двигателя — приложение привяжет к профилю VIN и историю диагностики." to "Speichern Sie Marke, Modell und Motordaten, um VIN und Diagnoseverlauf mit diesem Profil zu verknüpfen.", "САМОПРОВЕРКА АДАПТЕРА" to "ADAPTER-SELBSTTEST", "ГОТОВНОСТЬ ЭКОЛОГИЧЕСКИХ СИСТЕМ" to "ABGAS-BEREITSCHAFT", "ДАННЫЕ АВТОМОБИЛЯ" to "FAHRZEUG-LIVEDATEN", "БЫСТРЫЙ ДОСТУП • ИЗБРАННЫЕ ДАТЧИКИ" to "SCHNELLZUGRIFF • FAVORITEN", "Здесь будут ваши основные показатели" to "Hier erscheinen Ihre wichtigsten Messwerte", "Добавьте датчики в избранное ниже. На панели отображаются только значения, реально полученные от ЭБУ." to "Fügen Sie unten Sensoren zu Favoriten hinzu. Angezeigt werden nur tatsächlich vom Steuergerät empfangene Werte.", "ИСТОРИЯ СЕАНСОВ" to "SITZUNGSVERLAUF", "СТОП-КАДР • MODE 02" to "UMGEBUNGSDATEN • MODE 02", "ТЕСТЫ ВНУТРЕННИХ МОНИТОРОВ • MODE 06" to "BORDÜBERWACHUNG • MODE 06", "ПАМЯТЬ ОШИБОК" to "FEHLERSPEICHER", "ТЕРМИНАЛ ELM" to "ELM-TERMINAL", "Записать параметры" to "Daten aufzeichnen", "Приостановить запись" to "Aufzeichnung pausieren", "Очистить график" to "Diagramm leeren", "Открыть" to "Öffnen", "Удалить" to "Löschen", "Экспорт CSV" to "CSV exportieren", "Отчёт PDF" to "PDF-Bericht", "Отмена" to "Abbrechen", "Сохранить автомобиль" to "Fahrzeug speichern", "Подтвердить сброс" to "Zurücksetzen bestätigen", "Сброс Mode 04 может удалить сохранённые и ожидающие коды неисправностей системы выбросов, данные стоп-кадра и сбросить мониторы готовности. Приложение не очищает постоянные коды неисправностей. Выполняйте сброс только при включённом зажигании и выключенном двигателе, на безопасно припаркованном автомобиле; предварительно сохраните нужные диагностические данные." to "Das Zurücksetzen über Mode 04 kann gespeicherte und ausstehende abgasbezogene Fehlercodes sowie Freeze-Frame-Daten löschen und die Bereitschaftsmonitore zurücksetzen. Diese App löscht keine permanenten Fehlercodes. Führen Sie den Reset nur bei eingeschalteter Zündung, ausgeschaltetem Motor und sicher geparktem Fahrzeug durch; sichern Sie vorher alle benötigten Diagnosedaten.")
    return (if (language == UiLanguage.EN) en else de)[ru] ?: ru
}

private enum class TransportChoice(val title: String) {
    WIFI("Wi-Fi"), BLUETOOTH("Bluetooth"), USB("USB"), DEMO("Демо-режим")
}

private enum class BluetoothKind { CLASSIC, BLE }
private data class BluetoothCandidate(
    val device: BluetoothDevice,
    val kind: BluetoothKind,
    val displayName: String,
    val profileHint: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElmScreen(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsState()
    val udsCanTransportReady = state.detectedLinkProtocol == DetectedLinkProtocol.CAN_11BIT_500K
    val context = LocalContext.current
    val onboardingPreferences = remember(context) { context.getSharedPreferences("onboarding", Context.MODE_PRIVATE) }
    var showWelcomeDialog by remember { mutableStateOf(!onboardingPreferences.getBoolean("privacy_safety_confirmed", false)) }
    var showLegacyContent by remember { mutableStateOf(false) }
    val confirmWelcome = { onboardingPreferences.edit().putBoolean("privacy_safety_confirmed", true).apply(); showWelcomeDialog = false; showLegacyContent = false }
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val pageListState = rememberLazyListState()
    var showElmProtocolMenu by remember { mutableStateOf(false) }
    var showDiagnosticProfileMenu by remember { mutableStateOf(false) }
    val terminalScrollState = rememberScrollState()
    val sensorListBringIntoViewRequester = remember { BringIntoViewRequester() }
    val sessionHistoryBringIntoViewRequester = remember { BringIntoViewRequester() }
    val serviceTerminalBringIntoViewRequester = remember { BringIntoViewRequester() }
    var selectedTab by remember { mutableStateOf(AppTab.OVERVIEW) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showConnectionSettingsScreen by remember { mutableStateOf(false) }
    var settingsReturnTab by remember { mutableStateOf(AppTab.OVERVIEW) }
    var connectionReturnToSettings by remember { mutableStateOf(false) }
    var technicalInfo by remember { mutableStateOf<String?>(null) }
    var selectedVehicleNode by remember { mutableStateOf("Двигатель") }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showAppMenu by remember { mutableStateOf(false) }
    var showAddVehicleDialog by remember { mutableStateOf(false) }
    var showVehicleEcuCatalog by remember { mutableStateOf(false) }
    val navigateToTab: (AppTab) -> Unit = { tab ->
        selectedTab = tab
        showSettingsScreen = false
        showConnectionSettingsScreen = false
        connectionReturnToSettings = false
        showLegacyContent = false
        showAppMenu = false
        showAddVehicleDialog = false
        showVehicleEcuCatalog = false
        technicalInfo = null
    }
    LaunchedEffect(selectedTab) {
        // Each tab has a different LazyColumn item set. Never carry a deep scroll
        // position from the previous tab into the newly selected page.
        pageListState.scrollToItem(0)
    }
    LaunchedEffect(state.logs.lastOrNull()) {
        val wasFollowingOutput = terminalScrollState.maxValue - terminalScrollState.value <= 96
        if (state.logs.isNotEmpty() && wasFollowingOutput) {
            withFrameNanos { }
            terminalScrollState.animateScrollTo(terminalScrollState.maxValue)
        }
    }
    var showCustomPidEditor by remember { mutableStateOf(false) }
    val importCustomPidLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Не удалось открыть файл")
            }.getOrElse { error ->
                Toast.makeText(context, "Ошибка чтения: ${error.message}", Toast.LENGTH_LONG).show()
                ""
            }
            if (raw.isNotBlank()) viewModel.importCustomPidsJson(raw)
        }
    }
    val importTorqueCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val raw = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: "" }
                .getOrElse { error -> Toast.makeText(context, "Ошибка чтения CSV: ${error.message}", Toast.LENGTH_LONG).show(); "" }
            if (raw.isNotBlank()) viewModel.importCustomPidsTorqueCsv(raw)
        }
    }
    val exportCustomPidLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(viewModel.exportCustomPidsJson())
                } ?: error("Не удалось создать файл")
            }.onSuccess {
                Toast.makeText(context, "Набор пользовательских PID экспортирован", Toast.LENGTH_SHORT).show()
            }.onFailure { error ->
                Toast.makeText(context, "Ошибка экспорта: ${error.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    var showNavigationMenu by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf(runCatching { UiLanguage.valueOf(context.getSharedPreferences("ui", Context.MODE_PRIVATE).getString("language", "RU") ?: "RU") }.getOrDefault(UiLanguage.RU)) }
    var selectedTransport by remember { mutableStateOf(TransportChoice.WIFI) }
    var selectedBluetooth by remember { mutableStateOf<BluetoothCandidate?>(null) }
    var selectedUsb by remember { mutableStateOf<UsbDevice?>(null) }
    var selectedDemoProfile by remember { mutableStateOf(VirtualEcuProfile.LADA_KALINA_M74) }
    var selectedDemoClone by remember { mutableStateOf(VirtualElmCloneVersion.V1_5) }
    var selectedDemoFault by remember { mutableStateOf(VirtualElmFaultMode.NONE) }
    var demoTransport by remember { mutableStateOf<VirtualElmTransport?>(null) }
    var scanActive by remember { mutableStateOf(false) }
    var deviceMessage by remember { mutableStateOf("") }
    var showClearCodesConfirmation by remember { mutableStateOf(false) }
    var udsCanAddress by remember { mutableStateOf("") }
    var udsExtendedRecordNumber by remember { mutableStateOf("01") }
    var udsDataIdentifier by remember { mutableStateOf("") }
    var dtcSearchQuery by remember { mutableStateOf("") }
    var dtcModeFilter by remember { mutableIntStateOf(0) }
    var sensorSearchQuery by remember { mutableStateOf("") }
    var plotCursorIndex by remember { mutableIntStateOf(0) }
    var plotZoomPercent by remember { mutableIntStateOf(100) }
    var selectedVehicleEcuCanId by remember { mutableStateOf<String?>(null) }
    var showFavoriteSensorsOnly by remember { mutableStateOf(false) }
    var sensorDisplayMode by remember { mutableStateOf("DASHBOARD") }
    var selectedSensorDetails by remember { mutableStateOf<com.example.elmdiag.domain.ObdReading?>(null) }
    var dashboardPreset by remember {
        mutableStateOf(runCatching {
            DashboardPreset.valueOf(context.getSharedPreferences("dashboard", Context.MODE_PRIVATE)
                .getString("preset", "DAILY") ?: "DAILY")
        }.getOrDefault(DashboardPreset.DAILY))
    }
    fun selectDashboardPreset(preset: DashboardPreset) {
        dashboardPreset = preset
        context.getSharedPreferences("dashboard", Context.MODE_PRIVATE)
            .edit { putString("preset", preset.name) }
    }
    var selectedGraphPids by remember {
        mutableStateOf(
            context.getSharedPreferences("dashboard", Context.MODE_PRIVATE)
                .getStringSet("graph_pids", emptySet())?.toSet() ?: emptySet()
        )
    }
    fun toggleGraphPid(pid: String) {
        val updated = if (pid in selectedGraphPids) selectedGraphPids - pid
        else if (selectedGraphPids.size < 6) selectedGraphPids + pid else selectedGraphPids
        selectedGraphPids = updated
        context.getSharedPreferences("dashboard", Context.MODE_PRIVATE)
            .edit { putStringSet("graph_pids", updated) }
    }
    var favoriteSensorPids by remember {
        mutableStateOf(
            context.getSharedPreferences("dashboard", Context.MODE_PRIVATE)
                .getStringSet("favorite_pids", emptySet())?.toSet() ?: emptySet()
        )
    }
    fun toggleFavoriteSensor(pid: String) {
        val updated = if (pid in favoriteSensorPids) favoriteSensorPids - pid
            else if (favoriteSensorPids.size < 4) favoriteSensorPids + pid
            else { deviceMessage = "На приборке можно выбрать не более четырёх главных датчиков."; favoriteSensorPids }
        favoriteSensorPids = updated
        context.getSharedPreferences("dashboard", Context.MODE_PRIVATE)
            .edit { putStringSet("favorite_pids", updated) }
    }

    LaunchedEffect(selectedTab, favoriteSensorPids, dashboardPreset, sensorDisplayMode) {
        when (selectedTab) {
            AppTab.OVERVIEW -> viewModel.setPriorityPids(
                favoriteSensorPids + dashboardPreset.pids.orEmpty(),
                onlyPriority = true
            )
            AppTab.DATA -> {
                snapshotFlow {
                    val ordered = state.readings.values
                        .filter { !state.isPureElectricVehicle || it.pid == "0D" }
                        .sortedBy { reading ->
                            (if (reading.pid in favoriteSensorPids) 0 else 1) * 100000 +
                                (reading.pid.toIntOrNull(16) ?: 99999)
                        }.map { it.pid.uppercase().padStart(2, '0') }
                    val visibleKeys = pageListState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? String }
                    ordered to visibleKeys
                }.collect { (orderedPids, visibleKeys) ->
                    val visibleIndexes = visibleKeys.map { orderedPids.indexOf(it) }.filter { it >= 0 }
                    val prioritized = if (visibleIndexes.isEmpty()) orderedPids.take(6) else {
                        val first = (visibleIndexes.minOrNull()!! - 2).coerceAtLeast(0)
                        val last = (visibleIndexes.maxOrNull()!! + 2).coerceAtMost(orderedPids.lastIndex)
                        orderedPids.subList(first, last + 1).take(6)
                    }
                    viewModel.setPriorityPids(prioritized.toSet(), onlyPriority = false, backgroundIntervalMs = 0L)
                }
            }
            else -> viewModel.setPriorityPids(emptySet(), onlyPriority = false)
        }
    }
    var vehicleName by remember { mutableStateOf("") }
    var vehicleMake by remember { mutableStateOf("") }
    var vehicleModel by remember { mutableStateOf("") }
    var vehicleYear by remember { mutableStateOf("") }
    var vehicleEngine by remember { mutableStateOf("") }
    var vehicleVin by remember { mutableStateOf("") }
    var vehicleCatalogSearch by remember { mutableStateOf("") }
    var pendingCsvContent by remember { mutableStateOf("") }
    var pendingPdfReport by remember { mutableStateOf<SessionReport?>(null) }
    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(pendingCsvContent) }
            }.onFailure { deviceMessage = "Ошибка экспорта CSV: " + (it.message ?: "неизвестная ошибка") }
        }
    }
    val pdfExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val report = pendingPdfReport
        if (uri != null && report != null) {
            runCatching {
                val session = report.session
                val lines = buildList {
                    add("ОТЧЁТ ДИАГНОСТИКИ ELM327 — СЕАНС" to true)
                    add("Сеанс №" + session.id to false)
                    add( "Начало: " + DateFormat.getDateTimeInstance().format(Date(session.startedAtMillis)) to false)
                    add( "Окончание: " + (session.endedAtMillis?.let { DateFormat.getDateTimeInstance().format(Date(it)) } ?: "Выполняется") to false)
                    add( "Автомобиль: " + (report.vehicle?.displayName ?: "не привязан") to false)
                    add("VIN: " + (session.vin ?: "не указано") to false)
                    report.diagnosticSnapshot?.let { snapshot ->
                        add("" to false)
                        add("ПАСПОРТ ЭБУ И ТЕКУЩАЯ ДИАГНОСТИКА" to true)
                        add("VIN: " + (snapshot.vin ?: "не считан") to false)
                        add("Номер блока ЭБУ: " + (snapshot.ecuPartNumber ?: "не получен") to false)
                        add("Код ПО: " + (snapshot.ecuSoftwareVersion ?: "не получен") to false)
                        add("Дата калибровки: " + (snapshot.calibrationDate ?: "не предоставлена ЭБУ / DID не задан") to false)
                        add("Коды DTC: " + snapshot.dtcCodes.ifEmpty { listOf("не зарегистрированы в считанном списке") }.joinToString() to false)
                        add("СВОДКА ПО БЛОКАМ • СНИМОК НА " + DateFormat.getDateTimeInstance().format(Date(snapshot.capturedAtMillis)) to true)
                        snapshot.moduleStatuses.forEach { (module, status) -> add(module + ": " + status to false) }
                        add("ГЛАВНЫЙ ВЫВОД ПО ДИАГНОСТИКЕ" to true)
                        add(snapshot.mainConclusion to false)
                    }
                    add( "Записано отсчётов: " + session.sampleCount to false)
                    add("" to false)
                    add("СВОДКА ПАРАМЕТРОВ" to true)
                    if (report.metrics.isEmpty()) {
                        add("В этом сеансе нет корректных отсчётов ЭБУ." to false)
                    } else {
                        report.metrics.forEach { metric ->
                            add("PID " + metric.pid + " | N=" + metric.sampleCount +
                                " | МИН=" + "%.2f".format(metric.minimum) +
                                " | СРЕДН=" + "%.2f".format(metric.average) +
                                " | МАКС=" + "%.2f".format(metric.maximum) to false)
                        }
                    }
                    add("" to false)
                    add("Значения получены из реальных ответов ЭБУ по стандарту OBD-II. Единицы измерения указаны в каталоге PID. Доступность зависит от поддержки ЭБУ." to false)
                    add( "Создано: " + DateFormat.getDateTimeInstance().format(Date()) to false)
                }
                val pdf = PdfDocument()
                try {
                    var pageNumber = 1
                    var page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
                    var y = 52f
                    fun nextPage() {
                        pdf.finishPage(page)
                        pageNumber += 1
                        page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
                        y = 52f
                    }
                    lines.forEach { (line, isHeading) ->
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = AndroidColor.BLACK
                            textSize = if (isHeading) 17f else 10.5f
                            typeface = Typeface.create("sans-serif", if (isHeading) Typeface.BOLD else Typeface.NORMAL)
                        }
                        val maxWidth = 515f
                        val wrapped = if (line.isBlank()) listOf("") else buildList {
                            var current = ""
                            line.split(Regex("\\s+")).forEach { word ->
                                val candidate = if (current.isEmpty()) word else "$current $word"
                                if (current.isNotEmpty() && paint.measureText(candidate) > maxWidth) {
                                    add(current)
                                    current = word
                                } else current = candidate
                            }
                            if (current.isNotEmpty()) add(current)
                        }
                        wrapped.forEach { visualLine ->
                            val lineHeight = if (isHeading) 30f else 17f
                            if (y + lineHeight > 790f) nextPage()
                            if (visualLine.isNotEmpty()) page.canvas.drawText(visualLine, 40f, y, paint)
                            y += lineHeight
                        }
                    }
                    pdf.finishPage(page)
                    val output = context.contentResolver.openOutputStream(uri)
                        ?: error("Не удалось открыть выбранное место сохранения PDF")
                    output.use { pdf.writeTo(it) }
                } finally {
                    pdf.close()
                }
            }.onFailure { deviceMessage = "Ошибка экспорта PDF: " + (it.message ?: "неизвестная ошибка") }
        }
    }
    val bluetoothDevices = remember { mutableStateListOf<BluetoothCandidate>() }
    val usbDevices = remember { mutableStateListOf<UsbDevice>() }
    val usbManager = remember(context) { context.getSystemService(Context.USB_SERVICE) as UsbManager }
    val bluetoothAdapter = remember(context) {
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    }
    var bluetoothEnabled by remember { mutableStateOf(runCatching { bluetoothAdapter?.isEnabled == true }.getOrDefault(false)) }
    var searchAfterBluetoothEnable by remember { mutableStateOf(false) }
    val activeScanner = remember { mutableStateOf<BluetoothLeScanner?>(null) }
    val activeScanCallback = remember { mutableStateOf<ScanCallback?>(null) }
    val classicReceiver = remember { mutableStateOf<BroadcastReceiver?>(null) }

    @SuppressLint("MissingPermission")
    fun stopBleScan() {
        val scanner = activeScanner.value
        val callback = activeScanCallback.value
        if (scanner != null && callback != null) {
            runCatching { scanner.stopScan(callback) }
        }
        activeScanner.value = null
        activeScanCallback.value = null
        runCatching { bluetoothAdapter?.cancelDiscovery() }
        classicReceiver.value?.let { receiver -> runCatching { context.unregisterReceiver(receiver) } }
        classicReceiver.value = null
        scanActive = false
    }

    @SuppressLint("MissingPermission")
    fun startBluetoothDiscovery() {
        val adapter = bluetoothAdapter
        if (adapter == null) {
            scanActive = false
            deviceMessage = "Bluetooth на этом устройстве недоступен. Используйте USB или Wi-Fi."
            return
        }
        bluetoothEnabled = runCatching { adapter.isEnabled }.getOrDefault(false)
        if (!bluetoothEnabled) {
            scanActive = false
            deviceMessage = "Bluetooth выключен. Включите Bluetooth, чтобы найти адаптеры."
            return
        }
        bluetoothDevices.clear()
        selectedBluetooth = null
        try {
            bluetoothAdapter?.bondedDevices?.forEach { device ->
                val name = runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: device.address
                bluetoothDevices.add(BluetoothCandidate(device, BluetoothKind.CLASSIC, name))
            }
        } catch (error: SecurityException) {
            deviceMessage = "Разрешите доступ к Bluetooth, чтобы увидеть сопряжённые адаптеры."
            return
        }
        // Classic discovery complements the paired list; BLE scan runs in the same user flow.
        try {
            val filter = IntentFilter(BluetoothDevice.ACTION_FOUND)
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    if (intent?.action != BluetoothDevice.ACTION_FOUND) return
                    val device = if (Build.VERSION.SDK_INT >= 33) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    } ?: return
                    val name = runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: device.address
                    if (bluetoothDevices.none { it.kind == BluetoothKind.CLASSIC && it.device.address == device.address }) {
                        val candidate = BluetoothCandidate(device, BluetoothKind.CLASSIC, name)
                        bluetoothDevices.add(candidate)
                        if (selectedBluetooth == null) selectedBluetooth = candidate
                    }
                }
            }
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            classicReceiver.value = receiver
            runCatching { adapter.cancelDiscovery() }
            adapter.startDiscovery()
        } catch (error: SecurityException) {
            deviceMessage = "Нет разрешения на поиск Bluetooth-устройств."
        } catch (error: Exception) {
            deviceMessage = "Не удалось запустить поиск Bluetooth: ${error.message}"
        }
        val scanner = adapter.bluetoothLeScanner
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                Handler(Looper.getMainLooper()).post {
                    val device = result.device
                    if (bluetoothDevices.none { it.kind == BluetoothKind.BLE && it.device.address == device.address }) {
                        val name = runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() }
                            ?: result.scanRecord?.deviceName?.takeIf { it.isNotBlank() } ?: device.address
                        val advertisedServices = result.scanRecord?.serviceUuids.orEmpty()
                            .map { it.uuid.toString().uppercase() }
                        val profileHint = when {
                            advertisedServices.any { it == "6E400001-B5A3-F393-E0A9-E50E24DCCA9E" } ->
                                "BLE · Nordic UART Service"
                            advertisedServices.any { it == "0000FFF0-0000-1000-8000-00805F9B34FB" } ->
                                "BLE · ELM UART (FFF0)"
                            advertisedServices.any { it == "0000FFE0-0000-1000-8000-00805F9B34FB" } ->
                                "BLE · ELM UART (FFE0)"
                            else -> "BLE · GATT-профиль будет определён автоматически"
                        }
                        val candidate = BluetoothCandidate(device, BluetoothKind.BLE, name, profileHint)
                        bluetoothDevices.add(candidate)
                        if (selectedBluetooth == null) selectedBluetooth = candidate
                    }
                }
            }
            override fun onScanFailed(errorCode: Int) {
                Handler(Looper.getMainLooper()).post {
                    stopBleScan()
                    deviceMessage = "Bluetooth-поиск завершился с ошибкой ($errorCode). Сопряжённые устройства всё ещё доступны."
                }
            }
        }
        try {
            if (scanner != null) {
                scanner.startScan(callback)
                activeScanner.value = scanner
            }
            activeScanCallback.value = callback
            scanActive = true
            deviceMessage = "Ищем Bluetooth-адаптеры поблизости и среди сопряжённых. Поиск завершится автоматически через 12 секунд."
            scope.launch {
                delay(12_000)
                if (activeScanCallback.value === callback) {
                    stopBleScan()
                    deviceMessage = if (bluetoothDevices.isEmpty())
                        "Адаптеры не найдены. Проверьте питание адаптера и включённый Bluetooth телефона."
                    else "Поиск завершён. Выберите адаптер и нажмите «Подключить»."
                }
            }
        } catch (error: SecurityException) {
            stopBleScan()
            deviceMessage = "Нет разрешения на поиск Bluetooth. Разрешите доступ и повторите попытку."
        } catch (error: Exception) {
            stopBleScan()
            deviceMessage = "Не удалось запустить Bluetooth-поиск: ${error.message}"
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            when (selectedTransport) {
                TransportChoice.BLUETOOTH -> startBluetoothDiscovery()
                else -> Unit
            }
        } else {
            deviceMessage = "Доступ запрещён. Разрешите необходимый доступ в настройках Android."
        }
    }

    fun requestTransportAccess() {
        val required = when {
            Build.VERSION.SDK_INT >= 31 && selectedTransport == TransportChoice.BLUETOOTH ->
                arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
            Build.VERSION.SDK_INT < 31 && selectedTransport == TransportChoice.BLUETOOTH ->
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
            else -> emptyArray()
        }
        val missing = required.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        } else {
            when (selectedTransport) {
                TransportChoice.BLUETOOTH -> startBluetoothDiscovery()
                else -> Unit
            }
        }
    }

    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        bluetoothEnabled = runCatching { bluetoothAdapter?.isEnabled == true }.getOrDefault(false)
        if (result.resultCode == android.app.Activity.RESULT_OK && bluetoothEnabled) {
            searchAfterBluetoothEnable = true
            deviceMessage = "Bluetooth включён. Подготавливаем поиск адаптеров…"
        } else {
            searchAfterBluetoothEnable = false
            deviceMessage = "Bluetooth не включён. Поиск адаптеров не запущен."
        }
    }

    LaunchedEffect(searchAfterBluetoothEnable, bluetoothEnabled) {
        if (searchAfterBluetoothEnable && bluetoothEnabled) {
            searchAfterBluetoothEnable = false
            requestTransportAccess()
        }
    }

    DisposableEffect(context, bluetoothAdapter) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action != BluetoothAdapter.ACTION_STATE_CHANGED) return
                val enabled = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR) == BluetoothAdapter.STATE_ON
                bluetoothEnabled = enabled
                if (!enabled) {
                    searchAfterBluetoothEnable = false
                    stopBleScan()
                    deviceMessage = "Bluetooth выключен. Включите его, чтобы искать адаптеры."
                }
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            stopBleScan()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = TorqmaxPalette.backgroundElevated, shadowElevation = 2.dp) {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box {
                                TextButton(
                                    onClick = { showAppMenu = true },
                                    modifier = Modifier.testTag("app_navigation_menu"),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("☰", color = TorqmaxPalette.champagneBright,
                                        style = MaterialTheme.typography.titleLarge)
                                }
                                DropdownMenu(
                                    expanded = showAppMenu,
                                    onDismissRequest = { showAppMenu = false }
                                ) {
                                    listOf(
                                        AppTab.OVERVIEW to "Главная",
                                        AppTab.DATA to "Датчики",
                                        AppTab.FAULTS to "Ошибки",
                                        AppTab.SESSIONS to "Журнал",
                                        AppTab.SERVICE to "Ещё"
                                    ).forEach { (tab, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = { navigateToTab(tab) }
                                        )
                                    }
                                }
                            }
                            Surface(color = TorqmaxPalette.surfaceRaised,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)) {
                                Text("T", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    color = TorqmaxPalette.champagneBright, style = MaterialTheme.typography.titleMedium,
                                    fontFamily = FontFamily.Monospace)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text("ELM327 DIAGNOSTICS", style = MaterialTheme.typography.titleSmall,
                                    color = TorqmaxPalette.ivory, letterSpacing = 0.8.sp, maxLines = 1)
                                Text("OBD-II  /  " + (if (state.connected) "АДАПТЕР ПОДКЛЮЧЁН" else "ОЖИДАНИЕ ПОДКЛЮЧЕНИЯ"),
                                    style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted, maxLines = 1)
                            }
                        }
                        Surface(color = if (state.connected) Color(0xFF082B3A) else Color(0xFF30230C),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)) {
                            Text(if (state.connected) "АДАПТЕР ONLINE" else "OFFLINE",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                color = if (state.connected) TorqmaxPalette.success else TorqmaxPalette.warning)
                        }
                    }
                }
            }
        },
        bottomBar = {
            val tabItems = listOf(
                AppTab.OVERVIEW to "Главная",
                AppTab.DATA to "Датчики",
                AppTab.FAULTS to "Ошибки",
                AppTab.SESSIONS to "Журнал",
                AppTab.SERVICE to "Еще"
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = TorqmaxPalette.backgroundElevated,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                shadowElevation = 20.dp,
                border = BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 7.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    tabItems.forEach { (tab, label) ->
                        val selected = selectedTab == tab
                        val navigationTag = when (tab) {
                            AppTab.DATA -> "navigation_tab_parameters"
                            AppTab.FAULTS -> "navigation_tab_faults"
                            AppTab.OVERVIEW -> "navigation_tab_information"
                            AppTab.SESSIONS -> "navigation_sessions_item"
                            AppTab.SERVICE -> "navigation_tab_service"
                        }
                        Column(
                            modifier = Modifier.weight(1f)
                                .clip(RoundedCornerShape(15.dp))
                                .background(
                                    if (selected) Brush.verticalGradient(
                                        listOf(
                                            TorqmaxPalette.champagne.copy(alpha = 0.20f),
                                            TorqmaxPalette.champagne.copy(alpha = 0.055f)
                                        )
                                    ) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .clickable { navigateToTab(tab) }
                                .testTag(navigationTag)
                                .padding(horizontal = 2.dp, vertical = 8.dp),
                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            NightshiftNavGlyph(
                                tab,
                                if (selected) TorqmaxPalette.champagne else TorqmaxPalette.subdued
                            )
                            Text(
                                label,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) TorqmaxPalette.champagne else TorqmaxPalette.subdued
                            )
                            Box(
                                modifier = Modifier.width(if (selected) 17.dp else 4.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        if (selected) TorqmaxPalette.champagne
                                        else Color.Transparent
                                    )
                            )
                        }
                    }
                }
            }
        }
    ) { contentPadding ->
        if (showLegacyContent) {
        LazyColumn(
            state = pageListState,
            modifier = Modifier.testTag("main_page_list").fillMaxSize().background(Brush.verticalGradient(listOf(TorqmaxPalette.backgroundElevated, TorqmaxPalette.background, TorqmaxPalette.backgroundElevated))).padding(contentPadding).padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (selectedTab != AppTab.OVERVIEW) {
                item {
                    val page = when (selectedTab) {
                        AppTab.DATA -> Triple("01  /  LIVE SYSTEM", "Данные автомобиля", "Поток параметров, графики и контроль датчиков")
                        AppTab.FAULTS -> Triple("02  /  HEALTH REPORT", "Диагностика", "Коды неисправностей и результаты проверок ЭБУ")
                        AppTab.SESSIONS -> Triple("03  /  DRIVE HISTORY", "История сеансов", "Записи измерений, сравнение и экспорт отчётов")
                        AppTab.SERVICE -> Triple("04  /  WORKSHOP", "Инструменты", "Подключение адаптера, тесты и технический журнал")
                        else -> Triple("NIGHTSHIFT", "Обзор", "Управление автомобилем")
                    }
                    val metric = when (selectedTab) {
                        AppTab.DATA -> state.readings.size.toString() to "ПАРАМЕТРОВ"
                        AppTab.FAULTS -> (if (state.troubleCodeModesRead.isEmpty()) "—" else state.troubleCodes.size.toString()) to "КОДОВ DTC"
                        AppTab.SESSIONS -> state.savedSessions.size.toString() to "СЕАНСОВ"
                        AppTab.SERVICE -> state.logs.size.toString() to "СОБЫТИЙ"
                        else -> "—" to "СТАТУС"
                    }
                    NightshiftPageHero(
                        page.first, page.second, page.third, metric.first, metric.second, state.connected,
                        if (selectedTab == AppTab.FAULTS && state.troubleCodes.isNotEmpty()) TorqmaxPalette.warning else TorqmaxPalette.bronze,
                        connectionDetail = state.dashboardMessage.takeIf {
                            state.connected && it.contains("ЭБУ не отвечает", ignoreCase = true)
                        },
                        onMetricClick = {
                            when (selectedTab) {
                                AppTab.DATA -> scope.launch { pageListState.animateScrollToItem(8); sensorListBringIntoViewRequester.bringIntoView() }
                                AppTab.FAULTS -> scope.launch { pageListState.animateScrollToItem(1) }
                                AppTab.SESSIONS -> scope.launch { sessionHistoryBringIntoViewRequester.bringIntoView() }
                                AppTab.SERVICE -> scope.launch {
                                    // The service page has a long, fixed sequence of lazy items before the terminal.
                                    // Scroll to its actual item so it is composed before requesting visibility.
                                    pageListState.animateScrollToItem(32)
                                    serviceTerminalBringIntoViewRequester.bringIntoView()
                                }
                                AppTab.OVERVIEW -> Unit
                            }
                        }
                    )
                }
            }
            if (selectedTab == AppTab.OVERVIEW) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("NIGHTSHIFT  /  CONTROL CENTER", color = TorqmaxPalette.champagne,
                            style = MaterialTheme.typography.labelSmall, letterSpacing = 1.5.sp)
                        Text("Приборная панель", modifier = Modifier.testTag("overview_page_title"),
                            style = MaterialTheme.typography.headlineSmall, color = TorqmaxPalette.ivory)
                    }
                    Surface(color = TorqmaxPalette.surfaceRaised, shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, TorqmaxPalette.border)) {
                        Text("OBD-II", modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            color = TorqmaxPalette.champagneBright, style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace)
                    }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.30f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(TorqmaxPalette.surfaceRaised, TorqmaxPalette.surface, TorqmaxPalette.backgroundElevated))).padding(22.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text(tr("ELM327  /  OBD-II DIAGNOSTIC SYSTEM", language),
                                modifier = Modifier.weight(1f), color = TorqmaxPalette.champagne,
                                style = MaterialTheme.typography.labelSmall, maxLines = 2)
                            Box {
                                TextButton(
                                    onClick = { showLanguageMenu = true },
                                    modifier = Modifier.testTag("language_selector"),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(language.code + " ▾", style = MaterialTheme.typography.labelSmall,
                                        color = TorqmaxPalette.champagneBright)
                                }
                                DropdownMenu(
                                    expanded = showLanguageMenu,
                                    onDismissRequest = { showLanguageMenu = false }
                                ) {
                                    UiLanguage.values().forEach { lang ->
                                        DropdownMenuItem(
                                            text = { Text(lang.code) },
                                            onClick = {
                                                language = lang
                                                context.getSharedPreferences("ui", Context.MODE_PRIVATE)
                                                    .edit { putString("language", lang.code) }
                                                showLanguageMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        val garageVehicle = state.savedVehicles.firstOrNull { it.id == state.activeVehicleId }
                        if (garageVehicle != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                if (garageVehicle.year.isNotBlank()) {
                                    Surface(color = TorqmaxPalette.surfaceRaised, shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)) {
                                        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(tr("ГОД", language), style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.subdued)
                                            Text(garageVehicle.year, style = MaterialTheme.typography.titleSmall, color = TorqmaxPalette.ivory)
                                        }
                                    }
                                }
                                if (garageVehicle.engine.isNotBlank()) {
                                    Surface(color = TorqmaxPalette.surfaceRaised, shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)) {
                                        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(tr("ДВИГАТЕЛЬ", language), style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.subdued)
                                            Text(garageVehicle.engine, style = MaterialTheme.typography.titleSmall, color = TorqmaxPalette.ivory)
                                        }
                                    }
                                }
                            }
                            if (garageVehicle.vin.isNotBlank()) {
                                val maskedVin = "•••••••••••••" + garageVehicle.vin.takeLast(4)
                                Text("VIN  $maskedVin", style = MaterialTheme.typography.labelSmall,
                                    color = TorqmaxPalette.subdued, fontFamily = FontFamily.Monospace)
                            }
                        } else {
                            TextButton(onClick = { selectedTab = AppTab.OVERVIEW; showAddVehicleDialog = true }) {
                                Text(tr("＋  ДОБАВИТЬ АВТОМОБИЛЬ", language), color = TorqmaxPalette.champagne)
                            }
                        }
                        CockpitVehicleVisualizer(
                            selectedNode = selectedVehicleNode,
                            onNodeSelected = { node ->
                                selectedVehicleNode = node
                                navigateToTab(if (node == "Двигатель") AppTab.DATA else AppTab.FAULTS)
                            },
                            hasFaults = state.troubleCodes.isNotEmpty(),
                            connected = state.connected,
                            diagnosticsVerified = state.healthScanCompletedAtMillis != null
                        )
                        Text(tr("ТОЧНОСТЬ • ТЕЛЕМЕТРИЯ ЭБУ В РЕАЛЬНОМ ВРЕМЕНИ", language), style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.subdued, letterSpacing = 1.4.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tr(if (state.connected) "АДАПТЕР ПОДКЛЮЧЁН" else "АДАПТЕР НЕ ПОДКЛЮЧЁН", language),
                                color = if (state.connected) TorqmaxPalette.champagne else TorqmaxPalette.warning,
                                style = MaterialTheme.typography.labelLarge)
                            val ecuStatus = when {
                                state.busy -> "ВЫПОЛНЯЕТСЯ"
                                !state.connected -> "ОЖИДАНИЕ АДАПТЕРА"
                                state.ecuResponding == true -> "ЭБУ ОТВЕЧАЕТ"
                                state.ecuResponding == false -> "ЭБУ НЕ ОТВЕЧАЕТ"
                                else -> "ОТВЕТ ЭБУ НЕ ПРОВЕРЕН"
                            }
                            Text(tr(ecuStatus, language),
                                color = when {
                                    state.busy -> TorqmaxPalette.warning
                                    state.ecuResponding == true -> TorqmaxPalette.success
                                    state.ecuResponding == false -> TorqmaxPalette.warning
                                    else -> TorqmaxPalette.muted
                                },
                                style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Text(
                    "Универсальные данные OBD-II носят справочный характер. Выполняйте диагностику только на безопасно припаркованном автомобиле.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (selectedTab == AppTab.OVERVIEW) {
            item {
                CockpitGaugeCluster(readings = state.readings.values.toList(), history = state.liveHistory)
            }
            item {
                PremiumTelemetryPanel(
                    readings = state.readings,
                    updatedAtMillis = state.readingUpdatedAtMillis,
                    latencyMillis = state.readingLatencyMillis,
                    pollingCycleDurationMillis = state.pollingCycleDurationMillis,
                    pollingCycleRequestCount = state.pollingCycleRequestCount,
                    staleAfterMillis = 15_000L,
                    onReadingClick = { selectedSensorDetails = it },
                    onCountClick = { selectedTab = AppTab.DATA }
                )
            }
            item {
                Text(tr("БЫСТРЫЙ ДОСТУП", language), style = MaterialTheme.typography.labelLarge, color = TorqmaxPalette.champagne, letterSpacing = 1.5.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(AppTab.DATA to tr("Живые данные", language), AppTab.FAULTS to "Ошибки").forEach { (tab, label) ->
                        Card(modifier = Modifier.weight(1f).clickable { selectedTab = tab }, shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(defaultElevation = 3.dp), colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface), border = BorderStroke(1.dp, if (tab == AppTab.DATA) TorqmaxPalette.champagne.copy(alpha = 0.38f) else TorqmaxPalette.warning.copy(alpha = 0.34f))) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(if (tab == AppTab.DATA) "⌁" else "⚠", color = if (tab == AppTab.DATA) TorqmaxPalette.champagne else TorqmaxPalette.warning, style = MaterialTheme.typography.headlineMedium)
                                Text(label, style = MaterialTheme.typography.titleSmall)
                                TextButton(onClick = { selectedTab = tab }) { Text("Открыть") }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(AppTab.SESSIONS to tr("Журнал", language), AppTab.SERVICE to tr("Инструменты", language)).forEach { (tab, label) ->
                        Card(modifier = Modifier.weight(1f).clickable { selectedTab = tab }, shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(defaultElevation = 3.dp), colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface), border = BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.22f))) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(if (tab == AppTab.SESSIONS) "▤" else "⌘", color = TorqmaxPalette.champagne, style = MaterialTheme.typography.headlineMedium)
                                Text(label, style = MaterialTheme.typography.titleSmall)
                                TextButton(onClick = { selectedTab = tab }) { Text("Открыть") }
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        selectedTab = AppTab.FAULTS
                        viewModel.runHealthCheck()
                    },
                    enabled = state.connected && !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp)
                ) {
                    Text("ЗАПУСТИТЬ ОБЩУЮ ДИАГНОСТИКУ")
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface), border = BorderStroke(1.dp, TorqmaxPalette.borderSubtle), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("CONNECTION SETUP", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.bronze, letterSpacing = 1.4.sp)
                                Text(tr("Тип подключения", language), style = MaterialTheme.typography.titleLarge, color = TorqmaxPalette.ivory)
                            }
                            Surface(color = if (state.connected) Color(0xFF082B3A) else Color(0xFF30230C), shape = MaterialTheme.shapes.small) {
                                Text(if (state.connected) "АДАПТЕР ONLINE" else "OFFLINE", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = if (state.connected) TorqmaxPalette.success else TorqmaxPalette.warning, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                    TransportChoice.entries.forEach { choice ->
                        FilterChip(
                            selected = selectedTransport == choice,
                            onClick = {
                                if (!state.connected && !state.busy) {
                                    stopBleScan()
                                    selectedTransport = choice
                                    deviceMessage = ""
                                    selectedBluetooth = null
                                    selectedUsb = null
                                }
                            },
                            label = { Text(choice.title) },
                            enabled = !state.connected && !state.busy
                        )
                    }
                    }
                        Text(tr("Выберите способ соединения телефона с адаптером ELM327. Bluetooth, USB и Wi-Fi — это интерфейсы связи, а не протоколы автомобиля.", language),
                            style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)

                        if (selectedTransport == TransportChoice.DEMO) {
                            Text("ВИРТУАЛЬНЫЙ ЭБУ  /  DEMO MODE",
                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                            Text("Профиль автомобиля", style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                VirtualEcuProfile.entries.forEach { profile ->
                                    FilterChip(
                                        selected = selectedDemoProfile == profile,
                                        onClick = {
                                            selectedDemoProfile = profile
                                            demoTransport = null
                                        },
                                        enabled = !state.connected && !state.busy,
                                        label = { Text(profile.title) },
                                        modifier = Modifier.testTag("demo_profile_${profile.name.lowercase()}")
                                    )
                                }
                            }
                            Text(selectedDemoProfile.description,
                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                            Text("Версия виртуального клона ELM327", style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                VirtualElmCloneVersion.entries.forEach { version ->
                                    FilterChip(
                                        selected = selectedDemoClone == version,
                                        onClick = { selectedDemoClone = version; demoTransport = null },
                                        enabled = !state.connected && !state.busy,
                                        label = { Text(version.title) }
                                    )
                                }
                            }
                            Text("Сценарий неисправности связи", style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                VirtualElmFaultMode.entries.forEach { fault ->
                                    FilterChip(
                                        selected = selectedDemoFault == fault,
                                        onClick = {
                                            selectedDemoFault = fault
                                            demoTransport?.setFaultMode(fault)
                                        },
                                        enabled = true,
                                        label = { Text(fault.title) },
                                        modifier = Modifier.testTag("demo_fault_${fault.name.lowercase()}")
                                    )
                                }
                            }
                            Text(
                                "Сценарии применяются на уровне виртуального ELM-транспорта. В UDS тестовые команды 2F/30 отклоняются безопасным NRC; физические исполнительные механизмы не активируются.",
                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted
                            )
                        }

                        Text("ПРОТОКОЛ ЭБУ  /  ATSP", style = MaterialTheme.typography.labelSmall,
                            color = TorqmaxPalette.champagne, letterSpacing = 1.1.sp)
                        Box {
                            OutlinedButton(onClick = { showElmProtocolMenu = true },
                                enabled = !state.connected && !state.busy, modifier = Modifier.fillMaxWidth()) {
                                Text(when (state.elmProtocolSelection) {
                                    "0" -> "ATSP0 — Автоопределение"
                                    "1" -> "ATSP1 — SAE J1850 PWM"
                                    "2" -> "ATSP2 — SAE J1850 VPW"
                                    "3" -> "ATSP3 — ISO 9141-2"
                                    "4" -> "ATSP4 — ISO 14230 KWP (5 baud)"
                                    "5" -> "ATSP5 — ISO 14230 KWP (Fast Init)"
                                    "6" -> "ATSP6 — CAN 11 bit / 500 kbit/s"
                                    "7" -> "ATSP7 — CAN 29 bit / 500 kbit/s"
                                    "8" -> "ATSP8 — CAN 11 bit / 250 kbit/s"
                                    else -> "ATSP9 — CAN 29 bit / 250 kbit/s"
                                })
                            }
                            DropdownMenu(expanded = showElmProtocolMenu, onDismissRequest = { showElmProtocolMenu = false }) {
                                listOf(
                                    "0" to "Автоопределение", "1" to "SAE J1850 PWM", "2" to "SAE J1850 VPW",
                                    "3" to "ISO 9141-2", "4" to "ISO 14230 KWP · 5 baud init",
                                    "5" to "ISO 14230 KWP · Fast Init", "6" to "CAN 11 bit · 500 kbit/s",
                                    "7" to "CAN 29 bit · 500 kbit/s", "8" to "CAN 11 bit · 250 kbit/s",
                                    "9" to "CAN 29 bit · 250 kbit/s"
                                ).forEach { (number, name) ->
                                    DropdownMenuItem(text = { Text("ATSP$number — $name") },
                                        onClick = { viewModel.updateElmProtocolSelection(number); showElmProtocolMenu = false })
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !state.connected && !state.busy) {
                                    viewModel.updateElmCloneCompatibilityMode(!state.elmCloneCompatibilityMode)
                                },
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = state.elmCloneCompatibilityMode,
                                onClick = { viewModel.updateElmCloneCompatibilityMode(!state.elmCloneCompatibilityMode) },
                                enabled = !state.connected && !state.busy
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Режим совместимости (медленный опрос для клонов v2.1)")
                                Text(
                                    "Пауза между командами не менее 100 мс.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TorqmaxPalette.muted
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = state.elmResetDelayMs.toString(),
                                onValueChange = viewModel::updateElmResetDelay, modifier = Modifier.weight(1f),
                                label = { Text("Пауза после ATZ, мс") }, singleLine = true,
                                enabled = !state.connected && !state.busy,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            OutlinedTextField(value = state.elmCommandDelayMs.toString(),
                                onValueChange = viewModel::updateElmCommandDelay, modifier = Modifier.weight(1f),
                                label = { Text("Между командами, мс") }, singleLine = true,
                                enabled = !state.connected && !state.busy,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        }
                        Text("Для старых ЭБУ K-Line: ATSP3 (ISO 9141-2), ATSP4 или ATSP5 (KWP2000). ATSP0 включает автоопределение. Значения сохраняются на устройстве.",
                            style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                        state.connectionLabel?.let { activeLabel ->
                            Text(
                                when {
                                    state.reconnecting -> "ВОССТАНОВЛЕНИЕ СВЯЗИ  •  ${state.reconnectAttempt}/3"
                                    state.connected -> "АКТИВНЫЙ КАНАЛ  •  $activeLabel"
                                    else -> "ПОДКЛЮЧЕНИЕ  •  $activeLabel"
                                },
                                modifier = Modifier.testTag(
                                    if (state.reconnecting) "transport_reconnecting" else "active_transport_label"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.reconnecting) TorqmaxPalette.warning else TorqmaxPalette.champagneBright
                            )
                        }
                }
            }
            }
            if (selectedTransport == TransportChoice.WIFI) {
                item {
                    OutlinedTextField(
                        value = state.ip,
                        onValueChange = viewModel::updateIp,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(tr("IP-адрес адаптера", language)) },
                        singleLine = true,
                        enabled = !state.connected && !state.busy
                    )
                }
                item {
                    OutlinedTextField(
                        value = state.port,
                        onValueChange = viewModel::updatePort,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(tr("TCP-порт", language)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = !state.connected && !state.busy
                    )
                }
            }
            if (selectedTransport == TransportChoice.BLUETOOTH) {
                item {
                    Text(tr("Одно меню для Bluetooth-адаптеров. Сопряжённые устройства Classic и устройства BLE ищутся вместе.", language))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = ::requestTransportAccess,
                            enabled = !scanActive && !state.connected && !state.busy
                        ) {
                            if (scanActive) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            else Text(tr("Найти адаптеры", language))
                        }
                        if (scanActive) TextButton(onClick = ::stopBleScan) { Text(tr("Остановить", language)) }
                    }
                }
                items(bluetoothDevices, key = { "${it.kind}-${it.device.address}" }) { candidate ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        RadioButton(selected = selectedBluetooth?.device?.address == candidate.device.address && selectedBluetooth?.kind == candidate.kind, onClick = { selectedBluetooth = candidate })
                        Column {
                            Text(candidate.displayName)
                            Text(candidate.device.address, style = MaterialTheme.typography.labelSmall)
                            candidate.profileHint?.let {
                                Text(it, style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                            }
                        }
                    }
                }
                if (!bluetoothEnabled) item {
                    Card(colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.danger.copy(alpha = 0.12f)), border = BorderStroke(1.dp, TorqmaxPalette.danger)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Bluetooth выключен", color = TorqmaxPalette.danger, style = MaterialTheme.typography.titleSmall)
                            Text("Для поиска адаптеров включите Bluetooth на телефоне.")
                            Button(onClick = { enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }) { Text("Включить Bluetooth") }
                        }
                    }
                }
                if (deviceMessage.isNotBlank()) item { Text(deviceMessage, style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted) }
                if (bluetoothDevices.isEmpty() && !scanActive && bluetoothEnabled) item { Text(tr("Нажмите «Найти адаптеры», чтобы выполнить автоматический поиск.", language), style = MaterialTheme.typography.bodySmall) }
            }
            if (selectedTransport == TransportChoice.USB) {
                item {
                    Text(tr("Подключите USB-адаптер с поддержкой USB Host. Разрешение будет запрошено при подключении.", language))
                    Button(
                        onClick = {
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching { usbManager.deviceList.values.toList() }
                                }
                                val devices = result.getOrElse { error ->
                                    deviceMessage = "Не удалось получить список USB-устройств: ${error.message}"
                                    emptyList()
                                }
                                usbDevices.clear()
                                usbDevices.addAll(devices)
                                selectedUsb = devices.firstOrNull()
                                if (result.isSuccess) {
                                    deviceMessage = if (devices.isEmpty()) {
                                        "USB-устройства не подключены."
                                    } else {
                                        "Выберите USB-последовательный адаптер."
                                    }
                                }
                            }
                        },
                        enabled = !state.connected && !state.busy
                    ) { Text(tr("Обновить список USB-устройств", language)) }
                }
                items(usbDevices, key = { it.deviceId }) { device ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        RadioButton(selected = selectedUsb?.deviceId == device.deviceId, onClick = { selectedUsb = device })
                        Column {
                            Text(device.productName ?: "USB-устройство ${device.deviceId}")
                            Text(tr("VID ${device.vendorId} • PID ${device.productId}", language), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (deviceMessage.isNotBlank()) {
                item { Text(deviceMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            when (selectedTransport) {
                                TransportChoice.WIFI -> viewModel.connect()
                                TransportChoice.BLUETOOTH -> {
                                    val candidate = selectedBluetooth
                                    if (candidate == null) deviceMessage = "Сначала найдите и выберите Bluetooth-адаптер."
                                    else if (candidate.kind == BluetoothKind.CLASSIC) viewModel.connectWithTransport(
                                        BluetoothClassicTransport(candidate.device), "Bluetooth ${candidate.device.address}"
                                    ) else viewModel.connectWithTransport(
                                        BluetoothBleTransport(context, candidate.device), "Bluetooth ${candidate.device.address}"
                                    )
                                }
                                TransportChoice.USB -> {
                                    val device = selectedUsb
                                    if (device == null) deviceMessage = "Обновите список USB-устройств и выберите адаптер."
                                    else viewModel.connectWithTransport(
                                        UsbElmTransport(context, device),
                                        "USB-последовательный порт"
                                    )
                                }
                                TransportChoice.DEMO -> {
                                    val virtual = VirtualElmTransport(
                                        profile = selectedDemoProfile,
                                        cloneVersion = selectedDemoClone,
                                        initialFaultMode = selectedDemoFault
                                    )
                                    demoTransport = virtual
                                    val protocolOverride = when (selectedDemoProfile) {
                                        VirtualEcuProfile.LADA_KALINA_M74 -> "5"
                                        VirtualEcuProfile.MODERN_CAN_UDS, VirtualEcuProfile.HYBRID_EV_DEMO -> "6"
                                        VirtualEcuProfile.COMMERCIAL_J1939 -> "0"
                                    }
                                    viewModel.updateElmProtocolSelection(protocolOverride)
                                    viewModel.connectWithTransport(
                                        virtual,
                                        "Демо • ${selectedDemoProfile.title} • ${selectedDemoClone.title}",
                                        protocolSelectionOverride = protocolOverride
                                    )
                                }
                            }
                        },
                        enabled = !state.busy && !state.connected,
                        modifier = Modifier.weight(1f)
                    ) { Text(tr("Подключить", language)) }
                    Button(
                        onClick = {
                            viewModel.disconnect()
                            demoTransport = null
                        },
                        enabled = state.connected && !state.busy,
                        modifier = Modifier.weight(1f)
                    ) { Text(tr("Отключить", language)) }
                }
                val actionEnabled = state.connected && !state.busy
                val actionTextStyle = MaterialTheme.typography.labelMedium
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = viewModel::testAtz, enabled = actionEnabled, modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 7.dp)) {
                            Text(tr("Проверить ATZ", language), style = actionTextStyle, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                        TextButton(onClick = viewModel::readVehicleInfo, enabled = actionEnabled, modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 7.dp)) {
                            Text(tr("Считать VIN (09)", language), style = actionTextStyle, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = viewModel::readReadiness, enabled = actionEnabled, modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 7.dp)) {
                            Text(tr("Готовность систем (01)", language), style = actionTextStyle, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                        TextButton(onClick = viewModel::readFreezeFrame, enabled = actionEnabled, modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 7.dp)) {
                            Text(tr("Стоп-кадр (02)", language), style = actionTextStyle, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = viewModel::readMode05, enabled = actionEnabled, modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 7.dp)) {
                            Text(tr("Тесты O₂ (05)", language), style = actionTextStyle, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                        TextButton(onClick = viewModel::readMode06, enabled = actionEnabled, modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 7.dp)) {
                            Text(tr("Тесты мониторов (06)", language), style = actionTextStyle, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = viewModel::readTroubleCodes, enabled = actionEnabled, modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 7.dp)) {
                            Text(tr("Сохранённые ошибки", language), style = actionTextStyle, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                        TextButton(onClick = viewModel::readPendingTroubleCodes, enabled = actionEnabled, modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 7.dp)) {
                            Text(tr("Ожидающие ошибки (07)", language), style = actionTextStyle, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = viewModel::readAdapterDiagnostics, enabled = actionEnabled, modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 7.dp)) {
                            Text(tr("Проверка адаптера", language), style = actionTextStyle, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                        TextButton(onClick = viewModel::readPermanentTroubleCodes, enabled = actionEnabled, modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 7.dp)) {
                            Text(tr("Постоянные ошибки (0A)", language), style = actionTextStyle, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                }
                if (state.busy) CircularProgressIndicator()
            }
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.backgroundElevated), border = BorderStroke(1.dp, TorqmaxPalette.borderSubtle)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("MY GARAGE • VEHICLE PROFILES", style = MaterialTheme.typography.labelSmall,
                                    color = TorqmaxPalette.champagne, letterSpacing = 1.2.sp)
                                Text("Гараж автомобилей", style = MaterialTheme.typography.titleLarge, color = TorqmaxPalette.ivory)
                            }
                            if (state.savedVehicles.isEmpty()) {
                                Button(
                                    onClick = { showAddVehicleDialog = true },
                                    modifier = Modifier.testTag("garage_add_vehicle_button"),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                ) { Text("＋ Добавить автомобиль", maxLines = 1) }
                            } else {
                                TextButton(
                                    onClick = { showAddVehicleDialog = true },
                                    modifier = Modifier.testTag("garage_add_vehicle_button")
                                ) { Text("＋ Добавить") }
                            }
                        }
                        val activeVehicle = state.savedVehicles.firstOrNull { it.id == state.activeVehicleId }
                        Text(activeVehicle?.displayName?.let { "АКТИВНЫЙ ПРОФИЛЬ • $it" }
                            ?: "Профиль не выбран — добавьте автомобиль для привязки истории.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (activeVehicle != null) TorqmaxPalette.success else TorqmaxPalette.muted)
                        Text("${state.savedVehicles.size} сохранённых профилей",
                            style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.subdued)
                        val selectedDiagnosticProfile = state.diagnosticProfiles.firstOrNull {
                            it.id == state.selectedDiagnosticProfileId
                        }
                        Box {
                            TextButton(onClick = { showDiagnosticProfileMenu = true }) {
                                Text("ПРОФИЛЬ ДИАГНОСТИКИ • ${selectedDiagnosticProfile?.name ?: "Стандартный OBD-II"}")
                            }
                            DropdownMenu(
                                expanded = showDiagnosticProfileMenu,
                                onDismissRequest = { showDiagnosticProfileMenu = false }
                            ) {
                                state.diagnosticProfiles.forEach { profile ->
                                    DropdownMenuItem(
                                        text = {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(profile.name)
                                                Text(profile.description, style = MaterialTheme.typography.labelSmall,
                                                    color = TorqmaxPalette.muted)
                                            }
                                        },
                                        onClick = {
                                            viewModel.selectDiagnosticProfile(profile.id)
                                            showDiagnosticProfileMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        if (state.savedVehicles.isEmpty()) {
                            Text(
                                tr("Сохраните марку, модель и данные двигателя — приложение привяжет к профилю VIN и историю диагностики.", language),
                                style = MaterialTheme.typography.bodySmall,
                                color = TorqmaxPalette.muted
                            )
                        }
                    }
                }
            }
            items(state.savedVehicles, key = { "vehicle-" + it.id }) { vehicle ->
                var showSystemCatalog by remember(vehicle.id) { mutableStateOf(false) }
                val isActiveVehicle = state.activeVehicleId == vehicle.id
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isActiveVehicle) 4.dp else 1.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isActiveVehicle) TorqmaxPalette.surfaceRaised else TorqmaxPalette.surface), border = BorderStroke(1.dp, if (isActiveVehicle) TorqmaxPalette.success.copy(alpha = 0.42f) else TorqmaxPalette.borderSubtle)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("VEHICLE PROFILE", style = MaterialTheme.typography.labelSmall,
                                    color = TorqmaxPalette.champagne, letterSpacing = 1.1.sp)
                                Text(vehicle.displayName, style = MaterialTheme.typography.titleLarge, color = TorqmaxPalette.ivory)
                            }
                            if (isActiveVehicle) {
                                Surface(color = Color(0xFF082B3A), shape = MaterialTheme.shapes.small) {
                                    Text("АКТИВЕН", modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        color = TorqmaxPalette.success, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        val vehicleDetails = listOf(vehicle.year, vehicle.engine).filter { it.isNotBlank() }
                        if (vehicleDetails.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                vehicleDetails.forEach { detail ->
                                    Surface(color = TorqmaxPalette.background, shape = MaterialTheme.shapes.small) {
                                        Text(detail, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            color = TorqmaxPalette.muted, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        } else {
                            Text(tr("Данные автомобиля не указаны", language), style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                        }
                        val maskedVehicleVin = if (vehicle.vin.isNotBlank()) "VIN  •••••••••••••${vehicle.vin.takeLast(4)}" else tr("VIN не сохранён", language)
                        Text(maskedVehicleVin,
                            style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.subdued, fontFamily = FontFamily.Monospace)
                        val systemCandidates = EcuSystemCatalog.candidatesFor(vehicle)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("${systemCandidates.size} семейств систем для проверки",
                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                            TextButton(onClick = { showSystemCatalog = !showSystemCatalog }) {
                                Text(if (showSystemCatalog) "Свернуть" else "Системы и блоки")
                            }
                        }
                        if (showSystemCatalog) {
                            Surface(modifier = Modifier.fillMaxWidth(), color = TorqmaxPalette.background, shape = MaterialTheme.shapes.large) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text("КАТАЛОГ ВОЗМОЖНЫХ СИСТЕМ", style = MaterialTheme.typography.labelSmall,
                                        color = TorqmaxPalette.warning, letterSpacing = 0.8.sp)
                                    Text(tr("Это перечень систем для проверки, а не список найденных ЭБУ. Наличие каждого блока определяется сканированием конкретного автомобиля.", language),
                                        style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                                    systemCandidates.forEachIndexed { candidateIndex, candidate ->
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                                Text(candidate.family.title,
                                                    modifier = Modifier.weight(1f),
                                                    style = MaterialTheme.typography.bodyMedium, color = TorqmaxPalette.ivory)
                                                Surface(color = TorqmaxPalette.surfaceRaised, shape = MaterialTheme.shapes.small) {
                                                    Text("КАНДИДАТ",
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                        style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.warning)
                                                }
                                            }
                                            Text(candidate.reason,
                                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.subdued)
                                            val elmAccess = candidate.family.elm327Access()
                                            Text(elmAccess.title,
                                                modifier = Modifier.testTag("ecu_access_${candidate.family.name.lowercase()}"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TorqmaxPalette.champagne)
                                            Text(elmAccess.details,
                                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                                            Text(candidate.family.description + " Протоколы: " + candidate.family.typicalProtocols,
                                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                                            candidate.family.typicalOperations().forEach { operation ->
                                                Text("• " + operation, style = MaterialTheme.typography.labelSmall,
                                                    color = TorqmaxPalette.muted)
                                            }
                                            val candidateSensors = VehicleSensorCatalog.forSystem(candidate.family)
                                            if (candidateSensors.isNotEmpty()) {
                                                Text("ДАТЧИКИ И ПАРАМЕТРЫ • КАНДИДАТЫ",
                                                    style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                                                candidateSensors.forEach { sensor ->
                                                    val accessLabel = when (sensor.access) {
                                                        SensorAccess.STANDARD_OBD -> "OBD-II PID ${sensor.standardPid}"
                                                        SensorAccess.OEM_DIAGNOSTIC -> "OEM / ЭБУ"
                                                        SensorAccess.SPECIALIZED_ADAPTER -> "Спец. адаптер"
                                                    }
                                                    Text(
                                                        "• ${sensor.name}${if (sensor.unit.isNotBlank()) " (${sensor.unit})" else ""} — $accessLabel",
                                                        style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted
                                                    )
                                                }
                                            }
                                            if (candidateIndex < systemCandidates.lastIndex) {
                                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TorqmaxPalette.surfaceRaised))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { viewModel.deleteVehicle(vehicle.id) }) { Text(tr("Удалить", language)) }
                            TextButton(onClick = { viewModel.selectVehicle(vehicle.id) }, enabled = !isActiveVehicle) {
                                Text(if (isActiveVehicle) tr("Выбран", language) else tr("Сделать активным", language))
                            }
                        }
                    }
                }
            }
            }
            }

            if (selectedTab == AppTab.SERVICE) {

            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.32f))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NightshiftSectionTitle("ПРОВЕРКА ПЕРЕД ПОКУПКОЙ • АВТОПОДБОР")
                        Text("Считываются только доступные стандартные OBD-II данные. Неподдерживаемые PID не считаются пройденными; неполная готовность мониторов может быть следствием недавнего сброса, но сама по себе его не доказывает.",
                            style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                        Button(onClick = { viewModel.runPrePurchaseInspection() }, enabled = state.connected && !state.busy, modifier = Modifier.fillMaxWidth()) {
                            Text("ЗАПУСТИТЬ ПРОВЕРКУ")
                        }
                        state.prePurchaseInspection?.let { result ->
                            Text(result.verdict, color = if (result.suspiciousReset || result.pendingCodes.isNotEmpty() || result.permanentCodes.isNotEmpty()) TorqmaxPalette.warning else TorqmaxPalette.champagne,
                                style = MaterialTheme.typography.titleSmall)
                            Text("VIN: ${result.vin ?: "не получен"}")
                            Text("После сброса: ${result.distanceSinceClearKm?.let { "$it км" } ?: "PID 31 недоступен"} • С запуска: ${result.engineRunTimeMinutes?.let { "$it мин" } ?: "PID 4E недоступен"}")
                            Text("Ожидающие DTC: ${result.pendingCodes.ifEmpty { listOf("нет в ответе / не подтверждено") }.joinToString()}")
                            Text("Постоянные DTC: ${result.permanentCodes.ifEmpty { listOf("нет в ответе / не подтверждено") }.joinToString()}")
                            Text("Полученные данные: ${result.supportedChecks.joinToString().ifBlank { "нет подтверждённых проверок" }}", style = MaterialTheme.typography.bodySmall)
                            result.warnings.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.warning) }
                        }
                    }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.warning.copy(alpha = 0.28f))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        NightshiftSectionTitle("ТЕСТ АКБ И ГЕНЕРАТОРА")
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("Измерения напряжения АКБ и системы зарядки", modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                            TextButton(onClick = { technicalInfo = "Проводите измерения на безопасно стоящем автомобиле. Для этапа запуска попросите помощника запустить двигатель; приложение фиксирует минимум в течение 10 секунд. ATRV измеряет напряжение на стороне адаптера/бортсети, а не напрямую на клеммах АКБ. Вердикт ориентировочный и не заменяет нагрузочную проверку мультиметром/тестером." }) { Text("(i)", maxLines = 1, softWrap = false) }
                        }
                        Text("Источник: ${state.batteryTest.voltageSource ?: "не определён"}", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                        Text("Покой: ${state.batteryTest.restingVoltage?.let { "%.2f В".format(it) } ?: "—"} • Пуск (min): ${state.batteryTest.crankingMinimumVoltage?.let { "%.2f В".format(it) } ?: "—"} • Холостой ход: ${state.batteryTest.chargingVoltage?.let { "%.2f В".format(it) } ?: "—"}")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { viewModel.captureBatteryStage("rest") }, enabled = state.connected && !state.busy, modifier = Modifier.weight(1f)) { Text("Покой", maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                            OutlinedButton(onClick = { viewModel.captureBatteryStage("crank") }, enabled = state.connected && !state.busy, modifier = Modifier.weight(1f)) { Text("Запуск (10с)", maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                            OutlinedButton(onClick = { viewModel.captureBatteryStage("idle") }, enabled = state.connected && !state.busy, modifier = Modifier.weight(1f)) { Text("Зарядка", maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                        }
                        Text(state.batteryTestMessage, style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.warning)
                     }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.32f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().background(
                            Brush.verticalGradient(listOf(TorqmaxPalette.surfaceRaised, TorqmaxPalette.surface))
                        ).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        NightshiftSectionTitle("КОДИРОВАНИЕ И СЕРВИСНЫЕ ПРОЦЕДУРЫ")
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("Каталог сервисных функций", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                            TextButton(onClick = { technicalInfo = "Функции OEM-уровня. Доступность определяется конкретным автомобилем, ЭБУ и адаптером — наличие пункта в каталоге не означает, что команда поддерживается." }) { Text("(i)", maxLines = 1, softWrap = false) }
                        }
                        com.example.elmdiag.domain.ServiceProcedureCatalog.procedures.forEachIndexed { index, procedure ->
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    Text(
                                        procedure.title,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TorqmaxPalette.ivory
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    val (status, statusColor) = when (procedure.availability) {
                                        com.example.elmdiag.domain.ProcedureAvailability.CATALOG_ONLY ->
                                            "READ ONLY" to TorqmaxPalette.information
                                        com.example.elmdiag.domain.ProcedureAvailability.VEHICLE_PROFILE_REQUIRED ->
                                            "НУЖЕН ПРОФИЛЬ" to TorqmaxPalette.warning
                                        com.example.elmdiag.domain.ProcedureAvailability.SAFETY_RESTRICTED ->
                                            "ОГРАНИЧЕНО" to TorqmaxPalette.danger
                                    }
                                    Text(status, style = MaterialTheme.typography.labelSmall, color = statusColor, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                }
                                Text(procedure.system, style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                                Text(procedure.description, style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                                TextButton(onClick = { technicalInfo = "Условия: ${procedure.requirements}\n\nБезопасность: ${procedure.safetyNote}" },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp, vertical = 0.dp)) {
                                    Text("(i) Условия и безопасность", maxLines = 1, softWrap = false, color = TorqmaxPalette.muted)
                                }
                            }
                            if (index != com.example.elmdiag.domain.ServiceProcedureCatalog.procedures.lastIndex) {
                                androidx.compose.material3.HorizontalDivider(color = TorqmaxPalette.borderSubtle, thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.border)) {
                    Column(modifier = Modifier.fillMaxWidth().background(
                        Brush.verticalGradient(listOf(TorqmaxPalette.surfaceRaised, TorqmaxPalette.surface))
                    ).padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        NightshiftSectionTitle(tr("САМОПРОВЕРКА АДАПТЕРА", language))
                        val adapterInfo = state.adapterDiagnostics
                        if (adapterInfo == null) {
                            Text(tr("Проверка не выполнялась. Здесь отображаются прошивка, протокол и напряжение самого адаптера, а не ЭБУ автомобиля.", language), style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                        } else {
                            Text(tr("Прошивка: ${adapterInfo.elmVersion}", language), color = TorqmaxPalette.ivory)
                            Text(tr("Протокол: ${adapterInfo.protocolDescription} (${adapterInfo.protocolNumber})", language), color = TorqmaxPalette.ivory)
                            Text(adapterInfo.protocolAssessment, style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.warning)
                            val capabilityLabels = adapterInfo.adapterCapabilities.mapNotNull { capability ->
                                when (capability) {
                                    com.example.elmdiag.domain.AdapterCapability.ELM327_OBD2 -> "Generic OBD-II"
                                    com.example.elmdiag.domain.AdapterCapability.KLINE -> "K-Line"
                                    com.example.elmdiag.domain.AdapterCapability.J1850 -> "J1850"
                                    else -> null
                                }
                            }
                            Text("ОПРЕДЕЛЁННЫЕ ВОЗМОЖНОСТИ", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.bronze, letterSpacing = 1.sp)
                            Text(capabilityLabels.ifEmpty { listOf("нет") }.joinToString(" • "), color = TorqmaxPalette.ivory)
                            Text("UDS / OEM / DoIP не подтверждаются одним ATDPN.",
                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                            Text(tr("Напряжение адаптера: ${adapterInfo.supplyVoltage}", language), color = TorqmaxPalette.ivory)
                        }
                    }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.warning.copy(alpha = 0.24f))) {
                    Column(modifier = Modifier.fillMaxWidth().background(
                        Brush.verticalGradient(listOf(TorqmaxPalette.surfaceRaised, TorqmaxPalette.surface))
                    ).padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        NightshiftSectionTitle(tr("ГОТОВНОСТЬ ЭКОЛОГИЧЕСКИХ СИСТЕМ", language), TorqmaxPalette.warning)
                        val readiness = state.readiness
                        Text(readiness?.let { "Лампа MIL: ${if (it.milOn) "ВКЛ" else "ВЫКЛ"} • Сохранённых ошибок: ${it.storedDtcCount}" } ?: "Не считано — зависит от поддержки со стороны ЭБУ",
                            color = TorqmaxPalette.ivory)
                        readiness?.let { status ->
                            Text(tr("Байты состояния мониторов (B–D): ${status.statusBytes}", language),
                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                            if (status.compressionIgnition == null) {
                                Text("Некорректный формат ответа PID 01: ожидались ровно три байта HEX.",
                                    style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.warning)
                            } else if (status.monitors.isEmpty()) {
                                Text("ЭБУ не сообщил о поддерживаемых мониторах готовности.",
                                    style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                            } else {
                                status.monitors.forEach { monitor ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                        Text(monitor.name, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            if (monitor.complete) "Завершён" else "Не завершён",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (monitor.complete) TorqmaxPalette.success else TorqmaxPalette.warning
                                        )
                                    }
                                }
                                Text("Показываются только поддерживаемые ЭБУ мониторы. Завершённость не означает, что тест пройден успешно.",
                                    style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                            }
                        }
                    }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.borderSubtle)) {
                    Column(modifier = Modifier.fillMaxWidth().background(
                        Brush.verticalGradient(listOf(TorqmaxPalette.surfaceRaised, TorqmaxPalette.surface))
                    ).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NightshiftSectionTitle("ПОЛЬЗОВАТЕЛЬСКИЕ PID")
                        Text("Собственные read-only параметры по формуле. Поддерживаются HEX-запрос, префикс ответа, байтовые переменные A…Z/AA…, арифметика и безопасные функции.",
                            style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                        Button(onClick = { showCustomPidEditor = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("＋ ДОБАВИТЬ CUSTOM PID")
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { importCustomPidLauncher.launch(arrayOf("application/json", "text/*")) },
                                modifier = Modifier.weight(1f)) { Text("Импорт", maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                            OutlinedButton(onClick = { importTorqueCsvLauncher.launch(arrayOf("text/*", "application/*")) }, modifier = Modifier.weight(1f)) { Text("Torque CSV", maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                            OutlinedButton(onClick = { exportCustomPidLauncher.launch("torqmax-custom-pids.json") },
                                modifier = Modifier.weight(1f), enabled = state.customPids.isNotEmpty()) { Text("Экспорт", maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                        }
                        if (state.customPids.isEmpty()) {
                            Text("Сохранённых пользовательских PID пока нет.", style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                        } else {
                            state.customPids.forEach { definition ->
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(definition.name, style = MaterialTheme.typography.titleSmall, color = TorqmaxPalette.ivory)
                                        Text("${definition.request.uppercase()} → ${definition.responsePrefix.uppercase()} • ${definition.formula}",
                                            style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted, fontFamily = FontFamily.Monospace)
                                        if (definition.make != null || definition.model != null) {
                                            Text(listOfNotNull(definition.make, definition.model, definition.engine).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.subdued)
                                        }
                                    }
                                    Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                                        state.customPidValues[definition.id]?.let { value ->
                                            Text("${"%.2f".format(value)} ${definition.unit}", color = TorqmaxPalette.champagne,
                                                style = MaterialTheme.typography.labelMedium)
                                        }
                                        TextButton(onClick = { viewModel.readCustomPid(definition.id) },
                                            enabled = state.connected && !state.busy && definition.header == null) { Text("Считать") }
                                        TextButton(onClick = { viewModel.deleteCustomPid(definition.id) }) { Text("Удалить") }
                                    }
                                }
                                androidx.compose.material3.HorizontalDivider(color = TorqmaxPalette.borderSubtle, thickness = 0.5.dp)
                            }
                        }
                        Text("PID без отдельного адреса ECU автоматически опрашиваются при подключении (по одному за цикл) и попадают в график и запись сеанса. Кнопка «Считать» запускает разовое чтение. PID с отдельным CAN/ECU-заголовком пока хранятся как профильные данные: выполнение отключено до безопасного переключения и восстановления адреса.",
                            style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.warning)
                    }
                }
            }
            if (showCustomPidEditor) {
                item {
                    CustomPidEditorDialog(
                        onDismiss = { showCustomPidEditor = false },
                        onSave = { definition ->
                            viewModel.saveCustomPid(definition)
                            showCustomPidEditor = false
                        }
                    )
                }
            }
            }
            if (selectedTab == AppTab.DATA) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.28f))) {
                    Row(modifier = Modifier.fillMaxWidth().background(
                        Brush.horizontalGradient(listOf(TorqmaxPalette.surfaceRaised, TorqmaxPalette.backgroundElevated))
                    ).padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("LIVE TELEMETRY", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne, letterSpacing = 1.4.sp)
                            Text(
                                when {
                                    state.readings.isNotEmpty() -> "Поток данных активен"
                                    state.ecuResponding == false -> "ЭБУ не отвечает"
                                    state.ecuResponding == true -> "ЭБУ отвечает • доступных PID нет"
                                    state.connected -> "Проверка ответа ЭБУ"
                                    else -> "Ожидание подключения"
                                },
                                style = MaterialTheme.typography.titleMedium, color = TorqmaxPalette.ivory)
                            Text("${state.readings.size} параметров • ${favoriteSensorPids.size} избранных",
                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                        }
                        Text(if (state.readings.isNotEmpty()) "●" else "○", style = MaterialTheme.typography.headlineLarge,
                            color = if (state.readings.isNotEmpty()) TorqmaxPalette.champagne else TorqmaxPalette.warning)
                    }
                }
            }
            item {
                PremiumTelemetryPanel(
                    readings = state.readings,
                    updatedAtMillis = state.readingUpdatedAtMillis,
                    latencyMillis = state.readingLatencyMillis,
                    pollingCycleDurationMillis = state.pollingCycleDurationMillis,
                    pollingCycleRequestCount = state.pollingCycleRequestCount,
                    staleAfterMillis = 15_000L,
                    onReadingClick = { selectedSensorDetails = it },
                    onCountClick = { scope.launch { pageListState.animateScrollToItem(8); sensorListBringIntoViewRequester.bringIntoView() } }
                )
            }

            item {
                if (state.adapterDiagnostics == null && state.connected) {
                    TextButton(onClick = viewModel::readAdapterDiagnostics, enabled = !state.busy) {
                        Text("Считать напряжение адаптера (ATRV)")
                    }
                }
            }
            item {
                NightshiftSectionTitle(tr("ДАННЫЕ АВТОМОБИЛЯ", language))
                Text(state.vehicleVin?.let { "VIN  $it" } ?: "VIN не считан однозначно — зависит от поддержки ЭБУ", style = MaterialTheme.typography.bodyMedium)
                if (state.connected && (state.detectedLinkProtocol == DetectedLinkProtocol.KWP2000_FAST_INIT || state.detectedLinkProtocol == DetectedLinkProtocol.KWP2000_5_BAUD)) {
                    Button(onClick = viewModel::readKwpEcuPassport, enabled = !state.busy) { Text("Паспорт ЭБУ ВАЗ • KWP 21 80") }
                    state.kwpEcuIdentificationRaw?.let { raw ->
                        Text("Ответ KWP 21 80 (HEX, без неподтверждённой расшифровки)", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                        Text(raw, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
                state.ecuIdentification?.let { identity ->
                    if (identity.vinCandidates.size > 1) {
                        Text("ЭБУ вернул несколько VIN; ни один не выбран автоматически:",
                            style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.warning)
                        identity.vinCandidates.forEach { candidate ->
                            Text("VIN-кандидат: $candidate", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    identity.ecuName?.let { Text(tr("Название ЭБУ: $it", language), style = MaterialTheme.typography.bodySmall) }
                    identity.partNumbers.forEach { value -> Text("Номер блока ЭБУ (UDS F187): $value", style = MaterialTheme.typography.bodySmall) }
                    identity.softwareVersions.forEach { value -> Text("Код ПО (UDS F189): $value", style = MaterialTheme.typography.bodySmall) }
                    Text("Дата калибровки: не получена — нужен документированный DID конкретного ЭБУ.", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                    identity.calibrationIds.forEachIndexed { index, value ->
                        Text(tr("Идентификатор калибровки ${index + 1}: $value", language), style = MaterialTheme.typography.bodySmall)
                    }
                    identity.calibrationVerificationNumbers.forEachIndexed { index, value ->
                        Text(tr("CVN ${index + 1}: $value", language), style = MaterialTheme.typography.bodySmall)
                    }
                    Text(tr("Идентификаторы калибровки/CVN переданы самим ЭБУ и сами по себе не подтверждают подлинность прошивки.", language),
                        style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                }
            }
            item {
                NightshiftSectionTitle(tr("ТЕКУЩИЕ ПАРАМЕТРЫ", language))
                TextButton(
                    onClick = { selectedTab = AppTab.DATA },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ОТКРЫТЬ СПИСОК ВСЕХ ПАРАМЕТРОВ  ↓")
                }
                Text(state.dashboardMessage, style = MaterialTheme.typography.bodySmall)
                if (state.connected) {
                    Text(tr("Параметров OBD-II, поддерживаемых ЭБУ: ${state.supportedPids.size}", language), style = MaterialTheme.typography.labelSmall)
                    Button(onClick = viewModel::scanPowertrainEcus, enabled = !state.busy) {
                        Text(tr("Найти отвечающие ЭБУ OBD-II", language))
                    }
                }
                state.powertrainEcuScanMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                state.powertrainEcus.forEach { ecu ->
                    Text(tr("ЭБУ ${ecu.address} • параметров: ${ecu.supportedPids.size}", language), style = MaterialTheme.typography.labelSmall)
                }


            }
            item {
                val presetReadings = state.readings.values
                    .filter { reading -> dashboardPreset.pids?.contains(reading.pid) ?: true }
                    .sortedWith(compareBy< com.example.elmdiag.domain.ObdReading> { if (it.pid in favoriteSensorPids) 0 else 1 }.thenBy { it.pid.toIntOrNull(16) ?: 99999 })
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NightshiftSectionTitle(tr("ПАНЕЛЬ БЫСТРОГО ДОСТУПА", language))
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DashboardPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = dashboardPreset == preset,
                                onClick = { selectDashboardPreset(preset) },
                                label = { Text(tr(preset.title, language)) }
                            )
                        }
                    }
                    Text(tr("Показываются только параметры, реально доступные от ЭБУ. Избранные датчики располагаются первыми.", language), style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                    if (presetReadings.isEmpty()) {
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.background)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(tr("Здесь будут ваши основные показатели", language), style = MaterialTheme.typography.titleMedium)
                                Text(tr("Добавьте датчики в избранное ниже. На панели отображаются только значения, реально полученные от ЭБУ.", language), style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                            }
                        }
                    } else {
                        presetReadings.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { reading ->
                                    Card(
                                        modifier = Modifier.weight(1f).clickable { selectedSensorDetails = reading },
                                        colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.background)
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(reading.name, style = MaterialTheme.typography.labelMedium, color = TorqmaxPalette.muted, maxLines = 2)
                                            Text("%.1f".format(reading.value), style = MaterialTheme.typography.headlineSmall, color = TorqmaxPalette.ivory, maxLines = 1)
                                            reading.secondaryValue?.let { secondary ->
                                                Text(
                                                    "Коррекция: %.1f%%".format(secondary),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TorqmaxPalette.champagne,
                                                    maxLines = 1
                                                )
                                            }
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(reading.unit, style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                                                Text("PID ${reading.pid}", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.subdued)
                                            }
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            item {
                NightshiftSectionTitle(tr("ГРАФИК ПАРАМЕТРОВ", language))
                val isSessionPlayback = state.selectedSessionId != null && !state.isRecording
                val chartHistory = if (isSessionPlayback) state.selectedSessionSamples.map { LiveSample(it.timestampMillis, it.values) } else state.liveHistory
                val availableChartPids = if (isSessionPlayback) {
                    chartHistory.flatMap { it.values.keys }.distinct().sorted()
                } else state.readings.keys.sorted()
                val chartPid = state.selectedChartPid?.takeIf { it in availableChartPids }
                    ?: if ("0C" in availableChartPids) "0C" else availableChartPids.firstOrNull()
                val chartReading = chartPid?.let { state.readings[it] }
                val chartValues = chartPid?.let { pid -> chartHistory.mapNotNull { it.values[pid] } }.orEmpty()
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(chartPid?.let { state.readings[it]?.name ?: state.customPids.firstOrNull { custom -> "CPID:" + custom.id == it }?.name ?: "Параметр PID $it" } ?: "Ожидание данных от ЭБУ", color = TorqmaxPalette.ivory, style = MaterialTheme.typography.titleMedium)
                                Text(if (chartPid != null) (if (isSessionPlayback) "ВОСПРОИЗВЕДЕНИЕ СЕАНСА • " else "") + "PID $chartPid" + (chartPid?.let { state.readings[it]?.unit }?.let { " • $it" } ?: "") else "No supported readings yet", color = TorqmaxPalette.muted, style = MaterialTheme.typography.labelSmall)
                            }
                            Text(if (state.isRecording) "ЗАПИСЬ • ${state.liveHistory.size}/300" else "Отсчётов: ${chartHistory.size}",
                                color = if (state.isRecording) TorqmaxPalette.warning else TorqmaxPalette.muted, style = MaterialTheme.typography.labelSmall)
                        }
                        if (availableChartPids.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableChartPids.forEach { pid ->
                                    FilterChip(
                                        selected = pid in selectedGraphPids,
                                        onClick = { toggleGraphPid(pid); viewModel.selectChartPid(pid) },
                                        label = { Text(state.readings[pid]?.name ?: state.customPids.firstOrNull { custom -> "CPID:" + custom.id == pid }?.name ?: "Параметр PID $pid") }
                                    )
                                }
                            }
                        }
                        val plotPids = selectedGraphPids.filter { it in availableChartPids }.take(6)
                            .ifEmpty { listOfNotNull(chartPid) }
                        val plotHistory = chartHistory.takeLast(maxOf(2, chartHistory.size * plotZoomPercent / 100))
                        if (plotHistory.size >= 2 && plotPids.isNotEmpty()) {
                            val lineColors = listOf(Color(0xFFFFC857), Color(0xFF52D6C7), Color(0xFF79A9FF),
                                Color(0xFFFF7A90), Color(0xFFB89CFF), Color(0xFF9ED36A))
                            Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                                for (line in 0..3) {
                                    val y = size.height * line / 3f
                                    drawLine(TorqmaxPalette.surfaceRaised, androidx.compose.ui.geometry.Offset(0f, y),
                                        androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = 1.dp.toPx())
                                }
                                plotPids.forEachIndexed { seriesIndex, pid ->
                                    val values = plotHistory.map { it.values[pid] }
                                    val present = values.filterNotNull()
                                    if (present.size >= 2) {
                                        val referenceValues = state.comparisonSessionSamples.mapNotNull { it.values[pid] }
                                        val low = (present + referenceValues).minOrNull() ?: 0.0
                                        val high = (present + referenceValues).maxOrNull() ?: 1.0
                                        val range = (high - low).takeIf { it > 0.000001 } ?: 1.0
                                        val path = Path()
                                        var started = false
                                        values.forEachIndexed { index, value ->
                                            if (value != null) {
                                                val x = size.width * index / (plotHistory.size - 1)
                                                val y = size.height - (((value - low) / range).toFloat() * (size.height - 8f) + 4f)
                                                if (!started) { path.moveTo(x, y); started = true } else path.lineTo(x, y)
                                            }
                                        }
                                        drawPath(path, lineColors[seriesIndex % lineColors.size],
                                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                                        if (state.comparisonSessionId != null && state.comparisonSessionSamples.size >= 2) {
                                            val reference = state.comparisonSessionSamples
                                            val referencePath = Path()
                                            val refStart = reference.first().timestampMillis
                                            val refDuration = (reference.last().timestampMillis - refStart).coerceAtLeast(1L)
                                            var referenceStarted = false
                                            reference.forEach { sample ->
                                                val value = sample.values[pid]
                                                if (value != null) {
                                                    val relativeX = ((sample.timestampMillis - refStart).toFloat() / refDuration).coerceIn(0f, 1f)
                                                    val x = size.width * relativeX
                                                    val y = size.height - (((value - low) / range).toFloat() * (size.height - 8f) + 4f)
                                                    if (!referenceStarted) { referencePath.moveTo(x, y); referenceStarted = true }
                                                    else referencePath.lineTo(x, y)
                                                }
                                            }
                                            if (referenceStarted) drawPath(referencePath, lineColors[seriesIndex % lineColors.size].copy(alpha = 0.9f),
                                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round,
                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()))))
                                        }
                                    }
                                }
                                val cursorX = size.width * plotCursorIndex.coerceIn(0, plotHistory.lastIndex) / (plotHistory.size - 1)
                                drawLine(TorqmaxPalette.ivory, androidx.compose.ui.geometry.Offset(cursorX, 0f),
                                    androidx.compose.ui.geometry.Offset(cursorX, size.height), strokeWidth = 1.5.dp.toPx())
                            }
                            if (state.comparisonSessionId != null) {
                                Text("СПЛОШНАЯ ЛИНИЯ — ОСНОВНОЙ СЕАНС • ПУНКТИР — ЭТАЛОН №${state.comparisonSessionId}",
                                    style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                            }
                            Text("МАСШТАБ ВРЕМЕНИ • ПОСЛЕДНИЕ $plotZoomPercent% ЗАПИСИ",
                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                            Slider(value = plotZoomPercent.toFloat(), onValueChange = { plotZoomPercent = it.toInt().coerceIn(25, 100) },
                                valueRange = 25f..100f)
                            val cursor = plotCursorIndex.coerceIn(0, plotHistory.lastIndex)
                            Text("ВЕРТИКАЛЬНЫЙ КУРСОР • ${DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(plotHistory[cursor].timestampMillis))}",
                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                            Slider(value = cursor.toFloat(), onValueChange = { plotCursorIndex = it.toInt().coerceIn(0, plotHistory.lastIndex) },
                                valueRange = 0f..plotHistory.lastIndex.toFloat())
                            plotPids.forEachIndexed { index, pid ->
                                val sample = plotHistory[cursor]
                                val reading = state.readings[pid]
                                val name = reading?.name ?: state.customPids.firstOrNull { "CPID:" + it.id == pid }?.name ?: "PID $pid"
                                val unit = reading?.unit.orEmpty()
                                val value = sample.values[pid]
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(name, style = MaterialTheme.typography.bodySmall, color = lineColors[index % lineColors.size])
                                    Text(value?.let { "%.2f %s".format(it, unit) } ?: "—",
                                        style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.ivory)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("НАЧАЛО  " + DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(plotHistory.first().timestampMillis)),
                                    color = TorqmaxPalette.subdued, style = MaterialTheme.typography.labelSmall)
                                Text("ПОСЛЕДНИЙ  " + DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(plotHistory.last().timestampMillis)),
                                    color = TorqmaxPalette.subdued, style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            Text(tr("Для записи подключитесь к адаптеру. График строится только по реальным данным ЭБУ.", language), color = TorqmaxPalette.muted, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewModel.setRecording(!state.isRecording) }, enabled = state.connected && (state.isRecording || !state.busy)) {
                                Text(if (state.isRecording) "Приостановить запись" else "Записать параметры")
                            }
                            TextButton(onClick = viewModel::clearLiveHistory, enabled = state.liveHistory.isNotEmpty() && !state.isRecording) { Text(tr("Очистить график", language)) }
                        }
                    }
                }
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.background)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("НЕСКОЛЬКО ГРАФИКОВ", language), style = MaterialTheme.typography.titleMedium, color = TorqmaxPalette.ivory)
                        Text(tr("Выберите от двух до шести параметров. Каждый график имеет собственную шкалу — единицы измерения не смешиваются.", language),
                            style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            availableChartPids.forEach { pid ->
                                FilterChip(
                                    selected = pid in selectedGraphPids,
                                    onClick = { toggleGraphPid(pid) },
                                    enabled = pid in selectedGraphPids || selectedGraphPids.size < 6,
                                    label = { Text(state.readings[pid]?.name ?: state.customPids.firstOrNull { custom -> "CPID:" + custom.id == pid }?.name ?: "PID $pid") }
                                )
                            }
                        }
                        val activeGraphPids = selectedGraphPids.filter { it in availableChartPids }.take(6)
                        if (activeGraphPids.isEmpty()) {
                            Text(tr("Отметьте параметры выше, чтобы сравнивать их динамику во время записи или просмотра сеанса.", language),
                                style = MaterialTheme.typography.bodySmall)
                        } else {
                            activeGraphPids.forEach { pid ->
                                val values = chartHistory.mapNotNull { it.values[pid] }
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(state.readings[pid]?.name ?: state.customPids.firstOrNull { custom -> "CPID:" + custom.id == pid }?.name ?: "PID $pid", style = MaterialTheme.typography.labelLarge)
                                        Text("PID $pid • ${state.readings[pid]?.unit.orEmpty()}", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                                    }
                                    if (values.size >= 2) {
                                        val low = values.minOrNull() ?: 0.0
                                        val high = values.maxOrNull() ?: 1.0
                                        Canvas(modifier = Modifier.fillMaxWidth().height(64.dp)) {
                                            val range = (high - low).takeIf { it > 0.000001 } ?: 1.0
                                            val path = Path()
                                            values.forEachIndexed { index, value ->
                                                val x = size.width * index / (values.size - 1)
                                                val y = size.height - (((value - low) / range).toFloat() * (size.height - 8f) + 4f)
                                                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                            }
                                            drawPath(path, TorqmaxPalette.champagne, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                                        }
                                        Text("MIN ${"%.1f".format(low)}   •   MAX ${"%.1f".format(high)}   •   N=${values.size}",
                                            style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                                    } else {
                                        Text(tr("Недостаточно отсчётов для графика", language), style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                Column(modifier = Modifier.fillMaxWidth().bringIntoViewRequester(sensorListBringIntoViewRequester)) {
                    NightshiftSectionTitle(tr("ПОИСК И ИЗБРАННОЕ", language))
                    OutlinedTextField(
                    value = sensorSearchQuery,
                    onValueChange = { sensorSearchQuery = it },
                    modifier = Modifier.fillMaxWidth().testTag("sensor_search_field"),
                    label = { Text(tr("Найти параметр", language)) },
                    placeholder = { Text("RPM, температура, PID 0C…") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    FilterChip(selected = sensorDisplayMode == "DASHBOARD", onClick = { sensorDisplayMode = "DASHBOARD" }, label = { Text("Приборка • 4 главных") })
                    FilterChip(selected = sensorDisplayMode == "LIST", onClick = { sensorDisplayMode = "LIST" }, label = { Text("Полный список") })
                    FilterChip(selected = showFavoriteSensorsOnly, onClick = { showFavoriteSensorsOnly = !showFavoriteSensorsOnly },
                        label = { Text(if (showFavoriteSensorsOnly) tr("Только избранные", language) else tr("Все параметры", language)) })
                }
                Text("Главные датчики: ${favoriteSensorPids.size}/4 • звезда в карточке добавляет на приборку", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                    Text(
                        tr("Избранных: ${favoriteSensorPids.size} • Доступно сейчас: ${state.readings.size}", language),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (state.isPureElectricVehicle) {
                item(key = "hv_battery_dashboard") {
                    val hv = state.hvBatterySnapshot
                    val speed = state.readings["0D"]?.value
                    val batteryTemperature = hv?.moduleTemperaturesCelsius?.takeIf { it.isNotEmpty() }?.average()
                    Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                        border = BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.28f))) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text("ВЫСОКОВОЛЬТНАЯ СИСТЕМА", style = MaterialTheme.typography.titleSmall, color = TorqmaxPalette.ivory)
                                Text(if (hv?.isSimulatorData == true) "ДЕМО" else "BEV", style = MaterialTheme.typography.labelSmall, color = if (hv?.isSimulatorData == true) TorqmaxPalette.warning else TorqmaxPalette.champagne)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f)) { Text("SOC", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted); Text(hv?.let { "%.1f%%".format(it.socPercent) } ?: "Нет данных", style = MaterialTheme.typography.titleLarge, color = TorqmaxPalette.champagne) }
                                Column(Modifier.weight(1f)) { Text("SOH", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted); Text(hv?.sohPercent?.let { "%.1f%%".format(it) } ?: "Нет данных", style = MaterialTheme.typography.titleLarge, color = TorqmaxPalette.ivory) }
                                Column(Modifier.weight(1f)) { Text("Напряжение ВВБ", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted); Text(hv?.packVoltageVolts?.let { "%.1f В".format(it) } ?: "Нет данных", style = MaterialTheme.typography.titleLarge, color = TorqmaxPalette.ivory) }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f)) { Text("Ток ВВБ", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted); Text(hv?.packCurrentAmps?.let { "%.1f А".format(it) } ?: "Нет данных", style = MaterialTheme.typography.titleLarge, color = TorqmaxPalette.ivory) }
                                Column(Modifier.weight(1f)) { Text("Температура батареи", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted); Text(batteryTemperature?.let { "%.1f °C".format(it) } ?: "Нет данных", style = MaterialTheme.typography.titleLarge, color = TorqmaxPalette.ivory) }
                                Column(Modifier.weight(1f)) { Text("Скорость", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted); Text(speed?.let { "%.0f км/ч".format(it) } ?: "Нет данных", style = MaterialTheme.typography.titleLarge, color = TorqmaxPalette.ivory) }
                            }
                            Text(if (hv?.isSimulatorData == true) "Синтетические значения виртуального BEV-транспорта, не данные BYD или реального автомобиля." else "Для реального автомобиля HV-параметры появятся только после подключения проверенного OEM-декодера. Неизвестные DID и масштабы не подставляются.", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                        }
                    }
                }
            }

            val filteredSensorReadings = state.readings.values
                .filter { reading ->
                    (!state.isPureElectricVehicle || reading.pid == "0D") &&
                        (!showFavoriteSensorsOnly || reading.pid in favoriteSensorPids) &&
                        (sensorSearchQuery.isBlank() ||
                            reading.name.contains(sensorSearchQuery.trim(), ignoreCase = true) ||
                            reading.pid.contains(sensorSearchQuery.trim(), ignoreCase = true) ||
                            reading.unit.contains(sensorSearchQuery.trim(), ignoreCase = true))
                }
                .sortedBy { reading -> (if (reading.pid in favoriteSensorPids) 0 else 1) * 100000 + (reading.pid.toIntOrNull(16) ?: 99999) }
                .let { readings ->
                    if (sensorDisplayMode == "DASHBOARD") {
                        val selected = readings.filter { it.pid in favoriteSensorPids }.take(4)
                        if (selected.isNotEmpty()) selected else readings.take(4)
                    } else readings
                }
            if (filteredSensorReadings.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface)) {
                        Text(
                            if (state.readings.isEmpty()) tr("Данные датчиков пока не получены. Подключитесь к ЭБУ: список строится только по реально поддерживаемым параметрам.", language)
                            else tr("По этому запросу параметры не найдены. Проверьте поиск или снимите фильтр избранного.", language),
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                val sensorGroups = filteredSensorReadings.groupBy { reading ->
                    when (reading.pid.uppercase()) {
                        "06", "07", "08", "09", "0A", "23", "59", "5E", "2F", "2E" -> "Топливо"
                        "05", "0F", "3C", "3D", "3E", "3F", "40", "46", "5C", "78", "7C" -> "Температуры"
                        "42", "43", "44", "4E", "A6" -> "Электрика"
                        "0B", "0A", "23", "33", "59", "7B" -> "Давление"
                        else -> "Двигатель"
                    }
                }
                listOf("Двигатель", "Топливо", "Температуры", "Электрика", "Давление").forEach { groupName ->
                    val groupReadings = sensorGroups[groupName].orEmpty()
                    if (groupReadings.isNotEmpty()) {
                        item(key = "sensor_group_$groupName") {
                            NightshiftSectionTitle("$groupName • ${groupReadings.size}")
                        }
                        items(groupReadings, key = { it.pid }) { reading ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { selectedSensorDetails = reading },
                        shape = MaterialTheme.shapes.large,
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 15.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(reading.name, style = MaterialTheme.typography.titleMedium, color = TorqmaxPalette.ivory)
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Surface(color = TorqmaxPalette.surfaceRaised, shape = MaterialTheme.shapes.small) {
                                        Text("PID ${reading.pid}", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                                    }
                                    Text("LIVE VALUE", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.subdued, letterSpacing = 1.sp)
                                }
                            }
                            Column(horizontalAlignment = androidx.compose.ui.Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                val animatedSensorValue by animateFloatAsState(
                                    targetValue = reading.value.toFloat(),
                                    animationSpec = androidx.compose.animation.core.tween(durationMillis = 275),
                                    label = "sensor-card-${reading.pid}"
                                )
                                Text("%.1f".format(animatedSensorValue), style = MaterialTheme.typography.headlineSmall, color = TorqmaxPalette.champagne, maxLines = 1)
                                Surface(color = TorqmaxPalette.surfaceRaised, shape = MaterialTheme.shapes.small) {
                                    Text(reading.unit.ifBlank { "—" }, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagneBright)
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 5.dp),
                            horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { toggleFavoriteSensor(reading.pid) }) {
                                Text(if (reading.pid in favoriteSensorPids) "★ " + tr("В избранном", language) else "☆ " + tr("В избранное", language),
                                    color = if (reading.pid in favoriteSensorPids) TorqmaxPalette.warning else TorqmaxPalette.muted)
                            }
                        }
                    }
                        }
                    }
                }
            }
            }
            if (selectedTab == AppTab.SESSIONS) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.backgroundElevated),
                    border = BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.24f))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SESSION ARCHIVE", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne, letterSpacing = 1.5.sp)
                        Text("${state.savedSessions.size} сохранённых сеансов", style = MaterialTheme.typography.headlineSmall)
                        Text("Записи содержат только полученные от ЭБУ отсчёты и временные метки.",
                            style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                    }
                }
            }
            item {
                Column(modifier = Modifier.bringIntoViewRequester(sessionHistoryBringIntoViewRequester).testTag("session_history_section"), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    NightshiftSectionTitle(tr("ИСТОРИЯ СЕАНСОВ", language))
                    Text(tr("Локальный архив измерений ЭБУ. Каждый сеанс можно открыть, сравнить и экспортировать в CSV или PDF.", language),
                        style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                    if (state.savedSessions.isEmpty()) {
                        Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.backgroundElevated)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text("NO RECORDINGS YET", style = MaterialTheme.typography.labelSmall,
                                    color = TorqmaxPalette.champagne, letterSpacing = 1.3.sp)
                                Text("История пока пуста", style = MaterialTheme.typography.titleLarge, color = TorqmaxPalette.ivory)
                                Text("Подключите адаптер и запустите запись параметров. Приложение сохранит реальные отсчёты и временные метки — без искусственно восстановленных значений.",
                                    style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                            }
                        }
                    }
                }
            }
            items(state.savedSessions, key = { "session-" + it.id }) { session ->
                val sessionVehicle = state.savedVehicles.firstOrNull { it.id == session.vehicleId }
                val sessionFinished = session.endedAtMillis != null
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.borderSubtle)) {
                    Column(modifier = Modifier.fillMaxWidth().background(
                        Brush.verticalGradient(listOf(TorqmaxPalette.surfaceRaised.copy(alpha = 0.78f), TorqmaxPalette.surface))
                    ).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("СЕАНС №${session.id}", style = MaterialTheme.typography.labelSmall,
                                color = TorqmaxPalette.champagne, letterSpacing = 1.2.sp)
                            Surface(color = if (sessionFinished) TorqmaxPalette.surfaceRaised else Color(0xFF30230C),
                                shape = MaterialTheme.shapes.small) {
                                Text(if (sessionFinished) "ЗАВЕРШЁН" else "ВЫПОЛНЯЕТСЯ",
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sessionFinished) TorqmaxPalette.champagneBright else TorqmaxPalette.warning)
                            }
                        }
                        Text(DateFormat.getDateTimeInstance().format(Date(session.startedAtMillis)),
                            color = TorqmaxPalette.ivory, style = MaterialTheme.typography.titleLarge)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(modifier = Modifier.weight(1f), color = TorqmaxPalette.background, shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("ОТСЧЁТЫ ЭБУ", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.subdued)
                                    Text(session.sampleCount.toString(), style = MaterialTheme.typography.titleLarge, color = TorqmaxPalette.champagne)
                                }
                            }
                            Surface(modifier = Modifier.weight(1f), color = TorqmaxPalette.background, shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("АВТОМОБИЛЬ", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.subdued)
                                    Text(sessionVehicle?.displayName ?: "Не указан", style = MaterialTheme.typography.titleSmall,
                                        color = TorqmaxPalette.ivory, maxLines = 2)
                                }
                            }
                        }
                        session.vin?.let { vin ->
                            Text("VIN  $vin", style = MaterialTheme.typography.labelSmall,
                                color = TorqmaxPalette.muted, fontFamily = FontFamily.Monospace)
                        }
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            TextButton(onClick = { viewModel.openSavedSession(session.id) }) { Text(tr("Открыть", language)) }
                            TextButton(onClick = {
                                viewModel.exportSessionCsv(session.id) { csv ->
                                    pendingCsvContent = csv
                                    csvExportLauncher.launch("elm-session-" + session.id + ".csv")
                                }
                            }) { Text(tr("Экспорт CSV", language)) }
                            TextButton(onClick = {
                                viewModel.exportSessionReport(session.id) { report ->
                                    pendingPdfReport = report
                                    pdfExportLauncher.launch("elm-session-" + session.id + ".pdf")
                                }
                            }) { Text(tr("Отчёт PDF", language)) }
                            TextButton(onClick = { viewModel.deleteSavedSession(session.id) }, enabled = sessionFinished) { Text(tr("Удалить", language)) }
                        }
                        if (state.selectedSessionId == session.id) {
                            Text(tr("Выбранный сеанс • ", language) + state.selectedSessionSamples.size + " samples", color = TorqmaxPalette.champagne, style = MaterialTheme.typography.labelMedium)
                            state.selectedSessionSamples.lastOrNull()?.let { sample ->
                                Text(tr("Последний отсчёт: ", language) + sample.values.entries.take(4).joinToString(" • ") { it.key + " " + "%.1f".format(it.value) },
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            val selectedSamples = state.selectedSessionSamples
                            val comparisonCandidates = state.savedSessions.filter { candidate -> candidate.id != session.id && candidate.endedAtMillis != null && ((session.vehicleId != null && candidate.vehicleId == session.vehicleId) || (!session.vin.isNullOrBlank() && candidate.vin == session.vin)) }
                            val comparisonSession = state.savedSessions.firstOrNull { it.id == state.comparisonSessionId }
                            Text("ВЫБРАТЬ СОХРАНЁННЫЙ СЕАНС КАК ЭТАЛОН", style = MaterialTheme.typography.labelLarge, color = TorqmaxPalette.champagne)
                            if (comparisonCandidates.isEmpty()) {
                                Text("Для эталона откройте другой завершённый сеанс с тем же VIN или профилем автомобиля.", style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                            } else {
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    comparisonCandidates.forEach { candidate ->
                                        FilterChip(
                                            selected = state.comparisonSessionId == candidate.id,
                                            onClick = { viewModel.compareSavedSessions(candidate.id) },
                                            label = { Text("№${candidate.id} • ${DateFormat.getDateInstance().format(Date(candidate.startedAtMillis))}") }
                                        )
                                    }
                                }
                            }
                            if (comparisonSession != null) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Сеанс №${session.id} ↔ №${comparisonSession.id}", style = MaterialTheme.typography.titleSmall)
                                    TextButton(onClick = viewModel::clearSessionComparison) { Text("Сбросить") }
                                }
                                val comparisonMetrics = remember(selectedSamples, state.comparisonSessionSamples) {
                                    SessionComparisonAnalyzer.compare(selectedSamples, state.comparisonSessionSamples)
                                }
                                if (comparisonMetrics.isEmpty()) {
                                    Text("В обоих сеансах нет корректных числовых отсчётов.", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    comparisonMetrics.forEach { metric ->
                                        Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
                                            colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.background)) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text("PID ${metric.pid}", style = MaterialTheme.typography.titleSmall)
                                                if (metric.difference == null) {
                                                    Text("Недостаточно данных для сравнения • A: ${metric.beforeSampleCount}, B: ${metric.afterSampleCount}",
                                                        style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.warning)
                                                } else {
                                                    Text("Среднее A → B: ${"%.2f".format(metric.beforeAverage)} → ${"%.2f".format(metric.afterAverage)}",
                                                        style = MaterialTheme.typography.bodySmall)
                                                    Text("Разница: ${if (metric.difference > 0) "+" else ""}${"%.2f".format(metric.difference)}" +
                                                        (metric.percentChange?.let { " (${if (it > 0) "+" else ""}${"%.1f".format(it)}%)" } ?: " (база 0)"),
                                                        style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.champagne)
                                                    Text("Отсчётов A / B: ${metric.beforeSampleCount} / ${metric.afterSampleCount}",
                                                        style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                                                }
                                            }
                                        }
                                    }
                                }
                                Text("Сравниваются средние значения фактически записанных отсчётов. Это не оценка исправности: условия поездки, нагрузка и температура могут различаться.",
                                    style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                            }
                            val sessionMetrics = remember(selectedSamples) { SessionAnalyzer.analyze(selectedSamples) }
                            val playbackPids = remember(selectedSamples) {
                                selectedSamples.flatMap { it.values.keys }.distinct().sorted()
                            }
                            var playbackPid by remember(state.selectedSessionId) {
                                mutableStateOf(playbackPids.firstOrNull { it == "0C" } ?: playbackPids.firstOrNull().orEmpty())
                            }
                            val playbackPoints = remember(selectedSamples, playbackPid) {
                                selectedSamples.mapNotNull { sample -> sample.values[playbackPid]?.let { sample.timestampMillis to it } }
                            }
                            if (playbackPids.isNotEmpty()) {
                                Text("ГРАФИК ЗАПИСАННОГО СЕАНСА", style = MaterialTheme.typography.labelLarge, color = TorqmaxPalette.champagne)
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    playbackPids.forEach { pid ->
                                        FilterChip(selected = playbackPid == pid, onClick = { playbackPid = pid }, label = { Text("PID $pid") })
                                    }
                                }
                                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.background)) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (playbackPoints.size >= 2) {
                                            val minPoint = playbackPoints.minOf { it.second }
                                            val maxPoint = playbackPoints.maxOf { it.second }
                                            val firstTime = playbackPoints.first().first
                                            val lastTime = playbackPoints.last().first
                                            Text("Мин ${"%.1f".format(minPoint)} • Макс ${"%.1f".format(maxPoint)} • Отсчётов ${playbackPoints.size}", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                                            Canvas(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                                                val timeRange = (lastTime - firstTime).coerceAtLeast(1L).toFloat()
                                                val valueRange = (maxPoint - minPoint).takeIf { it > 0.000001 } ?: 1.0
                                                val coordinates = playbackPoints.map { (timestamp, value) ->
                                                    val x = ((timestamp - firstTime) / timeRange) * size.width
                                                    val y = size.height - (((value - minPoint) / valueRange).toFloat() * (size.height - 12f) + 6f)
                                                    androidx.compose.ui.geometry.Offset(x, y)
                                                }
                                                for (index in 1 until coordinates.size) drawLine(TorqmaxPalette.champagne, coordinates[index - 1], coordinates[index], strokeWidth = 3f)
                                                coordinates.forEach { point -> drawCircle(TorqmaxPalette.ivory, radius = 3.5f, center = point) }
                                            }
                                            Text("Начало: ${DateFormat.getTimeInstance().format(Date(firstTime))} • Конец: ${DateFormat.getTimeInstance().format(Date(lastTime))}", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.subdued)
                                        } else {
                                            Text("Для этого PID недостаточно сохранённых отсчётов: ${playbackPoints.size}. Данные не интерполируются.", style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.warning)
                                        }
                                    }
                                }
                            }
                            if (selectedSamples.isNotEmpty()) {
                                val durationSeconds = ((selectedSamples.maxOf { it.timestampMillis } -
                                    selectedSamples.minOf { it.timestampMillis }).coerceAtLeast(0L) / 1000L)
                                Text(
                                    "Длительность: " + durationSeconds / 60 + " мин " + durationSeconds % 60 +
                                        " с • PID-каналов: " + sessionMetrics.size,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TorqmaxPalette.muted
                                )
                                Text("АНАЛИЗ ЗАПИСАННЫХ ПАРАМЕТРОВ", style = MaterialTheme.typography.labelLarge, color = TorqmaxPalette.champagne)
                                sessionMetrics.take(8).forEach { metric ->
                                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.background)) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("PID ${metric.pid}", style = MaterialTheme.typography.titleSmall)
                                                Text("N=${metric.sampleCount}", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                                            }
                                            Text("Мин ${"%.1f".format(metric.minimum)} • Среднее ${"%.1f".format(metric.average)} • Макс ${"%.1f".format(metric.maximum)}",
                                                style = MaterialTheme.typography.bodySmall)
                                            Text("Изменение: ${if (metric.change > 0) "+" else ""}${"%.1f".format(metric.change)} • начало ${"%.1f".format(metric.first)} → конец ${"%.1f".format(metric.last)}",
                                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.champagne)
                                        }
                                    }
                                }
                                if (sessionMetrics.size > 8) {
                                    Text("В отчёте и CSV доступны все ${sessionMetrics.size} PID-каналов.", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                                }
                            } else {
                                Text("В этом сеансе нет сохранённых отсчётов ЭБУ.", style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.warning)
                            }
                        }
                    }
                }
            }
            }
            if (selectedTab == AppTab.FAULTS) {
            item {
                val storedCount = state.troubleCodes.count { it.mode != 7 && it.mode != 10 }
                val pendingCount = state.troubleCodes.count { it.mode == 7 }
                val permanentCount = state.troubleCodes.count { it.mode == 10 }
                val anyDtcRead = state.troubleCodeModesRead.isNotEmpty()
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.warning.copy(alpha = 0.30f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().background(
                        Brush.verticalGradient(listOf(TorqmaxPalette.surfaceRaised, TorqmaxPalette.surface))
                    ).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("DTC / ECU STATUS", style = MaterialTheme.typography.labelSmall,
                                    color = TorqmaxPalette.champagne, letterSpacing = 1.2.sp)
                                Text("Память неисправностей", style = MaterialTheme.typography.titleMedium, color = TorqmaxPalette.ivory)
                            }
                            Surface(color = if (state.connected) Color(0xFF082B3A) else Color(0xFF30230C),
                                shape = MaterialTheme.shapes.small) {
                                Text(if (state.connected) "АДАПТЕР ONLINE" else "OFFLINE",
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    color = if (state.connected) TorqmaxPalette.success else TorqmaxPalette.warning,
                                    style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(if (anyDtcRead) state.troubleCodes.size.toString() else "—",
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (state.troubleCodes.isEmpty()) TorqmaxPalette.muted else TorqmaxPalette.warning)
                        Text(
                            when {
                                !anyDtcRead -> "Коды DTC ещё не считаны"
                                state.troubleCodes.isEmpty() -> "В считанных режимах OBD-II коды не получены"
                                else -> "Коды получены от ЭБУ"
                            },
                            style = MaterialTheme.typography.bodyMedium, color = TorqmaxPalette.muted
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple("СОХРАНЁННЫЕ", storedCount, 3),
                                Triple("ОЖИДАЮЩИЕ", pendingCount, 7),
                                Triple("ПОСТОЯННЫЕ", permanentCount, 10)
                            ).forEach { (label, count, mode) ->
                                Surface(modifier = Modifier.weight(1f), color = TorqmaxPalette.background,
                                    shape = MaterialTheme.shapes.medium) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(if (mode in state.troubleCodeModesRead) count.toString() else "—",
                                            style = MaterialTheme.typography.titleLarge, color = TorqmaxPalette.ivory)
                                        Text(label, style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = viewModel::runHealthCheck,
                            enabled = state.connected && !state.busy,
                            modifier = Modifier.fillMaxWidth(),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                        ) {
                            Text("ЗАПУСТИТЬ КОМПЛЕКСНУЮ ПРОВЕРКУ")
                        }
                        Text(
                            state.healthScanMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.healthScanCompletedAtMillis != null) TorqmaxPalette.success else TorqmaxPalette.muted
                        )
                        Text("Проверка использует стандартные сервисы OBD-II силового агрегата. Она не сканирует ABS, SRS, кузовные и другие фирменные блоки; отсутствие кодов не доказывает полную исправность автомобиля.",
                            style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                    }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth().testTag("vehicle_system_scan_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.26f))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("СИСТЕМЫ АВТОМОБИЛЯ • UDS / ISO-TP",
                            style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                        Text("ТОПОЛОГИЯ CAN • КАНДИДАТЫ ФИЗИЧЕСКИХ АДРЕСОВ",
                            style = MaterialTheme.typography.labelLarge, color = TorqmaxPalette.champagne)
                        val topologyNodes = VehicleSystemScan.candidates
                        val foundByCanId = state.vehicleSystemScanResults.associateBy { it.candidate.requestCanId }
                        Column(modifier = Modifier.fillMaxWidth().background(TorqmaxPalette.background, RoundedCornerShape(14.dp)).padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Card(colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surfaceRaised),
                                modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("Шина CAN / Gateway", color = TorqmaxPalette.ivory, style = MaterialTheme.typography.titleSmall)
                                    Text("Gateway не идентифицирован стандартным опросом 7E0–7E7",
                                        color = TorqmaxPalette.muted, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Text("Силовая установка / шасси / кузов и комфорт",
                                color = TorqmaxPalette.champagne, style = MaterialTheme.typography.labelMedium)
                            Text("Это логические ветви схемы. Фактическая роль ECU требует идентификации по данным производителя.",
                                color = TorqmaxPalette.muted, style = MaterialTheme.typography.labelSmall)
                            topologyNodes.forEach { candidate ->
                                val found = foundByCanId[candidate.requestCanId]
                                val nodeColor = when {
                                    found == null -> TorqmaxPalette.muted
                                    found.dtcs.isNotEmpty() -> TorqmaxPalette.warning
                                    else -> TorqmaxPalette.success
                                }
                                Card(modifier = Modifier.fillMaxWidth().clickable {
                                    selectedVehicleEcuCanId = if (selectedVehicleEcuCanId == candidate.requestCanId) null else candidate.requestCanId
                                }, colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surfaceRaised),
                                    border = BorderStroke(1.dp, nodeColor.copy(alpha = 0.6f))) {
                                    Row(Modifier.fillMaxWidth().padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(candidate.displayName, color = TorqmaxPalette.ivory, style = MaterialTheme.typography.bodyMedium)
                                            Text("0x${candidate.requestCanId} → 0x${candidate.responseCanId}",
                                                color = TorqmaxPalette.muted, style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(when {
                                            found == null -> "НЕТ ОТВЕТА"
                                            found.dtcs.isNotEmpty() -> "ОШИБКИ: ${found.dtcs.size}"
                                            else -> "ОТВЕТ • DTC 0"
                                        }, color = nodeColor, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                if (selectedVehicleEcuCanId == candidate.requestCanId) {
                                    if (found == null) {
                                        Text("Адрес не ответил на UDS 19 02. Тип ECU и его наличие не установлены.",
                                            color = TorqmaxPalette.muted, style = MaterialTheme.typography.bodySmall)
                                    } else {
                                        Text("UDS-ответчик найден. Роль блока не подтверждена одним CAN ID.",
                                            color = TorqmaxPalette.success, style = MaterialTheme.typography.bodySmall)
                                        Button(onClick = { viewModel.readVehicleEcuPassport(candidate.requestCanId) },
                                            enabled = state.connected && !state.busy) { Text("Открыть паспорт блока") }
                                    }
                                }
                            }
                        }
                        Text("Опрос доступных физических адресов",
                            style = MaterialTheme.typography.titleMedium, color = TorqmaxPalette.ivory)
                        Text(state.vehicleSystemScanMessage, style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                        Button(onClick = viewModel::scanVehicleSystems,
                            enabled = state.connected && !state.busy, modifier = Modifier.fillMaxWidth()) {
                            Text("СКАНИРОВАТЬ CAN 7E0–7E7")
                        }
                        if (state.vehicleSystemScanResults.isEmpty()) {
                            Text("Пока нет подтверждённых UDS-ответчиков.",
                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                        }
                        state.vehicleSystemScanResults.forEach { ecu ->
                            Column(modifier = Modifier.fillMaxWidth().background(TorqmaxPalette.background, RoundedCornerShape(12.dp)).padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(ecu.candidate.displayName, color = TorqmaxPalette.ivory, style = MaterialTheme.typography.titleSmall)
                                    Text("0x${ecu.candidate.requestCanId} → 0x${ecu.candidate.responseCanId}",
                                        color = TorqmaxPalette.champagne, style = MaterialTheme.typography.labelSmall)
                                }
                                Text("Ошибок UDS 19 02: ${ecu.dtcs.size}",
                                    color = if (ecu.dtcs.isEmpty()) TorqmaxPalette.success else TorqmaxPalette.warning)
                                ecu.dtcs.forEach { dtc ->
                                    Text("${dtc.code} • статус 0x${dtc.statusByte.toString(16).uppercase().padStart(2, '0')}",
                                        style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.warning)
                                }
                                Text("1. Паспорт блока", style = MaterialTheme.typography.labelLarge, color = TorqmaxPalette.champagne)
                                Button(onClick = { viewModel.readVehicleEcuPassport(ecu.candidate.requestCanId) },
                                    enabled = state.connected && !state.busy) { Text("Считать DID F187 / F189 / F190 / F191") }
                                state.vehicleEcuPassports[ecu.candidate.requestCanId].orEmpty().forEach { (did, raw) ->
                                    Text("$did: $raw", style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                                }
                                Text("2. Переменные — только по проверенному профилю параметров этого ECU.",
                                    style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                                Text("3. Ошибки — UDS 19 02. Данные UDS 19 04 остаются сырыми, если описание DID не подтверждено.",
                                    style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                                Text("4. Исполнительные механизмы — UDS 2F / KWP 30 не активируются без подтверждённой процедуры и условий безопасности.",
                                    style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.warning)
                                Text("5. Сервисные процедуры — UDS 31, сбросы и адаптации не запускаются в read-only сканере.",
                                    style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.warning)
                            }
                        }
                        Text("Сканируются только кандидаты 7E0–7E7. Универсальных CAN-адресов ABS, SRS, BCM, EPS и IPC нет; отсутствие ответа не означает отсутствие этих блоков. Массовый сброс ошибок намеренно не выполняется.",
                            style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                    }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth().testTag("hv_battery_monitor_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.24f))) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("ГИБРИДЫ И ЭЛЕКТРОМОБИЛИ • HV BATTERY MONITOR",
                            style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                        if (selectedDemoProfile == VirtualEcuProfile.HYBRID_EV_DEMO) {
                            Text("ДЕМО-СИМУЛЯЦИЯ • НЕ ДАННЫЕ АВТОМОБИЛЯ",
                                color = TorqmaxPalette.warning, style = MaterialTheme.typography.labelMedium)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("SOC" to "72%", "SOH" to "94%").forEach { (label, value) ->
                                    Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.background)) {
                                        Column(Modifier.padding(12.dp)) {
                                            Text(label, color = TorqmaxPalette.muted, style = MaterialTheme.typography.labelSmall)
                                            Text(value, color = TorqmaxPalette.ivory, style = MaterialTheme.typography.headlineSmall)
                                        }
                                    }
                                }
                            }
                            Text("Ячейка min: 3 612 мВ    •    max: 3 628 мВ",
                                color = TorqmaxPalette.ivory, style = MaterialTheme.typography.bodyMedium)
                            Text("Разбаланс: 16 мВ", color = TorqmaxPalette.success, style = MaterialTheme.typography.titleSmall)
                            Text("Температуры модулей: 24 / 25 / 26 / 25 °C",
                                color = TorqmaxPalette.ivory, style = MaterialTheme.typography.bodyMedium)
                            Text("Значения синтетические и демонстрируют только интерфейс. Это не UDS-измерения реального автомобиля.",
                                color = TorqmaxPalette.muted, style = MaterialTheme.typography.labelSmall)
                        } else {
                            Text("SOC, SOH, напряжения ячеек и температуры модулей не имеют универсальных PID OBD-II. Для реального чтения нужен проверенный OEM-профиль конкретной батареи с адресами ECU, DID и масштабированием.",
                                color = TorqmaxPalette.muted, style = MaterialTheme.typography.bodySmall)
                            Text("Неизвестные DID автоматически не опрашиваются.",
                                color = TorqmaxPalette.warning, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            item {
                NightshiftSectionTitle(tr("СТОП-КАДР • MODE 02", language))
                val freezeFrame = state.freezeFrame
                if (freezeFrame == null) {
                    Text(tr("Не считан — зависит от поддержки ЭБУ и наличия сохранённого стоп-кадра", language), style = MaterialTheme.typography.bodySmall)
                } else {
                    Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                        border = BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.18f))) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text("СНИМОК В МОМЕНТ ВОЗНИКНОВЕНИЯ ОШИБКИ",
                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                            Text("Код-триггер: ${freezeFrame.triggerCode?.code ?: "не указан"}",
                                style = MaterialTheme.typography.titleMedium, color = TorqmaxPalette.ivory)
                            if (freezeFrame.readings.isEmpty()) {
                                Text(tr("ЭБУ не вернул поддерживаемые параметры стоп-кадра", language), style = MaterialTheme.typography.bodySmall)
                            } else {
                                freezeFrame.readings.forEach { reading ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(reading.name, style = MaterialTheme.typography.bodyMedium)
                                        Text("%.1f".format(reading.value) + " ${reading.unit}",
                                            color = TorqmaxPalette.ivory, style = MaterialTheme.typography.titleSmall)
                                    }
                                }
                            }
                            Text("Mode 02 • значения считаны из доступных PID стоп-кадра; отсутствующие параметры не подменяются текущей телеметрией.",
                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                        }
                    }
                }
            }
            item {
                NightshiftSectionTitle(tr("ТЕСТЫ КИСЛОРОДНЫХ ДАТЧИКОВ • MODE 05", language))
                if (state.mode05Results.isEmpty()) {
                    Text(tr("Не считано или ЭБУ не поддерживает Mode 05. На многих CAN-автомобилях используется Mode 06.", language), style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(tr("Сырые значения SAE. Масштаб и единицы зависят от ID теста и не угадываются без проверенного описания ЭБУ.", language), style = MaterialTheme.typography.bodySmall)
                    state.mode05Results.forEach { result ->
                        Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(tr("Датчик ${result.sensorId.toString(16).uppercase().padStart(2, '0')} • тест ${result.testId.toString(16).uppercase().padStart(2, '0')}", language), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        when (result.passed) {
                                            true -> "В ПРЕДЕЛАХ ДИАПАЗОНА"
                                            false -> "ВНЕ ДИАПАЗОНА"
                                            null -> "БЕЗ ПОРОГОВ"
                                        },
                                        color = if (result.passed == false) TorqmaxPalette.warning else TorqmaxPalette.champagne,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Text(
                                    tr(
                                        if (result.minimumLimit != null && result.maximumLimit != null)
                                            "Значение: ${result.measuredValue} • Диапазон: ${result.minimumLimit}–${result.maximumLimit}"
                                        else "Значение: ${result.measuredValue} • Пороговые значения не предусмотрены",
                                        language
                                    )
                                )
                            }
                        }
                    }
                }
            }
            item {
                NightshiftSectionTitle(tr("ТЕСТЫ ВНУТРЕННИХ МОНИТОРОВ • MODE 06", language))
                if (state.mode06Results.isEmpty()) {
                    Text(tr("Не считано — доступность тестов зависит от ЭБУ", language), style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(tr("Сырые стандартизированные значения. Единицы и масштабирование не предполагаются без проверенного профиля ЭБУ.", language), style = MaterialTheme.typography.bodySmall)
                    state.mode06Results.forEach { result ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(tr("Монитор ${result.monitorId.toString(16).uppercase().padStart(2, '0')} • тест ${result.testId.toString(16).uppercase().padStart(2, '0')}", language), style = MaterialTheme.typography.titleSmall)
                                    Text(if (result.passed) "В ПРЕДЕЛАХ НОРМЫ" else "ВНЕ ДИАПАЗОНА",
                                        color = if (result.passed) TorqmaxPalette.champagne else TorqmaxPalette.warning,
                                        style = MaterialTheme.typography.labelSmall)
                                }
                                Text(tr("Значение: ${result.measuredValue} • Диапазон: ${result.minimumLimit}–${result.maximumLimit} • UASID: ${result.unitAndScalingId.toString(16).uppercase().padStart(2, '0')}", language))
                            }
                        }
                    }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.warning.copy(alpha = 0.24f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("02  /  FAULT MEMORY", color = TorqmaxPalette.warning,
                                style = MaterialTheme.typography.labelSmall, letterSpacing = 1.2.sp)
                            Text(
                                tr("ПАМЯТЬ ОШИБОК", language),
                                style = MaterialTheme.typography.titleLarge,
                                color = TorqmaxPalette.ivory,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(
                                onClick = { showClearCodesConfirmation = true },
                                enabled = state.connected && !state.busy
                            ) {
                                Text("Сбросить ошибки")
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Surface(color = TorqmaxPalette.backgroundElevated, shape = RoundedCornerShape(8.dp)) {
                                Text("DTC  ${state.troubleCodes.size}", modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    color = TorqmaxPalette.champagneBright, style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace)
                            }
                            Surface(color = TorqmaxPalette.backgroundElevated, shape = RoundedCornerShape(8.dp)) {
                                Text("РЕЖИМЫ  ${state.troubleCodeModesRead.sorted().joinToString("/") { it.toString(16).uppercase().padStart(2, '0') }.ifBlank { "НЕ ПОДТВЕРЖДЕНЫ" }}",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    color = TorqmaxPalette.muted, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(
                            "Найдено кодов: ${state.troubleCodes.size} • Сохранённые, ожидающие и постоянные",
                            style = MaterialTheme.typography.bodySmall,
                            color = TorqmaxPalette.muted
                        )
                    }
                }
                OutlinedTextField(
                    value = dtcSearchQuery,
                    onValueChange = { dtcSearchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Поиск по коду или описанию") },
                    placeholder = { Text("Например, P0300 или пропуски") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(0 to "Все", 3 to "Сохранённые", 7 to "Ожидающие", 10 to "Постоянные").forEach { (mode, label) ->
                        FilterChip(
                            selected = dtcModeFilter == mode,
                            onClick = { dtcModeFilter = mode },
                            label = { Text(label) }
                        )
                    }
                }
                if (state.troubleCodes.isEmpty()) {
                    Text(tr("В текущем списке нет кодов. Это не подтверждает отсутствие неисправностей: проверьте поддержку ЭБУ, другие блоки и условия считывания.", language), style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.24f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().background(
                            Brush.verticalGradient(listOf(TorqmaxPalette.surfaceRaised, TorqmaxPalette.surface))
                        ).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Text("ЗАВОДСКИЕ ОШИБКИ • UDS / CAN", style = MaterialTheme.typography.labelSmall,
                            color = TorqmaxPalette.champagne, letterSpacing = 1.1.sp)
                        Text("Стоп-кадры конкретного ЭБУ", style = MaterialTheme.typography.titleMedium,
                            color = TorqmaxPalette.ivory)
                        Text(
                            "Введите документированный физический CAN ID блока. Сначала запросите индекс 19 03; приложение покажет только номера записей, объявленные самим ЭБУ.",
                            style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted
                        )
                        OutlinedTextField(
                            value = udsCanAddress,
                            onValueChange = { value -> udsCanAddress = value.uppercase().filter { it in "0123456789ABCDEF" }.take(6) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Физический CAN ID") },
                            placeholder = { Text("Например, 7E0") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                        )
                        Button(
                            onClick = { viewModel.readUdsSnapshotIdentification(udsCanAddress) },
                            enabled = state.connected && udsCanTransportReady && !state.busy && udsCanAddress.matches(Regex("[0-9A-F]{3}")),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Найти доступные стоп-кадры • 19 03") }
                        OutlinedTextField(
                            value = udsExtendedRecordNumber,
                            onValueChange = { value ->
                                udsExtendedRecordNumber = value.uppercase()
                                    .filter { it in "0123456789ABCDEF" }.take(2)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Номер расширенной записи (HEX)") },
                            placeholder = { Text("01") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                        )
                        Button(
                            onClick = {
                                udsExtendedRecordNumber.toIntOrNull(16)?.let { record ->
                                    viewModel.readUdsExtendedRecordSupport(udsCanAddress, record)
                                }
                            },
                            enabled = state.connected && udsCanTransportReady && !state.busy &&
                                udsCanAddress.matches(Regex("[0-9A-F]{3}")) &&
                                (udsExtendedRecordNumber.toIntOrNull(16)?.let { it in 1..0xEF } == true),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Найти ошибки с этой записью • 19 1A") }
                        if (state.udsSnapshotIdentification.isEmpty()) {
                            Text(
                                "Список записей ещё не получен. Поддержка UDS и этой подфункции зависит от конкретного ЭБУ.",
                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted
                            )
                        } else {
                            state.udsSnapshotIdentification.distinctBy { it.rawCode }.forEach { indexedDtc ->
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(indexedDtc.code, style = MaterialTheme.typography.titleSmall,
                                        color = TorqmaxPalette.warning, fontFamily = FontFamily.Monospace)
                                    state.udsSnapshotIdentification
                                        .filter { it.rawCode == indexedDtc.rawCode }
                                        .forEach { snapshotRecord ->
                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.readUdsDtcSnapshot(
                                                        udsCanAddress, snapshotRecord.rawCode, snapshotRecord.recordNumber
                                                    )
                                                },
                                                enabled = state.connected && udsCanTransportReady && !state.busy &&
                                                    udsCanAddress.matches(Regex("[0-9A-F]{3}")),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Прочитать стоп-кадр № ${snapshotRecord.recordNumber.toString(16).uppercase().padStart(2, '0')}")
                                            }
                                        }
                                    val extendedRecord = udsExtendedRecordNumber.toIntOrNull(16)
                                    OutlinedButton(
                                        onClick = {
                                            extendedRecord?.let { record ->
                                                viewModel.readUdsDtcExtendedData(
                                                    udsCanAddress, indexedDtc.rawCode, record
                                                )
                                            }
                                        },
                                        enabled = state.connected && udsCanTransportReady && !state.busy &&
                                            udsCanAddress.matches(Regex("[0-9A-F]{3}")) &&
                                            extendedRecord != null && extendedRecord in 1..0xEF,
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Прочитать расширенные данные • 19 06") }
                                }
                            }
                        }
                        state.udsDtcSnapshot?.let { snapshot ->
                            Spacer(modifier = Modifier.fillMaxWidth().height(1.dp))
                            Text("СТОП-КАДР • ${snapshot.code}", style = MaterialTheme.typography.labelSmall,
                                color = TorqmaxPalette.champagne)
                            Text(
                                "Запись: 0x${snapshot.recordNumber.toString(16).uppercase().padStart(2, '0')} • Статус DTC: 0x${snapshot.statusByte.toString(16).uppercase().padStart(2, '0')} • Идентификаторов: ${snapshot.identifierCount}",
                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.ivory
                            )
                            Text("Данные ЭБУ (HEX, без предположений о формате):",
                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                            Text(
                                snapshot.rawDataHex.ifBlank { "ЭБУ не вернул байты значений." },
                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.success,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        state.udsExtendedRecordSupport?.let { support ->
                            Spacer(modifier = Modifier.fillMaxWidth().height(1.dp))
                            Text(
                                "ПОДДЕРЖКА ЗАПИСИ 0x${support.recordNumber.toString(16).uppercase().padStart(2, '0')}",
                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne
                            )
                            Text(
                                "Маска доступности статуса: 0x${support.statusAvailabilityMask.toString(16).uppercase().padStart(2, '0')} • DTC: ${support.dtcs.size}",
                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.ivory
                            )
                            support.dtcs.forEach { dtc ->
                                Text(
                                    "${dtc.code} • статус 0x${dtc.statusByte.toString(16).uppercase().padStart(2, '0')}",
                                    style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.success,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                        state.udsDtcExtendedData?.let { data ->
                            Spacer(modifier = Modifier.fillMaxWidth().height(1.dp))
                            Text("РАСШИРЕННЫЕ ДАННЫЕ • ${data.code}", style = MaterialTheme.typography.labelSmall,
                                color = TorqmaxPalette.champagne)
                            Text(
                                "Запись: 0x${data.recordNumber.toString(16).uppercase().padStart(2, '0')} • Статус DTC: 0x${data.statusByte.toString(16).uppercase().padStart(2, '0')}",
                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.ivory
                            )
                            Text("Данные ЭБУ (HEX, формат зависит от производителя):",
                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                            Text(
                                data.rawDataHex.ifBlank { "ЭБУ не вернул байты расширенных данных." },
                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.success,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        state.udsDiagnosticMessage?.let { message ->
                            Text(message, style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.champagneBright)
                        }
                    }
                }
            }
            val correlationInsights = com.example.elmdiag.domain.DtcCorrelationEngine.analyze(state.troubleCodes, state.readings)
            correlationInsights.forEach { insight ->
                val insightColor = if (insight.severity == com.example.elmdiag.domain.DtcSeverity.URGENT) TorqmaxPalette.danger else TorqmaxPalette.warning
                item {
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface), border = BorderStroke(1.dp, insightColor.copy(alpha = 0.45f))) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("ГЛАВНЫЙ ВЫВОД / ВОЗМОЖНАЯ ПЕРВОПРИЧИНА", style = MaterialTheme.typography.labelSmall, color = insightColor)
                            Text(insight.title, style = MaterialTheme.typography.titleMedium, color = TorqmaxPalette.ivory)
                            Text(insight.summary, style = MaterialTheme.typography.bodyMedium)
                            Text("Связанные коды: ${insight.relatedCodes.joinToString(" + ")}", style = MaterialTheme.typography.labelMedium, color = TorqmaxPalette.champagne)
                            Text(insight.evidence, style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                            Text("С ЧЕГО НАЧАТЬ ПРОВЕРКУ", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                            insight.firstChecks.forEachIndexed { index, check -> Text("${index + 1}. $check", style = MaterialTheme.typography.bodySmall) }
                            Text("Офлайн-правило по сочетанию кодов и доступных PID. Это гипотеза, не подтверждённый диагноз.", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                        }
                    }
                }
            }
            val filteredTroubleCodes = state.troubleCodes.filter { trouble ->
                (dtcModeFilter == 0 || trouble.mode == dtcModeFilter) &&
                    (dtcSearchQuery.isBlank() || trouble.code.contains(dtcSearchQuery.trim(), ignoreCase = true) ||
                        trouble.description.contains(dtcSearchQuery.trim(), ignoreCase = true) ||
                        (DtcCatalog.definition(trouble.code)?.let { definition ->
                            definition.title.contains(dtcSearchQuery.trim(), ignoreCase = true) ||
                                definition.explanation.contains(dtcSearchQuery.trim(), ignoreCase = true) ||
                                definition.commonCauses.contains(dtcSearchQuery.trim(), ignoreCase = true)
                        } == true))
            }
            if (filteredTroubleCodes.isEmpty() && state.troubleCodes.isNotEmpty()) {
                item { Text("По выбранному фильтру ничего не найдено.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(filteredTroubleCodes, key = { "${it.mode}-${it.code}" }) { trouble ->
                val definition = DtcCatalog.definition(trouble.code)
                val severityColor = when (definition?.severity) {
                    com.example.elmdiag.domain.DtcSeverity.URGENT -> TorqmaxPalette.danger
                    com.example.elmdiag.domain.DtcSeverity.ATTENTION -> TorqmaxPalette.warning
                    com.example.elmdiag.domain.DtcSeverity.INFO -> TorqmaxPalette.success
                    null -> TorqmaxPalette.muted
                }
                val modeLabel = when (trouble.mode) { 7 -> "ОЖИДАЮЩАЯ"; 10 -> "ПОСТОЯННАЯ"; else -> "СОХРАНЁННАЯ" }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.border)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("КОД НЕИСПРАВНОСТИ", style = MaterialTheme.typography.labelSmall,
                                    color = TorqmaxPalette.subdued, letterSpacing = 1.2.sp)
                                Text(trouble.code, style = MaterialTheme.typography.titleLarge, color = TorqmaxPalette.warning, fontFamily = FontFamily.Monospace)
                            }
                            Surface(color = TorqmaxPalette.surfaceRaised, shape = MaterialTheme.shapes.small) {
                                Text(modeLabel, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagneBright)
                            }
                        }
                        if (definition != null) {
                            Surface(color = severityColor.copy(alpha = 0.12f), shape = MaterialTheme.shapes.small) {
                                Text(
                                    when (definition.severity) {
                                        com.example.elmdiag.domain.DtcSeverity.INFO -> "ЗЕЛЁНЫЙ • АРХИВ / ИНФОРМАЦИЯ"
                                        com.example.elmdiag.domain.DtcSeverity.ATTENTION -> "ЖЁЛТЫЙ • НЕ ТЯНУТЬ"
                                        com.example.elmdiag.domain.DtcSeverity.URGENT -> "КРАСНЫЙ • СРОЧНО"
                                    },
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall, color = severityColor
                                )
                            }
                            Text(definition.title, style = MaterialTheme.typography.titleMedium, color = TorqmaxPalette.ivory)
                            Text(definition.explanation, style = MaterialTheme.typography.bodyMedium, color = TorqmaxPalette.muted)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("ВОЗМОЖНЫЕ ПРИЧИНЫ", style = MaterialTheme.typography.labelSmall,
                                    color = TorqmaxPalette.champagne, letterSpacing = 0.8.sp)
                                Text(definition.commonCauses, style = MaterialTheme.typography.bodySmall)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("С ЧЕГО НАЧАТЬ ПРОВЕРКУ", style = MaterialTheme.typography.labelSmall,
                                    color = TorqmaxPalette.champagne, letterSpacing = 0.8.sp)
                                Text(definition.recommendedChecks, style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            Text(trouble.description.ifBlank { "Нет локальной расшифровки. Проверьте код по документации конкретного автомобиля." },
                                style = MaterialTheme.typography.bodyMedium, color = TorqmaxPalette.muted)
                            Text("Для этого кода нет проверенного локального описания.",
                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.warning)
                        }
                        Text("Справочная информация. Код сам по себе не подтверждает причину неисправности.",
                            style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.subdued)
                    }
                }
            }
            }
            if (selectedTab == AppTab.SERVICE) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.border),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ЗАВОДСКАЯ ДИАГНОСТИКА • UDS / CAN", style = MaterialTheme.typography.labelSmall,
                            color = TorqmaxPalette.champagne, letterSpacing = 1.2.sp)
                        Text("Ручные запросы к ЭБУ", style = MaterialTheme.typography.titleMedium, color = TorqmaxPalette.ivory)
                        Text("Только чтение. Укажите известный физический 11-битный CAN ID запроса именно вашего блока. Пример формата: 7E0. Это не поиск адреса и не гарантия поддержки UDS.",
                            style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                        Text(
                            if (udsCanTransportReady) {
                                "Обнаружен CAN 11 бит / 500 кбит/с. Поддержка UDS конкретным ЭБУ всё равно не гарантирована."
                            } else {
                                "UDS-запросы отключены: текущий протокол ${state.detectedLinkProtocol?.name ?: "не определён"}. Эта функция использует CAN 11 бит / 500 кбит/с."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (udsCanTransportReady) TorqmaxPalette.success else TorqmaxPalette.warning
                        )
                        OutlinedTextField(
                            value = udsCanAddress,
                            onValueChange = { value -> udsCanAddress = value.uppercase().filter { it in "0123456789ABCDEF" }.take(6) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Физический CAN ID (3 hex-символа)") },
                            placeholder = { Text("Например, 7E0") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                        )
                        OutlinedTextField(
                            value = udsDataIdentifier,
                            onValueChange = { value -> udsDataIdentifier = value.uppercase().filter { it in "0123456789ABCDEF" }.take(4) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Дополнительный DID (4 hex-символа)") },
                            placeholder = { Text("Например, F40C — только если DID документирован") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                        )
                        Button(
                            onClick = { viewModel.readUdsDataIdentifier(udsCanAddress, udsDataIdentifier) },
                            enabled = state.connected && udsCanTransportReady && !state.busy &&
                                udsCanAddress.matches(Regex("[0-9A-F]{3}")) &&
                                udsDataIdentifier.matches(Regex("[0-9A-F]{4}")),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Прочитать DID • 22") }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.readUdsVin(udsCanAddress) },
                                enabled = state.connected && udsCanTransportReady && !state.busy && udsCanAddress.matches(Regex("[0-9A-F]{3}")),
                                modifier = Modifier.weight(1f)
                            ) { Text("VIN • F190") }
                            Button(
                                onClick = { viewModel.readUdsTroubleCodes(udsCanAddress) },
                                enabled = state.connected && udsCanTransportReady && !state.busy && udsCanAddress.matches(Regex("[0-9A-F]{3}")),
                                modifier = Modifier.weight(1f)
                            ) { Text("Ошибки • 19") }
                        }
                        state.udsDiagnosticMessage?.let { message ->
                            Text(message, style = MaterialTheme.typography.bodyMedium, color = TorqmaxPalette.champagneBright)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewModel.readUdsDataIdentifier(udsCanAddress, "F187") }, enabled = state.connected && udsCanTransportReady && !state.busy && udsCanAddress.matches(Regex("[0-9A-F]{3}")), modifier = Modifier.weight(1f)) { Text("Номер блока • F187") }
                            Button(onClick = { viewModel.readUdsDataIdentifier(udsCanAddress, "F189") }, enabled = state.connected && udsCanTransportReady && !state.busy && udsCanAddress.matches(Regex("[0-9A-F]{3}")), modifier = Modifier.weight(1f)) { Text("Код ПО • F189") }
                        }
                        state.udsVin?.let { vin ->
                            Text("VIN ЭБУ", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                            Text(vin, style = MaterialTheme.typography.titleMedium, color = TorqmaxPalette.ivory, fontFamily = FontFamily.Monospace)
                        }
                        state.udsDecodedPayload?.let { payload ->
                            Text("ДАННЫЕ DID • HEX", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                            Text(payload, style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.ivory, fontFamily = FontFamily.Monospace)
                        }
                        if (state.udsDtcRecords.isNotEmpty()) {
                            Text("РАСШИФРОВАННЫЕ DTC", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                            state.udsDtcRecords.forEach { dtc ->
                                Text(
                                    "${dtc.code} • " + listOfNotNull(
                                        if (dtc.confirmed) "подтверждённая" else null,
                                        if (dtc.pending) "ожидающая" else null,
                                        if (dtc.testFailed) "тест не пройден" else null,
                                        if (dtc.warningIndicatorRequested) "индикатор неисправности запрошен" else null
                                    ).ifEmpty { listOf("статус: 0x${dtc.statusByte.toString(16).uppercase().padStart(2, '0')}") }.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TorqmaxPalette.ivory,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                        state.udsRawResponse?.let { raw ->
                            Text("СЫРОЙ ОТВЕТ ЭБУ", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                            Text(raw, style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.success, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth().bringIntoViewRequester(serviceTerminalBringIntoViewRequester).testTag("adapter_terminal_card"), shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.backgroundElevated),
                    border = BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.24f))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("ELM327 • CONSOLE", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne, letterSpacing = 1.5.sp)
                                Text("Терминал адаптера", style = MaterialTheme.typography.titleMedium, color = TorqmaxPalette.ivory)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                TextButton(
                                    onClick = {
                                        val export = state.logs.joinToString("\n") { line ->
                                            val time = DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(line.timestampMillis))
                                            "$time ${if (line.isCommand) "TX" else "RX"} ${line.text}"
                                        }
                                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(export))
                                    },
                                    enabled = state.logs.isNotEmpty(),
                                    modifier = Modifier.testTag("terminal_copy_button")
                                ) { Text("Копировать / экспорт", maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                                TextButton(onClick = viewModel::clearLogs, enabled = state.logs.isNotEmpty()) { Text("Очистить", maxLines = 1, softWrap = false) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Surface(color = if (state.connected) Color(0xFF082B3A) else Color(0xFF30230C), shape = MaterialTheme.shapes.small) {
                                Text(if (state.connected) "АДАПТЕР ONLINE" else "OFFLINE", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    color = if (state.connected) TorqmaxPalette.success else TorqmaxPalette.warning, style = MaterialTheme.typography.labelSmall)
                            }
                            Text("${state.logs.size} событий", color = TorqmaxPalette.muted, style = MaterialTheme.typography.labelSmall)
                        }
                        if (state.logs.isEmpty()) {
                            Surface(modifier = Modifier.fillMaxWidth(), color = TorqmaxPalette.background, shape = MaterialTheme.shapes.small) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("ОЖИДАНИЕ ОБМЕНА ДАННЫМИ", color = TorqmaxPalette.champagne, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp)
                                    Text("Здесь появятся команды ELM327 и ответы адаптера после подключения.", color = TorqmaxPalette.muted, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).background(TorqmaxPalette.background, MaterialTheme.shapes.small).verticalScroll(terminalScrollState).padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                state.logs.takeLast(150).forEachIndexed { index, line ->
                                    TerminalLogRow(line)
                                    if (index != minOf(state.logs.size, 150) - 1) androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(1.dp).background(TorqmaxPalette.surfaceRaised))
                                }
                            }
                            Text("TX — команда адаптеру • RX — ответ • время указано по часам телефона.",
                                color = TorqmaxPalette.subdued, style = MaterialTheme.typography.labelSmall)
                            Text("Отображён весь буфер сеанса • максимум 20 000 событий.", color = TorqmaxPalette.subdued, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Text(tr("Elm327Diagnostics • Универсальный OBD-II • v0.3.0", language), style = MaterialTheme.typography.labelSmall)
            }
        }
        } else {
            Box(
                modifier = Modifier.fillMaxSize().padding(contentPadding)
            ) {
                when {
                    showConnectionSettingsScreen -> ConnectionSettingsScreen(
                        state = state,
                        selectedTransport = selectedTransport,
                        bluetoothDevices = bluetoothDevices.toList(),
                        selectedBluetooth = selectedBluetooth,
                        usbDevices = usbDevices.toList(),
                        selectedUsb = selectedUsb,
                        scanActive = scanActive,
                        bluetoothEnabled = bluetoothEnabled,
                        deviceMessage = deviceMessage,
                        selectedDemoProfile = selectedDemoProfile,
                        selectedDemoClone = selectedDemoClone,
                        selectedDemoFault = selectedDemoFault,
                        onBack = {
                            showConnectionSettingsScreen = false
                            if (connectionReturnToSettings) {
                                connectionReturnToSettings = false
                                showSettingsScreen = true
                            } else {
                                selectedTab = settingsReturnTab
                            }
                        },
                        onTransportSelected = { choice ->
                            if (!state.connected && !state.busy) {
                                stopBleScan()
                                selectedTransport = choice
                                deviceMessage = ""
                                selectedBluetooth = null
                                selectedUsb = null
                            }
                        },
                        onBluetoothScan = ::requestTransportAccess,
                        onBluetoothStop = ::stopBleScan,
                        onBluetoothEnable = { enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) },
                        onBluetoothSelected = { selectedBluetooth = it },
                        onUsbRefresh = {
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching { usbManager.deviceList.values.toList() }
                                }
                                val devices = result.getOrElse { error ->
                                    deviceMessage = "Не удалось получить список USB-устройств: " + (error.message ?: "ошибка")
                                    emptyList()
                                }
                                usbDevices.clear()
                                usbDevices.addAll(devices)
                                selectedUsb = devices.firstOrNull()
                                if (result.isSuccess) {
                                    deviceMessage = if (devices.isEmpty()) "USB-устройства не подключены."
                                    else "Выберите USB-последовательный адаптер."
                                }
                            }
                        },
                        onUsbSelected = { selectedUsb = it },
                        onDemoProfileSelected = { selectedDemoProfile = it; demoTransport = null },
                        onDemoCloneSelected = { selectedDemoClone = it; demoTransport = null },
                        onDemoFaultSelected = { selectedDemoFault = it; demoTransport?.setFaultMode(it) },
                        onProtocolSelected = viewModel::updateElmProtocolSelection,
                        onResetDelayChanged = viewModel::updateElmResetDelay,
                        onCommandDelayChanged = viewModel::updateElmCommandDelay,
                        onCompatibilityToggle = { viewModel.updateElmCloneCompatibilityMode(!state.elmCloneCompatibilityMode) },
                        onIpChanged = viewModel::updateIp,
                        onPortChanged = viewModel::updatePort,
                        onConnect = {
                            when (selectedTransport) {
                                TransportChoice.WIFI -> viewModel.connect()
                                TransportChoice.BLUETOOTH -> {
                                    val candidate = selectedBluetooth
                                    if (candidate == null) deviceMessage = "Сначала найдите и выберите Bluetooth-адаптер."
                                    else if (candidate.kind == BluetoothKind.CLASSIC) viewModel.connectWithTransport(
                                        BluetoothClassicTransport(candidate.device), "Bluetooth " + candidate.device.address
                                    ) else viewModel.connectWithTransport(
                                        BluetoothBleTransport(context, candidate.device), "Bluetooth " + candidate.device.address
                                    )
                                }
                                TransportChoice.USB -> {
                                    val device = selectedUsb
                                    if (device == null) deviceMessage = "Обновите список USB-устройств и выберите адаптер."
                                    else viewModel.connectWithTransport(UsbElmTransport(context, device), "USB-последовательный порт")
                                }
                                TransportChoice.DEMO -> {
                                    val virtual = VirtualElmTransport(
                                        profile = selectedDemoProfile,
                                        cloneVersion = selectedDemoClone,
                                        initialFaultMode = selectedDemoFault
                                    )
                                    demoTransport = virtual
                                    val protocolOverride = when (selectedDemoProfile) {
                                        VirtualEcuProfile.LADA_KALINA_M74 -> "5"
                                        VirtualEcuProfile.MODERN_CAN_UDS, VirtualEcuProfile.HYBRID_EV_DEMO -> "6"
                                        VirtualEcuProfile.COMMERCIAL_J1939 -> "0"
                                    }
                                    viewModel.updateElmProtocolSelection(protocolOverride)
                                    viewModel.connectWithTransport(
                                        virtual,
                                        "Демо • " + selectedDemoProfile.title + " • " + selectedDemoClone.title,
                                        protocolSelectionOverride = protocolOverride
                                    )
                                }
                            }
                        },
                        onDisconnect = { viewModel.disconnect(); demoTransport = null },
                        onAdapterTest = viewModel::readAdapterDiagnostics
                    )
                    showSettingsScreen -> SettingsScreen(
                        onBack = { showSettingsScreen = false; selectedTab = settingsReturnTab },
                        onConnectionClick = {
                            connectionReturnToSettings = true
                            showSettingsScreen = false
                            showConnectionSettingsScreen = true
                        },
                        onInterfaceClick = {
                            showSettingsScreen = false
                            technicalInfo = "Настройки интерфейса доступны в текущем профиле отображения TORQMAX."
                        },
                        onUnitsClick = {
                            showSettingsScreen = false
                            technicalInfo = "Единицы измерения отображаются в исходных единицах, полученных от ЭБУ."
                        },
                        onVehicleClick = {
                            showSettingsScreen = false
                            showAddVehicleDialog = true
                        },
                        onAboutClick = {
                            showSettingsScreen = false
                            technicalInfo = "TORQMAX • Универсальная диагностика OBD-II."
                        }
                    )
                    selectedTab == AppTab.OVERVIEW -> HomeScreen(
                        state = state,
                        onSettingsClick = { settingsReturnTab = selectedTab; showSettingsScreen = true },
                        onGarageClick = { showAddVehicleDialog = true },
                        onLiveDataClick = { navigateToTab(AppTab.DATA) },
                        onErrorsClick = { navigateToTab(AppTab.FAULTS) },
                        onToolsClick = { navigateToTab(AppTab.SERVICE) },
                        onRunHealthCheck = { navigateToTab(AppTab.FAULTS); viewModel.runHealthCheck() },
                        onScanVehicleSystems = viewModel::scanVehicleSystems,
                        onReadVehicleEcuPassport = viewModel::readVehicleEcuPassport,
                        onReadM74EcuPassport = viewModel::readKwpEcuPassport
                    )
                    selectedTab == AppTab.DATA -> LiveDataScreen(
                        viewModel = viewModel,
                        onBack = { selectedTab = AppTab.OVERVIEW }
                    )
                    selectedTab == AppTab.FAULTS -> ErrorsScreen(
                        viewModel = viewModel,
                        onBack = { selectedTab = AppTab.OVERVIEW }
                    )
                    selectedTab == AppTab.SESSIONS -> LogScreen(
                        viewModel = viewModel,
                        onBack = { selectedTab = AppTab.OVERVIEW }
                    )
                    selectedTab == AppTab.SERVICE -> ToolsScreen(
                        viewModel = viewModel,
                        onBack = { navigateToTab(AppTab.OVERVIEW) },
                        onNavigateToErrors = { navigateToTab(AppTab.FAULTS) },
                        onNavigateToReadiness = { navigateToTab(AppTab.OVERVIEW) },
                        onNavigateToOverview = { navigateToTab(AppTab.OVERVIEW) },
                        onAdapterClick = {
                            settingsReturnTab = selectedTab
                            connectionReturnToSettings = false
                            showConnectionSettingsScreen = true
                            if (state.connected && !state.busy) viewModel.readAdapterDiagnostics()
                        }
                    )
                }
            }
        }
        technicalInfo?.let { details ->
            ModalBottomSheet(onDismissRequest = { technicalInfo = null }, containerColor = TorqmaxPalette.surface) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ТЕХНИЧЕСКАЯ ИНФОРМАЦИЯ", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                    Text(details, style = MaterialTheme.typography.bodyMedium, color = TorqmaxPalette.ivory)
                    TextButton(onClick = { technicalInfo = null }, modifier = Modifier.align(androidx.compose.ui.Alignment.End)) { Text("Закрыть") }
                }
            }
        }
        selectedSensorDetails?.let { reading ->
            AlertDialog(
                onDismissRequest = { selectedSensorDetails = null },
                title = { Text(reading.name) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val miniValues = state.liveHistory.mapNotNull { it.values[reading.pid] }
                        Text("PID ${reading.pid}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("%.1f".format(reading.value) + if (reading.unit.isBlank()) "" else " ${reading.unit}",
                            style = MaterialTheme.typography.headlineMedium, color = TorqmaxPalette.success)
                        if (miniValues.size >= 2) {
                            val low = miniValues.minOrNull() ?: 0.0
                            val high = miniValues.maxOrNull() ?: 1.0
                            Canvas(modifier = Modifier.fillMaxWidth().height(76.dp)) {
                                val range = (high - low).takeIf { it > 0.000001 } ?: 1.0
                                val path = Path()
                                miniValues.forEachIndexed { index, value ->
                                    val px = size.width * index / (miniValues.size - 1)
                                    val py = size.height - (((value - low) / range).toFloat() * (size.height - 8f) + 4f)
                                    if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
                                }
                                drawPath(path, TorqmaxPalette.champagne, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                            }
                            Text("Мини-график • ${miniValues.size} реальных отсчётов", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                        } else {
                            Text("Мини-график появится после накопления двух отсчётов.", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                        }
                        reading.secondaryValue?.let { secondary ->
                            Text(
                                "${reading.secondaryName ?: "Дополнительный канал"}: %.2f%s".format(secondary, reading.secondaryUnit?.let { " $it" } ?: ""),
                                style = MaterialTheme.typography.titleMedium,
                                color = TorqmaxPalette.champagne
                            )
                        }
                        Text("Значения получены из ответа ЭБУ. Дополнительный канал отображается только когда он присутствует в полном ответе.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.selectChartPid(reading.pid)
                        selectedSensorDetails = null
                    }) { Text("Показать график") }
                },
                dismissButton = {
                    TextButton(onClick = { selectedSensorDetails = null }) { Text("Закрыть") }
                }
            )
        }
        if (showAddVehicleDialog) {
            AlertDialog(
                onDismissRequest = { showAddVehicleDialog = false; showVehicleEcuCatalog = false },
                title = { Text(tr("Добавить автомобиль в гараж", language)) },
                text = {
                    Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("МИРОВОЙ КАТАЛОГ МАРОК И МОДЕЛЕЙ", style = MaterialTheme.typography.labelLarge, color = TorqmaxPalette.champagne)
                        Text("Популярные марки показаны сразу. Введите название, страну или модель для поиска по расширенному каталогу.",
                            style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                        OutlinedTextField(
                            value = vehicleCatalogSearch,
                            onValueChange = { vehicleCatalogSearch = it },
                            label = { Text("Поиск марки / модели / страны") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val matchingMakes = GlobalVehicleCatalog.search(vehicleCatalogSearch).take(40)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            matchingMakes.forEach { make ->
                                FilterChip(selected = vehicleMake == make.name, onClick = { vehicleMake = make.name; vehicleModel = "" }, label = { Text(make.name) })
                            }
                        }
                        Text("Марок в справочнике: ${GlobalVehicleCatalog.makes.size}. Для отсутствующей марки можно ввести название вручную.",
                            style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                        val selectedGlobalMake = GlobalVehicleCatalog.makes.firstOrNull { it.name == vehicleMake }
                        if (selectedGlobalMake != null) {
                            Text("Страна: ${selectedGlobalMake.country} • Регион: ${selectedGlobalMake.region}",
                                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                        }
                        val catalogModels = GlobalVehicleCatalog.modelsFor(vehicleMake)
                        if (catalogModels.isNotEmpty()) {
                            Text("МОДЕЛЬ", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                catalogModels.forEach { model ->
                                    FilterChip(selected = vehicleModel == model, onClick = { vehicleModel = model }, label = { Text(model) })
                                }
                            }
                        }
                        OutlinedTextField(value = vehicleMake, onValueChange = { vehicleMake = it }, label = { Text(tr("Марка *", language)) }, singleLine = true)
                        OutlinedTextField(value = vehicleModel, onValueChange = { vehicleModel = it }, label = { Text(tr("Модель *", language)) }, singleLine = true)
                        OutlinedTextField(value = vehicleName, onValueChange = { vehicleName = it }, label = { Text(tr("Название в гараже (необязательно)", language)) }, singleLine = true)
                        OutlinedTextField(value = vehicleYear, onValueChange = { vehicleYear = it }, label = { Text(tr("Год выпуска", language)) }, singleLine = true)
                        OutlinedTextField(value = vehicleEngine, onValueChange = { vehicleEngine = it }, label = { Text(tr("Двигатель", language)) }, singleLine = true)
                        OutlinedTextField(value = vehicleVin, onValueChange = { vehicleVin = it.uppercase().take(17) }, label = { Text(tr("VIN (необязательно)", language)) }, singleLine = true)
                        val ecuProfiles = RussianVehicleCatalog.controllersFor(vehicleMake)
                        if (ecuProfiles.isNotEmpty()) {
                            Text("ПРОФИЛИ ЭБУ В ПУБЛИЧНОМ КАТАЛОГЕ: " + ecuProfiles.size, style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                            Text("Это справочник семейств блоков, а не подтверждение совместимости с выбранной моделью. Точный ЭБУ нужно определить на автомобиле.",
                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.warning)
                            TextButton(onClick = { showVehicleEcuCatalog = !showVehicleEcuCatalog }) {
                                Text(if (showVehicleEcuCatalog) "Скрыть список блоков" else "Показать список блоков")
                            }
                            if (showVehicleEcuCatalog) {
                                ecuProfiles.groupBy { it.system }.forEach { (system, entries) ->
                                    Text(system.title, style = MaterialTheme.typography.titleSmall, color = TorqmaxPalette.ivory)
                                    entries.forEach { entry ->
                                        Text("• " + entry.controller + " — " + entry.adapter.title +
                                            (if (entry.note.isNotBlank()) " • " + entry.note else ""),
                                            style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                                    }
                                }
                            }
                        } else if (selectedGlobalMake != null) {
                            Text("Для этой марки пока нет подтверждённых в приложении профилей ЭБУ. Доступность универсального OBD-II определяется фактическим ответом автомобиля; расширенная диагностика не предполагается автоматически.",
                                style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.warning)
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = vehicleMake.isNotBlank() && vehicleModel.isNotBlank(),
                        onClick = {
                            val name = vehicleName.ifBlank { vehicleMake.trim() + " " + vehicleModel.trim() }
                            viewModel.saveVehicle(VehicleProfile(
                                name = name.trim(),
                                make = vehicleMake.trim(),
                                model = vehicleModel.trim(),
                                year = vehicleYear.trim(),
                                engine = vehicleEngine.trim(),
                                vin = vehicleVin.trim()
                            ))
                            vehicleName = ""
                            vehicleMake = ""
                            vehicleModel = ""
                            vehicleYear = ""
                            vehicleEngine = ""
                            vehicleVin = ""
                            showVehicleEcuCatalog = false
                            showAddVehicleDialog = false
                        }
                    ) { Text(tr("Сохранить автомобиль", language)) }
                },
                dismissButton = {
                    TextButton(onClick = { showAddVehicleDialog = false }) { Text(tr("Отмена", language)) }
                }
            )
        }
        if (showWelcomeDialog) {
            AlertDialog(
                onDismissRequest = { },
                title = { Text("Добро пожаловать в TORQMAX OBD") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Политика конфиденциальности")
                        Text("Приложение использует данные автомобиля и диагностические ответы только для отображения диагностики и сохранения локальной истории сеансов. Не отправляйте отчёты и VIN третьим лицам без необходимости. Удалите сохранённые сеансы и профили в приложении, если больше не хотите хранить их на устройстве.")
                        Text("Техника безопасности")
                        Text("Диагностику выполняйте только на безопасно припаркованном автомобиле. Запрещено пользоваться приложением за рулём и запускать тесты исполнительных механизмов во время движения. Перед сервисными процедурами изучите руководство автомобиля.")
                        Text("Подтверждая продолжение, вы подтверждаете, что ознакомились с информацией о конфиденциальности и правилами безопасности.")
                    }
                },
                confirmButton = {
                    TextButton(onClick = confirmWelcome) { Text("Согласен, продолжить") }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = {
                            confirmWelcome()
                            selectedTransport = TransportChoice.BLUETOOTH
                            selectedTab = AppTab.OVERVIEW
                        }) { Text("К подключению") }
                        TextButton(onClick = {
                            confirmWelcome()
                            viewModel.startDemoMode()
                        }) { Text("Демо-режим") }
                    }
                }
            )
        }
        if (showClearCodesConfirmation) {
            AlertDialog(
                onDismissRequest = { showClearCodesConfirmation = false },
                title = { Text(tr("Сбросить сохранённые и ожидающие ошибки?", language)) },
                text = {
                    Text(tr("Сброс Mode 04 может удалить сохранённые и ожидающие коды неисправностей системы выбросов, данные стоп-кадра и сбросить мониторы готовности. Приложение не очищает постоянные коды неисправностей. Выполняйте сброс только при включённом зажигании и выключенном двигателе, на безопасно припаркованном автомобиле; предварительно сохраните нужные диагностические данные.", language))
                },
                confirmButton = {
                    TextButton(onClick = {
                        showClearCodesConfirmation = false
                        viewModel.clearStoredAndPendingCodes()
                    }) { Text(tr("Подтвердить сброс", language)) }
                },
                dismissButton = {
                    TextButton(onClick = { showClearCodesConfirmation = false }) { Text(tr("Отмена", language)) }
                }
            )
        }
    }
}

@Composable
internal fun CockpitVehicleVisualizer(selectedNode: String, onNodeSelected: (String) -> Unit, hasFaults: Boolean, connected: Boolean, diagnosticsVerified: Boolean) {
    val nodes = listOf("Двигатель", "Трансмиссия", "Тормоза / ABS", "Электрика / АКБ")
    val statusColor = if (hasFaults) TorqmaxPalette.danger else if (connected && diagnosticsVerified) TorqmaxPalette.success else TorqmaxPalette.warning
    Card(Modifier.fillMaxWidth(), colors=CardDefaults.cardColors(containerColor=TorqmaxPalette.surface),
        border=BorderStroke(1.dp,TorqmaxPalette.border), shape=RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                Text("VEHICLE SYSTEM MAP", style=MaterialTheme.typography.labelSmall, color=TorqmaxPalette.champagne)
                Text(if(hasFaults) "FAULTS DETECTED" else if(connected && diagnosticsVerified) "SYSTEM ONLINE" else "STANDBY / NOT VERIFIED", style=MaterialTheme.typography.labelSmall, color=statusColor)
            }
            Box(Modifier.fillMaxWidth().height(150.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val w=size.width; val h=size.height
                    val body=Path().apply { moveTo(w*.12f,h*.66f); lineTo(w*.20f,h*.42f); quadraticTo(w*.25f,h*.34f,w*.37f,h*.32f); lineTo(w*.62f,h*.32f); quadraticTo(w*.72f,h*.34f,w*.79f,h*.44f); lineTo(w*.89f,h*.62f); quadraticTo(w*.93f,h*.69f,w*.85f,h*.72f); lineTo(w*.15f,h*.72f); quadraticTo(w*.08f,h*.70f,w*.12f,h*.66f); close() }
                    drawPath(body,Brush.horizontalGradient(listOf(TorqmaxPalette.champagne.copy(alpha=.12f),TorqmaxPalette.champagne.copy(alpha=.5f),TorqmaxPalette.champagne.copy(alpha=.12f))),style=Stroke(width=3.dp.toPx()))
                    val cabin=Path().apply { moveTo(w*.29f,h*.39f); lineTo(w*.38f,h*.23f); quadraticTo(w*.5f,h*.19f,w*.62f,h*.23f); lineTo(w*.73f,h*.40f) }
                    drawPath(cabin,TorqmaxPalette.champagne.copy(alpha=.8f),style=Stroke(width=2.dp.toPx()))
                    drawLine(TorqmaxPalette.champagne.copy(alpha=.55f),androidx.compose.ui.geometry.Offset(w*.50f,h*.24f),androidx.compose.ui.geometry.Offset(w*.50f,h*.70f),1.dp.toPx())
                    listOf(w*.25f to h*.70f,w*.76f to h*.70f).forEach { (x,y) -> drawCircle(TorqmaxPalette.background,12.dp.toPx(),androidx.compose.ui.geometry.Offset(x,y)); drawCircle(TorqmaxPalette.champagne,8.dp.toPx(),androidx.compose.ui.geometry.Offset(x,y),style=Stroke(2.dp.toPx())) }
                    drawLine(TorqmaxPalette.champagne.copy(alpha=.25f),androidx.compose.ui.geometry.Offset(w*.08f,h*.83f),androidx.compose.ui.geometry.Offset(w*.92f,h*.83f),1.dp.toPx())
                }
                val hotspots = listOf(
                    Triple("Двигатель", androidx.compose.ui.Alignment.CenterStart, 18.dp to (-4).dp),
                    Triple("Трансмиссия", androidx.compose.ui.Alignment.Center, 0.dp to 22.dp),
                    Triple("Тормоза / ABS", androidx.compose.ui.Alignment.CenterEnd, (-42).dp to (-4).dp),
                    Triple("Электрика / АКБ", androidx.compose.ui.Alignment.BottomCenter, 0.dp to (-4).dp)
                )
                hotspots.forEach { (node, alignment, offset) ->
                    val active = selectedNode == node
                    Surface(
                        modifier = Modifier.align(alignment).offset(x = offset.first, y = offset.second)
                            .size(34.dp).clickable { onNodeSelected(node) },
                        color = if (active) TorqmaxPalette.champagne else TorqmaxPalette.background.copy(alpha = .96f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, statusColor)
                    ) {
                        Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                            Text(
                                when (node) { "Двигатель" -> "Д"; "Трансмиссия" -> "Т"; "Тормоза / ABS" -> "А"; else -> "Э" },
                                color = if (active) TorqmaxPalette.background else TorqmaxPalette.champagne,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
            Text("Метки выбирают разделы диагностики. Цвет — общий статус сеанса, а не подтверждение связи с каждым отдельным блоком.",
                style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
            nodes.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    pair.forEach { node ->
                        val active=selectedNode==node
                        Surface(Modifier.weight(1f).clickable { onNodeSelected(node) },color=if(active) TorqmaxPalette.champagne.copy(alpha=.14f) else TorqmaxPalette.background,
                            shape=RoundedCornerShape(10.dp),border=BorderStroke(1.dp,if(active) TorqmaxPalette.champagne else statusColor.copy(alpha=.45f))) {
                            Row(Modifier.padding(horizontal=9.dp,vertical=8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                Canvas(Modifier.size(7.dp)){drawCircle(statusColor)}
                                Text(node,maxLines=1,softWrap=false,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall,color=if(active) TorqmaxPalette.champagne else TorqmaxPalette.ivory)
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun CockpitGaugeCluster(readings: List<com.example.elmdiag.domain.ObdReading>, history: List<LiveSample>) {
    val specs=listOf(Triple("ОБОРОТЫ","0C",8000.0),Triple("СКОРОСТЬ","0D",240.0),Triple("ОЖ","05",140.0),Triple("НАПРЯЖЕНИЕ","42",18.0),Triple("НАГРУЗКА","04",100.0))
    val available=specs.mapNotNull { spec -> readings.firstOrNull { it.pid==spec.second }?.let { spec to it } }
    if(available.isEmpty()) return
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text("DIGITAL COCKPIT",style=MaterialTheme.typography.labelSmall,color=TorqmaxPalette.champagne)
        available.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                row.forEach { (spec,reading) ->
                    val target=(reading.value/spec.third).toFloat().coerceIn(0f,1f)
                    val progress by animateFloatAsState(target, animationSpec = androidx.compose.animation.core.tween(durationMillis = 275), label="gauge-${spec.second}")
                    Card(Modifier.weight(1f),colors=CardDefaults.cardColors(containerColor=TorqmaxPalette.surface),border=BorderStroke(1.dp,TorqmaxPalette.border),shape=RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp),horizontalAlignment=androidx.compose.ui.Alignment.CenterHorizontally) {
                            Text(spec.first,style=MaterialTheme.typography.labelSmall,color=TorqmaxPalette.muted)
                            Canvas(Modifier.fillMaxWidth().height(86.dp)) {
                                val stroke=9.dp.toPx(); val top=androidx.compose.ui.geometry.Offset(size.width*.18f,size.height*.06f); val arc=androidx.compose.ui.geometry.Size(size.width*.64f,size.height*1.25f)
                                drawArc(TorqmaxPalette.surfaceRaised,135f,270f,false,top,arc,style=Stroke(stroke,cap=StrokeCap.Round))
                                drawArc(Brush.sweepGradient(listOf(TorqmaxPalette.champagne,TorqmaxPalette.information,TorqmaxPalette.champagne)),135f,270f*progress,false,top,arc,style=Stroke(stroke,cap=StrokeCap.Round))
                                drawContext.canvas.nativeCanvas.drawText("%.0f".format(reading.value),size.width/2f,size.height*.68f,android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color=android.graphics.Color.WHITE; textAlign=android.graphics.Paint.Align.CENTER; textSize=26.dp.toPx(); typeface=android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD) })
                            }
                            Text(reading.unit.ifBlank{"—"},style=MaterialTheme.typography.labelSmall,color=TorqmaxPalette.subdued)
                            Canvas(Modifier.fillMaxWidth().height(20.dp)) {
                                val points = history.mapNotNull { sample -> sample.values[reading.pid] }
                                if (points.size >= 2) {
                                    val minValue = points.minOrNull() ?: 0.0
                                    val range = ((points.maxOrNull() ?: minValue) - minValue).takeIf { it > 0.0001 } ?: 1.0
                                    val path = Path()
                                    points.forEachIndexed { index, value ->
                                        val x = size.width * index / (points.size - 1).toFloat()
                                        val y = size.height - ((value - minValue) / range).toFloat() * size.height * .82f - size.height * .08f
                                        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    }
                                    drawPath(path, TorqmaxPalette.champagne.copy(alpha = .85f), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
                                } else {
                                    drawLine(TorqmaxPalette.subdued.copy(alpha = .45f), androidx.compose.ui.geometry.Offset(0f, size.height / 2f), androidx.compose.ui.geometry.Offset(size.width, size.height / 2f), 1.dp.toPx())
                                }
                            }
                        }
                    }
                }
                if(row.size==1) Spacer(Modifier.weight(1f))
            }
        }
    }
}



@Composable
private fun ConnectionSettingsScreen(
    state: ElmUiState,
    selectedTransport: TransportChoice,
    bluetoothDevices: List<BluetoothCandidate>,
    selectedBluetooth: BluetoothCandidate?,
    usbDevices: List<UsbDevice>,
    selectedUsb: UsbDevice?,
    scanActive: Boolean,
    bluetoothEnabled: Boolean,
    deviceMessage: String,
    selectedDemoProfile: VirtualEcuProfile,
    selectedDemoClone: VirtualElmCloneVersion,
    selectedDemoFault: VirtualElmFaultMode,
    onBack: () -> Unit,
    onTransportSelected: (TransportChoice) -> Unit,
    onBluetoothScan: () -> Unit,
    onBluetoothStop: () -> Unit,
    onBluetoothEnable: () -> Unit,
    onBluetoothSelected: (BluetoothCandidate) -> Unit,
    onUsbRefresh: () -> Unit,
    onUsbSelected: (UsbDevice) -> Unit,
    onDemoProfileSelected: (VirtualEcuProfile) -> Unit,
    onDemoCloneSelected: (VirtualElmCloneVersion) -> Unit,
    onDemoFaultSelected: (VirtualElmFaultMode) -> Unit,
    onProtocolSelected: (String) -> Unit,
    onResetDelayChanged: (String) -> Unit,
    onCommandDelayChanged: (String) -> Unit,
    onCompatibilityToggle: () -> Unit,
    onIpChanged: (String) -> Unit,
    onPortChanged: (String) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onAdapterTest: () -> Unit
) {
    var protocolMenuExpanded by remember { mutableStateOf(false) }
    val protocolOptions = listOf(
        "0" to "Автоопределение",
        "1" to "SAE J1850 PWM",
        "2" to "SAE J1850 VPW",
        "3" to "ISO 9141-2",
        "4" to "ISO 14230 KWP • 5 baud",
        "5" to "ISO 14230 KWP • Fast Init",
        "6" to "CAN 11 bit • 500 kbit/s",
        "7" to "CAN 29 bit • 500 kbit/s",
        "8" to "CAN 11 bit • 250 kbit/s",
        "9" to "CAN 29 bit • 250 kbit/s"
    )
    Column(
        modifier = Modifier.fillMaxSize()
            .background(TorqmaxPalette.background)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(62.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = TorqmaxPalette.ivory)
            }
            Text(
                "Подключение адаптера",
                color = TorqmaxPalette.ivory,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).testTag("connection_settings_list"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.border)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ИНТЕРФЕЙС СВЯЗИ С АДАПТЕРОМ", color = TorqmaxPalette.champagne, style = MaterialTheme.typography.labelSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TransportChoice.entries.forEach { choice ->
                                FilterChip(
                                    selected = selectedTransport == choice,
                                    onClick = { onTransportSelected(choice) },
                                    enabled = !state.connected && !state.busy,
                                    label = { Text(choice.title) }
                                )
                            }
                        }
                        Text(
                            "Bluetooth, USB и Wi-Fi — это интерфейсы связи телефона с ELM327, а не протоколы автомобиля.",
                            color = TorqmaxPalette.muted,
                            fontSize = 11.sp
                        )
                    }
                }
            }
            when (selectedTransport) {
                TransportChoice.WIFI -> {
                    item {
                        OutlinedTextField(
                            value = state.ip,
                            onValueChange = onIpChanged,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("IP-адрес адаптера") },
                            singleLine = true,
                            enabled = !state.connected && !state.busy
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = state.port,
                            onValueChange = onPortChanged,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("TCP-порт") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            enabled = !state.connected && !state.busy
                        )
                    }
                }
                TransportChoice.BLUETOOTH -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(onClick = onBluetoothScan, enabled = !scanActive && !state.connected && !state.busy) {
                                Text(if (scanActive) "Поиск…" else "Найти адаптеры")
                            }
                            if (scanActive) TextButton(onClick = onBluetoothStop) { Text("Остановить") }
                        }
                        if (!bluetoothEnabled) {
                            Text("Bluetooth выключен.", color = TorqmaxPalette.warning, fontSize = 12.sp)
                            TextButton(onClick = onBluetoothEnable) { Text("Включить Bluetooth") }
                        }
                    }
                    items(bluetoothDevices, key = { it.kind.toString() + "-" + it.device.address }) { candidate ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable(enabled = !state.connected && !state.busy) { onBluetoothSelected(candidate) }.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedBluetooth?.device?.address == candidate.device.address &&
                                    selectedBluetooth?.kind == candidate.kind,
                                onClick = { onBluetoothSelected(candidate) },
                                enabled = !state.connected && !state.busy
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(candidate.displayName, color = TorqmaxPalette.ivory, fontSize = 13.sp)
                                Text(candidate.device.address, color = TorqmaxPalette.muted, fontSize = 10.sp)
                                candidate.profileHint?.let { Text(it, color = TorqmaxPalette.muted, fontSize = 10.sp) }
                            }
                        }
                    }
                    if (bluetoothDevices.isEmpty() && !scanActive) {
                        item { Text("Нажмите «Найти адаптеры», чтобы обнаружить сопряжённые устройства и BLE.", color = TorqmaxPalette.muted, fontSize = 12.sp) }
                    }
                }
                TransportChoice.USB -> {
                    item {
                        Button(onClick = onUsbRefresh, enabled = !state.connected && !state.busy) {
                            Text("Обновить список USB-устройств")
                        }
                    }
                    items(usbDevices, key = { it.deviceId }) { device ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable(enabled = !state.connected && !state.busy) { onUsbSelected(device) }.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedUsb?.deviceId == device.deviceId,
                                onClick = { onUsbSelected(device) },
                                enabled = !state.connected && !state.busy
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(device.productName ?: ("USB-устройство " + device.deviceId), color = TorqmaxPalette.ivory)
                                Text("VID " + device.vendorId + " • PID " + device.productId, color = TorqmaxPalette.muted, fontSize = 10.sp)
                            }
                        }
                    }
                    if (usbDevices.isEmpty()) item { Text("Подключите USB-адаптер с поддержкой USB Host и обновите список.", color = TorqmaxPalette.muted, fontSize = 12.sp) }
                }
                TransportChoice.DEMO -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("ВИРТУАЛЬНЫЙ ЭБУ", color = TorqmaxPalette.champagne, style = MaterialTheme.typography.labelSmall)
                            VirtualEcuProfile.entries.forEach { profile ->
                                FilterChip(
                                    selected = selectedDemoProfile == profile,
                                    onClick = { onDemoProfileSelected(profile) },
                                    enabled = !state.connected && !state.busy,
                                    label = { Text(profile.title) }
                                )
                            }
                            Text(selectedDemoProfile.description, color = TorqmaxPalette.muted, fontSize = 11.sp)
                            Text("Версия клона ELM327", color = TorqmaxPalette.muted, fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                VirtualElmCloneVersion.entries.forEach { version ->
                                    FilterChip(
                                        selected = selectedDemoClone == version,
                                        onClick = { onDemoCloneSelected(version) },
                                        enabled = !state.connected && !state.busy,
                                        label = { Text(version.title) }
                                    )
                                }
                            }
                            Text("Сценарий связи", color = TorqmaxPalette.muted, fontSize = 11.sp)
                            VirtualElmFaultMode.entries.forEach { fault ->
                                FilterChip(
                                    selected = selectedDemoFault == fault,
                                    onClick = { onDemoFaultSelected(fault) },
                                    label = { Text(fault.title) }
                                )
                            }
                        }
                    }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.border)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("ПРОТОКОЛ ЭБУ • ATSP", color = TorqmaxPalette.champagne, style = MaterialTheme.typography.labelSmall)
                        Box {
                            OutlinedButton(
                                onClick = { protocolMenuExpanded = true },
                                enabled = !state.connected && !state.busy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val current = protocolOptions.firstOrNull { it.first == state.elmProtocolSelection }
                                Text("ATSP" + state.elmProtocolSelection + " — " + (current?.second ?: "Неизвестный протокол"))
                            }
                            DropdownMenu(
                                expanded = protocolMenuExpanded,
                                onDismissRequest = { protocolMenuExpanded = false }
                            ) {
                                protocolOptions.forEach { (number, title) ->
                                    DropdownMenuItem(
                                        text = { Text("ATSP" + number + " — " + title) },
                                        onClick = { onProtocolSelected(number); protocolMenuExpanded = false }
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable(
                                enabled = !state.connected && !state.busy,
                                onClick = onCompatibilityToggle
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = state.elmCloneCompatibilityMode,
                                onClick = onCompatibilityToggle,
                                enabled = !state.connected && !state.busy
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Режим совместимости ELM327", color = TorqmaxPalette.ivory, fontSize = 12.sp)
                                Text("Пауза между командами не менее 100 мс.", color = TorqmaxPalette.muted, fontSize = 10.sp)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.elmResetDelayMs.toString(),
                                onValueChange = onResetDelayChanged,
                                modifier = Modifier.weight(1f),
                                label = { Text("Пауза ATZ, мс") },
                                singleLine = true,
                                enabled = !state.connected && !state.busy,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            OutlinedTextField(
                                value = state.elmCommandDelayMs.toString(),
                                onValueChange = onCommandDelayChanged,
                                modifier = Modifier.weight(1f),
                                label = { Text("Между командами, мс") },
                                singleLine = true,
                                enabled = !state.connected && !state.busy,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        }
                    }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                    border = BorderStroke(1.dp, TorqmaxPalette.border)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (state.connected) "АДАПТЕР ПОДКЛЮЧЁН" else "АДАПТЕР НЕ ПОДКЛЮЧЁН",
                            color = if (state.connected) TorqmaxPalette.success else TorqmaxPalette.warning,
                            style = MaterialTheme.typography.labelSmall
                        )
                        state.connectionLabel?.let { Text(it, color = TorqmaxPalette.ivory, fontSize = 12.sp) }
                        if (deviceMessage.isNotBlank()) Text(deviceMessage, color = TorqmaxPalette.muted, fontSize = 11.sp)
                        state.adapterDiagnostics?.let { diagnostics ->
                            Text("ELM327: " + diagnostics.elmVersion, color = TorqmaxPalette.ivory, fontSize = 12.sp)
                            Text("Протокол: " + diagnostics.protocolDescription + " (" + diagnostics.protocolNumber + ")", color = TorqmaxPalette.muted, fontSize = 11.sp)
                            Text("Напряжение ATRV: " + diagnostics.supplyVoltage, color = TorqmaxPalette.muted, fontSize = 11.sp)
                            Text(diagnostics.protocolAssessment, color = TorqmaxPalette.muted, fontSize = 11.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onConnect,
                                enabled = !state.connected && !state.busy,
                                modifier = Modifier.weight(1f)
                            ) { Text(if (state.busy) "Подключение…" else "Подключить") }
                            OutlinedButton(
                                onClick = onDisconnect,
                                enabled = state.connected && !state.busy,
                                modifier = Modifier.weight(1f)
                            ) { Text("Отключить") }
                        }
                        OutlinedButton(
                            onClick = onAdapterTest,
                            enabled = state.connected && !state.busy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (state.busy) "Проверка…" else "Проверить ELM327")
                        }
                    }
                }
            }
        }
    }
}
