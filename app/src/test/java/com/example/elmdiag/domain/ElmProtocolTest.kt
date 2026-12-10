package com.example.elmdiag.domain

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ElmProtocolTest {
    private class FakeTransport : ElmTransport {
        private var connected = false
        val commands = mutableListOf<String>()

        override suspend fun connect() { connected = true }
        override suspend fun disconnect() { connected = false }
        override fun isConnected() = connected
        override suspend fun sendCommand(cmd: String): String {
            commands += cmd
            return "\r\nELM327 v1.5\r\n>"
        }
    }

    @Test
    fun initializeSendsExpectedCommandsInOrder() = runBlocking {
        val fake = FakeTransport()
        fake.connect()

        val exchanges = ElmProtocol(fake).initialize()

        assertEquals(listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATSP0"), fake.commands)
        assertEquals(5, exchanges.size)
        assertEquals("ELM327v1.5", exchanges.first().response)
    }

    @Test
    fun executeSequenceRunsCleanupWithoutPollingInterleave() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        val exchanges = ElmProtocol(fake).executeSequence(listOf("ATH1", "0100"), cleanupCommand = "ATH0")
        assertEquals(listOf("ATH1", "0100", "ATH0"), fake.commands)
        assertEquals(3, exchanges.size)
    }

    @Test
    fun executeSequenceAttemptsCleanupAfterFailure() = runBlocking {
        val fake = object : ElmTransport {
            private var connected = false
            val commands = mutableListOf<String>()
            override suspend fun connect() { connected = true }
            override suspend fun disconnect() { connected = false }
            override fun isConnected() = connected
            override suspend fun sendCommand(cmd: String): String {
                commands += cmd
                if (cmd == "0100") error("simulated failure")
                return "OK>"
            }
        }
        fake.connect()
        runCatching { ElmProtocol(fake).executeSequence(listOf("ATH1", "0100"), cleanupCommand = "ATH0") }
        assertEquals(listOf("ATH1", "0100", "ATH0"), fake.commands)
    }

    @Test
    fun executeSequenceRunsCleanupAfterCancellation() = runBlocking {
        val requestStarted = CompletableDeferred<Unit>()
        val fake = object : ElmTransport {
            private var connected = false
            val commands = mutableListOf<String>()
            override suspend fun connect() { connected = true }
            override suspend fun disconnect() { connected = false }
            override fun isConnected() = connected
            override suspend fun sendCommand(cmd: String): String {
                commands += cmd
                if (cmd == "22F190") {
                    requestStarted.complete(Unit)
                    awaitCancellation()
                }
                return "OK>"
            }
        }
        fake.connect()
        val protocol = ElmProtocol(fake)
        val transaction = async {
            protocol.executeSequence(listOf("ATSH7E0", "22F190"), cleanupCommand = "ATSH7DF")
        }
        requestStarted.await()
        transaction.cancelAndJoin()
        assertEquals(listOf("ATSH7E0", "22F190", "ATSH7DF"), fake.commands)
    }

    @Test
    fun testAtzReturnsExchange() = runBlocking {
        val fake = FakeTransport()
        fake.connect()

        val exchange = ElmProtocol(fake).testAtz()

        assertEquals("ATZ", exchange.command)
        assertTrue(exchange.response.contains("ELM327"))
    }
}
