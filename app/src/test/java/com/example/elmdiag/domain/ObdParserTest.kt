package com.example.elmdiag.domain
import org.junit.Assert.assertEquals
import org.junit.Test
class ObdParserTest {
 private val parser=ObdParser(listOf(PidDefinition("0C","RPM","rpm",formula="rpm"),PidDefinition("05","Coolant","°C",formula="temperature"),PidDefinition("0D","Speed","km/h",formula="speed")))
 @Test fun parsesCommonLivePids() {
  assertEquals(1726.0,parser.parseMode01("41 0C 1A F8").single().value,0.001)
  assertEquals(90.0,parser.parseMode01("41 05 82").single().value,0.001)
  assertEquals(100.0,parser.parseMode01("41 0D 64").single().value,0.001)
 }
 @Test fun parsesDtc() { assertEquals("P0133",parser.parseMode03("43 01 33 00 00").first().code) }
}
