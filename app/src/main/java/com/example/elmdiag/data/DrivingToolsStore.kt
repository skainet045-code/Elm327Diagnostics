package com.example.elmdiag.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.elmdiag.domain.TripFuelType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.drivingToolsDataStore by preferencesDataStore(name = "driving_tools")

data class AccelerationRecords(
    val zeroTo60Millis: Long? = null,
    val zeroTo80Millis: Long? = null,
    val zeroTo100Millis: Long? = null
)

data class TripComputerSettings(
    val fuelType: TripFuelType = TripFuelType.AI_92,
    val fuelPriceRublesPerUnit: Double = 0.0,
    val fuelFlowCorrectionFactor: Double = 1.0
)

data class DrivingToolsPreferences(
    val accelerationRecords: AccelerationRecords = AccelerationRecords(),
    val tripComputerSettings: TripComputerSettings = TripComputerSettings()
)

class DrivingToolsStore(context: Context) {
    private val dataStore = context.applicationContext.drivingToolsDataStore

    val preferences: Flow<DrivingToolsPreferences> = dataStore.data.map { stored ->
        DrivingToolsPreferences(
            accelerationRecords = AccelerationRecords(
                zeroTo60Millis = stored[ZERO_TO_60],
                zeroTo80Millis = stored[ZERO_TO_80],
                zeroTo100Millis = stored[ZERO_TO_100]
            ),
            tripComputerSettings = TripComputerSettings(
                fuelType = stored[FUEL_TYPE]?.let { runCatching { TripFuelType.valueOf(it) }.getOrNull() }
                    ?: TripFuelType.AI_92,
                fuelPriceRublesPerUnit = (stored[FUEL_PRICE] ?: 0f).toDouble().coerceAtLeast(0.0),
                fuelFlowCorrectionFactor = (stored[FUEL_CORRECTION] ?: 1f).toDouble().coerceIn(0.1, 3.0)
            )
        )
    }

    suspend fun saveBestAccelerationRecord(targetKmh: Int, elapsedMillis: Long) {
        require(targetKmh in setOf(60, 80, 100) && elapsedMillis > 0L)
        val key = when (targetKmh) {
            60 -> ZERO_TO_60
            80 -> ZERO_TO_80
            else -> ZERO_TO_100
        }
        dataStore.edit { stored ->
            val previous = stored[key]
            if (previous == null || elapsedMillis < previous) stored[key] = elapsedMillis
        }
    }

    suspend fun saveTripComputerSettings(settings: TripComputerSettings) {
        require(settings.fuelPriceRublesPerUnit.isFinite() && settings.fuelPriceRublesPerUnit >= 0.0)
        require(settings.fuelFlowCorrectionFactor.isFinite() && settings.fuelFlowCorrectionFactor in 0.1..3.0)
        dataStore.edit { stored ->
            stored[FUEL_TYPE] = settings.fuelType.name
            stored[FUEL_PRICE] = settings.fuelPriceRublesPerUnit.toFloat()
            stored[FUEL_CORRECTION] = settings.fuelFlowCorrectionFactor.toFloat()
        }
    }

    private companion object {
        val ZERO_TO_60 = longPreferencesKey("best_0_60_ms")
        val ZERO_TO_80 = longPreferencesKey("best_0_80_ms")
        val ZERO_TO_100 = longPreferencesKey("best_0_100_ms")
        val FUEL_TYPE = stringPreferencesKey("fuel_type")
        val FUEL_PRICE = floatPreferencesKey("fuel_price_per_unit")
        val FUEL_CORRECTION = floatPreferencesKey("fuel_flow_correction")
    }
}
