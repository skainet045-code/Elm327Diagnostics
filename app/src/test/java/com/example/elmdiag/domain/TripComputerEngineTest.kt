package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripComputerEngineTest {
    @Test
    fun mafIsPreferredAndProducesInstantaneousConsumption() {
        val engine = TripComputerEngine()
        val result = engine.addSample(
            TripComputerInput(
                timestampMillis = 1_000,
                speedKmh = 60.0,
                rpm = 2_000.0,
                mafGramsPerSecond = 1.0,
                mapKpa = 90.0,
                intakeAirTemperatureC = 20.0,
                engineDisplacementLiters = 1.6,
                volumetricEfficiency = 0.8
            )
        )

        assertEquals(FuelRateSource.MAF, result.fuelRateSource)
        assertEquals(1.0 / 14.7 / 745.0 * 3_600.0, result.instantaneousFuelRateLitersPerHour!!, 1e-9)
        assertEquals(result.instantaneousFuelRateLitersPerHour!! * 100.0 / 60.0,
            result.instantaneousConsumptionLitersPer100Km!!, 1e-9)
    }

    @Test
    fun prefersEcuFuelRatePidAndAppliesFuelTypeCorrection() {
        val engine = TripComputerEngine()
        engine.setFuelFlowCorrectionFactor(1.25)
        val result = engine.addSample(
            TripComputerInput(
                timestampMillis = 1_000,
                speedKmh = 60.0,
                rpm = 2_000.0,
                mafGramsPerSecond = 1.0,
                fuelRateLitersPerHour = 2.0
            )
        )

        assertEquals(FuelRateSource.FUEL_RATE_PID, result.fuelRateSource)
        assertEquals(2.5, result.instantaneousFuelRateLitersPerHour!!, 1e-9)
    }

    @Test
    fun fuelFlowCorrectionFactorScalesMafEstimateAndRejectsInvalidValues() {
        val engine = TripComputerEngine()
        val baseline = engine.addSample(TripComputerInput(1_000, 60.0, 2_000.0, mafGramsPerSecond = 1.0))
            .instantaneousFuelRateLitersPerHour!!
        engine.setFuelFlowCorrectionFactor(1.25)
        val corrected = engine.addSample(TripComputerInput(2_000, 60.0, 2_000.0, mafGramsPerSecond = 1.0))
            .instantaneousFuelRateLitersPerHour!!

        assertEquals(baseline * 1.25, corrected, 1e-9)
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            engine.setFuelFlowCorrectionFactor(0.0)
        }
    }

    @Test
    fun speedDensityRequiresExplicitEfficiencyAndUsesMapIatRpmAndDisplacement() {
        val engine = TripComputerEngine()
        val missingCalibration = engine.addSample(
            TripComputerInput(1_000, 0.0, 800.0, mapKpa = 35.0, intakeAirTemperatureC = 20.0, engineDisplacementLiters = 1.6)
        )
        assertEquals(FuelRateSource.UNAVAILABLE, missingCalibration.fuelRateSource)
        assertNull(missingCalibration.instantaneousFuelRateLitersPerHour)

        val calibrated = engine.addSample(
            TripComputerInput(
                2_000, 0.0, 800.0,
                mapKpa = 35.0,
                intakeAirTemperatureC = 20.0,
                engineDisplacementLiters = 1.6,
                volumetricEfficiency = 0.8
            )
        )
        assertEquals(FuelRateSource.SPEED_DENSITY, calibrated.fuelRateSource)
        assertNotNull(calibrated.instantaneousFuelRateLitersPerHour)
        assertTrue(calibrated.instantaneousFuelRateLitersPerHour!! > 0.0)
    }

    @Test
    fun injectorPulseEstimateRequiresKnownInjectorFlowAndCylinderCount() {
        val engine = TripComputerEngine()
        val result = engine.addSample(
            TripComputerInput(
                timestampMillis = 1_000,
                speedKmh = 0.0,
                rpm = 800.0,
                injectorPulseMillis = 3.0,
                injectorFlowCcPerMinute = 200.0,
                cylinderCount = 4
            )
        )
        assertEquals(FuelRateSource.INJECTOR_PULSE, result.fuelRateSource)
        assertEquals(0.96, result.instantaneousFuelRateLitersPerHour!!, 1e-9)
        assertNull(result.instantaneousConsumptionLitersPer100Km)
    }

    @Test
    fun integratesFuelDistanceCostAndEngineTimeAcrossShortIntervals() {
        val engine = TripComputerEngine(initialFuelPriceRublesPerLiter = 60.0)
        engine.addSample(TripComputerInput(1_000, 60.0, 2_000.0, mafGramsPerSecond = 1.0))
        val result = engine.addSample(TripComputerInput(2_000, 60.0, 2_000.0, mafGramsPerSecond = 1.0))

        val expectedFuel = (1.0 / 14.7 / 745.0 * 3_600.0) / 3_600.0
        assertEquals(60.0 / 3_600.0, result.tripDistanceKm, 1e-12)
        assertEquals(expectedFuel, result.fuelUsedLiters, 1e-12)
        assertEquals(expectedFuel * 60.0, result.tripCostRubles, 1e-12)
        assertEquals(1L, result.engineRunningSeconds)
        assertEquals(expectedFuel * 100.0 / result.tripDistanceKm, result.averageConsumptionLitersPer100Km!!, 1e-9)
    }

    @Test
    fun doesNotEstimateFuelForIntervalWhenOneEndpointHasNoValidFuelRate() {
        val engine = TripComputerEngine()
        val first = engine.addSample(TripComputerInput(1_000, 0.0, 800.0))
        assertEquals(0.0, first.fuelUsedLiters, 0.0)

        val second = engine.addSample(TripComputerInput(2_000, 0.0, 800.0, mafGramsPerSecond = 1.0))
        assertEquals(0.0, second.fuelUsedLiters, 0.0)

        val third = engine.addSample(TripComputerInput(3_000, 0.0, 800.0, mafGramsPerSecond = 1.0))
        val expectedFuel = (1.0 / 14.7 / 745.0 * 3_600.0) / 3_600.0
        assertEquals(expectedFuel, third.fuelUsedLiters, 1e-12)
    }

    @Test
    fun ignoresLargeGapsAndOutOfOrderSamplesInsteadOfFabricatingTotals() {
        val engine = TripComputerEngine()
        engine.addSample(TripComputerInput(1_000, 40.0, 1_500.0, mafGramsPerSecond = 1.0))
        val afterGap = engine.addSample(TripComputerInput(20_000, 40.0, 1_500.0, mafGramsPerSecond = 1.0))
        assertEquals(0.0, afterGap.tripDistanceKm, 0.0)
        assertEquals(0.0, afterGap.fuelUsedLiters, 0.0)

        val afterOutOfOrder = engine.addSample(TripComputerInput(15_000, 80.0, 2_000.0, mafGramsPerSecond = 2.0))
        assertEquals(0.0, afterOutOfOrder.tripDistanceKm, 0.0)
        assertEquals(0.0, afterOutOfOrder.fuelUsedLiters, 0.0)
    }

    @Test
    fun lpgCorrectionFactorAndPriceProduceCalibratedCostPerUnit() {
        val engine = TripComputerEngine()
        engine.setFuelFlowCorrectionFactor(1.25)
        engine.setFuelPriceRublesPerUnit(32.0)
        engine.addSample(TripComputerInput(1_000, 60.0, 1_500.0, mafGramsPerSecond = 1.0))
        val result = engine.addSample(TripComputerInput(2_000, 60.0, 1_500.0, mafGramsPerSecond = 1.0))

        assertTrue(result.fuelUsedLiters > 0.0)
        assertEquals(result.fuelUsedLiters * 32.0, result.tripCostRubles, 1e-9)
        assertEquals("руб/л", TripFuelType.LPG_PROPANE.priceUnit)
        assertEquals("руб/м³", TripFuelType.LPG_METHANE.priceUnit)
    }

    @Test
    fun averageSpeedUsesIntegratedTripDistanceAndElapsedTime() {
        val engine = TripComputerEngine()
        engine.addSample(TripComputerInput(1_000, 60.0, 1_500.0, mafGramsPerSecond = 1.0))
        val result = engine.addSample(TripComputerInput(2_000, 0.0, 800.0, mafGramsPerSecond = 1.0))

        assertEquals(1_000L, result.tripElapsedMillis)
        assertEquals(30.0, result.averageSpeedKmh!!, 1e-9)
    }

    @Test
    fun averageSpeedDoesNotIntegrateIntervalsWithoutTwoValidSpeedSamples() {
        val engine = TripComputerEngine()
        engine.addSample(TripComputerInput(1_000, 60.0, 1_500.0))
        val result = engine.addSample(TripComputerInput(2_000, null, 1_500.0))

        assertEquals(0L, result.tripElapsedMillis)
        org.junit.Assert.assertNull(result.averageSpeedKmh)
    }

    @Test
    fun resetClearsTripTotalsButKeepsFuelPrice() {
        val engine = TripComputerEngine(75.0)
        engine.addSample(TripComputerInput(1_000, 50.0, 1_500.0, mafGramsPerSecond = 1.0))
        engine.addSample(TripComputerInput(2_000, 50.0, 1_500.0, mafGramsPerSecond = 1.0))
        engine.resetTrip()
        val result = engine.snapshot()

        assertEquals(0.0, result.tripDistanceKm, 0.0)
        assertEquals(0.0, result.fuelUsedLiters, 0.0)
        assertEquals(0.0, result.tripCostRubles, 0.0)
        assertEquals(0L, result.engineRunningSeconds)
    }
}
