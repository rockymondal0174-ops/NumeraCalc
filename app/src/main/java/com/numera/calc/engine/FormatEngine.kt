package com.numera.calc.engine

import com.numera.calc.ast.*
import com.numera.calc.model.*
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.floor

object FormatEngine {

    private val DISPLAY_MC = MathContext(10, RoundingMode.HALF_UP)

    fun buildFormats(value: ExactValue, settings: CalcSettings = CalcSettings()): List<FormattedOutput> {
        val outputs = mutableListOf<FormattedOutput>()
        val dec = value.toBigDecimal(BigMath.RESULT_MC)

        when (value) {
            is ExactValue.Radical -> {
                outputs.add(
                    FormattedOutput(
                        format = DisplayFormat.EXACT,
                        plainText = formatRadicalPlain(value),
                        astNode = buildRadicalAst(value)
                    )
                )
            }
            is ExactValue.PiMultiple -> {
                outputs.add(
                    FormattedOutput(
                        format = DisplayFormat.EXACT,
                        plainText = formatPiPlain(value),
                        astNode = buildPiAst(value)
                    )
                )
            }
            is ExactValue.Rational -> {
                if (!value.value.isInteger) {
                    val r = value.value
                    val mixedPossible = r.num.abs() > r.den
                    val improper = FormattedOutput(
                        format = DisplayFormat.IMPROPER_FRAC,
                        plainText = r.toString(),
                        astNode = buildFractionAst(r)
                    )
                    val mixed = if (mixedPossible) buildMixedOutput(r) else null
                    if (settings.fractionResultMode == FractionResultMode.MIXED && mixed != null) {
                        outputs.add(mixed)
                        outputs.add(improper)
                    } else {
                        outputs.add(improper)
                        if (mixed != null) outputs.add(mixed)
                    }
                } else {
                    outputs.add(
                        FormattedOutput(
                            format = DisplayFormat.EXACT,
                            plainText = formatNumber(BigDecimal(value.value.num), settings),
                            astNode = null
                        )
                    )
                }
            }
            is ExactValue.Decimal -> Unit
        }

        val decString = formatNumber(dec, settings)
        if (outputs.none { it.plainText == decString }) {
            outputs.add(
                FormattedOutput(
                    format = DisplayFormat.DECIMAL,
                    plainText = decString,
                    astNode = null
                )
            )
        }

        if (dec.signum() != 0) {
            outputs.add(
                FormattedOutput(
                    format = DisplayFormat.ENGINEERING,
                    plainText = formatEngineering(dec, settings),
                    astNode = null
                )
            )
        }

        if (value is ExactValue.Rational && value.value.isInteger) {
            val n = value.value.num
            val absN = n.abs()
            if (absN >= BigInteger.valueOf(2) && absN <= BigInteger.valueOf(1_000_000_000_000L)) {
                val (plain, ast) = primeFactorize(absN.toLong(), n.signum() < 0)
                outputs.add(
                    FormattedOutput(
                        format = DisplayFormat.PRIME_FACTOR,
                        plainText = plain,
                        astNode = ast
                    )
                )
            }
        }

        if (dec.abs() < BigDecimal("10000000")) {
            outputs.add(
                FormattedOutput(
                    format = DisplayFormat.DMS,
                    plainText = formatDms(dec, settings),
                    astNode = null
                )
            )
        }

        return outputs
    }

    fun formatDouble(v: Double, settings: CalcSettings = CalcSettings()): String {
        if (!v.isFinite()) return "Error"
        val clean = if (kotlin.math.abs(v) < 1e-13) 0.0 else v
        return formatNumber(BigDecimal.valueOf(clean), settings)
    }

    fun formatNumber(value: BigDecimal, settings: CalcSettings = CalcSettings()): String {
        if (value.signum() == 0) {
            return when (settings.numberFormatType) {
                NumberFormatType.FIX -> applyMarksAndGrouping(
                    BigDecimal.ZERO.setScale(settings.numberFormatDigits.coerceIn(0, 9)).toPlainString(),
                    settings
                )
                NumberFormatType.SCI -> {
                    val digits = settings.numberFormatDigits.coerceIn(1, 10)
                    val zero = BigDecimal.ZERO.setScale((digits - 1).coerceAtLeast(0)).toPlainString()
                    applyMarksAndGrouping(zero, settings) + "×10^0"
                }
                else -> "0"
            }
        }

        val raw = when (settings.numberFormatType) {
            NumberFormatType.FIX -> {
                val scaled = value.setScale(settings.numberFormatDigits.coerceIn(0, 9), RoundingMode.HALF_UP)
                if (scaled.abs() >= BigDecimal("1E10")) formatSci(value, 10)
                else scaled.toPlainString()
            }
            NumberFormatType.SCI -> {
                formatSci(value, settings.numberFormatDigits.coerceIn(1, 10))
            }
            NumberFormatType.NORM_1 -> {
                val rounded = value.round(DISPLAY_MC).stripTrailingZeros()
                val absVal = rounded.abs()
                if (absVal >= BigDecimal("1E10") || (absVal > BigDecimal.ZERO && absVal < BigDecimal("1E-2"))) {
                    formatSci(rounded, null)
                } else rounded.toPlainString()
            }
            NumberFormatType.NORM_2 -> {
                val rounded = value.round(DISPLAY_MC).stripTrailingZeros()
                val absVal = rounded.abs()
                if (absVal >= BigDecimal("1E10") || (absVal > BigDecimal.ZERO && absVal < BigDecimal("1E-9"))) {
                    formatSci(rounded, null)
                } else rounded.toPlainString()
            }
        }

        return applyMarksAndGrouping(raw, settings)
    }

    private fun formatSci(value: BigDecimal, sigDigits: Int?): String {
        val rounded = if (sigDigits != null) {
            value.round(MathContext(sigDigits.coerceIn(1, 10), RoundingMode.HALF_UP))
        } else {
            value.round(DISPLAY_MC).stripTrailingZeros()
        }
        val exp = rounded.precision() - rounded.scale() - 1
        val moved = rounded.movePointLeft(exp)
        val mantissa = if (sigDigits != null) {
            moved.setScale((sigDigits - 1).coerceAtLeast(0), RoundingMode.HALF_UP).toPlainString()
        } else {
            moved.stripTrailingZeros().toPlainString()
        }
        return "$mantissa×10^$exp"
    }

    fun formatEngineering(value: BigDecimal, settings: CalcSettings = CalcSettings()): String {
        if (value.signum() == 0) return "0×10^0"
        val rounded = value.round(DISPLAY_MC).stripTrailingZeros()
        val rawExp = rounded.precision() - rounded.scale() - 1
        val engExp = floor(rawExp / 3.0).toInt() * 3
        val mantissa = rounded.movePointLeft(engExp).stripTrailingZeros().toPlainString()
        return applyMarksAndGrouping("$mantissa×10^$engExp", settings)
    }

    fun formatDms(value: BigDecimal, settings: CalcSettings = CalcSettings()): String {
        val sign = if (value.signum() < 0) "-" else ""
        val absVal = value.abs()
        val deg = absVal.toBigInteger()
        val minRem = absVal.subtract(BigDecimal(deg)).multiply(BigDecimal(60))
        val min = minRem.toBigInteger()
        val sec = minRem.subtract(BigDecimal(min)).multiply(BigDecimal(60))
            .setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
        val secText = sec.toPlainString().replace('.', settings.decimalMark.char)
        return "$sign${deg}°${min}'$secText\""
    }

    private fun applyMarksAndGrouping(numStr: String, settings: CalcSettings): String {
        val parts = numStr.split("×10^")
        val base = parts[0]
        val suffix = if (parts.size > 1) "×10^${parts[1]}" else ""

        val neg = base.startsWith("-")
        val unsigned = if (neg) base.substring(1) else base
        val dotIdx = unsigned.indexOf('.')
        val intPart = if (dotIdx >= 0) unsigned.substring(0, dotIdx) else unsigned
        val fracPart = if (dotIdx >= 0) unsigned.substring(dotIdx + 1) else null

        val groupedInt = if (settings.digitSeparator && intPart.length > 3) {
            val sep = if (settings.decimalMark == DecimalMark.DOT) "," else " "
            intPart.reversed().chunked(3).joinToString(sep).reversed()
        } else intPart

        val signStr = if (neg) "-" else ""
        return if (fracPart != null) {
            "$signStr$groupedInt${settings.decimalMark.char}$fracPart$suffix"
        } else {
            "$signStr$groupedInt$suffix"
        }
    }

    private fun buildMixedOutput(r: BigRational): FormattedOutput {
        val sign = if (r.signum < 0) "-" else ""
        val whole = r.num.abs().divide(r.den)
        val rem = r.num.abs().mod(r.den)
        return FormattedOutput(
            format = DisplayFormat.MIXED_FRAC,
            plainText = "$sign$whole $rem/${r.den}",
            astNode = RowNode(
                listOf(
                    TokenNode("$sign$whole "),
                    FractionNode(
                        RowNode(listOf(TokenNode(rem.toString()))),
                        RowNode(listOf(TokenNode(r.den.toString())))
                    )
                )
            )
        )
    }

    private fun primeFactorize(n: Long, negative: Boolean): Pair<String, RowNode> {
        var rem = n
        val factors = mutableListOf<Pair<Long, Int>>()
        var d = 2L
        while (d * d <= rem) {
            if (rem % d == 0L) {
                var count = 0
                while (rem % d == 0L) { rem /= d; count++ }
                factors.add(d to count)
            }
            d += if (d == 2L) 1L else 2L
        }
        if (rem > 1L) factors.add(rem to 1)
        val plainParts = factors.map { (p, e) -> if (e == 1) "$p" else "$p^$e" }
        val plain = (if (negative) "-" else "") + plainParts.joinToString("×")
        val nodes = mutableListOf<MathNode>()
        if (negative) nodes.add(TokenNode("-"))
        factors.forEachIndexed { idx, (p, e) ->
            if (idx > 0) nodes.add(TokenNode("×"))
            nodes.add(TokenNode(p.toString()))
            if (e > 1) nodes.add(PowerNode(RowNode(listOf(TokenNode(e.toString())))))
        }
        return plain to RowNode(nodes)
    }

    private fun buildFractionAst(r: BigRational): RowNode {
        val nodes = mutableListOf<MathNode>()
        if (r.signum < 0) nodes.add(TokenNode("-"))
        nodes.add(
            FractionNode(
                RowNode(listOf(TokenNode(r.num.abs().toString()))),
                RowNode(listOf(TokenNode(r.den.toString())))
            )
        )
        return RowNode(nodes)
    }

    private fun formatRadicalPlain(rad: ExactValue.Radical): String {
        val c = rad.coeff
        val sign = if (c.signum < 0) "-" else ""
        val numAbs = c.num.abs()
        val numStr = if (numAbs == BigInteger.ONE) "√${rad.radicand}" else "${numAbs}√${rad.radicand}"
        return if (c.isInteger) "$sign$numStr" else "$sign$numStr/${c.den}"
    }

    private fun buildRadicalAst(rad: ExactValue.Radical): RowNode {
        val c = rad.coeff
        val nodes = mutableListOf<MathNode>()
        if (c.signum < 0) nodes.add(TokenNode("-"))
        val numNodes = mutableListOf<MathNode>()
        if (c.num.abs() != BigInteger.ONE) numNodes.add(TokenNode(c.num.abs().toString()))
        numNodes.add(RootNode(radicand = RowNode(listOf(TokenNode(rad.radicand.toString())))))
        if (c.isInteger) nodes.addAll(numNodes)
        else nodes.add(FractionNode(RowNode(numNodes), RowNode(listOf(TokenNode(c.den.toString())))))
        return RowNode(nodes)
    }

    private fun formatPiPlain(piVal: ExactValue.PiMultiple): String {
        val c = piVal.coeff
        val sign = if (c.signum < 0) "-" else ""
        val numAbs = c.num.abs()
        val numStr = if (numAbs == BigInteger.ONE) "π" else "${numAbs}π"
        return if (c.isInteger) "$sign$numStr" else "$sign$numStr/${c.den}"
    }

    private fun buildPiAst(piVal: ExactValue.PiMultiple): RowNode {
        val c = piVal.coeff
        val nodes = mutableListOf<MathNode>()
        if (c.signum < 0) nodes.add(TokenNode("-"))
        val numNodes = mutableListOf<MathNode>()
        if (c.num.abs() != BigInteger.ONE) numNodes.add(TokenNode(c.num.abs().toString()))
        numNodes.add(TokenNode("π"))
        if (c.isInteger) nodes.addAll(numNodes)
        else nodes.add(FractionNode(RowNode(numNodes), RowNode(listOf(TokenNode(c.den.toString())))))
        return RowNode(nodes)
    }
}
