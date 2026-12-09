package com.example.elmdiag.ui

import android.Manifest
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
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.Color as AndroidColor
import java.text.DateFormat
import java.util.Date
import com.example.elmdiag.data.SessionAnalyzer
import com.example.elmdiag.data.SessionComparisonAnalyzer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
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
import com.example.elmdiag.data.UsbElmTransport
import com.example.elmdiag.data.VehicleProfile
import com.example.elmdiag.data.RussianVehicleCatalog
import com.example.elmdiag.data.GlobalVehicleCatalog
import com.example.elmdiag.data.EcuSystemCatalog
import com.example.elmdiag.data.SessionReport
import com.example.elmdiag.domain.DtcCatalog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AppTab { OVERVIEW, DATA, FAULTS, SESSIONS, SERVICE }
private enum class DashboardPreset(val title: String, val pids: Set<String>?) {
    DAILY("Ежедневно", setOf("05", "0C", "0D", "42")),
    DIAGNOSTICS("Диагностика", setOf("05", "0C", "0D", "0F", "11", "42", "43", "44", "46", "49", "4A")),
    SPORT("Спорт", setOf("04", "0C", "0D", "11", "10", "42")),
    WORKSHOP("Мастерская", null)
}
private enum class UiLanguage(val code: String) { RU("RU"), EN("EN"), DE("DE") }
private fun tr(ru: String, language: UiLanguage): String {
    if (language == UiLanguage.RU) return ru
    val en = mapOf("Ежедневно" to "Daily", "Диагностика" to "Diagnostics", "Спорт" to "Sport", "Мастерская" to "Workshop", "ПАНЕЛЬ БЫСТРОГО ДОСТУПА" to "QUICK ACCESS DASHBOARD", "ПРОФИЛЬ АВТОМОБИЛЯ АКТИВЕН" to "ACTIVE VEHICLE PROFILE", "ВАШ АВТОМОБИЛЬ • ВАШИ ДАННЫЕ" to "YOUR VEHICLE • YOUR DATA", "ТОЧНОСТЬ • ТЕЛЕМЕТРИЯ ЭБУ В РЕАЛЬНОМ ВРЕМЕНИ" to "PRECISION • LIVE ECU TELEMETRY", "АДАПТЕР ПОДКЛЮЧЁН" to "ADAPTER CONNECTED", "АДАПТЕР НЕ ПОДКЛЮЧЁН" to "ADAPTER NOT CONNECTED", "ВЫПОЛНЯЕТСЯ" to "WORKING", "СИСТЕМА ГОТОВА" to "SYSTEM READY", "ОЖИДАНИЕ АДАПТЕРА" to "WAITING FOR ADAPTER", "＋  ДОБАВИТЬ АВТОМОБИЛЬ" to "＋  ADD VEHICLE", "ГОД" to "YEAR", "ДВИГАТЕЛЬ" to "ENGINE", "ЭБУ ПОДКЛЮЧЁН" to "ECU CONNECTED", "параметров доступны" to "parameters available","ДИАГНОСТИКА И ОШИБКИ" to "DIAGNOSTICS & FAULTS", "ЖУРНАЛ И ОТЧЁТЫ" to "SESSION LOG & REPORTS", "ИНСТРУМЕНТЫ И СЕРВИС" to "TOOLS & SERVICE", "ОБЗОР" to "OVERVIEW", "АДАПТЕР НЕ ПОДКЛЮЧЁН • ПЕРЕЙДИТЕ ВО ВКЛАДКУ «АВТО»" to "ADAPTER DISCONNECTED • OPEN THE GARAGE TAB", "Универсальные данные OBD-II носят справочный характер. Выполняйте диагностику только на безопасно припаркованном автомобиле." to "Generic OBD-II data is informational. Perform diagnostics only when the vehicle is safely parked.", "БЫСТРЫЙ ДОСТУП" to "QUICK ACCESS", "Живые данные" to "Live data", "Журнал" to "Session log", "Инструменты" to "Tools", "Автомобиль не выбран. Сохраните профиль, чтобы привязывать VIN и историю диагностики." to "No vehicle selected. Save a profile to link its VIN and diagnostic history.", "Данные автомобиля не указаны" to "Vehicle details not provided", "VIN не сохранён" to "VIN not saved", "Системы автомобиля: " to "Vehicle system candidates: ", "Скрыть системы и блоки" to "Hide systems and ECUs", "Показать системы и блоки" to "Show systems and ECUs", "Это перечень систем для проверки, а не список найденных ЭБУ. Наличие каждого блока определяется сканированием конкретного автомобиля." to "This is a checklist of possible systems, not detected ECUs. Each module must be confirmed by scanning the actual vehicle.", "НЕ ПРОВЕРЕН" to "NOT VERIFIED", "Выбран" to "Selected", "Выбрать" to "Select", "семейств-кандидатов" to "candidate families", "Выбран: " to "Selected: ", "Сохранённые ошибки" to "Stored faults", "Ожидающие ошибки (07)" to "Pending faults (07)", "Постоянные ошибки (0A)" to "Permanent faults (0A)", "Проверка адаптера" to "Adapter check", "Считать VIN (09)" to "Read VIN (09)", "Готовность систем (01)" to "System readiness (01)", "Стоп-кадр (02)" to "Freeze frame (02)", "Тесты O₂ (05)" to "O₂ tests (05)", "Тесты мониторов (06)" to "Monitor tests (06)",  "Показываются только параметры, реально доступные от ЭБУ. Избранные датчики располагаются первыми." to "Only parameters actually available from the ECU are shown. Favorite sensors appear first.", "Обзор" to "Overview", "Авто" to "Garage", "Данные" to "Dashboard", "Ошибки" to "Diagnostics", "Журнал" to "Logs", "Инструменты" to "Tools", "Сеансы" to "Sessions", "Сервис" to "Service", "ELM327 Диагностика" to "ELM327 Diagnostics", "Тип подключения" to "Connection", "Найти адаптеры" to "Find adapters", "Подключить" to "Connect", "Отключить" to "Disconnect", "ГАРАЖ АВТОМОБИЛЕЙ" to "VEHICLE GARAGE", "Добавить автомобиль" to "Add vehicle", "САМОПРОВЕРКА АДАПТЕРА" to "ADAPTER SELF-TEST", "ГОТОВНОСТЬ ЭКОЛОГИЧЕСКИХ СИСТЕМ" to "EMISSIONS READINESS", "ДАННЫЕ АВТОМОБИЛЯ" to "LIVE VEHICLE DATA", "БЫСТРЫЙ ДОСТУП • ИЗБРАННЫЕ ДАТЧИКИ" to "QUICK ACCESS • FAVORITE SENSORS", "Здесь будут ваши основные показатели" to "Your key readings will appear here", "Добавьте датчики в избранное ниже. На панели отображаются только значения, реально полученные от ЭБУ." to "Add sensors to favorites below. Only values actually received from the ECU appear here.", "ИСТОРИЯ СЕАНСОВ" to "SESSION HISTORY", "СТОП-КАДР • MODE 02" to "FREEZE FRAME • MODE 02", "ТЕСТЫ ВНУТРЕННИХ МОНИТОРОВ • MODE 06" to "ON-BOARD TESTS • MODE 06", "ПАМЯТЬ ОШИБОК" to "FAULT MEMORY", "ТЕРМИНАЛ ELM" to "ELM TERMINAL", "Записать параметры" to "Record data", "Приостановить запись" to "Pause recording", "Очистить график" to "Clear chart", "Открыть" to "Open", "Удалить" to "Delete", "Экспорт CSV" to "Export CSV", "Отчёт PDF" to "PDF report", "Отмена" to "Cancel", "Сохранить автомобиль" to "Save vehicle", "Подтвердить сброс" to "Confirm reset")
    val de = mapOf("Ежедневно" to "Alltag", "Диагностика" to "Diagnose", "Спорт" to "Sport", "Мастерская" to "Werkstatt", "ПАНЕЛЬ БЫСТРОГО ДОСТУПА" to "SCHNELLZUGRIFF-DASHBOARD", "ПРОФИЛЬ АВТОМОБИЛЯ АКТИВЕН" to "FAHRZEUGPROFIL AKTIV", "ВАШ АВТОМОБИЛЬ • ВАШИ ДАННЫЕ" to "IHR FAHRZEUG • IHRE DATEN", "ТОЧНОСТЬ • ТЕЛЕМЕТРИЯ ЭБУ В РЕАЛЬНОМ ВРЕМЕНИ" to "PRÄZISION • ECU-LIVE-TELEMETRIE", "АДАПТЕР ПОДКЛЮЧЁН" to "ADAPTER VERBUNDEN", "АДАПТЕР НЕ ПОДКЛЮЧЁН" to "ADAPTER NICHT VERBUNDEN", "ВЫПОЛНЯЕТСЯ" to "WIRD AUSGEFÜHRT", "СИСТЕМА ГОТОВА" to "SYSTEM BEREIT", "ОЖИДАНИЕ АДАПТЕРА" to "WARTE AUF ADAPTER", "＋  ДОБАВИТЬ АВТОМОБИЛЬ" to "＋  FAHRZEUG HINZUFÜGEN", "ГОД" to "JAHR", "ДВИГАТЕЛЬ" to "MOTOR", "ЭБУ ПОДКЛЮЧЁН" to "STEUERGERÄT VERBUNDEN", "параметров доступны" to "Parameter verfügbar","ДИАГНОСТИКА И ОШИБКИ" to "DIAGNOSE & FEHLER", "ЖУРНАЛ И ОТЧЁТЫ" to "SITZUNGEN & BERICHTE", "ИНСТРУМЕНТЫ И СЕРВИС" to "WERKZEUGE & SERVICE", "ОБЗОР" to "ÜBERSICHT", "АДАПТЕР НЕ ПОДКЛЮЧЁН • ПЕРЕЙДИТЕ ВО ВКЛАДКУ «АВТО»" to "ADAPTER GETRENNT • FAHRZEUG-TAB ÖFFNEN", "Универсальные данные OBD-II носят справочный характер. Выполняйте диагностику только на безопасно припаркованном автомобиле." to "Allgemeine OBD-II-Daten dienen zur Orientierung. Diagnose nur bei sicher abgestelltem Fahrzeug durchführen.", "БЫСТРЫЙ ДОСТУП" to "SCHNELLZUGRIFF", "Живые данные" to "Live-Daten", "Журнал" to "Sitzungen", "Инструменты" to "Werkzeuge", "Автомобиль не выбран. Сохраните профиль, чтобы привязывать VIN и историю диагностики." to "Kein Fahrzeug ausgewählt. Speichern Sie ein Profil, um VIN und Diagnoseverlauf zuzuordnen.", "Данные автомобиля не указаны" to "Keine Fahrzeugdaten angegeben", "VIN не сохранён" to "VIN nicht gespeichert", "Системы автомобиля: " to "Fahrzeugsystem-Kandidaten: ", "Скрыть системы и блоки" to "Systeme und Steuergeräte ausblenden", "Показать системы и блоки" to "Systeme und Steuergeräte anzeigen", "Это перечень систем для проверки, а не список найденных ЭБУ. Наличие каждого блока определяется сканированием конкретного автомобиля." to "Dies ist eine Prüfliste möglicher Systeme, keine Liste erkannter Steuergeräte. Jedes Modul muss am Fahrzeug gescannt werden.", "НЕ ПРОВЕРЕН" to "NICHT GEPRÜFT", "Выбран" to "Ausgewählt", "Выбрать" to "Auswählen", "семейств-кандидатов" to "Systemfamilien-Kandidaten", "Выбран: " to "Ausgewählt: ", "Сохранённые ошибки" to "Gespeicherte Fehler", "Ожидающие ошибки (07)" to "Ausstehende Fehler (07)", "Постоянные ошибки (0A)" to "Permanente Fehler (0A)", "Проверка адаптера" to "Adapterprüfung", "Считать VIN (09)" to "VIN lesen (09)", "Готовность систем (01)" to "Systembereitschaft (01)", "Стоп-кадр (02)" to "Momentaufnahme (02)", "Тесты O₂ (05)" to "O₂-Tests (05)", "Тесты мониторов (06)" to "Monitor-Tests (06)",  "Показываются только параметры, реально доступные от ЭБУ. Избранные датчики располагаются первыми." to "Es werden nur tatsächlich vom Steuergerät unterstützte Werte angezeigt. Favoriten stehen zuerst.", "Обзор" to "Übersicht", "Авто" to "Fahrzeug", "Данные" to "Live-Daten", "Ошибки" to "Diagnose", "Журнал" to "Protokolle", "Инструменты" to "Werkzeuge", "Сеансы" to "Sitzungen", "Сервис" to "Service", "ELM327 Диагностика" to "ELM327-Diagnose", "Тип подключения" to "Verbindung", "Найти адаптеры" to "Adapter suchen", "Подключить" to "Verbinden", "Отключить" to "Trennen", "ГАРАЖ АВТОМОБИЛЕЙ" to "FAHRZEUG-GARAGE", "Добавить автомобиль" to "Fahrzeug hinzufügen", "САМОПРОВЕРКА АДАПТЕРА" to "ADAPTER-SELBSTTEST", "ГОТОВНОСТЬ ЭКОЛОГИЧЕСКИХ СИСТЕМ" to "ABGAS-BEREITSCHAFT", "ДАННЫЕ АВТОМОБИЛЯ" to "FAHRZEUG-LIVEDATEN", "БЫСТРЫЙ ДОСТУП • ИЗБРАННЫЕ ДАТЧИКИ" to "SCHNELLZUGRIFF • FAVORITEN", "Здесь будут ваши основные показатели" to "Hier erscheinen Ihre wichtigsten Messwerte", "Добавьте датчики в избранное ниже. На панели отображаются только значения, реально полученные от ЭБУ." to "Fügen Sie unten Sensoren zu Favoriten hinzu. Angezeigt werden nur tatsächlich vom Steuergerät empfangene Werte.", "ИСТОРИЯ СЕАНСОВ" to "SITZUNGSVERLAUF", "СТОП-КАДР • MODE 02" to "UMGEBUNGSDATEN • MODE 02", "ТЕСТЫ ВНУТРЕННИХ МОНИТОРОВ • MODE 06" to "BORDÜBERWACHUNG • MODE 06", "ПАМЯТЬ ОШИБОК" to "FEHLERSPEICHER", "ТЕРМИНАЛ ELM" to "ELM-TERMINAL", "Записать параметры" to "Daten aufzeichnen", "Приостановить запись" to "Aufzeichnung pausieren", "Очистить график" to "Diagramm leeren", "Открыть" to "Öffnen", "Удалить" to "Löschen", "Экспорт CSV" to "CSV exportieren", "Отчёт PDF" to "PDF-Bericht", "Отмена" to "Abbrechen", "Сохранить автомобиль" to "Fahrzeug speichern", "Подтвердить сброс" to "Zurücksetzen bestätigen")
    return (if (language == UiLanguage.EN) en else de)[ru] ?: ru
}

private enum class TransportChoice(val title: String) { WIFI("Wi-Fi"), BLUETOOTH("Bluetooth"), USB("USB") }

private fun playEngineStartSound() {
    Thread {
        val sampleRate = 22050
        val durationSeconds = 2.8
        val samples = ShortArray((sampleRate * durationSeconds).toInt())
        var phase = 0.0
        for (i in samples.indices) {
            val t = i.toDouble() / sampleRate
            val rpmHz = when {
                t < 0.35 -> 34.0 + 105.0 * (t / 0.35)
                t < 1.15 -> 139.0 - 72.0 * ((t - 0.35) / 0.8)
                else -> 67.0 + 3.0 * kotlin.math.sin((t - 1.15) * 2.8)
            }
            phase += 2.0 * Math.PI * rpmHz / sampleRate
            val engine = kotlin.math.sin(phase) +
                0.52 * kotlin.math.sin(phase * 2.0 + 0.25) +
                0.28 * kotlin.math.sin(phase * 3.0 + 0.6) +
                0.13 * kotlin.math.sin(phase * 4.0 + 1.1)
            val envelope = (t / 0.045).coerceIn(0.0, 1.0) * if (t > 1.15) 0.72 else 1.0
            val burble = 0.12 * kotlin.math.sin(phase * 0.5) * kotlin.math.sin(phase * 7.0)
            samples[i] = ((engine * 0.19 + burble) * envelope * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        var track: AudioTrack? = null
        try {
            track = AudioTrack(AudioManager.STREAM_MUSIC, sampleRate, AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT, samples.size * 2, AudioTrack.MODE_STATIC)
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((durationSeconds * 1000).toLong())
        } catch (_: Exception) {
        } finally {
            runCatching { track?.stop() }
            runCatching { track?.release() }
        }
    }.apply { name = "elm-engine-start-sfx"; isDaemon = true }.start()
}

private fun playEngineStopSound() {
    Thread {
        val sampleRate = 22050
        val durationSeconds = 2.2
        val samples = ShortArray((sampleRate * durationSeconds).toInt())
        var phase = 0.0
        for (i in samples.indices) {
            val t = i.toDouble() / sampleRate
            val hz = when {
                t < 0.45 -> 70.0 - 20.0 * (t / 0.45)
                t < 1.35 -> 50.0 - 31.0 * ((t - 0.45) / 0.9)
                else -> 19.0 * (1.0 - (t - 1.35) / 0.85).coerceIn(0.0, 1.0)
            }
            phase += 2.0 * Math.PI * hz / sampleRate
            val engine = kotlin.math.sin(phase) + 0.48 * kotlin.math.sin(phase * 2.0 + 0.2) + 0.24 * kotlin.math.sin(phase * 3.0 + 0.55) + 0.10 * kotlin.math.sin(phase * 4.0 + 0.9)
            val fade = if (t < 1.35) 0.72 else ((2.2 - t) / 0.85).coerceIn(0.0, 1.0)
            val burble = 0.10 * kotlin.math.sin(phase * 0.45) * kotlin.math.sin(phase * 5.0)
            samples[i] = ((engine * 0.17 + burble) * fade * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        var track: AudioTrack? = null
        try {
            track = AudioTrack(AudioManager.STREAM_MUSIC, sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, samples.size * 2, AudioTrack.MODE_STATIC)
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((durationSeconds * 1000).toLong())
        } catch (_: Exception) {
        } finally {
            runCatching { track?.stop() }
            runCatching { track?.release() }
        }
    }.apply { name = "elm-engine-stop-sfx"; isDaemon = true }.start()
}
private enum class BluetoothKind { CLASSIC, BLE }
private data class BluetoothCandidate(val device: BluetoothDevice, val kind: BluetoothKind, val displayName: String)

@Composable
fun ElmScreen(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pageListState = rememberLazyListState()
    var selectedTab by remember { mutableStateOf(AppTab.OVERVIEW) }
    var language by remember { mutableStateOf(runCatching { UiLanguage.valueOf(context.getSharedPreferences("ui", Context.MODE_PRIVATE).getString("language", "RU") ?: "RU") }.getOrDefault(UiLanguage.RU)) }
    var selectedTransport by remember { mutableStateOf(TransportChoice.WIFI) }
    var selectedBluetooth by remember { mutableStateOf<BluetoothCandidate?>(null) }
    var selectedUsb by remember { mutableStateOf<UsbDevice?>(null) }
    var scanActive by remember { mutableStateOf(false) }
    var deviceMessage by remember { mutableStateOf("") }
    var showClearCodesConfirmation by remember { mutableStateOf(false) }
    var dtcSearchQuery by remember { mutableStateOf("") }
    var dtcModeFilter by remember { mutableStateOf(0) }
    var sensorSearchQuery by remember { mutableStateOf("") }
    var showFavoriteSensorsOnly by remember { mutableStateOf(false) }
    var dashboardPreset by remember {
        mutableStateOf(runCatching {
            DashboardPreset.valueOf(context.getSharedPreferences("dashboard", Context.MODE_PRIVATE)
                .getString("preset", "DAILY") ?: "DAILY")
        }.getOrDefault(DashboardPreset.DAILY))
    }
    fun selectDashboardPreset(preset: DashboardPreset) {
        dashboardPreset = preset
        context.getSharedPreferences("dashboard", Context.MODE_PRIVATE)
            .edit().putString("preset", preset.name).apply()
    }
    var selectedGraphPids by remember {
        mutableStateOf(
            context.getSharedPreferences("dashboard", Context.MODE_PRIVATE)
                .getStringSet("graph_pids", emptySet())?.toSet() ?: emptySet()
        )
    }
    fun toggleGraphPid(pid: String) {
        val updated = if (pid in selectedGraphPids) selectedGraphPids - pid
        else if (selectedGraphPids.size < 3) selectedGraphPids + pid else selectedGraphPids
        selectedGraphPids = updated
        context.getSharedPreferences("dashboard", Context.MODE_PRIVATE)
            .edit().putStringSet("graph_pids", updated).apply()
    }
    var favoriteSensorPids by remember {
        mutableStateOf(
            context.getSharedPreferences("dashboard", Context.MODE_PRIVATE)
                .getStringSet("favorite_pids", emptySet())?.toSet() ?: emptySet()
        )
    }
    fun toggleFavoriteSensor(pid: String) {
        val updated = if (pid in favoriteSensorPids) favoriteSensorPids - pid else favoriteSensorPids + pid
        favoriteSensorPids = updated
        context.getSharedPreferences("dashboard", Context.MODE_PRIVATE)
            .edit().putStringSet("favorite_pids", updated).apply()
    }

    var wasConnected by remember { mutableStateOf(state.connected) }
    LaunchedEffect(state.connected) {
        if (state.connected && !wasConnected) playEngineStartSound()
        if (!state.connected && wasConnected) playEngineStopSound()
        wasConnected = state.connected
    }

    LaunchedEffect(favoriteSensorPids, dashboardPreset) {
        viewModel.setPriorityPids(favoriteSensorPids + dashboardPreset.pids.orEmpty())
    }
    var showAddVehicleDialog by remember { mutableStateOf(false) }
    var vehicleName by remember { mutableStateOf("") }
    var vehicleMake by remember { mutableStateOf("") }
    var vehicleModel by remember { mutableStateOf("") }
    var vehicleYear by remember { mutableStateOf("") }
    var vehicleEngine by remember { mutableStateOf("") }
    var vehicleVin by remember { mutableStateOf("") }
    var showVehicleEcuCatalog by remember { mutableStateOf(false) }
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
    val usbManager = remember(context) { context.getSystemService(Context.USB_SERVICE) as UsbManager }
    val bluetoothAdapter = remember(context) {
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    }
    val activeScanner = remember { mutableStateOf<BluetoothLeScanner?>(null) }
    val activeScanCallback = remember { mutableStateOf<ScanCallback?>(null) }
    val classicReceiver = remember { mutableStateOf<BroadcastReceiver?>(null) }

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

    fun startBluetoothDiscovery() {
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
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            scanActive = false
            deviceMessage = "Включите Bluetooth на телефоне и повторите поиск."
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
                        val candidate = BluetoothCandidate(device, BluetoothKind.BLE, name)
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

    DisposableEffect(Unit) {
        onDispose { stopBleScan() }
    }

    LaunchedEffect(selectedTab) { pageListState.scrollToItem(0) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = Color(0xFF080F16), shadowElevation = 0.dp) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                            Surface(
                                color = Color(0xFF123044),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(13.dp)
                            ) {
                                Text("N", modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                    color = Color(0xFF8DE8D9), style = MaterialTheme.typography.titleLarge,
                                    fontFamily = FontFamily.Monospace)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("NIGHTSHIFT", style = MaterialTheme.typography.titleMedium, color = Color(0xFFF0F7FA), letterSpacing = 2.sp)
                                Text(
                                    when (selectedTab) {
                                        AppTab.OVERVIEW -> "GARAGE  /  VEHICLE"
                                        AppTab.DATA -> "LIVE  /  TELEMETRY"
                                        AppTab.FAULTS -> "SCAN  /  DIAGNOSTICS"
                                        AppTab.SESSIONS -> "HISTORY  /  REPORTS"
                                        AppTab.SERVICE -> "TOOLS  /  CONNECTION"
                                    },
                                    style = MaterialTheme.typography.labelSmall, color = Color(0xFF7893A4), letterSpacing = 1.05.sp
                                )
                            }
                        }
                        Surface(
                            color = if (state.connected) Color(0xFF12352F) else Color(0xFF30271D),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                Text("●", color = if (state.connected) Color(0xFF58D6A8) else Color(0xFFFFB454), style = MaterialTheme.typography.labelSmall)
                                Text(if (state.connected) "ONLINE" else "OFFLINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.connected) Color(0xFF9AE8CA) else Color(0xFFFFD09A))
                            }
                        }
                    }
                    androidx.compose.foundation.layout.Box(
                        Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF1B2A35))
                    )
                }
            }
        },
        bottomBar = {
            // Floating premium dock. The system navigation inset is applied outside
            // the dock so it can never sit underneath Android's three-button area.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF080F16))
                    .navigationBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 9.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF111D28),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(25.dp),
                    shadowElevation = 14.dp,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        AppTab.values().forEach { tab ->
                            val label = when (tab) {
                                AppTab.OVERVIEW -> "Авто"
                                AppTab.DATA -> "Данные"
                                AppTab.FAULTS -> "Ошибки"
                                AppTab.SESSIONS -> "Журнал"
                                AppTab.SERVICE -> "Сервис"
                            }
                            val selected = selectedTab == tab
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedTab = tab },
                                color = if (selected) Color(0xFF17394A) else Color.Transparent,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(19.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    NightshiftNavGlyph(
                                        tab = tab,
                                        tint = if (selected) Color(0xFF75DFFF) else Color(0xFF718997)
                                    )
                                    Text(
                                        tr(label, language),
                                        maxLines = 1,
                                        color = if (selected) Color(0xFFE4F8FF) else Color(0xFF8499A5),
                                        style = MaterialTheme.typography.labelSmall,
                                        letterSpacing = 0.1.sp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(13.dp)
                                            .height(2.dp)
                                            .background(
                                                if (selected) Color(0xFF67D8FF) else Color.Transparent,
                                                androidx.compose.foundation.shape.RoundedCornerShape(50)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { contentPadding ->
        LazyColumn(
            state = pageListState,
            modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0B151F), Color(0xFF080E14), Color(0xFF0B1219)))).padding(contentPadding).padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(17.dp)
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
                        AppTab.FAULTS -> state.troubleCodes.size.toString() to "КОДОВ DTC"
                        AppTab.SESSIONS -> state.savedSessions.size.toString() to "СЕАНСОВ"
                        AppTab.SERVICE -> state.logs.size.toString() to "СОБЫТИЙ"
                        else -> "—" to "СТАТУС"
                    }
                    NightshiftPageHero(page.first, page.second, page.third, metric.first, metric.second, state.connected,
                        if (selectedTab == AppTab.FAULTS && state.troubleCodes.isNotEmpty()) Color(0xFFFFB36B) else Color(0xFF72CFFF))
                }
            }
            if (selectedTab == AppTab.OVERVIEW) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111D27))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF172E40), Color(0xFF111D29), Color(0xFF101923)))).padding(22.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tr("N I G H T S H I F T   /   O B D - I I", language), color = Color(0xFF7BE0D0), style = MaterialTheme.typography.labelSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                UiLanguage.values().forEach { lang -> TextButton(onClick = { language = lang; context.getSharedPreferences("ui", Context.MODE_PRIVATE).edit().putString("language", lang.code).apply() }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp)) { Text(if (language == lang) "• ${lang.code}" else lang.code, style = MaterialTheme.typography.labelSmall) } }
                            }
                        }
                        val headlightIntensity by animateFloatAsState(
                            targetValue = if (state.connected) 1f else 0f,
                            animationSpec = tween(durationMillis = 650),
                            label = "headlight-intensity"
                        )
                        PrioraHeroRender(headlightIntensity)
                        val garageVehicle = state.savedVehicles.firstOrNull { it.id == state.activeVehicleId }
                        Text(garageVehicle?.displayName ?: "LADA KALINA 2 SPORT", style = MaterialTheme.typography.headlineLarge, color = Color(0xFFF0F7FA))
                        Text(if (garageVehicle != null) tr("ПРОФИЛЬ АВТОМОБИЛЯ АКТИВЕН", language) else "SPORT HATCHBACK  /  VAZ-2192", style = MaterialTheme.typography.labelSmall, color = Color(0xFF718794), letterSpacing = 1.2.sp)
                        if (garageVehicle != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                if (garageVehicle.year.isNotBlank()) {
                                    Surface(color = Color(0xFF15232D), shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)) {
                                        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(tr("ГОД", language), style = MaterialTheme.typography.labelSmall, color = Color(0xFF718794))
                                            Text(garageVehicle.year, style = MaterialTheme.typography.titleSmall, color = Color(0xFFE6F1F5))
                                        }
                                    }
                                }
                                if (garageVehicle.engine.isNotBlank()) {
                                    Surface(color = Color(0xFF15232D), shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)) {
                                        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(tr("ДВИГАТЕЛЬ", language), style = MaterialTheme.typography.labelSmall, color = Color(0xFF718794))
                                            Text(garageVehicle.engine, style = MaterialTheme.typography.titleSmall, color = Color(0xFFE6F1F5))
                                        }
                                    }
                                }
                            }
                            if (garageVehicle.vin.isNotBlank()) {
                                val maskedVin = "•••••••••••••" + garageVehicle.vin.takeLast(4)
                                Text("VIN  $maskedVin", style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF718794), fontFamily = FontFamily.Monospace)
                            }
                        } else {
                            TextButton(onClick = { selectedTab = AppTab.OVERVIEW; showAddVehicleDialog = true }) {
                                Text(tr("＋  ДОБАВИТЬ АВТОМОБИЛЬ", language), color = Color(0xFF7BE0D0))
                            }
                        }
                        Text(tr("ТОЧНОСТЬ • ТЕЛЕМЕТРИЯ ЭБУ В РЕАЛЬНОМ ВРЕМЕНИ", language), style = MaterialTheme.typography.labelSmall, color = Color(0xFF718794), letterSpacing = 1.4.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tr(if (state.connected) "АДАПТЕР ПОДКЛЮЧЁН" else "АДАПТЕР НЕ ПОДКЛЮЧЁН", language),
                                color = if (state.connected) Color(0xFF7BE0D0) else Color(0xFFFFB454),
                                style = MaterialTheme.typography.labelLarge)
                            Text(tr(if (state.busy) "ВЫПОЛНЯЕТСЯ" else if (state.connected) "СИСТЕМА ГОТОВА" else "ОЖИДАНИЕ АДАПТЕРА", language),
                                color = if (state.busy) Color(0xFFFFB454) else Color(0xFF9BB0BC),
                                style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Text(
                    "Универсальные данные OBD-II носят справочный характер. Выполняйте диагностику только на безопасно припаркованном автомобиле.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            item {
                PremiumTelemetryPanel(readings = state.readings)
            }
            item {
                Text(tr("БЫСТРЫЙ ДОСТУП", language), style = MaterialTheme.typography.labelLarge, color = Color(0xFF7BE0D0), letterSpacing = 1.5.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(AppTab.DATA to tr("Живые данные", language), AppTab.FAULTS to "Ошибки").forEach { (tab, label) ->
                        Card(modifier = Modifier.weight(1f).clickable { selectedTab = tab }, shape = MaterialTheme.shapes.large, elevation = CardDefaults.cardElevation(defaultElevation = 3.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF142333))) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(if (tab == AppTab.DATA) "⌁" else "⚠", color = if (tab == AppTab.DATA) Color(0xFF7BE0D0) else Color(0xFFFFB454), style = MaterialTheme.typography.headlineMedium)
                                Text(label, style = MaterialTheme.typography.titleSmall)
                                TextButton(onClick = { selectedTab = tab }) { Text("Открыть") }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(AppTab.SESSIONS to tr("Журнал", language), AppTab.SERVICE to tr("Инструменты", language)).forEach { (tab, label) ->
                        Card(modifier = Modifier.weight(1f).clickable { selectedTab = tab }, shape = MaterialTheme.shapes.large, elevation = CardDefaults.cardElevation(defaultElevation = 3.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF142333))) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(if (tab == AppTab.SESSIONS) "▤" else "⌘", color = Color(0xFF7BE0D0), style = MaterialTheme.typography.headlineMedium)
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
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                ) {
                    Text("ПРОВЕРИТЬ АВТОМОБИЛЬ")
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = Color(0xFF111D29)), elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("CONNECTION SETUP", style = MaterialTheme.typography.labelSmall, color = Color(0xFF72CFFF), letterSpacing = 1.4.sp)
                                Text(tr("Тип подключения", language), style = MaterialTheme.typography.titleLarge, color = Color(0xFFEAF4FA))
                            }
                            Surface(color = if (state.connected) Color(0xFF153A32) else Color(0xFF382B1D), shape = MaterialTheme.shapes.small) {
                                Text(if (state.connected) "ONLINE" else "OFFLINE", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = if (state.connected) Color(0xFF9BE9C7) else Color(0xFFFFD19C), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        Button(onClick = ::requestTransportAccess, enabled = !scanActive && !state.connected && !state.busy) { Text(tr("Найти адаптеры", language)) }
                        if (scanActive) TextButton(onClick = ::stopBleScan) { Text(tr("Остановить", language)) }
                    }
                }
                items(bluetoothDevices, key = { "${it.kind}-${it.device.address}" }) { candidate ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        RadioButton(selected = selectedBluetooth?.device?.address == candidate.device.address && selectedBluetooth?.kind == candidate.kind, onClick = { selectedBluetooth = candidate })
                        Column {
                            Text(candidate.displayName)
                            Text(candidate.device.address, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (bluetoothDevices.isEmpty() && !scanActive) item { Text(tr("Нажмите «Найти адаптеры», чтобы выполнить автоматический поиск.", language), style = MaterialTheme.typography.bodySmall) }
            }
            if (selectedTransport == TransportChoice.USB) {
                item {
                    Text(tr("Подключите USB-адаптер с поддержкой USB Host. Разрешение будет запрошено при подключении.", language))
                    Button(
                        onClick = {
                            selectedUsb = null
                            val devices = usbManager.deviceList.values.toList()
                            selectedUsb = devices.firstOrNull()
                            deviceMessage = if (devices.isEmpty()) "USB-устройства не подключены." else "Выберите USB-последовательный адаптер."
                        },
                        enabled = !state.connected && !state.busy
                    ) { Text(tr("Обновить список USB-устройств", language)) }
                }
                items(usbManager.deviceList.values.toList(), key = { it.deviceId }) { device ->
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
                            }
                        },
                        enabled = !state.busy && !state.connected,
                        modifier = Modifier.weight(1f)
                    ) { Text(tr("Подключить", language)) }
                    Button(
                        onClick = viewModel::disconnect,
                        enabled = state.connected && !state.busy,
                        modifier = Modifier.weight(1f)
                    ) { Text(tr("Отключить", language)) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = viewModel::testAtz, enabled = state.connected && !state.busy) { Text(tr("Проверить ATZ", language)) }
                    TextButton(onClick = viewModel::readVehicleInfo, enabled = state.connected && !state.busy) { Text(tr("Считать VIN (09)", language)) }
                    TextButton(onClick = viewModel::readReadiness, enabled = state.connected && !state.busy) { Text(tr("Готовность систем (01)", language)) }
                    TextButton(onClick = viewModel::readFreezeFrame, enabled = state.connected && !state.busy) { Text(tr("Стоп-кадр (02)", language)) }
                    TextButton(onClick = viewModel::readMode05, enabled = state.connected && !state.busy) { Text(tr("Тесты O₂ (05)", language)) }
                    TextButton(onClick = viewModel::readMode06, enabled = state.connected && !state.busy) { Text(tr("Тесты мониторов (06)", language)) }
                    TextButton(onClick = viewModel::readTroubleCodes, enabled = state.connected && !state.busy) { Text(tr("Сохранённые ошибки", language)) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = viewModel::readPendingTroubleCodes, enabled = state.connected && !state.busy) { Text(tr("Ожидающие ошибки (07)", language)) }
                    TextButton(onClick = viewModel::readAdapterDiagnostics, enabled = state.connected && !state.busy) { Text(tr("Проверка адаптера", language)) }
                    TextButton(onClick = viewModel::readPermanentTroubleCodes, enabled = state.connected && !state.busy) { Text(tr("Постоянные ошибки (0A)", language)) }
                }
                if (state.busy) CircularProgressIndicator()
            }
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101D28))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("MY GARAGE • VEHICLE PROFILES", style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF7BE0D0), letterSpacing = 1.2.sp)
                                Text("Гараж автомобилей", style = MaterialTheme.typography.titleLarge, color = Color(0xFFE6F1F5))
                            }
                            TextButton(onClick = { showAddVehicleDialog = true }) { Text("＋ Добавить") }
                        }
                        val activeVehicle = state.savedVehicles.firstOrNull { it.id == state.activeVehicleId }
                        Text(activeVehicle?.displayName?.let { "АКТИВНЫЙ ПРОФИЛЬ • $it" }
                            ?: "Профиль не выбран — добавьте автомобиль для привязки истории.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (activeVehicle != null) Color(0xFF83E6C1) else Color(0xFF9BB0BC))
                        Text("${state.savedVehicles.size} сохранённых профилей",
                            style = MaterialTheme.typography.labelSmall, color = Color(0xFF718794))
                    }
                }
            }
            items(state.savedVehicles, key = { "vehicle-" + it.id }) { vehicle ->
                var showSystemCatalog by remember(vehicle.id) { mutableStateOf(false) }
                val isActiveVehicle = state.activeVehicleId == vehicle.id
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isActiveVehicle) 4.dp else 1.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isActiveVehicle) Color(0xFF142A35) else Color(0xFF111D27))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("VEHICLE PROFILE", style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF7BE0D0), letterSpacing = 1.1.sp)
                                Text(vehicle.displayName, style = MaterialTheme.typography.titleLarge, color = Color(0xFFE6F1F5))
                            }
                            if (isActiveVehicle) {
                                Surface(color = Color(0xFF174237), shape = MaterialTheme.shapes.small) {
                                    Text("АКТИВЕН", modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        color = Color(0xFF83E6C1), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        val vehicleDetails = listOf(vehicle.year, vehicle.engine).filter { it.isNotBlank() }
                        if (vehicleDetails.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                vehicleDetails.forEach { detail ->
                                    Surface(color = Color(0xFF0B151E), shape = MaterialTheme.shapes.small) {
                                        Text(detail, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            color = Color(0xFFB7C7D1), style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        } else {
                            Text(tr("Данные автомобиля не указаны", language), style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BB0BC))
                        }
                        Text(if (vehicle.vin.isNotBlank()) "VIN  ${vehicle.vin}" else tr("VIN не сохранён", language),
                            style = MaterialTheme.typography.labelSmall, color = Color(0xFF718794), fontFamily = FontFamily.Monospace)
                        val systemCandidates = EcuSystemCatalog.candidatesFor(vehicle)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("${systemCandidates.size} семейств систем для проверки",
                                style = MaterialTheme.typography.labelSmall, color = Color(0xFF7BE0D0))
                            TextButton(onClick = { showSystemCatalog = !showSystemCatalog }) {
                                Text(if (showSystemCatalog) "Свернуть" else "Системы и блоки")
                            }
                        }
                        if (showSystemCatalog) {
                            Surface(modifier = Modifier.fillMaxWidth(), color = Color(0xFF0B151E), shape = MaterialTheme.shapes.large) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text("КАТАЛОГ ВОЗМОЖНЫХ СИСТЕМ", style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFFB454), letterSpacing = 0.8.sp)
                                    Text(tr("Это перечень систем для проверки, а не список найденных ЭБУ. Наличие каждого блока определяется сканированием конкретного автомобиля.", language),
                                        style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BB0BC))
                                    systemCandidates.forEach { candidate ->
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(candidate.family.title + " • НЕ ПРОВЕРЕН",
                                                style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE6F1F5))
                                            Text(candidate.family.description + " Протоколы: " + candidate.family.typicalProtocols,
                                                style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BB0BC))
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
            if (selectedTab == AppTab.SERVICE) {
            item {
                NightshiftSectionTitle(tr("САМОПРОВЕРКА АДАПТЕРА", language))
                val adapterInfo = state.adapterDiagnostics
                if (adapterInfo == null) {
                    Text(tr("Проверка не выполнялась. Здесь отображаются прошивка, протокол и напряжение самого адаптера, а не ЭБУ автомобиля.", language), style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(tr("Прошивка: ${adapterInfo.elmVersion}", language))
                    Text(tr("Протокол: ${adapterInfo.protocolDescription} (${adapterInfo.protocolNumber})", language))
                    Text(adapterInfo.protocolAssessment, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB454))
                    val capabilityLabels = adapterInfo.adapterCapabilities.mapNotNull { capability ->
                        when (capability) {
                            com.example.elmdiag.domain.AdapterCapability.ELM327_OBD2 -> "Generic OBD-II"
                            com.example.elmdiag.domain.AdapterCapability.KLINE -> "K-Line"
                            com.example.elmdiag.domain.AdapterCapability.J1850 -> "J1850"
                            else -> null
                        }
                    }
                    Text("Определённые возможности: " + capabilityLabels.ifEmpty { listOf("нет") }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall)
                    Text("UDS / OEM / DoIP не подтверждаются одним ATDPN.",
                        style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BB0BC))
                    Text(tr("Напряжение адаптера: ${adapterInfo.supplyVoltage}", language))
                }
            }
            item {
                Text(tr("ГОТОВНОСТЬ ЭКОЛОГИЧЕСКИХ СИСТЕМ", language), style = MaterialTheme.typography.titleLarge, color = Color(0xFFFFB454))
                val readiness = state.readiness
                Text(readiness?.let { "Лампа MIL: ${if (it.milOn) "ВКЛ" else "ВЫКЛ"} • Сохранённых ошибок: ${it.storedDtcCount}" } ?: "Не считано — зависит от поддержки со стороны ЭБУ")
                readiness?.let { Text(tr("Байты состояния мониторов (B–D): ${it.statusBytes}", language), style = MaterialTheme.typography.bodySmall) }
            }
            }
            if (selectedTab == AppTab.DATA) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101D28))) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("LIVE TELEMETRY", style = MaterialTheme.typography.labelSmall, color = Color(0xFF7BE0D0), letterSpacing = 1.4.sp)
                            Text(if (state.connected) "Поток данных активен" else "Ожидание подключения",
                                style = MaterialTheme.typography.titleMedium, color = Color(0xFFE6F1F5))
                            Text("${state.readings.size} параметров • ${favoriteSensorPids.size} избранных",
                                style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BB0BC))
                        }
                        Text(if (state.connected) "●" else "○", style = MaterialTheme.typography.headlineLarge,
                            color = if (state.connected) Color(0xFF7BE0D0) else Color(0xFFFFB454))
                    }
                }
            }
            item {
                PremiumTelemetryPanel(readings = state.readings)
            }
            item {
                NightshiftSectionTitle(tr("ДАННЫЕ АВТОМОБИЛЯ", language))
                Text(state.vehicleVin?.let { "VIN  $it" } ?: "VIN не считан однозначно — зависит от поддержки ЭБУ", style = MaterialTheme.typography.bodyMedium)
                state.ecuIdentification?.let { identity ->
                    if (identity.vinCandidates.size > 1) {
                        Text("ЭБУ вернул несколько VIN; ни один не выбран автоматически:",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB454))
                        identity.vinCandidates.forEach { candidate ->
                            Text("VIN-кандидат: $candidate", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    identity.ecuName?.let { Text(tr("Название ЭБУ: $it", language), style = MaterialTheme.typography.bodySmall) }
                    identity.calibrationIds.forEachIndexed { index, value ->
                        Text(tr("Идентификатор калибровки ${index + 1}: $value", language), style = MaterialTheme.typography.bodySmall)
                    }
                    identity.calibrationVerificationNumbers.forEachIndexed { index, value ->
                        Text(tr("CVN ${index + 1}: $value", language), style = MaterialTheme.typography.bodySmall)
                    }
                    Text(tr("Идентификаторы калибровки/CVN переданы самим ЭБУ и сами по себе не подтверждают подлинность прошивки.", language),
                        style = MaterialTheme.typography.labelSmall, color = Color(0xFFB7C7D1))
                }
            }
            item {
                NightshiftSectionTitle(tr("ТЕКУЩИЕ ПАРАМЕТРЫ", language))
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
                    Text(tr("Показываются только параметры, реально доступные от ЭБУ. Избранные датчики располагаются первыми.", language), style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BB0BC))
                    if (presetReadings.isEmpty()) {
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF111A22))) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(tr("Здесь будут ваши основные показатели", language), style = MaterialTheme.typography.titleMedium)
                                Text(tr("Добавьте датчики в избранное ниже. На панели отображаются только значения, реально полученные от ЭБУ.", language), style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BB0BC))
                            }
                        }
                    } else {
                        presetReadings.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { reading ->
                                    Card(
                                        modifier = Modifier.weight(1f),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF111A22))
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(reading.name, style = MaterialTheme.typography.labelMedium, color = Color(0xFF9BB0BC), maxLines = 2)
                                            Text("%.1f".format(reading.value), style = MaterialTheme.typography.headlineSmall, color = Color(0xFFE6F1F5), maxLines = 1)
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(reading.unit, style = MaterialTheme.typography.labelSmall, color = Color(0xFF7BE0D0))
                                                Text("PID ${reading.pid}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF718794))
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
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111D27))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(chartPid?.let { state.readings[it]?.name ?: "Параметр PID $it" } ?: "Ожидание данных от ЭБУ", color = Color(0xFFE6F1F5), style = MaterialTheme.typography.titleMedium)
                                Text(if (chartPid != null) (if (isSessionPlayback) "ВОСПРОИЗВЕДЕНИЕ СЕАНСА • " else "") + "PID $chartPid" + (chartPid?.let { state.readings[it]?.unit }?.let { " • $it" } ?: "") else "No supported readings yet", color = Color(0xFF9BB0BC), style = MaterialTheme.typography.labelSmall)
                            }
                            Text(if (state.isRecording) "ЗАПИСЬ • ${state.liveHistory.size}/300" else "Отсчётов: ${chartHistory.size}",
                                color = if (state.isRecording) Color(0xFFFFB454) else Color(0xFF9BB0BC), style = MaterialTheme.typography.labelSmall)
                        }
                        if (availableChartPids.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableChartPids.forEach { pid ->
                                    FilterChip(
                                        selected = chartPid == pid,
                                        onClick = { viewModel.selectChartPid(pid) },
                                        label = { Text(state.readings[pid]?.name ?: "Параметр PID $pid") }
                                    )
                                }
                            }
                        }
                        if (chartValues.size >= 2) {
                            val minValue = chartValues.minOrNull() ?: 0.0
                            val maxValue = chartValues.maxOrNull() ?: 1.0
                            Canvas(modifier = Modifier.fillMaxWidth().height(112.dp)) {
                                val range = (maxValue - minValue).takeIf { it > 0.000001 } ?: 1.0
                                val path = Path()
                                chartValues.forEachIndexed { index, value ->
                                    val x = size.width * index / (chartValues.size - 1)
                                    val y = size.height - (((value - minValue) / range).toFloat() * (size.height - 8f) + 4f)
                                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                val gridColor = Color(0xFF263946)
                                for (line in 0..3) {
                                    val y = size.height * line / 3f
                                    drawLine(gridColor, androidx.compose.ui.geometry.Offset(0f, y),
                                        androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = 1.dp.toPx())
                                }
                                drawPath(path, Color(0xFF7BE0D0), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                                val firstY = size.height - (((chartValues.first() - minValue) / range).toFloat() * (size.height - 8f) + 4f)
                                val lastY = size.height - (((chartValues.last() - minValue) / range).toFloat() * (size.height - 8f) + 4f)
                                drawCircle(Color(0xFFBCEEFF), radius = 4.dp.toPx(), center = androidx.compose.ui.geometry.Offset(0f, firstY))
                                drawCircle(Color(0xFF7BE0D0), radius = 4.dp.toPx(), center = androidx.compose.ui.geometry.Offset(size.width, lastY))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("МИНИМУМ", color = Color(0xFF718794), style = MaterialTheme.typography.labelSmall)
                                    Text("%.1f".format(minValue), color = Color(0xFF9BB0BC), style = MaterialTheme.typography.titleSmall)
                                }
                                Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("ОТСЧЁТЫ", color = Color(0xFF718794), style = MaterialTheme.typography.labelSmall)
                                    Text(chartValues.size.toString(), color = Color(0xFFE6F1F5), style = MaterialTheme.typography.titleSmall)
                                }
                                Column(horizontalAlignment = androidx.compose.ui.Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("МАКСИМУМ", color = Color(0xFF718794), style = MaterialTheme.typography.labelSmall)
                                    Text("%.1f".format(maxValue), color = Color(0xFF9BB0BC), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        } else {
                            Text(tr("Для записи подключитесь к адаптеру. График строится только по реальным данным ЭБУ.", language), color = Color(0xFF9BB0BC), style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewModel.setRecording(!state.isRecording) }, enabled = state.connected && (state.isRecording || !state.busy)) {
                                Text(if (state.isRecording) "Приостановить запись" else "Записать параметры")
                            }
                            TextButton(onClick = viewModel::clearLiveHistory, enabled = state.liveHistory.isNotEmpty() && !state.isRecording) { Text(tr("Очистить график", language)) }
                        }
                    }
                }
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF111A22))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("НЕСКОЛЬКО ГРАФИКОВ", language), style = MaterialTheme.typography.titleMedium, color = Color(0xFFE6F1F5))
                        Text(tr("Выберите до трёх параметров. Каждый график имеет собственную шкалу — единицы измерения не смешиваются.", language),
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BB0BC))
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            availableChartPids.forEach { pid ->
                                FilterChip(
                                    selected = pid in selectedGraphPids,
                                    onClick = { toggleGraphPid(pid) },
                                    enabled = pid in selectedGraphPids || selectedGraphPids.size < 3,
                                    label = { Text(state.readings[pid]?.name ?: "PID $pid") }
                                )
                            }
                        }
                        val activeGraphPids = selectedGraphPids.filter { it in availableChartPids }.take(3)
                        if (activeGraphPids.isEmpty()) {
                            Text(tr("Отметьте параметры выше, чтобы сравнивать их динамику во время записи или просмотра сеанса.", language),
                                style = MaterialTheme.typography.bodySmall)
                        } else {
                            activeGraphPids.forEach { pid ->
                                val values = chartHistory.mapNotNull { it.values[pid] }
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(state.readings[pid]?.name ?: "PID $pid", style = MaterialTheme.typography.labelLarge)
                                        Text("PID $pid • ${state.readings[pid]?.unit.orEmpty()}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF7BE0D0))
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
                                            drawPath(path, Color(0xFF7BE0D0), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                                        }
                                        Text("MIN ${"%.1f".format(low)}   •   MAX ${"%.1f".format(high)}   •   N=${values.size}",
                                            style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BB0BC))
                                    } else {
                                        Text(tr("Недостаточно отсчётов для графика", language), style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BB0BC))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                NightshiftSectionTitle(tr("ПОИСК И ИЗБРАННОЕ", language))
                OutlinedTextField(
                    value = sensorSearchQuery,
                    onValueChange = { sensorSearchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(tr("Найти параметр", language)) },
                    placeholder = { Text("RPM, температура, PID 0C…") },
                    singleLine = true
                )
                FilterChip(
                    selected = showFavoriteSensorsOnly,
                    onClick = { showFavoriteSensorsOnly = !showFavoriteSensorsOnly },
                    label = { Text(if (showFavoriteSensorsOnly) tr("Только избранные", language) else tr("Все параметры", language)) }
                )
                Text(
                    tr("Избранных: ${favoriteSensorPids.size} • Доступно сейчас: ${state.readings.size}", language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val filteredSensorReadings = state.readings.values
                .filter { reading ->
                    (!showFavoriteSensorsOnly || reading.pid in favoriteSensorPids) &&
                        (sensorSearchQuery.isBlank() ||
                            reading.name.contains(sensorSearchQuery.trim(), ignoreCase = true) ||
                            reading.pid.contains(sensorSearchQuery.trim(), ignoreCase = true) ||
                            reading.unit.contains(sensorSearchQuery.trim(), ignoreCase = true))
                }
                .sortedBy { reading -> (if (reading.pid in favoriteSensorPids) 0 else 1) * 100000 + (reading.pid.toIntOrNull(16) ?: 99999) }
            if (filteredSensorReadings.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF111D27))) {
                        Text(
                            if (state.readings.isEmpty()) tr("Данные датчиков пока не получены. Подключитесь к ЭБУ: список строится только по реально поддерживаемым параметрам.", language)
                            else tr("По этому запросу параметры не найдены. Проверьте поиск или снимите фильтр избранного.", language),
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(filteredSensorReadings, key = { it.pid }) { reading ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF111D27))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 15.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(reading.name, style = MaterialTheme.typography.titleMedium, color = Color(0xFFE6F1F5))
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Surface(color = Color(0xFF1A2C38), shape = MaterialTheme.shapes.small) {
                                        Text("PID ${reading.pid}", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BB0BC))
                                    }
                                    Text("LIVE VALUE", style = MaterialTheme.typography.labelSmall, color = Color(0xFF718794), letterSpacing = 1.sp)
                                }
                            }
                            Column(horizontalAlignment = androidx.compose.ui.Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("%.1f".format(reading.value), style = MaterialTheme.typography.headlineSmall, color = Color(0xFF7BE0D0), maxLines = 1)
                                Surface(color = Color(0xFF15303A), shape = MaterialTheme.shapes.small) {
                                    Text(reading.unit.ifBlank { "—" }, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall, color = Color(0xFFBCEEFF))
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 5.dp),
                            horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { toggleFavoriteSensor(reading.pid) }) {
                                Text(if (reading.pid in favoriteSensorPids) "★ " + tr("В избранном", language) else "☆ " + tr("В избранное", language),
                                    color = if (reading.pid in favoriteSensorPids) Color(0xFFFFB454) else Color(0xFF9BB0BC))
                            }
                        }
                    }
                }
            }
            }
            if (selectedTab == AppTab.SESSIONS) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101D28))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("SESSION ARCHIVE", style = MaterialTheme.typography.labelSmall, color = Color(0xFF7BE0D0), letterSpacing = 1.5.sp)
                        Text("${state.savedSessions.size} сохранённых сеансов", style = MaterialTheme.typography.headlineSmall)
                        Text("Записи содержат только полученные от ЭБУ отсчёты и временные метки.",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BB0BC))
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    NightshiftSectionTitle(tr("ИСТОРИЯ СЕАНСОВ", language))
                    Text(tr("Локальный архив измерений ЭБУ. Каждый сеанс можно открыть, сравнить и экспортировать в CSV или PDF.", language),
                        style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BB0BC))
                    if (state.savedSessions.isEmpty()) {
                        Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF101D28))) {
                            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text("NO RECORDINGS YET", style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF7BE0D0), letterSpacing = 1.3.sp)
                                Text("История пока пуста", style = MaterialTheme.typography.titleLarge, color = Color(0xFFE6F1F5))
                                Text("Подключите адаптер и запустите запись параметров. Приложение сохранит реальные отсчёты и временные метки — без искусственно восстановленных значений.",
                                    style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BB0BC))
                            }
                        }
                    }
                }
            }
            items(state.savedSessions, key = { "session-" + it.id }) { session ->
                val sessionVehicle = state.savedVehicles.firstOrNull { it.id == session.vehicleId }
                val sessionFinished = session.endedAtMillis != null
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111D27))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("СЕАНС №${session.id}", style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF7BE0D0), letterSpacing = 1.2.sp)
                            Surface(color = if (sessionFinished) Color(0xFF18313A) else Color(0xFF3A2A19),
                                shape = MaterialTheme.shapes.small) {
                                Text(if (sessionFinished) "ЗАВЕРШЁН" else "ВЫПОЛНЯЕТСЯ",
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sessionFinished) Color(0xFF8FE3FF) else Color(0xFFFFB454))
                            }
                        }
                        Text(DateFormat.getDateTimeInstance().format(Date(session.startedAtMillis)),
                            color = Color(0xFFE6F1F5), style = MaterialTheme.typography.titleLarge)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(modifier = Modifier.weight(1f), color = Color(0xFF0B151E), shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("ОТСЧЁТЫ ЭБУ", style = MaterialTheme.typography.labelSmall, color = Color(0xFF718794))
                                    Text(session.sampleCount.toString(), style = MaterialTheme.typography.titleLarge, color = Color(0xFF7BE0D0))
                                }
                            }
                            Surface(modifier = Modifier.weight(1f), color = Color(0xFF0B151E), shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("АВТОМОБИЛЬ", style = MaterialTheme.typography.labelSmall, color = Color(0xFF718794))
                                    Text(sessionVehicle?.displayName ?: "Не указан", style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFFE6F1F5), maxLines = 2)
                                }
                            }
                        }
                        session.vin?.let { vin ->
                            Text("VIN  $vin", style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF9BB0BC), fontFamily = FontFamily.Monospace)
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
                            Text(tr("Выбранный сеанс • ", language) + state.selectedSessionSamples.size + " samples", color = Color(0xFF7BE0D0), style = MaterialTheme.typography.labelMedium)
                            state.selectedSessionSamples.lastOrNull()?.let { sample ->
                                Text(tr("Последний отсчёт: ", language) + sample.values.entries.take(4).joinToString(" • ") { it.key + " " + "%.1f".format(it.value) },
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            val selectedSamples = state.selectedSessionSamples
                            val comparisonCandidates = state.savedSessions.filter { candidate -> candidate.id != session.id && candidate.endedAtMillis != null && ((session.vehicleId != null && candidate.vehicleId == session.vehicleId) || (!session.vin.isNullOrBlank() && candidate.vin == session.vin)) }
                            val comparisonSession = state.savedSessions.firstOrNull { it.id == state.comparisonSessionId }
                            Text("СРАВНЕНИЕ С ДРУГИМ СЕАНСОМ", style = MaterialTheme.typography.labelLarge, color = Color(0xFF7BE0D0))
                            if (comparisonCandidates.isEmpty()) {
                                Text("Для сравнения нужен ещё один завершённый сеанс.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BB0BC))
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
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1720))) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text("PID ${metric.pid}", style = MaterialTheme.typography.titleSmall)
                                                if (metric.difference == null) {
                                                    Text("Недостаточно данных для сравнения • A: ${metric.beforeSampleCount}, B: ${metric.afterSampleCount}",
                                                        style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB454))
                                                } else {
                                                    Text("Среднее A → B: ${"%.2f".format(metric.beforeAverage)} → ${"%.2f".format(metric.afterAverage)}",
                                                        style = MaterialTheme.typography.bodySmall)
                                                    Text("Разница: ${if (metric.difference > 0) "+" else ""}${"%.2f".format(metric.difference)}" +
                                                        (metric.percentChange?.let { " (${if (it > 0) "+" else ""}${"%.1f".format(it)}%)" } ?: " (база 0)"),
                                                        style = MaterialTheme.typography.bodySmall, color = Color(0xFF7BE0D0))
                                                    Text("Отсчётов A / B: ${metric.beforeSampleCount} / ${metric.afterSampleCount}",
                                                        style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BB0BC))
                                                }
                                            }
                                        }
                                    }
                                }
                                Text("Сравниваются средние значения фактически записанных отсчётов. Это не оценка исправности: условия поездки, нагрузка и температура могут различаться.",
                                    style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BB0BC))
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
                                Text("ГРАФИК ЗАПИСАННОГО СЕАНСА", style = MaterialTheme.typography.labelLarge, color = Color(0xFF7BE0D0))
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    playbackPids.forEach { pid ->
                                        FilterChip(selected = playbackPid == pid, onClick = { playbackPid = pid }, label = { Text("PID $pid") })
                                    }
                                }
                                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1218))) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (playbackPoints.size >= 2) {
                                            val minPoint = playbackPoints.minOf { it.second }
                                            val maxPoint = playbackPoints.maxOf { it.second }
                                            val firstTime = playbackPoints.first().first
                                            val lastTime = playbackPoints.last().first
                                            Text("Мин ${"%.1f".format(minPoint)} • Макс ${"%.1f".format(maxPoint)} • Отсчётов ${playbackPoints.size}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BB0BC))
                                            Canvas(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                                                val timeRange = (lastTime - firstTime).coerceAtLeast(1L).toFloat()
                                                val valueRange = (maxPoint - minPoint).takeIf { it > 0.000001 } ?: 1.0
                                                val coordinates = playbackPoints.map { (timestamp, value) ->
                                                    val x = ((timestamp - firstTime) / timeRange) * size.width
                                                    val y = size.height - (((value - minPoint) / valueRange).toFloat() * (size.height - 12f) + 6f)
                                                    androidx.compose.ui.geometry.Offset(x, y)
                                                }
                                                for (index in 1 until coordinates.size) drawLine(Color(0xFF7BE0D0), coordinates[index - 1], coordinates[index], strokeWidth = 3f)
                                                coordinates.forEach { point -> drawCircle(Color(0xFFE6F1F5), radius = 3.5f, center = point) }
                                            }
                                            Text("Начало: ${DateFormat.getTimeInstance().format(Date(firstTime))} • Конец: ${DateFormat.getTimeInstance().format(Date(lastTime))}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF718794))
                                        } else {
                                            Text("Для этого PID недостаточно сохранённых отсчётов: ${playbackPoints.size}. Данные не интерполируются.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB454))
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
                                    color = Color(0xFF9BB0BC)
                                )
                                Text("АНАЛИЗ ЗАПИСАННЫХ ПАРАМЕТРОВ", style = MaterialTheme.typography.labelLarge, color = Color(0xFF7BE0D0))
                                sessionMetrics.take(8).forEach { metric ->
                                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1218))) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("PID ${metric.pid}", style = MaterialTheme.typography.titleSmall)
                                                Text("N=${metric.sampleCount}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BB0BC))
                                            }
                                            Text("Мин ${"%.1f".format(metric.minimum)} • Среднее ${"%.1f".format(metric.average)} • Макс ${"%.1f".format(metric.maximum)}",
                                                style = MaterialTheme.typography.bodySmall)
                                            Text("Изменение: ${if (metric.change > 0) "+" else ""}${"%.1f".format(metric.change)} • начало ${"%.1f".format(metric.first)} → конец ${"%.1f".format(metric.last)}",
                                                style = MaterialTheme.typography.bodySmall, color = Color(0xFF7BE0D0))
                                        }
                                    }
                                }
                                if (sessionMetrics.size > 8) {
                                    Text("В отчёте и CSV доступны все ${sessionMetrics.size} PID-каналов.", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BB0BC))
                                }
                            } else {
                                Text("В этом сеансе нет сохранённых отсчётов ЭБУ.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB454))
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
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF171D23)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("DIAGNOSTIC CENTER", style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFB454), letterSpacing = 1.5.sp)
                                Text("Обзор кодов DTC", style = MaterialTheme.typography.titleLarge, color = Color(0xFFE6F1F5))
                            }
                            Surface(color = if (state.connected) Color(0xFF153A32) else Color(0xFF39291B),
                                shape = MaterialTheme.shapes.small) {
                                Text(if (state.connected) "ЭБУ ONLINE" else "OFFLINE",
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    color = if (state.connected) Color(0xFF83E6C1) else Color(0xFFFFC078),
                                    style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(state.troubleCodes.size.toString(), style = MaterialTheme.typography.displaySmall,
                            color = if (state.troubleCodes.isEmpty()) Color(0xFFB7C7D1) else Color(0xFFFFD09A))
                        Text(if (state.troubleCodes.isEmpty()) "Коды DTC в текущем списке отсутствуют"
                            else "Кодов получено от ЭБУ", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB7C7D1))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("СОХРАНЁННЫЕ" to storedCount, "ОЖИДАЮЩИЕ" to pendingCount, "ПОСТОЯННЫЕ" to permanentCount)
                                .forEach { (label, count) ->
                                    Surface(modifier = Modifier.weight(1f), color = Color(0xFF0D151D),
                                        shape = MaterialTheme.shapes.medium) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(count.toString(), style = MaterialTheme.typography.titleLarge, color = Color(0xFFE6F1F5))
                                            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF91A9B9))
                                        }
                                    }
                                }
                        }
                        Button(
                            onClick = viewModel::runHealthCheck,
                            enabled = state.connected && !state.busy,
                            modifier = Modifier.fillMaxWidth(),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                        ) {
                            Text("ЗАПУСТИТЬ КОМПЛЕКСНУЮ ПРОВЕРКУ")
                        }
                        Text(
                            state.healthScanMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.healthScanCompletedAtMillis != null) Color(0xFF83E6C1) else Color(0xFF9BB0BC)
                        )
                        Text("Проверка использует стандартные сервисы OBD-II силового агрегата. Она не сканирует ABS, SRS, кузовные и другие фирменные блоки; отсутствие кодов не доказывает полную исправность автомобиля.",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BB0BC))
                    }
                }
            }
            item {
                NightshiftSectionTitle(tr("СТОП-КАДР • MODE 02", language))
                val freezeFrame = state.freezeFrame
                if (freezeFrame == null) {
                    Text(tr("Не считан — зависит от поддержки ЭБУ и наличия сохранённого стоп-кадра", language), style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("Код, вызвавший стоп-кадр: ${freezeFrame.triggerCode?.code ?: "не указан"}", style = MaterialTheme.typography.titleMedium)
                    if (freezeFrame.readings.isEmpty()) Text(tr("ЭБУ не вернул поддерживаемые параметры стоп-кадра", language), style = MaterialTheme.typography.bodySmall)
                    freezeFrame.readings.forEach { reading ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(reading.name)
                            Text("%.1f".format(reading.value) + " ${reading.unit}", color = Color(0xFFE6F1F5))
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
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF111D27))) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(tr("Датчик ${result.sensorId.toString(16).uppercase().padStart(2, '0')} • тест ${result.testId.toString(16).uppercase().padStart(2, '0')}", language), style = MaterialTheme.typography.titleSmall)
                                    Text(if (result.passed) "В ПРЕДЕЛАХ ДИАПАЗОНА" else "ВНЕ ДИАПАЗОНА",
                                        color = if (result.passed) Color(0xFF7BE0D0) else Color(0xFFFFB454),
                                        style = MaterialTheme.typography.labelSmall)
                                }
                                Text(tr("Значение: ${result.measuredValue} • Диапазон: ${result.minimumLimit}–${result.maximumLimit}", language))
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
                                        color = if (result.passed) Color(0xFF7BE0D0) else Color(0xFFFFB454),
                                        style = MaterialTheme.typography.labelSmall)
                                }
                                Text(tr("Значение: ${result.measuredValue} • Диапазон: ${result.minimumLimit}–${result.maximumLimit}", language))
                            }
                        }
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(tr("ПАМЯТЬ ОШИБОК", language), style = MaterialTheme.typography.titleLarge, color = Color(0xFFFFB454))
                    TextButton(onClick = { showClearCodesConfirmation = true }, enabled = state.connected && !state.busy) { Text(tr("Сбросить сохранённые/ожидающие", language)) }
                }
                Text(
                    "Найдено кодов: ${state.troubleCodes.size} • Сохранённые, ожидающие и постоянные",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                    Text(tr("В текущем списке нет кодов. Это не подтверждает отсутствие неисправностей: проверьте поддержку ЭБУ, другие блоки и условия считывания.", language), style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BB0BC))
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
                    com.example.elmdiag.domain.DtcSeverity.URGENT -> Color(0xFFFF8A65)
                    com.example.elmdiag.domain.DtcSeverity.ATTENTION -> Color(0xFFFFB454)
                    com.example.elmdiag.domain.DtcSeverity.INFO -> Color(0xFF7BE0D0)
                    null -> Color(0xFF9BB0BC)
                }
                val modeLabel = when (trouble.mode) { 7 -> "ОЖИДАЮЩАЯ"; 10 -> "ПОСТОЯННАЯ"; else -> "СОХРАНЁННАЯ" }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111D27))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("КОД НЕИСПРАВНОСТИ", style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF718794), letterSpacing = 1.2.sp)
                                Text(trouble.code, style = MaterialTheme.typography.headlineSmall, color = Color(0xFFFFB454))
                            }
                            Surface(color = Color(0xFF1A2C38), shape = MaterialTheme.shapes.small) {
                                Text(modeLabel, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall, color = Color(0xFFBCEEFF))
                            }
                        }
                        if (definition != null) {
                            Surface(color = severityColor.copy(alpha = 0.12f), shape = MaterialTheme.shapes.small) {
                                Text(
                                    when (definition.severity) {
                                        com.example.elmdiag.domain.DtcSeverity.INFO -> "ИНФОРМАЦИОННЫЙ ПРИОРИТЕТ"
                                        com.example.elmdiag.domain.DtcSeverity.ATTENTION -> "ТРЕБУЕТ ПРОВЕРКИ"
                                        com.example.elmdiag.domain.DtcSeverity.URGENT -> "ВЫСОКИЙ ПРИОРИТЕТ • ПРОВЕРИТЬ"
                                    },
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall, color = severityColor
                                )
                            }
                            Text(definition.title, style = MaterialTheme.typography.titleMedium, color = Color(0xFFE6F1F5))
                            Text(definition.explanation, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB7C7D1))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("ВОЗМОЖНЫЕ ПРИЧИНЫ", style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF7BE0D0), letterSpacing = 0.8.sp)
                                Text(definition.commonCauses, style = MaterialTheme.typography.bodySmall)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("ЧТО ПРОВЕРИТЬ", style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF7BE0D0), letterSpacing = 0.8.sp)
                                Text(definition.recommendedChecks, style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            Text(trouble.description.ifBlank { "Нет локальной расшифровки. Проверьте код по документации конкретного автомобиля." },
                                style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB7C7D1))
                            Text("Для этого кода нет проверенного локального описания.",
                                style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFB454))
                        }
                        Text("Справочная информация. Код сам по себе не подтверждает причину неисправности.",
                            style = MaterialTheme.typography.labelSmall, color = Color(0xFF718794))
                    }
                }
            }
            }
            }
            if (selectedTab == AppTab.SERVICE) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101D28))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("ELM327 • CONSOLE", style = MaterialTheme.typography.labelSmall, color = Color(0xFF7BE0D0), letterSpacing = 1.5.sp)
                                Text("Терминал адаптера", style = MaterialTheme.typography.titleLarge, color = Color(0xFFE6F1F5))
                            }
                            TextButton(onClick = viewModel::clearLogs, enabled = state.logs.isNotEmpty()) { Text("Очистить") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Surface(color = if (state.connected) Color(0xFF153A32) else Color(0xFF39291B), shape = MaterialTheme.shapes.small) {
                                Text(if (state.connected) "ONLINE" else "OFFLINE", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    color = if (state.connected) Color(0xFF83E6C1) else Color(0xFFFFC078), style = MaterialTheme.typography.labelSmall)
                            }
                            Text("${state.logs.size} событий", color = Color(0xFF91A9B9), style = MaterialTheme.typography.labelSmall)
                        }
                        if (state.logs.isEmpty()) {
                            Surface(modifier = Modifier.fillMaxWidth(), color = Color(0xFF0A141D), shape = MaterialTheme.shapes.large) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("ОЖИДАНИЕ ОБМЕНА ДАННЫМИ", color = Color(0xFF7BE0D0), style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp)
                                    Text("Здесь появятся команды ELM327 и ответы адаптера после подключения.", color = Color(0xFF9BB0BC), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).background(Color(0xFF08121A), MaterialTheme.shapes.large).verticalScroll(rememberScrollState()).padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                state.logs.takeLast(150).forEachIndexed { index, line ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.Top) {
                                        Text(if (line.isCommand) "TX" else "RX", color = if (line.isCommand) Color(0xFF7BE0D0) else Color(0xFF83E6C1),
                                            style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                        Text(line.text, modifier = Modifier.weight(1f), color = if (line.isCommand) Color(0xFFBCEEFF) else Color(0xFFB8E6C8),
                                            fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (index != state.logs.takeLast(150).lastIndex) androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF1B2B37)))
                                }
                            }
                            if (state.logs.size > 150) Text("Показаны последние 150 из ${state.logs.size} событий.", color = Color(0xFF718794), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Text(tr("Открытый код • Универсальный OBD-II • v0.2.0", language), style = MaterialTheme.typography.labelSmall)
            }
        }
        if (showAddVehicleDialog) {
            AlertDialog(
                onDismissRequest = { showAddVehicleDialog = false; showVehicleEcuCatalog = false },
                title = { Text(tr("Добавить автомобиль в гараж", language)) },
                text = {
                    Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("МИРОВОЙ КАТАЛОГ МАРОК И МОДЕЛЕЙ", style = MaterialTheme.typography.labelLarge, color = Color(0xFF7BE0D0))
                        Text("Популярные марки показаны сразу. Введите название, страну или модель для поиска по расширенному каталогу.",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BB0BC))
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
                            style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BB0BC))
                        val selectedGlobalMake = GlobalVehicleCatalog.makes.firstOrNull { it.name == vehicleMake }
                        if (selectedGlobalMake != null) {
                            Text("Страна: ${selectedGlobalMake.country} • Регион: ${selectedGlobalMake.region}",
                                style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BB0BC))
                        }
                        val catalogModels = GlobalVehicleCatalog.modelsFor(vehicleMake)
                        if (catalogModels.isNotEmpty()) {
                            Text("МОДЕЛЬ", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BB0BC))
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
                            Text("ПРОФИЛИ ЭБУ В ПУБЛИЧНОМ КАТАЛОГЕ: " + ecuProfiles.size, style = MaterialTheme.typography.labelSmall, color = Color(0xFF7BE0D0))
                            Text("Это справочник семейств блоков, а не подтверждение совместимости с выбранной моделью. Точный ЭБУ нужно определить на автомобиле.",
                                style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB454))
                            TextButton(onClick = { showVehicleEcuCatalog = !showVehicleEcuCatalog }) {
                                Text(if (showVehicleEcuCatalog) "Скрыть список блоков" else "Показать список блоков")
                            }
                            if (showVehicleEcuCatalog) {
                                ecuProfiles.groupBy { it.system }.forEach { (system, entries) ->
                                    Text(system.title, style = MaterialTheme.typography.titleSmall, color = Color(0xFFE6F1F5))
                                    entries.forEach { entry ->
                                        Text("• " + entry.controller + " — " + entry.adapter.title +
                                            (if (entry.note.isNotBlank()) " • " + entry.note else ""),
                                            style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BB0BC))
                                    }
                                }
                            }
                        } else if (selectedGlobalMake != null) {
                            Text("Для этой марки пока нет подтверждённых в приложении профилей ЭБУ. Доступность универсального OBD-II определяется фактическим ответом автомобиля; расширенная диагностика не предполагается автоматически.",
                                style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB454))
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
        if (showClearCodesConfirmation) {
            AlertDialog(
                onDismissRequest = { showClearCodesConfirmation = false },
                title = { Text(tr("Сбросить сохранённые и ожидающие ошибки?", language)) },
                text = {
                    Text(tr("The ECU's Mode 04 reset can erase stored/pending emissions DTCs and freeze-frame data and reset readiness monitors. Permanent DTCs are not cleared by this app. Perform this only when safely parked and after saving any information needed for diagnosis.", language))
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
private fun PrioraHeroRender(headlightIntensity: Float) {
    Canvas(Modifier.fillMaxWidth().height(190.dp)) {
        val w = size.width
        val h = size.height
        val point = { x: Float, y: Float -> androidx.compose.ui.geometry.Offset(w * x, h * y) }
        val tireRadius = h * 0.145f
        drawOval(
            Brush.radialGradient(listOf(Color(0x6658B9EF), Color(0x0058B9EF))),
            topLeft = point(0.08f, 0.72f),
            size = androidx.compose.ui.geometry.Size(w * 0.86f, h * 0.28f)
        )
        drawOval(Color(0x99030A11), topLeft = point(0.12f, 0.78f), size = androidx.compose.ui.geometry.Size(w * 0.80f, h * 0.11f))

        fun wheel(x: Float, y: Float) {
            val c = point(x, y)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF202A31), Color(0xFF070C12), Color(0xFF020509))), tireRadius, c)
            drawCircle(Color(0xFF080D12), tireRadius * 0.82f, c, style = Stroke(h * 0.018f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFB8C6D0), Color(0xFF435563), Color(0xFF101A22))), tireRadius * 0.67f, c)
            for (i in 0 until 10) {
                val a = Math.toRadians(i * 36.0)
                val inner = tireRadius * 0.18f
                val outer = tireRadius * 0.60f
                val p1 = androidx.compose.ui.geometry.Offset(c.x + kotlin.math.cos(a).toFloat() * inner, c.y + kotlin.math.sin(a).toFloat() * inner)
                val p2 = androidx.compose.ui.geometry.Offset(c.x + kotlin.math.cos(a).toFloat() * outer, c.y + kotlin.math.sin(a).toFloat() * outer)
                drawLine(Color(0xFF7F8B92), p1, p2, strokeWidth = h * 0.012f, cap = StrokeCap.Round)
            }
            drawCircle(Color(0xFF15232E), tireRadius * 0.19f, c)
            drawCircle(Color(0xFF9EADB8), tireRadius * 0.105f, c)
        }
        wheel(0.32f, 0.735f)
        wheel(0.77f, 0.675f)

        val lowerBody = Path().apply {
            moveTo(w * 0.075f, h * 0.625f)
            quadraticTo(w * 0.08f, h * 0.555f, w * 0.16f, h * 0.515f)
            lineTo(w * 0.355f, h * 0.435f)
            quadraticTo(w * 0.405f, h * 0.305f, w * 0.535f, h * 0.275f)
            lineTo(w * 0.695f, h * 0.285f)
            quadraticTo(w * 0.755f, h * 0.295f, w * 0.795f, h * 0.365f)
            lineTo(w * 0.91f, h * 0.49f)
            quadraticTo(w * 0.955f, h * 0.535f, w * 0.945f, h * 0.625f)
            lineTo(w * 0.905f, h * 0.705f)
            quadraticTo(w * 0.89f, h * 0.75f, w * 0.82f, h * 0.765f)
            lineTo(w * 0.20f, h * 0.805f)
            quadraticTo(w * 0.095f, h * 0.79f, w * 0.075f, h * 0.70f)
            close()
        }
        drawPath(lowerBody, Brush.linearGradient(listOf(Color(0xFF65717A), Color(0xFF151B20), Color(0xFF030609)), start = point(0.12f, 0.37f), end = point(0.82f, 0.82f)))
        drawPath(lowerBody, Color(0xFF9BA8B0).copy(alpha = 0.52f), style = Stroke(width = h * 0.009f))

        val hood = Path().apply {
            moveTo(w * 0.095f, h * 0.61f)
            quadraticTo(w * 0.10f, h * 0.54f, w * 0.18f, h * 0.505f)
            lineTo(w * 0.37f, h * 0.43f)
            lineTo(w * 0.46f, h * 0.48f)
            lineTo(w * 0.36f, h * 0.64f)
            lineTo(w * 0.15f, h * 0.68f)
            close()
        }
        drawPath(hood, Brush.linearGradient(listOf(Color(0xFF7C8991), Color(0xFF252D33), Color(0xFF080D11)), start = point(0.12f, 0.48f), end = point(0.44f, 0.67f)))
        drawPath(hood, Color(0xFFB7C2C9).copy(alpha = 0.42f), style = Stroke(width = h * 0.006f))

        val roof = Path().apply {
            moveTo(w * 0.365f, h * 0.435f)
            lineTo(w * 0.435f, h * 0.30f)
            quadraticTo(w * 0.46f, h * 0.235f, w * 0.545f, h * 0.225f)
            lineTo(w * 0.685f, h * 0.24f)
            quadraticTo(w * 0.735f, h * 0.25f, w * 0.77f, h * 0.315f)
            lineTo(w * 0.835f, h * 0.435f)
            lineTo(w * 0.72f, h * 0.47f)
            lineTo(w * 0.46f, h * 0.50f)
            close()
        }
        drawPath(roof, Brush.linearGradient(listOf(Color(0xFF56636B), Color(0xFF1C242A), Color(0xFF05090D)), start = point(0.42f, 0.24f), end = point(0.78f, 0.48f)))

        val windshield = Path().apply {
            moveTo(w * 0.405f, h * 0.435f)
            lineTo(w * 0.455f, h * 0.305f)
            quadraticTo(w * 0.47f, h * 0.272f, w * 0.515f, h * 0.268f)
            lineTo(w * 0.565f, h * 0.275f)
            lineTo(w * 0.58f, h * 0.43f)
            close()
        }
        drawPath(windshield, Brush.linearGradient(listOf(Color(0xFF172F42), Color(0xFF030A12)), start = point(0.45f, 0.27f), end = point(0.56f, 0.45f)))
        drawLine(Color(0xFFB5C0C7).copy(alpha = 0.42f), point(0.475f, 0.30f), point(0.43f, 0.42f), h * 0.008f)

        val sideGlass = Path().apply {
            moveTo(w * 0.585f, h * 0.278f)
            lineTo(w * 0.685f, h * 0.29f)
            quadraticTo(w * 0.722f, h * 0.30f, w * 0.745f, h * 0.34f)
            lineTo(w * 0.805f, h * 0.435f)
            lineTo(w * 0.595f, h * 0.455f)
            close()
        }
        drawPath(sideGlass, Brush.linearGradient(listOf(Color(0xFF142A3A), Color(0xFF02070D)), start = point(0.61f, 0.28f), end = point(0.78f, 0.45f)))
        drawLine(Color(0xFF74838C).copy(alpha = 0.8f), point(0.585f, 0.278f), point(0.595f, 0.455f), h * 0.009f)
        drawLine(Color(0xFF5C9CBF).copy(alpha = 0.7f), point(0.69f, 0.29f), point(0.72f, 0.445f), h * 0.008f)
        drawLine(Color(0xFF5C9CBF).copy(alpha = 0.8f), point(0.745f, 0.34f), point(0.805f, 0.435f), h * 0.008f)

        val rearGlass = Path().apply {
            moveTo(w * 0.77f, h * 0.33f)
            quadraticTo(w * 0.79f, h * 0.35f, w * 0.805f, h * 0.38f)
            lineTo(w * 0.84f, h * 0.44f)
            lineTo(w * 0.81f, h * 0.45f)
            lineTo(w * 0.755f, h * 0.355f)
            close()
        }
        drawPath(rearGlass, Color(0xFF07111B))

        val frontFace = Path().apply {
            moveTo(w * 0.075f, h * 0.625f)
            lineTo(w * 0.15f, h * 0.59f)
            lineTo(w * 0.18f, h * 0.70f)
            lineTo(w * 0.13f, h * 0.745f)
            quadraticTo(w * 0.075f, h * 0.72f, w * 0.075f, h * 0.625f)
            close()
        }
        drawPath(frontFace, Brush.linearGradient(listOf(Color(0xFF0B3B63), Color(0xFF061C32)), start = point(0.08f, 0.59f), end = point(0.18f, 0.75f)))
        drawRoundRect(Color(0xFF07121D), topLeft = point(0.105f, 0.66f), size = androidx.compose.ui.geometry.Size(w * 0.085f, h * 0.065f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.012f))
        for (i in 0..3) drawLine(Color(0xFF6D9AB5), point(0.115f, 0.672f + i * 0.013f), point(0.18f, 0.672f + i * 0.013f), h * 0.004f)

        val headlamp = Path().apply {
            moveTo(w * 0.105f, h * 0.565f)
            lineTo(w * 0.205f, h * 0.535f)
            lineTo(w * 0.235f, h * 0.57f)
            lineTo(w * 0.165f, h * 0.615f)
            lineTo(w * 0.105f, h * 0.60f)
            close()
        }
        if (headlightIntensity > 0.01f) {
            drawOval(
                Brush.radialGradient(listOf(Color(0x99EAF8FF).copy(alpha = 0.60f * headlightIntensity), Color(0x33D7F1FF).copy(alpha = 0.35f * headlightIntensity), Color(0x001E8ED0))),
                topLeft = point(-0.02f, 0.48f),
                size = androidx.compose.ui.geometry.Size(w * 0.39f, h * 0.42f)
            )
        }
        drawPath(headlamp, Brush.linearGradient(
            if (headlightIntensity > 0.01f) listOf(Color(0xFFFFFFFF).copy(alpha = headlightIntensity), Color(0xFFF2FCFF).copy(alpha = headlightIntensity), Color(0xFFB8F0FF).copy(alpha = 0.45f + 0.55f * headlightIntensity))
            else listOf(Color(0xFF8DA8B8), Color(0xFF557D93), Color(0xFF294B61)),
            start = point(0.12f, 0.55f), end = point(0.22f, 0.61f)
        ))
        drawPath(headlamp, Color(0xFFFFFFFF).copy(alpha = headlightIntensity).let { if (headlightIntensity <= 0.01f) Color(0xFF52616B) else it }, style = Stroke(h * 0.006f))
        drawPath(Path().apply {
            moveTo(w * 0.11f, h * 0.59f)
            lineTo(w * 0.04f, h * 0.55f)
            lineTo(w * 0.025f, h * 0.68f)
            lineTo(w * 0.12f, h * 0.62f)
            close()
        }, Brush.linearGradient(listOf(Color(0x66BCEEFF), Color(0x001E8ED0))))

        val rearLamp = Path().apply {
            moveTo(w * 0.88f, h * 0.48f)
            lineTo(w * 0.93f, h * 0.52f)
            lineTo(w * 0.925f, h * 0.59f)
            lineTo(w * 0.885f, h * 0.575f)
            close()
        }
        drawPath(rearLamp, Brush.linearGradient(listOf(Color(0xFFFF6B6B), Color(0xFF8F1727))))

        drawLine(Color(0xFFB6E9FF).copy(alpha = 0.75f), point(0.23f, 0.49f), point(0.38f, 0.445f), h * 0.006f)
        drawLine(Color(0xFFB6E9FF).copy(alpha = 0.4f), point(0.39f, 0.66f), point(0.88f, 0.59f), h * 0.005f)
        drawLine(Color(0xFF071A2A), point(0.58f, 0.46f), point(0.58f, 0.72f), h * 0.006f)
        drawLine(Color(0xFF071A2A), point(0.76f, 0.45f), point(0.77f, 0.69f), h * 0.006f)
        drawRoundRect(Color(0xFFB8E9FF), topLeft = point(0.64f, 0.49f), size = androidx.compose.ui.geometry.Size(w * 0.035f, h * 0.012f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.006f))
        drawRoundRect(Color(0xFF071A2A), topLeft = point(0.48f, 0.735f), size = androidx.compose.ui.geometry.Size(w * 0.42f, h * 0.018f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.009f))
        drawLine(Color(0xFFBCEEFF).copy(alpha = 0.35f), point(0.19f, 0.78f), point(0.83f, 0.74f), h * 0.006f)

    }
}

@Composable
private fun NightshiftNavGlyph(tab: AppTab, tint: Color) {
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
private fun NightshiftSectionTitle(title: String, accent: Color = Color(0xFF72CFFF)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        androidx.compose.foundation.layout.Box(
            Modifier.width(3.dp).height(25.dp).background(accent, androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
        )
        Text(title, style = MaterialTheme.typography.titleLarge, color = Color(0xFFEAF3F8))
    }
}

@Composable
private fun NightshiftPageHero(
    eyebrow: String, title: String, subtitle: String, metricValue: String,
    metricLabel: String, connected: Boolean, accent: Color
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111F2B)),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)) {
        androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxWidth().background(
            Brush.linearGradient(listOf(Color(0xFF183246), Color(0xFF111F2B), Color(0xFF101923))))) {
            androidx.compose.foundation.layout.Box(modifier = Modifier.align(androidx.compose.ui.Alignment.TopEnd)
                .padding(top = 18.dp, end = 18.dp).background(accent.copy(alpha = 0.09f),
                    androidx.compose.foundation.shape.CircleShape).padding(23.dp))
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(eyebrow, color = accent, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.6.sp)
                    Surface(color = if (connected) Color(0xFF153A32) else Color(0xFF382B1D),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(50)) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("●", color = if (connected) Color(0xFF69D8A9) else Color(0xFFFFB96E), style = MaterialTheme.typography.labelSmall)
                            Text(if (connected) "ONLINE" else "OFFLINE",
                                color = if (connected) Color(0xFF9BE9C7) else Color(0xFFFFD19C),
                                style = MaterialTheme.typography.labelSmall, letterSpacing = 0.7.sp)
                        }
                    }
                }
                Text(title, color = Color(0xFFF2F7FA), style = MaterialTheme.typography.headlineMedium)
                Text(subtitle, color = Color(0xFFA8BBC7), style = MaterialTheme.typography.bodyMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("СОСТОЯНИЕ СИСТЕМЫ", color = Color(0xFF78909E), style = MaterialTheme.typography.labelSmall, letterSpacing = 0.8.sp)
                        Text(if (connected) "Связь с адаптером активна" else "Ожидание подключения",
                            color = if (connected) Color(0xFF8BE0BC) else Color(0xFFFFC27D), style = MaterialTheme.typography.labelMedium)
                    }
                    Column(horizontalAlignment = androidx.compose.ui.Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(metricValue, color = Color(0xFFF2F7FA), style = MaterialTheme.typography.headlineLarge, fontFamily = FontFamily.Monospace)
                        Text(metricLabel, color = accent, style = MaterialTheme.typography.labelSmall, letterSpacing = 0.9.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PremiumTelemetryPanel(
    readings: Map<String, com.example.elmdiag.domain.ObdReading>
) {
    val rpm = readings["0C"]
    val speed = readings["0D"]
    val coolant = readings["05"]
    val voltage = readings["42"]
    val load = readings["04"]
    val throttle = readings["11"]
    val accent = Color(0xFF7BE0D0)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("LIVE VEHICLE TELEMETRY", color = accent, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.7.sp)
                Text("Приборная панель", color = Color(0xFFEAF4FA), style = MaterialTheme.typography.titleLarge)
            }
            Text("\${readings.size} PID", color = Color(0xFF91A9B9), style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PremiumGaugeCard(Modifier.weight(1f), "ОБОРОТЫ", rpm?.let { "%.0f".format(it.value) } ?: "—", rpm?.unit ?: "об/мин", rpm?.value?.div(8000.0)?.toFloat()?.coerceIn(0f, 1f) ?: 0f, accent)
            PremiumGaugeCard(Modifier.weight(1f), "СКОРОСТЬ", speed?.let { "%.0f".format(it.value) } ?: "—", speed?.unit ?: "км/ч", speed?.value?.div(240.0)?.toFloat()?.coerceIn(0f, 1f) ?: 0f, Color(0xFF35D6A0))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PremiumMetricCard(Modifier.weight(1f), "ТЕМПЕРАТУРА ОЖ", coolant, Color(0xFFFF806F))
            PremiumMetricCard(Modifier.weight(1f), "НАПРЯЖЕНИЕ", voltage, Color(0xFF55B9FF))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PremiumMetricCard(Modifier.weight(1f), "НАГРУЗКА", load, Color(0xFFB38CFF))
            PremiumMetricCard(Modifier.weight(1f), "ПОЛОЖЕНИЕ ДРОССЕЛЯ", throttle, Color(0xFFFFB85C))
        }
        Text(if (readings.isEmpty()) "Показания появятся после подключения адаптера. Здесь отображаются только данные, полученные непосредственно от ЭБУ." else "LIVE DATA • значения поступают непосредственно от блока управления", color = Color(0xFF91A9B9), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun PremiumGaugeCard(modifier: Modifier, title: String, value: String, unit: String, fraction: Float, tint: Color) {
    Card(modifier = modifier, shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = Color(0xFF101D2A)), elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 16.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = Color(0xFF91A9B9), style = MaterialTheme.typography.labelSmall, letterSpacing = 1.1.sp)
            Text(value, color = Color(0xFFF2F8FC), style = MaterialTheme.typography.headlineLarge, fontFamily = FontFamily.Monospace)
            Text(unit, color = tint, style = MaterialTheme.typography.labelMedium)
            Canvas(Modifier.fillMaxWidth().height(94.dp)) {
                val diameter = size.width.coerceAtMost(size.height) - 18.dp.toPx()
                val arcSize = androidx.compose.ui.geometry.Size(diameter, diameter)
                val arcTopLeft = androidx.compose.ui.geometry.Offset((size.width - diameter) / 2f, 4.dp.toPx())
                drawArc(
                    color = Color(0xFF263747),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
                if (fraction > 0f) drawArc(
                    color = tint,
                    startAngle = 135f,
                    sweepAngle = 270f * fraction,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
                val center = androidx.compose.ui.geometry.Offset(size.width / 2f, arcTopLeft.y + diameter / 2f)
                val angle = Math.toRadians((135f + 270f * fraction).toDouble())
                val radius = diameter / 2f - 1.dp.toPx()
                val pointer = androidx.compose.ui.geometry.Offset(
                    center.x + kotlin.math.cos(angle).toFloat() * radius,
                    center.y + kotlin.math.sin(angle).toFloat() * radius
                )
                drawLine(tint, center, pointer, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(tint, radius = 4.dp.toPx(), center = center)
            }
        }
    }
}

@Composable
private fun PremiumMetricCard(modifier: Modifier, title: String, reading: com.example.elmdiag.domain.ObdReading?, tint: Color) {
    Card(modifier = modifier, shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = Color(0xFF142130)), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, color = Color(0xFF91A9B9), style = MaterialTheme.typography.labelSmall, letterSpacing = 0.5.sp, maxLines = 1)
            Row(verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                Text(reading?.let { "%.1f".format(it.value) } ?: "—", color = Color(0xFFF2F8FC), style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Monospace)
                if (reading != null) Text(" \${reading.unit}", color = tint, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 4.dp))
            }
            androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(3.dp).background(tint))
        }
    }
}
