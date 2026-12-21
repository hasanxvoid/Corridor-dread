package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AchievementId
import com.example.data.EscapeEndingType
import com.example.data.GameMode
import com.example.data.GameSettings
import com.example.data.HudSnapshot
import com.example.data.LevelCatalog
import com.example.data.PlayerProgressState
import com.example.data.PreferencesRepository
import com.example.engine.GameSimulation
import com.example.engine.GameSoundEvent
import com.example.engine.HorrorAudioEngine
import com.example.engine.HorrorVoiceEngine
import com.example.engine.SpatialSoundEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    MAIN_MENU,
    PROTAGONIST_SELECT,
    CHAPTER_SELECT,
    STALKER_DOSSIER,
    ARCHIVES,
    SETTINGS,
    PLAYING
}

data class AppUiState(
    val screen: AppScreen = AppScreen.MAIN_MENU,
    val activeLevelNumber: Int = 9,
    val isPaused: Boolean = false,
    val inGameSettingsOpen: Boolean = false,
    val showBriefingOverlay: Boolean = false,
    val showTutorialOverlay: Boolean = false,
    val settings: GameSettings = GameSettings(),
    val progress: PlayerProgressState = PlayerProgressState(),
    val hud: HudSnapshot = HudSnapshot(),
    val customTextureVersion: Int = 0
)

class HorrorViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = PreferencesRepository(application.applicationContext)
    private val audioEngine = HorrorAudioEngine(application.applicationContext)
    private val voiceEngine = HorrorVoiceEngine(application.applicationContext)

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var recordedCurrentEnd = false

    val simulation: GameSimulation = GameSimulation(
        onSoundEvent = { sp -> handleSoundAndHaptics(sp) },
        onKillerDialogue = { killer, line, urgent ->
            if (_uiState.value.settings.voiceDialogueEnabled && _uiState.value.settings.soundEnabled) {
                voiceEngine.speakKillerLine(killer, line, urgent)
            }
        },
        onDocumentFound = { doc ->
            viewModelScope.launch {
                repo.recordDocumentFound(doc.id)
            }
        },
        onAchievementUnlocked = { ach ->
            viewModelScope.launch {
                repo.unlockAchievement(ach)
            }
        },
        onHudUpdated = { snapshot -> handleHudUpdate(snapshot) }
    )

    init {
        audioEngine.start()
        viewModelScope.launch {
            repo.settingsFlow.collect { s ->
                applySettingsToEngines(s)
                _uiState.update { it.copy(settings = s) }
            }
        }
        viewModelScope.launch {
            repo.progressStateFlow.collect { prog ->
                _uiState.update { it.copy(progress = prog) }
            }
        }
    }

    private fun applySettingsToEngines(s: GameSettings) {
        audioEngine.enabled = s.soundEnabled
        audioEngine.sfxVolume = s.sfxVolume
        audioEngine.musicVolume = s.musicVolume
        voiceEngine.enabled = s.voiceDialogueEnabled && s.soundEnabled
        voiceEngine.volume = s.sfxVolume
        simulation.lookSensitivity = s.lookSensitivity
        simulation.brightnessBoost = s.brightnessBoost
        simulation.graphicsQuality = s.graphicsQuality
        simulation.oneHitJumpscareEnabled = s.oneHitJumpscare
    }

    fun playUiClick() {
        audioEngine.playUiClick()
    }

    fun navigateTo(screen: AppScreen) {
        if (screen != AppScreen.PLAYING) {
            simulation.clearMovementInputs()
            simulation.setPaused(true)
            audioEngine.activeGameplay = false
            audioEngine.rainAmbienceActive = false
            audioEngine.coastalAmbienceActive = false
            audioEngine.partyMusicActive = false
            audioEngine.dreadLevel = 0f
            voiceEngine.stopSpeaking()
        }
        _uiState.update {
            it.copy(
                screen = screen,
                isPaused = false,
                inGameSettingsOpen = false,
                showBriefingOverlay = false,
                showTutorialOverlay = false
            )
        }
    }

    fun notifyKillerTextureUpdated() {
        _uiState.update { it.copy(customTextureVersion = it.customTextureVersion + 1) }
    }

    fun startRecommendedLevel() {
        val mode = _uiState.value.settings.selectedMode
        if (mode == GameMode.CUSTOM_NIGHTMARE || mode == GameMode.SURVIVAL) {
            startLevel(27)
            return
        }
        val records = _uiState.value.progress.levelRecords
        val nextEpisode = (18..27).firstOrNull { lvl -> records[lvl]?.completed != true }
        startLevel(nextEpisode ?: 18)
    }

    fun startLevel(levelNumber: Int) {
        recordedCurrentEnd = false
        voiceEngine.stopSpeaking()
        val s = _uiState.value.settings
        applySettingsToEngines(s)
        val lvl = LevelCatalog.getLevel(levelNumber)
        simulation.loadLevel(
            levelNumber = levelNumber,
            mode = s.selectedMode,
            diff = s.selectedDifficulty,
            gender = s.protagonistGender,
            startImmediately = false,
            customRoster = s.customKillerRoster
        )
        audioEngine.activeGameplay = true
        audioEngine.rainAmbienceActive = lvl.theme.hasRain
        audioEngine.coastalAmbienceActive = lvl.theme.isCoastal
        audioEngine.partyMusicActive = levelNumber == 9 && s.selectedMode != GameMode.FREE_EXPLORE && s.selectedMode != GameMode.SURVIVAL
        audioEngine.dreadLevel = 0f
        audioEngine.holdingBreath = false
        _uiState.update {
            it.copy(
                screen = AppScreen.PLAYING,
                activeLevelNumber = levelNumber,
                isPaused = false,
                inGameSettingsOpen = false,
                showBriefingOverlay = true,
                showTutorialOverlay = false
            )
        }
    }

    fun beginAfterBriefing() {
        val cur = _uiState.value
        val shouldShowTutorial = cur.activeLevelNumber == 1 && !cur.settings.tutorialSeen
        if (shouldShowTutorial) {
            simulation.setPaused(true)
            _uiState.update {
                it.copy(showBriefingOverlay = false, showTutorialOverlay = true, isPaused = false)
            }
        } else {
            simulation.setPaused(false)
            _uiState.update {
                it.copy(showBriefingOverlay = false, showTutorialOverlay = false, isPaused = false)
            }
        }
    }

    fun markTutorialSeen() {
        simulation.setPaused(false)
        val updated = _uiState.value.settings.copy(tutorialSeen = true)
        _uiState.update { it.copy(showTutorialOverlay = false, settings = updated) }
        viewModelScope.launch {
            repo.updateSettings(updated)
        }
    }

    fun pauseGame() {
        simulation.clearMovementInputs()
        simulation.setPaused(true)
        audioEngine.activeGameplay = false
        voiceEngine.stopSpeaking()
        _uiState.update { it.copy(isPaused = true, inGameSettingsOpen = false) }
    }

    fun resumeGame() {
        simulation.setPaused(false)
        audioEngine.activeGameplay = true
        _uiState.update { it.copy(isPaused = false, inGameSettingsOpen = false) }
    }

    fun openInGameSettings() {
        _uiState.update { it.copy(inGameSettingsOpen = true) }
    }

    fun closeInGameSettings() {
        _uiState.update { it.copy(inGameSettingsOpen = false) }
    }

    fun retryLevel() {
        recordedCurrentEnd = false
        voiceEngine.stopSpeaking()
        val s = _uiState.value.settings
        applySettingsToEngines(s)
        val lvlNum = _uiState.value.activeLevelNumber
        val lvl = LevelCatalog.getLevel(lvlNum)
        simulation.loadLevel(
            levelNumber = lvlNum,
            mode = s.selectedMode,
            diff = s.selectedDifficulty,
            gender = s.protagonistGender,
            startImmediately = true,
            customRoster = s.customKillerRoster
        )
        audioEngine.activeGameplay = true
        audioEngine.rainAmbienceActive = lvl.theme.hasRain
        audioEngine.coastalAmbienceActive = lvl.theme.isCoastal
        audioEngine.partyMusicActive = lvlNum == 9 && s.selectedMode != GameMode.FREE_EXPLORE && s.selectedMode != GameMode.SURVIVAL
        audioEngine.dreadLevel = 0f
        audioEngine.holdingBreath = false
        _uiState.update {
            it.copy(
                isPaused = false,
                inGameSettingsOpen = false,
                showBriefingOverlay = false,
                showTutorialOverlay = false
            )
        }
    }

    fun startNextLevel() {
        val cur = _uiState.value.activeLevelNumber
        val curCfg = LevelCatalog.getLevel(cur)
        val next = curCfg.nextEpisodeNumber?.let { LevelCatalog.getEpisode(it).levelNumber }
            ?: (cur + 1).coerceAtMost(LevelCatalog.levels.size)
        startLevel(next)
    }

    fun updateSettings(newSettings: GameSettings) {
        applySettingsToEngines(newSettings)
        _uiState.update { it.copy(settings = newSettings) }
        viewModelScope.launch {
            repo.updateSettings(newSettings)
        }
    }

    fun onAppPause() {
        simulation.clearMovementInputs()
        val cur = _uiState.value
        if (cur.screen == AppScreen.PLAYING &&
            !cur.showBriefingOverlay &&
            !cur.showTutorialOverlay &&
            !cur.hud.died &&
            !cur.hud.escaped &&
            cur.hud.activeDocument == null
        ) {
            pauseGame()
        } else {
            simulation.setPaused(true)
        }
        audioEngine.activeGameplay = false
        audioEngine.suspendAudio()
        voiceEngine.isSuspended = true
        voiceEngine.stopSpeaking()
    }

    fun onAppResume() {
        voiceEngine.isSuspended = false
        applySettingsToEngines(_uiState.value.settings)
        audioEngine.resumeAudio()
    }

    private fun handleHudUpdate(snapshot: HudSnapshot) {
        audioEngine.dreadLevel = if (snapshot.died || snapshot.escaped) 0f else snapshot.dreadLevel
        audioEngine.holdingBreath = snapshot.holdingBreath && !snapshot.died && !snapshot.escaped
        audioEngine.partyMusicActive = snapshot.levelNumber == 9 && !snapshot.partyTriggered && !snapshot.died && !snapshot.escaped
        if (snapshot.escaped && !recordedCurrentEnd) {
            recordedCurrentEnd = true
            audioEngine.activeGameplay = false
            audioEngine.rainAmbienceActive = false
            audioEngine.coastalAmbienceActive = false
            audioEngine.partyMusicActive = false
            voiceEngine.stopSpeaking()
            val truth = snapshot.endingType == EscapeEndingType.SECRET_TRUTH_ENDING
            val earned = buildSet {
                add(AchievementId.FIRST_ESCAPE)
                if (truth) add(AchievementId.BLACKWOOD_TRUTH)
                if (snapshot.gameMode == GameMode.NIGHTMARE || snapshot.difficulty == com.example.data.Difficulty.NIGHTMARE) {
                    add(AchievementId.NIGHTMARE_CONQUEROR)
                }
            }
            viewModelScope.launch {
                repo.recordLevelCompletion(snapshot.levelNumber, snapshot.elapsedSeconds, truth, earned)
                if (snapshot.gameMode == GameMode.SURVIVAL) {
                    repo.recordSurvivalRun(snapshot.elapsedSeconds, snapshot.survivalScore)
                }
            }
        }
        if (snapshot.died && !recordedCurrentEnd) {
            recordedCurrentEnd = true
            audioEngine.activeGameplay = false
            audioEngine.rainAmbienceActive = false
            audioEngine.coastalAmbienceActive = false
            audioEngine.partyMusicActive = false
            if (snapshot.gameMode == GameMode.SURVIVAL) {
                viewModelScope.launch {
                    repo.recordSurvivalRun(snapshot.elapsedSeconds, snapshot.survivalScore)
                }
            }
        }
        _uiState.update { it.copy(hud = snapshot) }
    }

    private fun handleSoundAndHaptics(spatial: SpatialSoundEvent) {
        audioEngine.playEvent(spatial)
        if (!_uiState.value.settings.hapticsEnabled) return

        when (spatial.event) {
            GameSoundEvent.PLAYER_HIT -> vibrate(220L, 230)
            GameSoundEvent.JUMPSCARE_FATAL -> vibrate(520L, 255)
            GameSoundEvent.DOOR_SMASH -> vibrate(260L, 240)
            GameSoundEvent.DOOR_BANG -> vibrate(85L, (175 * spatial.volume).toInt().coerceIn(50, 220))
            GameSoundEvent.DOOR_BARRICADE -> vibrate(60L, 140)
            GameSoundEvent.CHASE_STINGER -> vibrate(95L, 165)
            GameSoundEvent.KILLER_CUE_CHAINSAW -> vibrate(120L, (180 * spatial.volume).toInt().coerceIn(50, 210))
            GameSoundEvent.KILLER_CUE_PHONE_RING -> vibrate(90L, 150)
            GameSoundEvent.KILLER_CUE_STATIC -> vibrate(110L, 175)
            GameSoundEvent.BREATH_GASP -> vibrate(70L, 145)
            GameSoundEvent.STROBE_BLAST -> vibrate(55L, 140)
            GameSoundEvent.FLARE_GUN_SHOT -> vibrate(135L, 225)
            GameSoundEvent.BOTTLE_SHATTER -> vibrate(55L, 135)
            GameSoundEvent.BEACON_ALARM -> vibrate(160L, 180)
            GameSoundEvent.PARTY_ALERT_STING -> vibrate(180L, 220)
            GameSoundEvent.BOAT_ENGINE_ROAR -> vibrate(140L, 170)
            GameSoundEvent.FLARE_THROW -> vibrate(45L, 130)
            GameSoundEvent.ITEM_PICKUP, GameSoundEvent.DOCUMENT_PICKUP -> vibrate(40L, 110)
            else -> {}
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        try {
            val ctx = getApplication<Application>().applicationContext
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        } catch (_: Throwable) {
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.stop()
        voiceEngine.shutdown()
    }
}
