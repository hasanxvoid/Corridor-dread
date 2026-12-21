package com.example.engine.render3d

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.example.data.CorridorTheme
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Generates Physically Based Rendering (PBR) tangent-space Normal Maps, Roughness/Metallic/AO Maps,
 * and detailed character material textures so 3D characters, blades, wet floors, and walls react
 * realistically to dynamic flashlight beams and horror environmental lighting.
 */
object PbrMaterialLibrary {

    private const val MAT_SIZE = 128

    data class SurfaceMaps(
        val normalMap: Bitmap,
        val materialMap: Bitmap // R = roughness, G = metallic, B = ambient occlusion
    )

    fun generateNormalMapFromAlbedo(albedo: Bitmap, strength: Float = 2.6f): Bitmap {
        val w = albedo.width
        val h = albedo.height
        val pixels = IntArray(w * h)
        albedo.getPixels(pixels, 0, w, 0, 0, w, h)

        val luma = FloatArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = ((c ushr 16) and 0xFF) / 255f
            val g = ((c ushr 8) and 0xFF) / 255f
            val b = (c and 0xFF) / 255f
            luma[i] = r * 0.299f + g * 0.587f + b * 0.114f
        }

        val outPixels = IntArray(w * h)
        for (y in 0 until h) {
            val ym = ((y - 1) + h) % h
            val yp = (y + 1) % h
            for (x in 0 until w) {
                val xm = ((x - 1) + w) % w
                val xp = (x + 1) % w

                val dX = (luma[y * w + xp] - luma[y * w + xm]) * strength
                val dY = (luma[yp * w + x] - luma[ym * w + x]) * strength
                var nx = -dX
                var ny = -dY
                var nz = 1f
                val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
                nx /= len; ny /= len; nz /= len

                val ri = ((nx * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val gi = ((ny * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val bi = ((nz * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                outPixels[y * w + x] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
            }
        }
        return Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
    }

    fun generateEnvironmentMaps(
        albedo: Bitmap,
        baseRoughness: Float,
        baseMetallic: Float,
        wetPuddles: Boolean = false
    ): SurfaceMaps {
        val w = albedo.width
        val h = albedo.height
        val normalBmp = generateNormalMapFromAlbedo(albedo, strength = if (wetPuddles) 1.8f else 2.8f)

        val pixels = IntArray(w * h)
        albedo.getPixels(pixels, 0, w, 0, 0, w, h)
        val matPixels = IntArray(w * h)
        val rng = Random(w * 31 + h)

        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val c = pixels[idx]
                val luma = (((c ushr 16) and 0xFF) * 0.3f + ((c ushr 8) and 0xFF) * 0.59f + (c and 0xFF) * 0.11f) / 255f

                var rough = baseRoughness + (0.5f - luma) * 0.18f + (rng.nextFloat() - 0.5f) * 0.04f
                if (wetPuddles) {
                    val puddleWave = sin(x * 0.06f) * cos(y * 0.055f) + sin((x + y) * 0.04f) * 0.5f
                    if (puddleWave > 0.32f) {
                        rough *= 0.28f // slick wet puddle specular reflection
                    }
                }
                val ao = (0.65f + luma * 0.35f).coerceIn(0.35f, 1f)
                val rByte = (rough.coerceIn(0.08f, 0.98f) * 255f).toInt()
                val mByte = (baseMetallic.coerceIn(0f, 1f) * 255f).toInt()
                val aoByte = (ao * 255f).toInt()
                matPixels[idx] = (0xFF shl 24) or (rByte shl 16) or (mByte shl 8) or aoByte
            }
        }
        val matBmp = Bitmap.createBitmap(matPixels, w, h, Bitmap.Config.ARGB_8888)
        return SurfaceMaps(normalBmp, matBmp)
    }

    fun floorRoughnessForTheme(theme: CorridorTheme): Float {
        return when {
            theme.hasRain -> 0.24f
            theme == CorridorTheme.COSTUME_SHOP ||
                theme == CorridorTheme.NIGHT_SHIFT_HOSPITAL ||
                theme == CorridorTheme.ABANDONED_HOSPITAL ||
                theme == CorridorTheme.USA_CROSSOVER_CORRIDOR ||
                theme == CorridorTheme.SEWER_NEIGHBORHOOD ||
                theme == CorridorTheme.BLACKWOOD_FACILITY_MANSION -> 0.32f
            else -> 0.58f
        }
    }

    fun createMaterialAlbedo(def: PbrMaterialDef): Bitmap {
        def.embeddedAlbedo?.let { return it }
        val bmp = Bitmap.createBitmap(MAT_SIZE, MAT_SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(def.name.hashCode())

        val baseInt = Color.rgb(
            (def.baseColorR.coerceIn(0f, 1f) * 255f).toInt(),
            (def.baseColorG.coerceIn(0f, 1f) * 255f).toInt(),
            (def.baseColorB.coerceIn(0f, 1f) * 255f).toInt()
        )
        c.drawColor(baseInt)

        when (def.kind) {
            PbrMaterialKind.CLOTH_STRIPED -> {
                // Freddy-style dark olive & crimson horizontal knit stripes + grime
                p.color = Color.rgb(34, 46, 30)
                for (y in 0 until MAT_SIZE step 24) {
                    c.drawRect(0f, y.toFloat(), MAT_SIZE.toFloat(), (y + 12).toFloat(), p)
                }
                p.color = Color.argb(90, 20, 14, 14)
                repeat(45) {
                    c.drawCircle(rng.nextFloat() * MAT_SIZE, rng.nextFloat() * MAT_SIZE, 3f + rng.nextFloat() * 7f, p)
                }
            }
            PbrMaterialKind.CLOTH_CLOWN -> {
                // Realistic gritty cloth weave + subtle frayed grime/blood streaks (no polka dots)
                p.color = Color.argb(46, 18, 18, 22)
                for (i in 0 until MAT_SIZE step 4) {
                    c.drawLine(i.toFloat(), 0f, i.toFloat(), MAT_SIZE.toFloat(), p)
                    if (i % 8 == 0) {
                        c.drawLine(0f, i.toFloat(), MAT_SIZE.toFloat(), i.toFloat(), p)
                    }
                }
                p.color = Color.argb(85, 96, 10, 14)
                p.strokeWidth = 2.2f
                repeat(10) {
                    val sx = rng.nextFloat() * MAT_SIZE
                    val sy = rng.nextFloat() * MAT_SIZE
                    c.drawLine(sx, sy, sx + (rng.nextFloat() - 0.5f) * 6f, sy + 10f + rng.nextFloat() * 18f, p)
                }
                p.strokeWidth = 1f
            }
            PbrMaterialKind.STEEL_BLADE -> {
                // Brushed weapon steel + dark dried blood near edge
                p.color = Color.argb(70, 240, 245, 255)
                for (y in 0 until MAT_SIZE step 4) {
                    c.drawLine(0f, y.toFloat(), MAT_SIZE.toFloat(), y.toFloat(), p)
                }
                p.color = Color.argb(180, 132, 12, 16)
                c.drawRect(0f, MAT_SIZE * 0.62f, MAT_SIZE.toFloat(), MAT_SIZE.toFloat(), p)
            }
            PbrMaterialKind.SKIN_SCARRED -> {
                p.color = Color.argb(135, 92, 28, 26)
                repeat(24) {
                    val x = rng.nextFloat() * MAT_SIZE
                    val y = rng.nextFloat() * MAT_SIZE
                    c.drawLine(x, y, x + (rng.nextFloat() - 0.5f) * 26f, y + (rng.nextFloat() - 0.5f) * 20f, p.apply { strokeWidth = 2.4f })
                }
            }
            PbrMaterialKind.MASK_LATEX, PbrMaterialKind.MASK_HOCKEY, PbrMaterialKind.MASK_PORCELAIN -> {
                // Subtle weathering cracks & grime
                p.color = Color.argb(65, 38, 34, 30)
                repeat(28) {
                    c.drawCircle(rng.nextFloat() * MAT_SIZE, rng.nextFloat() * MAT_SIZE, 1.5f + rng.nextFloat() * 4f, p)
                }
                if (def.kind == PbrMaterialKind.MASK_PORCELAIN) {
                    p.color = Color.argb(160, 40, 32, 32)
                    p.strokeWidth = 1.6f
                    c.drawLine(44f, 12f, 58f, 76f, p)
                }
            }
            else -> {
                // Fabric/leather grain & dark blood splatter
                p.color = Color.argb(38, 0, 0, 0)
                for (i in 0 until MAT_SIZE step 5) {
                    c.drawLine(0f, i.toFloat(), MAT_SIZE.toFloat(), i.toFloat(), p)
                    c.drawLine(i.toFloat(), 0f, i.toFloat(), MAT_SIZE.toFloat(), p)
                }
                if (abs(def.metallic) < 0.2f) {
                    p.color = Color.argb(95, 78, 8, 12)
                    repeat(6) {
                        c.drawCircle(rng.nextFloat() * MAT_SIZE, rng.nextFloat() * MAT_SIZE, 4f + rng.nextFloat() * 8f, p)
                    }
                }
            }
        }
        return bmp
    }

    fun createMaterialNormal(def: PbrMaterialDef, albedo: Bitmap): Bitmap {
        def.embeddedNormal?.let { return it }
        val strength = when (def.kind) {
            PbrMaterialKind.STEEL_BLADE -> 1.2f
            PbrMaterialKind.MASK_PORCELAIN -> 1.4f
            PbrMaterialKind.SKIN_SCARRED -> 3.4f
            PbrMaterialKind.CLOTH_DARK, PbrMaterialKind.CLOTH_STRIPED, PbrMaterialKind.LEATHER_COAT -> 2.4f
            else -> 1.9f
        }
        return generateNormalMapFromAlbedo(albedo, strength)
    }

    fun createMaterialRoughnessMetallic(def: PbrMaterialDef): Bitmap {
        def.embeddedMaterial?.let { return it }
        val bmp = Bitmap.createBitmap(MAT_SIZE, MAT_SIZE, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(MAT_SIZE * MAT_SIZE)
        val rng = Random(def.name.hashCode() xor 0x5A5A)
        for (i in pixels.indices) {
            val r = (def.roughness + (rng.nextFloat() - 0.5f) * 0.08f).coerceIn(0.10f, 0.96f)
            val m = def.metallic.coerceIn(0f, 1f)
            val ao = 0.88f + rng.nextFloat() * 0.12f
            val rb = (r * 255f).toInt()
            val mb = (m * 255f).toInt()
            val aob = (ao * 255f).toInt()
            pixels[i] = (0xFF shl 24) or (rb shl 16) or (mb shl 8) or aob
        }
        bmp.setPixels(pixels, 0, MAT_SIZE, 0, 0, MAT_SIZE, MAT_SIZE)
        return bmp
    }
}
