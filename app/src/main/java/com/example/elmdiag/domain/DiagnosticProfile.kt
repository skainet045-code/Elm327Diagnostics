package com.example.elmdiag.domain

import com.example.elmdiag.domain.CustomPidDefinition

data class DiagnosticProfileParameter(
    val id: String,
    val name: String,
    /** Read-only service request, e.g. 22F40D or 2101; spaces are accepted in JSON. */
    val command: String,
    val formula: String,
    val unit: String,
    /** Optional ELM header. Header-based requests are retained as metadata until a profile-specific restore policy is validated. */
    val header: String? = null
) {
    fun toCustomPidDefinition(profileId: String): CustomPidDefinition {
        val request = command.filterNot(Char::isWhitespace).uppercase()
        val positiveService = when (request.take(2)) {
            "21" -> "61"
            "22" -> "62"
            else -> error("Unsupported OEM read service")
        }
        return CustomPidDefinition(
            id = "PROFILE:$profileId:$id",
            name = name,
            request = request,
            responsePrefix = positiveService + request.drop(2),
            formula = formula,
            unit = unit,
            header = header
        )
    }
}

data class DiagnosticProfile(
    val id: String,
    val name: String,
    /** standard, kwp2000, or uds */
    val protocol: String,
    val description: String,
    val parameters: List<DiagnosticProfileParameter>,
    /** Explicit ELM header to restore after a parameter-specific header request. */
    val restoreHeader: String? = null,
    val initializationCommands: List<String> = emptyList(),
    val verified: Boolean = false,
    val evidence: String? = null,
    val capabilities: Set<String> = setOf("read-only"),
    val adcReadCommand: String? = null,
    val elmProtocolSelection: String = "0",
    val commandDelayMs: Int = 200,
    val resetDelayMs: Int = 1_000,
    val defaultHeader: String? = null,
    /** Domestic make keys: vaz, gaz, uaz, moskvich, aurus, evolute, sollers. Empty for generic profiles. */
    val makes: Set<String> = emptySet(),
    /** Domestic ECU family shown in the vehicle selector. */
    val system: String = "Двигатель"
)
