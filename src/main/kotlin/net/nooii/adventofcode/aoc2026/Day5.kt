package net.nooii.adventofcode.aoc2026

import com.github.shiguruikai.combinatoricskt.permutationsWithRepetition
import net.nooii.adventofcode.helpers.AoCYear
import net.nooii.adventofcode.helpers.InputLoader
import net.nooii.adventofcode.helpers.captureFirstMatch

object Day5 {

    private sealed interface Operation {

        fun evaluate(input: Long): Long

        data class Push(val value: Char) : Operation {
            override fun evaluate(input: Long) = input * 10 + value.digitToInt()
        }

        data class Multiply(val value: Int) : Operation {
            override fun evaluate(input: Long) = input * value
        }

        data class Divide(val value: Int) : Operation {
            override fun evaluate(input: Long) = input / value
        }

        data class Replace(val what: Char, val by: Char) : Operation {
            override fun evaluate(input: Long) = input.toString().replace(what, by).toLong()
        }

        data object Oct : Operation {
            override fun evaluate(input: Long) = input.toString(8).toLong()
        }

        data object Backspace : Operation {
            override fun evaluate(input: Long) = if (input < 10) 0 else input.toString().dropLast(1).toLong()
        }
    }

    @JvmStatic
    fun main(args: Array<String>) {
        val input = InputLoader(AoCYear.AOC_2026).loadStrings("Day5Input")
        val operations = processInput(input)
        part1(operations)
        part2(operations)
    }

    private fun part1(operations: List<Operation>) {
        val results = mutableSetOf<Long>()
        // Naive brute force
        for ((a, b, c) in operations.permutationsWithRepetition(3)) {
            results += c.evaluate(b.evaluate(a.evaluate(0)))
        }
        println(results.sum())
    }

    private fun part2(operations: List<Operation>) {
        // Cache unique results - doesn't matter by what combination of
        // presses we get there, only the results matter
        var openSet = setOf<Long>(0)
        val closedSet = mutableSetOf<Long>()
        while (openSet.isNotEmpty()) {
            val nextOpenSet = mutableSetOf<Long>()
            for (open in openSet) {
                closedSet.add(open)
                for (operation in operations) {
                    val result = operation.evaluate(open)
                    if (result !in closedSet && result < 10000) {
                        nextOpenSet.add(result)
                    }
                }
            }
            openSet = nextOpenSet
        }
        println(closedSet.sum())
    }

    private fun processInput(input: List<String>): List<Operation> {
        val pushRegex = Regex("\\[(\\d+)]")
        val multiplyRegex = Regex("\\[\\*(\\d+)]")
        val divideRegex = Regex("\\[/(\\d+)]")
        val replaceRegex = Regex("\\[(\\d)->(\\d)]")
        return input.first().split(Regex("\\s")).map { operation ->
            when {
                operation.matches(pushRegex) -> {
                    val (op) = pushRegex.captureFirstMatch(operation)
                    Operation.Push(op.first())
                }
                operation.matches(multiplyRegex) -> {
                    val (op) = multiplyRegex.captureFirstMatch(operation)
                    Operation.Multiply(op.toInt())
                }
                operation.matches(divideRegex) -> {
                    val (op) = divideRegex.captureFirstMatch(operation)
                    Operation.Divide(op.toInt())
                }
                operation.matches(replaceRegex) -> {
                    val (what, by) = replaceRegex.captureFirstMatch(operation)
                    Operation.Replace(what.first(), by.first())
                }
                operation == "[oct]" -> Operation.Oct
                operation == "[bksp]" -> Operation.Backspace
                else -> error("Invalid operation")
            }
        }
    }
}