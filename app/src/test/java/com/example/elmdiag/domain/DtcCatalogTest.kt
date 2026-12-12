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
        assertTrue(DtcCatalog.definition("P0128")!!.recommendedChecks.contains("термостат"))
        assertTrue(DtcCatalog.definition("P0135")!!.recommendedChecks.contains("нагреватель"))
        assertTrue(DtcCatalog.definition("P0563")!!.explanation.contains("выше"))
        assertTrue(DtcCatalog.definition("U0100")!!.title.contains("ECM"))
        assertTrue(DtcCatalog.definition("C0035")!!.recommendedChecks.contains("подходящим сканером"))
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
