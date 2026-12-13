package com.example.elmdiag.data

data class AdapterDocumentedProfile(
    val model: String,
    val supportsMsCanAndSwCan: Boolean,
    val supportsElm327AtCommandSet: Boolean,
    val supportsExtendedStCommandSet: Boolean,
    val documentedProtocols: Set<String>,
    val evidence: String
)

data class AdapterIdentityAssessment(
    val identity: String,
    val transportChip: String?,
    val warnings: List<String>,
    val documentedProfile: AdapterDocumentedProfile? = null
)

/**
 * Interprets adapter self-reported strings only. It cannot authenticate silicon or prove
 * electrical, K-Line, long ISO-TP, or OEM diagnostic compatibility.
 */
object AdapterIdentityClassifier {
    // IC-level facts from the OBDLink Family Reference and Programming Manual.
    // These are vendor-documented capabilities, not proof that an attached adapter
    // actually contains the reported silicon or exposes every feature in its firmware.
    private val stnProfiles = listOf(
        AdapterDocumentedProfile(
            model = "STN1110",
            supportsMsCanAndSwCan = false,
            supportsElm327AtCommandSet = true,
            supportsExtendedStCommandSet = true,
            documentedProtocols = setOf("ISO 15765 CAN", "ISO 14230 KWP2000", "ISO 9141", "SAE J1850 VPW", "SAE J1850 PWM", "SAE J1939"),
            evidence = "OBDLink Family Reference and Programming Manual, IC table and feature highlights (IC-level)"
        ),
        AdapterDocumentedProfile(
            model = "STN1170",
            supportsMsCanAndSwCan = true,
            supportsElm327AtCommandSet = true,
            supportsExtendedStCommandSet = true,
            documentedProtocols = setOf("ISO 15765 CAN", "ISO 14230 KWP2000", "ISO 9141", "SAE J1850 VPW", "SAE J1850 PWM", "SAE J1939"),
            evidence = "OBDLink Family Reference and Programming Manual, IC table and feature highlights (IC-level)"
        ),
        AdapterDocumentedProfile(
            model = "STN2100",
            supportsMsCanAndSwCan = false,
            supportsElm327AtCommandSet = true,
            supportsExtendedStCommandSet = true,
            documentedProtocols = setOf("ISO 15765 CAN", "ISO 14230 KWP2000", "ISO 9141", "SAE J1850 VPW", "SAE J1850 PWM", "SAE J1939"),
            evidence = "OBDLink Family Reference and Programming Manual, IC table and feature highlights (IC-level)"
        ),
        AdapterDocumentedProfile(
            model = "STN2120",
            supportsMsCanAndSwCan = true,
            supportsElm327AtCommandSet = true,
            supportsExtendedStCommandSet = true,
            documentedProtocols = setOf("ISO 15765 CAN", "ISO 14230 KWP2000", "ISO 9141", "SAE J1850 VPW", "SAE J1850 PWM", "SAE J1939"),
            evidence = "OBDLink Family Reference and Programming Manual, IC table and feature highlights (IC-level)"
        )
    )
    fun assess(
        atiResponse: String,
        descriptionResponse: String,
        connectionLabel: String = ""
    ): AdapterIdentityAssessment {
        val reported = "$atiResponse $descriptionResponse".trim()
        val normalized = reported.uppercase()
        val identity = when {
            "VLINKER" in normalized || "V-LINKER" in normalized -> "vLinker (самоотчёт)"
            Regex("""STN\s*1110""").containsMatchIn(normalized) -> "ScanTool STN1110 (самоотчёт)"
            Regex("""STN\s*1170""").containsMatchIn(normalized) -> "ScanTool STN1170 (самоотчёт)"
            Regex("""STN\s*2100""").containsMatchIn(normalized) -> "ScanTool STN2100 (самоотчёт)"
            Regex("""STN\s*2120""").containsMatchIn(normalized) -> "ScanTool STN2120 (самоотчёт)"
            Regex("""STN\s*21[0-9]{2}""").containsMatchIn(normalized) -> "ScanTool STN21xx (самоотчёт)"
            Regex("""STN\s*11[0-9]{2}""").containsMatchIn(normalized) -> "ScanTool STN11xx (самоотчёт)"
            "OBDLINK" in normalized || "OBD-LINK" in normalized -> "OBDLink (самоотчёт)"
            "PIC18F25K80" in normalized -> "PIC18F25K80 (самоотчёт)"
            Regex("""ELM327\s*V?2\.1""").containsMatchIn(normalized) -> "ELM327 v2.1 (возможный клон)"
            Regex("""ELM327\s*V?1\.5""").containsMatchIn(normalized) -> "ELM327 v1.5 (самоотчёт)"
            reported.isBlank() || normalized.contains("NO DATA") || normalized == "?" -> "Не удалось определить"
            else -> "Неизвестный адаптер (самоотчёт: $reported)"
        }
        val documentedProfile = stnProfiles.firstOrNull { profile ->
            Regex("""${profile.model}""").containsMatchIn(normalized)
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
            if ("STN" in normalized) add("STN распознан по строке самоотчёта. Расширенные ST-команды и функции конкретной модели не проверялись.")
            add("K-Line и электрическая совместимость адаптера отдельно не измерялись.")
            add("Длинные ISO-TP/UDS-кадры и OEM-команды этой проверкой не подтверждаются.")
            add("ATAL не проверялся; ATSP5 не переключался, чтобы не менять активный протокол.")
            if (chip == null) add("USB-мост не определён по доступной метке подключения.")
        }
        return AdapterIdentityAssessment(identity, chip, warnings, documentedProfile)
    }
}
