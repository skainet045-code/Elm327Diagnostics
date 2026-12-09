package com.example.elmdiag.domain

/** Defensive parser for standard OBD-II replies. */
class ObdParser(private val definitions: List<PidDefinition>) {
    /** Reads standardized VIN data from Mode 09 PID 02. */
    fun parseVinMode09(response: String): String? {
        val bytes = normalize(response)
        val marker = bytes.indexOf("4902")
        if (marker < 0 || bytes.length < marker + 6) return null
        // 49 02 is followed by the number of data items, then 17 VIN bytes.
        val payload = bytes.substring(marker + 6)
        if (payload.length < 34) return null
        val vin = buildString {
            for (index in 0 until 17) {
                val value = payload.substring(index * 2, index * 2 + 2).toIntOrNull(16) ?: return null
                if (value !in 0x30..0x39 && value !in 0x41..0x5A) return null
                append(value.toChar())
            }
        }
        return vin.takeIf { it.matches(Regex("[A-HJ-NPR-Z0-9]{17}")) }
    }

    fun parseMode01(response: String): List<ObdReading> {
        val bytes = normalize(response)
        val definition = definitions.firstOrNull { def -> bytes.contains("41" + def.pid.uppercase().padStart(2, '0')) } ?: return emptyList()
        val pid = definition.pid.uppercase().padStart(2, '0')
        val marker = bytes.indexOf("41$pid")
        val data = bytes.substring(marker + 4)
        val requiredBytes = when (definition.formula) {
            "rpm", "maf", "voltage" -> 2
            "temperature", "speed", "load" -> 1
            else -> return emptyList()
        }
        if (data.length < requiredBytes * 2) return emptyList()
        val a = data.byteAt(0) ?: return emptyList()
        val b = if (requiredBytes == 2) data.byteAt(2) ?: return emptyList() else 0
        val value = when (definition.formula) {
            "rpm" -> (a * 256 + b) / 4.0
            "temperature" -> a - 40.0
            "speed" -> a.toDouble()
            "maf" -> (a * 256 + b) / 100.0
            "load" -> a * 100.0 / 255.0
            "voltage" -> (a * 256 + b) / 1000.0
            else -> return emptyList()
        }
        return listOf(ObdReading(pid, definition.name, value, definition.unit))
    }

    fun parseSupportedPids(response: String, basePid: String): Set<String> {
        val base = basePid.toIntOrNull(16) ?: return emptySet()
        if (base !in listOf(0x00, 0x20, 0x40)) return emptySet()
        val bytes = normalize(response)
        val marker = "41" + basePid.uppercase().padStart(2, '0')
        val index = bytes.indexOf(marker)
        if (index < 0 || bytes.length < index + 12) return emptySet()
        val bitmap = bytes.substring(index + 4, index + 12).toLongOrNull(16) ?: return emptySet()
        return buildSet {
            for (bit in 0 until 32) {
                if ((bitmap and (1L shl (31 - bit))) != 0L) {
                    add((base + bit + 1).toString(16).uppercase().padStart(2, '0'))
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
        val requiredBytes = when (definition.formula) {
            "rpm", "maf", "voltage" -> 2
            "temperature", "speed", "load" -> 1
            else -> return null
        }
        if (data.length < requiredBytes * 2) return null
        val a = data.byteAt(0) ?: return null
        val b = if (requiredBytes == 2) data.byteAt(2) ?: return null else 0
        val value = when (definition.formula) {
            "rpm" -> (a * 256 + b) / 4.0
            "temperature" -> a - 40.0
            "speed" -> a.toDouble()
            "maf" -> (a * 256 + b) / 100.0
            "load" -> a * 100.0 / 255.0
            "voltage" -> (a * 256 + b) / 1000.0
            else -> return null
        }
        return ObdReading(pid, definition.name, value, definition.unit)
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
        val bytes = normalize(response)
        val marker = bytes.indexOf(service)
        if (marker < 0) return emptyList()
        val payload = bytes.substring(marker + 2)
        val result = mutableListOf<TroubleCode>()
        var index = 0
        while (index + 4 <= payload.length) {
            val a = payload.byteAt(index) ?: break
            val b = payload.byteAt(index + 2) ?: break
            if (a != 0 || b != 0) {
                result += TroubleCode(code = decodeDtc(a, b), mode = mode)
            }
            index += 4
        }
        return result
    }

    private fun normalize(value: String): String =
        value.uppercase().replace(Regex("[^0-9A-F]"), "")

    private fun String.byteAt(index: Int): Int? =
        if (index + 2 <= length) substring(index, index + 2).toIntOrNull(16) else null
}
