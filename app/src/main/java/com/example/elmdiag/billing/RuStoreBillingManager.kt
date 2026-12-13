package com.example.elmdiag.billing

import com.example.elmdiag.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import ru.rustore.sdk.core.tasks.Task
import ru.rustore.sdk.pay.RuStorePayClient
import ru.rustore.sdk.pay.model.ProductPurchase
import ru.rustore.sdk.pay.model.ProductPurchaseStatus
import ru.rustore.sdk.pay.model.Purchase
import ru.rustore.sdk.pay.model.SubscriptionPurchase
import ru.rustore.sdk.pay.model.SubscriptionPurchaseStatus
import java.util.Date
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Store-neutral contract for TORQMAX Pro entitlement checks. */
interface RuStoreBillingManager {
    suspend fun checkPurchase(productId: String): ProEntitlement
    suspend fun checkSubscription(subscriptionId: String): ProEntitlement
}

sealed interface ProEntitlement {
    data object Active : ProEntitlement
    data object Inactive : ProEntitlement
    data class Unavailable(val reason: String) : ProEntitlement
}

/**
 * RuStore SDK adapter. Only final CONFIRMED one-time purchases and unexpired ACTIVE
 * subscriptions grant Pro. Intermediate, paused, refunded or unknown states never grant.
 */
class RuStoreSdkBillingManager(
    private val consoleAppId: String = BuildConfig.RUSTORE_CONSOLE_APP_ID
) : RuStoreBillingManager {
    override suspend fun checkPurchase(productId: String): ProEntitlement =
        checkEntitlement(productId) { purchases ->
            purchases.filterIsInstance<ProductPurchase>().any { purchase ->
                purchase.productId.value == productId &&
                    purchase.status == ProductPurchaseStatus.CONFIRMED
            }
        }

    override suspend fun checkSubscription(subscriptionId: String): ProEntitlement =
        checkEntitlement(subscriptionId) { purchases ->
            purchases.filterIsInstance<SubscriptionPurchase>().any { purchase ->
                purchase.productId.value == subscriptionId &&
                    purchase.status == SubscriptionPurchaseStatus.ACTIVE &&
                    purchase.expirationDate?.after(Date()) == true
            }
        }

    private suspend fun checkEntitlement(
        productId: String,
        isActive: (List<Purchase>) -> Boolean
    ): ProEntitlement {
        if (consoleAppId.isBlank()) {
            return ProEntitlement.Unavailable("RuStore console_app_id is not configured")
        }
        if (productId.isBlank()) {
            return ProEntitlement.Unavailable("RuStore product identifier is empty")
        }
        return try {
            val purchases = RuStorePayClient.instance.getPurchaseInteractor()
                .getPurchases(null, null, null)
                .awaitResult()
            if (isActive(purchases)) ProEntitlement.Active else ProEntitlement.Inactive
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            ProEntitlement.Unavailable(error.message ?: "RuStore purchase status is unavailable")
        }
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = withTimeout(20_000L) {
    suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result ->
            if (continuation.isActive) continuation.resume(result)
        }
        addOnFailureListener { error ->
            if (continuation.isActive) continuation.resumeWithException(error)
        }
    }
}
