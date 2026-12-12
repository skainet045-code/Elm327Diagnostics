package com.example.elmdiag.domain

/** Safe extended-PID decoder. Supports byte variables and a bounded arithmetic/bitwise formula language. */
object CustomPidEngine {
    fun decode(definition: CustomPidDefinition, response: String): Double? {
        if (definition.validate() != null) return null
        // Reject adapter status text/noise instead of silently harvesting its A–F letters as data.
        val normalized = response.uppercase().filterNot(Char::isWhitespace).removeSuffix(">")
        if (normalized.isEmpty() || normalized.length > 4096) return null
        if (normalized.any { it !in "0123456789ABCDEF" }) return null
        val hex = normalized
        if (hex.length % 2 != 0) return null
        val start = hex.indexOf(definition.responsePrefix.uppercase())
        if (start < 0) return null
        val payload = hex.substring(start + definition.responsePrefix.length)
        if (payload.isEmpty() || payload.length % 2 != 0) return null
        val bytes = payload.chunked(2).map { it.toIntOrNull(16) ?: return null }
        val variables = buildMap<String, Double> {
            bytes.forEachIndexed { index, value -> put(byteName(index), value.toDouble()) }
        }
        return runCatching { FormulaParser(definition.formula, variables).parse() }
            .getOrNull()?.takeIf { it.isFinite() }
    }

    private fun byteName(index: Int): String {
        var n = index
        var result = ""
        do {
            result = ('A' + (n % 26)) + result
            n = n / 26 - 1
        } while (n >= 0)
        return result
    }

    private class FormulaParser(private val source: String, private val vars: Map<String, Double>) {
        private var pos = 0
        fun parse(): Double {
            require(source.length <= 160) { "Formula too long" }
            val value = comparison()
            whitespace()
            require(pos == source.length) { "Unexpected formula token" }
            return value
        }
        private fun comparison(): Double {
            val left = bitXor()
            whitespace()
            val op = when {
                take(">=") -> ">="
                take("<=") -> "<="
                take("!=") -> "!="
                take("==") -> "=="
                take("=") -> "=="
                take(">") -> ">"
                take("<") -> "<"
                else -> return left
            }
            val right = bitXor()
            return if (when (op) {
                ">" -> left > right
                "<" -> left < right
                ">=" -> left >= right
                "<=" -> left <= right
                "!=" -> left != right
                else -> left == right
            }) 1.0 else 0.0
        }
        private fun bitOr(): Double {
            var value = bitXor()
            while (true) { whitespace(); if (take("|")) value = (integer(value) or integer(bitXor())).toDouble() else return value }
        }
        private fun bitXor(): Double {
            var value = bitAnd()
            while (true) { whitespace(); if (take("@^") || take("^")) value = (integer(value) xor integer(bitAnd())).toDouble() else return value }
        }
        private fun bitAnd(): Double {
            var value = shift()
            while (true) { whitespace(); if (take("@&") || take("&")) value = (integer(value) and integer(shift())).toDouble() else return value }
        }
        private fun shift(): Double {
            var value = expression()
            while (true) { whitespace(); value = when { take("@<<") || take("<<") -> (integer(value) shl shiftAmount(expression())).toDouble(); take("@>>") || take(">>") -> (integer(value) ushr shiftAmount(expression())).toDouble(); else -> return value } }
        }
        private fun expression(): Double {
            var value = term()
            while (true) {
                whitespace()
                value = when {
                    take("+") -> value + term()
                    take("-") -> value - term()
                    else -> return value
                }
            }
        }
        private fun term(): Double {
            var value = factor()
            while (true) {
                whitespace()
                value = when {
                    take("*") -> value * factor()
                    take("/") -> { val divisor = factor(); require(divisor != 0.0); value / divisor }
                    else -> return value
                }
            }
        }
        private fun factor(): Double {
            whitespace()
            if (take("+")) return factor()
            if (take("-")) return -factor()
            if (take("@~") || take("~")) return integer(factor()).inv().toDouble()
            if (take("(")) {
                val value = comparison()
                whitespace()
                require(take(")")) { "Missing closing parenthesis" }
                return value
            }
            val start = pos
            if (peek()?.isLetter() == true) {
                while (peek()?.isLetterOrDigit() == true) pos++
                val name = source.substring(start, pos)
                whitespace()
                if (take("(")) {
                    val args = mutableListOf<Double>()
                    whitespace()
                    if (!take(")")) {
                        do { args += comparison(); whitespace() } while (take(",") || take(";"))
                        require(take(")")) { "Missing function closing parenthesis" }
                    }
                    return function(name, args)
                }
                return vars[name] ?: error("Unknown byte variable: $name")
            }
            while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
            require(pos > start) { "Expected number or byte variable" }
            return source.substring(start, pos).toDouble()
        }
        private fun function(rawName: String, a: List<Double>): Double {
            fun count(n: Int) = require(a.size == n) { "Invalid function argument count" }
            return when (rawName.uppercase()) {
                "GETBIT" -> { count(2); ((integer(a[0]) ushr shiftAmount(a[1])) and 1).toDouble() }
                "BIT" -> { count(2); ((integer(a[0]) ushr bitIndex(a[1])) and 1).toDouble() }
                "SIGNED" -> { count(1); val v = integer(a[0]) and 0xFF; if (v >= 128) (v - 256).toDouble() else v.toDouble() }
                "SHORTSIGNED", "SIGNED16" -> { count(2); val v = ((integer(a[0]) and 255) shl 8) or (integer(a[1]) and 255); if (v >= 32768) (v - 65536).toDouble() else v.toDouble() }
                "AND" -> { count(2); (integer(a[0]) and integer(a[1])).toDouble() }
                "SHR" -> { count(2); (integer(a[0]) ushr shiftAmount(a[1])).toDouble() }
                "SHL" -> { count(2); (integer(a[0]) shl shiftAmount(a[1])).toDouble() }
                "MAX" -> { count(2); maxOf(a[0], a[1]) }
                "MIN" -> { count(2); minOf(a[0], a[1]) }
                "ABS" -> { count(1); kotlin.math.abs(a[0]) }
                "IF" -> { count(3); if (a[0] == 1.0) a[1] else a[2] }
                "FLOAT32" -> {
                    count(4)
                    val bits = a.fold(0L) { acc, v -> (acc shl 8) or (integer(v).toLong() and 255L) }.toInt()
                    java.lang.Float.intBitsToFloat(bits).toDouble()
                }
                "FLOAT64" -> {
                    count(8)
                    val bits = a.fold(0L) { acc, v -> (acc shl 8) or (integer(v).toLong() and 255L) }
                    Double.fromBits(bits)
                }
                else -> error("Unsupported function: $rawName")
            }
        }
        private fun integer(value: Double): Int {
            require(value.isFinite() && value % 1.0 == 0.0 && value in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble())
            return value.toInt()
        }
        private fun bitIndex(value: Double): Int = integer(value).also { require(it in 0..7) }
        private fun shiftAmount(value: Double): Int = integer(value).also { require(it in 0..31) }
        private fun whitespace() { while (peek()?.isWhitespace() == true) pos++ }
        private fun peek(): Char? = source.getOrNull(pos)
        private fun take(token: String): Boolean {
            if (!source.startsWith(token, pos)) return false
            pos += token.length
            return true
        }
    }
}
