package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PidReferenceGuidanceTest {
    @Test
    fun exposesWarmIdleReferencesForCommonSensors() {
        listOf("05", "06", "07", "0B", "0C", "0E", "0F", "10", "14", "15", "42").forEach { pid ->
            val entry = PidReferenceGuidance.forPid(pid)
            assertTrue("Missing normal range for PID $pid", entry.normalRangeText.isNotBlank())
            assertTrue("Missing diagnostic hint for PID $pid", entry.diagnosticHint.isNotBlank())
        }
    }

    @Test
    fun unknownPidDoesNotInventReferenceValues() {
        val entry = PidReferenceGuidance.forPid("EE")
        assertEquals("", entry.normalRangeText)
        assertEquals("", entry.diagnosticHint)
    }

    @Test
    fun parserCarriesReferenceHintsIntoLiveReading() {
        val definition = PidDefinition("10", "MAF", "g/s", formula = "maf")
        val reading = ObdParser(listOf(definition)).parseMode01("41101000").single()
        assertEquals(definition.normalRangeText, reading.normalRangeText)
        assertEquals(definition.diagnosticHint, reading.diagnosticHint)
    }
}
