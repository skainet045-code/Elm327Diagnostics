package com.example.elmdiag.domain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
class UdsDataIdentifierAsciiTest {
 @Test fun decodesAsciiPartAndSoftwareDids() { assertEquals("ECU-123",UdsDataIdentifierParser.parseAscii("62 F1 87 45 43 55 2D 31 32 33","F187")); assertEquals("SW-1.2",UdsDataIdentifierParser.parseAscii("62F18953572D312E32","F189")) }
 @Test fun rejectsNegativeAndNonPrintablePayloads() { assertNull(UdsDataIdentifierParser.parseAscii("7F 22 31","F187")); assertNull(UdsDataIdentifierParser.parseAscii("62F1870001","F187")) }
}
