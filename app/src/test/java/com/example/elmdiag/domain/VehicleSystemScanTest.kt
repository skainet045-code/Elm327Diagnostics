package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VehicleSystemScanTest {
    @Test fun candidatesUseOnlyTheDocumentedElevenBitObdRange() {
        assertEquals(8, VehicleSystemScan.candidates.size)
        assertEquals("7E0", VehicleSystemScan.candidates.first().requestCanId)
        assertEquals("7E8", VehicleSystemScan.candidates.first().responseCanId)
        assertEquals("7E7", VehicleSystemScan.candidates.last().requestCanId)
        assertEquals("7EF", VehicleSystemScan.candidates.last().responseCanId)
    }

    @Test fun onlyKnownElevenBitCanSpeedsAreEnabled() {
        assertEquals("6", VehicleSystemScan.protocolSelectionFor11BitCan("6"))
        assertEquals("8", VehicleSystemScan.protocolSelectionFor11BitCan("8"))
        assertNull(VehicleSystemScan.protocolSelectionFor11BitCan("7"))
        assertNull(VehicleSystemScan.protocolSelectionFor11BitCan("9"))
        assertNull(VehicleSystemScan.protocolSelectionFor11BitCan("0"))
    }
}
