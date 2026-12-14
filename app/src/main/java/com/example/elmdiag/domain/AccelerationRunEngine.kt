package com.example.elmdiag.domain

import kotlin.math.roundToLong

data class AccelerationRunSnapshot(
    val isRunning: Boolean,
    val isComplete: Boolean,
    val elapsedMillis: Long?,
    val timeTo60Millis: Long?,
    val timeTo80Millis: Long?,
    val timeTo100Millis: Long?
)

/**
 * Measures 0–60/80/100 km/h from real ECU speed samples.
 * A run starts only after a stopped sample (<= 1 km/h) followed by movement.
 * Crossing times are linearly interpolated between adjacent ECU samples.
 */
class AccelerationRunEngine {
    private data class SpeedSample(val timestampMillis: Long, val speedKmh: Double)

    private var previous: SpeedSample? = null
    private var startedAtMillis: Long? = null
    private var timeTo60Millis: Long? = null
    private var timeTo80Millis: Long? = null
    private var timeTo100Millis: Long? = null

    fun addSpeedSample(timestampMillis: Long, speedKmh: Double): AccelerationRunSnapshot {
        if (timestampMillis < 0L || !speedKmh.isFinite() || speedKmh < 0.0) return snapshot()
        val current = SpeedSample(timestampMillis, speedKmh)
        val prior = previous
        if (prior == null) {
            previous = current
            return snapshot()
        }
        if (timestampMillis <= prior.timestampMillis) return snapshot()
        if (timestampMillis - prior.timestampMillis > MAX_SAMPLE_GAP_MILLIS) {
            reset()
            previous = current
            return snapshot()
        }

        if (startedAtMillis == null && prior.speedKmh <= STOPPED_SPEED_KMH && speedKmh > STOPPED_SPEED_KMH) {
            startedAtMillis = prior.timestampMillis
        }

        if (startedAtMillis != null && !isComplete()) {
            recordCrossing(prior, current, TARGET_60_KMH) { timeTo60Millis = it }
            recordCrossing(prior, current, TARGET_80_KMH) { timeTo80Millis = it }
            recordCrossing(prior, current, TARGET_100_KMH) { timeTo100Millis = it }
        }
        previous = current
        return snapshot()
    }

    fun snapshot(): AccelerationRunSnapshot {
        val started = startedAtMillis
        val now = previous?.timestampMillis
        val complete = isComplete()
        return AccelerationRunSnapshot(
            isRunning = started != null && !complete,
            isComplete = complete,
            elapsedMillis = if (started != null && now != null) (now - started).coerceAtLeast(0L) else null,
            timeTo60Millis = timeTo60Millis,
            timeTo80Millis = timeTo80Millis,
            timeTo100Millis = timeTo100Millis
        )
    }

    fun reset() {
        previous = null
        startedAtMillis = null
        timeTo60Millis = null
        timeTo80Millis = null
        timeTo100Millis = null
    }

    private fun isComplete(): Boolean = timeTo100Millis != null

    private fun recordCrossing(
        prior: SpeedSample,
        current: SpeedSample,
        targetKmh: Double,
        onCrossing: (Long) -> Unit
    ) {
        if (prior.speedKmh >= targetKmh || current.speedKmh < targetKmh) return
        val speedDelta = current.speedKmh - prior.speedKmh
        if (speedDelta <= 0.0) return
        val fraction = ((targetKmh - prior.speedKmh) / speedDelta).coerceIn(0.0, 1.0)
        val crossingTimestamp = prior.timestampMillis +
            ((current.timestampMillis - prior.timestampMillis) * fraction).roundToLong()
        val elapsed = crossingTimestamp - (startedAtMillis ?: return)
        if (elapsed >= 0L) onCrossing(elapsed)
    }

    private companion object {
        const val MAX_SAMPLE_GAP_MILLIS = 3_000L
        const val STOPPED_SPEED_KMH = 1.0
        const val TARGET_60_KMH = 60.0
        const val TARGET_80_KMH = 80.0
        const val TARGET_100_KMH = 100.0
    }
}
