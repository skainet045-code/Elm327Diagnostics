package com.example.elmdiag.domain

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticSessionCoordinatorTest {
    private class FakeElm : ElmTransport {
        var connected = false
        val commands = mutableListOf<String>()
        override suspend fun connect() { connected = true }
        override suspend fun disconnect() { connected = false }
        override fun isConnected() = connected
        override suspend fun sendCommand(cmd: String): String {
            check(connected)
            commands += cmd
            return "OK"
        }
    }

    private class FakeCan : RawCanTransport {
        var connected = false
        override val incomingFrames: Flow<CanFrame> = emptyFlow()
        override fun isConnected() = connected
        override suspend fun connect() { connected = true }
        override suspend fun disconnect() { connected = false }
        override suspend fun sendFrame(frame: CanFrame) { check(connected) }
    }

    @Test
    fun onlySelectedAdapterCanRunTransactionsAndSwitchDisconnectsPrevious() = runBlocking {
        val elm = FakeElm()
        val can = FakeCan()
        val coordinator = DiagnosticSessionCoordinator(elm, can)

        coordinator.connect(DiagnosticAdapterKind.ELM_COMMAND)
        coordinator.withElmSession { it.sendCommand("0100") }
        assertEquals(listOf("0100"), elm.commands)
        try {
            coordinator.withRawCanSession { it.sendFrame(CanFrame(0x7E0, byteArrayOf(0x02, 0x10, 0x03))) }
            throw AssertionError("Raw CAN session should not be active")
        } catch (_: IllegalStateException) {
            // Expected: ELM is the selected adapter.
        }

        coordinator.connect(DiagnosticAdapterKind.RAW_CAN)
        assertFalse(elm.connected)
        assertTrue(can.connected)
        coordinator.withRawCanSession { it.sendFrame(CanFrame(0x7E0, byteArrayOf(0x02, 0x10, 0x03))) }
        coordinator.disconnect()
        assertFalse(can.connected)
        assertEquals(null, coordinator.activeAdapter())
    }

    @Test
    fun multiCommandTransactionCannotBeInterleavedByBackgroundPoll() = runBlocking {
        val elm = FakeElm()
        val coordinator = DiagnosticSessionCoordinator(elmTransport = elm)
        coordinator.connect(DiagnosticAdapterKind.ELM_COMMAND)
        val firstCommandStarted = CompletableDeferred<Unit>()
        val allowFirstToFinish = CompletableDeferred<Unit>()

        val transaction = async {
            coordinator.withElmSession { transport ->
                transport.sendCommand("ATSH7E0")
                firstCommandStarted.complete(Unit)
                allowFirstToFinish.await()
                transport.sendCommand("22F190")
            }
        }
        firstCommandStarted.await()

        val poll = async {
            coordinator.withElmSession { it.sendCommand("010C") }
        }
        delay(20)
        assertEquals(listOf("ATSH7E0"), elm.commands)
        allowFirstToFinish.complete(Unit)
        transaction.await()
        poll.await()

        assertEquals(listOf("ATSH7E0", "22F190", "010C"), elm.commands)
    }
}
