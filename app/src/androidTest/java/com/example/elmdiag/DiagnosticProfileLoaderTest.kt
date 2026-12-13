package com.example.elmdiag

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.elmdiag.data.DiagnosticProfileLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DiagnosticProfileLoaderTest {
    @Test
    fun bundledProfilesExposeStandardDefaultAndM74KwpScaffold() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val profiles = DiagnosticProfileLoader(context).load()

        assertEquals(DiagnosticProfileLoader.DEFAULT_PROFILE_ID, profiles.first().id)
        assertEquals("standard", profiles.first().protocol)
        val m74 = profiles.single { it.id == "lada-m74-kwp2000" }
        assertEquals("kwp2000", m74.protocol)
        assertTrue(m74.parameters.isEmpty())
        assertTrue(m74.adcReadCommand == null)
        assertTrue(m74.capabilities.contains("read-only"))
        assertTrue(!m74.capabilities.contains("adc-read"))
        assertTrue(!m74.verified)
        assertEquals(38, profiles.size)
        assertTrue(profiles.any { it.id == "lada-bosch-m797" })
        assertTrue(profiles.any { it.id == "lada-janvar72" })
        listOf("vaz-janvar51", "vaz-bosch-mp70", "vaz-itelma-m73", "vaz-itelma-m75",
            "vaz-m86", "vaz-bosch-me1797", "renault-lada-ems3132", "gaz-mikas71",
            "gaz-mikas114", "gaz-mikas12", "uaz-bosch-me1797", "domestic-abs-bosch",
            "domestic-srs", "domestic-eps", "domestic-bcm", "domestic-hvac")
            .forEach { id -> assertTrue("Missing domestic ECU profile: $id", profiles.any { it.id == id }) }
        assertTrue(profiles.all { !it.verified && it.capabilities.none { capability ->
            capability == "actuator-control" || capability == "service-reset"
        } })
    }
}
