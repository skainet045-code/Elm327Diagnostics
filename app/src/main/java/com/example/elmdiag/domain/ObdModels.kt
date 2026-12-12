package com.example.elmdiag.domain

data class PidDefinition(val pid:String,val name:String,val unit:String,val description:String="",val formula:String)
data class ObdReading(
    val pid: String,
    val name: String,
    val value: Double,
    val unit: String,
    /** Second standardized narrowband O2 channel: short-term fuel trim, when supplied. */
    val secondaryValue: Double? = null,
    val secondaryName: String? = null,
    val secondaryUnit: String? = null
)
data class TroubleCode(val code:String,val description:String="",val mode:Int=3)

data class ReadinessStatus(val milOn: Boolean, val storedDtcCount: Int, val statusBytes: String) {
    private val readinessBytes: List<Int>?
        get() {
            val tokens = statusBytes.trim().split(Regex("\\s+"))
            if (tokens.size != 3 || tokens.any { !it.matches(Regex("[0-9A-Fa-f]{2}")) }) return null
            return tokens.map { it.toInt(16) }
        }

    /** Null means the raw status bytes are malformed or incomplete. */
    val compressionIgnition: Boolean?
        get() = readinessBytes?.get(0)?.let { (it and 0x08) != 0 }

    /** Only monitors declared supported by the ECU are returned. */
    val monitors: List<ReadinessMonitor>
        get() {
            val bytes = readinessBytes ?: return emptyList()
            val (b, c, d) = bytes
            val result = mutableListOf<ReadinessMonitor>()

            // Continuous monitors: B0-B2 report support; B4-B6 report incomplete status.
            listOf(
                Triple("Пропуски воспламенения", 0, 4),
                Triple("Топливная система", 1, 5),
                Triple("Компоненты двигателя", 2, 6)
            ).forEach { (name, supportBit, incompleteBit) ->
                if ((b and (1 shl supportBit)) != 0) {
                    result += ReadinessMonitor(name, (b and (1 shl incompleteBit)) == 0)
                }
            }

            // Non-continuous monitor availability is in C; completion is in D.
            val names = if ((b and 0x08) != 0) {
                listOf("Катализатор NMHC", "NOx / SCR", null, "Давление наддува",
                    "Датчик выхлопа", "Сажевый фильтр", "EGR / VVT", null)
            } else {
                listOf("Катализатор", "Катализатор с подогревом", "Система EVAP", "Вторичный воздух",
                    "Монитор C4 (зависит от стандарта)", "Кислородный датчик",
                    "Подогрев кислородного датчика", "EGR / VVT")
            }
            names.forEachIndexed { bit, name ->
                if (name != null && (c and (1 shl bit)) != 0) {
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
    val adapterCapabilities: Set<AdapterCapability> = emptySet()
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
