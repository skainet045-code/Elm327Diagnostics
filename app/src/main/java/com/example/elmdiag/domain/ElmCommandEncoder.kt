package com.example.elmdiag.domain

/**
 * Encodes one ELM327 text command for serial transports.
 *
 * ELM adapters terminate commands with a single carriage return (CR, 0x0D).
 * Keep this framing in one place so USB, Bluetooth and Wi-Fi transports send
 * identical command bytes.
 */
object ElmCommandEncoder {
    fun encode(command: String): ByteArray {
        require(command.isNotBlank()) { "Command must not be empty" }
        require(command.all { it.code in 0x20..0x7E }) {
            "ELM commands must contain printable ASCII characters only"
        }
        return (command.trim() + '\r').toByteArray(Charsets.US_ASCII)
    }
}
