package com.numera.calc.engine

import kotlin.math.pow
import kotlin.random.Random

enum class SimulationKind(val label: String) {
    DICE_ROLL("Dice Roll"),
    COIN_TOSS("Coin Toss")
}

data class FrequencyRow(
    val outcomeLabel: String,
    val count: Int,
    val relativeFreq: Double,
    val theoreticalProb: Double
)

data class SimulationSummary(
    val kind: SimulationKind,
    val itemCount: Int,
    val trials: Int,
    val rows: List<FrequencyRow>,
    val sampleMean: Double
)

object MathBoxEngine {
    const val MAX_TRIALS = 250

    fun simulateDice(diceCount: Int, trials: Int, random: Random = Random.Default): SimulationSummary {
        require(diceCount in 1..3) { "Dice count must be 1 to 3" }
        require(trials in 1..MAX_TRIALS) { "Trials must be 1 to $MAX_TRIALS" }

        val minSum = diceCount
        val maxSum = diceCount * 6
        val counts = IntArray(maxSum + 1)
        var totalSum = 0L

        repeat(trials) {
            var s = 0
            repeat(diceCount) { s += random.nextInt(1, 7) }
            counts[s]++
            totalSum += s
        }

        val theoretical = diceTheoreticalWays(diceCount)
        val totalWays = 6.0.pow(diceCount)
        val rows = (minSum..maxSum).map { sum ->
            FrequencyRow(
                outcomeLabel = "Sum $sum",
                count = counts[sum],
                relativeFreq = counts[sum].toDouble() / trials,
                theoreticalProb = (theoretical[sum] ?: 0) / totalWays
            )
        }
        return SimulationSummary(
            kind = SimulationKind.DICE_ROLL,
            itemCount = diceCount,
            trials = trials,
            rows = rows,
            sampleMean = totalSum.toDouble() / trials
        )
    }

    fun simulateCoins(coinCount: Int, trials: Int, random: Random = Random.Default): SimulationSummary {
        require(coinCount in 1..3) { "Coin count must be 1 to 3" }
        require(trials in 1..MAX_TRIALS) { "Trials must be 1 to $MAX_TRIALS" }

        val counts = IntArray(coinCount + 1)
        var totalHeads = 0L

        repeat(trials) {
            var heads = 0
            repeat(coinCount) { if (random.nextBoolean()) heads++ }
            counts[heads]++
            totalHeads += heads
        }

        val totalWays = 2.0.pow(coinCount)
        val rows = (0..coinCount).map { h ->
            val ways = comb(coinCount, h)
            FrequencyRow(
                outcomeLabel = "$h Heads",
                count = counts[h],
                relativeFreq = counts[h].toDouble() / trials,
                theoreticalProb = ways / totalWays
            )
        }
        return SimulationSummary(
            kind = SimulationKind.COIN_TOSS,
            itemCount = coinCount,
            trials = trials,
            rows = rows,
            sampleMean = totalHeads.toDouble() / trials
        )
    }

    private fun diceTheoreticalWays(diceCount: Int): Map<Int, Int> {
        var dist = mapOf(0 to 1)
        repeat(diceCount) {
            val next = mutableMapOf<Int, Int>()
            for ((sum, ways) in dist) {
                for (face in 1..6) {
                    next[sum + face] = (next[sum + face] ?: 0) + ways
                }
            }
            dist = next
        }
        return dist
    }

    private fun comb(n: Int, k: Int): Int {
        var res = 1
        for (i in 1..k) res = res * (n - i + 1) / i
        return res
    }
}
