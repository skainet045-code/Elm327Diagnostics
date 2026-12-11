package com.example.elmdiag.domain

import org.junit.Assert.*
import org.junit.Test

class CustomPidEngineTest {
    @Test fun decodesTwoByteUdsValueWithArithmetic() {
        val pid = CustomPidDefinition("coolant", "Coolant", "22F190", "62F190", "(A*256+B)/10-40", "°C")
        assertEquals(21.6, CustomPidEngine.decode(pid, "62F1900268")!!, 0.0001)
    }
    @Test fun supportsByteVariablesBeyondZ() {
        val pid = CustomPidDefinition("long", "Long", "22F190", "62F190", "AA*256+AB")
        assertEquals(258.0, CustomPidEngine.decode(pid, "62F190" + "00".repeat(26) + "0102")!!, 0.0001)
    }
    @Test fun rejectsNegativeResponseAndMalformedFormula() {
        val valid = CustomPidDefinition("x", "X", "22F190", "62F190", "A")
        assertNull(CustomPidEngine.decode(valid, "7F2231"))
        assertNull(CustomPidEngine.decode(valid.copy(formula = "A/0"), "62F19001"))
        assertNull(CustomPidEngine.decode(valid.copy(formula = "A;System.exit(0)"), "62F19001"))
    }
    @Test fun supportsBitwiseFunctionsAndSignedValues() {
        val pid = CustomPidDefinition("bits", "Bits", "22F190", "62F190", "GetBit(A,3)*100+SIGNED(B)")
        assertEquals(72.0, CustomPidEngine.decode(pid, "62F19088E4")!!, 0.0001)
        val combined = pid.copy(formula = "ShortSigned(A,B)")
        assertEquals(-30492.0, CustomPidEngine.decode(combined, "62F19088E4")!!, 0.0001)
    }
    @Test fun supportsConditionalAndFloatFunctions() {
        val pid = CustomPidDefinition("if", "If", "22F190", "62F190", "if(A>5;5;A)")
        assertEquals(5.0, CustomPidEngine.decode(pid, "62F19009")!!, 0.0001)
        val float = pid.copy(formula = "FLOAT32(A,B,C,D)")
        assertEquals(1.0, CustomPidEngine.decode(float, "62F1903F800000")!!, 0.0001)
        val double = pid.copy(formula = "FLOAT64(A,B,C,D,E,F,G,H)")
        assertEquals(1.0, CustomPidEngine.decode(double, "62F1903FF0000000000000")!!, 0.0001)
    }
    @Test fun supportsComplementAndSingleEqualsComparison() {
        val pid = CustomPidDefinition("bits", "Bits", "22F190", "62F190", "@~A")
        assertEquals(-2.0, CustomPidEngine.decode(pid, "62F19001")!!, 0.0001)
        val conditional = pid.copy(formula = "if(A=1;10;20)")
        assertEquals(10.0, CustomPidEngine.decode(conditional, "62F19001")!!, 0.0001)
    }
    @Test fun supportsBitwiseShiftOperators() {
        val pid = CustomPidDefinition("shift", "Shift", "22F190", "62F190", "(A@<<8)+B")
        assertEquals(258.0, CustomPidEngine.decode(pid, "62F1900102")!!, 0.0001)
    }
    @Test fun rejectsAdapterStatusTextAndOversizedResponses() {
        val pid = CustomPidDefinition("x", "X", "22F190", "62F190", "A")
        assertNull(CustomPidEngine.decode(pid, "NO DATA"))
        assertNull(CustomPidEngine.decode(pid, "CAN ERROR 62F19001"))
        assertNull(CustomPidEngine.decode(pid, "62F190" + "00".repeat(2048)))
        assertEquals(1.0, CustomPidEngine.decode(pid, "62F19001>")!!, 0.0001)
    }

    @Test fun validatesReadOnlyHexRequestAndHeader() {
        val valid = CustomPidDefinition("x", "X", "22F190", "62F190", "A")
        assertNull(valid.validate())
        assertNotNull(valid.copy(request = "ATZ").validate())
        assertNotNull(valid.copy(request = "0401").validate())
        assertNotNull(valid.copy(request = "2EF190").validate())
        assertNotNull(valid.copy(header = "7E").validate())
        assertNotNull(valid.copy(responsePrefix = "5902").validate())
        assertNull(valid.copy(request = "1902", responsePrefix = "5902").validate())
        assertNull(valid.copy(request = "010C", responsePrefix = "410C").validate())
        assertNotNull(valid.copy(request = "010C", responsePrefix = "620C").validate())
        assertNotNull(valid.copy(request = "010D", responsePrefix = "410C").validate())
        assertNull(valid.copy(request = "1906ABCDEF01", responsePrefix = "5906ABCDEF").validate())
    }
}
