package com.numera.calc.engine

import com.numera.calc.model.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class Phase2EnginesTest {

    @Test
    fun gaussKronrodDefiniteIntegralMatchesExactValue() {
        // ∫_0^π sin(x) dx = 2.0
        val res = NumericalCalculus.integrateGaussKronrod(0.0, PI) { x -> sin(x) }
        assertEquals(2.0, res, 1e-9)
    }

    @Test
    fun centralDifferenceDerivativeIsAccurate() {
        // d/dx (x^3) at x = 2 is 12.0
        val deriv = NumericalCalculus.differentiateCentral(2.0) { x -> x * x * x }
        assertEquals(12.0, deriv, 1e-8)
    }

    @Test
    fun productEvaluatorComputesFactorialAndGuardsLargeLoops() {
        val fact5 = NumericalCalculus.evaluateProduct(1, 5) { i -> ExactValue.fromLong(i.toLong()) }
        assertEquals(ExactValue.fromLong(120), fact5)

        assertThrows(ArithmeticException::class.java) {
            NumericalCalculus.evaluateSummation(1, 1_000_000) { ExactValue.ONE }
        }
    }

    @Test
    fun linearSystemDetectsUniqueInfiniteAndNoSolution() {
        val unique = EquationSolver.solveLinearSystem(
            listOf(listOf(2.0, 1.0), listOf(1.0, -1.0)),
            listOf(5.0, 1.0)
        )
        assertTrue(unique is LinearSystemResult.Unique)
        val vals = (unique as LinearSystemResult.Unique).values
        assertEquals(2.0, vals[0], 1e-9)
        assertEquals(1.0, vals[1], 1e-9)

        val noSol = EquationSolver.solveLinearSystem(
            listOf(listOf(1.0, 1.0), listOf(2.0, 2.0)),
            listOf(3.0, 7.0)
        )
        assertEquals(LinearSystemResult.NoSolution, noSol)

        val infSol = EquationSolver.solveLinearSystem(
            listOf(listOf(1.0, 1.0), listOf(2.0, 2.0)),
            listOf(3.0, 6.0)
        )
        assertEquals(LinearSystemResult.InfiniteSolutions, infSol)
    }

    @Test
    fun polynomialSolverFindsRootsAndQuadraticVertex() {
        // x^2 - 4x + 5 = 0 -> 2 ± i, vertex (2, 1)
        val res = EquationSolver.solvePolynomial(listOf(1.0, -4.0, 5.0))
        assertEquals(2, res.roots.size)
        assertEquals(2.0, res.roots[0].re, 1e-6)
        assertEquals(1.0, kotlin.math.abs(res.roots[0].im), 1e-6)
        assertEquals(1, res.extrema.size)
        assertEquals(2.0, res.extrema[0].x, 1e-9)
        assertEquals(1.0, res.extrema[0].y, 1e-9)
    }

    @Test
    fun inequalityModeRendersCompoundIntervals() {
        // (x + 2)(x - 1)(x - 3) = x^3 - 2x^2 - 5x + 6 < 0 -> x < -2, 1 < x < 3
        val res = EquationSolver.solveInequality(listOf(1.0, -2.0, -5.0, 6.0), InequalityOp.LT)
        assertTrue(res.solutionText.contains("x < -2"))
        assertTrue(res.solutionText.contains("1 < x < 3"))
    }

    @Test
    fun numericSolverSolvesCompoundInterestForTime() {
        // 2000 = 1000*(1+0.1)^t -> t = ln(2)/ln(1.1) ≈ 7.27254
        val res = EquationSolver.solveNumericEquation(
            equation = "A = P*(1+r)^t",
            targetVar = "t",
            knownVars = mapOf("A" to 2000.0, "P" to 1000.0, "r" to 0.1),
            initialGuess = 5.0,
            angleUnit = AngleUnit.DEG
        )
        assertEquals(7.272540897, res.root, 1e-5)
    }

    @Test
    fun complexPolarAndRectangularConversions() {
        val z = ComplexEngine.evaluate("3+4i", AngleUnit.DEG)
        assertEquals(5.0, z.modulus, 1e-9)
        assertEquals(53.13010235, z.argument(AngleUnit.DEG), 1e-5)
        val fromPol = ComplexEngine.evaluate("10∠60", AngleUnit.DEG)
        assertEquals(5.0, fromPol.re, 1e-6)
        assertEquals(8.660254, fromPol.im, 1e-5)
    }

    @Test
    fun baseN32BitTwosComplementAndBitwiseOps() {
        assertEquals(0xFF, BaseNEngine.evaluate("F0 OR 0F", NumberBase.HEX))
        assertEquals(0x00, BaseNEngine.evaluate("F0 AND 0F", NumberBase.HEX))
        assertEquals(-1, BaseNEngine.evaluate("NOT 0", NumberBase.DEC))
        assertEquals("FFFFFFFF", BaseNEngine.formatValue(-1, NumberBase.HEX))
        assertFalse(BaseNEngine.isDigitValidForBase("A", NumberBase.DEC))
        assertTrue(BaseNEngine.isDigitValidForBase("F", NumberBase.HEX))
        assertFalse(BaseNEngine.isDigitValidForBase("2", NumberBase.BIN))
    }

    @Test
    fun globalSettingsFormattingWorks() {
        val settings = CalcSettings(
            numberFormatType = NumberFormatType.FIX,
            numberFormatDigits = 2,
            decimalMark = DecimalMark.COMMA,
            digitSeparator = true
        )
        assertEquals("1 234,57", FormatEngine.formatDouble(1234.567, settings))
    }
}
