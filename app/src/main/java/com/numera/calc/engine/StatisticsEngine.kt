package com.numera.calc.engine

import kotlin.math.*

data class StatDataPoint(
    val x: Double,
    val y: Double = 0.0,
    val freq: Double = 1.0
)

data class OneVarStats(
    val n: Double,
    val mean: Double,
    val sumX: Double,
    val sumX2: Double,
    val popVariance: Double,
    val popStdDev: Double,
    val sampleVariance: Double?,
    val sampleStdDev: Double?,
    val min: Double,
    val q1: Double,
    val median: Double,
    val q3: Double,
    val max: Double
)

enum class RegressionModel(val label: String, val formula: String) {
    LINEAR("Linear", "y = a + bx"),
    QUADRATIC("Quadratic", "y = a + bx + cx²"),
    LOGARITHMIC("Logarithmic", "y = a + b·ln(x)"),
    E_EXPONENTIAL("e-Exponential", "y = a·e^(bx)"),
    AB_EXPONENTIAL("ab-Exponential", "y = a·b^x"),
    POWER("Power", "y = a·x^b"),
    INVERSE("Inverse", "y = a + b/x")
}

data class RegressionResult(
    val model: RegressionModel,
    val a: Double,
    val b: Double,
    val c: Double? = null,
    val r: Double?,
    val rSquared: Double
) {
    fun predictY(x: Double): Double = when (model) {
        RegressionModel.LINEAR -> a + b * x
        RegressionModel.QUADRATIC -> a + b * x + (c ?: 0.0) * x * x
        RegressionModel.LOGARITHMIC -> {
            if (x <= 0.0) throw ArithmeticException("Domain error: x must be > 0")
            a + b * ln(x)
        }
        RegressionModel.E_EXPONENTIAL -> a * exp(b * x)
        RegressionModel.AB_EXPONENTIAL -> a * b.pow(x)
        RegressionModel.POWER -> {
            if (x <= 0.0) throw ArithmeticException("Domain error: x must be > 0")
            a * x.pow(b)
        }
        RegressionModel.INVERSE -> {
            if (x == 0.0) throw ArithmeticException("Division by zero")
            a + b / x
        }
    }

    fun predictX(y: Double): List<Double> = when (model) {
        RegressionModel.LINEAR -> {
            if (abs(b) < 1e-12) throw ArithmeticException("Slope b = 0")
            listOf((y - a) / b)
        }
        RegressionModel.QUADRATIC -> {
            val cc = c ?: 0.0
            if (abs(cc) < 1e-12) {
                if (abs(b) < 1e-12) throw ArithmeticException("Degenerate equation")
                listOf((y - a) / b)
            } else {
                val disc = b * b - 4.0 * cc * (a - y)
                if (disc < 0.0) throw ArithmeticException("No real x̂ for y = $y")
                val s = sqrt(disc)
                listOf((-b - s) / (2.0 * cc), (-b + s) / (2.0 * cc)).distinct()
            }
        }
        RegressionModel.LOGARITHMIC -> {
            if (abs(b) < 1e-12) throw ArithmeticException("Slope b = 0")
            listOf(exp((y - a) / b))
        }
        RegressionModel.E_EXPONENTIAL -> {
            if (a == 0.0 || y / a <= 0.0 || abs(b) < 1e-12) throw ArithmeticException("Domain error for x̂")
            listOf(ln(y / a) / b)
        }
        RegressionModel.AB_EXPONENTIAL -> {
            if (a == 0.0 || y / a <= 0.0 || b <= 0.0 || b == 1.0) throw ArithmeticException("Domain error for x̂")
            listOf(ln(y / a) / ln(b))
        }
        RegressionModel.POWER -> {
            if (a == 0.0 || y / a <= 0.0 || abs(b) < 1e-12) throw ArithmeticException("Domain error for x̂")
            listOf((y / a).pow(1.0 / b))
        }
        RegressionModel.INVERSE -> {
            if (abs(y - a) < 1e-12) throw ArithmeticException("Division by zero for x̂")
            listOf(b / (y - a))
        }
    }
}

object StatisticsEngine {

    fun computeOneVar(points: List<StatDataPoint>): OneVarStats {
        val valid = points.filter { it.freq > 0.0 }
        if (valid.isEmpty()) throw IllegalArgumentException("Dataset is empty")

        val n = valid.sumOf { it.freq }
        val sumX = valid.sumOf { it.x * it.freq }
        val sumX2 = valid.sumOf { it.x * it.x * it.freq }
        val mean = sumX / n
        val ss = valid.sumOf { it.freq * (it.x - mean).pow(2) }
        val popVar = ss / n
        val popSd = sqrt(max(0.0, popVar))
        val sampleVar = if (n > 1.0) ss / (n - 1.0) else null
        val sampleSd = sampleVar?.let { sqrt(max(0.0, it)) }

        val sorted = valid.sortedBy { it.x }
        val minVal = sorted.first().x
        val maxVal = sorted.last().x

        val allIntFreq = sorted.all { abs(it.freq - it.freq.roundToInt()) < 1e-9 }
        val totalIntCount = if (allIntFreq) sorted.sumOf { it.freq.roundToInt().toLong() } else -1L

        val (q1, med, q3) = if (allIntFreq && totalIntCount in 1..20_000) {
            val expanded = ArrayList<Double>(totalIntCount.toInt())
            for (pt in sorted) {
                repeat(pt.freq.roundToInt()) { expanded.add(pt.x) }
            }
            computeTukeyQuartiles(expanded)
        } else {
            Triple(
                weightedQuantile(sorted, n, 0.25),
                weightedQuantile(sorted, n, 0.50),
                weightedQuantile(sorted, n, 0.75)
            )
        }

        return OneVarStats(
            n = n,
            mean = mean,
            sumX = sumX,
            sumX2 = sumX2,
            popVariance = popVar,
            popStdDev = popSd,
            sampleVariance = sampleVar,
            sampleStdDev = sampleSd,
            min = minVal,
            q1 = q1,
            median = med,
            q3 = q3,
            max = maxVal
        )
    }

    private fun computeTukeyQuartiles(sorted: List<Double>): Triple<Double, Double, Double> {
        val n = sorted.size
        if (n == 1) return Triple(sorted[0], sorted[0], sorted[0])
        val med = medianOfSorted(sorted)
        val half = n / 2
        val lowerHalf = sorted.subList(0, half)
        val upperHalf = if (n % 2 == 0) sorted.subList(half, n) else sorted.subList(half + 1, n)
        return Triple(medianOfSorted(lowerHalf), med, medianOfSorted(upperHalf))
    }

    private fun medianOfSorted(list: List<Double>): Double {
        val m = list.size
        return if (m % 2 == 1) list[m / 2] else 0.5 * (list[m / 2 - 1] + list[m / 2])
    }

    private fun weightedQuantile(sorted: List<StatDataPoint>, totalWeight: Double, p: Double): Double {
        val target = p * totalWeight
        var cum = 0.0
        for (pt in sorted) {
            cum += pt.freq
            if (cum >= target) return pt.x
        }
        return sorted.last().x
    }

    fun computeRegression(points: List<StatDataPoint>, model: RegressionModel): RegressionResult {
        val valid = points.filter { it.freq > 0.0 }
        if (valid.size < 2) throw IllegalArgumentException("Need at least 2 data points for regression")

        if (model == RegressionModel.QUADRATIC) {
            return computeQuadraticRegression(valid)
        }

        val transformed = valid.map { pt ->
            val u = when (model) {
                RegressionModel.LINEAR, RegressionModel.E_EXPONENTIAL, RegressionModel.AB_EXPONENTIAL -> pt.x
                RegressionModel.LOGARITHMIC, RegressionModel.POWER -> {
                    if (pt.x <= 0.0) throw ArithmeticException("${model.label} requires all x > 0")
                    ln(pt.x)
                }
                RegressionModel.INVERSE -> {
                    if (pt.x == 0.0) throw ArithmeticException("Inverse regression requires all x ≠ 0")
                    1.0 / pt.x
                }
                RegressionModel.QUADRATIC -> pt.x
            }
            val v = when (model) {
                RegressionModel.E_EXPONENTIAL, RegressionModel.AB_EXPONENTIAL, RegressionModel.POWER -> {
                    if (pt.y <= 0.0) throw ArithmeticException("${model.label} requires all y > 0")
                    ln(pt.y)
                }
                else -> pt.y
            }
            Triple(u, v, pt.freq)
        }

        val n = transformed.sumOf { it.third }
        val sumU = transformed.sumOf { it.first * it.third }
        val sumV = transformed.sumOf { it.second * it.third }
        val sumU2 = transformed.sumOf { it.first * it.first * it.third }
        val sumV2 = transformed.sumOf { it.second * it.second * it.third }
        val sumUV = transformed.sumOf { it.first * it.second * it.third }

        val sxx = n * sumU2 - sumU * sumU
        val syy = n * sumV2 - sumV * sumV
        val sxy = n * sumUV - sumU * sumV
        if (abs(sxx) < 1e-13) throw ArithmeticException("All x values are identical; regression undefined")

        val bigB = sxy / sxx
        val bigA = (sumV - bigB * sumU) / n
        val r = if (syy <= 1e-15) 1.0 else (sxy / sqrt(max(0.0, sxx * syy))).coerceIn(-1.0, 1.0)

        return when (model) {
            RegressionModel.LINEAR, RegressionModel.LOGARITHMIC, RegressionModel.INVERSE ->
                RegressionResult(model, a = bigA, b = bigB, c = null, r = r, rSquared = r * r)
            RegressionModel.E_EXPONENTIAL ->
                RegressionResult(model, a = exp(bigA), b = bigB, c = null, r = r, rSquared = r * r)
            RegressionModel.AB_EXPONENTIAL ->
                RegressionResult(model, a = exp(bigA), b = exp(bigB), c = null, r = r, rSquared = r * r)
            RegressionModel.POWER ->
                RegressionResult(model, a = exp(bigA), b = bigB, c = null, r = r, rSquared = r * r)
            RegressionModel.QUADRATIC -> error("Handled above")
        }
    }

    private fun computeQuadraticRegression(valid: List<StatDataPoint>): RegressionResult {
        if (valid.size < 3) throw IllegalArgumentException("Quadratic regression requires at least 3 distinct points")
        var n = 0.0; var sx = 0.0; var sx2 = 0.0; var sx3 = 0.0; var sx4 = 0.0
        var sy = 0.0; var sxy = 0.0; var sx2y = 0.0
        for (pt in valid) {
            val w = pt.freq; val x = pt.x; val y = pt.y
            val x2 = x * x
            n += w; sx += w * x; sx2 += w * x2; sx3 += w * x2 * x; sx4 += w * x2 * x2
            sy += w * y; sxy += w * x * y; sx2y += w * x2 * y
        }
        val linRes = EquationSolver.solveLinearSystem(
            listOf(
                listOf(n, sx, sx2),
                listOf(sx, sx2, sx3),
                listOf(sx2, sx3, sx4)
            ),
            listOf(sy, sxy, sx2y)
        )
        val coeffs = (linRes as? LinearSystemResult.Unique)?.values
            ?: throw ArithmeticException("Singular normal matrix for quadratic fit")
        val a = coeffs[0]; val b = coeffs[1]; val c = coeffs[2]
        val yMean = sy / n
        val ssTot = valid.sumOf { it.freq * (it.y - yMean).pow(2) }
        val ssRes = valid.sumOf { it.freq * (it.y - (a + b * it.x + c * it.x * it.x)).pow(2) }
        val r2 = if (ssTot < 1e-15) 1.0 else (1.0 - ssRes / ssTot).coerceIn(0.0, 1.0)
        return RegressionResult(RegressionModel.QUADRATIC, a = a, b = b, c = c, r = sqrt(r2), rSquared = r2)
    }
}
