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
    private val delayMillis: suspend (Long) -> Unit = { delay(it) }
) {
    init {
        require(protocolSelection in "0".."9") { "ELM protocol must be ATSP0 through ATSP9" }
        require(commandDelayMs in 0L..5_000L)
        require(resetDelayMs in 0L..10_000L)
    }
    private val commandMutex = Mutex()
    /** Rejected Mode 01 PIDs are remembered for this protocol/session only. */
    private val unsupportedPids = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    @Volatile private var m74SessionActive = false

    private companion object {
        const val M74_P3_DELAY_MS = 3_500L
        val M74_SESSION_RECOVERY_DELAYS_MS = listOf(3_500L, 5_000L)
        val STANDARD_OBD_MODE_COMMAND = Regex("""^(01|02|03|04|05|06|07|08|09|0A)[0-9A-F]{0,4}$""")
    }

    internal fun isTransportConnected(): Boolean = transport.isConnected()

    fun isPidUnsupported(pid: String): Boolean =
        unsupportedPids.contains(pid.uppercase().padStart(2, '0'))

    fun unsupportedPidsSnapshot(): Set<String> = unsupportedPids.toSet()

    fun markPidUnsupported(pid: String) { unsupportedPids.add(pid.uppercase().padStart(2, '0')) }

    /** Enters the explicitly configured LADA M74 KWP fast-init diagnostic session. */
    suspend fun startM74KwpSession(): ElmExchange = commandMutex.withLock {
        reinitializeM74KwpSessionLocked().lastOrNull { it.command == "1081" }
            ?: ElmExchange("1081", "")
    }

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
        m74SessionActive = false
        val exchanges = mutableListOf<ElmExchange>()
        exchanges += ElmExchange("ATPC", executeCommand("ATPC"))
        delayMillis(M74_P3_DELAY_MS)
        repeat(M74_SESSION_RECOVERY_DELAYS_MS.size + 1) { attempt ->
            if (attempt > 0) delayMillis(M74_SESSION_RECOVERY_DELAYS_MS[attempt - 1])
            val protocol = ElmExchange("ATSP5", executeCommand("ATSP5"))
            exchanges += protocol
            if (isM74BusInitError(protocol.response)) return@repeat

            delay(commandDelayMs.coerceAtLeast(100L))
            val header = ElmExchange("ATSH8110F1", executeCommand("ATSH8110F1"))
            exchanges += header
            if (isM74BusInitError(header.response)) return@repeat

            delay(commandDelayMs.coerceAtLeast(100L))
            val session = ElmExchange("1081", executeCommand("1081"))
            exchanges += session
            if (isM74KwpSessionEstablished(session.response)) {
                m74SessionActive = true
                return exchanges
            }
            if (!isM74BusInitError(session.response)) return exchanges
        }
        return exchanges
    }

    /** Returns the adapter to automatic standard OBD-II addressing without dropping transport. */
    suspend fun fallbackToStandardObd(): List<ElmExchange> = commandMutex.withLock {
        check(transport.isConnected()) { "ELM327 is not connected" }
        m74SessionActive = false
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
        // ATFI is rejected by a number of low-cost ELM327 clones ("?").
        // Selecting the already-confirmed KWP Fast protocol lets the adapter
        // perform its normal initialization when the first OBD request is sent.
        delay(300L)
        exchanges += ElmExchange("ATSP5", executeCommand("ATSP5"))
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
        val normalized = command.trim().uppercase().replace(" ", "")
        if (m74SessionActive && STANDARD_OBD_MODE_COMMAND.matches(normalized)) {
            return ElmExchange(command, "M74_KWP_SESSION_ACTIVE: standard OBD-II polling blocked")
        }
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
                if (command.startsWith("ATST", ignoreCase = true) && isElmSoftResponse(response) && command.uppercase() != "ATST19") {
                    add(ElmExchange("ATST19", executeCommand("ATST19")))
                }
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
        cleanupCommands: List<String> = emptyList(),
        cleanupDelayMs: Long = 0L
    ): List<ElmExchange> =
        commandMutex.withLock {
            require(commands.isNotEmpty()) { "Command sequence must not be empty" }
            require(cleanupDelayMs in 0L..5_000L) { "Cleanup delay must be between 0 and 5000 ms" }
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
                    cleanup.forEachIndexed { index, command ->
                        try {
                            exchanges += ElmExchange(command, executeCommand(command))
                        } catch (cleanupError: Throwable) {
                            if (failure == null) failure = cleanupError else failure?.addSuppressed(cleanupError)
                        }
                        if (index < cleanup.lastIndex && cleanupDelayMs > 0L) {
                            delayMillis(cleanupDelayMs)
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
        val normalized = command.trim().uppercase().replace(" ", "")
        if (m74SessionActive && (
                STANDARD_OBD_MODE_COMMAND.matches(normalized) ||
                    normalized == "ATSH33" || normalized == "ATSHDF"
            )
        ) return "M74_KWP_SESSION_ACTIVE: standard OBD-II polling blocked"
        val response = cleanResponse(transport.sendCommand(command))
        when {
            normalized == "ATPC" || normalized.startsWith("ATSP") -> m74SessionActive = false
            normalized == "1081" -> m74SessionActive = isM74KwpSessionEstablished(response)
        }
        val pid = pidFromMode01Command(command)
        if (pid != null && isPermanentMode01PidRejection(response)) {
            unsupportedPids.add(pid)
        }
        return response
    }

    internal fun cleanResponse(response: String): String =
        response
            .replace(Regex("""(?i)BUS\s*INIT\s*:\s*OK"""), "")
            // Preserve STOPPED and BUS INIT: ... ERROR for diagnostics and ECU-link classification.
            .replace(Regex("""(?i)SEARCHING\s*\.{3}"""), "")
            .replace(">", "")
            .filterNot(Char::isWhitespace)
            .trim()
}

/**
 * Removes ELM status chatter before treating the remaining characters as KWP bytes.
 * Keep ERROR/NODATA visible so callers can distinguish a failed bus initialization
 * from a response that merely lacks the usual whitespace.
 */
private fun stripKwpAdapterPrefixes(response: String): String {
    // Some ELM firmwares concatenate BUSINIT:OK directly with the ECU bytes.
    // Strip status chatter before hex filtering so letters from the status text
    // can never be mistaken for part of the KWP response.
    val prefix = Regex("""^(?:BUS\s*INIT\s*:\s*OK|BUS\s*INIT\s*:\s*\.{3}|SEARCHING\s*\.{3}|>)""", RegexOption.IGNORE_CASE)
    var cleaned = response.trimStart()
    repeat(8) {
        val next = prefix.replaceFirst(cleaned, "").trimStart()
        if (next == cleaned) return cleaned
        cleaned = next
    }
    return cleaned
}

internal fun normalizeKwpResponseHex(response: String): String {
    // Reject textual failures before filtering: otherwise words can look like valid hex.
    val original = response.uppercase()
    if (original.contains("ERROR") || original.contains("UNABLE TO CONNECT") ||
        original.contains("UNABLETOCONNECT") || original.contains("NO DATA") ||
        original.contains("NODATA")
    ) return ""

    return stripKwpAdapterPrefixes(response)
        .replace(Regex("""(?i)SEARCHING\s*\.{3}"""), "")
        .replace(Regex("""(?i)STOPPED"""), "")
        .replace("?", "")
        .replace(">", "")
        .filterNot(Char::isWhitespace)
        .uppercase()
        .filter { it in '0'..'9' || it in 'A'..'F' }
}

private fun isM74BusInitError(response: String): Boolean {
    val upper = response.uppercase()
    return upper.contains("BUS INIT: ERROR") || upper.contains("BUSINIT:ERROR") ||
        upper.contains("BUS INIT ERROR") || upper.contains("BUSINITERROR")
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
