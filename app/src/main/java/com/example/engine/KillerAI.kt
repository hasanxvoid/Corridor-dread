package com.example.engine

import com.example.data.FloorGridPos
import com.example.data.FloorLayer
import com.example.data.GridPos
import com.example.data.KillerAiState
import com.example.data.KillerType
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Physical 3D Interactive Door entity supporting smooth swinging, locking, barricading,
 * monster knocking/shaking, wood cracking damage, and violent smash-through!
 */
class DoorEntity(
    val gridPos: GridPos,
    val spansAlongX: Boolean,
    val floorIndex: Int = 0,
    val baseY: Float = 0f
) {
    val floorGridPos: FloorGridPos get() = FloorGridPos(floorIndex, gridPos.x, gridPos.z)
    var isOpen: Boolean = false
    var isLocked: Boolean = false
    var isBarricaded: Boolean = false
    var isBroken: Boolean = false
    var durability: Float = 100f
    var maxDurability: Float = 100f
    var openAngleDeg: Float = 0f
    var shakeAmount: Float = 0f
    var siegeHitsTaken: Int = 0
    var activeSiegeTimer: Float = 0f

    val isSolidNow: Boolean
        get() = !isBroken && !isOpen && openAngleDeg < 38f

    val isDamaged: Boolean
        get() = !isBroken && durability < maxDurability * 0.72f
}

data class StairConnection(
    val lowerFloorIndex: Int,
    val upperFloorIndex: Int,
    val lowerBaseY: Float,
    val upperBaseY: Float,
    val x: Int,
    val z: Int,
    val climbDirX: Int,
    val climbDirZ: Int
)

/**
 * Runtime AI & articulated animation parameters for each Blackwood horror stalker.
 * Full state machine: IDLE -> PATROL -> AMBUSH_WAIT -> INVESTIGATE -> CHASE -> DOOR_SIEGE -> SEARCH -> ATTACK -> STUNNED.
 */
class KillerEntity(
    val type: KillerType,
    var x: Float,
    var z: Float,
    var state: KillerAiState = KillerAiState.PATROL,
    var floorIndex: Int = 0,
    var groundY: Float = 0f
) {
    var targetGrid: GridPos? = null
    var targetFloorGrid: FloorGridPos? = null
    var lastKnownPlayerGrid: GridPos? = null
    var lastKnownPlayerFloorGrid: FloorGridPos? = null
    var stateTimer: Float = 0f
    var stunTimer: Float = 0f
    var attackCooldown: Float = 0f
    var cueCooldown: Float = 4f
    var dialogueCooldown: Float = 5f
    var walkPhase: Float = Random.nextFloat() * 6.28f
    var lungeAmount: Float = 0f
    var headTwitch: Float = 0f
    var twitchTimer: Float = 1.5f + Random.nextFloat() * 2.5f
    var chaseMemoryTimer: Float = 0f

    // Door-Siege & Alternate Route Circling state
    var siegeDoorPos: GridPos? = null
    var siegeDoorFloorPos: FloorGridPos? = null
    var avoidDoorPos: GridPos? = null
    var avoidDoorFloorPos: FloorGridPos? = null
    var avoidDoorTimer: Float = 0f
    var doorBangTimer: Float = 0f
    var doorBangCount: Int = 0
    var fakeSilenceTimer: Float = 0f
    var triedHandle: Boolean = false
    var searchSweepsLeft: Int = 0

    // Specialized 10-Killer Signature AI & Turn-Around Trap state
    var watchingFrozenTimer: Float = 0f
    var wasWatchedLastTick: Boolean = false
    var teleportCooldown: Float = 0f
    var phoneAmbushTimer: Float = 0f
    var behindTrapArmed: Boolean = false
    var doorwayFreezeDone: Boolean = false
    var idleActivityLabel: String = ""
    var zoneIndex: Int = 0
    var suspiciousTimer: Float = 0f

    // Genuine 3D Character Orientation, Smooth Turning & Head Tracking
    var yawDeg: Float = Random.nextFloat() * 360f
    var hp: Int = 100
    val maxHp: Int = 100
    var defeated: Boolean = false
    var headYawDeg: Float = 0f
    var headPitchDeg: Float = 0f
    var animTimeSec: Float = Random.nextFloat() * 4f

    // 12-State Horror FSM, Readable Attack Telegraph, Anti-Stuck & Home Patrol Anchor
    var homePatrolPos: FloorGridPos? = null
    var attackWindupTimer: Float = 0f
    var recoverTimer: Float = 0f
    var retreatTimer: Float = 0f
    var observeTimer: Float = 0f
    var fearWatchedBuild: Float = 0f
    var fakeRetreatPending: Boolean = false
    var lastProgressX: Float = x
    var lastProgressZ: Float = z
    var stuckTimer: Float = 0f
    var unstuckNudgeCooldown: Float = 0f
}

object CorridorNavigation {

    private val dirs = arrayOf(
        intArrayOf(1, 0),
        intArrayOf(-1, 0),
        intArrayOf(0, 1),
        intArrayOf(0, -1)
    )

    fun isWalkable(grid: List<String>, gx: Int, gz: Int): Boolean {
        if (gz < 0 || gz >= grid.size || gx < 0 || gx >= grid[0].length) return false
        val c = grid[gz][gx]
        return c != '#' && c != 'F'
    }

    /**
     * Discovers all 3D UP ('^') <-> DOWN ('v') staircase connections across sorted FloorLayers
     * and automatically infers the climb direction (from lower floor entry edge to upper floor exit edge).
     */
    fun findStairConnections(floors: List<FloorLayer>): List<StairConnection> {
        if (floors.size <= 1) return emptyList()
        val sorted = floors.sortedBy { it.floorIndex }
        val result = ArrayList<StairConnection>()
        for (i in 0 until sorted.size - 1) {
            val lower = sorted[i]
            val upper = sorted[i + 1]
            val h = minOf(lower.gridRows.size, upper.gridRows.size)
            val w = minOf(lower.gridRows[0].length, upper.gridRows[0].length)
            for (gz in 0 until h) {
                for (gx in 0 until w) {
                    if (lower.gridRows[gz][gx] == '^' && upper.gridRows[gz][gx] == 'v') {
                        var bestDx = 0
                        var bestDz = -1
                        var bestScore = -1
                        for (d in dirs) {
                            val dx = d[0]
                            val dz = d[1]
                            val lowerEntryOpen = isWalkable(lower.gridRows, gx - dx, gz - dz)
                            val upperExitOpen = isWalkable(upper.gridRows, gx + dx, gz + dz)
                            if (lowerEntryOpen && upperExitOpen) {
                                var score = 2
                                if (!isWalkable(lower.gridRows, gx + dx, gz + dz)) score += 1
                                if (!isWalkable(upper.gridRows, gx - dx, gz - dz)) score += 1
                                if (score > bestScore) {
                                    bestScore = score
                                    bestDx = dx
                                    bestDz = dz
                                }
                            }
                        }
                        result.add(
                            StairConnection(
                                lowerFloorIndex = lower.floorIndex,
                                upperFloorIndex = upper.floorIndex,
                                lowerBaseY = lower.baseY,
                                upperBaseY = upper.baseY,
                                x = gx,
                                z = gz,
                                climbDirX = bestDx,
                                climbDirZ = bestDz
                            )
                        )
                    }
                }
            }
        }
        return result
    }

    /**
     * Accurately determines door slab orientation for both double-wall and single-wall doorways.
     * Returns true when the door spans along X (blocking North-South travel) and false when
     * it spans along Z (blocking East-West travel).
     */
    fun computeDoorSpansAlongX(grid: List<String>, gx: Int, gz: Int): Boolean {
        val h = grid.size
        val w = grid[0].length
        val leftWall = gx > 0 && grid[gz][gx - 1] == '#'
        val rightWall = gx < w - 1 && grid[gz][gx + 1] == '#'
        val topWall = gz > 0 && grid[gz - 1][gx] == '#'
        val bottomWall = gz < h - 1 && grid[gz + 1][gx] == '#'
        val horizWalls = (if (leftWall) 1 else 0) + (if (rightWall) 1 else 0)
        val vertWalls = (if (topWall) 1 else 0) + (if (bottomWall) 1 else 0)
        return when {
            horizWalls == 2 && vertWalls < 2 -> true
            vertWalls == 2 && horizWalls < 2 -> false
            horizWalls > vertWalls -> true
            vertWalls > horizWalls -> false
            !topWall && !bottomWall -> true
            !leftWall && !rightWall -> false
            else -> leftWall || rightWall
        }
    }

    fun isVisionBlocking(
        grid: List<String>,
        gx: Int,
        gz: Int,
        doors: Map<GridPos, DoorEntity> = emptyMap()
    ): Boolean {
        if (gz < 0 || gz >= grid.size || gx < 0 || gx >= grid[0].length) return true
        if (grid[gz][gx] == '#') return true
        val door = doors[GridPos(gx, gz)]
        if (door != null && door.isSolidNow) return true
        return false
    }

    fun isVisionBlockingMultiFloor(
        grid: List<String>,
        floorIndex: Int,
        gx: Int,
        gz: Int,
        doors: Map<FloorGridPos, DoorEntity>
    ): Boolean {
        if (gz < 0 || gz >= grid.size || gx < 0 || gx >= grid[0].length) return true
        if (grid[gz][gx] == '#') return true
        val door = doors[FloorGridPos(floorIndex, gx, gz)]
        if (door != null && door.isSolidNow) return true
        return false
    }

    /**
     * BFS shortest pathfinding. Optionally avoids a specific locked/barricaded door so monsters
     * can intelligently circle around to an alternate room entrance!
     */
    fun nextStepToward(
        grid: List<String>,
        start: GridPos,
        goal: GridPos,
        avoidDoor: GridPos? = null
    ): GridPos? {
        if (start == goal) return goal
        val h = grid.size
        val w = grid[0].length
        val visited = BooleanArray(w * h)
        val parent = IntArray(w * h) { -1 }
        val queue = ArrayDeque<Int>()

        val startIdx = start.z * w + start.x
        val goalIdx = goal.z * w + goal.x
        if (startIdx < 0 || startIdx >= w * h || goalIdx < 0 || goalIdx >= w * h) return null

        visited[startIdx] = true
        queue.add(startIdx)

        var found = false
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            if (cur == goalIdx) {
                found = true
                break
            }
            val cx = cur % w
            val cz = cur / w
            for (d in dirs) {
                val nx = cx + d[0]
                val nz = cz + d[1]
                if (avoidDoor != null && nx == avoidDoor.x && nz == avoidDoor.z) continue
                if (isWalkable(grid, nx, nz)) {
                    val nIdx = nz * w + nx
                    if (!visited[nIdx]) {
                        visited[nIdx] = true
                        parent[nIdx] = cur
                        queue.add(nIdx)
                    }
                }
            }
        }

        if (!found) return null
        var step = goalIdx
        while (parent[step] != -1 && parent[step] != startIdx) {
            step = parent[step]
        }
        return GridPos(step % w, step / w)
    }

    /**
     * Multi-floor 3D BFS pathfinding across Up ('^') and Down ('v') staircase connections!
     */
    fun nextStepTowardMultiFloor(
        floors: List<FloorLayer>,
        stairs: List<StairConnection>,
        start: FloorGridPos,
        goal: FloorGridPos,
        avoidDoor: FloorGridPos? = null
    ): FloorGridPos? {
        if (start == goal) return goal
        if (floors.size <= 1) {
            val s = nextStepToward(
                floors.first().gridRows,
                GridPos(start.x, start.z),
                GridPos(goal.x, goal.z),
                avoidDoor?.let { GridPos(it.x, it.z) }
            ) ?: return null
            return FloorGridPos(start.floorIndex, s.x, s.z)
        }

        val sorted = floors.sortedBy { it.floorIndex }
        val floorCount = sorted.size
        val h = sorted[0].gridRows.size
        val w = sorted[0].gridRows[0].length
        val floorSize = w * h

        val indexByFloorId = HashMap<Int, Int>(floorCount)
        sorted.forEachIndexed { idx, layer -> indexByFloorId[layer.floorIndex] = idx }

        val startF = indexByFloorId[start.floorIndex] ?: return null
        val goalF = indexByFloorId[goal.floorIndex] ?: return null
        val startIdx = startF * floorSize + start.z * w + start.x
        val goalIdx = goalF * floorSize + goal.z * w + goal.x
        val total = floorCount * floorSize
        if (startIdx < 0 || startIdx >= total || goalIdx < 0 || goalIdx >= total) return null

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

            // 4 horizontal neighbors on same floor
            for (d in dirs) {
                val nx = cx + d[0]
                val nz = cz + d[1]
                if (avoidDoor != null &&
                    avoidDoor.floorIndex == layer.floorIndex &&
                    nx == avoidDoor.x &&
                    nz == avoidDoor.z
                ) continue
                if (isWalkable(layer.gridRows, nx, nz)) {
                    val nIdx = cf * floorSize + nz * w + nx
                    if (!visited[nIdx]) {
                        visited[nIdx] = true
                        parent[nIdx] = cur
                        queue.add(nIdx)
                    }
                }
            }

            // Vertical stair traversal (^ <-> v)
            for (sc in stairs) {
                if (sc.x == cx && sc.z == cz) {
                    val nextFloorId = when (layer.floorIndex) {
                        sc.lowerFloorIndex -> sc.upperFloorIndex
                        sc.upperFloorIndex -> sc.lowerFloorIndex
                        else -> null
                    }
                    if (nextFloorId != null) {
                        val nf = indexByFloorId[nextFloorId]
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
        }

        if (!found) return null
        var step = goalIdx
        while (parent[step] != -1 && parent[step] != startIdx) {
            step = parent[step]
        }
        val sf = step / floorSize
        val srem = step % floorSize
        return FloorGridPos(sorted[sf].floorIndex, srem % w, srem / w)
    }

    /**
     * Picks a nearby walkable room/corridor cell around a center point for realistic room searching
     * after the player hides or breaks line of sight.
     */
    fun pickNearbySearchCell(grid: List<String>, center: GridPos, radius: Int, rng: Random): GridPos {
        val candidates = ArrayList<GridPos>()
        for (dz in -radius..radius) {
            for (dx in -radius..radius) {
                if (dx == 0 && dz == 0) continue
                val nx = center.x + dx
                val nz = center.z + dz
                if (isWalkable(grid, nx, nz) && grid[nz][nx] != 'D' && grid[nz][nx] != '^' && grid[nz][nx] != 'v') {
                    candidates.add(GridPos(nx, nz))
                }
            }
        }
        return if (candidates.isEmpty()) center else candidates[rng.nextInt(candidates.size)]
    }

    fun hasLineOfSight(
        grid: List<String>,
        x0: Float,
        z0: Float,
        x1: Float,
        z1: Float,
        doors: Map<GridPos, DoorEntity> = emptyMap()
    ): Boolean {
        val dist = hypot(x1 - x0, z1 - z0)
        if (dist < 0.2f) return true
        val steps = (dist / 0.26f).toInt().coerceAtLeast(1)
        val dx = (x1 - x0) / steps
        val dz = (z1 - z0) / steps
        var cx = x0
        var cz = z0
        for (i in 1 until steps) {
            cx += dx
            cz += dz
            val gx = (cx / CorridorMeshBuilder.CELL_SIZE).toInt()
            val gz = (cz / CorridorMeshBuilder.CELL_SIZE).toInt()
            if (isVisionBlocking(grid, gx, gz, doors)) return false
        }
        return true
    }

    fun hasLineOfSightMultiFloor(
        floors: List<FloorLayer>,
        stairs: List<StairConnection>,
        doors: Map<FloorGridPos, DoorEntity>,
        floor0: Int,
        x0: Float,
        z0: Float,
        floor1: Int,
        x1: Float,
        z1: Float
    ): Boolean {
        val layer0 = floors.firstOrNull { it.floorIndex == floor0 } ?: floors.first()
        if (floor0 == floor1) {
            val dist = hypot(x1 - x0, z1 - z0)
            if (dist < 0.2f) return true
            val steps = (dist / 0.26f).toInt().coerceAtLeast(1)
            val dx = (x1 - x0) / steps
            val dz = (z1 - z0) / steps
            var cx = x0
            var cz = z0
            for (i in 1 until steps) {
                cx += dx
                cz += dz
                val gx = (cx / CorridorMeshBuilder.CELL_SIZE).toInt()
                val gz = (cz / CorridorMeshBuilder.CELL_SIZE).toInt()
                if (isVisionBlockingMultiFloor(layer0.gridRows, floor0, gx, gz, doors)) return false
            }
            return true
        }
        // Cross-floor line of sight is only possible along a direct adjacent stairwell shaft!
        if (abs(floor0 - floor1) > 1) return false
        val gx0 = (x0 / CorridorMeshBuilder.CELL_SIZE).toInt()
        val gz0 = (z0 / CorridorMeshBuilder.CELL_SIZE).toInt()
        val gx1 = (x1 / CorridorMeshBuilder.CELL_SIZE).toInt()
        val gz1 = (z1 / CorridorMeshBuilder.CELL_SIZE).toInt()
        val sharedStair = stairs.firstOrNull { sc ->
            ((sc.lowerFloorIndex == floor0 && sc.upperFloorIndex == floor1) ||
                (sc.lowerFloorIndex == floor1 && sc.upperFloorIndex == floor0)) &&
                abs(gx0 - sc.x) <= 2 && abs(gz0 - sc.z) <= 2 &&
                abs(gx1 - sc.x) <= 2 && abs(gz1 - sc.z) <= 2
        }
        return sharedStair != null && hypot(x1 - x0, z1 - z0) < 6.8f
    }

    fun pickRandomWalkable(grid: List<String>, rng: Random): GridPos {
        val list = ArrayList<GridPos>()
        for (gz in 1 until grid.size - 1) {
            for (gx in 1 until grid[0].length - 1) {
                if (isWalkable(grid, gx, gz) && grid[gz][gx] != 'D') list.add(GridPos(gx, gz))
            }
        }
        return if (list.isEmpty()) GridPos(1, 1) else list[rng.nextInt(list.size)]
    }

    fun pickRandomWalkableMultiFloor(floors: List<FloorLayer>, rng: Random): FloorGridPos {
        val list = ArrayList<FloorGridPos>()
        for (layer in floors) {
            val grid = layer.gridRows
            for (gz in 1 until grid.size - 1) {
                for (gx in 1 until grid[0].length - 1) {
                    if (isWalkable(grid, gx, gz) && grid[gz][gx] != 'D') {
                        list.add(FloorGridPos(layer.floorIndex, gx, gz))
                    }
                }
            }
        }
        return if (list.isEmpty()) FloorGridPos(floors.first().floorIndex, 1, 1) else list[rng.nextInt(list.size)]
    }

    fun killerTiltDeg(killer: KillerEntity): Float {
        return when (killer.state) {
            KillerAiState.CHASE, KillerAiState.ATTACK -> sin(killer.walkPhase * 1.1f) * 4.8f
            KillerAiState.DOOR_SIEGE -> sin(killer.walkPhase * 2.5f) * 6.5f
            KillerAiState.OBSERVE, KillerAiState.STALK -> 6.5f + sin(killer.animTimeSec * 1.2f) * 2.2f
            KillerAiState.STUNNED, KillerAiState.RECOVER -> sin(killer.walkPhase * 5f) * 8.5f
            else -> sin(killer.walkPhase) * 1.8f
        }
    }

    fun killerBobY(killer: KillerEntity): Float {
        return when (killer.state) {
            KillerAiState.CHASE, KillerAiState.ATTACK -> abs(sin(killer.walkPhase)) * 0.11f
            KillerAiState.DOOR_SIEGE -> abs(sin(killer.walkPhase * 1.6f)) * 0.06f
            KillerAiState.STUNNED, KillerAiState.IDLE, KillerAiState.OBSERVE -> 0f
            else -> abs(sin(killer.walkPhase)) * 0.04f
        }
    }
}
