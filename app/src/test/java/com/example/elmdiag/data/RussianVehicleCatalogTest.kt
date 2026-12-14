package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RussianVehicleCatalogTest {
    @Test
    fun exposesAllSevenDomesticMakesAndCommonModels() {
        val makeNames = RussianVehicleCatalog.makes.map { it.name }.toSet()
        assertTrue(makeNames.containsAll(setOf(
            "LADA / ВАЗ", "ГАЗ", "УАЗ", "Москвич", "Аурус", "Evolute", "Sollers"
        )))
        assertFalse(makeNames.any { it.contains("ЗАЗ", ignoreCase = true) })
        assertTrue(RussianVehicleCatalog.modelsFor("LADA / ВАЗ").contains("Веста"))
        assertTrue(RussianVehicleCatalog.modelsFor("ГАЗ").any { it.equals("ГАЗель Next", ignoreCase = true) })
        assertTrue(RussianVehicleCatalog.modelsFor("УАЗ").contains("Патриот"))
        assertTrue(RussianVehicleCatalog.modelsFor("Москвич").contains("Москвич 3"))
        assertTrue(RussianVehicleCatalog.modelsFor("Аурус").contains("Комендант"))
        assertTrue(RussianVehicleCatalog.modelsFor("Evolute").contains("i-PRO"))
        assertTrue(RussianVehicleCatalog.modelsFor("Sollers").contains("Атлант"))
    }

    @Test
    fun ecuCatalogCoversPublishedDiagnosticSystemsAndKeepsUnconfirmedEntriesSafe() {
        val systems = RussianVehicleCatalog.ecuEntries.map { it.system }.toSet()
        assertTrue(systems.containsAll(DiagnosticSystem.values().toSet()))
        assertTrue(RussianVehicleCatalog.controllersFor("LADA / ВАЗ").any { it.controller == "Январь-5 R83" })
        assertTrue(RussianVehicleCatalog.controllersFor("ГАЗ / УАЗ").any { it.controller.startsWith("Микас") })
        listOf("Москвич", "Аурус", "Evolute", "Sollers").forEach { make ->
            assertTrue("$make should have reference ECU groups", RussianVehicleCatalog.controllersFor(make).isNotEmpty())
            assertTrue(
                "$make entries must remain explicitly unconfirmed",
                RussianVehicleCatalog.controllersFor(make).all { it.adapter == AdapterRequirement.NOT_CONFIRMED }
            )
        }
    }

    @Test
    fun klineAndProtectedModeLimitationsAreNotHidden() {
        val soate = RussianVehicleCatalog.ecuEntries.single { it.controller == "СОАТЭ (ГАЗ)" }
        assertEquals(AdapterRequirement.KLINE_ONLY, soate.adapter)
        val protected = RussianVehicleCatalog.ecuEntries.single { it.controller == "Микас 12" }
        assertEquals(AdapterRequirement.KLINE_LONG_REQUEST, protected.adapter)
        assertFalse(protected.note.isBlank())
    }
}
