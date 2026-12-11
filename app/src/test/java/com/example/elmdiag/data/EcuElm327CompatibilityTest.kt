package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EcuElm327CompatibilityTest {
    @Test
    fun everyCataloguedVehicleSystemHasAnExplicitElm327AccessClassification() {
        val families = EcuSystemCatalog.allFamilies()
        assertTrue(families.size >= 20)
        families.forEach { family ->
            val support = family.elm327Access()
            assertTrue("${family.name} must explain its ELM327 access", support.title.isNotBlank())
            assertTrue("${family.name} must explain its limitations", support.details.isNotBlank())
        }
    }

    @Test
    fun onlyStandardizedPowertrainAndEmissionsSystemsAreMarkedGenericObdTwo() {
        val generic = EcuSystemCatalog.allFamilies()
            .filter { it.elm327Access().level == EcuElm327AccessLevel.GENERIC_OBD_II }
            .toSet()

        assertEquals(setOf(EcuSystemFamily.ENGINE, EcuSystemFamily.EMISSIONS), generic)
    }

    @Test
    fun heavyDutyAndRadioFrequencySystemsRequireMoreThanOrdinaryElm327() {
        assertEquals(
            EcuElm327AccessLevel.SPECIALIZED_INTERFACE,
            EcuSystemFamily.HEAVY_DUTY.elm327Access().level
        )
        assertEquals(
            EcuElm327AccessLevel.VEHICLE_SPECIFIC,
            EcuSystemFamily.TPMS.elm327Access().level
        )
    }
}
