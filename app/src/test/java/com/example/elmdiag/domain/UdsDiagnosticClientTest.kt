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
    fun readsDtcCountAndFormatIdentifierUsing19_01() = runBlocking {
        val transport = FakeTransport { command ->
            if (command == "1901FF") "7E8 06 59 01 FF 01 00 2A>" else "OK>"
        }
        transport.connect()
        val result = UdsDiagnosticClient(ElmProtocol(transport), "7E0").readDtcCount()
        assertTrue(result.positiveResponse)
        assertEquals("1901FF", result.request)
        assertTrue(result.rawResponse.contains("59 01"))
    }

    @Test
    fun rejectsInvalidDtcStatusMaskBeforeSendingRequest() = runBlocking {
        val transport = FakeTransport { "NO DATA>" }
        transport.connect()
        val failure = runCatching {
            UdsDiagnosticClient(ElmProtocol(transport), "7E0").readDtcCount(0x100)
        }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
        assertTrue(transport.commands.isEmpty())
    }

    @Test
    fun acceptsStandardPositiveReadDtcByStatusMaskResponse() = runBlocking {
        // ISO 14229 response: 59 02 + status-availability mask + DTC/status record.
        // The request's FF status mask is not echoed in the positive response.
        val transport = FakeTransport { command ->
            if (command == "1902FF") "7E8 07 59 02 FF 01 00 00 00>"
            else "OK>"
        }
        transport.connect()

        val result = UdsDiagnosticClient(ElmProtocol(transport), "7E0").readTroubleCodes()

        assertTrue(result.positiveResponse)
        assertNull(result.negativeResponseService)
        assertNull(result.negativeResponseCode)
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
    fun positivePayloadByteSevenFIsNotMisclassifiedAsNegativeResponse() = runBlocking {
        val transport = FakeTransport { command ->
            if (command == "22F190") "7E8 07 62 F1 90 7F 01 02>"
            else "OK>"
        }
        transport.connect()

        val result = UdsDiagnosticClient(ElmProtocol(transport), "7E0")
            .readDataByIdentifier("F190")

        assertTrue(result.positiveResponse)
        assertNull(result.negativeResponseService)
        assertNull(result.negativeResponseCode)
    }

    @Test
    fun reportsResponsePendingSeparatelyFromFinalNegativeResponse() = runBlocking {
        val transport = FakeTransport { command ->
            if (command == "1902FF") "7E8 03 7F 19 78>" else "OK>"
        }
        transport.connect()

        val result = UdsDiagnosticClient(ElmProtocol(transport), "7E0").readTroubleCodes()

        assertFalse(result.positiveResponse)
        assertTrue(result.responsePending)
        assertEquals(0x78, result.negativeResponseCode)
    }

    @Test
    fun unrelatedNegativeServiceMarkerIsNotReportedAsNrc() = runBlocking {
        val transport = FakeTransport { command ->
            if (command == "22F190") "7E8 03 7F 19 11>"
            else "OK>"
        }
        transport.connect()

        val result = UdsDiagnosticClient(ElmProtocol(transport), "7E0")
            .readDataByIdentifier("F190")

        assertFalse(result.positiveResponse)
        assertNull(result.negativeResponseService)
        assertNull(result.negativeResponseCode)
    }

    @Test
    fun rejectsReservedAndMultiRecordSnapshotSelectorsForSingleRecordApi() = runBlocking {
        for (recordNumber in listOf(0x00, 0xFF)) {
            val transport = FakeTransport { "NO DATA>" }
            transport.connect()

            val failure = runCatching {
                UdsDiagnosticClient(ElmProtocol(transport), "7E0")
                    .readDtcSnapshot("D30001", recordNumber)
            }.exceptionOrNull()

            assertTrue("record 0x${recordNumber.toString(16)}", failure is IllegalArgumentException)
            assertTrue(transport.commands.isEmpty())
        }
    }

    @Test
    fun readSnapshotAcceptsMandatoryDtcStatusWhenNoSnapshotRecordExists() = runBlocking {
        val transport = FakeTransport { command ->
            if (command == "1904D3000181") "7E8 06 59 04 D3 00 01 08>"
            else "OK>"
        }
        transport.connect()

        val result = UdsDiagnosticClient(ElmProtocol(transport), "7E0")
            .readDtcSnapshot("D30001", 0x81)

        assertTrue(result.positiveResponse)
        assertEquals("1904D3000181", result.request)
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
    fun rejectsReservedAndMultiRecordSelectorsForSingleRecordParser() = runBlocking {
        for (recordNumber in listOf(0x00, 0xF0, 0xFD, 0xFE, 0xFF)) {
            val transport = FakeTransport { "NO DATA>" }
            transport.connect()

            val failure = runCatching {
                UdsDiagnosticClient(ElmProtocol(transport), "7E0")
                    .readDtcExtendedData("D30001", recordNumber)
            }.exceptionOrNull()

            assertTrue("record 0x${recordNumber.toString(16)}", failure is IllegalArgumentException)
            assertTrue(transport.commands.isEmpty())
        }
    }

    @Test
    fun acceptsSingleRecordNumbersAcrossStandardDefinedRanges() = runBlocking {
        for (recordNumber in listOf(0x01, 0x8F, 0x90, 0x9F, 0xA0, 0xEF)) {
            val transport = FakeTransport { command ->
                if (command == "1906D30001${recordNumber.toString(16).uppercase().padStart(2, '0')}") {
                    "7E8 06 59 06 D3 00 01 08 ${recordNumber.toString(16).uppercase().padStart(2, '0')} 27 A0>"
                } else "OK>"
            }
            transport.connect()

            val result = UdsDiagnosticClient(ElmProtocol(transport), "7E0")
                .readDtcExtendedData("D30001", recordNumber)

            assertTrue("record 0x${recordNumber.toString(16)}", result.positiveResponse)
        }
    }

    @Test
    fun readSupportedExtendedDataRecordUsesService191A() = runBlocking {
        val transport = FakeTransport { command ->
            if (command == "191A90") "7E8 08 59 1A FF 90 D3 00 01 08>"
            else "OK>"
        }
        transport.connect()

        val result = UdsDiagnosticClient(ElmProtocol(transport), "7E0")
            .readSupportedDtcExtendedDataRecord(0x90)

        assertTrue(result.positiveResponse)
        assertEquals("191A90", result.request)
        assertEquals(
            listOf("ATSP6", "ATCAF1", "ATSH7E0", "191A90", "ATSH7DF", "ATSP0"),
            transport.commands
        )
    }

    @Test
    fun rejectsSupportedExtendedDataResponseForDifferentRecordNumber() = runBlocking {
        val transport = FakeTransport { command ->
            if (command == "191A90") "7E8 08 59 1A FF 91 D3 00 01 08>"
            else "OK>"
        }
        transport.connect()

        val result = UdsDiagnosticClient(ElmProtocol(transport), "7E0")
            .readSupportedDtcExtendedDataRecord(0x90)

        assertFalse(result.positiveResponse)
    }

    @Test
    fun rejectsNegativeResponseForUnsupported191A() = runBlocking {
        val transport = FakeTransport { command ->
            if (command == "191A90") "7E8 03 7F 19 12>"
            else "OK>"
        }
        transport.connect()

        val result = UdsDiagnosticClient(ElmProtocol(transport), "7E0")
            .readSupportedDtcExtendedDataRecord(0x90)

        assertFalse(result.positiveResponse)
        assertEquals(0x12, result.negativeResponseCode)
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
