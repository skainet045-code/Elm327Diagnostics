package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RussianVehicleCatalogTest {
    @Test fun exposesDomesticMakesAndCommonModels() {
        assertTrue(RussianVehicleCatalog.makes.any { it.name == "LADA / ВАЗ" })
        assertTrue(RussianVehicleCatalog.modelsFor("LADA / ВАЗ").contains("Веста"))
        assertTrue(RussianVehicleCatalog.modelsFor("ГАЗ").contains("Газель NEXT"))
        assertTrue(RussianVehicleCatalog.modelsFor("УАЗ").contains("Патриот"))
        assertTrue(RussianVehicleCatalog.modelsFor("Москвич").contains("Москвич 3"))
    }

    @Test fun ecuCatalogCoversPublishedDiagnosticSystems() {
        val systems = RussianVehicleCatalog.ecuEntries.map { it.system }.toSet()
        assertTrue(systems.containsAll(DiagnosticSystem.values().toSet()))
        assertTrue(RussianVehicleCatalog.controllersFor("LADA / ВАЗ").any { it.controller == "Январь-5 R83" })
        assertTrue(RussianVehicleCatalog.controllersFor("ГАЗ / УАЗ").any { it.controller.startsWith("Микас") })
        assertTrue(RussianVehicleCatalog.controllersFor("ЗАЗ").isNotEmpty())
    }

    @Test fun klineAndProtectedModeLimitationsAreNotHidden() {
        val soate = RussianVehicleCatalog.ecuEntries.single { it.controller == "СОАТЭ (ГАЗ)" }
        assertEquals(AdapterRequirement.KLINE_ONLY, soate.adapter)
        val protected = RussianVehicleCatalog.ecuEntries.single { it.controller == "Микас 12" }
        assertEquals(AdapterRequirement.KLINE_LONG_REQUEST, protected.adapter)
        assertFalse(protected.note.isBlank())
    }
}
