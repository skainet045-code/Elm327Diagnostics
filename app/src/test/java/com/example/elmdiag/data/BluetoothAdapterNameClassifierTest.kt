package com.example.elmdiag.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BluetoothAdapterNameClassifierTest {
    @Test
    fun recognizesCommonObdAdapterNames() {
        listOf("OBD2", "obdii", "ELM327", "V-LINK", "vLinker", "Veepeak BLE", "KONNWEI").forEach {
            assertTrue("$it should be prioritized as a likely OBD adapter",
                BluetoothAdapterNameClassifier.isLikelyObdAdapter(it))
        }
    }

    @Test
    fun doesNotPrioritizeUnrelatedOrBlankBluetoothNames() {
        listOf("", "   ", "Car Audio", "Headphones", "Pixel Watch").forEach {
            assertFalse("$it should not be prioritized as an OBD adapter",
                BluetoothAdapterNameClassifier.isLikelyObdAdapter(it))
        }
    }

    @Test
    fun matchingIsCaseInsensitiveAndIgnoresOuterWhitespace() {
        assertTrue(BluetoothAdapterNameClassifier.isLikelyObdAdapter("  obd2  "))
    }
}
