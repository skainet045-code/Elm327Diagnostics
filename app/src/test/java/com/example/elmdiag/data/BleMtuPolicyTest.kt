package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BleMtuPolicyTest {
    @Test fun requestsLargeAttMtu() {
        assertEquals(512, BleMtuPolicy.REQUESTED_MTU)
    }

    @Test fun usesNegotiatedMtuWhenPeerAcceptsIt() {
        assertEquals(247, BleMtuPolicy.effectiveMtu(true, true, 247))
    }

    @Test fun fallsBackWhenRequestIsRejectedOrCallbackFails() {
        assertEquals(23, BleMtuPolicy.effectiveMtu(false, false, 512))
        assertEquals(23, BleMtuPolicy.effectiveMtu(true, false, 23))
        assertEquals(23, BleMtuPolicy.effectiveMtu(true, true, 20))
    }
}
