package com.example.elmdiag.domain

/** Read-only results from a generic OBD-II pre-purchase inspection. */
data class PrePurchaseInspection(
    val vin: String? = null,
    val readiness: ReadinessStatus? = null,
    val distanceSinceClearKm: Int? = null,
    val engineRunTimeMinutes: Int? = null,
    val pendingCodes: List<String> = emptyList(),
    val permanentCodes: List<String> = emptyList(),
    val supportedChecks: Set<String> = emptySet(),
    val warnings: List<String> = emptyList(),
    val capturedAtMillis: Long = System.currentTimeMillis()
) {
    val suspiciousReset: Boolean
        get() = readiness?.let { status ->
            status.statusBytes.split(Regex("\\s+")).drop(1).any { byte -> (byte.toIntOrNull(16) ?: 0) != 0 }
        } ?: false

    val verdict: String
        get() = when {
            warnings.isNotEmpty() && supportedChecks.isEmpty() -> "Недостаточно данных"
            warnings.isNotEmpty() -> "Проверка частичная"
            suspiciousReset -> "Подозрение на недавний сброс ошибок"
            permanentCodes.isNotEmpty() || pendingCodes.isNotEmpty() -> "Обнаружены ошибки"
            readiness == null -> "Проверка частичная"
            else -> "Чисто по считанным OBD-II данным"
        }
}

data class BatteryTestResult(
    val restingVoltage: Double? = null,
    val crankingMinimumVoltage: Double? = null,
    val chargingVoltage: Double? = null,
    val voltageSource: String? = null
) {
    fun verdict(): String {
        val rest = restingVoltage ?: return "Недостаточно данных: не измерено напряжение покоя"
        val crank = crankingMinimumVoltage
        val charge = chargingVoltage
        if (crank == null || charge == null) return "Измерения неполные"
        val battery = when {
            rest < 12.0 || crank < 9.6 -> "Возможна разряженная или изношенная АКБ"
            else -> "Напряжение АКБ в пределах ориентиров"
        }
        val alternator = when {
            charge < 13.5 -> "Зарядка ниже обычного диапазона"
            charge > 15.0 -> "Возможное перенапряжение системы зарядки"
            else -> "Напряжение зарядки в обычном диапазоне"
        }
        return "$battery. $alternator. Оценка ориентировочная; температура, нагрузка и тип автомобиля влияют на пороги."
    }
}

/** Parses standard positive Mode 01 responses for PIDs 31, 4E and 42. */
object InspectionObdParser {
    fun unsigned16(response: String, positivePrefix: String): Int? {
        val hex = response.uppercase().filter { it in "0123456789ABCDEF" }
        val index = hex.indexOf(positivePrefix.uppercase())
        if (index < 0 || hex.length < index + positivePrefix.length + 4) return null
        return hex.substring(index + positivePrefix.length, index + positivePrefix.length + 4).toIntOrNull(16)
    }

    fun voltagePid42(response: String): Double? =
        unsigned16(response, "4142")?.div(1000.0)?.takeIf { it in 0.0..30.0 }

    fun distanceSinceClear(response: String): Int? = unsigned16(response, "4131")
    fun runtimeSinceEngineStartMinutes(response: String): Int? = unsigned16(response, "414E")

    /** Decodes the 17 ASCII bytes of a positive UDS 22 F190 response. */
    fun udsVin(response: String): String? {
        val hex = response.uppercase().filter { it in "0123456789ABCDEF" }
        val marker = hex.indexOf("62F190")
        if (marker < 0 || hex.length < marker + 40) return null
        val bytes = hex.substring(marker + 6, marker + 40).chunked(2).mapNotNull { it.toIntOrNull(16) }
        if (bytes.size != 17) return null
        return bytes.map { it.toChar() }.joinToString("").takeIf { vin ->
            vin.length == 17 && vin.all { it in 'A'..'Z' || it in '0'..'9' }
        }
    }
}
