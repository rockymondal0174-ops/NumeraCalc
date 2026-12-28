package com.numera.calc.engine

import kotlin.math.abs
import kotlin.math.max

/**
 * Numerical Calculus engine for Calculate Mode:
 * - Definite Integration via Adaptive 15-point Gauss-Kronrod quadrature (G7-K15)
 * - Numerical Differentiation via central difference + Richardson extrapolation
 * - Summation (Σ) and Product (∏) loop evaluators with strict timeout & iteration guards
 */
object NumericalCalculus {

    const val DEFAULT_TIMEOUT_MS = 2_500L
    const val MAX_LOOP_ITERATIONS = 50_000

    // 15-point Kronrod abscissae on [0, 1] (symmetric around 0; index 0 is 0.0)
    private val XGK = doubleArrayOf(
        0.00000000000000000000,
        0.20778495500789846760,
        0.40584515137739716691,
        0.58608723546769113029,
        0.74153118559939443986,
        0.86486442335976907279,
        0.94910791234275852453,
        0.99145537112081263921
    )

    // 15-point Kronrod weights corresponding to XGK
    private val WGK = doubleArrayOf(
        0.20948214108472782801,
        0.20443294007529889241,
        0.19035057806478540991,
        0.16900472663926790283,
        0.14065325971552591875,
        0.10479001032225018384,
        0.06309209262997855329,
        0.02293532201052922496
    )

    // 7-point Gauss weights corresponding to even indices of XGK (0, 2, 4, 6)
    private val WG = doubleArrayOf(
        0.41795918367346938776,
        0.38183005050511894495,
        0.27970539148927666790,
        0.12948496616886969327
    )

    /**
     * Adaptive Gauss-Kronrod G7-K15 integration over [a, b].
     */
    fun integrateGaussKronrod(
        a: Double,
        b: Double,
        tol: Double = 1e-10,
        maxDepth: Int = 14,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS,
        f: (Double) -> Double
    ): Double {
        if (!a.isFinite() || !b.isFinite()) throw ArithmeticException("Invalid integration limits")
        if (a == b) return 0.0
        val deadline = System.currentTimeMillis() + timeoutMs
        val sign = if (b < a) -1.0 else 1.0
        val lo = minOf(a, b)
        val hi = maxOf(a, b)
        val result = adaptiveGK(lo, hi, tol, maxDepth, deadline, f)
        if (!result.isFinite()) throw ArithmeticException("Integral does not converge")
        return sign * result
    }

    private fun adaptiveGK(
        a: Double,
        b: Double,
        tol: Double,
        depth: Int,
        deadline: Long,
        f: (Double) -> Double
    ): Double {
        if (System.currentTimeMillis() > deadline) {
            throw ArithmeticException("Integration timeout exceeded")
        }
        val mid = 0.5 * (a + b)
        val halfLen = 0.5 * (b - a)

        val fCenter = evalSafe(f, mid)
        var resG = WG[0] * fCenter
        var resK = WGK[0] * fCenter

        for (j in 1..7) {
            val dx = halfLen * XGK[j]
            val fSum = evalSafe(f, mid - dx) + evalSafe(f, mid + dx)
            resK += WGK[j] * fSum
            if (j % 2 == 0) {
                resG += WG[j / 2] * fSum
            }
        }

        resK *= halfLen
        resG *= halfLen
        val err = abs(resK - resG)
        val scaleTol = max(tol, abs(resK) * 1e-11)

        return if (err <= scaleTol || depth <= 0 || abs(b - a) < 1e-14) {
            resK
        } else {
            adaptiveGK(a, mid, tol * 0.5, depth - 1, deadline, f) +
                adaptiveGK(mid, b, tol * 0.5, depth - 1, deadline, f)
        }
    }

    /**
     * Numerical differentiation d/dx f(x)|_{x=a} using central differences
     * enhanced with Richardson extrapolation for O(h^4) accuracy.
     */
    fun differentiateCentral(
        x: Double,
        f: (Double) -> Double
    ): Double {
        if (!x.isFinite()) throw ArithmeticException("Invalid differentiation point")
        val h = max(1e-5, abs(x) * 1e-5)
        val d1 = centralDiff(x, h, f)
        val d2 = centralDiff(x, h * 0.5, f)
        // Richardson extrapolation: (4*D(h/2) - D(h)) / 3
        val extrapolated = (4.0 * d2 - d1) / 3.0
        if (!extrapolated.isFinite()) throw ArithmeticException("Derivative undefined at x = $x")
        return if (abs(extrapolated) < 1e-12) 0.0 else extrapolated
    }

    private fun centralDiff(x: Double, h: Double, f: (Double) -> Double): Double {
        val fp = evalSafe(f, x + h)
        val fm = evalSafe(f, x - h)
        return (fp - fm) / (2.0 * h)
    }

    /**
     * Guarded Sigma summation evaluator: ∑_{x=lo}^{hi} term(x)
     */
    fun evaluateSummation(
        lower: Int,
        upper: Int,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS,
        term: (Int) -> ExactValue
    ): ExactValue {
        if (upper < lower) return ExactValue.ZERO
        val count = upper.toLong() - lower.toLong() + 1L
        if (count > MAX_LOOP_ITERATIONS) {
            throw ArithmeticException("Summation limit ($MAX_LOOP_ITERATIONS iterations) exceeded")
        }
        val deadline = System.currentTimeMillis() + timeoutMs
        var sum: ExactValue = ExactValue.ZERO
        var i = lower
        while (i <= upper) {
            if ((i - lower) % 64 == 0 && System.currentTimeMillis() > deadline) {
                throw ArithmeticException("Summation timed out (${timeoutMs}ms guard)")
            }
            sum += term(i)
            i++
        }
        return sum
    }

    /**
     * Guarded Product evaluator: ∏_{x=lo}^{hi} term(x)
     */
    fun evaluateProduct(
        lower: Int,
        upper: Int,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS,
        term: (Int) -> ExactValue
    ): ExactValue {
        if (upper < lower) return ExactValue.ONE
        val count = upper.toLong() - lower.toLong() + 1L
        if (count > MAX_LOOP_ITERATIONS) {
            throw ArithmeticException("Product limit ($MAX_LOOP_ITERATIONS iterations) exceeded")
        }
        val deadline = System.currentTimeMillis() + timeoutMs
        var prod: ExactValue = ExactValue.ONE
        var i = lower
        while (i <= upper) {
            if ((i - lower) % 64 == 0 && System.currentTimeMillis() > deadline) {
                throw ArithmeticException("Product timed out (${timeoutMs}ms guard)")
            }
            prod *= term(i)
            if (prod.isZero()) return ExactValue.ZERO
            i++
        }
        return prod
    }

    private fun evalSafe(f: (Double) -> Double, x: Double): Double {
        val v = f(x)
        if (!v.isFinite()) throw ArithmeticException("Singularity or undefined value at x = $x")
        return v
    }
}
