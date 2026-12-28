package com.numera.calc.engine

import java.math.BigDecimal

enum class RatioTemplate(val label: String) {
    SOLVE_C("A : B = X : D"),
    SOLVE_D("A : B = C : X")
}

data class RatioResult(
    val exactFraction: BigRational,
    val decimalValue: BigDecimal
)

object RatioEngine {
    fun solve(template: RatioTemplate, a: String, b: String, third: String): RatioResult {
        val rA = parseRational(a, "A")
        val rB = parseRational(b, "B")
        val rThird = parseRational(third, if (template == RatioTemplate.SOLVE_C) "D" else "C")

        val exact = when (template) {
            RatioTemplate.SOLVE_C -> {
                if (rB.isZero) throw ArithmeticException("B cannot be zero")
                (rA * rThird) / rB
            }
            RatioTemplate.SOLVE_D -> {
                if (rA.isZero) throw ArithmeticException("A cannot be zero")
                (rB * rThird) / rA
            }
        }
        return RatioResult(exactFraction = exact, decimalValue = exact.toBigDecimal(BigMath.RESULT_MC))
    }

    private fun parseRational(input: String, name: String): BigRational {
        val t = input.trim()
        if (t.isEmpty()) throw IllegalArgumentException("Enter value for $name")
        if ("/" in t) {
            val parts = t.split("/")
            if (parts.size != 2) throw IllegalArgumentException("Invalid fraction for $name")
            val n = BigRational.fromBigDecimal(BigDecimal(parts[0].trim()))
            val d = BigRational.fromBigDecimal(BigDecimal(parts[1].trim()))
            return n / d
        }
        return BigRational.fromBigDecimal(BigDecimal(t))
    }
}
