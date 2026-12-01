package com.math.solitaire.domain

/**
 * Evaluates the expressions printed on math cards:
 * + − × ÷, parentheses, ² ³ and √ (e.g. "6 × 2", "(3 + 4) × 2", "√144", "5²").
 * Returns null when the text is not a valid whole-number expression.
 */
object ExpressionEvaluator {

    fun evaluate(text: String): Int? = try {
        Parser(text).parse()
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: ArithmeticException) {
        null
    }

    private class Parser(src: String) {
        private val s = src.filterNot { it.isWhitespace() }
        private var i = 0

        fun parse(): Int {
            val v = expr()
            require(i == s.length) { "trailing input" }
            return Math.toIntExact(v)
        }

        private fun peek(): Char? = if (i < s.length) s[i] else null

        private fun expr(): Long {
            var v = term()
            while (true) {
                val c = peek()
                if (c == '+') { i++; v = Math.addExact(v, term()) }
                else if (c == '−' || c == '-') { i++; v = Math.subtractExact(v, term()) }
                else break
            }
            return v
        }

        private fun term(): Long {
            var v = factor()
            while (true) {
                val c = peek()
                if (c == '×' || c == 'x' || c == 'X' || c == '*') {
                    i++; v = Math.multiplyExact(v, factor())
                } else if (c == '÷' || c == '/') {
                    i++
                    val d = factor()
                    require(d != 0L && v % d == 0L) { "inexact division" }
                    v /= d
                } else break
            }
            return v
        }

        private fun factor(): Long {
            if (peek() == '√') {
                i++
                val r = factor()
                require(r >= 0)
                val q = Math.round(Math.sqrt(r.toDouble()))
                require(q * q == r) { "inexact root" }
                return q
            }
            var v = primary()
            while (true) {
                val c = peek()
                if (c == '²') { i++; v = Math.multiplyExact(v, v) }
                else if (c == '³') { i++; v = Math.multiplyExact(Math.multiplyExact(v, v), v) }
                else break
            }
            return v
        }

        private fun primary(): Long {
            if (peek() == '(') {
                i++
                val v = expr()
                require(peek() == ')') { "missing )" }
                i++
                return v
            }
            val start = i
            while (i < s.length && s[i].isDigit()) i++
            require(i > start) { "number expected" }
            return s.substring(start, i).toLong()
        }
    }
}
