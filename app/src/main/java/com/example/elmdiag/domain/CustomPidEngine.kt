package com.example.elmdiag.domain

/**
 * Safe extended-PID decoder. Supports byte variables A..Z, AA..AZ, ... and
 * arithmetic (+ - * /, parentheses). No eval, reflection, functions or code execution.
 */
object CustomPidEngine {
    fun decode(definition: CustomPidDefinition, response: String): Double? {
        if (definition.validate() != null) return null
        val hex = response.uppercase().filter { it in "0123456789ABCDEF" }
        if (hex.length % 2 != 0) return null
        val marker = definition.responsePrefix.uppercase()
        val start = hex.indexOf(marker)
        if (start < 0) return null
        val payload = hex.substring(start + marker.length)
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
            val value = expression()
            whitespace()
            require(pos == source.length) { "Unexpected formula token" }
            return value
        }
        private fun expression(): Double {
            var value = term()
            while (true) {
                whitespace()
                value = when (peek()) {
                    '+' -> { pos++; value + term() }
                    '-' -> { pos++; value - term() }
                    else -> return value
                }
            }
        }
        private fun term(): Double {
            var value = factor()
            while (true) {
                whitespace()
                value = when (peek()) {
                    '*' -> { pos++; value * factor() }
                    '/' -> {
                        pos++
                        val divisor = factor()
                        require(divisor != 0.0) { "Division by zero" }
                        value / divisor
                    }
                    else -> return value
                }
            }
        }
        private fun factor(): Double {
            whitespace()
            if (peek() == '+') { pos++; return factor() }
            if (peek() == '-') { pos++; return -factor() }
            if (peek() == '(') {
                pos++
                val value = expression()
                whitespace()
                require(peek() == ')') { "Missing closing parenthesis" }
                pos++
                return value
            }
            val start = pos
            if (peek()?.isLetter() == true) {
                while (peek()?.isLetter() == true) pos++
                val name = source.substring(start, pos).uppercase()
                return vars[name] ?: error("Unknown byte variable")
            }
            while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
            require(pos > start) { "Expected number or byte variable" }
            return source.substring(start, pos).toDouble()
        }
        private fun whitespace() { while (peek()?.isWhitespace() == true) pos++ }
        private fun peek(): Char? = source.getOrNull(pos)
    }
}
