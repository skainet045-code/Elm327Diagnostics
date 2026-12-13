package com.example.elmdiag.data

/** Values captured from actual Mode 01 readings; absent/unsupported PIDs remain absent. */
data class HealthyEngineReference(
    val vehicleId: Long,
    val capturedAtMillis: Long,
    val values: Map<String, Double>,
    val units: Map<String, String>
) {
    init {
        require(vehicleId > 0)
        require(values.isNotEmpty())
        require(values.keys.all { it.matches(Regex("[0-9A-F]{2}")) })
        require(values.values.all { it.isFinite() })
    }
}

data class EngineReferenceDelta(
    val pid: String,
    val referenceValue: Double,
    val currentValue: Double,
    val absoluteDelta: Double,
    /** Null when a percentage is mathematically undefined (reference is zero). */
    val percentDelta: Double?,
    val unit: String
)

object HealthyEngineReferenceAnalyzer {
    private val required = setOf("05", "0C", "06", "07", "42")
    private val airMeasurement = setOf("10", "0B")

    fun capture(
        vehicleId: Long,
        capturedAtMillis: Long,
        values: Map<String, Double>,
        units: Map<String, String>,
        vehicleSpeedKph: Double?
    ): HealthyEngineReference? {
        if (vehicleId <= 0 || vehicleSpeedKph == null || vehicleSpeedKph > 0.5 || vehicleSpeedKph < 0.0) return null
        val normalized = values.mapKeys { it.key.uppercase().padStart(2, '0') }
            .filterValues { it.isFinite() }
        if (!normalized.keys.containsAll(required) || airMeasurement.none(normalized::containsKey)) return null
        val coolant = normalized["05"] ?: return null
        val rpm = normalized["0C"] ?: return null
        if (coolant < 70.0 || rpm !in 500.0..1_200.0) return null
        val selected = (required + airMeasurement + "0E").filter(normalized::containsKey).associateWith { normalized.getValue(it) }
        return HealthyEngineReference(
            vehicleId = vehicleId,
            capturedAtMillis = capturedAtMillis,
            values = selected,
            units = selected.keys.associateWith { units[it].orEmpty() }
        )
    }

    fun compare(reference: HealthyEngineReference, current: Map<String, Double>, currentUnits: Map<String, String>): List<EngineReferenceDelta> =
        reference.values.keys.sorted().mapNotNull { pid ->
            val now = current[pid]?.takeIf(Double::isFinite) ?: return@mapNotNull null
            val base = reference.values.getValue(pid)
            val delta = now - base
            EngineReferenceDelta(
                pid = pid,
                referenceValue = base,
                currentValue = now,
                absoluteDelta = delta,
                percentDelta = if (kotlin.math.abs(base) < 1e-9) null else delta / kotlin.math.abs(base) * 100.0,
                unit = currentUnits[pid] ?: reference.units[pid].orEmpty()
            )
        }
}
