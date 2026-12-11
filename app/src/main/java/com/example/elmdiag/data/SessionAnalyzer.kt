package com.example.elmdiag.data

import kotlin.math.abs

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
                metric.sampleCount.toDouble() + abs(metric.change) * 0.000001
            }.thenBy { it.pid }
        )
    }
}


/** Compares average values from two saved sessions; absent channels stay explicitly unavailable. */
data class SessionComparisonMetric(
    val pid: String,
    val beforeAverage: Double?,
    val afterAverage: Double?,
    val difference: Double?,
    val percentChange: Double?,
    val beforeSampleCount: Int,
    val afterSampleCount: Int
)

object SessionComparisonAnalyzer {
    fun compare(before: List<SessionSample>, after: List<SessionSample>): List<SessionComparisonMetric> {
        val beforeMetrics = SessionAnalyzer.analyze(before).associateBy { it.pid }
        val afterMetrics = SessionAnalyzer.analyze(after).associateBy { it.pid }
        return (beforeMetrics.keys + afterMetrics.keys).sorted().map { pid ->
            val first = beforeMetrics[pid]
            val second = afterMetrics[pid]
            val difference = if (first != null && second != null) second.average - first.average else null
            SessionComparisonMetric(
                pid = pid,
                beforeAverage = first?.average,
                afterAverage = second?.average,
                difference = difference,
                percentChange = if (difference != null && first!!.average != 0.0) difference / first.average * 100.0 else null,
                beforeSampleCount = first?.sampleCount ?: 0,
                afterSampleCount = second?.sampleCount ?: 0
            )
        }
    }
}
