package com.numera.calc.engine

import kotlin.math.*

enum class DistributionType(val label: String) {
    NORMAL_PD("Normal PD"),
    NORMAL_CD("Normal CD"),
    INVERSE_NORMAL("Inverse Normal"),
    BINOMIAL_PD("Binomial PD"),
    BINOMIAL_CD("Binomial CD"),
    POISSON_PD("Poisson PD"),
    POISSON_CD("Poisson CD")
}

enum class InvNormalTail(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

object DistributionEngine {

    private val SQRT_2PI = sqrt(2.0 * PI)
    private val SQRT_2 = sqrt(2.0)

    fun normalPdf(x: Double, mu: Double, sigma: Double): Double {
        if (sigma <= 0.0) throw IllegalArgumentException("σ must be > 0")
        val z = (x - mu) / sigma
        return exp(-0.5 * z * z) / (sigma * SQRT_2PI)
    }

    fun standardNormalCdf(z: Double): Double = 0.5 * (1.0 + erf(z / SQRT_2))

    fun normalCdf(lower: Double, upper: Double, mu: Double, sigma: Double): Double {
        if (sigma <= 0.0) throw IllegalArgumentException("σ must be > 0")
        if (upper < lower) return 0.0
        val pHi = standardNormalCdf((upper - mu) / sigma)
        val pLo = standardNormalCdf((lower - mu) / sigma)
        return (pHi - pLo).coerceIn(0.0, 1.0)
    }

    /**
     * Inverse Standard Normal Φ⁻¹(p) using Acklam's rational approximation (< 1.15e-9 error).
     */
    fun inverseStandardNormalAcklam(p: Double): Double {
        if (p <= 0.0 || p >= 1.0) throw IllegalArgumentException("Area must satisfy 0 < Area < 1")

        val a = doubleArrayOf(
            -3.969683028665376e+01,
            2.209460984245205e+02,
            -2.759285104469687e+02,
            1.383577518672690e+02,
            -3.066479806614716e+01,
            2.506628277459239e+00
        )
        val b = doubleArrayOf(
            -5.447609879822406e+01,
            1.615858368580409e+02,
            -1.556989798598866e+02,
            6.680131188771972e+01,
            -1.328068155288572e+01
        )
        val c = doubleArrayOf(
            -7.784894002430293e-03,
            -3.223964580411365e-01,
            -2.400758277161838e+00,
            -2.549732539343734e+00,
            4.374664141464968e+00,
            2.938163982698783e+00
        )
        val d = doubleArrayOf(
            7.784695709041462e-03,
            3.224671290700398e-01,
            2.445134137142996e+00,
            3.754408661907416e+00
        )

        val pLow = 0.02425
        val pHigh = 1.0 - pLow

        return when {
            p < pLow -> {
                val q = sqrt(-2.0 * ln(p))
                (((((c[0] * q + c[1]) * q + c[2]) * q + c[3]) * q + c[4]) * q + c[5]) /
                    ((((d[0] * q + d[1]) * q + d[2]) * q + d[3]) * q + 1.0)
            }
            p <= pHigh -> {
                val q = p - 0.5
                val r = q * q
                (((((a[0] * r + a[1]) * r + a[2]) * r + a[3]) * r + a[4]) * r + a[5]) * q /
                    (((((b[0] * r + b[1]) * r + b[2]) * r + b[3]) * r + b[4]) * r + 1.0)
            }
            else -> {
                val q = sqrt(-2.0 * ln(1.0 - p))
                -(((((c[0] * q + c[1]) * q + c[2]) * q + c[3]) * q + c[4]) * q + c[5]) /
                    ((((d[0] * q + d[1]) * q + d[2]) * q + d[3]) * q + 1.0)
            }
        }
    }

    fun inverseNormal(area: Double, mu: Double, sigma: Double, tail: InvNormalTail = InvNormalTail.LEFT): List<Double> {
        if (sigma <= 0.0) throw IllegalArgumentException("σ must be > 0")
        if (area <= 0.0 || area >= 1.0) throw IllegalArgumentException("Area must satisfy 0 < Area < 1")
        return when (tail) {
            InvNormalTail.LEFT -> listOf(mu + sigma * inverseStandardNormalAcklam(area))
            InvNormalTail.RIGHT -> listOf(mu + sigma * inverseStandardNormalAcklam(1.0 - area))
            InvNormalTail.CENTER -> {
                val z = inverseStandardNormalAcklam(0.5 + area / 2.0)
                listOf(mu - sigma * z, mu + sigma * z)
            }
        }
    }

    fun binomialPdf(k: Int, n: Int, p: Double): Double {
        if (n < 0 || p < 0.0 || p > 1.0) throw IllegalArgumentException("Require N ≥ 0 and 0 ≤ p ≤ 1")
        if (k < 0 || k > n) return 0.0
        if (p == 0.0) return if (k == 0) 1.0 else 0.0
        if (p == 1.0) return if (k == n) 1.0 else 0.0
        val logComb = logGamma(n + 1.0) - logGamma(k + 1.0) - logGamma(n - k + 1.0)
        return exp(logComb + k * ln(p) + (n - k) * ln(1.0 - p))
    }

    fun binomialCdf(k: Int, n: Int, p: Double): Double {
        if (n < 0 || p < 0.0 || p > 1.0) throw IllegalArgumentException("Require N ≥ 0 and 0 ≤ p ≤ 1")
        if (k < 0) return 0.0
        if (k >= n) return 1.0
        var sum = 0.0
        for (i in 0..k) sum += binomialPdf(i, n, p)
        return sum.coerceIn(0.0, 1.0)
    }

    fun poissonPdf(k: Int, lambda: Double): Double {
        if (lambda <= 0.0) throw IllegalArgumentException("λ must be > 0")
        if (k < 0) return 0.0
        return exp(-lambda + k * ln(lambda) - logGamma(k + 1.0))
    }

    fun poissonCdf(k: Int, lambda: Double): Double {
        if (lambda <= 0.0) throw IllegalArgumentException("λ must be > 0")
        if (k < 0) return 0.0
        if (k > 10_000) return 1.0
        var sum = 0.0
        for (i in 0..k) sum += poissonPdf(i, lambda)
        return sum.coerceIn(0.0, 1.0)
    }

    private fun logGamma(z: Double): Double {
        val g = 7
        val p = doubleArrayOf(
            0.99999999999980993,
            676.5203681218851,
            -1259.1392167224028,
            771.32342877765313,
            -176.61502916214059,
            12.507343278686905,
            -0.13857109526572012,
            9.9843695780195716e-6,
            1.5056327351493116e-7
        )
        val x = z - 1.0
        var a = p[0]
        for (i in 1 until p.size) a += p[i] / (x + i)
        val t = x + g + 0.5
        return 0.5 * ln(2.0 * PI) + (x + 0.5) * ln(t) - t + ln(a)
    }

    private fun erf(x: Double): Double {
        val sign = if (x < 0) -1.0 else 1.0
        val ax = abs(x)
        val t = 1.0 / (1.0 + 0.3275911 * ax)
        val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-ax * ax)
        return sign * y
    }
}
