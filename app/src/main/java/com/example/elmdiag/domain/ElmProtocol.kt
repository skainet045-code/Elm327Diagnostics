package com.example.elmdiag.domain

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ElmProtocol(
    private val transport: ElmTransport,
    private val protocolSelection: String = "0",
    private val commandDelayMs: Long = 200L,
    private val resetDelayMs: Long = 1_000L,
    private val profileInitializationCommands: List<String> = emptyList(),
    private val defaultHeader: String? = null,
    private val timingProfile: AdapterTimingProfile = AdapterTimingProfile.STANDARD,
    private val recoveryDelay: suspend (Long) -> Unit = { delay(it) }
) {
    init {
        require(protocolSelection in "0".."9") { "ELM protocol must be ATSP0 through ATSP9" }
        require(commandDelayMs in 0L..5_000L)
        require(resetDelayMs in 0L..10_000L)
    }
    private val commandMutex = Mutex()
    /** Rejected Mode 01 PIDs are remembered for this protocol/session only. */
    private val unsupportedPids = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    internal fun isTransportConnected(): Boolean = transport.isConnected()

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
     * Enters the M74 session, then reads raw 21 01 data and the 21 80 ECU passport atomically.
     * The two OEM requests are separated by the M74 K-Line minimum 250 ms interval.
     * Neither request is sent unless 10 81 receives a positive 50 81 response.
     */
    suspend fun readM74KwpEcuPassport(): List<ElmExchange> = commandMutex.withLock {
        val exchanges = reinitializeM74KwpSessionLocked().toMutableList()
        val sessionResponse = exchanges.lastOrNull { it.command == "1081" }?.response.orEmpty()
        if (!isM74KwpSessionEstablished(sessionResponse)) return@withLock exchanges

        delay(250L)
        exchanges += ElmExchange("2101", executeCommand("2101"))
        delay(250L)
        exchanges += ElmExchange("2180", executeCommand("2180"))
        exchanges
    }

    private suspend fun reinitializeM74KwpSessionLocked(): List<ElmExchange> {
        check(transport.isConnected()) { "ELM327 is not connected" }
        val exchanges = mutableListOf<ElmExchange>()

        // ATPC closes the previous KWP session. M74 needs the K-Line P3max
        // quiet period before another Fast Init; shorter ELM command pacing is
        // not a substitute for this ECU-side timeout.
        exchanges += ElmExchange("ATPC", executeCommand("ATPC"))
        recoveryDelay(M74_KLINE_P3_MAX_MS)

        // Bound recovery: one initial attempt and at most two retries. Do not
        // probe 21 01/02 02 or adapter-identification commands between attempts.
        repeat(M74_SESSION_RECOVERY_DELAYS_MS.size + 1) { attempt ->
            check(transport.isConnected()) { "ELM327 is not connected" }
            if (attempt > 0) recoveryDelay(M74_SESSION_RECOVERY_DELAYS_MS[attempt - 1])

            exchanges += ElmExchange("ATSP5", executeCommand("ATSP5"))
            delay(commandDelayMs.coerceAtLeast(100L))
            exchanges += ElmExchange("ATSH8110F1", executeCommand("ATSH8110F1"))
            delay(commandDelayMs.coerceAtLeast(100L))
            val session = executeCommand("1081")
            exchanges += ElmExchange("1081", session)

            if (isM74KwpSessionEstablished(session)) return exchanges
            // BUSINIT:ERROR means the ECU is still timing out its previous
            // session. The next iteration waits before any new Fast Init.
            if (attempt == M74_SESSION_RECOVERY_DELAYS_MS.size) return exchanges
        }
        return exchanges
    }

    companion object {
        const val M74_KLINE_P3_MAX_MS = 3_500L
        internal val M74_SESSION_RECOVERY_DELAYS_MS = listOf(3_500L, 5_000L)
    }

    /** Returns the adapter to automatic standard OBD-II addressing without dropping transport. */
    suspend fun fallbackToStandardObd(): List<ElmExchange> = commandMutex.withLock {
        check(transport.isConnected()) { "ELM327 is not connected" }
        val commands = listOf("ATD", "ATE0", "ATL0", "ATS0", "ATSP0", "ATST${timingProfile.atst}", "ATCFC1")
        buildList {
            commands.forEachIndexed { index, command ->
                add(ElmExchange(command, executeCommand(command)))
                if (index < commands.lastIndex &&
                    !command.startsWith("ATST", ignoreCase = true) &&
                    !command.equals("ATCFC1", ignoreCase = true)
                ) delay(commandDelayMs.coerceAtLeast(50L))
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
            add("ATST${timingProfile.atst}")
            // Auto protocol selection may resolve to CAN; older K-Line chips safely answer "?".
            if (protocolSelection == "0" || protocolSelection in "6".."9") add("ATCFC1")
            defaultHeader?.let { add("ATSH${it.uppercase()}") }
        }
        buildList {
            commands.forEachIndexed { index, command ->
                // '?' and NO DATA are non-fatal adapter/ECU replies; only transport exceptions abort.
                val response = executeCommand(command)
                add(ElmExchange(command, response))
                val pause = when {
                    index == 0 -> resetDelayMs
                    command.startsWith("ATST", ignoreCase = true) || command.equals("ATCFC1", ignoreCase = true) -> 0L
                    else -> commandDelayMs
                }
                if (pause > 0) delay(pause)
            }
        }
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

    private fun isPermanentMode01PidRejection(response: String): Boolean {
        val compact = response.uppercase().filterNot(Char::isWhitespace)
        if (compact == "?") return true

        // A negative response may include a CAN header before 7F 01 NRC.
        // Only explicit "not supported"/"out of range" NRCs are permanent:
        // 0x21/0x22/0x78 and session/security NRCs must remain retryable.
        val negativeStart = compact.indexOf("7F01")
        if (negativeStart < 0 || compact.length < negativeStart + 6) return false
        val nrc = compact.substring(negativeStart + 4, negativeStart + 6).toIntOrNull(16)
            ?: return false
        return nrc == 0x11 || nrc == 0x12 || nrc == 0x31
    }

    private suspend fun executeCommand(command: String): String {
        check(transport.isConnected()) { "ELM327 is not connected" }
        val response = cleanResponse(transport.sendCommand(command))
        val pid = pidFromMode01Command(command)
        if (pid != null && isPermanentMode01PidRejection(response)) {
            unsupportedPids.add(pid)
        }
        return response
    }

    internal fun cleanResponse(response: String): String =
        response.replace(">", "").filterNot(Char::isWhitespace).trim()
}

/**
 * Removes ELM status chatter before treating the remaining characters as KWP bytes.
 * Keep ERROR/NODATA visible so callers can distinguish a failed bus initialization
 * from a response that merely lacks the usual whitespace.
 */
internal fun normalizeKwpResponseHex(response: String): String {
    // Check failures before removing adapter chatter: an error must never become
    // a false-positive hex payload (for example BUS INIT: ...ERROR).
    val original = response.uppercase()
    if (original.contains("ERROR") || original.contains("UNABLE TO CONNECT") ||
        original.contains("UNABLETOCONNECT") || original.contains("NO DATA") ||
        original.contains("NODATA")
    ) return ""

    val withoutStatus = response
        // ATS0 may concatenate the positive ECU response directly to BUSINIT:OK.
        .replace(Regex("""(?i)BUS\s*INIT\s*:\s*(?:OK|\.{3}|[A-Z ]+)?"""), "")
        .replace(Regex("""(?i)SEARCHING\s*\.{3}"""), "")
        .replace(Regex("""(?i)STOPPED"""), "")
        .replace("?", "")
        .replace(">", "")
    return withoutStatus.uppercase()
        .filter { it in '0'..'9' || it in 'A'..'F' }
}

/** True only when a cleaned positive 10 81 response contains 50 81, not ELM error text. */
internal fun isM74KwpSessionEstablished(response: String): Boolean {
    val upper = response.uppercase()
    if (upper.contains("ERROR") || upper.contains("UNABLE TO CONNECT") ||
        upper.contains("UNABLETOCONNECT") || upper.contains("NODATA")
    ) return false
    return normalizeKwpResponseHex(response).contains("5081")
}


/** Adapter replies that are informational/non-fatal and must not tear down the link. */
internal fun isElmSoftResponse(response: String): Boolean {
    val compact = response.uppercase().filterNot(Char::isWhitespace)
    return compact == "?" || compact == "NODATA" || compact == "ERROR"
}
