package com.example.elmdiag

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.elmdiag.data.RussianDtcDatabaseLoader
import com.example.elmdiag.data.RussianVehicleCatalogLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RussianOfflineCatalogTest {
    @Test
    fun russianVehicleCatalogLoadsAllDomesticMakesAndEcuFamilies() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val catalog = RussianVehicleCatalogLoader(context).load()

        assertEquals(setOf("vaz", "gaz", "uaz"), catalog.makes.map { it.id }.toSet())
        assertTrue(catalog.makes.sumOf { it.vehicles.size } >= 20)
        assertTrue(catalog.ecuFamilies.size >= 30)
        assertTrue(catalog.ecuFamilies.all { it.make in setOf("vaz", "gaz", "uaz") })
        val m74 = catalog.ecuFamilies.single { it.name == "М74 (K-Line)" }
        assertEquals("ATSP5", m74.elmProtocol)
        assertEquals("81 10 F1", m74.elmHeader)
        assertEquals("10 81", m74.sessionOpen)
        assertEquals("21 01", m74.telemetryRequest)
        assertEquals("21 80", m74.passportRequest)
        val unverified = catalog.ecuFamilies.single { it.name == "Bosch M7.9.7" }
        assertNull(unverified.elmHeader)
        assertNull(unverified.sessionOpen)
    }

    @Test
    fun russianDtcDatabaseLoadsCompleteExplanations() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val entries = RussianDtcDatabaseLoader(context).load()

        assertTrue("Offline Russian DTC database must contain at least 300 entries", entries.size >= 300)
        assertTrue(entries.any { it.code.startsWith("P0") })
        assertTrue(entries.any { it.code.startsWith("P2") })
        assertTrue(entries.any { it.code.startsWith("B0") })
        assertTrue(entries.any { it.code.startsWith("C0") })
        assertTrue(entries.all { !Regex("[A-Za-z]{5,}").containsMatchIn(it.title) })
        assertTrue(entries.all {
            it.code.matches(Regex("[PCBU][0-9A-F]{4}")) &&
                it.title.isNotBlank() && it.commonCauses.isNotBlank() && it.recommendedChecks.isNotBlank()
        })
        assertNotNull(entries.singleOrNull { it.code == "P0335" })
        assertNotNull(entries.singleOrNull { it.code == "U0121" })
    }

    @Test
    fun vehicleCatalogParserRejectsMakesOutsideTheProductScope() {
        val foreignCatalog = """{"schemaVersion":1,"makes":[
            {"id":"aurus","name":"Aurus","vehicles":[{"id":"a","name":"Senat"}]}
        ],"ecuFamilies":[]}"""
        kotlin.runCatching { RussianVehicleCatalogLoader.parse(foreignCatalog) }.onSuccess {
            throw AssertionError("Only VAZ/Lada, GAZ and UAZ are allowed in the product catalog")
        }
    }

    @Test
    fun parsersRejectDuplicateAndMalformedRecords() {
        val duplicate = """{"schemaVersion":1,"scope":"test","codes":[
            {"code":"P0100","title":"A","explanation":"A","commonCauses":"A","recommendedChecks":"A","severity":"INFO"},
            {"code":"P0100","title":"B","explanation":"B","commonCauses":"B","recommendedChecks":"B","severity":"INFO"}]}"""
        kotlin.runCatching { RussianDtcDatabaseLoader.parse(duplicate) }.onSuccess {
            throw AssertionError("Duplicate DTCs must be rejected")
        }
    }
}
