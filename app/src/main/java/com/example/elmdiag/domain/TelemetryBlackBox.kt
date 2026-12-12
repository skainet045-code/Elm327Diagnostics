package com.example.elmdiag.domain

enum class AutoRecordTrigger {
    NEW_DTC,
    COOLANT_OVER_TEMPERATURE,
    LOW_SYSTEM_VOLTAGE
}

data class TelemetryFrame(
    val timestampMillis: Long,
    val readings: Map<String, Double>,
    val activeDtcCodes: Set<String> = emptySet()
)

data class AutoRecordedEvent(
    val eventId: Long,
    val triggeredAtMillis: Long,
    val triggers: Set<AutoRecordTrigger>,
    val triggerDtcCodes: Set<String>,
    val samples: List<TelemetryFrame>,
    val preEventSampleCount: Int,
    val postEventSampleCount: Int
)

/**
 * Bounded in-memory telemetry recorder. Keeps a rolling history and emits an event
 * only after 30 seconds of post-trigger data have actually arrived.
 *
 * Reading keys are normalized OBD PID strings: 05 = coolant temperature (°C),
 * 42 = ECU control-module voltage (V). No values are synthesized when absent.
 */
class TelemetryBlackBox(
    private val historyMillis: Long = 60_000L,
    private val preEventMillis: Long = 30_000L,
    private val postEventMillis: Long = 30_000L,
    private val coolantLimitCelsius: Double = 106.0,
    private val voltageLimitVolts: Double = 11.5,
    private val maxSamples: Int = 2_000,
    private val maxPendingEvents: Int = 16
) {
    private data class PendingEvent(
        val id: Long,
        val triggeredAt: Long,
        val triggers: Set<AutoRecordTrigger>,
        val dtcs: Set<String>,
        val before: List<TelemetryFrame>,
        val triggerFrame: TelemetryFrame,
        val after: MutableList<TelemetryFrame> = mutableListOf()
    )

    private val history = ArrayDeque<TelemetryFrame>()
    private val pending = mutableListOf<PendingEvent>()
    private var nextEventId = 1L
    private var lastTimestamp: Long? = null
    private var previousCoolantHigh = false
    private var previousVoltageLow = false
    private var previousDtcCodes: Set<String> = emptySet()

    init {
        require(historyMillis >= preEventMillis + postEventMillis)
        require(preEventMillis >= 0L && postEventMillis > 0L)
        require(coolantLimitCelsius.isFinite() && voltageLimitVolts.isFinite())
        require(maxSamples > 0 && maxPendingEvents > 0)
    }

    /**
     * Adds one timestamped frame. Returned events are complete snapshots, never
     * partial records: each contains the available 30 seconds before and after.
     */
    fun addFrame(frame: TelemetryFrame): List<AutoRecordedEvent> {
        require(frame.timestampMillis >= 0L)
        val previousTime = lastTimestamp
        require(previousTime == null || frame.timestampMillis > previousTime) {
            "Telemetry frames must have strictly increasing timestamps"
        }
        val normalized = TelemetryFrame(
            timestampMillis = frame.timestampMillis,
            readings = frame.readings.filterValues { it.isFinite() }.toMap(),
            activeDtcCodes = frame.activeDtcCodes.map { it.trim().uppercase() }
                .filter { it.matches(DTC_PATTERN) }.toSet()
        )
        history.addLast(normalized)
        lastTimestamp = normalized.timestampMillis
        evictOldHistory(normalized.timestampMillis)

        pending.forEach { event ->
            if (normalized.timestampMillis > event.triggeredAt &&
                normalized.timestampMillis <= event.triggeredAt + postEventMillis
            ) {
                event.after += normalized
            }
        }

        val coolant = normalized.readings["05"]
        val voltage = normalized.readings["42"]
        val coolantHigh = coolant != null && coolant > coolantLimitCelsius
        val voltageLow = voltage != null && voltage < voltageLimitVolts
        val newDtcs = normalized.activeDtcCodes - previousDtcCodes
        val triggers = buildSet {
            if (newDtcs.isNotEmpty()) add(AutoRecordTrigger.NEW_DTC)
            if (coolantHigh && !previousCoolantHigh) add(AutoRecordTrigger.COOLANT_OVER_TEMPERATURE)
            if (voltageLow && !previousVoltageLow) add(AutoRecordTrigger.LOW_SYSTEM_VOLTAGE)
        }
        previousCoolantHigh = coolantHigh
        previousVoltageLow = voltageLow
        previousDtcCodes = normalized.activeDtcCodes

        if (triggers.isNotEmpty() && pending.size < maxPendingEvents) {
            val before = history.filter {
                it.timestampMillis >= normalized.timestampMillis - preEventMillis &&
                    it.timestampMillis < normalized.timestampMillis
            }
            pending += PendingEvent(
                id = nextEventId++,
                triggeredAt = normalized.timestampMillis,
                triggers = triggers,
                dtcs = newDtcs,
                before = before,
                triggerFrame = normalized
            )
        }

        val completed = pending.filter {
            normalized.timestampMillis >= it.triggeredAt + postEventMillis
        }.map { event ->
            AutoRecordedEvent(
                eventId = event.id,
                triggeredAtMillis = event.triggeredAt,
                triggers = event.triggers,
                triggerDtcCodes = event.dtcs,
                samples = (event.before + event.triggerFrame + event.after).distinctBy { it.timestampMillis }
                    .sortedBy { it.timestampMillis },
                preEventSampleCount = event.before.size,
                postEventSampleCount = event.after.size
            )
        }
        if (completed.isNotEmpty()) {
            val completedIds = completed.map { it.eventId }.toSet()
            pending.removeAll { it.id in completedIds }
        }
        return completed
    }

    fun bufferedSampleCount(): Int = history.size

    fun pendingEventCount(): Int = pending.size

    fun clear() {
        history.clear()
        pending.clear()
        lastTimestamp = null
        previousCoolantHigh = false
        previousVoltageLow = false
        previousDtcCodes = emptySet()
    }

    private fun evictOldHistory(nowMillis: Long) {
        val cutoff = nowMillis - historyMillis
        while (history.isNotEmpty() && history.first().timestampMillis < cutoff) {
            history.removeFirst()
        }
        while (history.size > maxSamples) history.removeFirst()
    }

    companion object {
        private val DTC_PATTERN = Regex("[PBCU][0-3][0-9A-F]{3}")
    }
}
