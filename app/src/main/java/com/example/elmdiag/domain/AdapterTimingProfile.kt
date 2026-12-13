package com.example.elmdiag.domain

/**
 * ELM ATST timeout presets. ATST is expressed in 4 ms units by ELM-compatible
 * interpreters; command pacing remains a separate transport-level setting.
 */
enum class AdapterTimingProfile(
    val title: String,
    val atst: String,
    val interRequestDelayMs: Long?
) {
    COMPATIBLE("Совместимый (K-Line / Бюджетные ELM327)", "32", 40L),
    STANDARD("Стандартный (ELM327 v1.5 PIC18F25K80)", "19", null),
    TURBO("Турбо (vLinker / OBDLink / USB)", "0A", 0L);

    companion object {
        fun fromName(value: String?): AdapterTimingProfile =
            entries.firstOrNull { it.name == value } ?: STANDARD
    }
}
