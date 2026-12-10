package com.example.elmdiag.domain

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UdsDiagnosticClientTest {
    private class FakeTransport(
        private val responseFor: (String) -> String
    ) : ElmTransport {
        private var connected = false
        val commands = mutableListOf<String>()

        override suspend fun connect() { connected = true }
        override suspend fun disconnect() { connected = false }
        override fun isConnected() = connected
        override suspend fun sendCommand(cmd: String): String {
            commands += cmd
            return responseFor(cmd)
        }
    }

    @Test
    fun readVinUsesPhysicalCanAddressAndRestoresDefaultHeader() = runBlocking {
        val transport = FakeTransport { command ->
            if (command == "22F190") "7E8 10 14 62 F1 90 31 48 47 43 4D 38 32 36 33 33 41 30 30 34 33>"
            else "OK>"
        }
        transport.connect()

        val result = UdsDiagnosticClient(ElmProtocol(transport), "7E0").readDataByIdentifier("f190")

        assertTrue(result.positiveResponse)
        assertEquals(listOf("ATSP6", "ATCAF1", "ATSH7E0", "22F190", "ATSH7DF", "ATSP0"), transport.commands)
        assertEquals("22F190", result.request)
    }

    @Test
    fun parsesNegativeResponseAndNrc() = runBlocking {
        val transport = FakeTransport { command ->
            if (command == "1902FF") "7E8 03 7F 19 11>" else "OK>"
        }
        transport.connect()

        val result = UdsDiagnosticClient(ElmProtocol(transport), "7E0").readTroubleCodes()

        assertFalse(result.positiveResponse)
        assertEquals(0x19, result.negativeResponseService)
        assertEquals(0x11, result.negativeResponseCode)
    }

    @Test
    fun readExtendedDtcDataUsesService1906AndRestoresDefaultHeader() = runBlocking {
        val transport = FakeTransport { command ->
            if (command == "1906D3000108") "7E8 06 59 06 D3 00 01 08 01 27 A0>"
            else "OK>"
        }
        transport.connect()

        val result = UdsDiagnosticClient(ElmProtocol(transport), "7E0")
            .readDtcExtendedData("D30001", 0x08)

        assertTrue(result.positiveResponse)
        assertEquals("1906D3000108", result.request)
        assertEquals(
            listOf("ATSP6", "ATCAF1", "ATSH7E0", "1906D3000108", "ATSH7DF", "ATSP0"),
            transport.commands
        )
    }

    @Test
    fun extendedDataRecordNumberMustBeInDocumentedRange() = runBlocking {
        val transport = FakeTransport { "NO DATA>" }
        transport.connect()

        val failure = runCatching {
            UdsDiagnosticClient(ElmProtocol(transport), "7E0")
                .readDtcExtendedData("D30001", 0xFF)
        }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
        assertTrue(transport.commands.isEmpty())
    }

    @Test
    fun invalidDidIsRejectedBeforeSendingCommands() = runBlocking {
        val transport = FakeTransport { "NO DATA>" }
        transport.connect()

        val failure = runCatching {
            UdsDiagnosticClient(ElmProtocol(transport), "7E0").readDataByIdentifier("F19")
        }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
        assertTrue(transport.commands.isEmpty())
    }

    @Test
    fun invalidCanAddressIsRejected() {
        val transport = FakeTransport { "OK>" }
        assertTrue(runCatching {
            UdsDiagnosticClient(ElmProtocol(transport), "18DAF110")
        }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun responseWithoutPositiveOrNegativeServiceIsNotSuccessful() = runBlocking {
        val transport = FakeTransport { "NO DATA>" }
        transport.connect()

        val result = UdsDiagnosticClient(ElmProtocol(transport), "7E0").readTroubleCodes()

        assertFalse(result.positiveResponse)
        assertNull(result.negativeResponseCode)
    }
}
