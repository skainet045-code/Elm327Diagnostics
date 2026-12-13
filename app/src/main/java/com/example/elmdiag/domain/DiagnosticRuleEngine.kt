package com.example.elmdiag.domain

data class DiagnosticOperatingPoint(
    val readings: Map<String, ObdReading>,
    val rpm: Double? = null,
    val calculatedLoadPercent: Double? = null
)

data class DiagnosticRuleInput(
    val troubleCodes: List<TroubleCode>,
    val idle: DiagnosticOperatingPoint? = null,
    val loaded: DiagnosticOperatingPoint? = null
)

data class DiagnosticRuleInsight(
    val title: String,
    val likelyCause: String,
    val confidencePercent: Int,
    val evidence: List<String>,
    val recommendedChecks: List<String>,
    val relatedCodes: List<String>
)

/**
 * Explainable local diagnostic rules. Confidence is a heuristic evidence score, not
 * a statistical probability and never a substitute for pressure, smoke, scope or OEM tests.
 */
object DiagnosticRuleEngine {
    fun analyze(input: DiagnosticRuleInput): List<DiagnosticRuleInsight> {
        val codes = input.troubleCodes.map { it.code.trim().uppercase() }.toSet()
        val results = mutableListOf<DiagnosticRuleInsight>()
        // Compare only PID channels present and valid in both operating points.
        // Otherwise a changing subset of STFT/LTFT banks can create a false trend.
        val comparableTrimPids = TRIM_PIDS.filter { pid ->
            input.idle?.readings?.get(pid)?.value.isValidFuelTrim() &&
                input.loaded?.readings?.get(pid)?.value.isValidFuelTrim()
        }
        val idleTrim = input.idle?.let { averageFuelTrim(it, TRIM_PIDS) }
        val loadTrim = input.loaded?.let { averageFuelTrim(it, TRIM_PIDS) }
        val idleComparableTrim = input.idle?.let { averageFuelTrim(it, comparableTrimPids) }
        val loadComparableTrim = input.loaded?.let { averageFuelTrim(it, comparableTrimPids) }
        val trimEvidence = buildList {
            idleTrim?.let { add("Средняя коррекция на ХХ: %.1f%%".format(it)) }
            loadTrim?.let { add("Средняя коррекция под нагрузкой: %.1f%%".format(it)) }
        }
        val comparableTrimEvidence = buildList {
            idleComparableTrim?.let { add("Сопоставимая средняя коррекция на ХХ: %.1f%%".format(it)) }
            loadComparableTrim?.let { add("Сопоставимая средняя коррекция под нагрузкой: %.1f%%".format(it)) }
        }
        val mixtureCodes = codes.intersect(setOf("P0171", "P0172"))

        if ("P0171" in mixtureCodes) {
            val mafRelated = codes.any { it in MAF_CODES }
            when {
                idleComparableTrim != null && loadComparableTrim != null &&
                    idleComparableTrim >= POSITIVE_TRIM_THRESHOLD &&
                    loadComparableTrim <= idleComparableTrim - IDLE_TO_LOAD_DROP_PERCENT -> {
                    results += insight(
                        title = "Вероятен подсос воздуха во впуске",
                        cause = "Положительная коррекция заметно выше на холостом ходу и уменьшается под нагрузкой. Такой профиль чаще согласуется с неучтённым воздухом после MAF, но сам по себе не доказывает место утечки.",
                        confidence = 75,
                        evidence = comparableTrimEvidence + listOf("Разница коррекций ХХ → нагрузка: %.1f п.п.".format(idleComparableTrim - loadComparableTrim)),
                        checks = listOf("Проверить впуск дымогенератором после расходомера.", "Осмотреть вакуумные шланги, PCV, усилитель тормозов и прокладки.", "Повторить замеры коррекций при одинаковой температуре и нагрузке."),
                        codes = listOf("P0171") + if (mafRelated) codes.filter { it in MAF_CODES } else emptyList()
                    )
                }
                idleComparableTrim != null && loadComparableTrim != null &&
                    idleComparableTrim >= POSITIVE_TRIM_THRESHOLD &&
                    loadComparableTrim >= POSITIVE_TRIM_THRESHOLD &&
                    loadComparableTrim >= idleComparableTrim - 3.0 -> {
                    val title = if (mafRelated) "Проверить MAF и подачу топлива" else "Проверить подачу топлива под нагрузкой"
                    val cause = if (mafRelated) {
                        "Положительные коррекции сохраняются под нагрузкой, а вместе с P0171 присутствует код MAF. Возможны занижение расхода воздуха или недостаточная подача топлива; давление насоса по этим данным не измерено."
                    } else {
                        "Положительные коррекции не уменьшаются под нагрузкой. Это совместимо с недостаточной подачей топлива, но также возможно неверное измерение воздуха или другая причина бедной смеси."
                    }
                    results += insight(
                        title, cause, if (mafRelated) 70 else 65,
                        comparableTrimEvidence + listOf("Коррекции остаются положительными при увеличении нагрузки."),
                        listOf("Измерить давление и производительность топлива по процедуре производителя.", "Сравнить MAF с оборотами и нагрузкой; проверить питание и массу датчика.", "Проверить фильтр и герметичность впуска."),
                        listOf("P0171") + if (mafRelated) codes.filter { it in MAF_CODES } else emptyList()
                    )
                }
                idleComparableTrim != null && idleComparableTrim >= POSITIVE_TRIM_THRESHOLD -> results += insight(
                    "Положительная коррекция на холостом ходу",
                    "На холостом ходу ЭБУ добавляет топливо. Без сопоставимого замера под нагрузкой нельзя уверенно отличить подсос воздуха от недостаточной подачи топлива или ошибки MAF.",
                    50, comparableTrimEvidence,
                    listOf("Снять коррекции на холостом ходу и при стабильной нагрузке.", "Проверить герметичность впуска и правдоподобие MAF.", "При сохранении положительной коррекции проверить давление топлива."),
                    listOf("P0171")
                )
                else -> Unit
            }
        }

        if ("P0172" in mixtureCodes) {
            val richTrim = listOfNotNull(idleTrim, loadTrim).filter { it <= -POSITIVE_TRIM_THRESHOLD }
            if (richTrim.isNotEmpty()) {
                results += insight(
                    "Подтверждается отрицательная коррекция смеси",
                    "ЭБУ уменьшает подачу топлива по коррекциям. Возможны завышенное измерение воздуха, повышенное давление топлива, негерметичная форсунка или неверная температура двигателя.",
                    60, trimEvidence,
                    listOf("Сравнить ECT/IAT с окружающей температурой на холодном двигателе.", "Проверить давление топлива и герметичность форсунок.", "Сопоставить MAF с режимом двигателя и проверить продувку EVAP."),
                    listOf("P0172")
                )
            }
        }

        val o2Codes = codes.intersect(O2_CODES)
        if (o2Codes.isNotEmpty()) {
            val o2 = listOfNotNull(
                input.idle?.readings?.get("14")?.value,
                input.loaded?.readings?.get("14")?.value
            ).filter { it.isFinite() }
            if (o2.isNotEmpty()) {
                val evidence = listOf("Полученное напряжение PID 14: " + o2.joinToString { "%.3f В".format(it) })
                results += insight(
                    "Проверить цепь и динамику кислородного датчика",
                    "Есть код кислородного датчика и доступно его напряжение, однако одиночные точки не позволяют оценить скорость переключения, нагреватель или подтвердить неисправность самого датчика.",
                    45, evidence,
                    listOf("Проверить питание и сопротивление нагревателя по схеме конкретного автомобиля.", "Записать график сигнала на прогретом двигателе при стабильном режиме.", "Проверить разъём, массу и герметичность выпуска."),
                    o2Codes.toList()
                )
            }
        }
        return results
    }

    private fun averageFuelTrim(point: DiagnosticOperatingPoint, pids: List<String>): Double? {
        val values = pids.mapNotNull { pid ->
            point.readings[pid]?.value?.takeIf { it.isValidFuelTrim() }
        }
        return values.takeIf { it.isNotEmpty() }?.average()
    }

    private fun Double?.isValidFuelTrim(): Boolean =
        this != null && isFinite() && this in -100.0..100.0

    private fun insight(
        title: String,
        cause: String,
        confidence: Int,
        evidence: List<String>,
        checks: List<String>,
        codes: List<String>
    ) = DiagnosticRuleInsight(
        title = title,
        likelyCause = cause,
        confidencePercent = confidence.coerceIn(0, 100),
        evidence = evidence,
        recommendedChecks = checks,
        relatedCodes = codes.distinct().sorted()
    )

    private val TRIM_PIDS = listOf("06", "07", "08", "09")
    private val MAF_CODES = setOf("P0100", "P0101", "P0102", "P0103")
    private val O2_CODES = setOf("P0130", "P0131", "P0132", "P0133", "P0134", "P0135")
    private const val POSITIVE_TRIM_THRESHOLD = 10.0
    private const val IDLE_TO_LOAD_DROP_PERCENT = 5.0
}
