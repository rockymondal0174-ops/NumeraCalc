package com.numera.calc.engine

import kotlin.math.abs

enum class MatrixSlot(val label: String) {
    MAT_A("MatA"),
    MAT_B("MatB"),
    MAT_C("MatC"),
    MAT_D("MatD"),
    MAT_ANS("MatAns")
}

data class MatrixData(
    val rows: Int,
    val cols: Int,
    val data: List<List<Double>>
) {
    init {
        require(rows in 1..4 && cols in 1..4) { "Matrix dimensions must be 1×1 to 4×4" }
        require(data.size == rows && data.all { it.size == cols }) { "Data shape mismatch" }
    }

    operator fun get(r: Int, c: Int): Double = data[r][c]
    val isSquare: Boolean get() = rows == cols

    fun withCell(r: Int, c: Int, value: Double): MatrixData {
        val next = data.mapIndexed { ri, row ->
            if (ri == r) row.mapIndexed { ci, v -> if (ci == c) value else v } else row
        }
        return copy(data = next)
    }

    fun resized(newRows: Int, newCols: Int): MatrixData {
        val rClamped = newRows.coerceIn(1, 4)
        val cClamped = newCols.coerceIn(1, 4)
        val next = List(rClamped) { r ->
            List(cClamped) { c -> if (r < rows && c < cols) data[r][c] else 0.0 }
        }
        return MatrixData(rClamped, cClamped, next)
    }

    companion object {
        fun zeros(rows: Int, cols: Int): MatrixData =
            MatrixData(rows, cols, List(rows) { List(cols) { 0.0 } })

        fun identity(size: Int): MatrixData {
            require(size in 1..4) { "Identity size must be 1 to 4" }
            return MatrixData(size, size, List(size) { r -> List(size) { c -> if (r == c) 1.0 else 0.0 } })
        }
    }
}

object MatrixEngine {
    private const val EPS = 1e-11

    fun add(a: MatrixData, b: MatrixData): MatrixData {
        if (a.rows != b.rows || a.cols != b.cols) {
            throw IllegalArgumentException("Dimension mismatch: ${a.rows}×${a.cols} + ${b.rows}×${b.cols}")
        }
        return MatrixData(a.rows, a.cols, List(a.rows) { r -> List(a.cols) { c -> clean(a[r, c] + b[r, c]) } })
    }

    fun subtract(a: MatrixData, b: MatrixData): MatrixData {
        if (a.rows != b.rows || a.cols != b.cols) {
            throw IllegalArgumentException("Dimension mismatch: ${a.rows}×${a.cols} − ${b.rows}×${b.cols}")
        }
        return MatrixData(a.rows, a.cols, List(a.rows) { r -> List(a.cols) { c -> clean(a[r, c] - b[r, c]) } })
    }

    fun multiply(a: MatrixData, b: MatrixData): MatrixData {
        if (a.cols != b.rows) {
            throw IllegalArgumentException("Dimension mismatch: ${a.rows}×${a.cols} × ${b.rows}×${b.cols}")
        }
        val res = List(a.rows) { r ->
            List(b.cols) { c ->
                var sum = 0.0
                for (k in 0 until a.cols) sum += a[r, k] * b[k, c]
                clean(sum)
            }
        }
        return MatrixData(a.rows, b.cols, res)
    }

    fun scale(scalar: Double, m: MatrixData): MatrixData =
        MatrixData(m.rows, m.cols, List(m.rows) { r -> List(m.cols) { c -> clean(scalar * m[r, c]) } })

    fun transpose(m: MatrixData): MatrixData =
        MatrixData(m.cols, m.rows, List(m.cols) { r -> List(m.rows) { c -> m[c, r] } })

    fun absElements(m: MatrixData): MatrixData =
        MatrixData(m.rows, m.cols, List(m.rows) { r -> List(m.cols) { c -> clean(abs(m[r, c])) } })

    fun identity(n: Int): MatrixData = MatrixData.identity(n)

    fun determinant(m: MatrixData): Double {
        if (!m.isSquare) throw IllegalArgumentException("Determinant requires a square matrix")
        val n = m.rows
        val a = Array(n) { r -> DoubleArray(n) { c -> m[r, c] } }
        var det = 1.0
        for (col in 0 until n) {
            var pivot = col
            var maxVal = abs(a[col][col])
            for (r in col + 1 until n) {
                val v = abs(a[r][col])
                if (v > maxVal) { maxVal = v; pivot = r }
            }
            if (maxVal < EPS) return 0.0
            if (pivot != col) {
                val tmp = a[col]; a[col] = a[pivot]; a[pivot] = tmp
                det = -det
            }
            det *= a[col][col]
            for (r in col + 1 until n) {
                val factor = a[r][col] / a[col][col]
                for (c in col until n) a[r][c] -= factor * a[col][c]
            }
        }
        return clean(det)
    }

    fun inverse(m: MatrixData): MatrixData {
        if (!m.isSquare) throw IllegalArgumentException("Inverse requires a square matrix")
        val n = m.rows
        val aug = Array(n) { r ->
            DoubleArray(2 * n) { c ->
                when {
                    c < n -> m[r, c]
                    c - n == r -> 1.0
                    else -> 0.0
                }
            }
        }
        for (col in 0 until n) {
            var pivot = col
            var maxVal = abs(aug[col][col])
            for (r in col + 1 until n) {
                val v = abs(aug[r][col])
                if (v > maxVal) { maxVal = v; pivot = r }
            }
            if (maxVal < EPS) {
                throw ArithmeticException("Singular matrix (det = 0): inverse does not exist")
            }
            if (pivot != col) {
                val tmp = aug[col]; aug[col] = aug[pivot]; aug[pivot] = tmp
            }
            val pVal = aug[col][col]
            for (c in 0 until 2 * n) aug[col][c] /= pVal
            for (r in 0 until n) {
                if (r != col) {
                    val factor = aug[r][col]
                    for (c in 0 until 2 * n) aug[r][c] -= factor * aug[col][c]
                }
            }
        }
        return MatrixData(n, n, List(n) { r -> List(n) { c -> clean(aug[r][c + n]) } })
    }

    private fun clean(v: Double): Double = if (abs(v) < 1e-12) 0.0 else v
}
