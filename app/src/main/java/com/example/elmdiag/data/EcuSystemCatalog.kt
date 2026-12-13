package com.example.elmdiag.data

/**
 * Vehicle-system taxonomy used to build a truthful per-vehicle inspection checklist.
 *
 * A candidate is not proof that the ECU is installed, reachable or supported. Only a
 * successful scan with a recorded ECU identity may move a system into the detected inventory.
 */
enum class EcuSystemFamily(
    val title: String,
    val description: String,
    val typicalProtocols: String
) {
    ENGINE("Двигатель / ECM", "Бензиновый, дизельный или газовый контроллер двигателя.", "OBD-II, K-Line, CAN / UDS"),
    TRANSMISSION("Трансмиссия / TCM", "АКПП, МКПП с электронным управлением, DCT/DSG, CVT.", "CAN / UDS, KWP"),
    ABS_ESC("ABS / ESC / ESP", "Антиблокировочная система и курсовая устойчивость.", "CAN / UDS, K-Line"),
    SRS("SRS / Airbag", "Подушки безопасности, преднатяжители, датчики удара.", "CAN / UDS, K-Line"),
    BODY("BCM / кузовная электроника", "Центральный кузовной модуль, двери, свет, замки.", "CAN / UDS, LIN через gateway"),
    STEERING("EPS / рулевое управление", "Электроусилитель, датчик угла руля, задняя управляемая ось.", "CAN / UDS"),
    CLIMATE("HVAC / климат", "Климат-контроль, отопитель, компрессор и заслонки.", "CAN / UDS, K-Line"),
    GATEWAY("Gateway / сеть автомобиля", "Шлюз CAN/Ethernet и распределение диагностических сообщений.", "CAN, DoIP"),
    INSTRUMENTS("Панель приборов / HUD", "Комбинация приборов, дисплей и проекционный экран.", "CAN / UDS"),
    PARKING("EPB / парковочные системы", "Электронный стояночный тормоз и парковочные ассистенты.", "CAN / UDS"),
    TPMS("TPMS / давление шин", "Контроль давления и температуры шин.", "CAN / UDS, RF через отдельный приёмник"),
    ADAS("ADAS / ассистенты водителя", "Камеры, радары, удержание полосы и адаптивный круиз.", "CAN / UDS, DoIP"),
    IMMOBILIZER("Иммобилайзер / доступ", "Ключи, бесключевой доступ и блокировка запуска.", "CAN / UDS"),
    BATTERY_12V("АКБ / энергоменеджмент 12 В", "Датчик батареи, IBS и управление зарядом.", "CAN / UDS, LIN"),
    EMISSIONS("Экология / DPF / SCR", "Сажевый фильтр, EGR, NOx и SCR/AdBlue на соответствующих ДВС.", "OBD-II, CAN / UDS"),
    HYBRID("Гибридная система / HCU", "Гибридный контроллер и управление потоками энергии.", "CAN / UDS"),
    HIGH_VOLTAGE_BATTERY("Высоковольтная батарея / BMS", "Контроль ячеек, температур, изоляции и контакторов.", "CAN / UDS, OEM"),
    INVERTER_MOTOR("Инвертор / электропривод", "Инвертор, тяговый электродвигатель и силовая электроника.", "CAN / UDS, OEM"),
    CHARGING("Зарядка / OBC / DC-DC", "Бортовое зарядное устройство и преобразователь DC-DC.", "CAN / UDS, OEM"),
    THERMAL("Термоменеджмент", "Насосы, контуры охлаждения, тепловой насос и батарейный климат.", "CAN / UDS"),
    INFOTAINMENT("Мультимедиа / телематика", "Головное устройство, навигация и телематический модуль.", "CAN / UDS, DoIP"),
    TRAILER("Прицеп / дополнительное оборудование", "Модуль фаркопа, прицепа и кузовного оборудования.", "CAN / UDS, J1939"),
    HEAVY_DUTY("Коммерческие системы", "EBS, ретардер, кузовной контроллер и вспомогательные модули.", "J1939 / J1708, RP1210"),
    MOTORCYCLE("Мотоциклетные системы", "Двигатель, ABS, приборы и электронные ассистенты мотоцикла.", "OEM CAN / K-Line"),
    DOOR("Дверные модули", "Отдельные блоки дверей, замков, стёкол и зеркал.", "CAN / LIN через gateway"),
    SEAT("Сиденья / память", "Электроприводы, память положений, подогрев и вентиляция сидений.", "CAN / LIN"),
    LIGHTING("Освещение / адаптивный свет", "Модули фар, LED/Matrix, корректор и адаптивное освещение.", "CAN / LIN, OEM"),
    WIPER("Стеклоочистители / датчики дождя", "Дворники, датчики дождя и света, обогрев стекла.", "LIN / CAN через BCM"),
    PARK_ASSIST("Парковочный ассистент", "Ультразвуковые датчики, автоматическая парковка и блок помощи при манёврах.", "CAN / UDS"),
    CAMERA("Камеры кругового обзора", "Передняя, задняя и боковые камеры, блок кругового обзора.", "CAN / UDS, DoIP"),
    RADAR("Радарные модули", "Передние и задние радары, слепые зоны и адаптивный круиз.", "CAN / UDS, DoIP"),
    AUDIO("Аудиосистема / усилитель", "Аудиоусилитель, динамики, микрофоны и акустические зоны.", "CAN / MOST, OEM"),
    TELEMATICS("Телематический блок / eCall", "Модем, GPS, SOS/eCall и связь с облачными сервисами.", "CAN / UDS, DoIP"),
    TACHOGRAPH("Тахограф / регистратор", "Цифровой тахограф и сопряжённые системы коммерческого транспорта.", "Специализированный интерфейс"),
    RETARDER("Ретардер / торможение двигателя", "Гидродинамический или электромагнитный замедлитель коммерческого транспорта.", "J1939 / J1708, VCI"),
    PTO("Коробка отбора мощности / надстройка", "PTO, кузовная надстройка, гидравлика и спецоборудование.", "J1939 / OEM VCI");
    
    /** Typical diagnostic functions; availability must be confirmed for the exact ECU and adapter. */
    fun typicalOperations(): List<String> = when (this) {
        ENGINE -> listOf(
            "Ошибки и текущие параметры двигателя",
            "Тесты вентилятора, бензонасоса, реле кондиционера и клапана адсорбера — если поддерживаются ЭБУ",
            "Баланс цилиндров / отключение форсунок или катушек — только при штатной поддержке",
            "Сброс адаптаций и инициализация дросселя — по заводской процедуре"
        )
        TRANSMISSION -> listOf("Ошибки и температура масла АКПП/вариатора", "Параметры и адаптация АМТ/робота, включая точку схватывания — при поддержке")
        ABS_ESC -> listOf("Ошибки ABS/ESP", "Параметры датчиков скорости колёс и угла руля", "Сервисные тесты — только по подтверждённой процедуре")
        SRS -> listOf("Ошибки подушек и преднатяжителей", "Идентификация блока и доступные параметры; не выполнять тесты срабатывания")
        BODY -> listOf("Ошибки блока комфорта/ЦБКЭ", "Статусы дверей, концевиков, света и замков", "Тесты стеклоподъёмников и центрального замка — при поддержке")
        STEERING -> listOf("Ошибки ЭУР", "Параметры датчиков и тока усилителя", "Калибровка нулевого положения — только по заводской процедуре")
        CLIMATE -> listOf("Ошибки климатической системы/отопителя", "Температурные датчики и положения заслонок", "Тесты исполнительных механизмов — при поддержке")
        IMMOBILIZER -> listOf("Ошибки связи иммобилайзера с ЭБУ", "Статус авторизации ключа — если доступен; программирование ключей не входит в универсальные функции")
        else -> listOf("Идентификация блока, ошибки и параметры — если поддерживаются протоколом автомобиля")
    }
}

data class EcuSystemCandidate(
    val family: EcuSystemFamily,
    val reason: String,
    val verified: Boolean = false
)

object EcuSystemCatalog {
    private val commonFamilies = listOf(
        EcuSystemFamily.ENGINE,
        EcuSystemFamily.TRANSMISSION,
        EcuSystemFamily.ABS_ESC,
        EcuSystemFamily.SRS,
        EcuSystemFamily.BODY,
        EcuSystemFamily.STEERING,
        EcuSystemFamily.CLIMATE,
        EcuSystemFamily.GATEWAY,
        EcuSystemFamily.INSTRUMENTS,
        EcuSystemFamily.PARKING,
        EcuSystemFamily.TPMS,
        EcuSystemFamily.ADAS,
        EcuSystemFamily.IMMOBILIZER,
        EcuSystemFamily.BATTERY_12V,
        EcuSystemFamily.EMISSIONS,
        EcuSystemFamily.INFOTAINMENT,
        EcuSystemFamily.DOOR,
        EcuSystemFamily.SEAT,
        EcuSystemFamily.LIGHTING,
        EcuSystemFamily.WIPER,
        EcuSystemFamily.PARK_ASSIST,
        EcuSystemFamily.CAMERA,
        EcuSystemFamily.RADAR,
        EcuSystemFamily.AUDIO,
        EcuSystemFamily.TELEMATICS
    )

    private val commercialMakeTokens = listOf(
        "truck", "trucks", "fuso", "iveco", "scania", "daf", "man", "ashok leyland",
        "foton", "jmc", "gaz", "газ", "уаз", "volvo trucks", "renault trucks"
    )
    // Commercial van/truck model names are not globally unique. Scope them to
    // manufacturers so a passenger-car model called "Daily" or "Master" is not
    // enough evidence to suggest heavy-duty systems.
    private val makeScopedCommercialModels = mapOf(
        "ford" to listOf("transit"),
        "mercedes-benz" to listOf("sprinter"),
        "iveco" to listOf("daily", "eurocargo", "s-way", "t-way"),
        "fiat" to listOf("ducato"),
        "renault" to listOf("master"),
        "gaz" to listOf("gazelle", "газель", "sadko", "валдай", "valday"),
        "fuso" to listOf("canter"),
        "mitsubishi fuso" to listOf("canter"),
        "man" to listOf("tge", "tgl", "tgm", "tgx", "tgs"),
        "volvo trucks" to listOf("fh", "fm", "fmх", "fmx", "fl", "fe")
    )
    // Generic powertrain descriptors are safe across makes. Branded system/model
    // names are scoped below to avoid interpreting unrelated trim names as hybrids.
    private val hybridTokens = listOf("hybrid", "phev", "hev", "plug-in")
    private val makeScopedHybridMarkers = mapOf(
        "toyota" to listOf("prius", "prime"),
        "nissan" to listOf("e-power"),
        "honda" to listOf("i-mmd", "i mmd"),
        "byd" to listOf("dm-i", "dm-p", "dmi", "dmp")
    )
    // Unambiguous powertrain descriptors may be matched across manufacturers.
    private val electricTokens = listOf("electric", "bev")

    // Model names that are meaningful EV signals only in the context of their make.
    private val makeScopedElectricModels = mapOf(
        "nissan" to listOf("leaf", "ariya"),
        "kia" to listOf("ev3", "ev4", "ev5", "ev6", "ev9"),
        "hyundai" to listOf("ioniq 5", "ioniq 6"),
        "tesla" to listOf("model 3", "model s", "model x", "model y"),
        "byd" to listOf("seal", "dolphin", "atto 3"),
        "porsche" to listOf("taycan"),
        "audi" to listOf("e-tron"),
        "volkswagen" to listOf("id.3", "id.4", "id.7"),
        "polestar" to listOf("polestar", "2", "3", "4"),
        "rivian" to listOf("r1t", "r1s", "edv"),
        "lucid" to listOf("air", "gravity"),
        "vinfast" to listOf("vf 3", "vf 5", "vf 6", "vf 7", "vf 8", "vf 9")
    )

    private fun containsVehicleTerm(text: String, term: String): Boolean {
        // Match whole words/phrases using Unicode letter and digit boundaries.
        // ASCII-only boundaries incorrectly treat Cyrillic letters as separators
        // (for example, "газ" would match the start of "Газпром").
        val normalizedTerm = term.trim()
        if (normalizedTerm.isEmpty()) return false
        val pattern = "(?<![\\p{L}\\p{N}])" +
            Regex.escape(normalizedTerm) +
            "(?![\\p{L}\\p{N}])"
        return Regex(pattern, RegexOption.IGNORE_CASE).containsMatchIn(text)
    }

    fun candidatesFor(vehicle: VehicleProfile): List<EcuSystemCandidate> {
        val make = vehicle.make.lowercase()
        val model = vehicle.model.lowercase()
        val engine = vehicle.engine.lowercase()
        val identity = "$make $model $engine"
        val result = commonFamilies.map { family ->
            EcuSystemCandidate(family, "Типовой кандидат для проверки на этом автомобиле")
        }.toMutableList()

        val makeScopedHybrid = makeScopedHybridMarkers.entries.any { (knownMake, markers) ->
            containsVehicleTerm(make, knownMake) && markers.any { containsVehicleTerm(identity, it) }
        }
        val isHybrid = hybridTokens.any { containsVehicleTerm(identity, it) } || makeScopedHybrid
        // Avoid matching unrelated engine descriptions such as "электронный впрыск".
        // Only explicit electric-drive terminology may classify a vehicle as a BEV.
        val engineIndicatesElectricDrive = listOf(
            "электродвигатель", "электрический двигатель", "электропривод",
            "electric motor", "electric drive"
        ).any { containsVehicleTerm(engine, it) }
        val makeScopedElectricModel = makeScopedElectricModels.entries.any { (knownMake, models) ->
            containsVehicleTerm(make, knownMake) && models.any { containsVehicleTerm(model, it) }
        }
        val isElectric = !isHybrid && (
            electricTokens.any { containsVehicleTerm(identity, it) } ||
                makeScopedElectricModel || engineIndicatesElectricDrive
        )
        if (isHybrid) {
            result += listOf(EcuSystemFamily.HYBRID, EcuSystemFamily.HIGH_VOLTAGE_BATTERY,
                EcuSystemFamily.INVERTER_MOTOR, EcuSystemFamily.CHARGING, EcuSystemFamily.THERMAL)
                .map { EcuSystemCandidate(it, "В названии/описании автомобиля обнаружен признак гибридной силовой установки") }
        } else if (isElectric) {
            result += listOf(EcuSystemFamily.HIGH_VOLTAGE_BATTERY, EcuSystemFamily.INVERTER_MOTOR,
                EcuSystemFamily.CHARGING, EcuSystemFamily.THERMAL)
                .map { EcuSystemCandidate(it, "В названии/описании автомобиля обнаружен признак электрической силовой установки") }
        }

        val makeScopedCommercialModel = makeScopedCommercialModels.entries.any { (knownMake, models) ->
            containsVehicleTerm(make, knownMake) && models.any { containsVehicleTerm(model, it) }
        }
        if (commercialMakeTokens.any { containsVehicleTerm(make, it) } || makeScopedCommercialModel) {
            result += EcuSystemCandidate(EcuSystemFamily.HEAVY_DUTY,
                "Марка или модель может относиться к коммерческому транспорту; нужен соответствующий VCI")
            result += EcuSystemCandidate(EcuSystemFamily.TRAILER,
                "Дополнительный блок возможен при наличии прицепного/кузовного оборудования")
            result += listOf(EcuSystemFamily.TACHOGRAPH, EcuSystemFamily.RETARDER, EcuSystemFamily.PTO)
                .map { EcuSystemCandidate(it, "Возможен на коммерческой платформе; требуется специализированный VCI") }
        }
        if (listOf("motorcycle", "мотоцикл", "scooter").any { containsVehicleTerm(identity, it) }) {
            result += EcuSystemCandidate(EcuSystemFamily.MOTORCYCLE,
                "Обнаружен признак мототехники; обычный ELM327 может быть несовместим")
        }
        return result.distinctBy { it.family }
    }

    fun allFamilies(): List<EcuSystemFamily> = EcuSystemFamily.entries
}
