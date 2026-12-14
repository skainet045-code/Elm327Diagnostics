package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ElmAdapterCompatibilityClassifierTest {
    @Test
    fun acceptsV15OnlyWhenBothExtendedCommandsAreSupported() {
        val result = ElmAdapterCompatibilityClassifier.assess(
            ati = "ELM327 v1.5",
            atal = "OK",
            atpps = "PPS: 00 00 00 00"
        )

        assertEquals(ElmAdapterCompatibilityLevel.FULL_ELM_V15, result.level)
        assertEquals(true, result.supportsKLine)
    }

    @Test
    fun classifiesAdapterAsLimitedWhenAtalIsRejected() {
        val result = ElmAdapterCompatibilityClassifier.assess("ELM327 v1.5", "?", "OK")

        assertEquals(ElmAdapterCompatibilityLevel.LIMITED_CLONE_V21, result.level)
        assertEquals(false, result.supportsKLine)
    }

    @Test
    fun classifiesAdapterAsLimitedWhenProgrammableParametersAreRejected() {
        val result = ElmAdapterCompatibilityClassifier.assess("ELM327 v1.5", "OK", "ERROR")

        assertEquals(ElmAdapterCompatibilityLevel.LIMITED_CLONE_V21, result.level)
        assertEquals(false, result.supportsKLine)
    }

    @Test
    fun treatsSelfReportedV21AsLimitedEvenIfProbeCommandsRespond() {
        val result = ElmAdapterCompatibilityClassifier.assess("ELM327 v2.1", "OK", "PPS: 00")

        assertEquals(ElmAdapterCompatibilityLevel.LIMITED_CLONE_V21, result.level)
    }

    @Test
    fun missingProbeResponseRemainsIndeterminateInsteadOfCallingAdapterAClone() {
        val result = ElmAdapterCompatibilityClassifier.assess("ELM327 v1.5", "", "PPS: 00")

        assertEquals(ElmAdapterCompatibilityLevel.INDETERMINATE, result.level)
        assertEquals(null, result.supportsKLine)
    }

    @Test
    fun doesNotClaimV15WhenVersionIsUnknown() {
        val result = ElmAdapterCompatibilityClassifier.assess("ELM327", "OK", "PPS: 00")

        assertEquals(ElmAdapterCompatibilityLevel.INDETERMINATE, result.level)
        assertEquals(null, result.supportsKLine)
    }
}
