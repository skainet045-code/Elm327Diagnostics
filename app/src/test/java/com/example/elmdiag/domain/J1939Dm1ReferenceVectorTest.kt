package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Executes the canonical J1939 DM1 JSON fixtures against the production payload parser.
 * These are implementation regression cases, not independent SAE conformance evidence.
 */
class J1939Dm1ReferenceVectorTest {
    @Test
    fun canonicalDm1VectorsMatchProductionParser() {
        val stream = javaClass.getResourceAsStream("/dm1-test-vectors.json")
            ?: error("Canonical library/j1939/dm1-test-vectors.json was not added to test resources")
        val json = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val cases = extractObjectsFromArray(json, "cases")
        assertEquals("All canonical DM1 cases must be executed", 6, cases.size)

        cases.forEach { case ->
            val id = stringField(case, "id")
            val input = stringFieldOrNull(case, "input_hex")
            if (input != null) {
                val expected = objectField(case, "expected")
                val expectedDtcs = Regex(
                    """\{\s*"spn":\s*(\d+|null),\s*"fmi":\s*(\d+|null),\s*"conversion_method":\s*(\d+),\s*"occurrence_count":\s*(\d+),\s*"raw_dtc_hex":\s*"([0-9A-F]+)"\s*\}"""
                ).findAll(expected).map { match ->
                    J1939Dtc(
                        match.groupValues[1].takeUnless { it == "null" }?.toInt(),
                        match.groupValues[2].takeUnless { it == "null" }?.toInt(),
                        match.groupValues[3].toInt(),
                        match.groupValues[4].toInt(),
                        match.groupValues[5]
                    )
                }.toList()
                val expectedMessage = J1939Dm1Message(
                    malfunctionIndicatorLamp = intField(expected, "malfunction_indicator_lamp"),
                    redStopLamp = intField(expected, "red_stop_lamp"),
                    amberWarningLamp = intField(expected, "amber_warning_lamp"),
                    protectLamp = intField(expected, "protect_lamp"),
                    lampFlashStatus = intField(expected, "lamp_flash_status"),
                    dtcs = expectedDtcs
                )
                assertEquals("DM1 fixture $id", expectedMessage, J1939Dm1Parser.parse(input))
            } else {
                assertTrue("Malformed fixture $id must expect null", case.contains("\"expected_parse_result\": null"))
                val inputs = arrayFieldStrings(case, "input_hex_cases")
                assertTrue("Malformed fixture $id must include inputs", inputs.isNotEmpty())
                inputs.forEach { malformed ->
                    assertNull("DM1 malformed input in $id: $malformed", J1939Dm1Parser.parse(malformed))
                }
            }
        }
    }

    private fun stringFieldOrNull(json: String, name: String): String? =
        Regex(""""$name"\s*:\s*"([^"]*)"""").find(json)?.groupValues?.get(1)

    private fun stringField(json: String, name: String): String =
        stringFieldOrNull(json, name) ?: error("Missing string field $name")

    private fun intField(json: String, name: String): Int =
        Regex(""""$name"\s*:\s*(\d+)""").find(json)?.groupValues?.get(1)?.toInt()
            ?: error("Missing integer field $name")

    private fun objectField(json: String, name: String): String {
        val start = Regex(""""$name"\s*:\s*\{""").find(json)?.range?.last
            ?: error("Missing object field $name")
        var depth = 1
        var inString = false
        var escaped = false
        for (index in start + 1 until json.length) {
            val char = json[index]
            if (inString) {
                if (escaped) escaped = false
                else if (char.code == 92) escaped = true
                else if (char == '"') inString = false
            } else when (char) {
                '"' -> inString = true
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return json.substring(start, index + 1)
                }
            }
        }
        error("Unterminated object field $name")
    }

    private fun arrayFieldStrings(json: String, name: String): List<String> {
        val start = Regex(""""$name"\s*:\s*\[""").find(json)?.range?.last
            ?: error("Missing array field $name")
        val end = json.indexOf(']', start + 1)
        if (end < 0) error("Unterminated array field $name")
        return Regex(""""([^"]*)"""").findAll(json.substring(start + 1, end))
            .map { it.groupValues[1] }.toList()
    }

    private fun extractObjectsFromArray(json: String, name: String): List<String> {
        val arrayStart = Regex(""""$name"\s*:\s*\[""").find(json)?.range?.last
            ?: error("Missing array field $name")
        val result = mutableListOf<String>()
        var objectStart = -1
        var depth = 0
        var inString = false
        var escaped = false
        for (index in arrayStart + 1 until json.length) {
            val char = json[index]
            if (inString) {
                if (escaped) escaped = false
                else if (char.code == 92) escaped = true
                else if (char == '"') inString = false
            } else when (char) {
                '"' -> inString = true
                '{' -> {
                    if (depth == 0) objectStart = index
                    depth++
                }
                '}' -> {
                    depth--
                    if (depth == 0 && objectStart >= 0) {
                        result += json.substring(objectStart, index + 1)
                        objectStart = -1
                    }
                }
                ']' -> if (depth == 0) return result
            }
        }
        error("Unterminated array field $name")
    }
}
