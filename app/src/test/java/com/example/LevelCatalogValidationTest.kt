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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelCatalogValidationTest {

    @Test
    fun allPreservedContentCountsRemainIntact() {
        assertEquals(17, LevelCatalog.levels.size)
        assertEquals(11, KillerType.entries.size)
        assertEquals(35, LevelCatalog.allDocuments.size)
        assertEquals(5, GameMode.entries.size)
        assertEquals(4, Difficulty.entries.size)
        assertEquals(2, ProtagonistGender.entries.size)
        assertEquals(4, ProtagonistOutfit.entries.size)
        assertEquals(6, AchievementId.entries.size)
    }

    @Test
    fun allSeventeenBlackwoodCoastalStairwellAndUsaChaptersAreRectangularWithReachableGoals() {
        assertEquals(17, LevelCatalog.levels.size)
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
        assertTrue(rf.billboards.count { it.kind == com.example.engine.BillboardKind.KILLER } == 5)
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

        // Level 9: The Crashed Party starts in 3rd-Person with all 10 killers in CREEPY_IDLE
        sim.loadLevel(levelNumber = 9, mode = GameMode.STORY, diff = Difficulty.NORMAL, startImmediately = true)
        assertEquals(com.example.data.CameraMode.THIRD_PERSON, lastHud?.cameraMode)
        assertTrue(lastHud?.coastalMode == true)
        assertFalse(lastHud?.partyTriggered == true)
        assertEquals(10, lastHud?.activeKillerCount)
        assertTrue((lastHud?.waypointDistanceMeters ?: 0) > 0)

        // Verify 3rd-person survivor billboard is rendered
        val rfThird = sim.captureRenderState()
        assertTrue(rfThird.billboards.any { it.kind == com.example.engine.BillboardKind.SURVIVOR })

        // Toggle camera to 1st-Person and back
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
        assertEquals(com.example.data.CameraMode.THIRD_PERSON, lastHud?.cameraMode)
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
        assertTrue(rf.billboards.count { it.kind == com.example.engine.BillboardKind.KILLER } == 5)
        assertTrue(rf.billboards.any { it.groundY != 0f })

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

        // Ep 1 Costume Shop: isolated Art the Clown universe, defaults to 3rd-person OTS
        sim.loadLevel(13, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertEquals(1, lastHud?.activeKillerCount)
        assertEquals(com.example.data.CameraMode.THIRD_PERSON, lastHud?.cameraMode)
        val rf13 = sim.captureRenderState()
        assertTrue(rf13.billboards.any { it.kind == com.example.engine.BillboardKind.SURVIVOR })

        // Ep 2 Silent Night Motel: isolated Bloody Santa Art
        sim.loadLevel(14, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertEquals(1, lastHud?.activeKillerCount)
        val rf14 = sim.captureRenderState()
        assertEquals(KillerType.SANTA_MIME, rf14.billboards.first { it.kind == com.example.engine.BillboardKind.KILLER }.killerType)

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
}
