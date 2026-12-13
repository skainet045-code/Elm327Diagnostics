package com.example.elmdiag.data

/** Pure policy for BLE ATT MTU negotiation; the negotiated value includes ATT overhead. */
internal object BleMtuPolicy {
    const val REQUESTED_MTU = 512
    const val DEFAULT_MTU = 23

    fun effectiveMtu(
        requestAccepted: Boolean,
        callbackSucceeded: Boolean,
        negotiatedMtu: Int
    ): Int = if (requestAccepted && callbackSucceeded && negotiatedMtu >= DEFAULT_MTU) {
        negotiatedMtu
    } else {
        DEFAULT_MTU
    }
}
