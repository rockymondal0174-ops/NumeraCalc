package com.numera.calc.engine

enum class NumberBase(val radix: Int, val label: String, val prefix: String) {
    DEC(10, "DEC", ""),
    HEX(16, "HEX", "0x"),
    BIN(2, "BIN", "0b"),
    OCT(8, "OCT", "0o")
}

/**
 * 32-bit signed two's-complement integer arithmetic & bitwise logic evaluator.
 * Supports DEC, HEX, BIN, OCT and operators: +, -, *, /, AND, OR, XOR, XNOR, NOT, Neg.
 */
object BaseNEngine {

    fun formatValue(value: Int, base: NumberBase): String = when (base) {
        NumberBase.DEC -> value.toString()
        NumberBase.HEX -> Integer.toHexString(value).uppercase()
        NumberBase.OCT -> Integer.toOctalString(value)
        NumberBase.BIN -> {
            val raw = Integer.toBinaryString(value)
            val paddedLen = ((raw.length + 3) / 4) * 4
            raw.padStart(paddedLen, '0').chunked(4).joinToString(" ")
        }
    }

    fun isDigitValidForBase(symbol: String, base: NumberBase): Boolean {
        if (symbol.length != 1) return true
        val ch = symbol[0].uppercaseChar()
        val digitVal = when (ch) {
            in '0'..'9' -> ch - '0'
            in 'A'..'F' -> 10 + (ch - 'A')
            else -> return true
        }
        return digitVal < base.radix
    }

    fun evaluate(expression: String, base: NumberBase): Int {
        val tokens = tokenize(expression, base)
        if (tokens.isEmpty()) return 0
        val parser = Parser(tokens)
        val result = parser.parseOr()
        if (!parser.eof()) throw IllegalArgumentException("Syntax Error")
        return result
    }

    private sealed class Tok {
        data class Num(val v: Int) : Tok()
        data class Op(val s: String) : Tok()
        data object LParen : Tok()
        data object RParen : Tok()
    }

    private fun tokenize(input: String, base: NumberBase): List<Tok> {
        val s = input.replace("−", "-").replace("×", "*").replace("÷", "/")
        val tokens = mutableListOf<Tok>()
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            when {
                ch.isWhitespace() -> i++
                ch == '(' -> { tokens.add(Tok.LParen); i++ }
                ch == ')' -> { tokens.add(Tok.RParen); i++ }
                ch in "+-*/" -> { tokens.add(Tok.Op(ch.toString())); i++ }
                else -> {
                    // Check multi-letter bitwise keywords first
                    val rem = s.substring(i)
                    val keyword = listOf("XNOR", "AND", "XOR", "NOT", "NEG", "OR")
                        .firstOrNull { kw ->
                            rem.startsWith(kw, ignoreCase = true) &&
                                (i + kw.length == s.length || !s[i + kw.length].isLetterOrDigit() ||
                                    kw.equals("NOT", true) || kw.equals("NEG", true))
                        }
                    if (keyword != null) {
                        tokens.add(Tok.Op(keyword.uppercase()))
                        i += keyword.length
                    } else {
                        val start = i
                        while (i < s.length && (s[i].isDigit() || s[i].uppercaseChar() in 'A'..'F')) i++
                        if (i == start) throw IllegalArgumentException("Invalid character '${s[i]}'")
                        val lit = s.substring(start, i).uppercase()
                        tokens.add(Tok.Num(parseUnsignedOrSigned32(lit, base)))
                    }
                }
            }
        }
        return tokens
    }

    private fun parseUnsignedOrSigned32(literal: String, base: NumberBase): Int {
        return try {
            if (base == NumberBase.DEC) {
                val parsed = literal.toLong(10)
                if (parsed < Int.MIN_VALUE || parsed > Int.MAX_VALUE) {
                    throw ArithmeticException("32-bit signed range overflow")
                }
                parsed.toInt()
            } else {
                // Parse up to 32-bit unsigned bit pattern into signed 32-bit Int (two's complement)
                val unsigned = java.lang.Long.parseLong(literal, base.radix)
                if (unsigned < 0 || unsigned > 0xFFFFFFFFL) {
                    throw ArithmeticException("Exceeds 32-bit width")
                }
                unsigned.toInt()
            }
        } catch (e: NumberFormatException) {
            throw IllegalArgumentException("Invalid ${base.label} literal: $literal")
        }
    }

    // Precedence (low to high): OR -> XOR/XNOR -> AND -> +/- -> */ -> Unary (NOT, NEG, -)
    private class Parser(private val tokens: List<Tok>) {
        private var pos = 0
        fun eof() = pos >= tokens.size
        private fun peek() = tokens.getOrNull(pos)
        private fun consume() = tokens[pos++]

        fun parseOr(): Int {
            var left = parseXor()
            while (peek() == Tok.Op("OR")) {
                consume()
                left = left or parseXor()
            }
            return left
        }

        private fun parseXor(): Int {
            var left = parseAnd()
            while (true) {
                when (peek()) {
                    Tok.Op("XOR") -> { consume(); left = left xor parseAnd() }
                    Tok.Op("XNOR") -> { consume(); left = (left xor parseAnd()).inv() }
                    else -> break
                }
            }
            return left
        }

        private fun parseAnd(): Int {
            var left = parseAddSub()
            while (peek() == Tok.Op("AND")) {
                consume()
                left = left and parseAddSub()
            }
            return left
        }

        private fun parseAddSub(): Int {
            var left = parseMulDiv()
            while (true) {
                when (peek()) {
                    Tok.Op("+") -> { consume(); left += parseMulDiv() }
                    Tok.Op("-") -> { consume(); left -= parseMulDiv() }
                    else -> break
                }
            }
            return left
        }

        private fun parseMulDiv(): Int {
            var left = parseUnary()
            while (true) {
                when (peek()) {
                    Tok.Op("*") -> { consume(); left *= parseUnary() }
                    Tok.Op("/") -> {
                        consume()
                        val right = parseUnary()
                        if (right == 0) throw ArithmeticException("Division by zero")
                        left /= right
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseUnary(): Int {
            return when (peek()) {
                Tok.Op("NOT") -> { consume(); parseUnary().inv() }
                Tok.Op("NEG"), Tok.Op("-") -> { consume(); -parseUnary() }
                Tok.Op("+") -> { consume(); parseUnary() }
                else -> parsePrimary()
            }
        }

        private fun parsePrimary(): Int {
            return when (val cur = peek()) {
                is Tok.Num -> { consume(); cur.v }
                Tok.LParen -> {
                    consume()
                    val v = parseOr()
                    if (peek() == Tok.RParen) consume()
                    v
                }
                else -> throw IllegalArgumentException("Syntax Error")
            }
        }
    }
}
