package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DiagnosticProfileParameterTest {
    @Test
    fun derivesPositiveResponseForKwpAndUdsRequests() {
        val uds = DiagnosticProfileParameter("coolant", "Coolant", "22 F4 0D", "A-40", "°C")
            .toCustomPidDefinition("test")
        assertEquals("22F40D", uds.request)
        assertEquals("62F40D", uds.responsePrefix)
        val kwp = DiagnosticProfileParameter("rpm", "RPM", "21 01", "A*256+B", "rpm")
            .toCustomPidDefinition("lada")
        assertEquals("2101", kwp.request)
        assertEquals("6101", kwp.responsePrefix)
    }

    @Test
    fun declarativeProfileParameterDecodesWithTorqueByteFormula() {
        val definition = DiagnosticProfileParameter("temp", "Temperature", "22F40D", "(A*256+B)/10-40", "°C")
            .toCustomPidDefinition("test")
        assertEquals(21.6, CustomPidEngine.decode(definition, "62F40D0268")!!, 0.0001)
    }
}
