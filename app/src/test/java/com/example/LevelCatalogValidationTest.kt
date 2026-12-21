package com.example

import com.example.data.AchievementId
import com.example.data.Difficulty
import com.example.data.FloorGridPos
import com.example.data.GameMode
import com.example.data.GridPos
import com.example.data.KillerType
import com.example.data.LevelCatalog
import com.example.data.ProtagonistGender
import com.example.data.ProtagonistOutfit
import com.example.engine.CorridorMeshBuilder
import com.example.engine.CorridorNavigation
import com.example.engine.GameSimulation
import com.example.engine.render3d.Character3DRenderData
import com.example.engine.render3d.CharacterAnimClip
import com.example.engine.render3d.MAX_SKIN_BONES
import com.example.engine.render3d.ProceduralRigFactory
import com.example.engine.render3d.PropMesh3DFactory
import com.example.engine.render3d.SkeletalAnimator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelCatalogValidationTest {

    @Test
    fun allPreservedContentCountsRemainIntact() {
        assertEquals(29, LevelCatalog.levels.size)
        assertEquals(19, LevelCatalog.classicChapters.size)
        assertEquals(10, LevelCatalog.masterEpisodes.size)
        assertEquals(12, KillerType.entries.size)
        assertEquals(60, LevelCatalog.allDocuments.size)
        assertEquals(6, GameMode.entries.size)
        assertEquals(4, Difficulty.entries.size)
        assertEquals(2, ProtagonistGender.entries.size)
        assertEquals(4, ProtagonistOutfit.entries.size)
        assertEquals(6, AchievementId.entries.size)
    }

    @Test
    fun allSeventeenBlackwoodCoastalStairwellAndUsaChaptersAreRectangularWithReachableGoals() {
        assertEquals(29, LevelCatalog.levels.size)
        for (level in LevelCatalog.levels) {
            val w = level.width
            val h = level.height
            assertTrue("Level ${level.levelNumber} width >= 11", w >= 11)
            assertTrue("Level ${level.levelNumber} height >= 11", h >= 11)

            val floors = level.effectiveFloors
            val stairs = CorridorNavigation.findStairConnections(floors)
            var playerPos: FloorGridPos? = null
            var exitPos: FloorGridPos? = null
            val items = mutableListOf<FloorGridPos>()
            val docs = mutableListOf<FloorGridPos>()
            val doors = mutableListOf<FloorGridPos>()
            val lockers = mutableListOf<FloorGridPos>()
            val tables = mutableListOf<FloorGridPos>()

            for (layer in floors) {
                assertEquals("Level ${level.levelNumber} floor ${layer.label} height", h, layer.gridRows.size)
                layer.gridRows.forEachIndexed { gz, row ->
                    assertEquals(
                        "Level ${level.levelNumber} floor ${layer.label} row $gz must match width $w",
                        w,
                        row.length
                    )
                    row.forEachIndexed { gx, c ->
                        when (c) {
                            'P' -> playerPos = FloorGridPos(layer.floorIndex, gx, gz)
                            'E' -> exitPos = FloorGridPos(layer.floorIndex, gx, gz)
                            'I' -> items.add(FloorGridPos(layer.floorIndex, gx, gz))
                            'N' -> docs.add(FloorGridPos(layer.floorIndex, gx, gz))
                            'D' -> doors.add(FloorGridPos(layer.floorIndex, gx, gz))
                            'H' -> lockers.add(FloorGridPos(layer.floorIndex, gx, gz))
                            'U' -> tables.add(FloorGridPos(layer.floorIndex, gx, gz))
                        }
                    }
                }
            }

            val start = requireNotNull(playerPos) { "Level ${level.levelNumber} missing player spawn P" }
            val exit = requireNotNull(exitPos) { "Level ${level.levelNumber} missing exit gate E" }
            assertTrue("Level ${level.levelNumber} needs at least 3 items", items.size >= 3)
            assertTrue("Level ${level.levelNumber} needs at least 2 lore documents N", docs.size >= 2)
            assertEquals("Level ${level.levelNumber} N markers should match documents list", level.documents.size, docs.size)
            assertTrue("Level ${level.levelNumber} needs at least 4 interactive doors D", doors.size >= 4)
            assertTrue("Level ${level.levelNumber} needs at least 2 lockers H", lockers.size >= 2)
            assertTrue("Level ${level.levelNumber} needs at least 1 hideable table U", tables.isNotEmpty())

            if (level.isMultiFloor) {
                assertTrue("Level ${level.levelNumber} multi-floor needs stair connections", stairs.isNotEmpty())
            }

            assertNotNull(
                "Level ${level.levelNumber} exit must be reachable from spawn",
                CorridorNavigation.nextStepTowardMultiFloor(floors, stairs, start, exit)
            )
            for (target in items + docs + doors + lockers + tables) {
                assertNotNull(
                    "Level ${level.levelNumber} cell $target must be reachable from spawn",
                    CorridorNavigation.nextStepTowardMultiFloor(floors, stairs, start, target)
                )
            }

            // Every level should generate 3D wooden doorframes (and multi-floor levels should generate 3D staircases)
            val meshes = CorridorMeshBuilder.buildLevelMeshes(level)
            assertTrue("Level ${level.levelNumber} should build doorframe geometry", meshes.doorFrames.vertexCount > 0)
            if (level.isMultiFloor) {
                assertTrue("Level ${level.levelNumber} should build 3D staircase geometry", meshes.stairs.vertexCount > 0)
            }
        }
    }

    @Test
    fun doorOrientationHandlesBothDoubleWallAndSingleWallDoorways() {
        val horizontalDoubleWall = listOf(
            "#####",
            "#...#",
            "##D##",
            "#...#",
            "#####"
        )
        assertTrue(CorridorNavigation.computeDoorSpansAlongX(horizontalDoubleWall, 2, 2))

        val verticalDoubleWall = listOf(
            "#####",
            "#.#.#",
            "#.D.#",
            "#.#.#",
            "#####"
        )
        assertFalse(CorridorNavigation.computeDoorSpansAlongX(verticalDoubleWall, 2, 2))

        // Single-wall doorway: wall on West only, open corridor on North/South -> should span X
        val singleWallWest = listOf(
            "#####",
            "#...#",
            "##D.#",
            "#...#",
            "#####"
        )
        assertTrue(CorridorNavigation.computeDoorSpansAlongX(singleWallWest, 2, 2))

        // Single-wall doorway: wall on North only, open corridor on East/West -> should span Z
        val singleWallNorth = listOf(
            "#####",
            "#...#",
            "#.#.#",
            "#.D.#",
            "#####"
        )
        assertFalse(CorridorNavigation.computeDoorSpansAlongX(singleWallNorth, 2, 3))
    }

    @Test
    fun simulationClearsInputsAndInitializesDifficultyPlanks() {
        var latestPlanks = -1
        val sim = GameSimulation(
            onSoundEvent = {},
            onKillerDialogue = { _, _, _ -> },
            onDocumentFound = {},
            onAchievementUnlocked = {},
            onHudUpdated = { hud -> latestPlanks = hud.barricadePlanks }
        )
        sim.loadLevel(1, GameMode.STORY, Difficulty.EASY)
        assertEquals(Difficulty.EASY.startPlanks, latestPlanks)

        sim.loadLevel(1, GameMode.STORY, Difficulty.HARD)
        assertEquals(Difficulty.HARD.startPlanks, latestPlanks)

        sim.moveForwardInput = 1f
        sim.moveRightInput = -0.8f
        sim.sprintHeld = true
        sim.peekInput = -1f
        sim.holdBreathHeld = true
        sim.clearMovementInputs()
        assertEquals(0f, sim.moveForwardInput, 0.0001f)
        assertEquals(0f, sim.moveRightInput, 0.0001f)
        assertEquals(0f, sim.peekInput, 0.0001f)
        assertFalse(sim.sprintHeld)
        assertFalse(sim.holdBreathHeld)

        // Step simulation a few ticks to verify no exceptions during active loop
        sim.setPaused(false)
        repeat(10) { sim.step(0.016f) }
        val renderState = sim.captureRenderState()
        assertTrue(renderState.doors.size >= 4)
    }

    @Test
    fun customNightmareSpawnsSelectedFiveKillersAndBodycamClockTicks() {
        var lastHud: com.example.data.HudSnapshot? = null
        val sim = GameSimulation(
            onSoundEvent = {},
            onKillerDialogue = { _, _, _ -> },
            onDocumentFound = {},
            onAchievementUnlocked = {},
            onHudUpdated = { hud -> lastHud = hud }
        )
        val roster = setOf(
            KillerType.SAW_MIME,
            KillerType.LEATHERFACE,
            KillerType.VALAK,
            KillerType.JASON_VOORHEES,
            KillerType.ANNABELLE
        )
        sim.loadLevel(
            levelNumber = 8,
            mode = GameMode.CUSTOM_NIGHTMARE,
            diff = Difficulty.NORMAL,
            startImmediately = true,
            customRoster = roster
        )
        assertEquals(5, lastHud?.activeKillerCount)
        assertEquals(5, lastHud?.itemsTotal)
        assertTrue(lastHud?.bodycamTimeString?.endsWith("AM") == true)

        sim.peekInput = 1f
        repeat(20) { sim.step(0.03f) }
        assertTrue((lastHud?.peekAmount ?: 0f) > 0.3f)
        val rf = sim.captureRenderState()
        assertEquals(5, rf.characters3d.count { !it.isSurvivor })
        assertTrue(rf.billboards.none { it.kind == com.example.engine.BillboardKind.KILLER })
    }

    @Test
    fun nightmarePartyCoastalCampaignSupportsThirdPersonCameraPartyTriggerFlareAndBinoculars() {
        var lastHud: com.example.data.HudSnapshot? = null
        val sim = GameSimulation(
            onSoundEvent = {},
            onKillerDialogue = { _, _, _ -> },
            onDocumentFound = {},
            onAchievementUnlocked = {},
            onHudUpdated = { hud -> lastHud = hud }
        )

        // Level 9: The Crashed Party defaults to 1st-Person VHS Bodycam with toggle to 3rd-Person survivor rig
        sim.loadLevel(levelNumber = 9, mode = GameMode.STORY, diff = Difficulty.NORMAL, startImmediately = true)
        assertEquals(com.example.data.CameraMode.FIRST_PERSON, lastHud?.cameraMode)
        assertTrue(lastHud?.coastalMode == true)
        assertFalse(lastHud?.partyTriggered == true)
        assertEquals(10, lastHud?.activeKillerCount)
        assertTrue((lastHud?.waypointDistanceMeters ?: 0) > 0)

        // Toggle camera to 3rd-Person and verify genuine 3D rigged survivor is emitted in characters3d
        sim.toggleCameraMode()
        assertEquals(com.example.data.CameraMode.THIRD_PERSON, lastHud?.cameraMode)
        val rfThird = sim.captureRenderState()
        assertTrue(rfThird.characters3d.any { it.isSurvivor })
        assertTrue(rfThird.billboards.none { it.kind == com.example.engine.BillboardKind.SURVIVOR })
        sim.toggleCameraMode()
        assertEquals(com.example.data.CameraMode.FIRST_PERSON, lastHud?.cameraMode)
        sim.toggleCameraMode()
        assertEquals(com.example.data.CameraMode.THIRD_PERSON, lastHud?.cameraMode)

        // Equip & fire Stun Flare Revolver -> triggers the crashed party & decrements ammo
        val startingAmmo = lastHud?.flareAmmo ?: 0
        assertTrue(startingAmmo > 0)
        sim.selectTool(com.example.data.EquippedTool.FLARE_REVOLVER)
        sim.useActiveTool()
        assertEquals(startingAmmo - 1, lastHud?.flareAmmo)
        assertTrue(lastHud?.partyTriggered == true)

        // Equip Binoculars -> activates 2.5x zoom scope
        sim.selectTool(com.example.data.EquippedTool.BINOCULARS)
        assertTrue(lastHud?.binocularsActive == true)

        // Level 11: Final Gauntlet renders Rescue Speedboat billboard
        sim.loadLevel(levelNumber = 11, mode = GameMode.STORY, diff = Difficulty.NORMAL, startImmediately = true)
        assertEquals(com.example.data.CameraMode.FIRST_PERSON, lastHud?.cameraMode)
        val rfGauntlet = sim.captureRenderState()
        assertTrue(rfGauntlet.billboards.any { it.kind == com.example.engine.BillboardKind.BOAT })
    }

    @Test
    fun chapter12MultiFloorStaircasesSupportUpAndDownTraversalAndKillers() {
        var lastHud: com.example.data.HudSnapshot? = null
        val sim = GameSimulation(
            onSoundEvent = {},
            onKillerDialogue = { _, _, _ -> },
            onDocumentFound = {},
            onAchievementUnlocked = {},
            onHudUpdated = { hud -> lastHud = hud }
        )
        sim.loadLevel(levelNumber = 12, mode = GameMode.STORY, diff = Difficulty.NORMAL, startImmediately = true)

        assertTrue(lastHud?.isMultiFloor == true)
        assertEquals(0, lastHud?.currentFloorIndex)
        assertEquals("1F PARLOR", lastHud?.currentFloorLabel)
        assertEquals(5, lastHud?.activeKillerCount)
        assertEquals(5, lastHud?.itemsTotal)
        assertTrue(lastHud?.stairUpPositions?.isNotEmpty() == true)
        assertTrue(lastHud?.stairDownPositions?.isNotEmpty() == true)

        // Step simulation to verify multi-floor killer AI & 3D floor-offset capture work cleanly
        repeat(25) { sim.step(0.03f) }
        val rf = sim.captureRenderState()
        assertEquals(5, rf.characters3d.count { !it.isSurvivor })
        assertTrue(rf.characters3d.any { !it.isSurvivor && it.groundY != 0f })

        // Verify multi-floor navigation pathing from 1F start -> 2F Attic Key & B1 Cellar Key
        val ch12 = LevelCatalog.getLevel(12)
        val floors = ch12.effectiveFloors
        val stairs = CorridorNavigation.findStairConnections(floors)
        assertEquals(3, stairs.size)
        val pathUp = CorridorNavigation.nextStepTowardMultiFloor(
            floors,
            stairs,
            FloorGridPos(0, 1, 1),
            FloorGridPos(1, 1, 1)
        )
        assertNotNull(pathUp)
        val pathDown = CorridorNavigation.nextStepTowardMultiFloor(
            floors,
            stairs,
            FloorGridPos(0, 1, 1),
            FloorGridPos(-1, 1, 1)
        )
        assertNotNull(pathDown)
    }

    @Test
    fun usaMultiUniverseEpisodesAnd3dSurvivorWorkCleanly() {
        // 3D Articulated Female Survivor mesh builds cleanly
        val survivorMesh = CorridorMeshBuilder.buildFemaleProtagonist3DMesh()
        assertTrue(survivorMesh.vertexCount >= 100)

        var lastHud: com.example.data.HudSnapshot? = null
        val sim = GameSimulation(
            onSoundEvent = {},
            onKillerDialogue = { _, _, _ -> },
            onDocumentFound = {},
            onAchievementUnlocked = {},
            onHudUpdated = { hud -> lastHud = hud }
        )

        // Ep 1 Costume Shop: isolated Art the Clown universe, defaults to 1st-person VHS bodycam
        sim.loadLevel(13, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertEquals(1, lastHud?.activeKillerCount)
        assertEquals(com.example.data.CameraMode.FIRST_PERSON, lastHud?.cameraMode)
        sim.toggleCameraMode()
        assertEquals(com.example.data.CameraMode.THIRD_PERSON, lastHud?.cameraMode)
        val rf13 = sim.captureRenderState()
        assertTrue(rf13.characters3d.any { it.isSurvivor })

        // Ep 2 Silent Night Motel: isolated Bloody Santa Art
        sim.loadLevel(14, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertEquals(1, lastHud?.activeKillerCount)
        val rf14 = sim.captureRenderState()
        assertEquals(KillerType.SANTA_MIME, rf14.characters3d.first { !it.isSurvivor }.killerType)

        // Ep 3 Derry Rainstorm: isolated Pennywise + Paper Boats & Storm Drains
        sim.loadLevel(15, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertEquals(1, lastHud?.activeKillerCount)
        val rf15 = sim.captureRenderState()
        assertTrue(rf15.billboards.any { it.kind == com.example.engine.BillboardKind.PAPER_BOAT })
        assertTrue(rf15.billboards.any { it.kind == com.example.engine.BillboardKind.STORM_DRAIN })

        // Ep 4 Night Shift Hospital: 2 floors + Mannequins + CCTV Monitor
        sim.loadLevel(16, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertTrue(lastHud?.isMultiFloor == true)
        val rf16 = sim.captureRenderState()
        assertTrue(rf16.billboards.any { it.kind == com.example.engine.BillboardKind.MANNEQUIN })
        assertTrue(rf16.billboards.any { it.kind == com.example.engine.BillboardKind.CCTV_MONITOR })

        // Ep 5 USA Crossover: Art + Bloody Santa + Pennywise hunt simultaneously
        sim.loadLevel(17, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertEquals(3, lastHud?.activeKillerCount)
    }

    @Test
    fun genuine3dSkeletalRigsAnimatorAnd3dPropsValidateCleanly() {
        val animator = SkeletalAnimator()
        val skinOut = FloatArray(MAX_SKIN_BONES * 16)

        for (killer in KillerType.entries) {
            val model = ProceduralRigFactory.buildKillerRig(killer)
            assertEquals(16, model.bones.size)
            assertTrue("${killer.name} should build multiple PBR primitives", model.primitives.size >= 4)
            for (prim in model.primitives) {
                assertTrue(prim.vertices.isNotEmpty())
                assertTrue(prim.indices.isNotEmpty())
            }
            for (clip in listOf(CharacterAnimClip.IDLE, CharacterAnimClip.PATROL, CharacterAnimClip.STALK, CharacterAnimClip.CHASE, CharacterAnimClip.ATTACK, CharacterAnimClip.DOOR_SIEGE, CharacterAnimClip.STUNNED)) {
                val pose = Character3DRenderData(
                    isSurvivor = false,
                    killerType = killer,
                    x = 2f, y = 0f, z = 2f,
                    yawDeg = 45f,
                    headYawDeg = 30f,
                    headPitchDeg = -10f,
                    clip = clip,
                    animTimeSec = 0.65f,
                    lungeAmount = if (clip == CharacterAnimClip.ATTACK) 0.9f else 0f
                )
                animator.computeSkinMatrices(model, pose, skinOut)
                assertTrue("Skin matrix must contain finite values", skinOut.all { it.isFinite() })
            }
        }

        for (gender in ProtagonistGender.entries) {
            val surv = ProceduralRigFactory.buildSurvivorRig(gender)
            assertEquals(16, surv.bones.size)
            assertTrue(surv.primitives.size >= 5)
            val pose = Character3DRenderData(
                isSurvivor = true,
                survivorGender = gender,
                x = 1f, y = 0f, z = 1f,
                yawDeg = 90f,
                clip = CharacterAnimClip.PATROL,
                animTimeSec = 0.4f
            )
            animator.computeSkinMatrices(surv, pose, skinOut)
            assertTrue(skinOut.all { it.isFinite() })
        }

        // Verify 3D world prop meshes replace flat billboards
        assertTrue(PropMesh3DFactory.buildMedkitMesh().vertexCount > 24)
        assertTrue(PropMesh3DFactory.buildMannequinMesh().vertexCount > 100)
        assertTrue(PropMesh3DFactory.buildStormDrainMesh().vertexCount > 100)
        assertTrue(PropMesh3DFactory.buildVolumetricConeMesh().vertexCount > 30)
    }

    @Test
    fun oldMarthaChapterAndHorrorShooterModeWorkCleanly() {
        var lastHud: com.example.data.HudSnapshot? = null
        val sim = GameSimulation(
            onSoundEvent = {},
            onKillerDialogue = { _, _, _ -> },
            onDocumentFound = {},
            onAchievementUnlocked = {},
            onHudUpdated = { hud -> lastHud = hud }
        )
        sim.loadLevel(
            levelNumber = 28,
            mode = GameMode.HORROR_SHOOTER,
            diff = Difficulty.NORMAL,
            startImmediately = true
        )
        assertTrue(lastHud?.shooterMode == true)
        assertEquals(1, lastHud?.killsTarget)
        assertEquals(0, lastHud?.killsCount)
        assertTrue((lastHud?.shotgunAmmo ?: 0) >= 10)
        assertEquals(KillerType.OLD_MARTHA, sim.captureRenderState().characters3d.first { !it.isSurvivor }.killerType)
        sim.fireActiveGun()
        assertTrue((lastHud?.shotgunAmmo ?: 0) < 18)

        // Verify Chapter 29 Blackwood Graveyard & Crypt (4 killers, Cemetery theme, loaded weapons, balloons, drains, mannequins)
        sim.loadLevel(levelNumber = 29, mode = GameMode.STORY, diff = Difficulty.NORMAL, startImmediately = true)
        assertEquals(4, lastHud?.activeKillerCount)
        assertTrue((lastHud?.shotgunAmmo ?: 0) >= 12)
        val rf29 = sim.captureRenderState()
        assertTrue(rf29.billboards.any { it.kind == com.example.engine.BillboardKind.BALLOON })
        assertTrue(rf29.billboards.any { it.kind == com.example.engine.BillboardKind.STORM_DRAIN })
        assertTrue(rf29.billboards.any { it.kind == com.example.engine.BillboardKind.MANNEQUIN })
    }
}
