package com.example.elmdiag.billing

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

class RuStoreBillingManagerTest {
    @Test fun missingConsoleAppIdNeverGrantsProAccess() = runBlocking {
        val manager = RuStoreSdkBillingManager(consoleAppId = "")
        assertTrue(manager.checkPurchase("pro_lifetime") is ProEntitlement.Unavailable)
        assertTrue(manager.checkSubscription("pro_monthly") is ProEntitlement.Unavailable)
    }
}
