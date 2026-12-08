package net.nooii.adventofcode.aoc2026

import net.nooii.adventofcode.helpers.AoCYear
import net.nooii.adventofcode.helpers.InputLoader
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt

object Day8 {

    private data class Parameters(
        val seed: String,
        val start: Int,
        val length: Int
    )

    @JvmStatic
    fun main(args: Array<String>) {
        val input = InputLoader(AoCYear.AOC_2026).loadStrings("Day8Input")
        val parameters = processInput(input)
        part1(parameters)
        // Runtime ~ 4.5 seconds
        part2(parameters)
    }

    private fun part1(parameters: Parameters) {
        solution(parameters, 0)
    }

    private fun part2(parameters: Parameters) {
        solution(parameters, 100000000000000L)
    }

    private fun solution(parameters: Parameters, startModifier: Long = 0) {
        // The output size increases incrementally by k = SEED + 1 + 2 + 3 + ... >= passwordEnd
        // So we only need to compute k-th block for which we need 2k+1 seed
        // Fortunately the password does not span over two blocks, so we don't need to optimize that edge case
        // ...but it could be improved to handle that case in the future
        val passwordStart = parameters.start + startModifier
        val k = computeK(n = passwordStart + parameters.length, x = parameters.seed.length)
        val kSeed = generateKSeed(parameters, k)
        val kOut = transform(kSeed)
        // +1 is for i-th character, it is not i-th index
        val blockStartIndex = computeN(k = k - 1, x = parameters.seed.length) + 1
        val from = (passwordStart - blockStartIndex).toInt()
        val to = from + parameters.length
        println(kOut.substring(from, to))
    }

    private fun computeK(n: Long, x: Int): Int {
        // k = max(0, ceil((sqrt(1 + 8 * (n - x)) - 1) / 2))
        return max(0.0, ceil((sqrt(1.0 + 8.0 * (n - x)) - 1.0) / 2.0)).toInt()
    }

    private fun computeN(k: Int, x: Int): Long {
        // N = x + k * (k + 1) / 2
        return x.toLong() + k.toLong() * (k + 1) / 2
    }

    private fun generateKSeed(parameters: Parameters, k: Int): String {
        var string = parameters.seed
        var i = 1
        val max = 2 * k - 1
        while (string.length < max) {
            string += transform(string.take(i * 2 - 1))
            i++
        }
        return string.take(max)
    }

    private fun transform(z: String): String {
        return z.substring(z.length / 2, z.length).reversed()
    }

    private fun processInput(input: List<String>): Parameters {
        val (seed, start, length) = input
        return Parameters(
            seed = seed.drop("Seed: ".length),
            start = start.drop("Password start: ".length).toInt(),
            length = length.drop("Password length: ".length).toInt()
        )
    }
}