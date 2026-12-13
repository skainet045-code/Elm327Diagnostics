package com.example.elmdiag.domain

data class ObdNegativeResponse(val rejectedService: Int, val code: Int)

/** Defensive parser for standard OBD-II replies. */
class ObdParser(private val definitions: List<PidDefinition>) {

    /** Mode 09 PID 04: one or more 16-byte calibration identification strings. */
    fun parseMode09CalibrationIds(response: String): List<String> =
        parseMode09Records(response, "04", 16, ascii = true)

    /** Mode 09 PID 06: one or more 4-byte calibration verification numbers (raw hexadecimal). */
    fun parseMode09Cvns(response: String): List<String> =
        parseMode09Records(response, "06", 4, ascii = false)

    /** Mode 09 PID 0A: ECU name is a 20-byte ASCII field. */
    fun parseMode09EcuName(response: String): String? =
        parseMode09Records(response, "0A", 20, ascii = true).firstOrNull()

    private fun parseMode09Records(response: String, pid: String, recordBytes: Int, ascii: Boolean): List<String> {
        val bytes = normalize(response)
        val marker = "49$pid"
        val index = bytes.indexOf(marker)
        if (index < 0 || bytes.length < index + 6) return emptyList()
        val count = bytes.substring(index + 4, index + 6).toIntOrNull(16) ?: return emptyList()
        if (count !in 1..255) return emptyList()
        val payload = bytes.substring(index + 6)
        val recordHexLength = recordBytes * 2
        // The count byte is authoritative. Never present a partial set as a complete ECU identity.
        if (payload.length < count * recordHexLength) return emptyList()
        val records = mutableListOf<String>()
        repeat(count) { item ->
            val hex = payload.substring(item * recordHexLength, (item + 1) * recordHexLength)
            val value = if (ascii) {
                val decoded = buildString {
                    hex.chunked(2).forEach { pair ->
                        val code = pair.toIntOrNull(16) ?: return emptyList()
                        // Permit printable ASCII and NUL padding only; do not silently drop bytes.
                        if (code != 0 && code !in 0x20..0x7E) return emptyList()
                        if (code != 0) append(code.toChar())
                    }
                }.trim()
                decoded.takeIf { it.isNotBlank() }
            } else hex
            value?.let(records::add)
        }
        return records
    }

    /**
     * Parses every complete VIN record in Mode 09 PID 02.
     * The data-item count is authoritative: truncated or malformed records are rejected,
     * and callers must not silently choose one VIN when an ECU reports several.
     */
    fun parseMode09Vins(response: String): List<String> {
        val bytes = normalize(response)
        val marker = bytes.indexOf("4902")
        if (marker < 0 || bytes.length < marker + 6) return emptyList()
        val count = bytes.substring(marker + 4, marker + 6).toIntOrNull(16) ?: return emptyList()
        if (count !in 1..255) return emptyList()
        val payload = bytes.substring(marker + 6)
        val requiredLength = count * 34
        if (payload.length < requiredLength) return emptyList()
        val vins = mutableListOf<String>()
        repeat(count) { item ->
            val record = payload.substring(item * 34, (item + 1) * 34)
            val vin = buildString {
                for (index in 0 until 17) {
                    val value = record.substring(index * 2, index * 2 + 2).toIntOrNull(16)
                        ?: return emptyList()
                    if (value !in 0x30..0x39 && value !in 0x41..0x5A) return emptyList()
                    append(value.toChar())
                }
            }
            if (!vin.matches(Regex("[A-HJ-NPR-Z0-9]{17}"))) return emptyList()
            vins += vin
        }
        return vins.distinct()
    }

    /** Returns a VIN only when the ECU response contains exactly one valid VIN record. */
    fun parseVinMode09(response: String): String? = parseMode09Vins(response).singleOrNull()

    /** Parse ISO 14229 negative response: 7F, rejected service, NRC. */
    fun parseNegativeResponse(response: String): ObdNegativeResponse? {
        val bytes = normalize(response)
        val marker = bytes.indexOf("7F")
        if (marker < 0 || bytes.length < marker + 6) return null
        val service = bytes.substring(marker + 2, marker + 4).toIntOrNull(16) ?: return null
        val code = bytes.substring(marker + 4, marker + 6).toIntOrNull(16) ?: return null
        return ObdNegativeResponse(service, code)
    }

    fun describeNegativeResponse(code: Int): String = when (code) {
        0x10 -> "GeneralReject"
        0x11 -> "ServiceNotSupported"
        0x12 -> "SubFunctionNotSupported"
        0x13 -> "IncorrectMessageLengthOrInvalidFormat"
        0x21 -> "BusyRepeatRequest"
        0x22 -> "ConditionsNotCorrect"
        0x31 -> "RequestOutOfRange"
        0x33 -> "SecurityAccessDenied"
        0x35 -> "InvalidKey"
        0x36 -> "ExceededNumberOfAttempts"
        0x37 -> "RequiredTimeDelayNotExpired"
        0x78 -> "ResponsePending"
        else -> "неизвестный код NRC"
    }

    fun parseMode01(response: String): List<ObdReading> {
        val bytes = normalize(response)
        val definition = definitions.firstOrNull { def -> bytes.contains("41" + def.pid.uppercase().padStart(2, '0')) } ?: return emptyList()
        val pid = definition.pid.uppercase().padStart(2, '0')
        val marker = bytes.indexOf("41$pid")
        val data = bytes.substring(marker + 4)
        val value = decodeFormula(definition.formula, data) ?: return emptyList()
        return listOf(buildReading(pid, definition.name, value, definition.unit, data, definition.formula, definition.normalRangeText, definition.diagnosticHint))
    }

    /** Preserve both standardized channels of narrowband O2 PIDs 14-1B. */
    private fun buildReading(
        pid: String,
        name: String,
        value: Double,
        unit: String,
        data: String,
        formula: String,
        normalRangeText: String = PidReferenceGuidance.forPid(pid).normalRangeText,
        diagnosticHint: String = PidReferenceGuidance.forPid(pid).diagnosticHint
    ): ObdReading {
        if (formula != "o2_voltage") return ObdReading(
            pid, name, value, unit, normalRangeText = normalRangeText, diagnosticHint = diagnosticHint
        )
        val trimByte = data.byteAt(2) ?: return ObdReading(
            pid, name, value, unit, normalRangeText = normalRangeText, diagnosticHint = diagnosticHint
        )
        if (trimByte == 0xFF) {
            return ObdReading(
                pid = pid,
                name = name,
                value = value,
                unit = unit,
                secondaryName = "Краткосрочная топливная коррекция датчика",
                secondaryUnit = "%",
                secondaryUnavailableText = "Н/Д (Евро-2)",
                normalRangeText = normalRangeText,
                diagnosticHint = diagnosticHint
            )
        }
        val trim = (trimByte * 100.0 / 128.0) - 100.0
        return ObdReading(
            pid = pid,
            name = name,
            value = value,
            unit = unit,
            secondaryValue = trim,
            secondaryName = "Краткосрочная топливная коррекция датчика",
            secondaryUnit = "%",
            normalRangeText = normalRangeText,
            diagnosticHint = diagnosticHint
        )
    }

    /** True when a syntactically complete Mode 01 PID-support bitmap was received. */
    fun hasSupportedPidBitmap(response: String, basePid: String): Boolean {
        val base = basePid.toIntOrNull(16) ?: return false
        if (base !in 0x00..0xE0 || base % 0x20 != 0) return false
        val bytes = normalize(response)
        val marker = "41" + basePid.uppercase().padStart(2, '0')
        val index = bytes.indexOf(marker)
        if (index < 0 || bytes.length < index + 12) return false
        return bytes.substring(index + 4, index + 12).toLongOrNull(16) != null
    }

    fun parseSupportedPids(response: String, basePid: String): Set<String> {
        val base = basePid.toIntOrNull(16) ?: return emptySet()
        if (!hasSupportedPidBitmap(response, basePid)) return emptySet()
        val bytes = normalize(response)
        val marker = "41" + basePid.uppercase().padStart(2, '0')
        val index = bytes.indexOf(marker)
        val bitmap = bytes.substring(index + 4, index + 12).toLongOrNull(16) ?: return emptySet()
        return buildSet {
            for (bit in 0 until 32) {
                if ((bitmap and (1L shl (31 - bit))) != 0L) {
                    val pid = base + bit + 1
                    if (pid <= 0xFF) add(pid.toString(16).uppercase().padStart(2, '0'))
                }
            }
        }
    }

    /**
     * Extracts individual CAN responders from an ELM response with headers enabled.
     * Supports 11-bit (3 hex digit) and 29-bit (8 hex digit) CAN identifiers.
     * Only generic OBD-II Mode 01 PID 00 responders are reported.
     */
    fun parseEcuPidSupport(response: String): List<EcuPidSupport> {
        val bytes = normalize(response)
        val frame = Regex("([0-9A-F]{3}|[0-9A-F]{8})06(4100[0-9A-F]{8})")
        return frame.findAll(bytes).mapNotNull { match ->
            val address = match.groupValues[1]
            val pids = parseSupportedPids(match.groupValues[2], "00")
            pids.takeIf { it.isNotEmpty() }?.let { EcuPidSupport(address, it) }
        }.distinctBy { it.address }.toList()
    }

    /**
     * Parses a single-frame Mode 01 PID response from each individually addressed CAN ECU.
     * Requires headers and DLC (AT H1); it deliberately does not guess ECU identity from
     * headerless functional responses or attempt ISO-TP reassembly.
     */
    fun parseEcuMode01Readings(response: String, pid: String): List<EcuPidReading> {
        val normalizedPid = pid.uppercase().padStart(2, '0')
        if (!normalizedPid.matches(Regex("[0-9A-F]{2}"))) return emptyList()
        val definition = definitions.firstOrNull {
            it.pid.uppercase().padStart(2, '0') == normalizedPid
        } ?: return emptyList()
        val requiredBytes = ObdPidFormula.requiredBytes(definition.formula) ?: return emptyList()
        val dataLength = requiredBytes * 2
        val pattern = Regex("([0-9A-F]{8}|[0-9A-F]{3})([0-9A-F]{2})41$normalizedPid([0-9A-F]{$dataLength})")
        val normalized = normalize(response)
        return pattern.findAll(normalized).mapNotNull { match ->
            val address = match.groupValues[1]
            val declaredLength = match.groupValues[2].toIntOrNull(16) ?: return@mapNotNull null
            if (declaredLength != requiredBytes + 2) return@mapNotNull null
            val data = match.groupValues[3]
            val value = decodeFormula(definition.formula, data) ?: return@mapNotNull null
            if (!value.isFinite()) return@mapNotNull null
            EcuPidReading(
                address = address,
                reading = ObdReading(normalizedPid, definition.name, value, definition.unit)
            )
        }.distinctBy { it.address }.toList()
    }

    /**
     * Parses legacy standardized Mode 05 oxygen-sensor records:
     * TID, oxygen-sensor ID, measured value, minimum and maximum (unsigned 16-bit).
     * Values remain raw because the applicable test-ID scaling is not inferred.
     */
    fun parseMode05(response: String): List<Mode05OxygenSensorTestResult> {
        val bytes = normalize(response)
        val marker = bytes.indexOf("45")
        if (marker < 0) return emptyList()
        val payload = bytes.substring(marker + 2)
        if (payload.isEmpty()) return emptyList()
        val results = mutableListOf<Mode05OxygenSensorTestResult>()
        var index = 0
        while (index < payload.length) {
            if (index + 6 > payload.length) return emptyList()
            val testId = payload.substring(index, index + 2).toIntOrNull(16) ?: return emptyList()
            val sensorId = payload.substring(index + 2, index + 4).toIntOrNull(16) ?: return emptyList()
            // TIDs 01-04 are constant tests and carry only a one-byte value.
            // Other legacy oxygen-sensor TIDs carry value, minimum and maximum.
            if (testId == 0) return emptyList() // Supported-TID bitmap, not a test result.
            if (testId in 1..4) {
                val measured = payload.substring(index + 4, index + 6).toIntOrNull(16) ?: return emptyList()
                results += Mode05OxygenSensorTestResult(testId, sensorId, measured, null, null)
                index += 6
            } else {
                if (index + 10 > payload.length) return emptyList()
                val measured = payload.substring(index + 4, index + 6).toIntOrNull(16) ?: return emptyList()
                val minimum = payload.substring(index + 6, index + 8).toIntOrNull(16) ?: return emptyList()
                val maximum = payload.substring(index + 8, index + 10).toIntOrNull(16) ?: return emptyList()
                results += Mode05OxygenSensorTestResult(testId, sensorId, measured, minimum, maximum)
                index += 10
            }
        }
        return results
    }

    /**
     * Parses CAN Mode 06 records: OBDMID, standardized TID, unit/scaling ID,
     * then unsigned 16-bit test value, minimum and maximum. Raw values are
     * retained; the unit/scaling byte is exposed but not applied generically.
     */
    fun parseMode06(response: String): List<Mode06TestResult> {
        val bytes = normalize(response)
        val marker = bytes.indexOf("46")
        if (marker < 0) return emptyList()
        val payload = bytes.substring(marker + 2)
        // Each CAN Mode 06 record is nine bytes, including the UASID byte.
        if (payload.isEmpty() || payload.length % 18 != 0) return emptyList()
        val results = mutableListOf<Mode06TestResult>()
        var index = 0
        while (index < payload.length) {
            val monitorId = payload.substring(index, index + 2).toIntOrNull(16) ?: return emptyList()
            val testId = payload.substring(index + 2, index + 4).toIntOrNull(16) ?: return emptyList()
            val unitAndScalingId = payload.substring(index + 4, index + 6).toIntOrNull(16) ?: return emptyList()
            val measured = payload.substring(index + 6, index + 10).toIntOrNull(16) ?: return emptyList()
            val minimum = payload.substring(index + 10, index + 14).toIntOrNull(16) ?: return emptyList()
            val maximum = payload.substring(index + 14, index + 18).toIntOrNull(16) ?: return emptyList()
            results += Mode06TestResult(monitorId, testId, measured, minimum, maximum, unitAndScalingId)
            index += 18
        }
        return results
    }

    /** Positive response to Mode 04 is service 44. Negative/no-data replies are not acknowledgements. */
    fun parseClearDtcAcknowledgement(response: String): Boolean {
        // ELM H1 shows the CAN identifier and ISO-TP PCI. AT D1 may additionally
        // expose the CAN DLC before the PCI. Mode 04's ISO-TP payload is one byte: 44.
        val lines = response.lineSequence().map { line ->
            line.uppercase().split(Regex("[^0-9A-F]+")).filter { it.isNotEmpty() }
        }.filter { it.isNotEmpty() }.toList()
        if (lines.any { tokens ->
                tokens.indices.any { index ->
                    tokens[index] == "7F" && tokens.getOrNull(index + 1) == "04"
                }
            }
        ) return false

        return lines.any { tokens ->
            val first = tokens.firstOrNull() ?: return@any false
            if (first.matches(Regex("(?:[0-9A-F]{3}|[0-9A-F]{8})"))) {
                // CAN header + single-frame PCI + positive response SID.
                (tokens.size >= 3 && tokens[1] == "01" && tokens[2] == "44") ||
                    // Optional CAN DLC, followed by PCI 01 and SID 44. Validate
                    // the declared DLC against the actual bytes shown by ELM.
                    (tokens.size >= 4 &&
                        tokens[1].toIntOrNull(16)?.let { it in 2..8 && it == tokens.size - 2 } == true &&
                        tokens[2] == "01" &&
                        tokens[3] == "44")
            } else {
                when {
                    first == "44" -> true // Header and PCI suppressed by the adapter.
                    tokens.size >= 2 && first == "01" && tokens[1] == "44" -> true
                    // Headerless CAN output with optional DLC, then PCI and SID.
                    tokens.size >= 3 &&
                        first.toIntOrNull(16)?.let { it in 2..8 && it == tokens.size - 1 } == true &&
                        tokens[1] == "01" &&
                        tokens[2] == "44" -> true
                    else -> false
                }
            }
        }
    }

    /** Parses Mode 01 PID 01: MIL state, DTC count, and raw readiness bytes B-D. */
    fun parseReadiness(response: String): ReadinessStatus? {
        val bytes = normalize(response)
        val marker = bytes.indexOf("4101")
        if (marker < 0 || bytes.length < marker +  12) return null
        val payload = bytes.substring(marker + 4, marker + 12)
        val a = payload.substring(0, 2).toIntOrNull(16) ?: return null
        // Preserve bytes B-D verbatim; monitor decoding depends on ignition type and support bits.
        return ReadinessStatus(
            milOn = (a and 0x80) != 0,
            storedDtcCount = a and 0x7F,
            statusBytes = payload.substring(2).chunked(2).joinToString(" ")
        )
    }


    /** Parses the DTC recorded in the generic OBD-II freeze-frame (Mode 02 PID 02). */
    fun parseFreezeFrameDtc(response: String): TroubleCode? {
        val bytes = normalize(response)
        val marker = bytes.indexOf("4202")
        if (marker < 0 || bytes.length < marker + 10) return null
        val payload = bytes.substring(marker + 6, marker + 10)
        val a = payload.byteAt(0) ?: return null
        val b = payload.byteAt(2) ?: return null
        if (a == 0 && b == 0) return null
        return TroubleCode(decodeDtc(a, b), mode = 2)
    }

    /** Parses one Mode 02 PID response for the explicitly requested frame number. */
    fun parseMode02Reading(response: String, definition: PidDefinition, frame: String = "00"): ObdReading? {
        val pid = definition.pid.uppercase().padStart(2, '0')
        val marker = "42$pid${frame.uppercase().padStart(2, '0')}"
        val bytes = normalize(response)
        val index = bytes.indexOf(marker)
        if (index < 0) return null
        val data = bytes.substring(index + marker.length)
        val value = decodeFormula(definition.formula, data) ?: return null
        return buildReading(pid, definition.name, value, definition.unit, data, definition.formula)
    }


    /** Decodes standardized Mode 01/02 PID formulas from the response data bytes. */
    private fun decodeFormula(formula: String, data: String): Double? {
        val requiredBytes = ObdPidFormula.requiredBytes(formula) ?: return null
        if (data.length < requiredBytes * 2) return null
        val a = data.byteAt(0) ?: return null
        val b = if (requiredBytes >= 2) data.byteAt(2) ?: return null else 0
        val word = a * 256 + b
        if (formula in setOf("maf_sensor_1", "temperature_sensor_1", "extended_temperature_sensor_1", "dpf_temp_sensor_1") && (a and 0x01) == 0) {
            return null
        }
        return when (formula) {
            "rpm" -> word / 4.0
            "temperature" -> a - 40.0
            "speed", "pressure" -> a.toDouble()
            "pressure3" -> a * 3.0
            "maf" -> word / 100.0
            "max_maf" -> a * 10.0
            "absolute_evap_pressure" -> word / 200.0
            "evap_pressure_wide" -> word - 32767.0
            "load", "fuel_level", "throttle", "egr", "purge" -> a * 100.0 / 255.0
            "egr_error" -> (a - 128) * 100.0 / 128.0
            "warmups" -> a.toDouble()
            "torque" -> a - 125.0
            "voltage" -> word / 1000.0
            "o2_voltage" -> a / 200.0
            "temperature_sensor_1" -> (data.byteAt(2) ?: return null) - 40.0
            "maf_sensor_1" -> {
                val sensorValue = data.substring(2, 6).toIntOrNull(16) ?: return null
                sensorValue / 32.0
            }
            "extended_temperature_sensor_1" -> {
                val sensorValue = data.substring(2, 6).toIntOrNull(16) ?: return null
                sensorValue / 10.0 - 40.0
            }
            "dpf_temp_sensor_1" -> {
                val sensorValue = data.substring(2, 6).toIntOrNull(16) ?: return null
                sensorValue / 10.0 - 40.0
            }
            "odometer" -> (data.substring(0, 8).toLongOrNull(16) ?: return null) / 10.0
            "wideband_lambda" -> word / 32768.0
            "trim" -> (a - 128) * 100.0 / 128.0
            "timing" -> a / 2.0 - 64.0
            "runtime", "distance" -> word.toDouble()
            "fuel_pressure" -> word * 10.0
            "absolute_load" -> word * 100.0 / 255.0
            "fuel_rate" -> word * 0.05
            "rail_pressure" -> word * 0.079
            "evap_pressure" -> (word - 32767) / 4.0
            "catalyst_temp" -> word / 10.0 - 40.0
            "equivalence_ratio" -> word / 32768.0
            "minutes", "reference_torque" -> word.toDouble()
            "injection_timing" -> (word - 26880) / 128.0
            else -> null
        }
    }

    private fun decodeDtc(a: Int, b: Int): String {
        val prefix = when ((a shr 6) and 3) {
            0 -> 'P'
            1 -> 'C'
            2 -> 'B'
            else -> 'U'
        }
        return prefix.toString() + ((a shr 4) and 3).toString() +
            (a and 15).toString(16).uppercase() +
            (b shr 4).toString(16).uppercase() +
            (b and 15).toString(16).uppercase()
    }

    /**
     * True only for a syntactically positive DTC reply with an explicit all-zero
     * DTC payload. ELM status text and negative responses must never mark a mode read.
     */
    fun hasPositiveDtcResponse(response: String, mode: Int): Boolean {
        val service = when (mode) {
            3 -> "43"
            7 -> "47"
            10 -> "4A"
            else -> return false
        }
        return response.lineSequence().any { line ->
            val bytes = normalize(line)
            var marker = bytes.indexOf(service)
            while (marker >= 0) {
                val payload = bytes.substring(marker + service.length)
                if (payload.length >= 4 && payload.length % 4 == 0 &&
                    payload.chunked(4).all { it == "0000" }
                ) return@any true
                marker = bytes.indexOf(service, marker + service.length)
            }
            false
        }
    }

    fun parseMode03(response: String): List<TroubleCode> = parseTroubleCodes(response, 3)
    fun parseMode07(response: String): List<TroubleCode> = parseTroubleCodes(response, 7)
    fun parseMode0A(response: String): List<TroubleCode> = parseTroubleCodes(response, 10)

    private fun parseTroubleCodes(response: String, mode: Int): List<TroubleCode> {
        val service = when (mode) {
            3 -> "43"
            7 -> "47"
            10 -> "4A"
            else -> return emptyList()
        }
        // With AT H1, ELM adapters expose ISO-TP frames with one CAN responder
        // per line. Keep each responder's frames separate: CAN IDs are not DTC data.
        val framesByEcu = linkedMapOf<String, MutableList<Pair<Int, String>>>()
        // ELM adapters may keep spaces (ATS1) or concatenate bytes (ATS0).
        // Validate the service position before treating an ambiguous compact
        // headerless reply as a CAN frame.
        val spacedFrame = Regex("^\\s*([0-9A-F]{8}|[0-9A-F]{3})\\s+([0-9A-F]{2})((?:\\s*[0-9A-F]{2})*)\\s*$", RegexOption.IGNORE_CASE)
        response.lineSequence().forEach { rawLine ->
            val spaced = spacedFrame.matchEntire(rawLine)
            val compact = normalize(rawLine)
            val candidates = if (spaced != null) {
                listOf(Triple(spaced.groupValues[1].uppercase(),
                    spaced.groupValues[2].toIntOrNull(16) ?: return@forEach,
                    normalize(spaced.groupValues[3])))
            } else {
                // Compact 11-bit and 29-bit headers are ambiguous without separators.
                // Try both legal widths and accept only a candidate whose PCI/service
                // position is valid for this ECU's current ISO-TP sequence.
                listOf(8, 3).mapNotNull { headerLength ->
                    if (compact.length < headerLength + 2) return@mapNotNull null
                    val address = compact.substring(0, headerLength)
                    val pci = compact.substring(headerLength, headerLength + 2).toIntOrNull(16)
                        ?: return@mapNotNull null
                    Triple(address, pci, compact.substring(headerLength + 2))
                }
            }
            val accepted = candidates.firstOrNull { (address, pci, data) ->
                when (pci ushr 4) {
                    0 -> (pci and 0x0F) >= 3 && data.startsWith(service)
                    1 -> data.length >= 4 && data.substring(2, 4) == service
                    2 -> framesByEcu[address]?.firstOrNull()?.first?.let { it ushr 4 == 1 } == true
                    else -> false
                }
            } ?: return@forEach
            framesByEcu.getOrPut(accepted.first) { mutableListOf() }
                .add(accepted.second to accepted.third)
        }
        if (framesByEcu.isNotEmpty()) {
            val results = mutableListOf<TroubleCode>()
            framesByEcu.values.forEach { frames ->
                val first = frames.firstOrNull() ?: return@forEach
                val frameType = first.first ushr 4
                val payload = when (frameType) {
                    0 -> {
                        val declaredBytes = first.first and 0x0F
                        if (declaredBytes < 3 || first.second.length < declaredBytes * 2) return@forEach
                        first.second.substring(0, declaredBytes * 2)
                    }
                    1 -> {
                        if (first.second.length < 2) return@forEach
                        val declaredBytes = ((first.first and 0x0F) shl 8) or
                            (first.second.substring(0, 2).toIntOrNull(16) ?: return@forEach)
                        if (declaredBytes < 3) return@forEach
                        val assembled = StringBuilder(first.second.substring(2))
                        var expectedSequence = 1
                        for ((pci, data) in frames.drop(1)) {
                            // Consecutive-frame sequence numbers are part of ISO-TP integrity.
                            // Reject gaps, duplicates, malformed frames, and incomplete transfers.
                            if ((pci ushr 4) != 2 || data.isEmpty() ||
                                (pci and 0x0F) != expectedSequence
                            ) return@forEach
                            // The PCI byte (including the sequence nibble) was already
                            // separated into pci by framePattern; data contains payload only.
                            assembled.append(data)
                            expectedSequence = (expectedSequence + 1) and 0x0F
                            if (assembled.length >= declaredBytes * 2) break
                        }
                        if (assembled.length < declaredBytes * 2) return@forEach
                        assembled.substring(0, declaredBytes * 2)
                    }
                    else -> return@forEach
                }
                if (!payload.startsWith(service)) return@forEach
                results += decodeDtcPayload(payload.substring(2), mode)
            }
            return results.distinctBy { it.code }
        }

        // Headerless ELM output is also common when AT H0 is enabled.
        val bytes = normalize(response)
        val marker = bytes.indexOf(service)
        if (marker < 0) return emptyList()
        return decodeDtcPayload(bytes.substring(marker + 2), mode)
    }

    private fun decodeDtcPayload(payload: String, mode: Int): List<TroubleCode> {
        // Each DTC occupies exactly two bytes. Reject a truncated tail so a
        // damaged response cannot be presented as a complete fault list.
        if (payload.length % 4 != 0) return emptyList()
        val result = mutableListOf<TroubleCode>()
        var index = 0
        while (index + 4 <= payload.length) {
            val a = payload.byteAt(index) ?: return emptyList()
            val b = payload.byteAt(index + 2) ?: return emptyList()
            if (a != 0 || b != 0) result += TroubleCode(code = decodeDtc(a, b), mode = mode)
            index += 4
        }
        return result
    }

    private fun normalize(value: String): String =
        value.uppercase().replace(Regex("[^0-9A-F]"), "")

    private fun String.byteAt(index: Int): Int? =
        if (index + 2 <= length) substring(index, index + 2).toIntOrNull(16) else null
}

 
