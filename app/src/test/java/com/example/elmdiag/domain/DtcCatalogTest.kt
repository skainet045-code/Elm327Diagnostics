package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DtcCatalogTest {
    @Test fun providesRussianExplanationForCommonGenericCodes() {
        val enriched = DtcCatalog.enrich(TroubleCode("P0304"))
        assertTrue(enriched.description.contains("цилиндр 4"))
        assertTrue(enriched.description.contains("компрессию"))
        assertTrue(enriched.description.contains("Приоритет"))
    }

    @Test fun identifiesTransmissionAndCatalystCodes() {
        assertTrue(DtcCatalog.enrich(TroubleCode("P0700")).description.contains("трансмиссии"))
        assertTrue(DtcCatalog.enrich(TroubleCode("P0420")).description.contains("каталитического нейтрализатора"))
    }

    @Test fun includesAdditionalStandardGenericPowertrainAndNetworkCodes() {
        listOf("P0128", "P0135", "P0563", "U0100", "C0035").forEach { code ->
            val definition = DtcCatalog.definition(code)
            assertTrue("Missing curated entry for $code", definition != null)
            assertTrue("Missing title for $code", definition!!.title.isNotBlank())
            assertTrue("Missing explanation for $code", definition.explanation.isNotBlank())
            assertTrue("Missing causes for $code", definition.commonCauses.isNotBlank())
            assertTrue("Missing checks for $code", definition.recommendedChecks.isNotBlank())
        }
    }

    @Test fun unknownCodesArePreservedWithoutInventedMeaning() {
        val original = TroubleCode("U3000", mode = 7)
        val enriched = DtcCatalog.enrich(original)
        assertEquals(original.code, enriched.code)
        assertEquals(original.mode, enriched.mode)
        assertTrue(enriched.description.contains("Локального проверенного описания нет"))
        assertTrue(enriched.description.contains("стандартизованному семейству OBD-II"))
        assertTrue(enriched.description.contains("Сеть и связь блоков"))
    }
    @Test fun unknownGenericCodeIsIdentifiedWithoutInventingItsDescription() {
        val enriched = DtcCatalog.enrich(TroubleCode("P0200"))
        assertTrue(enriched.description.contains("стандартизованному семейству OBD-II"))
        assertTrue(enriched.description.contains("Двигатель и трансмиссия"))
        assertTrue(enriched.description.contains("не следует считать универсальную расшифровку подтверждённой"))
    }

}
