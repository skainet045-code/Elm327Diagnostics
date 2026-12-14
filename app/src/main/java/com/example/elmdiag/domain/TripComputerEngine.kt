package com.example.elmdiag.domain

enum class FuelRateSource { FUEL_RATE_PID, MAF, SPEED_DENSITY, INJECTOR_PULSE, UNAVAILABLE }

data class TripComputerInput(
    val timestampMillis: Long,
    val speedKmh: Double?,
    val rpm: Double?,
    val mafGramsPerSecond: Double? = null,
    val mapKpa: Double? = null,
    val intakeAirTemperatureC: Double? = null,
    val engineDisplacementLiters: Double? = null,
    val volumetricEfficiency: Double? = null,
    val injectorPulseMillis: Double? = null,
    val injectorFlowCcPerMinute: Double? = null,
    val cylinderCount: Int? = null,
    val fuelRateLitersPerHour: Double? = null
)

data class TripComputerSnapshot(
    val instantaneousFuelRateLitersPerHour: Double?,
    val instantaneousConsumptionLitersPer100Km: Double?,
    val averageConsumptionLitersPer100Km: Double?,
    val tripDistanceKm: Double,
    val fuelUsedLiters: Double,
    val tripCostRubles: Double,
    val engineRunningSeconds: Long,
    val averageSpeedKmh: Double?,
    val tripElapsedMillis: Long,
    val fuelRateSource: FuelRateSource
)

/**
 * Offline trip-computer calculations.
 *
 * ECU Fuel Rate PID 5E is preferred when present; MAF is the fallback estimate.
 * Speed-density is an estimate that requires engine
 * displacement and an explicitly supplied volumetric-efficiency assumption. Injector
 * pulse calculation requires a known injector flow rate and cylinder count. No missing
 * vehicle calibration is silently guessed.
 */
class TripComputerEngine(
    initialFuelPriceRublesPerLiter: Double = 0.0,
    private val stoichiometricAirFuelRatio: Double = 14.7,
    private val fuelDensityGramsPerLiter: Double = 745.0
) {
    private var fuelPrice = initialFuelPriceRublesPerLiter
    private var fuelFlowCorrectionFactor = 1.0
    private var previous: TripComputerInput? = null
    private var distanceKm = 0.0
    private var fuelUsedLiters = 0.0
    private var engineRunningMillis = 0L
    private var tripElapsedMillis = 0L
    private var lastFuelRateLitersPerHour: Double? = null
    private var lastSpeedKmh: Double? = null

    init {
        require(fuelPrice.isFinite() && fuelPrice >= 0.0)
        require(stoichiometricAirFuelRatio.isFinite() && stoichiometricAirFuelRatio > 0.0)
        require(fuelDensityGramsPerLiter.isFinite() && fuelDensityGramsPerLiter > 0.0)
    }

    fun setFuelPriceRublesPerLiter(value: Double) = setFuelPriceRublesPerUnit(value)

    fun setFuelPriceRublesPerUnit(value: Double) {
        require(value.isFinite() && value >= 0.0)
        fuelPrice = value
    }

    /** User-calibrated multiplier for fuel-specific flow (e.g. LPG vs gasoline-equivalent MAF). */
    fun setFuelFlowCorrectionFactor(value: Double) {
        require(value.isFinite() && value in 0.1..3.0)
        fuelFlowCorrectionFactor = value
    }

    fun addSample(input: TripComputerInput): TripComputerSnapshot {
        require(input.timestampMillis >= 0L)
        val currentRate = calculateFuelRate(input)
        val currentSpeed = input.speedKmh?.takeIf { it.isFinite() && it >= 0.0 }
        val prior = previous
        if (prior != null && input.timestampMillis > prior.timestampMillis) {
            val elapsedMillis = input.timestampMillis - prior.timestampMillis
            // Ignore large telemetry gaps; integrating across them would fabricate trip totals.
            if (elapsedMillis <= MAX_INTEGRATION_GAP_MILLIS) {
                val hours = elapsedMillis / MILLIS_PER_HOUR
                val oldRate = lastFuelRateLitersPerHour
                val currentRateValue = currentRate.first
                val rateForInterval = if (oldRate != null && currentRateValue != null) {
                    (oldRate + currentRateValue) / 2.0
                } else null
                rateForInterval?.let { fuelUsedLiters += it * hours }
                val oldSpeed = lastSpeedKmh
                if (oldSpeed != null && currentSpeed != null) {
                    tripElapsedMillis += elapsedMillis
                    distanceKm += ((oldSpeed + currentSpeed) / 2.0) * hours
                }
                if ((prior.rpm ?: 0.0) > 0.0 || (input.rpm ?: 0.0) > 0.0) {
                    engineRunningMillis += elapsedMillis
                }
            }
        }
        if (input.timestampMillis >= (prior?.timestampMillis ?: 0L)) {
            previous = input
            lastFuelRateLitersPerHour = currentRate.first
            lastSpeedKmh = currentSpeed
        }
        val lph = currentRate.first
        val lPer100 = if (lph != null && currentSpeed != null && currentSpeed > MIN_MOVING_SPEED_KMH) {
            lph * 100.0 / currentSpeed
        } else null
        val average = if (distanceKm > 0.0) fuelUsedLiters * 100.0 / distanceKm else null
        return TripComputerSnapshot(
            instantaneousFuelRateLitersPerHour = lph,
            instantaneousConsumptionLitersPer100Km = lPer100,
            averageConsumptionLitersPer100Km = average,
            tripDistanceKm = distanceKm,
            fuelUsedLiters = fuelUsedLiters,
            tripCostRubles = fuelUsedLiters * fuelPrice,
            engineRunningSeconds = engineRunningMillis / 1_000L,
            averageSpeedKmh = if (tripElapsedMillis > 0L) distanceKm / (tripElapsedMillis / MILLIS_PER_HOUR) else null,
            tripElapsedMillis = tripElapsedMillis,
            fuelRateSource = currentRate.second
        )
    }

    fun snapshot(): TripComputerSnapshot {
        val rate = previous?.let(::calculateFuelRate)
        val rateValue = rate?.first
        val speed = lastSpeedKmh
        return TripComputerSnapshot(
            instantaneousFuelRateLitersPerHour = rateValue,
            instantaneousConsumptionLitersPer100Km = if (rateValue != null && speed != null && speed > MIN_MOVING_SPEED_KMH) {
                rateValue * 100.0 / speed
            } else null,
            averageConsumptionLitersPer100Km = if (distanceKm > 0.0) fuelUsedLiters * 100.0 / distanceKm else null,
            tripDistanceKm = distanceKm,
            fuelUsedLiters = fuelUsedLiters,
            tripCostRubles = fuelUsedLiters * fuelPrice,
            engineRunningSeconds = engineRunningMillis / 1_000L,
            averageSpeedKmh = if (tripElapsedMillis > 0L) distanceKm / (tripElapsedMillis / MILLIS_PER_HOUR) else null,
            tripElapsedMillis = tripElapsedMillis,
            fuelRateSource = rate?.second ?: FuelRateSource.UNAVAILABLE
        )
    }

    fun resetTrip() {
        previous = null
        distanceKm = 0.0
        fuelUsedLiters = 0.0
        engineRunningMillis = 0L
        tripElapsedMillis = 0L
        lastFuelRateLitersPerHour = null
        lastSpeedKmh = null
    }

    private fun calculateFuelRate(input: TripComputerInput): Pair<Double?, FuelRateSource> {
        val ecuFuelRate = input.fuelRateLitersPerHour
        if (ecuFuelRate != null && ecuFuelRate.isFinite() && ecuFuelRate >= 0.0) {
            return (ecuFuelRate * fuelFlowCorrectionFactor) to FuelRateSource.FUEL_RATE_PID
        }

        val maf = input.mafGramsPerSecond
        if (maf != null && maf.isFinite() && maf >= 0.0) {
            return (maf / stoichiometricAirFuelRatio / fuelDensityGramsPerLiter * SECONDS_PER_HOUR * fuelFlowCorrectionFactor) to FuelRateSource.MAF
        }

        val map = input.mapKpa
        val iat = input.intakeAirTemperatureC
        val rpm = input.rpm
        val displacement = input.engineDisplacementLiters
        if (map != null && iat != null && rpm != null && displacement != null &&
            map.isFinite() && map > 0.0 && iat.isFinite() && rpm.isFinite() && rpm > 0.0 &&
            displacement.isFinite() && displacement > 0.0 &&
            input.volumetricEfficiency != null && input.volumetricEfficiency.isFinite() && input.volumetricEfficiency in 0.1..1.5
        ) {
            val temperatureKelvin = iat + KELVIN_OFFSET
            if (temperatureKelvin > 0.0) {
                val pressurePa = map * PASCALS_PER_KILOPASCAL
                val displacementCubicMeters = displacement / LITERS_PER_CUBIC_METER
                val intakeVolumeCubicMetersPerSecond = displacementCubicMeters * rpm / SECONDS_PER_TWO_REVOLUTIONS
                val airMassGramsPerSecond = pressurePa * intakeVolumeCubicMetersPerSecond *
                    input.volumetricEfficiency!! / (AIR_GAS_CONSTANT * temperatureKelvin) * GRAMS_PER_KILOGRAM
                val lph = airMassGramsPerSecond / stoichiometricAirFuelRatio /
                    fuelDensityGramsPerLiter * SECONDS_PER_HOUR
                if (lph.isFinite() && lph >= 0.0) return (lph * fuelFlowCorrectionFactor) to FuelRateSource.SPEED_DENSITY
            }
        }

        val pulse = input.injectorPulseMillis
        val injectorFlow = input.injectorFlowCcPerMinute
        val cylinders = input.cylinderCount
        if (pulse != null && injectorFlow != null && cylinders != null &&
            pulse.isFinite() && pulse >= 0.0 && injectorFlow.isFinite() && injectorFlow > 0.0 &&
            cylinders in 1..16 && rpm != null && rpm.isFinite() && rpm > 0.0
        ) {
            val pulseSeconds = pulse / MILLIS_PER_SECOND
            val injectionEventsPerSecondPerCylinder = rpm / SECONDS_PER_TWO_REVOLUTIONS
            val fuelCcPerSecond = pulseSeconds * injectorFlow / SECONDS_PER_MINUTE *
                injectionEventsPerSecondPerCylinder * cylinders
            val lph = fuelCcPerSecond * CC_TO_LITERS * SECONDS_PER_HOUR
            if (lph.isFinite() && lph >= 0.0) return (lph * fuelFlowCorrectionFactor) to FuelRateSource.INJECTOR_PULSE
        }
        return null to FuelRateSource.UNAVAILABLE
    }

    companion object {
        private const val MAX_INTEGRATION_GAP_MILLIS = 10_000L
        private const val MIN_MOVING_SPEED_KMH = 1.0
        private const val MILLIS_PER_HOUR = 3_600_000.0
        private const val MILLIS_PER_SECOND = 1_000.0
        private const val SECONDS_PER_HOUR = 3_600.0
        private const val SECONDS_PER_MINUTE = 60.0
        private const val SECONDS_PER_TWO_REVOLUTIONS = 120.0
        private const val PASCALS_PER_KILOPASCAL = 1_000.0
        private const val LITERS_PER_CUBIC_METER = 1_000.0
        private const val GRAMS_PER_KILOGRAM = 1_000.0
        private const val CC_TO_LITERS = 0.001
        private const val AIR_GAS_CONSTANT = 287.05
        private const val KELVIN_OFFSET = 273.15
    }
}
