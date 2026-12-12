package com.example.elmdiag.domain

import kotlinx.coroutines.flow.Flow

/**
 * Contract for an adapter that exposes actual raw Classical CAN frames.
 *
 * This is intentionally separate from [ElmTransport]: ELM327 text-command adapters
 * perform protocol handling internally and do not provide this raw-frame capability.
 * No concrete hardware implementation is implied by this interface.
 */
interface RawCanTransport {
    /** Incoming frames in adapter receive order; collection is cancelled by the owner. */
    val incomingFrames: Flow<CanFrame>

    /** Transmits exactly the supplied CAN identifier and payload. */
    suspend fun sendFrame(frame: CanFrame)
}
