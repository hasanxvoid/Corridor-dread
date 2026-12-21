package com.example.engine

import com.example.data.AchievementId
import com.example.data.CameraMode
import com.example.data.CorridorTheme
import com.example.data.Difficulty
import com.example.data.EquippedTool
import com.example.data.EscapeEndingType
import com.example.data.FloorGridPos
import com.example.data.FloorLayer
import com.example.data.GameMode
import com.example.data.GraphicsQuality
import com.example.data.GridPos
import com.example.data.HideSpotType
import com.example.data.HudSnapshot
import com.example.data.InteractionPromptType
import com.example.data.KillerAiState
import com.example.data.KillerType
import com.example.data.LevelCatalog
import com.example.data.LevelConfig
import com.example.data.LoreDocument
import com.example.data.ProtagonistGender
import com.example.engine.ai.EncounterDirector
import com.example.engine.ai.HorrorArchetype
import com.example.engine.ai.HorrorBehaviorRegistry
import com.example.engine.ai.PathfinderSteering
import com.example.engine.render3d.Character3DRenderData
import com.example.engine.render3d.CharacterAnimClip
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class BillboardKind {
    KILLER,
    SURVIVOR,
    BOAT,
    ITEM,
    PAPER_BOAT,
    STORM_DRAIN,
    MANNEQUIN,
    CCTV_MONITOR,
    DOCUMENT,
    BREAKER,
    MEDKIT,
    BATTERY,
    FLARE,
    LAMP,
    BALLOON,
    PARTICLE
}

data class ActiveLight(
    val x: Float,
    val y: Float,
    val z: Float,
    val intensity: Float
)

data class DoorRenderData(
    val gridX: Int,
    val gridZ: Int,
    val spansAlongX: Boolean,
    val openAngleDeg: Float,
    val isDamaged: Boolean,
    val isBarricaded: Boolean,
    val shakeOffsetX: Float,
    val shakeOffsetZ: Float,
    val baseY: Float = 0f
)

data class BillboardRenderData(
    val kind: BillboardKind,
    val killerType: KillerType? = null,
    val x: Float,
    val y: Float,
    val z: Float,
    val width: Float,
    val height: Float,
    val tiltDeg: Float = 0f,
    val yawDeg: Float = 0f,
    val walkPhase: Float = 0f,
    val chaseFactor: Float = 0f,
    val headTwitch: Float = 0f,
    val lungeAmount: Float = 0f,
    val emissiveBoost: Float = 0f,
    val tintR: Float = 1f,
    val tintG: Float = 1f,
    val tintB: Float = 1f,
    val groundY: Float = 0f
)

data class RenderFrameState(
    val level: LevelConfig,
    val graphicsQuality: GraphicsQuality,
    val camX: Float,
    val camY: Float,
    val camZ: Float,
    val yaw: Float,
    val pitch: Float,
    val rollTilt: Float,
    val flashlightOn: Boolean,
    val flashlightIntensity: Float,
    val nightVisionOn: Boolean,
    val brightnessBoost: Float,
    val dreadLevel: Float,
    val blackoutFactor: Float,
    val thunderFlash: Float,
    val fovSurgeDeg: Float,
    val exitUnlocked: Boolean,
    val activeLights: List<ActiveLight>,
    val doors: List<DoorRenderData>,
    val billboards: List<BillboardRenderData>,
    val characters3d: List<Character3DRenderData> = emptyList(),
    val protagonistGender: ProtagonistGender = ProtagonistGender.FEMALE,
    val nightmareRedFactor: Float = 0f,
    val nightmarePurpleFactor: Float = 0f,
    val tealMistFactor: Float = 0f,
    val binocularsActive: Boolean = false
)

enum class GameSoundEvent {
    UI_CLICK,
    FOOTSTEP_WALK,
    FOOTSTEP_RUN,
    STAIR_CREAK,
    JUMP_LAND,
    KILLER_FOOTSTEP,
    FLASHLIGHT_CLICK,
    STROBE_BLAST,
    ITEM_PICKUP,
    DOCUMENT_PICKUP,
    MEDKIT_HEAL,
    FLARE_THROW,
    LOCKER_DOOR,
    DOOR_CREAK,
    DOOR_LOCK_CLICK,
    DOOR_BARRICADE,
    DOOR_HANDLE_RATTLE,
    DOOR_BANG,
    WOOD_CRACK,
    DOOR_SMASH,
    BREAKER_FLIP,
    EXIT_UNLOCKED,
    DISTANT_SCREAM,
    CHURCH_BELL,
    THUNDER_CLAP,
    FLOORBOARD_CREAK,
    KILLER_CUE_SAW,
    KILLER_CUE_CLOWN,
    KILLER_CUE_CLAW,
    KILLER_CUE_BREATH,
    KILLER_CUE_DOLL,
    KILLER_CUE_SHROUD,
    KILLER_CUE_CHAINSAW,
    KILLER_CUE_PHONE_RING,
    KILLER_CUE_STATIC,
    KILLER_CUE_MUSIC_BOX,
    BREATH_GASP,
    CHASE_STINGER,
    PLAYER_HIT,
    JUMPSCARE_FATAL,
    ESCAPED_FANFARE,
    FLARE_GUN_SHOT,
    BOTTLE_SHATTER,
    BINOCULARS_CLICK,
    LADDER_CLIMB,
    BEACON_ALARM,
    BOAT_ENGINE_ROAR,
    PARTY_ALERT_STING,
    EERIE_WHISPER,
    TASER_ZAP,
    SHOTGUN_BLAST
}

data class SpatialSoundEvent(
    val event: GameSoundEvent,
    val pan: Float = 0f,       // -1f = hard left, 0f = center, +1f = hard right
    val volume: Float = 1.0f   // 0.1f .. 1.0f distance attenuation
)

/**
 * 60Hz Real-Time 3D Survival Horror Simulation Engine for Blackwood, Ohio.
 * Features physical swinging/lockable/barricadable/destructible 3D doors, Monster Door-Siege AI
 * (handle rattling, violent banging, fake silence, alternate route circling, smash-through),
 * jump & gravity physics, hiding in lockers or under tables, collectible lore documents,
 * multiple endings, wall breakers, Story/Survival/Nightmare/Free Explore modes, and stereo 3D sound cues.
 */
class GameSimulation(
    private val onSoundEvent: (SpatialSoundEvent) -> Unit,
    private val onKillerDialogue: (KillerType, String, Boolean) -> Unit,
    private val onDocumentFound: (LoreDocument) -> Unit,
    private val onAchievementUnlocked: (AchievementId) -> Unit,
    private val onHudUpdated: (HudSnapshot) -> Unit
) {
    private val lock = Any()
    private val rng = Random(System.currentTimeMillis())

    private var level: LevelConfig = LevelCatalog.getLevel(1)
    private var gameMode: GameMode = GameMode.STORY
    private var difficulty: Difficulty = Difficulty.NORMAL
    private var protagonistGender: ProtagonistGender = ProtagonistGender.FEMALE
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
    private var paused: Boolean = true

    // Player physical state
    private var playerX = 3.9f
    private var playerZ = 3.9f
    private var playerFloor = 0
    private var playerGroundY = 0f
    private var stairConnections: List<StairConnection> = emptyList()
    private var playerYaw = 0f
    private var playerPitch = 0f
    private var quickTurnRemaining = 0f
    private var eyeHeight = 1.58f
    private var verticalY = 0f
    private var verticalVel = 0f
    private var isGrounded = true
    private var headBobPhase = 0f
    private var handInteractPulse = 0f
    private var handTurnSway = 0f
    private var smoothFovSurge = 0f
    private var stepAccum = 0f

    // Player inputs (touch + hardware keyboard!)
    @Volatile var moveForwardInput = 0f
    @Volatile var moveRightInput = 0f
    @Volatile var sprintHeld = false
    @Volatile var peekInput = 0f
    @Volatile var holdBreathHeld = false
    @Volatile var lookSensitivity = 1.05f
    @Volatile var brightnessBoost = 1.18f

    // Survival & Inventory state
    private var health = 3
    private val maxHealth = 3
    private var stamina = 1f
    private var smoothPeek = 0f
    private var breathLevel = 1f
    private var breathGaspCooldown = 0f
    private var isCrouching = false
    private var flashlightOn = true
    private var nightVisionOn = false
    private var battery = 1f
    private var strobeCooldown = 0f
    private var strobeFlashAlpha = 0f
    private var hurtFlashAlpha = 0f
    private var thunderFlashAlpha = 0f
    private var shakeTimer = 0f
    private var invulnTimer = 0f
    private var medkitsHeld = 1
    private var flaresHeld = 2
    private var barricadePlanks = 3
    private var barricadeCooldown = 0f
    private var isHiding = false
    private var hideSpotType = HideSpotType.NONE
    private var hidingCellPos: FloorGridPos? = null
    private var preHideX = 0f
    private var preHideZ = 0f
    private var preHideFloor = 0
    private var preHideGroundY = 0f

    // Active decoy flare on floor
    private var activeFlareX = 0f
    private var activeFlareZ = 0f
    private var activeFlareFloor = 0
    private var activeFlareY = 0.08f
    private var activeFlareTimer = 0f

    // Level entities (floor-aware!)
    private val items = ArrayList<FloorGridPos>()
    private val documentNodes = HashMap<FloorGridPos, LoreDocument>()
    private var totalDocuments = 0
    private var docsCollectedCount = 0
    private var activeDocumentModal: LoreDocument? = null
    private val medkits = ArrayList<FloorGridPos>()
    private val batteries = ArrayList<FloorGridPos>()
    private var totalItems = 1
    private val lockers = ArrayList<FloorGridPos>()
    private val underTables = ArrayList<FloorGridPos>()
    private val breakers = ArrayList<FloorGridPos>()
    private val doors = LinkedHashMap<FloorGridPos, DoorEntity>()
    private val balloons = ArrayList<FloorGridPos>()
    private val stormDrains = ArrayList<FloorGridPos>()
    private val mannequins = ArrayList<FloorGridPos>()
    private val cctvMonitors = ArrayList<FloorGridPos>()
    private val lampPositions = ArrayList<LampNode>()
    private val particles = ArrayList<AmbientParticle>()
    private val splinters = ArrayList<SplinterParticle>()
    private var exitPos = FloorGridPos(0, 1, 1)
    private val killers = ArrayList<KillerEntity>()
    private val encounterDirector = EncounterDirector()
    private var clueEmitCooldown = 0f

    // Dynamic atmosphere, survival & subtitles
    private var elapsedTime = 0f
    private var survivalScore = 0
    private var survivalWaveTimer = 42f
    private var dreadLevel = 0f
    private var emfGlitchLevel = 0f
    private var nightmareRedFactor = 0f
    private var nightmarePurpleFactor = 0f
    private var blackoutFactor = 0f
    private var blackoutTimer = 0f
    private var jumpscareTimer = 0f
    private var jumpscareDuration = 1.0f
    private var jumpscareKiller: KillerType? = null
    private var statusBanner: String? = null
    private var statusBannerTimer = 0f
    private var subtitleSpeaker: String? = null
    private var subtitleText: String? = null
    private var subtitleTimer = 0f
    private var ambientEventTimer = 14f
    private var killerStepAccum = 0f
    private var escaped = false
    private var endingType = EscapeEndingType.STANDARD_ESCAPE
    private var died = false
    private var wasBeingChased = false
    private var closeCalls = 0
    private var doorsSurvivedCount = 0
    private var hiddenPassAwarded = false
    private var hudPublishAccum = 0f

    // Nightmare Party: Blackwood Coast (3rd-Person, Equipment Wheel, Spectral Mist & Story Triggers)
    private var cameraMode: CameraMode = CameraMode.FIRST_PERSON
    private var equippedTool: EquippedTool = EquippedTool.FLASHLIGHT
    private var flareAmmo: Int = 5
    private var decoyBottles: Int = 3
    private var taserCharges: Int = 3
    private var shotgunAmmo: Int = 2
    private var binocularsActive: Boolean = false
    private var equipmentWheelOpen: Boolean = false
    private var flareFlashAlpha: Float = 0f
    private var taserFlashAlpha: Float = 0f
    private var hitMarkerAlpha: Float = 0f
    private var ambushCooldownTimer: Float = 0f
    private var killsCount: Int = 0
    private var killsTarget: Int = 0
    private var tealMistFactor: Float = 0f
    private var partyTriggered: Boolean = true
    private var beaconActivated: Boolean = false
    private var lastAnnouncedZone: Int = 0

    // Episode-specific horror states (Ep 1 Art exit lock, Ep 3 Storm Drain whisper, Ep 4 CCTV Monitor)
    private var ep1ExitLockedByArt: Boolean = false
    private var ep1StarePromptShown: Boolean = false
    private var hallucinationCooldown: Float = 0f
    private var stormDrainWhisperCooldown: Float = 0f
    private var stormDrainNearby: Boolean = false
    var oneHitJumpscareEnabled: Boolean = true
    @Volatile var drainPullHeld: Boolean = false
    private var drainPullProgress: Float = 0f
    private var drainEyeDangerTimer: Float = 2.6f
    private var drainEyeDangerActive: Boolean = false
    private var drainSafeCooldown: Float = 0f
    private var stitchedCueShown: Boolean = false
    private var adrenalineBoostTimer: Float = 0f

    private fun isOneHitActive(): Boolean {
        return oneHitJumpscareEnabled || difficulty == Difficulty.HARD || difficulty == Difficulty.NIGHTMARE
    }
    private var cctvOpen: Boolean = false
    private var cctvFeedIndex: Int = 0
    private var cctvAnomalyFeedIndex: Int = 2
    private var cctvAnomalyMessage: String = "ANOMALY DETECTED: 2F SURGICAL MANNEQUIN MOVED!"
    private val cctvFeedNames = listOf(
        "CAM 01 • 1F TRIAGE LOBBY",
        "CAM 02 • 1F MORGUE CORRIDOR",
        "CAM 03 • 2F SURGICAL WARD",
        "CAM 04 • NORTH STAIRWELL"
    )

    private data class LampNode(
        val floorIndex: Int,
        val x: Float,
        val y: Float,
        val z: Float,
        val phase: Float,
        val flickerRate: Float
    )

    private class AmbientParticle(
        var x: Float,
        var y: Float,
        var z: Float,
        var speedY: Float,
        var driftX: Float
    )

    private class SplinterParticle(
        var x: Float,
        var y: Float,
        var z: Float,
        var groundY: Float,
        var vx: Float,
        var vy: Float,
        var vz: Float,
        var life: Float
    )

    fun loadLevel(
        levelNumber: Int,
        mode: GameMode = GameMode.STORY,
        diff: Difficulty = Difficulty.NORMAL,
        gender: ProtagonistGender = ProtagonistGender.MALE,
        startImmediately: Boolean = true,
        customRoster: Set<KillerType> = emptySet()
    ) {
        synchronized(lock) {
            level = LevelCatalog.getLevel(levelNumber)
            gameMode = mode
            difficulty = if (mode == GameMode.NIGHTMARE) Difficulty.NIGHTMARE else diff
            protagonistGender = gender
            paused = !startImmediately

            items.clear()
            documentNodes.clear()
            medkits.clear()
            batteries.clear()
            lockers.clear()
            underTables.clear()
            breakers.clear()
            doors.clear()
            balloons.clear()
            stormDrains.clear()
            mannequins.clear()
            cctvMonitors.clear()
            lampPositions.clear()
            killers.clear()
            particles.clear()
            splinters.clear()

            val floors = level.effectiveFloors
            stairConnections = CorridorNavigation.findStairConnections(floors)
            playerFloor = floors.first().floorIndex
            playerGroundY = floors.first().baseY

            val killerSpawns = ArrayList<FloorGridPos>()
            val docPositions = ArrayList<FloorGridPos>()
            for (layer in floors) {
                val rows = layer.gridRows
                val fIdx = layer.floorIndex
                val bY = layer.baseY
                for (gz in rows.indices) {
                    val row = rows[gz]
                    for (gx in row.indices) {
                        val c = row[gx]
                        val wx = (gx + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                        val wz = (gz + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                        val fPos = FloorGridPos(fIdx, gx, gz)
                        when (c) {
                            'P' -> {
                                playerFloor = fIdx
                                playerGroundY = bY
                                playerX = wx
                                playerZ = wz
                                playerYaw = findBestInitialYaw(rows, gx, gz)
                                playerPitch = 0f
                            }
                            'I' -> items.add(fPos)
                            'N' -> docPositions.add(fPos)
                            'M' -> medkits.add(fPos)
                            'C' -> batteries.add(fPos)
                            'H' -> lockers.add(fPos)
                            'U' -> underTables.add(fPos)
                            'G' -> breakers.add(fPos)
                            'D' -> {
                                val spansAlongX = CorridorNavigation.computeDoorSpansAlongX(rows, gx, gz)
                                doors[fPos] = DoorEntity(GridPos(gx, gz), spansAlongX, floorIndex = fIdx, baseY = bY)
                            }
                            'E' -> exitPos = fPos
                            'K' -> killerSpawns.add(fPos)
                            'L' -> lampPositions.add(
                                LampNode(
                                    floorIndex = fIdx,
                                    x = wx,
                                    y = bY + CorridorMeshBuilder.WALL_HEIGHT - 0.35f,
                                    z = wz,
                                    phase = rng.nextFloat() * 100f,
                                    flickerRate = 2.6f + rng.nextFloat() * 4.8f
                                )
                            )
                            'B' -> balloons.add(fPos)
                            'W' -> stormDrains.add(fPos)
                            'Q' -> mannequins.add(fPos)
                            'T' -> cctvMonitors.add(fPos)
                        }
                    }
                }
            }
            totalItems = items.size.coerceAtLeast(1)

            // Pair 'N' document nodes with chapter lore files
            docPositions.forEachIndexed { idx, pos ->
                val doc = level.documents.getOrNull(idx)
                if (doc != null) {
                    documentNodes[pos] = doc
                }
            }
            totalDocuments = documentNodes.size
            docsCollectedCount = 0
            activeDocumentModal = null

            // Spawn Killers (none in FREE_EXPLORE; custom 1..5 roster in CUSTOM_NIGHTMARE!)
            if (gameMode != GameMode.FREE_EXPLORE) {
                val spawnList: List<KillerType> = when (gameMode) {
                    GameMode.CUSTOM_NIGHTMARE -> {
                        val chosen = customRoster.toList().take(5)
                        if (chosen.isNotEmpty()) chosen
                        else listOf(KillerType.SAW_MIME, KillerType.VALAK, KillerType.LEATHERFACE)
                    }
                    else -> level.killers
                }
                spawnList.forEachIndexed { idx, kt ->
                    val sp = killerSpawns.getOrElse(idx) {
                        var candidate = CorridorNavigation.pickRandomWalkableMultiFloor(floors, rng)
                        for (attempt in 0 until 12) {
                            val cx = (candidate.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                            val cz = (candidate.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                            if (candidate.floorIndex != playerFloor || hypot(cx - playerX, cz - playerZ) > 13.5f) break
                            candidate = CorridorNavigation.pickRandomWalkableMultiFloor(floors, rng)
                        }
                        candidate
                    }
                    val kx = (sp.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                    val kz = (sp.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                    val kbY = floorBaseY(sp.floorIndex)
                    val entity = KillerEntity(kt, kx, kz, floorIndex = sp.floorIndex, groundY = kbY)
                    entity.homePatrolPos = sp
                    // Level 9 (Crashed Party): All 10 killers start in CREEPY_IDLE around the estate bonfire!
                    if (level.levelNumber == 9 && gameMode != GameMode.SURVIVAL) {
                        entity.state = KillerAiState.CREEPY_IDLE
                        entity.idleActivityLabel = creepyPartyActivityFor(kt)
                    } else if (level.levelNumber == 11 && gameMode != GameMode.SURVIVAL) {
                        // Level 11 (Final Gauntlet): 5 sequential coastal killer zones
                        val zIdx = gauntletZoneForRow(sp.z)
                        entity.zoneIndex = zIdx
                        entity.state = KillerAiState.CREEPY_IDLE
                        entity.idleActivityLabel = creepyPartyActivityFor(kt)
                    } else if (level.levelNumber == 18 && kt == KillerType.HOLLOW_MASK) {
                        // Master Episode 1: The Pale Shape starts silently observing from the suburban hall/porch
                        entity.state = KillerAiState.OBSERVE
                        entity.observeTimer = 4.5f
                    } else if (level.levelNumber == 28 && kt == KillerType.OLD_MARTHA) {
                        // Chapter 28: Old Martha stands frozen humming beside the dining room key
                        entity.state = KillerAiState.OBSERVE
                        entity.observeTimer = 6.5f
                    }
                    killers.add(entity)
                }
            }
            killsCount = 0
            killsTarget = if (gameMode == GameMode.HORROR_SHOOTER) killers.size else 0
            hitMarkerAlpha = 0f
            ambushCooldownTimer = 0f
            drainPullHeld = false
            drainPullProgress = 0f
            drainEyeDangerTimer = 2.6f
            drainEyeDangerActive = false
            drainSafeCooldown = 0f
            stitchedCueShown = false
            adrenalineBoostTimer = 0f
            encounterDirector.reset()
            clueEmitCooldown = 0f
            ep1StarePromptShown = false
            hallucinationCooldown = 6f

            // Initialize ambient dust motes / falling storm rain particles around player
            repeat(64) {
                particles.add(
                    AmbientParticle(
                        x = playerX + (rng.nextFloat() - 0.5f) * 16f,
                        y = playerGroundY + rng.nextFloat() * 3.8f,
                        z = playerZ + (rng.nextFloat() - 0.5f) * 16f,
                        speedY = if (level.theme.hasRain) -(4.8f + rng.nextFloat() * 2.5f) else -(0.14f + rng.nextFloat() * 0.2f),
                        driftX = (rng.nextFloat() - 0.5f) * 0.45f
                    )
                )
            }

            health = maxHealth
            stamina = 1f
            smoothPeek = 0f
            peekInput = 0f
            holdBreathHeld = false
            breathLevel = 1f
            breathGaspCooldown = 0f
            isCrouching = false
            eyeHeight = 1.58f
            verticalY = 0f
            verticalVel = 0f
            isGrounded = true
            quickTurnRemaining = 0f
            flashlightOn = true
            nightVisionOn = false
            battery = 1f
            strobeCooldown = 0f
            strobeFlashAlpha = 0f
            hurtFlashAlpha = 0f
            thunderFlashAlpha = 0f
            shakeTimer = 0f
            invulnTimer = 0f
            medkitsHeld = difficulty.startMedkits
            flaresHeld = difficulty.startFlares
            barricadePlanks = difficulty.startPlanks
            barricadeCooldown = 0f
            handTurnSway = 0f
            smoothFovSurge = 0f
            activeFlareTimer = 0f
            isHiding = false
            hideSpotType = HideSpotType.NONE
            hidingCellPos = null
            elapsedTime = 0f
            survivalScore = 0
            survivalWaveTimer = 42f
            dreadLevel = 0f
            emfGlitchLevel = 0f
            nightmareRedFactor = 0f
            nightmarePurpleFactor = 0f
            tealMistFactor = if (level.theme == CorridorTheme.FOGGY_LIGHTHOUSE) 0.42f else 0f
            blackoutFactor = 0f
            blackoutTimer = 0f
            jumpscareTimer = 0f
            jumpscareDuration = 1.0f
            jumpscareKiller = null
            subtitleSpeaker = null
            subtitleText = null
            subtitleTimer = 0f
            ambientEventTimer = 11f + rng.nextFloat() * 8f
            escaped = false
            endingType = EscapeEndingType.STANDARD_ESCAPE
            died = false
            wasBeingChased = false
            closeCalls = 0
            doorsSurvivedCount = 0
            hiddenPassAwarded = false
            moveForwardInput = 0f
            moveRightInput = 0f
            sprintHeld = false

            ep1ExitLockedByArt = false
            stormDrainWhisperCooldown = 0f
            stormDrainNearby = false
            cctvOpen = false
            cctvFeedIndex = 0
            cctvAnomalyFeedIndex = 2
            cctvAnomalyMessage = "ANOMALY DETECTED: 2F SURGICAL MANNEQUIN MOVED!"

            // Default to gritty 1st-Person VHS Bodycam (keep 1-tap toggle to 3rd-Person over-the-shoulder!)
            cameraMode = CameraMode.FIRST_PERSON
            equippedTool = EquippedTool.FLASHLIGHT
            flareAmmo = when (difficulty) {
                Difficulty.EASY -> 6
                Difficulty.NORMAL -> 5
                Difficulty.HARD -> 4
                Difficulty.NIGHTMARE -> 3
            }
            taserCharges = when (difficulty) {
                Difficulty.EASY -> 4
                Difficulty.NORMAL -> 3
                Difficulty.HARD -> 2
                Difficulty.NIGHTMARE -> 2
            }
            shotgunAmmo = when {
                gameMode == GameMode.HORROR_SHOOTER -> 18
                difficulty == Difficulty.EASY -> 3
                difficulty == Difficulty.NORMAL -> 2
                difficulty == Difficulty.HARD -> 2
                else -> 1
            }
            if (gameMode == GameMode.HORROR_SHOOTER) {
                flareAmmo = 16
                taserCharges = 8
                equippedTool = EquippedTool.SHOTGUN_SALT
            } else if (level.levelNumber == 29) {
                shotgunAmmo = 12
                flareAmmo = 8
                taserCharges = 4
                equippedTool = EquippedTool.SHOTGUN_SALT
            }
            decoyBottles = 3
            binocularsActive = false
            equipmentWheelOpen = false
            flareFlashAlpha = 0f
            taserFlashAlpha = 0f
            partyTriggered = !(level.levelNumber == 9 && gameMode != GameMode.FREE_EXPLORE && gameMode != GameMode.SURVIVAL)
            beaconActivated = false
            lastAnnouncedZone = 0

            val introMsg = when {
                gameMode == GameMode.HORROR_SHOOTER -> if (isOneHitActive()) {
                    "HORROR SHOOTER • $killsTarget KILLERS — SHOOT FIRST! 1 CATCH = GAME OVER!"
                } else {
                    "HORROR SHOOTER • $killsTarget KILLERS — 2-HIT GRACE ACTIVE"
                }
                level.levelNumber == 29 -> "BLACKWOOD GRAVEYARD • ARMED! WATCH THE FOG!"
                level.levelNumber == 28 -> "OLD MARTHA'S HOUSE • GRAB 4 CELLAR KEYS — WATCH THE STROBE HALL!"
                level.levelNumber in 18..27 -> "${level.title} • FIND $totalItems ${level.objectiveItemName}S!"
                level.levelNumber == 13 -> "EPISODE 1 • HALLOWEEN COSTUME SHOP • SILENT HARLEQUIN STALKS THESE AISLES!"
                level.levelNumber == 14 -> "EPISODE 2 • FROSTBITE MOTEL • WATCH DOOR CRACKS FOR CRIMSON KRINGLE!"
                level.levelNumber == 15 -> "EPISODE 3 • BLACKWOOD RAINSTORM • RECOVER 4 PAPER BOATS — AVOID STORM DRAINS!"
                level.levelNumber == 16 -> "EPISODE 4 • NIGHT SHIFT HOSPITAL • USE 1F CCTV CONSOLE & SURVIVE 2F WARDS!"
                level.levelNumber == 17 -> "EPISODE 5 • USA CROSSOVER • HARLEQUIN, KRINGLE & JESTER HUNT TOGETHER!"
                level.levelNumber == 12 -> "EXPLORE B1 CELLAR, 1F PARLOR & 2F ATTIC • BEWARE STAIRWELL AMBUSHES!"
                level.levelNumber == 9 -> "CREEPY ESTATE PARTY AHEAD — STAY QUIET OR TRIGGER ALL KILLERS!"
                level.levelNumber == 10 -> "USE BINOCULARS TO SCOUT THE LIGHTHOUSE • ACTIVATE THE BEACON!"
                level.levelNumber == 11 -> "SURVIVE ALL 5 ZONES TO REACH THE EXTRACTION SPEEDBOAT!"
                gameMode == GameMode.FREE_EXPLORE -> "FREE EXPLORE • SEARCH BLACKWOOD & COLLECT LORE"
                gameMode == GameMode.SURVIVAL -> "SURVIVAL NIGHT • KILLERS ROTATE AS YOU COLLECT KEYS!"
                gameMode == GameMode.CUSTOM_NIGHTMARE -> "CUSTOM NIGHTMARE • ${killers.size} KILLERS HUNTING — FIND $totalItems ${level.objectiveItemName}S!"
                gameMode == GameMode.NIGHTMARE -> "NIGHTMARE MODE • PEEK CORNERS, LOCK DOORS & HOLD BREATH!"
                else -> "FIND $totalItems ${level.objectiveItemName}S • ${level.locationBanner}"
            }
            when (level.levelNumber) {
                18 -> {
                    subtitleSpeaker = "Survivor"
                    subtitleText = "Lampkin Lane is dead silent... wait, who is standing down by the front porch?"
                    subtitleTimer = 4.6f
                }
                19 -> {
                    subtitleSpeaker = "Survivor"
                    subtitleText = "Lightning cut the camp floodlights. Keep the cabin doors locked behind you!"
                    subtitleTimer = 4.6f
                }
                20 -> {
                    subtitleSpeaker = "Cinder Claw"
                    subtitleText = "*SCRAPE...* Don't fall asleep down in the boiler hall, kid..."
                    subtitleTimer = 4.6f
                }
                21 -> {
                    subtitleSpeaker = "Survivor"
                    subtitleText = "Check under the beds and shelves—something small just bolted across the room!"
                    subtitleTimer = 4.6f
                }
                22 -> {
                    subtitleSpeaker = "Survivor"
                    subtitleText = "Chainsaw exhaust is pouring under the motel doors! Keep the side corridors open!"
                    subtitleTimer = 4.6f
                }
                23 -> {
                    subtitleSpeaker = "Dispatch"
                    subtitleText = "Sanctuary CCTV is live on 1F. Watch for static surges whenever the Veiled Sister materializes."
                    subtitleTimer = 4.6f
                }
                24 -> {
                    subtitleSpeaker = "Gutter Jester"
                    subtitleText = "Down here in the storm drains, everything floats... even your paper boats!"
                    subtitleTimer = 4.6f
                }
                25 -> {
                    subtitleSpeaker = "Caller Shroud"
                    subtitleText = "*RING...* Let's see how long you stay hidden inside that bedroom closet."
                    subtitleTimer = 4.6f
                }
                26 -> {
                    subtitleSpeaker = "Survivor"
                    subtitleText = "The Silent Harlequin is somewhere inside the carnival funhouse... watch every staircase angle!"
                    subtitleTimer = 4.6f
                }
                27 -> {
                    subtitleSpeaker = "Survivor"
                    subtitleText = "B1 Facility and 1F Mansion are crawling with all five killers—grab the Containment Keys!"
                    subtitleTimer = 4.8f
                }
                12 -> {
                    subtitleSpeaker = "Survivor"
                    subtitleText = "Steps creaking upstairs and down in the cellar... Silent Harlequin is inside this house."
                    subtitleTimer = 4.6f
                }
                13 -> {
                    subtitleSpeaker = "Survivor"
                    subtitleText = "Why is that clown standing motionless behind the Halloween costume aisle...?"
                    subtitleTimer = 4.6f
                }
                14 -> {
                    subtitleSpeaker = "Survivor"
                    subtitleText = "Someone in a soaked crimson coat is peeking through the motel door cracks..."
                    subtitleTimer = 4.6f
                }
                15 -> {
                    subtitleSpeaker = "Gutter Jester"
                    subtitleText = "Down here in the storm drain... want your paper boat back?"
                    subtitleTimer = 4.6f
                }
                16 -> {
                    subtitleSpeaker = "Dispatch"
                    subtitleText = "Security CCTV on 1F is live. Watch the 2F surgical mannequins—they move in the red strobe."
                    subtitleTimer = 4.6f
                }
                17 -> {
                    subtitleSpeaker = "Survivor"
                    subtitleText = "Motel Wing, Subway Tunnel, Midnight Mall... all three killers are in this sector!"
                    subtitleTimer = 4.6f
                }
                9 -> {
                    subtitleSpeaker = "Survivor"
                    subtitleText = "Wait... that music from the courtyard... those aren't party guests."
                    subtitleTimer = 4.6f
                }
                10 -> {
                    subtitleSpeaker = "Unknown"
                    subtitleText = "Follow the teal light up the lighthouse... if you dare."
                    subtitleTimer = 4.6f
                }
                11 -> {
                    subtitleSpeaker = "Survivor"
                    subtitleText = "There's the glowing city skyline across the bay! I just need to reach Pier 4!"
                    subtitleTimer = 4.6f
                }
            }
            showBanner(introMsg, 4.5f)
            publishHudLocked()
        }
    }

    private fun creepyPartyActivityFor(kt: KillerType): String = when (kt) {
        KillerType.SAW_MIME -> "Silent Harlequin is silently juggling a rusted hacksaw"
        KillerType.RED_CLOWN -> "Gutter Jester floats red balloons by the bonfire"
        KillerType.FURNACE_CLAW -> "Cinder Claw scrapes razor sparks across the railings"
        KillerType.HOLLOW_MASK -> "The Pale Shape stands motionless on the porch"
        KillerType.STITCHED_DOLL -> "Stitched Poppet giggles beside a toppled ice cooler"
        KillerType.THE_SHROUD -> "Caller Shroud dials a ringing burner phone"
        KillerType.LEATHERFACE -> "Butcher Saw idles his gas chainsaw in the yard"
        KillerType.VALAK -> "Veiled Sister hovers silently inside the coastal mist"
        KillerType.JASON_VOORHEES -> "Lake Reaper sharpens his machete near the floodlights"
        KillerType.ANNABELLE -> "Porcelain Watcher rocks slowly on a porch chair"
        KillerType.SANTA_MIME -> "Crimson Kringle polishes a snowy chainsaw by the porch"
        KillerType.OLD_MARTHA -> "Old Martha hums softly facing the corner with a fireplace poker"
    }

    private fun gauntletZoneForRow(gz: Int): Int = when {
        gz <= 3 -> 1
        gz <= 6 -> 2
        gz <= 8 -> 3
        gz <= 11 -> 4
        else -> 5
    }

    fun toggleCameraMode() {
        synchronized(lock) {
            if (paused || died || escaped || activeDocumentModal != null) return
            cameraMode = if (cameraMode == CameraMode.THIRD_PERSON) {
                CameraMode.FIRST_PERSON
            } else {
                binocularsActive = false
                CameraMode.THIRD_PERSON
            }
            emitLocalSound(GameSoundEvent.UI_CLICK)
            showBanner(
                if (cameraMode == CameraMode.THIRD_PERSON) "CAMERA: 3RD-PERSON OVER-THE-SHOULDER"
                else "CAMERA: 1ST-PERSON BODYCAM",
                1.8f
            )
            publishHudLocked()
        }
    }

    fun toggleEquipmentWheel(forceState: Boolean? = null) {
        synchronized(lock) {
            if (died || escaped || activeDocumentModal != null) return
            val nextOpen = forceState ?: !equipmentWheelOpen
            if (nextOpen == equipmentWheelOpen) return
            equipmentWheelOpen = nextOpen
            if (equipmentWheelOpen) {
                moveForwardInput = 0f
                moveRightInput = 0f
                sprintHeld = false
                emitLocalSound(GameSoundEvent.UI_CLICK)
            }
            publishHudLocked()
        }
    }

    fun toggleCctv(forceState: Boolean? = null) {
        synchronized(lock) {
            if (died || escaped || activeDocumentModal != null) return
            val nextOpen = forceState ?: !cctvOpen
            if (nextOpen && cctvMonitors.isNotEmpty() && findNearestInList(cctvMonitors, 2.55f) == null) {
                showBanner("STAND BY THE 1F SECURITY CCTV CONSOLE!", 1.8f)
                return
            }
            cctvOpen = nextOpen
            if (cctvOpen) {
                moveForwardInput = 0f
                moveRightInput = 0f
                sprintHeld = false
                refreshCctvAnomalyLocked()
                emitLocalSound(GameSoundEvent.KILLER_CUE_STATIC)
            } else {
                emitLocalSound(GameSoundEvent.UI_CLICK)
            }
            publishHudLocked()
        }
    }

    fun cycleCctvFeed(delta: Int = 1) {
        synchronized(lock) {
            if (!cctvOpen || cctvFeedNames.isEmpty()) return
            cctvFeedIndex = ((cctvFeedIndex + delta) % cctvFeedNames.size + cctvFeedNames.size) % cctvFeedNames.size
            emitLocalSound(GameSoundEvent.UI_CLICK)
            if (rng.nextFloat() < 0.45f) {
                refreshCctvAnomalyLocked()
            }
            if (cctvFeedIndex == cctvAnomalyFeedIndex) {
                emitLocalSound(GameSoundEvent.KILLER_CUE_STATIC)
            }
            publishHudLocked()
        }
    }

    private fun refreshCctvAnomalyLocked() {
        val activeHunter = killers.minByOrNull { hypot(it.x - playerX, it.z - playerZ) }
        cctvAnomalyFeedIndex = rng.nextInt(cctvFeedNames.size)
        cctvAnomalyMessage = when {
            cctvAnomalyFeedIndex == 2 -> "⚠ ANOMALY: SURGICAL MANNEQUIN MOVED ON 2F!"
            activeHunter?.type == KillerType.VALAK -> "⚠ SIGNAL CORRUPTION: VEILED SISTER SPOTTED UNDER STROBE!"
            activeHunter?.type == KillerType.HOLLOW_MASK -> "⚠ MOTION ALERT: SHAPE STANDING BY DOORFRAME!"
            else -> "⚠ ANOMALY DETECTED IN THIS WING — PROCEED WITH CAUTION"
        }
    }

    fun selectTool(tool: EquippedTool) {
        synchronized(lock) {
            if (died || escaped || activeDocumentModal != null) return
            equippedTool = tool
            equipmentWheelOpen = false
            emitLocalSound(GameSoundEvent.UI_CLICK)
            when (tool) {
                EquippedTool.BINOCULARS -> {
                    binocularsActive = true
                    emitLocalSound(GameSoundEvent.BINOCULARS_CLICK)
                    showBanner("BINOCULARS ZOOM 2.5x • SCANNING KILLERS", 2.0f)
                }
                EquippedTool.MEDKIT -> {
                    binocularsActive = false
                    useMedkit()
                    return
                }
                else -> {
                    binocularsActive = false
                    showBanner("EQUIPPED: ${tool.displayName}", 1.8f)
                }
            }
            publishHudLocked()
        }
    }

    fun useActiveTool() {
        synchronized(lock) {
            if (paused || died || escaped || activeDocumentModal != null) return
            when (equippedTool) {
                EquippedTool.FLASHLIGHT -> toggleFlashlight()
                EquippedTool.FLARE_REVOLVER -> fireFlareRevolverLocked()
                EquippedTool.BINOCULARS -> {
                    binocularsActive = !binocularsActive
                    emitLocalSound(GameSoundEvent.BINOCULARS_CLICK)
                    showBanner(if (binocularsActive) "BINOCULARS 2.5x ACTIVE" else "BINOCULARS LOWERED", 1.5f)
                    publishHudLocked()
                }
                EquippedTool.MEDKIT -> useMedkit()
                EquippedTool.DECOY_BOTTLE -> throwNoiseBottleLocked()
                EquippedTool.TASER -> fireTaserLocked()
                EquippedTool.SHOTGUN_SALT -> fireShotgunLocked()
            }
        }
    }

    fun fireFlareRevolver() {
        synchronized(lock) {
            if (paused || died || escaped || activeDocumentModal != null) return
            fireFlareRevolverLocked()
        }
    }

    /** Dedicated 1-tap gun trigger for Horror Shooter mode & active weapon combat! */
    fun fireActiveGun() {
        synchronized(lock) {
            if (paused || died || escaped || activeDocumentModal != null) return
            when {
                equippedTool == EquippedTool.SHOTGUN_SALT && shotgunAmmo > 0 -> fireShotgunLocked()
                equippedTool == EquippedTool.FLARE_REVOLVER && flareAmmo > 0 -> fireFlareRevolverLocked()
                equippedTool == EquippedTool.TASER && taserCharges > 0 -> fireTaserLocked()
                shotgunAmmo > 0 -> {
                    equippedTool = EquippedTool.SHOTGUN_SALT
                    fireShotgunLocked()
                }
                flareAmmo > 0 -> {
                    equippedTool = EquippedTool.FLARE_REVOLVER
                    fireFlareRevolverLocked()
                }
                taserCharges > 0 -> {
                    equippedTool = EquippedTool.TASER
                    fireTaserLocked()
                }
                else -> {
                    emitLocalSound(GameSoundEvent.FLASHLIGHT_CLICK)
                    showBanner("OUT OF AMMO! GRAB SUPPLIES OR RUN!", 1.6f)
                    publishHudLocked()
                }
            }
        }
    }

    private fun applyShooterDamageLocked(target: KillerEntity, damage: Int): Boolean {
        if (gameMode != GameMode.HORROR_SHOOTER) return false
        target.hp -= damage
        hitMarkerAlpha = 1.0f
        if (target.hp <= 0) {
            target.defeated = true
            killsCount += 1
            survivalScore += 300
            shotgunAmmo = (shotgunAmmo + 2).coerceAtMost(24)
            flareAmmo = (flareAmmo + 2).coerceAtMost(20)
            showBanner("☠ ${target.type.displayName} ELIMINATED! ($killsCount/$killsTarget) +2 AMMO", 2.8f)
            if (killsTarget > 0 && killsCount >= killsTarget) {
                items.clear()
                escaped = true
                endingType = EscapeEndingType.SECRET_TRUTH_ENDING
                emitLocalSound(GameSoundEvent.EXIT_UNLOCKED)
                showBanner("ALL NIGHTMARES ELIMINATED! YOU SURVIVED!", 4.0f)
            }
            return true
        }
        return false
    }

    private fun fireFlareRevolverLocked() {
        if (isHiding) {
            showBanner("LEAVE HIDING SPOT TO FIRE FLARE REVOLVER!", 1.5f)
            return
        }
        if (flareAmmo <= 0) {
            showBanner("FLARE REVOLVER EMPTY! (0 ROUNDS)", 1.6f)
            emitLocalSound(GameSoundEvent.FLASHLIGHT_CLICK)
            return
        }
        flareAmmo -= 1
        flareFlashAlpha = 1.0f
        shakeTimer = shakeTimer.coerceAtLeast(0.32f)
        handInteractPulse = 1.0f
        emitLocalSound(GameSoundEvent.FLARE_GUN_SHOT)
        if (!partyTriggered) triggerCrashedPartyLocked()

        val dirX = sin(playerYaw)
        val dirZ = cos(playerYaw)
        var stunnedName: String? = null
        val floors = activeFloors()
        for (k in killers) {
            val dx = k.x - playerX
            val dz = k.z - playerZ
            val dy = kotlin.math.abs(k.groundY - playerGroundY)
            val dist = hypot(dx, dz)
            if (dist < 14.5f && dy < 1.65f &&
                CorridorNavigation.hasLineOfSightMultiFloor(floors, stairConnections, doors, playerFloor, playerX, playerZ, k.floorIndex, k.x, k.z)
            ) {
                val dot = (dx * dirX + dz * dirZ) / dist.coerceAtLeast(0.01f)
                if (dot > 0.65f) {
                    k.state = KillerAiState.STUNNED
                    k.stunTimer = 4.6f
                    k.siegeDoorPos = null
                    k.siegeDoorFloorPos = null
                    stunnedName = k.type.displayName
                    applyShooterDamageLocked(k, 45)
                }
            }
        }
        killers.removeAll { it.defeated }
        if (stunnedName != null && !escaped) {
            val suffix = if (gameMode == GameMode.HORROR_SHOOTER) " ($killsCount/$killsTarget KILLS)" else " STUNNED (4.5s)!"
            showBanner("DIRECT FLARE HIT! $stunnedName$suffix", 2.5f)
            subtitleSpeaker = "Survivor"
            subtitleText = "Got 'em with the stun flare! Run!"
            subtitleTimer = 2.4f
        } else {
            showBanner("FLARE BOLT FIRED! ($flareAmmo ROUNDS LEFT)", 1.8f)
        }
        publishHudLocked()
    }

    private fun fireTaserLocked() {
        if (isHiding) {
            showBanner("LEAVE HIDING SPOT TO USE STUN TASER!", 1.5f)
            return
        }
        if (taserCharges <= 0) {
            showBanner("STUN TASER DEPLETED! (0 CHARGES)", 1.6f)
            emitLocalSound(GameSoundEvent.FLASHLIGHT_CLICK)
            return
        }
        taserCharges -= 1
        taserFlashAlpha = 0.95f
        shakeTimer = shakeTimer.coerceAtLeast(0.18f)
        handInteractPulse = 0.95f
        emitLocalSound(GameSoundEvent.TASER_ZAP)

        val dirX = sin(playerYaw)
        val dirZ = cos(playerYaw)
        var stunnedName: String? = null
        val floors = activeFloors()
        for (k in killers) {
            val dx = k.x - playerX
            val dz = k.z - playerZ
            val dy = kotlin.math.abs(k.groundY - playerGroundY)
            val dist = hypot(dx, dz)
            if (dist < 6.8f && dy < 1.55f &&
                CorridorNavigation.hasLineOfSightMultiFloor(floors, stairConnections, doors, playerFloor, playerX, playerZ, k.floorIndex, k.x, k.z)
            ) {
                val dot = (dx * dirX + dz * dirZ) / dist.coerceAtLeast(0.01f)
                if (dot > 0.62f) {
                    k.state = KillerAiState.STUNNED
                    k.stunTimer = 3.2f
                    k.siegeDoorPos = null
                    k.siegeDoorFloorPos = null
                    stunnedName = k.type.displayName
                    applyShooterDamageLocked(k, 35)
                }
            }
        }
        killers.removeAll { it.defeated }
        if (stunnedName != null && !escaped) {
            showBanner("⚡ TASER LOCK! $stunnedName STUNNED (3.2s) — QUIET ESCAPE!", 2.4f)
            subtitleSpeaker = "Survivor"
            subtitleText = "Taser connected! Keep moving quietly!"
            subtitleTimer = 2.0f
        } else {
            showBanner("⚡ TASER ARC MISSED! ($taserCharges CHARGES LEFT)", 1.7f)
        }
        publishHudLocked()
    }

    private fun fireShotgunLocked() {
        if (isHiding) {
            showBanner("LEAVE HIDING SPOT TO FIRE SHOTGUN!", 1.5f)
            return
        }
        if (shotgunAmmo <= 0) {
            showBanner("12-GAUGE EMPTY! (0 SHELLS LEFT)", 1.6f)
            emitLocalSound(GameSoundEvent.FLASHLIGHT_CLICK)
            return
        }
        shotgunAmmo -= 1
        flareFlashAlpha = 1.0f
        shakeTimer = shakeTimer.coerceAtLeast(0.42f)
        handInteractPulse = 1.0f
        emitLocalSound(GameSoundEvent.SHOTGUN_BLAST)
        if (!partyTriggered) triggerCrashedPartyLocked()

        val dirX = sin(playerYaw)
        val dirZ = cos(playerYaw)
        val floors = activeFloors()
        val shotCell = worldToGrid(playerX, playerZ)
        val shotFloorCell = FloorGridPos(playerFloor, shotCell.x, shotCell.z)
        var stunnedCount = 0
        var lastStunnedName = ""

        for (k in killers) {
            val dx = k.x - playerX
            val dz = k.z - playerZ
            val dy = kotlin.math.abs(k.groundY - playerGroundY)
            val dist = hypot(dx, dz)
            val inCone = dist < 9.5f && dy < 1.75f &&
                ((dx * dirX + dz * dirZ) / dist.coerceAtLeast(0.01f)) > 0.54f &&
                CorridorNavigation.hasLineOfSightMultiFloor(floors, stairConnections, doors, playerFloor, playerX, playerZ, k.floorIndex, k.x, k.z)
            if (inCone) {
                // Knockback safely if target tile is walkable
                val pushDist = 2.2f
                val nx = k.x + (dx / dist.coerceAtLeast(0.01f)) * pushDist
                val nz = k.z + (dz / dist.coerceAtLeast(0.01f)) * pushDist
                val nGrid = worldToGrid(nx, nz)
                if (CorridorNavigation.isWalkable(floorGrid(k.floorIndex), nGrid.x, nGrid.z)) {
                    k.x = nx
                    k.z = nz
                }
                k.state = KillerAiState.STUNNED
                k.stunTimer = 4.2f
                k.siegeDoorPos = null
                k.siegeDoorFloorPos = null
                stunnedCount += 1
                lastStunnedName = k.type.displayName
                hitMarkerAlpha = 1.0f
                applyShooterDamageLocked(k, 60)
            } else if (k.state != KillerAiState.STUNNED && k.state != KillerAiState.CREEPY_IDLE &&
                dist < 22f && kotlin.math.abs(k.groundY - playerGroundY) < 5.0f
            ) {
                // Horror tradeoff: loud 12-gauge shotgun boom draws nearby killers to your last shot!
                k.state = KillerAiState.INVESTIGATE_SOUND
                k.lastKnownPlayerGrid = shotCell
                k.lastKnownPlayerFloorGrid = shotFloorCell
                k.stateTimer = 9.0f
                k.siegeDoorPos = null
                k.siegeDoorFloorPos = null
            }
        }
        killers.removeAll { it.defeated }
        if (stunnedCount > 0 && !escaped) {
            val tag = if (gameMode == GameMode.HORROR_SHOOTER) "HIT ($killsCount/$killsTarget KILLS)" else "BLASTED BACK (4.2s) • GUNSHOT ECHOED!"
            showBanner("BOOM! $lastStunnedName $tag", 2.8f)
            subtitleSpeaker = "Survivor"
            subtitleText = "Rock salt knocked it back! That boom drew attention — RUN!"
            subtitleTimer = 2.6f
        } else {
            showBanner("12-GAUGE FIRED! ($shotgunAmmo SHELLS) • NEARBY HUNTERS ALERTED!", 2.2f)
        }
        publishHudLocked()
    }

    fun throwNoiseBottle() {
        synchronized(lock) {
            if (paused || died || escaped || activeDocumentModal != null) return
            throwNoiseBottleLocked()
        }
    }

    private fun throwNoiseBottleLocked() {
        if (isHiding) return
        if (decoyBottles <= 0) {
            showBanner("NO DECOY BOTTLES LEFT!", 1.5f)
            return
        }
        decoyBottles -= 1
        handInteractPulse = 0.95f
        val dirX = sin(playerYaw)
        val dirZ = cos(playerYaw)
        var bx = playerX
        var bz = playerZ
        val activeGrid = floorGrid(playerFloor)
        for (step in 1..8) {
            val tx = playerX + dirX * (step * 0.55f)
            val tz = playerZ + dirZ * (step * 0.55f)
            val gx = (tx / CorridorMeshBuilder.CELL_SIZE).toInt()
            val gz = (tz / CorridorMeshBuilder.CELL_SIZE).toInt()
            val door = doors[FloorGridPos(playerFloor, gx, gz)]
            if (CorridorNavigation.isWalkable(activeGrid, gx, gz) && (door == null || !door.isSolidNow)) {
                bx = tx; bz = tz
            } else break
        }
        emitSpatialSound(GameSoundEvent.BOTTLE_SHATTER, bx, bz)
        showBanner("GLASS BOTTLE SHATTERED — LURING KILLERS! ($decoyBottles LEFT)", 2.4f)
        val bottleCell = worldToGrid(bx, bz)
        val bottleFloorCell = FloorGridPos(playerFloor, bottleCell.x, bottleCell.z)
        encounterDirector.recordClue(bottleFloorCell, "SHATTERED BOTTLE")
        for (k in killers) {
            if (k.state != KillerAiState.STUNNED && k.state != KillerAiState.CREEPY_IDLE &&
                hypot(k.x - bx, k.z - bz) < 16f && kotlin.math.abs(k.groundY - playerGroundY) < 4.5f
            ) {
                k.state = KillerAiState.INVESTIGATE_SOUND
                k.lastKnownPlayerGrid = bottleCell
                k.lastKnownPlayerFloorGrid = bottleFloorCell
                k.stateTimer = 8.0f
                k.siegeDoorPos = null
                k.siegeDoorFloorPos = null
            }
        }
        publishHudLocked()
    }

    private fun triggerCrashedPartyLocked() {
        if (partyTriggered) return
        partyTriggered = true
        emitLocalSound(GameSoundEvent.PARTY_ALERT_STING)
        shakeTimer = shakeTimer.coerceAtLeast(0.45f)
        subtitleSpeaker = "Unknown"
        subtitleText = "Cut the music... WE HAVE A GUEST."
        subtitleTimer = 4.2f
        showBanner("PARTY MUSIC CUT DEAD! ALL 10 KILLERS SPOTTED YOU!", 3.6f)
        val pCell = worldToGrid(playerX, playerZ)
        val pFloorCell = FloorGridPos(playerFloor, pCell.x, pCell.z)
        val primaryHunters = setOf(
            KillerType.SAW_MIME,
            KillerType.STITCHED_DOLL,
            KillerType.THE_SHROUD,
            KillerType.HOLLOW_MASK
        )
        for (k in killers) {
            if (k.state == KillerAiState.CREEPY_IDLE) {
                k.state = KillerAiState.SUSPICIOUS
                k.suspiciousTimer = if (k.type in primaryHunters) 0.85f else 1.45f
                k.lastKnownPlayerGrid = pCell
                k.lastKnownPlayerFloorGrid = pFloorCell
                k.headTwitch = 1.25f
            }
        }
    }

    fun clearMovementInputs() {
        synchronized(lock) {
            moveForwardInput = 0f
            moveRightInput = 0f
            sprintHeld = false
            peekInput = 0f
            holdBreathHeld = false
            quickTurnRemaining = 0f
        }
    }

    fun setPaused(isPaused: Boolean) {
        synchronized(lock) {
            paused = isPaused
            if (isPaused) {
                moveForwardInput = 0f
                moveRightInput = 0f
                sprintHeld = false
                peekInput = 0f
                holdBreathHeld = false
                quickTurnRemaining = 0f
            }
        }
    }

    fun dismissDocumentModal() {
        synchronized(lock) {
            activeDocumentModal = null
            paused = false
            publishHudLocked()
        }
    }

    fun addLookDelta(dxPixels: Float, dyPixels: Float) {
        synchronized(lock) {
            if (paused || died || escaped || activeDocumentModal != null) return
            val scale = 0.0040f * lookSensitivity
            if (isHiding) {
                playerYaw -= dxPixels * scale * 0.45f
                playerPitch = (playerPitch - dyPixels * scale * 0.35f).coerceIn(-0.28f, 0.28f)
            } else {
                playerYaw -= dxPixels * scale
                playerPitch = (playerPitch - dyPixels * scale).coerceIn(-0.62f, 0.58f)
                handTurnSway = (handTurnSway - dxPixels * 0.0045f).coerceIn(-1f, 1f)
            }
        }
    }

    fun triggerQuickTurn180() {
        synchronized(lock) {
            if (paused || died || escaped || isHiding || activeDocumentModal != null) return
            quickTurnRemaining += PI.toFloat()
            // Video-style sudden hallway ambush scare when turning around quickly
            if (ambushCooldownTimer <= 0f && gameMode != GameMode.FREE_EXPLORE && killers.isNotEmpty()) {
                val nearest = killers.firstOrNull { it.floorIndex == playerFloor && it.state != KillerAiState.STUNNED }
                if (nearest != null) {
                    val dist = hypot(nearest.x - playerX, nearest.z - playerZ)
                    if (dist > 4.2f && dist < 18f) {
                        ambushCooldownTimer = 11.0f
                        strobeFlashAlpha = strobeFlashAlpha.coerceAtLeast(0.45f)
                        nightmarePurpleFactor = nightmarePurpleFactor.coerceAtLeast(0.68f)
                        emitKillerSignatureCue(nearest.type, nearest.x, nearest.z)
                        emitLocalSound(GameSoundEvent.CHASE_STINGER)
                        nearest.state = KillerAiState.STALK
                        nearest.stateTimer = 4.0f
                        showBanner("⚠ ${nearest.type.displayName} IS RIGHT BEHIND YOU!", 2.0f)
                    }
                }
            }
        }
    }

    fun triggerJump() {
        synchronized(lock) {
            if (paused || died || escaped || isHiding || activeDocumentModal != null) return
            if (isGrounded && stamina > 0.08f) {
                isCrouching = false
                isGrounded = false
                verticalVel = 5.15f
                stamina = (stamina - 0.12f).coerceAtLeast(0f)
                handInteractPulse = 0.6f
                publishHudLocked()
            }
        }
    }

    fun toggleCrouch() {
        synchronized(lock) {
            if (paused || died || escaped || isHiding || activeDocumentModal != null) return
            isCrouching = !isCrouching
            if (isCrouching) showBanner("CROUCHING • QUIET FOOTSTEPS", 1.4f)
            publishHudLocked()
        }
    }

    fun toggleFlashlight() {
        synchronized(lock) {
            if (paused || died || escaped || activeDocumentModal != null) return
            if (!flashlightOn && battery <= 0.04f) {
                showBanner("BATTERY RECHARGING...", 1.5f)
                return
            }
            flashlightOn = !flashlightOn
            handInteractPulse = 0.5f
            emitLocalSound(GameSoundEvent.FLASHLIGHT_CLICK)
            publishHudLocked()
        }
    }

    fun toggleNightVision() {
        synchronized(lock) {
            if (paused || died || escaped || activeDocumentModal != null) return
            if (!nightVisionOn && battery <= 0.06f) {
                showBanner("LOW BATTERY FOR NIGHT VISION", 1.5f)
                return
            }
            nightVisionOn = !nightVisionOn
            emitLocalSound(GameSoundEvent.FLASHLIGHT_CLICK)
            showBanner(if (nightVisionOn) "CAMCORDER NIGHT VISION ON" else "NIGHT VISION OFF", 1.5f)
            publishHudLocked()
        }
    }

    fun useMedkit() {
        synchronized(lock) {
            if (paused || died || escaped || activeDocumentModal != null) return
            if (medkitsHeld <= 0) {
                showBanner("NO MEDKITS LEFT", 1.4f)
                return
            }
            if (health >= maxHealth) {
                showBanner("HEALTH ALREADY FULL", 1.4f)
                return
            }
            medkitsHeld -= 1
            health = (health + 1).coerceAtMost(maxHealth)
            handInteractPulse = 1f
            emitLocalSound(GameSoundEvent.MEDKIT_HEAL)
            showBanner("BANDAGED WOUNDS ($health/$maxHealth HP)", 2.0f)
            publishHudLocked()
        }
    }

    fun throwDecoyFlare() {
        synchronized(lock) {
            if (paused || died || escaped || isHiding || activeDocumentModal != null) return
            if (flaresHeld <= 0) {
                showBanner("NO DECOY FLARES LEFT", 1.5f)
                return
            }
            flaresHeld -= 1
            handInteractPulse = 1f
            val dirX = sin(playerYaw)
            val dirZ = cos(playerYaw)
            var fx = playerX
            var fz = playerZ
            val activeGrid = floorGrid(playerFloor)
            for (step in 1..6) {
                val tx = playerX + dirX * (step * 0.45f)
                val tz = playerZ + dirZ * (step * 0.45f)
                val gx = (tx / CorridorMeshBuilder.CELL_SIZE).toInt()
                val gz = (tz / CorridorMeshBuilder.CELL_SIZE).toInt()
                val door = doors[FloorGridPos(playerFloor, gx, gz)]
                if (CorridorNavigation.isWalkable(activeGrid, gx, gz) && (door == null || !door.isSolidNow)) {
                    fx = tx; fz = tz
                } else break
            }
            activeFlareX = fx
            activeFlareZ = fz
            activeFlareFloor = playerFloor
            activeFlareY = playerGroundY + 0.08f
            activeFlareTimer = 9.5f
            emitSpatialSound(GameSoundEvent.FLARE_THROW, fx, fz)
            showBanner("DECOY FLARE THROWN — LURING STALKERS!", 2.4f)

            val flareCell = worldToGrid(fx, fz)
            val flareFloorCell = FloorGridPos(playerFloor, flareCell.x, flareCell.z)
            encounterDirector.recordClue(flareFloorCell, "DECOY FLARE")
            for (k in killers) {
                if (k.state != KillerAiState.STUNNED) {
                    k.state = KillerAiState.INVESTIGATE_SOUND
                    k.lastKnownPlayerGrid = flareCell
                    k.lastKnownPlayerFloorGrid = flareFloorCell
                    k.stateTimer = 8.5f
                    k.siegeDoorPos = null
                    k.siegeDoorFloorPos = null
                }
            }
            publishHudLocked()
        }
    }

    fun triggerStrobeBurst() {
        synchronized(lock) {
            if (paused || died || escaped || isHiding || activeDocumentModal != null) return
            if (strobeCooldown > 0f) return
            if (battery < 0.16f) {
                showBanner("LOW BATTERY FOR STROBE", 1.5f)
                return
            }
            battery = (battery - 0.16f).coerceAtLeast(0.05f)
            strobeCooldown = 6.0f
            strobeFlashAlpha = 1.0f
            flashlightOn = true
            handInteractPulse = 0.85f
            emitLocalSound(GameSoundEvent.STROBE_BLAST)

            val dirX = sin(playerYaw)
            val dirZ = cos(playerYaw)
            var stunnedAny = false
            var immuneHit = false
            val floors = activeFloors()
            for (k in killers) {
                val dx = k.x - playerX
                val dz = k.z - playerZ
                val dy = kotlin.math.abs(k.groundY - playerGroundY)
                val dist = hypot(dx, dz)
                if (dist < 9.2f && dy < 1.65f &&
                    CorridorNavigation.hasLineOfSightMultiFloor(floors, stairConnections, doors, playerFloor, playerX, playerZ, k.floorIndex, k.x, k.z)
                ) {
                    val dot = (dx * dirX + dz * dirZ) / dist.coerceAtLeast(0.01f)
                    if (dot > 0.50f) {
                        if (k.type.strobeVulnerable) {
                            k.state = KillerAiState.STUNNED
                            k.stunTimer = 3.4f
                            k.siegeDoorPos = null
                            k.siegeDoorFloorPos = null
                            stunnedAny = true
                        } else {
                            immuneHit = true
                        }
                    }
                }
            }
            if (stunnedAny) {
                showBanner("STALKER DAZZLED — ESCAPE NOW!", 2.2f)
            } else if (immuneHit) {
                showBanner("${level.primaryKiller.displayName} IGNORES STROBE!", 2.2f)
            }
            publishHudLocked()
        }
    }

    /**
     * Lock or Unlock the nearest closed 3D interactive door!
     */
    fun triggerDoorLockToggle() {
        synchronized(lock) {
            if (paused || died || escaped || isHiding || activeDocumentModal != null) return
            val door = findNearestInteractiveDoor(2.55f) ?: return
            if (door.isBroken || door.isOpen) return
            door.isLocked = !door.isLocked
            handInteractPulse = 0.9f
            emitSpatialSound(
                GameSoundEvent.DOOR_LOCK_CLICK,
                (door.gridPos.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE,
                (door.gridPos.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
            )
            showBanner(
                if (door.isLocked) "DOOR DEADBOLT LOCKED!" else "DOOR UNLOCKED",
                1.8f
            )
            publishHudLocked()
        }
    }

    /**
     * Barricade the nearest closed 3D door with limited heavy wooden planks (boosts durability to 180%).
     * Prevents unlimited durability reset exploits with plank counts & cooldowns.
     */
    fun triggerDoorBarricade() {
        synchronized(lock) {
            if (paused || died || escaped || isHiding || activeDocumentModal != null) return
            val door = findNearestInteractiveDoor(2.55f) ?: return
            if (door.isBroken || door.isOpen) return
            if (barricadeCooldown > 0.05f) {
                showBanner("REINFORCING... WAIT ${barricadeCooldown.toInt() + 1}s", 1.2f)
                return
            }
            if (door.isBarricaded && door.durability > door.maxDurability * 0.55f) {
                showBanner("DOOR ALREADY BARRICADED!", 1.4f)
                return
            }
            if (barricadePlanks <= 0) {
                showBanner("NO PLANKS LEFT! LOCK DOORS OR COLLECT ITEMS (+1 PLANK)", 2.0f)
                return
            }
            barricadePlanks -= 1
            barricadeCooldown = 2.4f
            door.isLocked = true
            door.isBarricaded = true
            door.maxDurability = 180f
            door.durability = 180f
            handInteractPulse = 1.0f
            emitSpatialSound(
                GameSoundEvent.DOOR_BARRICADE,
                (door.gridPos.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE,
                (door.gridPos.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
            )
            showBanner("DOOR BARRICADED! ($barricadePlanks PLANKS LEFT)", 2.2f)
            publishHudLocked()
        }
    }

    fun triggerContextAction() {
        synchronized(lock) {
            if (paused || died || escaped || activeDocumentModal != null) return

            if (isHiding) {
                isHiding = false
                playerX = preHideX
                playerZ = preHideZ
                playerFloor = preHideFloor
                playerGroundY = preHideGroundY
                hidingCellPos = null
                val wasLocker = hideSpotType == HideSpotType.LOCKER
                hideSpotType = HideSpotType.NONE
                emitLocalSound(if (wasLocker) GameSoundEvent.LOCKER_DOOR else GameSoundEvent.FLOORBOARD_CREAK)
                showBanner(if (wasLocker) "LEFT STEEL LOCKER" else "CRAWLED OUT FROM TABLE", 1.3f)
                publishHudLocked()
                return
            }

            // 1. Objective Item
            val nearestItem = findNearestInList(items, 2.2f)
            if (nearestItem != null) {
                collectObjectiveItemLocked(nearestItem)
                return
            }

            // 2. Lore Document / Investigative Clue
            val nearestDocPos = findNearestInList(documentNodes.keys.toList(), 2.25f)
            if (nearestDocPos != null) {
                val doc = documentNodes.remove(nearestDocPos)
                if (doc != null) {
                    docsCollectedCount += 1
                    survivalScore += 150
                    handInteractPulse = 0.8f
                    emitLocalSound(GameSoundEvent.DOCUMENT_PICKUP)
                    onDocumentFound(doc)
                    activeDocumentModal = doc
                    moveForwardInput = 0f
                    moveRightInput = 0f
                    sprintHeld = false
                    paused = true
                    publishHudLocked()
                }
                return
            }

            // 3. Medkit / Battery
            val nearestMed = findNearestInList(medkits, 2.2f)
            if (nearestMed != null) {
                medkits.remove(nearestMed)
                medkitsHeld += 1
                survivalScore += 80
                emitLocalSound(GameSoundEvent.ITEM_PICKUP)
                showBanner("FOUND FIRST-AID MEDKIT (+1)", 2.0f)
                publishHudLocked()
                return
            }

            val nearestBat = findNearestInList(batteries, 2.2f)
            if (nearestBat != null) {
                batteries.remove(nearestBat)
                battery = (battery + 0.55f).coerceAtMost(1f)
                survivalScore += 60
                emitLocalSound(GameSoundEvent.ITEM_PICKUP)
                showBanner("BATTERY CELL RECHARGED (+55%)", 2.0f)
                publishHudLocked()
                return
            }

            // 4. Physical 3D Door Open / Close (with anti-trap clearance!)
            val nearDoor = findNearestInteractiveDoor(2.55f)
            if (nearDoor != null && !nearDoor.isBroken) {
                if (!nearDoor.isOpen && (nearDoor.isLocked || nearDoor.isBarricaded)) {
                    nearDoor.isLocked = false
                    nearDoor.isBarricaded = false
                    nearDoor.isOpen = true
                    showBanner("UNBOLTED & OPENED DOOR", 1.5f)
                } else if (nearDoor.isOpen) {
                    // Safely nudge player out of doorway cell before closing so player can NEVER get trapped!
                    if (!ensurePlayerClearOfDoorLocked(nearDoor)) {
                        showBanner("STEP BACK FROM DOORWAY TO CLOSE", 1.5f)
                        publishHudLocked()
                        return
                    }
                    nearDoor.isOpen = false
                    showBanner("DOOR SLAMMED SHUT — TAP LOCK OR BARRICADE!", 1.8f)
                } else {
                    nearDoor.isOpen = true
                }
                handInteractPulse = 0.9f
                encounterDirector.recordClue(nearDoor.floorGridPos, if (nearDoor.isOpen) "OPENED DOOR" else "SLAMMED DOOR")
                emitSpatialSound(
                    GameSoundEvent.DOOR_CREAK,
                    (nearDoor.gridPos.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE,
                    (nearDoor.gridPos.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                )
                publishHudLocked()
                return
            }

            // 5. Wall Power Breaker (+1 spare plank if under cap)
            val nearBreaker = findNearestInList(breakers, 2.3f)
            if (nearBreaker != null) {
                blackoutTimer = 0f
                blackoutFactor = 0f
                battery = (battery + 0.18f).coerceAtMost(1f)
                if (barricadePlanks < 4) barricadePlanks += 1
                handInteractPulse = 0.9f
                emitLocalSound(GameSoundEvent.BREAKER_FLIP)
                showBanner("POWER BREAKER RESET • LIGHTS RESTORED!", 2.4f)
                publishHudLocked()
                return
            }

            // 5b. Security Office CCTV Monitor ('T' — Episode 4 Hospital)
            val nearCctv = findNearestInList(cctvMonitors, 2.45f)
            if (nearCctv != null) {
                toggleCctv(forceState = !cctvOpen)
                return
            }

            // 6. Exit Gate / Extraction Speedboat
            if (exitPos.floorIndex == playerFloor && distanceToCell2D(exitPos) < 2.3f) {
                if (items.isEmpty() || gameMode == GameMode.FREE_EXPLORE) {
                    escaped = true
                    endingType = when {
                        level.levelNumber == 11 -> EscapeEndingType.BOAT_ESCAPE
                        totalDocuments > 0 && docsCollectedCount >= totalDocuments -> EscapeEndingType.SECRET_TRUTH_ENDING
                        else -> EscapeEndingType.STANDARD_ESCAPE
                    }
                    emitLocalSound(
                        if (level.levelNumber == 11) GameSoundEvent.BOAT_ENGINE_ROAR
                        else GameSoundEvent.ESCAPED_FANFARE
                    )
                    publishHudLocked()
                } else {
                    showBanner("LOCKED — FIND ${items.size} MORE ${level.objectiveItemName}(S)", 2.2f)
                    publishHudLocked()
                }
                return
            }

            // 7. Steel Hiding Locker
            val nearestLocker = findNearestInList(lockers, 2.3f)
            if (nearestLocker != null) {
                enterHideSpotLocked(nearestLocker, HideSpotType.LOCKER)
                return
            }

            // 8. Hide Underneath Desk / Bed / Table
            val nearestTable = findNearestInList(underTables, 2.3f)
            if (nearestTable != null) {
                enterHideSpotLocked(nearestTable, HideSpotType.UNDER_TABLE)
            }
        }
    }

    private fun enterHideSpotLocked(cell: FloorGridPos, type: HideSpotType) {
        preHideX = playerX
        preHideZ = playerZ
        preHideFloor = playerFloor
        preHideGroundY = playerGroundY
        isHiding = true
        hideSpotType = type
        isCrouching = false
        moveForwardInput = 0f
        moveRightInput = 0f
        sprintHeld = false
        hidingCellPos = cell
        playerFloor = cell.floorIndex
        playerGroundY = floorBaseY(cell.floorIndex)
        playerYaw = findBestInitialYaw(floorGrid(cell.floorIndex), cell.x, cell.z)
        playerPitch = 0f
        flashlightOn = false
        emitLocalSound(if (type == HideSpotType.LOCKER) GameSoundEvent.LOCKER_DOOR else GameSoundEvent.FLOORBOARD_CREAK)
        showBanner(
            if (type == HideSpotType.LOCKER) "HIDING IN LOCKER — KEEP LIGHT OFF!" else "HIDING UNDER TABLE — STAY SILENT!",
            2.4f
        )
        publishHudLocked()
    }

    private fun collectObjectiveItemLocked(cell: FloorGridPos) {
        items.remove(cell)
        survivalScore += 150
        if (barricadePlanks < 5) barricadePlanks += 1
        handInteractPulse = 0.85f
        emitLocalSound(GameSoundEvent.ITEM_PICKUP)
        if (!partyTriggered) triggerCrashedPartyLocked()

        val remaining = items.size
        if (level.levelNumber == 10 && !beaconActivated && remaining <= 1) {
            // Level 2 Foggy Lighthouse: Emergency Beacon Lever pulled -> foghorn + spectral Valak ambush!
            beaconActivated = true
            emitLocalSound(GameSoundEvent.BEACON_ALARM)
            shakeTimer = shakeTimer.coerceAtLeast(0.45f)
            subtitleSpeaker = "Survivor"
            subtitleText = "Emergency Beacon is live! Grab the Pier Gate Key and get off the lighthouse!"
            subtitleTimer = 4.2f
            val valak = killers.firstOrNull { it.type == KillerType.VALAK }
            if (valak != null) {
                valak.state = KillerAiState.CHASE
                val pCell = worldToGrid(playerX, playerZ)
                valak.lastKnownPlayerGrid = pCell
                valak.lastKnownPlayerFloorGrid = FloorGridPos(playerFloor, pCell.x, pCell.z)
                valak.chaseMemoryTimer = 8.5f
            }
        }
        if (gameMode == GameMode.SURVIVAL && remaining > 0) {
            spawnSurvivalReinforcementLocked()
        }
        // Video-style Key-Grab Snap-Awake Hook: grabbing a key snaps the nearest watching killer into a strobe sprint!
        if (killers.isNotEmpty() && ambushCooldownTimer <= 0f && gameMode != GameMode.FREE_EXPLORE) {
            val closest = killers.minByOrNull { hypot(it.x - playerX, it.z - playerZ) }
            if (closest != null && hypot(closest.x - playerX, closest.z - playerZ) < 16f) {
                closest.state = KillerAiState.CHASE
                val pCell = worldToGrid(playerX, playerZ)
                closest.lastKnownPlayerGrid = pCell
                closest.lastKnownPlayerFloorGrid = FloorGridPos(playerFloor, pCell.x, pCell.z)
                closest.chaseMemoryTimer = 7.5f
                closest.watchingFrozenTimer = 0f
                nightmarePurpleFactor = nightmarePurpleFactor.coerceAtLeast(0.75f)
                strobeFlashAlpha = strobeFlashAlpha.coerceAtLeast(0.50f)
                emitKillerSignatureCue(closest.type, closest.x, closest.z)
                emitLocalSound(GameSoundEvent.CHASE_STINGER)
                showBanner("⚠ ${closest.type.displayName} HEARD THE KEY — RUN!", 2.6f)
            }
        }
        if (remaining == 0) {
            emitLocalSound(GameSoundEvent.EXIT_UNLOCKED)
            val exitMsg = if (level.levelNumber == 11) {
                "BOAT FUELED! SPRINT TO THE EXTRACTION SPEEDBOAT ON PIER 4!"
            } else {
                "ALL OBJECTIVES COMPLETE! RUN TO THE EXIT GATE!"
            }
            showBanner(exitMsg, 4.2f)
        } else {
            showBanner("COLLECTED ${level.objectiveItemName} (+1 PLANK • $remaining LEFT)", 2.4f)
        }
        publishHudLocked()
    }

    fun step(dt: Float) {
        synchronized(lock) {
            if (paused || escaped || activeDocumentModal != null) return
            val effectiveDt = if (equipmentWheelOpen || cctvOpen) dt * 0.14f else dt

            if (died) {
                if (jumpscareTimer > 0f) {
                    jumpscareTimer = (jumpscareTimer - dt).coerceAtLeast(0f)
                }
                publishHudLocked()
                return
            }

            elapsedTime += effectiveDt
            if (gameMode == GameMode.SURVIVAL) {
                survivalScore = (elapsedTime * 10f).toInt() + doorsSurvivedCount * 250 + (totalItems - items.size) * 150
                survivalWaveTimer -= effectiveDt
                if (survivalWaveTimer <= 0f) {
                    survivalWaveTimer = 42f
                    spawnSurvivalReinforcementLocked()
                }
            }

            if (strobeCooldown > 0f) strobeCooldown = (strobeCooldown - effectiveDt).coerceAtLeast(0f)
            if (barricadeCooldown > 0f) barricadeCooldown = (barricadeCooldown - effectiveDt).coerceAtLeast(0f)
            if (stormDrainWhisperCooldown > 0f) stormDrainWhisperCooldown = (stormDrainWhisperCooldown - effectiveDt).coerceAtLeast(0f)
            if (hallucinationCooldown > 0f) hallucinationCooldown = (hallucinationCooldown - effectiveDt).coerceAtLeast(0f)
            if (strobeFlashAlpha > 0f) strobeFlashAlpha = (strobeFlashAlpha - effectiveDt * 2.8f).coerceAtLeast(0f)
            if (flareFlashAlpha > 0f) flareFlashAlpha = (flareFlashAlpha - effectiveDt * 2.4f).coerceAtLeast(0f)
            if (taserFlashAlpha > 0f) taserFlashAlpha = (taserFlashAlpha - effectiveDt * 3.1f).coerceAtLeast(0f)
            if (hitMarkerAlpha > 0f) hitMarkerAlpha = (hitMarkerAlpha - effectiveDt * 3.8f).coerceAtLeast(0f)
            if (ambushCooldownTimer > 0f) ambushCooldownTimer = (ambushCooldownTimer - effectiveDt).coerceAtLeast(0f)
            if (hurtFlashAlpha > 0f) hurtFlashAlpha = (hurtFlashAlpha - effectiveDt * 1.35f).coerceAtLeast(0f)
            if (thunderFlashAlpha > 0f) thunderFlashAlpha = (thunderFlashAlpha - effectiveDt * 2.2f).coerceAtLeast(0f)
            if (handInteractPulse > 0f) handInteractPulse = (handInteractPulse - effectiveDt * 3.8f).coerceAtLeast(0f)
            handTurnSway *= (1f - effectiveDt * 7.5f).coerceAtLeast(0f)
            if (shakeTimer > 0f) shakeTimer = (shakeTimer - effectiveDt).coerceAtLeast(0f)
            if (invulnTimer > 0f) invulnTimer = (invulnTimer - effectiveDt).coerceAtLeast(0f)
            if (activeFlareTimer > 0f) activeFlareTimer = (activeFlareTimer - effectiveDt).coerceAtLeast(0f)
            if (jumpscareTimer > 0f) {
                jumpscareTimer = (jumpscareTimer - dt).coerceAtLeast(0f)
                if (jumpscareTimer == 0f) jumpscareKiller = null
            }
            if (statusBannerTimer > 0f) {
                statusBannerTimer -= dt
                if (statusBannerTimer <= 0f) statusBanner = null
            }
            if (subtitleTimer > 0f) {
                subtitleTimer -= dt
                if (subtitleTimer <= 0f) {
                    subtitleSpeaker = null
                    subtitleText = null
                }
            }
            if (blackoutTimer > 0f) {
                blackoutTimer -= dt
                blackoutFactor = (blackoutFactor + dt * 2.2f).coerceAtMost(0.74f)
            } else {
                blackoutFactor = (blackoutFactor - dt * 1.1f).coerceAtLeast(0f)
            }

            // Smooth 3D Door swinging & impact shake decay
            for (d in doors.values) {
                val targetAngle = if (d.isOpen) 92f else 0f
                d.openAngleDeg += (targetAngle - d.openAngleDeg) * (dt * 8.5f).coerceAtMost(1f)
                if (d.shakeAmount > 0f) d.shakeAmount = (d.shakeAmount - dt * 3.8f).coerceAtLeast(0f)
                if (d.activeSiegeTimer > 0f) d.activeSiegeTimer = (d.activeSiegeTimer - dt).coerceAtLeast(0f)
            }

            // Smooth 180-degree panic turn animation
            if (quickTurnRemaining > 0.001f) {
                val turnStep = (dt * 12.5f).coerceAtMost(quickTurnRemaining)
                playerYaw += turnStep
                quickTurnRemaining -= turnStep
            }

            // Jump & gravity physics
            if (!isGrounded) {
                verticalY += verticalVel * dt
                verticalVel -= 16.5f * dt
                if (verticalY <= 0f) {
                    verticalY = 0f
                    verticalVel = 0f
                    isGrounded = true
                    emitLocalSound(GameSoundEvent.JUMP_LAND)
                }
            }

            // Smooth camera height interpolation (stand / crouch / under-table hiding)
            val targetEye = when {
                isHiding && hideSpotType == HideSpotType.UNDER_TABLE -> 0.54f
                isCrouching -> 1.04f
                else -> 1.58f
            }
            eyeHeight += (targetEye - eyeHeight) * (dt * 9.5f).coerceAtMost(1f)

            // Update falling rain / floating dust particles around camera
            stepParticlesLocked(dt)

            // Unpredictable atmospheric horror events (thunder, church bells, creaking doors, screams)
            ambientEventTimer -= dt
            if (ambientEventTimer <= 0f) {
                triggerUnpredictableHorrorEventLocked()
                ambientEventTimer = 14f + rng.nextFloat() * 14f
            }

            // Battery drain / trickle recharge
            val diffBatteryMult = if (difficulty == Difficulty.NIGHTMARE) 1.35f else 1.0f
            val drainRate = ((if (flashlightOn) 0.0075f else 0f) + (if (nightVisionOn) 0.014f else 0f)) * diffBatteryMult
            if (drainRate > 0f) {
                battery = (battery - dt * drainRate).coerceAtLeast(0f)
                if (battery <= 0.01f) {
                    flashlightOn = false
                    nightVisionOn = false
                    emitLocalSound(GameSoundEvent.FLASHLIGHT_CLICK)
                    showBanner("BATTERY DEPLETED — RECHARGING...", 2.2f)
                }
            } else {
                battery = (battery + dt * 0.042f).coerceAtMost(1f)
            }

            // Doorway Peek L/R smooth lean interpolation
            val targetPeek = if (!isHiding) peekInput.coerceIn(-1f, 1f) else 0f
            smoothPeek += (targetPeek - smoothPeek) * (dt * 10.5f).coerceAtMost(1f)

            // Hide & Hold-Breath Mechanics (silence heartbeat/breathing inside closets & under tables!)
            if (breathGaspCooldown > 0f) breathGaspCooldown = (breathGaspCooldown - dt).coerceAtLeast(0f)
            val activelyHoldingBreath = isHiding && holdBreathHeld && breathGaspCooldown <= 0f && breathLevel > 0.02f
            var gaspNoiseSpike = 0f
            if (activelyHoldingBreath) {
                breathLevel = (breathLevel - dt * 0.22f).coerceAtLeast(0f)
                if (breathLevel <= 0.02f) {
                    breathGaspCooldown = 2.6f
                    gaspNoiseSpike = 9.5f
                    emitLocalSound(GameSoundEvent.BREATH_GASP)
                    showBanner("GASPED FOR AIR! STALKERS HEARD YOU!", 2.4f)
                }
            } else {
                breathLevel = (breathLevel + dt * 0.30f).coerceAtMost(1f)
            }

            // Player Movement (female journalist is slightly quieter; male has slightly steadier sprint stamina)
            val stealthMult = if (protagonistGender == ProtagonistGender.FEMALE) 0.86f else 1.0f
            val staminaDrainMult = if (protagonistGender == ProtagonistGender.MALE) 0.88f else 1.0f
            var playerNoiseRadius = when {
                gaspNoiseSpike > 0f -> gaspNoiseSpike
                isHiding -> when {
                    flashlightOn -> 7.2f
                    activelyHoldingBreath -> 0f
                    else -> 3.2f // faint panicked breathing unless holding breath!
                }
                isCrouching -> (if (flashlightOn) 3.0f else 1.3f) * stealthMult
                else -> (if (flashlightOn) 5.4f else 2.5f) * stealthMult
            }

            if (adrenalineBoostTimer > 0f) {
                adrenalineBoostTimer = (adrenalineBoostTimer - dt).coerceAtLeast(0f)
            }
            if (!isHiding) {
                val inputMag = hypot(moveForwardInput, moveRightInput)
                if (inputMag > 0.08f) {
                    val canSprint = sprintHeld && stamina > 0.06f && !isCrouching
                    val adrenalineMult = if (adrenalineBoostTimer > 0f) 1.24f else 1.0f
                    val speed = when {
                        canSprint -> 4.72f * adrenalineMult
                        isCrouching -> 1.68f * adrenalineMult
                        else -> 2.86f * adrenalineMult
                    }
                    if (canSprint) {
                        stamina = (stamina - dt * 0.24f * staminaDrainMult).coerceAtLeast(0f)
                        playerNoiseRadius = 11.8f * stealthMult
                    } else {
                        stamina = (stamina + dt * 0.16f).coerceAtMost(1f)
                        playerNoiseRadius = (if (isCrouching) 1.8f else if (flashlightOn) 6.8f else 4.2f) * stealthMult
                    }

                    val fwdX = sin(playerYaw)
                    val fwdZ = cos(playerYaw)
                    val rightX = -cos(playerYaw)
                    val rightZ = sin(playerYaw)

                    val normF = moveForwardInput / inputMag.coerceAtLeast(1f)
                    val normR = moveRightInput / inputMag.coerceAtLeast(1f)
                    tryMovePlayerLocked(
                        (fwdX * normF + rightX * normR) * speed * dt,
                        (fwdZ * normF + rightZ * normR) * speed * dt
                    )

                    val pGx = (playerX / CorridorMeshBuilder.CELL_SIZE).toInt()
                    val pGz = (playerZ / CorridorMeshBuilder.CELL_SIZE).toInt()
                    val onStair = stairAt(playerFloor, pGx, pGz) != null

                    val bobSpeed = if (canSprint) 12.8f else if (isCrouching) 5.2f else 7.8f
                    headBobPhase += dt * bobSpeed
                    if (!isCrouching && isGrounded) {
                        stepAccum += dt * (if (canSprint) 2.95f else 1.85f)
                        if (stepAccum >= 1f) {
                            stepAccum -= 1f
                            val stepEvent = when {
                                onStair -> GameSoundEvent.STAIR_CREAK
                                canSprint -> GameSoundEvent.FOOTSTEP_RUN
                                else -> GameSoundEvent.FOOTSTEP_WALK
                            }
                            emitLocalSound(stepEvent)
                        }
                    }
                } else {
                    stamina = (stamina + dt * 0.24f).coerceAtMost(1f)
                }

                // Auto-collect directly stepped-on pickups
                findNearestInList(items, 0.98f)?.let { collectObjectiveItemLocked(it) }
                findNearestInList(medkits, 0.95f)?.let {
                    medkits.remove(it)
                    medkitsHeld += 1
                    emitLocalSound(GameSoundEvent.ITEM_PICKUP)
                    showBanner("PICKED UP MEDKIT (+1)", 2.0f)
                }
                findNearestInList(batteries, 0.95f)?.let {
                    batteries.remove(it)
                    battery = (battery + 0.55f).coerceAtMost(1f)
                    emitLocalSound(GameSoundEvent.ITEM_PICKUP)
                    showBanner("BATTERY CELL RECHARGED!", 1.8f)
                }
            } else {
                stamina = (stamina + dt * 0.28f).coerceAtMost(1f)
            }

            // Smooth chase & sprint FOV surge
            val isActivelySprinting = !isHiding && sprintHeld && stamina > 0.08f && !isCrouching && hypot(moveForwardInput, moveRightInput) > 0.1f
            clueEmitCooldown = (clueEmitCooldown - dt).coerceAtLeast(0f)
            if (isActivelySprinting && clueEmitCooldown <= 0f) {
                clueEmitCooldown = 2.6f
                val sc = worldToGrid(playerX, playerZ)
                encounterDirector.recordClue(FloorGridPos(playerFloor, sc.x, sc.z), "SPRINT TRAIL")
            }
            val targetFovSurge = (if (isActivelySprinting) 4.2f else 0f) + (if (wasBeingChased) 3.0f else 0f)
            smoothFovSurge += (targetFovSurge - smoothFovSurge) * (dt * 6.5f).coerceAtMost(1f)

            // Ep 3 Derry Rainstorm & Ch. 29: Whispering storm drain hazard + IT-style Slow Paper Boat Pull Mini-Game!
            if (drainSafeCooldown > 0f) drainSafeCooldown = (drainSafeCooldown - dt).coerceAtLeast(0f)
            val nearestDrain = findNearestInList(stormDrains, 2.85f)
            stormDrainNearby = nearestDrain != null
            if (nearestDrain != null && !isHiding && gameMode != GameMode.FREE_EXPLORE && items.isNotEmpty() && drainSafeCooldown <= 0f) {
                drainEyeDangerTimer -= dt
                if (drainEyeDangerTimer <= 0f) {
                    drainEyeDangerActive = !drainEyeDangerActive
                    drainEyeDangerTimer = if (drainEyeDangerActive) (1.25f + rng.nextFloat() * 0.65f) else (2.0f + rng.nextFloat() * 1.1f)
                    if (drainEyeDangerActive) {
                        thunderFlashAlpha = thunderFlashAlpha.coerceAtLeast(0.45f)
                        emitLocalSound(GameSoundEvent.EERIE_WHISPER)
                        showBanner("⚠ RED EYES IN THE DRAIN — STOP PULLING!", 1.2f)
                    }
                }
                if (drainPullHeld) {
                    if (drainEyeDangerActive) {
                        // Careless pull while Gutter Jester stares with red eyes -> instant 1-hit drain jumpscare!
                        drainPullHeld = false
                        drainPullProgress = 0f
                        jumpscareKiller = KillerType.RED_CLOWN
                        jumpscareTimer = 1.75f
                        jumpscareDuration = 1.75f
                        hurtFlashAlpha = 1.0f
                        shakeTimer = 1.0f
                        health = 0
                        died = true
                        emitLocalSound(GameSoundEvent.JUMPSCARE_FATAL)
                        showBanner("GUTTER JESTER PULLED YOU INTO THE DRAIN!", 3.2f)
                    } else {
                        drainPullProgress = (drainPullProgress + dt * 0.42f).coerceIn(0f, 1f)
                        if (drainPullProgress >= 1f) {
                            drainPullHeld = false
                            drainPullProgress = 0f
                            drainEyeDangerActive = false
                            drainSafeCooldown = 5.5f
                            val nearestBoat = items.minByOrNull { distanceToCell2D(it) }
                            if (nearestBoat != null) {
                                collectObjectiveItemLocked(nearestBoat)
                                showBanner("PULLED THE PAPER BOAT FREE! RUN!", 2.8f)
                            }
                        }
                    }
                } else {
                    drainPullProgress = (drainPullProgress - dt * 0.08f).coerceAtLeast(0f)
                }
            } else {
                drainPullHeld = false
                drainPullProgress = (drainPullProgress - dt * 0.25f).coerceAtLeast(0f)
                drainEyeDangerActive = false
            }

            if (nearestDrain != null && stormDrainWhisperCooldown <= 0f) {
                stormDrainWhisperCooldown = 7.5f
                val dwx = (nearestDrain.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val dwz = (nearestDrain.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                emitSpatialSound(GameSoundEvent.EERIE_WHISPER, dwx, dwz)
                thunderFlashAlpha = thunderFlashAlpha.coerceAtLeast(0.55f)
                subtitleSpeaker = "Gutter Jester"
                subtitleText = "The storm pulled it into the dark... reach slowly if you want it back."
                subtitleTimer = 3.2f
            }

            stepSplintersLocked(dt)
            stepKillersLocked(dt, playerNoiseRadius, activelyHoldingBreath)

            hudPublishAccum += dt
            if (hudPublishAccum >= 0.05f) {
                hudPublishAccum = 0f
                publishHudLocked()
            }
        }
    }

    private fun spawnSurvivalReinforcementLocked() {
        if (killers.size >= 4) return
        val existingTypes = killers.map { it.type }.toSet()
        val candidate = KillerType.entries.filter { it !in existingTypes }.randomOrNull(rng) ?: return
        val floors = activeFloors()
        var cell = CorridorNavigation.pickRandomWalkableMultiFloor(floors, rng)
        for (attempt in 0 until 10) {
            val wx = (cell.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
            val wz = (cell.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
            if (cell.floorIndex != playerFloor || hypot(wx - playerX, wz - playerZ) > 7.5f) {
                val ent = KillerEntity(candidate, wx, wz, floorIndex = cell.floorIndex, groundY = floorBaseY(cell.floorIndex))
                ent.homePatrolPos = cell
                killers.add(ent)
                showBanner("WARNING: ${candidate.displayName} ENTERED NIGHTMARE HOLLOW!", 3.2f)
                emitSpatialSound(GameSoundEvent.CHASE_STINGER, wx, wz)
                return
            }
            cell = CorridorNavigation.pickRandomWalkableMultiFloor(floors, rng)
        }
    }

    private fun stepParticlesLocked(dt: Float) {
        val count = graphicsQuality.maxParticles.coerceAtMost(particles.size)
        for (i in 0 until count) {
            val p = particles[i]
            p.y += p.speedY * dt
            p.x += p.driftX * dt
            val dx = p.x - playerX
            val dz = p.z - playerZ
            if (p.y < playerGroundY + 0.05f || p.y > playerGroundY + 6.5f || dx * dx + dz * dz > 110f) {
                p.x = playerX + (rng.nextFloat() - 0.5f) * 14f
                p.z = playerZ + (rng.nextFloat() - 0.5f) * 14f
                p.y = playerGroundY + (if (level.theme.hasRain) 3.4f + rng.nextFloat() * 1.4f else 2.6f)
            }
        }
    }

    private var lastAmbientEventId: Int = -1

    private fun triggerUnpredictableHorrorEventLocked() {
        val candidates = ArrayList<Int>(6)
        if (level.theme.hasRain) candidates.add(0) // Thunderclap
        if (level.theme == com.example.data.CorridorTheme.ABANDONED_CHURCH || level.theme == com.example.data.CorridorTheme.CEMETERY) {
            candidates.add(1) // Church bell
        }
        candidates.add(2) // Door creaks open or slams shut!
        candidates.add(3) // Power flicker / brief blackout surge
        candidates.add(4) // Footsteps upstairs / behind you
        candidates.add(5) // Distant eerie scream / whisper
        val pool = candidates.filter { it != lastAmbientEventId }.ifEmpty { candidates }
        val eventId = pool[rng.nextInt(pool.size)]
        lastAmbientEventId = eventId

        when (eventId) {
            0 -> {
                thunderFlashAlpha = 0.95f
                emitLocalSound(GameSoundEvent.THUNDER_CLAP)
                shakeTimer = shakeTimer.coerceAtLeast(0.28f)
            }
            1 -> {
                emitSpatialSound(GameSoundEvent.CHURCH_BELL, playerX + (rng.nextFloat() - 0.5f) * 12f, playerZ + 8f)
            }
            2 -> {
                val nearbyDoors = doors.values.filter { !it.isBroken && !it.isLocked && !it.isBarricaded && it.floorIndex == playerFloor }
                val targetDoor = nearbyDoors.minByOrNull {
                    hypot((it.gridPos.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE - playerX, (it.gridPos.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE - playerZ)
                }
                if (targetDoor != null) {
                    val dwx = (targetDoor.gridPos.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                    val dwz = (targetDoor.gridPos.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                    if (hypot(dwx - playerX, dwz - playerZ) in 3.2f..12.0f) {
                        if (targetDoor.isOpen) {
                            targetDoor.isOpen = false
                            targetDoor.shakeAmount = 0.72f
                            emitSpatialSound(GameSoundEvent.DOOR_BANG, dwx, dwz)
                            showBanner("A DOOR JUST SLAMMED SHUT BEHIND YOU!", 2.2f)
                        } else {
                            targetDoor.isOpen = true
                            emitSpatialSound(GameSoundEvent.DOOR_CREAK, dwx, dwz)
                            showBanner("A DOOR JUST CREAKED OPEN IN THE DARK...", 2.2f)
                        }
                        return
                    }
                }
                emitSpatialSound(GameSoundEvent.FLOORBOARD_CREAK, playerX + (rng.nextFloat() - 0.5f) * 6f, playerZ + (rng.nextFloat() - 0.5f) * 6f)
            }
            3 -> {
                if (blackoutTimer <= 0f) {
                    blackoutTimer = 1.6f + rng.nextFloat() * 1.4f
                    emitLocalSound(GameSoundEvent.FLASHLIGHT_CLICK)
                    showBanner("THE HALLWAY LIGHTS FLICKERED OUT...", 2.0f)
                } else {
                    emitSpatialSound(GameSoundEvent.EERIE_WHISPER, playerX + (rng.nextFloat() - 0.5f) * 8f, playerZ + (rng.nextFloat() - 0.5f) * 8f)
                }
            }
            4 -> {
                val bx = playerX - sin(playerYaw) * 4.8f + (rng.nextFloat() - 0.5f) * 2.4f
                val bz = playerZ - cos(playerYaw) * 4.8f + (rng.nextFloat() - 0.5f) * 2.4f
                emitSpatialSound(GameSoundEvent.FLOORBOARD_CREAK, bx, bz)
                if (level.isMultiFloor) {
                    showBanner("HEAVY FOOTSTEPS ECHOING ABOVE...", 2.0f)
                }
            }
            else -> {
                emitSpatialSound(
                    GameSoundEvent.DISTANT_SCREAM,
                    playerX + (rng.nextFloat() - 0.5f) * 16f,
                    playerZ + (rng.nextFloat() - 0.5f) * 16f
                )
            }
        }
    }

    private fun stepKillersLocked(dt: Float, playerNoiseRadius: Float, activelyHoldingBreath: Boolean) {
        encounterDirector.tick(dt)
        if (killers.isEmpty()) {
            dreadLevel = (dreadLevel - dt * 2f).coerceAtLeast(0f)
            emfGlitchLevel = (emfGlitchLevel - dt * 2.5f).coerceAtLeast(0f)
            nightmareRedFactor = (nightmareRedFactor - dt * 1.8f).coerceAtLeast(0f)
            nightmarePurpleFactor = (nightmarePurpleFactor - dt * 1.8f).coerceAtLeast(0f)
            return
        }

        val floors = activeFloors()
        val playerGrid = floorGrid(playerFloor)
        val playerCell = worldToGrid(playerX, playerZ)
        val playerFloorGrid = FloorGridPos(playerFloor, playerCell.x, playerCell.z)
        val camFwdX = sin(playerYaw)
        val camFwdZ = cos(playerYaw)

        var nearestDist = 99f
        var nearestKillerX = playerX
        var nearestKillerZ = playerZ
        var anyChasing = false
        var targetRedShift = 0f
        var targetPurpleShift = 0f
        var targetEmf = 0f

        for (k in killers) {
            val behavior = HorrorBehaviorRegistry.specFor(k.type)
            k.animTimeSec += dt
            if (k.attackCooldown > 0f) k.attackCooldown -= dt
            if (k.cueCooldown > 0f) k.cueCooldown -= dt
            if (k.dialogueCooldown > 0f) k.dialogueCooldown -= dt
            if (k.watchingFrozenTimer > 0f) k.watchingFrozenTimer = (k.watchingFrozenTimer - dt).coerceAtLeast(0f)
            if (k.teleportCooldown > 0f) k.teleportCooldown = (k.teleportCooldown - dt).coerceAtLeast(0f)
            if (k.phoneAmbushTimer > 0f) k.phoneAmbushTimer = (k.phoneAmbushTimer - dt).coerceAtLeast(0f)
            if (k.recoverTimer > 0f) k.recoverTimer = (k.recoverTimer - dt).coerceAtLeast(0f)
            if (k.retreatTimer > 0f) k.retreatTimer = (k.retreatTimer - dt).coerceAtLeast(0f)
            if (k.observeTimer > 0f) k.observeTimer = (k.observeTimer - dt).coerceAtLeast(0f)

            // Creepy slasher head twitch
            k.twitchTimer -= dt
            if (k.twitchTimer <= 0f) {
                k.headTwitch = (rng.nextFloat() * 2f - 1f) * 1.15f
                k.twitchTimer = 0.22f + rng.nextFloat() * 2.4f
            } else {
                k.headTwitch *= (1f - dt * 5f).coerceAtLeast(0f)
            }

            val dx = playerX - k.x
            val dz = playerZ - k.z
            val dy = kotlin.math.abs(playerGroundY - k.groundY)
            val dist = hypot(dx, dz)
            val dist3d = hypot(dist, dy)
            if (dist3d < nearestDist) {
                nearestDist = dist3d
                nearestKillerX = k.x
                nearestKillerZ = k.z
            }

            if (isHiding && !flashlightOn && dist3d < 4.5f && !hiddenPassAwarded) {
                hiddenPassAwarded = true
                onAchievementUnlocked(AchievementId.GHOST_IN_LOCKER)
            }

            if (k.state == KillerAiState.STUNNED) {
                k.stunTimer -= dt
                k.walkPhase += dt * 10f
                k.lungeAmount = (k.lungeAmount - dt * 4f).coerceAtLeast(0f)
                k.attackWindupTimer = 0f
                if (k.stunTimer <= 0f) {
                    k.state = KillerAiState.RECOVER
                    k.recoverTimer = 0.65f
                }
                continue
            }

            if (k.state == KillerAiState.RECOVER) {
                k.walkPhase += dt * 2.4f
                k.lungeAmount = (k.lungeAmount - dt * 4f).coerceAtLeast(0f)
                if (k.recoverTimer <= 0f) {
                    if (behavior.fakeRetreatChance > 0.20f && rng.nextFloat() < behavior.fakeRetreatChance) {
                        k.state = KillerAiState.RETREAT
                        k.retreatTimer = 2.6f
                        k.fakeRetreatPending = behavior.archetype == HorrorArchetype.UNPREDICTABLE_ERRATIC ||
                            behavior.archetype == HorrorArchetype.PSYCHOLOGICAL_TERROR
                        k.targetFloorGrid = PathfinderSteering.pickFairVantageCell(
                            floors, playerFloor, playerCell, camFwdX, camFwdZ, 4, 7, rng
                        ) ?: k.homePatrolPos
                    } else {
                        k.state = KillerAiState.RETURN_TO_PATROL
                        k.targetFloorGrid = k.homePatrolPos ?: CorridorNavigation.pickRandomWalkableMultiFloor(floors, rng)
                    }
                }
                continue
            }

            // Nightmare Party Level 1 (Ch 9) & Gauntlet Level 3 (Ch 11): CREEPY_IDLE & SUSPICIOUS States!
            if (k.state == KillerAiState.CREEPY_IDLE) {
                k.walkPhase += dt * 2.2f
                val hasIdleLos = CorridorNavigation.hasLineOfSightMultiFloor(floors, stairConnections, doors, k.floorIndex, k.x, k.z, playerFloor, playerX, playerZ)
                val idleLookDot = ((-dx * camFwdX) + (-dz * camFwdZ)) / dist.coerceAtLeast(0.01f)
                if (level.levelNumber == 9 && !partyTriggered) {
                    val flashedKiller = flashlightOn && hasIdleLos && idleLookDot > 0.82f && dist3d < 11.5f
                    val steppedTooClose = dist3d < 8.4f || playerNoiseRadius > 9.5f
                    if (flashedKiller || steppedTooClose) {
                        triggerCrashedPartyLocked()
                    }
                } else if (level.levelNumber == 11) {
                    val playerZone = gauntletZoneForRow(playerCell.z)
                    if (playerZone > lastAnnouncedZone) {
                        lastAnnouncedZone = playerZone
                        showBanner("ENTERING ${level.roomNameAt(playerCell.x, playerCell.z, playerFloor)}", 2.6f)
                        if (playerZone == 5) {
                            blackoutTimer = 3.5f
                            subtitleSpeaker = "Survivor"
                            subtitleText = "Jason just smashed the dock floodlights! Sprint for the speedboat!"
                            subtitleTimer = 3.8f
                        }
                    }
                    if (playerZone >= k.zoneIndex || dist3d < 8.2f) {
                        k.state = KillerAiState.SUSPICIOUS
                        k.suspiciousTimer = 0.75f
                        k.lastKnownPlayerGrid = playerCell
                        k.lastKnownPlayerFloorGrid = playerFloorGrid
                        k.headTwitch = 1.2f
                        emitSpatialSound(GameSoundEvent.CHASE_STINGER, k.x, k.z)
                    }
                }
                continue
            }

            if (k.state == KillerAiState.SUSPICIOUS) {
                k.suspiciousTimer -= dt
                k.headTwitch = sin(elapsedTime * 18f) * 0.9f
                if (k.suspiciousTimer <= 0f) {
                    val primaryHunters = setOf(
                        KillerType.SAW_MIME,
                        KillerType.STITCHED_DOLL,
                        KillerType.THE_SHROUD,
                        KillerType.HOLLOW_MASK
                    )
                    k.state = if (level.levelNumber == 9 && k.type !in primaryHunters) {
                        KillerAiState.PATROL
                    } else if (encounterDirector.canEnterActiveChase(k, killers, difficulty)) {
                        KillerAiState.CHASE
                    } else {
                        KillerAiState.STALK
                    }
                    k.lastKnownPlayerGrid = playerCell
                    k.lastKnownPlayerFloorGrid = playerFloorGrid
                    k.chaseMemoryTimer = 7.5f
                }
                continue
            }

            val hasLos = CorridorNavigation.hasLineOfSightMultiFloor(floors, stairConnections, doors, k.floorIndex, k.x, k.z, playerFloor, playerX, playerZ)
            val lookDot = ((-dx * camFwdX) + (-dz * camFwdZ)) / dist.coerceAtLeast(0.01f)
            val inPlayerView = hasLos && dy < 1.85f && lookDot > 0.62f && dist3d < 13.5f
            val inFlashlightCone = flashlightOn && inPlayerView && lookDot > 0.78f

            // Turn-Around Trap Jumpscare for Silent Stalkers behind player!
            val isSilentStalker = k.type == KillerType.SAW_MIME || k.type == KillerType.SANTA_MIME ||
                k.type == KillerType.HOLLOW_MASK || k.type == KillerType.VALAK ||
                k.type == KillerType.ANNABELLE || k.type == KillerType.THE_SHROUD ||
                k.type == KillerType.OLD_MARTHA
            if (isSilentStalker && !isHiding && hasLos && dy < 1.35f && dist in 1.35f..3.15f) {
                if (lookDot < -0.35f) {
                    k.behindTrapArmed = true
                } else if (k.behindTrapArmed && lookDot > 0.72f && k.attackCooldown <= 0f && invulnTimer <= 0f) {
                    k.behindTrapArmed = false
                    k.lungeAmount = 1.25f
                    shakeTimer = shakeTimer.coerceAtLeast(0.85f)
                    hurtFlashAlpha = hurtFlashAlpha.coerceAtLeast(0.75f)
                    jumpscareKiller = k.type
                    jumpscareTimer = 0.75f
                    jumpscareDuration = 0.75f
                    emitLocalSound(GameSoundEvent.CHASE_STINGER)
                    emitKillerSignatureCue(k.type, k.x, k.z)
                    triggerKillerSpeechLocked(k, k.type.attackDialogues, urgent = true)
                    showBanner("RIGHT BEHIND YOU! ${k.type.displayName}!", 2.2f)
                    k.state = if (encounterDirector.canEnterActiveChase(k, killers, difficulty)) {
                        KillerAiState.CHASE
                    } else {
                        KillerAiState.APPROACH
                    }
                    k.lastKnownPlayerGrid = playerCell
                    k.lastKnownPlayerFloorGrid = playerFloorGrid
                    k.chaseMemoryTimer = 7.5f
                }
            } else if (dist3d > 4.6f) {
                k.behindTrapArmed = false
            }

            // Per-Killer Signature Horror Mechanics & Archetype Behaviors
            var killerSpeedBonus = 1.0f
            when (k.type) {
                KillerType.SAW_MIME -> {
                    if (inPlayerView && dist3d in 3.2f..10.5f && !k.doorwayFreezeDone) {
                        k.doorwayFreezeDone = true
                        k.watchingFrozenTimer = 1.15f
                        k.observeTimer = 1.6f
                        k.state = KillerAiState.OBSERVE
                        k.headTwitch = 1.45f
                        emitSpatialSound(GameSoundEvent.KILLER_CUE_SAW, k.x, k.z)
                        val kGx = (k.x / CorridorMeshBuilder.CELL_SIZE).toInt()
                        val kGz = (k.z / CorridorMeshBuilder.CELL_SIZE).toInt()
                        val artOnStair = stairAt(k.floorIndex, kGx, kGz) != null || stairAt(playerFloor, playerCell.x, playerCell.z) != null
                        if (level.levelNumber == 13 && !ep1ExitLockedByArt) {
                            ep1ExitLockedByArt = true
                            doors.values.filter { !it.isBroken }.minByOrNull { d ->
                                hypot((d.gridPos.x - exitPos.x).toFloat(), (d.gridPos.z - exitPos.z).toFloat())
                            }?.let { exitDoor ->
                                exitDoor.isOpen = false
                                exitDoor.isLocked = true
                            }
                            subtitleSpeaker = "SILENT HARLEQUIN"
                            subtitleText = "*SQUEAK-SQUEAK!* Silent Harlequin grinned and deadbolted the front costume shop exit!"
                            subtitleTimer = 4.0f
                            showBanner("HARLEQUIN HONKED & LOCKED THE FRONT EXIT! FIND 4 NEON FUSES!", 3.2f)
                        } else {
                            showBanner(
                                if (artOnStair) "SILENT HARLEQUIN STARES SILENTLY FROM THE STAIRS..."
                                else "SILENT HARLEQUIN IS STARING FROM THE DOORWAY...",
                                2.2f
                            )
                        }
                    } else if (dist3d > 11.5f) {
                        k.doorwayFreezeDone = false
                    }
                }
                KillerType.SANTA_MIME -> {
                    if (inPlayerView && dist3d in 3.2f..10.2f && !k.doorwayFreezeDone) {
                        k.doorwayFreezeDone = true
                        k.watchingFrozenTimer = 0.85f
                        k.headTwitch = 1.35f
                        blackoutTimer = blackoutTimer.coerceAtLeast(3.0f)
                        emitSpatialSound(GameSoundEvent.KILLER_CUE_CHAINSAW, k.x, k.z)
                        showBanner("BLOODY SANTA CUT THE MOTEL LIGHTS — CHAINSAW REVVING!", 2.6f)
                    } else if (dist3d > 11.5f) {
                        k.doorwayFreezeDone = false
                    }
                    if (hasLos && k.state == KillerAiState.CHASE && dist3d < 9.5f) {
                        killerSpeedBonus = 1.16f
                    }
                }
                KillerType.RED_CLOWN -> {
                    if (dist3d < 9.5f && k.cueCooldown <= 0.1f && balloons.size < 6) {
                        val aheadCell = CorridorNavigation.pickNearbySearchCell(playerGrid, playerCell, 2, rng)
                        val aheadFloorPos = FloorGridPos(playerFloor, aheadCell.x, aheadCell.z)
                        if (aheadFloorPos !in balloons && aheadCell != playerCell) {
                            balloons.add(aheadFloorPos)
                        }
                        blackoutTimer = blackoutTimer.coerceAtLeast(1.4f)
                    }
                }
                KillerType.FURNACE_CLAW -> {
                    if (dist3d < 10.5f || k.state == KillerAiState.CHASE) {
                        val prox = ((10.5f - dist3d) / 9.0f).coerceIn(0.25f, 1f)
                        targetRedShift = maxOf(targetRedShift, 0.88f * prox)
                        val strobe = 0.45f + 0.55f * sin(elapsedTime * 11f)
                        targetPurpleShift = maxOf(targetPurpleShift, 0.62f * prox * strobe)
                    }
                }
                KillerType.HOLLOW_MASK -> {
                    // Fear of Being Watched: Freezes & stares when spotted afar, stalks silently when you look away!
                    if ((inFlashlightCone || (inPlayerView && dist3d > 5.0f)) && dist3d > 4.2f) {
                        k.watchingFrozenTimer = 0.45f
                        k.fearWatchedBuild = (k.fearWatchedBuild + dt * 0.65f).coerceAtMost(1f)
                        k.headTwitch = 0.55f
                        if (k.state != KillerAiState.CHASE && k.state != KillerAiState.ATTACK && k.state != KillerAiState.DOOR_SIEGE) {
                            k.state = KillerAiState.OBSERVE
                            k.observeTimer = 1.6f
                            if (!ep1StarePromptShown) {
                                ep1StarePromptShown = true
                                emitSpatialSound(GameSoundEvent.KILLER_CUE_BREATH, k.x, k.z)
                                showBanner("HE STANDS MOTIONLESS IN THE DARK... WATCHING YOU.", 2.6f)
                            }
                        }
                    } else if (!inPlayerView && dist3d < 13.5f) {
                        killerSpeedBonus = 1.24f
                        if (k.state == KillerAiState.OBSERVE) {
                            k.state = KillerAiState.STALK
                            k.lastKnownPlayerGrid = playerCell
                            k.lastKnownPlayerFloorGrid = playerFloorGrid
                        }
                    }
                }
                KillerType.STITCHED_DOLL -> {
                    // Unexpected ankle-height ambush near corners/tables when player turns away
                    if (!inPlayerView && !isHiding && dist3d in 3.2f..8.2f && k.teleportCooldown <= 0f) {
                        val nearTable = underTables.firstOrNull {
                            it.floorIndex == playerFloor && distanceToCell2D(it) in 2.6f..6.2f
                        }
                        if (nearTable != null) {
                            val tx = (nearTable.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                            val tz = (nearTable.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                            if (encounterDirector.isFairRelocation(tx, tz, playerX, playerZ, camFwdX, camFwdZ, minSafeDist = 2.7f)) {
                                k.teleportCooldown = 11.5f
                                k.floorIndex = nearTable.floorIndex
                                k.groundY = floorBaseY(nearTable.floorIndex)
                                k.x = tx
                                k.z = tz
                                k.state = if (encounterDirector.canEnterActiveChase(k, killers, difficulty)) KillerAiState.CHASE else KillerAiState.APPROACH
                                k.lastKnownPlayerGrid = playerCell
                                k.lastKnownPlayerFloorGrid = playerFloorGrid
                                k.chaseMemoryTimer = 6.5f
                                emitSpatialSound(GameSoundEvent.KILLER_CUE_DOLL, k.x, k.z)
                                showBanner("STITCHED POPPET SPRANG FROM UNDER THE TABLE!", 2.2f)
                            }
                        }
                    }
                    if (dist3d < 6.5f && k.state == KillerAiState.CHASE) {
                        killerSpeedBonus = 1.18f
                    }
                }
                KillerType.THE_SHROUD -> {
                    if (dist3d < 10.5f && k.phoneAmbushTimer <= 0f && k.state != KillerAiState.CHASE && k.state != KillerAiState.ATTACK && !isHiding) {
                        k.phoneAmbushTimer = 14f
                        emitLocalSound(GameSoundEvent.KILLER_CUE_PHONE_RING)
                        subtitleSpeaker = k.type.displayName
                        subtitleText = "*RING... RING...* Did you check the porch lock before walking upstairs?"
                        subtitleTimer = 3.2f
                        k.state = if (encounterDirector.canEnterActiveChase(k, killers, difficulty)) {
                            KillerAiState.CHASE
                        } else {
                            KillerAiState.APPROACH
                        }
                        k.lastKnownPlayerGrid = playerCell
                        k.lastKnownPlayerFloorGrid = playerFloorGrid
                        k.chaseMemoryTimer = 7.5f
                    }
                }
                KillerType.LEATHERFACE -> {
                    if (hasLos && k.state == KillerAiState.CHASE && dist3d < 10f) {
                        killerSpeedBonus = 1.20f
                    }
                }
                KillerType.VALAK -> {
                    // Haunted Apparition: Severe static + vanishes cleanly into RETREAT if approached directly!
                    if (dist3d < 9.5f) {
                        val vProx = ((9.5f - dist3d) / 8.0f).coerceIn(0f, 1f)
                        targetEmf = maxOf(targetEmf, 0.35f + vProx * 0.65f)
                        targetPurpleShift = maxOf(targetPurpleShift, 0.30f + vProx * 0.65f)
                        if (dist3d < 4.2f && inPlayerView && k.teleportCooldown <= 0f && !isHiding) {
                            k.teleportCooldown = 7.5f
                            emitLocalSound(GameSoundEvent.KILLER_CUE_STATIC)
                            val fairSpot = PathfinderSteering.pickFairVantageCell(
                                floors, playerFloor, playerCell, camFwdX, camFwdZ, 4, 7, rng
                            )
                            if (fairSpot != null) {
                                val wx = (fairSpot.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                                val wz = (fairSpot.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                                if (encounterDirector.isFairRelocation(wx, wz, playerX, playerZ, camFwdX, camFwdZ)) {
                                    k.floorIndex = fairSpot.floorIndex
                                    k.groundY = floorBaseY(fairSpot.floorIndex)
                                    k.x = wx
                                    k.z = wz
                                    k.state = KillerAiState.RETREAT
                                    k.retreatTimer = 2.0f
                                    k.behindTrapArmed = true
                                    showBanner("BODYCAM STATIC SURGE — VEILED SISTER VANISHED INTO THE MIST!", 2.2f)
                                }
                            }
                        }
                    }
                }
                KillerType.JASON_VOORHEES -> {
                    if (dist3d < 8.4f && blackoutTimer < 1.2f) {
                        blackoutTimer = 3.4f
                    }
                    if (k.state == KillerAiState.CHASE && (blackoutFactor > 0.2f || dist3d < 8.8f)) {
                        killerSpeedBonus = 1.28f
                    }
                }
                KillerType.ANNABELLE, KillerType.OLD_MARTHA -> {
                    // Don't Look Away rule with strict fair-relocation guarantee (never pops right in front of nose)
                    if (inPlayerView) {
                        k.watchingFrozenTimer = 0.25f
                        k.wasWatchedLastTick = true
                    } else if (k.wasWatchedLastTick && !isHiding && k.teleportCooldown <= 0f && dist3d > 2.4f) {
                        k.wasWatchedLastTick = false
                        k.teleportCooldown = 2.1f
                        val kInit = worldToGrid(k.x, k.z)
                        var curCell = FloorGridPos(k.floorIndex, kInit.x, kInit.z)
                        for (hop in 0 until 2) {
                            val stepCell = CorridorNavigation.nextStepTowardMultiFloor(floors, stairConnections, curCell, playerFloorGrid)
                            if (stepCell != null && stepCell != playerFloorGrid && doors[stepCell]?.isSolidNow != true) {
                                val hopX = (stepCell.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                                val hopZ = (stepCell.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                                if (encounterDirector.isFairRelocation(hopX, hopZ, playerX, playerZ, camFwdX, camFwdZ, minSafeDist = 2.6f)) {
                                    curCell = stepCell
                                } else break
                            } else break
                        }
                        k.floorIndex = curCell.floorIndex
                        k.groundY = floorBaseY(curCell.floorIndex)
                        k.x = (curCell.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                        k.z = (curCell.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                        emitSpatialSound(GameSoundEvent.KILLER_CUE_MUSIC_BOX, k.x, k.z)
                        k.behindTrapArmed = true
                    } else if (!inPlayerView) {
                        k.wasWatchedLastTick = false
                    }
                }
            }

            // Perception: Stealth, Lighting, Noise & Crouching Sensitivity
            val baseSight = k.type.detectionRange * difficulty.detectMult * behavior.lightSensitivityMult
            val effectiveSightRange = when {
                isHiding && !flashlightOn -> 0f
                isHiding && flashlightOn -> 6.8f
                flashlightOn -> baseSight
                isCrouching -> baseSight * behavior.crouchStealthBonus
                else -> baseSight * 0.70f
            }

            val inSpawnGrace = elapsedTime < 15.0f && gameMode != GameMode.HORROR_SHOOTER
            if (k.type == KillerType.STITCHED_DOLL && dist3d < 9.5f && !stitchedCueShown && !isHiding) {
                stitchedCueShown = true
                showBanner("SMALL STALKER! AIM DOWN + STROBE!", 2.8f)
            }
            val spottedPlayer = (!inSpawnGrace || dist3d < 4.5f) && hasLos && dist3d <= effectiveSightRange
            val heardPlayer = (!inSpawnGrace || dist3d < 5.5f) &&
                (!isHiding || (!activelyHoldingBreath && playerNoiseRadius > 0.1f)) &&
                dist3d <= (playerNoiseRadius * behavior.noiseSensitivityMult)

            if (k.avoidDoorTimer > 0f) {
                k.avoidDoorTimer = (k.avoidDoorTimer - dt).coerceAtLeast(0f)
                if (k.avoidDoorTimer <= 0f) {
                    k.avoidDoorPos = null
                    k.avoidDoorFloorPos = null
                }
            }

            if (spottedPlayer && k.state != KillerAiState.ATTACK && k.state != KillerAiState.RETREAT) {
                val closeOrAggressive = dist3d < 7.2f || !behavior.freezeWhenObservedAfar || !inPlayerView
                if (k.state != KillerAiState.CHASE && k.state != KillerAiState.DOOR_SIEGE) {
                    emitSpatialSound(GameSoundEvent.CHASE_STINGER, k.x, k.z)
                    emitKillerSignatureCue(k.type, k.x, k.z)
                    triggerKillerSpeechLocked(k, k.type.spotDialogues, urgent = false)
                    if (k.type.causesBlackout && blackoutTimer <= 0f) {
                        blackoutTimer = 3.4f
                    }
                }
                if (closeOrAggressive && encounterDirector.canEnterActiveChase(k, killers, difficulty)) {
                    k.state = KillerAiState.CHASE
                } else if (k.state != KillerAiState.OBSERVE) {
                    k.state = if (dist3d > 8.5f && behavior.archetype == HorrorArchetype.SILENT_STALKER) {
                        KillerAiState.STALK
                    } else {
                        KillerAiState.APPROACH
                    }
                }
                k.siegeDoorPos = null
                k.siegeDoorFloorPos = null
                k.avoidDoorPos = null
                k.avoidDoorFloorPos = null
                k.avoidDoorTimer = 0f
                k.lastKnownPlayerGrid = playerCell
                k.lastKnownPlayerFloorGrid = playerFloorGrid
                k.chaseMemoryTimer = 7.2f
            } else if (heardPlayer && k.state != KillerAiState.CHASE && k.state != KillerAiState.ATTACK && k.state != KillerAiState.DOOR_SIEGE) {
                k.state = KillerAiState.INVESTIGATE_SOUND
                k.lastKnownPlayerGrid = playerCell
                k.lastKnownPlayerFloorGrid = playerFloorGrid
                k.stateTimer = 6.2f
                k.searchSweepsLeft = 1
            }

            if (dist3d < 8.8f && k.dialogueCooldown <= 0f && k.state != KillerAiState.DOOR_SIEGE) {
                triggerKillerSpeechLocked(k, k.type.stalkDialogues, urgent = false)
                k.dialogueCooldown = 9.5f + rng.nextFloat() * 7.5f
            }

            if (dist3d < 11.5f && k.cueCooldown <= 0f) {
                emitKillerSignatureCue(k.type, k.x, k.z)
                k.cueCooldown = 5.5f + rng.nextFloat() * 5.0f
            }

            // If frozen by signature mechanic (Art doorway freeze / Michael flashlight beam / Annabelle watched), hold eerily still
            if (k.watchingFrozenTimer > 0f) {
                k.lungeAmount = (k.lungeAmount - dt * 3f).coerceAtLeast(0f)
                continue
            }

            val killerCell = worldToGrid(k.x, k.z)
            val killerFloorGrid = FloorGridPos(k.floorIndex, killerCell.x, killerCell.z)
            val activeAvoidFloorDoor = if (k.avoidDoorTimer > 0f) k.avoidDoorFloorPos else null
            var moveSpeed = k.type.baseSpeed * difficulty.speedMult * killerSpeedBonus
            var destFloorCell: FloorGridPos? = null

            // Check telegraphed melee ATTACK trigger when close enough with unobstructed LOS
            if ((k.state == KillerAiState.CHASE || k.state == KillerAiState.APPROACH || k.state == KillerAiState.STALK) &&
                dy < 1.35f && dist < 1.52f && k.attackCooldown <= 0f && invulnTimer <= 0f && (!isHiding || flashlightOn) &&
                CorridorNavigation.hasLineOfSightMultiFloor(floors, stairConnections, doors, k.floorIndex, k.x, k.z, playerFloor, playerX, playerZ)
            ) {
                k.state = KillerAiState.ATTACK
                k.attackWindupTimer = if (oneHitJumpscareEnabled) {
                    (behavior.attackWindupSec * 0.62f).coerceAtLeast(0.14f)
                } else {
                    behavior.attackWindupSec
                }
                k.lungeAmount = 1.0f
                emitKillerSignatureCue(k.type, k.x, k.z)
            }

            when (k.state) {
                KillerAiState.DOOR_SIEGE -> {
                    anyChasing = true
                    moveSpeed = 0f
                    k.walkPhase += dt * 5.5f
                    val siegePos = k.siegeDoorFloorPos
                    val door = siegePos?.let { doors[it] }
                    if (door == null || door.isBroken || door.isOpen) {
                        k.siegeDoorPos = null
                        k.siegeDoorFloorPos = null
                        k.state = if (encounterDirector.canEnterActiveChase(k, killers, difficulty)) KillerAiState.CHASE else KillerAiState.APPROACH
                        k.lastKnownPlayerGrid = playerCell
                        k.lastKnownPlayerFloorGrid = playerFloorGrid
                        k.chaseMemoryTimer = 6.0f
                    } else {
                        door.activeSiegeTimer = 1.6f
                        val dwx = (door.gridPos.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                        val dwz = (door.gridPos.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE

                        if (!k.triedHandle) {
                            k.triedHandle = true
                            door.shakeAmount = 0.75f
                            emitSpatialSound(GameSoundEvent.DOOR_HANDLE_RATTLE, dwx, dwz)
                            triggerKillerSpeechLocked(k, k.type.doorSiegeDialogues, urgent = false)
                            k.doorBangTimer = 0.85f
                        } else if (k.fakeSilenceTimer > 0f) {
                            k.fakeSilenceTimer -= dt
                            if (k.fakeSilenceTimer <= 0f) {
                                if (rng.nextFloat() < 0.45f) {
                                    val altStep = CorridorNavigation.nextStepTowardMultiFloor(
                                        floors, stairConnections, killerFloorGrid, playerFloorGrid, avoidDoor = door.floorGridPos
                                    )
                                    if (altStep != null) {
                                        k.state = KillerAiState.SEARCH
                                        k.siegeDoorPos = null
                                        k.siegeDoorFloorPos = null
                                        k.avoidDoorPos = door.gridPos
                                        k.avoidDoorFloorPos = door.floorGridPos
                                        k.avoidDoorTimer = 9.0f
                                        k.lastKnownPlayerGrid = playerCell
                                        k.lastKnownPlayerFloorGrid = playerFloorGrid
                                        k.stateTimer = 8.5f
                                        k.searchSweepsLeft = 2
                                        doorsSurvivedCount += 1
                                        onAchievementUnlocked(AchievementId.BARRICADE_SURVIVOR)
                                        showBanner("IT STOPPED BANGING... FOOTSTEPS CIRCLING AROUND!", 2.8f)
                                    } else {
                                        k.doorBangTimer = 0.35f
                                    }
                                } else {
                                    k.doorBangTimer = 0.25f
                                }
                            }
                        } else {
                            k.doorBangTimer -= dt
                            if (k.doorBangTimer <= 0f) {
                                k.doorBangCount += 1
                                k.lungeAmount = 0.95f
                                door.shakeAmount = 1.0f
                                door.siegeHitsTaken += 1
                                // Meaningful breach pace: un-planked ~6–8s, barricaded/planked ~12–16s
                                val dmg = k.type.doorBreakPower * difficulty.doorDamageMult * (if (door.isBarricaded) 0.34f else 0.62f)
                                door.durability = (door.durability - dmg).coerceAtLeast(0f)

                                emitSpatialSound(GameSoundEvent.DOOR_BANG, dwx, dwz)
                                spawnDoorSplintersLocked(dwx, dwz, door.baseY, count = 6)
                                if (door.durability < door.maxDurability * 0.65f && door.durability > 0f) {
                                    emitSpatialSound(GameSoundEvent.WOOD_CRACK, dwx, dwz)
                                }
                                if (dist3d < 6.5f) {
                                    shakeTimer = shakeTimer.coerceAtLeast(0.24f)
                                }

                                if (door.durability <= 0f) {
                                    door.isBroken = true
                                    door.isOpen = true
                                    door.isLocked = false
                                    door.isBarricaded = false
                                    emitSpatialSound(GameSoundEvent.DOOR_SMASH, dwx, dwz)
                                    emitSpatialSound(GameSoundEvent.CHASE_STINGER, dwx, dwz)
                                    spawnDoorSplintersLocked(dwx, dwz, door.baseY, count = 18)
                                    shakeTimer = 0.65f
                                    showBanner("${k.type.displayName} SMASHED THROUGH THE DOOR!", 3.2f)
                                    k.siegeDoorPos = null
                                    k.siegeDoorFloorPos = null
                                    k.state = KillerAiState.CHASE
                                    k.lastKnownPlayerGrid = playerCell
                                    k.lastKnownPlayerFloorGrid = playerFloorGrid
                                    k.chaseMemoryTimer = 7.5f
                                } else if (k.doorBangCount == 3 && rng.nextFloat() < 0.55f) {
                                    k.fakeSilenceTimer = 2.4f
                                } else {
                                    k.doorBangTimer = (1.15f + rng.nextFloat() * 0.45f) / difficulty.speedMult
                                }
                            }
                        }
                    }
                }
                KillerAiState.ATTACK -> {
                    anyChasing = true
                    moveSpeed = k.type.chaseSpeed * 0.45f * difficulty.speedMult
                    k.attackWindupTimer -= dt
                    k.lungeAmount = 1.0f
                    if (k.attackWindupTimer <= 0f) {
                        val hitDist = hypot(playerX - k.x, playerZ - k.z)
                        val hitDy = kotlin.math.abs(playerGroundY - k.groundY)
                        if (hitDy < 1.35f && hitDist < 1.68f && k.attackCooldown <= 0f && invulnTimer <= 0f && (!isHiding || flashlightOn) &&
                            CorridorNavigation.hasLineOfSightMultiFloor(floors, stairConnections, doors, k.floorIndex, k.x, k.z, playerFloor, playerX, playerZ)
                        ) {
                            if (isHiding) {
                                isHiding = false
                                hideSpotType = HideSpotType.NONE
                                playerX = preHideX
                                playerZ = preHideZ
                                playerFloor = preHideFloor
                                playerGroundY = preHideGroundY
                                hidingCellPos = null
                            }
                            val instantFatal = isOneHitActive()
                            health = if (instantFatal) 0 else (health.coerceAtMost(2) - 1).coerceAtLeast(0)
                            // Hard/Nightmare (or forced 1-HIT) = instant 1.2s 3D lunge jumpscare; Easy/Normal = 2-hit grace + adrenaline burst!
                            k.attackCooldown = 9.0f
                            invulnTimer = 2.8f
                            ambushCooldownTimer = 4.5f
                            hurtFlashAlpha = 0.88f
                            shakeTimer = 0.85f
                            jumpscareKiller = k.type
                            triggerKillerSpeechLocked(k, k.type.attackDialogues, urgent = true)

                            if (health <= 0) {
                                died = true
                                jumpscareTimer = 1.25f
                                jumpscareDuration = 1.25f
                                emitLocalSound(GameSoundEvent.JUMPSCARE_FATAL)
                            } else {
                                jumpscareTimer = 0.65f
                                jumpscareDuration = 0.65f
                                adrenalineBoostTimer = 2.8f
                                stamina = 1.0f
                                k.state = KillerAiState.RETREAT
                                k.retreatTimer = 5.0f
                                k.behindTrapArmed = true
                                val escapeSpot = PathfinderSteering.pickFairVantageCell(
                                    floors, playerFloor, playerCell, camFwdX, camFwdZ, 5, 9, rng
                                )
                                if (escapeSpot != null) {
                                    val wx = (escapeSpot.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                                    val wz = (escapeSpot.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                                    if (encounterDirector.isFairRelocation(wx, wz, playerX, playerZ, camFwdX, camFwdZ, minSafeDist = 5.0f)) {
                                        k.floorIndex = escapeSpot.floorIndex
                                        k.groundY = floorBaseY(escapeSpot.floorIndex)
                                        k.x = wx
                                        k.z = wz
                                    }
                                }
                                emitLocalSound(GameSoundEvent.PLAYER_HIT)
                                showBanner("INJURED! ADRENALINE SURGE — RUN! (1 HIT LEFT)", 2.8f)
                            }
                            publishHudLocked()
                        } else {
                            // Player dodged, slammed a door, or sprinted clear of the windup!
                            k.state = KillerAiState.RECOVER
                            k.recoverTimer = 0.55f
                        }
                    }
                }
                KillerAiState.OBSERVE -> {
                    moveSpeed = 0f
                    k.walkPhase += dt * 1.4f
                    if (k.observeTimer <= 0f) {
                        k.state = if (dist3d < 7.5f && encounterDirector.canEnterActiveChase(k, killers, difficulty)) {
                            KillerAiState.APPROACH
                        } else {
                            KillerAiState.STALK
                        }
                        k.lastKnownPlayerGrid = playerCell
                        k.lastKnownPlayerFloorGrid = playerFloorGrid
                    }
                }
                KillerAiState.STALK -> {
                    moveSpeed = k.type.baseSpeed * behavior.stalkSpeedMult * difficulty.speedMult * killerSpeedBonus
                    val target = k.lastKnownPlayerFloorGrid ?: playerFloorGrid
                    destFloorCell = PathfinderSteering.computeSteerTarget(
                        k, floors, stairConnections, doors, killerFloorGrid, target, activeAvoidFloorDoor
                    )?.nextFloorCell
                    if (dist3d < 6.4f && hasLos && !isHiding) {
                        k.state = if (encounterDirector.canEnterActiveChase(k, killers, difficulty)) {
                            KillerAiState.CHASE
                        } else {
                            KillerAiState.APPROACH
                        }
                        k.chaseMemoryTimer = 7.2f
                    } else if (killerFloorGrid == target && !hasLos) {
                        k.state = KillerAiState.SEARCH
                        k.stateTimer = 5.5f
                        k.searchSweepsLeft = 2
                    }
                }
                KillerAiState.APPROACH -> {
                    moveSpeed = k.type.baseSpeed * behavior.approachSpeedMult * difficulty.speedMult * killerSpeedBonus
                    val target = k.lastKnownPlayerFloorGrid ?: playerFloorGrid
                    destFloorCell = PathfinderSteering.computeSteerTarget(
                        k, floors, stairConnections, doors, killerFloorGrid, target, activeAvoidFloorDoor
                    )?.nextFloorCell
                    if (hasLos && !isHiding && dist3d < 6.2f && encounterDirector.canEnterActiveChase(k, killers, difficulty)) {
                        k.state = KillerAiState.CHASE
                        k.chaseMemoryTimer = 7.0f
                    } else if (killerFloorGrid == target) {
                        k.state = KillerAiState.SEARCH
                        k.stateTimer = 5.5f
                        k.searchSweepsLeft = 2
                    }
                }
                KillerAiState.CHASE -> {
                    anyChasing = true
                    moveSpeed = k.type.chaseSpeed * difficulty.speedMult * killerSpeedBonus
                    k.chaseMemoryTimer -= dt
                    if (hasLos && !isHiding && dy < 1.35f) {
                        val sep = PathfinderSteering.computeSeparationForce(k, killers)
                        val dirToPlayerX = dx / dist.coerceAtLeast(0.01f)
                        val dirToPlayerZ = dz / dist.coerceAtLeast(0.01f)
                        val steerX = dirToPlayerX + sep.first * 0.45f
                        val steerZ = dirToPlayerZ + sep.second * 0.45f
                        val sLen = hypot(steerX, steerZ).coerceAtLeast(0.01f)
                        val stepX = (steerX / sLen) * moveSpeed * dt
                        val stepZ = (steerZ / sLen) * moveSpeed * dt
                        val nextCell = worldToGrid(k.x + stepX, k.z + stepZ)
                        val blockingDoor = doors[FloorGridPos(k.floorIndex, nextCell.x, nextCell.z)]?.takeIf { it.isSolidNow }
                        if (blockingDoor != null) {
                            handleKillerAtDoorLocked(k, blockingDoor, aggressive = true)
                        } else if (tryMoveKillerSlideLocked(k, stepX, stepZ)) {
                            val (nf, ngY) = resolveElevationAndFloor(k.floorIndex, k.x, k.z)
                            k.floorIndex = nf
                            k.groundY = ngY
                            k.walkPhase += dt * 11.2f
                        } else {
                            destFloorCell = PathfinderSteering.computeSteerTarget(
                                k, floors, stairConnections, doors, killerFloorGrid, playerFloorGrid, activeAvoidFloorDoor
                            )?.nextFloorCell
                        }
                    } else {
                        val target = k.lastKnownPlayerFloorGrid ?: playerFloorGrid
                        destFloorCell = PathfinderSteering.computeSteerTarget(
                            k, floors, stairConnections, doors, killerFloorGrid, target, activeAvoidFloorDoor
                        )?.nextFloorCell
                        if (killerFloorGrid == target || k.chaseMemoryTimer <= 0f) {
                            k.state = KillerAiState.SEARCH
                            k.stateTimer = 5.5f
                            k.searchSweepsLeft = 2
                            val sweepGrid = CorridorNavigation.pickNearbySearchCell(floorGrid(target.floorIndex), target.gridPos, 2, rng)
                            k.lastKnownPlayerGrid = sweepGrid
                            k.lastKnownPlayerFloorGrid = FloorGridPos(target.floorIndex, sweepGrid.x, sweepGrid.z)
                            k.targetGrid = null
                            k.targetFloorGrid = null
                            if (dist3d < 6.5f) closeCalls++
                        }
                    }
                }
                KillerAiState.SEARCH, KillerAiState.INVESTIGATE_SOUND -> {
                    moveSpeed = k.type.baseSpeed * 1.24f * difficulty.speedMult
                    k.stateTimer -= dt
                    val target = k.lastKnownPlayerFloorGrid
                    if (target == null || k.stateTimer <= 0f) {
                        k.state = KillerAiState.RETURN_TO_PATROL
                        k.targetGrid = null
                        k.targetFloorGrid = k.homePatrolPos ?: CorridorNavigation.pickRandomWalkableMultiFloor(floors, rng)
                    } else if (killerFloorGrid == target) {
                        if (k.searchSweepsLeft > 0) {
                            k.searchSweepsLeft -= 1
                            // Check nearby hiding locker/table cell if Ghostface or searching!
                            val hideSpotNear = (lockers + underTables).firstOrNull {
                                it.floorIndex == target.floorIndex &&
                                    hypot((it.x - target.x).toFloat(), (it.z - target.z).toFloat()) <= 3.5f
                            }
                            val nextSweep = if (hideSpotNear != null && k.searchSweepsLeft == 1) {
                                hideSpotNear
                            } else {
                                val sweepGrid = CorridorNavigation.pickNearbySearchCell(floorGrid(target.floorIndex), target.gridPos, 2, rng)
                                FloorGridPos(target.floorIndex, sweepGrid.x, sweepGrid.z)
                            }
                            k.lastKnownPlayerGrid = nextSweep.gridPos
                            k.lastKnownPlayerFloorGrid = nextSweep
                            k.stateTimer = k.stateTimer.coerceAtLeast(3.5f)
                            destFloorCell = PathfinderSteering.computeSteerTarget(
                                k, floors, stairConnections, doors, killerFloorGrid, nextSweep, activeAvoidFloorDoor
                            )?.nextFloorCell
                        } else {
                            k.state = KillerAiState.RETURN_TO_PATROL
                            k.targetGrid = null
                            k.targetFloorGrid = k.homePatrolPos ?: CorridorNavigation.pickRandomWalkableMultiFloor(floors, rng)
                        }
                    } else {
                        destFloorCell = PathfinderSteering.computeSteerTarget(
                            k, floors, stairConnections, doors, killerFloorGrid, target, activeAvoidFloorDoor
                        )?.nextFloorCell
                        if (destFloorCell == null && activeAvoidFloorDoor != null) {
                            k.avoidDoorPos = null
                            k.avoidDoorFloorPos = null
                            k.avoidDoorTimer = 0f
                            destFloorCell = PathfinderSteering.computeSteerTarget(
                                k, floors, stairConnections, doors, killerFloorGrid, target, null
                            )?.nextFloorCell
                        }
                    }
                }
                KillerAiState.RETREAT -> {
                    moveSpeed = k.type.baseSpeed * behavior.retreatSpeedMult * difficulty.speedMult
                    val retreatTarget = k.targetFloorGrid ?: k.homePatrolPos ?: CorridorNavigation.pickRandomWalkableMultiFloor(floors, rng)
                    k.targetFloorGrid = retreatTarget
                    destFloorCell = PathfinderSteering.computeSteerTarget(
                        k, floors, stairConnections, doors, killerFloorGrid, retreatTarget, activeAvoidFloorDoor
                    )?.nextFloorCell
                    if (k.fakeRetreatPending && k.retreatTimer < 0.9f && dist3d < 10.5f && !isHiding) {
                        // Fake retreat surprise ambush (Art the Clown / Pennywise)
                        k.fakeRetreatPending = false
                        k.state = KillerAiState.APPROACH
                        k.lastKnownPlayerGrid = playerCell
                        k.lastKnownPlayerFloorGrid = playerFloorGrid
                        emitKillerSignatureCue(k.type, k.x, k.z)
                    } else if (k.retreatTimer <= 0f || killerFloorGrid == retreatTarget) {
                        k.fakeRetreatPending = false
                        k.state = KillerAiState.RETURN_TO_PATROL
                        k.targetFloorGrid = k.homePatrolPos ?: CorridorNavigation.pickRandomWalkableMultiFloor(floors, rng)
                    }
                }
                KillerAiState.RETURN_TO_PATROL -> {
                    moveSpeed = k.type.baseSpeed * difficulty.speedMult
                    val anchor = k.targetFloorGrid ?: k.homePatrolPos ?: CorridorNavigation.pickRandomWalkableMultiFloor(floors, rng)
                    k.targetFloorGrid = anchor
                    destFloorCell = PathfinderSteering.computeSteerTarget(
                        k, floors, stairConnections, doors, killerFloorGrid, anchor, activeAvoidFloorDoor
                    )?.nextFloorCell
                    if (killerFloorGrid == anchor || destFloorCell == null) {
                        k.state = KillerAiState.PATROL
                        k.targetFloorGrid = null
                        k.targetGrid = null
                    }
                }
                KillerAiState.AMBUSH_WAIT, KillerAiState.IDLE -> {
                    moveSpeed = 0f
                    k.stateTimer -= dt
                    if (dist3d < 5.0f && !isHiding && hasLos) {
                        k.state = if (encounterDirector.canEnterActiveChase(k, killers, difficulty)) KillerAiState.CHASE else KillerAiState.APPROACH
                        k.lastKnownPlayerGrid = playerCell
                        k.lastKnownPlayerFloorGrid = playerFloorGrid
                        k.chaseMemoryTimer = 6.5f
                        emitSpatialSound(GameSoundEvent.CHASE_STINGER, k.x, k.z)
                        triggerKillerSpeechLocked(k, k.type.spotDialogues, urgent = false)
                    } else if (k.stateTimer <= 0f) {
                        k.state = KillerAiState.PATROL
                    }
                }
                KillerAiState.PATROL -> {
                    // Intelligent Hunters inspect recent opened-door / sprint clue trails!
                    val clue = if (behavior.investigateOpenedDoors) {
                        encounterDirector.consumeNearestRecentClue(killerFloorGrid)
                    } else null
                    if (clue != null) {
                        k.state = KillerAiState.INVESTIGATE_SOUND
                        k.lastKnownPlayerGrid = clue.pos.gridPos
                        k.lastKnownPlayerFloorGrid = clue.pos
                        k.stateTimer = 7.0f
                        k.searchSweepsLeft = 1
                    } else {
                        if (k.targetFloorGrid == null || killerFloorGrid == k.targetFloorGrid) {
                            val patTarget = if (rng.nextFloat() < 0.42f) {
                                playerFloorGrid
                            } else {
                                CorridorNavigation.pickRandomWalkableMultiFloor(floors, rng)
                            }
                            k.targetFloorGrid = patTarget
                            k.targetGrid = patTarget.gridPos
                        }
                        val tFloor = k.targetFloorGrid!!
                        destFloorCell = PathfinderSteering.computeSteerTarget(
                            k, floors, stairConnections, doors, killerFloorGrid, tFloor, activeAvoidFloorDoor
                        )?.nextFloorCell ?: PathfinderSteering.computeSteerTarget(
                            k, floors, stairConnections, doors, killerFloorGrid, tFloor, null
                        )?.nextFloorCell
                    }
                }
                KillerAiState.CREEPY_IDLE, KillerAiState.SUSPICIOUS, KillerAiState.STUNNED, KillerAiState.RECOVER -> {}
            }

            if (destFloorCell != null && moveSpeed > 0f) {
                val doorAtStep = doors[destFloorCell]?.takeIf { it.isSolidNow }
                if (doorAtStep != null) {
                    handleKillerAtDoorLocked(k, doorAtStep, aggressive = k.state == KillerAiState.CHASE)
                } else {
                    val stairTransitionSc = if (destFloorCell.floorIndex != k.floorIndex) {
                        stairAt(k.floorIndex, killerCell.x, killerCell.z)
                    } else null
                    val (tx, tz) = if (stairTransitionSc != null) {
                        val climbDirSign = if (k.floorIndex == stairTransitionSc.lowerFloorIndex) 1f else -1f
                        ((stairTransitionSc.x + 0.5f + stairTransitionSc.climbDirX * 0.65f * climbDirSign) * CorridorMeshBuilder.CELL_SIZE) to
                            ((stairTransitionSc.z + 0.5f + stairTransitionSc.climbDirZ * 0.65f * climbDirSign) * CorridorMeshBuilder.CELL_SIZE)
                    } else {
                        ((destFloorCell.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE) to
                            ((destFloorCell.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE)
                    }
                    val sep = PathfinderSteering.computeSeparationForce(k, killers)
                    val mx = (tx - k.x) + sep.first * 0.32f
                    val mz = (tz - k.z) + sep.second * 0.32f
                    val mdist = hypot(mx, mz)
                    if (mdist > 0.04f) {
                        val step = (moveSpeed * dt).coerceAtMost(mdist)
                        val nx = k.x + (mx / mdist) * step
                        val nz = k.z + (mz / mdist) * step
                        if (!collidesWithWorld(nx, nz, 0.28f, k.floorIndex)) {
                            k.x = nx
                            k.z = nz
                        } else {
                            tryMoveKillerSlideLocked(k, (mx / mdist) * step, (mz / mdist) * step)
                        }
                        val (nf, ngY) = resolveElevationAndFloor(k.floorIndex, k.x, k.z)
                        k.floorIndex = nf
                        k.groundY = ngY
                        k.walkPhase += dt * (if (k.state == KillerAiState.CHASE) 11.2f else 6.0f)

                        val targetMoveYaw = Math.toDegrees(atan2(mx.toDouble(), mz.toDouble())).toFloat()
                        k.yawDeg = smoothAngleDeg(k.yawDeg, targetMoveYaw, dt * (if (k.state == KillerAiState.CHASE) 360f else 220f))
                    }
                }
            } else {
                val faceYaw = Math.toDegrees(atan2((playerX - k.x).toDouble(), (playerZ - k.z).toDouble())).toFloat()
                k.yawDeg = smoothAngleDeg(k.yawDeg, faceYaw, dt * 180f)
            }

            // Anti-stuck monitoring & corner snag recovery
            PathfinderSteering.updateStuckRecovery(
                killer = k,
                dt = dt,
                isTryingToMove = moveSpeed > 0.2f && destFloorCell != null,
                floors = floors,
                rng = rng,
                isFreeCell = { cx, cz, fIdx -> !collidesWithWorld(cx, cz, 0.28f, fIdx) }
            )

            // Procedural neck & head tracking toward player when nearby and not stunned
            val toPlayerYaw = Math.toDegrees(atan2((playerX - k.x).toDouble(), (playerZ - k.z).toDouble())).toFloat()
            val relHeadYaw = if (k.state != KillerAiState.STUNNED && k.state != KillerAiState.RECOVER && dist3d < 15f) {
                wrapAngleDeg(toPlayerYaw - k.yawDeg).coerceIn(-55f, 55f)
            } else 0f
            val toPlayerPitch = if (k.state != KillerAiState.STUNNED && k.state != KillerAiState.RECOVER && dist3d < 15f) {
                Math.toDegrees(atan2((playerGroundY - k.groundY).toDouble(), dist.coerceAtLeast(0.4f).toDouble())).toFloat().coerceIn(-25f, 25f)
            } else 0f
            k.headYawDeg += (relHeadYaw - k.headYawDeg) * (dt * 7f).coerceAtMost(1f)
            k.headPitchDeg += (toPlayerPitch - k.headPitchDeg) * (dt * 7f).coerceAtMost(1f)

            // Realistic attack lunge buildup
            val targetLunge = if (k.state == KillerAiState.ATTACK || (k.state == KillerAiState.CHASE && dist3d < 3.4f)) {
                if (k.state == KillerAiState.ATTACK) 1f else ((3.4f - dist3d) / 2.2f).coerceIn(0f, 1f)
            } else 0f
            k.lungeAmount += (targetLunge - k.lungeAmount) * (dt * 8f).coerceAtMost(1f)
        }

        // Spatial 3D killer footsteps!
        if (nearestDist < 10.5f) {
            killerStepAccum += dt * (if (anyChasing) 3.2f else 1.7f)
            if (killerStepAccum >= 1f) {
                killerStepAccum -= 1f
                emitSpatialSound(GameSoundEvent.KILLER_FOOTSTEP, nearestKillerX, nearestKillerZ)
            }
        }

        if (wasBeingChased && !anyChasing && !died) closeCalls++
        wasBeingChased = anyChasing

        val rawDread = ((12.5f - nearestDist) / 10.5f).coerceIn(0f, 1f)
        val targetDread = if (anyChasing) rawDread.coerceAtLeast(0.55f) else rawDread * 0.75f
        dreadLevel += (targetDread - dreadLevel) * (dt * 4.5f).coerceAtMost(1f)

        // EMF Proximity Interference within 8m + Dynamic Blood-Red Ambush & Purple Strobe Shifts!
        if (nearestDist < 8.0f) {
            val proximityEmf = ((8.0f - nearestDist) / 7.0f).coerceIn(0f, 0.85f)
            targetEmf = maxOf(targetEmf, proximityEmf)
        }
        if (anyChasing && nearestDist < 7.8f) {
            val chaseRed = ((7.8f - nearestDist) / 6.5f).coerceIn(0.22f, 0.82f)
            targetRedShift = maxOf(targetRedShift, chaseRed)
        }
        if (level.theme == CorridorTheme.NIGHT_SHIFT_HOSPITAL || level.theme == CorridorTheme.BLACKWOOD_FACILITY_MANSION) {
            val hospStrobe = 0.25f + 0.35f * sin(elapsedTime * 5.2f)
            targetRedShift = maxOf(targetRedShift, hospStrobe.coerceIn(0f, 0.65f))
        }
        if ((level.levelNumber == 20 || level.levelNumber == 24) && hallucinationCooldown <= 0f && nearestDist < 12f) {
            hallucinationCooldown = 9.5f + rng.nextFloat() * 5.5f
            val ghostX = playerX - camFwdX * 3.8f + (rng.nextFloat() - 0.5f) * 2.2f
            val ghostZ = playerZ - camFwdZ * 3.8f + (rng.nextFloat() - 0.5f) * 2.2f
            emitSpatialSound(
                if (level.levelNumber == 20) GameSoundEvent.KILLER_CUE_CLAW else GameSoundEvent.EERIE_WHISPER,
                ghostX,
                ghostZ
            )
        }
        emfGlitchLevel += (targetEmf - emfGlitchLevel) * (dt * 5.5f).coerceAtMost(1f)
        if (level.levelNumber == 11 && gauntletZoneForRow(playerCell.z) == 4) {
            targetRedShift = maxOf(targetRedShift, 0.48f)
            targetPurpleShift = maxOf(targetPurpleShift, 0.42f)
        }
        val targetTeal = when {
            level.theme == CorridorTheme.FOGGY_LIGHTHOUSE -> {
                val stairsBoost = if (playerCell.z in 6..10) 0.72f else 0.42f
                stairsBoost + (if (beaconActivated) 0.18f else 0f)
            }
            level.theme == CorridorTheme.COASTAL_DOCKYARD && playerCell.z >= 12 -> 0.34f
            else -> 0f
        }
        tealMistFactor += (targetTeal - tealMistFactor) * (dt * 3.0f).coerceAtMost(1f)
        nightmareRedFactor += (targetRedShift - nightmareRedFactor) * (dt * 3.8f).coerceAtMost(1f)
        nightmarePurpleFactor += (targetPurpleShift - nightmarePurpleFactor) * (dt * 4.2f).coerceAtMost(1f)
    }

    private fun handleKillerAtDoorLocked(k: KillerEntity, door: DoorEntity, aggressive: Boolean) {
        val dwx = (door.gridPos.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
        val dwz = (door.gridPos.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
        if (!door.isLocked && !door.isBarricaded) {
            // Unlocked door: monster pushes it open and enters!
            door.isOpen = true
            door.shakeAmount = if (aggressive) 0.8f else 0.25f
            emitSpatialSound(if (aggressive) GameSoundEvent.DOOR_BANG else GameSoundEvent.DOOR_CREAK, dwx, dwz)
        } else {
            // Locked or Barricaded door: start terrifying DOOR_SIEGE!
            k.state = KillerAiState.DOOR_SIEGE
            k.siegeDoorPos = door.gridPos
            k.siegeDoorFloorPos = door.floorGridPos
            k.triedHandle = false
            k.doorBangCount = 0
            k.fakeSilenceTimer = 0f
            k.doorBangTimer = 0.5f
        }
    }

    private fun triggerKillerSpeechLocked(killer: KillerEntity, lines: List<String>, urgent: Boolean) {
        if (lines.isEmpty()) return
        val line = lines[rng.nextInt(lines.size)]
        subtitleSpeaker = killer.type.displayName
        subtitleText = line
        subtitleTimer = 3.8f
        onKillerDialogue(killer.type, line, urgent)
    }

    private fun emitKillerSignatureCue(type: KillerType, wx: Float, wz: Float) {
        val ev = when (type) {
            KillerType.SAW_MIME -> GameSoundEvent.KILLER_CUE_SAW
            KillerType.SANTA_MIME -> GameSoundEvent.KILLER_CUE_CHAINSAW
            KillerType.RED_CLOWN -> GameSoundEvent.KILLER_CUE_CLOWN
            KillerType.FURNACE_CLAW -> GameSoundEvent.KILLER_CUE_CLAW
            KillerType.HOLLOW_MASK -> GameSoundEvent.KILLER_CUE_BREATH
            KillerType.STITCHED_DOLL -> GameSoundEvent.KILLER_CUE_DOLL
            KillerType.THE_SHROUD -> GameSoundEvent.KILLER_CUE_SHROUD
            KillerType.LEATHERFACE -> GameSoundEvent.KILLER_CUE_CHAINSAW
            KillerType.VALAK -> GameSoundEvent.KILLER_CUE_STATIC
            KillerType.JASON_VOORHEES -> GameSoundEvent.KILLER_CUE_BREATH
            KillerType.ANNABELLE -> GameSoundEvent.KILLER_CUE_MUSIC_BOX
            KillerType.OLD_MARTHA -> GameSoundEvent.KILLER_CUE_MUSIC_BOX
        }
        emitSpatialSound(ev, wx, wz)
    }

    private fun emitLocalSound(event: GameSoundEvent) {
        onSoundEvent(SpatialSoundEvent(event, pan = 0f, volume = 1f))
    }

    private fun emitSpatialSound(event: GameSoundEvent, wx: Float, wz: Float) {
        val dx = wx - playerX
        val dz = wz - playerZ
        val dist = hypot(dx, dz)
        val rightX = -cos(playerYaw)
        val rightZ = sin(playerYaw)
        val pan = if (dist > 0.15f) ((dx * rightX + dz * rightZ) / dist).coerceIn(-1f, 1f) else 0f
        val vol = (1f / (1f + dist * 0.14f)).coerceIn(0.18f, 1f)
        onSoundEvent(SpatialSoundEvent(event, pan = pan, volume = vol))
    }

    fun captureRenderState(): RenderFrameState {
        synchronized(lock) {
            val bobY = if (!isHiding && isGrounded) sin(headBobPhase) * (if (isCrouching) 0.03f else 0.058f) else 0f
            val shakeX = if (shakeTimer > 0f) (rng.nextFloat() - 0.5f) * 0.24f * shakeTimer else 0f
            val shakeY = if (shakeTimer > 0f) (rng.nextFloat() - 0.5f) * 0.22f * shakeTimer else 0f
            val chaseRoll = if (wasBeingChased && !isHiding) sin(headBobPhase * 0.5f) * 0.032f else 0f

            // Doorway Peek lateral camera lean (clamped against solid walls so camera never clips!)
            var peekOffX = 0f
            var peekOffZ = 0f
            if (kotlin.math.abs(smoothPeek) > 0.01f && !isHiding) {
                val rightX = -cos(playerYaw)
                val rightZ = sin(playerYaw)
                val maxLean = 0.54f * smoothPeek
                for (step in 1..4) {
                    val frac = step / 4f
                    val tx = playerX + rightX * maxLean * frac
                    val tz = playerZ + rightZ * maxLean * frac
                    if (!collidesWithWorld(tx, tz, 0.22f)) {
                        peekOffX = rightX * maxLean * frac
                        peekOffZ = rightZ * maxLean * frac
                    } else break
                }
            }
            val totalRoll = chaseRoll - smoothPeek * 0.13f

            val flicker = when {
                strobeFlashAlpha > 0.1f -> 2.8f
                emfGlitchLevel > 0.22f || battery < 0.18f || dreadLevel > 0.72f -> {
                    val f = sin(elapsedTime * 38f) * sin(elapsedTime * 21f)
                    val dropThresh = if (emfGlitchLevel > 0.45f) 0.35f else 0.62f
                    if (f > dropThresh) (0.36f - emfGlitchLevel * 0.22f).coerceAtLeast(0.14f) else 1.08f
                }
                else -> 1.12f
            }

            val maxLights = graphicsQuality.maxPointLights
            val lights = ArrayList<ActiveLight>(maxLights)
            if (activeFlareTimer > 0f) {
                lights.add(ActiveLight(activeFlareX, activeFlareY + 0.47f, activeFlareZ, 2.2f))
            }
            val camRefY = playerGroundY + eyeHeight
            lampPositions
                .sortedBy { ln ->
                    val dx = ln.x - playerX
                    val dy = ln.y - camRefY
                    val dz = ln.z - playerZ
                    dx * dx + dy * dy + dz * dz
                }
                .take((maxLights - lights.size).coerceAtLeast(0))
                .forEach { ln ->
                    val wave = sin(elapsedTime * ln.flickerRate + ln.phase) * sin(elapsedTime * 2.1f + ln.phase)
                    val flick = if (wave > 0.78f) 0.55f else 1.15f
                    lights.add(ActiveLight(ln.x, ln.y, ln.z, flick))
                }

            val doorList = ArrayList<DoorRenderData>(doors.size)
            for (d in doors.values) {
                if (d.isBroken) continue
                val sx = if (d.shakeAmount > 0.01f) (rng.nextFloat() - 0.5f) * 0.16f * d.shakeAmount else 0f
                val sz = if (d.shakeAmount > 0.01f) (rng.nextFloat() - 0.5f) * 0.16f * d.shakeAmount else 0f
                doorList.add(
                    DoorRenderData(
                        gridX = d.gridPos.x,
                        gridZ = d.gridPos.z,
                        spansAlongX = d.spansAlongX,
                        openAngleDeg = d.openAngleDeg,
                        isDamaged = d.isDamaged,
                        isBarricaded = d.isBarricaded,
                        shakeOffsetX = sx,
                        shakeOffsetZ = sz,
                        baseY = d.baseY
                    )
                )
            }

            val particleCount = graphicsQuality.maxParticles.coerceAtMost(particles.size)
            val billboards = ArrayList<BillboardRenderData>(
                killers.size + items.size + documentNodes.size + breakers.size + medkits.size + batteries.size + lampPositions.size + balloons.size + particleCount + 4
            )

            // 0. Third-Person Tight Zoomed Over-the-Shoulder 3D Female Survivor & Real-Time 3D Camera-Lock Jumpscares
            val jumpscareActiveNow = jumpscareTimer > 0f && jumpscareKiller != null
            val isThirdPersonActive = cameraMode == CameraMode.THIRD_PERSON && !isHiding && !binocularsActive && !jumpscareActiveNow
            val pGx = (playerX / CorridorMeshBuilder.CELL_SIZE).toInt()
            val pGz = (playerZ / CorridorMeshBuilder.CELL_SIZE).toInt()
            val onStair = stairAt(playerFloor, pGx, pGz) != null
            var finalCamX = playerX + peekOffX + shakeX
            var finalCamY = playerGroundY + eyeHeight + verticalY + bobY + shakeY
            var finalCamZ = playerZ + peekOffZ
            var finalCamYaw = playerYaw
            var finalCamPitch = playerPitch
            var finalRoll = totalRoll - moveRightInput * 0.045f
            val emfFlicker = if (emfGlitchLevel > 0.14f && rng.nextFloat() < emfGlitchLevel * 0.28f) 0.30f else 1.0f
            var finalFlashlightIntensity = (flicker * emfFlicker + flareFlashAlpha * 1.9f)

            if (jumpscareActiveNow) {
                val activeJumper = killers.firstOrNull { it.type == jumpscareKiller }
                    ?: killers.minByOrNull { hypot(it.x - playerX, it.z - playerZ) }
                if (activeJumper != null) {
                    activeJumper.lungeAmount = 1.25f
                    val dx = playerX - activeJumper.x
                    val dz = playerZ - activeJumper.z
                    val d = hypot(dx, dz).coerceAtLeast(0.01f)
                    val offsetBack = 0.94f
                    val jShakeX = (rng.nextFloat() - 0.5f) * 0.14f
                    val jShakeY = (rng.nextFloat() - 0.5f) * 0.14f
                    finalCamX = activeJumper.x + (dx / d) * offsetBack + jShakeX
                    finalCamZ = activeJumper.z + (dz / d) * offsetBack
                    finalCamY = activeJumper.groundY + 1.44f + jShakeY
                    finalCamYaw = atan2(activeJumper.x - finalCamX, activeJumper.z - finalCamZ)
                    finalCamPitch = 0.05f
                    finalRoll = sin(elapsedTime * 42f) * 0.16f
                    finalFlashlightIntensity = 2.6f
                }
            }
            val characters3d = ArrayList<Character3DRenderData>(killers.size + 1)

            if (isThirdPersonActive) {
                val fwdX = sin(playerYaw)
                val fwdZ = cos(playerYaw)
                val rightX = -cos(playerYaw)
                val rightZ = sin(playerYaw)
                // Clean over-the-shoulder framing (auto-pulls to eyes if a wall is behind the player so head never blocks view!)
                val idealBack = 1.62f
                val idealRight = 0.44f
                var safeBack = 0f
                var safeRight = 0f
                for (step in 1..10) {
                    val frac = step / 10f
                    val tx = playerX - fwdX * (idealBack * frac) + rightX * (idealRight * frac)
                    val tz = playerZ - fwdZ * (idealBack * frac) + rightZ * (idealRight * frac)
                    if (!collidesWithWorld(tx, tz, 0.24f, playerFloor)) {
                        safeBack = idealBack * frac
                        safeRight = idealRight * frac
                    } else break
                }
                if (safeBack >= 0.90f) {
                    finalCamX = playerX - fwdX * safeBack + rightX * safeRight + peekOffX * 0.50f + shakeX
                    finalCamZ = playerZ - fwdZ * safeBack + rightZ * safeRight + peekOffZ * 0.50f
                    val maxCamY = playerGroundY + CorridorMeshBuilder.WALL_HEIGHT + (if (onStair) 1.35f else -0.30f)
                    finalCamY = (playerGroundY + eyeHeight + 0.22f + verticalY + bobY * 0.35f + shakeY).coerceAtMost(maxCamY)

                    val moveMag = hypot(moveForwardInput, moveRightInput)
                    val isRunning = sprintHeld && moveMag > 0.1f && !isCrouching
                    val playerYawDeg = Math.toDegrees(playerYaw.toDouble()).toFloat()
                    val survClip = when {
                        isRunning -> CharacterAnimClip.CHASE
                        moveMag > 0.08f -> CharacterAnimClip.PATROL
                        else -> CharacterAnimClip.IDLE
                    }
                    characters3d.add(
                        Character3DRenderData(
                            isSurvivor = true,
                            survivorGender = protagonistGender,
                            x = playerX,
                            y = playerGroundY + verticalY,
                            z = playerZ,
                            yawDeg = playerYawDeg,
                            headPitchDeg = Math.toDegrees(playerPitch.toDouble()).toFloat().coerceIn(-25f, 25f),
                            tiltDeg = -moveRightInput * 3.8f,
                            clip = survClip,
                            animTimeSec = elapsedTime,
                            chaseFactor = if (isRunning) 0.9f else if (moveMag > 0.08f) 0.45f else 0f,
                            emissiveBoost = 0.10f,
                            groundY = playerGroundY,
                            scale = if (isCrouching) 0.74f else 1.0f
                        )
                    )
                }
            }
            if (level.levelNumber == 11) {
                // Moored Rescue Speedboat at Extraction Pier 4!
                val boatX = (exitPos.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val boatZ = (exitPos.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val boatBy = floorBaseY(exitPos.floorIndex)
                billboards.add(
                    BillboardRenderData(
                        kind = BillboardKind.BOAT,
                        x = boatX,
                        y = boatBy + 0.32f + sin(elapsedTime * 2.0f) * 0.06f,
                        z = boatZ,
                        width = 2.05f,
                        height = 1.48f,
                        emissiveBoost = if (items.isEmpty()) 0.72f else 0.34f,
                        groundY = boatBy
                    )
                )
            }

            // 1. Genuine 3D Rigged Skeletal Killers (Zero 2D Billboard Cutouts)
            for (k in killers) {
                val clip = when (k.state) {
                    KillerAiState.IDLE, KillerAiState.CREEPY_IDLE, KillerAiState.OBSERVE -> CharacterAnimClip.IDLE
                    KillerAiState.AMBUSH_WAIT, KillerAiState.SUSPICIOUS, KillerAiState.STALK -> CharacterAnimClip.STALK
                    KillerAiState.PATROL, KillerAiState.RETURN_TO_PATROL, KillerAiState.RETREAT -> CharacterAnimClip.PATROL
                    KillerAiState.INVESTIGATE_SOUND, KillerAiState.SEARCH, KillerAiState.APPROACH -> CharacterAnimClip.APPROACH
                    KillerAiState.CHASE -> CharacterAnimClip.CHASE
                    KillerAiState.ATTACK -> CharacterAnimClip.ATTACK
                    KillerAiState.DOOR_SIEGE -> CharacterAnimClip.DOOR_SIEGE
                    KillerAiState.STUNNED, KillerAiState.RECOVER -> CharacterAnimClip.STUNNED
                }
                val activeClip = if (k.lungeAmount > 0.55f || (jumpscareActiveNow && jumpscareKiller == k.type)) {
                    CharacterAnimClip.ATTACK
                } else clip
                characters3d.add(
                    Character3DRenderData(
                        isSurvivor = false,
                        killerType = k.type,
                        x = k.x,
                        y = k.groundY,
                        z = k.z,
                        yawDeg = k.yawDeg,
                        headYawDeg = k.headYawDeg,
                        headPitchDeg = k.headPitchDeg,
                        tiltDeg = CorridorNavigation.killerTiltDeg(k),
                        clip = activeClip,
                        animTimeSec = k.animTimeSec,
                        chaseFactor = when (k.state) {
                            KillerAiState.CHASE, KillerAiState.ATTACK, KillerAiState.DOOR_SIEGE -> 1f
                            KillerAiState.INVESTIGATE_SOUND, KillerAiState.SEARCH, KillerAiState.APPROACH -> 0.45f
                            else -> 0.15f
                        },
                        lungeAmount = k.lungeAmount,
                        emissiveBoost = if (k.state == KillerAiState.CHASE || k.state == KillerAiState.DOOR_SIEGE) 0.16f else 0.08f,
                        groundY = k.groundY,
                        scale = 1f
                    )
                )
            }

            // 2. Hanging Lamps / Lanterns
            for (ln in lampPositions) {
                val baseY = floorBaseY(ln.floorIndex)
                billboards.add(
                    BillboardRenderData(
                        kind = BillboardKind.LAMP,
                        x = ln.x,
                        y = baseY + CorridorMeshBuilder.WALL_HEIGHT - 0.62f,
                        z = ln.z,
                        width = 0.56f,
                        height = 0.62f,
                        emissiveBoost = 1.15f,
                        groundY = baseY
                    )
                )
            }

            // 3. Escape Objectives (Floating Paper Boats in Derry Rainstorm Ch 15 & Ep 7!)
            val isBoatLevel = level.levelNumber == 15 || level.levelNumber == 24
            val itemKind = if (isBoatLevel) BillboardKind.PAPER_BOAT else BillboardKind.ITEM
            for (item in items) {
                val ix = (item.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val iz = (item.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val baseY = floorBaseY(item.floorIndex)
                val floatY = if (isBoatLevel) {
                    baseY + 0.28f + sin(elapsedTime * 2.8f + item.x) * 0.05f
                } else {
                    baseY + 0.82f + sin(elapsedTime * 3.1f + item.x + item.z) * 0.12f
                }
                billboards.add(
                    BillboardRenderData(
                        kind = itemKind,
                        x = ix, y = floatY, z = iz,
                        width = if (isBoatLevel) 0.78f else 0.66f,
                        height = if (isBoatLevel) 0.62f else 0.66f,
                        emissiveBoost = 0.95f,
                        groundY = baseY
                    )
                )
            }

            // 3b. Ep 3 Storm Drains ('W'), Ep 4/5 Mannequins ('Q'), Ep 4 Security CCTV Console ('T')
            for (w in stormDrains) {
                val wx = (w.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val wz = (w.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val baseY = floorBaseY(w.floorIndex)
                billboards.add(
                    BillboardRenderData(
                        kind = BillboardKind.STORM_DRAIN,
                        x = wx, y = baseY + 0.44f, z = wz,
                        width = 1.05f, height = 0.82f,
                        emissiveBoost = 0.65f,
                        groundY = baseY
                    )
                )
            }
            for (q in mannequins) {
                val qx = (q.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val qz = (q.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val baseY = floorBaseY(q.floorIndex)
                val nearDist = hypot(qx - playerX, qz - playerZ)
                billboards.add(
                    BillboardRenderData(
                        kind = BillboardKind.MANNEQUIN,
                        x = qx, y = baseY, z = qz,
                        width = 0.92f, height = 1.82f,
                        tiltDeg = if (nearDist < 6.5f) sin(elapsedTime * 3.5f + q.x) * 4.5f else 0f,
                        emissiveBoost = 0.25f,
                        groundY = baseY
                    )
                )
            }
            for (t in cctvMonitors) {
                val tx = (t.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val tz = (t.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val baseY = floorBaseY(t.floorIndex)
                billboards.add(
                    BillboardRenderData(
                        kind = BillboardKind.CCTV_MONITOR,
                        x = tx, y = baseY + 0.88f, z = tz,
                        width = 1.12f, height = 0.94f,
                        emissiveBoost = 0.85f,
                        groundY = baseY
                    )
                )
            }

            // 4. Collectible Lore Documents ('N')
            for (docPos in documentNodes.keys) {
                val dx = (docPos.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val dz = (docPos.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val baseY = floorBaseY(docPos.floorIndex)
                val floatY = baseY + 0.72f + sin(elapsedTime * 2.4f + docPos.x) * 0.08f
                billboards.add(
                    BillboardRenderData(
                        kind = BillboardKind.DOCUMENT,
                        x = dx, y = floatY, z = dz,
                        width = 0.54f, height = 0.62f, emissiveBoost = 0.88f,
                        groundY = baseY
                    )
                )
            }

            // 5. Power Breakers ('G')
            for (br in breakers) {
                val bx = (br.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val bz = (br.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val baseY = floorBaseY(br.floorIndex)
                billboards.add(
                    BillboardRenderData(
                        kind = BillboardKind.BREAKER,
                        x = bx, y = baseY + 1.15f, z = bz,
                        width = 0.56f, height = 0.66f, emissiveBoost = 0.65f,
                        groundY = baseY
                    )
                )
            }

            // 6. Medkits, Batteries, Active Flare, Red Balloons
            for (m in medkits) {
                val mx = (m.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val mz = (m.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val baseY = floorBaseY(m.floorIndex)
                billboards.add(
                    BillboardRenderData(
                        kind = BillboardKind.MEDKIT,
                        x = mx, y = baseY + 0.62f + sin(elapsedTime * 2.6f + m.x) * 0.08f, z = mz,
                        width = 0.56f, height = 0.56f, emissiveBoost = 0.78f,
                        groundY = baseY
                    )
                )
            }
            for (c in batteries) {
                val cx = (c.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val cz = (c.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val baseY = floorBaseY(c.floorIndex)
                billboards.add(
                    BillboardRenderData(
                        kind = BillboardKind.BATTERY,
                        x = cx, y = baseY + 0.62f + sin(elapsedTime * 2.8f + c.z) * 0.08f, z = cz,
                        width = 0.48f, height = 0.48f, emissiveBoost = 0.80f,
                        groundY = baseY
                    )
                )
            }
            if (activeFlareTimer > 0f) {
                billboards.add(
                    BillboardRenderData(
                        kind = BillboardKind.FLARE,
                        x = activeFlareX, y = activeFlareY, z = activeFlareZ,
                        width = 0.65f, height = 0.65f, emissiveBoost = 1.4f,
                        groundY = activeFlareY - 0.08f
                    )
                )
            }
            for (b in balloons) {
                val bx = (b.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val bz = (b.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
                val baseY = floorBaseY(b.floorIndex)
                billboards.add(
                    BillboardRenderData(
                        kind = BillboardKind.BALLOON,
                        x = bx, y = baseY + 1.08f + sin(elapsedTime * 1.9f + b.x * 2f) * 0.14f, z = bz,
                        width = 0.60f, height = 0.90f, emissiveBoost = 0.35f,
                        groundY = baseY
                    )
                )
            }

            // 7. Ambient Rain Streaks / Floating Atmospheric Dust + Flying Wood Splinters!
            val isRain = level.theme.hasRain
            for (i in 0 until particleCount) {
                val p = particles[i]
                billboards.add(
                    BillboardRenderData(
                        kind = BillboardKind.PARTICLE,
                        x = p.x,
                        y = p.y,
                        z = p.z,
                        width = if (isRain) 0.04f else 0.05f,
                        height = if (isRain) 0.42f else 0.06f,
                        emissiveBoost = if (isRain) 0.45f else 0.28f
                    )
                )
            }
            for (sp in splinters) {
                billboards.add(
                    BillboardRenderData(
                        kind = BillboardKind.PARTICLE,
                        x = sp.x,
                        y = sp.y,
                        z = sp.z,
                        width = 0.09f,
                        height = 0.22f,
                        tiltDeg = sp.life * 260f,
                        emissiveBoost = 0.18f,
                        tintR = 0.72f,
                        tintG = 0.46f,
                        tintB = 0.24f
                    )
                )
            }

            return RenderFrameState(
                level = level,
                graphicsQuality = graphicsQuality,
                camX = finalCamX,
                camY = finalCamY,
                camZ = finalCamZ,
                yaw = finalCamYaw,
                pitch = finalCamPitch,
                rollTilt = finalRoll,
                flashlightOn = flashlightOn || strobeFlashAlpha > 0.05f || flareFlashAlpha > 0.05f || jumpscareActiveNow,
                flashlightIntensity = finalFlashlightIntensity,
                nightVisionOn = nightVisionOn,
                brightnessBoost = brightnessBoost,
                dreadLevel = dreadLevel,
                blackoutFactor = blackoutFactor,
                thunderFlash = thunderFlashAlpha,
                fovSurgeDeg = smoothFovSurge,
                exitUnlocked = items.isEmpty() || gameMode == GameMode.FREE_EXPLORE,
                activeLights = lights,
                doors = doorList,
                billboards = billboards,
                characters3d = characters3d,
                protagonistGender = protagonistGender,
                nightmareRedFactor = nightmareRedFactor,
                nightmarePurpleFactor = nightmarePurpleFactor,
                tealMistFactor = tealMistFactor,
                binocularsActive = binocularsActive
            )
        }
    }

    private fun wrapAngleDeg(deg: Float): Float {
        var a = deg % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }

    private fun smoothAngleDeg(currentDeg: Float, targetDeg: Float, maxStepDeg: Float): Float {
        val diff = wrapAngleDeg(targetDeg - currentDeg)
        return currentDeg + diff.coerceIn(-maxStepDeg, maxStepDeg)
    }

    private fun spawnDoorSplintersLocked(wx: Float, wz: Float, baseY: Float, count: Int) {
        if (splinters.size > 48) return
        repeat(count) {
            splinters.add(
                SplinterParticle(
                    x = wx + (rng.nextFloat() - 0.5f) * 0.8f,
                    y = baseY + 0.7f + rng.nextFloat() * 1.4f,
                    z = wz + (rng.nextFloat() - 0.5f) * 0.8f,
                    groundY = baseY,
                    vx = (rng.nextFloat() - 0.5f) * 3.8f,
                    vy = 1.2f + rng.nextFloat() * 2.4f,
                    vz = (rng.nextFloat() - 0.5f) * 3.8f,
                    life = 0.55f + rng.nextFloat() * 0.45f
                )
            )
        }
    }

    private fun stepSplintersLocked(dt: Float) {
        var i = splinters.size - 1
        while (i >= 0) {
            val s = splinters[i]
            s.x += s.vx * dt
            s.y += s.vy * dt
            s.z += s.vz * dt
            s.vy -= 9.5f * dt
            s.life -= dt
            if (s.life <= 0f || s.y <= s.groundY + 0.05f) {
                splinters.removeAt(i)
            }
            i--
        }
    }

    /**
     * Prevents closing a door while the player overlaps its solid cell by nudging the player cleanly
     * out along the doorway passage axis. Returns false only if no safe spot is available.
     */
    private fun ensurePlayerClearOfDoorLocked(door: DoorEntity): Boolean {
        val r = 0.44f
        val dCell = door.gridPos
        val overlapsDoor = listOf(
            playerX - r to playerZ - r,
            playerX + r to playerZ - r,
            playerX - r to playerZ + r,
            playerX + r to playerZ + r
        ).any { (px, pz) ->
            (px / CorridorMeshBuilder.CELL_SIZE).toInt() == dCell.x &&
                (pz / CorridorMeshBuilder.CELL_SIZE).toInt() == dCell.z
        }
        if (!overlapsDoor) return true

        val doorCenterX = (dCell.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
        val doorCenterZ = (dCell.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
        val pushDist = CorridorMeshBuilder.CELL_SIZE * 0.5f + r + 0.10f

        val candidates = if (door.spansAlongX) {
            val preferPosZ = playerZ >= doorCenterZ
            if (preferPosZ) listOf(playerX to (doorCenterZ + pushDist), playerX to (doorCenterZ - pushDist))
            else listOf(playerX to (doorCenterZ - pushDist), playerX to (doorCenterZ + pushDist))
        } else {
            val preferPosX = playerX >= doorCenterX
            if (preferPosX) listOf((doorCenterX + pushDist) to playerZ, (doorCenterX - pushDist) to playerZ)
            else listOf((doorCenterX - pushDist) to playerZ, (doorCenterX + pushDist) to playerZ)
        }

        for ((cx, cz) in candidates) {
            if (!collidesWithWorld(cx, cz, 0.42f, door.floorIndex)) {
                playerX = cx
                playerZ = cz
                return true
            }
        }
        return false
    }

    private fun activeFloors(): List<FloorLayer> = level.effectiveFloors

    private fun floorLayer(floorIndex: Int): FloorLayer =
        activeFloors().firstOrNull { it.floorIndex == floorIndex } ?: activeFloors().first()

    private fun floorGrid(floorIndex: Int): List<String> = floorLayer(floorIndex).gridRows

    private fun floorBaseY(floorIndex: Int): Float = floorLayer(floorIndex).baseY

    private fun stairAt(floorIndex: Int, gx: Int, gz: Int): StairConnection? =
        stairConnections.firstOrNull {
            (it.lowerFloorIndex == floorIndex || it.upperFloorIndex == floorIndex) && it.x == gx && it.z == gz
        }

    private fun computeStairProgress(sc: StairConnection, wx: Float, wz: Float): Float {
        val fx = (wx / CorridorMeshBuilder.CELL_SIZE) - sc.x
        val fz = (wz / CorridorMeshBuilder.CELL_SIZE) - sc.z
        val raw = when {
            sc.climbDirZ == -1 -> 1f - fz
            sc.climbDirZ == 1 -> fz
            sc.climbDirX == 1 -> fx
            else -> 1f - fx
        }
        return raw.coerceIn(0f, 1f)
    }

    private fun resolveElevationAndFloor(floorIndex: Int, wx: Float, wz: Float): Pair<Int, Float> {
        val gx = (wx / CorridorMeshBuilder.CELL_SIZE).toInt()
        val gz = (wz / CorridorMeshBuilder.CELL_SIZE).toInt()
        val sc = stairAt(floorIndex, gx, gz)
        if (sc != null) {
            val t = computeStairProgress(sc, wx, wz)
            val elev = sc.lowerBaseY + (sc.upperBaseY - sc.lowerBaseY) * t
            val newFloor = if (t >= 0.50f) sc.upperFloorIndex else sc.lowerFloorIndex
            return newFloor to elev
        }
        return floorIndex to floorBaseY(floorIndex)
    }

    private fun tryMoveKillerSlideLocked(k: KillerEntity, dx: Float, dz: Float): Boolean {
        val r = 0.30f
        var moved = false
        val nx = k.x + dx
        if (!collidesWithWorld(nx, k.z, r, k.floorIndex)) {
            k.x = nx
            moved = true
        }
        val nz = k.z + dz
        if (!collidesWithWorld(k.x, nz, r, k.floorIndex)) {
            k.z = nz
            moved = true
        }
        return moved
    }

    private fun tryMovePlayerLocked(dx: Float, dz: Float) {
        val radius = 0.42f
        val nextX = playerX + dx
        if (!collidesWithWorld(nextX, playerZ, radius, playerFloor)) playerX = nextX
        val nextZ = playerZ + dz
        if (!collidesWithWorld(playerX, nextZ, radius, playerFloor)) playerZ = nextZ
        val (newFloor, newGroundY) = resolveElevationAndFloor(playerFloor, playerX, playerZ)
        if (newFloor != playerFloor && level.isMultiFloor) {
            val newLayer = floorLayer(newFloor)
            showBanner("FLOOR: ${newLayer.label}", 1.5f)
        }
        playerFloor = newFloor
        playerGroundY = newGroundY
    }

    private fun collidesWithWorld(wx: Float, wz: Float, r: Float, floorIndex: Int = playerFloor): Boolean {
        val centerGx = (wx / CorridorMeshBuilder.CELL_SIZE).toInt()
        val centerGz = (wz / CorridorMeshBuilder.CELL_SIZE).toInt()
        val centerSc = stairAt(floorIndex, centerGx, centerGz)
        val checks = arrayOf(
            floatArrayOf(wx - r, wz - r),
            floatArrayOf(wx + r, wz - r),
            floatArrayOf(wx - r, wz + r),
            floatArrayOf(wx + r, wz + r)
        )
        for (p in checks) {
            val gx = (p[0] / CorridorMeshBuilder.CELL_SIZE).toInt()
            val gz = (p[1] / CorridorMeshBuilder.CELL_SIZE).toInt()
            val probeFloor = if (centerSc != null) {
                val t = computeStairProgress(centerSc, p[0], p[1])
                if (t >= 0.50f) centerSc.upperFloorIndex else centerSc.lowerFloorIndex
            } else {
                floorIndex
            }
            if (!CorridorNavigation.isWalkable(floorGrid(probeFloor), gx, gz)) return true
            val door = doors[FloorGridPos(probeFloor, gx, gz)]
            if (door != null && door.isSolidNow) return true
        }
        return false
    }

    private fun findNearestInteractiveDoor(maxDist: Float): DoorEntity? {
        var best: DoorEntity? = null
        var bestDist = maxDist
        for (d in doors.values) {
            if (d.isBroken || d.floorIndex != playerFloor) continue
            val dist = distanceToCell2D(d.floorGridPos)
            if (dist < bestDist) {
                bestDist = dist
                best = d
            }
        }
        return best
    }

    private fun findNearestInList(list: List<FloorGridPos>, maxDist: Float): FloorGridPos? {
        var best: FloorGridPos? = null
        var bestD = maxDist
        for (it in list) {
            if (it.floorIndex != playerFloor) continue
            val d = distanceToCell2D(it)
            if (d < bestD) {
                bestD = d
                best = it
            }
        }
        return best
    }

    private fun distanceToCell2D(cell: FloorGridPos): Float {
        val wx = (cell.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
        val wz = (cell.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
        return hypot(wx - playerX, wz - playerZ)
    }

    private fun worldToGrid(wx: Float, wz: Float): GridPos =
        GridPos(
            (wx / CorridorMeshBuilder.CELL_SIZE).toInt().coerceIn(0, level.width - 1),
            (wz / CorridorMeshBuilder.CELL_SIZE).toInt().coerceIn(0, level.height - 1)
        )

    private fun findBestInitialYaw(rows: List<String>, gx: Int, gz: Int): Float {
        val candidates = listOf(
            Triple(1, 0, (PI / 2.0).toFloat()),
            Triple(0, 1, 0f),
            Triple(-1, 0, (-PI / 2.0).toFloat()),
            Triple(0, -1, PI.toFloat())
        )
        var bestYaw = 0f
        var bestLen = -1
        for ((dx, dz, yaw) in candidates) {
            var steps = 0
            var cx = gx + dx
            var cz = gz + dz
            while (CorridorNavigation.isWalkable(rows, cx, cz) && steps < 10) {
                steps++
                cx += dx
                cz += dz
            }
            if (steps > bestLen) {
                bestLen = steps
                bestYaw = yaw
            }
        }
        return bestYaw
    }

    private fun showBanner(msg: String, duration: Float) {
        statusBanner = msg
        statusBannerTimer = duration
    }

    private fun normalizeAngle(a: Float): Float {
        var delta = a
        while (delta > PI) delta -= (2 * PI).toFloat()
        while (delta < -PI) delta += (2 * PI).toFloat()
        return delta
    }

    private fun findConnectingStairToward(targetFloor: Int): Pair<StairConnection, Boolean>? {
        val wantUp = targetFloor > playerFloor
        val matching = stairConnections.filter {
            if (wantUp) it.lowerFloorIndex == playerFloor else it.upperFloorIndex == playerFloor
        }
        val chosen = matching.minByOrNull { sc ->
            val sx = (sc.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
            val sz = (sc.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
            hypot(sx - playerX, sz - playerZ)
        } ?: return null
        return chosen to wantUp
    }

    private fun publishHudLocked() {
        var nearestDist = 99f
        var nearestAngleDelta = 0f
        var chasing = false
        var anySiege = false
        var siegeWarning: String? = null

        var nearestKillerLabel = ""
        for (k in killers) {
            val d = hypot(hypot(k.x - playerX, k.z - playerZ), kotlin.math.abs(k.groundY - playerGroundY))
            if (d < nearestDist) {
                nearestDist = d
                nearestAngleDelta = normalizeAngle(atan2(k.x - playerX, k.z - playerZ) - playerYaw)
                nearestKillerLabel = k.type.displayName
            }
            if (k.state == KillerAiState.CHASE || k.state == KillerAiState.ATTACK) chasing = true
            if (k.state == KillerAiState.DOOR_SIEGE) {
                anySiege = true
                val sDoor = k.siegeDoorFloorPos?.let { doors[it] }
                val pct = if (sDoor != null) ((sDoor.durability / sDoor.maxDurability) * 100f).toInt().coerceIn(0, 100) else 0
                siegeWarning = "${k.type.displayName} BANGING ON DOOR! ($pct%)"
            }
        }

        val exitWx = (exitPos.x + 0.5f) * CorridorMeshBuilder.CELL_SIZE
        val exitWz = (exitPos.z + 0.5f) * CorridorMeshBuilder.CELL_SIZE
        val exitAngleDelta = normalizeAngle(atan2(exitWx - playerX, exitWz - playerZ) - playerYaw)

        val nearDoor = if (!isHiding) findNearestInteractiveDoor(2.55f) else null

        val nearCctvPos = if (!isHiding) findNearestInList(cctvMonitors, 2.45f) else null

        val (prompt, label) = when {
            isHiding -> {
                if (hideSpotType == HideSpotType.LOCKER) InteractionPromptType.LEAVE_LOCKER to "EXIT LOCKER"
                else InteractionPromptType.LEAVE_TABLE to "CRAWL OUT"
            }
            findNearestInList(items, 2.2f) != null -> InteractionPromptType.PICKUP_ITEM to "TAKE ${level.objectiveItemName}"
            findNearestInList(documentNodes.keys.toList(), 2.25f) != null -> InteractionPromptType.PICKUP_DOCUMENT to "READ CLUE FILE"
            findNearestInList(medkits, 2.2f) != null -> InteractionPromptType.PICKUP_MEDKIT to "TAKE MEDKIT"
            findNearestInList(batteries, 2.2f) != null -> InteractionPromptType.PICKUP_BATTERY to "TAKE BATTERY"
            nearCctvPos != null -> InteractionPromptType.USE_CCTV to "OPEN CCTV MONITOR"
            nearDoor != null -> InteractionPromptType.DOOR_INTERACT to (if (nearDoor.isOpen) "CLOSE DOOR" else if (nearDoor.isBarricaded) "UNBARRICADE & OPEN" else if (nearDoor.isLocked) "UNLOCK & OPEN" else "OPEN DOOR")
            findNearestInList(breakers, 2.3f) != null -> InteractionPromptType.FLIP_BREAKER to "RESET POWER BREAKER"
            exitPos.floorIndex == playerFloor && distanceToCell2D(exitPos) < 2.3f -> {
                if (items.isEmpty() || gameMode == GameMode.FREE_EXPLORE) InteractionPromptType.UNLOCK_EXIT to "ESCAPE AREA"
                else InteractionPromptType.EXIT_LOCKED to "NEED ${items.size} MORE"
            }
            findNearestInList(lockers, 2.3f) != null -> InteractionPromptType.ENTER_LOCKER to "HIDE IN LOCKER"
            findNearestInList(underTables, 2.3f) != null -> InteractionPromptType.HIDE_UNDER_TABLE to "HIDE UNDER TABLE"
            else -> InteractionPromptType.NONE to ""
        }

        val pGrid = worldToGrid(playerX, playerZ)
        val activeLayer = floorLayer(playerFloor)
        val activeGridRows = activeLayer.gridRows
        val inputMag = hypot(moveForwardInput, moveRightInput)
        val sprintTilt = if (sprintHeld && inputMag > 0.1f && !isCrouching && !isHiding) 1f else 0f

        // Compute Floating 3D Waypoint Pin (guides across floors via connecting stairs if objective/exit is upstairs/downstairs!)
        val sameFloorItem = items.filter { it.floorIndex == playerFloor }.minByOrNull { distanceToCell2D(it) }
        val targetObjective = sameFloorItem
            ?: items.minByOrNull { kotlin.math.abs(it.floorIndex - playerFloor) * 20f + distanceToCell2D(it) }
            ?: exitPos
        val stairRedirect = if (targetObjective.floorIndex != playerFloor) {
            findConnectingStairToward(targetObjective.floorIndex)
        } else null
        val wpCellX = stairRedirect?.first?.x ?: targetObjective.x
        val wpCellZ = stairRedirect?.first?.z ?: targetObjective.z
        val wpWx = (wpCellX + 0.5f) * CorridorMeshBuilder.CELL_SIZE
        val wpWz = (wpCellZ + 0.5f) * CorridorMeshBuilder.CELL_SIZE
        val wpDist = hypot(wpWx - playerX, wpWz - playerZ)
        val wpAngleDelta = normalizeAngle(atan2(wpWx - playerX, wpWz - playerZ) - playerYaw)
        val wpVisible = kotlin.math.abs(wpAngleDelta) < 1.15f
        val wpScreenX = (0.5f - (wpAngleDelta / 1.15f) * 0.44f).coerceIn(0.06f, 0.94f)
        val wpLabel = when {
            stairRedirect != null -> if (stairRedirect.second) "▲ STAIRS UP" else "▼ STAIRS DOWN"
            items.isEmpty() && level.levelNumber == 11 -> "EXTRACTION BOAT"
            items.isEmpty() -> "EXIT GATE"
            level.levelNumber == 10 && !beaconActivated && items.size <= 2 -> "BEACON LEVER"
            else -> level.objectiveItemName
        }

        // Binoculars optical target scanner (identifies killers up to 24m ahead)
        var binoInfo: String? = null
        if (binocularsActive) {
            val fwdX = sin(playerYaw)
            val fwdZ = cos(playerYaw)
            val scanned = killers
                .map { k ->
                    val dx = k.x - playerX
                    val dz = k.z - playerZ
                    val d = hypot(dx, dz)
                    val dot = (dx * fwdX + dz * fwdZ) / d.coerceAtLeast(0.01f)
                    Triple(k, d, dot)
                }
                .filter { (_, d, dot) -> d < 24f && dot > 0.88f }
                .minByOrNull { it.second }
            if (scanned != null) {
                val (k, d, _) = scanned
                val act = if (k.state == KillerAiState.CREEPY_IDLE && k.idleActivityLabel.isNotEmpty()) {
                    k.idleActivityLabel.uppercase()
                } else {
                    k.state.name
                }
                binoInfo = "${k.type.displayName} • ${(d * 1.5f).toInt()}m • $act"
            }
        }

        val stairUps = ArrayList<GridPos>()
        val stairDowns = ArrayList<GridPos>()
        if (level.isMultiFloor) {
            for (gz in activeGridRows.indices) {
                val row = activeGridRows[gz]
                for (gx in row.indices) {
                    when (row[gx]) {
                        '^' -> stairUps.add(GridPos(gx, gz))
                        'v' -> stairDowns.add(GridPos(gx, gz))
                    }
                }
            }
        }

        onHudUpdated(
            HudSnapshot(
                levelNumber = level.levelNumber,
                levelTitle = level.title,
                gameMode = gameMode,
                difficulty = difficulty,
                currentRoomName = level.roomNameAt(pGrid.x, pGrid.z, playerFloor),
                objectiveItemName = level.objectiveItemName,
                itemsCollected = totalItems - items.size,
                itemsTotal = totalItems,
                docsCollected = docsCollectedCount,
                docsTotal = totalDocuments,
                health = if (died || health <= 0) 0 else if (isOneHitActive()) 1 else health.coerceAtMost(2),
                maxHealth = if (isOneHitActive()) 1 else 2,
                stamina = stamina,
                isCrouching = isCrouching,
                isJumping = !isGrounded,
                flashlightOn = flashlightOn,
                nightVisionOn = nightVisionOn,
                battery = battery,
                strobeCooldown = strobeCooldown,
                medkitsHeld = medkitsHeld,
                flaresHeld = flaresHeld,
                isHiding = isHiding,
                hideSpotType = hideSpotType,
                dreadLevel = dreadLevel,
                isBeingChased = chasing,
                nearestKillerDistance = nearestDist,
                nearestKillerAngleDelta = nearestAngleDelta,
                exitAngleDelta = exitAngleDelta,
                nearbyDoorExists = nearDoor != null,
                nearbyDoorOpen = nearDoor?.isOpen == true,
                nearbyDoorLocked = nearDoor?.isLocked == true,
                nearbyDoorBarricaded = nearDoor?.isBarricaded == true,
                nearbyDoorBroken = nearDoor?.isBroken == true,
                nearbyDoorDurability = nearDoor?.let { ((it.durability / it.maxDurability) * 100f).toInt().coerceIn(0, 100) } ?: 100,
                barricadePlanks = barricadePlanks,
                barricadeCooldown = barricadeCooldown,
                doorSiegeActive = anySiege,
                doorSiegeWarning = siegeWarning,
                interactionPrompt = prompt,
                promptLabel = label,
                statusBanner = statusBanner,
                killerSubtitleSpeaker = subtitleSpeaker,
                killerSubtitleText = subtitleText,
                activeDocument = activeDocumentModal,
                elapsedSeconds = elapsedTime.toInt(),
                smoothTimeSec = elapsedTime,
                survivalScore = survivalScore,
                jumpscareActive = jumpscareTimer > 0f,
                jumpscareKiller = jumpscareKiller,
                hurtFlashAlpha = hurtFlashAlpha,
                strobeFlashAlpha = strobeFlashAlpha,
                thunderFlashAlpha = thunderFlashAlpha,
                blackoutFactor = blackoutFactor,
                handMoveBob = if (inputMag > 0.08f && !isHiding) sin(headBobPhase) else 0f,
                handSprintTilt = sprintTilt,
                handInteractPulse = handInteractPulse,
                handTurnSway = handTurnSway,
                escaped = escaped,
                endingType = endingType,
                died = died,
                playerGridX = pGrid.x,
                playerGridZ = pGrid.z,
                playerYaw = playerYaw,
                exitGridPos = if (exitPos.floorIndex == playerFloor) exitPos.gridPos else GridPos(-99, -99),
                remainingItemPositions = items.filter { it.floorIndex == playerFloor }.map { it.gridPos },
                documentPositions = documentNodes.keys.filter { it.floorIndex == playerFloor }.map { it.gridPos },
                medkitPositions = medkits.filter { it.floorIndex == playerFloor }.map { it.gridPos },
                batteryPositions = batteries.filter { it.floorIndex == playerFloor }.map { it.gridPos },
                lockerPositions = lockers.filter { it.floorIndex == playerFloor }.map { it.gridPos },
                underTablePositions = underTables.filter { it.floorIndex == playerFloor }.map { it.gridPos },
                doorPositions = doors.values.filter { !it.isBroken && it.floorIndex == playerFloor }.map { it.gridPos },
                closeCalls = closeCalls,
                doorsSurvivedCount = doorsSurvivedCount,
                peekAmount = smoothPeek,
                holdingBreath = isHiding && holdBreathHeld && breathGaspCooldown <= 0f && breathLevel > 0.05f,
                breathLevel = breathLevel,
                emfGlitchLevel = emfGlitchLevel,
                nightmareRedFactor = nightmareRedFactor,
                nightmarePurpleFactor = nightmarePurpleFactor,
                activeKillerCount = killers.size,
                bodycamTimeString = formatBodycamClock(elapsedTime),
                cameraMode = cameraMode,
                equippedTool = equippedTool,
                flareAmmo = flareAmmo,
                decoyBottles = decoyBottles,
                binocularsActive = binocularsActive,
                equipmentWheelOpen = equipmentWheelOpen,
                waypointLabel = wpLabel,
                waypointDistanceMeters = (wpDist * 1.55f).toInt().coerceAtLeast(1),
                waypointScreenX = wpScreenX,
                waypointVisibleInFront = wpVisible,
                tealMistFactor = tealMistFactor,
                partyTriggered = partyTriggered,
                beaconActivated = beaconActivated,
                activeZoneName = level.roomNameAt(pGrid.x, pGrid.z, playerFloor),
                binocularsTargetInfo = binoInfo,
                flareFlashAlpha = flareFlashAlpha,
                coastalMode = level.theme.isCoastal,
                currentFloorIndex = playerFloor,
                currentFloorLabel = activeLayer.label,
                isMultiFloor = level.isMultiFloor,
                activeFloorGrid = activeGridRows,
                stairUpPositions = stairUps,
                stairDownPositions = stairDowns,
                jumpscareProgress = if (jumpscareTimer > 0f && jumpscareDuration > 0f) (1f - (jumpscareTimer / jumpscareDuration)).coerceIn(0f, 1f) else 0f,
                canOpenCctv = nearCctvPos != null,
                cctvOpen = cctvOpen,
                cctvFeedIndex = cctvFeedIndex,
                cctvFeedNames = cctvFeedNames,
                cctvAnomalyFeedIndex = cctvAnomalyFeedIndex,
                cctvAnomalyMessage = cctvAnomalyMessage,
                stormDrainNearby = stormDrainNearby,
                shotgunAmmo = shotgunAmmo,
                taserCharges = taserCharges,
                taserFlashAlpha = taserFlashAlpha,
                shooterMode = gameMode == GameMode.HORROR_SHOOTER,
                killsCount = killsCount,
                killsTarget = killsTarget,
                hitMarkerAlpha = hitMarkerAlpha,
                activeKillerHpRatio = killers.minByOrNull { hypot(it.x - playerX, it.z - playerZ) }
                    ?.let { if (it.maxHp > 0) (it.hp.toFloat() / it.maxHp.toFloat()).coerceIn(0f, 1f) else 0f } ?: 0f,
                ambushCooldownActive = ambushCooldownTimer > 0f,
                nearestKillerName = nearestKillerLabel,
                nearestKillerDistanceMeters = if (nearestKillerLabel.isNotEmpty()) (nearestDist * 1.55f).toInt().coerceAtLeast(1) else 0,
                drainBoatActive = stormDrainNearby && !isHiding && items.isNotEmpty() && gameMode != GameMode.FREE_EXPLORE && drainSafeCooldown <= 0f,
                drainBoatProgress = drainPullProgress,
                drainBoatDangerEyesRed = drainEyeDangerActive,
                oneHitJumpscareActive = isOneHitActive(),
                waypointAngleDelta = wpAngleDelta
            )
        )
    }

    private fun formatBodycamClock(elapsedSec: Float): String {
        val totalSec = (2 * 3600 + (elapsedSec * 12f).toInt()).coerceAtMost(6 * 3600)
        val hours = (totalSec / 3600) % 12
        val mins = (totalSec % 3600) / 60
        val secs = totalSec % 60
        val hStr = (if (hours == 0) 12 else hours).toString().padStart(2, '0')
        val mStr = mins.toString().padStart(2, '0')
        val sStr = secs.toString().padStart(2, '0')
        return "$hStr:$mStr:$sStr AM"
    }
}
