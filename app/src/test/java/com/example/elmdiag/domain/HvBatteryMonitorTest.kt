package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class HvBatteryMonitorTest {
    @Test fun computesCellImbalanceFromValidExtremes() {
        assertEquals(16, HvBatterySnapshot.simulatorFixture().cellImbalanceMv)
    }

    @Test fun simulatorFixtureIsExplicitlyMarkedSynthetic() {
        assertEquals(true, HvBatterySnapshot.simulatorFixture().isSimulatorData)
    }

    @Test fun rejectsImpossiblePercentagesAndCellRanges() {
        assertNotNull(HvBatterySnapshot(101.0, null, null, null, emptyList()).validate())
        assertNotNull(HvBatterySnapshot(50.0, 80.0, 3700, 3600, emptyList()).validate())
        assertNull(HvBatterySnapshot.simulatorFixture().validate())
    }
}
