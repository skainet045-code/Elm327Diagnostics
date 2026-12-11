package com.example.elmdiag.domain

/**
 * Routes a decoded J1939 PGN to diagnostic payload parsers implemented by this
 * application. It accepts either a raw identifier plus payload, or a completed
 * transport message; it performs no CAN I/O or transport reassembly itself.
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
        return route(
            pgn = decoded.parameterGroupNumber,
            sourceAddress = decoded.sourceAddress,
            destinationAddress = decoded.destinationAddress,
            payloadHex = payloadHex
        )
    }

    /** Route a complete payload emitted by a transport reassembler such as BAM. */
    fun parse(message: J1939TransportedMessage): J1939DiagnosticRouteResult {
        val payloadHex = message.payload.joinToString("") { "%02X".format(it.toInt() and 0xFF) }
        return route(
            pgn = message.parameterGroupNumber,
            sourceAddress = message.sourceAddress,
            destinationAddress = message.destinationAddress,
            payloadHex = payloadHex
        )
    }

    private fun route(
        pgn: Int,
        sourceAddress: Int,
        destinationAddress: Int?,
        payloadHex: String
    ): J1939DiagnosticRouteResult {
        val acronym = when (pgn) {
            DM1_PGN -> "DM1"
            DM2_PGN -> "DM2"
            else -> return J1939DiagnosticRouteResult(
                status = J1939DiagnosticRouteStatus.UNKNOWN_PGN,
                pgn = pgn,
                sourceAddress = sourceAddress,
                destinationAddress = destinationAddress
            )
        }

        if (pgn == DM2_PGN) {
            return J1939DiagnosticRouteResult(
                status = J1939DiagnosticRouteStatus.KNOWN_BUT_UNSUPPORTED,
                pgn = pgn,
                sourceAddress = sourceAddress,
                destinationAddress = destinationAddress,
                acronym = acronym
            )
        }

        val dm1 = J1939Dm1Parser.parse(payloadHex)
            ?: return J1939DiagnosticRouteResult(
                status = J1939DiagnosticRouteStatus.INVALID_PAYLOAD,
                pgn = pgn,
                sourceAddress = sourceAddress,
                destinationAddress = destinationAddress,
                acronym = acronym
            )

        val decodedMessage = J1939DiagnosticMessage(
            pgn = pgn,
            sourceAddress = sourceAddress,
            destinationAddress = destinationAddress,
            acronym = acronym,
            payload = dm1
        )
        return J1939DiagnosticRouteResult(
            status = J1939DiagnosticRouteStatus.DECODED,
            message = decodedMessage,
            pgn = pgn,
            sourceAddress = sourceAddress,
            destinationAddress = destinationAddress,
            acronym = acronym
        )
    }
}
