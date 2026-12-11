package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Executes the canonical JSON regression vectors against the production decoder.
 * The vectors exercise arithmetic behavior; they are not normative conformance evidence.
 */
class ObdFormulaReferenceVectorTest {
    private data class Vector(
        val formula: String,
        val data: String,
        val expected: Double,
        val unit: String
    )

    @Test
    fun canonicalReferenceVectorsMatchProductionDecoder() {
        val resource = javaClass.getResourceAsStream("/formula-test-vectors.json")
            ?: error("Canonical library/obd2/formula-test-vectors.json was not added to test resources")
        val json = resource.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val vectorPattern = Regex(
            """\{\s*"formula":\s*"([^"]+)",\s*"data":\s*"([0-9A-Fa-f]+)",\s*"expected":\s*(-?(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?),\s*"unit":\s*"([^"]+)"\s*\}"""
        )
        val vectors = vectorPattern.findAll(json).map { match ->
            Vector(
                formula = match.groupValues[1],
                data = match.groupValues[2],
                expected = match.groupValues[3].toDouble(),
                unit = match.groupValues[4]
            )
        }.toList()

        assertTrue("Reference vector file must contain regression cases", vectors.isNotEmpty())
        assertEquals(
            "Every production formula must have a canonical reference vector",
            ObdPidFormula.supportedFormulas,
            vectors.map { it.formula }.toSet()
        )

        vectors.forEach { vector ->
            val parser = ObdParser(
                listOf(
                    PidDefinition(
                        pid = "01",
                        name = vector.formula,
                        unit = vector.unit,
                        formula = vector.formula
                    )
                )
            )
            val reading = parser.parseMode01("4101" + vector.data).singleOrNull()
            assertTrue("No reading produced for ${vector.formula}", reading != null)
            assertEquals("Unit mismatch for ${vector.formula}", vector.unit, reading!!.unit)
            assertEquals(
                "Arithmetic mismatch for ${vector.formula} / ${vector.data}",
                vector.expected,
                reading.value,
                1e-8
            )
        }
    }
}
