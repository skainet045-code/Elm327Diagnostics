package com.example.elmdiag.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VehiclePowertrainClassifierTest {
    @Test
    fun explicitBevMarkersSelectElectricDashboard() {
        assertTrue(VehiclePowertrainClassifier.isPureElectric("BYD", "Han", "Электромобиль"))
        assertTrue(VehiclePowertrainClassifier.isPureElectric("Tesla", "Model 3", "BEV"))
        assertTrue(VehiclePowertrainClassifier.isPureElectric("BYD", "Han", "Гибрид / электромобиль"))
    }

    @Test
    fun explicitHybridPowertrainsDoNotSelectBevDashboard() {
        assertFalse(VehiclePowertrainClassifier.isPureElectric("BYD", "Han DM-i", "PHEV"))
        assertFalse(VehiclePowertrainClassifier.isPureElectric("Toyota", "Prius", "Гибрид"))
        assertFalse(VehiclePowertrainClassifier.isPureElectric("Toyota", "Prius", "HEV"))
    }
}
