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
    /** True only after the adapter has completed its own connection/setup sequence. */
    fun isConnected(): Boolean

    suspend fun connect()

    /**
     * Disconnects the adapter and completes [incomingFrames] collection.
     * Implementations must release their underlying hardware resources.
     */
    suspend fun disconnect()

    /** Incoming frames in adapter receive order; collect only while connected. */
    val incomingFrames: Flow<CanFrame>

    /** Transmits exactly the supplied CAN identifier and payload while connected. */
    suspend fun sendFrame(frame: CanFrame)
}
