package com.example.engine.render3d

import android.graphics.Bitmap
import com.example.data.KillerType
import com.example.data.ProtagonistGender

const val MAX_SKIN_BONES = 20
const val SKINNED_STRIDE_FLOATS = 19 // pos(3) + normal(3) + uv(2) + tangent(3) + joints(4) + weights(4)

enum class CharacterAnimClip {
    IDLE,
    PATROL,
    STALK,
    APPROACH,
    CHASE,
    ATTACK,
    DOOR_SIEGE,
    RECOVER,
    RETREAT,
    STUNNED,
    PEEK
}

enum class PbrMaterialKind {
    SKIN_PALE,
    SKIN_SCARRED,
    MASK_LATEX,
    MASK_HOCKEY,
    MASK_PORCELAIN,
    CLOTH_DARK,
    CLOTH_STRIPED,
    CLOTH_CLOWN,
    CLOTH_HABIT,
    LEATHER_COAT,
    STEEL_BLADE,
    CHAINSAW_BODY
}

data class PbrMaterialDef(
    val name: String,
    val kind: PbrMaterialKind,
    val baseColorR: Float = 1f,
    val baseColorG: Float = 1f,
    val baseColorB: Float = 1f,
    val metallic: Float = 0.05f,
    val roughness: Float = 0.78f,
    val emissiveBoost: Float = 0f,
    val embeddedAlbedo: Bitmap? = null,
    val embeddedNormal: Bitmap? = null,
    val embeddedMaterial: Bitmap? = null,
    val embeddedAlbedoRes: Int = 0,
    val clampTexture: Boolean = false
)

data class BoneDef(
    val index: Int,
    val name: String,
    val parentIndex: Int,
    val restTranslation: FloatArray, // [x, y, z]
    val restRotation: FloatArray,    // [x, y, z, w]
    val restScale: FloatArray,       // [x, y, z]
    val inverseBindMatrix: FloatArray // 16 floats column-major
)

enum class AnimPathType {
    TRANSLATION,
    ROTATION,
    SCALE
}

data class AnimChannel(
    val boneIndex: Int,
    val path: AnimPathType,
    val times: FloatArray,
    val values: FloatArray // stride 3 for T/S, stride 4 for R
)

data class AnimClip(
    val name: String,
    val durationSec: Float,
    val looping: Boolean,
    val channels: List<AnimChannel>
)

data class SkinnedPrimitive(
    val vertices: FloatArray, // packed SKINNED_STRIDE_FLOATS per vertex
    val indices: ShortArray,
    val material: PbrMaterialDef
)

data class SkinnedModel3D(
    val modelId: String,
    val assetFileName: String,
    val loadedFromGlb: Boolean,
    val bones: List<BoneDef>,
    val clips: Map<CharacterAnimClip, AnimClip>,
    val primitives: List<SkinnedPrimitive>,
    val heightMeters: Float
)

data class Character3DRenderData(
    val isSurvivor: Boolean,
    val killerType: KillerType? = null,
    val survivorGender: ProtagonistGender = ProtagonistGender.FEMALE,
    val x: Float,
    val y: Float,
    val z: Float,
    val yawDeg: Float,
    val headYawDeg: Float = 0f,
    val headPitchDeg: Float = 0f,
    val tiltDeg: Float = 0f,
    val clip: CharacterAnimClip = CharacterAnimClip.IDLE,
    val animTimeSec: Float = 0f,
    val blendFactor: Float = 1f,
    val chaseFactor: Float = 0f,
    val lungeAmount: Float = 0f,
    val emissiveBoost: Float = 0f,
    val groundY: Float = 0f,
    val scale: Float = 1f
)
