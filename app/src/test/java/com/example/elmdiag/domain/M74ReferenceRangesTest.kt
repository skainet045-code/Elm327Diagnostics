package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class M74ReferenceRangesTest {
    @Test
    fun exposesRequestedWarmIdleRanges() {
        assertEquals("800–880 об/мин", M74ReferenceRanges.forPid("VAZ_KWP_RPM")?.display())
        assertEquals("85–102 °C", M74ReferenceRanges.forPid("VAZ_KWP_COOLANT")?.display())
        assertEquals("13.6–14.4 В", M74ReferenceRanges.forPid("VAZ_KWP_VOLTAGE")?.display())
        assertEquals("8.5–11.0 кг/ч", M74ReferenceRanges.forPid("VAZ_KWP_MAF")?.display())
        assertEquals("0–0 %", M74ReferenceRanges.forPid("VAZ_KWP_THROTTLE")?.display())
        assertEquals("6–14 ° ПКВ", M74ReferenceRanges.forPid("VAZ_KWP_IGNITION")?.display())
    }

    @Test
    fun classifiesOutOfRangeValuesAndLeavesUnknownSensorsUnclassified() {
        assertEquals(M74RangeStatus.NORMAL, M74ReferenceRanges.status("VAZ_KWP_RPM", 867.0))
        assertEquals(M74RangeStatus.WARNING, M74ReferenceRanges.status("VAZ_KWP_THROTTLE", 0.8))
        assertEquals(M74RangeStatus.WARNING, M74ReferenceRanges.status("VAZ_KWP_RPM", 900.0))
        assertEquals(M74RangeStatus.CRITICAL, M74ReferenceRanges.status("VAZ_KWP_RPM", 1_100.0))
        assertNull(M74ReferenceRanges.status("VAZ_KWP_INTAKE_TEMP", 20.0))
    }
}
