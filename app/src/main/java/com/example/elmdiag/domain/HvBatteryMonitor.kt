package com.example.elmdiag.domain

/**
 * Typed high-voltage battery snapshot. Values must come from a verified OEM-specific
 * decoder or be explicitly marked as simulator data; generic OBD-II has no universal
 * SOH/cell-voltage/module-temperature PID set.
 */
data class HvBatterySnapshot(
    val socPercent: Double,
    val sohPercent: Double?,
    val minimumCellVoltageMv: Int?,
    val maximumCellVoltageMv: Int?,
    val moduleTemperaturesCelsius: List<Double>,
    val packVoltageVolts: Double? = null,
    val packCurrentAmps: Double? = null,
    val isSimulatorData: Boolean = false
) {
    val cellImbalanceMv: Int?
        get() = if (minimumCellVoltageMv != null && maximumCellVoltageMv != null &&
            minimumCellVoltageMv > 0 && maximumCellVoltageMv >= minimumCellVoltageMv
        ) maximumCellVoltageMv - minimumCellVoltageMv else null

    fun validate(): String? = when {
        socPercent !in 0.0..100.0 -> "SOC вне диапазона 0–100%"
        sohPercent != null && sohPercent !in 0.0..100.0 -> "SOH вне диапазона 0–100%"
        minimumCellVoltageMv != null && minimumCellVoltageMv <= 0 -> "Минимальное напряжение ячейки должно быть положительным"
        maximumCellVoltageMv != null && minimumCellVoltageMv != null &&
            maximumCellVoltageMv < minimumCellVoltageMv -> "Максимальное напряжение ниже минимального"
        moduleTemperaturesCelsius.any { it !in -50.0..150.0 } -> "Температура модуля вне допустимого диапазона"
        packVoltageVolts != null && packVoltageVolts !in 0.0..2_000.0 -> "Напряжение HV-батареи вне допустимого диапазона"
        packCurrentAmps != null && packCurrentAmps !in -2_000.0..2_000.0 -> "Ток HV-батареи вне допустимого диапазона"
        else -> null
    }

    companion object {
        /** Synthetic fixture for the virtual demo only; never use as a live vehicle reading. */
        fun simulatorFixture() = HvBatterySnapshot(
            socPercent = 72.0,
            sohPercent = 94.0,
            minimumCellVoltageMv = 3612,
            maximumCellVoltageMv = 3628,
            moduleTemperaturesCelsius = listOf(24.0, 25.0, 26.0, 25.0),
            packVoltageVolts = 358.4,
            packCurrentAmps = -8.5,
            isSimulatorData = true
        )
    }
}
