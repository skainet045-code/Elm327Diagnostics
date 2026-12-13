package com.example.elmdiag.data

import org.junit.Assert.*
import org.junit.Test

class MaintenanceTrackerTest {
    @Test fun computesRemainingDistanceAndHoursFromConfiguredServiceBaseline() {
        val result = MaintenanceTracker.evaluate(
            listOf(
                ServiceInterval("engine-oil", "Масло ДВС", intervalKilometers = 10_000, lastServiceOdometerKm = 50_000),
                ServiceInterval("spark", "Свечи", intervalEngineHours = 200.0, lastServiceEngineHours = 1_000.0)
            ),
            currentOdometerKm = 57_500,
            observedEngineHours = 1_150.0
        )
        assertEquals(2_500L, result.first { it.itemId == "engine-oil" }.remainingKilometers)
        assertEquals(50.0, result.first { it.itemId == "spark" }.remainingEngineHours!!, 0.001)
        assertFalse(result.any { it.due })
    }

    @Test fun unknownIntervalsAndMissingEcuCountersStayUnconfigured() {
        val result = MaintenanceTracker.evaluate(
            listOf(ServiceInterval("gearbox", "Масло АКПП")),
            currentOdometerKm = null,
            observedEngineHours = null
        ).single()
        assertFalse(result.configured)
        assertFalse(result.due)
        assertNull(result.progressPercent)
    }

    @Test fun overdueServiceIsClampedToZeroAndMarkedDue() {
        val result = MaintenanceTracker.evaluate(
            listOf(ServiceInterval("filter", "Фильтр", intervalKilometers = 10_000, lastServiceOdometerKm = 1_000)),
            currentOdometerKm = 12_000,
            observedEngineHours = null
        ).single()
        assertEquals(0L, result.remainingKilometers)
        assertTrue(result.due)
    }

    @Test fun runtimeAccumulatorCountsOnlyEcuReportedDeltasAndHandlesNewEngineStart() {
        val first = EngineRuntimeAccumulator.update(ObservedEngineRuntime(), 3_600)
        val second = EngineRuntimeAccumulator.update(first, 3_660)
        val restarted = EngineRuntimeAccumulator.update(second, 45)
        assertEquals(3_705L, restarted.totalObservedSeconds)
        assertEquals(45L, restarted.previousSinceStartSeconds)
    }

    @Test fun invalidRuntimeCounterIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            EngineRuntimeAccumulator.update(ObservedEngineRuntime(), 65_536)
        }
    }
}
