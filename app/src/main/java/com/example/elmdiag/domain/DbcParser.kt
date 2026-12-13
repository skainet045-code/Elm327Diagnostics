package com.example.elmdiag.domain

enum class DbcByteOrder { LITTLE_ENDIAN, BIG_ENDIAN }

data class DbcSignalDefinition(
    val name: String, val startBit: Int, val bitLength: Int, val byteOrder: DbcByteOrder,
    val isSigned: Boolean, val factor: Double, val offset: Double, val minimum: Double?,
    val maximum: Double?, val unit: String, val receivers: List<String>, val multiplexor: String? = null
) {
    init {
        require(name.isNotBlank() && startBit >= 0 && bitLength in 1..64)
        require(factor.isFinite() && offset.isFinite())
    }

    /** Decodes a payload locally; no CAN I/O or ECU commands are performed. */
    fun decode(payload: ByteArray): Double? {
        if (payload.isEmpty()) return null
        val highestBit = if (byteOrder == DbcByteOrder.LITTLE_ENDIAN) {
            startBit.toLong() + bitLength - 1
        } else {
            val remainingInFirstByte = (startBit % 8) + 1
            val extraBits = (bitLength - remainingInFirstByte).coerceAtLeast(0)
            val endByte = (startBit / 8) + ((extraBits + 7) / 8)
            endByte.toLong() * 8 + 7
        }
        if (highestBit >= payload.size.toLong() * 8L) return null
        var raw = 0uL
        when (byteOrder) {
            DbcByteOrder.LITTLE_ENDIAN -> for (index in 0 until bitLength) {
                val position = startBit + index
                val bit = (payload[position / 8].toInt() ushr (position % 8)) and 1
                if (bit != 0) raw = raw or (1uL shl index)
            }
            DbcByteOrder.BIG_ENDIAN -> {
                var position = startBit
                for (index in 0 until bitLength) {
                    val bit = (payload[position / 8].toInt() ushr (position % 8)) and 1
                    raw = (raw shl 1) or bit.toULong()
                    position = if (position % 8 == 0) position + 15 else position - 1
                }
            }
        }
        val numericRaw = if (!isSigned) raw.toDouble() else if (bitLength == 64) {
            raw.toLong().toDouble()
        } else {
            val signBit = 1uL shl (bitLength - 1)
            val signedRaw = if ((raw and signBit) != 0uL) {
                (raw or (ULong.MAX_VALUE shl bitLength)).toLong()
            } else raw.toLong()
            signedRaw.toDouble()
        }
        return numericRaw * factor + offset
    }
}

data class DbcMessageDefinition(
    val id: Long, val name: String, val sizeBytes: Int, val transmitter: String,
    val signals: List<DbcSignalDefinition>
)
data class DbcParseResult(val messages: List<DbcMessageDefinition>, val warnings: List<String>)

/**
 * Parses the common Vector DBC BO_ / SG_ subset. Attributes and vendor extensions
 * are ignored; imported files are data only and never configure or control a vehicle.
 */
object DbcParser {
    private val messagePattern = Regex("""^\s*BO_\s+(\d+)\s+([A-Za-z_][A-Za-z0-9_]*)\s*:\s*(\d+)\s+([^\s]+)\s*$""")
    private val signalPattern = Regex(
        """^\s*SG_\s+([A-Za-z_][A-Za-z0-9_]*)(?:\s+(M|m\d+))?\s*:\s*(\d+)\|(\d+)@([01])([+-])\s*\(\s*([-+0-9.eE]+)\s*,\s*([-+0-9.eE]+)\s*\)\s*\[\s*([-+0-9.eE]+)\s*\|\s*([-+0-9.eE]+)\s*\]\s*"([^"]*)"\s*(.*)$"""
    )

    fun parse(source: String): DbcParseResult {
        val messages = mutableListOf<MutableMessage>()
        val warnings = mutableListOf<String>()
        source.lineSequence().forEachIndexed { index, line ->
            val number = index + 1
            when {
                line.trimStart().startsWith("BO_ ") -> {
                    val match = messagePattern.matchEntire(line)
                    if (match == null) warnings += "Строка $number: некорректное определение BO_."
                    else {
                        val id = match.groupValues[1].toLongOrNull()
                        val size = match.groupValues[3].toIntOrNull()
                        if (id == null || size == null || size !in 1..8) {
                            warnings += "Строка $number: CAN ID или длина кадра вне допустимого диапазона."
                        } else messages += MutableMessage(id, match.groupValues[2], size, match.groupValues[4])
                    }
                }
                line.trimStart().startsWith("SG_ ") -> {
                    val match = signalPattern.matchEntire(line)
                    val current = messages.lastOrNull()
                    if (current == null) warnings += "Строка $number: SG_ без предшествующего BO_."
                    else if (match == null) warnings += "Строка $number: формат SG_ не поддержан."
                    else {
                        val start = match.groupValues[3].toIntOrNull()
                        val length = match.groupValues[4].toIntOrNull()
                        val factor = match.groupValues[7].toDoubleOrNull()
                        val offset = match.groupValues[8].toDoubleOrNull()
                        val minimum = match.groupValues[9].toDoubleOrNull()
                        val maximum = match.groupValues[10].toDoubleOrNull()
                        val valid = start != null && length != null && length in 1..64 &&
                            factor != null && factor.isFinite() && offset != null && offset.isFinite() &&
                            minimum != null && minimum.isFinite() && maximum != null && maximum.isFinite() &&
                            minimum <= maximum && start >= 0 && start / 8 < current.sizeBytes
                        if (!valid) warnings += "Строка $number: недопустимые границы или коэффициенты SG_."
                        else {
                            val receivers = match.groupValues[12].trim().split(Regex("\\s+"))
                                .filter { it.isNotBlank() && it != "Vector__XXX" }
                            current.signals += DbcSignalDefinition(
                                name = match.groupValues[1], startBit = start!!, bitLength = length!!,
                                byteOrder = if (match.groupValues[5] == "1") DbcByteOrder.LITTLE_ENDIAN else DbcByteOrder.BIG_ENDIAN,
                                isSigned = match.groupValues[6] == "-", factor = factor!!, offset = offset!!,
                                minimum = minimum, maximum = maximum, unit = match.groupValues[11],
                                receivers = receivers, multiplexor = match.groupValues[2].takeIf { it.isNotBlank() }
                            )
                        }
                    }
                }
            }
        }
        return DbcParseResult(
            messages.map { DbcMessageDefinition(it.id, it.name, it.sizeBytes, it.transmitter, it.signals.toList()) },
            warnings
        )
    }

    private data class MutableMessage(
        val id: Long, val name: String, val sizeBytes: Int, val transmitter: String,
        val signals: MutableList<DbcSignalDefinition> = mutableListOf()
    )
}
