package net.nooii.adventofcode.aoc2026

import com.github.shiguruikai.combinatoricskt.combinations
import net.nooii.adventofcode.helpers.AoCYear
import net.nooii.adventofcode.helpers.InputLoader
import net.nooii.adventofcode.helpers.Point
import kotlin.math.abs

private typealias Square = Set<Point>

object Day3 {

    @JvmStatic
    fun main(args: Array<String>) {
        val input = InputLoader(AoCYear.AOC_2026).loadStrings("Day3Input")
        val points = processInput(input)
        // Runtime ~ 300 ms
        part1(points)
        // Runtime ~ 300 ms
        part2(points)
    }

    private fun part1(points: Set<Point>) {
        solution(points, rotation = false)
    }

    private fun part2(points: Set<Point>) {
        solution(points, rotation = true)
    }

    private fun solution(points: Set<Point>, rotation: Boolean) {
        // Go through every pair of points and find all squares those points can form
        val squares = mutableSetOf<Square>()
        for ((from, to) in points.combinations(2)) {
            squares += findSquares(points, from, to, rotation)
        }
        println(squares.size)
    }

    private fun findSquares(points: Set<Point>, from: Point, to: Point, rotation: Boolean): Set<Square> {
        if (from == to) {
            return emptySet()
        }
        val squares = mutableSetOf<Square>()
        when {
            from.x == to.x -> {
                // Check left/right squares
                val side = abs(from.y - to.y)
                val l1 = Point(from.x - side, from.y)
                val l2 = Point(to.x - side, to.y)
                if (l1 in points && l2 in points) {
                    squares.add(setOf(from, to, l1, l2))
                }
                val r1 = Point(from.x + side, from.y)
                val r2 = Point(to.x + side, to.y)
                if (r1 in points && r2 in points) {
                    squares.add(setOf(from, to, r1, r2))
                }
            }
            from.y == to.y -> {
                // Check top/bottom squares
                val side = abs(from.x - to.x)
                val t1 = Point(from.x, from.y - side)
                val t2 = Point(to.x, to.y - side)
                if (t1 in points && t2 in points) {
                    squares.add(setOf(from, to, t1, t2))
                }
                val b1 = Point(from.x, from.y + side)
                val b2 = Point(to.x, to.y + side)
                if (b1 in points && b2 in points) {
                    squares.add(setOf(from, to, b1, b2))
                }
            }
            else -> {
                // Check one square that has these two points as diagonals
                if (abs(from.x - to.x) == abs(from.y - to.y)) {
                    val candidates = setOf(
                        Point(minOf(from.x, to.x), minOf(from.y, to.y)),
                        Point(minOf(from.x, to.x), maxOf(from.y, to.y)),
                        Point(maxOf(from.x, to.x), minOf(from.y, to.y)),
                        Point(maxOf(from.x, to.x), maxOf(from.y, to.y))
                    )
                    if (candidates.all { it in points }) {
                        squares.add(candidates)
                    }
                }
                if (rotation) {
                    // Each rotation can form one square (cw, ccw)
                    val diff = from.diff(to)
                    val cw1 = Point(from.x - diff.y, from.y + diff.x)
                    val cw2 = Point(to.x - diff.y, to.y + diff.x)
                    if (cw1 in points && cw2 in points) {
                        squares.add(setOf(from, to, cw1, cw2))
                    }
                    val ccw1 = Point(from.x + diff.y, from.y - diff.x)
                    val ccw2 = Point(to.x + diff.y, to.y - diff.x)
                    if (ccw1 in points && ccw2 in points) {
                        squares.add(setOf(from, to, ccw1, ccw2))
                    }
                }
            }
        }
        return squares
    }

    private fun processInput(input: List<String>): Set<Point> {
        val points = mutableSetOf<Point>()
        for ((y, row) in input.withIndex()) {
            for (x in row.indices) {
                if (row[x] == '#') {
                    points.add(Point(x, y))
                }
            }
        }
        return points
    }
}