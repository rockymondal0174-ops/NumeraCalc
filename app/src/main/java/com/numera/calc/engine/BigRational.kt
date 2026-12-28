package com.numera.calc.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext

/**
 * Exact, auto-reduced arbitrary-precision fraction p / q with q > 0.
 */
data class BigRational(val num: BigInteger, val den: BigInteger) : Comparable<BigRational> {

    companion object {
        val ZERO = BigRational(BigInteger.ZERO, BigInteger.ONE)
        val ONE = BigRational(BigInteger.ONE, BigInteger.ONE)
        val NEG_ONE = BigRational(BigInteger.valueOf(-1), BigInteger.ONE)

        fun of(n: Long, d: Long = 1L): BigRational = create(BigInteger.valueOf(n), BigInteger.valueOf(d))

        fun create(n: BigInteger, d: BigInteger): BigRational {
            if (d == BigInteger.ZERO) throw ArithmeticException("Division by zero")
            if (n == BigInteger.ZERO) return ZERO
            val sign = if (d.signum() < 0) -1 else 1
            val sn = if (sign < 0) n.negate() else n
            val sd = if (sign < 0) d.negate() else d
            val g = sn.abs().gcd(sd)
            return BigRational(sn.divide(g), sd.divide(g))
        }

        fun fromBigDecimal(bd: BigDecimal): BigRational {
            val stripped = bd.stripTrailingZeros()
            val scale = stripped.scale()
            return if (scale <= 0) {
                create(stripped.toBigIntegerExact(), BigInteger.ONE)
            } else {
                create(stripped.unscaledValue(), BigInteger.TEN.pow(scale))
            }
        }
    }

    val isInteger: Boolean get() = den == BigInteger.ONE
    val isZero: Boolean get() = num == BigInteger.ZERO
    val signum: Int get() = num.signum()

    operator fun plus(other: BigRational): BigRational =
        create(num * other.den + other.num * den, den * other.den)

    operator fun minus(other: BigRational): BigRational =
        create(num * other.den - other.num * den, den * other.den)

    operator fun times(other: BigRational): BigRational =
        create(num * other.num, den * other.den)

    operator fun div(other: BigRational): BigRational {
        if (other.isZero) throw ArithmeticException("Division by zero")
        return create(num * other.den, den * other.num)
    }

    operator fun unaryMinus(): BigRational = BigRational(num.negate(), den)

    fun abs(): BigRational = BigRational(num.abs(), den)

    fun pow(exp: Int): BigRational {
        if (exp == 0) return ONE
        return if (exp > 0) {
            create(num.pow(exp), den.pow(exp))
        } else {
            if (isZero) throw ArithmeticException("Division by zero")
            create(den.pow(-exp), num.pow(-exp))
        }
    }

    fun toBigDecimal(mc: MathContext = BigMath.WORK_MC): BigDecimal =
        BigDecimal(num).divide(BigDecimal(den), mc)

    override fun compareTo(other: BigRational): Int =
        (num * other.den).compareTo(other.num * den)

    override fun toString(): String = if (isInteger) num.toString() else "$num/$den"
}
