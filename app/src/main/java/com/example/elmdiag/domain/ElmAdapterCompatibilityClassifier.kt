package com.example.elmdiag.domain

enum class ElmAdapterCompatibilityLevel {
    FULL_ELM_V15,
    LIMITED_CLONE_V21,
    INDETERMINATE
}

data class ElmAdapterCompatibilityResult(
    val level: ElmAdapterCompatibilityLevel,
    val message: String,
    val supportsKLine: Boolean?
)

/** Evaluates adapter self-reported AT capabilities; it does not authenticate hardware. */
object ElmAdapterCompatibilityClassifier {
    fun assess(ati: String, atal: String, atpps: String): ElmAdapterCompatibilityResult {
        val reportedV15 = Regex("""ELM327\s+v?1\.5""", RegexOption.IGNORE_CASE).containsMatchIn(ati)
        val reportedV21 = Regex("""ELM327\s+v?2\.1""", RegexOption.IGNORE_CASE).containsMatchIn(ati)
        val extendedCommandsRejected = isExplicitlyRejected(atal) || isExplicitlyRejected(atpps)
        val extendedCommandsAnswered = isUsableResponse(atal) && isUsableResponse(atpps)

        return when {
            reportedV21 || extendedCommandsRejected -> ElmAdapterCompatibilityResult(
                ElmAdapterCompatibilityLevel.LIMITED_CLONE_V21,
                "Урезанный адаптер (возможный клон v2.1): ATAL или ATPPS не поддерживается. Возможны проблемы на K-Line (Январь, М73, М74, Микас); совместимость по CAN (Vesta, XRAY, Granta FL) также зависит от адаптера.",
                false
            )
            reportedV15 && extendedCommandsAnswered -> ElmAdapterCompatibilityResult(
                ElmAdapterCompatibilityLevel.FULL_ELM_V15,
                "ELM327 v1.5 по ответам AT-команд: ATAL и ATPPS поддерживаются; профиль подходит для дальнейшей проверки K-Line и CAN ВАЗ / ГАЗ / УАЗ. Подлинность PIC18F25K80 и совместимость со всеми ЭБУ этим тестом не подтверждаются.",
                true
            )
            else -> ElmAdapterCompatibilityResult(
                ElmAdapterCompatibilityLevel.INDETERMINATE,
                "Не удалось достоверно определить версию адаптера. Проверьте ответы ATI, ATAL и ATPPS; тест AT-команд не подтверждает модель микроконтроллера.",
                null
            )
        }
    }

    private fun isExplicitlyRejected(response: String): Boolean =
        response.contains("?") || response.contains("ERROR", ignoreCase = true)

    private fun isUsableResponse(response: String): Boolean {
        val normalized = response.trim()
        return normalized.isNotEmpty() &&
            !isExplicitlyRejected(normalized) &&
            !normalized.contains("NO DATA", ignoreCase = true)
    }
}
