package com.example.elmdiag.data

/** Service interval is configured from the owner's workshop records, never guessed by the app. */
data class ServiceInterval(
    val itemId: String,
    val title: String,
    val intervalKilometers: Long? = null,
    val intervalEngineHours: Double? = null,
    val lastServiceOdometerKm: Long? = null,
    val lastServiceEngineHours: Double? = null
) {
    init {
        require(itemId.isNotBlank())
        require(intervalKilometers == null || intervalKilometers >= 0)
        require(intervalEngineHours == null || intervalEngineHours >= 0.0)
    }
}

data class MaintenanceStatus(
    val itemId: String,
    val title: String,
    val remainingKilometers: Long?,
    val remainingEngineHours: Double?,
    val progressPercent: Double?,
    val due: Boolean,
    val configured: Boolean
)

object MaintenanceTracker {
    fun evaluate(
        intervals: List<ServiceInterval>,
        currentOdometerKm: Long?,
        observedEngineHours: Double?
    ): List<MaintenanceStatus> = intervals.map { interval ->
        val kmRemaining = if (interval.intervalKilometers != null &&
            interval.lastServiceOdometerKm != null && currentOdometerKm != null) {
            (interval.intervalKilometers - (currentOdometerKm - interval.lastServiceOdometerKm)).coerceAtLeast(0)
        } else null
        val hoursRemaining = if (interval.intervalEngineHours != null &&
            interval.lastServiceEngineHours != null && observedEngineHours != null) {
            (interval.intervalEngineHours - (observedEngineHours - interval.lastServiceEngineHours)).coerceAtLeast(0.0)
        } else null
        val remainingFractions = buildList {
            if (interval.intervalKilometers != null && kmRemaining != null) add(if (interval.intervalKilometers == 0L) 0.0 else kmRemaining.toDouble() / interval.intervalKilometers)
            if (interval.intervalEngineHours != null && hoursRemaining != null) add(if (interval.intervalEngineHours == 0.0) 0.0 else hoursRemaining / interval.intervalEngineHours)
        }
        val progress = remainingFractions.minOrNull()?.let { (1.0 - it).coerceIn(0.0, 1.0) * 100.0 }
        val configured = interval.intervalKilometers != null || interval.intervalEngineHours != null
        MaintenanceStatus(
            itemId = interval.itemId,
            title = interval.title,
            remainingKilometers = kmRemaining,
            remainingEngineHours = hoursRemaining,
            progressPercent = progress,
            due = configured && remainingFractions.isNotEmpty() && remainingFractions.any { it <= 0.0 },
            configured = configured && remainingFractions.isNotEmpty()
        )
    }
}

/** Accumulates only deltas reported by standardized PID 01 1F while the ECU is reachable. */
data class ObservedEngineRuntime(
    val previousSinceStartSeconds: Long? = null,
    val totalObservedSeconds: Long = 0L
)

object EngineRuntimeAccumulator {
    fun update(previous: ObservedEngineRuntime, currentSinceStartSeconds: Long): ObservedEngineRuntime {
        require(currentSinceStartSeconds in 0L..65_535L)
        val delta = previous.previousSinceStartSeconds?.let { last ->
            if (currentSinceStartSeconds >= last) currentSinceStartSeconds - last
            else currentSinceStartSeconds
        } ?: currentSinceStartSeconds
        return ObservedEngineRuntime(
            previousSinceStartSeconds = currentSinceStartSeconds,
            totalObservedSeconds = previous.totalObservedSeconds + delta
        )
    }
}
