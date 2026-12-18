package com.example

import com.example.data.CorridorTheme
import com.example.data.Difficulty
import com.example.data.GameMode
import com.example.data.HudSnapshot
import com.example.data.KillerType
import com.example.data.LevelCatalog
import com.example.engine.BillboardKind
import com.example.engine.CorridorNavigation
import com.example.engine.GameSimulation
import com.example.engine.render3d.CharacterAnimClip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MasterEpisodesTest {

    private fun createSim(onHud: (HudSnapshot) -> Unit = {}): GameSimulation = GameSimulation(
        onSoundEvent = { _ -> },
        onKillerDialogue = { _, _, _ -> },
        onDocumentFound = {},
        onAchievementUnlocked = {},
        onHudUpdated = onHud
    )

    @Test
    fun allTenMasterEpisodesHaveContinuousNumbersEndingSummariesAndValidMaps() {
        val episodes = LevelCatalog.masterEpisodes
        assertEquals(10, episodes.size)
        for (idx in episodes.indices) {
            val ep = episodes[idx]
            val expectedEp = idx + 1
            val expectedLevel = 18 + idx
            assertEquals(expectedEp, ep.episodeNumber)
            assertEquals(expectedLevel, ep.levelNumber)
            assertTrue(ep.endingSummary.isNotBlank())
            assertTrue(ep.nextEpisodeTeaser.isNotBlank())
            if (expectedEp < 10) {
                assertEquals(expectedEp + 1, ep.nextEpisodeNumber)
            } else {
                assertEquals(null, ep.nextEpisodeNumber)
            }
        }
    }

    @Test
    fun episode1Through5GameplayMechanicsAndMultiFloorNavigationWork() {
        var latestHud: HudSnapshot? = null
        val sim = createSim { latestHud = it }

        // Ep 1: Michael Myers starts observing (IDLE clip) on 2-floor Suburban House & Porch
        sim.loadLevel(18, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertTrue(latestHud?.isMultiFloor == true)
        assertEquals(KillerType.HOLLOW_MASK, latestHud?.let { LevelCatalog.getLevel(it.levelNumber).primaryKiller })
        val rf1Initial = sim.captureRenderState()
        assertTrue(rf1Initial.characters3d.any { !it.isSurvivor && it.killerType == KillerType.HOLLOW_MASK && it.clip == CharacterAnimClip.IDLE })
        repeat(15) { sim.step(0.03f) }
        val rf1 = sim.captureRenderState()
        assertTrue(rf1.characters3d.any { !it.isSurvivor && it.killerType == KillerType.HOLLOW_MASK })

        // Ep 2: Jason Voorhees Lakeside Camp
        sim.loadLevel(19, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertEquals(CorridorTheme.LAKESIDE_CAMP, LevelCatalog.getLevel(19).theme)
        repeat(15) { sim.step(0.03f) }

        // Ep 3: Freddy Krueger 2-floor School & Boiler Loft
        sim.loadLevel(20, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertTrue(latestHud?.isMultiFloor == true)
        assertEquals(CorridorTheme.NIGHTMARE_BOILER_SCHOOL, LevelCatalog.getLevel(20).theme)
        repeat(15) { sim.step(0.03f) }

        // Ep 4: Chucky Toy Store & House
        sim.loadLevel(21, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertEquals(CorridorTheme.TOY_STORE_HOUSE, LevelCatalog.getLevel(21).theme)
        repeat(15) { sim.step(0.03f) }

        // Ep 5: Leatherface Motel with >= 6 doors (alternate escape routes)
        sim.loadLevel(22, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        val rf5 = sim.captureRenderState()
        assertTrue("Episode 5 motel should provide >= 6 doors for parallel escape loops", rf5.doors.size >= 6)
        repeat(15) { sim.step(0.03f) }
    }

    @Test
    fun episode6Through10MechanicsCctvPaperBoatsAndFinalConvergenceWork() {
        var latestHud: HudSnapshot? = null
        val sim = createSim { latestHud = it }

        // Ep 6: Valak 2-floor Sanctuary + CCTV Console + Mannequins
        sim.loadLevel(23, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertTrue(latestHud?.isMultiFloor == true)
        val rf6 = sim.captureRenderState()
        assertTrue(rf6.billboards.any { it.kind == BillboardKind.CCTV_MONITOR })
        assertTrue(rf6.billboards.any { it.kind == BillboardKind.MANNEQUIN })
        repeat(15) { sim.step(0.03f) }

        // Ep 7: Pennywise Derry Sewer + Floating Paper Boats + Storm Drains
        sim.loadLevel(24, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        val rf7 = sim.captureRenderState()
        assertTrue(rf7.billboards.any { it.kind == BillboardKind.PAPER_BOAT })
        assertTrue(rf7.billboards.any { it.kind == BillboardKind.STORM_DRAIN })
        repeat(15) { sim.step(0.03f) }

        // Ep 8: Ghostface Intelligent Hunter
        sim.loadLevel(25, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertEquals(KillerType.THE_SHROUD, LevelCatalog.getLevel(25).primaryKiller)
        repeat(15) { sim.step(0.03f) }

        // Ep 9: Art the Clown 2-floor Abandoned Carnival
        sim.loadLevel(26, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertTrue(latestHud?.isMultiFloor == true)
        assertEquals(CorridorTheme.ABANDONED_CIRCUS, LevelCatalog.getLevel(26).theme)
        repeat(15) { sim.step(0.03f) }

        // Ep 10: Blackwood Nightmare Finale (B1 Facility + 1F Mansion, 5 coordinated killers)
        sim.loadLevel(27, GameMode.STORY, Difficulty.NORMAL, startImmediately = true)
        assertTrue(latestHud?.isMultiFloor == true)
        assertEquals(5, latestHud?.activeKillerCount)
        val ep10 = LevelCatalog.getLevel(27)
        val stairs10 = CorridorNavigation.findStairConnections(ep10.effectiveFloors)
        assertNotNull("Ep 10 must connect 1F and B1 via stairs", stairs10.firstOrNull())
        assertTrue("Ep 10 needs 2 stair connections between B1 and 1F", stairs10.size >= 2)
        repeat(25) { sim.step(0.03f) }
        val rf10 = sim.captureRenderState()
        assertEquals(5, rf10.characters3d.count { !it.isSurvivor })
        val activeChasers = rf10.characters3d.count { !it.isSurvivor && it.clip == CharacterAnimClip.CHASE }
        assertTrue("EncounterDirector limits simultaneous active chasers to <= 2", activeChasers <= 2)
    }
}
