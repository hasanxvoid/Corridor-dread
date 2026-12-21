package com.example.engine.ai

import com.example.data.KillerType

/**
 * Distinct horror AI behavior archetypes implementing the 5+ core horror behaviors
 * across Episodes 1-10 and bonus Nightmare Hollow / Blackwood chapters.
 */
enum class HorrorArchetype {
    SILENT_STALKER,          // Ep 1 (Michael Myers): Observes from afar, freezes when directly watched, advances unseen
    SUDDEN_AMBUSH,           // Ep 2 (Jason Voorhees): Light-smashing stealth -> sudden explosive ambush sprint
    SLOW_NIGHTMARE_PURSUIT,  // Ep 3 (Freddy Krueger): Deliberate nightmare pursuit + lighting/hallucination shifts
    UNEXPECTED_HIDING_AMBUSH,// Ep 4 (Chucky / Annabelle): Hides around furniture/corners, strikes from blind spots
    DOOR_BREAKER_SIEGE,      // Ep 5 (Bloody Santa / Leatherface): Progressive door knocking -> cracking -> destruction
    HAUNTED_APPARITION,      // Ep 6 (The Nun / Valak): Flickers lights, whispers, vanishes on close approach
    PSYCHOLOGICAL_TERROR,    // Ep 7 (Pennywise): Fake footsteps, hallucination decoys, false hope traps
    INTELLIGENT_HUNTER,      // Ep 8 (Ghostface): Tracks opened doors, sound trails, locker sweeps & flanking retreats
    UNPREDICTABLE_ERRATIC    // Ep 9 (Art the Clown): Silent mime freezes, fake retreats, erratic surprise attacks
}

data class KillerBehaviorSpec(
    val archetype: HorrorArchetype,
    val freezeWhenObservedAfar: Boolean,
    val vanishOnCloseApproach: Boolean,
    val fakeRetreatChance: Float,
    val investigateOpenedDoors: Boolean,
    val stealthObserveRange: Float,
    val stalkSpeedMult: Float,
    val approachSpeedMult: Float,
    val retreatSpeedMult: Float,
    val attackWindupSec: Float,
    val recoverSec: Float,
    val lightSensitivityMult: Float,
    val noiseSensitivityMult: Float,
    val crouchStealthBonus: Float
)

object HorrorBehaviorRegistry {

    fun specFor(type: KillerType): KillerBehaviorSpec = when (type) {
        KillerType.HOLLOW_MASK -> KillerBehaviorSpec(
            archetype = HorrorArchetype.SILENT_STALKER,
            freezeWhenObservedAfar = true,
            vanishOnCloseApproach = false,
            fakeRetreatChance = 0.08f,
            investigateOpenedDoors = true,
            stealthObserveRange = 13.5f,
            stalkSpeedMult = 0.92f,
            approachSpeedMult = 1.15f,
            retreatSpeedMult = 0.85f,
            attackWindupSec = 0.34f,
            recoverSec = 1.45f,
            lightSensitivityMult = 1.12f,
            noiseSensitivityMult = 1.05f,
            crouchStealthBonus = 0.44f
        )
        KillerType.JASON_VOORHEES -> KillerBehaviorSpec(
            archetype = HorrorArchetype.SUDDEN_AMBUSH,
            freezeWhenObservedAfar = false,
            vanishOnCloseApproach = false,
            fakeRetreatChance = 0.04f,
            investigateOpenedDoors = false,
            stealthObserveRange = 12.0f,
            stalkSpeedMult = 0.88f,
            approachSpeedMult = 1.24f,
            retreatSpeedMult = 0.92f,
            attackWindupSec = 0.38f,
            recoverSec = 1.55f,
            lightSensitivityMult = 0.90f,
            noiseSensitivityMult = 1.55f,
            crouchStealthBonus = 0.40f
        )
        KillerType.FURNACE_CLAW -> KillerBehaviorSpec(
            archetype = HorrorArchetype.SLOW_NIGHTMARE_PURSUIT,
            freezeWhenObservedAfar = false,
            vanishOnCloseApproach = false,
            fakeRetreatChance = 0.16f,
            investigateOpenedDoors = true,
            stealthObserveRange = 12.5f,
            stalkSpeedMult = 0.82f,
            approachSpeedMult = 1.12f,
            retreatSpeedMult = 1.08f,
            attackWindupSec = 0.32f,
            recoverSec = 1.35f,
            lightSensitivityMult = 1.05f,
            noiseSensitivityMult = 1.12f,
            crouchStealthBonus = 0.48f
        )
        KillerType.STITCHED_DOLL -> KillerBehaviorSpec(
            archetype = HorrorArchetype.UNEXPECTED_HIDING_AMBUSH,
            freezeWhenObservedAfar = false,
            vanishOnCloseApproach = false,
            fakeRetreatChance = 0.25f,
            investigateOpenedDoors = false,
            stealthObserveRange = 10.8f,
            stalkSpeedMult = 1.05f,
            approachSpeedMult = 1.26f,
            retreatSpeedMult = 1.32f,
            attackWindupSec = 0.26f,
            recoverSec = 1.15f,
            lightSensitivityMult = 0.95f,
            noiseSensitivityMult = 1.08f,
            crouchStealthBonus = 0.50f
        )
        KillerType.ANNABELLE -> KillerBehaviorSpec(
            archetype = HorrorArchetype.UNEXPECTED_HIDING_AMBUSH,
            freezeWhenObservedAfar = true,
            vanishOnCloseApproach = false,
            fakeRetreatChance = 0.14f,
            investigateOpenedDoors = false,
            stealthObserveRange = 12.8f,
            stalkSpeedMult = 0.96f,
            approachSpeedMult = 1.20f,
            retreatSpeedMult = 1.15f,
            attackWindupSec = 0.28f,
            recoverSec = 1.25f,
            lightSensitivityMult = 1.25f,
            noiseSensitivityMult = 1.0f,
            crouchStealthBonus = 0.48f
        )
        KillerType.SANTA_MIME, KillerType.LEATHERFACE -> KillerBehaviorSpec(
            archetype = HorrorArchetype.DOOR_BREAKER_SIEGE,
            freezeWhenObservedAfar = false,
            vanishOnCloseApproach = false,
            fakeRetreatChance = 0.06f,
            investigateOpenedDoors = true,
            stealthObserveRange = 11.8f,
            stalkSpeedMult = 0.90f,
            approachSpeedMult = 1.18f,
            retreatSpeedMult = 0.90f,
            attackWindupSec = 0.40f,
            recoverSec = 1.60f,
            lightSensitivityMult = 1.0f,
            noiseSensitivityMult = 1.18f,
            crouchStealthBonus = 0.46f
        )
        KillerType.VALAK -> KillerBehaviorSpec(
            archetype = HorrorArchetype.HAUNTED_APPARITION,
            freezeWhenObservedAfar = false,
            vanishOnCloseApproach = true,
            fakeRetreatChance = 0.30f,
            investigateOpenedDoors = true,
            stealthObserveRange = 13.0f,
            stalkSpeedMult = 0.86f,
            approachSpeedMult = 1.08f,
            retreatSpeedMult = 1.38f,
            attackWindupSec = 0.34f,
            recoverSec = 1.40f,
            lightSensitivityMult = 1.18f,
            noiseSensitivityMult = 1.02f,
            crouchStealthBonus = 0.46f
        )
        KillerType.RED_CLOWN -> KillerBehaviorSpec(
            archetype = HorrorArchetype.PSYCHOLOGICAL_TERROR,
            freezeWhenObservedAfar = false,
            vanishOnCloseApproach = false,
            fakeRetreatChance = 0.28f,
            investigateOpenedDoors = true,
            stealthObserveRange = 12.0f,
            stalkSpeedMult = 0.92f,
            approachSpeedMult = 1.16f,
            retreatSpeedMult = 1.25f,
            attackWindupSec = 0.32f,
            recoverSec = 1.35f,
            lightSensitivityMult = 1.06f,
            noiseSensitivityMult = 1.10f,
            crouchStealthBonus = 0.46f
        )
        KillerType.THE_SHROUD -> KillerBehaviorSpec(
            archetype = HorrorArchetype.INTELLIGENT_HUNTER,
            freezeWhenObservedAfar = false,
            vanishOnCloseApproach = false,
            fakeRetreatChance = 0.24f,
            investigateOpenedDoors = true,
            stealthObserveRange = 12.6f,
            stalkSpeedMult = 0.98f,
            approachSpeedMult = 1.28f,
            retreatSpeedMult = 1.30f,
            attackWindupSec = 0.30f,
            recoverSec = 1.25f,
            lightSensitivityMult = 1.15f,
            noiseSensitivityMult = 1.25f,
            crouchStealthBonus = 0.42f
        )
        KillerType.SAW_MIME -> KillerBehaviorSpec(
            archetype = HorrorArchetype.UNPREDICTABLE_ERRATIC,
            freezeWhenObservedAfar = true,
            vanishOnCloseApproach = false,
            fakeRetreatChance = 0.42f,
            investigateOpenedDoors = true,
            stealthObserveRange = 12.0f,
            stalkSpeedMult = 0.90f,
            approachSpeedMult = 1.22f,
            retreatSpeedMult = 1.28f,
            attackWindupSec = 0.32f,
            recoverSec = 1.30f,
            lightSensitivityMult = 1.10f,
            noiseSensitivityMult = 1.08f,
            crouchStealthBonus = 0.45f
        )
        KillerType.OLD_MARTHA -> KillerBehaviorSpec(
            archetype = HorrorArchetype.HAUNTED_APPARITION,
            freezeWhenObservedAfar = true,
            vanishOnCloseApproach = false,
            fakeRetreatChance = 0.22f,
            investigateOpenedDoors = true,
            stealthObserveRange = 13.0f,
            stalkSpeedMult = 0.80f,
            approachSpeedMult = 1.32f,
            retreatSpeedMult = 1.35f,
            attackWindupSec = 0.26f,
            recoverSec = 1.50f,
            lightSensitivityMult = 1.18f,
            noiseSensitivityMult = 1.35f,
            crouchStealthBonus = 0.50f
        )
    }
}
