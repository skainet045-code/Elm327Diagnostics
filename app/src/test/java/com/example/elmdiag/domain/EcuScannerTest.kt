package com.example.elmdiag.domain

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EcuScannerTest {
    private class FakeTransport : ElmTransport {
        private var connected = false
        val commands = mutableListOf<String>()
        var requestHeader = ""
        var responseFor: (String, String) -> String = { _, _ -> "OK>" }

        override suspend fun connect() { connected = true }
        override suspend fun disconnect() { connected = false }
        override fun isConnected() = connected

        override suspend fun sendCommand(cmd: String): String {
            commands += cmd
            val normalized = cmd.uppercase()
            if (normalized.startsWith("ATSH")) {
                requestHeader = normalized.removePrefix("ATSH")
            }
            return responseFor(normalized, requestHeader)
        }
    }

    @Test
    fun can11DiscoversOnlyRespondingModulesAndResetsReceiveFilter() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command, _ ->
            when (command) {
                "0100" -> "7E8 06 4100FFFFFFFF\r\n7EA 06 4100FFFFFFFF>"
                else -> "OK>"
            }
        }

        val found = EcuScanner(ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0)).scan(6)

        assertEquals(listOf("7E0", "7E2"), found.map { it.requestHeader })
        assertEquals(listOf("Двигатель", "ABS/ESP"), found.map { it.label })
        assertEquals(
            listOf("ATH1", "ATS0", "ATAL", "ATSH7DF", "0100", "ATAR", "ATH0", "ATAL0"),
            fake.commands
        )
    }

    @Test
    fun can11IgnoresBareHeadersButAcceptsExplicitNegativeServiceReply() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command, _ ->
            if (command == "0100") {
                "7E8 06 00000000\r\n7EA 03 7F 01 11>"
            } else "OK>"
        }

        val found = EcuScanner(ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0)).scan(6)

        assertEquals(listOf("7E2"), found.map { it.requestHeader })
        assertEquals(listOf("7EA"), found.map { it.responseHeader })
    }

    @Test
    fun can29UsesFunctional29BitHeaderAndLearnsPhysicalAddress() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command, _ ->
            if (command == "0100") "18DAF110 06 4100FFFFFFFF>" else "OK>"
        }

        val found = EcuScanner(ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0)).scan(7)

        assertEquals(1, found.size)
        assertEquals("18DA10F1", found.single().requestHeader)
        assertEquals("18DAF110", found.single().responseHeader)
        assertEquals("ATSH18DB33F1", fake.commands[3])
    }

    @Test
    fun can29IgnoresBareHeadersWithoutValidServiceReply() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command, _ ->
            if (command == "0100") {
                "18DAF110 06 00000000\r\n18DAF111 03 7F 01 11>"
            } else "OK>"
        }

        val found = EcuScanner(ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0)).scan(7)

        assertEquals(listOf("18DA11F1"), found.map { it.requestHeader })
        assertEquals(listOf("18DAF111"), found.map { it.responseHeader })
    }

    @Test
    fun klineChecksKnownAddressesSequentiallyWithoutStartingSessions() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command, header ->
            if (command == "0100" && header in setOf("8110F1", "8128F1")) "4100FFFFFFFF>"
            else if (command == "0100") "NO DATA>"
            else "OK>"
        }

        val found = EcuScanner(ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0)).scan(5)

        assertEquals(listOf("8110F1", "8128F1"), found.map { it.requestHeader })
        assertEquals(6, fake.commands.count { it.startsWith("ATSH81") })
        assertEquals(6, fake.commands.count { it == "ATAR" })
        assertEquals(0, fake.commands.count { it == "1081" || it == "3E00" })
    }

    @Test
    fun klineAcceptsNegativeServiceReplyAfterResponseHeader() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command, header ->
            if (command == "0100" && header == "8110F1") "818110F1 03 7F 01 11>"
            else "NO DATA>"
        }

        val found = EcuScanner(ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0)).scan(5)

        assertEquals(listOf("8110F1"), found.map { it.requestHeader })
    }


    @Test
    fun restoresAdapterDisplaySettingsWhenProbeFails() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command, _ ->
            if (command == "0100") throw IllegalStateException("simulated probe failure")
            "OK>"
        }

        assertThrows(IllegalStateException::class.java) {
            runBlocking {
                EcuScanner(ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0)).scan(6)
            }
        }

        assertEquals(listOf("ATH0", "ATAL0"), fake.commands.takeLast(2))
    }

    @Test
    fun rejectsUnsupportedProtocolNumbers() {
        val fake = FakeTransport()
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { EcuScanner(ElmProtocol(fake)).scan(2) }
        }
    }
}
