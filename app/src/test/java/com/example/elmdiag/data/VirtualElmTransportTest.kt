package com.example.elmdiag.data

import com.example.elmdiag.domain.ElmProtocol
import com.example.elmdiag.domain.IsoTpFrameCodec
import com.example.elmdiag.domain.IsoTpReassembler
import com.example.elmdiag.domain.J1939Dm1Parser
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VirtualElmTransportTest {
    @Test
    fun acceptsRealElmInitializationAndReportsCloneBannerAndProfileProtocol() = runBlocking {
        listOf(VirtualElmCloneVersion.V1_5, VirtualElmCloneVersion.V2_1).forEach { clone ->
            val transport = VirtualElmTransport(VirtualEcuProfile.LADA_KALINA_M74, clone)
            transport.connect()
            val exchanges = ElmProtocol(transport, commandDelayMs = 0, resetDelayMs = 0).initialize()
            assertEquals(clone.banner.replace(" ", ""), exchanges.first().response)
            assertEquals("OK", exchanges[1].response)
            assertTrue("Configured ELM timeout must be accepted by the virtual adapter",
                exchanges.any { it.command == "ATST19" && it.response == "OK" })
            assertEquals("OK", exchanges.last().response)
            assertEquals("5", ElmProtocol(transport, commandDelayMs = 0, resetDelayMs = 0).execute("ATDPN").response)
            transport.disconnect()
        }
    }

    @Test
    fun kalinaProfileReturnsDynamicObdAndKwpHexReplies() = runBlocking {
        val transport = VirtualElmTransport(VirtualEcuProfile.LADA_KALINA_M74)
        transport.connect()
        val firstRpm = transport.sendCommand("010C")
        delay(1_100)
        val secondRpm = transport.sendCommand("010C")
        assertTrue(firstRpm.startsWith("410C"))
        assertTrue(secondRpm.startsWith("410C"))
        assertTrue("RPM changes with simulated engine time", firstRpm != secondRpm)
        assertTrue(transport.sendCommand("0105").startsWith("4105"))
        assertTrue(transport.sendCommand("2101").startsWith("6101"))
        assertEquals("4301330000", transport.sendCommand("03"))
        assertEquals("44", transport.sendCommand("04"))
    }

    @Test
    fun modernCanProfileReturnsUdsDidAndSegmentedIsoTpResponses() = runBlocking {
        val transport = VirtualElmTransport(VirtualEcuProfile.MODERN_CAN_UDS)
        transport.connect()
        assertEquals("62F40D00", transport.sendCommand("22F40D").take(8))
        val response = transport.sendCommand("22F190")
        val frames = response.lineSequence().filter { it.isNotBlank() }.map { line ->
            line.trim().split(Regex("\\s+")).last().chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        }.toList()
        assertTrue("VIN DID must use First Frame and Consecutive Frames", frames.size >= 2)
        assertTrue(IsoTpFrameCodec.decode(frames.first()) is IsoTpFrameCodec.Frame.First)
        val reassembler = IsoTpReassembler()
        var completed: IsoTpReassembler.Event.Complete? = null
        frames.forEach { frame ->
            val event = reassembler.accept(frame)
            if (event is IsoTpReassembler.Event.Complete) completed = event
        }
        assertTrue(completed != null)
        assertEquals("62F19044454D4F31323334353637383930313233",
            completed!!.payload.joinToString("") { "%02X".format(it.toInt() and 0xFF) })
        assertTrue(transport.sendCommand("1902").lineSequence().count() >= 2)
        assertEquals("7F2F22", transport.sendCommand("2FF19003"))
        assertEquals("7F3011", transport.sendCommand("30"))
    }

    @Test
    fun j1939ProfileUsesAutoProtocolAndReturnsDm1CanFrame() = runBlocking {
        val transport = VirtualElmTransport(VirtualEcuProfile.COMMERCIAL_J1939)
        transport.connect()
        val protocol = ElmProtocol(transport, protocolSelection = "0", commandDelayMs = 0, resetDelayMs = 0)
        protocol.initialize()
        assertEquals("A", protocol.execute("ATDPN").response)
        assertTrue(transport.sendCommand("ATSH18EAFF00").contains("OK"))
        assertTrue(transport.sendCommand("00FECA").startsWith("18FECA00"))
        val dm1 = transport.sendCommand("ATMA")
        assertTrue(dm1.startsWith("18FECA00 08"))
        val parsed = J1939Dm1Parser.parse(dm1.substringAfter("08").trim().replace(" ", ""))
        assertEquals(1, parsed?.dtcs?.singleOrNull()?.spn)
        assertEquals(1, parsed?.dtcs?.singleOrNull()?.fmi)
    }

    @Test
    fun evDemoAdvertisesOnlySpeedAndProvidesExplicitSimulatorBatterySnapshot() = runBlocking {
        val transport = VirtualElmTransport(VirtualEcuProfile.HYBRID_EV_DEMO)
        transport.connect()
        assertEquals("410000080000", transport.sendCommand("0100"))
        assertTrue(transport.sendCommand("010D").startsWith("410D"))
        assertEquals("7F0112", transport.sendCommand("010C"))
        assertEquals("7F0112", transport.sendCommand("0111"))
        val snapshot = transport.currentHvBatterySnapshot() ?: throw AssertionError("EV demo snapshot missing")
        assertTrue(snapshot.isSimulatorData)
        assertTrue(snapshot.socPercent in 0.0..100.0)
        assertTrue(snapshot.sohPercent?.let { it in 0.0..100.0 } == true)
        assertTrue(snapshot.packVoltageVolts != null)
        assertTrue(snapshot.packCurrentAmps != null)
        assertTrue(snapshot.moduleTemperaturesCelsius.isNotEmpty())
        assertEquals(null, VirtualElmTransport(VirtualEcuProfile.MODERN_CAN_UDS).currentHvBatterySnapshot())
    }
    @Test
    fun missingPid42ReturnsNegativeResponseAndAdapterVoltageIsAvailableThroughAtrv() = runBlocking {
        val transport = VirtualElmTransport(VirtualEcuProfile.MODERN_CAN_UDS)
        transport.connect()
        assertEquals("7F0112", transport.sendCommand("0142"))
        assertTrue(transport.sendCommand("ATRV").matches(Regex("\\d{1,2}\\.\\dV")))
    }

    @Test
    fun selectableFaultModesInjectContactNoiseNoDataAndOneShotDisconnect() = runBlocking {
        val transport = VirtualElmTransport(VirtualEcuProfile.MODERN_CAN_UDS)
        transport.connect()
        transport.setFaultMode(VirtualElmFaultMode.BAD_CONTACT)
        assertEquals("?", transport.sendCommand("010C"))
        assertEquals("STOPPED", transport.sendCommand("010C"))
        assertEquals("NO DATA", transport.sendCommand("010C"))
        assertEquals("BUS INIT: ... ERROR", transport.sendCommand("010C"))
        assertEquals("UNABLE TO CONNECT", transport.sendCommand("010C"))
        assertTrue(transport.sendCommand("010C").startsWith("410C"))
        assertTrue(transport.isConnected())

        transport.setFaultMode(VirtualElmFaultMode.NO_DATA)
        assertEquals("NO DATA", transport.sendCommand("010C"))
        assertTrue(transport.sendCommand("ATRV").endsWith("V"))

        transport.setFaultMode(VirtualElmFaultMode.DISCONNECT)
        val failure = runCatching { transport.sendCommand("010C") }.exceptionOrNull()
        assertTrue(failure is IOException)
        assertFalse(transport.isConnected())
        transport.connect()
        assertTrue(transport.isConnected())
        assertTrue(transport.sendCommand("010C").startsWith("410C"))
    }

    @Test
    fun headersCanBeEnabledAndAtshChangesTheResponseAddress() = runBlocking {
        val transport = VirtualElmTransport(VirtualEcuProfile.MODERN_CAN_UDS)
        transport.connect()
        assertEquals("OK", transport.sendCommand("ATH1"))
        assertEquals("OK", transport.sendCommand("ATSH7E0"))
        val response = transport.sendCommand("22F190")
        assertTrue(response.contains("7E8"))
        assertTrue(response.contains("10"))
    }
}
