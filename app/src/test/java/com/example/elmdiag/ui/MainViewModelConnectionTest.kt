package com.example.elmdiag.ui

import androidx.lifecycle.ViewModelStore
import com.example.elmdiag.domain.ElmTransport
import com.example.elmdiag.data.VirtualElmTransport
import com.example.elmdiag.data.VirtualEcuProfile
import com.example.elmdiag.data.DetectedLinkProtocol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelConnectionTest {
    private class FakeTransport(
        private val failOnCommand: String? = null,
        private val suspendConnect: Boolean = false,
        private val responses: Map<String, String> = emptyMap(),
        private val failOnceOnCommand: String? = null
    ) : ElmTransport {
        var connected = false
            private set
        var disconnectCalls = 0
            private set
        var connectCalls = 0
            private set
        private var failedOnce = false
        val commands = mutableListOf<String>()

        override suspend fun connect() {
            connectCalls++
            if (suspendConnect) awaitCancellation()
            connected = true
        }

        override suspend fun disconnect() {
            disconnectCalls++
            connected = false
        }

        override fun isConnected(): Boolean = connected

        override suspend fun sendCommand(cmd: String): String {
            commands += cmd
            if (cmd == failOnCommand) error("simulated $cmd failure")
            if (cmd == failOnceOnCommand && !failedOnce) {
                failedOnce = true
                connected = false
                error("simulated one-time transport loss on $cmd")
            }
            return when (cmd) {
                "ATZ" -> "ELM327 v1.5"
                else -> responses[cmd] ?: "OK"
            }
        }
    }

    @Test
    fun decodesOnlyPrintableAsciiFromPositiveM74PassportResponse() {
        assertEquals("21116-1411020-I444", decodeKwpPassportAscii("61 80 32 31 31 31 36 2D 31 34 31 31 30 32 30 2D 49 34 34 34 00 FF"))
        assertNull(decodeKwpPassportAscii("7F 21 12"))
        assertNull(decodeKwpPassportAscii("NODATA"))
    }

    @Test
    fun unifiedConnectionStateExposesAndClearsTransportLabel() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            val fake = FakeTransport(responses = mapOf(
                "0100" to "NO DATA",
                "ATDPN" to "A5"
            ))

            viewModel.connectWithTransport(fake, "Bluetooth test adapter")
            advanceUntilIdle()

            assertTrue(viewModel.state.value.connected)
            assertEquals("Bluetooth test adapter", viewModel.state.value.connectionLabel)

            viewModel.disconnect()
            advanceUntilIdle()

            assertFalse(viewModel.state.value.connected)
            assertEquals(null, viewModel.state.value.connectionLabel)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun reconnectsTransportAfterUnexpectedAdapterDisconnect() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            val store = ViewModelStore()
            store.put("main", viewModel)
            viewModel.setPidCatalog(
                listOf(com.example.elmdiag.domain.PidDefinition("0C", "RPM", "rpm", formula = "rpm"))
            )
            val fake = FakeTransport(
                responses = mapOf(
                    "0100" to "410000100000",
                    "ATDPN" to "5",
                    "010C" to "410C1AF8"
                ),
                failOnceOnCommand = "010C"
            )

            viewModel.connectWithTransport(fake, "test adapter")
            runCurrent()
            advanceTimeBy(8_000L)
            runCurrent()

            assertTrue("automatic reconnect should have been attempted", viewModel.state.value.logs.any { it.text.contains("Попытка переподключения") })
            assertTrue("adapter should be restored automatically", viewModel.state.value.connected)
            assertTrue("same adapter should be opened again", fake.connectCalls >= 2)
            assertEquals("test adapter", viewModel.state.value.connectionLabel)
            assertTrue(viewModel.state.value.logs.any { it.text.contains("переподключ") || it.text.contains("Подключено через") })
            viewModel.disconnect()
            advanceUntilIdle()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun parsesAtrvVoltageAndRejectsAdapterErrors() {
        assertEquals(12.6, parseAtrvVoltage("12.6V")!!, 0.001)
        assertEquals(13.8, parseAtrvVoltage("13,8 V")!!, 0.001)
        assertEquals(24.8, parseAtrvVoltage("24.8V")!!, 0.001)
        assertEquals(31.2, parseAtrvVoltage("31.2V")!!, 0.001)
        assertNull(parseAtrvVoltage("NO DATA"))
        assertNull(parseAtrvVoltage("?"))
        assertNull(parseAtrvVoltage("CAN ERROR"))
        assertNull(parseAtrvVoltage("99.9V"))
    }

    @Test
    fun kLinePollingDelayAdaptsWithinThirtyToFiftyMilliseconds() {
        assertEquals(40L, nextKLinePollingDelayMs(40L, 180L, noData = false))
        assertEquals(45L, nextKLinePollingDelayMs(40L, 300L, noData = false))
        assertEquals(45L, nextKLinePollingDelayMs(40L, 80L, noData = true))
        assertEquals(50L, nextKLinePollingDelayMs(48L, null, noData = false))
        assertEquals(30L, nextKLinePollingDelayMs(31L, 50L, noData = false))
        assertEquals(30L, nextKLinePollingDelayMs(5L, 50L, noData = false))
    }

    @Test
    fun classifiesAdapterBackpressureWithoutTreatingItAsPidNoData() {
        assertEquals(100L, elmAdapterBackpressureDelayMs("BUFFER FULL"))
        assertEquals(100L, elmAdapterBackpressureDelayMs("BUFFERFULL"))
        assertEquals(250L, elmAdapterBackpressureDelayMs("CAN ERROR"))
        assertEquals(0L, elmAdapterBackpressureDelayMs("NO DATA"))
        assertEquals(0L, elmAdapterBackpressureDelayMs("410C1AF8"))
        assertFalse(isElmNoDataResponse("BUFFER FULL"))
        assertFalse(isElmNoDataResponse("CAN ERROR"))
    }

    @Test
    fun distinguishesEcuNoDataFromAdapterLinkFailures() {
        assertTrue(isElmNoDataResponse("NO DATA"))
        assertTrue(isElmNoDataResponse("NODATA"))
        assertFalse(isElmNoDataResponse("SEARCHING...UNABLETOCONNECT"))
        assertFalse(isElmNoDataResponse("BUS INIT: ERROR"))
        assertFalse(isElmNoDataResponse("BUS INIT: ... ERROR"))
        assertTrue(isElmLinkFailureResponse("BUS INIT: ... ERROR"))
        assertTrue(isElmLinkFailureResponse("SEARCHING...UNABLETOCONNECT"))
        assertFalse(isElmLinkFailureResponse("NODATA"))
        assertFalse(isElmNoDataResponse("410C1AF8"))
    }

    @Test
    fun failedLiveReadingRemovesOnlyThatPidAndKeepsOtherFreshValues() {
        val state = ElmUiState(readings = mapOf(
            "0C" to com.example.elmdiag.domain.ObdReading("0C", "RPM", 1200.0, "rpm"),
            "0D" to com.example.elmdiag.domain.ObdReading("0D", "Speed", 40.0, "km/h")
        ), readingUpdatedAtMillis = mapOf("0C" to 100L, "0D" to 200L))
        val updated = state.withoutLiveReading("0C")
        assertFalse("0C" in updated.readings)
        assertTrue("0D" in updated.readings)
        assertFalse("0C" in updated.readingUpdatedAtMillis)
        assertEquals(200L, updated.readingUpdatedAtMillis["0D"])
    }

    @Test
    fun failedCustomPidRemovesItsValueAndReading() {
        val state = ElmUiState(
            readings = mapOf("CPID:boost" to com.example.elmdiag.domain.ObdReading("CPID:boost", "Boost", 1.2, "bar")),
            customPidValues = mapOf("boost" to 1.2, "temp" to 80.0),
            readingUpdatedAtMillis = mapOf("CPID:boost" to 100L)
        )
        val updated = state.withoutLiveReading("CPID:boost")
        assertFalse("CPID:boost" in updated.readings)
        assertFalse("CPID:boost" in updated.readingUpdatedAtMillis)
        assertFalse("boost" in updated.customPidValues)
        assertEquals(80.0, updated.customPidValues["temp"]!!, 0.0)
    }

    @Test
    fun mode04IsBlockedWhenFreshZeroRpmCannotBeConfirmed() = runTest {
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
            assertEquals(1, viewModel.state.value.mode05Results.size)
            assertFalse(fake.commands.contains("04"))
            assertTrue(viewModel.state.value.dashboardMessage.contains("обороты", ignoreCase = true))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun validEmptyPidBitmapDoesNotTriggerBlindFallbackPolling() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            viewModel.setPidCatalog(
                listOf(com.example.elmdiag.domain.PidDefinition("0C", "RPM", "rpm", formula = "rpm"))
            )
            val fake = FakeTransport(responses = mapOf(
                "0100" to "410000000000",
                "ATDPN" to "5"
            ))

            viewModel.connectWithTransport(fake, "test")
            advanceUntilIdle()

            assertTrue(viewModel.state.value.connected)
            assertTrue(viewModel.state.value.supportedPids.isEmpty())
            assertEquals(true, viewModel.state.value.ecuResponding)
            assertTrue(viewModel.state.value.logs.any { it.text.contains("корректная карта PID") })
            assertFalse(fake.commands.contains("010C"))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun keepsZeroRpmAndOtherAvailableTelemetryVisibleWhenEngineIsOff() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val viewModel = MainViewModel()
            store.put("main", viewModel)
            viewModel.setPidCatalog(
                listOf(
                    com.example.elmdiag.domain.PidDefinition("0C", "RPM", "rpm", formula = "rpm"),
                    com.example.elmdiag.domain.PidDefinition("05", "Coolant", "°C", formula = "temperature")
                )
            )
            val fake = FakeTransport(responses = mapOf(
                // PID 05 and PID 0C are advertised by bytes 08 10 00 00.
                "0100" to "410008100000",
                "ATDPN" to "5",
                "010C" to "410C0000",
                "0105" to "410582"
            ))

            viewModel.connectWithTransport(fake, "test")
            // ELM initialization waits 1,800 ms in total. KWP polling then
            // inserts an adaptive 30–50 ms pause between PID requests; advance
            // through the first fast PID and its pacing delay so coolant is sampled.
            advanceTimeBy(1_800L)
            runCurrent()
            advanceTimeBy(50L)
            runCurrent()

            assertEquals(true, viewModel.state.value.ecuResponding)
            assertEquals("RPM should remain visible as a real zero reading", 0.0,
                viewModel.state.value.readings["0C"]?.value ?: -1.0, 0.0)
            assertEquals("Coolant temperature should remain visible with engine stopped", 90.0,
                viewModel.state.value.readings["05"]?.value ?: -1.0, 0.0)
            assertTrue(viewModel.state.value.readingUpdatedAtMillis.containsKey("0C"))
            assertTrue(viewModel.state.value.readingUpdatedAtMillis.containsKey("05"))
            assertTrue("each live PID should expose measured request latency", viewModel.state.value.readingLatencyMillis["05"] != null)
            assertTrue(viewModel.state.value.readingLatencyMillis.getValue("05") >= 0L)

            // This test is about telemetry, not the disconnect UI flow. Clearing the
            // ViewModelStore cancels polling and all other viewModelScope children directly.
            store.clear()
            runCurrent()
        } finally {
            // Always cancel the Main dispatcher scope, including when an assertion fails.
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun explicitUnsupportedPidIsRemovedImmediatelyFromLivePolling() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val viewModel = MainViewModel()
            store.put("unsupported-pid", viewModel)
            viewModel.setPidCatalog(
                listOf(com.example.elmdiag.domain.PidDefinition("42", "Control module voltage", "V", formula = "voltage"))
            )
            val fake = FakeTransport(responses = mapOf(
                "0100" to "410000000001",
                "0120" to "412000000001",
                "0140" to "414040000000",
                "0142" to "7F 01 12",
                "ATRV" to "12.4V",
                "ATDPN" to "A5"
            ))

            viewModel.connectWithTransport(fake, "test")
            runCurrent()
            advanceTimeBy(2_000)
            runCurrent()

            assertEquals(1, fake.commands.count { it == "0142" })
            assertTrue(viewModel.state.value.logs.any { it.text.contains("PID 42 заблокирован") })
            assertTrue("An unsupported ECU PID must not be replaced by adapter voltage", viewModel.state.value.readings["42"] == null)
            assertTrue("Adapter diagnostics may read ATRV separately, but must not publish it as ECU PID 42", fake.commands.contains("ATRV"))
            viewModel.disconnect()
            advanceUntilIdle()
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun initialEcuLinkFailureSkipsFallbackPidProbesAndKeepsAdapterConnected() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            viewModel.setPidCatalog(
                listOf(com.example.elmdiag.domain.PidDefinition("0C", "RPM", "rpm", formula = "rpm"))
            )
            val fake = FakeTransport(responses = mapOf(
                "0100" to "SEARCHING...UNABLETOCONNECT",
                "ATDPN" to "A5"
            ))

            viewModel.connectWithTransport(fake, "test")
            advanceUntilIdle()

            assertTrue(viewModel.state.value.connected)
            assertTrue(fake.connected)
            assertEquals(
                "Адаптер исправен, но блок управления двигателя не отвечает. Убедитесь, что включено зажигание (приборы горят)",
                viewModel.state.value.dashboardMessage
            )
            assertEquals(false, viewModel.state.value.ecuResponding)
            assertEquals(listOf("0100"), fake.commands.filter { it.startsWith("01") })
            assertTrue(viewModel.state.value.logs.any {
                it.text.contains("автоматический опрос PID не запускался")
            })
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun initialNoDataDoesNotTriggerFallbackPidProbesOrClaimLinkFailure() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            viewModel.setPidCatalog(
                listOf(com.example.elmdiag.domain.PidDefinition("0C", "RPM", "rpm", formula = "rpm"))
            )
            val fake = FakeTransport(responses = mapOf(
                "0100" to "NO DATA",
                "ATDPN" to "A5"
            ))

            viewModel.connectWithTransport(fake, "test")
            advanceUntilIdle()

            assertTrue(fake.connected)
            assertFalse("NO DATA must not trigger speculative fallback PID requests", fake.commands.contains("010C"))
            assertNull("NO DATA does not prove whether the ECU link is down", viewModel.state.value.ecuResponding)
            assertTrue(viewModel.state.value.dashboardMessage.contains("NO DATA"))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun repeatedKwpLinkFailuresStopPollingWithoutStartingSessionRecovery() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            viewModel.setPidCatalog(
                listOf(com.example.elmdiag.domain.PidDefinition("0C", "RPM", "rpm", formula = "rpm"))
            )
            val fake = FakeTransport(responses = mapOf(
                "0100" to "4100BE1FB811",
                "ATDPN" to "A5",
                "010C" to "SEARCHING...UNABLETOCONNECT"
            ))

            viewModel.connectWithTransport(fake, "test")
            runCurrent()
            repeat(20) {
                if (viewModel.state.value.logs.any { line -> line.text.contains("двух последовательных ошибок связи") }) return@repeat
                advanceTimeBy(50L)
                runCurrent()
            }

            assertTrue(viewModel.state.value.logs.any { it.text.contains("двух последовательных ошибок связи") })
            assertEquals("UNABLE TO CONNECT is not NODATA recovery evidence", 0, fake.commands.count { it == "ATPC" })
            assertEquals(false, viewModel.state.value.ecuResponding)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun busInitErrorWithEllipsisStopsEcuPollingWithoutDisconnectingAdapter() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            viewModel.setPidCatalog(
                listOf(com.example.elmdiag.domain.PidDefinition("0C", "RPM", "rpm", formula = "rpm"))
            )
            val fake = FakeTransport(responses = mapOf(
                "0100" to "BUS INIT: ... ERROR",
                "ATDPN" to "A5"
            ))

            viewModel.connectWithTransport(fake, "test adapter")
            advanceUntilIdle()

            assertTrue(viewModel.state.value.connected)
            assertTrue(fake.connected)
            assertEquals(false, viewModel.state.value.ecuResponding)
            assertEquals("Адаптер исправен, но блок управления двигателя не отвечает. Убедитесь, что включено зажигание (приборы горят)", viewModel.state.value.dashboardMessage)
            assertFalse("No follow-up PID should be sent after a bus initialization error", fake.commands.contains("010C"))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun ecuNegativeResponseConfirmsEcuIsRespondingEvenWhenPidIsUnsupported() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            viewModel.setPidCatalog(
                listOf(com.example.elmdiag.domain.PidDefinition("42", "Control module voltage", "V", formula = "voltage"))
            )
            val fake = FakeTransport(responses = mapOf(
                "0100" to "7F 01 12",
                "ATDPN" to "A5"
            ))

            viewModel.connectWithTransport(fake, "test")
            advanceUntilIdle()

            assertEquals(true, viewModel.state.value.ecuResponding)
            assertTrue(viewModel.state.value.readings.isEmpty())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun healthCheckStopsAfterEcuLinkFailureWithoutSendingFurtherDiagnosticCommands() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            val fake = FakeTransport(responses = mapOf(
                "0100" to "SEARCHING...UNABLETOCONNECT",
                "ATDPN" to "A5"
            ))

            viewModel.connectWithTransport(fake, "test")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.connected)

            viewModel.runHealthCheck()
            advanceUntilIdle()

            assertEquals(2, fake.commands.count { it == "0100" })
            assertFalse(fake.commands.contains("010C"))
            assertFalse(fake.commands.contains("0101"))
            assertFalse(fake.commands.contains("03"))
            assertFalse(fake.commands.contains("0202"))
            assertTrue(viewModel.state.value.healthScanMessage.contains("ЭБУ не отвечает"))
            assertFalse(viewModel.state.value.busy)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun healthCheckStopsWhenBasePidProbeReturnsNoData() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            val fake = FakeTransport(responses = mapOf(
                "0100" to "NO DATA",
                "ATDPN" to "A5"
            ))

            viewModel.connectWithTransport(fake, "test")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.connected)

            viewModel.runHealthCheck()
            advanceUntilIdle()

            assertEquals(2, fake.commands.count { it == "0100" })
            assertFalse(fake.commands.contains("0101"))
            assertFalse(fake.commands.contains("03"))
            assertTrue(viewModel.state.value.healthScanMessage.contains("NO DATA"))
            assertNull("NO DATA is distinct from an explicit ELM link failure", viewModel.state.value.ecuResponding)
            assertEquals(null, viewModel.state.value.healthScanCompletedAtMillis)
            assertFalse(viewModel.state.value.busy)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun healthCheckDoesNotReportZeroDtcWhenNoDtcModeIsConfirmed() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            val fake = FakeTransport(responses = mapOf(
                "0100" to "410000000000",
                "03" to "NO DATA",
                "07" to "NO DATA",
                "0A" to "NO DATA",
                "ATDPN" to "A5"
            ))

            viewModel.connectWithTransport(fake, "test")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.connected)

            viewModel.runHealthCheck()
            advanceUntilIdle()

            assertTrue(viewModel.state.value.troubleCodeModesRead.isEmpty())
            assertTrue(viewModel.state.value.healthScanMessage.contains("DTC не подтверждены"))
            assertFalse(viewModel.state.value.healthScanMessage.contains("DTC: 0"))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun healthCheckReportsOnlyDtcModesWithPositiveEcuResponses() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            val fake = FakeTransport(responses = mapOf(
                "0100" to "410000000000",
                "03" to "43 00 00",
                "07" to "NO DATA",
                "0A" to "NO DATA",
                "ATDPN" to "A5"
            ))

            viewModel.connectWithTransport(fake, "test")
            advanceUntilIdle()
            viewModel.runHealthCheck()
            advanceUntilIdle()

            val message = viewModel.state.value.healthScanMessage
            assertTrue("Unexpected health summary: $message", message.contains("DTC: 0"))
            assertTrue("Mode 03 should be confirmed: $message; modes=${viewModel.state.value.troubleCodeModesRead}", message.contains("режимы: 03"))
            val confirmedModes = message.substringAfter("подтверждены режимы: ").substringBefore(" •")
            assertFalse("Mode 07 must not be reported: $message; modes=${viewModel.state.value.troubleCodeModesRead}", confirmedModes.contains("07"))
            assertFalse("Mode 0A must not be reported: $message; modes=${viewModel.state.value.troubleCodeModesRead}", confirmedModes.contains("0A"))
            assertEquals("Only positive Mode 03 response should be recorded", setOf(3), viewModel.state.value.troubleCodeModesRead)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun manualUdsCanRequestIsBlockedWhenAdapterNegotiatesKwpFast() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            val fake = FakeTransport(responses = mapOf(
                "0100" to "SEARCHING...UNABLETOCONNECT",
                "ATDPN" to "A5"
            ))

            viewModel.connectWithTransport(fake, "test")
            advanceUntilIdle()
            assertEquals(
                com.example.elmdiag.data.DetectedLinkProtocol.KWP2000_FAST_INIT,
                viewModel.state.value.detectedLinkProtocol
            )

            viewModel.readUdsDataIdentifier("7E0", "F190")
            advanceUntilIdle()

            assertFalse(fake.commands.contains("ATSP6"))
            assertFalse(fake.commands.contains("ATSH7E0"))
            assertTrue(viewModel.state.value.udsDiagnosticMessage.orEmpty().contains("UDS по CAN 11/500 отключён"))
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
    fun unsupportedCommercialTransportDoesNotExposeTruckDiagnostics() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            viewModel.updateElmResetDelay("0")
            viewModel.updateElmCommandDelay("0")
            val virtual = VirtualElmTransport(VirtualEcuProfile.COMMERCIAL_J1939)

            viewModel.connectWithDemoTransport(virtual, "unsupported transport", protocolSelectionOverride = "0")
            advanceUntilIdle()

            assertTrue(viewModel.state.value.connected)
            assertTrue(viewModel.state.value.j1939Dm1Message == null)
            assertTrue(viewModel.state.value.dashboardMessage?.contains("J1939", ignoreCase = true) != true)
            assertTrue(viewModel.state.value.logs.none {
                it.text.contains("J1939", ignoreCase = true) ||
                    it.text.contains("00FECA", ignoreCase = true) ||
                    it.text.contains("18EAFF00", ignoreCase = true)
            })
            assertTrue(virtual.isConnected())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun physicalBluetoothWifiAndUsbTransportsNeverEnableDemoTelemetryOnNoData() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val cases = listOf("Bluetooth", "Wi-Fi", "USB")
            cases.forEach { label ->
                val viewModel = MainViewModel()
                viewModel.updateElmResetDelay("0")
                viewModel.updateElmCommandDelay("0")
                val physical = FakeTransport(responses = mapOf(
                    "0100" to "NO DATA",
                    "ATDPN" to "6"
                ))

                viewModel.connectWithTransport(physical, "$label test adapter")
                advanceUntilIdle()

                assertFalse("$label must not be tagged as demo", viewModel.state.value.dataSource == TelemetryDataSource.DEMO_SIMULATION)
                assertEquals(TelemetryDataSource.REAL_ECU, viewModel.state.value.dataSource)
                assertTrue("$label with NO DATA must not show generated readings", viewModel.state.value.readings.isEmpty())
                assertFalse("$label must not receive demo transport commands", physical.commands.any { it.contains("DEMO", ignoreCase = true) })
                viewModel.disconnect()
                advanceUntilIdle()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun virtualSimulatorIsRejectedUnlessDemoModeWasExplicitlySelected() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MainViewModel()
            val virtual = VirtualElmTransport(VirtualEcuProfile.MODERN_CAN_UDS)

            viewModel.connectWithTransport(virtual, "unrequested virtual adapter", protocolSelectionOverride = "6")
            advanceUntilIdle()

            assertFalse(virtual.isConnected())
            assertFalse(viewModel.state.value.connected)
            assertEquals(TelemetryDataSource.REAL_ECU, viewModel.state.value.dataSource)
            assertTrue(viewModel.state.value.logs.any { it.text.contains("Симулятор заблокирован") })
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
            assertEquals(null, viewModel.state.value.ecuResponding)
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

    @Test
    fun explicitDisconnectCancelsPendingAutomaticReconnect() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val viewModel = MainViewModel()
            store.put("main", viewModel)
            viewModel.setPidCatalog(
                listOf(com.example.elmdiag.domain.PidDefinition("0C", "RPM", "rpm", formula = "rpm"))
            )
            val fake = FakeTransport(
                responses = mapOf(
                    "0100" to "410000100000",
                    "ATDPN" to "5",
                    "010C" to "410C1AF8"
                ),
                failOnceOnCommand = "010C"
            )

            viewModel.connectWithTransport(fake, "test adapter")
            runCurrent()
            // Initialization and the first polling cycle include adapter reset and
            // protocol-discovery work. Advance in small increments and stop as soon
            // as the transport-loss event is observed, before the 1 s retry delay.
            for (step in 0 until 200) {
                if (viewModel.state.value.logs.any { it.text.contains("Связь с адаптером потеряна") }) break
                advanceTimeBy(50L)
                runCurrent()
            }

            assertTrue(
                "unexpected disconnect should be detected before retry delay",
                viewModel.state.value.logs.any { it.text.contains("Связь с адаптером потеряна") }
            )
            assertEquals(1, fake.connectCalls)

            // The reconnect coroutine is now waiting for its first one-second retry.
            // A user disconnect at this point must cancel that scheduled attempt.
            viewModel.disconnect()
            advanceUntilIdle()
            advanceTimeBy(10_000L)
            runCurrent()

            assertFalse(viewModel.state.value.connected)
            assertFalse(viewModel.state.value.reconnecting)
            assertEquals(
                "manual disconnect must prevent delayed reconnect attempts",
                1,
                fake.connectCalls
            )
            assertFalse(fake.connected)
        } finally {
            store.clear()
            advanceUntilIdle()
            Dispatchers.resetMain()
        }
    }

}
