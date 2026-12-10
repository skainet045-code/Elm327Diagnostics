package com.example.elmdiag.domain

/**
 * Describes service/coding capabilities without inventing OEM command bytes.
 *
 * A procedure remains unavailable until a verified vehicle/ECU-specific definition,
 * preconditions, execution flow and recovery path have been implemented.
 */
enum class ProcedureKind { CODING, ACTUATOR_TEST, SERVICE_RESET, REGENERATION, SAFETY_DIAGNOSTIC }
enum class ProcedureAvailability { CATALOG_ONLY, VEHICLE_PROFILE_REQUIRED, SAFETY_RESTRICTED }

data class ServiceProcedure(
    val id: String,
    val title: String,
    val system: String,
    val kind: ProcedureKind,
    val availability: ProcedureAvailability,
    val description: String,
    val requirements: String,
    val safetyNote: String
)

object ServiceProcedureCatalog {
    val procedures: List<ServiceProcedure> = listOf(
        ServiceProcedure(
            id = "cluster.gauge_sweep",
            title = "Тест стрелок приборной панели",
            system = "Панель приборов / IPC",
            kind = ProcedureKind.ACTUATOR_TEST,
            availability = ProcedureAvailability.VEHICLE_PROFILE_REQUIRED,
            description = "Штатный тест полного хода стрелок и контрольных индикаторов, если он предусмотрен производителем.",
            requirements = "Точный профиль автомобиля, идентификатор IPC, поддерживаемая процедура и безопасное состояние зажигания.",
            safetyNote = "Не выполнять во время движения. До реализации доступен только просмотр карточки процедуры."
        ),
        ServiceProcedure(
            id = "body.lighting_configuration",
            title = "Настройка световых функций",
            system = "BCM / кузовная электроника",
            kind = ProcedureKind.CODING,
            availability = ProcedureAvailability.VEHICLE_PROFILE_REQUIRED,
            description = "Просмотр поддерживаемых конфигураций дневных ходовых огней, Coming/Leaving Home и других штатных опций.",
            requirements = "Проверенный профиль BCM, исходное кодирование, описание каждого бита/параметра и способ восстановления.",
            safetyNote = "Изменения света могут влиять на безопасность и соответствие местным требованиям. Запись пока заблокирована."
        ),
        ServiceProcedure(
            id = "engine.throttle_adaptation",
            title = "Адаптация дроссельной заслонки",
            system = "ECM / двигатель",
            kind = ProcedureKind.SERVICE_RESET,
            availability = ProcedureAvailability.VEHICLE_PROFILE_REQUIRED,
            description = "Заводская процедура обучения положения дросселя после ремонта или замены узла.",
            requirements = "Подтверждённый тип дросселя и ЭБУ, заводские условия по напряжению, температуре и положению педали.",
            safetyNote = "Неправильная процедура может вызвать нестабильный холостой ход или потерю отклика. Универсальный запуск отключён."
        ),
        ServiceProcedure(
            id = "transmission.cvt_oil_age_reset",
            title = "Сброс счётчика старения масла CVT",
            system = "TCM / вариатор",
            kind = ProcedureKind.SERVICE_RESET,
            availability = ProcedureAvailability.VEHICLE_PROFILE_REQUIRED,
            description = "Сервисный сброс расчётного счётчика деградации жидкости на совместимых трансмиссиях.",
            requirements = "Точный код вариатора и TCM, подтверждение фактической замены жидкости и OEM-процедура.",
            safetyNote = "Не выполнять только ради удаления предупреждения: сброс без обслуживания и неверный счётчик искажают сервисную историю."
        ),
        ServiceProcedure(
            id = "emissions.dpf_regeneration",
            title = "Регенерация сажевого фильтра DPF",
            system = "ECM / система нейтрализации выхлопа",
            kind = ProcedureKind.REGENERATION,
            availability = ProcedureAvailability.SAFETY_RESTRICTED,
            description = "Контроль доступности штатной процедуры регенерации и чтение параметров загрузки фильтра.",
            requirements = "Подтверждённый двигатель и ЭБУ, отсутствие запрещающих DTC, проверенные датчики, топливо и OEM-предусловия.",
            safetyNote = "Регенерация создаёт очень высокую температуру выхлопа и риск пожара. Запуск из универсального приложения не предоставляется."
        ),
        ServiceProcedure(
            id = "safety.belt_status",
            title = "Диагностика ремней и предупреждений",
            system = "SRS / BCM / приборная панель",
            kind = ProcedureKind.SAFETY_DIAGNOSTIC,
            availability = ProcedureAvailability.CATALOG_ONLY,
            description = "Чтение статусов замков ремней, предупреждений и связанных неисправностей, если эти данные доступны.",
            requirements = "Подтверждённый блок SRS/BCM и документированные read-only параметры.",
            safetyNote = "Отключение звуковых предупреждений ремня и обход напоминаний о непристёгнутом ремне не поддерживаются."
        )
    )

    fun find(id: String): ServiceProcedure? = procedures.firstOrNull { it.id == id }
}
