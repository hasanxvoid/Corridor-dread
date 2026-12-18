package com.example.engine.render3d

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.Matrix
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Pure-Kotlin binary glTF 2.0 (.glb) loader supporting:
 * - Multi-primitive 3D meshes with POSITION, NORMAL, TEXCOORD_0, TANGENT, JOINTS_0, WEIGHTS_0
 * - Skeletal skins & inverseBindMatrices
 * - Embedded PNG/JPEG PBR textures (baseColorTexture, normalTexture, metallicRoughnessTexture)
 * - Keyframe animation clips mapped to CharacterAnimClip
 *
 * Returns null cleanly when an external .glb file is not present in assets/models/,
 * allowing ModelAssetRegistry to fall back to genuine sculpted 3D skeletal rigs.
 */
object GlbLoader {

    private const val TAG = "GlbLoader"
    private const val GLTF_MAGIC = 0x46546C67
    private const val CHUNK_JSON = 0x4E4F534A
    private const val CHUNK_BIN = 0x004E4942

    fun tryLoadFromAssets(context: Context, assetFileName: String, modelId: String): SkinnedModel3D? {
        val rawBytes = try {
            context.assets.open("models/$assetFileName").use { it.readBytes() }
        } catch (_: Throwable) {
            return null
        }
        return runCatching { parseGlb(rawBytes, assetFileName, modelId) }
            .onFailure { Log.w(TAG, "Failed to parse GLB $assetFileName: ${it.message}") }
            .getOrNull()
    }

    private fun parseGlb(bytes: ByteArray, assetFileName: String, modelId: String): SkinnedModel3D? {
        if (bytes.size < 20) return null
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = bb.int
        val version = bb.int
        val totalLen = bb.int
        if (magic != GLTF_MAGIC || version != 2 || totalLen > bytes.size) return null

        var jsonText: String? = null
        var binStart = -1
        var binLen = 0

        while (bb.remaining() >= 8) {
            val chunkLen = bb.int
            val chunkType = bb.int
            if (chunkLen < 0 || chunkLen > bb.remaining()) break
            if (chunkType == CHUNK_JSON) {
                val jBytes = ByteArray(chunkLen)
                bb.get(jBytes)
                jsonText = String(jBytes, Charsets.UTF_8).trimEnd('\u0000', ' ')
            } else if (chunkType == CHUNK_BIN) {
                binStart = bb.position()
                binLen = chunkLen
                bb.position(binStart + chunkLen)
            } else {
                bb.position(bb.position() + chunkLen)
            }
        }

        val jsonStr = jsonText ?: return null
        if (binStart < 0 || binLen <= 0) return null
        val root = JSONObject(jsonStr)
        val bin = ByteBuffer.wrap(bytes, binStart, binLen).slice().order(ByteOrder.LITTLE_ENDIAN)

        val bufferViews = root.optJSONArray("bufferViews") ?: JSONArray()
        val accessors = root.optJSONArray("accessors") ?: JSONArray()
        val meshes = root.optJSONArray("meshes") ?: return null
        val nodes = root.optJSONArray("nodes") ?: JSONArray()
        val materials = root.optJSONArray("materials") ?: JSONArray()
        val textures = root.optJSONArray("textures") ?: JSONArray()
        val images = root.optJSONArray("images") ?: JSONArray()
        val skins = root.optJSONArray("skins") ?: JSONArray()
        val animations = root.optJSONArray("animations") ?: JSONArray()

        // Decode embedded textures once
        val decodedImages = HashMap<Int, Bitmap>()
        fun decodeTextureImage(texIndex: Int): Bitmap? {
            if (texIndex < 0 || texIndex >= textures.length()) return null
            val imgIdx = textures.getJSONObject(texIndex).optInt("source", -1)
            if (imgIdx < 0 || imgIdx >= images.length()) return null
            decodedImages[imgIdx]?.let { return it }
            val imgObj = images.getJSONObject(imgIdx)
            val bvIdx = imgObj.optInt("bufferView", -1)
            if (bvIdx < 0 || bvIdx >= bufferViews.length()) return null
            val bv = bufferViews.getJSONObject(bvIdx)
            val off = bv.optInt("byteOffset", 0)
            val len = bv.optInt("byteLength", 0)
            if (off < 0 || off + len > binLen) return null
            val imgBytes = ByteArray(len)
            val dup = bin.duplicate()
            dup.position(off)
            dup.get(imgBytes)
            val bmp = BitmapFactory.decodeByteArray(imgBytes, 0, len) ?: return null
            decodedImages[imgIdx] = bmp
            return bmp
        }

        // Build bones from skin 0 (or single root fallback bone)
        val nodeToBone = HashMap<Int, Int>()
        val bones = ArrayList<BoneDef>()
        if (skins.length() > 0) {
            val skin0 = skins.getJSONObject(0)
            val jointNodes = skin0.optJSONArray("joints") ?: JSONArray()
            val ibmIdx = skin0.optInt("inverseBindMatrices", -1)
            val ibmFloats = if (ibmIdx >= 0) readFloatAccessor(accessors, bufferViews, bin, ibmIdx, 16) else null

            val parentOfNode = HashMap<Int, Int>()
            for (ni in 0 until nodes.length()) {
                val children = nodes.getJSONObject(ni).optJSONArray("children") ?: continue
                for (ci in 0 until children.length()) {
                    parentOfNode[children.getInt(ci)] = ni
                }
            }
            for (ji in 0 until jointNodes.length().coerceAtMost(MAX_SKIN_BONES)) {
                nodeToBone[jointNodes.getInt(ji)] = ji
            }
            for (ji in 0 until jointNodes.length().coerceAtMost(MAX_SKIN_BONES)) {
                val nodeIdx = jointNodes.getInt(ji)
                val nObj = nodes.getJSONObject(nodeIdx)
                val pNode = parentOfNode[nodeIdx]
                val pBone = if (pNode != null) nodeToBone[pNode] ?: -1 else -1
                val t = readVec3(nObj.optJSONArray("translation"), 0f, 0f, 0f)
                val r = readVec4(nObj.optJSONArray("rotation"), 0f, 0f, 0f, 1f)
                val s = readVec3(nObj.optJSONArray("scale"), 1f, 1f, 1f)
                val ibm = FloatArray(16)
                if (ibmFloats != null && (ji + 1) * 16 <= ibmFloats.size) {
                    System.arraycopy(ibmFloats, ji * 16, ibm, 0, 16)
                } else {
                    Matrix.setIdentityM(ibm, 0)
                }
                bones.add(BoneDef(ji, nObj.optString("name", "bone_$ji"), pBone, t, r, s, ibm))
            }
        }
        if (bones.isEmpty()) {
            val ident = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
            bones.add(BoneDef(0, "root", -1, floatArrayOf(0f, 0f, 0f), floatArrayOf(0f, 0f, 0f, 1f), floatArrayOf(1f, 1f, 1f), ident))
        }

        // Parse meshes & primitives
        val primList = ArrayList<SkinnedPrimitive>()
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE

        for (mi in 0 until meshes.length()) {
            val prims = meshes.getJSONObject(mi).optJSONArray("primitives") ?: continue
            for (pi in 0 until prims.length()) {
                val prim = prims.getJSONObject(pi)
                val attrs = prim.optJSONObject("attributes") ?: continue
                val posIdx = attrs.optInt("POSITION", -1)
                if (posIdx < 0) continue
                val pos = readFloatAccessor(accessors, bufferViews, bin, posIdx, 3) ?: continue
                val vertCount = pos.size / 3
                if (vertCount == 0) continue

                val normIdx = attrs.optInt("NORMAL", -1)
                val norm = if (normIdx >= 0) readFloatAccessor(accessors, bufferViews, bin, normIdx, 3) else null
                val uvIdx = attrs.optInt("TEXCOORD_0", -1)
                val uv = if (uvIdx >= 0) readFloatAccessor(accessors, bufferViews, bin, uvIdx, 2) else null
                val tanIdx = attrs.optInt("TANGENT", -1)
                val tan = if (tanIdx >= 0) readFloatAccessor(accessors, bufferViews, bin, tanIdx, 4) else null
                val jntIdx = attrs.optInt("JOINTS_0", -1)
                val joints = if (jntIdx >= 0) readJointAccessor(accessors, bufferViews, bin, jntIdx) else null
                val wgtIdx = attrs.optInt("WEIGHTS_0", -1)
                val weights = if (wgtIdx >= 0) readFloatAccessor(accessors, bufferViews, bin, wgtIdx, 4) else null

                val idxAccessor = prim.optInt("indices", -1)
                val indices = if (idxAccessor >= 0) {
                    readIndexAccessor(accessors, bufferViews, bin, idxAccessor)
                } else {
                    ShortArray(vertCount) { it.toShort() }
                }

                val packed = FloatArray(vertCount * SKINNED_STRIDE_FLOATS)
                for (vi in 0 until vertCount) {
                    val py = pos[vi * 3 + 1]
                    if (py < minY) minY = py
                    if (py > maxY) maxY = py

                    val base = vi * SKINNED_STRIDE_FLOATS
                    packed[base + 0] = pos[vi * 3 + 0]
                    packed[base + 1] = py
                    packed[base + 2] = pos[vi * 3 + 2]

                    if (norm != null) {
                        packed[base + 3] = norm[vi * 3 + 0]
                        packed[base + 4] = norm[vi * 3 + 1]
                        packed[base + 5] = norm[vi * 3 + 2]
                    } else {
                        packed[base + 4] = 1f
                    }
                    if (uv != null) {
                        packed[base + 6] = uv[vi * 2 + 0]
                        packed[base + 7] = uv[vi * 2 + 1]
                    }
                    if (tan != null) {
                        packed[base + 8] = tan[vi * 4 + 0]
                        packed[base + 9] = tan[vi * 4 + 1]
                        packed[base + 10] = tan[vi * 4 + 2]
                    } else {
                        packed[base + 8] = 1f
                    }
                    if (joints != null && weights != null) {
                        var wSum = 0f
                        for (k in 0 until 4) {
                            val jv = joints[vi * 4 + k].coerceIn(0, MAX_SKIN_BONES - 1)
                            val wv = weights[vi * 4 + k].coerceAtLeast(0f)
                            packed[base + 11 + k] = jv.toFloat()
                            packed[base + 15 + k] = wv
                            wSum += wv
                        }
                        if (wSum > 0.0001f) {
                            for (k in 0 until 4) packed[base + 15 + k] /= wSum
                        } else {
                            packed[base + 15] = 1f
                        }
                    } else {
                        packed[base + 11] = 0f
                        packed[base + 15] = 1f
                    }
                }

                val matIdx = prim.optInt("material", -1)
                val pbrMat = if (matIdx in 0 until materials.length()) {
                    val mObj = materials.getJSONObject(matIdx)
                    val pbrObj = mObj.optJSONObject("pbrMetallicRoughness") ?: JSONObject()
                    val bc = pbrObj.optJSONArray("baseColorFactor")
                    val r = bc?.optDouble(0, 1.0)?.toFloat() ?: 1f
                    val g = bc?.optDouble(1, 1.0)?.toFloat() ?: 1f
                    val b = bc?.optDouble(2, 1.0)?.toFloat() ?: 1f
                    val metal = pbrObj.optDouble("metallicFactor", 0.1).toFloat()
                    val rough = pbrObj.optDouble("roughnessFactor", 0.72).toFloat()
                    val albBmp = pbrObj.optJSONObject("baseColorTexture")?.optInt("index", -1)?.let(::decodeTextureImage)
                    val nrmBmp = mObj.optJSONObject("normalTexture")?.optInt("index", -1)?.let(::decodeTextureImage)
                    val mrBmp = pbrObj.optJSONObject("metallicRoughnessTexture")?.optInt("index", -1)?.let(::decodeTextureImage)
                    PbrMaterialDef(
                        name = mObj.optString("name", "glb_mat_$matIdx"),
                        kind = if (metal > 0.55f) PbrMaterialKind.STEEL_BLADE else PbrMaterialKind.CLOTH_DARK,
                        baseColorR = r,
                        baseColorG = g,
                        baseColorB = b,
                        metallic = metal,
                        roughness = rough,
                        embeddedAlbedo = albBmp,
                        embeddedNormal = nrmBmp,
                        embeddedMaterial = mrBmp
                    )
                } else {
                    PbrMaterialDef("glb_default", PbrMaterialKind.CLOTH_DARK)
                }

                primList.add(SkinnedPrimitive(packed, indices, pbrMat))
            }
        }

        if (primList.isEmpty()) return null

        // Parse animation clips if present
        val clipMap = HashMap<CharacterAnimClip, AnimClip>()
        for (ai in 0 until animations.length()) {
            val animObj = animations.getJSONObject(ai)
            val animName = animObj.optString("name", "").uppercase()
            val mappedClip = when {
                "CHASE" in animName || "RUN" in animName || "SPRINT" in animName -> CharacterAnimClip.CHASE
                "STALK" in animName || "CREEP" in animName -> CharacterAnimClip.STALK
                "ATTACK" in animName || "JUMPSCARE" in animName || "SLASH" in animName -> CharacterAnimClip.ATTACK
                "SIEGE" in animName || "BANG" in animName || "SMASH" in animName -> CharacterAnimClip.DOOR_SIEGE
                "STUN" in animName || "RECOIL" in animName -> CharacterAnimClip.STUNNED
                "WALK" in animName || "PATROL" in animName -> CharacterAnimClip.PATROL
                else -> CharacterAnimClip.IDLE
            }
            val samplers = animObj.optJSONArray("samplers") ?: continue
            val chans = animObj.optJSONArray("channels") ?: continue
            val parsedChannels = ArrayList<AnimChannel>()
            var maxDur = 0.25f

            for (ci in 0 until chans.length()) {
                val ch = chans.getJSONObject(ci)
                val target = ch.optJSONObject("target") ?: continue
                val tNode = target.optInt("node", -1)
                val boneIdx = nodeToBone[tNode] ?: continue
                val pathStr = target.optString("path", "")
                val path = when (pathStr) {
                    "translation" -> AnimPathType.TRANSLATION
                    "rotation" -> AnimPathType.ROTATION
                    "scale" -> AnimPathType.SCALE
                    else -> continue
                }
                val smp = samplers.getJSONObject(ch.optInt("sampler", 0))
                val inAcc = smp.optInt("input", -1)
                val outAcc = smp.optInt("output", -1)
                if (inAcc < 0 || outAcc < 0) continue
                val times = readFloatAccessor(accessors, bufferViews, bin, inAcc, 1) ?: continue
                val compCount = if (path == AnimPathType.ROTATION) 4 else 3
                val vals = readFloatAccessor(accessors, bufferViews, bin, outAcc, compCount) ?: continue
                if (times.isNotEmpty()) maxDur = maxOf(maxDur, times.last())
                parsedChannels.add(AnimChannel(boneIdx, path, times, vals))
            }
            if (parsedChannels.isNotEmpty()) {
                clipMap[mappedClip] = AnimClip(animName.ifEmpty { mappedClip.name }, maxDur, mappedClip != CharacterAnimClip.ATTACK, parsedChannels)
            }
        }

        val heightMeters = (maxY - minY).takeIf { it > 0.2f } ?: 1.85f
        return SkinnedModel3D(
            modelId = modelId,
            assetFileName = assetFileName,
            loadedFromGlb = true,
            bones = bones,
            clips = clipMap,
            primitives = primList,
            heightMeters = heightMeters
        )
    }

    private fun readVec3(arr: JSONArray?, x: Float, y: Float, z: Float): FloatArray {
        if (arr == null || arr.length() < 3) return floatArrayOf(x, y, z)
        return floatArrayOf(arr.getDouble(0).toFloat(), arr.getDouble(1).toFloat(), arr.getDouble(2).toFloat())
    }

    private fun readVec4(arr: JSONArray?, x: Float, y: Float, z: Float, w: Float): FloatArray {
        if (arr == null || arr.length() < 4) return floatArrayOf(x, y, z, w)
        return floatArrayOf(
            arr.getDouble(0).toFloat(),
            arr.getDouble(1).toFloat(),
            arr.getDouble(2).toFloat(),
            arr.getDouble(3).toFloat()
        )
    }

    private fun readFloatAccessor(
        accessors: JSONArray,
        bufferViews: JSONArray,
        bin: ByteBuffer,
        accIndex: Int,
        components: Int
    ): FloatArray? {
        if (accIndex !in 0 until accessors.length()) return null
        val acc = accessors.getJSONObject(accIndex)
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx !in 0 until bufferViews.length()) return null
        val bv = bufferViews.getJSONObject(bvIdx)
        val count = acc.optInt("count", 0)
        val cType = acc.optInt("componentType", 5126)
        val byteOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val elemBytes = when (cType) {
            5126 -> 4
            5123, 5122 -> 2
            5121, 5120 -> 1
            else -> return null
        }
        val stride = bv.optInt("byteStride", 0).takeIf { it > 0 } ?: (components * elemBytes)
        val out = FloatArray(count * components)
        val dup = bin.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until count) {
            val base = byteOffset + i * stride
            if (base + components * elemBytes > dup.limit()) break
            dup.position(base)
            for (c in 0 until components) {
                out[i * components + c] = when (cType) {
                    5126 -> dup.float
                    5123 -> (dup.short.toInt() and 0xFFFF) / 65535f
                    5121 -> (dup.get().toInt() and 0xFF) / 255f
                    else -> 0f
                }
            }
        }
        return out
    }

    private fun readJointAccessor(
        accessors: JSONArray,
        bufferViews: JSONArray,
        bin: ByteBuffer,
        accIndex: Int
    ): IntArray? {
        if (accIndex !in 0 until accessors.length()) return null
        val acc = accessors.getJSONObject(accIndex)
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx !in 0 until bufferViews.length()) return null
        val bv = bufferViews.getJSONObject(bvIdx)
        val count = acc.optInt("count", 0)
        val cType = acc.optInt("componentType", 5121)
        val byteOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val elemBytes = if (cType == 5123) 2 else 1
        val stride = bv.optInt("byteStride", 0).takeIf { it > 0 } ?: (4 * elemBytes)
        val out = IntArray(count * 4)
        val dup = bin.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until count) {
            val base = byteOffset + i * stride
            if (base + 4 * elemBytes > dup.limit()) break
            dup.position(base)
            for (c in 0 until 4) {
                out[i * 4 + c] = if (cType == 5123) dup.short.toInt() and 0xFFFF else dup.get().toInt() and 0xFF
            }
        }
        return out
    }

    private fun readIndexAccessor(
        accessors: JSONArray,
        bufferViews: JSONArray,
        bin: ByteBuffer,
        accIndex: Int
    ): ShortArray {
        val acc = accessors.getJSONObject(accIndex)
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx !in 0 until bufferViews.length()) return ShortArray(0)
        val bv = bufferViews.getJSONObject(bvIdx)
        val count = acc.optInt("count", 0)
        val cType = acc.optInt("componentType", 5123)
        val byteOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val out = ShortArray(count)
        val dup = bin.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        dup.position(byteOffset)
        for (i in 0 until count) {
            out[i] = when (cType) {
                5123 -> dup.short
                5125 -> dup.int.toShort()
                5121 -> (dup.get().toInt() and 0xFF).toShort()
                else -> 0
            }
        }
        return out
    }
}
