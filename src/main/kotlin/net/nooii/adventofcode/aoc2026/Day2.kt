package net.nooii.adventofcode.aoc2026

import net.nooii.adventofcode.helpers.AoCYear
import net.nooii.adventofcode.helpers.InputLoader
import net.nooii.adventofcode.helpers.NNMap
import net.nooii.adventofcode.helpers.nn

object Day2 {

    private const val PATTERN = "roygbv"

    @JvmStatic
    fun main(args: Array<String>) {
        val input = InputLoader(AoCYear.AOC_2026).loadStrings("Day2Input")
        val program = processInput(input)
        part1(program)
        part2(program)
    }

    private fun part1(program: String) {
        val solution = evaluate(program)
        println(solution)
    }

    private fun part2(program: String) {
        val distanceMap = createPatternDistanceMap()
        val modifiedProgram = program.toMutableList()
            .sortedWith(compareByDescending { distanceMap[it] })
            .joinToString("")
        val solution = evaluate(modifiedProgram)
        println(solution)
    }

    private fun evaluate(program: String): Int {
        return (PATTERN.first() + program).windowed(2, 1)
            .sumOf { pair ->
                distanceToNext(
                    from = pair.first(),
                    to = pair.last()
                )
            }
    }

    private fun distanceToNext(from: Char, to: Char): Int {
        val pattern = PATTERN + PATTERN
        val indexOfFrom = pattern.indexOf(from)
        return pattern.indexOf(to, indexOfFrom + 1) - indexOfFrom
    }

    private fun createPatternDistanceMap(): NNMap<Char, Int> {
        return PATTERN.map { it to distanceToNext(PATTERN.first(), it) }.toMap().nn()
    }

    private fun processInput(input: List<String>): String {
        return input.first()
    }
}
