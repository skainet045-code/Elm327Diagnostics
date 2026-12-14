package com.example.elmdiag.ui

import com.example.elmdiag.BuildConfig

import java.io.File
import androidx.core.content.FileProvider
import com.example.elmdiag.domain.AdapterTimingProfile

import com.example.elmdiag.ui.screens.HomeScreen
import com.example.elmdiag.ui.screens.LiveDataScreen
import com.example.elmdiag.ui.screens.ErrorsScreen
import com.example.elmdiag.ui.screens.LogScreen
import com.example.elmdiag.ui.screens.ToolsScreen
import com.example.elmdiag.ui.screens.SettingsScreen
import com.example.elmdiag.ui.components.TorqmaxChartSeries
import com.example.elmdiag.ui.components.TorqmaxTelemetryChart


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
import androidx.compose.ui.text.AnnotatedString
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
import androidx.compose.animation.Crossfade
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
    val en = mapOf("Ежедневно" to "Daily", "Диагностика" to "Diagnostics", "Спорт" to "Sport", "Мастерская" to "Workshop", "ПАНЕЛЬ БЫСТРОГО ДОСТУПА" to "QUICK ACCESS DASHBOARD", "ПРОФИЛЬ АВТОМОБИЛЯ АКТИВЕН" to "ACTIVE VEHICLE PROFILE", "ВАШ АВТОМОБИЛЬ • ВАШИ ДАННЫЕ" to "YOUR VEHICLE • YOUR DATA", "ТОЧНОСТЬ • ТЕЛЕМЕТРИЯ ЭБУ В РЕАЛЬНОМ ВРЕМЕНИ" to "PRECISION • LIVE ECU TELEMETRY", "АДАПТЕР ПОДКЛЮЧЁН" to "ADAPTER CONNECTED", "АДАПТЕР НЕ ПОДКЛЮЧЁН" to "ADAPTER NOT CONNECTED", "ВЫПОЛНЯЕТСЯ" to "WORKING", "ЭБУ ОТВЕЧАЕТ" to "ECU RESPONDING", "ЭБУ НЕ ОТВЕЧАЕТ" to "ECU NOT RESPONDING", "ОТВЕТ ЭБУ НЕ ПРОВЕРЕН" to "ECU RESPONSE NOT VERIFIED", "СИСТЕМА ГОТОВА" to "SYSTEM READY", "ОЖИДАНИЕ АДАПТЕРА" to "WAITING FOR ADAPTER", "＋  ДОБАВИТЬ АВТОМОБИЛЬ" to "＋  ADD VEHICLE", "ГОД" to "YEAR", "ДВИГАТЕЛЬ" to "ENGINE", "ЭБУ ПОДКЛЮЧЁН" to "ECU CONNECTED", "параметров доступны" to "parameters available","ДИАГНОСТИКА И ОШИБКИ" to "DIAGNOSTICS & FAULTS", "ЖУРНАЛ И ОТЧЁТЫ" to "SESSION LOG & REPORTS", "ИНСТРУМЕНТЫ И СЕРВИС" to "TOOLS & SERVICE", "ОБЗОР" to "OVERVIEW", "АДАПТЕР НЕ ПОДКЛЮЧЁН • ПЕРЕЙДИТЕ ВО ВКЛАДКУ «АВТО»" to "ADAPTER DISCONNECTED • OPEN THE GARAGE TAB", "Универсальные данные OBD-II носят справочный характер. Выполняйте диагностику только на безопасно припаркованном автомобиле." to "Generic OBD-II data is informational. Perform diagnostics only when the vehicle is safely parked.", "БЫСТРЫЙ ДОСТУП" to "QUICK ACCESS", "Живые данные" to "Live data", "Журнал" to "Session log", "Инструменты" to "Tools", "Автомобиль не выбран. Сохраните профиль, чтобы привязывать VIN и историю диагностики." to "No vehicle selected. Save a profile to link its VIN and diagnostic history.", "Данные автомобиля не указаны" to "Vehicle details not provided", "VIN не сохранён" to "VIN not saved", "Системы автомобиля: " to "Vehicle system candidates: ", "Скрыть системы и блоки" to "Hide systems and ECUs", "Показать системы и блоки" to "Show systems and ECUs", "Это перечень систем для проверки, а не список найденных ЭБУ. Наличие каждого блока определяется сканированием конкретного автомобиля." to "This is a checklist of possible systems, not detected ECUs. Each module must be confirmed by scanning the actual vehicle.", "НЕ ПРОВЕРЕН" to "NOT VERIFIED", "Выбран" to "Selected", "Выбрать" to "Select", "семейств-кандидатов" to "candidate families", "Выбран: " to "Selected: ", "Сохранённые ошибки" to "Stored faults", "Ожидающие ошибки (07)" to "Pending faults (07)", "Постоянные ошибки (0A)" to "Permanent faults (0A)", "Проверка адаптера" to "Adapter check", "Считать VIN (09)" to "Read VIN (09)", "Готовность систем (01)" to "System readiness (01)", "Стоп-кадр (02)" to "Freeze frame (02)", "Тесты O₂ (05)" to "O₂ tests (05)", "Тесты мониторов (06)" to "Monitor tests (06)",  "Показываются только параметры, реально доступные от ЭБУ. Избранные датчики располагаются первыми." to "Only parameters actually available from the ECU are shown. Favorite sensors appear first.", "Обзор" to "Overview", "Авто" to "Garage", "Данные" to "Dashboard", "Ошибки" to "Diagnostics", "Журнал" to "Logs", "Инструменты" to "Tools", "Сеансы" to "Sessions", "Сервис" to "Service", "АВТОСКАН РФ" to "АВТОСКАН РФ", "Тип подключения" to "Connection", "Выберите способ соединения телефона с адаптером ELM327. Bluetooth, USB и Wi-Fi — это интерфейсы связи, а не протоколы автомобиля." to "Choose how the phone connects to the ELM327 adapter: Bluetooth, USB, or Wi-Fi. This is the phone-to-adapter link, not the vehicle diagnostic protocol.", "Найти адаптеры" to "Find adapters", "Подключить" to "Connect", "Отключить" to "Disconnect", "ГАРАЖ АВТОМОБИЛЕЙ" to "VEHICLE GARAGE", "Добавить автомобиль" to "Add vehicle", "Сохраните марку, модель и данные двигателя — приложение привяжет к профилю VIN и историю диагностики." to "Save the make, model and engine details to link the VIN and diagnostic history to this profile.", "САМОПРОВЕРКА АДАПТЕРА" to "ADAPTER SELF-TEST", "ГОТОВНОСТЬ ЭКОЛОГИЧЕСКИХ СИСТЕМ" to "EMISSIONS READINESS", "ДАННЫЕ АВТОМОБИЛЯ" to "LIVE VEHICLE DATA", "БЫСТРЫЙ ДОСТУП • ИЗБРАННЫЕ ДАТЧИКИ" to "QUICK ACCESS • FAVORITE SENSORS", "Здесь будут ваши основные показатели" to "Your key readings will appear here", "Добавьте датчики в избранное ниже. На панели отображаются только значения, реально полученные от ЭБУ." to "Add sensors to favorites below. Only values actually received from the ECU appear here.", "ИСТОРИЯ СЕАНСОВ" to "SESSION HISTORY", "СТОП-КАДР • MODE 02" to "FREEZE FRAME • MODE 02", "ТЕСТЫ ВНУТРЕННИХ МОНИТОРОВ • MODE 06" to "ON-BOARD TESTS • MODE 06", "ПАМЯТЬ ОШИБОК" to "FAULT MEMORY", "ТЕРМИНАЛ ELM" to "ELM TERMINAL", "Записать параметры" to "Record data", "Приостановить запись" to "Pause recording", "Очистить график" to "Clear chart", "Открыть" to "Open", "Удалить" to "Delete", "Экспорт CSV" to "Export CSV", "Отчёт PDF" to "PDF report", "Отмена" to "Cancel", "Сохранить автомобиль" to "Save vehicle", "Подтвердить сброс" to "Confirm reset", "Сброс Mode 04 может удалить сохранённые и ожидающие коды неисправностей системы выбросов, данные стоп-кадра и сбросить мониторы готовности. Приложение не очищает постоянные коды неисправностей. Выполняйте сброс только при включённом зажигании и выключенном двигателе, на безопасно припаркованном автомобиле; предварительно сохраните нужные диагностические данные." to "The Mode 04 reset can erase stored and pending emissions DTCs and freeze-frame data, and reset readiness monitors. This app does not clear permanent DTCs. Perform the reset only with the ignition ON and engine OFF, with the vehicle safely parked; save any diagnostic data you need beforehand.")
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
    val shareDeveloperReport: () -> Unit = {
        val report = viewModel.developerSupportReport(
            appVersion = BuildConfig.VERSION_NAME,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            androidVersion = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        )
        runCatching {
            val logDirectory = File(context.cacheDir, "connection-logs").apply { mkdirs() }
            val reportFile = File(logDirectory, "autoscan-rf-support-report.txt")
            reportFile.writeText(report)
            val reportUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                reportFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "АВТОСКАН РФ — отчёт о проблеме")
                putExtra(Intent.EXTRA_STREAM, reportUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Отправить лог разработчику"))
        }.onFailure { error ->
            Toast.makeText(context, "Не удалось открыть отправку: ${error.message}", Toast.LENGTH_LONG).show()
        }
    }
    val onboardingPreferences = remember(context) { com.example.elmdiag.data.SecurePreferences.open(context, "onboarding") }
    var showWelcomeDialog by remember { mutableStateOf(!onboardingPreferences.getBoolean("privacy_safety_confirmed", false)) }
    val confirmWelcome = { onboardingPreferences.edit { putBoolean("privacy_safety_confirmed", true) }; showWelcomeDialog = false }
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
    var showAddVehicleDialog by remember { mutableStateOf(false) }
    var showVehicleEcuCatalog by remember { mutableStateOf(false) }
    val navigateToTab: (AppTab) -> Unit = { tab ->
        selectedTab = tab
        showSettingsScreen = false
        showConnectionSettingsScreen = false
        connectionReturnToSettings = false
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
    var language by remember { mutableStateOf(runCatching { UiLanguage.valueOf(com.example.elmdiag.data.SecurePreferences.open(context, "ui").getString("language", "RU") ?: "RU") }.getOrDefault(UiLanguage.RU)) }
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
            DashboardPreset.valueOf(com.example.elmdiag.data.SecurePreferences.open(context, "dashboard")
                .getString("preset", "DAILY") ?: "DAILY")
        }.getOrDefault(DashboardPreset.DAILY))
    }
    fun selectDashboardPreset(preset: DashboardPreset) {
        dashboardPreset = preset
        com.example.elmdiag.data.SecurePreferences.open(context, "dashboard")
            .edit { putString("preset", preset.name) }
    }
    var selectedGraphPids by remember {
        mutableStateOf(
            com.example.elmdiag.data.SecurePreferences.open(context, "dashboard")
                .getStringSet("graph_pids", emptySet())?.toSet() ?: emptySet()
        )
    }
    fun toggleGraphPid(pid: String) {
        val updated = if (pid in selectedGraphPids) selectedGraphPids - pid
        else if (selectedGraphPids.size < 6) selectedGraphPids + pid else selectedGraphPids
        selectedGraphPids = updated
        com.example.elmdiag.data.SecurePreferences.open(context, "dashboard")
            .edit { putStringSet("graph_pids", updated) }
    }
    var favoriteSensorPids by remember {
        mutableStateOf(
            com.example.elmdiag.data.SecurePreferences.open(context, "dashboard")
                .getStringSet("favorite_pids", emptySet())?.toSet() ?: emptySet()
        )
    }
    fun toggleFavoriteSensor(pid: String) {
        val updated = if (pid in favoriteSensorPids) favoriteSensorPids - pid
            else if (favoriteSensorPids.size < 4) favoriteSensorPids + pid
            else { deviceMessage = "На приборке можно выбрать не более четырёх главных датчиков."; favoriteSensorPids }
        favoriteSensorPids = updated
        com.example.elmdiag.data.SecurePreferences.open(context, "dashboard")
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
                    add("АВТОСКАН РФ — ДИАГНОСТИКА ВАЗ / ГАЗ / УАЗ" to true)
                    add("ОТЧЁТ ДИАГНОСТИКИ — СЕАНС" to true)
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
                    add("Данные получены из реальных ответов ЭБУ по доступному протоколу (OBD-II / KWP2000 / CAN). Отсутствующие параметры не подменяются." to false)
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
            // Prefer a paired OBD/ELM adapter over unrelated Bluetooth accessories or
            // BLE advertisements; users can still manually select another device.
            selectedBluetooth = bluetoothDevices.firstOrNull {
                it.kind == BluetoothKind.CLASSIC && com.example.elmdiag.data.BluetoothAdapterNameClassifier.isLikelyObdAdapter(it.displayName)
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
                        if (selectedBluetooth == null && com.example.elmdiag.data.BluetoothAdapterNameClassifier.isLikelyObdAdapter(name)) selectedBluetooth = candidate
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
                        if (selectedBluetooth == null && com.example.elmdiag.data.BluetoothAdapterNameClassifier.isLikelyObdAdapter(name)) selectedBluetooth = candidate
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

    val connectSelectedTransport: () -> Unit = {
        if (!state.connected && !state.busy) {
            when (selectedTransport) {
                TransportChoice.WIFI -> viewModel.connect()
                TransportChoice.BLUETOOTH -> {
                    val candidate = selectedBluetooth
                    if (candidate == null) {
                        deviceMessage = "Выберите Bluetooth-адаптер для подключения."
                        showSettingsScreen = false
                        settingsReturnTab = selectedTab
                        connectionReturnToSettings = false
                        showConnectionSettingsScreen = true
                    } else {
                        stopBleScan()
                        runCatching { bluetoothAdapter?.cancelDiscovery() }
                        if (candidate.kind == BluetoothKind.CLASSIC) {
                            viewModel.connectWithTransport(
                                BluetoothClassicTransport(candidate.device),
                                "Bluetooth " + candidate.device.address
                            )
                        } else {
                            viewModel.connectWithTransport(
                                BluetoothBleTransport(context, candidate.device),
                                "Bluetooth " + candidate.device.address
                            )
                        }
                    }
                }
                TransportChoice.USB -> {
                    val device = selectedUsb
                    if (device == null) {
                        deviceMessage = "Выберите USB-адаптер для подключения."
                        showSettingsScreen = false
                        settingsReturnTab = selectedTab
                        connectionReturnToSettings = false
                        showConnectionSettingsScreen = true
                    } else {
                        viewModel.connectWithTransport(UsbElmTransport(context, device), "USB-последовательный порт")
                    }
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
                            Surface(
                                color = TorqmaxPalette.surfaceRaised,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, TorqmaxPalette.border)
                            ) {
                                Text("РФ", modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                                    color = TorqmaxPalette.champagneBright, style = MaterialTheme.typography.titleMedium,
                                    fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text("АВТОСКАН РФ", style = MaterialTheme.typography.titleMedium,
                                    color = TorqmaxPalette.ivory, letterSpacing = 0.35.sp, maxLines = 1)
                                Text("Диагностика ВАЗ / ГАЗ / УАЗ  ·  " + (if (state.connected) "адаптер подключён" else "ожидание подключения"),
                                    style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted, maxLines = 1)
                            }
                        }
                        Surface(color = if (state.connected) Color(0xFF082B3A) else Color(0xFF30230C),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)) {
                            Text(if (state.connected) "ONLINE" else "OFFLINE",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                color = if (state.connected) TorqmaxPalette.success else TorqmaxPalette.warning)
                        }
                    }
                    state.lastDiagnosticError?.let { errorText ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 5.dp)
                                .background(Color(0xFF3A1717), RoundedCornerShape(10.dp)).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("ОШИБКА ДИАГНОСТИКИ", color = Color(0xFFFF8A80), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(errorText, color = TorqmaxPalette.ivory, fontSize = 11.sp, maxLines = 3)
                            }
                            TextButton(onClick = {
                                clipboardManager.setText(AnnotatedString(errorText))
                                Toast.makeText(context, "Ошибка скопирована", Toast.LENGTH_SHORT).show()
                            }) { Text("Скопировать", color = Color(0xFFFF8A80), fontSize = 10.sp) }
                            TextButton(onClick = viewModel::clearDiagnosticError) { Text("×", color = TorqmaxPalette.muted) }
                        }
                    }
                }
            }
        },
        bottomBar = {
            val tabItems = listOf(
                AppTab.OVERVIEW to "Блок",
                AppTab.DATA to "Датчики",
                AppTab.FAULTS to "Ошибки",
                AppTab.SERVICE to "Инструменты",
                AppTab.SESSIONS to "Журнал"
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
                                softWrap = false,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    letterSpacing = 0.sp
                                ),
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
        val activeScreen = when {
            showConnectionSettingsScreen -> "connection-settings"
            showSettingsScreen -> "settings"
            else -> selectedTab.name
        }
        Crossfade(targetState = activeScreen, label = "primary-navigation-transition") { targetScreen ->
            Box(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
                when {
                    targetScreen == "connection-settings" -> ConnectionSettingsScreen(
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
                                navigateToTab(settingsReturnTab)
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
                        onTimingProfileSelected = viewModel::updateAdapterTimingProfile,
                        onShareConnectionLog = {
                            runCatching {
                                val logDirectory = File(context.cacheDir, "connection-logs").apply { mkdirs() }
                                val logFile = File(logDirectory, "autoscan-rf-connection-session.log")
                                logFile.writeText(viewModel.connectionSupportLog())
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", logFile)
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "АВТОСКАН РФ — журнал подключения")
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Поделиться логом сеанса"))
                            }.onFailure { error ->
                                Toast.makeText(context, "Не удалось подготовить лог: ${error.message}", Toast.LENGTH_LONG).show()
                            }
                        },
                        onCompatibilityToggle = { viewModel.updateElmCloneCompatibilityMode(!state.elmCloneCompatibilityMode) },
                        onIpChanged = viewModel::updateIp,
                        onPortChanged = viewModel::updatePort,
                                        onConnect = connectSelectedTransport,
                        onDisconnect = { viewModel.disconnect(); demoTransport = null },
                        onAdapterTest = viewModel::readAdapterDiagnostics
                    )
                    targetScreen == "settings" -> SettingsScreen(
                        onBack = { showSettingsScreen = false; navigateToTab(settingsReturnTab) },
                        onConnectionClick = {
                            connectionReturnToSettings = true
                            showSettingsScreen = false
                            showConnectionSettingsScreen = true
                        },
                        onInterfaceClick = {
                            showSettingsScreen = false
                            technicalInfo = "Активен графитовый профиль АВТОСКАН РФ с контрастным шампань-акцентом."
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
                            technicalInfo = "АВТОСКАН РФ • Диагностика ВАЗ / ГАЗ / УАЗ.\nДля диагностики по K-Line рекомендуется ELM327 v1.5 на PIC18F25K80 (Bluetooth, Wi-Fi или USB)."
                        }
                    )
                    targetScreen == AppTab.OVERVIEW.name -> HomeScreen(
                        state = state,
                        onSettingsClick = { settingsReturnTab = selectedTab; showSettingsScreen = true },
                        onGarageClick = { showAddVehicleDialog = true },
                        onLiveDataClick = { navigateToTab(AppTab.DATA) },
                        onErrorsClick = { navigateToTab(AppTab.FAULTS) },
                        onToolsClick = { navigateToTab(AppTab.SERVICE) },
                        onRunHealthCheck = { navigateToTab(AppTab.FAULTS); viewModel.runHealthCheck() },
                        onToggleRecording = { viewModel.setRecording(!state.isRecording) },
                        onScanVehicleSystems = viewModel::scanVehicleSystems,
                        onReadVehicleEcuPassport = viewModel::readVehicleEcuPassport,
                        onReadM74EcuPassport = viewModel::readKwpEcuPassport,
                        onSelectDiagnosticProfile = viewModel::selectDiagnosticProfile,
                        onAutoDetectEcu = viewModel::autoDetectDomesticEcu,
                        onReconnectClick = connectSelectedTransport
                    )
                    targetScreen == AppTab.DATA.name -> LiveDataScreen(
                        viewModel = viewModel,
                        favoriteSensorPids = favoriteSensorPids,
                        onToggleFavoriteSensor = ::toggleFavoriteSensor,
                        onBack = { navigateToTab(AppTab.OVERVIEW) }
                    )
                    targetScreen == AppTab.FAULTS.name -> ErrorsScreen(
                        viewModel = viewModel,
                        onBack = { navigateToTab(AppTab.OVERVIEW) }
                    )
                    targetScreen == AppTab.SESSIONS.name -> LogScreen(
                        viewModel = viewModel,
                        onBack = { navigateToTab(AppTab.OVERVIEW) },
                        onShareSupportReport = shareDeveloperReport
                    )
                    targetScreen == AppTab.SERVICE.name -> ToolsScreen(
                        viewModel = viewModel,
                        onBack = { navigateToTab(AppTab.OVERVIEW) },
                        onNavigateToErrors = { navigateToTab(AppTab.FAULTS) },
                        onNavigateToReadiness = { navigateToTab(AppTab.OVERVIEW) },
                        onNavigateToOverview = { navigateToTab(AppTab.OVERVIEW) },
                        onNavigateToSessions = { navigateToTab(AppTab.SESSIONS) },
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
        }
        technicalInfo?.let { details ->
            ModalBottomSheet(onDismissRequest = { technicalInfo = null }, containerColor = TorqmaxPalette.surface) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ТЕХНИЧЕСКАЯ ИНФОРМАЦИЯ", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.champagne)
                    Text(details, style = MaterialTheme.typography.bodyMedium, color = TorqmaxPalette.ivory)
                    if (details.contains("АВТОСКАН РФ")) {
                        Button(onClick = shareDeveloperReport, modifier = Modifier.fillMaxWidth()) {
                            Text("Отправить лог разработчику")
                        }
                    }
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
                        } ?: reading.secondaryUnavailableText?.let { unavailable ->
                            Text(
                                "${reading.secondaryName ?: "Дополнительный канал"}: $unavailable",
                                style = MaterialTheme.typography.titleMedium,
                                color = TorqmaxPalette.muted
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
                        if (state.savedVehicles.isNotEmpty()) {
                            Text("СОХРАНЁННЫЕ АВТОМОБИЛИ • ${state.savedVehicles.size}", style = MaterialTheme.typography.labelLarge, color = TorqmaxPalette.champagne)
                            state.savedVehicles.forEach { vehicle ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Column(Modifier.weight(1f)) {
                                        Text(vehicle.displayName, color = TorqmaxPalette.ivory, fontSize = 12.sp)
                                        Text(if (vehicle.id == state.activeVehicleId) "Активный профиль" else vehicle.engine.ifBlank { vehicle.year }, color = TorqmaxPalette.muted, fontSize = 10.sp)
                                    }
                                    TextButton(onClick = { viewModel.selectVehicle(vehicle.id); showAddVehicleDialog = false }) {
                                        Text(if (vehicle.id == state.activeVehicleId) "Выбран" else "Выбрать")
                                    }
                                    TextButton(onClick = { viewModel.deleteVehicle(vehicle.id) }) { Text("Удалить") }
                                }
                            }
                        }
                        Text("КАТАЛОГ МАРОК И МОДЕЛЕЙ", style = MaterialTheme.typography.labelLarge, color = TorqmaxPalette.champagne)
                        Text("Каталог отечественных марок, российских производителей и исторических марок СНГ. Наличие марки в каталоге не означает подтверждённую поддержку её ЭБУ.",
                            style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                        OutlinedTextField(
                            value = vehicleCatalogSearch,
                            onValueChange = { vehicleCatalogSearch = it },
                            label = { Text("Поиск марки или модели") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val matchingMakes = RussianVehicleCatalog.makes.filter { make ->
                            vehicleCatalogSearch.isBlank() ||
                                make.name.contains(vehicleCatalogSearch, ignoreCase = true) ||
                                make.models.any { it.contains(vehicleCatalogSearch, ignoreCase = true) }
                        }
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            matchingMakes.forEach { make ->
                                FilterChip(selected = vehicleMake == make.name, onClick = { vehicleMake = make.name; vehicleModel = "" }, label = { Text(make.name) })
                            }
                        }
                        Text("Марок и исторических профилей: ${RussianVehicleCatalog.makes.size}",
                            style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                        val selectedRussianMake = RussianVehicleCatalog.makes.firstOrNull { it.name == vehicleMake }
                        val catalogModels = RussianVehicleCatalog.modelsFor(vehicleMake)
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
                        } else if (selectedRussianMake != null) {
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
                title = { Text("Добро пожаловать в АВТОСКАН РФ") },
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
                            navigateToTab(AppTab.OVERVIEW)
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

@Composable
internal fun CockpitVehicleVisualizer(selectedNode: String, onNodeSelected: (String) -> Unit, hasFaults: Boolean, connected: Boolean, diagnosticsVerified: Boolean) {
    val nodes = listOf("Двигатель", "Трансмиссия", "Тормоза / ABS", "Электрика / АКБ")
    val engineStatusColor = if (hasFaults) TorqmaxPalette.danger else if (connected && diagnosticsVerified) TorqmaxPalette.success else TorqmaxPalette.warning
    val unverifiedModuleColor = TorqmaxPalette.warning
    Card(Modifier.fillMaxWidth(), colors=CardDefaults.cardColors(containerColor=TorqmaxPalette.surface),
        border=BorderStroke(1.dp,TorqmaxPalette.border), shape=RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                Text("VEHICLE SYSTEM MAP", style=MaterialTheme.typography.labelSmall, color=TorqmaxPalette.champagne)
                Text(if (hasFaults) "ENGINE FAULTS" else if (connected && diagnosticsVerified) "ENGINE CHECKED • OTHER ECUS UNVERIFIED" else "MODULE STATUS NOT VERIFIED", style=MaterialTheme.typography.labelSmall, color=if (hasFaults) TorqmaxPalette.danger else if (connected && diagnosticsVerified) TorqmaxPalette.success else unverifiedModuleColor)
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
                    val nodeColor = if (node == "Двигатель") engineStatusColor else unverifiedModuleColor
                    Surface(
                        modifier = Modifier.align(alignment).offset(x = offset.first, y = offset.second)
                            .size(34.dp).clickable { onNodeSelected(node) },
                        color = if (active) TorqmaxPalette.champagne else TorqmaxPalette.background.copy(alpha = .96f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, nodeColor)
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
                        val nodeColor=if(node=="Двигатель") engineStatusColor else unverifiedModuleColor
                        Surface(Modifier.weight(1f).clickable { onNodeSelected(node) },color=if(active) TorqmaxPalette.champagne.copy(alpha=.14f) else TorqmaxPalette.background,
                            shape=RoundedCornerShape(10.dp),border=BorderStroke(1.dp,if(active) TorqmaxPalette.champagne else nodeColor.copy(alpha=.45f))) {
                            Row(Modifier.padding(horizontal=9.dp,vertical=8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                Canvas(Modifier.size(7.dp)){drawCircle(nodeColor)}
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
                    val critical = when (spec.second) {
                        "05" -> reading.value > 105.0
                        "42" -> reading.value < 12.0 || reading.value > 15.0
                        else -> false
                    }
                    val gaugeColor = if (critical) TorqmaxPalette.danger else TorqmaxPalette.champagne
                    val displayValue = if (spec.second == "42") "%.1f".format(reading.value) else "%.0f".format(reading.value)
                    val progress by animateFloatAsState(target, animationSpec = androidx.compose.animation.core.tween(durationMillis = 275), label="gauge-${spec.second}")
                    Card(Modifier.weight(1f),colors=CardDefaults.cardColors(containerColor=TorqmaxPalette.surface),border=BorderStroke(1.dp,TorqmaxPalette.border),shape=RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp),horizontalAlignment=androidx.compose.ui.Alignment.CenterHorizontally) {
                            Text(spec.first,style=MaterialTheme.typography.labelSmall,color=TorqmaxPalette.muted)
                            Canvas(Modifier.fillMaxWidth().height(86.dp)) {
                                val stroke=9.dp.toPx(); val top=androidx.compose.ui.geometry.Offset(size.width*.18f,size.height*.06f); val arc=androidx.compose.ui.geometry.Size(size.width*.64f,size.height*1.25f)
                                drawArc(TorqmaxPalette.surfaceRaised,135f,270f,false,top,arc,style=Stroke(stroke,cap=StrokeCap.Round))
                                if (spec.second == "05") {
                                    drawArc(TorqmaxPalette.danger.copy(alpha=.72f),337.5f,67.5f,false,top,arc,style=Stroke(stroke,cap=StrokeCap.Round))
                                } else if (spec.second == "42") {
                                    drawArc(TorqmaxPalette.danger.copy(alpha=.72f),135f,177f,false,top,arc,style=Stroke(stroke,cap=StrokeCap.Round))
                                    drawArc(TorqmaxPalette.danger.copy(alpha=.72f),360f,45f,false,top,arc,style=Stroke(stroke,cap=StrokeCap.Round))
                                }
                                drawArc(gaugeColor,135f,270f*progress,false,top,arc,style=Stroke(stroke,cap=StrokeCap.Round))
                                drawContext.canvas.nativeCanvas.drawText(displayValue,size.width/2f,size.height*.68f,android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color=android.graphics.Color.WHITE; textAlign=android.graphics.Paint.Align.CENTER; textSize=26.dp.toPx(); typeface=android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD) })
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
    onTimingProfileSelected: (AdapterTimingProfile) -> Unit,
    onShareConnectionLog: () -> Unit,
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
                            VirtualEcuProfile.entries.filter { it == VirtualEcuProfile.LADA_KALINA_M74 }.forEach { profile ->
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
                        Text("ПРОФИЛЬ ТАЙМИНГОВ ШИНЫ", color = TorqmaxPalette.champagne, style = MaterialTheme.typography.labelSmall)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AdapterTimingProfile.entries.forEach { profile ->
                                FilterChip(
                                    selected = state.adapterTimingProfile == profile,
                                    onClick = { onTimingProfileSelected(profile) },
                                    enabled = !state.connected && !state.busy,
                                    label = {
                                        Column {
                                            Text(profile.title)
                                            Text(
                                                "ATST ${profile.atst}" + when (profile.interRequestDelayMs) {
                                                    40L -> " • пауза 40 мс"
                                                    0L -> " • без дополнительной паузы"
                                                    else -> " • штатный интервал"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TorqmaxPalette.muted
                                            )
                                        }
                                    }
                                )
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
                        state.connectionFailure?.let { failure ->
                            Text(failure, color = TorqmaxPalette.warning, fontSize = 12.sp)
                            OutlinedButton(onClick = onShareConnectionLog, modifier = Modifier.fillMaxWidth()) {
                                Text("Поделиться логом сеанса")
                            }
                        }
                        state.adapterDiagnostics?.let { diagnostics ->
                            Text("Идентификация: " + diagnostics.adapterIdentity, color = TorqmaxPalette.ivory, fontSize = 12.sp)
                            Text("ATI: " + diagnostics.elmVersion, color = TorqmaxPalette.muted, fontSize = 11.sp)
                            Text("AT@1: " + diagnostics.adapterDescription, color = TorqmaxPalette.muted, fontSize = 11.sp)
                            Text("PPS: " + diagnostics.programmableParameters, color = TorqmaxPalette.muted, fontSize = 11.sp)
                            diagnostics.transportChip?.let {
                                Text("USB-мост (по метке): " + it, color = TorqmaxPalette.muted, fontSize = 11.sp)
                            }
                            Text("Протокол: " + diagnostics.protocolDescription + " (" + diagnostics.protocolNumber + ")", color = TorqmaxPalette.muted, fontSize = 11.sp)
                            Text("Напряжение ATRV: " + diagnostics.supplyVoltage, color = TorqmaxPalette.muted, fontSize = 11.sp)
                            Text(diagnostics.protocolAssessment, color = TorqmaxPalette.muted, fontSize = 11.sp)
                            diagnostics.documentedCompatibilitySummary?.let { summary ->
                                Text("По документации производителя: " + summary, color = TorqmaxPalette.ivory, fontSize = 11.sp)
                                Text("Заявленные протоколы IC: " + diagnostics.documentedProtocols.joinToString(), color = TorqmaxPalette.muted, fontSize = 10.sp)
                                diagnostics.documentedCompatibilityEvidence?.let { evidence ->
                                    Text("Источник: " + evidence, color = TorqmaxPalette.muted, fontSize = 9.sp)
                                }
                            }
                            diagnostics.compatibilityWarnings.forEach { warning ->
                                Text("• " + warning, color = TorqmaxPalette.warning, fontSize = 10.sp)
                            }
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
