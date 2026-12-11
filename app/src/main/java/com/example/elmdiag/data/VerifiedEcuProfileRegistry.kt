package com.example.elmdiag.data

import com.example.elmdiag.domain.AdapterCapability

/**
 * Runtime registry for profiles backed by documented evidence and physical validation.
 *
 * The application intentionally ships with no OEM profiles until their identifiers,
 * protocol requirements and supported operations have been verified on real vehicles.
 */
class VerifiedEcuProfileRegistry(
    profiles: Collection<VerifiedEcuCapabilityProfile> = emptyList()
) {
    private val profilesById: Map<String, VerifiedEcuCapabilityProfile>

    init {
        require(profiles.map { it.id }.distinct().size == profiles.size) {
            "ECU profile IDs must be unique"
        }
        require(profiles.map { it.identity }.distinct().size == profiles.size) {
            "ECU profile identities must be unique"
        }
        profiles.forEach { profile ->
            require(profile.physicallyValidated) {
                "Unvalidated ECU profiles cannot enter the runtime registry"
            }
        }
        profilesById = profiles.associateBy { it.id }
    }

    fun all(): List<VerifiedEcuCapabilityProfile> = profilesById.values.toList()

    fun findExact(identity: ObservedEcuIdentity): VerifiedEcuCapabilityProfile? =
        profilesById.values.singleOrNull { it.identity == identity }

    fun allows(
        identity: ObservedEcuIdentity,
        operation: EcuOperation,
        adapterCapabilities: Set<AdapterCapability>
    ): Boolean {
        val profile = findExact(identity) ?: return false
        return EcuCapabilityGate.isAllowed(profile, identity, operation, adapterCapabilities)
    }
}
