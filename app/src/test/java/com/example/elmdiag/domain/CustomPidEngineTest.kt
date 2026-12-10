package com.example.elmdiag.domain

import org.junit.Assert.*
import org.junit.Test

class CustomPidEngineTest {
    @Test fun decodesTwoByteUdsValueWithArithmetic() {
        val pid = CustomPidDefinition("coolant", "Coolant", "22F190", "62F190", "(A*256+B)/10-40", "°C")
        assertEquals(21.6, CustomPidEngine.decode(pid, "62F1900268"), 0.0001)
    }
    @Test fun supportsByteVariablesBeyondZ() {
        val pid = CustomPidDefinition("long", "Long", "22F190", "62F190", "AA*256+AB")
        assertEquals(258.0, CustomPidEngine.decode(pid, "62F190" + "00".repeat(26) + "0102"), 0.0001)
    }
    @Test fun rejectsNegativeResponseAndMalformedFormula() {
        val valid = CustomPidDefinition("x", "X", "22F190", "62F190", "A")
        assertNull(CustomPidEngine.decode(valid, "7F2231"))
        assertNull(CustomPidEngine.decode(valid.copy(formula = "A/0"), "62F19001"))
        assertNull(CustomPidEngine.decode(valid.copy(formula = "A;System.exit(0)"), "62F19001"))
    }
    @Test fun validatesReadOnlyHexRequestAndHeader() {
        val valid = CustomPidDefinition("x", "X", "22F190", "62F190", "A")
        assertNull(valid.validate())
        assertNotNull(valid.copy(request = "ATZ").validate())
        assertNotNull(valid.copy(header = "7E").validate())
    }
}
