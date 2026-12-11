package com.example.elmdiag.domain

/**
 * One Classical CAN data frame. Standard and extended identifiers are represented
 * explicitly; callers must not infer identifier width from the numeric value.
 */
data class CanFrame(
    val identifier: Int,
    val data: ByteArray,
    val isExtendedId: Boolean = false
) {
    init {
        val maximumIdentifier = if (isExtendedId) 0x1FFFFFFF else 0x7FF
        require(identifier in 0..maximumIdentifier) {
            if (isExtendedId) "Extended CAN identifier must be 29-bit"
            else "Standard CAN identifier must be 11-bit"
        }
        require(data.size <= 8) { "Classical CAN payload cannot exceed 8 bytes" }
    }
}
