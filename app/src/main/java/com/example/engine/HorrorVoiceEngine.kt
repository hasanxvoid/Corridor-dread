package com.example.engine

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import com.example.data.KillerType
import java.util.Locale

/**
 * Horror Voice Dialogue Engine powered by Android TextToSpeech with per-stalker
 * eerie pitch/rate modulation, proper SFX volume scaling, and background pause safety.
 */
class HorrorVoiceEngine(context: Context) {

    private var tts: TextToSpeech? = null
    @Volatile private var ready = false
    @Volatile var enabled: Boolean = true
    @Volatile var volume: Float = 0.90f
    @Volatile var isSuspended: Boolean = false
    private var lastSpeakTimeMs = 0L

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    ready = true
                }
            }
        } catch (_: Throwable) {
            ready = false
        }
    }

    fun speakKillerLine(killer: KillerType, text: String, urgent: Boolean = false) {
        val vol = volume.coerceIn(0f, 1f)
        if (!enabled || !ready || isSuspended || !killer.speakAloud || vol <= 0.02f) return
        val now = System.currentTimeMillis()
        if (!urgent && now - lastSpeakTimeMs < 4200L) return
        lastSpeakTimeMs = now

        try {
            val engine = tts ?: return
            // Drop pitch & cadence subtly for a darker, unsettling USA-horror radio delivery
            engine.setPitch((killer.voicePitch * 0.86f).coerceIn(0.45f, 1.12f))
            engine.setSpeechRate((killer.voiceRate * 0.88f).coerceIn(0.55f, 0.98f))
            val clean = text.replace("*", "").replace("!", "...")
            val mode = if (urgent) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, (vol * 0.85f).coerceIn(0.05f, 0.9f))
            }
            engine.speak(clean, mode, params, "killer_${killer.id}_$now")
        } catch (_: Throwable) {
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        tts = null
        ready = false
    }
}
