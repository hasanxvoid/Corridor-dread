package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Log
import com.example.data.GraphicsQuality
import com.example.data.KillerType
import com.example.data.ProtagonistGender
import com.example.engine.render3d.Character3DRenderData
import com.example.engine.render3d.MAX_SKIN_BONES
import com.example.engine.render3d.ModelAssetRegistry
import com.example.engine.render3d.PbrMaterialLibrary
import com.example.engine.render3d.PropMesh3DFactory
import com.example.engine.render3d.SKINNED_STRIDE_FLOATS
import com.example.engine.render3d.SkinnedModel3D
import com.example.engine.render3d.SkeletalAnimator
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Genuine 3D PBR, Skeletal Skinning, and Real-Time Shadow-Mapped OpenGL ES 2.0/3.0 Horror Renderer.
 * - Loads external .glb rigged characters via ModelAssetRegistry or falls back to sculpted 16-bone 3D rigs
 * - Performs GPU matrix-palette skeletal skinning (uBones[20]) with smooth locomotion & head tracking
 * - Uses Cook-Torrance PBR BRDF with tangent-space Normal Maps and Roughness/Metallic/AO maps
 * - Renders real-time animated RGBA8 depth-packed shadow maps with 4-tap PCF filtering
 * - Supports volumetric flashlight cones, wet-surface reflections, and 4-tier dynamic resolution scaling
 */
class HorrorGLRenderer(
    private val context: Context,
    private val simulation: GameSimulation
) : GLSurfaceView.Renderer {

    private data class GpuMesh(
        val vboId: Int,
        val vertexCount: Int
    )

    private data class SkinnedGpuPart(
        val vboId: Int,
        val iboId: Int,
        val indexCount: Int,
        val albedoTex: Int,
        val normalTex: Int,
        val materialTex: Int,
        val baseR: Float,
        val baseG: Float,
        val baseB: Float,
        val metallic: Float,
        val roughness: Float,
        val emissiveBoost: Float
    )

    private data class SkinnedGpuModel(
        val source: SkinnedModel3D,
        val parts: List<SkinnedGpuPart>
    )

    private data class LevelGpuMeshes(
        val walls: GpuMesh,
        val floors: GpuMesh,
        val ceilings: GpuMesh,
        val lockers: GpuMesh,
        val exitDoor: GpuMesh,
        val furniture: GpuMesh,
        val hideTables: GpuMesh,
        val doorFrames: GpuMesh,
        val stairs: GpuMesh
    )

    private class ShaderHandles(val program: Int, val isSkinned: Boolean) {
        val aPos = GLES20.glGetAttribLocation(program, "aPosition")
        val aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        val aUv = GLES20.glGetAttribLocation(program, "aTexCoord")
        val aTangent = if (isSkinned) GLES20.glGetAttribLocation(program, "aTangent") else -1
        val aJoints = if (isSkinned) GLES20.glGetAttribLocation(program, "aJoints") else -1
        val aWeights = if (isSkinned) GLES20.glGetAttribLocation(program, "aWeights") else -1

        val uMvp = GLES20.glGetUniformLocation(program, "uMVP")
        val uModel = GLES20.glGetUniformLocation(program, "uModel")
        val uLightMvp = GLES20.glGetUniformLocation(program, "uLightMVP")
        val uBones = if (isSkinned) GLES20.glGetUniformLocation(program, "uBones") else -1

        val uCamPos = GLES20.glGetUniformLocation(program, "uCamPos")
        val uCamDir = GLES20.glGetUniformLocation(program, "uCamDir")
        val uFlashOn = GLES20.glGetUniformLocation(program, "uFlashOn")
        val uFlashPower = GLES20.glGetUniformLocation(program, "uFlashPower")
        val uNightVision = GLES20.glGetUniformLocation(program, "uNightVision")
        val uBrightness = GLES20.glGetUniformLocation(program, "uBrightness")
        val uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        val uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")
        val uAmbient = GLES20.glGetUniformLocation(program, "uAmbient")
        val uLightColor = GLES20.glGetUniformLocation(program, "uLightColor")
        val uLights = GLES20.glGetUniformLocation(program, "uLights")
        val uIsBillboard = GLES20.glGetUniformLocation(program, "uIsBillboard")
        val uIsKiller = GLES20.glGetUniformLocation(program, "uIsKiller")
        val uEmissiveBoost = GLES20.glGetUniformLocation(program, "uEmissiveBoost")
        val uSpecStrength = GLES20.glGetUniformLocation(program, "uSpecStrength")
        val uNightmareShift = GLES20.glGetUniformLocation(program, "uNightmareShift")
        val uTint = GLES20.glGetUniformLocation(program, "uTint")
        val uMatParams = GLES20.glGetUniformLocation(program, "uMatParams")
        val uShadowsEnabled = GLES20.glGetUniformLocation(program, "uShadowsEnabled")

        val uTexture = GLES20.glGetUniformLocation(program, "uTexture")
        val uNormalMap = GLES20.glGetUniformLocation(program, "uNormalMap")
        val uMaterialMap = GLES20.glGetUniformLocation(program, "uMaterialMap")
        val uShadowMap = GLES20.glGetUniformLocation(program, "uShadowMap")
    }

    private class ShadowHandles(val program: Int, val isSkinned: Boolean) {
        val aPos = GLES20.glGetAttribLocation(program, "aPosition")
        val aJoints = if (isSkinned) GLES20.glGetAttribLocation(program, "aJoints") else -1
        val aWeights = if (isSkinned) GLES20.glGetAttribLocation(program, "aWeights") else -1
        val uLightMvp = GLES20.glGetUniformLocation(program, "uLightMVP")
        val uBones = if (isSkinned) GLES20.glGetUniformLocation(program, "uBones") else -1
    }

    private var staticShader: ShaderHandles? = null
    private var skinShader: ShaderHandles? = null
    private var shadowShader: ShadowHandles? = null
    private var shadowSkinShader: ShadowHandles? = null
    private var coneProgram = 0
    private var conePosLoc = 0
    private var coneUvLoc = 0
    private var coneMvpLoc = 0
    private var coneColorLoc = 0
    private var blitProgram = 0
    private var blitPosLoc = 0
    private var blitUvLoc = 0
    private var blitTexLoc = 0

    // Offscreen Shadow FBO & Dynamic Resolution Scene FBO
    private var shadowFbo = 0
    private var shadowTex = 0
    private var shadowDepthRb = 0
    private var currentShadowSize = 0

    private var sceneFbo = 0
    private var sceneColorTex = 0
    private var sceneDepthRb = 0
    private var sceneFboW = 0
    private var sceneFboH = 0
    private var screenW = 720
    private var screenH = 1280

    // Textures (Albedo + PBR Normal/Material maps)
    private var wallTex = 0
    private var wallNormTex = 0
    private var wallMatTex = 0
    private var floorTex = 0
    private var floorNormTex = 0
    private var floorMatTex = 0
    private var ceilTex = 0
    private var stairTex = 0
    private var furnitureTex = 0
    private var hideTableTex = 0
    private var lockerTex = 0
    private var exitLockedTex = 0
    private var exitUnlockedTex = 0
    private var doorIntactTex = 0
    private var doorDamagedTex = 0
    private var doorBarricadedTex = 0
    private var doorBarricadedDamagedTex = 0
    private var defaultNormalTex = 0
    private var defaultMatTex = 0
    private var itemTex = 0
    private var documentTex = 0
    private var breakerTex = 0
    private var medkitTex = 0
    private var batteryTex = 0
    private var flareTex = 0
    private var lampTex = 0
    private var balloonTex = 0
    private var particleTex = 0
    private var contactShadowTex = 0
    private var boatTex = 0
    private var paperBoatTex = 0
    private var stormDrainTex = 0
    private var mannequinTex = 0
    private var cctvTex = 0

    // Geometry VBOs
    private var levelGpuMeshes: LevelGpuMeshes? = null
    private var doorMesh: GpuMesh? = null
    private var billboardMesh: GpuMesh? = null
    private var shadowQuadMesh: GpuMesh? = null
    private var fullscreenQuadMesh: GpuMesh? = null
    private var volumetricConeMesh: GpuMesh? = null

    private val propMeshes = HashMap<BillboardKind, GpuMesh>()
    private val killerGpuModels = HashMap<KillerType, SkinnedGpuModel>()
    private val survivorGpuModels = HashMap<ProtagonistGender, SkinnedGpuModel>()
    private val animator = SkeletalAnimator()
    private val skinMatrices = FloatArray(MAX_SKIN_BONES * 16)

    private var loadedLevelNumber = -1
    private var viewportAspect = 9f / 16f
    private var lastAppliedFov = -1f

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val lightProjMatrix = FloatArray(16)
    private val lightViewMatrix = FloatArray(16)
    private val lightVpMatrix = FloatArray(16)
    private val lightMvpMatrix = FloatArray(16)
    private val lightUniformArray = FloatArray(24)

    private var lastFrameNanos = 0L

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        resetHandlesOnContextLoss()

        val pStatic = createProgram(STATIC_VERTEX_SHADER, PBR_FRAGMENT_SHADER)
        val pSkin = createProgram(SKIN_VERTEX_SHADER, PBR_FRAGMENT_SHADER)
        val pShadow = createProgram(SHADOW_STATIC_VERTEX_SHADER, SHADOW_FRAGMENT_SHADER)
        val pShadowSkin = createProgram(SHADOW_SKIN_VERTEX_SHADER, SHADOW_FRAGMENT_SHADER)
        staticShader = if (pStatic != 0) ShaderHandles(pStatic, isSkinned = false) else null
        skinShader = if (pSkin != 0) ShaderHandles(pSkin, isSkinned = true) else null
        shadowShader = if (pShadow != 0) ShadowHandles(pShadow, isSkinned = false) else null
        shadowSkinShader = if (pShadowSkin != 0) ShadowHandles(pShadowSkin, isSkinned = true) else null

        coneProgram = createProgram(CONE_VERTEX_SHADER, CONE_FRAGMENT_SHADER)
        if (coneProgram != 0) {
            conePosLoc = GLES20.glGetAttribLocation(coneProgram, "aPosition")
            coneUvLoc = GLES20.glGetAttribLocation(coneProgram, "aTexCoord")
            coneMvpLoc = GLES20.glGetUniformLocation(coneProgram, "uMVP")
            coneColorLoc = GLES20.glGetUniformLocation(coneProgram, "uConeColor")
        }

        blitProgram = createProgram(BLIT_VERTEX_SHADER, BLIT_FRAGMENT_SHADER)
        if (blitProgram != 0) {
            blitPosLoc = GLES20.glGetAttribLocation(blitProgram, "aPosition")
            blitUvLoc = GLES20.glGetAttribLocation(blitProgram, "aTexCoord")
            blitTexLoc = GLES20.glGetUniformLocation(blitProgram, "uTexture")
        }

        doorMesh = uploadVbo(CorridorMeshBuilder.buildDoorPanelMesh())
        billboardMesh = uploadVbo(CorridorMeshBuilder.buildUnitBillboard())
        shadowQuadMesh = uploadVbo(CorridorMeshBuilder.buildFloorShadowQuad())
        fullscreenQuadMesh = uploadFullscreenQuad()
        volumetricConeMesh = uploadVbo(PropMesh3DFactory.buildVolumetricConeMesh())

        propMeshes.clear()
        propMeshes[BillboardKind.MEDKIT] = uploadVbo(PropMesh3DFactory.buildMedkitMesh())
        propMeshes[BillboardKind.BATTERY] = uploadVbo(PropMesh3DFactory.buildBatteryMesh())
        propMeshes[BillboardKind.ITEM] = uploadVbo(PropMesh3DFactory.buildItemPickupMesh())
        propMeshes[BillboardKind.FLARE] = uploadVbo(PropMesh3DFactory.buildBatteryMesh())
        propMeshes[BillboardKind.DOCUMENT] = uploadVbo(PropMesh3DFactory.buildDocumentMesh())
        propMeshes[BillboardKind.BREAKER] = uploadVbo(PropMesh3DFactory.buildBreakerMesh())
        propMeshes[BillboardKind.PAPER_BOAT] = uploadVbo(PropMesh3DFactory.buildPaperBoatMesh())
        propMeshes[BillboardKind.STORM_DRAIN] = uploadVbo(PropMesh3DFactory.buildStormDrainMesh())
        propMeshes[BillboardKind.MANNEQUIN] = uploadVbo(PropMesh3DFactory.buildMannequinMesh())
        propMeshes[BillboardKind.CCTV_MONITOR] = uploadVbo(PropMesh3DFactory.buildCctvConsoleMesh())
        propMeshes[BillboardKind.LAMP] = uploadVbo(PropMesh3DFactory.buildLampMesh())
        propMeshes[BillboardKind.BALLOON] = uploadVbo(PropMesh3DFactory.buildBalloonMesh())
        propMeshes[BillboardKind.BOAT] = uploadVbo(PropMesh3DFactory.buildSpeedboatMesh())

        defaultNormalTex = uploadSolidColorTex(128, 128, 255)
        defaultMatTex = uploadSolidColorTex(180, 12, 240) // roughness ~0.7, metallic ~0.05, ao ~0.94

        furnitureTex = uploadBitmap(ProceduralTextures.createFurnitureTexture(), repeat = false)
        hideTableTex = uploadBitmap(ProceduralTextures.createHideTableTexture(), repeat = false)
        lockerTex = uploadBitmap(ProceduralTextures.createLockerTexture(), repeat = false)
        exitLockedTex = uploadBitmap(ProceduralTextures.createExitDoorTexture(unlocked = false), repeat = false)
        exitUnlockedTex = uploadBitmap(ProceduralTextures.createExitDoorTexture(unlocked = true), repeat = false)
        doorIntactTex = uploadBitmap(ProceduralTextures.createInteractiveDoorTexture(damaged = false, barricaded = false), repeat = false)
        doorDamagedTex = uploadBitmap(ProceduralTextures.createInteractiveDoorTexture(damaged = true, barricaded = false), repeat = false)
        doorBarricadedTex = uploadBitmap(ProceduralTextures.createInteractiveDoorTexture(damaged = false, barricaded = true), repeat = false)
        doorBarricadedDamagedTex = uploadBitmap(ProceduralTextures.createInteractiveDoorTexture(damaged = true, barricaded = true), repeat = false)
        itemTex = uploadBitmap(ProceduralTextures.createItemPickupTexture(), repeat = false)
        documentTex = uploadBitmap(ProceduralTextures.createDocumentTexture(), repeat = false)
        breakerTex = uploadBitmap(ProceduralTextures.createBreakerTexture(), repeat = false)
        medkitTex = uploadBitmap(ProceduralTextures.createMedkitTexture(), repeat = false)
        batteryTex = uploadBitmap(ProceduralTextures.createBatteryTexture(), repeat = false)
        flareTex = uploadBitmap(ProceduralTextures.createFlareTexture(), repeat = false)
        lampTex = uploadBitmap(ProceduralTextures.createCeilingLampTexture(), repeat = false)
        balloonTex = uploadBitmap(ProceduralTextures.createRedBalloonTexture(), repeat = false)
        particleTex = uploadBitmap(ProceduralTextures.createParticleTexture(), repeat = false)
        contactShadowTex = uploadBitmap(ProceduralTextures.createContactShadowTexture(), repeat = false)
        boatTex = uploadBitmap(ProceduralTextures.createSpeedboatTexture(), repeat = false)
        paperBoatTex = uploadBitmap(ProceduralTextures.createPaperBoatTexture(), repeat = false)
        stormDrainTex = uploadBitmap(ProceduralTextures.createStormDrainTexture(), repeat = false)
        mannequinTex = uploadBitmap(ProceduralTextures.createMannequinTexture(), repeat = false)
        cctvTex = uploadBitmap(ProceduralTextures.createCctvMonitorTexture(), repeat = false)

        lastFrameNanos = System.nanoTime()
    }

    private fun resetHandlesOnContextLoss() {
        wallTex = 0; wallNormTex = 0; wallMatTex = 0
        floorTex = 0; floorNormTex = 0; floorMatTex = 0
        ceilTex = 0; stairTex = 0
        shadowFbo = 0; shadowTex = 0; shadowDepthRb = 0; currentShadowSize = 0
        sceneFbo = 0; sceneColorTex = 0; sceneDepthRb = 0; sceneFboW = 0; sceneFboH = 0
        levelGpuMeshes = null
        killerGpuModels.clear()
        survivorGpuModels.clear()
        loadedLevelNumber = -1
        lastAppliedFov = -1f
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        screenW = width.coerceAtLeast(1)
        screenH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, screenW, screenH)
        viewportAspect = screenW.toFloat() / screenH.toFloat()
        lastAppliedFov = -1f
        updateProjection(0f)
    }

    private fun updateProjection(fovSurgeDeg: Float, binocularsActive: Boolean = false) {
        val baseFov = when {
            binocularsActive -> 26f
            viewportAspect < 1f -> 76f
            else -> 62f
        }
        val targetFov = if (binocularsActive) 26f else (baseFov + fovSurgeDeg).coerceIn(58f, 90f)
        if (abs(targetFov - lastAppliedFov) > 0.05f) {
            Matrix.perspectiveM(projMatrix, 0, targetFov, viewportAspect, 0.12f, 56f)
            lastAppliedFov = targetFov
        }
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = now

        simulation.step(dt)
        val snap = simulation.captureRenderState()

        if (loadedLevelNumber != snap.level.levelNumber) {
            loadedLevelNumber = snap.level.levelNumber
            loadLevelGpuResources(snap)
        }

        // Stream/cache only needed 3D models for active characters
        ensureActiveModelsUploaded(snap)

        updateProjection(snap.fovSurgeDeg, snap.binocularsActive)

        val camX = snap.camX
        val camY = snap.camY
        val camZ = snap.camZ
        val dirX = cos(snap.pitch) * sin(snap.yaw)
        val dirY = sin(snap.pitch)
        val dirZ = cos(snap.pitch) * cos(snap.yaw)

        // 1. Real-Time Shadow Map Pass (MEDIUM=512, HIGH=768, ULTRA=1024; disabled on LOW)
        val desiredShadowSize = when (snap.graphicsQuality) {
            GraphicsQuality.LOW -> 0
            GraphicsQuality.MEDIUM -> 512
            GraphicsQuality.HIGH -> 768
            GraphicsQuality.ULTRA -> 1024
        }
        val shadowsActive = desiredShadowSize > 0 && shadowShader != null && shadowSkinShader != null
        if (shadowsActive) {
            ensureShadowFbo(desiredShadowSize)
            renderShadowMapPass(snap, camX, camY, camZ, dirX, dirZ)
        } else {
            Matrix.setIdentityM(lightVpMatrix, 0)
        }

        // 2. Dynamic Resolution Scaling FBO Setup (LOW=0.72x, MEDIUM=0.85x, HIGH/ULTRA=1.0x)
        val resScale = when (snap.graphicsQuality) {
            GraphicsQuality.LOW -> 0.72f
            GraphicsQuality.MEDIUM -> 0.85f
            GraphicsQuality.HIGH, GraphicsQuality.ULTRA -> 1.0f
        }
        val useDynamicFbo = resScale < 0.99f && blitProgram != 0
        if (useDynamicFbo) {
            val targetW = (screenW * resScale).toInt().coerceAtLeast(240)
            val targetH = (screenH * resScale).toInt().coerceAtLeast(360)
            ensureSceneFbo(targetW, targetH)
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, sceneFbo)
            GLES20.glViewport(0, 0, sceneFboW, sceneFboH)
        } else {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
            GLES20.glViewport(0, 0, screenW, screenH)
        }

        renderMainScenePass(snap, camX, camY, camZ, dirX, dirY, dirZ, shadowsActive)

        // Blit scaled FBO to screen if Dynamic Resolution is active
        if (useDynamicFbo) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
            GLES20.glViewport(0, 0, screenW, screenH)
            blitSceneToScreen()
        }
    }

    private fun renderShadowMapPass(
        snap: RenderFrameState,
        camX: Float,
        camY: Float,
        camZ: Float,
        dirX: Float,
        dirZ: Float
    ) {
        val levelMeshes = levelGpuMeshes ?: return
        val sProg = shadowShader ?: return
        val skProg = shadowSkinShader ?: return
        if (shadowFbo == 0) return

        // Overhead angled horror spotlight following player corridor sector
        val focusX = camX + dirX * 3.2f
        val focusZ = camZ + dirZ * 3.2f
        val eyeX = focusX - dirX * 2.5f + 2.2f
        val eyeY = camY + 6.8f
        val eyeZ = focusZ - dirZ * 2.5f + 2.2f

        Matrix.orthoM(lightProjMatrix, 0, -11.5f, 11.5f, -11.5f, 11.5f, 0.5f, 28f)
        Matrix.setLookAtM(lightViewMatrix, 0, eyeX, eyeY, eyeZ, focusX, camY - 1.0f, focusZ, 0f, 1f, 0f)
        Matrix.multiplyMM(lightVpMatrix, 0, lightProjMatrix, 0, lightViewMatrix, 0)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shadowFbo)
        GLES20.glViewport(0, 0, currentShadowSize, currentShadowSize)
        GLES20.glClearColor(1f, 1f, 1f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_FRONT) // reduces shadow acne on thin walls

        // Static world geometry shadow pass
        GLES20.glUseProgram(sProg.program)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(lightMvpMatrix, 0, lightVpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(sProg.uLightMvp, 1, false, lightMvpMatrix, 0)
        drawShadowMesh(sProg, levelMeshes.walls)
        drawShadowMesh(sProg, levelMeshes.furniture)
        drawShadowMesh(sProg, levelMeshes.hideTables)
        drawShadowMesh(sProg, levelMeshes.lockers)

        val dMesh = doorMesh
        if (dMesh != null) {
            for (d in snap.doors) {
                computeDoorModelMatrix(d)
                Matrix.multiplyMM(lightMvpMatrix, 0, lightVpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(sProg.uLightMvp, 1, false, lightMvpMatrix, 0)
                drawShadowMesh(sProg, dMesh)
            }
        }

        // Animated 3D Characters shadow pass (so killers & survivor cast real animated shadows!)
        GLES20.glUseProgram(skProg.program)
        for (ch in snap.characters3d) {
            val gpuModel = resolveCharacterGpuModel(ch) ?: continue
            animator.computeSkinMatrices(gpuModel.source, ch, skinMatrices)
            computeCharacterModelMatrix(ch)
            Matrix.multiplyMM(lightMvpMatrix, 0, lightVpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(skProg.uLightMvp, 1, false, lightMvpMatrix, 0)
            GLES20.glUniformMatrix4fv(skProg.uBones, MAX_SKIN_BONES, false, skinMatrices, 0)
            for (part in gpuModel.parts) {
                drawShadowSkinnedPart(skProg, part)
            }
        }

        GLES20.glCullFace(GLES20.GL_BACK)
    }

    private fun renderMainScenePass(
        snap: RenderFrameState,
        camX: Float,
        camY: Float,
        camZ: Float,
        dirX: Float,
        dirY: Float,
        dirZ: Float,
        shadowsActive: Boolean
    ) {
        val theme = snap.level.theme
        val blackout = snap.blackoutFactor
        val dread = snap.dreadLevel
        val nv = if (snap.nightVisionOn) 1f else 0f
        val thunder = snap.thunderFlash * 0.48f
        val nmRed = snap.nightmareRedFactor
        val nmPurp = snap.nightmarePurpleFactor
        val tealMist = snap.tealMistFactor

        val fogR = if (snap.nightVisionOn) 0.03f else ((theme.fogR * 0.72f + dread * 0.035f + nmRed * 0.12f + nmPurp * 0.08f) * (1f - blackout * 0.50f) + thunder).coerceAtMost(0.88f)
        val fogG = if (snap.nightVisionOn) 0.14f else ((theme.fogG * 0.78f + tealMist * 0.11f) * (1f - dread * 0.22f - nmRed * 0.45f - nmPurp * 0.38f).coerceAtLeast(0.10f) * (1f - blackout * 0.50f) + thunder).coerceAtMost(0.90f)
        val fogB = if (snap.nightVisionOn) 0.05f else ((theme.fogB * 0.92f + 0.025f + nmPurp * 0.16f + tealMist * 0.14f) * (1f - blackout * 0.46f) + thunder * 1.15f).coerceAtMost(0.95f)

        GLES20.glClearColor(fogR, fogG, fogB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val levelMeshes = levelGpuMeshes ?: return
        val sShader = staticShader ?: return

        Matrix.setLookAtM(
            viewMatrix, 0,
            camX, camY, camZ,
            camX + dirX, camY + dirY, camZ + dirZ,
            snap.rollTilt, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        lightUniformArray.fill(0f)
        val lightLimit = snap.graphicsQuality.maxPointLights.coerceAtMost(6)
        for (i in 0 until lightLimit) {
            if (i < snap.activeLights.size) {
                val l = snap.activeLights[i]
                lightUniformArray[i * 4 + 0] = l.x
                lightUniformArray[i * 4 + 1] = l.y
                lightUniformArray[i * 4 + 2] = l.z
                lightUniformArray[i * 4 + 3] = l.intensity * (1f - blackout * 0.65f)
            }
        }

        val fogDensity = (theme.fogDensity * snap.graphicsQuality.fogQuality * (1f - nv * 0.35f) + blackout * 0.045f).coerceAtLeast(0.04f)
        val ambientVal = (theme.ambientBoost * (1f - blackout * 0.45f) + nv * 0.42f + thunder * 0.85f).coerceAtLeast(0.18f)

        fun bindCommonPbrUniforms(sh: ShaderHandles) {
            GLES20.glUseProgram(sh.program)
            GLES20.glUniform3f(sh.uCamPos, camX, camY, camZ)
            GLES20.glUniform3f(sh.uCamDir, dirX, dirY, dirZ)
            GLES20.glUniform1f(sh.uFlashOn, if (snap.flashlightOn) 1f else 0f)
            GLES20.glUniform1f(sh.uFlashPower, snap.flashlightIntensity)
            GLES20.glUniform1f(sh.uNightVision, nv)
            GLES20.glUniform1f(sh.uBrightness, snap.brightnessBoost)
            GLES20.glUniform3f(sh.uFogColor, fogR, fogG, fogB)
            GLES20.glUniform1f(sh.uFogDensity, fogDensity)
            GLES20.glUniform1f(sh.uAmbient, ambientVal)
            GLES20.glUniform3f(sh.uLightColor, theme.lightR, theme.lightG, theme.lightB)
            GLES20.glUniform3f(sh.uNightmareShift, nmRed, nmPurp, tealMist)
            GLES20.glUniform4fv(sh.uLights, 6, lightUniformArray, 0)
            GLES20.glUniform1f(sh.uShadowsEnabled, if (shadowsActive && shadowTex != 0) 1f else 0f)
            GLES20.glUniform1i(sh.uTexture, 0)
            GLES20.glUniform1i(sh.uNormalMap, 1)
            GLES20.glUniform1i(sh.uMaterialMap, 2)
            GLES20.glUniform1i(sh.uShadowMap, 3)

            if (shadowsActive && shadowTex != 0) {
                GLES20.glActiveTexture(GLES20.GL_TEXTURE3)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shadowTex)
            }
        }

        // A. Static Level Architecture + PBR Wet Floors & Doors
        bindCommonPbrUniforms(sShader)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(lightMvpMatrix, 0, lightVpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(sShader.uModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(sShader.uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(sShader.uLightMvp, 1, false, lightMvpMatrix, 0)
        GLES20.glUniform1f(sShader.uIsBillboard, 0f)
        GLES20.glUniform1f(sShader.uIsKiller, 0f)
        GLES20.glUniform1f(sShader.uEmissiveBoost, 0f)
        GLES20.glUniform3f(sShader.uTint, 1f, 1f, 1f)
        GLES20.glUniform3f(sShader.uMatParams, 0.75f, 0.04f, 1f)

        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        val specScale = if (snap.graphicsQuality.enableShadows) 1f else 0.45f

        GLES20.glUniform1f(sShader.uSpecStrength, 0.34f * specScale)
        drawPbrStaticMesh(sShader, levelMeshes.walls, wallTex, wallNormTex, wallMatTex)

        val isWetOrPolished = theme.hasRain ||
            theme == com.example.data.CorridorTheme.COSTUME_SHOP ||
            theme == com.example.data.CorridorTheme.NIGHT_SHIFT_HOSPITAL ||
            theme == com.example.data.CorridorTheme.USA_CROSSOVER_CORRIDOR ||
            theme == com.example.data.CorridorTheme.SEWER_NEIGHBORHOOD ||
            theme == com.example.data.CorridorTheme.BLACKWOOD_FACILITY_MANSION
        GLES20.glUniform1f(sShader.uSpecStrength, (if (isWetOrPolished) 0.92f else 0.52f) * specScale)
        GLES20.glUniform3f(sShader.uMatParams, PbrMaterialLibrary.floorRoughnessForTheme(theme), 0.06f, 1f)
        drawPbrStaticMesh(sShader, levelMeshes.floors, floorTex, floorNormTex, floorMatTex)

        GLES20.glUniform3f(sShader.uMatParams, 0.85f, 0.02f, 1f)
        GLES20.glUniform1f(sShader.uSpecStrength, 0.14f * specScale)
        drawPbrStaticMesh(sShader, levelMeshes.ceilings, ceilTex, defaultNormalTex, defaultMatTex)

        GLES20.glUniform1f(sShader.uSpecStrength, 0.35f * specScale)
        drawPbrStaticMesh(sShader, levelMeshes.furniture, furnitureTex, defaultNormalTex, defaultMatTex)
        drawPbrStaticMesh(sShader, levelMeshes.doorFrames, furnitureTex, defaultNormalTex, defaultMatTex)
        drawPbrStaticMesh(sShader, levelMeshes.hideTables, hideTableTex, defaultNormalTex, defaultMatTex)
        drawPbrStaticMesh(sShader, levelMeshes.stairs, stairTex, defaultNormalTex, defaultMatTex)

        GLES20.glUniform3f(sShader.uMatParams, 0.32f, 0.72f, 1f)
        GLES20.glUniform1f(sShader.uSpecStrength, 0.72f * specScale)
        drawPbrStaticMesh(sShader, levelMeshes.lockers, lockerTex, defaultNormalTex, defaultMatTex)

        GLES20.glUniform3f(sShader.uMatParams, 0.42f, 0.35f, 1f)
        GLES20.glUniform1f(sShader.uSpecStrength, 0.62f * specScale)
        GLES20.glUniform1f(sShader.uEmissiveBoost, if (snap.exitUnlocked) 0.42f else 0.22f)
        drawPbrStaticMesh(sShader, levelMeshes.exitDoor, if (snap.exitUnlocked) exitUnlockedTex else exitLockedTex, defaultNormalTex, defaultMatTex)

        // Doors
        val dMesh = doorMesh
        if (dMesh != null && snap.doors.isNotEmpty()) {
            GLES20.glUniform1f(sShader.uEmissiveBoost, 0.06f)
            GLES20.glUniform1f(sShader.uSpecStrength, 0.42f * specScale)
            GLES20.glUniform3f(sShader.uMatParams, 0.62f, 0.05f, 1f)
            for (d in snap.doors) {
                val texId = when {
                    d.isBarricaded && d.isDamaged -> doorBarricadedDamagedTex
                    d.isBarricaded -> doorBarricadedTex
                    d.isDamaged -> doorDamagedTex
                    else -> doorIntactTex
                }
                computeDoorModelMatrix(d)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                Matrix.multiplyMM(lightMvpMatrix, 0, lightVpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(sShader.uModel, 1, false, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(sShader.uMvp, 1, false, mvpMatrix, 0)
                GLES20.glUniformMatrix4fv(sShader.uLightMvp, 1, false, lightMvpMatrix, 0)
                drawPbrStaticMesh(sShader, dMesh, texId, defaultNormalTex, defaultMatTex)
            }
        }

        // B. Solid 3D World Props (Replacing flat 2D billboard pickups, lamps, boats, drains, mannequins, consoles)
        GLES20.glUniform1f(sShader.uSpecStrength, 0.68f * specScale)
        GLES20.glUniform3f(sShader.uMatParams, 0.36f, 0.30f, 1f)
        for (sp in snap.billboards) {
            if (sp.kind == BillboardKind.PARTICLE) continue
            val mesh3d = propMeshes[sp.kind] ?: continue
            val texId = propTextureFor(sp.kind)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sp.x, sp.y, sp.z)
            if (sp.yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, sp.yawDeg, 0f, 1f, 0f)
            if (sp.tiltDeg != 0f) Matrix.rotateM(modelMatrix, 0, sp.tiltDeg, 0f, 0f, 1f)
            val s = when (sp.kind) {
                BillboardKind.MANNEQUIN, BillboardKind.BOAT, BillboardKind.STORM_DRAIN, BillboardKind.CCTV_MONITOR -> 1.0f
                else -> 1.0f
            }
            Matrix.scaleM(modelMatrix, 0, s, s, s)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            Matrix.multiplyMM(lightMvpMatrix, 0, lightVpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(sShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(sShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(sShader.uLightMvp, 1, false, lightMvpMatrix, 0)
            GLES20.glUniform1f(sShader.uEmissiveBoost, sp.emissiveBoost)
            GLES20.glUniform3f(sShader.uTint, sp.tintR, sp.tintG, sp.tintB)
            drawPbrStaticMesh(sShader, mesh3d, texId, defaultNormalTex, defaultMatTex)
        }

        // C. Genuine Rigged 3D Skeletal Characters (Killers + Third-Person Survivor) with Back-Face Culling ON!
        val skShader = skinShader
        if (skShader != null && snap.characters3d.isNotEmpty()) {
            bindCommonPbrUniforms(skShader)
            GLES20.glEnable(GLES20.GL_CULL_FACE)
            GLES20.glCullFace(GLES20.GL_BACK)
            GLES20.glDisable(GLES20.GL_BLEND)
            GLES20.glDepthMask(true)

            for (ch in snap.characters3d) {
                val gpuModel = resolveCharacterGpuModel(ch) ?: continue
                animator.computeSkinMatrices(gpuModel.source, ch, skinMatrices)
                computeCharacterModelMatrix(ch)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                Matrix.multiplyMM(lightMvpMatrix, 0, lightVpMatrix, 0, modelMatrix, 0)

                GLES20.glUniformMatrix4fv(skShader.uModel, 1, false, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(skShader.uMvp, 1, false, mvpMatrix, 0)
                GLES20.glUniformMatrix4fv(skShader.uLightMvp, 1, false, lightMvpMatrix, 0)
                GLES20.glUniformMatrix4fv(skShader.uBones, MAX_SKIN_BONES, false, skinMatrices, 0)
                GLES20.glUniform1f(skShader.uIsBillboard, 0f)
                GLES20.glUniform1f(skShader.uIsKiller, if (ch.isSurvivor) 0.55f else 1.0f)
                GLES20.glUniform1f(skShader.uSpecStrength, 0.85f * specScale)
                GLES20.glUniform3f(skShader.uTint, 1f, 1f, 1f)

                for (part in gpuModel.parts) {
                    GLES20.glUniform1f(skShader.uEmissiveBoost, ch.emissiveBoost + part.emissiveBoost)
                    GLES20.glUniform3f(skShader.uMatParams, part.roughness, part.metallic, 1f)
                    drawSkinnedPart(skShader, part)
                }
            }
        }

        // D. Soft Ground Contact Shadows under Characters
        val sqMesh = shadowQuadMesh
        if (sqMesh != null && snap.characters3d.isNotEmpty()) {
            bindCommonPbrUniforms(sShader)
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            GLES20.glUniform1f(sShader.uIsBillboard, 1f)
            GLES20.glUniform1f(sShader.uIsKiller, 0f)
            GLES20.glUniform1f(sShader.uSpecStrength, 0f)
            GLES20.glUniform1f(sShader.uEmissiveBoost, 0f)
            GLES20.glUniform3f(sShader.uTint, 1f, 1f, 1f)
            for (ch in snap.characters3d) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, ch.x, ch.groundY + 0.015f, ch.z)
                val w = 0.88f * ch.scale
                Matrix.scaleM(modelMatrix, 0, w, 1f, w)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(sShader.uModel, 1, false, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(sShader.uMvp, 1, false, mvpMatrix, 0)
                drawPbrStaticMesh(sShader, sqMesh, contactShadowTex, defaultNormalTex, defaultMatTex)
            }
        }

        // E. Rain Streaks, Dust Motes & Wood Splinters
        val bbMesh = billboardMesh
        if (bbMesh != null) {
            bindCommonPbrUniforms(sShader)
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            GLES20.glUniform1f(sShader.uIsBillboard, 1f)
            GLES20.glUniform1f(sShader.uIsKiller, 0f)
            GLES20.glUniform1f(sShader.uSpecStrength, 0f)

            for (sp in snap.billboards) {
                if (sp.kind != BillboardKind.PARTICLE) continue
                val angleRad = atan2(camX - sp.x, camZ - sp.z)
                val angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat()
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sp.x, sp.y, sp.z)
                Matrix.rotateM(modelMatrix, 0, angleDeg, 0f, 1f, 0f)
                if (sp.tiltDeg != 0f) Matrix.rotateM(modelMatrix, 0, sp.tiltDeg, 0f, 0f, 1f)
                Matrix.scaleM(modelMatrix, 0, sp.width, sp.height, 1f)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(sShader.uModel, 1, false, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(sShader.uMvp, 1, false, mvpMatrix, 0)
                GLES20.glUniform1f(sShader.uEmissiveBoost, sp.emissiveBoost)
                GLES20.glUniform3f(sShader.uTint, sp.tintR, sp.tintG, sp.tintB)
                drawPbrStaticMesh(sShader, bbMesh, particleTex, defaultNormalTex, defaultMatTex)
            }
        }

        // F. Volumetric Flashlight Cone Haze (HIGH / ULTRA when flashlight is ON)
        val cMesh = volumetricConeMesh
        if (cMesh != null && coneProgram != 0 && snap.flashlightOn && snap.graphicsQuality != GraphicsQuality.LOW) {
            drawVolumetricFlashlightCone(cMesh, snap, camX, camY, camZ)
        }

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawVolumetricFlashlightCone(
        coneMesh: GpuMesh,
        snap: RenderFrameState,
        camX: Float,
        camY: Float,
        camZ: Float
    ) {
        GLES20.glUseProgram(coneProgram)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        val yawDeg = Math.toDegrees(snap.yaw.toDouble()).toFloat()
        val pitchDeg = Math.toDegrees((-snap.pitch).toDouble()).toFloat()
        Matrix.setIdentityM(modelMatrix, 0)
        val rightX = -cos(snap.yaw)
        val rightZ = sin(snap.yaw)
        Matrix.translateM(modelMatrix, 0, camX + rightX * 0.16f, camY - 0.14f, camZ + rightZ * 0.16f)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(coneMvpLoc, 1, false, mvpMatrix, 0)
        val beamAlpha = (0.065f * snap.flashlightIntensity).coerceIn(0.02f, 0.14f)
        if (snap.nightVisionOn) {
            GLES20.glUniform4f(coneColorLoc, 0.25f, 0.95f, 0.35f, beamAlpha)
        } else {
            GLES20.glUniform4f(coneColorLoc, 1.0f, 0.95f, 0.82f, beamAlpha)
        }

        val strideBytes = CorridorMeshBuilder.STRIDE_FLOATS * 4
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, coneMesh.vboId)
        GLES20.glEnableVertexAttribArray(conePosLoc)
        GLES20.glVertexAttribPointer(conePosLoc, 3, GLES20.GL_FLOAT, false, strideBytes, 0)
        GLES20.glEnableVertexAttribArray(coneUvLoc)
        GLES20.glVertexAttribPointer(coneUvLoc, 2, GLES20.GL_FLOAT, false, strideBytes, 6 * 4)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, coneMesh.vertexCount)
        GLES20.glDisableVertexAttribArray(conePosLoc)
        GLES20.glDisableVertexAttribArray(coneUvLoc)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun computeDoorModelMatrix(d: DoorRenderData) {
        Matrix.setIdentityM(modelMatrix, 0)
        val baseX = d.gridX * CorridorMeshBuilder.CELL_SIZE
        val baseZ = d.gridZ * CorridorMeshBuilder.CELL_SIZE
        val halfCell = CorridorMeshBuilder.CELL_SIZE * 0.5f
        if (d.spansAlongX) {
            Matrix.translateM(modelMatrix, 0, baseX + d.shakeOffsetX, d.baseY, baseZ + halfCell + d.shakeOffsetZ)
            Matrix.rotateM(modelMatrix, 0, d.openAngleDeg, 0f, 1f, 0f)
        } else {
            Matrix.translateM(modelMatrix, 0, baseX + halfCell + d.shakeOffsetX, d.baseY, baseZ + d.shakeOffsetZ)
            Matrix.rotateM(modelMatrix, 0, -90f + d.openAngleDeg, 0f, 1f, 0f)
        }
    }

    private fun computeCharacterModelMatrix(ch: Character3DRenderData) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, ch.x, ch.y, ch.z)
        Matrix.rotateM(modelMatrix, 0, ch.yawDeg, 0f, 1f, 0f)
        if (ch.tiltDeg != 0f) {
            Matrix.rotateM(modelMatrix, 0, ch.tiltDeg, 0f, 0f, 1f)
        }
        if (ch.scale != 1f) {
            Matrix.scaleM(modelMatrix, 0, 1f, ch.scale, 1f)
        }
    }

    private fun propTextureFor(kind: BillboardKind): Int = when (kind) {
        BillboardKind.BOAT -> boatTex
        BillboardKind.PAPER_BOAT -> paperBoatTex
        BillboardKind.STORM_DRAIN -> stormDrainTex
        BillboardKind.MANNEQUIN -> mannequinTex
        BillboardKind.CCTV_MONITOR -> cctvTex
        BillboardKind.ITEM -> itemTex
        BillboardKind.DOCUMENT -> documentTex
        BillboardKind.BREAKER -> breakerTex
        BillboardKind.MEDKIT -> medkitTex
        BillboardKind.BATTERY -> batteryTex
        BillboardKind.FLARE -> flareTex
        BillboardKind.LAMP -> lampTex
        BillboardKind.BALLOON -> balloonTex
        else -> particleTex
    }

    private fun loadLevelGpuResources(snap: RenderFrameState) {
        deleteTexIfValid(wallTex); deleteTexIfValid(wallNormTex); deleteTexIfValid(wallMatTex)
        deleteTexIfValid(floorTex); deleteTexIfValid(floorNormTex); deleteTexIfValid(floorMatTex)
        deleteTexIfValid(ceilTex); deleteTexIfValid(stairTex)
        deleteLevelGpuMeshes(levelGpuMeshes)

        val wallBmp = ProceduralTextures.createWallTexture(snap.level.theme)
        val wallPbr = PbrMaterialLibrary.generateEnvironmentMaps(wallBmp, baseRoughness = 0.78f, baseMetallic = 0.04f, wetPuddles = false)
        wallTex = uploadBitmap(wallBmp, repeat = true)
        wallNormTex = uploadBitmap(wallPbr.normalMap, repeat = true)
        wallMatTex = uploadBitmap(wallPbr.materialMap, repeat = true)

        val floorBmp = ProceduralTextures.createFloorTexture(snap.level.theme)
        val isWet = snap.level.theme.hasRain ||
            snap.level.theme == com.example.data.CorridorTheme.COSTUME_SHOP ||
            snap.level.theme == com.example.data.CorridorTheme.NIGHT_SHIFT_HOSPITAL ||
            snap.level.theme == com.example.data.CorridorTheme.SEWER_NEIGHBORHOOD ||
            snap.level.theme == com.example.data.CorridorTheme.BLACKWOOD_FACILITY_MANSION
        val floorPbr = PbrMaterialLibrary.generateEnvironmentMaps(
            floorBmp,
            baseRoughness = PbrMaterialLibrary.floorRoughnessForTheme(snap.level.theme),
            baseMetallic = 0.06f,
            wetPuddles = isWet
        )
        floorTex = uploadBitmap(floorBmp, repeat = true)
        floorNormTex = uploadBitmap(floorPbr.normalMap, repeat = true)
        floorMatTex = uploadBitmap(floorPbr.materialMap, repeat = true)

        ceilTex = uploadBitmap(ProceduralTextures.createCeilingTexture(snap.level.theme), repeat = true)
        stairTex = uploadBitmap(ProceduralTextures.createStairTexture(snap.level.theme), repeat = true)

        val built = CorridorMeshBuilder.buildLevelMeshes(snap.level)
        levelGpuMeshes = LevelGpuMeshes(
            walls = uploadVbo(built.walls),
            floors = uploadVbo(built.floors),
            ceilings = uploadVbo(built.ceilings),
            lockers = uploadVbo(built.lockers),
            exitDoor = uploadVbo(built.exitDoor),
            furniture = uploadVbo(built.furniture),
            hideTables = uploadVbo(built.hideTables),
            doorFrames = uploadVbo(built.doorFrames),
            stairs = uploadVbo(built.stairs)
        )
    }

    private fun ensureActiveModelsUploaded(snap: RenderFrameState) {
        val neededKillers = snap.characters3d.mapNotNull { it.killerType }.toSet()
        // Evict unused killer GPU buffers on episode change to keep VRAM low
        val unusedKillers = killerGpuModels.keys.filter { it !in neededKillers }
        for (uk in unusedKillers) {
            killerGpuModels.remove(uk)?.let(::deleteSkinnedGpuModel)
        }
        ModelAssetRegistry.retainOnly(neededKillers)

        for (kt in neededKillers) {
            if (kt !in killerGpuModels) {
                val model = ModelAssetRegistry.getKillerModel(context, kt)
                killerGpuModels[kt] = uploadSkinnedModel(model)
            }
        }
        if (snap.characters3d.any { it.isSurvivor }) {
            val g = snap.protagonistGender
            if (g !in survivorGpuModels) {
                survivorGpuModels[g] = uploadSkinnedModel(ModelAssetRegistry.getSurvivorModel(context, g))
            }
        }
    }

    private fun resolveCharacterGpuModel(ch: Character3DRenderData): SkinnedGpuModel? {
        return if (ch.isSurvivor) {
            survivorGpuModels[ch.survivorGender]
        } else {
            ch.killerType?.let { killerGpuModels[it] }
        }
    }

    private fun uploadSkinnedModel(model: SkinnedModel3D): SkinnedGpuModel {
        val partsOut = model.primitives.map { prim ->
            val vBuf = ByteBuffer.allocateDirect(prim.vertices.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            vBuf.put(prim.vertices).position(0)
            val iBuf = ByteBuffer.allocateDirect(prim.indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
            iBuf.put(prim.indices).position(0)

            val bufs = IntArray(2)
            GLES20.glGenBuffers(2, bufs, 0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, bufs[0])
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, prim.vertices.size * 4, vBuf, GLES20.GL_STATIC_DRAW)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, bufs[1])
            GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, prim.indices.size * 2, iBuf, GLES20.GL_STATIC_DRAW)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)

            val alb = if (prim.material.embeddedAlbedoRes != 0) {
                val raw = runCatching {
                    android.graphics.BitmapFactory.decodeResource(context.resources, prim.material.embeddedAlbedoRes)
                }.getOrNull()
                if (raw != null) {
                    val cropX = (raw.width * 0.06f).toInt().coerceAtLeast(0)
                    val cropY = (raw.height * 0.04f).toInt().coerceAtLeast(0)
                    val cropW = (raw.width * 0.88f).toInt().coerceIn(1, raw.width - cropX)
                    val cropH = (raw.height * 0.82f).toInt().coerceIn(1, raw.height - cropY)
                    val cropped = android.graphics.Bitmap.createBitmap(raw, cropX, cropY, cropW, cropH)
                    val scaled = android.graphics.Bitmap.createScaledBitmap(cropped, 256, 256, true)
                    if (cropped !== raw && cropped !== scaled) cropped.recycle()
                    if (raw !== scaled) raw.recycle()
                    scaled
                } else {
                    PbrMaterialLibrary.createMaterialAlbedo(prim.material)
                }
            } else {
                PbrMaterialLibrary.createMaterialAlbedo(prim.material)
            }
            val nrm = if (prim.material.embeddedAlbedoRes != 0) {
                PbrMaterialLibrary.generateNormalMapFromAlbedo(alb, strength = 1.15f)
            } else {
                PbrMaterialLibrary.createMaterialNormal(prim.material, alb)
            }
            val mat = PbrMaterialLibrary.createMaterialRoughnessMetallic(prim.material)
            val useRepeat = !prim.material.clampTexture

            val aTex = uploadBitmap(alb, repeat = useRepeat)
            val nTex = uploadBitmap(nrm, repeat = useRepeat)
            val mTex = uploadBitmap(mat, repeat = useRepeat)

            SkinnedGpuPart(
                vboId = bufs[0],
                iboId = bufs[1],
                indexCount = prim.indices.size,
                albedoTex = aTex,
                normalTex = nTex,
                materialTex = mTex,
                baseR = prim.material.baseColorR,
                baseG = prim.material.baseColorG,
                baseB = prim.material.baseColorB,
                metallic = prim.material.metallic,
                roughness = prim.material.roughness,
                emissiveBoost = prim.material.emissiveBoost
            )
        }
        return SkinnedGpuModel(model, partsOut)
    }

    private fun deleteSkinnedGpuModel(m: SkinnedGpuModel) {
        for (p in m.parts) {
            GLES20.glDeleteBuffers(2, intArrayOf(p.vboId, p.iboId), 0)
            deleteTexIfValid(p.albedoTex)
            deleteTexIfValid(p.normalTex)
            deleteTexIfValid(p.materialTex)
        }
    }

    private fun ensureShadowFbo(size: Int) {
        if (shadowFbo != 0 && currentShadowSize == size) return
        if (shadowFbo != 0) {
            GLES20.glDeleteFramebuffers(1, intArrayOf(shadowFbo), 0)
            GLES20.glDeleteRenderbuffers(1, intArrayOf(shadowDepthRb), 0)
            deleteTexIfValid(shadowTex)
        }
        val fbos = IntArray(1); val texs = IntArray(1); val rbs = IntArray(1)
        GLES20.glGenFramebuffers(1, fbos, 0)
        GLES20.glGenTextures(1, texs, 0)
        GLES20.glGenRenderbuffers(1, rbs, 0)

        shadowFbo = fbos[0]; shadowTex = texs[0]; shadowDepthRb = rbs[0]
        currentShadowSize = size

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shadowTex)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, size, size, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, shadowDepthRb)
        GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, GLES20.GL_DEPTH_COMPONENT16, size, size)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shadowFbo)
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, shadowTex, 0)
        GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_RENDERBUFFER, shadowDepthRb)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
    }

    private fun ensureSceneFbo(w: Int, h: Int) {
        if (sceneFbo != 0 && sceneFboW == w && sceneFboH == h) return
        if (sceneFbo != 0) {
            GLES20.glDeleteFramebuffers(1, intArrayOf(sceneFbo), 0)
            GLES20.glDeleteRenderbuffers(1, intArrayOf(sceneDepthRb), 0)
            deleteTexIfValid(sceneColorTex)
        }
        val fbos = IntArray(1); val texs = IntArray(1); val rbs = IntArray(1)
        GLES20.glGenFramebuffers(1, fbos, 0)
        GLES20.glGenTextures(1, texs, 0)
        GLES20.glGenRenderbuffers(1, rbs, 0)

        sceneFbo = fbos[0]; sceneColorTex = texs[0]; sceneDepthRb = rbs[0]
        sceneFboW = w; sceneFboH = h

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, sceneColorTex)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, sceneDepthRb)
        GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, GLES20.GL_DEPTH_COMPONENT16, w, h)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, sceneFbo)
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, sceneColorTex, 0)
        GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_RENDERBUFFER, sceneDepthRb)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
    }

    private fun blitSceneToScreen() {
        val fq = fullscreenQuadMesh ?: return
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(blitProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, sceneColorTex)
        GLES20.glUniform1i(blitTexLoc, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, fq.vboId)
        GLES20.glEnableVertexAttribArray(blitPosLoc)
        GLES20.glVertexAttribPointer(blitPosLoc, 2, GLES20.GL_FLOAT, false, 16, 0)
        GLES20.glEnableVertexAttribArray(blitUvLoc)
        GLES20.glVertexAttribPointer(blitUvLoc, 2, GLES20.GL_FLOAT, false, 16, 8)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, fq.vertexCount)
        GLES20.glDisableVertexAttribArray(blitPosLoc)
        GLES20.glDisableVertexAttribArray(blitUvLoc)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun drawShadowMesh(sh: ShadowHandles, mesh: GpuMesh) {
        if (mesh.vertexCount == 0 || mesh.vboId == 0) return
        val strideBytes = CorridorMeshBuilder.STRIDE_FLOATS * 4
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mesh.vboId)
        GLES20.glEnableVertexAttribArray(sh.aPos)
        GLES20.glVertexAttribPointer(sh.aPos, 3, GLES20.GL_FLOAT, false, strideBytes, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
        GLES20.glDisableVertexAttribArray(sh.aPos)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun drawShadowSkinnedPart(sh: ShadowHandles, part: SkinnedGpuPart) {
        if (part.indexCount == 0) return
        val strideBytes = SKINNED_STRIDE_FLOATS * 4
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, part.vboId)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, part.iboId)
        GLES20.glEnableVertexAttribArray(sh.aPos)
        GLES20.glVertexAttribPointer(sh.aPos, 3, GLES20.GL_FLOAT, false, strideBytes, 0)
        GLES20.glEnableVertexAttribArray(sh.aJoints)
        GLES20.glVertexAttribPointer(sh.aJoints, 4, GLES20.GL_FLOAT, false, strideBytes, 11 * 4)
        GLES20.glEnableVertexAttribArray(sh.aWeights)
        GLES20.glVertexAttribPointer(sh.aWeights, 4, GLES20.GL_FLOAT, false, strideBytes, 15 * 4)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, part.indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glDisableVertexAttribArray(sh.aPos)
        GLES20.glDisableVertexAttribArray(sh.aJoints)
        GLES20.glDisableVertexAttribArray(sh.aWeights)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    private fun drawPbrStaticMesh(sh: ShaderHandles, mesh: GpuMesh, albedoTex: Int, normTex: Int, matTex: Int) {
        if (mesh.vertexCount == 0 || mesh.vboId == 0 || albedoTex == 0) return
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, albedoTex)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (normTex != 0) normTex else defaultNormalTex)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (matTex != 0) matTex else defaultMatTex)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mesh.vboId)
        val strideBytes = CorridorMeshBuilder.STRIDE_FLOATS * 4
        GLES20.glEnableVertexAttribArray(sh.aPos)
        GLES20.glVertexAttribPointer(sh.aPos, 3, GLES20.GL_FLOAT, false, strideBytes, 0)
        GLES20.glEnableVertexAttribArray(sh.aNormal)
        GLES20.glVertexAttribPointer(sh.aNormal, 3, GLES20.GL_FLOAT, false, strideBytes, 3 * 4)
        GLES20.glEnableVertexAttribArray(sh.aUv)
        GLES20.glVertexAttribPointer(sh.aUv, 2, GLES20.GL_FLOAT, false, strideBytes, 6 * 4)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)

        GLES20.glDisableVertexAttribArray(sh.aPos)
        GLES20.glDisableVertexAttribArray(sh.aNormal)
        GLES20.glDisableVertexAttribArray(sh.aUv)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun drawSkinnedPart(sh: ShaderHandles, part: SkinnedGpuPart) {
        if (part.indexCount == 0) return
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, part.albedoTex)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, part.normalTex)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, part.materialTex)

        val strideBytes = SKINNED_STRIDE_FLOATS * 4
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, part.vboId)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, part.iboId)

        GLES20.glEnableVertexAttribArray(sh.aPos)
        GLES20.glVertexAttribPointer(sh.aPos, 3, GLES20.GL_FLOAT, false, strideBytes, 0)
        GLES20.glEnableVertexAttribArray(sh.aNormal)
        GLES20.glVertexAttribPointer(sh.aNormal, 3, GLES20.GL_FLOAT, false, strideBytes, 3 * 4)
        GLES20.glEnableVertexAttribArray(sh.aUv)
        GLES20.glVertexAttribPointer(sh.aUv, 2, GLES20.GL_FLOAT, false, strideBytes, 6 * 4)
        GLES20.glEnableVertexAttribArray(sh.aTangent)
        GLES20.glVertexAttribPointer(sh.aTangent, 3, GLES20.GL_FLOAT, false, strideBytes, 8 * 4)
        GLES20.glEnableVertexAttribArray(sh.aJoints)
        GLES20.glVertexAttribPointer(sh.aJoints, 4, GLES20.GL_FLOAT, false, strideBytes, 11 * 4)
        GLES20.glEnableVertexAttribArray(sh.aWeights)
        GLES20.glVertexAttribPointer(sh.aWeights, 4, GLES20.GL_FLOAT, false, strideBytes, 15 * 4)

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, part.indexCount, GLES20.GL_UNSIGNED_SHORT, 0)

        GLES20.glDisableVertexAttribArray(sh.aPos)
        GLES20.glDisableVertexAttribArray(sh.aNormal)
        GLES20.glDisableVertexAttribArray(sh.aUv)
        GLES20.glDisableVertexAttribArray(sh.aTangent)
        GLES20.glDisableVertexAttribArray(sh.aJoints)
        GLES20.glDisableVertexAttribArray(sh.aWeights)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    private fun uploadVbo(mesh: CorridorMeshBuilder.MeshBuffer): GpuMesh {
        if (mesh.vertexCount == 0) return GpuMesh(0, 0)
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        val id = ids[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, id)
        mesh.buffer.position(0)
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            mesh.vertexCount * CorridorMeshBuilder.STRIDE_FLOATS * 4,
            mesh.buffer,
            GLES20.GL_STATIC_DRAW
        )
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        return GpuMesh(id, mesh.vertexCount)
    }

    private fun uploadFullscreenQuad(): GpuMesh {
        val data = floatArrayOf(
            -1f, 1f, 0f, 1f,
            -1f, -1f, 0f, 0f,
            1f, -1f, 1f, 0f,
            -1f, 1f, 0f, 1f,
            1f, -1f, 1f, 0f,
            1f, 1f, 1f, 1f
        )
        val fb = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        fb.put(data).position(0)
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0])
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.size * 4, fb, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        return GpuMesh(ids[0], 6)
    }

    private fun uploadSolidColorTex(r: Int, g: Int, b: Int): Int {
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.rgb(r, g, b))
        return uploadBitmap(bmp, repeat = true)
    }

    private fun deleteGpuMesh(mesh: GpuMesh?) {
        if (mesh != null && mesh.vboId != 0) GLES20.glDeleteBuffers(1, intArrayOf(mesh.vboId), 0)
    }

    private fun deleteLevelGpuMeshes(lm: LevelGpuMeshes?) {
        if (lm == null) return
        deleteGpuMesh(lm.walls); deleteGpuMesh(lm.floors); deleteGpuMesh(lm.ceilings)
        deleteGpuMesh(lm.lockers); deleteGpuMesh(lm.exitDoor); deleteGpuMesh(lm.furniture)
        deleteGpuMesh(lm.hideTables); deleteGpuMesh(lm.doorFrames); deleteGpuMesh(lm.stairs)
    }

    private fun uploadBitmap(bmp: Bitmap, repeat: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return id
    }

    private fun deleteTexIfValid(id: Int) {
        if (id != 0) GLES20.glDeleteTextures(1, intArrayOf(id), 0)
    }

    private fun createProgram(vertSrc: String, fragSrc: String): Int {
        val v = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc)
        val f = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        if (v == 0 || f == 0) return 0
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, v)
        GLES20.glAttachShader(prog, f)
        GLES20.glLinkProgram(prog)

        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        GLES20.glDeleteShader(v)
        GLES20.glDeleteShader(f)
        if (linkStatus[0] == 0) {
            Log.e(TAG, "Shader program link error: ${GLES20.glGetProgramInfoLog(prog)}")
            GLES20.glDeleteProgram(prog)
            return 0
        }
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            Log.e(TAG, "Shader compile error ($type): ${GLES20.glGetShaderInfoLog(shader)}")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    companion object {
        private const val TAG = "HorrorGLRenderer"

        private const val STATIC_VERTEX_SHADER = """
            precision highp float;

            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;

            uniform mat4 uMVP;
            uniform mat4 uModel;
            uniform mat4 uLightMVP;

            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vTangent;
            varying vec2 vTexCoord;
            varying vec4 vShadowCoord;

            void main() {
                vec4 wp = uModel * vec4(aPosition, 1.0);
                vWorldPos = wp.xyz;
                vec3 n = normalize(mat3(uModel) * aNormal);
                vNormal = n;
                vec3 up = abs(n.y) < 0.92 ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0);
                vTangent = normalize(cross(up, n));
                vTexCoord = aTexCoord;
                vShadowCoord = uLightMVP * vec4(aPosition, 1.0);
                gl_Position = uMVP * vec4(aPosition, 1.0);
            }
        """

        private const val SKIN_VERTEX_SHADER = """
            precision highp float;

            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;
            attribute vec3 aTangent;
            attribute vec4 aJoints;
            attribute vec4 aWeights;

            uniform mat4 uMVP;
            uniform mat4 uModel;
            uniform mat4 uLightMVP;
            uniform mat4 uBones[20];

            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vTangent;
            varying vec2 vTexCoord;
            varying vec4 vShadowCoord;

            void main() {
                int j0 = int(clamp(aJoints.x + 0.5, 0.0, 19.0));
                int j1 = int(clamp(aJoints.y + 0.5, 0.0, 19.0));
                int j2 = int(clamp(aJoints.z + 0.5, 0.0, 19.0));
                int j3 = int(clamp(aJoints.w + 0.5, 0.0, 19.0));

                mat4 skinMat =
                    uBones[j0] * aWeights.x +
                    uBones[j1] * aWeights.y +
                    uBones[j2] * aWeights.z +
                    uBones[j3] * aWeights.w;

                vec4 skinnedPos = skinMat * vec4(aPosition, 1.0);
                mat3 skinRot = mat3(skinMat);
                vec3 skinnedNorm = normalize(skinRot * aNormal);
                vec3 skinnedTan = normalize(skinRot * aTangent);

                vec4 wp = uModel * skinnedPos;
                vWorldPos = wp.xyz;
                vNormal = normalize(mat3(uModel) * skinnedNorm);
                vTangent = normalize(mat3(uModel) * skinnedTan);
                vTexCoord = aTexCoord;
                vShadowCoord = uLightMVP * skinnedPos;
                gl_Position = uMVP * skinnedPos;
            }
        """

        private const val PBR_FRAGMENT_SHADER = """
            precision mediump float;

            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vTangent;
            varying vec2 vTexCoord;
            varying vec4 vShadowCoord;

            uniform sampler2D uTexture;
            uniform sampler2D uNormalMap;
            uniform sampler2D uMaterialMap;
            uniform sampler2D uShadowMap;

            uniform vec3 uCamPos;
            uniform vec3 uCamDir;
            uniform float uFlashOn;
            uniform float uFlashPower;
            uniform float uNightVision;
            uniform float uBrightness;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uAmbient;
            uniform vec3 uLightColor;
            uniform vec4 uLights[6];
            uniform float uIsBillboard;
            uniform float uIsKiller;
            uniform float uEmissiveBoost;
            uniform float uSpecStrength;
            uniform vec3 uNightmareShift;
            uniform vec3 uTint;
            uniform vec3 uMatParams;
            uniform float uShadowsEnabled;

            float unpackDepth(vec4 rgba) {
                return rgba.r + rgba.g / 255.0 + rgba.b / 65025.0;
            }

            float computeShadowFactor(vec4 sc, float ndotl) {
                if (uShadowsEnabled < 0.5) return 1.0;
                vec3 proj = sc.xyz / max(sc.w, 0.0001);
                proj = proj * 0.5 + 0.5;
                if (proj.x < 0.02 || proj.x > 0.98 || proj.y < 0.02 || proj.y > 0.98 || proj.z > 0.995) {
                    return 1.0;
                }
                float bias = max(0.004 * (1.0 - ndotl), 0.0018);
                float texel = 1.0 / 512.0;
                float sum = 0.0;
                for (int ox = 0; ox <= 1; ox++) {
                    for (int oy = 0; oy <= 1; oy++) {
                        vec2 uvOff = proj.xy + vec2(float(ox) - 0.5, float(oy) - 0.5) * texel;
                        float closest = unpackDepth(texture2D(uShadowMap, uvOff));
                        sum += ((proj.z - bias) <= closest) ? 1.0 : 0.28;
                    }
                }
                return sum * 0.25;
            }

            vec3 evalCookTorrance(vec3 n, vec3 v, vec3 l, vec3 albedo, vec3 radiance, float roughness, float metallic) {
                vec3 h = normalize(v + l);
                float ndotl = max(dot(n, l), 0.0);
                float ndotv = max(dot(n, v), 0.001);
                float ndoth = max(dot(n, h), 0.0);
                float hdotv = max(dot(h, v), 0.0);

                float a = clamp(roughness * roughness, 0.04, 0.98);
                float a2 = a * a;
                float denom = ndoth * ndoth * (a2 - 1.0) + 1.0;
                float dGgx = a2 / (3.14159 * denom * denom + 0.0001);

                vec3 f0 = mix(vec3(0.04), albedo, metallic);
                vec3 fresnel = f0 + (1.0 - f0) * pow(1.0 - hdotv, 5.0);

                float k = ((roughness + 1.0) * (roughness + 1.0)) * 0.125;
                float gv = ndotv / (ndotv * (1.0 - k) + k);
                float gl = ndotl / (ndotl * (1.0 - k) + k);
                float geom = gv * gl;

                vec3 spec = (dGgx * geom * fresnel) / max(4.0 * ndotv * ndotl, 0.001);
                vec3 kd = (vec3(1.0) - fresnel) * (1.0 - metallic);
                return (kd * albedo / 3.14159 + spec * (0.4 + uSpecStrength * 0.8)) * radiance * ndotl;
            }

            void main() {
                vec4 tex = texture2D(uTexture, vTexCoord);
                if (uIsBillboard > 0.5 && tex.a < 0.14) {
                    discard;
                }

                vec3 albedo = tex.rgb * uTint;
                vec3 mapN = texture2D(uNormalMap, vTexCoord).xyz * 2.0 - 1.0;
                vec3 baseN = normalize(vNormal);
                vec3 baseT = normalize(vTangent - baseN * dot(baseN, vTangent));
                vec3 baseB = cross(baseN, baseT);
                vec3 norm = normalize(baseT * mapN.x + baseB * mapN.y + baseN * mapN.z);

                vec4 matSample = texture2D(uMaterialMap, vTexCoord);
                float roughness = clamp(mix(uMatParams.x, matSample.r, 0.65), 0.10, 0.96);
                float metallic = clamp(max(uMatParams.y, matSample.g * 0.8), 0.0, 0.95);
                float ao = mix(0.65, 1.0, matSample.b);

                vec3 toFrag = vWorldPos - uCamPos;
                float dist = length(toFrag);
                vec3 toFragDir = toFrag / max(dist, 0.0001);
                vec3 viewDir = -toFragDir;

                float shadow = computeShadowFactor(vShadowCoord, max(dot(norm, viewDir), 0.2));
                vec3 litColor = albedo * vec3(uAmbient * ao);

                if (uFlashOn > 0.5) {
                    float cosTheta = dot(normalize(uCamDir), toFragDir);
                    float wideSpill = smoothstep(0.52, 0.90, cosTheta);
                    float brightCore = smoothstep(0.86, 0.985, cosTheta);
                    float atten = 1.0 / (1.0 + 0.042 * dist + 0.014 * dist * dist);
                    float spotVal = (wideSpill * 1.35 + brightCore * 1.10) * atten * uFlashPower;
                    vec3 flashRad = vec3(1.0, 0.96, 0.86) * spotVal * (0.45 + 0.55 * shadow);
                    litColor += evalCookTorrance(norm, viewDir, viewDir, albedo, flashRad, roughness, metallic);
                }

                for (int i = 0; i < 6; i++) {
                    vec4 L = uLights[i];
                    if (L.w > 0.01) {
                        vec3 ld = L.xyz - vWorldPos;
                        float ldist = length(ld);
                        vec3 lDir = ld / max(ldist, 0.001);
                        float lAtten = L.w / (1.0 + 0.14 * ldist + 0.065 * ldist * ldist);
                        vec3 pRad = uLightColor * (lAtten * 1.85 * shadow);
                        litColor += evalCookTorrance(norm, viewDir, lDir, albedo, pRad, roughness, metallic);
                    }
                }

                float nearAura = 0.22 / (1.0 + 0.35 * dist * dist);
                litColor += albedo * vec3(nearAura);

                if (uIsKiller > 0.85) {
                    float fresnelRim = pow(1.0 - max(dot(norm, viewDir), 0.0), 3.0);
                    litColor += vec3(0.45, 0.12, 0.12) * fresnelRim;
                } else if (uIsKiller > 0.35) {
                    float fresnelRim = pow(1.0 - max(dot(norm, viewDir), 0.0), 3.0);
                    litColor += vec3(0.24, 0.44, 0.56) * fresnelRim;
                }

                litColor = (litColor + albedo * uEmissiveBoost) * uBrightness;

                if (uNightmareShift.x > 0.01) {
                    vec3 bloodGrade = vec3(litColor.r * 1.55 + 0.09, litColor.g * 0.24, litColor.b * 0.22);
                    litColor = mix(litColor, bloodGrade, clamp(uNightmareShift.x, 0.0, 0.88));
                }
                if (uNightmareShift.y > 0.01) {
                    vec3 purpleGrade = vec3(litColor.r * 1.05 + 0.08, litColor.g * 0.28, litColor.b * 1.65 + 0.14);
                    litColor = mix(litColor, purpleGrade, clamp(uNightmareShift.y, 0.0, 0.85));
                }
                if (uNightmareShift.z > 0.01) {
                    vec3 tealGrade = vec3(litColor.r * 0.56, litColor.g * 1.32 + 0.08, litColor.b * 1.44 + 0.12);
                    litColor = mix(litColor, tealGrade, clamp(uNightmareShift.z, 0.0, 0.78));
                }

                if (uNightVision > 0.5) {
                    float luma = dot(litColor, vec3(0.299, 0.587, 0.114));
                    float crisp = pow(clamp(luma * 1.18, 0.0, 1.4), 1.08);
                    litColor = vec3(crisp * 0.18, min(1.30, crisp * 1.42 + 0.02), crisp * 0.22);
                }

                float fogFactor = clamp(exp(-pow(dist * uFogDensity, 1.45)), 0.0, 1.0);
                vec3 finalRgb = mix(uFogColor, litColor, fogFactor);
                gl_FragColor = vec4(finalRgb, tex.a);
            }
        """

        private const val SHADOW_STATIC_VERTEX_SHADER = """
            precision highp float;
            attribute vec3 aPosition;
            uniform mat4 uLightMVP;
            void main() {
                gl_Position = uLightMVP * vec4(aPosition, 1.0);
            }
        """

        private const val SHADOW_SKIN_VERTEX_SHADER = """
            precision highp float;
            attribute vec3 aPosition;
            attribute vec4 aJoints;
            attribute vec4 aWeights;
            uniform mat4 uLightMVP;
            uniform mat4 uBones[20];
            void main() {
                int j0 = int(clamp(aJoints.x + 0.5, 0.0, 19.0));
                int j1 = int(clamp(aJoints.y + 0.5, 0.0, 19.0));
                int j2 = int(clamp(aJoints.z + 0.5, 0.0, 19.0));
                int j3 = int(clamp(aJoints.w + 0.5, 0.0, 19.0));
                mat4 skinMat =
                    uBones[j0] * aWeights.x +
                    uBones[j1] * aWeights.y +
                    uBones[j2] * aWeights.z +
                    uBones[j3] * aWeights.w;
                gl_Position = uLightMVP * (skinMat * vec4(aPosition, 1.0));
            }
        """

        private const val SHADOW_FRAGMENT_SHADER = """
            precision mediump float;
            void main() {
                float d = clamp(gl_FragCoord.z, 0.0, 0.9999);
                float r = floor(d * 255.0) / 255.0;
                float rem1 = (d - r) * 255.0;
                float g = floor(rem1 * 255.0) / 255.0;
                float b = (rem1 - g) * 255.0;
                gl_FragColor = vec4(r, g, b, 1.0);
            }
        """

        private const val CONE_VERTEX_SHADER = """
            precision highp float;
            attribute vec3 aPosition;
            attribute vec2 aTexCoord;
            uniform mat4 uMVP;
            varying vec2 vUv;
            void main() {
                vUv = aTexCoord;
                gl_Position = uMVP * vec4(aPosition, 1.0);
            }
        """

        private const val CONE_FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 vUv;
            uniform vec4 uConeColor;
            void main() {
                float fade = (1.0 - vUv.y) * (1.0 - vUv.y);
                gl_FragColor = vec4(uConeColor.rgb, uConeColor.a * fade);
            }
        """

        private const val BLIT_VERTEX_SHADER = """
            precision highp float;
            attribute vec2 aPosition;
            attribute vec2 aTexCoord;
            varying vec2 vUv;
            void main() {
                vUv = aTexCoord;
                gl_Position = vec4(aPosition, 0.0, 1.0);
            }
        """

        private const val BLIT_FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 vUv;
            uniform sampler2D uTexture;
            void main() {
                gl_FragColor = texture2D(uTexture, vUv);
            }
        """
    }
}
