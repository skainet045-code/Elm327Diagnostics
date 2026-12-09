package com.example.elmdiag.data

/**
 * Operations are enabled per exact ECU profile, never from make/model selection alone.
 * This registry is deliberately conservative: every identity field must match exactly.
 */
enum class EcuOperation {
    READ_IDENTIFICATION,
    READ_DTC,
    READ_LIVE_DATA,
    BIDIRECTIONAL_TEST,
    SERVICE_FUNCTION,
    PROGRAMMING
}

enum class EcuProtocol {
    OBD2_CAN,
    ISO9141_KLINE,
    KWP2000,
    CAN_UDS,
    J1850,
    J1939,
    DOIP,
    OEM
}

enum class AdapterCapability {
    ELM327_OBD2,
    KLINE,
    CAN_ISOTP,
    J1850,
    HEAVY_DUTY_J1939,
    DOIP,
    OEM_VCI
}

data class ObservedEcuIdentity(
    val make: String,
    val model: String,
    val modelYear: Int,
    val market: String,
    val ecuName: String,
    val supplier: String,
    val hardwareNumber: String,
    val softwareNumber: String,
    val protocol: EcuProtocol,
    val diagnosticAddress: String
)

data class VerifiedEcuCapabilityProfile(
    val id: String,
    val identity: ObservedEcuIdentity,
    val requiredAdapter: AdapterCapability,
    val allowedOperations: Set<EcuOperation>,
    val evidenceReference: String,
    val physicallyValidated: Boolean
) {
    init {
        require(id.isNotBlank()) { "Profile id must not be blank" }
        require(evidenceReference.isNotBlank()) { "Evidence reference is required" }
        require(identity.make.isNotBlank() && identity.model.isNotBlank()) {
            "Exact vehicle make and model are required"
        }
        require(identity.modelYear > 0) { "Exact model year is required" }
        require(identity.market.isNotBlank()) { "Exact vehicle market is required" }
        require(identity.ecuName.isNotBlank() && identity.supplier.isNotBlank()) {
            "ECU name and supplier are required"
        }
        require(identity.hardwareNumber.isNotBlank() && identity.softwareNumber.isNotBlank()) {
            "Exact ECU hardware and software numbers are required"
        }
        require(identity.diagnosticAddress.isNotBlank()) { "Diagnostic address is required" }
        require(allowedOperations.isNotEmpty()) { "At least one explicitly validated operation is required" }
    }
}

object EcuCapabilityGate {
    /**
     * A command is eligible only after exact vehicle + ECU identity match, physical validation,
     * explicit operation approval, and adapter capability match. This does not execute commands.
     */
    fun isAllowed(
        profile: VerifiedEcuCapabilityProfile,
        observed: ObservedEcuIdentity,
        operation: EcuOperation,
        adapterCapabilities: Set<AdapterCapability>
    ): Boolean {
        return profile.physicallyValidated &&
            profile.identity == observed &&
            operation in profile.allowedOperations &&
            profile.requiredAdapter in adapterCapabilities
    }
}
