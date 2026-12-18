package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Log
import com.example.data.KillerType
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Cinematic OpenGL ES 2.0 3D Survival Horror Renderer for Blackwood, Ohio.
 * - Uses GPU Vertex Buffer Objects (VBOs) for fast mobile rendering and clean level transitions
 * - Portrait-friendly 9:16 vertical FOV (~76 deg base) + dynamic sprint/chase FOV surge without distortion
 * - Blinn-Phong specular highlights on wet floors, steel lockers, and doors
 * - 3D wooden doorframes + physical swinging/barricaded/shaking hinged doors
 * - Articulated vertex-shader killer animation, chase crimson rim-lighting, subtle eye glint & ground shadows
 * - Respects Graphics Quality presets (LOW/MEDIUM/HIGH/ULTRA), thunder lightning flashes & Night Vision
 */
class HorrorGLRenderer(
    private val context: Context,
    private val simulation: GameSimulation
) : GLSurfaceView.Renderer {

    private data class GpuMesh(
        val vboId: Int,
        val vertexCount: Int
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

    private var program = 0
    private var aPosLoc = 0
    private var aNormalLoc = 0
    private var aUvLoc = 0

    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uCamPosLoc = 0
    private var uCamDirLoc = 0
    private var uFlashOnLoc = 0
    private var uFlashPowerLoc = 0
    private var uNightVisionLoc = 0
    private var uBrightnessLoc = 0
    private var uFogColorLoc = 0
    private var uFogDensityLoc = 0
    private var uAmbientLoc = 0
    private var uLightColorLoc = 0
    private var uLightsLoc = 0
    private var uIsBillboardLoc = 0
    private var uIsKillerLoc = 0
    private var uAnimParamsLoc = 0
    private var uEmissiveBoostLoc = 0
    private var uSpecStrengthLoc = 0
    private var uNightmareShiftLoc = 0
    private var uTintLoc = 0
    private var uTextureLoc = 0

    private var wallTex = 0
    private var floorTex = 0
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
    private var itemTex = 0
    private var documentTex = 0
    private var breakerTex = 0
    private var medkitTex = 0
    private var batteryTex = 0
    private var flareTex = 0
    private var lampTex = 0
    private var balloonTex = 0
    private var particleTex = 0
    private var shadowTex = 0
    private var survivorTex = 0
    private var boatTex = 0
    private var paperBoatTex = 0
    private var stormDrainTex = 0
    private var mannequinTex = 0
    private var cctvTex = 0
    private val killerTextures = HashMap<KillerType, Int>()

    private var levelGpuMeshes: LevelGpuMeshes? = null
    private var doorMesh: GpuMesh? = null
    private var billboardMesh: GpuMesh? = null
    private var characterMesh: GpuMesh? = null
    private var survivor3DMesh: GpuMesh? = null
    private var shadowMesh: GpuMesh? = null
    private var loadedLevelNumber = -1
    private var loadedKillerTexVersion = -1

    private var viewportAspect = 9f / 16f
    private var lastAppliedFov = -1f

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val lightUniformArray = FloatArray(24)

    private var lastFrameNanos = 0L

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        // Reset stale handles after EGL context creation/recreation
        wallTex = 0
        floorTex = 0
        ceilTex = 0
        stairTex = 0
        levelGpuMeshes = null
        loadedLevelNumber = -1
        lastAppliedFov = -1f

        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPosLoc = GLES20.glGetAttribLocation(program, "aPosition")
        aNormalLoc = GLES20.glGetAttribLocation(program, "aNormal")
        aUvLoc = GLES20.glGetAttribLocation(program, "aTexCoord")

        uMvpLoc = GLES20.glGetUniformLocation(program, "uMVP")
        uModelLoc = GLES20.glGetUniformLocation(program, "uModel")
        uCamPosLoc = GLES20.glGetUniformLocation(program, "uCamPos")
        uCamDirLoc = GLES20.glGetUniformLocation(program, "uCamDir")
        uFlashOnLoc = GLES20.glGetUniformLocation(program, "uFlashOn")
        uFlashPowerLoc = GLES20.glGetUniformLocation(program, "uFlashPower")
        uNightVisionLoc = GLES20.glGetUniformLocation(program, "uNightVision")
        uBrightnessLoc = GLES20.glGetUniformLocation(program, "uBrightness")
        uFogColorLoc = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensityLoc = GLES20.glGetUniformLocation(program, "uFogDensity")
        uAmbientLoc = GLES20.glGetUniformLocation(program, "uAmbient")
        uLightColorLoc = GLES20.glGetUniformLocation(program, "uLightColor")
        uLightsLoc = GLES20.glGetUniformLocation(program, "uLights")
        uIsBillboardLoc = GLES20.glGetUniformLocation(program, "uIsBillboard")
        uIsKillerLoc = GLES20.glGetUniformLocation(program, "uIsKiller")
        uAnimParamsLoc = GLES20.glGetUniformLocation(program, "uAnimParams")
        uEmissiveBoostLoc = GLES20.glGetUniformLocation(program, "uEmissiveBoost")
        uSpecStrengthLoc = GLES20.glGetUniformLocation(program, "uSpecStrength")
        uNightmareShiftLoc = GLES20.glGetUniformLocation(program, "uNightmareShift")
        uTintLoc = GLES20.glGetUniformLocation(program, "uTint")
        uTextureLoc = GLES20.glGetUniformLocation(program, "uTexture")

        doorMesh = uploadVbo(CorridorMeshBuilder.buildDoorPanelMesh())
        billboardMesh = uploadVbo(CorridorMeshBuilder.buildUnitBillboard())
        characterMesh = uploadVbo(CorridorMeshBuilder.buildArticulatedCharacterMesh(8, 14))
        survivor3DMesh = uploadVbo(CorridorMeshBuilder.buildFemaleProtagonist3DMesh())
        shadowMesh = uploadVbo(CorridorMeshBuilder.buildFloorShadowQuad())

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
        shadowTex = uploadBitmap(ProceduralTextures.createContactShadowTexture(), repeat = false)
        survivorTex = uploadBitmap(ProceduralTextures.createFemaleSurvivorSprite(), repeat = false)
        boatTex = uploadBitmap(ProceduralTextures.createSpeedboatTexture(), repeat = false)
        paperBoatTex = uploadBitmap(ProceduralTextures.createPaperBoatTexture(), repeat = false)
        stormDrainTex = uploadBitmap(ProceduralTextures.createStormDrainTexture(), repeat = false)
        mannequinTex = uploadBitmap(ProceduralTextures.createMannequinTexture(), repeat = false)
        cctvTex = uploadBitmap(ProceduralTextures.createCctvMonitorTexture(), repeat = false)

        killerTextures.clear()
        reloadKillerTextures(deleteExisting = false)

        lastFrameNanos = System.nanoTime()
    }

    private fun reloadKillerTextures(deleteExisting: Boolean) {
        if (deleteExisting) {
            killerTextures.values.forEach { deleteTexIfValid(it) }
        }
        killerTextures.clear()
        for (kt in KillerType.entries) {
            val bmp = CustomKillerTextureStore.loadKillerBitmap(context, kt, isPortrait = false)
            killerTextures[kt] = uploadBitmap(bmp, repeat = false)
        }
        loadedKillerTexVersion = CustomKillerTextureStore.textureVersion.get()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        viewportAspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        lastAppliedFov = -1f
        updateProjection(0f)
    }

    private fun updateProjection(fovSurgeDeg: Float, binocularsActive: Boolean = false) {
        // Portrait 9:16 uses a wider vertical FOV (~76 deg) so horizontal corridors remain natural and undistorted;
        // Binoculars zoom tightly into ~26 deg optical scope!
        val baseFov = if (binocularsActive) {
            26f
        } else if (viewportAspect < 1f) {
            76f
        } else {
            62f
        }
        val targetFov = if (binocularsActive) {
            26f
        } else {
            (baseFov + fovSurgeDeg).coerceIn(58f, 90f)
        }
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
            deleteTexIfValid(wallTex)
            deleteTexIfValid(floorTex)
            deleteTexIfValid(ceilTex)
            deleteTexIfValid(stairTex)
            deleteLevelGpuMeshes(levelGpuMeshes)

            wallTex = uploadBitmap(ProceduralTextures.createWallTexture(snap.level.theme), repeat = true)
            floorTex = uploadBitmap(ProceduralTextures.createFloorTexture(snap.level.theme), repeat = true)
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

        if (loadedKillerTexVersion != CustomKillerTextureStore.textureVersion.get()) {
            reloadKillerTextures(deleteExisting = true)
        }

        updateProjection(snap.fovSurgeDeg, snap.binocularsActive)

        val theme = snap.level.theme
        val blackout = snap.blackoutFactor
        val dread = snap.dreadLevel
        val nv = if (snap.nightVisionOn) 1f else 0f
        val thunder = snap.thunderFlash * 0.48f
        val nmRed = snap.nightmareRedFactor
        val nmPurp = snap.nightmarePurpleFactor
        val tealMist = snap.tealMistFactor

        val fogR = if (snap.nightVisionOn) 0.04f else ((theme.fogR + dread * 0.07f + nmRed * 0.24f + nmPurp * 0.14f) * (1f - blackout * 0.45f) + thunder).coerceAtMost(0.95f)
        val fogG = if (snap.nightVisionOn) 0.16f else ((theme.fogG + tealMist * 0.14f) * (1f - dread * 0.28f - nmRed * 0.65f - nmPurp * 0.55f).coerceAtLeast(0.08f) * (1f - blackout * 0.48f) + thunder).coerceAtMost(0.95f)
        val fogB = if (snap.nightVisionOn) 0.05f else ((theme.fogB * (1f - nmRed * 0.60f) + nmPurp * 0.28f + tealMist * 0.18f) * (1f - blackout * 0.48f) + thunder * 1.15f).coerceAtMost(0.98f)

        GLES20.glClearColor(fogR, fogG, fogB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val levelMeshes = levelGpuMeshes ?: return
        if (program == 0) return
        GLES20.glUseProgram(program)

        val camX = snap.camX
        val camY = snap.camY
        val camZ = snap.camZ
        val dirX = cos(snap.pitch) * sin(snap.yaw)
        val dirY = sin(snap.pitch)
        val dirZ = cos(snap.pitch) * cos(snap.yaw)

        Matrix.setLookAtM(
            viewMatrix, 0,
            camX, camY, camZ,
            camX + dirX, camY + dirY, camZ + dirZ,
            snap.rollTilt, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUniform3f(uCamPosLoc, camX, camY, camZ)
        GLES20.glUniform3f(uCamDirLoc, dirX, dirY, dirZ)
        GLES20.glUniform1f(uFlashOnLoc, if (snap.flashlightOn) 1f else 0f)
        GLES20.glUniform1f(uFlashPowerLoc, snap.flashlightIntensity)
        GLES20.glUniform1f(uNightVisionLoc, nv)
        GLES20.glUniform1f(uBrightnessLoc, snap.brightnessBoost)
        GLES20.glUniform3f(uFogColorLoc, fogR, fogG, fogB)
        GLES20.glUniform1f(
            uFogDensityLoc,
            (theme.fogDensity * snap.graphicsQuality.fogQuality * (1f - nv * 0.35f) + blackout * 0.045f).coerceAtLeast(0.04f)
        )
        GLES20.glUniform1f(
            uAmbientLoc,
            (theme.ambientBoost * (1f - blackout * 0.45f) + nv * 0.42f + thunder * 0.85f).coerceAtLeast(0.18f)
        )
        GLES20.glUniform3f(uLightColorLoc, theme.lightR, theme.lightG, theme.lightB)
        GLES20.glUniform3f(uNightmareShiftLoc, nmRed, nmPurp, tealMist)

        lightUniformArray.fill(0f)
        for (i in 0 until 6) {
            if (i < snap.activeLights.size) {
                val l = snap.activeLights[i]
                lightUniformArray[i * 4 + 0] = l.x
                lightUniformArray[i * 4 + 1] = l.y
                lightUniformArray[i * 4 + 2] = l.z
                lightUniformArray[i * 4 + 3] = l.intensity * (1f - blackout * 0.65f)
            }
        }
        GLES20.glUniform4fv(uLightsLoc, 6, lightUniformArray, 0)

        GLES20.glUniform1i(uTextureLoc, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)

        // 1. Static Blackwood Architecture, Doorframes, Furniture, Lockers & Hideable Tables
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniform1f(uIsBillboardLoc, 0f)
        GLES20.glUniform1f(uIsKillerLoc, 0f)
        GLES20.glUniform4f(uAnimParamsLoc, 0f, 0f, 0f, 0f)
        GLES20.glUniform1f(uEmissiveBoostLoc, 0f)
        GLES20.glUniform3f(uTintLoc, 1f, 1f, 1f)

        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        val specScale = if (snap.graphicsQuality.enableShadows) 1f else 0.45f

        GLES20.glUniform1f(uSpecStrengthLoc, 0.24f * specScale)
        drawGpuMesh(levelMeshes.walls, wallTex)

        // Wet / polished floors catch stronger flashlight & lamp specular sheen
        val isWetOrPolished = theme.hasRain ||
            theme == com.example.data.CorridorTheme.COSTUME_SHOP ||
            theme == com.example.data.CorridorTheme.NIGHT_SHIFT_HOSPITAL ||
            theme == com.example.data.CorridorTheme.USA_CROSSOVER_CORRIDOR
        GLES20.glUniform1f(uSpecStrengthLoc, (if (isWetOrPolished) 0.78f else 0.46f) * specScale)
        drawGpuMesh(levelMeshes.floors, floorTex)

        GLES20.glUniform1f(uSpecStrengthLoc, 0.12f * specScale)
        drawGpuMesh(levelMeshes.ceilings, ceilTex)

        GLES20.glUniform1f(uSpecStrengthLoc, 0.30f * specScale)
        drawGpuMesh(levelMeshes.furniture, furnitureTex)
        drawGpuMesh(levelMeshes.doorFrames, furnitureTex)
        drawGpuMesh(levelMeshes.hideTables, hideTableTex)
        drawGpuMesh(levelMeshes.stairs, stairTex)

        GLES20.glUniform1f(uSpecStrengthLoc, 0.62f * specScale)
        drawGpuMesh(levelMeshes.lockers, lockerTex)

        GLES20.glUniform1f(uSpecStrengthLoc, 0.55f * specScale)
        GLES20.glUniform1f(uEmissiveBoostLoc, if (snap.exitUnlocked) 0.42f else 0.22f)
        drawGpuMesh(levelMeshes.exitDoor, if (snap.exitUnlocked) exitUnlockedTex else exitLockedTex)

        // 2. Physical 3D Interactive Hinged Doors (Swinging, Shaking under Monster Siege, Barricaded, Cracked!)
        val dMesh = doorMesh
        if (dMesh != null && snap.doors.isNotEmpty()) {
            GLES20.glUniform1f(uEmissiveBoostLoc, 0.06f)
            GLES20.glUniform1f(uSpecStrengthLoc, 0.38f * specScale)
            for (d in snap.doors) {
                val texId = when {
                    d.isBarricaded && d.isDamaged -> doorBarricadedDamagedTex
                    d.isBarricaded -> doorBarricadedTex
                    d.isDamaged -> doorDamagedTex
                    else -> doorIntactTex
                }
                Matrix.setIdentityM(modelMatrix, 0)
                val baseX = d.gridX * CorridorMeshBuilder.CELL_SIZE
                val baseZ = d.gridZ * CorridorMeshBuilder.CELL_SIZE
                val halfCell = CorridorMeshBuilder.CELL_SIZE * 0.5f

                if (d.spansAlongX) {
                    // Hinge on West jamb (x = baseX, z = center of cell)
                    Matrix.translateM(modelMatrix, 0, baseX + d.shakeOffsetX, d.baseY, baseZ + halfCell + d.shakeOffsetZ)
                    Matrix.rotateM(modelMatrix, 0, d.openAngleDeg, 0f, 1f, 0f)
                } else {
                    // Hinge on North jamb (x = center of cell, z = baseZ), rotated -90 deg to span Z
                    Matrix.translateM(modelMatrix, 0, baseX + halfCell + d.shakeOffsetX, d.baseY, baseZ + d.shakeOffsetZ)
                    Matrix.rotateM(modelMatrix, 0, -90f + d.openAngleDeg, 0f, 1f, 0f)
                }

                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
                drawGpuMesh(dMesh, texId)
            }
        }

        // 3. Ground Contact Shadows beneath Killers (scaled by Graphics Quality)
        val sMesh = shadowMesh
        if (sMesh != null && snap.graphicsQuality.enableShadows) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            GLES20.glUniform1f(uIsBillboardLoc, 1f)
            GLES20.glUniform1f(uIsKillerLoc, 0f)
            GLES20.glUniform1f(uSpecStrengthLoc, 0f)
            GLES20.glUniform1f(uEmissiveBoostLoc, 0f)
            GLES20.glUniform3f(uTintLoc, 1f, 1f, 1f)

            for (sp in snap.billboards) {
                if (sp.kind == BillboardKind.KILLER || sp.kind == BillboardKind.SURVIVOR) {
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, sp.x, sp.groundY, sp.z)
                    Matrix.scaleM(modelMatrix, 0, sp.width * 0.95f, 1f, sp.width * 0.95f)
                    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                    GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
                    GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
                    drawGpuMesh(sMesh, shadowTex)
                }
            }
            GLES20.glDepthMask(true)
        }

        // 4. Alpha-Blended 3D Billboards, Lore Clues, Breakers, Wood Splinters, Rain & Articulated Killers
        val bbMesh = billboardMesh ?: return
        val kMesh = characterMesh ?: bbMesh
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUniform1f(uIsBillboardLoc, 1f)
        GLES20.glUniform1f(uSpecStrengthLoc, 0f)

        val sortedSprites = snap.billboards.sortedByDescending { b ->
            val dx = b.x - camX
            val dz = b.z - camZ
            dx * dx + dz * dz
        }

        for (sp in sortedSprites) {
            val texId = when (sp.kind) {
                BillboardKind.KILLER -> killerTextures[sp.killerType] ?: continue
                BillboardKind.SURVIVOR -> survivorTex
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
                BillboardKind.PARTICLE -> particleTex
            }

            if (sp.kind == BillboardKind.SURVIVOR) {
                val s3d = survivor3DMesh
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sp.x, sp.y, sp.z)
                Matrix.rotateM(modelMatrix, 0, sp.yawDeg, 0f, 1f, 0f)
                if (sp.tiltDeg != 0f) {
                    Matrix.rotateM(modelMatrix, 0, sp.tiltDeg, 0f, 0f, 1f)
                }
                if (s3d != null && s3d.vertexCount > 0) {
                    val scaleY = (sp.height / 1.72f).coerceIn(0.62f, 1.15f)
                    Matrix.scaleM(modelMatrix, 0, 1.0f, scaleY, 1.0f)
                    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                    GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
                    GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
                    GLES20.glUniform1f(uEmissiveBoostLoc, sp.emissiveBoost)
                    GLES20.glUniform3f(uTintLoc, sp.tintR, sp.tintG, sp.tintB)
                    GLES20.glUniform1f(uIsBillboardLoc, 0f)
                    GLES20.glUniform1f(uIsKillerLoc, 0.6f)
                    GLES20.glUniform4f(uAnimParamsLoc, sp.walkPhase, sp.chaseFactor, 0f, 0f)
                    GLES20.glEnable(GLES20.GL_CULL_FACE)
                    drawGpuMesh(s3d, texId)
                    GLES20.glDisable(GLES20.GL_CULL_FACE)
                    GLES20.glUniform1f(uIsBillboardLoc, 1f)
                    continue
                }
            }

            val angleRad = atan2(camX - sp.x, camZ - sp.z)
            val angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat()

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sp.x, sp.y, sp.z)
            Matrix.rotateM(modelMatrix, 0, angleDeg, 0f, 1f, 0f)
            if (sp.tiltDeg != 0f) {
                Matrix.rotateM(modelMatrix, 0, sp.tiltDeg, 0f, 0f, 1f)
            }
            Matrix.scaleM(modelMatrix, 0, sp.width, sp.height, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

            GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
            GLES20.glUniform1f(uEmissiveBoostLoc, sp.emissiveBoost)
            GLES20.glUniform3f(uTintLoc, sp.tintR, sp.tintG, sp.tintB)

            if (sp.kind == BillboardKind.KILLER) {
                GLES20.glUniform1f(uIsKillerLoc, 1f)
                GLES20.glUniform4f(uAnimParamsLoc, sp.walkPhase, sp.chaseFactor, sp.headTwitch, sp.lungeAmount)
                drawGpuMesh(kMesh, texId)
            } else if (sp.kind == BillboardKind.SURVIVOR) {
                // Fallback articulated survivor
                GLES20.glUniform1f(uIsKillerLoc, 0.6f)
                GLES20.glUniform4f(uAnimParamsLoc, sp.walkPhase, sp.chaseFactor, 0f, 0f)
                drawGpuMesh(kMesh, texId)
            } else {
                GLES20.glUniform1f(uIsKillerLoc, 0f)
                GLES20.glUniform4f(uAnimParamsLoc, 0f, 0f, 0f, 0f)
                drawGpuMesh(bbMesh, texId)
            }
        }

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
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

    private fun deleteGpuMesh(mesh: GpuMesh?) {
        if (mesh != null && mesh.vboId != 0) {
            GLES20.glDeleteBuffers(1, intArrayOf(mesh.vboId), 0)
        }
    }

    private fun deleteLevelGpuMeshes(lm: LevelGpuMeshes?) {
        if (lm == null) return
        deleteGpuMesh(lm.walls)
        deleteGpuMesh(lm.floors)
        deleteGpuMesh(lm.ceilings)
        deleteGpuMesh(lm.lockers)
        deleteGpuMesh(lm.exitDoor)
        deleteGpuMesh(lm.furniture)
        deleteGpuMesh(lm.hideTables)
        deleteGpuMesh(lm.doorFrames)
        deleteGpuMesh(lm.stairs)
    }

    private fun drawGpuMesh(mesh: GpuMesh, textureId: Int) {
        if (mesh.vertexCount == 0 || mesh.vboId == 0 || textureId == 0) return
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mesh.vboId)

        val strideBytes = CorridorMeshBuilder.STRIDE_FLOATS * 4

        GLES20.glEnableVertexAttribArray(aPosLoc)
        GLES20.glVertexAttribPointer(aPosLoc, 3, GLES20.GL_FLOAT, false, strideBytes, 0)

        GLES20.glEnableVertexAttribArray(aNormalLoc)
        GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, strideBytes, 3 * 4)

        GLES20.glEnableVertexAttribArray(aUvLoc)
        GLES20.glVertexAttribPointer(aUvLoc, 2, GLES20.GL_FLOAT, false, strideBytes, 6 * 4)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)

        GLES20.glDisableVertexAttribArray(aPosLoc)
        GLES20.glDisableVertexAttribArray(aNormalLoc)
        GLES20.glDisableVertexAttribArray(aUvLoc)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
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

        private const val VERTEX_SHADER = """
            precision highp float;

            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;

            uniform mat4 uMVP;
            uniform mat4 uModel;
            uniform mediump float uIsKiller;
            uniform vec4 uAnimParams;

            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vTexCoord;
            varying float vAnimChase;

            void main() {
                vec3 pos = aPosition;
                vAnimChase = 0.0;

                if (uIsKiller > 0.5) {
                    float phase = uAnimParams.x;
                    float chase = uAnimParams.y;
                    float twitch = uAnimParams.z;
                    float lunge = uAnimParams.w;
                    vAnimChase = chase;

                    float vy = aTexCoord.y;
                    float vx = aTexCoord.x - 0.5;
                    float strideAmp = 0.055 + chase * 0.075;

                    float legMask = smoothstep(0.48, 0.88, vy);
                    float sideSign = (vx < 0.0) ? 1.0 : -1.0;
                    float legSwing = sin(phase) * sideSign * legMask;
                    pos.z += legSwing * strideAmp * 2.8;
                    pos.y += max(0.0, legSwing) * strideAmp * 0.72;

                    float torsoMask = smoothstep(0.85, 0.25, vy);
                    pos.x += sin(phase) * (0.018 + chase * 0.025) * torsoMask;
                    pos.z += sin(phase * 2.0) * 0.025 * torsoMask;
                    pos.z += (chase * 0.16 + lunge * 0.42) * smoothstep(0.75, 0.05, vy);

                    float armMask = smoothstep(0.18, 0.42, abs(vx)) * smoothstep(0.72, 0.30, vy) * smoothstep(0.12, 0.30, vy);
                    pos.y += (sin(phase * 1.3 + sideSign) * 0.04 + lunge * 0.14) * armMask;
                    pos.z += (cos(phase) * sideSign * 0.09 + lunge * 0.28) * armMask;

                    float headMask = smoothstep(0.26, 0.04, vy);
                    pos.x += twitch * 0.045 * headMask;
                    pos.y -= abs(twitch) * 0.012 * headMask;
                }

                vec4 wp = uModel * vec4(pos, 1.0);
                vWorldPos = wp.xyz;
                vNormal = normalize(mat3(uModel) * aNormal);
                vTexCoord = aTexCoord;
                gl_Position = uMVP * vec4(pos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;

            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vTexCoord;
            varying float vAnimChase;

            uniform sampler2D uTexture;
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

            void main() {
                vec4 tex = texture2D(uTexture, vTexCoord);
                if (uIsBillboard > 0.5 && tex.a < 0.14) {
                    discard;
                }

                vec3 toFrag = vWorldPos - uCamPos;
                float dist = length(toFrag);
                vec3 toFragDir = toFrag / max(dist, 0.0001);
                vec3 viewDir = -toFragDir;
                vec3 norm = normalize(vNormal);

                vec3 lightAccum = vec3(uAmbient);
                vec3 specAccum = vec3(0.0);

                if (uFlashOn > 0.5) {
                    float cosTheta = dot(normalize(uCamDir), toFragDir);
                    float wideSpill = smoothstep(0.54, 0.90, cosTheta);
                    float brightCore = smoothstep(0.86, 0.985, cosTheta);
                    float atten = 1.0 / (1.0 + 0.042 * dist + 0.014 * dist * dist);
                    float ndotl = (uIsBillboard > 0.5) ? 1.0 : max(dot(norm, viewDir), 0.42);
                    float flashVal = (wideSpill * 1.15 + brightCore * 0.85) * atten * ndotl * uFlashPower;
                    lightAccum += vec3(1.0, 0.96, 0.86) * flashVal;

                    if (uSpecStrength > 0.01) {
                        float specAngle = max(dot(norm, viewDir), 0.0);
                        float flashSpec = pow(specAngle, 26.0) * (wideSpill * 0.45 + brightCore * 0.75) * atten * uFlashPower * uSpecStrength;
                        specAccum += vec3(1.0, 0.97, 0.90) * flashSpec;
                    }
                }

                for (int i = 0; i < 6; i++) {
                    vec4 L = uLights[i];
                    if (L.w > 0.01) {
                        vec3 ld = L.xyz - vWorldPos;
                        float ldist = length(ld);
                        vec3 lDir = ld / max(ldist, 0.001);
                        float lAtten = L.w / (1.0 + 0.14 * ldist + 0.065 * ldist * ldist);
                        float lDiff = (uIsBillboard > 0.5) ? 0.95 : max(dot(norm, lDir), 0.38);
                        lightAccum += uLightColor * (lAtten * lDiff * 1.48);

                        if (uSpecStrength > 0.01) {
                            vec3 halfVec = normalize(lDir + viewDir);
                            float pSpec = pow(max(dot(norm, halfVec), 0.0), 22.0) * lAtten * uSpecStrength * 0.55;
                            specAccum += uLightColor * pSpec;
                        }
                    }
                }

                float nearAura = 0.28 / (1.0 + 0.35 * dist * dist);
                lightAccum += vec3(nearAura);

                vec3 killerGlow = vec3(0.0);
                if (uIsKiller > 0.85) {
                    float edgeRim = smoothstep(0.18, 0.48, abs(vTexCoord.x - 0.5));
                    vec3 rimTint = mix(vec3(0.28, 0.16, 0.16), vec3(0.92, 0.16, 0.14), clamp(vAnimChase, 0.0, 1.0));
                    lightAccum += rimTint * edgeRim + vec3(0.20);

                    // Subtle unsettling eye glint in upper head region when lurking or chasing
                    float eyeBandY = smoothstep(0.06, 0.12, vTexCoord.y) * (1.0 - smoothstep(0.16, 0.22, vTexCoord.y));
                    float eyeBandX = 1.0 - smoothstep(0.05, 0.14, abs(vTexCoord.x - 0.5));
                    float eyeGlint = eyeBandY * eyeBandX * (0.20 + vAnimChase * 0.65);
                    killerGlow = vec3(0.95, 0.22, 0.16) * eyeGlint * tex.a;
                } else if (uIsKiller > 0.35) {
                    // Cool coastal moonlight rim on the 3rd-person survivor silhouette
                    float edgeRim = smoothstep(0.20, 0.48, abs(vTexCoord.x - 0.5));
                    lightAccum += vec3(0.24, 0.46, 0.56) * edgeRim + vec3(0.28);
                }

                vec3 litColor = (tex.rgb * uTint * (lightAccum + vec3(uEmissiveBoost)) + specAccum + killerGlow) * uBrightness;

                // Dynamic Horror Lighting Shifts: Blood-Red Ambush, Purple Strobe Mist & Teal Coastal Spectral Mist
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
                    litColor = vec3(luma * 0.28, min(1.35, luma * 1.65 + 0.08), luma * 0.34);
                }

                float fogFactor = clamp(exp(-pow(dist * uFogDensity, 1.45)), 0.0, 1.0);
                vec3 finalRgb = mix(uFogColor, litColor, fogFactor);

                gl_FragColor = vec4(finalRgb, tex.a);
            }
        """
    }
}
