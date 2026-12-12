package net.nooii.adventofcode.aoc2026

import com.github.shiguruikai.combinatoricskt.permutationsWithRepetition
import net.nooii.adventofcode.helpers.*

object Day12 {

    private enum class Tile {
        EMPTY, WALL
    }

    private data class Room(
        val id: Char,
        val rMap: PointMap<Char>,
        val mMap: PointMap<Tile>
    )

    private data class SidesKey(
        val enter: PointDirection,
        val exit: PointDirection
    )

    private data class Door(
        val point: Point,
        val side: PointDirection
    )

    @JvmStatic
    fun main(args: Array<String>) {
        val input = InputLoader(AoCYear.AOC_2026).loadStrings("Day12Input")
        val rooms = processInput(input)
        // Runtime ~ 1.5 seconds
        part1(rooms)
    }

    private fun part1(rooms: List<Room>) {
        solution(
            rooms = rooms,
            recursions = 8,
            initialRoom = 'T',
            enter = PointDirection.LEFT,
            exit = PointDirection.RIGHT
        )
    }

    @Suppress("SameParameterValue")
    private fun solution(
        rooms: List<Room>,
        recursions: Int,
        initialRoom: Char,
        enter: PointDirection,
        exit: PointDirection
    ) {
        // Compute mundane level first
        var previous = rooms.associate { room ->
            room.id to computeMundaneLevel(room.mMap)
        }.nn()
        // Then compute N+1 recursive levels
        repeat(recursions + 1) {
            previous = rooms.associate { room ->
                room.id to computeRecursiveLevel(room.rMap, previous)
            }.nn()
        }
        // Get the result
        val result = previous[initialRoom][SidesKey(enter, exit)]
            ?: error("No solution found")
        println(result)
    }

    private fun computeMundaneLevel(mMap: PointMap<Tile>): Map<SidesKey, Long> {
        return computeAllSideCosts { enter, exit ->
            shortestPointCost(mMap, enter, exit)
        }
    }

    private fun computeRecursiveLevel(
        rMap: PointMap<Char>,
        previous: NNMap<Char, Map<SidesKey, Long>>
    ): Map<SidesKey, Long> {
        return computeAllSideCosts { enter, exit ->
            shortestDoorCost(rMap, previous, enter, exit)
        }
    }

    private fun computeAllSideCosts(
        sideCost: (enter: PointDirection, exit: PointDirection) -> Long?
    ): Map<SidesKey, Long> {
        return PointDirection.entries
            .permutationsWithRepetition(2)
            .filter { (enter, exit) -> enter != exit }
            .mapNotNull { (enter, exit) ->
                sideCost(enter, exit)?.let { cost -> SidesKey(enter, exit) to cost }
            }
            .toMap()
    }

    private fun shortestPointCost(
        mMap: PointMap<Tile>,
        enter: PointDirection,
        exit: PointDirection
    ): Long? {
        val result = traverse(
            start = mMap.getDoorPoint(enter),
            traverseMode = TraverseMode.ToEnd { it == mMap.getDoorPoint(exit) },
            nextItems = { current ->
                PointDirection.entries.mapNotNull { direction ->
                    val next = direction.next(current)
                    next.takeIf { it in mMap && mMap[it] == Tile.EMPTY }
                }.map { ItemWithCost(it, 1) }
            }
        )
        return result?.cost
    }

    private fun shortestDoorCost(
        rMap: PointMap<Char>,
        previous: NNMap<Char, Map<SidesKey, Long>>,
        enter: PointDirection,
        exit: PointDirection
    ): Long? {
        val result = traverse(
            start = Door(rMap.getDoorPoint(enter), enter),
            traverseMode = TraverseMode.ToEnd { it == Door(rMap.getDoorPoint(exit), exit) },
            nextItems = { current ->
                val previousRoomCosts = previous[rMap[current.point]]
                val innerMoves = previousRoomCosts
                    .filterKeys { it.enter == current.side }
                    .map { (sidesKey, cost) ->
                        ItemWithCost(Door(current.point, sidesKey.exit), cost)
                    }
                val neighbor = current.side.next(current.point)
                // If we cross to the other tile's door, we must add this crossing to the cost
                val crossingMove = if (rMap.isInRange(neighbor)) {
                    listOf(ItemWithCost(Door(neighbor, current.side.mirror()), 1))
                } else {
                    emptyList()
                }
                innerMoves + crossingMove
            }
        )
        return result?.cost
    }

    private fun PointMap<*>.getDoorPoint(direction: PointDirection): Point {
        // Assume the point is exactly in the middle of a side
        return when (direction) {
            PointDirection.UP -> Point(width / 2, 0)
            PointDirection.DOWN -> Point(width / 2, height - 1)
            PointDirection.LEFT -> Point(0, height / 2)
            PointDirection.RIGHT -> Point(width - 1, height / 2)
        }
    }

    private fun processInput(input: List<String>): List<Room> {
        val roomNameRegex = Regex("Room \"(.)\":")
        val roomsInput = input.joinToString("\n")
            .split("\n\n\n")
            .map { it.lines() }
        return roomsInput.map { roomInput ->
            val (roomName, rMapInput, mMapInput) = roomInput.splitByEmptyLine()
            val id = roomNameRegex.captureFirstMatch(roomName.first()).first().first()
            val rMap = PointMap.filled(
                width = rMapInput.first().length,
                height = rMapInput.size,
            ) { x, y ->
                rMapInput[y][x]
            }
            val mMap = PointMap.filled(
                width = mMapInput.first().length,
                height = mMapInput.size
            ) { x, y ->
                when (mMapInput[y][x]) {
                    '#' -> Tile.WALL
                    '.' -> Tile.EMPTY
                    else -> error("Invalid symbol")
                }
            }
            Room(id, rMap, mMap)
        }
    }
}