package com.example.elmdiag.domain

data class PidDefinition(val pid:String,val name:String,val unit:String,val description:String="",val formula:String)
data class ObdReading(val pid:String,val name:String,val value:Double,val unit:String)
data class TroubleCode(val code:String,val description:String="",val mode:Int=3)

data class ReadinessStatus(val milOn: Boolean, val storedDtcCount: Int, val statusBytes: String) {
    /** Only ECU-reported supported monitors are listed; a set completion bit means not ready. */
    val monitors: List<ReadinessMonitor>
        get() {
            val bytes = statusBytes.split(' ').mapNotNull { it.toIntOrNull(16) }
            if (bytes.size != 3) return emptyList()
            val (b, c, d) = bytes
            val compressionIgnition = (b and 0x08) != 0
            val result = mutableListOf<ReadinessMonitor>()
            val continuous = listOf(
                Triple("Пропуски воспламенения", 0, 4),
                Triple("Топливная система", 1, 5),
                Triple("Компоненты двигателя", 2, 6)
            )
            continuous.forEach { (name, supportBit, incompleteBit) ->
                if ((b and (1 shl supportBit)) != 0) {
                    result += ReadinessMonitor(name, complete = (b and (1 shl incompleteBit)) == 0)
                }
            }
            val names = if (compressionIgnition) {
                listOf(
                    "Катализатор NMHC", "NOx / SCR", null, "Наддув", null,
                    "Датчик выхлопа", "Сажевый фильтр", "EGR / VVT"
                )
            } else {
                listOf(
                    "Катализатор", "Нагреваемый катализатор", "Система EVAP", "Вторичный воздух",
                    "Монитор C4 (зависит от стандарта)", "Кислородный датчик",
                    "Нагреватель кислородного датчика", "EGR / VVT"
                )
            }
            names.forEachIndexed { bit, name ->
                if (name != null && (c and (1 shl bit)) != 0) {
                    result += ReadinessMonitor(name, complete = (d and (1 shl bit)) == 0)
                }
            }
            return result
        }

    val compressionIgnition: Boolean
        get() = statusBytes.split(' ').getOrNull(0)?.toIntOrNull(16)?.and(0x08) != 0
}

data class ReadinessMonitor(val name: String, val complete: Boolean)

data class FreezeFrameSnapshot(val triggerCode: TroubleCode?, val readings: List<ObdReading>)

/** One standardized Mode 06 on-board monitor test result; values remain raw ECU units. */
data class Mode06TestResult(
    val monitorId: Int,
    val testId: Int,
    val measuredValue: Int,
    val minimumLimit: Int,
    val maximumLimit: Int
) {
    val passed: Boolean get() = measuredValue in minimumLimit..maximumLimit
}

/** Raw adapter self-check responses; values are not interpreted beyond adapter-reported text. */
data class AdapterDiagnostics(
    val elmVersion: String,
    val protocolDescription: String,
    val protocolNumber: String,
    val supplyVoltage: String,
    val measuredAtMillis: Long
)

/** ECU that answered a generic functional OBD-II PID support request. */
data class EcuPidSupport(val address: String, val supportedPids: Set<String>)

/** Additional generic Mode 09 identity records; values are kept exactly as ECU reports them. */
data class EcuIdentification(
    val calibrationIds: List<String> = emptyList(),
    val calibrationVerificationNumbers: List<String> = emptyList(),
    val ecuName: String? = null
)
