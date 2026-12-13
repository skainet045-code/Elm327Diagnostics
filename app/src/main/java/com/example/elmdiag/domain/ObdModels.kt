package com.example.elmdiag.domain

data class PidDefinition(
    val pid: String,
    val name: String,
    val unit: String,
    val description: String = "",
    val formula: String,
    val normalRangeText: String = PidReferenceGuidance.forPid(pid).normalRangeText,
    val diagnosticHint: String = PidReferenceGuidance.forPid(pid).diagnosticHint
)

/** Generic warm-idle screening ranges, not OEM specifications. */
data class PidReferenceGuidanceEntry(val normalRangeText: String, val diagnosticHint: String)

object PidReferenceGuidance {
    private val entries = mapOf(
        "05" to PidReferenceGuidanceEntry("Обычно 85–105 °C после полного прогрева.", "Долгий прогрев может указывать на термостат или датчик ECT. При перегреве безопасно остановитесь и не открывайте горячую систему охлаждения."),
        "06" to PidReferenceGuidanceEntry("STFT обычно колеблется около 0%; ориентир примерно −10…+10% на прогретом ХХ.", "Положительная коррекция означает добавление топлива, отрицательная — уменьшение. Сравните ХХ и нагрузку."),
        "07" to PidReferenceGuidanceEntry("LTFT обычно близка к 0%; ориентир примерно −10…+10% на прогретом двигателе.", "Устойчивая положительная коррекция может быть связана с подсосом воздуха, MAF или подачей топлива. Сопоставьте со STFT."),
        "0B" to PidReferenceGuidanceEntry("Для многих бензиновых атмосферных двигателей ориентир на прогретом ХХ около 25–45 kPa абсолютного давления.", "Высокое MAP на ХХ может сопровождать подсос воздуха, поздние фазы или низкое разрежение. Учитывайте высоту и барометрическое давление."),
        "0C" to PidReferenceGuidanceEntry("Часто около 650–900 rpm на прогретом ХХ; целевое значение зависит от двигателя и нагрузки.", "Нестабильные или завышенные обороты могут быть связаны с подсосом воздуха, дросселем, нагрузкой или адаптацией."),
        "0E" to PidReferenceGuidanceEntry("У многих бензиновых моторов на прогретом ХХ ориентир примерно 5–20° до ВМТ; стратегии ЭБУ различаются.", "Оценивайте вместе с оборотами, нагрузкой и коррекцией детонации. Одно значение не доказывает неисправность."),
        "0F" to PidReferenceGuidanceEntry("На холодном двигателе IAT обычно близка к окружающей температуре; после прогрева может быть выше.", "Сравните IAT с окружающей температурой до запуска. Нереалистичный скачок может указывать на датчик или проводку."),
        "10" to PidReferenceGuidanceEntry("Для многих бензиновых двигателей 1.5–2.0 л ориентир на прогретом ХХ порядка 2–7 g/s; объём и конструкция влияют.", "Слишком низкий MAF может быть связан с датчиком или ограничением потока; высокий — с нагрузкой или утечкой после MAF. Сверьте с MAP и RPM."),
        "14" to PidReferenceGuidanceEntry("У узкополосного датчика до катализатора на прогретом ХХ сигнал обычно переключается примерно между 0.1 и 0.9 V.", "Постоянно низкий или высокий сигнал оценивайте вместе с STFT/LTFT, прогревом датчика и герметичностью выпуска."),
        "15" to PidReferenceGuidanceEntry("У заднего узкополосного датчика сигнал часто меняется медленнее и стабильнее переднего; поведение зависит от системы.", "Сравнивайте сигнал с передним датчиком и учитывайте тип датчика. Некоторые комплектации не поддерживают этот PID."),
        "42" to PidReferenceGuidanceEntry("При работающем двигателе часто около 13.5–14.8 V; интеллектуальные системы зарядки могут штатно выходить за диапазон.", "Низкое напряжение под нагрузкой может указывать на АКБ, генератор или соединения; высокое — на регулятор. Перепроверьте мультиметром.")
    )

    fun forPid(pid: String): PidReferenceGuidanceEntry =
        entries[pid.uppercase().padStart(2, '0')] ?: PidReferenceGuidanceEntry("", "")
}
data class ObdReading(
    val pid: String,
    val name: String,
    val value: Double,
    val unit: String,
    /** Second standardized narrowband O2 channel: short-term fuel trim, when supplied. */
    val secondaryValue: Double? = null,
    val secondaryName: String? = null,
    val secondaryUnit: String? = null,
    /** Explicit ECU-declared unavailable state for an optional secondary channel. */
    val secondaryUnavailableText: String? = null,
    val normalRangeText: String = PidReferenceGuidance.forPid(pid).normalRangeText,
    val diagnosticHint: String = PidReferenceGuidance.forPid(pid).diagnosticHint
)
data class TroubleCode(val code:String,val description:String="",val mode:Int=3)

data class ReadinessStatus(val milOn: Boolean, val storedDtcCount: Int, val statusBytes: String) {
    private val readinessBytes: List<Int>?
        get() {
            val tokens = statusBytes.trim().split(Regex("\\s+"))
            if (tokens.size != 3) return null
            return tokens.map { token ->
                if (!token.matches(Regex("[0-9A-Fa-f]{2}"))) return null
                token.toIntOrNull(16) ?: return null
            }
        }

    /** True for compression-ignition (diesel), false for spark-ignition, null for malformed bytes. */
    val compressionIgnition: Boolean?
        get() = readinessBytes?.let { (it[0] and 0x08) != 0 }

    /** Only monitors whose support bits are set are returned. */
    val monitors: List<ReadinessMonitor>
        get() {
            val bytes = readinessBytes ?: return emptyList()
            val b = bytes[0]
            val c = bytes[1]
            val d = bytes[2]
            val result = mutableListOf<ReadinessMonitor>()

            // Continuous monitors: support is in B0-B2; incomplete is in B4-B6.
            listOf(
                Triple(0, "Пропуски воспламенения", 4),
                Triple(1, "Топливная система", 5),
                Triple(2, "Компоненты двигателя", 6)
            ).forEach { (supportBit, name, incompleteBit) ->
                if ((b and (1 shl supportBit)) != 0) {
                    result += ReadinessMonitor(name, (b and (1 shl incompleteBit)) == 0)
                }
            }

            val diesel = (b and 0x08) != 0
            val nonContinuous = if (diesel) {
                listOf(
                    0 to "Катализатор NMHC",
                    1 to "NOx / SCR",
                    3 to "Давление наддува",
                    4 to "Датчик выхлопа",
                    5 to "Сажевый фильтр",
                    6 to "EGR / VVT"
                )
            } else {
                listOf(
                    0 to "Катализатор",
                    1 to "Катализатор с подогревом",
                    2 to "Система EVAP",
                    3 to "Вторичный воздух",
                    4 to "Хладагент кондиционера",
                    5 to "Кислородный датчик",
                    6 to "Подогрев кислородного датчика",
                    7 to "EGR / VVT"
                )
            }
            nonContinuous.forEach { (bit, name) ->
                if ((c and (1 shl bit)) != 0) {
                    // In byte D, a set bit means the supported monitor is incomplete.
                    result += ReadinessMonitor(name, (d and (1 shl bit)) == 0)
                }
            }
            return result
        }
}

data class ReadinessMonitor(val name: String, val complete: Boolean)

data class FreezeFrameSnapshot(val triggerCode: TroubleCode?, val readings: List<ObdReading>)

/** One standardized Mode 06 on-board monitor test result; values remain raw ECU units. */
data class Mode06TestResult(
    val monitorId: Int,
    val testId: Int,
    val measuredValue: Int,
    val minimumLimit: Int,
    val maximumLimit: Int,
    /** Unit and scaling identifier (UASID); raw measured values are not converted. */
    val unitAndScalingId: Int = 0
) {
    val passed: Boolean get() = measuredValue in minimumLimit..maximumLimit
}

/** Standardized Mode 05 oxygen-sensor monitor result. Raw values are retained without ECU-specific scaling. */
data class Mode05OxygenSensorTestResult(
    val testId: Int,
    val sensorId: Int,
    val measuredValue: Int,
    val minimumLimit: Int?,
    val maximumLimit: Int?
) {
    /** Null means the standardized constant test has no comparison limits. */
    val passed: Boolean? get() =
        if (minimumLimit != null && maximumLimit != null) measuredValue in minimumLimit..maximumLimit else null
}

/** Adapter capabilities inferred only from the selected standardized OBD link protocol. */
enum class AdapterCapability { ELM327_OBD2, KLINE, CAN_ISOTP, J1850, HEAVY_DUTY_J1939, DOIP, OEM_VCI }

/** Adapter self-check; protocol assessment is limited to the reported OBD link layer. */
data class AdapterDiagnostics(
    val elmVersion: String,
    val protocolDescription: String,
    val protocolNumber: String,
    val supplyVoltage: String,
    val measuredAtMillis: Long,
    val protocolAssessment: String = "Протокол не классифицирован",
    val adapterCapabilities: Set<AdapterCapability> = emptySet(),
    val adapterDescription: String = "Не сообщается",
    val programmableParameters: String = "Не сообщаются",
    val adapterIdentity: String = "Не определён",
    val transportChip: String? = null,
    val compatibilityWarnings: List<String> = emptyList(),
    val documentedCompatibilitySummary: String? = null,
    val documentedProtocols: List<String> = emptyList(),
    val documentedCompatibilityEvidence: String? = null
)

/** ECU that answered a generic functional OBD-II PID support request. */
data class EcuPidSupport(val address: String, val supportedPids: Set<String>)

/** One Mode 01 reading paired with the CAN responder that supplied it. */
data class EcuPidReading(val address: String, val reading: ObdReading)

/** Additional generic Mode 09 identity records; values are kept exactly as ECU reports them. */
data class EcuIdentification(
    val calibrationIds: List<String> = emptyList(),
    val calibrationVerificationNumbers: List<String> = emptyList(),
    val ecuName: String? = null,
    /** VIN records returned by Mode 09 PID 02; multiple values are retained as ambiguous evidence. */
    val vinCandidates: List<String> = emptyList(),
    val partNumbers: List<String> = emptyList(),
    val softwareVersions: List<String> = emptyList()
)
