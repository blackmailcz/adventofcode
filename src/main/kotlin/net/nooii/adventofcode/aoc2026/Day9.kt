package net.nooii.adventofcode.aoc2026

import net.nooii.adventofcode.helpers.*
import net.nooii.adventofcode.helpers.PointDirection.*

private typealias PortPairing = Set<Set<Pair<Point, PointDirection>>>

object Day9 {

    private data class Area(
        val width: Int,
        val height: Int,
        val tiles: MutableMap<Point, Tile>
    ) {

        val size = width * height

        fun isInRange(point: Point): Boolean {
            return point.x in IntRange(0, width - 1) && point.y in IntRange(0, height - 1)
        }

        fun isFree(point: Point): Boolean {
            return isInRange(point) && point !in tiles
        }
    }

    private enum class CornerType(
        val symbol: Char,
        val cost: Int,
        val directions: Set<PointDirection>,
    ) {
        DOWN_RIGHT('F', 5, setOf(DOWN, RIGHT)),
        DOWN_LEFT('7', 7, setOf(DOWN, LEFT)),
        UP_RIGHT('L', 11, setOf(UP, RIGHT)),
        UP_LEFT('J', 13, setOf(UP, LEFT));
    }

    private enum class StraightType(
        val symbol: Char,
        val cost: Int,
        val axis: Axis
    ) {
        VERTICAL('|', 2, Axis.VERTICAL),
        HORIZONTAL('-', 3, Axis.HORIZONTAL);

        val directions: Set<PointDirection> by lazy {
            when (this) {
                VERTICAL -> setOf(UP, DOWN)
                HORIZONTAL -> setOf(LEFT, RIGHT)
            }
        }
    }

    private sealed interface Tile {

        val cost: Int
        val axes: Set<Axis>
        val directions: Set<PointDirection>

        data object Obstruction : Tile {
            override val cost: Int = 0
            override val axes: Set<Axis> = emptySet()
            override val directions: Set<PointDirection> = emptySet()
            override fun toString(): String = "#"
        }

        data class Straight(val type: StraightType) : Tile {
            override val cost: Int = type.cost
            override val axes: Set<Axis> = setOf(type.axis)
            override val directions: Set<PointDirection> = type.directions
            override fun toString(): String = type.symbol.toString()
        }

        data class Corner(val type: CornerType) : Tile {
            override val cost: Int = type.cost
            override val axes: Set<Axis> = type.directions.map { it.axis }.toSet()
            override val directions: Set<PointDirection> = type.directions
            override fun toString(): String = type.symbol.toString()
        }
    }

    private class State(
        val area: Area,
        chunk: Set<Point>
    ) {

        val tiles = mutableMapOf<Point, Tile>()
        val remaining = chunk.toMutableSet()
        private val legality = mutableNNMapOf<Point, Set<Tile>>()

        init {
            for (point in chunk) {
                legality[point] = computeLegalTiles(this, point)
            }
        }

        private constructor(other: State) : this(other.area, emptySet()) {
            tiles.putAll(other.tiles)
            remaining.addAll(other.remaining)
            legality.putAll(other.legality)
        }

        fun copy(): State {
            return State(this)
        }

        fun getNext(): Point? {
            return remaining.minByOrNull { legality[it].size }
        }

        fun legalTilesOf(point: Point): Set<Tile> {
            return legality[point]
        }

        fun getTile(point: Point): Tile? {
            if (!area.isInRange(point)) {
                return null
            }
            return area.tiles[point] ?: tiles[point]
        }

        fun addTile(point: Point, tile: Tile): Boolean {
            // Check legality
            if (tile !in legality[point]) return false
            // Place
            tiles[point] = tile
            remaining.remove(point)
            legality.remove(point)
            // Check + update legality of neighbors
            for (direction in PointDirection.entries) {
                val next = direction.next(point)
                if (next in legality) {
                    val nextLegalTiles = computeLegalTiles(this, next)
                    if (nextLegalTiles.isEmpty()) {
                        return false
                    }
                    legality[next] = nextLegalTiles
                }
            }
            return true
        }

        private fun computeLegalTiles(state: State, point: Point): Set<Tile> {
            val directions = PointDirection.entries.filter { direction ->
                val next = direction.next(point)
                val tile = state.getTile(next)
                val mirror = direction.mirror()
                when {
                    !state.area.isInRange(next) -> false
                    tile == null -> true
                    else -> mirror in tile.directions
                }
            }.toSet()
            // Directions where a placed neighbor opens toward this point - this tile must open that way too
            val required = PointDirection.entries.filter { direction ->
                val tile = state.getTile(direction.next(point))
                tile != null && direction.mirror() in tile.directions
            }.toSet()

            val legalTiles = mutableSetOf<Tile>()
            for (straight in StraightType.entries) {
                if (isLegal(straight.directions, directions, required)) {
                    legalTiles.add(Tile.Straight(straight))
                }
            }
            for (corner in CornerType.entries) {
                if (isLegal(corner.directions, directions, required)) {
                    legalTiles.add(Tile.Corner(corner))
                }
            }
            return legalTiles
        }

        private fun isLegal(
            tileDirections: Set<PointDirection>,
            allowed: Set<PointDirection>,
            required: Set<PointDirection>
        ): Boolean {
            return tileDirections.all { it in allowed } && required.all { it in tileDirections }
        }
    }

    @JvmStatic
    fun main(args: Array<String>) {
        val input = InputLoader(AoCYear.AOC_2026).loadStrings("Day9Input")
        val area = processInput(input)
        // Runtime ~ 500 ms
        part1(area)
        // Runtime ~ 800 ms
        part2(area)
    }

    private fun part1(inArea: Area) {
        val area = computePartialArea(inArea)
        val cost = computeCost(area)
        println(cost)
    }

    private fun part2(inArea: Area) {
        val area = computePartialArea(inArea)
        val outArea = computePartialArea(inArea)
        val freePoints = pointRange(
            xRange = 0 until area.width,
            yRange = 0 until area.height,
            filter = { area.isFree(it) }
        )
        val chunks = splitFreePointsToChunks(freePoints)
        val options = chunks.map { chunk ->
            val state = State(area, chunk)
            val localSolutions = mutableListOf<State>()
            localSearch(state, localSolutions)
            localSolutions
                .associateBy { computePortPairing(it, chunk) }
                .map { (pairing, localSolution) -> pairing to localSolution }
        }
        val solutions = globalSearch(area, chunks, options)
        check(solutions.size == 1)
        for (localSolution in solutions.first()) {
            outArea.tiles.putAll(localSolution.tiles)
        }
        val cost = computeCost(outArea)
        println(cost)
    }

    private fun findPartnerPort(
        area: Area,
        port: Pair<Point, PointDirection>,
        allFreePoints: Set<Point>
    ): Pair<Point, PointDirection>? {
        // Start on the fixed tile just outside the port
        var arrival = port.second.mirror()
        var current = port.second.next(port.first)
        var steps = 0
        while (steps <= area.size) {
            // Fixed tile must exist
            val tile = area.tiles[current] ?: return null
            // Leave through the opening we did not come in by
            val exit = tile.directions.find { it != arrival } ?: return null
            val next = exit.next(current)
            // Reached a free tile - its port faces back
            if (next in allFreePoints) {
                return next to exit.mirror()
            }
            // Otherwise keep following the fixed pipe
            current = next
            arrival = exit.mirror()
            steps++
        }
        return null
    }

    private fun globalSearch(
        area: Area,
        chunks: List<Set<Point>>,
        options: List<List<Pair<PortPairing, State>>>
    ): List<List<State>> {
        val allFreePoints = chunks.flatten().toSet()
        val ports = options.flatMap { chunkOptions ->
            chunkOptions.flatMap { (pairing, _) ->
                pairing.flatten()
            }
        }.distinct()
        if (ports.isEmpty()) {
            return emptyList()
        }
        val portIndex = ports.withIndex()
            .associate { (i, port) -> Pair(port, i) }
            .nn()
        // Every port starts as its own group
        val parents = MutableList(ports.size) { it }
        val groupSizes = MutableList(ports.size) { 1 }
        // Fixed paths: every port must have exactly one, otherwise no loop can pass through it
        for (port in ports) {
            val partnerPort = findPartnerPort(area, port, allFreePoints) ?: return emptyList()
            if (partnerPort !in portIndex) {
                return emptyList()
            }
            val root1 = findRoot(parents, portIndex[port])
            val root2 = findRoot(parents, portIndex[partnerPort])
            if (root1 != root2) {
                parents[root2] = root1
                groupSizes[root1] += groupSizes[root2]
            }
        }

        val solutions = mutableListOf<List<State>>()
        searchChunkPairings(
            options = options,
            portIndex = portIndex,
            portCount = ports.size,
            chunkIndex = 0,
            parents = parents,
            groupSizes = groupSizes,
            chosenSolutions = emptyList(),
            solutions = solutions
        )
        return solutions
    }

    private fun findRoot(parents: List<Int>, point: Int): Int {
        var root = point
        while (parents[root] != root) {
            root = parents[root]
        }
        return root
    }

    private fun searchChunkPairings(
        options: List<List<Pair<PortPairing, State>>>,
        portIndex: NNMap<Pair<Point, PointDirection>, Int>,
        portCount: Int,
        chunkIndex: Int,
        parents: List<Int>,
        groupSizes: List<Int>,
        chosenSolutions: List<State>,
        solutions: MutableList<List<State>>
    ) {
        if (chunkIndex == options.size) {
            if (groupSizes[findRoot(parents, 0)] == portCount) {
                solutions.add(chosenSolutions)
            }
            return
        }
        for ((pairing, localSolution) in options[chunkIndex]) {
            val nextParents = parents.toMutableList()
            val nextGroupSizes = groupSizes.toMutableList()
            var isValid = true
            for (pair in pairing) {
                val (port1, port2) = pair.toList()
                val root1 = findRoot(nextParents, portIndex[port1])
                val root2 = findRoot(nextParents, portIndex[port2])
                if (root1 == root2) {
                    // We can only close a cycle when it already covers every port
                    if (nextGroupSizes[root1] != portCount) {
                        isValid = false
                        break
                    }
                } else {
                    nextParents[root2] = root1
                    nextGroupSizes[root1] += nextGroupSizes[root2]
                }
            }
            if (isValid) {
                searchChunkPairings(
                    options = options,
                    portIndex = portIndex,
                    portCount = portCount,
                    chunkIndex = chunkIndex + 1,
                    parents = nextParents,
                    groupSizes = nextGroupSizes,
                    chosenSolutions = chosenSolutions + localSolution,
                    solutions = solutions
                )
            }
        }
    }

    private fun computePortPairing(localSolution: State, chunk: Set<Point>): PortPairing {
        val pairs = mutableSetOf<Set<Pair<Point, PointDirection>>>()
        for (start in chunk) {
            val tile = localSolution.getTile(start) ?: continue
            for (outward in tile.directions) {
                // Only openings that leave the chunk are ports
                if (outward.next(start) in chunk) {
                    continue
                }
                // Enter the chunk from this port
                var current = start
                var arrival = outward
                var end: Pair<Point, PointDirection>
                while (true) {
                    val tile = localSolution.getTile(current)
                        ?: error("Missing tile at $current")
                    // Leave through the opening we did not enter by
                    val exit = tile.directions.first { it != arrival }
                    val next = exit.next(current)
                    // Stop at the next port that leaves the chunk
                    if (next !in chunk) {
                        end = Pair(current, exit)
                        break
                    }
                    current = next
                    arrival = exit.mirror()
                }
                pairs.add(setOf(Pair(start, outward), end))
            }
        }
        return pairs
    }

    private fun localSearch(state: State, results: MutableList<State>) {
        val point = state.getNext()
        if (point == null) {
            results.add(state)
            return
        }
        for (tile in state.legalTilesOf(point)) {
            val next = state.copy()
            if (!next.addTile(point, tile)) {
                continue
            }
            localSearch(next, results)
        }
    }

    private fun splitFreePointsToChunks(freePoints: Set<Point>): List<Set<Point>> {
        val unvisited = freePoints.toMutableSet()
        val chunks = mutableListOf<Set<Point>>()
        while (unvisited.isNotEmpty()) {
            val start = unvisited.first()
            unvisited.remove(start)
            val chunk = mutableSetOf(start)
            val queue = ArrayDeque(listOf(start))
            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                for (direction in PointDirection.entries) {
                    val neighbor = direction.next(current)
                    if (unvisited.remove(neighbor)) {
                        chunk.add(neighbor)
                        queue.addLast(neighbor)
                    }
                }
            }
            chunks.add(chunk)
        }
        return chunks
    }

    private fun computePartialArea(inArea: Area): Area {
        val area = Area(inArea.width, inArea.height, inArea.tiles.copy())
        // Fill corners
        area.tiles[Point(0, 0)] = Tile.Corner(CornerType.DOWN_RIGHT)
        area.tiles[Point(area.width - 1, 0)] = Tile.Corner(CornerType.DOWN_LEFT)
        area.tiles[Point(0, area.height - 1)] = Tile.Corner(CornerType.UP_RIGHT)
        area.tiles[Point(area.width - 1, area.height - 1)] = Tile.Corner(CornerType.UP_LEFT)

        var pointAdded = true
        while (pointAdded) {
            pointAdded = false
            val nextTiles = mutableMapOf<Point, Tile>()
            for (y in 0 until area.height) {
                for (x in 0 until area.width) {
                    val point = Point(x, y)
                    val tile = area.tiles[point]
                    val directions = checkDirections(point, tile, area)
                    for (direction in directions) {
                        val next = direction.next(point)
                        val nextTile = determineTile(next, area)
                        if (nextTile != null) {
                            nextTiles[next] = nextTile
                            pointAdded = true
                        }
                    }
                }
            }
            area.tiles.putAll(nextTiles)
        }
        return area
    }

    private fun computeCost(area: Area): Long {
        return area.tiles.entries.sumOf { (point, tile) ->
            tile.cost * (1 + 1000L * point.x + point.y)
        }
    }

    private fun determineTile(point: Point, area: Area): Tile? {
        val legalDirections = getLegalDirections(point, area)
        val directions = if (legalDirections.size < 2) {
            return null
        } else if (legalDirections.size == 2) {
            legalDirections
        } else {
            val neighbors = legalDirections.filter { it.next(point) in area.tiles }.toSet()
            if (neighbors.size == 2) {
                neighbors
            } else {
                return null
            }
        }
        for (straight in StraightType.entries) {
            if (straight.directions == directions) {
                return Tile.Straight(straight)
            }
        }
        for (corner in CornerType.entries) {
            if (corner.directions == directions) {
                return Tile.Corner(corner)
            }
        }
        return null
    }

    private fun checkDirections(point: Point, tile: Tile?, area: Area): Set<PointDirection> {
        val directions = when (tile) {
            null, is Tile.Obstruction -> PointDirection.entries
            is Tile.Straight -> tile.type.axis.directions()
            is Tile.Corner -> tile.type.directions
        }
        return directions.filter { direction -> area.isFree(direction.next(point)) }.toSet()
    }

    private fun getLegalDirections(point: Point, area: Area): Set<PointDirection> {
        return PointDirection.entries.filter { direction ->
            val next = direction.next(point)
            if (!area.isInRange(next)) {
                false
            } else {
                when (val tile = area.tiles[next]) {
                    null -> true
                    is Tile.Obstruction -> false
                    is Tile.Corner -> direction in tile.type.directions.map { it.mirror() }
                    is Tile.Straight -> direction in tile.type.directions.map { it.mirror() }
                }
            }
        }.toSet()
    }

    private fun processInput(input: List<String>): Area {
        val width = input.first().length
        val height = input.size
        val tiles = mutableMapOf<Point, Tile>()
        forEachPoint(0 until width, 0 until height) { point ->
            val tile = when (input[point.y][point.x]) {
                '#' -> Tile.Obstruction
                '|' -> Tile.Straight(StraightType.VERTICAL)
                '-' -> Tile.Straight(StraightType.HORIZONTAL)
                'F' -> Tile.Corner(CornerType.DOWN_RIGHT)
                '7' -> Tile.Corner(CornerType.DOWN_LEFT)
                'L' -> Tile.Corner(CornerType.UP_RIGHT)
                'J' -> Tile.Corner(CornerType.UP_LEFT)
                else -> null
            }
            tile?.let { tiles[point] = it }
        }
        return Area(width, height, tiles)
    }
}