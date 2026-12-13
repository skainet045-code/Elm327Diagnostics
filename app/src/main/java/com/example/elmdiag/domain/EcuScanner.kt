package com.example.elmdiag.domain

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Read-only ECU discovery over ELM327 text transports.
 *
 * ECU roles inferred from common CAN response identifiers are hints only: OEM
 * addressing is not universal and a responding identifier does not prove a module's
 * actual function. K-Line probes use only the read-only OBD support query 0100.
 */
class EcuScanner(private val protocol: ElmProtocol) {

    enum class Bus { CAN_11_BIT, CAN_29_BIT, K_LINE }

    data class Ecu(
        val bus: Bus,
        val requestHeader: String,
        val responseHeader: String?,
        val label: String,
        val response: String
    )

    /**
     * Temporarily enables verbose headers and long messages, then probes the selected bus.
     * Adapter display settings are restored even if a probe fails or the scan is cancelled.
     * This method intentionally does not start diagnostic/programming sessions,
     * send TesterPresent, clear DTCs, or write ECU data.
     */
    suspend fun scan(protocolNumber: Int): List<Ecu> {
        require(protocolNumber in 3..9) { "Supported discovery protocols are 3 through 9" }
        try {
            protocol.executeSequence(listOf("ATH1", "ATS0", "ATAL"))

            return when (protocolNumber) {
                6, 8 -> scanCan11()
                7, 9 -> scanCan29()
                3, 4, 5 -> scanKLine()
                else -> emptyList()
            }
        } finally {
            // Do not leave verbose headers / long-message mode enabled for normal polling.
            withContext(NonCancellable) {
                if (protocol.isTransportConnected()) {
                    protocol.executeSequence(listOf("ATH0", "ATAL0"))
                }
            }
        }
    }

    private suspend fun scanCan11(): List<Ecu> {
        val response = protocol.executeSequence(
            listOf("ATSH7DF", "0100"),
            cleanupCommands = listOf("ATAR")
        ).getOrNull(1)?.response.orEmpty()
        // A CAN response header alone is not proof of an ECU reply. Require
        // either positive Mode 01 PID support (41 00) or a service-level
        // negative response (7F 01) after the optional ISO-TP length byte.
        val ids = Regex("""(?i)(7E[8-9A-F])\s*(?:[0-9A-F]{2}\s*)?(?:41\s*00|7F\s*01)""")
            .findAll(response)
            .map { it.groupValues[1].uppercase() }.distinct().toList()
        return ids.map { responseId ->
            val index = responseId.last().digitToInt(16) - 8
            Ecu(
                bus = Bus.CAN_11_BIT,
                requestHeader = "7E" + index.toString(16).uppercase(),
                responseHeader = responseId,
                label = CAN_ROLE_HINTS[index],
                response = response
            )
        }
    }

    private suspend fun scanCan29(): List<Ecu> {
        // ISO 15765-4 functional request for 29-bit addressing. The responding
        // physical address is learned from the ECU's 18DAF1xx response header.
        val response = protocol.executeSequence(
            listOf("ATSH18DB33F1", "0100"),
            cleanupCommands = listOf("ATAR")
        ).getOrNull(1)?.response.orEmpty()
        // Require an actual OBD service response after the responder's
        // physical address; a stray header/frame is not an ECU discovery.
        val ids = Regex("""(?i)(18DAF1[0-9A-F]{2})\s*(?:[0-9A-F]{2}\s*)?(?:41\s*00|7F\s*01)""")
            .findAll(response)
            .map { it.groupValues[1].uppercase() }.distinct().toList()
        return ids.map { responseId ->
            val target = responseId.takeLast(2)
            Ecu(
                bus = Bus.CAN_29_BIT,
                requestHeader = "18DA" + target + "F1",
                responseHeader = responseId,
                label = "ЭБУ (29-bit, адрес $target)",
                response = response
            )
        }
    }

    private suspend fun scanKLine(): List<Ecu> {
        val addresses = listOf(
            "10" to "Двигатель",
            "18" to "АКПП",
            "28" to "ABS/ESP",
            "40" to "Электропакет / BCM",
            "58" to "SRS / подушки",
            "60" to "Приборная панель"
        )
        return buildList {
            for ((address, label) in addresses) {
                val header = "81" + address + "F1"
                val response = protocol.executeSequence(
                    listOf("ATSH$header", "0100"),
                    cleanupCommands = listOf("ATAR")
                ).getOrNull(1)?.response.orEmpty()
                // Headers may precede the ECU payload when ATH1 is enabled.
                // Search for the service response anywhere instead of requiring
                // a bare 7F 01 response at character zero.
                val hasPositiveReply = Regex("""(?i)41\s*00""").containsMatchIn(response)
                val hasNegativeReply = Regex("""(?i)7F\s*01""").containsMatchIn(response)
                if (hasPositiveReply || hasNegativeReply) {
                    add(
                        Ecu(
                            bus = Bus.K_LINE,
                            requestHeader = header,
                            responseHeader = null,
                            label = label,
                            response = response
                        )
                    )
                }
            }
        }
    }

    private companion object {
        val CAN_ROLE_HINTS = listOf(
            "Двигатель", "АКПП", "ABS/ESP", "SRS / подушки",
            "Приборная панель", "Кузовная электроника / BCM",
            "Климат / ЭУР", "Гибрид / ВВБ"
        )
    }
}
