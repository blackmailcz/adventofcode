package net.nooii.adventofcode.aoc2026

import net.nooii.adventofcode.aoc2026.Day7.Coordinate.X
import net.nooii.adventofcode.aoc2026.Day7.Coordinate.Y
import net.nooii.adventofcode.helpers.*
import net.nooii.adventofcode.helpers.GaussJordanEliminationBigInteger.Value
import java.math.BigInteger

object Day7 {

    private sealed interface Instruction {

        val id: String

        data class Exact(override val id: String, val point: Point) : Instruction
        data class Diff(override val id: String, val diff: Point, val from: String) : Instruction
        data class Between(override val id: String, val a: String, val b: String) : Instruction
    }

    private enum class Coordinate { X, Y }

    private data class MatrixKey(
        val id: String,
        val coordinate: Coordinate
    )

    @JvmStatic
    fun main(args: Array<String>) {
        val input = InputLoader(AoCYear.AOC_2026).loadStrings("Day7Input")
        val instructions = processInput(input)
        // Runtime ~ 800 ms
        solution(instructions)
    }

    private fun solution(instructions: List<Instruction>) {
        // Solve as Gauss-Jordan Elimination of many small equations, one for each instruction and X/Y coordination

        // Build matrix indices that will link variables in the array with the instructions
        val matrixIndices = buildMatrixIndices(instructions)
        // Solve
        val solution = solveGJE(instructions, matrixIndices)

        // Part 1
        findTarget(solution, matrixIndices, "SHOVEL")
        // Part 2
        findTarget(solution, matrixIndices, "X")
    }

    private fun findTarget(solution: List<Value>, matrixIndices: NNMap<MatrixKey, Int>, target: String) {
        val targetX = (solution[matrixIndices[MatrixKey(target, X)]] as? Value.Integer)?.value
            ?: error("No solution found")
        val targetY = (solution[matrixIndices[MatrixKey(target, Y)]] as? Value.Integer)?.value
            ?: error("No solution found")
        println("$targetX,$targetY")
    }

    private fun solveGJE(instructions: List<Instruction>, matrixIndices: NNMap<MatrixKey, Int>): List<Value> {
        // Build equation system
        val matrix: Array<Array<BigInteger>> = Array(instructions.size * Coordinate.entries.size) {
            Array(matrixIndices.size) { BigInteger.ZERO }
        }
        val vector = Array(instructions.size * Coordinate.entries.size) { BigInteger.ZERO }
        var pointer = 0

        // Add equations
        for (instruction in instructions) {
            when (instruction) {
                is Instruction.Exact -> {
                    for (coordinate in Coordinate.entries) {
                        addExactEquation(matrixIndices, matrix, vector, pointer, instruction, coordinate)
                        pointer++
                    }
                }
                is Instruction.Diff -> {
                    for (coordinate in Coordinate.entries) {
                        addDiffEquation(matrixIndices, matrix, vector, pointer, instruction, coordinate)
                        pointer++
                    }
                }
                is Instruction.Between -> {
                    for (coordinate in Coordinate.entries) {
                        addBetweenEquation(matrixIndices, matrix, pointer, instruction, coordinate)
                        pointer++
                    }
                }
            }
        }

        // Solve
        return GaussJordanEliminationBigInteger(matrix, vector).values()
    }

    private fun addExactEquation(
        matrixIndices: NNMap<MatrixKey, Int>,
        matrix: Array<Array<BigInteger>>,
        vector: Array<BigInteger>,
        pointer: Int,
        instruction: Instruction.Exact,
        coordinate: Coordinate
    ) {
        val row = Array(matrixIndices.size) { BigInteger.ZERO }
        row[matrixIndices[MatrixKey(instruction.id, coordinate)]] = BigInteger.valueOf(1)
        matrix[pointer] = row
        vector[pointer] = BigInteger.valueOf(coordinate.ofPoint(instruction.point).toLong())
    }

    private fun addDiffEquation(
        matrixIndices: NNMap<MatrixKey, Int>,
        matrix: Array<Array<BigInteger>>,
        vector: Array<BigInteger>,
        pointer: Int,
        instruction: Instruction.Diff,
        coordinate: Coordinate
    ) {
        // "A is X from B" means A - B = diff
        val row = Array(matrixIndices.size) { BigInteger.ZERO }
        row[matrixIndices[MatrixKey(instruction.id, coordinate)]] = BigInteger.valueOf(1)
        row[matrixIndices[MatrixKey(instruction.from, coordinate)]] = BigInteger.valueOf(-1)
        matrix[pointer] = row
        vector[pointer] = BigInteger.valueOf(coordinate.ofPoint(instruction.diff).toLong())
    }

    private fun addBetweenEquation(
        matrixIndices: NNMap<MatrixKey, Int>,
        matrix: Array<Array<BigInteger>>,
        pointer: Int,
        instruction: Instruction.Between,
        coordinate: Coordinate
    ) {
        // "C is between D and E" means 2C - D - E = 0
        val row = Array(matrixIndices.size) { BigInteger.ZERO }
        row[matrixIndices[MatrixKey(instruction.id, coordinate)]] = BigInteger.valueOf(2)
        row[matrixIndices[MatrixKey(instruction.a, coordinate)]] = BigInteger.valueOf(-1)
        row[matrixIndices[MatrixKey(instruction.b, coordinate)]] = BigInteger.valueOf(-1)
        matrix[pointer] = row
    }

    private fun buildMatrixIndices(instructions: List<Instruction>): NNMap<MatrixKey, Int> {
        val matrixIndices = mutableNNMapOf<MatrixKey, Int>()
        val seenVariables = mutableSetOf<String>()
        // Collect every variable that we may encounter and add it to the matrix indices
        for (instruction in instructions) {
            // "id" of each instruction is a variable
            addIndexToMatrix(matrixIndices, seenVariables, instruction.id)
            when (instruction) {
                is Instruction.Diff -> {
                    // diff "from" is a variable
                    addIndexToMatrix(matrixIndices, seenVariables, instruction.from)
                }
                is Instruction.Between -> {
                    // between "a" and "b" are variables
                    addIndexToMatrix(matrixIndices, seenVariables, instruction.a)
                    addIndexToMatrix(matrixIndices, seenVariables, instruction.b)
                }
                else -> {}
            }
        }
        return matrixIndices
    }

    private fun addIndexToMatrix(
        matrixIndices: MutableNNMap<MatrixKey, Int>,
        seenVariables: MutableSet<String>,
        target: String
    ) {
        if (target !in seenVariables) {
            matrixIndices[MatrixKey(target, X)] = matrixIndices.size
            matrixIndices[MatrixKey(target, Y)] = matrixIndices.size
            seenVariables.add(target)
        }
    }

    private fun processInput(input: List<String>): List<Instruction> {
        val instructions = mutableListOf<Instruction>()
        val exactRegex = Regex("(\\w+) is at (-?\\d+),(-?\\d+)")
        val diffRegex = Regex("(\\w+) is \\+?(-?\\d+),\\+?(-?\\d+) from (\\w+)")
        val betweenRegex = Regex("(\\w+) is between (\\w+) and (\\w+)")
        for (line in input) {
            when {
                line.matches(exactRegex) -> {
                    val (id, x, y) = exactRegex.captureFirstMatch(line)
                    instructions.add(Instruction.Exact(id, Point(x.toInt(), y.toInt())))
                }
                line.matches(diffRegex) -> {
                    val (id, x, y, from) = diffRegex.captureFirstMatch(line)
                    instructions.add(Instruction.Diff(id, Point(x.toInt(), y.toInt()), from))
                }
                line.matches(betweenRegex) -> {
                    val (id, a, b) = betweenRegex.captureFirstMatch(line)
                    instructions.add(Instruction.Between(id, a, b))
                }
            }
        }
        return instructions
    }

    private fun Coordinate.ofPoint(point: Point): Int {
        return when (this) {
            X -> point.x
            Y -> point.y
        }
    }
}