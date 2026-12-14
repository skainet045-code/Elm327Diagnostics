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
        var responseFor: (String) -> String = { "\r\nELM327 v1.5\r\n>" }

        override suspend fun connect() { connected = true }
        override suspend fun disconnect() { connected = false }
        override fun isConnected() = connected
        override suspend fun sendCommand(cmd: String): String {
            commands += cmd
            return responseFor(cmd)
        }
    }

    @Test
    fun m74RecoveryUsesExactKwpSessionSequence() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command -> if (command == "1081") "5081" else "OK" }
        val protocol = ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0, delayMillis = {})

        val exchanges = protocol.reinitializeM74KwpSession()

        assertEquals(listOf("ATPC", "ATSP5", "ATSH8110F1", "1081"), fake.commands)
        assertEquals("5081", exchanges.last().response)
    }

    @Test
    fun m74PassportReadKeepsSessionAndRequestInOneSerializedSequence() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command ->
            when (command) {
                "1081" -> "5081"
                "2101" -> "6101AABB"
                "2180" -> "6180AABB"
                else -> "OK"
            }
        }
        val protocol = ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0, delayMillis = {})

        val exchanges = protocol.readM74KwpEcuPassport()

        assertEquals(listOf("ATPC", "ATSP5", "ATSH8110F1", "1081", "2101", "2180"), fake.commands)
        assertEquals("5081", exchanges.first { it.command == "1081" }.response)
        assertEquals("6101AABB", exchanges.first { it.command == "2101" }.response)
        assertEquals("6180AABB", exchanges.first { it.command == "2180" }.response)
    }

    @Test
    fun m74PassportReadDoesNotSendServiceWhenSessionIsRejected() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command -> if (command == "1081") "7F1083" else "OK" }
        val protocol = ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0, delayMillis = {})

        val exchanges = protocol.readM74KwpEcuPassport()

        assertEquals(listOf("ATPC", "ATSP5", "ATSH8110F1", "1081"), fake.commands)
        assertTrue(exchanges.none { it.command == "2101" || it.command == "2180" })
    }

    @Test
    fun m74ReinitializationHonorsP3AndRetriesAfterBusInitError() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        var sessionAttempts = 0
        fake.responseFor = { command ->
            if (command == "1081") {
                sessionAttempts++
                if (sessionAttempts == 1) "BUSINIT:ERROR" else "5081"
            } else "OK"
        }
        val delays = mutableListOf<Long>()
        val protocol = ElmProtocol(
            fake,
            commandDelayMs = 0,
            resetDelayMs = 0,
            delayMillis = { delays += it }
        )

        val exchanges = protocol.reinitializeM74KwpSession()

        assertEquals(
            listOf("ATPC", "ATSP5", "ATSH8110F1", "1081", "ATSP5", "ATSH8110F1", "1081"),
            fake.commands
        )
        assertEquals(2, delays.count { it >= 3_500L })
        assertEquals(3_500L, delays.first())
        assertEquals("5081", exchanges.last().response)
    }

    @Test
    fun m74RecoveryUsesBoundedP3BackoffForTwoTransientBusInitFailures() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        var sessionAttempts = 0
        fake.responseFor = { command ->
            if (command == "1081") {
                sessionAttempts++
                if (sessionAttempts < 3) "BUSINIT:ERROR" else "5081"
            } else "OK"
        }
        val delays = mutableListOf<Long>()
        val protocol = ElmProtocol(
            fake,
            commandDelayMs = 0,
            resetDelayMs = 0,
            delayMillis = { delays += it }
        )

        val exchanges = protocol.reinitializeM74KwpSession()

        assertEquals(
            listOf("ATPC") + List(3) { listOf("ATSP5", "ATSH8110F1", "1081") }.flatten(),
            fake.commands
        )
        assertEquals(listOf(3_500L, 3_500L, 5_000L), delays)
        assertTrue(isM74KwpSessionEstablished(exchanges.last().response))
        assertTrue(fake.commands.none { it == "2101" || it == "2180" || it == "3E00" })
    }

    @Test
    fun confirmedM74SessionBlocksStandardObdModesButAllowsKwpRequests() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command -> if (command == "1081") "5081" else "6101AABB" }
        val protocol = ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0, delayMillis = {})

        protocol.reinitializeM74KwpSession()
        val blocked = protocol.execute("010C")
        val kwp = protocol.execute("2101")

        assertTrue(blocked.response.contains("M74_KWP_SESSION_ACTIVE"))
        assertEquals("6101AABB", kwp.response)
        assertEquals(listOf("ATPC", "ATSP5", "ATSH8110F1", "1081", "2101"), fake.commands)
    }

    @Test
    fun cleanResponseRemovesConcatenatedBusInitAndSearchingPrefixes() {
        val protocol = ElmProtocol(FakeTransport())
        assertEquals("5081", protocol.cleanResponse("BUSINIT:OK5081"))
        assertEquals("5081", protocol.cleanResponse("BUS INIT: OK 50 81>"))
        assertEquals("5081", protocol.cleanResponse("SEARCHING...BUSINIT:OK 50 81>"))
        assertEquals("BUSINIT:ERROR", protocol.cleanResponse("BUSINIT:ERROR"))
    }

    @Test
    fun m74SessionBlocksBackgroundSequenceHeadersAndAllStandardObdModes() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command -> if (command == "1081") "5081" else "OK" }
        val protocol = ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0, delayMillis = {})
        protocol.reinitializeM74KwpSession()

        val exchanges = protocol.executeSequence(
            listOf("ATSH33", "010C", "ATSHDF", "0902", "2101")
        )

        assertTrue(exchanges.take(4).all { it.response.contains("M74_KWP_SESSION_ACTIVE") })
        assertEquals("OK", exchanges.last().response)
        assertEquals(listOf("ATPC", "ATSP5", "ATSH8110F1", "1081", "2101"), fake.commands)
    }

    @Test
    fun normalizesConcatenatedElmStatusPrefixToExactKwpBytes() {
        val normalized = normalizeKwpResponseHex("BUSINIT:OK5081")
        assertEquals("5081", normalized)
        assertEquals(listOf(0x50, 0x81), normalized.chunked(2).map { it.toInt(16) })
        assertEquals("5081", normalizeKwpResponseHex("BUS INIT: OK 50 81>"))
        assertEquals("5081", normalizeKwpResponseHex("SEARCHING...BUSINIT:OK> 50 81"))
        assertEquals("5081", normalizeKwpResponseHex("> BUSINIT:OK5081"))
        assertTrue(isM74KwpSessionEstablished("BUSINIT:OK5081"))
        assertTrue(isM74KwpSessionEstablished("SEARCHING...BUS INIT: OK> 50 81"))
        assertEquals("", normalizeKwpResponseHex("BUS INIT: ERROR"))
        assertEquals("", normalizeKwpResponseHex("NO DATA"))
    }

    @Test
    fun optionalTimingCommandFailureFallsBackWithoutDisconnectingClone() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command -> if (command == "ATST32") "?" else "OK" }

        val exchanges = ElmProtocol(
            fake,
            protocolSelection = "5",
            commandDelayMs = 0,
            resetDelayMs = 0,
            profileInitializationCommands = listOf("ATST32"),
            delayMillis = {}
        ).initialize()

        assertTrue(fake.commands.contains("ATST19"))
        assertEquals("OK", exchanges.first { it.command == "ATST19" }.response)
        assertTrue(fake.isConnected())
    }

    @Test
    fun m74FallbackRestoresAutomaticStandardObdWithoutDisconnect() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        val protocol = ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0)

        protocol.fallbackToStandardObd()

        assertEquals(listOf("ATD", "ATE0", "ATL0", "ATS0", "ATSP0", "ATST19", "ATCFC1"), fake.commands)
        assertTrue(fake.isConnected())
    }

    @Test
    fun initializeSendsExpectedCommandsInOrder() = runBlocking {
        val fake = FakeTransport()
        fake.connect()

        val exchanges = ElmProtocol(fake).initialize()

        assertEquals(listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATSP0", "ATST19", "ATCFC1"), fake.commands)
        assertEquals(7, exchanges.size)
        assertEquals("ELM327v1.5", exchanges.first().response)
    }

    @Test
    fun initializeUsesExplicitProtocolAndContinuesAfterCloneSoftErrors() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command ->
            when (command) {
                "ATZ" -> "ELM327 v2.1>"
                "ATE0" -> "?>"
                "ATL0" -> "OK>"
                "ATS0" -> "NO DATA>"
                "ATSP3" -> "OK>"
                else -> "?"
            }
        }
        val exchanges = ElmProtocol(fake, protocolSelection = "3", commandDelayMs = 0, resetDelayMs = 0).initialize()
        assertEquals(listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATSP3", "ATST19"), fake.commands)
        assertEquals(6, exchanges.size)
        assertEquals("?", exchanges[1].response)
        assertEquals("NODATA", exchanges[3].response)
        assertTrue(isElmSoftResponse(exchanges[1].response))
        assertTrue(isElmSoftResponse(exchanges[3].response))
        assertTrue(fake.isConnected())
    }

    @Test
    fun optionalInitializationCommandErrorsDoNotAbortCloneConnection() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command ->
            when (command) {
                "ATZ" -> "ELM327 v2.1>"
                "ATL0", "ATS0", "ATSP0", "ATH1" -> "ERROR>"
                else -> "OK>"
            }
        }

        val exchanges = ElmProtocol(
            fake,
            protocolSelection = "0",
            commandDelayMs = 0,
            resetDelayMs = 0,
            profileInitializationCommands = listOf("ATH1")
        ).initialize()

        assertEquals(listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATH1", "ATSP0", "ATST19", "ATCFC1"), fake.commands)
        assertEquals(8, exchanges.size)
        assertTrue(isElmSoftResponse("ERROR"))
        assertTrue(fake.isConnected())
    }

    @Test
    fun canInitializationEnablesHardwareFlowControlAndContinuesWhenUnsupported() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command -> if (command == "ATCFC1") "?>" else "OK>" }

        val exchanges = ElmProtocol(
            fake,
            protocolSelection = "6",
            commandDelayMs = 0,
            resetDelayMs = 0
        ).initialize()

        assertTrue(fake.commands.contains("ATCFC1"))
        assertEquals("?", exchanges.first { it.command == "ATCFC1" }.response)
        assertTrue(fake.isConnected())
        assertTrue(isElmSoftResponse(exchanges.first { it.command == "ATCFC1" }.response))
    }

    @Test
    fun explicitKLineInitializationDoesNotEnableCanFlowControl() = runBlocking {
        val fake = FakeTransport()
        fake.connect()

        val exchanges = ElmProtocol(
            fake,
            protocolSelection = "3",
            commandDelayMs = 0,
            resetDelayMs = 0
        ).initialize()

        assertTrue(!fake.commands.contains("ATCFC1"))
        assertEquals("ATST19", exchanges.first { it.command.startsWith("ATST") }.command)
    }

    @Test
    fun m74SessionParserRemovesGenericBusInitAndAdapterNoise() {
        val samples = listOf(
            "BUS INIT: ... 50 81" to "5081",
            "searching...BUSINIT:OK5081>" to "5081",
            "BUS INIT: ERROR" to ""
        )
        samples.forEach { (raw, expected) ->
            assertEquals(expected, normalizeKwpResponseHex(raw))
        }
    }

    @Test
    fun m74SessionParserRemovesElmBusInitStatusBeforeReadingHexBytes() {
        val samples = listOf(
            "BUSINIT:OK5081" to "5081",
            "BUS INIT: OK 50 81" to "5081",
            "BUS INIT: OK\r50 81\r>" to "5081",
            "BUSINIT:OK83F111508106" to "83F111508106"
        )

        val protocol = ElmProtocol(FakeTransport())
        samples.forEach { (raw, expectedHex) ->
            assertEquals(expectedHex, normalizeKwpResponseHex(raw))
            assertTrue("Expected positive M74 session in: $raw", isM74KwpSessionEstablished(raw))
        }
    }

    @Test
    fun m74SessionParserRejectsBusInitializationError() {
        val raw = "BUS INIT: ...ERROR"

        assertEquals("BUSINIT:...ERROR", ElmProtocol(FakeTransport()).cleanResponse(raw))
        assertEquals("", normalizeKwpResponseHex(raw))
        assertTrue(!isM74KwpSessionEstablished(raw))
    }

    @Test
    fun m74PassportRequestIsSentAfterConcatenatedBusInitAndPositiveSessionReply() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command ->
            when (command) {
                "1081" -> "BUSINIT:OK5081"
                "2101" -> "6101AABB"
                "2180" -> "6180AABB"
                else -> "OK"
            }
        }
        val protocol = ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0, delayMillis = {})

        val exchanges = protocol.readM74KwpEcuPassport()

        assertEquals(listOf("ATPC", "ATSP5", "ATSH8110F1", "1081", "2101", "2180"), fake.commands)
        assertTrue(isM74KwpSessionEstablished(exchanges.first { it.command == "1081" }.response))
        assertEquals("6180AABB", exchanges.last().response)
    }

    @Test
    fun timingProfilesExposeRequestedAtstAndPacingValues() {
        assertEquals("32", AdapterTimingProfile.COMPATIBLE.atst)
        assertEquals(40L, AdapterTimingProfile.COMPATIBLE.interRequestDelayMs)
        assertEquals("19", AdapterTimingProfile.STANDARD.atst)
        assertEquals("0A", AdapterTimingProfile.TURBO.atst)
        assertEquals(0L, AdapterTimingProfile.TURBO.interRequestDelayMs)
    }

    @Test
    fun rejectsProtocolOutsideAtspZeroThroughNine() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            ElmProtocol(FakeTransport(), protocolSelection = "A")
        }
    }

    @Test
    fun genericKwpRecoverySelectsConfirmedFastProtocolWithoutUnsupportedAtfi() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command ->
            when (command) {
                "0100" -> "4100BE1FB811"
                else -> "OK"
            }
        }
        val protocol = ElmProtocol(fake, protocolSelection = "0", commandDelayMs = 0, resetDelayMs = 0, delayMillis = {})

        val exchanges = protocol.reinitializeKwpSession()

        assertEquals(listOf("ATPC", "ATSP5", "0100"), fake.commands)
        assertEquals("4100BE1FB811", exchanges.last().response)
    }

    @Test
    fun noDataCommandResponseDoesNotCloseSession() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { "NO DATA>" }
        val exchange = ElmProtocol(fake).execute("0100")
        assertEquals("NODATA", exchange.response)
        assertTrue(fake.isConnected())
        assertTrue(isElmSoftResponse(exchange.response))
    }

    @Test
    fun rejectedMode01PidIsBlacklistedForTheProtocolSession() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { if (it == "0142") "7F0112>" else "OK>" }
        val protocol = ElmProtocol(fake)

        assertEquals("7F0112", protocol.execute("0142").response)
        assertTrue(protocol.isPidUnsupported("42"))
        assertEquals("?", protocol.execute("0142").response)
        assertEquals(listOf("0142"), fake.commands)
    }

    @Test
    fun responsePendingDoesNotBlacklistMode01Pid() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        var attempts = 0
        fake.responseFor = { command ->
            if (command == "0142") {
                attempts++
                if (attempts == 1) "7E8 03 7F 01 78>" else "410D64>"
            } else "OK>"
        }
        val protocol = ElmProtocol(fake)

        assertEquals("7E8037F0178", protocol.execute("0142").response)
        assertTrue(!protocol.isPidUnsupported("42"))
        assertEquals("410D64", protocol.execute("0142").response)
        assertTrue(!protocol.isPidUnsupported("42"))
        assertEquals(listOf("0142", "0142"), fake.commands)
    }

    @Test
    fun transientMode01NegativeResponseDoesNotBlacklistPid() = runBlocking {
        for (nrc in listOf("21", "22", "33", "37", "7E", "7F", "78")) {
            val fake = FakeTransport()
            fake.connect()
            fake.responseFor = { if (it == "0142") "7F 01 $nrc>" else "OK>" }
            val protocol = ElmProtocol(fake)

            protocol.execute("0142")

            assertTrue("NRC 0x$nrc", !protocol.isPidUnsupported("42"))
        }
    }

    @Test
    fun permanentMode01NegativeResponsesBlacklistPid() = runBlocking {
        for (nrc in listOf("11", "12", "31")) {
            val fake = FakeTransport()
            fake.connect()
            fake.responseFor = { if (it == "0142") "7F 01 $nrc>" else "OK>" }
            val protocol = ElmProtocol(fake)

            protocol.execute("0142")

            assertTrue("NRC 0x$nrc", protocol.isPidUnsupported("42"))
        }
    }

    @Test
    fun questionMarkBlacklistsMode01PidButNotTheBaseBitmap() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { if (it == "0101") "?>" else "4100FFFFFFFF>" }
        val protocol = ElmProtocol(fake)

        protocol.execute("0101")
        protocol.execute("0100")

        assertTrue(protocol.isPidUnsupported("01"))
        assertEquals(listOf("0101", "0100"), fake.commands)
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

    @Test
    fun adapterSelfTestRestoresActiveM74KwpSessionAfterProtocolProbe() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command -> if (command == "1081") "5081" else "OK" }
        val delays = mutableListOf<Long>()
        val protocol = ElmProtocol(
            fake,
            commandDelayMs = 0,
            resetDelayMs = 0,
            delayMillis = { delays += it }
        )
        protocol.reinitializeM74KwpSession()
        fake.commands.clear()
        delays.clear()

        val exchanges = protocol.executeSequence(
            commands = listOf("ATI", "AT@1", "ATAL", "ATPPS", "ATSP5"),
            cleanupCommands = listOf("ATSH8110F1", "1081"),
            cleanupDelayMs = 250L
        )

        assertEquals(
            listOf("ATI", "AT@1", "ATAL", "ATPPS", "ATSP5", "ATSH8110F1", "1081"),
            fake.commands
        )
        assertEquals(listOf(250L), delays)
        assertEquals("5081", exchanges.last().response)
        assertTrue(protocol.execute("010C").response.contains("M74_KWP_SESSION_ACTIVE"))
    }


    @Test
    fun failedAdapterSelfTestRestoreDoesNotLeaveM74SessionMarkedActive() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        var sessionAttempts = 0
        fake.responseFor = { command ->
            if (command == "1081") {
                sessionAttempts++
                if (sessionAttempts == 1) "5081" else "7F1083"
            } else "OK"
        }
        val protocol = ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0, delayMillis = {})
        protocol.reinitializeM74KwpSession()
        fake.commands.clear()

        protocol.executeSequence(
            commands = listOf("ATI", "AT@1", "ATAL", "ATPPS", "ATSP5"),
            cleanupCommands = listOf("ATSH8110F1", "1081"),
            cleanupDelayMs = 250L
        )
        val standardObd = protocol.execute("010C")

        assertEquals("OK", standardObd.response)
        assertEquals("010C", fake.commands.last())
    }


    @Test
    fun confirmedM74SessionBlocksAllStandardObdPollingModes() = runBlocking {
        val fake = FakeTransport()
        fake.connect()
        fake.responseFor = { command -> if (command == "1081") "5081" else "6101AABB" }
        val protocol = ElmProtocol(fake, commandDelayMs = 0, resetDelayMs = 0, delayMillis = {})

        protocol.reinitializeM74KwpSession()
        val obdRequests = listOf("010C", "0200", "03", "04", "0501", "0601", "07", "0801", "0902", "0A")
        val results = obdRequests.map { command -> protocol.execute(command) }

        assertTrue(results.all { it.response.contains("M74_KWP_SESSION_ACTIVE") })
        assertEquals(listOf("ATPC", "ATSP5", "ATSH8110F1", "1081"), fake.commands)
    }

}
