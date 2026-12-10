package com.example.elmdiag.data

import com.example.elmdiag.domain.PidDefinition
import com.example.elmdiag.domain.ObdPidFormula

/**
 * Validates the bundled PID catalog before it is used for ECU polling.
 * Formula names must match the decoders implemented by ObdParser.
 */
object PidCatalogValidator {
    private val supportedFormulas = ObdPidFormula.supportedFormulas

    fun validate(definitions: List<PidDefinition>): List<String> {
        val errors = mutableListOf<String>()
        definitions.groupBy { it.pid.trim().uppercase() }
            .filterValues { it.size > 1 }
            .keys
            .forEach { errors += "Duplicate PID: $it" }

        definitions.forEachIndexed { index, definition ->
            val pid = definition.pid.trim().uppercase()
            if (!pid.matches(Regex("[0-9A-F]{2}"))) {
                errors += "Entry $index has invalid Mode 01 PID '${definition.pid}'"
            }
            if (definition.name.isBlank()) errors += "PID $pid has no display name"
            if (definition.unit.isBlank()) errors += "PID $pid has no unit"
            if (definition.formula !in supportedFormulas) {
                errors += "PID $pid uses unsupported formula '${definition.formula}'"
            }
        }
        return errors
    }

    fun requireValid(definitions: List<PidDefinition>) {
        val errors = validate(definitions)
        require(errors.isEmpty()) {
            "Invalid bundled OBD PID catalog:\n" + errors.joinToString("\n")
        }
    }
}
