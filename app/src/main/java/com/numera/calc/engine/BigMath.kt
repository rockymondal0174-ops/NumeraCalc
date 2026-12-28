package com.numera.calc.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/**
 * Pure-Kotlin arbitrary-precision math functions (API 24+ compatible).
 * Uses 28 internal digits of working precision and rounds final outputs to 20 digits.
 * Includes hyperbolic functions (sinh/cosh/tanh/asinh/acosh/atanh) and strict 10^±99 bounds.
 */
object BigMath {
    val WORK_MC = MathContext(28, RoundingMode.HALF_UP)
    val RESULT_MC = MathContext(20, RoundingMode.HALF_UP)

    val PI = BigDecimal("3.14159265358979323846264338327950288")
    val TWO_PI = PI.multiply(BigDecimal(2), WORK_MC)
    val HALF_PI = PI.divide(BigDecimal(2), WORK_MC)
    val E = BigDecimal("2.71828182845904523536028747135266250")
    val LN2 = BigDecimal("0.69314718055994530941723212145817657")
    val LN10 = BigDecimal("2.30258509299404568401799145468436421")
    val EPSILON = BigDecimal("1E-24")

    val OVERFLOW_LIMIT = BigDecimal("1E100")
    val UNDERFLOW_LIMIT = BigDecimal("1E-99")

    fun checkRange(x: BigDecimal): BigDecimal {
        if (x.signum() == 0) return BigDecimal.ZERO
        val absX = x.abs()
        if (absX >= OVERFLOW_LIMIT) {
            throw ArithmeticException("Overflow Error (|x| ≥ 10^100)")
        }
        if (absX < UNDERFLOW_LIMIT) {
            return BigDecimal.ZERO
        }
        return x
    }

    fun sqrt(x: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        if (x.signum() < 0) throw ArithmeticException("Square root of negative number")
        if (x.signum() == 0) return BigDecimal.ZERO
        var guess = BigDecimal(kotlin.math.sqrt(x.toDouble().coerceAtLeast(Double.MIN_VALUE)), mc)
        if (guess.signum() == 0) guess = BigDecimal.ONE
        val two = BigDecimal(2)
        for (i in 0 until 45) {
            val next = guess.add(x.divide(guess, mc), mc).divide(two, mc)
            if (next.subtract(guess, mc).abs() <= EPSILON.multiply(next.abs().max(BigDecimal.ONE), mc)) {
                return next.round(mc)
            }
            guess = next
        }
        return guess.round(mc)
    }

    fun exp(x: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        if (x.signum() == 0) return BigDecimal.ONE
        if (x > BigDecimal("230.25851")) throw ArithmeticException("Overflow Error (|x| ≥ 10^100)")
        if (x < BigDecimal("-228")) return BigDecimal.ZERO
        val k = x.divide(LN2, 0, RoundingMode.HALF_UP).toInt()
        val r = x.subtract(LN2.multiply(BigDecimal(k), mc), mc)
        var sum = BigDecimal.ONE
        var term = BigDecimal.ONE
        for (n in 1..120) {
            term = term.multiply(r, mc).divide(BigDecimal(n), mc)
            sum = sum.add(term, mc)
            if (term.abs() < EPSILON) break
        }
        val twoPowK = powInt(BigDecimal(2), k, mc)
        return checkRange(sum.multiply(twoPowK, mc).round(mc))
    }

    fun ln(x: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        if (x.signum() <= 0) throw ArithmeticException("Logarithm of non-positive number")
        if (x.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ZERO
        var v = x
        var k = 0
        val upper = BigDecimal("1.5")
        val lower = BigDecimal("0.75")
        val two = BigDecimal(2)
        while (v > upper) { v = v.divide(two, mc); k++ }
        while (v < lower) { v = v.multiply(two, mc); k-- }
        val y = v.subtract(BigDecimal.ONE, mc).divide(v.add(BigDecimal.ONE, mc), mc)
        val y2 = y.multiply(y, mc)
        var term = y
        var sum = y
        for (n in 1..150) {
            term = term.multiply(y2, mc)
            val addend = term.divide(BigDecimal(2 * n + 1), mc)
            sum = sum.add(addend, mc)
            if (addend.abs() < EPSILON) break
        }
        return sum.multiply(two, mc).add(LN2.multiply(BigDecimal(k), mc), mc).round(mc)
    }

    fun log10(x: BigDecimal, mc: MathContext = WORK_MC): BigDecimal =
        ln(x, mc).divide(LN10, mc).round(mc)

    fun powInt(base: BigDecimal, exp: Int, mc: MathContext = WORK_MC): BigDecimal {
        if (exp == 0) return BigDecimal.ONE
        if (exp < 0) return try { checkRange(BigDecimal.ONE.divide(powInt(base, -exp, mc), mc)) } catch (_: ArithmeticException) { if (base.abs() >= BigDecimal.ONE) BigDecimal.ZERO else throw ArithmeticException("Overflow Error") }
        var result = BigDecimal.ONE
        var b = base
        var e = exp
        while (e > 0) {
            if ((e and 1) == 1) {
                result = result.multiply(b, mc)
                if (result.abs() >= OVERFLOW_LIMIT) throw ArithmeticException("Overflow Error (|x| ≥ 10^100)")
            }
            e = e shr 1
            if (e > 0) {
                b = b.multiply(b, mc)
                if (b.abs() >= OVERFLOW_LIMIT) throw ArithmeticException("Overflow Error (|x| ≥ 10^100)")
            }
        }
        return checkRange(result.round(mc))
    }

    fun pow(base: BigDecimal, exp: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        if (exp.signum() == 0) return BigDecimal.ONE // 0^0 = 1 convention
        if (base.signum() == 0) {
            if (exp.signum() < 0) throw ArithmeticException("Division by zero")
            return BigDecimal.ZERO
        }
        val strippedExp = exp.stripTrailingZeros()
        if (strippedExp.scale() <= 0 && strippedExp.abs() <= BigDecimal(10000)) {
            return powInt(base, strippedExp.intValueExact(), mc)
        }
        if (base.signum() < 0) {
            val recip = BigDecimal.ONE.divide(exp, MathContext(12, RoundingMode.HALF_UP))
            val roundedRecip = recip.setScale(0, RoundingMode.HALF_UP)
            if (recip.subtract(roundedRecip).abs() < BigDecimal("1E-10")) {
                val n = roundedRecip.toInt()
                if (n % 2 != 0) {
                    return checkRange(exp(exp.multiply(ln(base.abs(), mc), mc), mc).negate().round(mc))
                }
            }
            throw ArithmeticException("Non-real power result")
        }
        return checkRange(exp(exp.multiply(ln(base, mc), mc), mc).round(mc))
    }

    private fun reduceRadians(x: BigDecimal, mc: MathContext): BigDecimal {
        val k = x.divide(TWO_PI, 0, RoundingMode.HALF_UP)
        var r = x.subtract(k.multiply(TWO_PI, mc), mc)
        if (r > PI) r = r.subtract(TWO_PI, mc)
        if (r < PI.negate()) r = r.add(TWO_PI, mc)
        return r
    }

    fun sin(rad: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        var r = reduceRadians(rad, mc)
        var sign = 1
        if (r.signum() < 0) { r = r.negate(); sign = -1 }
        if (r > HALF_PI) r = PI.subtract(r, mc)
        val r2 = r.multiply(r, mc)
        var term = r
        var sum = r
        for (n in 1..60) {
            val denom = BigDecimal((2 * n) * (2 * n + 1))
            term = term.multiply(r2, mc).divide(denom, mc).negate()
            sum = sum.add(term, mc)
            if (term.abs() < EPSILON) break
        }
        val result = if (sign < 0) sum.negate() else sum
        return if (result.abs() < BigDecimal("1E-20")) BigDecimal.ZERO else result.round(mc)
    }

    fun cos(rad: BigDecimal, mc: MathContext = WORK_MC): BigDecimal =
        sin(HALF_PI.subtract(rad, mc), mc)

    fun tan(rad: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        val c = cos(rad, mc)
        if (c.abs() < BigDecimal("1E-18")) throw ArithmeticException("Undefined tangent")
        return sin(rad, mc).divide(c, mc).round(mc)
    }

    fun atan(x: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        if (x.signum() == 0) return BigDecimal.ZERO
        var sign = 1
        var v = x
        if (v.signum() < 0) { v = v.negate(); sign = -1 }
        var inverted = false
        if (v > BigDecimal.ONE) { v = BigDecimal.ONE.divide(v, mc); inverted = true }
        var u = v
        repeat(3) {
            val denom = BigDecimal.ONE.add(sqrt(BigDecimal.ONE.add(u.multiply(u, mc), mc), mc), mc)
            u = u.divide(denom, mc)
        }
        val u2 = u.multiply(u, mc)
        var term = u
        var sum = u
        for (n in 1..80) {
            term = term.multiply(u2, mc).negate()
            val addend = term.divide(BigDecimal(2 * n + 1), mc)
            sum = sum.add(addend, mc)
            if (addend.abs() < EPSILON) break
        }
        var res = sum.multiply(BigDecimal(8), mc)
        if (inverted) res = HALF_PI.subtract(res, mc)
        return (if (sign < 0) res.negate() else res).round(mc)
    }

    fun asin(x: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        if (x.abs() > BigDecimal.ONE) throw ArithmeticException("Domain error in arcsin")
        if (x.compareTo(BigDecimal.ONE) == 0) return HALF_PI
        if (x.compareTo(BigDecimal.ONE.negate()) == 0) return HALF_PI.negate()
        val denom = sqrt(BigDecimal.ONE.subtract(x.multiply(x, mc), mc), mc)
        return atan(x.divide(denom, mc), mc)
    }

    fun acos(x: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        if (x.abs() > BigDecimal.ONE) throw ArithmeticException("Domain error in arccos")
        return HALF_PI.subtract(asin(x, mc), mc).round(mc)
    }

    // Hyperbolic functions
    fun sinh(x: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        val ep = exp(x, mc)
        val em = exp(x.negate(), mc)
        return checkRange(ep.subtract(em, mc).divide(BigDecimal(2), mc).round(mc))
    }

    fun cosh(x: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        val ep = exp(x, mc)
        val em = exp(x.negate(), mc)
        return checkRange(ep.add(em, mc).divide(BigDecimal(2), mc).round(mc))
    }

    fun tanh(x: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        if (x > BigDecimal(35)) return BigDecimal.ONE
        if (x < BigDecimal(-35)) return BigDecimal.ONE.negate()
        val e2x = exp(x.multiply(BigDecimal(2), mc), mc)
        return e2x.subtract(BigDecimal.ONE, mc).divide(e2x.add(BigDecimal.ONE, mc), mc).round(mc)
    }

    fun asinh(x: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        val root = sqrt(x.multiply(x, mc).add(BigDecimal.ONE, mc), mc)
        return ln(x.add(root, mc), mc)
    }

    fun acosh(x: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        if (x < BigDecimal.ONE) throw ArithmeticException("Domain error in acosh (x < 1)")
        val root = sqrt(x.multiply(x, mc).subtract(BigDecimal.ONE, mc), mc)
        return ln(x.add(root, mc), mc)
    }

    fun atanh(x: BigDecimal, mc: MathContext = WORK_MC): BigDecimal {
        if (x.abs() >= BigDecimal.ONE) throw ArithmeticException("Domain error in atanh (|x| ≥ 1)")
        val ratio = BigDecimal.ONE.add(x, mc).divide(BigDecimal.ONE.subtract(x, mc), mc)
        return ln(ratio, mc).divide(BigDecimal(2), mc).round(mc)
    }

    fun factorial(n: Int): BigInteger {
        if (n < 0) throw ArithmeticException("Factorial of negative integer")
        if (n > 69) throw ArithmeticException("Overflow Error (n! ≥ 10^100 for n ≥ 70)")
        var res = BigInteger.ONE
        for (i in 2..n) res = res.multiply(BigInteger.valueOf(i.toLong()))
        return res
    }
}
