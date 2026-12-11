package com.example.elmdiag.data

import com.example.elmdiag.domain.AdapterCapability

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EcuCapabilityGateTest {
    private val identity = ObservedEcuIdentity(
        make = "Toyota", model = "Corolla", modelYear = 2020, market = "EU",
        ecuName = "Engine Control Module", supplier = "Denso",
        hardwareNumber = "89661-02A10", softwareNumber = "A123",
        protocol = EcuProtocol.CAN_UDS, diagnosticAddress = "7E0"
    )

    private val profile = VerifiedEcuCapabilityProfile(
        id = "toyota-corolla-2020-denso-eu",
        identity = identity,
        requiredAdapter = AdapterCapability.CAN_ISOTP,
        allowedOperations = setOf(EcuOperation.READ_IDENTIFICATION, EcuOperation.READ_DTC),
        evidenceReference = "physical-test-record:TC-2020-EU-01",
        physicallyValidated = true
    )

    @Test fun allowsOnlyExactValidatedIdentityAndDeclaredOperation() {
        assertTrue(EcuCapabilityGate.isAllowed(
            profile, identity, EcuOperation.READ_DTC, setOf(AdapterCapability.CAN_ISOTP)
        ))
        assertFalse(EcuCapabilityGate.isAllowed(
            profile, identity, EcuOperation.READ_LIVE_DATA, setOf(AdapterCapability.CAN_ISOTP)
        ))
    }

    @Test fun rejectsDifferentVehicleYearEcuSoftwareAndAddress() {
        val variants = listOf(
            identity.copy(modelYear = 2021),
            identity.copy(market = "US"),
            identity.copy(softwareNumber = "B999"),
            identity.copy(hardwareNumber = "OTHER"),
            identity.copy(diagnosticAddress = "7E1"),
            identity.copy(supplier = "Other")
        )
        variants.forEach { observed ->
            assertFalse(EcuCapabilityGate.isAllowed(
                profile, observed, EcuOperation.READ_DTC, setOf(AdapterCapability.CAN_ISOTP)
            ))
        }
    }

    @Test fun rejectsUnvalidatedProfileAndInsufficientAdapter() {
        val unvalidated = profile.copy(physicallyValidated = false)
        assertFalse(EcuCapabilityGate.isAllowed(
            unvalidated, identity, EcuOperation.READ_DTC, setOf(AdapterCapability.CAN_ISOTP)
        ))
        assertFalse(EcuCapabilityGate.isAllowed(
            profile, identity, EcuOperation.READ_DTC, setOf(AdapterCapability.ELM327_OBD2)
        ))
    }

    @Test fun refusesIncompleteProfileEvidenceAndIdentifiers() {
        val incompleteIdentity = identity.copy(softwareNumber = "")
        try {
            profile.copy(identity = incompleteIdentity)
            throw AssertionError("Expected incomplete ECU profile to be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected: an unknown ECU identity must never become an executable profile.
        }
    }
}
