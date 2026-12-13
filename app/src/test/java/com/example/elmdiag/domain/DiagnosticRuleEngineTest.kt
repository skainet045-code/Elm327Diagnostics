package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticRuleEngineTest {
    @Test
    fun distinguishesLikelyIntakeLeakFromFuelDeliveryPattern() {
        val leak = DiagnosticRuleEngine.analyze(
            DiagnosticRuleInput(
                troubleCodes = listOf(TroubleCode("P0171")),
                idle = point("06" to 20.0, "07" to 10.0),
                loaded = point("06" to 5.0, "07" to 2.0)
            )
        ).single()
        assertEquals("Вероятен подсос воздуха во впуске", leak.title)
        assertEquals(75, leak.confidencePercent)
        assertTrue(leak.evidence.any { it.contains("Разница коррекций") })

        val fuel = DiagnosticRuleEngine.analyze(
            DiagnosticRuleInput(
                troubleCodes = listOf(TroubleCode("P0171")),
                idle = point("06" to 12.0, "07" to 10.0),
                loaded = point("06" to 18.0, "07" to 14.0)
            )
        ).single()
        assertEquals("Проверить подачу топлива под нагрузкой", fuel.title)
        assertTrue(fuel.recommendedChecks.any { it.contains("давление") })
    }

    @Test
    fun doesNotCompareDifferentTrimChannelsBetweenOperatingPoints() {
        val result = DiagnosticRuleEngine.analyze(
            DiagnosticRuleInput(
                troubleCodes = listOf(TroubleCode("P0171")),
                idle = point("06" to 20.0),
                loaded = point("07" to 0.0)
            )
        )
        assertEquals("Положительная коррекция на холостом ходу", result.single().title)
    }

    @Test
    fun mafFaultAddsEvidenceToLeanMixtureHypothesisWithoutDeclaringItRootCause() {
        val result = DiagnosticRuleEngine.analyze(
            DiagnosticRuleInput(
                troubleCodes = listOf(TroubleCode("P0171"), TroubleCode("P0101")),
                idle = point("06" to 14.0),
                loaded = point("06" to 16.0)
            )
        ).single()
        assertEquals("Проверить MAF и подачу топлива", result.title)
        assertTrue(result.relatedCodes.containsAll(listOf("P0101", "P0171")))
        assertTrue(result.likelyCause.contains("не измерено"))
    }

    @Test
    fun richMixtureRuleRequiresNegativeFuelTrimEvidence() {
        val result = DiagnosticRuleEngine.analyze(
            DiagnosticRuleInput(
                troubleCodes = listOf(TroubleCode("P0172")),
                idle = point("06" to -14.0, "07" to -12.0)
            )
        ).single()
        assertEquals("Подтверждается отрицательная коррекция смеси", result.title)
        assertTrue(result.confidencePercent in 1..100)
    }

    @Test
    fun oxygenSensorRuleDoesNotInferFailureFromOneVoltageSample() {
        val result = DiagnosticRuleEngine.analyze(
            DiagnosticRuleInput(
                troubleCodes = listOf(TroubleCode("P0133")),
                idle = point("14" to 0.45)
            )
        ).single()
        assertEquals(45, result.confidencePercent)
        assertTrue(result.likelyCause.contains("не позволяют оценить скорость переключения"))
    }

    @Test
    fun missingReadingsDoNotProduceInventedDiagnosis() {
        assertTrue(
            DiagnosticRuleEngine.analyze(
                DiagnosticRuleInput(listOf(TroubleCode("P0171")))
            ).isEmpty()
        )
        assertTrue(
            DiagnosticRuleEngine.analyze(
                DiagnosticRuleInput(listOf(TroubleCode("P0420")))
            ).isEmpty()
        )
    }

    private fun point(vararg values: Pair<String, Double>) = DiagnosticOperatingPoint(
        readings = values.associate { (pid, value) ->
            pid to ObdReading(pid, "PID $pid", value, if (pid in setOf("06", "07", "08", "09")) "%" else "V")
        }
    )
}
