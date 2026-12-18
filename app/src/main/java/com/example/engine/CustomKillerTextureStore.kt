package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.KillerType
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicInteger

/**
 * Manages built-in killer textures, gritty procedural horror artwork for new entities
 * (Leatherface, Valak, Jason Voorhees, Annabelle), and user-uploaded custom character images
 * picked via Android's zero-permission Photo Picker (PickVisualMedia).
 */
object CustomKillerTextureStore {

    private const val DIR_NAME = "custom_killers"
    private const val MAX_DIM = 512

    val textureVersion = AtomicInteger(0)

    private fun customFile(context: Context, killerId: Int): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "killer_${killerId}.png")
    }

    fun hasCustomImage(context: Context, killerId: Int): Boolean {
        return customFile(context, killerId).exists()
    }

    fun saveCustomKillerImage(context: Context, killerId: Int, uri: Uri): Boolean {
        return runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return false

            val scaled = scaleDownIfNeeded(raw, MAX_DIM)
            val target = customFile(context, killerId)
            FileOutputStream(target).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            if (scaled !== raw) scaled.recycle()
            raw.recycle()
            textureVersion.incrementAndGet()
            true
        }.getOrDefault(false)
    }

    fun clearCustomKillerImage(context: Context, killerId: Int) {
        val f = customFile(context, killerId)
        if (f.exists()) {
            f.delete()
            textureVersion.incrementAndGet()
        }
    }

    /**
     * Loads a fresh Bitmap for OpenGL texture upload or Compose portrait display.
     * Priority: Custom uploaded image -> Built-in drawable resource -> Procedural dark horror artwork.
     */
    fun loadKillerBitmap(context: Context, killer: KillerType, isPortrait: Boolean): Bitmap {
        val custom = customFile(context, killer.id)
        if (custom.exists()) {
            val decoded = BitmapFactory.decodeFile(custom.absolutePath)
            if (decoded != null) return decoded
        }

        val resId = if (isPortrait) killer.portraitRes else killer.spriteRes
        if (resId != 0) {
            val opts = BitmapFactory.Options().apply { inScaled = false }
            val decoded = BitmapFactory.decodeResource(context.resources, resId, opts)
            if (decoded != null) return decoded
        }

        return ProceduralTextures.createKillerArtwork(killer, isPortrait)
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        val nw = (w * ratio).toInt().coerceAtLeast(1)
        val nh = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, nw, nh, true)
    }
}
