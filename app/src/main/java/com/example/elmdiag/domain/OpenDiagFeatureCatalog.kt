package com.example.elmdiag.domain

/**
 * TORQMAX feature coverage mapped against the functional scope of OpenDiag Mobile and Pro.
 *
 * The catalogue describes application capability, not vehicle compatibility. A feature that
 * needs an ECU profile or adapter is never upgraded to "available" by make/model selection.
 */
enum class OpenDiagFeatureStatus {
    AVAILABLE,
    PROFILE_REQUIRED,
    HARDWARE_REQUIRED,
    NOT_IMPLEMENTED
}

data class OpenDiagFeature(
    val id: String,
    val title: String,
    val system: String,
    val editionLabel: String,
    val status: OpenDiagFeatureStatus,
    val description: String,
    val details: String
)

object OpenDiagFeatureCatalog {
    val features: List<OpenDiagFeature> = listOf(
        OpenDiagFeature(
            "dtc.standard", "Чтение и расшифровка ошибок", "Двигатель / OBD-II", "Mobile + Pro",
            OpenDiagFeatureStatus.AVAILABLE,
            "Сохранённые, ожидающие и постоянные коды неисправностей, классификация и подтверждённая очистка.",
            "В TORQMAX реализованы стандартные OBD-II режимы 03, 04, 07 и 0A. OEM-ошибки дополнительных ЭБУ требуют отдельного профиля."
        ),
        OpenDiagFeature(
            "live.parameters", "Параметры в реальном времени", "Датчики / ECM", "Mobile + Pro",
            OpenDiagFeatureStatus.AVAILABLE,
            "Текущие параметры, пользовательские PID, избранное, группы датчиков и запись измерений.",
            "Показываются только значения, реально полученные и декодированные из ответа ЭБУ."
        ),
        OpenDiagFeature(
            "live.graphs", "Графики и запись параметров", "Осциллограммы / телеметрия", "Mobile + Pro",
            OpenDiagFeatureStatus.AVAILABLE,
            "История измерений, многопараметрические графики, CSV и анализ диагностических сеансов.",
            "Частота обновления зависит от протокола, адаптера и числа одновременно запрашиваемых PID."
        ),
        OpenDiagFeature(
            "freeze.frame", "Стоп-кадр неисправности", "OBD-II / ECM", "Mobile + Pro",
            OpenDiagFeatureStatus.AVAILABLE,
            "Чтение сохранённого снимка параметров, связанного с DTC.",
            "Доступен только если ЭБУ поддерживает Mode 02 и предоставляет соответствующий стоп-кадр."
        ),
        OpenDiagFeature(
            "readiness.tests", "Готовность и бортовые тесты", "Экологические системы", "Mobile + Pro",
            OpenDiagFeatureStatus.AVAILABLE,
            "Мониторы готовности, тесты кислородных датчиков и результаты Mode 06.",
            "Набор и смысл тестов определяются поддержкой конкретного ЭБУ и рынка автомобиля."
        ),
        OpenDiagFeature(
            "ecu.identity", "Паспорт и идентификация ЭБУ", "ECM / TCM / другие блоки", "Mobile + Pro",
            OpenDiagFeatureStatus.AVAILABLE,
            "Чтение доступных VIN, CALID, CVN, номера блока и идентификаторов ПО.",
            "Идентификаторы отображаются только при положительном ответе на соответствующий запрос."
        ),
        OpenDiagFeature(
            "ecu.discovery", "Поиск блоков и систем автомобиля", "ABS / SRS / BCM / TCM / EPS / HVAC", "Pro",
            OpenDiagFeatureStatus.HARDWARE_REQUIRED,
            "Сканирование доступных адресов, инвентаризация отвечающих ЭБУ и чтение их идентификаторов.",
            "Текущий UDS-поиск ограничен стандартными CAN-кандидатами 7E0–7E7. OEM-адреса не угадываются; полный поиск требует совместимого интерфейса и карты адресов."
        ),
        OpenDiagFeature(
            "oem.parameters", "Заводские параметры и расширенные PID", "OEM / конкретный ЭБУ", "Mobile + Pro",
            OpenDiagFeatureStatus.PROFILE_REQUIRED,
            "Параметры KWP2000, UDS DID и фирменные данные блоков.",
            "Нужны точные идентификаторы ЭБУ, адреса, формулы, единицы измерения и проверенные векторы ответов. M74 — один из профилей, не универсальный режим."
        ),
        OpenDiagFeature(
            "actuators", "Исполнительные механизмы", "ECM / ABS / BCM / HVAC / другие", "Pro",
            OpenDiagFeatureStatus.PROFILE_REQUIRED,
            "Управляемые тесты реле, клапанов, вентиляторов, заслонок и других исполнительных элементов.",
            "Универсальная отправка команд отключена. Нужны подтверждённая процедура конкретного ЭБУ, контроль безопасности, таймер и обязательный возврат управления."
        ),
        OpenDiagFeature(
            "adaptations", "Адаптации и обучение", "ECM / TCM / EPS", "Pro",
            OpenDiagFeatureStatus.PROFILE_REQUIRED,
            "Обучение дросселя, сброс адаптивных значений и процедуры после ремонта.",
            "Запуск разрешается только для точного профиля с заводскими условиями и проверенным сценарием восстановления."
        ),
        OpenDiagFeature(
            "service.resets", "Сервисные сбросы и процедуры", "TCM / ABS / DPF / сервис", "Pro",
            OpenDiagFeatureStatus.PROFILE_REQUIRED,
            "Сервисные интервалы, сбросы счётчиков и специальные процедуры обслуживания.",
            "Сбросы с риском для автомобиля требуют точного профиля, проверки условий и отдельного подтверждения пользователя."
        ),
        OpenDiagFeature(
            "coding.configuration", "Конфигурирование и кодирование", "BCM / IPC / ABS / OEM", "Pro",
            OpenDiagFeatureStatus.NOT_IMPLEMENTED,
            "Изменение конфигурации и кодировок электронных блоков.",
            "Нужны чтение исходной конфигурации, контроль совместимости, резервная копия, проверенные таблицы и процедура восстановления."
        ),
        OpenDiagFeature(
            "programming.security", "Программирование и защищённый доступ", "OEM / Security Access", "Pro",
            OpenDiagFeatureStatus.NOT_IMPLEMENTED,
            "Перепрограммирование ЭБУ и защищённые сервисы производителя.",
            "Не включается в универсальную реализацию без официальных процедур, лицензированных средств и подтверждённой поддержки оборудования."
        ),
        OpenDiagFeature(
            "protocols.multimake", "Мультимарочные протоколы и адаптеры", "OBD-II / K-Line / CAN / UDS / J1939", "Mobile + Pro",
            OpenDiagFeatureStatus.HARDWARE_REQUIRED,
            "Разные физические интерфейсы, протоколы и транспортные уровни для легковых и коммерческих автомобилей.",
            "ELM327 не является универсальным raw-CAN или OEM-интерфейсом. Возможности определяются фактическим адаптером и каналом связи."
        ),
        OpenDiagFeature(
            "reports.sessions", "Журналы, сеансы и отчёты", "Диагностическая история", "Mobile + Pro",
            OpenDiagFeatureStatus.AVAILABLE,
            "Сохранение диагностических сеансов, экспорт данных и отчёты по результатам проверки.",
            "Отчёт отделяет подтверждённые данные ЭБУ от неподдерживаемых или не проверенных функций."
        )
    )

    fun find(id: String): OpenDiagFeature? = features.firstOrNull { it.id == id }
}
