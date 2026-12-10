package com.example.elmdiag.ui

import androidx.lifecycle.ViewModelStore
import com.example.elmdiag.domain.ElmTransport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelConnectionTest {
    private class FakeTransport(
        private val failOnCommand: String? = null,
        private val suspendConnect: Boolean = false,
        private val responses: Map<String, String> = emptyMap()
    ) : ElmTransport {
        var connected = false
            private set
        var disconnectCalls = 0
            private set

        override suspend fun connect() {
            if (suspendConnect) awaitCancellation()
            connected = true
        }

        override suspend fun disconnect() {
            disconnectCalls++
            connected = false
        }

        override fun isConnected(): Boolean = connected

        override suspend fun sendCommand(cmd: String): String {
            if (cmd == failOnCommand) error("simulated $cmd failure")
            return when (cmd) {
                "ATZ" -> "ELM327 v1.5"
                else -> responses[cmd] ?: "OK"
            }
        }
    }

    @Test
    fun mode04AcknowledgementClearsCachedMode05Results() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            val fake = FakeTransport(responses = mapOf(
                "05" to "45 05 01 64 32 C8",
                "04" to "44"
            ))

            viewModel.connectWithTransport(fake, "test")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.connected)

            viewModel.readMode05()
            advanceUntilIdle()
            assertEquals(1, viewModel.state.value.mode05Results.size)

            viewModel.clearStoredAndPendingCodes()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.mode05Results.isEmpty())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun successfulInitializationLeavesTransportConnected() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            val fake = FakeTransport()

            viewModel.connectWithTransport(fake, "test")
            advanceUntilIdle()

            assertTrue(viewModel.state.value.connected)
            assertFalse(viewModel.state.value.busy)
            assertTrue(fake.connected)
            assertEquals(0, fake.disconnectCalls)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun initializationFailureDisconnectsTransportAndResetsUi() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            val fake = FakeTransport(failOnCommand = "ATE0")

            viewModel.connectWithTransport(fake, "test")
            advanceUntilIdle()

            assertFalse(viewModel.state.value.connected)
            assertFalse(viewModel.state.value.busy)
            assertFalse(fake.connected)
            assertEquals(1, fake.disconnectCalls)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun reconnectAfterDisconnectUsesNewTransport() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            val first = FakeTransport()
            val second = FakeTransport()

            viewModel.connectWithTransport(first, "first")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.connected)

            viewModel.disconnect()
            advanceUntilIdle()
            assertFalse(viewModel.state.value.connected)
            assertFalse(first.connected)
            assertEquals(1, first.disconnectCalls)

            viewModel.connectWithTransport(second, "second")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.connected)
            assertTrue(second.connected)
            assertEquals(0, second.disconnectCalls)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun clearingViewModelDuringConnectDisconnectsSelectedTransport() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            val store = ViewModelStore()
            val fake = FakeTransport(suspendConnect = true)
            store.put("main", viewModel)

            viewModel.connectWithTransport(fake, "test")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.busy)

            store.clear()
            advanceUntilIdle()

            assertFalse(fake.connected)
            assertEquals(1, fake.disconnectCalls)
            assertFalse(viewModel.state.value.connected)
        } finally {
            Dispatchers.resetMain()
        }
    }
    @Test
    fun disconnectCancelsAnInFlightConnectionEvenWhileBusy() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            val fake = FakeTransport(suspendConnect = true)

            viewModel.connectWithTransport(fake, "test")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.busy)

            viewModel.disconnect()
            advanceUntilIdle()

            assertFalse(viewModel.state.value.busy)
            assertFalse(viewModel.state.value.connected)
            assertFalse(fake.connected)
            assertEquals(1, fake.disconnectCalls)
        } finally {
            Dispatchers.resetMain()
        }
    }

}
