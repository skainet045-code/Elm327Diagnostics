package com.example.elmdiag.domain

/**
 * Removes personal vehicle/network identifiers from support logs before sharing.
 * OBD Mode 09 PID 02 and UDS DID F190 return VIN bytes as hexadecimal payloads,
 * so redaction must cover the protocol envelopes as well as plain-text VINs.
 */
object SupportLogRedactor {
    private val mode09VinResponse =
        Regex("""(?i)(49\\s*02\\s*01\\s*)(?:[0-9A-F]{2}\\s*){17}""")
    private val udsVinResponse =
        Regex("""(?i)(62\\s*F1\\s*90\\s*)(?:[0-9A-F]{2}\\s*){17}""")
    private val textVin = Regex("""(?i)\\b[A-HJ-NPR-Z0-9]{17}\\b""")
    private val ipv4 = Regex("""\\b(?:[0-9]{1,3}\\.){3}[0-9]{1,3}\\b""")
    private val macAddress = Regex("""(?i)\\b(?:[0-9A-F]{2}:){5}[0-9A-F]{2}\\b""")

    fun redact(value: String): String {
        var result = mode09VinResponse.replace(value) { it.groupValues[1] + "[VIN скрыт]" }
        result = udsVinResponse.replace(result) { it.groupValues[1] + "[VIN скрыт]" }
        result = textVin.replace(result, "[VIN скрыт]")
        result = ipv4.replace(result, "[IP скрыт]")
        result = macAddress.replace(result, "[MAC скрыт]")
        return result
    }
}
