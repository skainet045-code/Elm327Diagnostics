package com.example.elmdiag

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.elmdiag.data.VehicleReferenceCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VehicleReferenceCatalogTest {
    private val catalog by lazy {
        VehicleReferenceCatalog(InstrumentationRegistry.getInstrumentation().targetContext)
    }

    @Test
    fun moduleMapContainsSupportedBusTypesAndManufacturerPriority() {
        val roles = catalog.moduleRoles()
        assertEquals(
            listOf("ECM", "TCM", "ABS", "SRS", "IPC", "BCM", "EPS", "HVAC"),
            roles.sortedBy { it.priority }.map { it.id }
        )
        assertEquals("LADA", catalog.modulePriorities().first { "ВАЗ" in it.aliases }.make)
        assertTrue(catalog.priorityFor("Toyota").contains("ECM"))
    }

    @Test
    fun obdLocationIsModelScopedAndMarkedApproximate() {
        val location = catalog.obdLocation("LADA", "Vesta")
        assertNotNull(location)
        assertEquals("approximate", location?.confidence)
        assertNull(catalog.obdLocation("LADA", "Unknown model"))
    }

    @Test
    fun dtcLoaderLoadsGenericAndOnlyRequestedBrandAsset() {
        assertEquals("vag.json", catalog.dtcFileFor("Volkswagen"))
        assertEquals("hyundai_kia.json", catalog.dtcFileFor("Kia"))
        val entries = catalog.loadDtc("LADA")
        assertTrue(entries.any { it.code == "P0300" })
    }

    @Test
    fun vazFamiliesAreAvailableAsOfflineConfiguration() {
        val json = catalog.vazFamilyJson()
        assertTrue(json.contains("vaz-janvar-51"))
        assertTrue(json.contains("vaz-bosch-m797"))
        assertTrue(json.contains("vaz-itelma-m86-me1797"))
        assertTrue(json.contains("\"autoExecute\": false"))
    }
}
