package com.example.elmdiag.domain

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
    fun testAtzReturnsExchange() = runBlocking {
        val fake = FakeTransport()
        fake.connect()

        val exchange = ElmProtocol(fake).testAtz()

        assertEquals("ATZ", exchange.command)
        assertTrue(exchange.response.contains("ELM327"))
    }
}
