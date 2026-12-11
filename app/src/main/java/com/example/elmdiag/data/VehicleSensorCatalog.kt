package com.example.elmdiag.data

/**
 * Cross-vehicle sensor dictionary. Definitions describe what a system may expose;
 * they are not proof that a sensor is fitted or readable on a particular vehicle.
 */
enum class SensorAccess {
    /** Standardized SAE J1979 Mode 01 PID; still requires a positive ECU support bitmap. */
    STANDARD_OBD,
    /** Manufacturer ECU data (UDS/KWP/K-Line or gateway-specific definition required). */
    OEM_DIAGNOSTIC,
    /** Requires a suitable non-ELM interface or a dedicated physical sensor interface. */
    SPECIALIZED_ADAPTER
}

enum class SensorValueKind {
    TEMPERATURE, PRESSURE, SPEED, VOLTAGE, CURRENT, STATE, POSITION,
    TORQUE, FLOW, COUNT, DISTANCE, RATIO, CONCENTRATION, RESISTANCE
}

data class VehicleSensorDefinition(
    val id: String,
    val system: EcuSystemFamily,
    val name: String,
    val unit: String,
    val kind: SensorValueKind,
    val access: SensorAccess,
    val description: String,
    val standardPid: String? = null
)

/**
 * Broad sensor dictionary for passenger ICE, diesel, hybrid, EV, commercial and motorcycle
 * platforms. OEM entries intentionally have no invented PID/DID or scaling.
 */
object VehicleSensorCatalog {
    val sensors: List<VehicleSensorDefinition> = listOf(
        // Engine / emissions — standardized signals available on supported ECUs.
        VehicleSensorDefinition("engine.rpm", EcuSystemFamily.ENGINE, "Обороты двигателя", "rpm", SensorValueKind.SPEED, SensorAccess.STANDARD_OBD, "Частота вращения коленчатого вала.", "0C"),
        VehicleSensorDefinition("engine.coolant_temp", EcuSystemFamily.ENGINE, "Температура охлаждающей жидкости", "°C", SensorValueKind.TEMPERATURE, SensorAccess.STANDARD_OBD, "Температура ОЖ двигателя внутреннего сгорания.", "05"),
        VehicleSensorDefinition("engine.intake_temp", EcuSystemFamily.ENGINE, "Температура воздуха на впуске", "°C", SensorValueKind.TEMPERATURE, SensorAccess.STANDARD_OBD, "Температура воздуха во впускном тракте.", "0F"),
        VehicleSensorDefinition("engine.maf", EcuSystemFamily.ENGINE, "Массовый расход воздуха", "g/s", SensorValueKind.FLOW, SensorAccess.STANDARD_OBD, "Расход воздуха по MAF.", "10"),
        VehicleSensorDefinition("engine.map", EcuSystemFamily.ENGINE, "Давление во впускном коллекторе", "kPa", SensorValueKind.PRESSURE, SensorAccess.STANDARD_OBD, "Абсолютное давление MAP.", "0B"),
        VehicleSensorDefinition("engine.throttle", EcuSystemFamily.ENGINE, "Положение дросселя", "%", SensorValueKind.POSITION, SensorAccess.STANDARD_OBD, "Абсолютное положение дроссельной заслонки.", "11"),
        VehicleSensorDefinition("engine.fuel_trim", EcuSystemFamily.ENGINE, "Топливные коррекции STFT/LTFT", "%", SensorValueKind.RATIO, SensorAccess.STANDARD_OBD, "Краткосрочная и долгосрочная коррекции смеси.", "06"),
        VehicleSensorDefinition("engine.o2_lambda", EcuSystemFamily.ENGINE, "Лямбда / кислородные датчики", "λ", SensorValueKind.RATIO, SensorAccess.STANDARD_OBD, "Параметры кислородных датчиков и состава смеси.", "24"),
        VehicleSensorDefinition("engine.fuel_rail", EcuSystemFamily.ENGINE, "Давление в топливной рампе", "kPa", SensorValueKind.PRESSURE, SensorAccess.STANDARD_OBD, "Давление топливной рампы; PID зависит от типа системы впрыска.", "59"),
        VehicleSensorDefinition("engine.oil_temp", EcuSystemFamily.ENGINE, "Температура моторного масла", "°C", SensorValueKind.TEMPERATURE, SensorAccess.STANDARD_OBD, "Доступно при поддержке PID 5C.", "5C"),
        VehicleSensorDefinition("engine.egts", EcuSystemFamily.ENGINE, "Температура выхлопных газов", "°C", SensorValueKind.TEMPERATURE, SensorAccess.STANDARD_OBD, "EGT по рядам и каналам, если они поддерживаются ЭБУ.", "78"),
        VehicleSensorDefinition("engine.boost", EcuSystemFamily.ENGINE, "Наддув / давление турбокомпрессора", "kPa", SensorValueKind.PRESSURE, SensorAccess.OEM_DIAGNOSTIC, "Давление наддува и управление турбиной; формат зависит от ЭБУ."),
        VehicleSensorDefinition("engine.knock", EcuSystemFamily.ENGINE, "Коррекция детонации", "°", SensorValueKind.RATIO, SensorAccess.OEM_DIAGNOSTIC, "Угол коррекции зажигания по детонации, обычно OEM-параметр."),
        VehicleSensorDefinition("engine.misfire", EcuSystemFamily.ENGINE, "Счётчики пропусков воспламенения", "count", SensorValueKind.COUNT, SensorAccess.OEM_DIAGNOSTIC, "Счётчики по цилиндрам, если ЭБУ предоставляет их."),
        VehicleSensorDefinition("engine.injector", EcuSystemFamily.ENGINE, "Время / коррекция впрыска", "ms", SensorValueKind.FLOW, SensorAccess.OEM_DIAGNOSTIC, "Длительность импульса и коррекции форсунок; дизельные и бензиновые ЭБУ отличаются."),

        // Transmission.
        VehicleSensorDefinition("transmission.oil_temp", EcuSystemFamily.TRANSMISSION, "Температура масла трансмиссии", "°C", SensorValueKind.TEMPERATURE, SensorAccess.OEM_DIAGNOSTIC, "Температура ATF/CVT/DSG/DCT из TCM."),
        VehicleSensorDefinition("transmission.input_speed", EcuSystemFamily.TRANSMISSION, "Скорость входного вала", "rpm", SensorValueKind.SPEED, SensorAccess.OEM_DIAGNOSTIC, "Частота вращения турбины/входного вала коробки."),
        VehicleSensorDefinition("transmission.output_speed", EcuSystemFamily.TRANSMISSION, "Скорость выходного вала", "rpm", SensorValueKind.SPEED, SensorAccess.OEM_DIAGNOSTIC, "Частота вращения выходного вала TCM."),
        VehicleSensorDefinition("transmission.gear", EcuSystemFamily.TRANSMISSION, "Фактическая передача", "", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Текущая передача и выбранный режим."),
        VehicleSensorDefinition("transmission.clutch", EcuSystemFamily.TRANSMISSION, "Температура / износ сцепления", "°C / %", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Параметры сцеплений роботизированных и двухсцепленчатых коробок."),

        // Chassis, brakes, restraints and steering.
        VehicleSensorDefinition("abs.wheel_speeds", EcuSystemFamily.ABS_ESC, "Скорости четырёх колёс", "km/h", SensorValueKind.SPEED, SensorAccess.OEM_DIAGNOSTIC, "Отдельные скорости колёс из ABS/ESC."),
        VehicleSensorDefinition("abs.brake_pressure", EcuSystemFamily.ABS_ESC, "Давление в тормозном контуре", "bar", SensorValueKind.PRESSURE, SensorAccess.OEM_DIAGNOSTIC, "Датчик давления тормозной системы, если установлен."),
        VehicleSensorDefinition("abs.yaw_rate", EcuSystemFamily.ABS_ESC, "Угловая скорость рыскания", "°/s", SensorValueKind.SPEED, SensorAccess.OEM_DIAGNOSTIC, "Данные датчика yaw-rate и поперечного ускорения."),
        VehicleSensorDefinition("srs.occupancy", EcuSystemFamily.SRS, "Занятость пассажирского сиденья", "", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Статус классификации пассажира, если блок его предоставляет."),
        VehicleSensorDefinition("srs.belt_status", EcuSystemFamily.SRS, "Статус ремней безопасности", "", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Состояние замков ремней и цепей преднатяжителей."),
        VehicleSensorDefinition("steering.angle", EcuSystemFamily.STEERING, "Угол поворота рулевого колеса", "°", SensorValueKind.POSITION, SensorAccess.OEM_DIAGNOSTIC, "Угол и скорость вращения рулевого колеса."),
        VehicleSensorDefinition("steering.torque", EcuSystemFamily.STEERING, "Момент на руле", "Nm", SensorValueKind.TORQUE, SensorAccess.OEM_DIAGNOSTIC, "Сигнал датчика момента и запрос усилителя."),
        VehicleSensorDefinition("steering.motor_current", EcuSystemFamily.STEERING, "Ток электродвигателя ЭУР", "A", SensorValueKind.CURRENT, SensorAccess.OEM_DIAGNOSTIC, "Ток и температура электромотора усилителя."),

        // Body, cabin and driver comfort.
        VehicleSensorDefinition("body.door_states", EcuSystemFamily.BODY, "Состояние дверей и замков", "", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Концевики дверей, багажника, капота и статусы замков."),
        VehicleSensorDefinition("body.window_positions", EcuSystemFamily.BODY, "Положение стеклоподъёмников", "%", SensorValueKind.POSITION, SensorAccess.OEM_DIAGNOSTIC, "Положение стёкол, если BCM передаёт процент открытия."),
        VehicleSensorDefinition("climate.cabin_temp", EcuSystemFamily.CLIMATE, "Температура салона", "°C", SensorValueKind.TEMPERATURE, SensorAccess.OEM_DIAGNOSTIC, "Датчик температуры салона."),
        VehicleSensorDefinition("climate.evaporator_temp", EcuSystemFamily.CLIMATE, "Температура испарителя кондиционера", "°C", SensorValueKind.TEMPERATURE, SensorAccess.OEM_DIAGNOSTIC, "Температура испарителя и контуров HVAC."),
        VehicleSensorDefinition("climate.refrigerant_pressure", EcuSystemFamily.CLIMATE, "Давление хладагента", "bar", SensorValueKind.PRESSURE, SensorAccess.OEM_DIAGNOSTIC, "Датчик давления климатической системы."),
        VehicleSensorDefinition("climate.blower_speed", EcuSystemFamily.CLIMATE, "Обороты вентилятора отопителя", "rpm", SensorValueKind.SPEED, SensorAccess.OEM_DIAGNOSTIC, "Скорость вентилятора и положения заслонок."),

        // Network, cluster, parking, TPMS, ADAS and security.
        VehicleSensorDefinition("gateway.bus_voltage", EcuSystemFamily.GATEWAY, "Напряжение питания сети", "V", SensorValueKind.VOLTAGE, SensorAccess.OEM_DIAGNOSTIC, "Сетевое напряжение и состояние доступности шин."),
        VehicleSensorDefinition("cluster.odometer", EcuSystemFamily.INSTRUMENTS, "Пробег панели приборов", "km", SensorValueKind.DISTANCE, SensorAccess.STANDARD_OBD, "Одометр, если поддерживается Mode 01 PID A6.", "A6"),
        VehicleSensorDefinition("parking.epb_state", EcuSystemFamily.PARKING, "Состояние электронного стояночного тормоза", "", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Статус EPB и приводов."),
        VehicleSensorDefinition("tpms.pressure", EcuSystemFamily.TPMS, "Давление в шинах", "kPa", SensorValueKind.PRESSURE, SensorAccess.OEM_DIAGNOSTIC, "Давление по каждому колесу через TPMS ECU."),
        VehicleSensorDefinition("tpms.temperature", EcuSystemFamily.TPMS, "Температура шин", "°C", SensorValueKind.TEMPERATURE, SensorAccess.OEM_DIAGNOSTIC, "Температура датчиков/шин, если передаётся."),
        VehicleSensorDefinition("adas.radar_distance", EcuSystemFamily.ADAS, "Дистанция до цели радара", "m", SensorValueKind.DISTANCE, SensorAccess.OEM_DIAGNOSTIC, "Цели переднего/заднего радара; значения зависят от поколения ADAS."),
        VehicleSensorDefinition("adas.camera_status", EcuSystemFamily.ADAS, "Статус камеры и калибровки", "", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Состояние камеры, загрязнение, блокировка и калибровка."),
        VehicleSensorDefinition("immobilizer.key_status", EcuSystemFamily.IMMOBILIZER, "Статус авторизации ключа", "", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Только диагностический статус; чтение не означает поддержку программирования ключей."),
        VehicleSensorDefinition("battery12.voltage", EcuSystemFamily.BATTERY_12V, "Напряжение бортовой сети 12 В", "V", SensorValueKind.VOLTAGE, SensorAccess.STANDARD_OBD, "Напряжение, сообщаемое OBD-контроллером.", "42"),
        VehicleSensorDefinition("battery12.current", EcuSystemFamily.BATTERY_12V, "Ток аккумулятора 12 В", "A", SensorValueKind.CURRENT, SensorAccess.OEM_DIAGNOSTIC, "Ток IBS/датчика батареи, если установлен."),

        // Diesel aftertreatment and emissions.
        VehicleSensorDefinition("emissions.dpf_temp", EcuSystemFamily.EMISSIONS, "Температура DPF", "°C", SensorValueKind.TEMPERATURE, SensorAccess.STANDARD_OBD, "Стандартизованный PID 7C, если поддерживается.", "7C"),
        VehicleSensorDefinition("emissions.dpf_pressure", EcuSystemFamily.EMISSIONS, "Перепад давления DPF", "kPa", SensorValueKind.PRESSURE, SensorAccess.OEM_DIAGNOSTIC, "Перепад давления до/после сажевого фильтра."),
        VehicleSensorDefinition("emissions.dpf_soot", EcuSystemFamily.EMISSIONS, "Расчётная масса сажи DPF", "g", SensorValueKind.FLOW, SensorAccess.OEM_DIAGNOSTIC, "Расчётная сажа и зольность фильтра."),
        VehicleSensorDefinition("emissions.nox", EcuSystemFamily.EMISSIONS, "Концентрация NOx", "ppm", SensorValueKind.CONCENTRATION, SensorAccess.OEM_DIAGNOSTIC, "Показания NOx до/после SCR."),
        VehicleSensorDefinition("emissions.def_level", EcuSystemFamily.EMISSIONS, "Уровень AdBlue / DEF", "%", SensorValueKind.POSITION, SensorAccess.OEM_DIAGNOSTIC, "Уровень реагента и статусы SCR."),

        // Hybrid and battery-electric vehicle systems.
        VehicleSensorDefinition("hybrid.soc", EcuSystemFamily.HYBRID, "Параметры гибридной батареи", "%", SensorValueKind.RATIO, SensorAccess.OEM_DIAGNOSTIC, "SOC, мощность и состояние гибридной системы; стандартизованный PID 5B не гарантирует SOC."),
        VehicleSensorDefinition("hv_battery.pack_voltage", EcuSystemFamily.HIGH_VOLTAGE_BATTERY, "Напряжение HV-батареи", "V", SensorValueKind.VOLTAGE, SensorAccess.OEM_DIAGNOSTIC, "Напряжение высоковольтного пакета."),
        VehicleSensorDefinition("hv_battery.pack_current", EcuSystemFamily.HIGH_VOLTAGE_BATTERY, "Ток HV-батареи", "A", SensorValueKind.CURRENT, SensorAccess.OEM_DIAGNOSTIC, "Ток заряда/разряда батареи."),
        VehicleSensorDefinition("hv_battery.cell_voltage", EcuSystemFamily.HIGH_VOLTAGE_BATTERY, "Напряжение ячеек HV-батареи", "V", SensorValueKind.VOLTAGE, SensorAccess.OEM_DIAGNOSTIC, "Напряжения отдельных ячеек/групп и разброс между ними."),
        VehicleSensorDefinition("hv_battery.cell_temp", EcuSystemFamily.HIGH_VOLTAGE_BATTERY, "Температуры HV-батареи", "°C", SensorValueKind.TEMPERATURE, SensorAccess.OEM_DIAGNOSTIC, "Температурные датчики модулей и ячеек."),
        VehicleSensorDefinition("hv_battery.isolation", EcuSystemFamily.HIGH_VOLTAGE_BATTERY, "Сопротивление изоляции HV", "kΩ", SensorValueKind.RESISTANCE, SensorAccess.OEM_DIAGNOSTIC, "Контроль изоляции высоковольтной цепи; не заменяет проверку безопасности."),
        VehicleSensorDefinition("inverter.motor_speed", EcuSystemFamily.INVERTER_MOTOR, "Обороты тягового электродвигателя", "rpm", SensorValueKind.SPEED, SensorAccess.OEM_DIAGNOSTIC, "Скорость ротора и режим инвертора."),
        VehicleSensorDefinition("inverter.motor_torque", EcuSystemFamily.INVERTER_MOTOR, "Момент тягового электродвигателя", "Nm", SensorValueKind.TORQUE, SensorAccess.OEM_DIAGNOSTIC, "Запрошенный и фактический момент электромотора."),
        VehicleSensorDefinition("inverter.temperature", EcuSystemFamily.INVERTER_MOTOR, "Температура инвертора", "°C", SensorValueKind.TEMPERATURE, SensorAccess.OEM_DIAGNOSTIC, "Температура силовых ключей и охлаждающей плиты."),
        VehicleSensorDefinition("charging.ac_power", EcuSystemFamily.CHARGING, "Мощность AC-зарядки", "kW", SensorValueKind.FLOW, SensorAccess.OEM_DIAGNOSTIC, "Мощность и ток бортового зарядного устройства."),
        VehicleSensorDefinition("charging.dc_voltage", EcuSystemFamily.CHARGING, "Напряжение DC-зарядки", "V", SensorValueKind.VOLTAGE, SensorAccess.OEM_DIAGNOSTIC, "Напряжение/ток DC fast charge и статус разъёма."),
        VehicleSensorDefinition("thermal.coolant_temp", EcuSystemFamily.THERMAL, "Температуры контуров охлаждения", "°C", SensorValueKind.TEMPERATURE, SensorAccess.OEM_DIAGNOSTIC, "Контуры батареи, инвертора, двигателя и теплового насоса."),

        // Infotainment, trailer, heavy-duty and motorcycle.
        VehicleSensorDefinition("infotainment.module_state", EcuSystemFamily.INFOTAINMENT, "Состояние мультимедиа и телематики", "", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Статус головного устройства, GPS/телематики и сетевых соединений."),
        VehicleSensorDefinition("trailer.connection", EcuSystemFamily.TRAILER, "Подключение прицепа", "", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Статус разъёма, освещения и модуля прицепа."),
        VehicleSensorDefinition("heavy_duty.engine_load", EcuSystemFamily.HEAVY_DUTY, "Параметры двигателя по J1939", "%", SensorValueKind.RATIO, SensorAccess.SPECIALIZED_ADAPTER, "SPN/PGN двигателя, EBS и трансмиссии через совместимый тяжёлый VCI."),
        VehicleSensorDefinition("motorcycle.engine_temp", EcuSystemFamily.MOTORCYCLE, "Температура двигателя мотоцикла", "°C", SensorValueKind.TEMPERATURE, SensorAccess.OEM_DIAGNOSTIC, "Параметры мотоциклетного ECU; протокол и адаптер зависят от марки."),
        VehicleSensorDefinition("door.lock_state", EcuSystemFamily.DOOR, "Состояние дверных замков", "", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Статус защёлок и центрального замка по каждой двери."),
        VehicleSensorDefinition("seat.position", EcuSystemFamily.SEAT, "Положение электросиденья", "%", SensorValueKind.POSITION, SensorAccess.OEM_DIAGNOSTIC, "Положения продольной регулировки, высоты и наклона."),
        VehicleSensorDefinition("seat.heating", EcuSystemFamily.SEAT, "Статус подогрева сидений", "", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Состояние нагревательных элементов и вентиляции."),
        VehicleSensorDefinition("lighting.headlamp_level", EcuSystemFamily.LIGHTING, "Положение корректора фар", "%", SensorValueKind.POSITION, SensorAccess.OEM_DIAGNOSTIC, "Уровень и адаптивное положение головного света."),
        VehicleSensorDefinition("wiper.rain_sensor", EcuSystemFamily.WIPER, "Состояние датчика дождя", "", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Сигнал датчика дождя и автоматического режима дворников."),
        VehicleSensorDefinition("park_assist.distance", EcuSystemFamily.PARK_ASSIST, "Дистанция парковочного датчика", "cm", SensorValueKind.DISTANCE, SensorAccess.OEM_DIAGNOSTIC, "Расстояние от ультразвуковых датчиков до препятствий."),
        VehicleSensorDefinition("camera.calibration", EcuSystemFamily.CAMERA, "Состояние калибровки камер", "", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Статус камер и калибровки кругового обзора."),
        VehicleSensorDefinition("radar.target_distance", EcuSystemFamily.RADAR, "Дистанция до радарной цели", "m", SensorValueKind.DISTANCE, SensorAccess.OEM_DIAGNOSTIC, "Цели переднего/заднего радара и слепых зон."),
        VehicleSensorDefinition("audio.amplifier_temp", EcuSystemFamily.AUDIO, "Температура аудиоусилителя", "°C", SensorValueKind.TEMPERATURE, SensorAccess.OEM_DIAGNOSTIC, "Температура и состояние штатного усилителя."),
        VehicleSensorDefinition("telematics.gps_fix", EcuSystemFamily.TELEMATICS, "Статус GPS-приёма", "", SensorValueKind.STATE, SensorAccess.OEM_DIAGNOSTIC, "Состояние GPS/GNSS, модема и eCall."),
        VehicleSensorDefinition("tachograph.vehicle_speed", EcuSystemFamily.TACHOGRAPH, "Скорость по тахографу", "km/h", SensorValueKind.SPEED, SensorAccess.SPECIALIZED_ADAPTER, "Данные тахографа через разрешённый специализированный интерфейс."),
        VehicleSensorDefinition("retarder.torque", EcuSystemFamily.RETARDER, "Тормозной момент ретардера", "Nm", SensorValueKind.TORQUE, SensorAccess.SPECIALIZED_ADAPTER, "Запрошенный и фактический момент замедлителя по J1939."),
        VehicleSensorDefinition("pto.state", EcuSystemFamily.PTO, "Состояние отбора мощности", "", SensorValueKind.STATE, SensorAccess.SPECIALIZED_ADAPTER, "Состояние PTO и параметров спецнадстройки по J1939.")
    )

    fun forSystem(system: EcuSystemFamily): List<VehicleSensorDefinition> =
        sensors.filter { it.system == system }

    fun forVehicle(vehicle: VehicleProfile): List<VehicleSensorDefinition> {
        val candidateSystems = EcuSystemCatalog.candidatesFor(vehicle).map { it.family }.toSet()
        return sensors.filter { it.system in candidateSystems }
    }

    fun find(id: String): VehicleSensorDefinition? = sensors.firstOrNull { it.id == id }
}
