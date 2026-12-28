package com.numera.calc.engine

import com.numera.calc.model.AngleUnit
import com.numera.calc.model.CalcSettings
import kotlin.math.abs

data class CellCoord(val col: Int, val row: Int) {
    init {
        require(col in 0 until SpreadsheetEngine.COLS) { "Col out of bounds (A..E)" }
        require(row in 0 until SpreadsheetEngine.ROWS) { "Row out of bounds (1..45)" }
    }

    val label: String get() = "${('A' + col)}${row + 1}"

    companion object {
        fun parse(text: String): CellCoord? {
            val clean = text.trim().uppercase().replace("$", "")
            if (clean.length < 2) return null
            val colChar = clean[0]
            if (colChar !in 'A'..'E') return null
            val rowNum = clean.substring(1).toIntOrNull() ?: return null
            if (rowNum !in 1..SpreadsheetEngine.ROWS) return null
            return CellCoord(colChar - 'A', rowNum - 1)
        }
    }
}

sealed class CellEvalResult {
    data object Empty : CellEvalResult()
    data class Number(val value: Double) : CellEvalResult()
    data class Text(val text: String) : CellEvalResult()
    data class Error(val code: String) : CellEvalResult()
}

data class SpreadsheetState(
    val rawCells: Map<CellCoord, String> = emptyMap(),
    val evaluated: Map<CellCoord, CellEvalResult> = emptyMap()
)

object SpreadsheetEngine {
    const val COLS = 5
    const val ROWS = 45

    private val CELL_REF_REGEX = Regex("(\\$?)([A-Ea-e])(\\$?)(\\d{1,2})")
    private val RANGE_FUNC_REGEX = Regex(
        "(Sum|Mean|Min|Max)\\s*\\(\\s*(\\$?[A-Ea-e]\\$?\\d{1,2})\\s*:\\s*(\\$?[A-Ea-e]\\$?\\d{1,2})\\s*\\)",
        RegexOption.IGNORE_CASE
    )

    fun parseRange(rangeExpr: String): List<CellCoord> {
        val parts = rangeExpr.split(":")
        if (parts.size != 2) {
            val single = CellCoord.parse(rangeExpr) ?: throw IllegalArgumentException("Invalid range '$rangeExpr'")
            return listOf(single)
        }
        val c1 = CellCoord.parse(parts[0]) ?: throw IllegalArgumentException("Invalid start cell '${parts[0]}'")
        val c2 = CellCoord.parse(parts[1]) ?: throw IllegalArgumentException("Invalid end cell '${parts[1]}'")
        val minC = minOf(c1.col, c2.col)
        val maxC = maxOf(c1.col, c2.col)
        val minR = minOf(c1.row, c2.row)
        val maxR = maxOf(c1.row, c2.row)
        val list = mutableListOf<CellCoord>()
        for (r in minR..maxR) {
            for (c in minC..maxC) list.add(CellCoord(c, r))
        }
        return list
    }

    fun shiftFormula(raw: String, dCol: Int, dRow: Int): String {
        if (!raw.trimStart().startsWith("=")) return raw
        return CELL_REF_REGEX.replace(raw) { m ->
            val absCol = m.groupValues[1] == "$"
            val colChar = m.groupValues[2].uppercase()[0]
            val absRow = m.groupValues[3] == "$"
            val rowNum = m.groupValues[4].toIntOrNull() ?: return@replace m.value

            val newCol = if (absCol) (colChar - 'A') else (colChar - 'A') + dCol
            val newRow = if (absRow) (rowNum - 1) else (rowNum - 1) + dRow
            if (newCol !in 0 until COLS || newRow !in 0 until ROWS) {
                "#REF!"
            } else {
                val cPrefix = if (absCol) "$" else ""
                val rPrefix = if (absRow) "$" else ""
                "$cPrefix${'A' + newCol}$rPrefix${newRow + 1}"
            }
        }
    }

    fun extractDependencies(raw: String): Set<CellCoord> {
        if (!raw.trimStart().startsWith("=")) return emptySet()
        val deps = linkedSetOf<CellCoord>()
        for (m in RANGE_FUNC_REGEX.findAll(raw)) {
            val start = CellCoord.parse(m.groupValues[2])
            val end = CellCoord.parse(m.groupValues[3])
            if (start != null && end != null) {
                for (r in minOf(start.row, end.row)..maxOf(start.row, end.row)) {
                    for (c in minOf(start.col, end.col)..maxOf(start.col, end.col)) {
                        deps.add(CellCoord(c, r))
                    }
                }
            }
        }
        for (m in CELL_REF_REGEX.findAll(raw)) {
            val coord = CellCoord.parse("${m.groupValues[2]}${m.groupValues[4]}")
            if (coord != null) deps.add(coord)
        }
        return deps
    }

    /**
     * Kahn's topological sort recalculation with automatic circular-reference detection (#CIRC!).
     */
    fun recalculate(rawCells: Map<CellCoord, String>, angleUnit: AngleUnit = AngleUnit.DEG): SpreadsheetState {
        val activeCells = rawCells.filterValues { it.isNotBlank() }
        val dependents = mutableMapOf<CellCoord, MutableSet<CellCoord>>()
        val inDegree = mutableMapOf<CellCoord, Int>()

        for ((cell, raw) in activeCells) {
            val deps = extractDependencies(raw)
            var deg = 0
            for (d in deps) {
                if (d in activeCells) {
                    dependents.getOrPut(d) { mutableSetOf() }.add(cell)
                    deg++
                }
            }
            inDegree[cell] = deg
        }

        val queue = ArrayDeque<CellCoord>()
        for ((cell, deg) in inDegree) {
            if (deg == 0) queue.add(cell)
        }

        val topoOrder = mutableListOf<CellCoord>()
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            topoOrder.add(u)
            for (v in dependents[u].orEmpty()) {
                val nextDeg = (inDegree[v] ?: 1) - 1
                inDegree[v] = nextDeg
                if (nextDeg == 0) queue.add(v)
            }
        }

        val evaluated = mutableMapOf<CellCoord, CellEvalResult>()
        val cyclicCells = activeCells.keys - topoOrder.toSet()
        for (c in cyclicCells) {
            evaluated[c] = CellEvalResult.Error("#CIRC!")
        }

        for (cell in topoOrder) {
            val raw = activeCells[cell]?.trim().orEmpty()
            evaluated[cell] = evaluateSingleCell(raw, evaluated, angleUnit)
        }

        return SpreadsheetState(rawCells = activeCells, evaluated = evaluated)
    }

    private fun evaluateSingleCell(
        raw: String,
        evaluated: Map<CellCoord, CellEvalResult>,
        angleUnit: AngleUnit
    ): CellEvalResult {
        if (raw.isEmpty()) return CellEvalResult.Empty
        if (!raw.startsWith("=")) {
            val num = raw.toDoubleOrNull()
            return if (num != null) CellEvalResult.Number(num) else CellEvalResult.Text(raw)
        }
        var expr = raw.substring(1).trim()
        if (expr.contains("#REF!")) return CellEvalResult.Error("#REF!")

        return try {
            expr = RANGE_FUNC_REGEX.replace(expr) { m ->
                val fn = m.groupValues[1].uppercase()
                val start = CellCoord.parse(m.groupValues[2]) ?: throw IllegalArgumentException("#REF!")
                val end = CellCoord.parse(m.groupValues[3]) ?: throw IllegalArgumentException("#REF!")
                val values = mutableListOf<Double>()
                for (r in minOf(start.row, end.row)..maxOf(start.row, end.row)) {
                    for (c in minOf(start.col, end.col)..maxOf(start.col, end.col)) {
                        when (val res = evaluated[CellCoord(c, r)]) {
                            is CellEvalResult.Number -> values.add(res.value)
                            is CellEvalResult.Error -> throw IllegalStateException(res.code)
                            else -> Unit
                        }
                    }
                }
                val computed = when (fn) {
                    "SUM" -> values.sum()
                    "MEAN" -> if (values.isEmpty()) throw ArithmeticException("#DIV/0!") else values.sum() / values.size
                    "MIN" -> values.minOrNull() ?: 0.0
                    "MAX" -> values.maxOrNull() ?: 0.0
                    else -> throw IllegalArgumentException("#NAME?")
                }
                "($computed)"
            }

            expr = CELL_REF_REGEX.replace(expr) { m ->
                val coord = CellCoord.parse("${m.groupValues[2]}${m.groupValues[4]}")
                    ?: throw IllegalArgumentException("#REF!")
                when (val res = evaluated[coord]) {
                    is CellEvalResult.Number -> "(${res.value})"
                    is CellEvalResult.Empty, null -> "(0.0)"
                    is CellEvalResult.Error -> throw IllegalStateException(res.code)
                    is CellEvalResult.Text -> throw IllegalArgumentException("#VALUE!")
                }
            }

            val v = EquationSolver.evaluateFormulaString(expr, emptyMap(), angleUnit)
            if (!v.isFinite()) CellEvalResult.Error("#DIV/0!")
            else CellEvalResult.Number(if (abs(v) < 1e-12) 0.0 else v)
        } catch (e: IllegalStateException) {
            CellEvalResult.Error(e.message?.takeIf { it.startsWith("#") } ?: "#ERR!")
        } catch (e: ArithmeticException) {
            CellEvalResult.Error(if (e.message?.contains("zero", true) == true) "#DIV/0!" else "#MATH!")
        } catch (e: Exception) {
            CellEvalResult.Error(e.message?.takeIf { it.startsWith("#") } ?: "#ERR!")
        }
    }

    fun fillFormula(
        rawCells: Map<CellCoord, String>,
        source: CellCoord,
        formula: String,
        targetRange: List<CellCoord>
    ): Map<CellCoord, String> {
        val next = rawCells.toMutableMap()
        for (target in targetRange) {
            next[target] = shiftFormula(formula, target.col - source.col, target.row - source.row)
        }
        return next
    }

    fun fillValue(
        rawCells: Map<CellCoord, String>,
        valueText: String,
        targetRange: List<CellCoord>
    ): Map<CellCoord, String> {
        val next = rawCells.toMutableMap()
        for (target in targetRange) next[target] = valueText
        return next
    }

    fun formatCellDisplay(res: CellEvalResult?, settings: CalcSettings): String = when (res) {
        null, CellEvalResult.Empty -> ""
        is CellEvalResult.Number -> FormatEngine.formatDouble(res.value, settings)
        is CellEvalResult.Text -> res.text
        is CellEvalResult.Error -> res.code
    }

    fun serializeCells(rawCells: Map<CellCoord, String>): String {
        return rawCells.entries
            .filter { it.value.isNotBlank() }
            .joinToString("\n") { (k, v) ->
                val esc = v.replace("\\", "\\\\").replace("\n", "\\n")
                "${k.label}=$esc"
            }
    }

    fun deserializeCells(payload: String): Map<CellCoord, String> {
        if (payload.isBlank()) return emptyMap()
        val out = mutableMapOf<CellCoord, String>()
        for (line in payload.lines()) {
            val sep = line.indexOf('=')
            if (sep <= 0) continue
            val coord = CellCoord.parse(line.substring(0, sep)) ?: continue
            val value = line.substring(sep + 1).replace("\\n", "\n").replace("\\\\", "\\")
            out[coord] = value
        }
        return out
    }
}
