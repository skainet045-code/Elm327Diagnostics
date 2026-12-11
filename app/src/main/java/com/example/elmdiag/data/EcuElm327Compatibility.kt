package com.example.elmdiag.data

/**
 * Describes what an ordinary ELM327 can access without pretending that a generic
 * OBD-II connection is a full-vehicle OEM diagnostic session.
 */
enum class EcuElm327AccessLevel {
    /** Standardized emissions-related OBD-II services, when supported by the vehicle. */
    GENERIC_OBD_II,
    /** Possible only with vehicle-specific addressing, services and a compatible adapter. */
    OEM_ENHANCED,
    /** Requires a different vehicle interface/protocol family or dedicated receiver. */
    SPECIALIZED_INTERFACE,
    /** Access depends on the vehicle gateway, ECU software and manufacturer tooling. */
    VEHICLE_SPECIFIC
}

data class EcuElm327Access(
    val level: EcuElm327AccessLevel,
    val title: String,
    val details: String
)

fun EcuSystemFamily.elm327Access(): EcuElm327Access = when (this) {
    EcuSystemFamily.ENGINE -> EcuElm327Access(
        EcuElm327AccessLevel.GENERIC_OBD_II,
        "Стандартный OBD-II через ELM327",
        "Поддерживаемые ЭБУ двигателя: текущие PID, экологические DTC, readiness, freeze frame и штатные OBD-тесты. Состав зависит от автомобиля."
    )
    EcuSystemFamily.EMISSIONS -> EcuElm327Access(
        EcuElm327AccessLevel.GENERIC_OBD_II,
        "Стандартный OBD-II через ELM327",
        "Доступны только стандартизованные экологические данные и тесты, реально поддерживаемые ЭБУ. DPF/SCR/NOx и расширенные параметры часто требуют OEM-диагностики."
    )
    EcuSystemFamily.HEAVY_DUTY, EcuSystemFamily.TRAILER, EcuSystemFamily.TACHOGRAPH,
    EcuSystemFamily.RETARDER, EcuSystemFamily.PTO -> EcuElm327Access(
        EcuElm327AccessLevel.SPECIALIZED_INTERFACE,
        "Нужен специализированный интерфейс",
        "J1939/J1708 и модули коммерческого транспорта требуют совместимого VCI, корректной разводки и реализации транспортного протокола; обычный ELM327 этого не гарантирует."
    )
    EcuSystemFamily.TPMS -> EcuElm327Access(
        EcuElm327AccessLevel.VEHICLE_SPECIFIC,
        "Отдельный приёмник / OEM-доступ",
        "Датчики шин обычно передают данные по радиоканалу на отдельный приёмник. ELM327 сам по себе не принимает TPMS RF."
    )
    EcuSystemFamily.ADAS, EcuSystemFamily.GATEWAY, EcuSystemFamily.HIGH_VOLTAGE_BATTERY,
    EcuSystemFamily.INVERTER_MOTOR, EcuSystemFamily.CHARGING, EcuSystemFamily.THERMAL,
    EcuSystemFamily.HYBRID, EcuSystemFamily.IMMOBILIZER, EcuSystemFamily.INFOTAINMENT -> EcuElm327Access(
        EcuElm327AccessLevel.VEHICLE_SPECIFIC,
        "Марочная диагностика / gateway",
        "Адресация, UDS-сервисы, авторизация и доступность зависят от марки и модели. Универсальный ELM327 не обеспечивает совместимость."
    )
    else -> EcuElm327Access(
        EcuElm327AccessLevel.OEM_ENHANCED,
        "Возможен только расширенный марочный доступ",
        "Нужны подтверждённые адрес ЭБУ, протокол, команды и поддержка адаптера. Наличие системы в каталоге не означает, что она отвечает через ELM327."
    )
}
