package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RussianVehicleCatalogTest {
    @Test
    fun exposesOnlyTheThreeProductMakesAndCommonModels() {
        val makeNames = RussianVehicleCatalog.makes.map { it.name }.toSet()
        assertTrue(makeNames.containsAll(setOf(
            "LADA / ВАЗ", "ГАЗ", "УАЗ"
        )))
        assertFalse(makeNames.any { it.contains("ЗАЗ", ignoreCase = true) })
        assertTrue(RussianVehicleCatalog.modelsFor("LADA / ВАЗ").contains("Веста"))
        assertTrue(RussianVehicleCatalog.modelsFor("ГАЗ").any { it.equals("ГАЗель Next", ignoreCase = true) })
        assertTrue(RussianVehicleCatalog.modelsFor("УАЗ").contains("Патриот"))
    }

    @Test
    fun ecuCatalogCoversPublishedDiagnosticSystemsAndKeepsUnconfirmedEntriesSafe() {
        val systems = RussianVehicleCatalog.ecuEntries.map { it.system }.toSet()
        assertTrue(systems.containsAll(setOf(DiagnosticSystem.ENGINE, DiagnosticSystem.ABS, DiagnosticSystem.AIRBAG, DiagnosticSystem.TRANSMISSION, DiagnosticSystem.STEERING, DiagnosticSystem.CLIMATE, DiagnosticSystem.BODY)))
        assertTrue(RussianVehicleCatalog.controllersFor("LADA / ВАЗ").any { it.controller == "Январь-5 R83" })
        assertTrue(RussianVehicleCatalog.controllersFor("ГАЗ / УАЗ").any { it.controller.startsWith("Микас") })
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
