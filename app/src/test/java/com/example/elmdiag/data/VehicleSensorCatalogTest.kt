package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleSensorCatalogTest {
    @Test
    fun everyKnownEcuSystemHasARepresentativeSensorDictionary() {
        EcuSystemFamily.entries.forEach { family ->
            assertTrue("No sensor definitions for $family", VehicleSensorCatalog.forSystem(family).isNotEmpty())
        }
    }

    @Test
    fun sensorIdsAreUniqueAndStandardPidsAreWellFormed() {
        assertEquals(
            VehicleSensorCatalog.sensors.size,
            VehicleSensorCatalog.sensors.map { it.id }.toSet().size
        )
        VehicleSensorCatalog.sensors
            .filter { it.access == SensorAccess.STANDARD_OBD }
            .forEach { sensor ->
                assertNotNull(sensor.standardPid)
                assertTrue(
                    "Invalid standardized PID on ${sensor.id}",
                    sensor.standardPid!!.matches(Regex("[0-9A-F]{2}"))
                )
            }
    }

    @Test
    fun hybridVehicleGetsCandidateBatteryAndElectricDriveSensors() {
        val vehicle = VehicleProfile(
            name = "Prius",
            make = "Toyota",
            model = "Prius",
            engine = "Hybrid"
        )
        val ids = VehicleSensorCatalog.forVehicle(vehicle).map { it.id }.toSet()
        assertTrue(ids.contains("engine.rpm"))
        assertTrue(ids.contains("hv_battery.cell_voltage"))
        assertTrue(ids.contains("inverter.motor_speed"))
        assertTrue(ids.contains("charging.ac_power"))
    }

    @Test
    fun evAndHeavyDutySensorsRemainClearlyAdapterGated() {
        val heavyDuty = VehicleSensorCatalog.find("heavy_duty.engine_load")!!
        assertEquals(SensorAccess.SPECIALIZED_ADAPTER, heavyDuty.access)

        val batteryCells = VehicleSensorCatalog.find("hv_battery.cell_voltage")!!
        assertEquals(SensorAccess.OEM_DIAGNOSTIC, batteryCells.access)
        assertEquals(null, batteryCells.standardPid)
    }
}
