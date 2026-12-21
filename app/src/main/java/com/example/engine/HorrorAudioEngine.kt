package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Spatial 3D Stereo Horror Audio Engine using Android AudioTrack PCM streaming (CHANNEL_OUT_STEREO).
 * - Proper Android Audio Focus management (pauses on calls/loss, ducks cleanly on notifications).
 * - Full background suspension (pauses AudioTrack & idles loop when app is minimized — zero background drain!).
 * - Real-time left/right equal-power 3D stereo panning, distance attenuation, independent SFX & Ambience volume,
 *   rainstorm bed, door knocking/handle rattling/wood cracking/smashing, church bells, thunder, heartbeat, and UI clicks.
 */
class HorrorAudioEngine(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var audioJob: Job? = null
    @Volatile private var track: AudioTrack? = null

    @Volatile var enabled: Boolean = true
    @Volatile var sfxVolume: Float = 0.90f
    @Volatile var musicVolume: Float = 0.72f
    @Volatile var dreadLevel: Float = 0f
    @Volatile var activeGameplay: Boolean = false
    @Volatile var rainAmbienceActive: Boolean = false
    @Volatile var coastalAmbienceActive: Boolean = false
    @Volatile var partyMusicActive: Boolean = false
    @Volatile var holdingBreath: Boolean = false

    @Volatile private var isSuspended: Boolean = false
    @Volatile private var focusGainMultiplier: Double = 1.0
    @Volatile private var hasAudioFocus: Boolean = false

    private var focusRequest: AudioFocusRequest? = null
    private val pendingEvents = ConcurrentLinkedQueue<SpatialSoundEvent>()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                focusGainMultiplier = 1.0
                if (!isSuspended) {
                    runCatching { track?.play() }
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                focusGainMultiplier = 0.25
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS -> {
                hasAudioFocus = false
                focusGainMultiplier = 0.0
                runCatching { track?.pause() }
            }
        }
    }

    private data class ActiveVoice(
        val event: GameSoundEvent,
        val leftGain: Double,
        val rightGain: Double,
        var ageSec: Float = 0f,
        val durationSec: Float
    )

    private fun requestFocus() {
        val am = audioManager ?: return
        try {
            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setWillPauseWhenDucked(false)
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .build()
                    .also { focusRequest = it }
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
            hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            focusGainMultiplier = if (hasAudioFocus) 1.0 else 0.0
        } catch (_: Throwable) {
            hasAudioFocus = true
            focusGainMultiplier = 1.0
        }
    }

    private fun abandonFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusChangeListener)
            }
        } catch (_: Throwable) {
        }
        hasAudioFocus = false
    }

    fun start() {
        if (audioJob != null) return
        isSuspended = false
        requestFocus()
        audioJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val audioTrack = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                return@launch
            }

            track = audioTrack
            try {
                if (!isSuspended && hasAudioFocus) audioTrack.play()
            } catch (_: Throwable) {
                return@launch
            }

            val chunkFrames = 512
            val pcm = ShortArray(chunkFrames * 2) // interleaved L, R
            val voices = ArrayList<ActiveVoice>()
            val rng = Random(42)

            var globalTime = 0.0
            var heartbeatPhase = 0.0
            var rainFilterL = 0.0
            var rainFilterR = 0.0
            var scareSilenceTimer = 0.0
            val maxActiveVoices = 14
            val dt = 1.0 / sampleRate

            while (isActive) {
                if (isSuspended || !hasAudioFocus) {
                    // Drain stale queued events while backgrounded & sleep cleanly (no CPU spin!)
                    pendingEvents.clear()
                    voices.clear()
                    delay(60L)
                    continue
                }

                while (true) {
                    val sp = pendingEvents.poll() ?: break
                    if (enabled) {
                        if (sp.event == GameSoundEvent.CHASE_STINGER || sp.event == GameSoundEvent.JUMPSCARE_FATAL) {
                            scareSilenceTimer = 0.24
                        }
                        if (voices.size >= maxActiveVoices) {
                            // Drop oldest low-priority voice before adding a new one
                            val dropIdx = voices.indexOfFirst {
                                it.event == GameSoundEvent.FOOTSTEP_WALK ||
                                    it.event == GameSoundEvent.KILLER_FOOTSTEP ||
                                    it.event == GameSoundEvent.UI_CLICK
                            }.takeIf { it >= 0 } ?: 0
                            voices.removeAt(dropIdx)
                        }
                        val p = sp.pan.coerceIn(-1f, 1f).toDouble()
                        val v = sp.volume.coerceIn(0.1f, 1.0f).toDouble()
                        val normPan = (p + 1.0) * 0.5
                        val gainL = sqrt(1.0 - normPan) * v
                        val gainR = sqrt(normPan) * v
                        voices.add(ActiveVoice(sp.event, gainL, gainR, 0f, eventDuration(sp.event)))
                    }
                }

                val isOn = enabled
                val focusMult = focusGainMultiplier
                val dread = dreadLevel.coerceIn(0f, 1f)
                val inGame = activeGameplay
                val musVol = musicVolume.coerceIn(0f, 1f).toDouble() * focusMult
                val sVol = sfxVolume.coerceIn(0f, 1f).toDouble() * focusMult
                val isRain = inGame && rainAmbienceActive
                val isCoastal = inGame && coastalAmbienceActive
                val isPartyBass = inGame && partyMusicActive
                val heartBpm = 58.0 + dread * 110.0
                val heartPeriod = 60.0 / heartBpm

                for (i in 0 until chunkFrames) {
                    var sampleL = 0.0
                    var sampleR = 0.0
                    if (isOn && focusMult > 0.01) {
                        val scareDuck = if (scareSilenceTimer > 0.0) 0.25 else 1.0
                        if (scareSilenceTimer > 0.0) scareSilenceTimer = (scareSilenceTimer - dt).coerceAtLeast(0.0)

                        // 1. Atmospheric Dark Ambience Drone
                        val droneVol = (if (inGame) 0.13 + dread * 0.14 else 0.065) * musVol * scareDuck
                        val droneL = sin(2.0 * PI * 43.8 * globalTime) * 0.55 +
                            sin(2.0 * PI * (46.8 + dread * 5.2) * globalTime) * 0.40 +
                            sin(2.0 * PI * 89.0 * globalTime) * 0.14
                        val droneR = sin(2.0 * PI * 44.2 * globalTime + 0.4) * 0.55 +
                            sin(2.0 * PI * (46.5 + dread * 5.2) * globalTime) * 0.40 +
                            sin(2.0 * PI * 88.6 * globalTime) * 0.14
                        sampleL += droneL * droneVol
                        sampleR += droneR * droneVol

                        // 2. Outdoor Rainstorm, Rolling Coastal Ocean Waves & Dread Night Wind
                        if (isRain || isCoastal || (inGame && dread > 0.35f)) {
                            val whiteL = rng.nextDouble() * 2.0 - 1.0
                            val whiteR = rng.nextDouble() * 2.0 - 1.0
                            rainFilterL = rainFilterL * 0.86 + whiteL * 0.14
                            rainFilterR = rainFilterR * 0.86 + whiteR * 0.14
                            if (isRain) {
                                sampleL += rainFilterL * 0.14 * musVol * scareDuck
                                sampleR += rainFilterR * 0.14 * musVol * scareDuck
                            }
                            if (isCoastal) {
                                // Slow Atlantic ocean wave swell + eerie coastal night breeze
                                val swell = 0.42 + 0.58 * (0.5 + 0.5 * sin(2.0 * PI * 0.14 * globalTime))
                                sampleL += rainFilterL * 0.17 * swell * musVol * scareDuck
                                sampleR += rainFilterR * 0.17 * swell * musVol * scareDuck
                            } else if (!isRain && dread > 0.35f) {
                                val wind = (dread - 0.35) * 0.14 * (0.5 + 0.5 * sin(2.0 * PI * 0.25 * globalTime))
                                sampleL += rainFilterL * wind * musVol * scareDuck
                                sampleR += rainFilterR * wind * musVol * scareDuck
                            }
                        }

                        // 2b. Muffled Creepy Estate Party Bass (Level 1 — cuts dead instantly when player alerts the killers!)
                        if (isPartyBass) {
                            val beatPhase = (globalTime * 2.0) % 1.0
                            val kick = sin(2.0 * PI * (72.0 - beatPhase * 42.0) * beatPhase) * exp(-beatPhase * 11.0)
                            val subBass = sin(2.0 * PI * (if (((globalTime * 0.5).toInt() % 2) == 0) 55.0 else 49.0) * globalTime) * 0.45
                            val eerieLead = sin(2.0 * PI * 220.0 * globalTime) * 0.12 * (0.5 + 0.5 * sin(2.0 * PI * 4.0 * globalTime))
                            val partyMix = (kick * 0.65 + subBass + eerieLead) * 0.24 * musVol
                            sampleL += partyMix
                            sampleR += partyMix
                        }

                        // 2c. Subtle 60Hz Fluorescent Hum + Deep Sub-Bass Dread Drone (USA indie horror atmosphere!)
                        if (inGame) {
                            val humGain = 0.018 * musVol * scareDuck
                            val fluorHum = sin(2.0 * PI * 60.0 * globalTime) * humGain +
                                sin(2.0 * PI * 120.0 * globalTime) * (humGain * 0.35)
                            val droneAmp = (dread * dread * 0.16) * musVol
                            val dreadDrone = (sin(2.0 * PI * 38.0 * globalTime) + 0.5 * sin(2.0 * PI * 57.0 * globalTime)) * droneAmp
                            sampleL += fluorHum + dreadDrone
                            sampleR += fluorHum * 0.92 + dreadDrone
                        }

                        // 3. Proximity Heartbeat ("lub-dub", muffled while holding breath in hiding)
                        if (inGame && dread > 0.12f) {
                            heartbeatPhase += dt
                            if (heartbeatPhase >= heartPeriod) heartbeatPhase -= heartPeriod
                            val breathMuffle = if (holdingBreath) 0.34 else 1.0
                            val hbVol = (dread - 0.12) * 0.68 * sVol * breathMuffle
                            var hb = 0.0
                            if (heartbeatPhase < 0.09) {
                                val t = heartbeatPhase
                                hb = sin(2.0 * PI * (68.0 - t * 240.0) * t) * exp(-t * 36.0) * hbVol
                            } else if (heartbeatPhase in 0.14..0.22) {
                                val t = heartbeatPhase - 0.14
                                hb = sin(2.0 * PI * (58.0 - t * 220.0) * t) * exp(-t * 42.0) * hbVol * 0.72
                            }
                            sampleL += hb
                            sampleR += hb
                        }

                        // 4. Spatial 3D Horror SFX & Door Siege Sounds
                        var vi = voices.size - 1
                        while (vi >= 0) {
                            val v = voices[vi]
                            val mono = renderVoiceSample(v.event, v.ageSec.toDouble(), rng) * sVol
                            sampleL += mono * v.leftGain
                            sampleR += mono * v.rightGain
                            v.ageSec += dt.toFloat()
                            if (v.ageSec >= v.durationSec) {
                                voices.removeAt(vi)
                            }
                            vi--
                        }
                    }

                    pcm[i * 2] = ((sampleL * 0.86).coerceIn(-0.98, 0.98) * 32767.0).toInt().toShort()
                    pcm[i * 2 + 1] = ((sampleR * 0.86).coerceIn(-0.98, 0.98) * 32767.0).toInt().toShort()
                    globalTime += dt
                }

                try {
                    if (audioTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        audioTrack.write(pcm, 0, chunkFrames * 2)
                    } else {
                        delay(30L)
                    }
                } catch (_: Throwable) {
                    break
                }
            }

            try {
                audioTrack.stop()
                audioTrack.release()
            } catch (_: Throwable) {
            }
            track = null
        }
    }

    fun suspendAudio() {
        isSuspended = true
        pendingEvents.clear()
        runCatching {
            track?.pause()
            track?.flush()
        }
        abandonFocus()
    }

    fun resumeAudio() {
        isSuspended = false
        requestFocus()
        if (hasAudioFocus) {
            runCatching { track?.play() }
        }
        if (audioJob == null) {
            start()
        }
    }

    fun playEvent(spatial: SpatialSoundEvent) {
        if (!enabled || isSuspended) return
        if (pendingEvents.size < 28) {
            pendingEvents.offer(spatial)
        }
    }

    fun playUiClick() {
        playEvent(SpatialSoundEvent(GameSoundEvent.UI_CLICK, pan = 0f, volume = 0.55f))
    }

    fun stop() {
        isSuspended = true
        audioJob?.cancel()
        audioJob = null
        abandonFocus()
    }

    private fun eventDuration(ev: GameSoundEvent): Float = when (ev) {
        GameSoundEvent.UI_CLICK -> 0.055f
        GameSoundEvent.FOOTSTEP_WALK -> 0.09f
        GameSoundEvent.FOOTSTEP_RUN -> 0.11f
        GameSoundEvent.STAIR_CREAK -> 0.36f
        GameSoundEvent.JUMP_LAND -> 0.14f
        GameSoundEvent.KILLER_FOOTSTEP -> 0.15f
        GameSoundEvent.FLASHLIGHT_CLICK -> 0.06f
        GameSoundEvent.STROBE_BLAST -> 0.35f
        GameSoundEvent.ITEM_PICKUP -> 0.42f
        GameSoundEvent.DOCUMENT_PICKUP -> 0.28f
        GameSoundEvent.MEDKIT_HEAL -> 0.55f
        GameSoundEvent.FLARE_THROW -> 0.52f
        GameSoundEvent.LOCKER_DOOR -> 0.30f
        GameSoundEvent.DOOR_CREAK -> 0.65f
        GameSoundEvent.DOOR_LOCK_CLICK -> 0.18f
        GameSoundEvent.DOOR_BARRICADE -> 0.48f
        GameSoundEvent.DOOR_HANDLE_RATTLE -> 0.52f
        GameSoundEvent.DOOR_BANG -> 0.38f
        GameSoundEvent.WOOD_CRACK -> 0.34f
        GameSoundEvent.DOOR_SMASH -> 0.95f
        GameSoundEvent.BREAKER_FLIP -> 0.32f
        GameSoundEvent.EXIT_UNLOCKED -> 0.80f
        GameSoundEvent.DISTANT_SCREAM -> 1.15f
        GameSoundEvent.CHURCH_BELL -> 1.80f
        GameSoundEvent.THUNDER_CLAP -> 1.65f
        GameSoundEvent.FLOORBOARD_CREAK -> 0.55f
        GameSoundEvent.KILLER_CUE_SAW -> 0.82f
        GameSoundEvent.KILLER_CUE_CLOWN -> 0.78f
        GameSoundEvent.KILLER_CUE_CLAW -> 0.70f
        GameSoundEvent.KILLER_CUE_BREATH -> 0.90f
        GameSoundEvent.KILLER_CUE_DOLL -> 0.62f
        GameSoundEvent.KILLER_CUE_SHROUD -> 0.68f
        GameSoundEvent.KILLER_CUE_CHAINSAW -> 1.15f
        GameSoundEvent.KILLER_CUE_PHONE_RING -> 0.96f
        GameSoundEvent.KILLER_CUE_STATIC -> 0.78f
        GameSoundEvent.KILLER_CUE_MUSIC_BOX -> 1.08f
        GameSoundEvent.BREATH_GASP -> 0.56f
        GameSoundEvent.CHASE_STINGER -> 0.75f
        GameSoundEvent.PLAYER_HIT -> 0.85f
        GameSoundEvent.JUMPSCARE_FATAL -> 1.55f
        GameSoundEvent.ESCAPED_FANFARE -> 1.00f
        GameSoundEvent.FLARE_GUN_SHOT -> 0.62f
        GameSoundEvent.BOTTLE_SHATTER -> 0.52f
        GameSoundEvent.BINOCULARS_CLICK -> 0.10f
        GameSoundEvent.LADDER_CLIMB -> 0.18f
        GameSoundEvent.BEACON_ALARM -> 1.95f
        GameSoundEvent.BOAT_ENGINE_ROAR -> 1.85f
        GameSoundEvent.PARTY_ALERT_STING -> 1.25f
        GameSoundEvent.EERIE_WHISPER -> 1.35f
        GameSoundEvent.TASER_ZAP -> 0.48f
        GameSoundEvent.SHOTGUN_BLAST -> 0.92f
    }

    private fun renderVoiceSample(ev: GameSoundEvent, t: Double, rng: Random): Double {
        val noise = rng.nextDouble() * 2.0 - 1.0
        return when (ev) {
            GameSoundEvent.UI_CLICK ->
                (sin(2.0 * PI * 740.0 * t) * 0.45 + sin(2.0 * PI * 310.0 * t) * 0.30 + noise * 0.20) * exp(-t * 88.0) * 0.45
            GameSoundEvent.FOOTSTEP_WALK ->
                (noise * 0.24 + sin(2.0 * PI * 92.0 * t) * 0.36) * exp(-t * 42.0) * 0.42
            GameSoundEvent.FOOTSTEP_RUN ->
                (noise * 0.38 + sin(2.0 * PI * 114.0 * t) * 0.46) * exp(-t * 32.0) * 0.64
            GameSoundEvent.STAIR_CREAK -> {
                val f = 148.0 + sin(2.0 * PI * 11.0 * t) * 44.0 - t * 65.0
                val thud = sin(2.0 * PI * 86.0 * t) * exp(-t * 28.0) * 0.45
                val creak = (sin(2.0 * PI * f * t) * 0.52 + sin(2.0 * PI * f * 2.04 * t) * 0.24 + noise * 0.18) *
                    sin(PI * (t / 0.36).coerceIn(0.0, 1.0))
                (thud + creak) * 0.54
            }
            GameSoundEvent.JUMP_LAND ->
                (sin(2.0 * PI * 76.0 * t) * 0.65 + noise * 0.32) * exp(-t * 24.0) * 0.58
            GameSoundEvent.KILLER_FOOTSTEP ->
                (sin(2.0 * PI * (62.0 - t * 140.0) * t) * 0.75 + noise * 0.22) * exp(-t * 24.0) * 0.60
            GameSoundEvent.FLASHLIGHT_CLICK ->
                (noise * 0.45 + sin(2.0 * PI * 1500.0 * t) * 0.5) * exp(-t * 95.0) * 0.42
            GameSoundEvent.STROBE_BLAST ->
                (sin(2.0 * PI * (1850.0 - t * 3200.0) * t) * 0.4 + noise * 0.3) * exp(-t * 8.5) * 0.60
            GameSoundEvent.ITEM_PICKUP -> {
                val freq = if (t < 0.14) 523.25 else 783.99
                sin(2.0 * PI * freq * t) * exp(-t * 5.0) * 0.44
            }
            GameSoundEvent.DOCUMENT_PICKUP ->
                (noise * 0.55 * sin(2.0 * PI * 14.0 * t) + sin(2.0 * PI * 420.0 * t) * 0.18) * exp(-t * 10.0) * 0.46
            GameSoundEvent.MEDKIT_HEAL -> {
                val freq = 440.0 + t * 320.0
                (sin(2.0 * PI * freq * t) + sin(2.0 * PI * freq * 1.5 * t) * 0.5) * exp(-t * 4.0) * 0.32
            }
            GameSoundEvent.FLARE_THROW ->
                (noise * 0.62 + sin(2.0 * PI * (340.0 - t * 190.0) * t) * 0.3) * exp(-t * 4.5) * 0.55
            GameSoundEvent.LOCKER_DOOR ->
                (sin(2.0 * PI * 175.0 * t) * 0.52 + sin(2.0 * PI * 412.0 * t) * 0.28 + noise * 0.25) * exp(-t * 13.0) * 0.62
            GameSoundEvent.DOOR_CREAK -> {
                val f = 260.0 + sin(2.0 * PI * 9.0 * t) * 65.0 + t * 140.0
                (sin(2.0 * PI * f * t) * 0.45 + sin(2.0 * PI * f * 2.02 * t) * 0.24 + noise * 0.12) * sin(PI * (t / 0.65).coerceIn(0.0, 1.0)) * 0.50
            }
            GameSoundEvent.DOOR_LOCK_CLICK -> {
                val snap = if (t > 0.06) sin(2.0 * PI * 980.0 * t) * exp(-(t - 0.06) * 48.0) else 0.0
                (sin(2.0 * PI * 420.0 * t) * exp(-t * 40.0) * 0.5 + snap * 0.75 + noise * 0.22 * exp(-t * 30.0)) * 0.68
            }
            GameSoundEvent.DOOR_BARRICADE -> {
                val hit1 = (sin(2.0 * PI * 115.0 * t) * 0.7 + noise * 0.45) * exp(-t * 24.0)
                val hit2 = if (t > 0.20) (sin(2.0 * PI * 105.0 * (t - 0.20)) * 0.75 + noise * 0.48) * exp(-(t - 0.20) * 24.0) else 0.0
                (hit1 + hit2) * 0.78
            }
            GameSoundEvent.DOOR_HANDLE_RATTLE -> {
                val pulse = if (sin(2.0 * PI * 16.0 * t) > 0.0) 1.0 else 0.1
                (sin(2.0 * PI * 680.0 * t) * 0.42 + sin(2.0 * PI * 1240.0 * t) * 0.30 + noise * 0.32) * pulse * exp(-t * 3.8) * 0.62
            }
            GameSoundEvent.DOOR_BANG -> {
                val thud = sin(2.0 * PI * (88.0 - t * 140.0) * t) * 0.88 + sin(2.0 * PI * 195.0 * t) * 0.36
                (thud + noise * 0.52) * exp(-t * 11.5) * 0.92
            }
            GameSoundEvent.WOOD_CRACK -> {
                val burst = if (t < 0.08 || (t in 0.14..0.22)) 1.0 else 0.25
                (noise * 0.78 + sin(2.0 * PI * 1640.0 * t) * 0.28) * burst * exp(-t * 9.5) * 0.74
            }
            GameSoundEvent.DOOR_SMASH -> {
                val boom = sin(2.0 * PI * (64.0 - t * 30.0) * t) * 0.85
                val splinter = (noise * 0.82 + sin(2.0 * PI * 1350.0 * t) * 0.25) * exp(-t * 4.2)
                (boom * exp(-t * 3.2) + splinter) * 0.94
            }
            GameSoundEvent.BREAKER_FLIP ->
                (sin(2.0 * PI * 240.0 * t) * 0.5 + sin(2.0 * PI * 60.0 * t) * 0.4 + noise * 0.3) * exp(-t * 12.0) * 0.64
            GameSoundEvent.EXIT_UNLOCKED ->
                (sin(2.0 * PI * 330.0 * t) + sin(2.0 * PI * 495.0 * t) * 0.65 + sin(2.0 * PI * 660.0 * t) * 0.45) * exp(-t * 2.8) * 0.30
            GameSoundEvent.DISTANT_SCREAM -> {
                val pitch = 920.0 - t * 240.0 + sin(2.0 * PI * 22.0 * t) * 85.0
                val formant = sin(2.0 * PI * pitch * t) + sin(2.0 * PI * (pitch * 1.48) * t) * 0.5
                val env = sin(PI * (t / 1.15).coerceIn(0.0, 1.0)) * exp(-t * 1.3)
                (formant * 0.55 + noise * 0.28) * env * 0.36
            }
            GameSoundEvent.CHURCH_BELL -> {
                val bell = sin(2.0 * PI * 196.0 * t) * 0.55 +
                    sin(2.0 * PI * 392.0 * t) * 0.34 +
                    sin(2.0 * PI * 587.0 * t) * 0.22 +
                    sin(2.0 * PI * 233.0 * t) * 0.18
                bell * exp(-t * 1.55) * 0.48
            }
            GameSoundEvent.THUNDER_CLAP -> {
                val crack = noise * exp(-t * 5.2) * 0.72
                val rumble = (sin(2.0 * PI * 48.0 * t) * 0.5 + noise * 0.45) * exp(-t * 1.35) * 0.56
                crack + rumble
            }
            GameSoundEvent.FLOORBOARD_CREAK -> {
                val f = 185.0 + sin(2.0 * PI * 7.5 * t) * 35.0
                (sin(2.0 * PI * f * t) * 0.48 + noise * 0.16) * sin(PI * (t / 0.55).coerceIn(0.0, 1.0)) * 0.44
            }
            GameSoundEvent.KILLER_CUE_SAW -> {
                // Terrifier Art the Clown: mocking two-squeeze bike horn + rusted hacksaw scrape
                if (t < 0.28) {
                    val squeeze = if (t < 0.11 || (t in 0.15..0.26)) 1.0 else 0.08
                    val hornFreq = if (t < 0.13) 640.0 - t * 420.0 else 535.0 - (t - 0.15) * 380.0
                    val reed = sin(2.0 * PI * hornFreq * t) * 0.48 +
                        sin(2.0 * PI * hornFreq * 2.0 * t) * 0.32 +
                        sin(2.0 * PI * hornFreq * 3.0 * t) * 0.18
                    reed * squeeze * 0.46
                } else {
                    val st = t - 0.28
                    val teeth = 0.55 + 0.45 * sin(2.0 * PI * 36.0 * st)
                    val scrape = sin(2.0 * PI * (1420.0 + sin(2.0 * PI * 14.0 * st) * 260.0) * st) * 0.42 +
                        sin(2.0 * PI * 2380.0 * st) * 0.24 + noise * 0.48
                    scrape * teeth * exp(-st * 2.8) * 0.54
                }
            }
            GameSoundEvent.KILLER_CUE_CLOWN -> {
                val pulse = if (sin(2.0 * PI * 10.5 * t) > 0.0) 1.0 else 0.15
                val f = 560.0 - t * 180.0 + sin(2.0 * PI * 32.0 * t) * 55.0
                sin(2.0 * PI * f * t) * pulse * exp(-t * 1.8) * 0.42
            }
            GameSoundEvent.KILLER_CUE_CLAW -> {
                val f1 = 2250.0 + sin(2.0 * PI * 16.0 * t) * 290.0
                val f2 = 2900.0 - t * 680.0
                (sin(2.0 * PI * f1 * t) * 0.42 + sin(2.0 * PI * f2 * t) * 0.36 + noise * 0.16) * exp(-t * 2.4) * 0.40
            }
            GameSoundEvent.KILLER_CUE_BREATH -> {
                val env = sin(PI * (t / 0.90).coerceIn(0.0, 1.0))
                (noise * 0.40 + sin(2.0 * PI * 125.0 * t) * 0.16) * env * 0.48
            }
            GameSoundEvent.KILLER_CUE_DOLL -> {
                val step = if (((t * 20.0).toInt() % 2) == 0) 1.0 else 0.18
                (sin(2.0 * PI * 820.0 * t) * 0.34 + noise * 0.26) * step * exp(-t * 2.6) * 0.44
            }
            GameSoundEvent.KILLER_CUE_SHROUD ->
                (noise * 0.36 * sin(2.0 * PI * 8.0 * t) + sin(2.0 * PI * 112.0 * t) * 0.42) * exp(-t * 2.2) * 0.50
            GameSoundEvent.KILLER_CUE_CHAINSAW -> {
                val revFreq = 78.0 + sin(PI * (t / 1.15).coerceIn(0.0, 1.0)) * 68.0
                val chug = 0.62 + 0.38 * sin(2.0 * PI * 31.0 * t)
                val saw = sin(2.0 * PI * revFreq * t) * 0.55 +
                    sin(2.0 * PI * revFreq * 2.0 * t) * 0.34 +
                    sin(2.0 * PI * revFreq * 3.0 * t) * 0.22 +
                    noise * 0.42
                val env = sin(PI * (t / 1.15).coerceIn(0.0, 1.0))
                saw * chug * env * 0.66
            }
            GameSoundEvent.KILLER_CUE_PHONE_RING -> {
                val burstOn = (t < 0.38) || (t in 0.50..0.90)
                val mod20 = if (burstOn) (0.55 + 0.45 * sin(2.0 * PI * 20.0 * t)) else 0.0
                (sin(2.0 * PI * 440.0 * t) * 0.52 + sin(2.0 * PI * 480.0 * t) * 0.48) * mod20 * 0.52
            }
            GameSoundEvent.KILLER_CUE_STATIC -> {
                val gate = if (sin(2.0 * PI * 27.0 * t) > -0.35) 1.0 else 0.18
                val screech = sin(2.0 * PI * (1940.0 + sin(2.0 * PI * 19.0 * t) * 320.0) * t) * 0.26
                val hum60 = sin(2.0 * PI * 60.0 * t) * 0.35
                (noise * 0.72 + screech + hum60) * gate * exp(-t * 1.45) * 0.62
            }
            GameSoundEvent.KILLER_CUE_MUSIC_BOX -> {
                val stepIdx = (t / 0.26).toInt().coerceIn(0, 3)
                val localT = t - stepIdx * 0.26
                val freq = when (stepIdx) {
                    0 -> 880.0
                    1 -> 932.33
                    2 -> 783.99
                    else -> 622.25
                }
                val detune = sin(2.0 * PI * (freq * 1.008) * localT) * 0.35
                (sin(2.0 * PI * freq * localT) * 0.55 + detune + sin(2.0 * PI * freq * 2.0 * localT) * 0.18) *
                    exp(-localT * 6.5) * 0.46
            }
            GameSoundEvent.BREATH_GASP -> {
                val env = sin(PI * (t / 0.56).coerceIn(0.0, 1.0))
                val vocal = sin(2.0 * PI * (290.0 + t * 260.0) * t) * 0.25
                (noise * 0.78 + vocal) * env * 0.72
            }
            GameSoundEvent.CHASE_STINGER -> {
                val s = sin(2.0 * PI * 311.1 * t) + sin(2.0 * PI * 329.6 * t) + sin(2.0 * PI * 659.2 * t) * 0.75 + sin(2.0 * PI * 932.3 * t) * 0.45
                s * exp(-t * 2.5) * 0.32
            }
            GameSoundEvent.PLAYER_HIT -> {
                val shriek = sin(2.0 * PI * (780.0 + sin(2.0 * PI * 42.0 * t) * 165.0) * t)
                val high = sin(2.0 * PI * (1480.0 - t * 520.0) * t)
                (noise * 0.62 + shriek * 0.58 + high * 0.36 + sin(2.0 * PI * 68.0 * t) * 0.75) * exp(-t * 2.8) * 0.68
            }
            GameSoundEvent.JUMPSCARE_FATAL -> {
                val fm1 = sin(2.0 * PI * (860.0 + sin(2.0 * PI * 58.0 * t) * 260.0) * t)
                val fm2 = sin(2.0 * PI * (1520.0 - t * 440.0 + sin(2.0 * PI * 34.0 * t) * 140.0) * t)
                val sub = sin(2.0 * PI * 58.0 * t)
                (noise * 0.62 + fm1 * 0.58 + fm2 * 0.44 + sub * 0.72) * exp(-t * 1.15) * 0.84
            }
            GameSoundEvent.ESCAPED_FANFARE -> {
                val chord = sin(2.0 * PI * 261.6 * t) + sin(2.0 * PI * 329.6 * t) * 0.8 + sin(2.0 * PI * 392.0 * t) * 0.7
                chord * exp(-t * 2.0) * 0.26
            }
            GameSoundEvent.FLARE_GUN_SHOT -> {
                val punch = sin(2.0 * PI * (185.0 - t * 240.0) * t) * exp(-t * 14.0) * 0.85
                val whistle = sin(2.0 * PI * (1280.0 + t * 520.0) * t) * exp(-t * 4.5) * 0.32
                val blast = noise * exp(-t * 9.0) * 0.65
                (punch + whistle + blast) * 0.85
            }
            GameSoundEvent.BOTTLE_SHATTER -> {
                val tinkle = sin(2.0 * PI * 3420.0 * t) * 0.32 +
                    sin(2.0 * PI * 4860.0 * t) * 0.28 +
                    sin(2.0 * PI * 2690.0 * t) * 0.24
                val burst = if (t < 0.06 || (t in 0.10..0.22)) 1.0 else 0.42
                (noise * 0.65 + tinkle) * burst * exp(-t * 6.5) * 0.72
            }
            GameSoundEvent.BINOCULARS_CLICK ->
                (sin(2.0 * PI * 1120.0 * t) * 0.45 + noise * 0.35) * exp(-t * 68.0) * 0.45
            GameSoundEvent.LADDER_CLIMB ->
                (sin(2.0 * PI * 340.0 * t) * 0.50 + sin(2.0 * PI * 680.0 * t) * 0.25 + noise * 0.25) * exp(-t * 28.0) * 0.52
            GameSoundEvent.BEACON_ALARM -> {
                // Deep coastal lighthouse foghorn + warning resonance
                val horn = sin(2.0 * PI * 110.0 * t) * 0.58 +
                    sin(2.0 * PI * 165.0 * t) * 0.38 +
                    sin(2.0 * PI * 220.0 * t) * 0.24
                val env = sin(PI * (t / 1.95).coerceIn(0.0, 1.0))
                horn * env * 0.68
            }
            GameSoundEvent.BOAT_ENGINE_ROAR -> {
                // Rescue speedboat outboard motor revving up across ocean waves!
                val rpm = 54.0 + t * 72.0
                val motor = sin(2.0 * PI * rpm * t) * 0.52 +
                    sin(2.0 * PI * rpm * 2.0 * t) * 0.34 +
                    sin(2.0 * PI * rpm * 3.0 * t) * 0.20 +
                    noise * 0.32
                val env = (t / 0.25).coerceIn(0.0, 1.0) * exp(-(t - 1.3).coerceAtLeast(0.0) * 2.2)
                motor * env * 0.62
            }
            GameSoundEvent.PARTY_ALERT_STING -> {
                // Record-scratch cut + chilling horror brass/string sting when all 10 killers snap to look at you!
                val scratch = if (t < 0.14) sin(2.0 * PI * (920.0 - t * 4800.0) * t) * 0.65 else 0.0
                val sting = (sin(2.0 * PI * 155.5 * t) * 0.55 +
                    sin(2.0 * PI * 164.8 * t) * 0.55 +
                    sin(2.0 * PI * 466.2 * t) * 0.42 +
                    sin(2.0 * PI * 659.2 * t) * 0.34) * exp(-t * 1.9)
                (scratch + sting) * 0.74
            }
            GameSoundEvent.EERIE_WHISPER -> {
                // Hollow echoing storm-drain breath + creepy clown whistle ("We all float down here...")
                val env = sin(PI * (t / 1.35).coerceIn(0.0, 1.0))
                val formant1 = sin(2.0 * PI * (480.0 + sin(2.0 * PI * 6.5 * t) * 85.0) * t)
                val formant2 = sin(2.0 * PI * (1120.0 - t * 240.0) * t)
                val breath = noise * (0.48 + 0.35 * sin(2.0 * PI * 4.5 * t))
                (breath * 0.56 + formant1 * 0.24 + formant2 * 0.16) * env * 0.58
            }
            GameSoundEvent.TASER_ZAP -> {
                // High-voltage USA police taser arc pulses
                val gate = if (sin(2.0 * PI * 38.0 * t) > -0.15) 1.0 else 0.08
                val crack = sin(2.0 * PI * (2400.0 + sin(2.0 * PI * 90.0 * t) * 750.0) * t) * 0.46
                val buzz = sin(2.0 * PI * 180.0 * t) * 0.34
                (noise * 0.62 + crack + buzz) * gate * exp(-t * 3.8) * 0.72
            }
            GameSoundEvent.SHOTGUN_BLAST -> {
                // Deep 12-gauge rock-salt blast + mechanical pump rack at t=0.58..0.82
                if (t < 0.55) {
                    val sub = sin(2.0 * PI * (128.0 - t * 180.0).coerceAtLeast(38.0) * t) * exp(-t * 6.5) * 0.95
                    val blast = noise * exp(-t * 7.8) * 0.92
                    (sub + blast) * 0.90
                } else {
                    val pt = t - 0.55
                    val rack1 = if (pt in 0.02..0.11) (noise * 0.55 + sin(2.0 * PI * 860.0 * pt) * 0.45) * exp(-(pt - 0.02) * 32.0) else 0.0
                    val rack2 = if (pt in 0.16..0.28) (noise * 0.62 + sin(2.0 * PI * 620.0 * pt) * 0.48) * exp(-(pt - 0.16) * 26.0) else 0.0
                    (rack1 + rack2) * 0.68
                }
            }
        }
    }
}
