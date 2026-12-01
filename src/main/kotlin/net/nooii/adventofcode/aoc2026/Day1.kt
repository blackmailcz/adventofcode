package net.nooii.adventofcode.aoc2026

import net.nooii.adventofcode.helpers.AoCYear
import net.nooii.adventofcode.helpers.InputLoader
import net.nooii.adventofcode.helpers.add
import net.nooii.adventofcode.helpers.mutableNNMapOf
import net.nooii.adventofcode.helpers.product

object Day1 {

    @JvmStatic
    fun main(args: Array<String>) {
        val input = InputLoader(AoCYear.AOC_2026).loadInts("Day1Input")
        part1(input)
        part2(input)
    }

    private fun part1(input: List<Int>) {
        solution(input, compareByDescending { (_, count) -> count })
    }

    private fun part2(input: List<Int>) {
        solution(input, compareBy { (_, count) -> count })
    }

    private fun solution(input: List<Int>, comparator: Comparator<Pair<Int, Int>>) {
        val occurrences = mutableNNMapOf<Int, Int>()
        input.forEach { id ->
            occurrences.add(id, 1)
        }
        val product = occurrences
            .map { (k, v) -> Pair(k, v) }
            .sortedWith(comparator)
            .take(3)
            .map { it.first }
            .product()
        println(product)
    }
}
