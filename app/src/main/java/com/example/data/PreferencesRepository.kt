package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.horrorDataStore: DataStore<Preferences> by preferencesDataStore(name = "corridor_dread_prefs")

class PreferencesRepository(private val context: Context) {

    private val keySensitivity = floatPreferencesKey("look_sensitivity")
    private val keyBrightness = floatPreferencesKey("brightness_boost")
    private val keySound = booleanPreferencesKey("sound_enabled")
    private val keySfxVol = floatPreferencesKey("sfx_volume")
    private val keyMusicVol = floatPreferencesKey("music_volume")
    private val keyVoice = booleanPreferencesKey("voice_dialogue_enabled")
    private val keyHaptics = booleanPreferencesKey("haptics_enabled")
    private val keyRadar = booleanPreferencesKey("show_radar_hint")
    private val keyVhs = booleanPreferencesKey("vhs_camera_overlay")
    private val keyGraphics = stringPreferencesKey("graphics_quality")
    private val keyControlScale = floatPreferencesKey("control_scale")
    private val keyMode = stringPreferencesKey("selected_mode")
    private val keyDifficulty = stringPreferencesKey("selected_difficulty")
    private val keyGender = stringPreferencesKey("protagonist_gender")
    private val keyOutfit = stringPreferencesKey("protagonist_outfit")
    private val keyTutorialSeen = booleanPreferencesKey("tutorial_seen")
    private val keyCustomKillers = stringSetPreferencesKey("custom_killer_roster")
    private val keyOrientation = stringPreferencesKey("screen_orientation")
    private val keySubtitles = booleanPreferencesKey("show_subtitles")
    private val keyCreatorMode = booleanPreferencesKey("creator_mode")
    private val keyOneHitJumpscare = booleanPreferencesKey("one_hit_jumpscare")

    private val keyCollectedDocs = stringSetPreferencesKey("collected_docs")
    private val keyAchievements = stringSetPreferencesKey("unlocked_achievements")
    private val keyBestSurvivalSec = intPreferencesKey("best_survival_seconds")
    private val keyBestSurvivalScore = intPreferencesKey("best_survival_score")

    private fun levelCompletedKey(level: Int) = booleanPreferencesKey("level_${level}_completed")
    private fun levelTruthKey(level: Int) = booleanPreferencesKey("level_${level}_truth")
    private fun levelBestTimeKey(level: Int) = intPreferencesKey("level_${level}_best_time")

    val settingsFlow: Flow<GameSettings> = context.horrorDataStore.data.map { prefs ->
        val customRoster = prefs[keyCustomKillers]
            ?.mapNotNull { name -> runCatching { KillerType.valueOf(name) }.getOrNull() }
            ?.take(5)
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: setOf(KillerType.SAW_MIME, KillerType.RED_CLOWN, KillerType.HOLLOW_MASK)

        GameSettings(
            lookSensitivity = prefs[keySensitivity] ?: 1.05f,
            brightnessBoost = prefs[keyBrightness] ?: 1.15f,
            soundEnabled = prefs[keySound] ?: true,
            sfxVolume = prefs[keySfxVol] ?: 0.90f,
            musicVolume = prefs[keyMusicVol] ?: 0.72f,
            voiceDialogueEnabled = prefs[keyVoice] ?: true,
            hapticsEnabled = prefs[keyHaptics] ?: true,
            showMinimapHint = prefs[keyRadar] ?: true,
            vhsCameraOverlay = prefs[keyVhs] ?: true,
            graphicsQuality = prefs[keyGraphics]?.let { runCatching { GraphicsQuality.valueOf(it) }.getOrNull() }
                ?: GraphicsQuality.HIGH,
            controlScale = prefs[keyControlScale] ?: 1.0f,
            selectedMode = prefs[keyMode]?.let { runCatching { GameMode.valueOf(it) }.getOrNull() }
                ?: GameMode.STORY,
            selectedDifficulty = prefs[keyDifficulty]?.let { runCatching { Difficulty.valueOf(it) }.getOrNull() }
                ?: Difficulty.NORMAL,
            protagonistGender = prefs[keyGender]?.let { runCatching { ProtagonistGender.valueOf(it) }.getOrNull() }
                ?: ProtagonistGender.MALE,
            protagonistOutfit = prefs[keyOutfit]?.let { runCatching { ProtagonistOutfit.valueOf(it) }.getOrNull() }
                ?: ProtagonistOutfit.PRESS_JACKET,
            tutorialSeen = prefs[keyTutorialSeen] ?: false,
            customKillerRoster = customRoster,
            screenOrientation = prefs[keyOrientation]?.let { runCatching { ScreenOrientationMode.valueOf(it) }.getOrNull() }
                ?: ScreenOrientationMode.AUTO,
            showSubtitles = prefs[keySubtitles] ?: true,
            creatorMode = prefs[keyCreatorMode] ?: false,
            oneHitJumpscare = prefs[keyOneHitJumpscare] ?: false
        )
    }

    val progressStateFlow: Flow<PlayerProgressState> = context.horrorDataStore.data.map { prefs ->
        val records = (1..LevelCatalog.levels.size).associateWith { lvl ->
            LevelRecord(
                completed = prefs[levelCompletedKey(lvl)] ?: false,
                truthEndingUnlocked = prefs[levelTruthKey(lvl)] ?: false,
                bestTimeSeconds = prefs[levelBestTimeKey(lvl)]
            )
        }
        val docs = prefs[keyCollectedDocs] ?: emptySet()
        val achs = (prefs[keyAchievements] ?: emptySet()).mapNotNull { name ->
            runCatching { AchievementId.valueOf(name) }.getOrNull()
        }.toSet()
        PlayerProgressState(
            levelRecords = records,
            collectedDocIds = docs,
            unlockedAchievements = achs,
            bestSurvivalSeconds = prefs[keyBestSurvivalSec] ?: 0,
            bestSurvivalScore = prefs[keyBestSurvivalScore] ?: 0
        )
    }

    suspend fun updateSettings(settings: GameSettings) {
        context.horrorDataStore.edit { prefs ->
            prefs[keySensitivity] = settings.lookSensitivity
            prefs[keyBrightness] = settings.brightnessBoost
            prefs[keySound] = settings.soundEnabled
            prefs[keySfxVol] = settings.sfxVolume
            prefs[keyMusicVol] = settings.musicVolume
            prefs[keyVoice] = settings.voiceDialogueEnabled
            prefs[keyHaptics] = settings.hapticsEnabled
            prefs[keyRadar] = settings.showMinimapHint
            prefs[keyVhs] = settings.vhsCameraOverlay
            prefs[keyGraphics] = settings.graphicsQuality.name
            prefs[keyControlScale] = settings.controlScale
            prefs[keyMode] = settings.selectedMode.name
            prefs[keyDifficulty] = settings.selectedDifficulty.name
            prefs[keyGender] = settings.protagonistGender.name
            prefs[keyOutfit] = settings.protagonistOutfit.name
            prefs[keyTutorialSeen] = settings.tutorialSeen
            prefs[keyCustomKillers] = settings.customKillerRoster.map { it.name }.toSet()
            prefs[keyOrientation] = settings.screenOrientation.name
            prefs[keySubtitles] = settings.showSubtitles
            prefs[keyCreatorMode] = settings.creatorMode
            prefs[keyOneHitJumpscare] = settings.oneHitJumpscare
        }
    }

    suspend fun recordLevelCompletion(
        levelNumber: Int,
        elapsedSeconds: Int,
        truthEnding: Boolean,
        newAchievements: Set<AchievementId>
    ) {
        context.horrorDataStore.edit { prefs ->
            prefs[levelCompletedKey(levelNumber)] = true
            if (truthEnding) {
                prefs[levelTruthKey(levelNumber)] = true
            }
            val existing = prefs[levelBestTimeKey(levelNumber)]
            if (existing == null || elapsedSeconds < existing) {
                prefs[levelBestTimeKey(levelNumber)] = elapsedSeconds
            }
            if (newAchievements.isNotEmpty()) {
                val cur = prefs[keyAchievements] ?: emptySet()
                prefs[keyAchievements] = cur + newAchievements.map { it.name }
            }
        }
    }

    suspend fun recordDocumentFound(docId: String) {
        context.horrorDataStore.edit { prefs ->
            val cur = prefs[keyCollectedDocs] ?: emptySet()
            prefs[keyCollectedDocs] = cur + docId
        }
    }

    suspend fun unlockAchievement(id: AchievementId) {
        context.horrorDataStore.edit { prefs ->
            val cur = prefs[keyAchievements] ?: emptySet()
            prefs[keyAchievements] = cur + id.name
        }
    }

    suspend fun recordSurvivalRun(seconds: Int, score: Int) {
        context.horrorDataStore.edit { prefs ->
            val prevSec = prefs[keyBestSurvivalSec] ?: 0
            if (seconds > prevSec) prefs[keyBestSurvivalSec] = seconds
            val prevScore = prefs[keyBestSurvivalScore] ?: 0
            if (score > prevScore) prefs[keyBestSurvivalScore] = score
            if (seconds >= 90) {
                val cur = prefs[keyAchievements] ?: emptySet()
                prefs[keyAchievements] = cur + AchievementId.SURVIVAL_VETERAN.name
            }
        }
    }
}
