package com.example.elmdiag.domain

/** Classification of the four standardized OBD DTC families without guessing the root cause. */
enum class DtcSystem(val title: String) {
    POWERTRAIN("Двигатель и трансмиссия"),
    CHASSIS("Шасси и ходовая часть"),
    BODY("Кузовная электроника"),
    NETWORK("Сеть и связь блоков")
}

enum class DtcCodeOrigin {
    STANDARDIZED_GENERIC,
    MANUFACTURER_SPECIFIC,
    RESERVED_OR_UNCLEAR
}

data class DtcCodeClassification(
    val code: String,
    val system: DtcSystem,
    val origin: DtcCodeOrigin,
    val familyDigit: Int
)

/**
 * Classifies DTC syntax only. It deliberately does not infer severity, ECU identity,
 * repair procedure, or whether a vehicle supports a given code.
 */
object DtcCodeClassifier {
    fun classify(rawCode: String): DtcCodeClassification? {
        val code = rawCode.trim().uppercase()
        if (!code.matches(Regex("[PCBU][0-3][0-9A-F]{3}"))) return null

        val system = when (code[0]) {
            'P' -> DtcSystem.POWERTRAIN
            'C' -> DtcSystem.CHASSIS
            'B' -> DtcSystem.BODY
            'U' -> DtcSystem.NETWORK
            else -> return null
        }
        val familyDigit = code[1].digitToIntOrNull() ?: return null
        val origin = when (system) {
            DtcSystem.POWERTRAIN -> when (familyDigit) {
                0, 2 -> DtcCodeOrigin.STANDARDIZED_GENERIC
                1 -> DtcCodeOrigin.MANUFACTURER_SPECIFIC
                3 -> code[2].digitToIntOrNull()?.let { subrange ->
                    when (subrange) {
                        in 0..3 -> DtcCodeOrigin.MANUFACTURER_SPECIFIC
                        in 4..9 -> DtcCodeOrigin.STANDARDIZED_GENERIC
                        else -> DtcCodeOrigin.RESERVED_OR_UNCLEAR
                    }
                } ?: DtcCodeOrigin.RESERVED_OR_UNCLEAR
                else -> DtcCodeOrigin.RESERVED_OR_UNCLEAR
            }
            DtcSystem.CHASSIS, DtcSystem.BODY, DtcSystem.NETWORK -> when (familyDigit) {
                0, 3 -> DtcCodeOrigin.STANDARDIZED_GENERIC
                1, 2 -> DtcCodeOrigin.MANUFACTURER_SPECIFIC
                else -> DtcCodeOrigin.RESERVED_OR_UNCLEAR
            }
        }
        return DtcCodeClassification(code, system, origin, familyDigit)
    }
}
