package com.numera.calc.engine

import com.numera.calc.model.AngleUnit
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class Phase3EnginesTest {

    @Test
    fun matrixDetInverseAndSingularDetection() {
        val a = MatrixData(2, 2, listOf(listOf(4.0, 7.0), listOf(2.0, 6.0)))
        assertEquals(10.0, MatrixEngine.determinant(a), 1e-9)

        val inv = MatrixEngine.inverse(a)
        val prod = MatrixEngine.multiply(a, inv)
        assertEquals(1.0, prod[0, 0], 1e-9)
        assertEquals(0.0, prod[0, 1], 1e-9)
        assertEquals(0.0, prod[1, 0], 1e-9)
        assertEquals(1.0, prod[1, 1], 1e-9)

        val singular = MatrixData(2, 2, listOf(listOf(1.0, 2.0), listOf(2.0, 4.0)))
        assertEquals(0.0, MatrixEngine.determinant(singular), 1e-9)
        assertThrows(ArithmeticException::class.java) { MatrixEngine.inverse(singular) }
    }

    @Test
    fun vectorDotCrossUnitAndAngle() {
        val i = VectorData(3, listOf(1.0, 0.0, 0.0))
        val j = VectorData(3, listOf(0.0, 1.0, 0.0))
        assertEquals(0.0, VectorEngine.dot(i, j), 1e-9)
        assertEquals(90.0, VectorEngine.angleBetween(i, j, AngleUnit.DEG), 1e-9)

        val k = VectorEngine.cross(i, j)
        assertEquals(listOf(0.0, 0.0, 1.0), k.components)

        val u = VectorEngine.normalize(VectorData(2, listOf(3.0, 4.0)))
        assertEquals(0.6, u.x, 1e-9)
        assertEquals(0.8, u.y, 1e-9)
    }

    @Test
    fun oneVarFiveNumberSummaryAndRegressions() {
        val pts = listOf(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0).map { StatDataPoint(it) }
        val st = StatisticsEngine.computeOneVar(pts)
        assertEquals(5.0, st.mean, 1e-9)
        assertEquals(2.0, st.popStdDev, 1e-9)
        assertEquals(2.0, st.min, 1e-9)
        assertEquals(4.5, st.median, 1e-9)
        assertEquals(9.0, st.max, 1e-9)

        // Perfect quadratic y = 1 + 2x + 3x^2
        val quadPts = listOf(1.0, 2.0, 3.0, 4.0).map { x -> StatDataPoint(x, 1.0 + 2.0 * x + 3.0 * x * x) }
        val quad = StatisticsEngine.computeRegression(quadPts, RegressionModel.QUADRATIC)
        assertEquals(1.0, quad.a, 1e-6)
        assertEquals(2.0, quad.b, 1e-6)
        assertEquals(3.0, quad.c!!, 1e-6)
        assertEquals(1.0, quad.rSquared, 1e-6)
        assertEquals(86.0, quad.predictY(5.0), 1e-5)

        // Power regression y = 2 * x^3
        val powPts = listOf(1.0, 2.0, 3.0, 4.0).map { x -> StatDataPoint(x, 2.0 * x * x * x) }
        val pow = StatisticsEngine.computeRegression(powPts, RegressionModel.POWER)
        assertEquals(2.0, pow.a, 1e-6)
        assertEquals(3.0, pow.b, 1e-6)
        assertEquals(3.0, pow.predictX(54.0).first(), 1e-5)
    }

    @Test
    fun distributionsNormalAcklamBinomialAndPoisson() {
        val z975 = DistributionEngine.inverseStandardNormalAcklam(0.975)
        assertEquals(1.95996398, z975, 1e-6)

        val cdf95 = DistributionEngine.normalCdf(-1.959964, 1.959964, 0.0, 1.0)
        assertEquals(0.95, cdf95, 1e-5)

        // Binomial(n=10, p=0.5, k=5) = 252 / 1024 = 0.24609375
        assertEquals(0.24609375, DistributionEngine.binomialPdf(5, 10, 0.5), 1e-7)

        // Poisson(lambda=2, k=0) = e^-2
        assertEquals(kotlin.math.exp(-2.0), DistributionEngine.poissonPdf(0, 2.0), 1e-7)
    }

    @Test
    fun spreadsheetTopoRecalcCircularDetectionAndRelativeAbsoluteShift() {
        val cells = mapOf(
            CellCoord(0, 0) to "10",
            CellCoord(0, 1) to "20",
            CellCoord(0, 2) to "=Sum(A1:A2)",
            CellCoord(1, 0) to "=A3+\$A\$1"
        )
        val res = SpreadsheetEngine.recalculate(cells)
        assertEquals(30.0, (res.evaluated[CellCoord(0, 2)] as CellEvalResult.Number).value, 1e-9)
        assertEquals(40.0, (res.evaluated[CellCoord(1, 0)] as CellEvalResult.Number).value, 1e-9)

        // Shift formula with mixed relative & absolute ref
        assertEquals("=B2+\$A\$1", SpreadsheetEngine.shiftFormula("=A1+\$A\$1", dCol = 1, dRow = 1))

        // Circular reference detection
        val circ = mapOf(
            CellCoord(0, 0) to "=B1+1",
            CellCoord(1, 0) to "=A1+1"
        )
        val circRes = SpreadsheetEngine.recalculate(circ)
        assertEquals(CellEvalResult.Error("#CIRC!"), circRes.evaluated[CellCoord(0, 0)])
        assertEquals(CellEvalResult.Error("#CIRC!"), circRes.evaluated[CellCoord(1, 0)])
    }

    @Test
    fun ratioExactFractionAndMathBoxSimulators() {
        // 3 : 4 = X : 10 -> X = 30/4 = 15/2
        val r1 = RatioEngine.solve(RatioTemplate.SOLVE_C, "3", "4", "10")
        assertEquals(BigRational.of(15, 2), r1.exactFraction)

        // 3 : 4 = 9 : X -> X = 12
        val r2 = RatioEngine.solve(RatioTemplate.SOLVE_D, "3", "4", "9")
        assertEquals(BigRational.of(12, 1), r2.exactFraction)

        val dice = MathBoxEngine.simulateDice(2, 200, Random(42))
        assertEquals(200, dice.rows.sumOf { it.count })
        assertEquals(11, dice.rows.size) // sums 2..12

        val coins = MathBoxEngine.simulateCoins(3, 150, Random(7))
        assertEquals(150, coins.rows.sumOf { it.count })
        assertEquals(4, coins.rows.size) // 0..3 heads
    }
}
