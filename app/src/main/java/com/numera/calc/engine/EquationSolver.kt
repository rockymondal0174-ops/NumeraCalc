package com.numera.calc.engine

import com.numera.calc.model.AngleUnit
import com.numera.calc.model.CalcSettings
import kotlin.math.*

// ---------- 1. SIMULTANEOUS LINEAR SOLVER (2..4 UNKNOWNS) ----------

sealed class LinearSystemResult {
    data class Unique(val values: List<Double>) : LinearSystemResult()
    data object InfiniteSolutions : LinearSystemResult()
    data object NoSolution : LinearSystemResult()
}

// ---------- 2. POLYNOMIAL SOLVER (DEGREE 2..4) ----------

data class ExtremumPoint(
    val label: String, // e.g. "Vertex (Min)", "Local Max", "Local Min", "Inflection"
    val x: Double,
    val y: Double
)

data class PolynomialResult(
    val roots: List<ComplexNumber>,
    val extrema: List<ExtremumPoint>
)

// ---------- 3. NUMERIC SOLVER (NEWTON-RAPHSON + BRENT) ----------

data class NumericSolveResult(
    val targetVar: String,
    val root: Double,
    val residual: Double,
    val methodUsed: String
)

// ---------- 4. INEQUALITY SOLVER (DEGREE 2..4) ----------

enum class InequalityOp(val symbol: String) {
    LT("< 0"),
    LE("≤ 0"),
    GT("> 0"),
    GE("≥ 0")
}

data class SignInterval(
    val rangeLabel: String,
    val sampleSign: String, // "+", "-", or "0"
    val satisfies: Boolean
)

data class InequalityResult(
    val realRoots: List<Double>,
    val solutionText: String,
    val signChart: List<SignInterval>
)

object EquationSolver {

    private const val EPS = 1e-11

    /**
     * Gaussian elimination with partial pivoting for n x n systems (n in 2..4).
     * Cleanly classifies Unique Solution, Infinite Solutions, and No Solution.
     */
    fun solveLinearSystem(matrixA: List<List<Double>>, vectorB: List<Double>): LinearSystemResult {
        val n = vectorB.size
        require(n in 2..4 && matrixA.size == n && matrixA.all { it.size == n }) {
            "Expected $n×$n system"
        }

        // Build augmented matrix [A | b]
        val aug = Array(n) { r ->
            DoubleArray(n + 1) { c -> if (c < n) matrixA[r][c] else vectorB[r] }
        }

        var pivotRow = 0
        val pivotCols = IntArray(n) { -1 }

        for (col in 0 until n) {
            if (pivotRow >= n) break
            // Partial pivoting: pick largest absolute value in current column
            var bestRow = pivotRow
            var maxVal = abs(aug[pivotRow][col])
            for (r in pivotRow + 1 until n) {
                val v = abs(aug[r][col])
                if (v > maxVal) {
                    maxVal = v
                    bestRow = r
                }
            }
            if (maxVal < EPS) continue

            if (bestRow != pivotRow) {
                val tmp = aug[pivotRow]
                aug[pivotRow] = aug[bestRow]
                aug[bestRow] = tmp
            }

            // Normalize pivot row & eliminate all other rows (Gauss-Jordan RREF)
            val pivotVal = aug[pivotRow][col]
            for (c in col..n) aug[pivotRow][c] /= pivotVal

            for (r in 0 until n) {
                if (r != pivotRow) {
                    val factor = aug[r][col]
                    if (abs(factor) > EPS) {
                        for (c in col..n) {
                            aug[r][c] -= factor * aug[pivotRow][c]
                        }
                    }
                }
            }
            pivotCols[pivotRow] = col
            pivotRow++
        }

        // Check for inconsistency: 0*x1 + ... + 0*xn = c (where c != 0)
        for (r in pivotRow until n) {
            val allZeroCoeff = (0 until n).all { abs(aug[r][it]) < 1e-9 }
            if (allZeroCoeff && abs(aug[r][n]) > 1e-9) {
                return LinearSystemResult.NoSolution
            }
        }

        if (pivotRow < n) {
            return LinearSystemResult.InfiniteSolutions
        }

        val solution = List(n) { r ->
            val v = aug[r][n]
            if (abs(v) < 1e-12) 0.0 else v
        }
        return LinearSystemResult.Unique(solution)
    }

    /**
     * Solves polynomial c[0]*x^d + c[1]*x^(d-1) + ... + c[d] = 0 for degree 2..4.
     * Returns all real & complex roots plus vertex / local extrema for quadratics & cubics.
     */
    fun solvePolynomial(coeffs: List<Double>): PolynomialResult {
        val trimmed = coeffs.dropWhile { abs(it) < EPS }
        if (trimmed.size < 2) throw IllegalArgumentException("Leading coefficient cannot be zero")
        val degree = trimmed.size - 1
        require(degree in 1..4) { "Supported polynomial degrees: 2 to 4" }

        val roots: List<ComplexNumber> = when (degree) {
            1 -> listOf(ComplexNumber(-trimmed[1] / trimmed[0], 0.0))
            2 -> solveQuadratic(trimmed[0], trimmed[1], trimmed[2])
            else -> solveAberthEhrlich(trimmed)
        }.map { cleanComplex(it) }
            .sortedWith(compareByDescending<ComplexNumber> { it.isReal(1e-8) }.thenBy { it.re }.thenBy { it.im })

        val extrema = mutableListOf<ExtremumPoint>()
        if (coeffs.size == 3 && abs(coeffs[0]) >= EPS) {
            // Quadratic ax^2 + bx + c -> vertex at x = -b / (2a)
            val a = coeffs[0]; val b = coeffs[1]; val c = coeffs[2]
            val vx = -b / (2.0 * a)
            val vy = a * vx * vx + b * vx + c
            val kind = if (a > 0) "Vertex (Min)" else "Vertex (Max)"
            extrema.add(ExtremumPoint(kind, cleanZero(vx), cleanZero(vy)))
        } else if (coeffs.size == 4 && abs(coeffs[0]) >= EPS) {
            // Cubic ax^3 + bx^2 + cx + d -> f'(x) = 3ax^2 + 2bx + c = 0
            val a = coeffs[0]; val b = coeffs[1]; val c = coeffs[2]; val d = coeffs[3]
            val disc = 4.0 * b * b - 12.0 * a * c
            if (disc > 1e-10) {
                val sqrtD = sqrt(disc)
                val crit = listOf((-2.0 * b - sqrtD) / (6.0 * a), (-2.0 * b + sqrtD) / (6.0 * a)).sorted()
                for (x in crit) {
                    val y = ((a * x + b) * x + c) * x + d
                    val secondDeriv = 6.0 * a * x + 2.0 * b
                    val kind = if (secondDeriv > 0) "Local Min" else "Local Max"
                    extrema.add(ExtremumPoint(kind, cleanZero(x), cleanZero(y)))
                }
            }
            val infX = -b / (3.0 * a)
            val infY = ((a * infX + b) * infX + c) * infX + d
            extrema.add(ExtremumPoint("Inflection", cleanZero(infX), cleanZero(infY)))
        }

        return PolynomialResult(roots = roots, extrema = extrema)
    }

    private fun solveQuadratic(a: Double, b: Double, c: Double): List<ComplexNumber> {
        val disc = b * b - 4.0 * a * c
        return if (disc >= 0.0) {
            val s = sqrt(disc)
            listOf(
                ComplexNumber((-b - s) / (2.0 * a), 0.0),
                ComplexNumber((-b + s) / (2.0 * a), 0.0)
            )
        } else {
            val s = sqrt(-disc)
            listOf(
                ComplexNumber(-b / (2.0 * a), s / (2.0 * a)),
                ComplexNumber(-b / (2.0 * a), -s / (2.0 * a))
            )
        }
    }

    /**
     * Aberth-Ehrlich simultaneous root finder for polynomials (fast cubic convergence,
     * handles real, complex, and repeated roots cleanly).
     */
    private fun solveAberthEhrlich(coeffs: List<Double>): List<ComplexNumber> {
        val a0 = coeffs[0]
        val monic = coeffs.map { it / a0 }
        val n = monic.size - 1

        // Cauchy bound radius for initial root circle
        val maxCoeff = monic.drop(1).maxOfOrNull { abs(it) } ?: 1.0
        val radius = 1.0 + maxCoeff
        val roots = Array(n) { k ->
            val angle = 2.0 * PI * k / n + 0.1357 // slight asymmetric offset avoids symmetry traps
            ComplexNumber(radius * cos(angle), radius * sin(angle))
        }

        for (iter in 0 until 250) {
            var maxDelta = 0.0
            for (i in 0 until n) {
                val z = roots[i]
                var p = ComplexNumber(monic[0], 0.0)
                var dp = ComplexNumber.ZERO
                for (k in 1..n) {
                    dp = dp * z + p
                    p = p * z + ComplexNumber(monic[k], 0.0)
                }
                if (p.modulus < 1e-14) continue
                val ratio = if (dp.modulus < 1e-15) {
                    p / ComplexNumber(1e-12, 1e-12)
                } else {
                    p / dp
                }
                var sumInv = ComplexNumber.ZERO
                for (j in 0 until n) {
                    if (j != i) {
                        val diff = z - roots[j]
                        if (diff.modulus > 1e-14) {
                            sumInv += ComplexNumber.ONE / diff
                        }
                    }
                }
                val denom = ComplexNumber.ONE - ratio * sumInv
                val w = if (denom.modulus < 1e-15) ratio else ratio / denom
                roots[i] = z - w
                maxDelta = max(maxDelta, w.modulus)
            }
            if (maxDelta < 1e-13) break
        }
        return roots.toList()
    }

    /**
     * Polynomial Inequality Mode (degree 2..4): extracts real roots, builds sign chart,
     * and formats compound interval solutions (e.g., "x < -2,  1 < x < 3").
     */
    fun solveInequality(
        coeffs: List<Double>,
        op: InequalityOp,
        settings: CalcSettings = CalcSettings()
    ): InequalityResult {
        val polyRes = solvePolynomial(coeffs)
        val rawRealRoots = polyRes.roots
            .filter { it.isReal(1e-7) }
            .map { cleanZero(it.re) }
            .sorted()

        // Deduplicate near-identical roots (multiplicity > 1)
        val uniqueRoots = mutableListOf<Double>()
        for (r in rawRealRoots) {
            if (uniqueRoots.isEmpty() || abs(r - uniqueRoots.last()) > 1e-6) {
                uniqueRoots.add(r)
            }
        }

        fun evalPoly(x: Double): Double {
            var acc = 0.0
            for (c in coeffs) acc = acc * x + c
            return acc
        }

        fun checkSign(v: Double): Boolean = when (op) {
            InequalityOp.LT -> v < -1e-11
            InequalityOp.LE -> v <= 1e-11
            InequalityOp.GT -> v > 1e-11
            InequalityOp.GE -> v >= -1e-11
        }

        val includeRoots = (op == InequalityOp.LE || op == InequalityOp.GE)
        val intervals = mutableListOf<Pair<Double?, Double?>>()
        if (uniqueRoots.isEmpty()) {
            intervals.add(null to null)
        } else {
            intervals.add(null to uniqueRoots.first())
            for (i in 0 until uniqueRoots.size - 1) {
                intervals.add(uniqueRoots[i] to uniqueRoots[i + 1])
            }
            intervals.add(uniqueRoots.last() to null)
        }

        val signChart = mutableListOf<SignInterval>()
        val acceptedIntervals = BooleanArray(intervals.size)

        intervals.forEachIndexed { idx, (lo, hi) ->
            val sample = when {
                lo == null && hi == null -> 0.0
                lo == null -> hi!! - 1.0
                hi == null -> lo + 1.0
                else -> 0.5 * (lo + hi)
            }
            val valAtSample = evalPoly(sample)
            val ok = checkSign(valAtSample)
            acceptedIntervals[idx] = ok
            val label = when {
                lo == null && hi == null -> "(-∞, +∞)"
                lo == null -> "(-∞, ${FormatEngine.formatDouble(hi!!, settings)})"
                hi == null -> "(${FormatEngine.formatDouble(lo, settings)}, +∞)"
                else -> "(${FormatEngine.formatDouble(lo, settings)}, ${FormatEngine.formatDouble(hi, settings)})"
            }
            signChart.add(
                SignInterval(
                    rangeLabel = label,
                    sampleSign = if (valAtSample > 0) "+" else if (valAtSample < 0) "−" else "0",
                    satisfies = ok
                )
            )
        }

        // Merge contiguous satisfied open intervals when endpoints (roots) are included
        if (uniqueRoots.isEmpty()) {
            val solText = if (acceptedIntervals[0]) "All Real Numbers (ℝ)" else "No Real Solution (∅)"
            return InequalityResult(uniqueRoots, solText, signChart)
        }

        // Build clean algebraic compound inequality segments
        val segments = mutableListOf<String>()
        val ltSym = if (includeRoots) "≤" else "<"
        val gtSym = if (includeRoots) "≥" else ">"

        var i = 0
        val rootCovered = BooleanArray(uniqueRoots.size)
        while (i < intervals.size) {
            if (!acceptedIntervals[i]) {
                i++
                continue
            }
            var j = i
            while (includeRoots && j + 1 < intervals.size && acceptedIntervals[j + 1]) {
                rootCovered[j] = true
                j++
            }
            val lo = intervals[i].first
            val hi = intervals[j].second
            if (i > 0 && includeRoots) rootCovered[i - 1] = true
            if (j < uniqueRoots.size && includeRoots) rootCovered[j] = true

            val seg = when {
                lo == null && hi == null -> "All Real Numbers (ℝ)"
                lo == null -> "x $ltSym ${FormatEngine.formatDouble(hi!!, settings)}"
                hi == null -> "x $gtSym ${FormatEngine.formatDouble(lo, settings)}"
                else -> "${FormatEngine.formatDouble(lo, settings)} $ltSym x $ltSym ${FormatEngine.formatDouble(hi, settings)}"
            }
            segments.add(seg)
            i = j + 1
        }

        // Check for isolated single-point solutions (e.g. (x - 2)^2 <= 0 -> x = 2)
        if (includeRoots) {
            uniqueRoots.forEachIndexed { rIdx, r ->
                if (!rootCovered[rIdx]) {
                    segments.add("x = ${FormatEngine.formatDouble(r, settings)}")
                }
            }
        }

        val finalSolution = if (segments.isEmpty()) "No Real Solution (∅)" else segments.joinToString(",   ")
        return InequalityResult(
            realRoots = uniqueRoots,
            solutionText = finalSolution,
            signChart = signChart
        )
    }

    /**
     * Extracts variable names from an arbitrary algebraic equation string
     * (e.g. "A = P*(1+r)^t" -> ["A", "P", "r", "t"]).
     */
    fun extractVariables(equation: String): List<String> {
        val reserved = setOf("sin", "cos", "tan", "asin", "acos", "atan", "log", "ln", "sqrt", "abs", "exp", "pi", "e")
        val regex = Regex("[A-Za-z]+")
        val vars = linkedSetOf<String>()
        for (match in regex.findAll(equation)) {
            val token = match.value
            if (token.lowercase() in reserved) continue
            if (token.length == 1) {
                vars.add(token)
            } else {
                // Treat implicit product like "2rt" or "Pr" as individual 1-letter variables unless known
                token.forEach { vars.add(it.toString()) }
            }
        }
        return vars.toList()
    }

    /**
     * Evaluates a scalar algebraic expression string with given variable bindings.
     * Shared by Numeric Solver and Table Mode.
     */
    fun evaluateFormulaString(
        expr: String,
        vars: Map<String, Double>,
        angleUnit: AngleUnit
    ): Double {
        val cleaned = expr
            .replace(" ", "")
            .replace("−", "-")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("π", "pi")
        if (cleaned.isEmpty()) throw IllegalArgumentException("Empty expression")
        val parser = ScalarFormulaParser(cleaned, vars, angleUnit)
        val v = parser.parseAddSub()
        if (!parser.eof()) throw IllegalArgumentException("Syntax error near '${parser.peek()}'")
        return v
    }

    /**
     * Hybrid Newton-Raphson + Brent's Method Numeric Solver for arbitrary equations LHS = RHS.
     */
    fun solveNumericEquation(
        equation: String,
        targetVar: String,
        knownVars: Map<String, Double>,
        initialGuess: Double,
        angleUnit: AngleUnit
    ): NumericSolveResult {
        val sides = equation.split("=")
        val lhs = sides[0].trim()
        val rhs = if (sides.size >= 2) sides[1].trim() else "0"
        if (lhs.isEmpty() || rhs.isEmpty()) throw IllegalArgumentException("Enter an equation like A = P*(1+r)^t")

        fun f(x: Double): Double {
            val map = knownVars + (targetVar to x)
            return evaluateFormulaString(lhs, map, angleUnit) - evaluateFormulaString(rhs, map, angleUnit)
        }

        // 1. Try damped Newton-Raphson from initialGuess
        val newtonRoot = tryNewtonRaphson(initialGuess, ::f)
        if (newtonRoot != null && abs(f(newtonRoot)) < 1e-7) {
            return NumericSolveResult(targetVar, cleanZero(newtonRoot), f(newtonRoot), "Newton-Raphson")
        }

        // 2. Search for sign-change bracket around initialGuess and refine with Brent's method
        val bracket = findSignChangeBracket(initialGuess, ::f)
        if (bracket != null) {
            val brentRoot = solveBrent(bracket.first, bracket.second, ::f)
            return NumericSolveResult(targetVar, cleanZero(brentRoot), f(brentRoot), "Brent's Method")
        }

        // 3. Fallback: try Newton from a few alternate starting points
        for (alt in listOf(0.1, 1.0, -1.0, 10.0, -10.0)) {
            val candidate = tryNewtonRaphson(alt, ::f)
            if (candidate != null && abs(f(candidate)) < 1e-6) {
                return NumericSolveResult(targetVar, cleanZero(candidate), f(candidate), "Newton-Raphson")
            }
        }

        throw ArithmeticException("No root converged near guess $initialGuess. Try another initial guess.")
    }

    private fun tryNewtonRaphson(x0: Double, f: (Double) -> Double): Double? {
        var x = x0
        for (iter in 0 until 80) {
            val fx = runCatching { f(x) }.getOrNull() ?: return null
            if (!fx.isFinite()) return null
            if (abs(fx) < 1e-11) return x
            val h = max(1e-6, abs(x) * 1e-6)
            val fp = runCatching { (f(x + h) - f(x - h)) / (2.0 * h) }.getOrNull() ?: return null
            if (!fp.isFinite() || abs(fp) < 1e-13) return null
            val step = fx / fp
            x -= step
            if (!x.isFinite() || abs(x) > 1e18) return null
            if (abs(step) < 1e-11 * max(1.0, abs(x))) return x
        }
        return x
    }

    private fun findSignChangeBracket(center: Double, f: (Double) -> Double): Pair<Double, Double>? {
        val radii = doubleArrayOf(0.05, 0.25, 1.0, 5.0, 25.0, 100.0, 1000.0)
        for (r in radii) {
            val steps = 40
            var prevX = center - r
            var prevF = runCatching { f(prevX) }.getOrNull()
            for (k in 1..steps) {
                val curX = center - r + (2.0 * r * k / steps)
                val curF = runCatching { f(curX) }.getOrNull()
                if (prevF != null && curF != null && prevF.isFinite() && curF.isFinite()) {
                    if (prevF == 0.0) return prevX to prevX
                    if (curF == 0.0) return curX to curX
                    if (prevF * curF < 0.0) return prevX to curX
                }
                prevX = curX
                prevF = curF
            }
        }
        return null
    }

    /**
     * Standard Brent-Dekker root-finding algorithm on bracket [a0, b0].
     */
    private fun solveBrent(a0: Double, b0: Double, f: (Double) -> Double): Double {
        if (a0 == b0) return a0
        var a = a0; var b = b0
        var fa = f(a); var fb = f(b)
        if (abs(fa) < abs(fb)) {
            val tx = a; a = b; b = tx
            val tf = fa; fa = fb; fb = tf
        }
        var c = a; var fc = fa
        var d = b - a
        var mflag = true

        for (iter in 0 until 120) {
            if (abs(fb) < 1e-12 || abs(b - a) < 1e-12) return b
            var s = if (fa != fc && fb != fc) {
                (a * fb * fc) / ((fa - fb) * (fa - fc)) +
                    (b * fa * fc) / ((fb - fa) * (fb - fc)) +
                    (c * fa * fb) / ((fc - fa) * (fc - fb))
            } else {
                b - fb * (b - a) / (fb - fa)
            }
            val cond1 = s !in minOf((3 * a + b) / 4.0, b)..maxOf((3 * a + b) / 4.0, b)
            val cond2 = mflag && abs(s - b) >= abs(b - c) / 2.0
            val cond3 = !mflag && abs(s - b) >= abs(c - d) / 2.0
            val cond4 = mflag && abs(b - c) < 1e-12
            val cond5 = !mflag && abs(c - d) < 1e-12
            if (cond1 || cond2 || cond3 || cond4 || cond5) {
                s = (a + b) / 2.0
                mflag = true
            } else {
                mflag = false
            }
            val fs = f(s)
            d = c; c = b; fc = fb
            if (fa * fs < 0.0) { b = s; fb = fs } else { a = s; fa = fs }
            if (abs(fa) < abs(fb)) {
                val tx = a; a = b; b = tx
                val tf = fa; fa = fb; fb = tf
            }
        }
        return b
    }

    private fun cleanComplex(z: ComplexNumber): ComplexNumber =
        ComplexNumber(cleanZero(z.re), if (abs(z.im) < 1e-8) 0.0 else z.im)

    private fun cleanZero(v: Double): Double = if (abs(v) < 1e-11) 0.0 else v

    private class ScalarFormulaParser(
        private val s: String,
        private val vars: Map<String, Double>,
        private val angleUnit: AngleUnit
    ) {
        private var pos = 0
        fun eof() = pos >= s.length
        fun peek(): Char? = s.getOrNull(pos)

        fun parseAddSub(): Double {
            var left = parseMulDiv()
            while (pos < s.length && (s[pos] == '+' || s[pos] == '-')) {
                val op = s[pos++]
                val right = parseMulDiv()
                left = if (op == '+') left + right else left - right
            }
            return left
        }

        private fun parseMulDiv(): Double {
            var left = parseUnary()
            while (pos < s.length) {
                when {
                    s[pos] == '*' -> { pos++; left *= parseUnary() }
                    s[pos] == '/' -> {
                        pos++
                        val r = parseUnary()
                        if (r == 0.0) throw ArithmeticException("Division by zero")
                        left /= r
                    }
                    s[pos] == '(' || s[pos].isLetter() -> left *= parseUnary()
                    else -> break
                }
            }
            return left
        }

        private fun parseUnary(): Double {
            if (pos < s.length && s[pos] == '+') { pos++; return parseUnary() }
            if (pos < s.length && s[pos] == '-') { pos++; return -parseUnary() }
            return parsePower()
        }

        private fun parsePower(): Double {
            val base = parsePrimary()
            return if (pos < s.length && s[pos] == '^') {
                pos++
                base.pow(parseUnary())
            } else base
        }

        private fun parsePrimary(): Double {
            if (eof()) throw IllegalArgumentException("Unexpected end of formula")
            val ch = s[pos]
            if (ch == '(') {
                pos++
                val v = parseAddSub()
                if (pos < s.length && s[pos] == ')') pos++
                return v
            }
            if (ch.isDigit() || ch == '.') {
                val start = pos
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                return s.substring(start, pos).toDouble()
            }
            if (ch.isLetter()) {
                val funcs = listOf("asin", "acos", "atan", "sqrt", "sin", "cos", "tan", "log", "abs", "exp", "ln", "pi")
                val rem = s.substring(pos)
                val fn = funcs.firstOrNull { rem.startsWith(it, ignoreCase = true) }
                if (fn != null) {
                    pos += fn.length
                    if (fn.equals("pi", true)) return PI
                    val arg = if (pos < s.length && s[pos] == '(') {
                        pos++
                        val v = parseAddSub()
                        if (pos < s.length && s[pos] == ')') pos++
                        v
                    } else parseUnary()
                    return evalFunc(fn.lowercase(), arg)
                }
                val vName = s[pos++].toString()
                if (vName == "e" && !vars.containsKey("e")) return E
                return vars[vName] ?: throw IllegalArgumentException("Missing value for variable '$vName'")
            }
            throw IllegalArgumentException("Unexpected character: $ch")
        }

        private fun toRad(a: Double) = when (angleUnit) {
            AngleUnit.RAD -> a
            AngleUnit.DEG -> Math.toRadians(a)
            AngleUnit.GRAD -> a * PI / 200.0
        }

        private fun fromRad(r: Double) = when (angleUnit) {
            AngleUnit.RAD -> r
            AngleUnit.DEG -> Math.toDegrees(r)
            AngleUnit.GRAD -> r * 200.0 / PI
        }

        private fun evalFunc(fn: String, x: Double): Double = when (fn) {
            "sin" -> sin(toRad(x))
            "cos" -> cos(toRad(x))
            "tan" -> tan(toRad(x))
            "asin" -> fromRad(asin(x))
            "acos" -> fromRad(acos(x))
            "atan" -> fromRad(atan(x))
            "sqrt" -> sqrt(x)
            "log" -> log10(x)
            "ln" -> ln(x)
            "exp" -> exp(x)
            "abs" -> abs(x)
            else -> throw IllegalArgumentException("Unknown function: $fn")
        }
    }
}
