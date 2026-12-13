package com.example.elmdiag.domain

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdapterTimingProfileTest {
    @Test
    fun profilesExposeExpectedTimeoutsAndCompatiblePacing() {
        assertEquals("32", AdapterTimingProfile.COMPATIBLE.atst)
        assertEquals(40L, AdapterTimingProfile.COMPATIBLE.interRequestDelayMs)
        assertEquals("19", AdapterTimingProfile.STANDARD.atst)
        assertEquals("0A", AdapterTimingProfile.TURBO.atst)
    }

    @Test
    fun canInitializationKeepsGoingWhenLegacyAdapterRejectsHardwareFlowControl() = runTest {
        val transport = RecordingElmTransport()
        transport.connect()

        val exchanges = ElmProtocol(
            transport = transport,
            protocolSelection = "6",
            commandDelayMs = 0,
            resetDelayMs = 0,
            timeoutSetting = AdapterTimingProfile.TURBO.atst
        ).initialize()

        assertTrue(transport.commands.contains("ATST0A"))
        assertTrue(transport.commands.contains("ATCFC1"))
        assertTrue(exchanges.any { it.command == "ATCFC1" && it.response == "?" })
    }

    private class RecordingElmTransport : ElmTransport {
        val commands = mutableListOf<String>()
        private var connected = false

        override suspend fun connect() { connected = true }
        override suspend fun disconnect() { connected = false }
        override fun isConnected(): Boolean = connected
        override suspend fun sendCommand(cmd: String): String {
            commands += cmd
            return if (cmd == "ATCFC1") "?" else "OK"
        }
    }
}
