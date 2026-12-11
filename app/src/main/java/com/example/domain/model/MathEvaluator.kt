package com.example.domain.model

import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure Kotlin recursive-descent math evaluator for instant native calculations
 * in the AI Calculator tool (no network round-trip required for expressions).
 */
object MathEvaluator {

    data class EvalResult(
        val numericValue: Double,
        val formatted: String
    )

    fun evaluateOrNull(rawExpression: String): EvalResult? {
        val cleaned = rawExpression
            .trim()
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", "")
        if (cleaned.isEmpty()) return null
        // Reject natural-language sentences so Gemini handles word problems.
        val allowedPattern = Regex("^[0-9a-zA-Z.+\\-*/^%()\\s]+$")
        if (!allowedPattern.matches(cleaned)) return null

        return try {
            val parser = Parser(cleaned)
            val value = parser.parse()
            if (value.isNaN() || value.isInfinite()) null
            else EvalResult(value, formatNumber(value))
        } catch (_: Exception) {
            null
        }
    }

    private fun formatNumber(value: Double): String {
        val roundedLong = value.toLong()
        return if (value == roundedLong.toDouble() && kotlin.math.abs(value) < 1e15) {
            roundedLong.toString()
        } else {
            String.format(java.util.Locale.US, "%.6f", value)
                .trimEnd('0')
                .trimEnd('.')
        }
    }

    private class Parser(private val str: String) {
        private var pos = -1
        private var ch = 0

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < str.length) throw IllegalArgumentException("Unexpected: ${ch.toChar()}")
            return x
        }

        private fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code || ch == '\t'.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> {
                        val divisor = parseFactor()
                        if (divisor == 0.0) throw ArithmeticException("Division by zero")
                        x /= divisor
                    }
                    eat('%'.code) -> x %= parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = str.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) {
                while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                val ident = str.substring(startPos, pos).lowercase()
                x = when (ident) {
                    "pi" -> Math.PI
                    "e" -> Math.E
                    else -> {
                        val arg = parseFactor()
                        when (ident) {
                            "sqrt" -> sqrt(arg)
                            "sin" -> sin(Math.toRadians(arg))
                            "cos" -> cos(Math.toRadians(arg))
                            "tan" -> tan(Math.toRadians(arg))
                            "log" -> log10(arg)
                            "ln" -> ln(arg)
                            "abs" -> kotlin.math.abs(arg)
                            else -> throw IllegalArgumentException("Unknown function: $ident")
                        }
                    }
                }
            } else {
                throw IllegalArgumentException("Unexpected: ${ch.toChar()}")
            }

            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }
            return x
        }
    }
}
