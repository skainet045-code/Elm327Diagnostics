package com.example.elmdiag.data

import java.util.UUID

/** Platform-independent view of a discovered GATT characteristic. */
internal data class BleGattCharacteristicDescriptor(
    val serviceUuid: UUID,
    val characteristicUuid: UUID,
    val properties: Int
)

internal data class BleGattProfile(
    val serviceUuid: UUID,
    val writeUuid: UUID,
    val notifyUuid: UUID
)

/**
 * Prefers configured/NUS/ELM clone service UUIDs, then scans every service.
 * Characteristic roles are inferred from GATT properties, never UUID suffixes.
 */
internal object BleGattProfileSelector {
    const val PROPERTY_WRITE_NO_RESPONSE = 0x04
    const val PROPERTY_WRITE = 0x08
    const val PROPERTY_NOTIFY = 0x10
    const val PROPERTY_INDICATE = 0x20

    private val nus = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
    private val fff0 = UUID.fromString("0000FFF0-0000-1000-8000-00805F9B34FB")
    private val ffe0 = UUID.fromString("0000FFE0-0000-1000-8000-00805F9B34FB")

    fun select(
        characteristics: List<BleGattCharacteristicDescriptor>,
        preferredServiceUuid: UUID? = null,
        preferredWriteUuid: UUID? = null,
        preferredNotifyUuid: UUID? = null
    ): BleGattProfile? {
        val services = characteristics.map { it.serviceUuid }.distinct()
        val priority = listOfNotNull(preferredServiceUuid, nus, fff0, ffe0)
            .distinct()
        val orderedServices = priority.filter { it in services } + services.filterNot { it in priority }
        for (service in orderedServices) {
            val entries = characteristics.filter { it.serviceUuid == service }
            val writers = entries.filter {
                it.properties and (PROPERTY_WRITE or PROPERTY_WRITE_NO_RESPONSE) != 0
            }.sortedByDescending {
                if (it.characteristicUuid == preferredWriteUuid) 1 else 0
            }
            val notifiers = entries.filter {
                it.properties and (PROPERTY_NOTIFY or PROPERTY_INDICATE) != 0
            }.sortedByDescending {
                if (it.characteristicUuid == preferredNotifyUuid) 1 else 0
            }
            val pair = writers.firstNotNullOfOrNull { tx ->
                notifiers.firstOrNull { rx -> rx.characteristicUuid != tx.characteristicUuid }
                    ?.let { rx -> tx to rx }
            } ?: run {
                val shared = writers.firstOrNull { tx ->
                    notifiers.any { it.characteristicUuid == tx.characteristicUuid }
                } ?: continue
                shared to shared
            }
            return BleGattProfile(service, pair.first.characteristicUuid, pair.second.characteristicUuid)
        }
        return null
    }
}
