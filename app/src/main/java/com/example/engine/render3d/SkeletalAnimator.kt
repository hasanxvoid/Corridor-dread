package com.example.engine.render3d

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real-time CPU skeletal evaluator producing GPU matrix-palette skin transforms (uBones[20]).
 * Supports both glTF keyframe AnimClips and procedural 18-bone horror/survivor locomotion
 * with foot-to-ground height compensation, torso lean, weapon attack arcs, and neck/head tracking.
 */
class SkeletalAnimator {

    private val localT = Array(MAX_SKIN_BONES) { FloatArray(3) }
    private val localR = Array(MAX_SKIN_BONES) { FloatArray(4) }
    private val localS = Array(MAX_SKIN_BONES) { FloatArray(3) }
    private val localMat = Array(MAX_SKIN_BONES) { FloatArray(16) }
    private val globalMat = Array(MAX_SKIN_BONES) { FloatArray(16) }
    private val rotTmp = FloatArray(16)
    private val mulTmp = FloatArray(16)

    fun computeSkinMatrices(
        model: SkinnedModel3D,
        pose: Character3DRenderData,
        outSkinMatrices: FloatArray
    ) {
        val boneCount = model.bones.size.coerceAtMost(MAX_SKIN_BONES)
        for (i in 0 until boneCount) {
            val b = model.bones[i]
            localT[i][0] = b.restTranslation[0]
            localT[i][1] = b.restTranslation[1]
            localT[i][2] = b.restTranslation[2]
            localR[i][0] = b.restRotation[0]
            localR[i][1] = b.restRotation[1]
            localR[i][2] = b.restRotation[2]
            localR[i][3] = b.restRotation[3]
            localS[i][0] = b.restScale[0]
            localS[i][1] = b.restScale[1]
            localS[i][2] = b.restScale[2]
        }

        val glbClip = model.clips[pose.clip] ?: model.clips[CharacterAnimClip.PATROL]
        if (model.loadedFromGlb && glbClip != null) {
            sampleGlbClip(glbClip, pose.animTimeSec, boneCount)
        } else {
            applyProceduralHorrorPose(model, pose)
        }

        // Apply neck/head tracking and subtle twitch on top of animation
        applyHeadTracking(model, pose)

        for (i in 0 until boneCount) {
            val b = model.bones[i]
            buildTrsMatrix(localT[i], localR[i], localS[i], localMat[i])
            if (b.parentIndex in 0 until i) {
                multiplyMM4(globalMat[i], globalMat[b.parentIndex], localMat[i])
            } else {
                System.arraycopy(localMat[i], 0, globalMat[i], 0, 16)
            }
            multiplyMM4(mulTmp, globalMat[i], b.inverseBindMatrix)
            System.arraycopy(mulTmp, 0, outSkinMatrices, i * 16, 16)
        }
        // Zero-pad/identity remaining slots
        for (i in boneCount until MAX_SKIN_BONES) {
            setIdentityM4(outSkinMatrices, i * 16)
        }
    }

    private fun setIdentityM4(m: FloatArray, offset: Int) {
        for (k in 0 until 16) m[offset + k] = 0f
        m[offset + 0] = 1f
        m[offset + 5] = 1f
        m[offset + 10] = 1f
        m[offset + 15] = 1f
    }

    private fun multiplyMM4(out: FloatArray, a: FloatArray, b: FloatArray) {
        for (col in 0..3) {
            val b0 = b[col * 4]
            val b1 = b[col * 4 + 1]
            val b2 = b[col * 4 + 2]
            val b3 = b[col * 4 + 3]
            val outCol = col * 4
            out[outCol] = a[0] * b0 + a[4] * b1 + a[8] * b2 + a[12] * b3
            out[outCol + 1] = a[1] * b0 + a[5] * b1 + a[9] * b2 + a[13] * b3
            out[outCol + 2] = a[2] * b0 + a[6] * b1 + a[10] * b2 + a[14] * b3
            out[outCol + 3] = a[3] * b0 + a[7] * b1 + a[11] * b2 + a[15] * b3
        }
    }

    private fun sampleGlbClip(clip: AnimClip, timeSec: Float, boneCount: Int) {
        val dur = clip.durationSec.coerceAtLeast(0.01f)
        val t = if (clip.looping) ((timeSec % dur) + dur) % dur else timeSec.coerceIn(0f, dur)
        for (ch in clip.channels) {
            if (ch.boneIndex !in 0 until boneCount || ch.times.isEmpty()) continue
            val times = ch.times
            var idx = 0
            while (idx + 1 < times.size && times[idx + 1] <= t) idx++
            val nextIdx = (idx + 1).coerceAtMost(times.lastIndex)
            val span = (times[nextIdx] - times[idx]).coerceAtLeast(0.0001f)
            val alpha = ((t - times[idx]) / span).coerceIn(0f, 1f)
            when (ch.path) {
                AnimPathType.TRANSLATION -> {
                    val i0 = idx * 3
                    val i1 = nextIdx * 3
                    for (c in 0..2) {
                        localT[ch.boneIndex][c] = ch.values[i0 + c] + (ch.values[i1 + c] - ch.values[i0 + c]) * alpha
                    }
                }
                AnimPathType.SCALE -> {
                    val i0 = idx * 3
                    val i1 = nextIdx * 3
                    for (c in 0..2) {
                        localS[ch.boneIndex][c] = ch.values[i0 + c] + (ch.values[i1 + c] - ch.values[i0 + c]) * alpha
                    }
                }
                AnimPathType.ROTATION -> {
                    val i0 = idx * 4
                    val i1 = nextIdx * 4
                    slerpQuat(
                        ch.values[i0], ch.values[i0 + 1], ch.values[i0 + 2], ch.values[i0 + 3],
                        ch.values[i1], ch.values[i1 + 1], ch.values[i1 + 2], ch.values[i1 + 3],
                        alpha,
                        localR[ch.boneIndex]
                    )
                }
            }
        }
    }

    private fun applyProceduralHorrorPose(model: SkinnedModel3D, pose: Character3DRenderData) {
        val t = pose.animTimeSec
        val (freq, strideAmp, armSwingAmp, leanDeg, kneeAmp) = when (pose.clip) {
            CharacterAnimClip.IDLE -> PoseParams(1.6f, 0.0f, 0.04f, 2f, 0.04f)
            CharacterAnimClip.PEEK -> PoseParams(2.1f, 0.04f, 0.06f, 10f, 0.08f)
            CharacterAnimClip.PATROL -> PoseParams(4.6f, 0.34f, 0.26f, 5f, 0.42f)
            CharacterAnimClip.STALK -> PoseParams(3.4f, 0.28f, 0.14f, 12f, 0.38f)
            CharacterAnimClip.APPROACH -> PoseParams(5.8f, 0.44f, 0.34f, 10f, 0.56f)
            CharacterAnimClip.CHASE -> PoseParams(8.6f, 0.62f, 0.56f, 18f, 0.85f)
            CharacterAnimClip.ATTACK -> PoseParams(9.5f, 0.24f, 0.18f, 24f, 0.35f)
            CharacterAnimClip.DOOR_SIEGE -> PoseParams(7.0f, 0.10f, 0.15f, 14f, 0.20f)
            CharacterAnimClip.RECOVER -> PoseParams(2.4f, 0.0f, 0.08f, -6f, 0.12f)
            CharacterAnimClip.RETREAT -> PoseParams(7.4f, 0.50f, 0.42f, 8f, 0.65f)
            CharacterAnimClip.STUNNED -> PoseParams(11.0f, 0.0f, 0.10f, -14f, 0.10f)
        }

        val phase = t * freq
        val s = sin(phase)
        val c = cos(phase)
        val doubleBounce = abs(s)

        fun boneIdx(name: String): Int = model.bones.indexOfFirst { it.name == name }

        val idxPelvis = boneIdx("pelvis")
        val idxSpine = boneIdx("spine")
        val idxChest = boneIdx("chest")
        val idxArmL = boneIdx("upperArmL")
        val idxForeL = boneIdx("forearmL")
        val idxArmR = boneIdx("upperArmR")
        val idxForeR = boneIdx("forearmR")
        val idxThighL = boneIdx("thighL")
        val idxShinL = boneIdx("shinL")
        val idxFootL = boneIdx("footL")
        val idxThighR = boneIdx("thighR")
        val idxShinR = boneIdx("shinR")
        val idxFootR = boneIdx("footR")

        // Pelvis vertical gait + weight shift (keeps feet planted on floor without floating)
        if (idxPelvis >= 0) {
            val bob = if (strideAmp > 0.01f) -doubleBounce * 0.045f * (strideAmp / 0.5f) else sin(t * 1.8f) * 0.008f
            localT[idxPelvis][1] += bob
            localT[idxPelvis][0] += s * strideAmp * 0.04f
            setEulerDeg(localR[idxPelvis], leanDeg * 0.25f, -s * strideAmp * 11f, s * strideAmp * 3.5f)
        }
        if (idxSpine >= 0) {
            val breath = sin(t * 2.1f) * 1.6f
            setEulerDeg(localR[idxSpine], leanDeg * 0.45f + breath, s * strideAmp * 9f, 0f)
        }
        if (idxChest >= 0) {
            val attackThrust = pose.lungeAmount * 16f
            setEulerDeg(localR[idxChest], leanDeg * 0.35f + attackThrust, s * strideAmp * 12f, 0f)
        }

        // Legs with articulated thigh, knee bend (positive pitch bends knee backward), and ankle pitch
        val leftSwing = s * strideAmp
        val rightSwing = -s * strideAmp
        val leftKnee = (if (-c > 0f) -c else 0f) * kneeAmp + 0.08f
        val rightKnee = (if (c > 0f) c else 0f) * kneeAmp + 0.08f

        if (idxThighL >= 0) setEulerRad(localR[idxThighL], -leftSwing, 0f, 0.03f)
        if (idxShinL >= 0) setEulerRad(localR[idxShinL], leftKnee, 0f, 0f)
        if (idxFootL >= 0) setEulerRad(localR[idxFootL], (leftSwing - leftKnee * 0.45f) * 0.45f, 0f, 0f)

        if (idxThighR >= 0) setEulerRad(localR[idxThighR], -rightSwing, 0f, -0.03f)
        if (idxShinR >= 0) setEulerRad(localR[idxShinR], rightKnee, 0f, 0f)
        if (idxFootR >= 0) setEulerRad(localR[idxFootR], (rightSwing - rightKnee * 0.45f) * 0.45f, 0f, 0f)

        // Arms & weapon animation
        if (pose.isSurvivor) {
            // Survivor holds flashlight forward in right hand, left arm swings naturally
            if (idxArmL >= 0) setEulerRad(localR[idxArmL], s * armSwingAmp * 0.85f + 0.08f, 0f, 0.14f)
            if (idxForeL >= 0) setEulerRad(localR[idxForeL], -0.28f - abs(s) * 0.14f, 0f, 0f)
            if (idxArmR >= 0) setEulerRad(localR[idxArmR], -0.58f + sin(t * 2.4f) * 0.04f, -0.10f, -0.12f)
            if (idxForeR >= 0) setEulerRad(localR[idxForeR], -0.68f, 0.06f, 0f)
        } else {
            when (pose.clip) {
                CharacterAnimClip.ATTACK -> {
                    val slash = sin((t * 7.5f).coerceAtLeast(0f))
                    val lunge = pose.lungeAmount.coerceIn(0f, 1.3f)
                    if (idxArmL >= 0) setEulerRad(localR[idxArmL], -0.7f - lunge * 0.4f, 0.25f, 0.35f)
                    if (idxForeL >= 0) setEulerRad(localR[idxForeL], -0.55f, 0f, 0f)
                    if (idxArmR >= 0) setEulerRad(localR[idxArmR], -1.65f + slash * 1.15f + lunge * 0.45f, -0.25f, -0.22f)
                    if (idxForeR >= 0) setEulerRad(localR[idxForeR], -0.42f + slash * 0.35f, 0f, 0f)
                }
                CharacterAnimClip.DOOR_SIEGE -> {
                    val slam = sin(t * 6.4f)
                    if (idxArmL >= 0) setEulerRad(localR[idxArmL], -1.05f + slam * 0.45f, 0.20f, 0.18f)
                    if (idxForeL >= 0) setEulerRad(localR[idxForeL], -0.65f, 0f, 0f)
                    if (idxArmR >= 0) setEulerRad(localR[idxArmR], -1.35f - slam * 0.72f, -0.22f, -0.18f)
                    if (idxForeR >= 0) setEulerRad(localR[idxForeR], -0.52f - slam * 0.25f, 0f, 0f)
                }
                CharacterAnimClip.STUNNED, CharacterAnimClip.RECOVER -> {
                    val flinch = sin(t * 9.5f) * 0.18f
                    if (idxArmL >= 0) setEulerRad(localR[idxArmL], -1.25f + flinch, 0.48f, 0.32f)
                    if (idxForeL >= 0) setEulerRad(localR[idxForeL], -1.10f, 0f, 0f)
                    if (idxArmR >= 0) setEulerRad(localR[idxArmR], -0.95f - flinch, -0.40f, -0.35f)
                    if (idxForeR >= 0) setEulerRad(localR[idxForeR], -0.85f, 0f, 0f)
                }
                CharacterAnimClip.CHASE -> {
                    if (idxArmL >= 0) setEulerRad(localR[idxArmL], -rightSwing * 0.9f - 0.25f, 0f, 0.18f)
                    if (idxForeL >= 0) setEulerRad(localR[idxForeL], -0.65f, 0f, 0f)
                    if (idxArmR >= 0) setEulerRad(localR[idxArmR], -1.15f + leftSwing * 0.45f, -0.15f, -0.18f)
                    if (idxForeR >= 0) setEulerRad(localR[idxForeR], -0.58f, 0f, 0f)
                }
                else -> {
                    if (idxArmL >= 0) setEulerRad(localR[idxArmL], s * armSwingAmp + 0.05f, 0f, 0.12f)
                    if (idxForeL >= 0) setEulerRad(localR[idxForeL], -0.24f, 0f, 0f)
                    if (idxArmR >= 0) setEulerRad(localR[idxArmR], -s * armSwingAmp * 0.65f - 0.18f, 0f, -0.14f)
                    if (idxForeR >= 0) setEulerRad(localR[idxForeR], -0.42f, 0f, 0f)
                }
            }
        }
    }

    private fun applyHeadTracking(model: SkinnedModel3D, pose: Character3DRenderData) {
        val idxNeck = model.bones.indexOfFirst { it.name == "neck" }
        val idxHead = model.bones.indexOfFirst { it.name == "head" }
        val clampedYaw = pose.headYawDeg.coerceIn(-55f, 55f)
        val clampedPitch = pose.headPitchDeg.coerceIn(-25f, 25f)
        val eerieTilt = if (pose.isSurvivor) 0f else sin(pose.animTimeSec * 1.4f) * 4.5f + pose.tiltDeg * 1.4f
        if (idxNeck >= 0) {
            setEulerDeg(localR[idxNeck], clampedPitch * 0.4f, clampedYaw * 0.4f, eerieTilt * 0.35f)
        }
        if (idxHead >= 0) {
            setEulerDeg(localR[idxHead], clampedPitch * 0.6f, clampedYaw * 0.6f, eerieTilt * 0.65f)
        }
    }

    private fun buildTrsMatrix(t: FloatArray, q: FloatArray, s: FloatArray, out: FloatArray) {
        val x = q[0]; val y = q[1]; val z = q[2]; val w = q[3]
        val x2 = x + x; val y2 = y + y; val z2 = z + z
        val xx = x * x2; val xy = x * y2; val xz = x * z2
        val yy = y * y2; val yz = y * z2; val zz = z * z2
        val wx = w * x2; val wy = w * y2; val wz = w * z2

        out[0] = (1f - (yy + zz)) * s[0]
        out[1] = (xy + wz) * s[0]
        out[2] = (xz - wy) * s[0]
        out[3] = 0f

        out[4] = (xy - wz) * s[1]
        out[5] = (1f - (xx + zz)) * s[1]
        out[6] = (yz + wx) * s[1]
        out[7] = 0f

        out[8] = (xz + wy) * s[2]
        out[9] = (yz - wx) * s[2]
        out[10] = (1f - (xx + yy)) * s[2]
        out[11] = 0f

        out[12] = t[0]
        out[13] = t[1]
        out[14] = t[2]
        out[15] = 1f
    }

    private fun setEulerDeg(outQ: FloatArray, pitchDeg: Float, yawDeg: Float, rollDeg: Float) {
        val degToRad = (PI / 180.0).toFloat()
        setEulerRad(outQ, pitchDeg * degToRad, yawDeg * degToRad, rollDeg * degToRad)
    }

    private fun setEulerRad(outQ: FloatArray, pitchRad: Float, yawRad: Float, rollRad: Float) {
        val cy = cos(yawRad * 0.5f)
        val sy = sin(yawRad * 0.5f)
        val cp = cos(pitchRad * 0.5f)
        val sp = sin(pitchRad * 0.5f)
        val cr = cos(rollRad * 0.5f)
        val sr = sin(rollRad * 0.5f)

        // Compute YXZ quaternion: qY * qX * qZ
        val qxX = sp; val qxW = cp
        val qyY = sy; val qyW = cy
        val qzZ = sr; val qzW = cr

        // qYX = qY * qX
        val yxW = qyW * qxW
        val yxX = qyW * qxX
        val yxY = qyY * qxW
        val yxZ = -qyY * qxX

        // q = qYX * qZ
        outQ[0] = yxX * qzW + yxY * qzZ
        outQ[1] = yxY * qzW - yxX * qzZ
        outQ[2] = yxZ * qzW + yxW * qzZ
        outQ[3] = yxW * qzW - yxZ * qzZ
    }

    private fun slerpQuat(
        ax: Float, ay: Float, az: Float, aw: Float,
        bx: Float, by: Float, bz: Float, bw: Float,
        t: Float,
        out: FloatArray
    ) {
        var dot = ax * bx + ay * by + az * bz + aw * bw
        var cx = bx; var cy = by; var cz = bz; var cw = bw
        if (dot < 0f) {
            dot = -dot
            cx = -cx; cy = -cy; cz = -cz; cw = -cw
        }
        val k0: Float
        val k1: Float
        if (dot > 0.9995f) {
            k0 = 1f - t
            k1 = t
        } else {
            val theta0 = kotlin.math.acos(dot.coerceIn(-1f, 1f))
            val sinTheta0 = sin(theta0)
            val theta = theta0 * t
            val sinTheta = sin(theta)
            k1 = sinTheta / sinTheta0
            k0 = cos(theta) - dot * k1
        }
        out[0] = ax * k0 + cx * k1
        out[1] = ay * k0 + cy * k1
        out[2] = az * k0 + cz * k1
        out[3] = aw * k0 + cw * k1
        val len = sqrt(out[0] * out[0] + out[1] * out[1] + out[2] * out[2] + out[3] * out[3]).coerceAtLeast(0.0001f)
        out[0] /= len; out[1] /= len; out[2] /= len; out[3] /= len
    }

    private data class PoseParams(
        val freq: Float,
        val strideAmp: Float,
        val armSwingAmp: Float,
        val leanDeg: Float,
        val kneeAmp: Float
    )
}
