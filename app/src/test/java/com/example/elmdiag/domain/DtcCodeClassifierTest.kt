package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DtcCodeClassifierTest {
    @Test
    fun classifiesAllFourDtcSystems() {
        assertEquals(DtcSystem.POWERTRAIN, DtcCodeClassifier.classify("P0133")?.system)
        assertEquals(DtcSystem.CHASSIS, DtcCodeClassifier.classify("C1234")?.system)
        assertEquals(DtcSystem.BODY, DtcCodeClassifier.classify("B0001")?.system)
        assertEquals(DtcSystem.NETWORK, DtcCodeClassifier.classify("U0100")?.system)
    }

    @Test
    fun distinguishesGenericAndManufacturerSpecificFamilies() {
        assertEquals(
            DtcCodeOrigin.STANDARDIZED_GENERIC,
            DtcCodeClassifier.classify("P0200")?.origin
        )
        assertEquals(
            DtcCodeOrigin.MANUFACTURER_SPECIFIC,
            DtcCodeClassifier.classify("P1234")?.origin
        )
        assertEquals(
            DtcCodeOrigin.MANUFACTURER_SPECIFIC,
            DtcCodeClassifier.classify("U2100")?.origin
        )
        assertEquals(
            DtcCodeOrigin.STANDARDIZED_GENERIC,
            DtcCodeClassifier.classify("U3000")?.origin
        )
        assertEquals(
            DtcCodeOrigin.MANUFACTURER_SPECIFIC,
            DtcCodeClassifier.classify("P3000")?.origin
        )
        assertEquals(
            DtcCodeOrigin.STANDARDIZED_GENERIC,
            DtcCodeClassifier.classify("P3400")?.origin
        )
        assertEquals(
            DtcCodeOrigin.RESERVED_OR_UNCLEAR,
            DtcCodeClassifier.classify("P3A00")?.origin
        )
    }

    @Test
    fun rejectsMalformedCodesInsteadOfGuessing() {
        listOf("", "P123", "P12345", "X1234", "PZ234", "P01G3").forEach {
            assertNull(DtcCodeClassifier.classify(it))
        }
    }

    @Test
    fun normalizesWhitespaceAndCase() {
        assertEquals("u0100", DtcCodeClassifier.classify(" u0100 ")?.code?.lowercase())
    }
}
