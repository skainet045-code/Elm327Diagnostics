package com.example.elmdiag.data

import kotlin.math.abs

data class SessionMetric(
    val pid: String,
    val sampleCount: Int,
    val minimum: Double,
    val average: Double,
    val maximum: Double,
    val first: Double,
    val last: Double,
    val change: Double
)

/** Summarizes only recorded ECU values; missing PID samples are never interpolated. */
object SessionAnalyzer {
    fun analyze(samples: List<SessionSample>): List<SessionMetric> {
        if (samples.isEmpty()) return emptyList()
        val ordered = samples.sortedBy { it.timestampMillis }
        val pids = ordered.asSequence().flatMap { it.values.keys.asSequence() }.toSet()
        return pids.mapNotNull { pid ->
            val values = ordered.mapNotNull { it.values[pid] }.filter { it.isFinite() }
            if (values.isEmpty()) null else SessionMetric(
                pid = pid,
                sampleCount = values.size,
                minimum = values.minOrNull()!!,
                average = values.average(),
                maximum = values.maxOrNull()!!,
                first = values.first(),
                last = values.last(),
                change = values.last() - values.first()
            )
        }.sortedWith(
            compareByDescending<SessionMetric> { metric ->
                // Prefer well-sampled channels; stable PID ordering breaks ties.
                metric.sampleCount.toDouble() + abs(metric.change) * 0.000001
            }.thenBy { it.pid }
        )
    }
}
