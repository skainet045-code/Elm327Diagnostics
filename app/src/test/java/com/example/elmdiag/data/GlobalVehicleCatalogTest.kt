package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalVehicleCatalogTest {
    @Test fun includesMajorManufacturersAcrossWorldRegions() {
        assertTrue(GlobalVehicleCatalog.makes.size >= 90)
        val regions = GlobalVehicleCatalog.makes.map { it.region }.toSet()
        assertTrue(regions.containsAll(setOf("Европа", "Азия", "Северная Америка", "Океания", "Южная Америка")))
        listOf("Toyota", "BMW", "Ford", "BYD", "Hyundai", "LADA / ВАЗ", "Tata", "VinFast", "Exeed", "Omoda", "Lifan", "Ravon", "КАМАЗ", "ЯМЗ", "Cummins")
            .forEach { make -> assertNotNull("Missing make: $make", GlobalVehicleCatalog.makes.firstOrNull { it.name == make }) }
    }

    @Test fun searchesByMakeAliasCountryAndModel() {
        assertTrue(GlobalVehicleCatalog.search("Тойота").any { it.name == "Toyota" })
        assertTrue(GlobalVehicleCatalog.search("Япония").any { it.name == "Honda" })
        assertTrue(GlobalVehicleCatalog.search("Land Cruiser").any { it.name == "Toyota" })
        assertTrue(GlobalVehicleCatalog.search("VW").any { it.name == "Volkswagen" })
        assertEquals(listOf("Москвич"), GlobalVehicleCatalog.search("3").map { it.name })
    }

    @Test fun returnsRepresentativeModelsAndKeepsManualEntryPossible() {
        assertTrue(GlobalVehicleCatalog.modelsFor("Toyota").contains("Land Cruiser"))
        assertTrue(GlobalVehicleCatalog.modelsFor("VW").contains("Golf"))
        assertTrue(GlobalVehicleCatalog.modelsFor("АвтоВАЗ").contains("Kalina"))
        assertTrue(GlobalVehicleCatalog.modelsFor("Mercedes-Benz").contains("Sprinter"))
        assertTrue(GlobalVehicleCatalog.modelsFor("BYD").contains("Seal"))
        assertTrue(GlobalVehicleCatalog.modelsFor("КАМАЗ").contains("54901 K5"))
        assertTrue(GlobalVehicleCatalog.modelsFor("Lifan").contains("Solano"))
        assertTrue(GlobalVehicleCatalog.modelsFor("Unknown manufacturer").isEmpty())
    }


    @Test fun duplicateManufacturerEntriesMergeTheirModelListsAndAliases() {
        val buick = GlobalVehicleCatalog.makes.first { it.name == "Buick" }
        assertTrue(buick.models.containsAll(listOf("Encore", "Envision", "Enclave", "Encore GX", "Envista")))

        val mahindra = GlobalVehicleCatalog.makes.first { it.name == "Mahindra" }
        assertTrue(mahindra.models.containsAll(listOf("Thar", "Scorpio", "Bolero", "Scorpio N", "XUV 3XO")))
    }

    @Test fun makeNamesAreUniqueAndModelListsAreNotEmpty() {
        assertEquals(GlobalVehicleCatalog.makes.size, GlobalVehicleCatalog.makes.map { it.name.lowercase() }.toSet().size)
        assertFalse(GlobalVehicleCatalog.makes.any { it.models.isEmpty() })
    }
}
