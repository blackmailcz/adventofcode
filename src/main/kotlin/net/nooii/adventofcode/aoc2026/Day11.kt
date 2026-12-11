package net.nooii.adventofcode.aoc2026

import net.nooii.adventofcode.helpers.*

object Day11 {

    private sealed interface Equation {

        fun evaluate(input: Long): Long
        fun revert(input: LongRange): LongRange

        data class A(private val op: Long) : Equation {
            override fun evaluate(input: Long): Long = input + op
            override fun revert(input: LongRange): LongRange = LongRange(input.first - op, input.last - op)
        }

        data class B(private val op: Long) : Equation {
            override fun evaluate(input: Long): Long = op - input
            override fun revert(input: LongRange): LongRange = LongRange(op - input.last, op - input.first)
        }
    }

    private sealed interface Condition {

        fun accepts(input: Long): Boolean
        fun split(): ConditionSplit

        data class Lesser(private val op: Long) : Condition {
            override fun accepts(input: Long): Boolean = input < op
            override fun split(): ConditionSplit {
                return ConditionSplit(
                    accepted = LongRange(Long.MIN_VALUE, op - 1),
                    rejected = LongRange(op, Long.MAX_VALUE)
                )
            }
        }

        data class Greater(private val op: Long) : Condition {
            override fun accepts(input: Long): Boolean = input > op
            override fun split(): ConditionSplit {
                return ConditionSplit(
                    accepted = LongRange(op + 1, Long.MAX_VALUE),
                    rejected = LongRange(Long.MIN_VALUE, op)
                )
            }
        }
    }

    private data class ConditionSplit(
        val accepted: LongRange,
        val rejected: LongRange
    )

    private data class Instruction(
        val equation: Equation,
        val condition: Condition?
    ) {

        fun evaluate(input: Long): Long {
            return if (condition == null || condition.accepts(input)) {
                equation.evaluate(input)
            } else {
                input
            }
        }

        fun revert(input: LongRange): List<LongRange> {
            val rawOutput = equation.revert(input)
            return if (condition == null) {
                listOf(rawOutput)
            } else {
                val split = condition.split()
                val accepted = rawOutput.fastIntersectOrNull(split.accepted)
                val rejected = input.fastIntersectOrNull(split.rejected)
                listOfNotNull(accepted, rejected)
            }
        }
    }

    @JvmStatic
    fun main(args: Array<String>) {
        val input = InputLoader(AoCYear.AOC_2026).loadStrings("Day11Input")
        val instructions = processInput(input)
        part1(instructions)
        part2(instructions)
    }

    private fun part1(instructions: List<Instruction>) {
        var register = 2026L
        for (instruction in instructions) {
            register = instruction.evaluate(register)
        }
        println(register)
    }

    private fun part2(instructions: List<Instruction>) {
        val target = 2026L
        var ranges = listOf(LongRange(target, target))
        for (instruction in instructions.asReversed()) {
            ranges = ranges.flatMap { instruction.revert(it) }.merge()
        }
        val solutions = ranges.sumOf { it.size() }
        println(solutions)
    }

    private fun processInput(input: List<String>): List<Instruction> {
        val equationRegex1 = Regex("acc = acc \\+ (-?\\d+)")
        val equationRegex2 = Regex("acc = (-?\\d+) - acc")
        val conditionRegex1 = Regex("acc < (-?\\d+)")
        val conditionRegex2 = Regex("acc > (-?\\d+)")
        return input.map { line ->
            val parts = line.split(" if ")
            val rawEquation = parts[0]
            val equation = when {
                equationRegex1.matches(rawEquation) -> {
                    Equation.A(equationRegex1.captureFirstMatch(rawEquation).first().toLong())
                }
                equationRegex2.matches(rawEquation) -> {
                    Equation.B(equationRegex2.captureFirstMatch(rawEquation).first().toLong())
                }
                else -> error("Invalid equation")
            }
            val rawCondition = parts.getOrNull(1)
            val condition = when {
                rawCondition == null -> null
                conditionRegex1.matches(rawCondition) -> {
                    Condition.Lesser(conditionRegex1.captureFirstMatch(rawCondition).first().toLong())
                }
                conditionRegex2.matches(rawCondition) -> {
                    Condition.Greater(conditionRegex2.captureFirstMatch(rawCondition).first().toLong())
                }
                else -> error("Invalid condition")
            }
            Instruction(equation, condition)
        }
    }
}