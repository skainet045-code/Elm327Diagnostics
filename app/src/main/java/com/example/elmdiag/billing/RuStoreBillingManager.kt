package com.example.elmdiag.billing

/**
 * Store-neutral contract for TORQMAX Pro entitlement checks.
 * The SDK adapter maps verified RuStore purchase/subscription responses to these states.
 */
interface RuStoreBillingManager {
    suspend fun checkPurchase(productId: String): ProEntitlement
    suspend fun checkSubscription(subscriptionId: String): ProEntitlement
}

sealed interface ProEntitlement {
    data object Active : ProEntitlement
    data object Inactive : ProEntitlement
    data class Unavailable(val reason: String) : ProEntitlement
}

/** Safe default until a RuStore console app id and product identifiers are configured. */
class UnconfiguredRuStoreBillingManager : RuStoreBillingManager {
    override suspend fun checkPurchase(productId: String): ProEntitlement =
        ProEntitlement.Unavailable("RuStore billing is not configured")

    override suspend fun checkSubscription(subscriptionId: String): ProEntitlement =
        ProEntitlement.Unavailable("RuStore billing is not configured")
}
