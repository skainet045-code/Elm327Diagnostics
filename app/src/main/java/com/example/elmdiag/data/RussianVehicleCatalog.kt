package com.example.elmdiag.data

enum class DiagnosticSystem(val title: String) {
    ENGINE("Двигатель"),
    ABS("ABS"),
    AIRBAG("Подушки безопасности"),
    TRANSMISSION("АКПП / трансмиссия"),
    STEERING("ЭУР"),
    CLIMATE("Климат / отопитель"),
    BODY("Электропакет"),
    VEHICLE_CONTROL("Контроллер автомобиля (VCU)"),\n    BATTERY("Высоковольтная батарея (BMS)"),\n    INVERTER("Инвертор тягового двигателя"),\n    CHARGER("Бортовое зарядное устройство (OBC)"),\n    DC_DC("Преобразователь DC-DC"),\n    THERMAL("Термоменеджмент"),\n    STABILITY("Система стабилизации (ESC)")
}

enum class AdapterRequirement(val title: String) {
    ELM327("ELM327"),
    ELM327_OR_KLINE("ELM327 или K-Line"),
    KLINE_ONLY("Только USB K-Line"),
    KLINE_LONG_REQUEST("K-Line: длинные запросы / защищённый режим"),
    NOT_CONFIRMED("Интерфейс и протокол не подтверждены")
}

data class EcuCatalogEntry(
    val make: String,
    val system: DiagnosticSystem,
    val controller: String,
    val adapter: AdapterRequirement,
    val note: String = ""
)

data class RussianMakeProfile(val name: String, val models: List<String>)

/**
 * Vehicle names are garage presets, not a promise of ECU compatibility.
 * ECU entries mirror the publicly listed OpenDiag Mobile controller families.
 * A vehicle/ECU match must still be identified on the car before any command is enabled.
 */
object RussianVehicleCatalog {
    val makes: List<RussianMakeProfile> = listOf(
        RussianMakeProfile("LADA / ВАЗ", listOf(
            "2101–2107", "Самара 2108–2115", "2110–2112", "Приора", "Калина", "Гранта",
            "Нива Legend", "Нива Travel", "Веста", "XRAY", "Ларгус"
        )),
        RussianMakeProfile("ГАЗ", listOf("Волга 3110", "Волга 31105", "Volga Siber", "ГАЗель Бизнес", "ГАЗель Next", "Соболь", "Валдай")),
        RussianMakeProfile("УАЗ", listOf("Хантер", "Патриот", "Пикап", "Профи", "Буханка (СГР)")),
        RussianMakeProfile("Москвич", listOf("Москвич 3", "Москвич 3е", "Москвич 6", "Москвич 8")),
        RussianMakeProfile("Аурус", listOf("Сенат", "Комендант", "Арсенал")),
        RussianMakeProfile("Evolute", listOf("i-PRO", "i-JOY", "i-SKY", "i-JET", "i-SPACE")),
        RussianMakeProfile("Sollers", listOf("Атлант", "Арго", "ST6", "ST8")),
    )

    val ecuEntries: List<EcuCatalogEntry> = buildList {
        fun addMany(make: String, system: DiagnosticSystem, names: List<String>,
                    adapter: AdapterRequirement = AdapterRequirement.ELM327_OR_KLINE, note: String = "") {
            names.forEach { add(EcuCatalogEntry(make, system, it, adapter, note)) }
        }
        addMany("LADA / ВАЗ", DiagnosticSystem.ENGINE, listOf(
            "BOSCH M1.5.4 R83", "BOSCH M1.5.4 E2", "BOSCH MP7.0 E3", "BOSCH MP7.0 E2",
            "BOSCH M7.9.7 E3/E4", "BOSCH M7.9.7 E2", "BOSCH ME17.9.7", "BOSCH ME17.9.7CAN",
            "Январь-5 R83", "Январь-5 E2", "Январь 7.2 E2", "Ителма VS5.1 E2", "Ителма VS5.1 R83",
            "Ителма / Автэл M73 E3", "Ителма M74", "Ителма M74K (Классика)", "Ителма M74CAN",
            "Ителма M74CAN MAP", "M74.8 CAN", "M74.9 CAN", "M74M CAN", "M74M CAN MAP",
            "Ителма M75", "Ителма M75CAN", "Ителма M86CAN", "Sirius EMS3132 (Largus)",
            "Sirius EMS3120 (Largus 2)", "Sirius EMS3125 (XRAY)"
        ))
        addMany("ГАЗ / УАЗ", DiagnosticSystem.ENGINE, listOf(
            "BOSCH ME17.9.7 MT", "BOSCH ME17.9.7 ET", "BOSCH ME17.9.7(1) MAP",
            "Ителма M86CAN CNG", "СОАТЭ (ГАЗ)", "Микас 5.4 (ГАЗ)", "Микас 5.4 К3 (карбюратор)",
            "Микас 7.1 / VS 5.6", "Микас 7.1 К3 (карбюратор)", "Микас 7.2 (УАЗ)",
            "Микас VS8 E2", "Микас 10.3/11.3", "Микас 11 E2", "Микас 11 E3 MT / ET",
            "Микас 11 CR", "Микас 12", "Микас 12.3", "M74.9 CAN"
        ))
        addMany("LADA / ВАЗ", DiagnosticSystem.ABS, listOf(
            "BOSCH 5.3 (Niva)", "BOSCH 8.0/8.1", "BOSCH 9.0", "BOSCH 9.0/9.1 CAN",
            "BOSCH 9 CAN (Vesta / Largus 2 / XRAY)"
        ))
        addMany("ГАЗ", DiagnosticSystem.ABS, listOf("BOSCH 8.1", "BOSCH 9.0"))
        addMany("УАЗ", DiagnosticSystem.ABS, listOf("BOSCH 8.0", "BOSCH 9.0", "BOSCH 9.0 CAN"))
        addMany("LADA / ВАЗ", DiagnosticSystem.AIRBAG, listOf(
            "Autoliv ACU3", "Takata (Granta / Kalina 2 / Priora 2)", "Takata (Vesta)",
            "XRAY SRS", "Largus SRS", "Largus 2 SRS"
        ))
        addMany("УАЗ", DiagnosticSystem.AIRBAG, listOf("Takata SRS"))
        addMany("LADA / ВАЗ", DiagnosticSystem.TRANSMISSION, listOf("AMT ZF", "Jatco AY-K3"))
        addMany("LADA / ВАЗ", DiagnosticSystem.STEERING, listOf(
            "ЭУР КЭМЗ (Кизляр)", "ЭУР Автоэлектроника (Калуга)", "ЭУР СЕВЕР / ДААЗ",
            "ЭУР Авиаагрегат (Махачкала)", "ЭУР Авиаагрегат", "ЭМУР Mando",
            "EPS Vesta", "EPS XRAY"
        ))
        addMany("LADA / ВАЗ", DiagnosticSystem.CLIMATE, listOf(
            "Отопитель / климат (2110, Kalina)", "Отопитель (Priora)", "Климат Panasonic (Priora)",
            "Климат VIS / Halla (Priora)", "Климат VISTEON Lux", "Климат VISTEON SUPERLux",
            "Климат-контроль Vesta"
        ))
        addMany("УАЗ", DiagnosticSystem.CLIMATE, listOf("Климат УАЗ (до 2016)"))
        addMany("LADA / ВАЗ", DiagnosticSystem.BODY, listOf(
            "Электропакет Priora", "Электропакет Kalina Норма", "Электропакет Granta / Priora CAN"
        ))
        // Reference-only system groups. They do not imply fitted hardware or supported diagnostics.
        val unconfirmed = AdapterRequirement.NOT_CONFIRMED
        val note = "Справочная группа. Наличие блока и его диагностика зависят от модели, года и комплектации. Протокол, адресация и команды не подтверждены; подключение и запросы не выполняются."
        addMany("Москвич", DiagnosticSystem.ENGINE, listOf("ЭБУ двигателя / силового агрегата"), unconfirmed, note)
        addMany("Москвич", DiagnosticSystem.TRANSMISSION, listOf("TCU / блок трансмиссии"), unconfirmed, note)
        addMany("Москвич", DiagnosticSystem.STABILITY, listOf("ABS / ESC"), unconfirmed, note)
        addMany("Москвич", DiagnosticSystem.AIRBAG, listOf("SRS / блок подушек безопасности"), unconfirmed, note)
        addMany("Москвич", DiagnosticSystem.BODY, listOf("BCM / кузовная электроника"), unconfirmed, note)
        addMany("Москвич", DiagnosticSystem.STEERING, listOf("EPS / электроусилитель руля"), unconfirmed, note)
        addMany("Москвич", DiagnosticSystem.CLIMATE, listOf("Климатическая установка"), unconfirmed, note)

        addMany("Аурус", DiagnosticSystem.ENGINE, listOf("ЭБУ двигателя / гибридной силовой установки"), unconfirmed, note)
        addMany("Аурус", DiagnosticSystem.TRANSMISSION, listOf("TCU / блок трансмиссии"), unconfirmed, note)
        addMany("Аурус", DiagnosticSystem.STABILITY, listOf("ABS / ESC"), unconfirmed, note)
        addMany("Аурус", DiagnosticSystem.AIRBAG, listOf("SRS / блок подушек безопасности"), unconfirmed, note)
        addMany("Аурус", DiagnosticSystem.BODY, listOf("BCM / центральная электроника"), unconfirmed, note)
        addMany("Аурус", DiagnosticSystem.STEERING, listOf("EPS / рулевое управление"), unconfirmed, note)
        addMany("Аурус", DiagnosticSystem.CLIMATE, listOf("Климатическая установка"), unconfirmed, note)

        addMany("Evolute", DiagnosticSystem.VEHICLE_CONTROL, listOf("VCU / контроллер автомобиля"), unconfirmed, note)
        addMany("Evolute", DiagnosticSystem.BATTERY, listOf("BMS / высоковольтная батарея"), unconfirmed, note)
        addMany("Evolute", DiagnosticSystem.INVERTER, listOf("Инвертор тягового электродвигателя"), unconfirmed, note)
        addMany("Evolute", DiagnosticSystem.CHARGER, listOf("OBC / бортовое зарядное устройство"), unconfirmed, note)
        addMany("Evolute", DiagnosticSystem.DC_DC, listOf("Преобразователь DC-DC"), unconfirmed, note)
        addMany("Evolute", DiagnosticSystem.STABILITY, listOf("ABS / ESC"), unconfirmed, note)
        addMany("Evolute", DiagnosticSystem.AIRBAG, listOf("SRS / блок подушек безопасности"), unconfirmed, note)
        addMany("Evolute", DiagnosticSystem.STEERING, listOf("EPS / электроусилитель руля"), unconfirmed, note)
        addMany("Evolute", DiagnosticSystem.THERMAL, listOf("Термоменеджмент / климат"), unconfirmed, note)

        addMany("Sollers", DiagnosticSystem.ENGINE, listOf("ЭБУ двигателя"), unconfirmed, note)
        addMany("Sollers", DiagnosticSystem.TRANSMISSION, listOf("TCU / блок трансмиссии"), unconfirmed, note)
        addMany("Sollers", DiagnosticSystem.STABILITY, listOf("ABS / ESC"), unconfirmed, note)
        addMany("Sollers", DiagnosticSystem.AIRBAG, listOf("SRS / блок подушек безопасности"), unconfirmed, note)
        addMany("Sollers", DiagnosticSystem.BODY, listOf("BCM / кузовная электроника"), unconfirmed, note)
        addMany("Sollers", DiagnosticSystem.STEERING, listOf("EPS / электроусилитель руля"), unconfirmed, note)
        addMany("Sollers", DiagnosticSystem.CLIMATE, listOf("Климатическая установка"), unconfirmed, note)
        // The official catalogue notes these limitations; keep them explicit in the data.
        val klineOnly = setOf("СОАТЭ (ГАЗ)", "Микас 5.4 (ГАЗ)", "Микас 5.4 К3 (карбюратор)",
            "Микас 7.1 / VS 5.6", "Микас 7.1 К3 (карбюратор)", "Микас 7.2 (УАЗ)")
        for (index in indices) {
            val entry = this[index]
            if (entry.controller in klineOnly) this[index] = entry.copy(
                adapter = AdapterRequirement.KLINE_ONLY,
                note = "Подключение к этому блоку заявлено только через USB K-Line."
            )
            if (entry.controller == "Микас 10.3/11.3" || entry.controller == "Микас 10.3/11.3+") {
                this[index] = entry.copy(note = "Дополнительные параметры пропусков воспламенения требуют USB K-Line.")
            }
            if (entry.controller == "Микас 11 E3 MT / ET" || entry.controller == "Микас 12") {
                this[index] = entry.copy(
                    adapter = AdapterRequirement.KLINE_LONG_REQUEST,
                    note = "Защищённый режим и длинные запросы могут быть недоступны через ELM327."
                )
            }
        }
    }

    fun modelsFor(make: String): List<String> = makes.firstOrNull { it.name == make }?.models.orEmpty()
    fun controllersFor(make: String): List<EcuCatalogEntry> = ecuEntries.filter { it.make == make }
    fun systemsFor(make: String): List<DiagnosticSystem> = controllersFor(make).map { it.system }.distinct()
}
