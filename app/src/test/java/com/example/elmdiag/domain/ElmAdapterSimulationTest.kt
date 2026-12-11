package com.example.elmdiag.domain

import java.io.IOException
import java.util.ArrayDeque
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * End-to-end protocol fixtures for low-cost ELM327 clones. The fake adapter speaks
 * the same line-oriented command/response contract as the physical transports.
 */
class ElmAdapterSimulationTest {
    private class MockElmAdapter(
        private val scripted: Map<String, ArrayDeque<String>>,
        private val disconnectOn: Set<String> = emptySet()
    ) : ElmTransport {
        var connected = false
            private set
        val commands = mutableListOf<String>()

        override suspend fun connect() { connected = true }
        override suspend fun disconnect() { connected = false }
        override fun isConnected(): Boolean = connected

        override suspend fun sendCommand(cmd: String): String {
            check(connected) { "adapter disconnected" }
            commands += cmd
            if (cmd in disconnectOn) {
                connected = false
                throw IOException("simulated adapter disconnect in the middle of a response")
            }
            return scripted[cmd]?.removeFirstOrNull()
                ?: error("No mock response scripted for $cmd")
        }
    }

    @Test
    fun cloneErrorAndNoiseRepliesRemainInspectableWithoutClosingAdapter() = runBlocking {
        val replies = listOf(
            "NO DATA>",
            "UNABLE TO CONNECT>",
            "?>",
            "STOPPED>",
            "BUS INIT: ... ERROR>",
            "garbage bytes 0xZZ>"
        )
        val adapter = MockElmAdapter(
            replies.mapIndexed { index, reply ->
                "01%02X".format(index) to ArrayDeque(listOf(reply))
            }.toMap()
        )
        adapter.connect()
        val protocol = ElmProtocol(adapter, commandDelayMs = 0, resetDelayMs = 0)

        val actual = replies.indices.map { index ->
            protocol.execute("01%02X".format(index)).response
        }

        assertEquals(
            listOf("NODATA", "UNABLETOCONNECT", "?", "STOPPED", "BUSINIT:...ERROR", "garbagebytes0xZZ"),
            actual
        )
        assertTrue("Soft and malformed adapter replies must not drop the transport", adapter.isConnected())
    }

    @Test
    fun adapterDisconnectMidResponseFailsTheTransactionInsteadOfReturningPartialData() = runBlocking {
        val adapter = MockElmAdapter(emptyMap(), disconnectOn = setOf("22F190"))
        adapter.connect()
        val failure = runCatching {
            ElmProtocol(adapter, commandDelayMs = 0, resetDelayMs = 0).execute("22F190")
        }.exceptionOrNull()

        assertTrue(failure is IOException)
        assertFalse(adapter.isConnected())
        assertEquals(listOf("22F190"), adapter.commands)
    }

    @Test
    fun noisyElmReplyContainingIsoTpCanFramesReassemblesUdsMultiFramePayload() = runBlocking {
        val response = """
            SEARCHING...
            7E8 10 14 62 F1 90 57 41 55
            7E8 21 42 43 31 32 33 34 35
            7E8 22 36 37 38 39 30 31 32
            >
        """.trimIndent()
        val adapter = MockElmAdapter(mapOf("22F190" to ArrayDeque(listOf(response))))
        adapter.connect()

        val exchange = ElmProtocol(adapter, commandDelayMs = 0, resetDelayMs = 0).execute("22F190")
        val frameHex = Regex("""7E8([0-9A-F]{16})""")
            .findAll(exchange.response.uppercase())
            .map { it.groupValues[1] }
            .toList()
        assertEquals("Three ISO-TP CAN frames should survive adapter noise and compaction", 3, frameHex.size)

        val reassembler = IsoTpReassembler()
        var completed: IsoTpReassembler.Event.Complete? = null
        frameHex.forEach { hex ->
            val bytes = hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            val event = reassembler.accept(bytes)
            if (event is IsoTpReassembler.Event.Complete) completed = event
        }

        assertArrayEquals(
            byteArrayOf(
                0x62, 0xF1.toByte(), 0x90.toByte(), 0x57, 0x41, 0x55, 0x42, 0x43,
                0x31, 0x32, 0x33, 0x34, 0x35, 0x36, 0x37, 0x38, 0x39, 0x30, 0x31, 0x32
            ),
            completed?.payload
        )
        assertFalse(reassembler.isInProgress)
    }
}
