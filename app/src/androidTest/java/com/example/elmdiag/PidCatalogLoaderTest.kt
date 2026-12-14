package com.example.elmdiag

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.elmdiag.data.DiagnosticProfileLoader
import com.example.elmdiag.data.PidCatalogLoader
import com.example.elmdiag.data.PidCatalogValidator
import com.example.elmdiag.domain.ObdParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.json.JSONArray
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PidCatalogLoaderTest {
    @Test
    fun bundledCatalogLoadsWithUniqueCompleteDefinitions() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val definitions = PidCatalogLoader(context).load()

        assertEquals(92, definitions.size)
        assertEquals(definitions.size, definitions.map { it.pid }.distinct().size)
        assertTrue(definitions.all { it.name.isNotBlank() })
        assertTrue(definitions.all { it.unit.isNotBlank() })
        assertTrue(definitions.all { it.description.isNotBlank() })
        assertTrue(PidCatalogValidator.validate(definitions).isEmpty())
    }

    @Test
    fun protocolCatalogContainsOnlyImplementedDecoders() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val raw = context.assets.open("protocol-pids.json").bufferedReader().use { it.readText() }
        val entries = JSONArray(raw)
        for (index in 0 until entries.length()) {
            assertEquals("implemented_in_app", entries.getJSONObject(index).getString("decoder_status"))
        }
    }

    @Test
    fun fieldRecordedPid14ResponseDecodesThroughBundledRuntimeCatalog() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val definitions = PidCatalogLoader(context).load()
        val reading = ObdParser(definitions).parseMode01("41141478").single()

        assertEquals("14", reading.pid)
        assertEquals("Напряжение кислородного датчика №1", reading.name)
        assertEquals(0.10, reading.value, 0.0001)
        assertEquals("V", reading.unit)
    }

    @Test
    fun domesticEcuJsonLoadsAndParsesIntoDiagnosticProfiles() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val profiles = DiagnosticProfileLoader(context).load()

        assertTrue(profiles.any { it.id == "standard-obd2" && it.makes == setOf("vaz", "gaz", "uaz") })
        assertTrue(profiles.any { it.id == "lada-m74-kwp2000" })
        assertTrue(profiles.filter { "vaz" in it.makes }.all { it.id.startsWith("lada-") || it.id.startsWith("vaz-") || it.id.startsWith("renault-lada-") || it.id.startsWith("domestic-") || it.id == "standard-obd2" })
        assertTrue(profiles.any { it.id == "domestic-abs-bosch" && it.system == "ABS" })
        assertTrue(profiles.any { it.id == "domestic-eps" && it.system == "ЭУР" })
        assertTrue(profiles.any { it.id == "gaz-mikas71" && "gaz" in it.makes })
        assertTrue(profiles.any { it.id == "gaz-mikas72" && "uaz" in it.makes })
        assertTrue(profiles.any { it.id == "gaz-mikas11" && setOf("gaz", "uaz") == it.makes })
        assertTrue(profiles.any { it.id == "gaz-mikas103-uaz" && "uaz" in it.makes })
        assertTrue(profiles.none { it.id.startsWith("vag-") || it.id.startsWith("toyota-") || it.id.startsWith("hyundai-") })
        assertTrue(profiles.all { it.id.isNotBlank() && it.name.isNotBlank() })
        assertEquals(profiles.size, profiles.map { it.id }.distinct().size)
    }
}
