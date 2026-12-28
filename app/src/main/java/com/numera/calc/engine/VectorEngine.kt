package com.numera.calc.engine

import com.numera.calc.model.AngleUnit
import kotlin.math.*

enum class VectorSlot(val label: String) {
    VCT_A("VctA"),
    VCT_B("VctB"),
    VCT_C("VctC"),
    VCT_D("VctD"),
    VCT_ANS("VctAns")
}

data class VectorData(
    val dimension: Int,
    val components: List<Double>
) {
    init {
        require(dimension == 2 || dimension == 3) { "Vector dimension must be 2D or 3D" }
        require(components.size == dimension) { "Components size must match dimension" }
    }

    val x: Double get() = components[0]
    val y: Double get() = components[1]
    val z: Double get() = if (dimension == 3) components[2] else 0.0

    fun withDimension(newDim: Int): VectorData {
        require(newDim == 2 || newDim == 3)
        return when (newDim) {
            2 -> VectorData(2, listOf(x, y))
            else -> VectorData(3, listOf(x, y, z))
        }
    }

    fun withComponent(idx: Int, value: Double): VectorData =
        copy(components = components.mapIndexed { i, v -> if (i == idx) value else v })

    companion object {
        fun zero(dim: Int = 3) = VectorData(dim, List(dim) { 0.0 })
    }
}

object VectorEngine {
    fun add(a: VectorData, b: VectorData): VectorData {
        if (a.dimension != b.dimension) throw IllegalArgumentException("Vector dimension mismatch")
        return VectorData(a.dimension, List(a.dimension) { i -> clean(a.components[i] + b.components[i]) })
    }

    fun subtract(a: VectorData, b: VectorData): VectorData {
        if (a.dimension != b.dimension) throw IllegalArgumentException("Vector dimension mismatch")
        return VectorData(a.dimension, List(a.dimension) { i -> clean(a.components[i] - b.components[i]) })
    }

    fun scale(k: Double, v: VectorData): VectorData =
        VectorData(v.dimension, v.components.map { clean(k * it) })

    fun dot(a: VectorData, b: VectorData): Double {
        if (a.dimension != b.dimension) throw IllegalArgumentException("Dot product requires equal dimensions")
        var sum = 0.0
        for (i in 0 until a.dimension) sum += a.components[i] * b.components[i]
        return clean(sum)
    }

    fun cross(a: VectorData, b: VectorData): VectorData {
        val ax = a.x; val ay = a.y; val az = a.z
        val bx = b.x; val by = b.y; val bz = b.z
        return VectorData(
            3,
            listOf(
                clean(ay * bz - az * by),
                clean(az * bx - ax * bz),
                clean(ax * by - ay * bx)
            )
        )
    }

    fun magnitude(v: VectorData): Double =
        clean(sqrt(v.components.sumOf { it * it }))

    fun normalize(v: VectorData): VectorData {
        val mag = magnitude(v)
        if (mag < 1e-12) throw ArithmeticException("Cannot normalize zero vector")
        return VectorData(v.dimension, v.components.map { clean(it / mag) })
    }

    fun angleBetween(a: VectorData, b: VectorData, unit: AngleUnit): Double {
        if (a.dimension != b.dimension) throw IllegalArgumentException("Angle requires equal dimensions")
        val magA = magnitude(a)
        val magB = magnitude(b)
        if (magA < 1e-12 || magB < 1e-12) throw ArithmeticException("Angle undefined for zero vector")
        val cosTheta = (dot(a, b) / (magA * magB)).coerceIn(-1.0, 1.0)
        val rad = acos(cosTheta)
        return clean(
            when (unit) {
                AngleUnit.RAD -> rad
                AngleUnit.DEG -> Math.toDegrees(rad)
                AngleUnit.GRAD -> rad * 200.0 / PI
            }
        )
    }

    private fun clean(v: Double): Double = if (abs(v) < 1e-12) 0.0 else v
}
