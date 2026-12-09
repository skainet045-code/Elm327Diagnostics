package com.example.elmdiag.domain

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ElmProtocol(private val transport: ElmTransport) {
    private val commandMutex = Mutex()

    suspend fun initialize(): List<ElmExchange> = commandMutex.withLock {
        val commands = listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATSP0")
        buildList {
            commands.forEachIndexed { index, command ->
                val response = executeCommand(command)
                add(ElmExchange(command, response))
                if (index == 0) delay(1_000)
                else delay(200)
            }
        }
    }

    suspend fun testAtz(): ElmExchange = commandMutex.withLock {
        ElmExchange("ATZ", executeCommand("ATZ"))
    }

    /** Executes an OBD/AT command through the same serialized command channel. */
    suspend fun execute(command: String): ElmExchange = commandMutex.withLock {
        require(command.isNotBlank()) { "Command must not be blank" }
        ElmExchange(command, executeCommand(command))
    }

    private suspend fun executeCommand(command: String): String {
        check(transport.isConnected()) { "ELM327 is not connected" }
        return cleanResponse(transport.sendCommand(command))
    }

    internal fun cleanResponse(response: String): String =
        response.replace(">", "").filterNot(Char::isWhitespace).trim()
}
