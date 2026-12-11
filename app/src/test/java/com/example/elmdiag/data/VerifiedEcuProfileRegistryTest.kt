package com.example.elmdiag.data

import com.example.elmdiag.domain.AdapterCapability

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VerifiedEcuProfileRegistryTest {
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

    @Test fun emptyRegistryDoesNotPretendAnyOemProfileExists() {
        val registry = VerifiedEcuProfileRegistry()
        assertTrue(registry.all().isEmpty())
        assertNull(registry.findExact(identity))
        assertFalse(registry.allows(identity, EcuOperation.READ_DTC, setOf(AdapterCapability.CAN_ISOTP)))
    }

    @Test fun exactIdentityReturnsOnlyMatchingProfile() {
        val registry = VerifiedEcuProfileRegistry(listOf(profile))
        assertNotNull(registry.findExact(identity))
        assertNull(registry.findExact(identity.copy(modelYear = 2021)))
        assertTrue(registry.allows(identity, EcuOperation.READ_DTC, setOf(AdapterCapability.CAN_ISOTP)))
        assertFalse(registry.allows(identity, EcuOperation.READ_LIVE_DATA, setOf(AdapterCapability.CAN_ISOTP)))
    }

    @Test fun rejectsDuplicateIdsAndUnvalidatedProfiles() {
        try {
            VerifiedEcuProfileRegistry(listOf(profile, profile.copy(identity = identity.copy(modelYear = 2021))))
            throw AssertionError("Expected duplicate ID to be rejected")
        } catch (_: IllegalArgumentException) { }

        try {
            VerifiedEcuProfileRegistry(listOf(profile.copy(physicallyValidated = false)))
            throw AssertionError("Expected unvalidated profile to be rejected")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun rejectsAmbiguousDuplicateExactIdentities() {
        val duplicateIdentity = profile.copy(id = "second-profile")
        try {
            VerifiedEcuProfileRegistry(listOf(profile, duplicateIdentity))
            throw AssertionError("Expected duplicate exact ECU identity to be rejected")
        } catch (_: IllegalArgumentException) {
            // Two records for one exact ECU identity would make lookup ambiguous.
        }
    }

    @Test fun preservesOnlyExplicitlyApprovedOperations() {
        val registry = VerifiedEcuProfileRegistry(listOf(profile))
        assertEquals(
            setOf(EcuOperation.READ_IDENTIFICATION, EcuOperation.READ_DTC),
            registry.findExact(identity)?.allowedOperations
        )
    }
}
