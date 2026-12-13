package com.example.elmdiag.domain

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class AdapterTimingProfile(
    val title: String,
    val atst: String,
    val interRequestDelayMs: Long
) {
    COMPATIBLE("Совместимый (K-Line / Бюджетные ELM327)", "32", 40L),
    STANDARD("Стандартный (ELM327 v1.5 PIC18F25K80)", "19", 0L),
    TURBO("Турбо (vLinker / OBDLink / USB)", "0A", 0L)
}

class ElmProtocol(
    private val transport: ElmTransport,
    private val protocolSelection: String = "0",
    private val commandDelayMs: Long = 200L,
    private val resetDelayMs: Long = 1_000L,
    private val profileInitializationCommands: List<String> = emptyList(),
    private val defaultHeader: String? = null,
    private val timeoutSetting: String = "19"
) {
    init {
        require(protocolSelection in "0".."9") { "ELM protocol must be ATSP0 through ATSP9" }
        require(commandDelayMs in 0L..5_000L)
        require(resetDelayMs in 0L..10_000L)
        require(timeoutSetting.matches(Regex("[0-9A-Fa-f]{2}"))) { "ELM timeout must be a two-digit hexadecimal value" }
    }
    private val commandMutex = Mutex()
    /** Rejected Mode 01 PIDs are remembered for this protocol/session only. */
    private val unsupportedPids = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    fun isPidUnsupported(pid: String): Boolean =
        unsupportedPids.contains(pid.uppercase().padStart(2, '0'))

    fun unsupportedPidsSnapshot(): Set<String> = unsupportedPids.toSet()

    fun markPidUnsupported(pid: String) { unsupportedPids.add(pid.uppercase().padStart(2, '0')) }

    /** Enters the explicitly configured LADA M74 KWP fast-init diagnostic session. */
    suspend fun startM74KwpSession(): ElmExchange = execute("1081")

    /** Reopens the M74 KWP session without closing the transport connection. */
    suspend fun reinitializeM74KwpSession(): List<ElmExchange> = commandMutex.withLock {
        reinitializeM74KwpSessionLocked()
    }

    /**
     * Enters the M74 session and reads the ECU passport as one atomic operation.
     * Polling and TesterPresent cannot interleave between 10 81 and 21 80.
     * The passport request is sent only after a positive 50 81 session response.
     */
    suspend fun readM74KwpEcuPassport(): List<ElmExchange> = commandMutex.withLock {
        val exchanges = reinitializeM74KwpSessionLocked().toMutableList()
        val sessionResponse = exchanges.lastOrNull { it.command == "1081" }?.response.orEmpty()
            .uppercase().filterNot(Char::isWhitespace)
        if (!sessionResponse.startsWith("5081")) return@withLock exchanges

        delay(commandDelayMs.coerceAtLeast(100L))
        exchanges += ElmExchange("2180", executeCommand("2180"))
        exchanges
    }

    private suspend fun reinitializeM74KwpSessionLocked(): List<ElmExchange> {
        check(transport.isConnected()) { "ELM327 is not connected" }
        val exchanges = mutableListOf<ElmExchange>()
        exchanges += ElmExchange("ATPC", executeCommand("ATPC"))
        delay(300L)
        exchanges += ElmExchange("ATSP5", executeCommand("ATSP5"))
        delay(commandDelayMs.coerceAtLeast(100L))
        exchanges += ElmExchange("ATSH8110F1", executeCommand("ATSH8110F1"))
        delay(commandDelayMs.coerceAtLeast(100L))
        exchanges += ElmExchange("1081", executeCommand("1081"))
        return exchanges
    }

    /** Returns the adapter to automatic standard OBD-II addressing without dropping transport. */
    suspend fun fallbackToStandardObd(): List<ElmExchange> = commandMutex.withLock {
        check(transport.isConnected()) { "ELM327 is not connected" }
        val commands = listOf("ATD", "ATE0", "ATL0", "ATS0", "ATSP0")
        buildList {
            commands.forEachIndexed { index, command ->
                add(ElmExchange(command, executeCommand(command)))
                if (index < commands.lastIndex) delay(commandDelayMs.coerceAtLeast(50L))
            }
        }
    }

    /** Reopens KWP fast-init without dropping the transport connection. */
    suspend fun reinitializeKwpSession(): List<ElmExchange> = commandMutex.withLock {
        check(transport.isConnected()) { "ELM327 is not connected" }
        val exchanges = mutableListOf<ElmExchange>()
        exchanges += ElmExchange("ATPC", executeCommand("ATPC"))
        delay(300L)
        exchanges += ElmExchange("ATFI", executeCommand("ATFI"))
        delay(300L)
        val bitmap = executeCommand("0100")
        exchanges += ElmExchange("0100", bitmap)
        if (bitmap.uppercase().contains("4100") && !bitmap.uppercase().contains("NODATA")) unsupportedPids.clear()
        exchanges
    }

    private fun pidFromMode01Command(command: String): String? =
        Regex("""^01([0-9A-Fa-f]{2})$""").matchEntire(command.trim())
            ?.groupValues?.get(1)?.uppercase()
            ?.takeUnless { it == "00" }

    private suspend fun executePidCommand(command: String): ElmExchange {
        val pid = pidFromMode01Command(command)
        return if (pid != null && isPidUnsupported(pid)) ElmExchange(command, "?")
        else ElmExchange(command, executeCommand(command))
    }

    suspend fun initialize(): List<ElmExchange> = commandMutex.withLock {
        val commands = buildList {
            addAll(listOf("ATZ", "ATE0", "ATL0", "ATS0"))
            profileInitializationCommands.forEach { command ->
                if (command !in this && !command.startsWith("ATSP", ignoreCase = true)) add(command)
            }
            add("ATSP$protocolSelection")
            add("ATST$timeoutSetting")
            if (protocolSelection in setOf("6", "7", "8", "9")) add("ATCFC1")
            defaultHeader?.let { add("ATSH${it.uppercase()}") }
        }
        buildList {
            commands.forEachIndexed { index, command ->
                // '?' and NO DATA are non-fatal adapter/ECU replies; only transport exceptions abort.
                val response = executeCommand(command)
                add(ElmExchange(command, response))
                val pause = if (index == 0) resetDelayMs else commandDelayMs
                if (pause > 0) delay(pause)
            }
        }
    }

    /**
     * Enables ELM-side ISO-TP Flow Control for long CAN responses.
     * A legacy adapter may answer '?'; that is a capability miss, not a fatal link error.
     */
    suspend fun enableCanFlowControl(): ElmExchange = commandMutex.withLock {
        ElmExchange("ATCFC1", executeCommand("ATCFC1"))
    }

    suspend fun testAtz(): ElmExchange = commandMutex.withLock {
        ElmExchange("ATZ", executeCommand("ATZ"))
    }

    /**
     * Runs a group of AT/OBD commands atomically so polling cannot interleave.
     * The optional cleanup command is attempted even when a command in the group fails.
     */
    suspend fun executeSequence(
        commands: List<String>,
        cleanupCommand: String? = null,
        cleanupCommands: List<String> = emptyList()
    ): List<ElmExchange> =
        commandMutex.withLock {
            require(commands.isNotEmpty()) { "Command sequence must not be empty" }
            val exchanges = mutableListOf<ElmExchange>()
            var failure: Throwable? = null
            try {
                commands.forEach { command ->
                    require(command.isNotBlank()) { "Command must not be blank" }
                    exchanges += executePidCommand(command)
                }
            } catch (error: Throwable) {
                failure = error
            }
            val cleanup = listOfNotNull(cleanupCommand) + cleanupCommands
            withContext(NonCancellable) {
                if (transport.isConnected()) {
                    cleanup.forEach { command ->
                        try {
                            exchanges += ElmExchange(command, executeCommand(command))
                        } catch (cleanupError: Throwable) {
                            if (failure == null) failure = cleanupError else failure?.addSuppressed(cleanupError)
                        }
                    }
                }
            }
            failure?.let { throw it }
            exchanges
        }

    /** Executes an OBD/AT command through the same serialized command channel. */
    suspend fun execute(command: String): ElmExchange = commandMutex.withLock {
        require(command.isNotBlank()) { "Command must not be blank" }
        executePidCommand(command)
    }

    private suspend fun executeCommand(command: String): String {
        check(transport.isConnected()) { "ELM327 is not connected" }
        val response = cleanResponse(transport.sendCommand(command))
        val pid = pidFromMode01Command(command)
        if (pid != null && (response == "?" || response.startsWith("7F01"))) {
            unsupportedPids.add(pid)
        }
        return response
    }

    internal fun cleanResponse(response: String): String =
        response.replace(">", "").filterNot(Char::isWhitespace).trim()
}


/** Adapter replies that are informational/non-fatal and must not tear down the link. */
internal fun isElmSoftResponse(response: String): Boolean {
    val compact = response.uppercase().filterNot(Char::isWhitespace)
    return compact == "?" || compact == "NODATA" || compact == "ERROR"
}
