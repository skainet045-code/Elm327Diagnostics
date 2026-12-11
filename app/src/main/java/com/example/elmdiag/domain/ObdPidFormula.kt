package com.example.elmdiag.domain

/**
 * Payload sizes for formulas supported by the generic Mode 01/02 PID decoder.
 * Keep catalog validation and decoding on the same allow-list.
 */
object ObdPidFormula {
    private val requiredBytesByFormula = mapOf(
        "temperature" to 1, "speed" to 1, "load" to 1, "trim" to 1,
        "pressure" to 1, "pressure3" to 1, "timing" to 1, "fuel_level" to 1,
        "throttle" to 1, "egr" to 1, "egr_error" to 1, "purge" to 1,
        "warmups" to 1, "torque" to 1,
        "rpm" to 2, "maf" to 2, "voltage" to 2, "runtime" to 2,
        "distance" to 2, "fuel_pressure" to 2, "absolute_load" to 2,
        "fuel_rate" to 2, "rail_pressure" to 2, "evap_pressure" to 2,
        "catalyst_temp" to 2, "equivalence_ratio" to 2, "minutes" to 2,
        "reference_torque" to 2, "injection_timing" to 2, "o2_voltage" to 2, "absolute_evap_pressure" to 2,
        "evap_pressure_wide" to 2,
        "temperature_sensor_1" to 3,
        "maf_sensor_1" to 5,
        "extended_temperature_sensor_1" to 9, "dpf_temp_sensor_1" to 9,
        "odometer" to 4, "wideband_lambda" to 4, "max_maf" to 4
    )

    val supportedFormulas: Set<String> = requiredBytesByFormula.keys

    fun requiredBytes(formula: String): Int? = requiredBytesByFormula[formula]
}
