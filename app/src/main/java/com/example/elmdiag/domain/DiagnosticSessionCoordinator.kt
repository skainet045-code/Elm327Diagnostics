package com.example.elmdiag.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Owns one physical adapter session and serializes all request/response transactions.
 *
 * ELM text-command adapters and raw-CAN adapters deliberately remain separate APIs:
 * selecting one never implies the capabilities of the other. The coordinator is the
 * sole owner of connect/disconnect and prevents background polling from interleaving
 * with a multi-command diagnostic operation.
 */
enum class DiagnosticAdapterKind { ELM_COMMAND, RAW_CAN }

class DiagnosticSessionCoordinator(
    private val elmTransport: ElmTransport? = null,
    private val rawCanTransport: RawCanTransport? = null
) {
    private val mutex = Mutex()

    @Volatile
    private var activeKind: DiagnosticAdapterKind? = null

    fun activeAdapter(): DiagnosticAdapterKind? = activeKind

    suspend fun connect(kind: DiagnosticAdapterKind) = mutex.withLock {
        disconnectLocked()
        try {
            when (kind) {
                DiagnosticAdapterKind.ELM_COMMAND -> {
                    val transport = checkNotNull(elmTransport) {
                        "ELM command adapter is not configured"
                    }
                    transport.connect()
                    check(transport.isConnected()) {
                        "Adapter connect completed without an active connection"
                    }
                }
                DiagnosticAdapterKind.RAW_CAN -> {
                    val transport = checkNotNull(rawCanTransport) {
                        "Raw CAN adapter is not configured"
                    }
                    transport.connect()
                    check(transport.isConnected()) {
                        "Adapter connect completed without an active connection"
                    }
                }
            }
            activeKind = kind
        } catch (failure: Throwable) {
            activeKind = null
            runCatching { disconnectTarget(kind) }
            throw failure
        }
    }

    suspend fun disconnect() = mutex.withLock {
        disconnectLocked()
    }

    /**
     * Runs one complete ELM transaction under exclusive session ownership.
     * Keep initialization + request + response parsing in the same block.
     */
    suspend fun <T> withElmSession(block: suspend (ElmTransport) -> T): T = mutex.withLock {
        val transport = requireActiveElm()
        block(transport)
    }

    /**
     * Runs a serialized raw-CAN transmit transaction. Incoming frames are collected
     * separately through [incomingCanFrames], so a long-lived receive flow does not
     * hold the command mutex and prevent disconnect/cancellation.
     */
    suspend fun <T> withRawCanSession(block: suspend (RawCanTransport) -> T): T = mutex.withLock {
        val transport = requireActiveRawCan()
        block(transport)
    }

    /**
     * Exposes the selected adapter's receive stream. The adapter contract requires
     * this flow to complete when the adapter disconnects.
     */
    fun incomingCanFrames(): Flow<CanFrame> = flow {
        val transport = mutex.withLock { requireActiveRawCan() }
        emitAll(transport.incomingFrames)
    }

    private fun requireActiveElm(): ElmTransport {
        check(activeKind == DiagnosticAdapterKind.ELM_COMMAND) {
            "ELM command adapter is not the active diagnostic session"
        }
        val transport = checkNotNull(elmTransport)
        check(transport.isConnected()) { "ELM command adapter is disconnected" }
        return transport
    }

    private fun requireActiveRawCan(): RawCanTransport {
        check(activeKind == DiagnosticAdapterKind.RAW_CAN) {
            "Raw CAN adapter is not the active diagnostic session"
        }
        val transport = checkNotNull(rawCanTransport)
        check(transport.isConnected()) { "Raw CAN adapter is disconnected" }
        return transport
    }

    private suspend fun disconnectLocked() {
        val previous = activeKind
        activeKind = null
        if (previous != null) disconnectTarget(previous)
    }

    private suspend fun disconnectTarget(kind: DiagnosticAdapterKind) {
        when (kind) {
            DiagnosticAdapterKind.ELM_COMMAND -> elmTransport?.disconnect()
            DiagnosticAdapterKind.RAW_CAN -> rawCanTransport?.disconnect()
        }
    }
}
