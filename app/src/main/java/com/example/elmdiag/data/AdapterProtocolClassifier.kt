package com.example.elmdiag.data

import com.example.elmdiag.domain.AdapterCapability

/**
 * Conservative interpretation of the ELM ATDPN response.
 * A selected OBD link layer does not prove OEM addressing, UDS sessions or ECU-profile support.
 */
enum class DetectedLinkProtocol {
    J1850_PWM, J1850_VPW, ISO9141_2, KWP2000_5_BAUD, KWP2000_FAST_INIT,
    CAN_11BIT_500K, CAN_29BIT_500K, CAN_11BIT_250K, CAN_29BIT_250K,
    CAN_11BIT_125K, CAN_29BIT_125K, UNKNOWN
}

data class AdapterProtocolAssessment(
    val protocolNumber: String,
    val linkProtocol: DetectedLinkProtocol,
    val capabilities: Set<AdapterCapability>,
    val explanation: String
)

object AdapterProtocolClassifier {
    private val protocols = mapOf(
        "1" to DetectedLinkProtocol.J1850_PWM, "2" to DetectedLinkProtocol.J1850_VPW,
        "3" to DetectedLinkProtocol.ISO9141_2, "4" to DetectedLinkProtocol.KWP2000_5_BAUD,
        "5" to DetectedLinkProtocol.KWP2000_FAST_INIT, "6" to DetectedLinkProtocol.CAN_11BIT_500K,
        "7" to DetectedLinkProtocol.CAN_29BIT_500K, "8" to DetectedLinkProtocol.CAN_11BIT_250K,
        "9" to DetectedLinkProtocol.CAN_29BIT_250K, "A" to DetectedLinkProtocol.CAN_11BIT_125K,
        "B" to DetectedLinkProtocol.CAN_29BIT_125K
    )

    fun assess(atdpnResponse: String): AdapterProtocolAssessment {
        val response = atdpnResponse.trim().uppercase().removePrefix("ATDPN").trim()
        val token = when {
            response.matches(Regex("[0-9A-B]")) -> response
            response.matches(Regex("A[0-9]")) -> response.drop(1)
            else -> ""
        }
        val protocol = protocols[token]
        if (protocol == null) return AdapterProtocolAssessment(
            token, DetectedLinkProtocol.UNKNOWN, emptySet(),
            "Протокол не распознан. Возможности адаптера не предполагаются."
        )

        val capabilities = buildSet {
            add(AdapterCapability.ELM327_OBD2)
            if (protocol == DetectedLinkProtocol.J1850_PWM || protocol == DetectedLinkProtocol.J1850_VPW)
                add(AdapterCapability.J1850)
            if (protocol == DetectedLinkProtocol.ISO9141_2 ||
                protocol == DetectedLinkProtocol.KWP2000_5_BAUD ||
                protocol == DetectedLinkProtocol.KWP2000_FAST_INIT) add(AdapterCapability.KLINE)
        }
        val explanation = when (protocol) {
            DetectedLinkProtocol.J1850_PWM, DetectedLinkProtocol.J1850_VPW ->
                "Определён протокол J1850. Это не подтверждает поддержку OEM-команд."
            DetectedLinkProtocol.ISO9141_2, DetectedLinkProtocol.KWP2000_5_BAUD,
            DetectedLinkProtocol.KWP2000_FAST_INIT ->
                "Определён K-Line/KWP-подобный протокол. Совместимость конкретного ЭБУ не подтверждена."
            else -> "Определён CAN-протокол OBD-II. Сам по себе он не подтверждает поддержку UDS/OEM-диагностики."
        }
        return AdapterProtocolAssessment(token, protocol, capabilities, explanation)
    }
}
