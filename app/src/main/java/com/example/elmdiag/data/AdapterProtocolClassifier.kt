package com.example.elmdiag.data

import com.example.elmdiag.domain.AdapterCapability

/**
 * Conservative interpretation of the ELM ATDPN response.
 * A selected OBD link layer does not prove OEM addressing, UDS sessions or ECU-profile support.
 */
enum class DetectedLinkProtocol {
    J1850_PWM, J1850_VPW, ISO9141_2, KWP2000_5_BAUD, KWP2000_FAST_INIT,
    CAN_11BIT_500K, CAN_29BIT_500K, CAN_11BIT_250K, CAN_29BIT_250K,
    J1939_29BIT_250K, USER_CAN_1, USER_CAN_2, UNKNOWN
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
        "9" to DetectedLinkProtocol.CAN_29BIT_250K,
        "A" to DetectedLinkProtocol.J1939_29BIT_250K,
        "B" to DetectedLinkProtocol.USER_CAN_1, "C" to DetectedLinkProtocol.USER_CAN_2
    )

    fun assess(atdpnResponse: String): AdapterProtocolAssessment {
        val response = atdpnResponse.trim().uppercase().removePrefix("ATDPN").trim()
        val token = when {
            response.matches(Regex("[0-9A-C]")) -> response
            response.matches(Regex("A[0-9A-C]")) -> response.drop(1)
            else -> ""
        }
        val protocol = protocols[token]
        if (protocol == null) return AdapterProtocolAssessment(
            token, DetectedLinkProtocol.UNKNOWN, emptySet(),
            "Протокол не распознан. Возможности адаптера не предполагаются."
        )

        val capabilities = buildSet {
            when (protocol) {
                DetectedLinkProtocol.J1850_PWM, DetectedLinkProtocol.J1850_VPW -> {
                    add(AdapterCapability.ELM327_OBD2)
                    add(AdapterCapability.J1850)
                }
                DetectedLinkProtocol.ISO9141_2, DetectedLinkProtocol.KWP2000_5_BAUD,
                DetectedLinkProtocol.KWP2000_FAST_INIT -> {
                    add(AdapterCapability.ELM327_OBD2)
                    add(AdapterCapability.KLINE)
                }
                DetectedLinkProtocol.CAN_11BIT_500K, DetectedLinkProtocol.CAN_29BIT_500K,
                DetectedLinkProtocol.CAN_11BIT_250K, DetectedLinkProtocol.CAN_29BIT_250K ->
                    add(AdapterCapability.ELM327_OBD2)
                DetectedLinkProtocol.J1939_29BIT_250K ->
                    add(AdapterCapability.HEAVY_DUTY_J1939)
                DetectedLinkProtocol.USER_CAN_1, DetectedLinkProtocol.USER_CAN_2,
                DetectedLinkProtocol.UNKNOWN -> Unit
            }
        }
        val explanation = when (protocol) {
            DetectedLinkProtocol.J1850_PWM, DetectedLinkProtocol.J1850_VPW ->
                "Определён протокол J1850 OBD-II. Это не подтверждает поддержку OEM-команд."
            DetectedLinkProtocol.ISO9141_2, DetectedLinkProtocol.KWP2000_5_BAUD,
            DetectedLinkProtocol.KWP2000_FAST_INIT ->
                "Определён K-Line/KWP-подобный протокол OBD-II. Совместимость конкретного ЭБУ не подтверждена."
            DetectedLinkProtocol.J1939_29BIT_250K ->
                "Определён SAE J1939 (CAN 29 бит, 250 кбит/с). Возможности конкретного ЭБУ и OEM-процедуры не предполагаются."
            DetectedLinkProtocol.USER_CAN_1, DetectedLinkProtocol.USER_CAN_2 ->
                "Определён пользовательский CAN-профиль ELM. Настройки шины могут быть изменены; OBD-II/UDS-возможности не предполагаются."
            else -> "Определён стандартный CAN-протокол OBD-II. Сам по себе он не подтверждает поддержку UDS/OEM-диагностики."
        }
        return AdapterProtocolAssessment(token, protocol, capabilities, explanation)
    }
}
