package com.example.engine

import com.example.data.LevelConfig
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Builds batched 3D OpenGL ES meshes for Blackwood architecture, outdoor night canopies,
 * hiding lockers, hideable desks/tables ('U'), exit gates, 3D room furniture, dynamic swinging
 * hinged doors ('D'), flat ground contact shadows, and an 8x14 articulated killer mesh.
 */
object CorridorMeshBuilder {

    const val CELL_SIZE = 2.6f
    const val WALL_HEIGHT = 2.95f
    const val FLOOR_STEP_Y = 3.10f
    const val STRIDE_FLOATS = 8

    data class MeshBuffer(
        val buffer: FloatBuffer,
        val vertexCount: Int
    )

    data class LevelMeshes(
        val walls: MeshBuffer,
        val floors: MeshBuffer,
        val ceilings: MeshBuffer,
        val lockers: MeshBuffer,
        val exitDoor: MeshBuffer,
        val furniture: MeshBuffer,
        val hideTables: MeshBuffer,
        val doorFrames: MeshBuffer,
        val stairs: MeshBuffer
    )

    fun buildLevelMeshes(level: LevelConfig): LevelMeshes {
        val wallVerts = ArrayList<Float>(4096)
        val floorVerts = ArrayList<Float>(2048)
        val ceilVerts = ArrayList<Float>(2048)
        val lockerVerts = ArrayList<Float>(512)
        val exitVerts = ArrayList<Float>(128)
        val furnitureVerts = ArrayList<Float>(256)
        val hideTableVerts = ArrayList<Float>(512)
        val doorFrameVerts = ArrayList<Float>(512)
        val stairVerts = ArrayList<Float>(1024)

        val floors = level.effectiveFloors
        val stairConnections = CorridorNavigation.findStairConnections(floors)
        val lowerStairSet = stairConnections.associateBy { it.lowerFloorIndex to (it.x to it.z) }
        val upperStairSet = stairConnections.associateBy { it.upperFloorIndex to (it.x to it.z) }

        fun isSolidWall(c: Char): Boolean = c == '#'

        for (layer in floors) {
            val rows = layer.gridRows
            val h = rows.size
            val w = rows[0].length
            val baseY = layer.baseY
            val wallTopY = baseY + WALL_HEIGHT
            val ceilY = if (level.theme.isOutdoor) wallTopY + 1.85f else wallTopY

            fun cellAt(gx: Int, gz: Int): Char {
                if (gz < 0 || gz >= h || gx < 0 || gx >= w) return '#'
                return rows[gz][gx]
            }

            for (gz in 0 until h) {
                for (gx in 0 until w) {
                    val c = cellAt(gx, gz)
                    if (isSolidWall(c)) continue

                    val x0 = gx * CELL_SIZE
                    val x1 = (gx + 1) * CELL_SIZE
                    val z0 = gz * CELL_SIZE
                    val z1 = (gz + 1) * CELL_SIZE

                    val isStairUp = (layer.floorIndex to (gx to gz)) in lowerStairSet || c == '^'
                    val isStairDown = (layer.floorIndex to (gx to gz)) in upperStairSet || c == 'v'

                    // Floor quad (omitted inside upper floor stairwell cutouts so you see down the steps!)
                    if (!isStairDown) {
                        addQuad(floorVerts, x0, baseY, z0, x0, baseY, z1, x1, baseY, z1, x1, baseY, z0, 0f, 1f, 0f)
                    }
                    // Ceiling / Night Sky canopy quad (omitted above lower floor stairs so you look up the shaft!)
                    if (!isStairUp) {
                        addQuad(ceilVerts, x0, ceilY, z1, x0, ceilY, z0, x1, ceilY, z0, x1, ceilY, z1, 0f, -1f, 0f)
                    }

                    // 3D Wooden Doorframe (two jamb posts + top header lintel) around every 'D' cell
                    if (c == 'D') {
                        val spansX = CorridorNavigation.computeDoorSpansAlongX(rows, gx, gz)
                        val jambW = 0.13f
                        val frameDepth = 0.16f
                        val headerH = 0.16f
                        if (spansX) {
                            val zMid = (z0 + z1) * 0.5f
                            addBox(doorFrameVerts, x0, baseY, zMid - frameDepth, x0 + jambW, wallTopY, zMid + frameDepth)
                            addBox(doorFrameVerts, x1 - jambW, baseY, zMid - frameDepth, x1, wallTopY, zMid + frameDepth)
                            addBox(doorFrameVerts, x0, wallTopY - headerH, zMid - frameDepth - 0.02f, x1, wallTopY, zMid + frameDepth + 0.02f)
                        } else {
                            val xMid = (x0 + x1) * 0.5f
                            addBox(doorFrameVerts, xMid - frameDepth, baseY, z0, xMid + frameDepth, wallTopY, z0 + jambW)
                            addBox(doorFrameVerts, xMid - frameDepth, baseY, z1 - jambW, xMid + frameDepth, wallTopY, z1)
                            addBox(doorFrameVerts, xMid - frameDepth - 0.02f, wallTopY - headerH, z0, xMid + frameDepth + 0.02f, wallTopY, z1)
                        }
                    }

                    // Solid room furniture prop ('F')
                    if (c == 'F') {
                        val pad = 0.55f
                        addBox(furnitureVerts, x0 + pad, baseY, z0 + pad, x1 - pad, baseY + 1.05f, z1 - pad)
                    }

                    // Hideable Desk / Sanctuary Table / Bed ('U') — elevated top + 4 corner legs so you can hide underneath!
                    if (c == 'U') {
                        val pad = 0.35f
                        val tx0 = x0 + pad
                        val tx1 = x1 - pad
                        val tz0 = z0 + pad
                        val tz1 = z1 - pad
                        addBox(hideTableVerts, tx0, baseY + 0.86f, tz0, tx1, baseY + 1.00f, tz1)
                        val leg = 0.14f
                        addBox(hideTableVerts, tx0, baseY, tz0, tx0 + leg, baseY + 0.86f, tz0 + leg)
                        addBox(hideTableVerts, tx1 - leg, baseY, tz0, tx1, baseY + 0.86f, tz0 + leg)
                        addBox(hideTableVerts, tx0, baseY, tz1 - leg, tx0 + leg, baseY + 0.86f, tz1)
                        addBox(hideTableVerts, tx1 - leg, baseY, tz1 - leg, tx1, baseY + 0.86f, tz1)
                    }

                    var placedSpecialFace = false
                    fun targetListForWall(): ArrayList<Float> {
                        if (!placedSpecialFace && c == 'H') {
                            placedSpecialFace = true
                            return lockerVerts
                        }
                        if (!placedSpecialFace && c == 'E') {
                            placedSpecialFace = true
                            return exitVerts
                        }
                        return wallVerts
                    }

                    if (isSolidWall(cellAt(gx, gz - 1))) {
                        addQuad(targetListForWall(), x0, ceilY, z0, x0, baseY, z0, x1, baseY, z0, x1, ceilY, z0, 0f, 0f, 1f)
                    }
                    if (isSolidWall(cellAt(gx, gz + 1))) {
                        addQuad(targetListForWall(), x1, ceilY, z1, x1, baseY, z1, x0, baseY, z1, x0, ceilY, z1, 0f, 0f, -1f)
                    }
                    if (isSolidWall(cellAt(gx - 1, gz))) {
                        addQuad(targetListForWall(), x0, ceilY, z1, x0, baseY, z1, x0, baseY, z0, x0, ceilY, z0, 1f, 0f, 0f)
                    }
                    if (isSolidWall(cellAt(gx + 1, gz))) {
                        addQuad(targetListForWall(), x1, ceilY, z0, x1, baseY, z0, x1, baseY, z1, x1, ceilY, z1, -1f, 0f, 0f)
                    }
                }
            }
        }

        // Build 3D stepped staircases, handrails, and floor-slab collar trim for every ^ <-> v stairwell!
        for (sc in stairConnections) {
            buildStairFlightGeometry(stairVerts, wallVerts, sc)
        }

        return LevelMeshes(
            walls = toMeshBuffer(wallVerts),
            floors = toMeshBuffer(floorVerts),
            ceilings = toMeshBuffer(ceilVerts),
            lockers = toMeshBuffer(lockerVerts),
            exitDoor = toMeshBuffer(exitVerts),
            furniture = toMeshBuffer(furnitureVerts),
            hideTables = toMeshBuffer(hideTableVerts),
            doorFrames = toMeshBuffer(doorFrameVerts),
            stairs = toMeshBuffer(stairVerts)
        )
    }

    private fun buildStairFlightGeometry(
        stairVerts: ArrayList<Float>,
        wallVerts: ArrayList<Float>,
        sc: StairConnection
    ) {
        val x0 = sc.x * CELL_SIZE
        val x1 = (sc.x + 1) * CELL_SIZE
        val z0 = sc.z * CELL_SIZE
        val z1 = (sc.z + 1) * CELL_SIZE

        val slabBot = sc.lowerBaseY + WALL_HEIGHT
        val slabTop = sc.upperBaseY
        if (slabTop > slabBot + 0.01f) {
            // Seal the 0.15f slab gap around the stairwell perimeter so upper & lower floors join seamlessly
            addQuad(wallVerts, x0, slabTop, z0, x0, slabBot, z0, x1, slabBot, z0, x1, slabTop, z0, 0f, 0f, 1f)
            addQuad(wallVerts, x1, slabTop, z1, x1, slabBot, z1, x0, slabBot, z1, x0, slabTop, z1, 0f, 0f, -1f)
            addQuad(wallVerts, x0, slabTop, z1, x0, slabBot, z1, x0, slabBot, z0, x0, slabTop, z0, 1f, 0f, 0f)
            addQuad(wallVerts, x1, slabTop, z0, x1, slabBot, z0, x1, slabBot, z1, x1, slabTop, z1, -1f, 0f, 0f)
        }

        val steps = 10
        val totalRise = sc.upperBaseY - sc.lowerBaseY
        val stepRise = totalRise / steps
        val pad = 0.08f
        val railW = 0.08f
        val railH = 0.88f

        for (i in 0 until steps) {
            val t0 = i.toFloat() / steps
            val t1 = (i + 1).toFloat() / steps
            val stepTop = sc.lowerBaseY + (i + 1) * stepRise
            val stepBot = (sc.lowerBaseY + i * stepRise - 0.16f).coerceAtLeast(sc.lowerBaseY)

            when {
                sc.climbDirZ == -1 -> {
                    // Bottom at z1 -> Top at z0 (Climbing North)
                    val sz1 = z1 - t0 * CELL_SIZE
                    val sz0 = z1 - t1 * CELL_SIZE
                    addBox(stairVerts, x0 + pad, stepBot, sz0, x1 - pad, stepTop, sz1)
                    if (i % 3 == 0 || i == steps - 1) {
                        addBox(stairVerts, x0 + 0.02f, stepTop, sz0, x0 + 0.02f + railW, stepTop + railH, sz0 + 0.08f)
                        addBox(stairVerts, x1 - 0.02f - railW, stepTop, sz0, x1 - 0.02f, stepTop + railH, sz0 + 0.08f)
                    }
                    addBox(stairVerts, x0 + 0.02f, stepTop + railH - 0.07f, sz0, x0 + 0.02f + railW, stepTop + railH, sz1)
                    addBox(stairVerts, x1 - 0.02f - railW, stepTop + railH - 0.07f, sz0, x1 - 0.02f, stepTop + railH, sz1)
                }
                sc.climbDirZ == 1 -> {
                    // Bottom at z0 -> Top at z1 (Climbing South)
                    val sz0 = z0 + t0 * CELL_SIZE
                    val sz1 = z0 + t1 * CELL_SIZE
                    addBox(stairVerts, x0 + pad, stepBot, sz0, x1 - pad, stepTop, sz1)
                    if (i % 3 == 0 || i == steps - 1) {
                        addBox(stairVerts, x0 + 0.02f, stepTop, sz1 - 0.08f, x0 + 0.02f + railW, stepTop + railH, sz1)
                        addBox(stairVerts, x1 - 0.02f - railW, stepTop, sz1 - 0.08f, x1 - 0.02f, stepTop + railH, sz1)
                    }
                    addBox(stairVerts, x0 + 0.02f, stepTop + railH - 0.07f, sz0, x0 + 0.02f + railW, stepTop + railH, sz1)
                    addBox(stairVerts, x1 - 0.02f - railW, stepTop + railH - 0.07f, sz0, x1 - 0.02f, stepTop + railH, sz1)
                }
                sc.climbDirX == 1 -> {
                    // Bottom at x0 -> Top at x1 (Climbing East)
                    val sx0 = x0 + t0 * CELL_SIZE
                    val sx1 = x0 + t1 * CELL_SIZE
                    addBox(stairVerts, sx0, stepBot, z0 + pad, sx1, stepTop, z1 - pad)
                    if (i % 3 == 0 || i == steps - 1) {
                        addBox(stairVerts, sx1 - 0.08f, stepTop, z0 + 0.02f, sx1, stepTop + railH, z0 + 0.02f + railW)
                        addBox(stairVerts, sx1 - 0.08f, stepTop, z1 - 0.02f - railW, sx1, stepTop + railH, z1 - 0.02f)
                    }
                    addBox(stairVerts, sx0, stepTop + railH - 0.07f, z0 + 0.02f, sx1, stepTop + railH, z0 + 0.02f + railW)
                    addBox(stairVerts, sx0, stepTop + railH - 0.07f, z1 - 0.02f - railW, sx1, stepTop + railH, z1 - 0.02f)
                }
                else -> {
                    // Bottom at x1 -> Top at x0 (Climbing West)
                    val sx1 = x1 - t0 * CELL_SIZE
                    val sx0 = x1 - t1 * CELL_SIZE
                    addBox(stairVerts, sx0, stepBot, z0 + pad, sx1, stepTop, z1 - pad)
                    if (i % 3 == 0 || i == steps - 1) {
                        addBox(stairVerts, sx0, stepTop, z0 + 0.02f, sx0 + 0.08f, stepTop + railH, z0 + 0.02f + railW)
                        addBox(stairVerts, sx0, stepTop, z1 - 0.02f - railW, sx0 + 0.08f, stepTop + railH, z1 - 0.02f)
                    }
                    addBox(stairVerts, sx0, stepTop + railH - 0.07f, z0 + 0.02f, sx1, stepTop + railH, z0 + 0.02f + railW)
                    addBox(stairVerts, sx0, stepTop + railH - 0.07f, z1 - 0.02f - railW, sx1, stepTop + railH, z1 - 0.02f)
                }
            }
        }
    }

    /**
     * Physical 3D hinged wooden door slab anchored at local X=0 (hinge pivot), fitted neatly inside
     * the doorframe [0.06..CELL_SIZE-0.06] along X and [0..WALL_HEIGHT-0.14] along Y.
     */
    fun buildDoorPanelMesh(): MeshBuffer {
        val verts = ArrayList<Float>(256)
        addBox(verts, 0.06f, 0f, -0.08f, CELL_SIZE - 0.06f, WALL_HEIGHT - 0.14f, 0.08f)
        return toMeshBuffer(verts)
    }

    /**
     * Standard 1x1 unit billboard quad (for items, documents, breakers, balloons, lamps, flares, rain).
     */
    fun buildUnitBillboard(): MeshBuffer {
        val verts = ArrayList<Float>(48)
        addQuad(verts, -0.5f, 1f, 0f, -0.5f, 0f, 0f, 0.5f, 0f, 0f, 0.5f, 1f, 0f, 0f, 0f, 1f)
        return toMeshBuffer(verts)
    }

    /**
     * Subdivided articulated character mesh (8 cols x 14 rows) for vertex-shader walking,
     * leg stride, breathing, weapon swing, head twitch, and door-banging attack deformation.
     */
    fun buildArticulatedCharacterMesh(cols: Int = 8, rows: Int = 14): MeshBuffer {
        val verts = ArrayList<Float>(cols * rows * 6 * STRIDE_FLOATS)
        for (r in 0 until rows) {
            val v0 = r.toFloat() / rows
            val v1 = (r + 1).toFloat() / rows
            val yTop = 1f - v0
            val yBot = 1f - v1
            for (c in 0 until cols) {
                val u0 = c.toFloat() / cols
                val u1 = (c + 1).toFloat() / cols
                val xL = u0 - 0.5f
                val xR = u1 - 0.5f

                pushVert(verts, xL, yTop, 0f, 0f, 0f, 1f, u0, v0)
                pushVert(verts, xL, yBot, 0f, 0f, 0f, 1f, u0, v1)
                pushVert(verts, xR, yBot, 0f, 0f, 0f, 1f, u1, v1)

                pushVert(verts, xL, yTop, 0f, 0f, 0f, 1f, u0, v0)
                pushVert(verts, xR, yBot, 0f, 0f, 0f, 1f, u1, v1)
                pushVert(verts, xR, yTop, 0f, 0f, 0f, 1f, u1, v0)
            }
        }
        return toMeshBuffer(verts)
    }

    fun buildFloorShadowQuad(): MeshBuffer {
        val verts = ArrayList<Float>(48)
        addQuad(verts, -0.5f, 0.02f, -0.5f, -0.5f, 0.02f, 0.5f, 0.5f, 0.02f, 0.5f, 0.5f, 0.02f, -0.5f, 0f, 1f, 0f)
        return toMeshBuffer(verts)
    }

    /**
     * Articulated 3D Over-the-Shoulder Female Protagonist mesh (1.72m tall, oriented facing +Z).
     * Character's anatomical right side is -X (where she holds her tactical flashlight forward along +Z).
     * UV coordinates map cleanly to createFemaleSurvivorSprite() AND align with the vertex-shader stride/breathing masks.
     */
    fun buildFemaleProtagonist3DMesh(): MeshBuffer {
        val verts = ArrayList<Float>(1400)

        // Boots & athletic cargo legs (left = +X, right = -X)
        addMappedBox(verts, 0.04f, 0.00f, -0.09f, 0.17f, 0.18f, 0.12f, 0.53f, 0.88f, 0.65f, 0.97f)
        addMappedBox(verts, -0.17f, 0.00f, -0.09f, -0.04f, 0.18f, 0.12f, 0.35f, 0.88f, 0.47f, 0.97f)
        addMappedBox(verts, 0.04f, 0.18f, -0.08f, 0.16f, 0.82f, 0.08f, 0.53f, 0.54f, 0.64f, 0.88f)
        addMappedBox(verts, -0.16f, 0.18f, -0.08f, -0.04f, 0.82f, 0.08f, 0.36f, 0.54f, 0.47f, 0.88f)

        // Tactical utility belt & hips
        addMappedBox(verts, -0.17f, 0.81f, -0.09f, 0.17f, 0.91f, 0.09f, 0.35f, 0.50f, 0.65f, 0.55f)

        // Athletic dark cropped coastal jacket torso
        addMappedBox(verts, -0.19f, 0.91f, -0.10f, 0.19f, 1.34f, 0.10f, 0.32f, 0.27f, 0.68f, 0.50f)

        // Left arm hanging naturally (+X side)
        addMappedBox(verts, 0.19f, 0.95f, -0.06f, 0.29f, 1.32f, 0.07f, 0.23f, 0.28f, 0.31f, 0.48f)
        addMappedBox(verts, 0.20f, 0.86f, -0.05f, 0.28f, 0.95f, 0.06f, 0.24f, 0.52f, 0.31f, 0.57f)

        // Right arm (-X side) bent forward holding handheld tactical flashlight (+Z)
        addMappedBox(verts, -0.29f, 1.08f, -0.05f, -0.19f, 1.32f, 0.09f, 0.69f, 0.28f, 0.77f, 0.43f)
        addMappedBox(verts, -0.28f, 1.04f, 0.08f, -0.19f, 1.14f, 0.30f, 0.70f, 0.44f, 0.77f, 0.50f)
        // Right hand + flashlight barrel & lit bezel extending forward
        addMappedBox(verts, -0.27f, 1.05f, 0.28f, -0.20f, 1.14f, 0.44f, 0.75f, 0.44f, 0.85f, 0.48f)
        addMappedBox(verts, -0.28f, 1.04f, 0.44f, -0.19f, 1.15f, 0.49f, 0.83f, 0.45f, 0.88f, 0.48f)

        // Neck, head & signature dark chestnut twin-bun hairstyle
        addMappedBox(verts, -0.05f, 1.34f, -0.05f, 0.05f, 1.42f, 0.05f, 0.46f, 0.23f, 0.54f, 0.27f)
        addMappedBox(verts, -0.12f, 1.42f, -0.12f, 0.12f, 1.66f, 0.11f, 0.38f, 0.10f, 0.62f, 0.23f)
        // Left bun (+X) & Right bun (-X)
        addMappedBox(verts, 0.08f, 1.59f, -0.11f, 0.20f, 1.72f, 0.02f, 0.37f, 0.06f, 0.45f, 0.14f)
        addMappedBox(verts, -0.20f, 1.59f, -0.11f, -0.08f, 1.72f, 0.02f, 0.55f, 0.06f, 0.63f, 0.14f)

        return toMeshBuffer(verts)
    }

    private fun addMappedBox(
        out: ArrayList<Float>,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        u0: Float, v0: Float, u1: Float, v1: Float
    ) {
        addMappedQuad(out, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0f, 1f, 0f, u0, v0, u1, v1)
        addMappedQuad(out, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0f, -1f, 0f, u0, v0, u1, v1)
        addMappedQuad(out, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0f, 0f, 1f, u0, v0, u1, v1)
        addMappedQuad(out, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0f, 0f, -1f, u0, v0, u1, v1)
        addMappedQuad(out, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1f, 0f, 0f, u0, v0, u1, v1)
        addMappedQuad(out, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1f, 0f, 0f, u0, v0, u1, v1)
    }

    private fun addMappedQuad(
        out: ArrayList<Float>,
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        nx: Float, ny: Float, nz: Float,
        u0: Float, v0: Float, u1: Float, v1: Float
    ) {
        pushVert(out, ax, ay, az, nx, ny, nz, u0, v0)
        pushVert(out, bx, by, bz, nx, ny, nz, u0, v1)
        pushVert(out, cx, cy, cz, nx, ny, nz, u1, v1)
        pushVert(out, ax, ay, az, nx, ny, nz, u0, v0)
        pushVert(out, cx, cy, cz, nx, ny, nz, u1, v1)
        pushVert(out, dx, dy, dz, nx, ny, nz, u1, v0)
    }

    private fun addBox(
        out: ArrayList<Float>,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float
    ) {
        // Top
        addQuad(out, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0f, 1f, 0f)
        // Bottom
        addQuad(out, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0f, -1f, 0f)
        // Front (+Z)
        addQuad(out, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0f, 0f, 1f)
        // Back (-Z)
        addQuad(out, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0f, 0f, -1f)
        // Left (-X)
        addQuad(out, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1f, 0f, 0f)
        // Right (+X)
        addQuad(out, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1f, 0f, 0f)
    }

    private fun addQuad(
        out: ArrayList<Float>,
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        nx: Float, ny: Float, nz: Float
    ) {
        pushVert(out, ax, ay, az, nx, ny, nz, 0f, 0f)
        pushVert(out, bx, by, bz, nx, ny, nz, 0f, 1f)
        pushVert(out, cx, cy, cz, nx, ny, nz, 1f, 1f)
        pushVert(out, ax, ay, az, nx, ny, nz, 0f, 0f)
        pushVert(out, cx, cy, cz, nx, ny, nz, 1f, 1f)
        pushVert(out, dx, dy, dz, nx, ny, nz, 1f, 0f)
    }

    private fun pushVert(
        out: ArrayList<Float>,
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float
    ) {
        out.add(x); out.add(y); out.add(z)
        out.add(nx); out.add(ny); out.add(nz)
        out.add(u); out.add(v)
    }

    private fun toMeshBuffer(list: ArrayList<Float>): MeshBuffer {
        val bb = ByteBuffer.allocateDirect(list.size * 4).order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        for (i in list.indices) fb.put(list[i])
        fb.position(0)
        return MeshBuffer(fb, list.size / STRIDE_FLOATS)
    }
}
