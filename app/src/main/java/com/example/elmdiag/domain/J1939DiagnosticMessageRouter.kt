package com.example.elmdiag.domain

/**
 * Routes a decoded J1939 identifier to diagnostic payload parsers implemented
 * by this application. This is a pure boundary: no CAN I/O, TP reassembly,
 * address-claim handling, or ECU identity resolution is performed here.
 */
data class J1939DiagnosticMessage(
    val pgn: Int,
    val sourceAddress: Int,
    val destinationAddress: Int?,
    val acronym: String,
    val payload: J1939Dm1Message
)

enum class J1939DiagnosticRouteStatus {
    DECODED, KNOWN_BUT_UNSUPPORTED, UNKNOWN_PGN, INVALID_IDENTIFIER, INVALID_PAYLOAD
}

data class J1939DiagnosticRouteResult(
    val status: J1939DiagnosticRouteStatus,
    val message: J1939DiagnosticMessage? = null,
    val pgn: Int? = null,
    val sourceAddress: Int? = null,
    val destinationAddress: Int? = null,
    val acronym: String? = null
)

/** Only DM1 is decoded; DM2 is recognized but deliberately not parsed. */
object J1939DiagnosticMessageRouter {
    const val DM1_PGN = 65226
    const val DM2_PGN = 65227

    fun parse(identifier: Long, payloadHex: String): J1939DiagnosticRouteResult {
        val decoded = J1939CanIdentifier.decode(identifier)
            ?: return J1939DiagnosticRouteResult(J1939DiagnosticRouteStatus.INVALID_IDENTIFIER)

        val acronym = when (decoded.parameterGroupNumber) {
            DM1_PGN -> "DM1"
            DM2_PGN -> "DM2"
            else -> return J1939DiagnosticRouteResult(
                status = J1939DiagnosticRouteStatus.UNKNOWN_PGN,
                pgn = decoded.parameterGroupNumber,
                sourceAddress = decoded.sourceAddress,
                destinationAddress = decoded.destinationAddress
            )
        }

        if (decoded.parameterGroupNumber == DM2_PGN) {
            return J1939DiagnosticRouteResult(
                status = J1939DiagnosticRouteStatus.KNOWN_BUT_UNSUPPORTED,
                pgn = decoded.parameterGroupNumber,
                sourceAddress = decoded.sourceAddress,
                destinationAddress = decoded.destinationAddress,
                acronym = acronym
            )
        }

        val dm1 = J1939Dm1Parser.parse(payloadHex)
            ?: return J1939DiagnosticRouteResult(
                status = J1939DiagnosticRouteStatus.INVALID_PAYLOAD,
                pgn = decoded.parameterGroupNumber,
                sourceAddress = decoded.sourceAddress,
                destinationAddress = decoded.destinationAddress,
                acronym = acronym
            )

        val message = J1939DiagnosticMessage(
            pgn = decoded.parameterGroupNumber,
            sourceAddress = decoded.sourceAddress,
            destinationAddress = decoded.destinationAddress,
            acronym = acronym,
            payload = dm1
        )
        return J1939DiagnosticRouteResult(
            status = J1939DiagnosticRouteStatus.DECODED,
            message = message,
            pgn = decoded.parameterGroupNumber,
            sourceAddress = decoded.sourceAddress,
            destinationAddress = decoded.destinationAddress,
            acronym = acronym
        )
    }
}
