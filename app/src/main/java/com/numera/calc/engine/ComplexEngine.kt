package com.numera.calc.engine

import com.numera.calc.model.AngleUnit
import com.numera.calc.model.CalcSettings
import com.numera.calc.model.ComplexResultMode
import kotlin.math.*

data class ComplexNumber(val re: Double, val im: Double) {
    val modulus: Double get() = hypot(re, im)
    val argumentRad: Double get() = atan2(im, re)

    fun argument(unit: AngleUnit): Double = when (unit) {
        AngleUnit.RAD -> argumentRad
        AngleUnit.DEG -> Math.toDegrees(argumentRad)
        AngleUnit.GRAD -> argumentRad * 200.0 / PI
    }

    fun conjugate(): ComplexNumber = ComplexNumber(re, -im)
    fun isReal(tol: Double = 1e-10): Boolean = abs(im) < tol

    operator fun plus(o: ComplexNumber) = ComplexNumber(re + o.re, im + o.im)
    operator fun minus(o: ComplexNumber) = ComplexNumber(re - o.re, im - o.im)
    operator fun unaryMinus() = ComplexNumber(-re, -im)
    operator fun times(o: ComplexNumber) = ComplexNumber(re * o.re - im * o.im, re * o.im + im * o.re)
    operator fun div(o: ComplexNumber): ComplexNumber {
        val d = o.re * o.re + o.im * o.im
        if (d == 0.0) throw ArithmeticException("Division by zero")
        return ComplexNumber((re * o.re + im * o.im) / d, (im * o.re - re * o.im) / d)
    }

    fun pow(exp: ComplexNumber): ComplexNumber {
        if (re == 0.0 && im == 0.0) {
            if (exp.re == 0.0 && exp.im == 0.0) return ONE
            if (exp.re > 0.0 && exp.im == 0.0) return ZERO
            throw ArithmeticException("Undefined 0^z")
        }
        val r = modulus
        val theta = argumentRad
        val lnR = ln(r)
        // exp((a+bi)*(lnR + i*theta)) = exp((a*lnR - b*theta) + i*(b*lnR + a*theta))
        val realPart = exp.re * lnR - exp.im * theta
        val imagPart = exp.im * lnR + exp.re * theta
        val mag = exp(realPart)
        return ComplexNumber(mag * cos(imagPart), mag * sin(imagPart))
    }

    fun sqrt(): ComplexNumber {
        val r = modulus
        val u = sqrt(max(0.0, (r + re) / 2.0))
        val v = sqrt(max(0.0, (r - re) / 2.0)) * if (im < 0) -1.0 else 1.0
        return ComplexNumber(u, v)
    }

    fun lnComplex(): ComplexNumber {
        if (re == 0.0 && im == 0.0) throw ArithmeticException("ln(0) undefined")
        return ComplexNumber(ln(modulus), argumentRad)
    }

    fun sin(): ComplexNumber = ComplexNumber(sin(re) * cosh(im), cos(re) * sinh(im))
    fun cos(): ComplexNumber = ComplexNumber(cos(re) * cosh(im), -sin(re) * sinh(im))
    fun tan(): ComplexNumber = sin() / cos()

    companion object {
        val ZERO = ComplexNumber(0.0, 0.0)
        val ONE = ComplexNumber(1.0, 0.0)
        val I = ComplexNumber(0.0, 1.0)

        fun fromPolar(r: Double, angle: Double, unit: AngleUnit): ComplexNumber {
            val rad = when (unit) {
                AngleUnit.RAD -> angle
                AngleUnit.DEG -> Math.toRadians(angle)
                AngleUnit.GRAD -> angle * PI / 200.0
            }
            return ComplexNumber(r * cos(rad), r * sin(rad))
        }
    }
}

object ComplexEngine {

    fun format(z: ComplexNumber, mode: ComplexResultMode, settings: CalcSettings): String {
        val re = if (abs(z.re) < 1e-11) 0.0 else z.re
        val im = if (abs(z.im) < 1e-11) 0.0 else z.im
        return when (mode) {
            ComplexResultMode.RECTANGULAR -> {
                if (im == 0.0) return FormatEngine.formatDouble(re, settings)
                val imAbs = abs(im)
                val imStr = if (abs(imAbs - 1.0) < 1e-11) "i" else "${FormatEngine.formatDouble(imAbs, settings)}i"
                if (re == 0.0) {
                    if (im < 0) "-$imStr" else imStr
                } else {
                    val sign = if (im < 0) " − " else " + "
                    "${FormatEngine.formatDouble(re, settings)}$sign$imStr"
                }
            }
            ComplexResultMode.POLAR -> {
                val r = hypot(re, im)
                val ang = if (r == 0.0) 0.0 else ComplexNumber(re, im).argument(settings.angleUnit)
                val unitSuffix = when (settings.angleUnit) {
                    AngleUnit.DEG -> "°"
                    AngleUnit.RAD -> " rad"
                    AngleUnit.GRAD -> " g"
                }
                "${FormatEngine.formatDouble(r, settings)}∠${FormatEngine.formatDouble(ang, settings)}$unitSuffix"
            }
        }
    }

    /**
     * Parses and evaluates complex expressions supporting rectangular (3+4i),
     * polar (5∠53.13), functions: abs/mod, arg, conj, re, im, sqrt, sin, cos, tan, ln.
     */
    fun evaluate(expression: String, angleUnit: AngleUnit, ans: ComplexNumber = ComplexNumber.ZERO): ComplexNumber {
        val cleaned = expression
            .replace(" ", "")
            .replace("−", "-")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("π", "pi")
        if (cleaned.isEmpty()) throw IllegalArgumentException("Empty expression")
        val parser = Parser(cleaned, angleUnit, ans)
        val res = parser.parseAddSub()
        if (!parser.eof()) throw IllegalArgumentException("Syntax error near '${parser.peek()}'")
        return res
    }

    private class Parser(
        private val s: String,
        private val angleUnit: AngleUnit,
        private val ans: ComplexNumber
    ) {
        private var pos = 0
        fun eof(): Boolean = pos >= s.length
        fun peek(): Char? = s.getOrNull(pos)

        fun parseAddSub(): ComplexNumber {
            var left = parseMulDiv()
            while (pos < s.length && (s[pos] == '+' || s[pos] == '-')) {
                val op = s[pos++]
                val right = parseMulDiv()
                left = if (op == '+') left + right else left - right
            }
            return left
        }

        private fun parseMulDiv(): ComplexNumber {
            var left = parseUnary()
            while (pos < s.length) {
                when {
                    s[pos] == '*' -> { pos++; left *= parseUnary() }
                    s[pos] == '/' -> { pos++; left /= parseUnary() }
                    // Implicit multiplication: e.g. 2i, 3(1+i), (1+i)(2-i)
                    s[pos] == '(' || s[pos] == 'i' || s[pos].isLetter() -> {
                        left *= parseUnary()
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseUnary(): ComplexNumber {
            if (pos < s.length && s[pos] == '+') { pos++; return parseUnary() }
            if (pos < s.length && s[pos] == '-') { pos++; return -parseUnary() }
            return parsePolarAndPower()
        }

        private fun parsePolarAndPower(): ComplexNumber {
            var base = parsePrimary()
            if (pos < s.length && s[pos] == '∠') {
                pos++
                val angle = parseUnary()
                if (!base.isReal() || !angle.isReal()) {
                    throw IllegalArgumentException("Polar form r∠θ requires real r and θ")
                }
                base = ComplexNumber.fromPolar(base.re, angle.re, angleUnit)
            }
            if (pos < s.length && s[pos] == '^') {
                pos++
                val exp = parseUnary()
                base = base.pow(exp)
            }
            return base
        }

        private fun parsePrimary(): ComplexNumber {
            if (eof()) throw IllegalArgumentException("Unexpected end of expression")
            val ch = s[pos]
            if (ch == '(') {
                pos++
                val inner = parseAddSub()
                if (pos < s.length && s[pos] == ')') pos++
                return inner
            }
            if (ch.isDigit() || ch == '.') {
                val start = pos
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                val num = s.substring(start, pos).toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid number")
                return ComplexNumber(num, 0.0)
            }
            if (ch.isLetter()) {
                val start = pos
                while (pos < s.length && s[pos].isLetter()) pos++
                val ident = s.substring(start, pos)
                return when (ident.lowercase()) {
                    "i" -> ComplexNumber.I
                    "pi" -> ComplexNumber(PI, 0.0)
                    "e" -> ComplexNumber(E, 0.0)
                    "ans" -> ans
                    "abs", "mod", "arg", "conj", "re", "im", "sqrt", "sin", "cos", "tan", "ln" -> {
                        val arg = if (pos < s.length && s[pos] == '(') {
                            pos++
                            val v = parseAddSub()
                            if (pos < s.length && s[pos] == ')') pos++
                            v
                        } else parseUnary()
                        applyFunc(ident.lowercase(), arg)
                    }
                    else -> throw IllegalArgumentException("Unknown token: $ident")
                }
            }
            throw IllegalArgumentException("Unexpected character: $ch")
        }

        private fun applyFunc(fn: String, z: ComplexNumber): ComplexNumber = when (fn) {
            "abs", "mod" -> ComplexNumber(z.modulus, 0.0)
            "arg" -> ComplexNumber(z.argument(angleUnit), 0.0)
            "conj" -> z.conjugate()
            "re" -> ComplexNumber(z.re, 0.0)
            "im" -> ComplexNumber(z.im, 0.0)
            "sqrt" -> z.sqrt()
            "ln" -> z.lnComplex()
            "sin" -> z.sin()
            "cos" -> z.cos()
            "tan" -> z.tan()
            else -> throw IllegalArgumentException("Unknown function: $fn")
        }
    }
}
