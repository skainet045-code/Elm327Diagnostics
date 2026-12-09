package com.example.elmdiag.data

/**
 * Conservative interpretation of the ELM ATDPN response.
 *
 * A protocol number identifies the selected OBD link layer only. It does not prove
 * that the adapter supports OEM addressing, UDS services, extended sessions or
 * multi-frame handling required by a particular ECU profile.
 */
enum class DetectedLinkProtocol {
    J1850_PWM,
    J1850_VPW,
    ISO9141_2,
    KWP2000_5_BAUD,
    KWP2000_FAST_INIT,
    CAN_11BIT_500K,
    CAN_29BIT_500K,
    CAN_11BIT_250K,
    CAN_29BIT_250K,
    CAN_11BIT_125K,
    CAN_29BIT_125K,
    UNKNOWN
}

data class AdapterProtocolAssessment(
    val protocolNumber: String,
    val linkProtocol: DetectedLinkProtocol,
    val capabilities: Set<AdapterCapability>,
    val explanation: String
)

object AdapterProtocolClassifier {
    private val protocols = mapOf(
        "1" to DetectedLinkProtocol.J1850_PWM,
        "2" to DetectedLinkProtocol.J1850_VPW,
        "3" to DetectedLinkProtocol.ISO9141_2,
        "4" to DetectedLinkProtocol.KWP2000_5_BAUD,
        "5" to DetectedLinkProtocol.KWP2000_FAST_INIT,
        "6" to DetectedLinkProtocol.CAN_11BIT_500K,
        "7" to DetectedLinkProtocol.CAN_29BIT_500K,
        "8" to DetectedLinkProtocol.CAN_11BIT_250K,
        "9" to DetectedLinkProtocol.CAN_29BIT_250K,
        "A" to DetectedLinkProtocol.CAN_11BIT_125K,
        "B" to DetectedLinkProtocol.CAN_29BIT_125K
    )

    fun assess(atdpnResponse: String): AdapterProtocolAssessment {
        val token = atdpnResponse.trim()
            .uppercase()
            .removePrefix("ATDPN")
            .trim()
            .removePrefix("A")
            .takeLast(1)
        val protocol = protocols[token]
        if (protocol == null) {
            return AdapterProtocolAssessment(
                protocolNumber = token,
                linkProtocol = DetectedLinkProtocol.UNKNOWN,
                capabilities = emptySet(),
                explanation = "Протокол не распознан. Возможности адаптера не предполагаются."
            )
        }

        val capabilities = buildSet {
            add(AdapterCapability.ELM327_OBD2)
            if (protocol == DetectedLinkProtocol.J1850_PWM ||
                protocol == DetectedLinkProtocol.J1850_VPW
            ) add(AdapterCapability.J1850)
            if (protocol == DetectedLinkProtocol.ISO9141_2 ||
                protocol == DetectedLinkProtocol.KWP2000_5_BAUD ||
                protocol == DetectedLinkProtocol.KWP2000_FAST_INIT
            ) add(AdapterCapability.KLINE)
        }

        return AdapterProtocolAssessment(
            protocolNumber = token,
            linkProtocol = protocol,
            capabilities = capabilities,
            explanation = when (protocol) {
                DetectedLinkProtocol.J1850_PWM, DetectedLinkProtocol.J1850_VPW ->
                    "Определён протокол J1850. Это не подтверждает поддержку OEM-команд."
                DetectedLinkProtocol.ISO9141_2, DetectedLinkProtocol.KWP2000_5_BAUD,
                DetectedLinkProtocol.KWP2000_FAST_INIT ->
                    "Определён K-Line/KWP-подобный протокол. Совместимость конкретного ЭБУ не подтверждена."
                else ->
                    "Определён CAN-протокол OBD-II. Сам по себе он не подтверждает поддержку UDS/OEM-диагностики."
            }
        )
    }
}
