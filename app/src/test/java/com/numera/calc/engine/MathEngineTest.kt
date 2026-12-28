package com.numera.calc.engine

import com.numera.calc.ast.*
import com.numera.calc.model.AngleUnit
import com.numera.calc.model.DisplayFormat
import com.numera.calc.model.VariableStore
import org.junit.Assert.*
import org.junit.Test
import java.math.BigInteger

class MathEngineTest {

    private fun eval(row: RowNode, unit: AngleUnit = AngleUnit.DEG, vars: VariableStore = VariableStore()): ExactValue {
        return MathEvaluator(unit, vars).evaluate(row)
    }

    @Test
    fun exactTrigSin45ReturnsSqrt2Over2() {
        val expr = RowNode(listOf(TokenNode("sin"), TokenNode("("), TokenNode("4"), TokenNode("5"), TokenNode(")")))
        val res = eval(expr, AngleUnit.DEG)
        assertTrue(res is ExactValue.Radical)
        val rad = res as ExactValue.Radical
        assertEquals(BigRational.of(1, 2), rad.coeff)
        assertEquals(BigInteger.valueOf(2), rad.radicand)

        val formats = FormatEngine.buildFormats(res)
        assertEquals("√2/2", formats.first().plainText)
        assertTrue(formats.any { it.format == DisplayFormat.DECIMAL && it.plainText.startsWith("0.707106781") })
    }

    @Test
    fun exactFractionAndFormatCycling() {
        val expr = RowNode(
            listOf(
                FractionNode(
                    RowNode(listOf(TokenNode("5"))),
                    RowNode(listOf(TokenNode("3")))
                )
            )
        )
        val res = eval(expr)
        val formats = FormatEngine.buildFormats(res)
        assertTrue(formats.any { it.format == DisplayFormat.IMPROPER_FRAC && it.plainText == "5/3" })
        assertTrue(formats.any { it.format == DisplayFormat.MIXED_FRAC && it.plainText == "1 2/3" })
        assertTrue(formats.any { it.format == DisplayFormat.DECIMAL && it.plainText == "1.666666667" })
        assertTrue(formats.any { it.format == DisplayFormat.DMS && it.plainText == "1°40'0\"" })
    }

    @Test
    fun primeFactorizationWorks() {
        val res = ExactValue.fromLong(360)
        val formats = FormatEngine.buildFormats(res)
        val pf = formats.firstOrNull { it.format == DisplayFormat.PRIME_FACTOR }
        assertNotNull(pf)
        assertEquals("2^3×3^2×5", pf?.plainText)
    }

    @Test
    fun astCursorStepsIntoFractionAndDeletesCleanly() {
        val r1 = MathAstEditor.insertNode(RowNode(), CursorPath(), FractionNode())
        assertEquals(listOf(SlotStep(0, 0)), r1.cursor.steps)
        val r2 = MathAstEditor.backspace(r1.root, r1.cursor)
        assertTrue(r2.root.children.isEmpty())
        assertTrue(r2.cursor.steps.isEmpty())
    }

    @Test
    fun variablesAndUserFunctionEvaluation() {
        val fx = RowNode(listOf(TokenNode("x"), PowerNode(RowNode(listOf(TokenNode("2")))), TokenNode("+"), TokenNode("1")))
        val store = VariableStore(
            values = mapOf("A" to ExactValue.fromLong(4)),
            fxExpression = MathAstSerializer.serialize(fx)
        )
        val call = RowNode(listOf(TokenNode("f"), TokenNode("("), TokenNode("A"), TokenNode(")")))
        val res = eval(call, vars = store)
        assertEquals(ExactValue.fromLong(17), res)
    }
}
