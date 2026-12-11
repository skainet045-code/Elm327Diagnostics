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
        return (command.trim() + '\r').toByteArray(Charsets.US_ASCII)
    }
}
