package com.example.elmdiag.domain

data class DtcCorrelationInsight(val title: String, val summary: String, val relatedCodes: List<String>, val evidence: String, val firstChecks: List<String>, val severity: DtcSeverity)

/** Offline transparent hypotheses only; never claims a confirmed root cause. */
object DtcCorrelationEngine {
    fun analyze(codes: List<TroubleCode>, readings: Map<String, ObdReading>): List<DtcCorrelationInsight> {
        val present = codes.map { it.code.uppercase() }.toSet()
        val results = mutableListOf<DtcCorrelationInsight>()
        val misfires = present.filter { it == "P0300" || it.matches(Regex("P030[1-8]")) }
        if (misfires.isNotEmpty() && "P0420" in present) results += DtcCorrelationInsight(
            "Сначала устранить пропуски воспламенения",
            "Связка " + (misfires + "P0420").joinToString(" + ") + ": пропуски могут направлять несгоревшее топливо в выпуск и ухудшать работу катализатора. P0420 не доказывает, что катализатор — первопричина.",
            misfires + "P0420", "Одновременно присутствуют коды пропусков и низкой эффективности катализатора.",
            listOf("При мигающей MIL или сильной тряске прекратить поездку и безопасно остановиться.", "Проверить свечи, катушки и счётчики пропусков.", "После устранения пропусков повторно оценить P0420 и герметичность выпуска."), DtcSeverity.URGENT
        )
        if ("P0171" in present) {
            val trims = listOf("06", "07", "08", "09").mapNotNull { pid -> readings[pid]?.let { pid to it.value } }
            val positive = trims.filter { it.second >= 10.0 }
            val mafCodes = present.filter { it in setOf("P0100", "P0101", "P0102", "P0103") }
            if (positive.isNotEmpty() || mafCodes.isNotEmpty()) {
                val trimText = if (trims.isEmpty()) "Показания STFT/LTFT не получены." else "Коррекции STFT/LTFT: " + trims.joinToString { "PID " + it.first + " " + "%.1f".format(it.second) + "%" } + "."
                results += DtcCorrelationInsight(
                    "Проверить подачу воздуха и измерение MAF",
                    "P0171 вместе с " + (if (mafCodes.isNotEmpty()) "кодом цепи/диапазона MAF" else "положительными топливными коррекциями") + " указывает на возможную компенсацию бедной смеси. Это гипотеза, а не подтверждение подсоса или неисправности ДМРВ.",
                    (listOf("P0171") + mafCodes).distinct(), trimText,
                    listOf("Сравнить STFT/LTFT на холостом ходу и под нагрузкой.", "Проверить герметичность впуска и вакуумных шлангов.", "Проверить разъём, питание и правдоподобие MAF; затем оценить давление топлива."), DtcSeverity.ATTENTION
                )
            }
        }
        return results
    }
}
