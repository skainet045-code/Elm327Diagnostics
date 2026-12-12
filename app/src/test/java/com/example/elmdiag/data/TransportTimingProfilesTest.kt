package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransportTimingProfilesTest {
    @Test
    fun pollingGroupsRespectTheirConfiguredIntervals() {
        assertTrue(isPollingGroupDue(nowMillis = 1_000L, lastPollMillis = null, intervalMillis = 250L))
        assertFalse(isPollingGroupDue(nowMillis = 1_249L, lastPollMillis = 1_000L, intervalMillis = 250L))
        assertTrue(isPollingGroupDue(nowMillis = 1_250L, lastPollMillis = 1_000L, intervalMillis = 250L))
        assertFalse(isPollingGroupDue(nowMillis = 999L, lastPollMillis = 1_000L, intervalMillis = 250L))
    }

    @Test
    fun responsiveProfileKeepsCurrentEveryCycleBehavior() {
        assertEquals(0L, PollingRateProfile.RESPONSIVE.priorityIntervalMillis)
        assertEquals(0L, PollingRateProfile.RESPONSIVE.backgroundIntervalMillis)
        assertEquals(0L, PollingRateProfile.RESPONSIVE.customIntervalMillis)
    }

    @Test
    fun balancedAndEconomyProfilesThrottleBackgroundGroupsMoreThanPriority() {
        assertTrue(PollingRateProfile.BALANCED.backgroundIntervalMillis >
            PollingRateProfile.BALANCED.priorityIntervalMillis)
        assertTrue(PollingRateProfile.ECONOMY.backgroundIntervalMillis >
            PollingRateProfile.ECONOMY.priorityIntervalMillis)
        assertTrue(PollingRateProfile.ECONOMY.backgroundIntervalMillis >
            PollingRateProfile.BALANCED.backgroundIntervalMillis)
    }

    @Test
    fun adapterTimeoutProfilesProvideIncreasingResponseBudgets() {
        assertEquals(5_000, AdapterTimeoutProfile.QUICK.responseTimeoutMillis)
        assertEquals(8_000, AdapterTimeoutProfile.STANDARD.responseTimeoutMillis)
        assertEquals(15_000, AdapterTimeoutProfile.PATIENT.responseTimeoutMillis)
    }
}
