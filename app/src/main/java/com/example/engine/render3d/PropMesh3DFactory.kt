package com.example.engine.render3d

import com.example.engine.CorridorMeshBuilder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates genuine 3D world props (replacing flat 2D billboard pickups, lamps, boats, drains,
 * mannequins, balloons, and CCTV consoles with solid 3D meshes compatible with CorridorMeshBuilder).
 */
object PropMesh3DFactory {

    fun buildMedkitMesh(): CorridorMeshBuilder.MeshBuffer {
        val v = ArrayList<Float>(128)
        addBox(v, -0.22f, 0f, -0.14f, 0.22f, 0.30f, 0.14f)
        addBox(v, -0.08f, 0.30f, -0.04f, 0.08f, 0.36f, 0.04f)
        return toMeshBuffer(v)
    }

    fun buildBatteryMesh(): CorridorMeshBuilder.MeshBuffer {
        val v = ArrayList<Float>(240)
        addCylinder(v, 0f, 0f, 0f, 0.11f, 0.34f, 10)
        addCylinder(v, 0f, 0.34f, 0f, 0.045f, 0.05f, 8)
        return toMeshBuffer(v)
    }

    fun buildItemPickupMesh(): CorridorMeshBuilder.MeshBuffer {
        val v = ArrayList<Float>(180)
        addBox(v, -0.20f, 0.02f, -0.12f, 0.20f, 0.26f, 0.12f)
        addBox(v, -0.10f, 0.26f, -0.08f, 0.10f, 0.38f, 0.08f)
        return toMeshBuffer(v)
    }

    fun buildDocumentMesh(): CorridorMeshBuilder.MeshBuffer {
        val v = ArrayList<Float>(64)
        addBox(v, -0.22f, 0.0f, -0.28f, 0.22f, 0.03f, 0.28f)
        return toMeshBuffer(v)
    }

    fun buildBreakerMesh(): CorridorMeshBuilder.MeshBuffer {
        val v = ArrayList<Float>(128)
        addBox(v, -0.26f, 0f, -0.12f, 0.26f, 0.66f, 0.12f)
        addBox(v, 0.14f, 0.22f, -0.03f, 0.32f, 0.34f, 0.03f)
        return toMeshBuffer(v)
    }

    fun buildPaperBoatMesh(): CorridorMeshBuilder.MeshBuffer {
        val v = ArrayList<Float>(120)
        // Hull + triangular paper sail
        addBox(v, -0.24f, 0f, -0.11f, 0.24f, 0.09f, 0.11f)
        addBox(v, -0.09f, 0.09f, -0.04f, 0.09f, 0.26f, 0.04f)
        return toMeshBuffer(v)
    }

    fun buildStormDrainMesh(): CorridorMeshBuilder.MeshBuffer {
        val v = ArrayList<Float>(240)
        addBox(v, -0.58f, 0f, -0.22f, 0.58f, 0.42f, 0.22f)
        for (i in -3..3) {
            addBox(v, i * 0.14f - 0.02f, 0.04f, -0.25f, i * 0.14f + 0.02f, 0.38f, 0.25f)
        }
        return toMeshBuffer(v)
    }

    fun buildMannequinMesh(): CorridorMeshBuilder.MeshBuffer {
        val v = ArrayList<Float>(400)
        addCylinder(v, 0f, 0f, 0f, 0.22f, 0.05f, 10)
        addCylinder(v, 0f, 0.05f, 0f, 0.035f, 0.78f, 8)
        addCylinder(v, 0f, 0.78f, 0f, 0.18f, 0.62f, 10)
        addCylinder(v, 0f, 1.40f, 0f, 0.055f, 0.14f, 8)
        addCylinder(v, 0f, 1.54f, 0f, 0.11f, 0.24f, 10)
        return toMeshBuffer(v)
    }

    fun buildCctvConsoleMesh(): CorridorMeshBuilder.MeshBuffer {
        val v = ArrayList<Float>(180)
        addBox(v, -0.45f, 0f, -0.28f, 0.45f, 0.85f, 0.28f)
        addBox(v, -0.38f, 0.85f, -0.14f, 0.38f, 1.38f, 0.16f)
        return toMeshBuffer(v)
    }

    fun buildLampMesh(): CorridorMeshBuilder.MeshBuffer {
        val v = ArrayList<Float>(160)
        addCylinder(v, 0f, 0.18f, 0f, 0.02f, 0.42f, 6)
        addCylinder(v, 0f, 0f, 0f, 0.26f, 0.18f, 10)
        return toMeshBuffer(v)
    }

    fun buildBalloonMesh(): CorridorMeshBuilder.MeshBuffer {
        val v = ArrayList<Float>(300)
        addCylinder(v, 0f, -0.9f, 0f, 0.008f, 0.9f, 4)
        addEllipsoid(v, 0f, 0.22f, 0f, 0.20f, 0.26f, 0.20f, 10, 7)
        return toMeshBuffer(v)
    }

    fun buildSpeedboatMesh(): CorridorMeshBuilder.MeshBuffer {
        val v = ArrayList<Float>(240)
        addBox(v, -0.85f, 0f, -1.8f, 0.85f, 0.65f, 1.4f)
        addBox(v, -0.58f, 0.65f, -0.9f, 0.58f, 1.15f, 0.6f)
        return toMeshBuffer(v)
    }

    fun buildVolumetricConeMesh(): CorridorMeshBuilder.MeshBuffer {
        val v = ArrayList<Float>(256)
        val segs = 16
        val len = 8.5f
        val rNear = 0.08f
        val rFar = 2.65f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            push(v, c0 * rNear, s0 * rNear, 0.1f, c0, s0, 0f, i.toFloat() / segs, 0f)
            push(v, c0 * rFar, s0 * rFar, len, c0, s0, 0f, i.toFloat() / segs, 1f)
            push(v, c1 * rFar, s1 * rFar, len, c1, s1, 0f, (i + 1).toFloat() / segs, 1f)

            push(v, c0 * rNear, s0 * rNear, 0.1f, c0, s0, 0f, i.toFloat() / segs, 0f)
            push(v, c1 * rFar, s1 * rFar, len, c1, s1, 0f, (i + 1).toFloat() / segs, 1f)
            push(v, c1 * rNear, s1 * rNear, 0.1f, c1, s1, 0f, (i + 1).toFloat() / segs, 0f)
        }
        return toMeshBuffer(v)
    }

    private fun addCylinder(out: ArrayList<Float>, cx: Float, y0: Float, cz: Float, r: Float, h: Float, segs: Int) {
        val y1 = y0 + h
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val u0 = i.toFloat() / segs
            val u1 = (i + 1).toFloat() / segs
            push(out, cx + c0 * r, y1, cz + s0 * r, c0, 0f, s0, u0, 0f)
            push(out, cx + c1 * r, y0, cz + s1 * r, c1, 0f, s1, u1, 1f)
            push(out, cx + c0 * r, y0, cz + s0 * r, c0, 0f, s0, u0, 1f)
            push(out, cx + c0 * r, y1, cz + s0 * r, c0, 0f, s0, u0, 0f)
            push(out, cx + c1 * r, y1, cz + s1 * r, c1, 0f, s1, u1, 0f)
            push(out, cx + c1 * r, y0, cz + s1 * r, c1, 0f, s1, u1, 1f)
            // Top cap (outward +Y)
            push(out, cx, y1, cz, 0f, 1f, 0f, 0.5f, 0.5f)
            push(out, cx + c1 * r, y1, cz + s1 * r, 0f, 1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f)
            push(out, cx + c0 * r, y1, cz + s0 * r, 0f, 1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f)
        }
    }

    private fun addEllipsoid(out: ArrayList<Float>, cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float, slices: Int, stacks: Int) {
        for (st in 0 until stacks) {
            val p0 = (st.toFloat() / stacks) * PI.toFloat()
            val p1 = ((st + 1).toFloat() / stacks) * PI.toFloat()
            for (sl in 0 until slices) {
                val t0 = (sl.toFloat() / slices) * 2f * PI.toFloat()
                val t1 = ((sl + 1).toFloat() / slices) * 2f * PI.toFloat()
                fun vtx(p: Float, t: Float, u: Float, v: Float) {
                    val nx = sin(p) * cos(t); val ny = cos(p); val nz = sin(p) * sin(t)
                    push(out, cx + nx * rx, cy + ny * ry, cz + nz * rz, nx, ny, nz, u, v)
                }
                vtx(p0, t0, sl.toFloat() / slices, st.toFloat() / stacks)
                vtx(p1, t1, (sl + 1).toFloat() / slices, (st + 1).toFloat() / stacks)
                vtx(p1, t0, sl.toFloat() / slices, (st + 1).toFloat() / stacks)
                vtx(p0, t0, sl.toFloat() / slices, st.toFloat() / stacks)
                vtx(p0, t1, (sl + 1).toFloat() / slices, st.toFloat() / stacks)
                vtx(p1, t1, (sl + 1).toFloat() / slices, (st + 1).toFloat() / stacks)
            }
        }
    }

    private fun addBox(out: ArrayList<Float>, x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float) {
        fun quad(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float, cx: Float, cy: Float, cz: Float, dx: Float, dy: Float, dz: Float, nx: Float, ny: Float, nz: Float) {
            push(out, ax, ay, az, nx, ny, nz, 0f, 0f)
            push(out, bx, by, bz, nx, ny, nz, 0f, 1f)
            push(out, cx, cy, cz, nx, ny, nz, 1f, 1f)
            push(out, ax, ay, az, nx, ny, nz, 0f, 0f)
            push(out, cx, cy, cz, nx, ny, nz, 1f, 1f)
            push(out, dx, dy, dz, nx, ny, nz, 1f, 0f)
        }
        quad(x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0f, 1f, 0f)
        quad(x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0f, -1f, 0f)
        quad(x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0f, 0f, 1f)
        quad(x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0f, 0f, -1f)
        quad(x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1f, 0f, 0f)
        quad(x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1f, 0f, 0f)
    }

    private fun push(out: ArrayList<Float>, x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
        out.add(x); out.add(y); out.add(z)
        out.add(nx); out.add(ny); out.add(nz)
        out.add(u); out.add(v)
    }

    private fun toMeshBuffer(list: ArrayList<Float>): CorridorMeshBuilder.MeshBuffer {
        val bb = ByteBuffer.allocateDirect(list.size * 4).order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        for (i in list.indices) fb.put(list[i])
        fb.position(0)
        return CorridorMeshBuilder.MeshBuffer(fb, list.size / CorridorMeshBuilder.STRIDE_FLOATS)
    }
}
