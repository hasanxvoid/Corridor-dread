package com.example.engine.ai

import com.example.data.FloorGridPos
import com.example.data.FloorLayer
import com.example.data.GridPos
import com.example.engine.CorridorMeshBuilder
import com.example.engine.CorridorNavigation
import com.example.engine.DoorEntity
import com.example.engine.KillerEntity
import com.example.engine.StairConnection
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

data class SteerTarget(
    val wx: Float,
    val wz: Float,
    val nextFloorCell: FloorGridPos,
    val blockingDoor: DoorEntity? = null
)

/**
 * Multi-floor pathfinding + corner string-pulling + multi-killer separation + anti-stuck recovery.
 * Prevents killers from snagging on doorframes, walls, or stacking on the same tile.
 */
object PathfinderSteering {

    private val dirs = arrayOf(
        intArrayOf(1, 0),
        intArrayOf(-1, 0),
        intArrayOf(0, 1),
        intArrayOf(0, -1)
    )

    fun findPathMultiFloor(
        floors: List<FloorLayer>,
        stairs: List<StairConnection>,
        start: FloorGridPos,
        goal: FloorGridPos,
        avoidDoor: FloorGridPos? = null,
        maxSteps: Int = 18
    ): List<FloorGridPos> {
        if (start == goal) return emptyList()
        val sorted = floors.sortedBy { it.floorIndex }
        if (sorted.isEmpty()) return emptyList()
        val h = sorted[0].gridRows.size
        val w = sorted[0].gridRows[0].length
        val floorSize = w * h

        val indexByFloorId = HashMap<Int, Int>(sorted.size)
        sorted.forEachIndexed { idx, layer -> indexByFloorId[layer.floorIndex] = idx }
        val startF = indexByFloorId[start.floorIndex] ?: return emptyList()
        val goalF = indexByFloorId[goal.floorIndex] ?: return emptyList()
        val startIdx = startF * floorSize + start.z * w + start.x
        val goalIdx = goalF * floorSize + goal.z * w + goal.x
        val total = sorted.size * floorSize
        if (startIdx !in 0 until total || goalIdx !in 0 until total) return emptyList()

        val visited = BooleanArray(total)
        val parent = IntArray(total) { -1 }
        val queue = ArrayDeque<Int>()
        visited[startIdx] = true
        queue.add(startIdx)

        var found = false
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            if (cur == goalIdx) {
                found = true
                break
            }
            val cf = cur / floorSize
            val rem = cur % floorSize
            val cx = rem % w
            val cz = rem / w
            val layer = sorted[cf]

            for (d in dirs) {
                val nx = cx + d[0]
                val nz = cz + d[1]
                if (avoidDoor != null &&
                    avoidDoor.floorIndex == layer.floorIndex &&
                    nx == avoidDoor.x &&
                    nz == avoidDoor.z
                ) continue
                if (CorridorNavigation.isWalkable(layer.gridRows, nx, nz)) {
                    val nIdx = cf * floorSize + nz * w + nx
                    if (!visited[nIdx]) {
                        visited[nIdx] = true
                        parent[nIdx] = cur
                        queue.add(nIdx)
                    }
                }
            }

            for (sc in stairs) {
                if (sc.x == cx && sc.z == cz) {
                    val nextFloorId = when (layer.floorIndex) {
                        sc.lowerFloorIndex -> sc.upperFloorIndex
                        sc.upperFloorIndex -> sc.lowerFloorIndex
                        else -> null
                    }
                    val nf = nextFloorId?.let { indexByFloorId[it] }
                    if (nf != null) {
                        val nIdx = nf * floorSize + cz * w + cx
                        if (!visited[nIdx]) {
                            visited[nIdx] = true
                            parent[nIdx] = cur
                            queue.add(nIdx)
                        }
                    }
                }
            }
        }

        if (!found) return emptyList()
        val reversed = ArrayList<FloorGridPos>(16)
        var step = goalIdx
        while (step != -1 && step != startIdx) {
            val sf = step / floorSize
            val rem = step % floorSize
            reversed.add(FloorGridPos(sorted[sf].floorIndex, rem % w, rem / w))
            step = parent[step]
        }
        reversed.reverse()
        return if (reversed.size > maxSteps) reversed.subList(0, maxSteps) else reversed
    }

    /**
     * Smooths corridor movement by shortcutting diagonally up to 3 BFS steps ahead whenever
     * an obstacle-free corridor ray exists, avoiding closed doors/walls cleanly.
     */
    fun computeSteerTarget(
        killer: KillerEntity,
        floors: List<FloorLayer>,
        stairs: List<StairConnection>,
        doors: Map<FloorGridPos, DoorEntity>,
        start: FloorGridPos,
        goal: FloorGridPos,
        avoidDoor: FloorGridPos?
    ): SteerTarget? {
        val path = findPathMultiFloor(floors, stairs, start, goal, avoidDoor)
        if (path.isEmpty()) return null
        val firstStep = path.first()
        val firstDoor = doors[firstStep]?.takeIf { it.isSolidNow }
        if (firstDoor != null) {
            return SteerTarget(
                wx = (firstStep.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE,
                wz = (firstStep.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE,
                nextFloorCell = firstStep,
                blockingDoor = firstDoor
            )
        }

        if (firstStep.floorIndex != killer.floorIndex) {
            return SteerTarget(
                wx = (firstStep.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE,
                wz = (firstStep.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE,
                nextFloorCell = firstStep
            )
        }

        val floorLayer = floors.firstOrNull { it.floorIndex == killer.floorIndex } ?: floors.first()
        var chosen = firstStep
        val lookAheadLimit = minOf(3, path.size - 1)
        for (i in 1..lookAheadLimit) {
            val cand = path[i]
            if (cand.floorIndex != killer.floorIndex) break
            if (doors[cand]?.isSolidNow == true) break
            val tx = (cand.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
            val tz = (cand.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
            if (hasClearRadiusRay(floorLayer.gridRows, killer.floorIndex, killer.x, killer.z, tx, tz, doors, 0.28f)) {
                chosen = cand
            } else {
                break
            }
        }

        return SteerTarget(
            wx = (chosen.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE,
            wz = (chosen.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE,
            nextFloorCell = chosen
        )
    }

    /**
     * Swept-circle corridor ray check preventing corner clipping when taking diagonal shortcuts.
     */
    fun hasClearRadiusRay(
        grid: List<String>,
        floorIndex: Int,
        x0: Float,
        z0: Float,
        x1: Float,
        z1: Float,
        doors: Map<FloorGridPos, DoorEntity>,
        radius: Float
    ): Boolean {
        val dist = hypot(x1 - x0, z1 - z0)
        if (dist < 0.1f) return true
        val steps = (dist / 0.22f).toInt().coerceAtLeast(1)
        val dx = (x1 - x0) / steps
        val dz = (z1 - z0) / steps
        var cx = x0
        var cz = z0
        for (s in 1..steps) {
            cx += dx
            cz += dz
            for (ox in floatArrayOf(-radius, radius)) {
                for (oz in floatArrayOf(-radius, radius)) {
                    val gx = ((cx + ox) / CorridorMeshBuilder.CELL_SIZE).toInt()
                    val gz = ((cz + oz) / CorridorMeshBuilder.CELL_SIZE).toInt()
                    if (!CorridorNavigation.isWalkable(grid, gx, gz)) return false
                    if (doors[FloorGridPos(floorIndex, gx, gz)]?.isSolidNow == true) return false
                }
            }
        }
        return true
    }

    /**
     * Soft multi-killer collision avoidance so killers never merge inside the same corridor tile.
     */
    fun computeSeparationForce(
        killer: KillerEntity,
        allKillers: List<KillerEntity>,
        minSeparation: Float = 1.05f
    ): Pair<Float, Float> {
        var pushX = 0f
        var pushZ = 0f
        for (other in allKillers) {
            if (other === killer || other.floorIndex != killer.floorIndex) continue
            val dx = killer.x - other.x
            val dz = killer.z - other.z
            val d = hypot(dx, dz)
            if (d in 0.001f..minSeparation) {
                val weight = (minSeparation - d) / minSeparation
                pushX += (dx / d) * weight
                pushZ += (dz / d) * weight
            } else if (d < 0.001f) {
                pushX += 0.4f
                pushZ -= 0.4f
            }
        }
        return pushX to pushZ
    }

    /**
     * Detects and resolves wall/corner snags automatically if a moving killer fails to progress.
     */
    fun updateStuckRecovery(
        killer: KillerEntity,
        dt: Float,
        isTryingToMove: Boolean,
        floors: List<FloorLayer>,
        rng: Random,
        isFreeCell: (Float, Float, Int) -> Boolean
    ): Boolean {
        if (killer.unstuckNudgeCooldown > 0f) {
            killer.unstuckNudgeCooldown = (killer.unstuckNudgeCooldown - dt).coerceAtLeast(0f)
        }
        if (!isTryingToMove) {
            killer.stuckTimer = 0f
            killer.lastProgressX = killer.x
            killer.lastProgressZ = killer.z
            return false
        }
        val moved = hypot(killer.x - killer.lastProgressX, killer.z - killer.lastProgressZ)
        if (moved >= 0.22f) {
            killer.stuckTimer = 0f
            killer.lastProgressX = killer.x
            killer.lastProgressZ = killer.z
            return false
        }
        killer.stuckTimer += dt
        if (killer.stuckTimer < 0.65f) return false

        killer.stuckTimer = 0f
        killer.unstuckNudgeCooldown = 1.2f

        // Center softly onto nearest walkable tile center to break corner snags
        val gx = (killer.x / CorridorMeshBuilder.CELL_SIZE).toInt()
        val gz = (killer.z / CorridorMeshBuilder.CELL_SIZE).toInt()
        val grid = floors.firstOrNull { it.floorIndex == killer.floorIndex }?.gridRows ?: floors.first().gridRows
        val centerWx = (gx + 0.5f) * CorridorMeshBuilder.CELL_SIZE
        val centerWz = (gz + 0.5f) * CorridorMeshBuilder.CELL_SIZE
        if (CorridorNavigation.isWalkable(grid, gx, gz) && isFreeCell(centerWx, centerWz, killer.floorIndex)) {
            killer.x += (centerWx - killer.x) * 0.65f
            killer.z += (centerWz - killer.z) * 0.65f
        } else {
            val escapeCell = CorridorNavigation.pickNearbySearchCell(grid, GridPos(gx, gz), 1, rng)
            val ex = (escapeCell.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
            val ez = (escapeCell.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
            if (isFreeCell(ex, ez, killer.floorIndex)) {
                killer.x = ex
                killer.z = ez
            }
        }
        killer.targetGrid = null
        killer.targetFloorGrid = null
        killer.lastProgressX = killer.x
        killer.lastProgressZ = killer.z
        return true
    }

    /**
     * Picks an observation / ambush vantage cell at controlled distance outside close front view.
     */
    fun pickFairVantageCell(
        floors: List<FloorLayer>,
        playerFloor: Int,
        playerCell: GridPos,
        playerForwardX: Float,
        playerForwardZ: Float,
        minDistCells: Int,
        maxDistCells: Int,
        rng: Random
    ): FloorGridPos? {
        val layer = floors.firstOrNull { it.floorIndex == playerFloor } ?: return null
        val grid = layer.gridRows
        val candidates = ArrayList<FloorGridPos>()
        for (gz in 1 until grid.size - 1) {
            for (gx in 1 until grid[0].length - 1) {
                if (!CorridorNavigation.isWalkable(grid, gx, gz) || grid[gz][gx] == 'D') continue
                val dx = (gx - playerCell.x).toFloat()
                val dz = (gz - playerCell.z).toFloat()
                val cellDist = hypot(dx, dz)
                if (cellDist < minDistCells || cellDist > maxDistCells) continue
                val dot = (dx * playerForwardX + dz * playerForwardZ) / cellDist.coerceAtLeast(0.01f)
                // Never pick a cell right in front of the player's nose!
                if (dot > 0.35f && cellDist < (minDistCells + 2)) continue
                candidates.add(FloorGridPos(playerFloor, gx, gz))
            }
        }
        return if (candidates.isEmpty()) null else candidates[rng.nextInt(candidates.size)]
    }
}
