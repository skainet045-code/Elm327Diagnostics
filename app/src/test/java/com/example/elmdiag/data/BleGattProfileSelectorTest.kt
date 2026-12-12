package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.util.UUID

class BleGattProfileSelectorTest {
    private fun uuid(value: String) = UUID.fromString(value)
    private val fff0 = uuid("0000FFF0-0000-1000-8000-00805F9B34FB")
    private val fff1 = uuid("0000FFF1-0000-1000-8000-00805F9B34FB")
    private val fff2 = uuid("0000FFF2-0000-1000-8000-00805F9B34FB")
    private val ffe0 = uuid("0000FFE0-0000-1000-8000-00805F9B34FB")
    private val ffe1 = uuid("0000FFE1-0000-1000-8000-00805F9B34FB")

    @Test fun discoversFff0RolesFromPropertiesRatherThanCharacteristicSuffix() {
        val result = BleGattProfileSelector.select(listOf(
            BleGattCharacteristicDescriptor(fff0, fff1, BleGattProfileSelector.PROPERTY_NOTIFY),
            BleGattCharacteristicDescriptor(fff0, fff2, BleGattProfileSelector.PROPERTY_WRITE)
        ))
        assertNotNull(result)
        assertEquals(fff0, result!!.serviceUuid)
        assertEquals(fff2, result.writeUuid)
        assertEquals(fff1, result.notifyUuid)
    }

    @Test fun supportsFfe0SingleDuplexCharacteristic() {
        val result = BleGattProfileSelector.select(listOf(
            BleGattCharacteristicDescriptor(
                ffe0, ffe1,
                BleGattProfileSelector.PROPERTY_WRITE_NO_RESPONSE or BleGattProfileSelector.PROPERTY_NOTIFY
            )
        ))
        assertNotNull(result)
        assertEquals(ffe1, result!!.writeUuid)
        assertEquals(ffe1, result.notifyUuid)
    }

    @Test fun discoversUnknownServiceByGattProperties() {
        val service = uuid("12345678-1234-5678-1234-56789ABCDEF0")
        val tx = uuid("12345678-1234-5678-1234-56789ABCDEF1")
        val rx = uuid("12345678-1234-5678-1234-56789ABCDEF2")
        val result = BleGattProfileSelector.select(listOf(
            BleGattCharacteristicDescriptor(service, tx, BleGattProfileSelector.PROPERTY_WRITE_NO_RESPONSE),
            BleGattCharacteristicDescriptor(service, rx, BleGattProfileSelector.PROPERTY_INDICATE)
        ))
        assertNotNull(result)
        assertEquals(service, result!!.serviceUuid)
        assertEquals(tx, result.writeUuid)
        assertEquals(rx, result.notifyUuid)
    }

    @Test fun automaticallyFindsAnyNotifyAndWritePairOnTheSelectedDevice() {
        val vendorService = uuid("ABCD0001-1234-5678-1234-56789ABCDEF0")
        val writeCharacteristic = uuid("ABCD0002-1234-5678-1234-56789ABCDEF0")
        val notifyCharacteristic = uuid("ABCD0003-1234-5678-1234-56789ABCDEF0")
        val result = BleGattProfileSelector.select(listOf(
            BleGattCharacteristicDescriptor(
                vendorService, uuid("ABCD0004-1234-5678-1234-56789ABCDEF0"),
                BleGattProfileSelector.PROPERTY_READ
            ),
            BleGattCharacteristicDescriptor(
                vendorService, writeCharacteristic,
                BleGattProfileSelector.PROPERTY_WRITE or BleGattProfileSelector.PROPERTY_WRITE_NO_RESPONSE
            ),
            BleGattCharacteristicDescriptor(
                vendorService, notifyCharacteristic,
                BleGattProfileSelector.PROPERTY_NOTIFY
            )
        ))
        assertNotNull(result)
        assertEquals(vendorService, result!!.serviceUuid)
        assertEquals(writeCharacteristic, result.writeUuid)
        assertEquals(notifyCharacteristic, result.notifyUuid)
    }

    @Test fun rejectsServicesWithoutNotifyAndWritePair() {
        assertNull(BleGattProfileSelector.select(listOf(
            BleGattCharacteristicDescriptor(fff0, fff1, BleGattProfileSelector.PROPERTY_READ)
        )))
    }

    @Test fun prefersConfiguredNusServiceWhenAvailable() {
        val nus = uuid("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
        val tx = uuid("6E400002-B5A3-F393-E0A9-E50E24DCCA9E")
        val rx = uuid("6E400003-B5A3-F393-E0A9-E50E24DCCA9E")
        val result = BleGattProfileSelector.select(listOf(
            BleGattCharacteristicDescriptor(fff0, fff2, BleGattProfileSelector.PROPERTY_WRITE),
            BleGattCharacteristicDescriptor(fff0, fff1, BleGattProfileSelector.PROPERTY_NOTIFY),
            BleGattCharacteristicDescriptor(nus, tx, BleGattProfileSelector.PROPERTY_WRITE),
            BleGattCharacteristicDescriptor(nus, rx, BleGattProfileSelector.PROPERTY_NOTIFY)
        ), preferredServiceUuid = nus, preferredWriteUuid = tx, preferredNotifyUuid = rx)
        assertEquals(nus, result!!.serviceUuid)
        assertEquals(tx, result.writeUuid)
        assertEquals(rx, result.notifyUuid)
    }
}
