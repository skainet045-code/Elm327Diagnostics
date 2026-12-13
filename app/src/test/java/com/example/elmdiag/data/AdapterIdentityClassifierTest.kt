package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdapterIdentityClassifierTest {
    @Test
    fun identifiesSelfReportedPicAndUsbBridgeWithoutAuthenticatingChip() {
        val result = AdapterIdentityClassifier.assess("ELM327 v1.5", "PIC18F25K80", "USB CH340")
        assertEquals("PIC18F25K80 (самоотчёт)", result.identity)
        assertEquals("CH340/CH341", result.transportChip)
        assertTrue(result.warnings.any { it.contains("подделать") })
        assertTrue(result.warnings.any { it.contains("K-Line") })
        assertTrue(result.warnings.any { it.contains("ATAL") })
    }

    @Test
    fun recognizesVlinkerAndObdlinkOnlyAsReportedNames() {
        assertEquals("vLinker (самоотчёт)", AdapterIdentityClassifier.assess("vLinker FS", "").identity)
        assertEquals("OBDLink (самоотчёт)", AdapterIdentityClassifier.assess("OBDLink MX+", "").identity)
    }

    @Test
    fun recognizesStnChipFamiliesWithoutClaimingHardwareValidation() {
        val expected = mapOf(
            "STN1110 v4.4" to "ScanTool STN1110 (самоотчёт)",
            "STN1170 v4.4" to "ScanTool STN1170 (самоотчёт)",
            "STN2100 v5.0" to "ScanTool STN2100 (самоотчёт)",
            "STN2120 v5.0" to "ScanTool STN2120 (самоотчёт)"
        )
        expected.forEach { (ati, identity) ->
            val result = AdapterIdentityClassifier.assess(ati, "")
            assertEquals(identity, result.identity)
            assertTrue(result.warnings.any { it.contains("STN распознан") })
            assertTrue(result.warnings.any { it.contains("не проверялись") })
        }
    }

    @Test
    fun detectsUsbBridgeOnlyWhenExplicitlyProvided() {
        assertEquals("FTDI", AdapterIdentityClassifier.assess("ELM327", "", "FT232R USB").transportChip)
        assertEquals("CP210x", AdapterIdentityClassifier.assess("ELM327", "", "Silicon Labs CP2102").transportChip)
        assertEquals(null, AdapterIdentityClassifier.assess("ELM327", "").transportChip)
    }

    @Test
    fun classifiesElmVersionAsSelfReported() {
        assertEquals(
            "ELM327 v2.1 (возможный клон)",
            AdapterIdentityClassifier.assess("ELM327 v2.1", "").identity
        )
    }
}
