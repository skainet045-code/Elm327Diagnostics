package com.example.elmdiag.data

data class AdapterIdentityAssessment(
    val identity: String,
    val transportChip: String?,
    val warnings: List<String>
)

/**
 * Interprets adapter self-reported strings only. It cannot authenticate silicon or prove
 * electrical, K-Line, long ISO-TP, or OEM diagnostic compatibility.
 */
object AdapterIdentityClassifier {
    fun assess(
        atiResponse: String,
        descriptionResponse: String,
        connectionLabel: String = ""
    ): AdapterIdentityAssessment {
        val reported = "$atiResponse $descriptionResponse".trim()
        val normalized = reported.uppercase()
        val identity = when {
            "VLINKER" in normalized || "V-LINKER" in normalized -> "vLinker (самоотчёт)"
            "OBDLINK" in normalized || "OBD-LINK" in normalized -> "OBDLink (самоотчёт)"
            "PIC18F25K80" in normalized -> "PIC18F25K80 (самоотчёт)"
            Regex("""ELM327\s*V?2\.1""").containsMatchIn(normalized) -> "ELM327 v2.1 (возможный клон)"
            Regex("""ELM327\s*V?1\.5""").containsMatchIn(normalized) -> "ELM327 v1.5 (самоотчёт)"
            reported.isBlank() || normalized.contains("NO DATA") || normalized == "?" -> "Не удалось определить"
            else -> "Неизвестный адаптер (самоотчёт: $reported)"
        }
        val label = connectionLabel.uppercase()
        val chip = when {
            "CH340" in label || "CH341" in label -> "CH340/CH341"
            "FTDI" in label || "FT232" in label -> "FTDI"
            "CP210" in label -> "CP210x"
            else -> null
        }
        val warnings = buildList {
            add("ATI/AT@1 — строки самоотчёта; их можно подделать, микросхема не аутентифицирована.")
            add("K-Line и электрическая совместимость адаптера отдельно не измерялись.")
            add("Длинные ISO-TP/UDS-кадры и OEM-команды этой проверкой не подтверждаются.")
            add("ATAL не проверялся; ATSP5 не переключался, чтобы не менять активный протокол.")
            if (chip == null) add("USB-мост не определён по доступной метке подключения.")
        }
        return AdapterIdentityAssessment(identity, chip, warnings)
    }
}
