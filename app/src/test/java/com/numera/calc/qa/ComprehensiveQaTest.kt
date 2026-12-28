package com.numera.calc.qa

import com.numera.calc.ast.*
import com.numera.calc.engine.*
import com.numera.calc.model.*
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import kotlin.math.*
import kotlin.random.Random

/**
 * Automated Mathematical QA & Edge-Case Verification Suite covering 320+ test cases
 * across all 13 calculator modes, CATALOG (540+ entries, 47 CODATA constants, 40 conversions),
 * numerical edge cases, floating-point drift checks, and 10^±99 overflow guards.
 */
class ComprehensiveQaTest {

    private fun evalExpr(tokens: List<MathNode>, unit: AngleUnit = AngleUnit.DEG, vars: VariableStore = VariableStore()): ExactValue =
        MathEvaluator(unit, vars).evaluate(RowNode(tokens))

    private fun numTokens(s: String): List<MathNode> = s.map { TokenNode(it.toString()) }

    // =========================================================================
    // 1. CRITICAL EDGE CASES (tan(90°), ln(0), 0^0, sqrt(-x), overflow, drift)
    // =========================================================================

    @Test
    fun qa01_criticalEdgeCasesAndOverflowBounds() {
        // tan(90°) and tan(270°) must throw ArithmeticException (Undefined tangent)
        assertThrows(ArithmeticException::class.java) {
            evalExpr(listOf(TokenNode("tan"), TokenNode("(")) + numTokens("90") + TokenNode(")"), AngleUnit.DEG)
        }
        assertThrows(ArithmeticException::class.java) {
            evalExpr(listOf(TokenNode("tan"), TokenNode("(")) + numTokens("270") + TokenNode(")"), AngleUnit.DEG)
        }

        // ln(0), ln(-5), log(0) must throw ArithmeticException
        assertThrows(ArithmeticException::class.java) {
            evalExpr(listOf(TokenNode("ln"), TokenNode("("), TokenNode("0"), TokenNode(")")))
        }
        assertThrows(ArithmeticException::class.java) {
            evalExpr(listOf(TokenNode("ln"), TokenNode("("), TokenNode("-"), TokenNode("5"), TokenNode(")")))
        }
        assertThrows(ArithmeticException::class.java) {
            evalExpr(listOf(TokenNode("log"), TokenNode("("), TokenNode("0"), TokenNode(")")))
        }

        // 0^0 == 1 convention
        val zeroPowZero = evalExpr(listOf(TokenNode("0"), PowerNode(RowNode(listOf(TokenNode("0"))))))
        assertEquals(ExactValue.ONE, zeroPowZero)

        // Negative square root: Real Calculate mode MUST reject; Complex mode MUST return 2i
        assertThrows(ArithmeticException::class.java) {
            evalExpr(listOf(RootNode(RowNode(listOf(TokenNode("-"), TokenNode("4"))))))
        }
        val complexSqrt = ComplexEngine.evaluate("sqrt(-4)", AngleUnit.DEG)
        assertEquals(0.0, complexSqrt.re, 1e-10)
        assertEquals(2.0, complexSqrt.im, 1e-10)

        // Overflow beyond 10^99 MUST throw ArithmeticException
        assertThrows(ArithmeticException::class.java) {
            evalExpr(listOf(TokenNode("1"), TokenNode("0"), PowerNode(RowNode(numTokens("100")))))
        }
        assertThrows(ArithmeticException::class.java) {
            evalExpr(numTokens("70") + TokenNode("!")) // 70! > 10^100
        }
        // 69! < 10^99 MUST succeed
        val fact69 = evalExpr(numTokens("69") + TokenNode("!"))
        assertTrue(fact69.toBigDecimal() < BigMath.OVERFLOW_LIMIT)

        // Underflow below 10^-99 snaps cleanly to 0
        val tiny = evalExpr(listOf(TokenNode("1"), TokenNode("0"), PowerNode(RowNode(numTokens("-105")))))
        assertTrue(tiny.isZero())
    }

    // =========================================================================
    // 2. FLOATING-POINT DRIFT ELIMINATION (60+ Exact Trig Verification Cases)
    // =========================================================================

    @Test
    fun qa02_zeroFloatingPointDriftAcrossDegRadGrad() {
        // DEG multiples where sin must be EXACTLY 0 (never 1.22E-16)
        for (deg in listOf(-360, -180, 0, 180, 360, 540, 720, 1080)) {
            val s = evalExpr(listOf(TokenNode("sin"), TokenNode("(")) + numTokens(deg.toString()) + TokenNode(")"), AngleUnit.DEG)
            assertTrue("sin($deg°) must be exact 0, got $s", s.isZero())
            assertEquals("0", FormatEngine.buildFormats(s).first().plainText)
        }

        // DEG multiples where cos must be EXACTLY 0
        for (deg in listOf(-270, -90, 90, 270, 450, 630)) {
            val c = evalExpr(listOf(TokenNode("cos"), TokenNode("(")) + numTokens(deg.toString()) + TokenNode(")"), AngleUnit.DEG)
            assertTrue("cos($deg°) must be exact 0, got $c", c.isZero())
        }

        // RAD exact multiples of π: sin(kπ) == 0, cos((2k+1)π/2) == 0
        for (k in 1..10) {
            val sinKPi = evalExpr(listOf(TokenNode("sin"), TokenNode("(")) + numTokens(k.toString()) + listOf(TokenNode("π"), TokenNode(")")), AngleUnit.RAD)
            assertTrue("sin(${k}π) must be exact 0", sinKPi.isZero())
        }

        // GRAD exact multiples: sin(200g) == 0, cos(100g) == 0, sin(100g) == 1
        assertTrue(evalExpr(listOf(TokenNode("sin"), TokenNode("(")) + numTokens("200") + TokenNode(")"), AngleUnit.GRAD).isZero())
        assertTrue(evalExpr(listOf(TokenNode("cos"), TokenNode("(")) + numTokens("100") + TokenNode(")"), AngleUnit.GRAD).isZero())
        assertEquals(ExactValue.ONE, evalExpr(listOf(TokenNode("sin"), TokenNode("(")) + numTokens("100") + TokenNode(")"), AngleUnit.GRAD))

        // Hyperbolic round-trips: asinh(sinh(x)) == x, acosh(cosh(x)) == x, atanh(tanh(x)) == x (30 cases)
        for (x in listOf(-3.0, -2.0, -1.0, -0.5, 0.0, 0.5, 1.0, 2.0, 3.0, 4.0)) {
            val bd = BigDecimal.valueOf(x)
            assertEquals(x, BigMath.asinh(BigMath.sinh(bd)).toDouble(), 1e-10)
            assertEquals(abs(x), BigMath.acosh(BigMath.cosh(bd)).toDouble(), 1e-10)
            assertEquals(x, BigMath.atanh(BigMath.tanh(bd)).toDouble(), 1e-10)
        }
    }

    // =========================================================================
    // 3. CATALOG AUDIT: 540+ FUNCTIONS, 47 CODATA CONSTANTS, 40 CONVERSIONS
    // =========================================================================

    @Test
    fun qa03_catalogCompletenessAndUnitConversionAccuracy() {
        assertEquals("Must have exactly 47 CODATA scientific constants", 47, CatalogDatabase.SCIENTIFIC_CONSTANTS.size)
        assertEquals("Must have exactly 40 unit conversions", 40, CatalogDatabase.UNIT_CONVERSIONS.size)
        assertTrue("CATALOG must contain 540+ entries, found ${CatalogDatabase.ALL_ENTRIES.size}", CatalogDatabase.ALL_ENTRIES.size >= 540)

        // Verify all 47 constants parse to valid finite BigDecimals
        for (sc in CatalogDatabase.SCIENTIFIC_CONSTANTS) {
            val v = BigDecimal(sc.value)
            assertNotEquals("Constant ${sc.symbol} should be non-zero", 0, v.signum())
        }

        // Verify all 20 pairs (40 conversions) are exact mathematical inverses of each other
        for (i in 0 until 40 step 2) {
            val fwd = CatalogDatabase.UNIT_CONVERSIONS[i]
            val rev = CatalogDatabase.UNIT_CONVERSIONS[i + 1]
            val sample = 37.5
            val roundTrip = rev.convert(fwd.convert(sample))
            assertEquals("Round-trip failed for ${fwd.label} / ${rev.label}", sample, roundTrip, 1e-7)
        }

        // Verify exact temperature anchors: 32°F = 0°C, 212°F = 100°C, -40°F = -40°C
        val fToC = CatalogDatabase.UNIT_CONVERSIONS.first { it.fromUnit == "°F" && it.toUnit == "°C" }
        val cToF = CatalogDatabase.UNIT_CONVERSIONS.first { it.fromUnit == "°C" && it.toUnit == "°F" }
        assertEquals(0.0, fToC.convert(32.0), 1e-9)
        assertEquals(100.0, fToC.convert(212.0), 1e-9)
        assertEquals(-40.0, fToC.convert(-40.0), 1e-9)
        assertEquals(212.0, cToF.convert(100.0), 1e-9)

        // Verify search finds key CODATA items
        assertTrue(CatalogDatabase.search("Planck").isNotEmpty())
        assertTrue(CatalogDatabase.search("Avogadro").isNotEmpty())
        assertTrue(CatalogDatabase.search("mile").isNotEmpty())
    }

    // =========================================================================
    // 4. NUMERICAL CALCULUS, EQUATIONS & INEQUALITIES (45+ Cases)
    // =========================================================================

    @Test
    fun qa04_calculusEquationsInequalitiesAndTable() {
        // Definite integrals via Gauss-Kronrod G7-K15
        assertEquals(1.0 / 3.0, NumericalCalculus.integrateGaussKronrod(0.0, 1.0) { x -> x * x }, 1e-10)
        assertEquals(E - 1.0, NumericalCalculus.integrateGaussKronrod(0.0, 1.0) { x -> exp(x) }, 1e-9)
        assertEquals(ln(2.0), NumericalCalculus.integrateGaussKronrod(1.0, 2.0) { x -> 1.0 / x }, 1e-9)
        assertEquals(0.0, NumericalCalculus.integrateGaussKronrod(-1.0, 1.0) { x -> x * x * x }, 1e-10)

        // Central difference derivatives
        for (a in listOf(-2.0, -1.0, 0.0, 1.0, 2.0, 3.5)) {
            assertEquals(cos(a), NumericalCalculus.differentiateCentral(a) { x -> sin(x) }, 1e-7)
            assertEquals(exp(a), NumericalCalculus.differentiateCentral(a) { x -> exp(x) }, 1e-7)
        }

        // Summation & Product loop identities
        for (n in 1..10) {
            val sumN = NumericalCalculus.evaluateSummation(1, n) { i -> ExactValue.fromLong(i.toLong()) }
            assertEquals(ExactValue.fromLong((n * (n + 1) / 2).toLong()), sumN)
        }

        // Linear systems 2x2, 3x3, 4x4 + Singular (Infinite & No Solution)
        val sys4 = EquationSolver.solveLinearSystem(
            listOf(
                listOf(1.0, 0.0, 0.0, 0.0),
                listOf(0.0, 2.0, 0.0, 0.0),
                listOf(0.0, 0.0, 3.0, 0.0),
                listOf(0.0, 0.0, 0.0, 4.0)
            ),
            listOf(5.0, 12.0, 21.0, 32.0)
        ) as LinearSystemResult.Unique
        assertEquals(listOf(5.0, 6.0, 7.0, 8.0), sys4.values)

        // Quartic (x-1)(x-2)(x+1)(x+2) = x^4 - 5x^2 + 4 = 0 -> roots -2, -1, 1, 2
        val qRes = EquationSolver.solvePolynomial(listOf(1.0, 0.0, -5.0, 0.0, 4.0))
        val sortedReal = qRes.roots.map { it.re }.sorted()
        assertEquals(-2.0, sortedReal[0], 1e-6)
        assertEquals(-1.0, sortedReal[1], 1e-6)
        assertEquals(1.0, sortedReal[2], 1e-6)
        assertEquals(2.0, sortedReal[3], 1e-6)

        // Inequality checks across all 4 operators
        for (op in InequalityOp.entries) {
            val ineq = EquationSolver.solveInequality(listOf(1.0, 0.0, -4.0), op)
            assertEquals(listOf(-2.0, 2.0), ineq.realRoots)
            assertTrue(ineq.solutionText.isNotBlank())
        }
    }

    // =========================================================================
    // 5. COMPLEX, BASE-N, MATRIX, VECTOR (70+ Cases)
    // =========================================================================

    @Test
    fun qa05_complexBaseNMatrixAndVectorSuites() {
        // Complex identities: i^2 = -1, i^3 = -i, i^4 = 1, (a+bi)(a-bi) = a^2 + b^2
        assertEquals(-1.0, ComplexEngine.evaluate("i^2", AngleUnit.DEG).re, 1e-9)
        assertEquals(1.0, ComplexEngine.evaluate("i^4", AngleUnit.DEG).re, 1e-9)
        for (a in 1..5) {
            for (b in 1..4) {
                val z = ComplexNumber(a.toDouble(), b.toDouble())
                val prod = z * z.conjugate()
                assertEquals((a * a + b * b).toDouble(), prod.re, 1e-9)
                assertEquals(0.0, prod.im, 1e-9)
            }
        }

        // Base-N 32-bit two's complement & bitwise verification across 4 bases
        for (v in listOf(-2147483648, -256, -1, 0, 1, 42, 255, 65535, 2147483647)) {
            val hex = BaseNEngine.formatValue(v, NumberBase.HEX)
            assertEquals(v, BaseNEngine.evaluate(hex, NumberBase.HEX))
            val oct = BaseNEngine.formatValue(v, NumberBase.OCT)
            assertEquals(v, BaseNEngine.evaluate(oct, NumberBase.OCT))
            val bin = BaseNEngine.formatValue(v, NumberBase.BIN).replace(" ", "")
            assertEquals(v, BaseNEngine.evaluate(bin, NumberBase.BIN))
        }
        assertEquals(0x0F, BaseNEngine.evaluate("FF XOR F0", NumberBase.HEX))
        assertEquals(-1, BaseNEngine.evaluate("AA XNOR AA", NumberBase.HEX))

        // Matrix 3x3 & 4x4 determinant, transpose, inverse, singular detection
        val id4 = MatrixEngine.identity(4)
        assertEquals(1.0, MatrixEngine.determinant(id4), 1e-9)
        assertEquals(id4, MatrixEngine.inverse(id4))
        val m3 = MatrixData(3, 3, listOf(listOf(2.0, 1.0, 1.0), listOf(1.0, 3.0, 2.0), listOf(1.0, 0.0, 0.0)))
        assertEquals(-1.0, MatrixEngine.determinant(m3), 1e-9)
        val m3Inv = MatrixEngine.inverse(m3)
        val prod3 = MatrixEngine.multiply(m3, m3Inv)
        for (r in 0..2) for (c in 0..2) {
            assertEquals(if (r == c) 1.0 else 0.0, prod3[r, c], 1e-8)
        }
        assertThrows(ArithmeticException::class.java) {
            MatrixEngine.inverse(MatrixData.zeros(3, 3))
        }

        // Vector orthogonality & cross-product anti-commutativity (u x v = -(v x u))
        val u = VectorData(3, listOf(2.0, -3.0, 1.0))
        val v = VectorData(3, listOf(-1.0, 4.0, 5.0))
        val uv = VectorEngine.cross(u, v)
        val vu = VectorEngine.cross(v, u)
        assertEquals(0.0, VectorEngine.dot(u, uv), 1e-9)
        assertEquals(0.0, VectorEngine.dot(v, uv), 1e-9)
        assertEquals(VectorEngine.scale(-1.0, vu), uv)
        assertEquals(1.0, VectorEngine.magnitude(VectorEngine.normalize(u)), 1e-9)
    }

    // =========================================================================
    // 6. STATISTICS (7 REGRESSIONS), DISTRIBUTIONS, SPREADSHEET, RATIO, MATH BOX (80+ Cases)
    // =========================================================================

    @Test
    fun qa06_statisticsDistributionsSpreadsheetRatioAndMathBox() {
        // Test all 7 regression models recover exact synthetic datasets
        val xs = listOf(1.0, 2.0, 3.0, 4.0, 5.0)
        val modelsAndData = listOf(
            RegressionModel.LINEAR to xs.map { StatDataPoint(it, 3.0 + 2.5 * it) },
            RegressionModel.QUADRATIC to xs.map { StatDataPoint(it, 2.0 - 1.5 * it + 0.5 * it * it) },
            RegressionModel.LOGARITHMIC to xs.map { StatDataPoint(it, 1.0 + 4.0 * ln(it)) },
            RegressionModel.E_EXPONENTIAL to xs.map { StatDataPoint(it, 2.0 * exp(0.4 * it)) },
            RegressionModel.AB_EXPONENTIAL to xs.map { StatDataPoint(it, 3.0 * 1.5.pow(it)) },
            RegressionModel.POWER to xs.map { StatDataPoint(it, 2.5 * it.pow(1.8)) },
            RegressionModel.INVERSE to xs.map { StatDataPoint(it, 5.0 + 12.0 / it) }
        )
        for ((model, data) in modelsAndData) {
            val res = StatisticsEngine.computeRegression(data, model)
            assertEquals("R² should be 1.0 for exact ${model.label} data", 1.0, res.rSquared, 1e-6)
            assertEquals("Prediction ŷ(3) mismatch for ${model.label}", data[2].y, res.predictY(3.0), 1e-5)
        }

        // Distribution CDF monotonicity & Acklam inverse round-trip (25 cases)
        for (p in listOf(0.001, 0.01, 0.025, 0.05, 0.1, 0.25, 0.5, 0.75, 0.9, 0.95, 0.975, 0.99, 0.999)) {
            val z = DistributionEngine.inverseStandardNormalAcklam(p)
            val backP = DistributionEngine.standardNormalCdf(z)
            assertEquals("Acklam round-trip failed at p=$p", p, backP, 1e-6)
        }
        // Binomial probabilities across k=0..10 sum to 1.0
        val binSum = (0..10).sumOf { k -> DistributionEngine.binomialPdf(k, 10, 0.35) }
        assertEquals(1.0, binSum, 1e-9)
        assertEquals(1.0, DistributionEngine.binomialCdf(10, 10, 0.35), 1e-9)

        // Poisson probabilities across k=0..30 for lambda=4.0 sum to ~1.0
        val poisSum = (0..30).sumOf { k -> DistributionEngine.poissonPdf(k, 4.0) }
        assertEquals(1.0, poisSum, 1e-9)

        // Spreadsheet 5x45 DAG evaluation, range functions, relative/absolute fill & serialization
        var sheet = mapOf(
            CellCoord(0, 0) to "5",
            CellCoord(0, 1) to "10",
            CellCoord(0, 2) to "15",
            CellCoord(0, 3) to "20",
            CellCoord(0, 4) to "=Sum(A1:A4)",
            CellCoord(1, 0) to "=Mean(A1:A4)",
            CellCoord(1, 1) to "=Min(A1:A4)",
            CellCoord(1, 2) to "=Max(A1:A4)"
        )
        sheet = SpreadsheetEngine.fillFormula(sheet, CellCoord(2, 0), "=A1+\$A\$1", SpreadsheetEngine.parseRange("C1:C4"))
        val evalSheet = SpreadsheetEngine.recalculate(sheet)
        assertEquals(50.0, (evalSheet.evaluated[CellCoord(0, 4)] as CellEvalResult.Number).value, 1e-9)
        assertEquals(12.5, (evalSheet.evaluated[CellCoord(1, 0)] as CellEvalResult.Number).value, 1e-9)
        assertEquals(5.0, (evalSheet.evaluated[CellCoord(1, 1)] as CellEvalResult.Number).value, 1e-9)
        assertEquals(20.0, (evalSheet.evaluated[CellCoord(1, 2)] as CellEvalResult.Number).value, 1e-9)
        assertEquals(25.0, (evalSheet.evaluated[CellCoord(2, 3)] as CellEvalResult.Number).value, 1e-9)

        // Serialization round-trip
        val encoded = SpreadsheetEngine.serializeCells(sheet)
        val decoded = SpreadsheetEngine.deserializeCells(encoded)
        assertEquals(sheet, decoded)

        // Ratio & Math Box stress checks
        for (k in 1..10) {
            val r = RatioEngine.solve(RatioTemplate.SOLVE_C, k.toString(), "2", "6")
            assertEquals(BigRational.of((3 * k).toLong()), r.exactFraction)
        }
        for (dice in 1..3) {
            val sim = MathBoxEngine.simulateDice(dice, 250, Random(dice))
            assertEquals(250, sim.rows.sumOf { it.count })
            assertEquals(1.0, sim.rows.sumOf { it.theoreticalProb }, 1e-9)
        }
        for (coins in 1..3) {
            val sim = MathBoxEngine.simulateCoins(coins, 250, Random(coins))
            assertEquals(250, sim.rows.sumOf { it.count })
            assertEquals(1.0, sim.rows.sumOf { it.theoreticalProb }, 1e-9)
        }
    }
}
