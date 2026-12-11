package net.nooii.adventofcode.aoc2026

import net.nooii.adventofcode.helpers.*

object Day10 {

    private enum class Tile {
        START, EMPTY, WALL, SHELTER
    }

    @JvmStatic
    fun main(args: Array<String>) {
        val input = InputLoader(AoCYear.AOC_2026).loadStrings("Day10Input")
        val areas = processInput(input)
        part1(areas)
        // Runtime ~ 1.5 seconds
        part2(areas)
    }

    private fun part1(areas: List<PointMap<Tile>>) {
        val costs = areas.map { tiles ->
            val robots = tiles.filter { it.value == Tile.START }.keys
            robots.sumOf { findShortestPath(tiles, it).cost }
        }
        println(costs.product())
    }

    private fun part2(areas: List<PointMap<Tile>>) {
        val costs = areas.map { tiles ->
            val robots = tiles.filter { it.value == Tile.START }.keys.toList()
            val shortestPaths = precomputeShortestPaths(tiles)
            val result = traverse(
                start = robots,
                heuristic = { state ->
                    // Not the best heuristic, but still meaningful
                    state.maxOf { shortestPaths[it] }
                },
                traverseMode = TraverseMode.ToEnd { robots ->
                    robots.all { tiles[it] == Tile.SHELTER }
                },
                nextItems = { robots ->
                    PointDirection.entries.map { direction ->
                        robots
                            .map { robot ->
                                val next = direction.next(robot)
                                if (tiles[next] != Tile.WALL) next else robot
                            }
                            .takeIf { it != robots }
                            ?.let { ItemWithCost(it, 1) }
                    }
                }
            )
            result?.cost ?: error("No solution found")
        }
        println(costs.product())
    }

    private fun precomputeShortestPaths(tiles: PointMap<Tile>): NNMap<Point, Long> {
        // Precompute the shortest path from each non-wall tile to the closest shelter
        val map = mutableMapOf<Point, Long>()
        forEachPoint(tiles) { point, tile ->
            if (tile != Tile.WALL) {
                map[point] = findShortestPath(tiles, point).cost
            }
        }
        return map.nn()
    }

    private fun findShortestPath(tiles: PointMap<Tile>, start: Point): TraverseResult<Point> {
        val result = traverse(
            start = start,
            traverseMode = TraverseMode.ToEnd { tiles[it] == Tile.SHELTER },
            nextItems = { point ->
                PointDirection.entries
                    .map { direction -> direction.next(point) }
                    .filter { tiles[it] != Tile.WALL }
                    .map { ItemWithCost(it, 1) }
            }
        )
        return result ?: error("No path found")
    }

    private fun parseArea(input: List<String>): PointMap<Tile> {
        return PointMap.filled(input.first().length, input.size) { x, y ->
            when (input[y][x]) {
                '#' -> Tile.WALL
                '@' -> Tile.START
                'S' -> Tile.SHELTER
                '.' -> Tile.EMPTY
                else -> error("Invalid symbol")
            }
        }
    }

    private fun processInput(input: List<String>): List<PointMap<Tile>> {
        return input.splitByEmptyLine().map { parseArea(it) }
    }
}