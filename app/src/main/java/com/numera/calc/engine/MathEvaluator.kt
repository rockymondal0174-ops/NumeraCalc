package com.numera.calc.engine

import com.numera.calc.ast.*
import com.numera.calc.model.AngleUnit
import com.numera.calc.model.VariableStore
import java.math.BigDecimal
import java.math.BigInteger

class MathEvaluator(
    private val angleUnit: AngleUnit,
    private val variables: VariableStore
) {
    private sealed class Item {
        data class Value(val v: ExactValue) : Item()
        data class Op(val symbol: String) : Item()
        data class Func(val name: String) : Item()
        data object LParen : Item()
        data object RParen : Item()
        data object Factorial : Item()
        data object Percent : Item()
        data class Exponent(val expNode: RowNode) : Item()
    }

    fun evaluate(root: RowNode, localVars: Map<String, ExactValue> = emptyMap(), depth: Int = 0): ExactValue {
        if (depth > 8) throw IllegalStateException("Recursion limit exceeded")
        if (root.children.isEmpty()) throw IllegalArgumentException("Empty expression")
        val items = tokenizeRow(root, localVars, depth)
        val parser = ExprParser(items, localVars, depth)
        val result = parser.parseExpression()
        if (parser.hasRemaining()) throw IllegalArgumentException("Syntax Error")
        if (depth == 0) {
            val decCheck = result.toBigDecimal()
            val bounded = BigMath.checkRange(decCheck)
            if (bounded.signum() == 0 && !result.isZero()) return ExactValue.ZERO
        }
        return result
    }

    private fun tokenizeRow(row: RowNode, localVars: Map<String, ExactValue>, depth: Int): List<Item> {
        val raw = mutableListOf<Item>()
        val numBuffer = StringBuilder()

        fun flushNumber() {
            if (numBuffer.isNotEmpty()) {
                val str = numBuffer.toString()
                numBuffer.clear()
                if (str.count { it == '.' } > 1 || str == ".") {
                    throw IllegalArgumentException("Invalid number: $str")
                }
                val bd = BigDecimal(str)
                val exact = if (str.length <= 12) {
                    ExactValue.Rational(BigRational.fromBigDecimal(bd))
                } else {
                    ExactValue.fromBigDecimal(bd)
                }
                raw.add(Item.Value(exact))
            }
        }

        for (node in row.children) {
            when (node) {
                is TokenNode -> {
                    val t = node.text
                    if (t.length == 1 && (t[0].isDigit() || t[0] == '.')) {
                        numBuffer.append(t)
                    } else {
                        flushNumber()
                        when (t) {
                            "+", "-", "−", "×", "*", "÷", "/", "P", "C", "nPr", "nCr", "×10^" -> {
                                val norm = when (t) {
                                    "−" -> "-"
                                    "*" -> "×"
                                    "/" -> "÷"
                                    "nPr" -> "P"
                                    "nCr" -> "C"
                                    else -> t
                                }
                                raw.add(Item.Op(norm))
                            }
                            "(" -> raw.add(Item.LParen)
                            ")" -> raw.add(Item.RParen)
                            "!" -> raw.add(Item.Factorial)
                            "%" -> raw.add(Item.Percent)
                            "π" -> raw.add(Item.Value(ExactValue.PI))
                            "e" -> raw.add(Item.Value(ExactValue.fromBigDecimal(BigMath.E)))
                            "Ans" -> raw.add(Item.Value(variables.ans))
                            "sin", "cos", "tan", "sin⁻¹", "cos⁻¹", "tan⁻¹",
                            "log", "ln", "abs", "sinh", "cosh", "tanh", "sinh⁻¹", "cosh⁻¹", "tanh⁻¹", "f", "g" -> raw.add(Item.Func(t))
                            in VariableStore.USER_VARS -> {
                                val value = localVars[t] ?: variables.values[t] ?: ExactValue.ZERO
                                raw.add(Item.Value(value))
                            }
                            else -> {
                                val parsed = t.toBigDecimalOrNull()
                                    ?: throw IllegalArgumentException("Unknown token: $t")
                                raw.add(Item.Value(ExactValue.Rational(BigRational.fromBigDecimal(parsed))))
                            }
                        }
                    }
                }
                is FractionNode -> {
                    flushNumber()
                    val num = evaluate(node.numerator, localVars, depth + 1)
                    val den = evaluate(node.denominator, localVars, depth + 1)
                    raw.add(Item.Value(num / den))
                }
                is RootNode -> {
                    flushNumber()
                    val rad = evaluate(node.radicand, localVars, depth + 1)
                    val result = if (node.degree == null) {
                        ExactValue.exactSqrt(rad)
                    } else {
                        val deg = evaluate(node.degree, localVars, depth + 1)
                        if (deg.isZero()) throw ArithmeticException("Zero root index")
                        rad.pow(ExactValue.ONE / deg)
                    }
                    raw.add(Item.Value(result))
                }
                is PowerNode -> {
                    flushNumber()
                    raw.add(Item.Exponent(node.exponent))
                }
                is LogBaseNode -> {
                    flushNumber()
                    val base = evaluate(node.base, localVars, depth + 1)
                    val arg = evaluate(node.argument, localVars, depth + 1)
                    raw.add(Item.Value(evalLogBase(base, arg)))
                }
                is SigmaNode -> {
                    flushNumber()
                    val lo = toExactInt(evaluate(node.lower, localVars, depth + 1), "Lower bound must be integer")
                    val hi = toExactInt(evaluate(node.upper, localVars, depth + 1), "Upper bound must be integer")
                    val res = NumericalCalculus.evaluateSummation(lo, hi) { idx ->
                        evaluate(node.body, localVars + ("x" to ExactValue.fromLong(idx.toLong())), depth + 1)
                    }
                    raw.add(Item.Value(res))
                }
                is ProductNode -> {
                    flushNumber()
                    val lo = toExactInt(evaluate(node.lower, localVars, depth + 1), "Lower bound must be integer")
                    val hi = toExactInt(evaluate(node.upper, localVars, depth + 1), "Upper bound must be integer")
                    val res = NumericalCalculus.evaluateProduct(lo, hi) { idx ->
                        evaluate(node.body, localVars + ("x" to ExactValue.fromLong(idx.toLong())), depth + 1)
                    }
                    raw.add(Item.Value(res))
                }
                is IntegralNode -> {
                    flushNumber()
                    val a = evaluate(node.lower, localVars, depth + 1).toBigDecimal().toDouble()
                    val b = evaluate(node.upper, localVars, depth + 1).toBigDecimal().toDouble()
                    val resDouble = NumericalCalculus.integrateGaussKronrod(a, b) { x ->
                        evaluate(node.body, localVars + ("x" to ExactValue.Decimal(BigDecimal.valueOf(x))), depth + 1)
                            .toBigDecimal().toDouble()
                    }
                    raw.add(Item.Value(ExactValue.fromBigDecimal(BigDecimal.valueOf(resDouble))))
                }
                is DerivativeNode -> {
                    flushNumber()
                    val x0 = evaluate(node.atPoint, localVars, depth + 1).toBigDecimal().toDouble()
                    val deriv = NumericalCalculus.differentiateCentral(x0) { x ->
                        evaluate(node.body, localVars + ("x" to ExactValue.Decimal(BigDecimal.valueOf(x))), depth + 1)
                            .toBigDecimal().toDouble()
                    }
                    raw.add(Item.Value(ExactValue.fromBigDecimal(BigDecimal.valueOf(deriv))))
                }
                is RowNode -> {
                    flushNumber()
                    raw.add(Item.Value(evaluate(node, localVars, depth + 1)))
                }
            }
        }
        flushNumber()
        return insertImplicitMultiplication(raw)
    }

    private fun insertImplicitMultiplication(items: List<Item>): List<Item> {
        if (items.size <= 1) return items
        val out = mutableListOf<Item>()
        for (i in items.indices) {
            val cur = items[i]
            if (i > 0) {
                val prev = items[i - 1]
                val prevEndsValue = prev is Item.Value || prev is Item.RParen ||
                    prev is Item.Factorial || prev is Item.Percent || prev is Item.Exponent
                val curStartsValue = cur is Item.Value || cur is Item.LParen || cur is Item.Func
                if (prevEndsValue && curStartsValue) out.add(Item.Op("×"))
            }
            out.add(cur)
        }
        return out
    }

    private inner class ExprParser(
        private val items: List<Item>,
        private val localVars: Map<String, ExactValue>,
        private val depth: Int
    ) {
        private var pos = 0
        fun hasRemaining(): Boolean = pos < items.size
        private fun peek(): Item? = items.getOrNull(pos)
        private fun consume(): Item = items[pos++]

        fun parseExpression(): ExactValue {
            var left = parseTerm()
            while (true) {
                val next = peek()
                if (next is Item.Op && (next.symbol == "+" || next.symbol == "-")) {
                    consume()
                    val right = parseTerm()
                    left = if (next.symbol == "+") left + right else left - right
                } else break
            }
            return left
        }

        private fun parseTerm(): ExactValue {
            var left = parseCombinatorics()
            while (true) {
                val next = peek()
                if (next is Item.Op && (next.symbol == "×" || next.symbol == "÷")) {
                    consume()
                    val right = parseCombinatorics()
                    left = if (next.symbol == "×") left * right else left / right
                } else break
            }
            return left
        }

        private fun parseCombinatorics(): ExactValue {
            var left = parseSciPower()
            while (true) {
                val next = peek()
                if (next is Item.Op && (next.symbol == "P" || next.symbol == "C")) {
                    consume()
                    val right = parseSciPower()
                    left = if (next.symbol == "P") evalPerm(left, right) else evalComb(left, right)
                } else break
            }
            return left
        }

        private fun parseSciPower(): ExactValue {
            var left = parseUnary()
            while (true) {
                val next = peek()
                if (next is Item.Op && next.symbol == "×10^") {
                    consume()
                    val right = parseUnary()
                    left = left * ExactValue.fromLong(10).pow(right)
                } else break
            }
            return left
        }

        private fun parseUnary(): ExactValue {
            val next = peek()
            if (next is Item.Op && (next.symbol == "+" || next.symbol == "-")) {
                consume()
                val operand = parseUnary()
                return if (next.symbol == "-") -operand else operand
            }
            return parsePostfixAndPower()
        }

        private fun parsePostfixAndPower(): ExactValue {
            var value = parsePrimary()
            while (true) {
                when (val next = peek()) {
                    is Item.Exponent -> {
                        consume()
                        val expVal = evaluate(next.expNode, localVars, depth + 1)
                        value = value.pow(expVal)
                    }
                    is Item.Factorial -> {
                        consume()
                        value = evalFactorial(value)
                    }
                    is Item.Percent -> {
                        consume()
                        value = value / ExactValue.fromLong(100)
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): ExactValue {
            return when (val cur = peek()) {
                is Item.Value -> { consume(); cur.v }
                is Item.LParen -> {
                    consume()
                    val inside = parseExpression()
                    if (peek() is Item.RParen) consume()
                    inside
                }
                is Item.Func -> {
                    consume()
                    val arg = if (peek() is Item.LParen) {
                        consume()
                        val inside = parseExpression()
                        if (peek() is Item.RParen) consume()
                        inside
                    } else parseUnary()
                    evalFunction(cur.name, arg, localVars, depth)
                }
                else -> throw IllegalArgumentException("Syntax Error")
            }
        }
    }

    private fun evalFunction(
        name: String,
        arg: ExactValue,
        localVars: Map<String, ExactValue>,
        depth: Int
    ): ExactValue = when (name) {
        "sin" -> evalTrigExactOrDecimal(arg, TrigOp.SIN)
        "cos" -> evalTrigExactOrDecimal(arg, TrigOp.COS)
        "tan" -> evalTrigExactOrDecimal(arg, TrigOp.TAN)
        "sin⁻¹" -> fromRadians(BigMath.asin(arg.toBigDecimal()))
        "cos⁻¹" -> fromRadians(BigMath.acos(arg.toBigDecimal()))
        "tan⁻¹" -> fromRadians(BigMath.atan(arg.toBigDecimal()))
        "log" -> exactLogInteger(arg, 10) ?: ExactValue.fromBigDecimal(BigMath.log10(arg.toBigDecimal()))
        "ln" -> ExactValue.fromBigDecimal(BigMath.ln(arg.toBigDecimal()))
        "abs" -> if (arg.toBigDecimal().signum() < 0) -arg else arg
        "sinh" -> ExactValue.fromBigDecimal(BigMath.sinh(arg.toBigDecimal()))
        "cosh" -> ExactValue.fromBigDecimal(BigMath.cosh(arg.toBigDecimal()))
        "tanh" -> ExactValue.fromBigDecimal(BigMath.tanh(arg.toBigDecimal()))
        "sinh⁻¹" -> ExactValue.fromBigDecimal(BigMath.asinh(arg.toBigDecimal()))
        "cosh⁻¹" -> ExactValue.fromBigDecimal(BigMath.acosh(arg.toBigDecimal()))
        "tanh⁻¹" -> ExactValue.fromBigDecimal(BigMath.atanh(arg.toBigDecimal()))
        "f" -> evalUserFunction(variables.fxExpression, arg, localVars, depth)
        "g" -> evalUserFunction(variables.gxExpression, arg, localVars, depth)
        else -> throw IllegalArgumentException("Unknown function: $name")
    }

    private fun evalUserFunction(
        serialized: String,
        arg: ExactValue,
        localVars: Map<String, ExactValue>,
        depth: Int
    ): ExactValue {
        if (serialized.isBlank()) throw IllegalStateException("Function not defined")
        val row = MathAstSerializer.deserializeRow(serialized)
        return evaluate(row, localVars + ("x" to arg), depth + 1)
    }

    private fun evalLogBase(base: ExactValue, arg: ExactValue): ExactValue {
        val b = base.toBigDecimal()
        val a = arg.toBigDecimal()
        if (b <= BigDecimal.ZERO || b.compareTo(BigDecimal.ONE) == 0 || a <= BigDecimal.ZERO) {
            throw ArithmeticException("Logarithm domain error")
        }
        if (base is ExactValue.Rational && base.value.isInteger) {
            val bLong = base.value.num.toLong()
            if (bLong in 2..1000) exactLogInteger(arg, bLong)?.let { return it }
        }
        return ExactValue.fromBigDecimal(BigMath.ln(a).divide(BigMath.ln(b), BigMath.WORK_MC))
    }

    private fun exactLogInteger(arg: ExactValue, base: Long): ExactValue? {
        if (arg !is ExactValue.Rational) return null
        val b = BigInteger.valueOf(base)
        if (arg.value.isInteger && arg.value.num > BigInteger.ZERO) {
            var n = arg.value.num
            var k = 0L
            while (n > BigInteger.ONE && n.mod(b) == BigInteger.ZERO) { n = n.divide(b); k++ }
            if (n == BigInteger.ONE) return ExactValue.fromLong(k)
        } else if (arg.value.num == BigInteger.ONE && arg.value.den > BigInteger.ONE) {
            var d = arg.value.den
            var k = 0L
            while (d > BigInteger.ONE && d.mod(b) == BigInteger.ZERO) { d = d.divide(b); k-- }
            if (d == BigInteger.ONE) return ExactValue.fromLong(k)
        }
        return null
    }

    private enum class TrigOp { SIN, COS, TAN }

    private fun evalTrigExactOrDecimal(arg: ExactValue, op: TrigOp): ExactValue {
        val degExact: BigRational? = when (angleUnit) {
            AngleUnit.DEG -> (arg as? ExactValue.Rational)?.value
            AngleUnit.RAD -> when (arg) {
                is ExactValue.PiMultiple -> arg.coeff * BigRational.of(180)
                is ExactValue.Rational -> if (arg.value.isZero) BigRational.ZERO else null
                else -> null
            }
            AngleUnit.GRAD -> (arg as? ExactValue.Rational)?.value?.times(BigRational.of(9, 10))
        }
        if (degExact != null && degExact.isInteger) {
            val norm = ((degExact.num.mod(BigInteger.valueOf(360))).toInt() + 360) % 360
            lookupExactTrigDegrees(norm, op)?.let { return it }
        }
        val rad = toRadians(arg.toBigDecimal())
        val raw = when (op) {
            TrigOp.SIN -> BigMath.sin(rad)
            TrigOp.COS -> BigMath.cos(rad)
            TrigOp.TAN -> BigMath.tan(rad)
        }
        return ExactValue.fromBigDecimal(raw)
    }

    private fun lookupExactTrigDegrees(deg: Int, op: TrigOp): ExactValue? {
        val half = ExactValue.Rational(BigRational.of(1, 2))
        val negHalf = -half
        val sqrt2Over2 = ExactValue.Radical(BigRational.of(1, 2), BigInteger.valueOf(2))
        val sqrt3Over2 = ExactValue.Radical(BigRational.of(1, 2), BigInteger.valueOf(3))
        val sqrt3 = ExactValue.Radical(BigRational.ONE, BigInteger.valueOf(3))
        val sqrt3Over3 = ExactValue.Radical(BigRational.of(1, 3), BigInteger.valueOf(3))
        return when (op) {
            TrigOp.SIN -> when (deg) {
                0, 180 -> ExactValue.ZERO
                30, 150 -> half
                45, 135 -> sqrt2Over2
                60, 120 -> sqrt3Over2
                90 -> ExactValue.ONE
                210, 330 -> negHalf
                225, 315 -> -sqrt2Over2
                240, 300 -> -sqrt3Over2
                270 -> -ExactValue.ONE
                else -> null
            }
            TrigOp.COS -> lookupExactTrigDegrees((deg + 90) % 360, TrigOp.SIN)
            TrigOp.TAN -> when (deg) {
                0, 180 -> ExactValue.ZERO
                30, 210 -> sqrt3Over3
                45, 225 -> ExactValue.ONE
                60, 240 -> sqrt3
                90, 270 -> throw ArithmeticException("Undefined tangent")
                120, 300 -> -sqrt3
                135, 315 -> -ExactValue.ONE
                150, 330 -> -sqrt3Over3
                else -> null
            }
        }
    }

    private fun toRadians(v: BigDecimal): BigDecimal = when (angleUnit) {
        AngleUnit.RAD -> v
        AngleUnit.DEG -> v.multiply(BigMath.PI, BigMath.WORK_MC).divide(BigDecimal(180), BigMath.WORK_MC)
        AngleUnit.GRAD -> v.multiply(BigMath.PI, BigMath.WORK_MC).divide(BigDecimal(200), BigMath.WORK_MC)
    }

    private fun fromRadians(rad: BigDecimal): ExactValue {
        val converted = when (angleUnit) {
            AngleUnit.RAD -> rad
            AngleUnit.DEG -> rad.multiply(BigDecimal(180), BigMath.WORK_MC).divide(BigMath.PI, BigMath.WORK_MC)
            AngleUnit.GRAD -> rad.multiply(BigDecimal(200), BigMath.WORK_MC).divide(BigMath.PI, BigMath.WORK_MC)
        }
        return ExactValue.fromBigDecimal(converted)
    }

    private fun evalFactorial(v: ExactValue): ExactValue {
        val n = toExactNonNegativeInt(v, "Factorial requires non-negative integer")
        return ExactValue.Rational(BigRational.create(BigMath.factorial(n), BigInteger.ONE))
    }

    private fun evalPerm(nVal: ExactValue, rVal: ExactValue): ExactValue {
        val n = toExactNonNegativeInt(nVal, "nPr requires non-negative integers")
        val r = toExactNonNegativeInt(rVal, "nPr requires non-negative integers")
        if (r > n) throw ArithmeticException("nPr requires r ≤ n")
        var res = BigInteger.ONE
        for (i in (n - r + 1)..n) res = res.multiply(BigInteger.valueOf(i.toLong()))
        return ExactValue.Rational(BigRational.create(res, BigInteger.ONE))
    }

    private fun evalComb(nVal: ExactValue, rVal: ExactValue): ExactValue {
        val n = toExactNonNegativeInt(nVal, "nCr requires non-negative integers")
        val r = toExactNonNegativeInt(rVal, "nCr requires non-negative integers")
        if (r > n) throw ArithmeticException("nCr requires r ≤ n")
        val k = minOf(r, n - r)
        var num = BigInteger.ONE
        var den = BigInteger.ONE
        for (i in 1..k) {
            num = num.multiply(BigInteger.valueOf((n - k + i).toLong()))
            den = den.multiply(BigInteger.valueOf(i.toLong()))
        }
        return ExactValue.Rational(BigRational.create(num.divide(den), BigInteger.ONE))
    }

    private fun toExactNonNegativeInt(v: ExactValue, err: String): Int {
        val i = toExactInt(v, err)
        if (i < 0) throw ArithmeticException(err)
        return i
    }

    private fun toExactInt(v: ExactValue, err: String): Int {
        val bd = v.toBigDecimal().stripTrailingZeros()
        if (bd.scale() > 0) throw ArithmeticException(err)
        return try { bd.intValueExact() } catch (_: Exception) { throw ArithmeticException(err) }
    }
}
