package net.nooii.adventofcode.aoc2026

import net.nooii.adventofcode.helpers.AoCYear
import net.nooii.adventofcode.helpers.InputLoader

object Day4 {

    @JvmStatic
    fun main(args: Array<String>) {
        val input = InputLoader(AoCYear.AOC_2026).loadStrings("Day4Input")
        part1(input)
        part2(input)
    }

    private fun part1(input: List<String>) {
        solution(input)
    }

    private fun part2(input: List<String>) {
        val barcode = listOf(input.joinToString(""))
        solution(barcode)
    }

    private fun solution(input: List<String>) {
        var sum = 0
        for (barcode in input) {
            for (i in 1..barcode.length) {
                // Start checking from the shortest pattern size until a valid one is found
                if (check(barcode, i)) {
                    sum += i
                    break
                }
            }
        }
        println(sum)
    }

    private fun check(barcode: String, size: Int): Boolean {
        // Split by pattern size (keep partials)
        val parts = barcode.splitBy(size)
        // Map each pattern index to a char, starting with nulls
        val map = (0 until size).associateWith<Int, Char?> { null }.toMutableMap()
        for (part in parts) {
            for ((i, c) in part.withIndex()) {
                when {
                    c == '?' -> continue // Ignore wildcard
                    map[i] == null -> map[i] = c // Set the char
                    map[i] != c -> return false // Char mismatch, abort
                }
            }
        }
        return true
    }

    private fun String.splitBy(by: Int): List<String> {
        return windowed(by, by, true)
    }
}