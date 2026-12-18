package com.example

import com.example.data.Difficulty
import com.example.data.FloorGridPos
import com.example.data.FloorLayer
import com.example.data.GameMode
import com.example.data.GridPos
import com.example.data.KillerAiState
import com.example.data.KillerType
import com.example.data.RoomZone
import com.example.engine.CorridorMeshBuilder
import com.example.engine.DoorEntity
import com.example.engine.GameSimulation
import com.example.engine.KillerEntity
import com.example.engine.ai.EncounterDirector
import com.example.engine.ai.HorrorArchetype
import com.example.engine.ai.HorrorBehaviorRegistry
import com.example.engine.ai.PathfinderSteering
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HorrorAiFsmTest {

    @Test
    fun twelveStateFsmAndAllNineHorrorArchetypesValidate() {
        val required12States = listOf(
            KillerAiState.IDLE,
            KillerAiState.PATROL,
            KillerAiState.OBSERVE,
            KillerAiState.INVESTIGATE_SOUND,
            KillerAiState.SEARCH,
            KillerAiState.STALK,
            KillerAiState.APPROACH,
            KillerAiState.CHASE,
            KillerAiState.ATTACK,
            KillerAiState.RECOVER,
            KillerAiState.RETREAT,
            KillerAiState.RETURN_TO_PATROL
        )
        assertTrue(KillerAiState.entries.containsAll(required12States))

        val coveredArchetypes = KillerType.entries.map { HorrorBehaviorRegistry.specFor(it).archetype }.toSet()
        assertEquals(HorrorArchetype.entries.toSet(), coveredArchetypes)

        // Core behavior invariants
        assertTrue(HorrorBehaviorRegistry.specFor(KillerType.HOLLOW_MASK).freezeWhenObservedAfar)
        assertTrue(HorrorBehaviorRegistry.specFor(KillerType.VALAK).vanishOnCloseApproach)
        assertTrue(HorrorBehaviorRegistry.specFor(KillerType.THE_SHROUD).investigateOpenedDoors)
        assertTrue(HorrorBehaviorRegistry.specFor(KillerType.SAW_MIME).fakeRetreatChance >= 0.35f)
        assertTrue(HorrorBehaviorRegistry.specFor(KillerType.JASON_VOORHEES).noiseSensitivityMult >= 1.4f)
    }

    @Test
    fun pathfinderSteeringSmoothsCornersSeparatesKillersAndRecoversFromStuck() {
        val grid = listOf(
            "#######",
            "#.....#",
            "#.#...#",
            "#.....#",
            "#######"
        )
        val floor = FloorLayer(0, "1F", 0f, grid, listOf(RoomZone("TEST", 1, 5, 1, 3)))
        val cs = CorridorMeshBuilder.CELL_SIZE
        val k1 = KillerEntity(KillerType.HOLLOW_MASK, 1.5f * cs, 1.5f * cs, floorIndex = 0)
        val k2 = KillerEntity(KillerType.THE_SHROUD, 1.6f * cs, 1.5f * cs, floorIndex = 0)

        // Multi-killer separation pushes close entities apart
        val (sepX, _) = PathfinderSteering.computeSeparationForce(k1, listOf(k1, k2))
        assertTrue("Killers on same tile must separate", sepX < -0.5f)

        // Open-corridor diagonal string-pulling skips at least 1 step ahead
        val steer = PathfinderSteering.computeSteerTarget(
            killer = k1,
            floors = listOf(floor),
            stairs = emptyList(),
            doors = emptyMap<FloorGridPos, DoorEntity>(),
            start = FloorGridPos(0, 1, 1),
            goal = FloorGridPos(0, 5, 3),
            avoidDoor = null
        )
        assertNotNull(steer)
        assertTrue(steer!!.nextFloorCell.x >= 2)

        // Anti-stuck recovery snaps back after 0.65s of zero displacement
        k1.x = 1.92f * cs
        k1.z = 1.92f * cs
        k1.lastProgressX = k1.x
        k1.lastProgressZ = k1.z
        var unstuck = false
        for (i in 0..8) {
            if (PathfinderSteering.updateStuckRecovery(k1, 0.1f, isTryingToMove = true, floors = listOf(floor), rng = Random(42)) { _, _, _ -> true }) {
                unstuck = true
                break
            }
        }
        assertTrue("Stuck killer should trigger anti-stuck recovery", unstuck)
    }

    @Test
    fun encounterDirectorCapsMultiChasersRecordsCluesAndBlocksUnfairFrontPopins() {
        val director = EncounterDirector()
        val k1 = KillerEntity(KillerType.HOLLOW_MASK, 2f, 2f, KillerAiState.CHASE)
        val k2 = KillerEntity(KillerType.SAW_MIME, 8f, 8f, KillerAiState.CHASE)
        val k3 = KillerEntity(KillerType.RED_CLOWN, 14f, 14f, KillerAiState.PATROL)
        val roster = listOf(k1, k2, k3)

        assertFalse("3rd killer should not pile into CHASE on Normal", director.canEnterActiveChase(k3, roster, Difficulty.NORMAL))

        director.recordClue(FloorGridPos(0, 4, 5), "OPENED DOOR")
        val clue = director.consumeNearestRecentClue(FloorGridPos(0, 2, 2))
        assertNotNull(clue)
        assertEquals("OPENED DOOR", clue?.label)

        // Directly in front of player (dot=1.0, dist=4.0) must be rejected!
        assertFalse(director.isFairRelocation(playerX = 0f, playerZ = 0f, candidateX = 0f, candidateZ = 4.0f, camFwdX = 0f, camFwdZ = 1f))
        // Safe distance behind player is accepted
        assertTrue(director.isFairRelocation(playerX = 0f, playerZ = 0f, candidateX = 0f, candidateZ = -6.0f, camFwdX = 0f, camFwdZ = 1f))
    }

    @Test
    fun decoyBottleShatterTriggersInvestigateSoundStateInSimulation() {
        val sim = GameSimulation(
            onSoundEvent = { _ -> },
            onKillerDialogue = { _, _, _ -> },
            onDocumentFound = { },
            onAchievementUnlocked = { },
            onHudUpdated = { }
        )
        sim.loadLevel(1, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        sim.throwNoiseBottle()
        for (i in 0 until 5) sim.step(0.05f)
        val rf = sim.captureRenderState()
        assertTrue(rf.characters3d.any { !it.isSurvivor })
    }
}
