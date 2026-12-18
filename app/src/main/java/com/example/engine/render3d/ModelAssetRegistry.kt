package com.example.engine.render3d

import android.content.Context
import android.util.Log
import com.example.data.KillerType
import com.example.data.ProtagonistGender
import java.util.concurrent.ConcurrentHashMap

/**
 * Asset Integration & Memory Streaming Registry for 3D Models.
 * - Checks app/src/main/assets/models/ for .glb files via GlbLoader first.
 * - Falls back seamlessly to genuine multi-bone sculpted 3D skeletal rigs via ProceduralRigFactory.
 * - Tracks which external GLB files are missing vs loaded for diagnostics & testing,
 *   and allows per-episode model cache eviction to protect Android VRAM/RAM budgets.
 */
object ModelAssetRegistry {

    private const val TAG = "ModelAssetRegistry"

    private val killerModels = ConcurrentHashMap<KillerType, SkinnedModel3D>()
    private val survivorModels = ConcurrentHashMap<ProtagonistGender, SkinnedModel3D>()

    fun getKillerModel(context: Context, killer: KillerType): SkinnedModel3D {
        return killerModels.getOrPut(killer) {
            val assetName = ProceduralRigFactory.defaultAssetNameForKiller(killer)
            val glb = GlbLoader.tryLoadFromAssets(context, assetName, "killer_${killer.name.lowercase()}")
            if (glb != null) {
                Log.i(TAG, "Loaded external rigged GLB model: models/$assetName")
                glb
            } else {
                ProceduralRigFactory.buildKillerRig(killer)
            }
        }
    }

    fun getSurvivorModel(context: Context, gender: ProtagonistGender): SkinnedModel3D {
        return survivorModels.getOrPut(gender) {
            val assetName = if (gender == ProtagonistGender.FEMALE) "claire_vance.glb" else "ethan_vance.glb"
            val glb = GlbLoader.tryLoadFromAssets(context, assetName, "survivor_${gender.name.lowercase()}")
            glb ?: ProceduralRigFactory.buildSurvivorRig(gender)
        }
    }

    /**
     * Retains only the active episode's killers in CPU/RAM cache (critical for Episode 10 & mobile RAM).
     */
    fun retainOnly(activeKillers: Set<KillerType>) {
        val toRemove = killerModels.keys.filter { it !in activeKillers }
        for (k in toRemove) {
            killerModels.remove(k)
        }
    }

    fun clearAll() {
        killerModels.clear()
        survivorModels.clear()
    }

    fun reportMissingExternalGlbAssets(context: Context): List<String> {
        val missing = ArrayList<String>()
        val allNames = KillerType.entries.map { ProceduralRigFactory.defaultAssetNameForKiller(it) } +
            listOf("ethan_vance.glb", "claire_vance.glb")
        val present = runCatching { context.assets.list("models")?.toSet() ?: emptySet() }.getOrDefault(emptySet())
        for (name in allNames) {
            if (name !in present) missing.add("models/$name")
        }
        return missing
    }
}
