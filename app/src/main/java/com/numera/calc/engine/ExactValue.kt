package com.numera.calc.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext

/**
 * Exact symbolic + high-precision numeric representation supporting Casio-style
 * exact simplification (fractions, radicals like √2/2, π multiples) with seamless
 * fallback to 20-digit BigDecimal arithmetic.
 */
sealed class ExactValue {

    data class Rational(val value: BigRational) : ExactValue()

    /** Represents coeff * sqrt(radicand), where radicand > 1 is square-free. */
    data class Radical(val coeff: BigRational, val radicand: BigInteger) : ExactValue()

    /** Represents coeff * π. */
    data class PiMultiple(val coeff: BigRational) : ExactValue()

    /** High-precision floating decimal (20+ significant digits). */
    data class Decimal(val value: BigDecimal) : ExactValue()

    companion object {
        val ZERO = Rational(BigRational.ZERO)
        val ONE = Rational(BigRational.ONE)
        val PI = PiMultiple(BigRational.ONE)

        fun fromLong(v: Long): ExactValue = Rational(BigRational.of(v))

        fun fromBigDecimal(bd: BigDecimal): ExactValue =
            Decimal(bd.round(BigMath.RESULT_MC).stripTrailingZeros())

        /**
         * Simplifies coeff * sqrt(radicand) by pulling out all square factors.
         */
        fun simplifiedRadical(coeff: BigRational, radicand: BigInteger): ExactValue {
            if (coeff.isZero || radicand == BigInteger.ZERO) return ZERO
            if (radicand.signum() < 0) throw ArithmeticException("Square root of negative number")
            if (radicand == BigInteger.ONE) return Rational(coeff)

            // Only attempt full prime factorization up to reasonable size to keep UI instantaneous
            if (radicand > BigInteger.valueOf(10_000_000L)) {
                val dec = coeff.toBigDecimal().multiply(BigMath.sqrt(BigDecimal(radicand)), BigMath.WORK_MC)
                return fromBigDecimal(dec)
            }

            var rem = radicand.toLong()
            var outside = 1L
            var d = 2L
            while (d * d <= rem) {
                while (rem % (d * d) == 0L) {
                    outside *= d
                    rem /= (d * d)
                }
                d += if (d == 2L) 1L else 2L
            }
            val newCoeff = coeff * BigRational.of(outside)
            return if (rem == 1L) {
                Rational(newCoeff)
            } else {
                Radical(newCoeff, BigInteger.valueOf(rem))
            }
        }

        fun exactSqrt(v: ExactValue): ExactValue = when (v) {
            is Rational -> {
                if (v.value.signum < 0) throw ArithmeticException("Square root of negative number")
                if (v.value.isZero) ZERO
                else {
                    // sqrt(p/q) = sqrt(p*q) / q
                    val pq = v.value.num * v.value.den
                    simplifiedRadical(BigRational.create(BigInteger.ONE, v.value.den), pq)
                }
            }
            else -> fromBigDecimal(BigMath.sqrt(v.toBigDecimal()))
        }
    }

    fun isZero(): Boolean = when (this) {
        is Rational -> value.isZero
        is Radical -> coeff.isZero
        is PiMultiple -> coeff.isZero
        is Decimal -> value.signum() == 0
    }

    fun toBigDecimal(mc: MathContext = BigMath.WORK_MC): BigDecimal = when (this) {
        is Rational -> value.toBigDecimal(mc)
        is Radical -> coeff.toBigDecimal(mc).multiply(BigMath.sqrt(BigDecimal(radicand), mc), mc)
        is PiMultiple -> coeff.toBigDecimal(mc).multiply(BigMath.PI, mc)
        is Decimal -> value
    }

    operator fun unaryMinus(): ExactValue = when (this) {
        is Rational -> Rational(-value)
        is Radical -> Radical(-coeff, radicand)
        is PiMultiple -> PiMultiple(-coeff)
        is Decimal -> Decimal(value.negate())
    }

    operator fun plus(other: ExactValue): ExactValue = when {
        this.isZero() -> other
        other.isZero() -> this
        this is Rational && other is Rational -> Rational(value + other.value)
        this is Radical && other is Radical && radicand == other.radicand -> {
            val sum = coeff + other.coeff
            if (sum.isZero) ZERO else Radical(sum, radicand)
        }
        this is PiMultiple && other is PiMultiple -> {
            val sum = coeff + other.coeff
            if (sum.isZero) ZERO else PiMultiple(sum)
        }
        else -> fromBigDecimal(toBigDecimal().add(other.toBigDecimal(), BigMath.WORK_MC))
    }

    operator fun minus(other: ExactValue): ExactValue = this + (-other)

    operator fun times(other: ExactValue): ExactValue = when {
        this.isZero() || other.isZero() -> ZERO
        this is Rational && other is Rational -> Rational(value * other.value)
        this is Rational && other is Radical -> simplifiedRadical(value * other.coeff, other.radicand)
        this is Radical && other is Rational -> simplifiedRadical(coeff * other.value, radicand)
        this is Radical && other is Radical -> simplifiedRadical(coeff * other.coeff, radicand * other.radicand)
        this is Rational && other is PiMultiple -> PiMultiple(value * other.coeff)
        this is PiMultiple && other is Rational -> PiMultiple(coeff * other.value)
        else -> fromBigDecimal(toBigDecimal().multiply(other.toBigDecimal(), BigMath.WORK_MC))
    }

    operator fun div(other: ExactValue): ExactValue {
        if (other.isZero()) throw ArithmeticException("Division by zero")
        return when {
            this.isZero() -> ZERO
            this is Rational && other is Rational -> Rational(value / other.value)
            this is Radical && other is Rational -> Radical(coeff / other.value, radicand)
            this is Rational && other is Radical -> {
                // a / (b*sqrt(r)) = (a / (b*r)) * sqrt(r)
                val newCoeff = value / (other.coeff * BigRational.create(other.radicand, BigInteger.ONE))
                simplifiedRadical(newCoeff, other.radicand)
            }
            this is Radical && other is Radical -> {
                val baseCoeff = coeff / (other.coeff * BigRational.create(other.radicand, BigInteger.ONE))
                simplifiedRadical(baseCoeff, radicand * other.radicand)
            }
            this is PiMultiple && other is Rational -> PiMultiple(coeff / other.value)
            this is PiMultiple && other is PiMultiple -> Rational(coeff / other.coeff)
            else -> fromBigDecimal(toBigDecimal().divide(other.toBigDecimal(), BigMath.WORK_MC))
        }
    }

    fun pow(exponent: ExactValue): ExactValue {
        if (exponent.isZero()) return ONE
        if (exponent is Rational && exponent.value.isInteger) {
            val expInt = exponent.value.num
            if (expInt.abs() <= BigInteger.valueOf(20)) {
                val e = expInt.toInt()
                return when (this) {
                    is Rational -> {
                        val r = value.pow(e)
                        BigMath.checkRange(r.toBigDecimal())
                        Rational(r)
                    }
                    is Radical -> {
                        val cPow = coeff.pow(e)
                        val absE = kotlin.math.abs(e)
                        val rHalf = radicand.pow(absE / 2)
                        val rFactor = if (e > 0) BigRational.create(rHalf, BigInteger.ONE)
                        else BigRational.create(BigInteger.ONE, rHalf)
                        if (absE % 2 == 0) {
                            Rational(cPow * rFactor)
                        } else if (e > 0) {
                            simplifiedRadical(cPow * rFactor, radicand)
                        } else {
                            simplifiedRadical(cPow * rFactor / BigRational.create(radicand, BigInteger.ONE), radicand)
                        }
                    }
                    else -> fromBigDecimal(BigMath.pow(toBigDecimal(), BigDecimal(e)))
                }
            }
        }
        if (exponent is Rational && exponent.value == BigRational.of(1, 2)) {
            return exactSqrt(this)
        }
        return fromBigDecimal(BigMath.pow(toBigDecimal(), exponent.toBigDecimal()))
    }
}
