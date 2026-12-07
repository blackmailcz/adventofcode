package net.nooii.adventofcode.aoc2026

import net.nooii.adventofcode.helpers.*

object Day6 {

    private val LIGHT1 = Point(47, 30)
    private val LIGHT2 = Point(29, 59)
    private val LIGHT3 = Point(56, 35)

    @JvmStatic
    fun main(args: Array<String>) {
        val input = InputLoader(AoCYear.AOC_2026).loadStrings("Day6Input")
        val connections = processInput(input)
        part1(connections)
        part2(connections)
    }

    private fun part1(connections: NNMap<Int, Set<Int>>) {
        // Pick any corner
        val randomCorner = connections.filterValues { it.size == 2 }.keys.first()
        // Construct a grid, bottom-right (for positive coordinates)
        val grid = buildGrid(
            corner = randomCorner,
            vDir = PointDirection.DOWN,
            hDir = PointDirection.RIGHT,
            connections = connections
        )
        // Find the center
        val centerX = grid.keys.maxOf { it.x } / 2
        val centerY = grid.keys.maxOf { it.y } / 2
        val centerNode = grid[Point(centerX, centerY)]
        println(centerNode)
    }

    private fun part2(connections: NNMap<Int, Set<Int>>) {
        // Find corners
        val corners = connections.filterValues { it.size == 2 }.keys
        // Test each corner, and adjacent direction combination
        val vDirs = setOf(PointDirection.DOWN, PointDirection.UP)
        val hDirs = setOf(PointDirection.LEFT, PointDirection.RIGHT)
        for (corner in corners) {
            for (vDir in vDirs) {
                for (hDir in hDirs) {
                    val point2026 = checkNode2026(connections, corner, vDir, hDir)
                    if (point2026 != null) {
                        println("${point2026.x},${point2026.y}")
                        return
                    }
                }
            }
        }
        error("No solution found")
    }

    /**
     * Finds coordinates of "2026" if the grid is correct, return the coordinates or null otherwise.
     */
    private fun checkNode2026(
        connections: NNMap<Int, Set<Int>>,
        corner: Int,
        vDir: PointDirection,
        hDir: PointDirection,
    ): Point? {
        // Construct the grid
        val grid = buildGrid(corner, vDir, hDir, connections)
        // Now find differences for nodes 1-3 from the actual light given by the task
        val node1 = grid.entries.find { it.value == 1 }!!.key
        val node2 = grid.entries.find { it.value == 2 }!!.key
        val node3 = grid.entries.find { it.value == 3 }!!.key
        val lightDiffs = setOf(
            node1.diff(LIGHT1),
            node2.diff(LIGHT2),
            node3.diff(LIGHT3)
        )
        // Each diff must be the same to produce valid result
        return if (lightDiffs.size == 1) {
            val gridDiff = lightDiffs.first()
            // Find the 2026 node and shift it by the diff
            val node2026 = grid.entries.find { it.value == 2026 }!!.key
            Point(node2026.x + gridDiff.x, node2026.y + gridDiff.y)
        } else {
            null
        }
    }

    /**
     * Construct the grid from a given corner and directions.
     */
    private fun buildGrid(
        corner: Int,
        vDir: PointDirection,
        hDir: PointDirection,
        connections: NNMap<Int, Set<Int>>
    ): NNMap<Point, Int> {
        if (vDir.axis != Axis.VERTICAL) {
            error("vDir must be a vertical direction")
        }
        if (hDir.axis != Axis.HORIZONTAL) {
            error("hDir must be a horizontal direction")
        }
        // Start at [0, 0]
        val start = Point(0, 0)
        // Place first two corner nodes (doesn't matter which way, all the combinations will be eventually checked)
        val (vNode, hNode) = connections[corner].toList()
        // Create grid map
        val grid = mutableNNMapOf(
            start to corner,
            vDir.next(start) to vNode,
            hDir.next(start) to hNode
        )
        // Triangulate fourth point to form a square
        val triangulated = triangulate(
            grid = grid,
            connections = connections,
            diagonal1 = vDir.next(start),
            diagonal2 = hDir.next(start),
            adjacent = start,
        )
        if (triangulated == null) {
            error("Invalid grid")
        }
        // Explore nodes in vertical direction
        exploreInDirection(
            grid = grid,
            connections = connections,
            direction = vDir,
            initialPoints = listOf(vDir.next(start), triangulated)
        )
        // Explore nodes in horizontal direction
        exploreInDirection(
            grid = grid,
            connections = connections,
            direction = hDir,
            initialPoints = listOf(hDir.next(start), triangulated)
        )
        // Triangulate remaining points to fill the grid
        val xRange = when (hDir.next(start).x) {
            -1 -> 0 downTo grid.keys.minOf { it.x }
            1 -> 0..grid.keys.maxOf { it.x }
            else -> error("Invalid diff")
        }
        val yRange = when (vDir.next(start).y) {
            -1 -> 0 downTo grid.keys.minOf { it.y }
            1 -> 0..grid.keys.maxOf { it.y }
            else -> error("Invalid diff")
        }
        for (y in yRange) {
            for (x in xRange) {
                val adjacent = Point(x, y)
                val diagonal1 = vDir.next(adjacent)
                val diagonal2 = hDir.next(adjacent)
                triangulate(grid, connections, diagonal1, diagonal2, adjacent)
            }
        }
        return grid
    }

    /**
     * Explore nodes in one direction, given its two initial adjacent points.
     * Writes to the grid in place.
     */
    private fun exploreInDirection(
        grid: MutableNNMap<Point, Int>,
        connections: NNMap<Int, Set<Int>>,
        direction: PointDirection,
        initialPoints: List<Point>
    ) {
        var pointsToExplore = initialPoints
        while (pointsToExplore.isNotEmpty()) {
            val (point1, point2) = pointsToExplore
            val next = explore(grid, connections, point1, point2, direction)
            pointsToExplore = next.toList()
        }
    }

    /**
     * Find the fourth point forming a square from given three points in a "L" shape.
     * diagonal1 and diagonal2 are opposite points, adjacent is a point adjacent to both diagonals.
     * Writes to the grid in place.
     *
     * Triangulation example:
     * [ d1 x ]
     * [ a d2 ]
     * From a, d1, d2 ; fourth point of a square formed by these four points is found.
     */
    private fun triangulate(
        grid: MutableNNMap<Point, Int>,
        connections: NNMap<Int, Set<Int>>,
        diagonal1: Point,
        diagonal2: Point,
        adjacent: Point,
    ): Point? {
        if (diagonal1 !in grid || diagonal2 !in grid || adjacent !in grid) {
            // Out of bounds
            return null
        }
        val d1node = grid[diagonal1]
        val d2node = grid[diagonal2]
        val anode = grid[adjacent]
        val intersection = connections[d1node].intersect(connections[d2node]) - anode
        return when (intersection.size) {
            1 -> {
                val xDiff = (setOf(adjacent.diff(diagonal1).x, adjacent.diff(diagonal2).x) - 0).first()
                val yDiff = (setOf(adjacent.diff(diagonal1).y, adjacent.diff(diagonal2).y) - 0).first()
                val target = Point(adjacent.x + xDiff, adjacent.y + yDiff)
                if (target !in grid) {
                    grid[target] = intersection.first()
                    target
                } else {
                    // Out of bounds
                    null
                }
            }
            0 -> null // Already exists
            else -> error("Invalid shape")
        }
    }

    /**
     * Explore up to two next nodes in the given direction.
     * point1 and point2 are adjacent points in an axis opposite to the direction.
     * Writes to the grid in place.
     *
     * Exploration example (right direction):
     * [ o1 ] -> [ o1 x1 ]
     * [ o2 ] -> [ o2 x1 ]
     * From points o1 and o2, points x1 and x2 are found.
     */
    private fun explore(
        grid: MutableNNMap<Point, Int>,
        connections: NNMap<Int, Set<Int>>,
        point1: Point,
        point2: Point,
        direction: PointDirection,
    ): Set<Point> {
        val node1 = grid[point1]
        val connections1 = buildSet {
            addAll(connections[node1])
            remove(grid[direction.mirror().next(point1)])
            remove(grid[point2])
        }
        val node2 = grid[point2]
        val connections2 = buildSet {
            addAll(connections[node2])
            remove(grid[direction.mirror().next(point2)])
            remove(grid[point1])
        }
        val output = mutableSetOf<Point>()
        // Node 1
        val candidates1 = (connections2.flatMap { connections[it] } - node2).intersect(connections1)
        check(candidates1.size <= 1)
        if (candidates1.isNotEmpty()) {
            val point = direction.next(point1)
            grid[point] = candidates1.first()
            output.add(point)
        }
        // Node 2
        val candidates2 = (connections1.flatMap { connections[it] } - node1).intersect(connections2)
        check(candidates2.size <= 1)
        if (candidates2.isNotEmpty()) {
            val point = direction.next(point2)
            grid[point] = candidates2.first()
            output.add(point)
        }
        return output
    }

    private fun processInput(input: List<String>): NNMap<Int, Set<Int>> {
        val connections = mutableNNMapOf<Int, MutableSet<Int>>()
        for (line in input) {
            val (fromPart, toPart) = line.split("-")
            val from = fromPart.toInt()
            val to = toPart.split(",").map { it.toInt() }.toSet()
            if (from !in connections) {
                connections[from] = mutableSetOf()
            }
            connections[from].addAll(to)
            for (node in to) {
                if (node !in connections) {
                    connections[node] = mutableSetOf()
                }
                connections[node].add(from)
            }
        }
        return connections.toMap().nn()
    }
}