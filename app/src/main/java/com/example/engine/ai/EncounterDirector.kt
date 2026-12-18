package com.example.engine.ai

import com.example.data.Difficulty
import com.example.data.FloorGridPos
import com.example.data.KillerAiState
import com.example.engine.KillerEntity
import kotlin.math.hypot

data class EnvironmentalClue(
    val pos: FloorGridPos,
    val label: String,
    var ageSec: Float = 0f,
    val maxAgeSec: Float = 26f
)

/**
 * Global Encounter Director coordinating multi-killer fairness, Episode 10 scheduling,
 * player clue trails (opened doors / footprints), and anti-unfair-teleport guarantees.
 */
class EncounterDirector {

    private val clues = ArrayList<EnvironmentalClue>(16)

    fun reset() {
        clues.clear()
    }

    fun tick(dt: Float) {
        val it = clues.iterator()
        while (it.hasNext()) {
            val c = it.next()
            c.ageSec += dt
            if (c.ageSec >= c.maxAgeSec) it.remove()
        }
    }

    fun recordClue(pos: FloorGridPos, label: String) {
        clues.removeAll { it.pos == pos }
        if (clues.size >= 14) clues.removeAt(0)
        clues.add(EnvironmentalClue(pos = pos, label = label))
    }

    fun consumeNearestRecentClue(from: FloorGridPos, maxAge: Float = 18f): EnvironmentalClue? {
        val candidate = clues
            .filter { it.pos.floorIndex == from.floorIndex && it.ageSec <= maxAge }
            .minByOrNull { hypot((it.pos.x - from.x).toFloat(), (it.pos.z - from.z).toFloat()) }
            ?: return null
        clues.remove(candidate)
        return candidate
    }

    fun clueCount(): Int = clues.size

    /**
     * Prevents unfair AI dogpiling in multi-killer episodes (e.g. Episode 10 Blackwood Nightmare).
     * Caps simultaneous active CHASE/ATTACK pursuers while assigning secondary killers to
     * STALK, OBSERVE, or flanking APPROACH roles.
     */
    fun maxSimultaneousChasers(difficulty: Difficulty, totalKillers: Int): Int {
        if (totalKillers <= 1) return 1
        return when (difficulty) {
            Difficulty.EASY -> 1
            Difficulty.NORMAL -> 2
            Difficulty.HARD -> 2
            Difficulty.NIGHTMARE -> if (totalKillers >= 4) 3 else 2
        }
    }

    fun canEnterActiveChase(
        candidate: KillerEntity,
        allKillers: List<KillerEntity>,
        difficulty: Difficulty
    ): Boolean {
        if (candidate.state == KillerAiState.CHASE || candidate.state == KillerAiState.ATTACK) return true
        val activeChasers = allKillers.count {
            it !== candidate && (it.state == KillerAiState.CHASE || it.state == KillerAiState.ATTACK || it.state == KillerAiState.DOOR_SIEGE)
        }
        return activeChasers < maxSimultaneousChasers(difficulty, allKillers.size)
    }

    /**
     * Guarantees no monster ever pops unfairly directly in front of the player's camera.
     */
    fun isFairRelocation(
        candidateX: Float,
        candidateZ: Float,
        playerX: Float,
        playerZ: Float,
        camFwdX: Float,
        camFwdZ: Float,
        minSafeDist: Float = 4.6f
    ): Boolean {
        val dx = candidateX - playerX
        val dz = candidateZ - playerZ
        val dist = hypot(dx, dz)
        if (dist < minSafeDist) return false
        val dot = (dx * camFwdX + dz * camFwdZ) / dist.coerceAtLeast(0.01f)
        // Reject positions right inside the front camera view cone at close/mid range
        if (dot > 0.35f && dist < 8.5f) return false
        return true
    }
}
