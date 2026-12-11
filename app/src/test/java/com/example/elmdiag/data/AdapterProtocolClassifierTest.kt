package com.example.elmdiag.data

import com.example.elmdiag.domain.AdapterCapability

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdapterProtocolClassifierTest {
    @Test fun recognizesCanWithoutClaimingUdsOrDoipCapability() {
        val result = AdapterProtocolClassifier.assess("A6")
        assertEquals(DetectedLinkProtocol.CAN_11BIT_500K, result.linkProtocol)
        assertTrue(AdapterCapability.ELM327_OBD2 in result.capabilities)
        assertFalse(AdapterCapability.CAN_ISOTP in result.capabilities)
        assertFalse(AdapterCapability.DOIP in result.capabilities)
    }

    @Test fun detectedCanLinkLayerDoesNotUnlockUdsEcuProfile() {
        val identity = ObservedEcuIdentity(
            make = "Example", model = "Vehicle", modelYear = 2024, market = "EU",
            ecuName = "Engine ECU", supplier = "Supplier", hardwareNumber = "HW1",
            softwareNumber = "SW1", protocol = EcuProtocol.CAN_UDS, diagnosticAddress = "7E0"
        )
        val profile = VerifiedEcuCapabilityProfile(
            id = "test-uds-profile", identity = identity,
            requiredAdapter = AdapterCapability.CAN_ISOTP,
            allowedOperations = setOf(EcuOperation.READ_DTC),
            evidenceReference = "test-fixture", physicallyValidated = true
        )
        val detected = AdapterProtocolClassifier.assess("A6")
        assertTrue(AdapterCapability.ELM327_OBD2 in detected.capabilities)
        assertFalse(AdapterCapability.CAN_ISOTP in detected.capabilities)
        assertFalse(EcuCapabilityGate.isAllowed(
            profile, identity, EcuOperation.READ_DTC, detected.capabilities
        ))
    }

    @Test fun normalizesAutomaticProtocolPrefixReturnedByAtdpn() {
        val result = AdapterProtocolClassifier.assess("A5")
        assertEquals(DetectedLinkProtocol.KWP2000_FAST_INIT, result.linkProtocol)
        assertTrue(AdapterCapability.KLINE in result.capabilities)
        assertFalse(AdapterCapability.CAN_ISOTP in result.capabilities)
    }

    @Test fun recognizesKLineAndJ1850Separately() {
        val kline = AdapterProtocolClassifier.assess("ATDPN3")
        assertEquals(DetectedLinkProtocol.ISO9141_2, kline.linkProtocol)
        assertTrue(AdapterCapability.KLINE in kline.capabilities)
        assertFalse(AdapterCapability.J1850 in kline.capabilities)

        val j1850 = AdapterProtocolClassifier.assess("2")
        assertEquals(DetectedLinkProtocol.J1850_VPW, j1850.linkProtocol)
        assertTrue(AdapterCapability.J1850 in j1850.capabilities)
        assertFalse(AdapterCapability.KLINE in j1850.capabilities)
    }

    @Test fun unknownAndAutomaticProtocolDoNotGrantCapabilities() {
        listOf("", "0", "D", "F", "AUTO", "NO DATA").forEach { response ->
            val result = AdapterProtocolClassifier.assess(response)
            assertEquals(DetectedLinkProtocol.UNKNOWN, result.linkProtocol)
            assertTrue(result.capabilities.isEmpty())
        }
    }

    @Test fun distinguishesJ1939FromUserDefinedCanProfiles() {
        val j1939 = AdapterProtocolClassifier.assess("A")
        assertEquals(DetectedLinkProtocol.J1939_29BIT_250K, j1939.linkProtocol)
        assertTrue(AdapterCapability.HEAVY_DUTY_J1939 in j1939.capabilities)
        assertFalse(AdapterCapability.ELM327_OBD2 in j1939.capabilities)
        assertFalse(AdapterCapability.CAN_ISOTP in j1939.capabilities)

        val automaticJ1939 = AdapterProtocolClassifier.assess("AA")
        assertEquals(DetectedLinkProtocol.J1939_29BIT_250K, automaticJ1939.linkProtocol)

        listOf("B", "C").forEach { number ->
            val userCan = AdapterProtocolClassifier.assess(number)
            assertTrue(userCan.linkProtocol == DetectedLinkProtocol.USER_CAN_1 ||
                userCan.linkProtocol == DetectedLinkProtocol.USER_CAN_2)
            assertTrue(userCan.capabilities.isEmpty())
        }
    }

    @Test fun supportsAllStandardElmProtocolNumbers() {
        val expected = mapOf(
            "1" to DetectedLinkProtocol.J1850_PWM,
            "2" to DetectedLinkProtocol.J1850_VPW,
            "3" to DetectedLinkProtocol.ISO9141_2,
            "4" to DetectedLinkProtocol.KWP2000_5_BAUD,
            "5" to DetectedLinkProtocol.KWP2000_FAST_INIT,
            "6" to DetectedLinkProtocol.CAN_11BIT_500K,
            "7" to DetectedLinkProtocol.CAN_29BIT_500K,
            "8" to DetectedLinkProtocol.CAN_11BIT_250K,
            "9" to DetectedLinkProtocol.CAN_29BIT_250K,
            "A" to DetectedLinkProtocol.J1939_29BIT_250K,
            "B" to DetectedLinkProtocol.USER_CAN_1,
            "C" to DetectedLinkProtocol.USER_CAN_2
        )
        expected.forEach { (number, protocol) ->
            assertEquals(protocol, AdapterProtocolClassifier.assess(number).linkProtocol)
        }
    }
}
