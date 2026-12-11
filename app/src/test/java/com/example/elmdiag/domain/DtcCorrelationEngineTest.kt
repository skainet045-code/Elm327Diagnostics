package com.example.elmdiag.domain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class DtcCorrelationEngineTest {
 @Test fun misfireAndCatalystPrioritizeMisfire() { val r=DtcCorrelationEngine.analyze(listOf(TroubleCode("P0300"),TroubleCode("P0420")),emptyMap()).single(); assertEquals(DtcSeverity.URGENT,r.severity); assertTrue(r.summary.contains("P0420")); assertTrue(r.firstChecks.first().contains("мигающей MIL")) }
 @Test fun leanMixtureAndMafIncludeFuelTrimEvidence() { val readings=mapOf("06" to ObdReading("06","STFT B1",18.0,"%")); val r=DtcCorrelationEngine.analyze(listOf(TroubleCode("P0171"),TroubleCode("P0101")),readings).single(); assertEquals(listOf("P0171","P0101"),r.relatedCodes); assertTrue(r.evidence.contains("18.0%")) }
 @Test fun noUncorroboratedPatterns() { assertTrue(DtcCorrelationEngine.analyze(listOf(TroubleCode("P0171")),emptyMap()).isEmpty()); assertTrue(DtcCorrelationEngine.analyze(listOf(TroubleCode("P0420")),emptyMap()).isEmpty()) }
}
