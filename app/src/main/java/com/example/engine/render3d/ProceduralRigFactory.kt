package com.example.engine.render3d

import com.example.data.KillerType
import com.example.data.ProtagonistGender
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Constructs genuine multi-bone 3D skeletal character models (16 bones, sculpted volumetric anatomy,
 * dual-bone smooth joint weighting, PBR material parts, and 3D weapons/masks/clothing) for every
 * horror character and survivor whenever an external .glb asset is not supplied.
 */
object ProceduralRigFactory {

    private const val B_ROOT = 0
    private const val B_PELVIS = 1
    private const val B_SPINE = 2
    private const val B_CHEST = 3
    private const val B_NECK = 4
    private const val B_HEAD = 5
    private const val B_ARM_L = 6
    private const val B_FORE_L = 7
    private const val B_ARM_R = 8
    private const val B_FORE_R = 9
    private const val B_THIGH_L = 10
    private const val B_SHIN_L = 11
    private const val B_FOOT_L = 12
    private const val B_THIGH_R = 13
    private const val B_SHIN_R = 14
    private const val B_FOOT_R = 15

    private data class SkeletonLayout(
        val bones: List<BoneDef>,
        val worldY: FloatArray,
        val worldX: FloatArray,
        val worldZ: FloatArray
    )

    fun buildKillerRig(killer: KillerType): SkinnedModel3D {
        val isDoll = killer == KillerType.STITCHED_DOLL || killer == KillerType.ANNABELLE
        val scale = when (killer) {
            KillerType.STITCHED_DOLL -> 0.60f
            KillerType.ANNABELLE -> 0.66f
            KillerType.JASON_VOORHEES, KillerType.LEATHERFACE -> 1.07f
            KillerType.HOLLOW_MASK, KillerType.RED_CLOWN, KillerType.SAW_MIME, KillerType.SANTA_MIME -> 1.04f
            KillerType.VALAK -> 1.03f
            KillerType.OLD_MARTHA -> 0.94f
            else -> 1.00f
        }
        val headScaleMult = if (isDoll) 1.32f else 1.0f
        val shoulderWidth = when (killer) {
            KillerType.JASON_VOORHEES, KillerType.LEATHERFACE, KillerType.HOLLOW_MASK -> 0.24f * scale
            KillerType.VALAK, KillerType.ANNABELLE, KillerType.OLD_MARTHA -> 0.18f * scale
            else -> 0.21f * scale
        }

        val layout = createHumanoidSkeleton(scale, shoulderWidth)
        val primitives = ArrayList<SkinnedPrimitive>()

        val skinMat: PbrMaterialDef
        val coatMat: PbrMaterialDef
        val pantsMat: PbrMaterialDef
        val hairMat: PbrMaterialDef
        val accentMat: PbrMaterialDef
        val metalMat = PbrMaterialDef("weapon_steel", PbrMaterialKind.STEEL_BLADE, 0.84f, 0.86f, 0.90f, metallic = 0.94f, roughness = 0.18f)
        val darkVoidMat = PbrMaterialDef("eye_cavity", PbrMaterialKind.CLOTH_DARK, 0.03f, 0.03f, 0.04f, metallic = 0.0f, roughness = 0.94f)
        val eyeGlintMat = PbrMaterialDef("eye_glint", PbrMaterialKind.MASK_PORCELAIN, 0.98f, 0.36f, 0.24f, metallic = 0.05f, roughness = 0.12f, emissiveBoost = 0.62f)

        when (killer) {
            KillerType.HOLLOW_MASK -> {
                skinMat = PbrMaterialDef("myers_mask", PbrMaterialKind.MASK_LATEX, 0.84f, 0.82f, 0.78f, 0.04f, 0.68f)
                coatMat = PbrMaterialDef("myers_coveralls", PbrMaterialKind.CLOTH_DARK, 0.15f, 0.19f, 0.24f, 0.02f, 0.86f)
                pantsMat = coatMat
                hairMat = PbrMaterialDef("myers_hair", PbrMaterialKind.CLOTH_DARK, 0.22f, 0.14f, 0.10f, 0.0f, 0.84f)
                accentMat = PbrMaterialDef("myers_boots", PbrMaterialKind.LEATHER_COAT, 0.09f, 0.08f, 0.08f, 0.08f, 0.42f)
            }
            KillerType.JASON_VOORHEES -> {
                skinMat = PbrMaterialDef("jason_mask", PbrMaterialKind.MASK_HOCKEY, 0.86f, 0.83f, 0.74f, 0.06f, 0.48f)
                coatMat = PbrMaterialDef("jason_jacket", PbrMaterialKind.CLOTH_DARK, 0.23f, 0.25f, 0.18f, 0.04f, 0.88f)
                pantsMat = PbrMaterialDef("jason_pants", PbrMaterialKind.CLOTH_DARK, 0.13f, 0.13f, 0.15f, 0.02f, 0.90f)
                hairMat = PbrMaterialDef("jason_head", PbrMaterialKind.SKIN_SCARRED, 0.36f, 0.28f, 0.25f, 0.0f, 0.76f)
                accentMat = PbrMaterialDef("jason_chevron", PbrMaterialKind.CLOTH_CLOWN, 0.68f, 0.10f, 0.12f, 0.02f, 0.55f)
            }
            KillerType.FURNACE_CLAW -> {
                skinMat = PbrMaterialDef("freddy_burns", PbrMaterialKind.SKIN_SCARRED, 0.62f, 0.36f, 0.30f, 0.02f, 0.64f)
                coatMat = PbrMaterialDef("freddy_sweater", PbrMaterialKind.CLOTH_STRIPED, 0.62f, 0.12f, 0.14f, 0.02f, 0.88f)
                pantsMat = PbrMaterialDef("freddy_pants", PbrMaterialKind.CLOTH_DARK, 0.12f, 0.11f, 0.10f, 0.02f, 0.86f)
                hairMat = PbrMaterialDef("freddy_fedora", PbrMaterialKind.LEATHER_COAT, 0.20f, 0.14f, 0.10f, 0.05f, 0.72f)
                accentMat = PbrMaterialDef("freddy_glove", PbrMaterialKind.LEATHER_COAT, 0.34f, 0.22f, 0.14f, 0.15f, 0.45f)
            }
            KillerType.STITCHED_DOLL -> {
                skinMat = PbrMaterialDef("chucky_face", PbrMaterialKind.MASK_PORCELAIN, 0.86f, 0.70f, 0.62f, 0.04f, 0.42f)
                coatMat = PbrMaterialDef("chucky_overalls", PbrMaterialKind.CLOTH_DARK, 0.18f, 0.29f, 0.48f, 0.02f, 0.82f)
                pantsMat = coatMat
                hairMat = PbrMaterialDef("chucky_hair", PbrMaterialKind.CLOTH_DARK, 0.68f, 0.22f, 0.09f, 0.0f, 0.78f)
                accentMat = PbrMaterialDef("chucky_stripes", PbrMaterialKind.CLOTH_STRIPED, 0.64f, 0.24f, 0.18f, 0.02f, 0.84f)
            }
            KillerType.VALAK -> {
                skinMat = PbrMaterialDef("nun_skin", PbrMaterialKind.SKIN_PALE, 0.88f, 0.89f, 0.90f, 0.02f, 0.62f)
                coatMat = PbrMaterialDef("nun_habit", PbrMaterialKind.CLOTH_HABIT, 0.07f, 0.07f, 0.09f, 0.02f, 0.90f)
                pantsMat = coatMat
                hairMat = coatMat
                accentMat = PbrMaterialDef("nun_wimple", PbrMaterialKind.CLOTH_DARK, 0.84f, 0.84f, 0.86f, 0.0f, 0.82f)
            }
            KillerType.RED_CLOWN -> {
                skinMat = PbrMaterialDef("penny_face", PbrMaterialKind.MASK_PORCELAIN, 0.91f, 0.89f, 0.86f, 0.04f, 0.50f)
                coatMat = PbrMaterialDef("penny_suit", PbrMaterialKind.CLOTH_CLOWN, 0.68f, 0.66f, 0.62f, 0.04f, 0.76f)
                pantsMat = coatMat
                hairMat = PbrMaterialDef("penny_hair", PbrMaterialKind.CLOTH_DARK, 0.72f, 0.16f, 0.10f, 0.0f, 0.82f)
                accentMat = PbrMaterialDef("penny_crimson", PbrMaterialKind.CLOTH_CLOWN, 0.76f, 0.10f, 0.12f, 0.06f, 0.52f)
            }
            KillerType.THE_SHROUD -> {
                skinMat = PbrMaterialDef("ghost_mask", PbrMaterialKind.MASK_LATEX, 0.90f, 0.90f, 0.91f, 0.05f, 0.44f)
                coatMat = PbrMaterialDef("ghost_cloak", PbrMaterialKind.CLOTH_HABIT, 0.06f, 0.06f, 0.08f, 0.04f, 0.88f)
                pantsMat = coatMat
                hairMat = coatMat
                accentMat = PbrMaterialDef("ghost_gloves", PbrMaterialKind.LEATHER_COAT, 0.08f, 0.08f, 0.09f, 0.10f, 0.40f)
            }
            KillerType.SAW_MIME -> {
                skinMat = PbrMaterialDef("art_face", PbrMaterialKind.MASK_PORCELAIN, 0.92f, 0.91f, 0.89f, 0.04f, 0.54f)
                coatMat = PbrMaterialDef("art_suit", PbrMaterialKind.CLOTH_CLOWN, 0.10f, 0.10f, 0.12f, 0.02f, 0.82f)
                pantsMat = PbrMaterialDef("art_white", PbrMaterialKind.CLOTH_CLOWN, 0.82f, 0.80f, 0.77f, 0.02f, 0.80f)
                hairMat = darkVoidMat
                accentMat = PbrMaterialDef("art_blood", PbrMaterialKind.CLOTH_CLOWN, 0.62f, 0.08f, 0.10f, 0.05f, 0.48f)
            }
            KillerType.SANTA_MIME -> {
                skinMat = PbrMaterialDef("santa_face", PbrMaterialKind.MASK_PORCELAIN, 0.91f, 0.89f, 0.87f, 0.04f, 0.54f)
                coatMat = PbrMaterialDef("santa_coat", PbrMaterialKind.CLOTH_CLOWN, 0.58f, 0.08f, 0.10f, 0.03f, 0.78f)
                pantsMat = coatMat
                hairMat = PbrMaterialDef("santa_fur", PbrMaterialKind.CLOTH_DARK, 0.86f, 0.84f, 0.82f, 0.0f, 0.92f)
                accentMat = PbrMaterialDef("santa_chainsaw", PbrMaterialKind.CHAINSAW_BODY, 0.74f, 0.12f, 0.14f, 0.25f, 0.36f)
            }
            KillerType.LEATHERFACE -> {
                skinMat = PbrMaterialDef("leather_mask", PbrMaterialKind.SKIN_SCARRED, 0.68f, 0.50f, 0.40f, 0.02f, 0.68f)
                coatMat = PbrMaterialDef("leather_apron", PbrMaterialKind.LEATHER_COAT, 0.42f, 0.34f, 0.26f, 0.05f, 0.52f)
                pantsMat = PbrMaterialDef("leather_pants", PbrMaterialKind.CLOTH_DARK, 0.16f, 0.14f, 0.13f, 0.02f, 0.86f)
                hairMat = PbrMaterialDef("leather_hair", PbrMaterialKind.CLOTH_DARK, 0.18f, 0.12f, 0.09f, 0.0f, 0.88f)
                accentMat = PbrMaterialDef("leather_saw", PbrMaterialKind.CHAINSAW_BODY, 0.76f, 0.52f, 0.12f, 0.28f, 0.35f)
            }
            KillerType.ANNABELLE -> {
                skinMat = PbrMaterialDef("annabelle_face", PbrMaterialKind.MASK_PORCELAIN, 0.92f, 0.88f, 0.85f, 0.04f, 0.24f)
                coatMat = PbrMaterialDef("annabelle_gown", PbrMaterialKind.CLOTH_CLOWN, 0.84f, 0.80f, 0.76f, 0.02f, 0.78f)
                pantsMat = coatMat
                hairMat = PbrMaterialDef("annabelle_hair", PbrMaterialKind.CLOTH_DARK, 0.38f, 0.18f, 0.10f, 0.02f, 0.74f)
                accentMat = PbrMaterialDef("annabelle_sash", PbrMaterialKind.CLOTH_CLOWN, 0.64f, 0.08f, 0.12f, 0.04f, 0.56f)
            }
            KillerType.OLD_MARTHA -> {
                skinMat = PbrMaterialDef("martha_face", PbrMaterialKind.SKIN_PALE, 0.80f, 0.74f, 0.68f, 0.02f, 0.62f)
                coatMat = PbrMaterialDef("martha_nightgown", PbrMaterialKind.CLOTH_CLOWN, 0.74f, 0.70f, 0.62f, 0.02f, 0.86f)
                pantsMat = coatMat
                hairMat = PbrMaterialDef("martha_hair", PbrMaterialKind.CLOTH_DARK, 0.58f, 0.58f, 0.60f, 0.01f, 0.88f)
                accentMat = PbrMaterialDef("martha_shawl", PbrMaterialKind.CLOTH_DARK, 0.20f, 0.20f, 0.22f, 0.02f, 0.90f)
            }
        }

        // Build Body Volumes
        val bodyMesh = MeshAccum(coatMat)
        val limbMesh = MeshAccum(pantsMat)
        val faceMesh = MeshAccum(skinMat)
        val hairMesh = MeshAccum(hairMat)
        val accentMesh = MeshAccum(accentMat)
        val weaponMesh = MeshAccum(metalMat)
        val cavityMesh = MeshAccum(darkVoidMat)
        val eyeMesh = MeshAccum(eyeGlintMat)

        val wy = layout.worldY
        val wx = layout.worldX

        // Torso & Pelvis (smooth anatomical taper with rounded pelvis & shoulder caps)
        if (killer == KillerType.VALAK || killer == KillerType.THE_SHROUD || killer == KillerType.ANNABELLE || killer == KillerType.OLD_MARTHA) {
            // Flowing 3D flared robe / gown from chest down near ankles
            addCylinderSegment(bodyMesh, 0f, wy[B_SHIN_L] + 0.08f * scale, 0f, 0.32f * scale, 0f, wy[B_PELVIS], 0f, 0.20f * scale, B_PELVIS, B_SPINE, 12)
            addCylinderSegment(bodyMesh, 0f, wy[B_PELVIS], 0f, 0.20f * scale, 0f, wy[B_CHEST], 0f, 0.18f * scale, B_SPINE, B_CHEST, 12)
        } else {
            addCylinderSegment(limbMesh, 0f, wy[B_PELVIS] - 0.05f * scale, 0f, 0.16f * scale, 0f, wy[B_SPINE], 0f, 0.15f * scale, B_PELVIS, B_SPINE, 10)
            addCylinderSegment(bodyMesh, 0f, wy[B_SPINE] - 0.02f * scale, 0f, 0.16f * scale, 0f, wy[B_CHEST] + 0.04f * scale, 0f, 0.21f * scale, B_SPINE, B_CHEST, 10)
        }
        // Rounded shoulder caps so torso-to-arm joints look natural and volumetric
        addEllipsoid(bodyMesh, 0f, wy[B_CHEST] + 0.03f * scale, 0f, shoulderWidth * 0.96f, 0.075f * scale, 0.135f * scale, B_CHEST, 10, 6)
        addEllipsoid(bodyMesh, wx[B_ARM_L], wy[B_ARM_L], 0f, 0.074f * scale, 0.074f * scale, 0.074f * scale, B_ARM_L, 8, 6)
        addEllipsoid(bodyMesh, wx[B_ARM_R], wy[B_ARM_R], 0f, 0.074f * scale, 0.074f * scale, 0.074f * scale, B_ARM_R, 8, 6)

        // Legs & Boots (even under robes so shadows/ground contact work cleanly)
        buildLeg(limbMesh, accentMesh, wx[B_THIGH_L], wy[B_THIGH_L], wy[B_SHIN_L], wy[B_FOOT_L], scale, B_THIGH_L, B_SHIN_L, B_FOOT_L)
        buildLeg(limbMesh, accentMesh, wx[B_THIGH_R], wy[B_THIGH_R], wy[B_SHIN_R], wy[B_FOOT_R], scale, B_THIGH_R, B_SHIN_R, B_FOOT_R)

        // Arms
        val armBaseMat = if (killer == KillerType.STITCHED_DOLL) accentMesh else bodyMesh
        buildArm(armBaseMat, faceMesh, wx[B_ARM_L], wy[B_ARM_L], wy[B_FORE_L], scale, B_ARM_L, B_FORE_L, isLeft = true)
        buildArm(armBaseMat, faceMesh, wx[B_ARM_R], wy[B_ARM_R], wy[B_FORE_R], scale, B_ARM_R, B_FORE_R, isLeft = false)

        // Neck & Sculpted 3D Head / Mask
        addCylinderSegment(faceMesh, 0f, wy[B_NECK] - 0.03f * scale, 0f, 0.055f * scale, 0f, wy[B_HEAD] + 0.03f * scale, 0f, 0.052f * scale, B_NECK, B_HEAD, 8)
        val hcY = wy[B_HEAD] + 0.11f * scale * headScaleMult
        val headRx = 0.105f * scale * headScaleMult
        val headRy = 0.132f * scale * headScaleMult
        val headRz = 0.118f * scale * headScaleMult

        // Main cranium
        addEllipsoid(faceMesh, 0f, hcY, 0f, headRx, headRy, headRz, B_HEAD, 12, 8)
        // Chin / Jaw projection
        addEllipsoid(faceMesh, 0f, hcY - headRy * 0.45f, headRz * 0.30f, headRx * 0.62f, headRy * 0.42f, headRz * 0.68f, B_HEAD, 8, 6)
        val hasPhotoFace = killer.portraitRes != 0
        val facePlateMesh = if (hasPhotoFace) {
            MeshAccum(
                PbrMaterialDef(
                    name = "${killer.name.lowercase()}_photo_face",
                    kind = PbrMaterialKind.MASK_LATEX,
                    baseColorR = 1f, baseColorG = 1f, baseColorB = 1f,
                    metallic = 0.03f,
                    roughness = 0.50f,
                    emissiveBoost = 0.24f,
                    embeddedAlbedoRes = killer.portraitRes,
                    clampTexture = true
                )
            )
        } else null

        if (facePlateMesh != null) {
            val plateZOffset = if (killer == KillerType.JASON_VOORHEES) headRz * 0.22f else headRz * 0.16f
            addCurvedFacePlate(
                out = facePlateMesh,
                cx = 0f,
                cy = hcY + headRy * 0.02f,
                cz = plateZOffset,
                rx = headRx * 1.07f,
                ry = headRy * 1.12f,
                rz = headRz * 1.06f,
                bone = B_HEAD,
                cols = 8,
                rows = 8
            )
        } else {
            // Sculpted Nose bridge (fallback if no portrait resource)
            val noseLen = if (killer == KillerType.SAW_MIME || killer == KillerType.SANTA_MIME) 1.55f else 1.0f
            addEllipsoid(faceMesh, 0f, hcY - headRy * 0.05f, headRz * 0.96f, headRx * 0.18f, headRy * 0.22f, headRz * 0.26f * noseLen, B_HEAD, 6, 4)

            // Deep Eye Sockets + Glowing Irises
            val eyeZ = headRz * 0.86f
            val eyeX = headRx * 0.42f
            val eyeY = hcY + headRy * 0.10f
            addEllipsoid(cavityMesh, -eyeX, eyeY, eyeZ, headRx * 0.24f, headRy * 0.16f, headRz * 0.18f, B_HEAD, 6, 4)
            addEllipsoid(cavityMesh, eyeX, eyeY, eyeZ, headRx * 0.24f, headRy * 0.16f, headRz * 0.18f, B_HEAD, 6, 4)
            addEllipsoid(eyeMesh, -eyeX, eyeY, eyeZ + headRz * 0.10f, headRx * 0.075f, headRy * 0.075f, headRz * 0.08f, B_HEAD, 5, 4)
            addEllipsoid(eyeMesh, eyeX, eyeY, eyeZ + headRz * 0.10f, headRx * 0.075f, headRy * 0.075f, headRz * 0.08f, B_HEAD, 5, 4)
        }

        // Character-Specific 3D Headgear, Masks, Collar Ruffles, Hair & Weapons
        val handRx = wx[B_ARM_R]
        val handRy = wy[B_FORE_R] - 0.26f * scale
        when (killer) {
            KillerType.HOLLOW_MASK -> {
                // Slicked dark hair cap + kitchen knife in right hand
                addEllipsoid(hairMesh, 0f, hcY + headRy * 0.25f, -headRz * 0.08f, headRx * 1.06f, headRy * 0.82f, headRz * 1.06f, B_HEAD, 10, 6)
                addBoxToBone(weaponMesh, handRx - 0.015f, handRy - 0.02f, 0.02f, handRx + 0.015f, handRy + 0.02f, 0.34f * scale, B_FORE_R)
            }
            KillerType.JASON_VOORHEES -> {
                // Curved hockey mask backing + red chevrons (keep photo face plate unoccluded!) + heavy machete
                if (!hasPhotoFace) {
                    addEllipsoid(faceMesh, 0f, hcY, headRz * 0.18f, headRx * 1.04f, headRy * 1.04f, headRz * 0.96f, B_HEAD, 10, 6)
                    addBoxToBone(accentMesh, -0.022f, hcY + headRy * 0.36f, headRz * 0.98f, 0.022f, hcY + headRy * 0.56f, headRz * 1.04f, B_HEAD)
                }
                addEllipsoid(hairMesh, 0f, hcY + headRy * 0.12f, -headRz * 0.22f, headRx * 1.01f, headRy * 0.95f, headRz * 0.92f, B_HEAD, 8, 6)
                addBoxToBone(weaponMesh, handRx - 0.014f, handRy - 0.03f, 0.02f, handRx + 0.014f, handRy + 0.04f, 0.62f * scale, B_FORE_R)
            }
            KillerType.FURNACE_CLAW -> {
                // Fedora hat (wide brim + dented crown) + 4 curved steel claw blades on right hand
                addCylinderSegment(hairMesh, 0f, hcY + headRy * 0.72f, 0f, headRx * 1.75f, 0f, hcY + headRy * 0.76f, 0f, headRx * 1.75f, B_HEAD, B_HEAD, 12)
                addCylinderSegment(hairMesh, 0f, hcY + headRy * 0.76f, 0f, headRx * 1.08f, 0f, hcY + headRy * 1.48f, 0f, headRx * 0.86f, B_HEAD, B_HEAD, 10)
                // Leather glove + 4 razor blades
                addEllipsoid(accentMesh, handRx, handRy, 0.03f, 0.045f * scale, 0.045f * scale, 0.06f * scale, B_FORE_R, 6, 4)
                for (fi in -1..2) {
                    val fx = handRx + fi * 0.018f * scale
                    addBoxToBone(weaponMesh, fx - 0.004f, handRy - 0.006f, 0.05f, fx + 0.004f, handRy + 0.008f, 0.30f * scale, B_FORE_R)
                }
            }
            KillerType.STITCHED_DOLL -> {
                // Wild tousled auburn doll hair spikes + large carving knife
                for (ang in 0 until 7) {
                    val a = -0.8f + ang * 0.27f
                    addEllipsoid(hairMesh, sin(a) * headRx * 0.78f, hcY + headRy * 0.55f, -cos(a) * headRz * 0.3f, headRx * 0.45f, headRy * 0.56f, headRz * 0.52f, B_HEAD, 6, 4)
                }
                addBoxToBone(weaponMesh, handRx - 0.012f, handRy - 0.02f, 0.02f, handRx + 0.012f, handRy + 0.025f, 0.28f * scale, B_FORE_R)
            }
            KillerType.VALAK -> {
                // Nun white wimple around face + draped black cowl & veil
                addCylinderSegment(accentMesh, 0f, wy[B_NECK], 0f, headRx * 1.25f, 0f, hcY + headRy * 0.2f, 0f, headRx * 1.15f, B_HEAD, B_HEAD, 10)
                addEllipsoid(hairMesh, 0f, hcY + headRy * 0.16f, -headRz * 0.18f, headRx * 1.32f, headRy * 1.22f, headRz * 1.22f, B_HEAD, 10, 6)
                addCylinderSegment(hairMesh, 0f, wy[B_CHEST] - 0.06f * scale, -0.05f, 0.24f * scale, 0f, hcY + headRy * 0.4f, -0.05f, 0.15f * scale, B_CHEST, B_HEAD, 10)
            }
            KillerType.RED_CLOWN -> {
                // Twin red clown hair puffs + Elizabethan ruffled neck collar + 3 chest pompoms + sharp claws
                addEllipsoid(hairMesh, -headRx * 0.92f, hcY + headRy * 0.35f, -headRz * 0.1f, headRx * 0.55f, headRy * 0.58f, headRz * 0.65f, B_HEAD, 7, 5)
                addEllipsoid(hairMesh, headRx * 0.92f, hcY + headRy * 0.35f, -headRz * 0.1f, headRx * 0.55f, headRy * 0.58f, headRz * 0.65f, B_HEAD, 7, 5)
                addEllipsoid(accentMesh, 0f, hcY - headRy * 0.05f, headRz * 1.05f, headRx * 0.22f, headRx * 0.22f, headRx * 0.22f, B_HEAD, 6, 4)
                addCylinderSegment(accentMesh, 0f, wy[B_NECK] - 0.02f, 0f, 0.22f * scale, 0f, wy[B_NECK] + 0.05f, 0f, 0.20f * scale, B_CHEST, B_NECK, 12)
                for (pi in 0..2) {
                    addEllipsoid(accentMesh, 0f, wy[B_CHEST] - (0.04f + pi * 0.11f) * scale, 0.18f * scale, 0.036f * scale, 0.036f * scale, 0.036f * scale, B_CHEST, 6, 4)
                }
                for (fi in -1..1) {
                    addBoxToBone(weaponMesh, handRx + fi * 0.018f, handRy - 0.01f, 0.03f, handRx + fi * 0.018f + 0.008f, handRy + 0.01f, 0.20f * scale, B_FORE_R)
                }
            }
            KillerType.THE_SHROUD -> {
                // Draped hood around elongated ghost mask + buck knife
                addEllipsoid(hairMesh, 0f, hcY + headRy * 0.12f, -headRz * 0.18f, headRx * 1.30f, headRy * 1.24f, headRz * 1.24f, B_HEAD, 10, 6)
                if (!hasPhotoFace) {
                    addEllipsoid(cavityMesh, 0f, hcY - headRy * 0.45f, headRz * 0.94f, headRx * 0.22f, headRy * 0.34f, headRz * 0.16f, B_HEAD, 6, 4)
                }
                addBoxToBone(weaponMesh, handRx - 0.014f, handRy - 0.02f, 0.02f, handRx + 0.014f, handRy + 0.025f, 0.32f * scale, B_FORE_R)
            }
            KillerType.SAW_MIME -> {
                // Signature tiny black top hat perched on crown + ruffled neck collar + 3 chest pompoms + 3D hacksaw
                addCylinderSegment(hairMesh, 0.02f, hcY + headRy * 0.95f, 0f, headRx * 0.72f, 0.02f, hcY + headRy * 1.00f, 0f, headRx * 0.72f, B_HEAD, B_HEAD, 10)
                addCylinderSegment(hairMesh, 0.02f, hcY + headRy * 1.00f, 0f, headRx * 0.42f, 0.02f, hcY + headRy * 1.56f, 0f, headRx * 0.46f, B_HEAD, B_HEAD, 10)
                if (!hasPhotoFace) {
                    addEllipsoid(cavityMesh, 0f, hcY - headRy * 0.02f, headRz * 1.12f, headRx * 0.16f, headRx * 0.16f, headRx * 0.16f, B_HEAD, 6, 4)
                }
                addCylinderSegment(limbMesh, 0f, wy[B_NECK] - 0.02f, 0f, 0.155f * scale, 0f, wy[B_NECK] + 0.04f, 0f, 0.145f * scale, B_CHEST, B_NECK, 12)
                for (pi in 0..2) {
                    addEllipsoid(hairMesh, 0f, wy[B_CHEST] - (0.04f + pi * 0.10f) * scale, 0.19f * scale, 0.032f * scale, 0.032f * scale, 0.032f * scale, B_CHEST, 6, 4)
                }
                // 3D Hacksaw bow + serrated steel blade
                addBoxToBone(accentMesh, handRx - 0.015f, handRy + 0.04f, 0.02f, handRx + 0.015f, handRy + 0.07f, 0.46f * scale, B_FORE_R)
                addBoxToBone(weaponMesh, handRx - 0.008f, handRy - 0.02f, 0.02f, handRx + 0.008f, handRy + 0.005f, 0.46f * scale, B_FORE_R)
            }
            KillerType.SANTA_MIME -> {
                // White fur collar + beard + sideways mini red Santa hat + 3D chainsaw
                addEllipsoid(hairMesh, 0f, hcY - headRy * 0.40f, headRz * 0.35f, headRx * 0.98f, headRy * 0.65f, headRz * 0.85f, B_HEAD, 8, 5)
                addCylinderSegment(accentMesh, 0.02f, hcY + headRy * 0.98f, 0f, headRx * 0.62f, 0.04f, hcY + headRy * 1.56f, 0f, 0.02f, B_HEAD, B_HEAD, 10)
                addBoxToBone(accentMesh, handRx - 0.07f, handRy - 0.07f, 0.02f, handRx + 0.07f, handRy + 0.09f, 0.24f * scale, B_FORE_R)
                addBoxToBone(weaponMesh, handRx - 0.015f, handRy - 0.02f, 0.24f * scale, handRx + 0.015f, handRy + 0.05f, 0.72f * scale, B_FORE_R)
            }
            KillerType.LEATHERFACE -> {
                addEllipsoid(hairMesh, 0f, hcY + headRy * 0.30f, -headRz * 0.14f, headRx * 1.12f, headRy * 0.88f, headRz * 1.12f, B_HEAD, 8, 6)
                addBoxToBone(accentMesh, handRx - 0.075f, handRy - 0.07f, 0.02f, handRx + 0.075f, handRy + 0.09f, 0.25f * scale, B_FORE_R)
                addBoxToBone(weaponMesh, handRx - 0.015f, handRy - 0.02f, 0.25f * scale, handRx + 0.015f, handRy + 0.05f, 0.74f * scale, B_FORE_R)
            }
            KillerType.ANNABELLE -> {
                // Braided pigtails + crimson dress sash
                addEllipsoid(hairMesh, -headRx * 1.04f, hcY - headRy * 0.15f, -0.02f, headRx * 0.34f, headRy * 0.92f, headRz * 0.42f, B_HEAD, 6, 5)
                addEllipsoid(hairMesh, headRx * 1.04f, hcY - headRy * 0.15f, -0.02f, headRx * 0.34f, headRy * 0.92f, headRz * 0.42f, B_HEAD, 6, 5)
                addCylinderSegment(accentMesh, 0f, wy[B_SPINE] - 0.04f * scale, 0f, 0.18f * scale, 0f, wy[B_SPINE] + 0.05f * scale, 0f, 0.17f * scale, B_SPINE, B_SPINE, 10)
            }
            KillerType.OLD_MARTHA -> {
                // Wispy grey hair bun + frayed knit shawl across shoulders + rusted fireplace poker
                addEllipsoid(hairMesh, 0f, hcY + headRy * 0.26f, -headRz * 0.22f, headRx * 1.12f, headRy * 0.86f, headRz * 1.05f, B_HEAD, 8, 6)
                addEllipsoid(hairMesh, 0f, hcY + headRy * 0.06f, -headRz * 1.06f, headRx * 0.52f, headRx * 0.46f, headRx * 0.44f, B_HEAD, 6, 5)
                addCylinderSegment(accentMesh, 0f, wy[B_SPINE] + 0.08f * scale, 0f, 0.26f * scale, 0f, wy[B_NECK] - 0.01f * scale, 0f, 0.22f * scale, B_CHEST, B_NECK, 12)
                addCylinderSegment(weaponMesh, handRx, handRy, 0f, 0.014f * scale, handRx + 0.02f, handRy - 0.06f, 0.68f * scale, 0.012f * scale, B_FORE_R, B_FORE_R, 6)
                addBoxToBone(weaponMesh, handRx - 0.025f, handRy - 0.07f, 0.62f * scale, handRx + 0.045f, handRy + 0.01f, 0.72f * scale, B_FORE_R)
            }
        }

        val allAccum = listOfNotNull(bodyMesh, limbMesh, faceMesh, facePlateMesh, hairMesh, accentMesh, weaponMesh, cavityMesh, eyeMesh)
        val primitivesOut = allAccum.mapNotNull { it.toPrimitiveOrNull() }

        return SkinnedModel3D(
            modelId = "killer_${killer.name.lowercase()}",
            assetFileName = defaultAssetNameForKiller(killer),
            loadedFromGlb = false,
            bones = layout.bones,
            clips = emptyMap(),
            primitives = primitivesOut,
            heightMeters = 1.85f * scale
        )
    }

    fun buildSurvivorRig(gender: ProtagonistGender): SkinnedModel3D {
        val scale = if (gender == ProtagonistGender.MALE) 1.01f else 0.96f
        val layout = createHumanoidSkeleton(scale, 0.195f * scale)
        val wy = layout.worldY
        val wx = layout.worldX

        val jacketMat = PbrMaterialDef("survivor_jacket", PbrMaterialKind.CLOTH_DARK, 0.16f, 0.21f, 0.27f, 0.04f, 0.76f)
        val pantsMat = PbrMaterialDef("survivor_pants", PbrMaterialKind.CLOTH_DARK, 0.12f, 0.15f, 0.20f, 0.02f, 0.84f)
        val skinMat = PbrMaterialDef("survivor_skin", PbrMaterialKind.SKIN_PALE, 0.80f, 0.64f, 0.56f, 0.02f, 0.58f)
        val hairMat = PbrMaterialDef("survivor_hair", PbrMaterialKind.CLOTH_DARK, 0.16f, 0.11f, 0.09f, 0.04f, 0.68f)
        val beltMat = PbrMaterialDef("survivor_boots", PbrMaterialKind.LEATHER_COAT, 0.09f, 0.09f, 0.10f, 0.12f, 0.44f)
        val metalMat = PbrMaterialDef("flashlight_metal", PbrMaterialKind.STEEL_BLADE, 0.26f, 0.28f, 0.32f, 0.88f, 0.26f)
        val lensMat = PbrMaterialDef("flashlight_lens", PbrMaterialKind.MASK_PORCELAIN, 1.0f, 0.96f, 0.84f, 0.0f, 0.12f, emissiveBoost = 0.85f)

        val jacketMesh = MeshAccum(jacketMat)
        val pantsMesh = MeshAccum(pantsMat)
        val skinMesh = MeshAccum(skinMat)
        val hairMesh = MeshAccum(hairMat)
        val beltMesh = MeshAccum(beltMat)
        val lightBodyMesh = MeshAccum(metalMat)
        val lightLensMesh = MeshAccum(lensMat)

        addCylinderSegment(pantsMesh, 0f, wy[B_PELVIS] - 0.04f * scale, 0f, 0.15f * scale, 0f, wy[B_SPINE], 0f, 0.135f * scale, B_PELVIS, B_SPINE, 10)
        addCylinderSegment(beltMesh, 0f, wy[B_SPINE] - 0.04f * scale, 0f, 0.155f * scale, 0f, wy[B_SPINE] + 0.03f * scale, 0f, 0.155f * scale, B_PELVIS, B_SPINE, 10)
        addCylinderSegment(jacketMesh, 0f, wy[B_SPINE] + 0.01f * scale, 0f, 0.145f * scale, 0f, wy[B_CHEST] + 0.04f * scale, 0f, 0.185f * scale, B_SPINE, B_CHEST, 10)
        // Smooth rounded shoulder caps for the 3rd-person survivor rig
        addEllipsoid(jacketMesh, 0f, wy[B_CHEST] + 0.03f * scale, 0f, 0.185f * scale, 0.070f * scale, 0.125f * scale, B_CHEST, 10, 6)
        addEllipsoid(jacketMesh, wx[B_ARM_L], wy[B_ARM_L], 0f, 0.068f * scale, 0.068f * scale, 0.068f * scale, B_ARM_L, 8, 6)
        addEllipsoid(jacketMesh, wx[B_ARM_R], wy[B_ARM_R], 0f, 0.068f * scale, 0.068f * scale, 0.068f * scale, B_ARM_R, 8, 6)

        buildLeg(pantsMesh, beltMesh, wx[B_THIGH_L], wy[B_THIGH_L], wy[B_SHIN_L], wy[B_FOOT_L], scale, B_THIGH_L, B_SHIN_L, B_FOOT_L)
        buildLeg(pantsMesh, beltMesh, wx[B_THIGH_R], wy[B_THIGH_R], wy[B_SHIN_R], wy[B_FOOT_R], scale, B_THIGH_R, B_SHIN_R, B_FOOT_R)

        buildArm(jacketMesh, skinMesh, wx[B_ARM_L], wy[B_ARM_L], wy[B_FORE_L], scale, B_ARM_L, B_FORE_L, isLeft = true)
        buildArm(jacketMesh, skinMesh, wx[B_ARM_R], wy[B_ARM_R], wy[B_FORE_R], scale, B_ARM_R, B_FORE_R, isLeft = false)

        // Head & hair (twin buns for Claire Vance, cropped hair for Ethan Vance)
        addCylinderSegment(skinMesh, 0f, wy[B_NECK] - 0.02f * scale, 0f, 0.048f * scale, 0f, wy[B_HEAD] + 0.02f * scale, 0f, 0.046f * scale, B_NECK, B_HEAD, 8)
        val hcY = wy[B_HEAD] + 0.11f * scale
        addEllipsoid(skinMesh, 0f, hcY, 0f, 0.095f * scale, 0.118f * scale, 0.105f * scale, B_HEAD, 10, 7)
        // Richer layered hair wrapping crown & back of head + jacket collar so 3rd-person view looks lifelike
        addEllipsoid(hairMesh, 0f, hcY + 0.035f * scale, -0.018f * scale, 0.106f * scale, 0.108f * scale, 0.114f * scale, B_HEAD, 10, 6)
        addCylinderSegment(jacketMesh, 0f, wy[B_NECK] - 0.035f * scale, 0f, 0.088f * scale, 0f, wy[B_NECK] + 0.025f * scale, 0f, 0.072f * scale, B_CHEST, B_NECK, 10)
        if (gender == ProtagonistGender.FEMALE) {
            addEllipsoid(hairMesh, 0f, hcY - 0.04f * scale, -0.068f * scale, 0.095f * scale, 0.135f * scale, 0.068f * scale, B_HEAD, 9, 6)
            addEllipsoid(hairMesh, -0.085f * scale, hcY + 0.10f * scale, -0.055f * scale, 0.052f * scale, 0.052f * scale, 0.052f * scale, B_HEAD, 7, 5)
            addEllipsoid(hairMesh, 0.085f * scale, hcY + 0.10f * scale, -0.055f * scale, 0.052f * scale, 0.052f * scale, 0.052f * scale, B_HEAD, 7, 5)
        } else {
            addEllipsoid(hairMesh, 0f, hcY + 0.01f * scale, -0.058f * scale, 0.092f * scale, 0.085f * scale, 0.062f * scale, B_HEAD, 8, 5)
        }

        // Tactical 3D flashlight gripped in right hand
        val handRx = wx[B_ARM_R]
        val handRy = wy[B_FORE_R] - 0.25f * scale
        addBoxToBone(lightBodyMesh, handRx - 0.022f, handRy - 0.022f, 0.0f, handRx + 0.022f, handRy + 0.022f, 0.20f * scale, B_FORE_R)
        addBoxToBone(lightLensMesh, handRx - 0.026f, handRy - 0.026f, 0.20f * scale, handRx + 0.026f, handRy + 0.026f, 0.23f * scale, B_FORE_R)

        val prims = listOf(jacketMesh, pantsMesh, skinMesh, hairMesh, beltMesh, lightBodyMesh, lightLensMesh)
            .mapNotNull { it.toPrimitiveOrNull() }

        return SkinnedModel3D(
            modelId = "survivor_${gender.name.lowercase()}",
            assetFileName = if (gender == ProtagonistGender.FEMALE) "claire_vance.glb" else "ethan_vance.glb",
            loadedFromGlb = false,
            bones = layout.bones,
            clips = emptyMap(),
            primitives = prims,
            heightMeters = 1.74f * scale
        )
    }

    fun defaultAssetNameForKiller(killer: KillerType): String = when (killer) {
        KillerType.HOLLOW_MASK -> "michael_myers.glb"
        KillerType.JASON_VOORHEES -> "jason_voorhees.glb"
        KillerType.FURNACE_CLAW -> "freddy_krueger.glb"
        KillerType.STITCHED_DOLL -> "chucky.glb"
        KillerType.VALAK -> "the_nun.glb"
        KillerType.RED_CLOWN -> "pennywise.glb"
        KillerType.THE_SHROUD -> "ghostface.glb"
        KillerType.SAW_MIME -> "art_the_clown.glb"
        KillerType.SANTA_MIME -> "bloody_santa_art.glb"
        KillerType.LEATHERFACE -> "leatherface.glb"
        KillerType.ANNABELLE -> "annabelle.glb"
        KillerType.OLD_MARTHA -> "old_martha.glb"
    }

    private fun createHumanoidSkeleton(scale: Float, shoulderX: Float): SkeletonLayout {
        val hipX = 0.105f * scale
        val yPelvis = 0.90f * scale
        val ySpine = 1.12f * scale
        val yChest = 1.38f * scale
        val yNeck = 1.48f * scale
        val yHead = 1.56f * scale
        val yShoulder = 1.40f * scale
        val yElbow = 1.13f * scale
        val yKnee = 0.48f * scale
        val yAnkle = 0.08f * scale

        val worldX = floatArrayOf(
            0f, 0f, 0f, 0f, 0f, 0f,
            shoulderX, shoulderX, -shoulderX, -shoulderX,
            hipX, hipX, hipX, -hipX, -hipX, -hipX
        )
        val worldY = floatArrayOf(
            0f, yPelvis, ySpine, yChest, yNeck, yHead,
            yShoulder, yElbow, yShoulder, yElbow,
            yPelvis, yKnee, yAnkle, yPelvis, yKnee, yAnkle
        )
        val worldZ = FloatArray(16)
        val parents = intArrayOf(
            -1, B_ROOT, B_PELVIS, B_SPINE, B_CHEST, B_NECK,
            B_CHEST, B_ARM_L, B_CHEST, B_ARM_R,
            B_PELVIS, B_THIGH_L, B_SHIN_L, B_PELVIS, B_THIGH_R, B_SHIN_R
        )
        val names = arrayOf(
            "root", "pelvis", "spine", "chest", "neck", "head",
            "upperArmL", "forearmL", "upperArmR", "forearmR",
            "thighL", "shinL", "footL", "thighR", "shinR", "footR"
        )

        val bones = ArrayList<BoneDef>(16)
        for (i in 0 until 16) {
            val p = parents[i]
            val lx = if (p >= 0) worldX[i] - worldX[p] else worldX[i]
            val ly = if (p >= 0) worldY[i] - worldY[p] else worldY[i]
            val lz = if (p >= 0) worldZ[i] - worldZ[p] else worldZ[i]
            val ibm = FloatArray(16).also {
                it[0] = 1f; it[5] = 1f; it[10] = 1f; it[15] = 1f
                it[12] = -worldX[i]; it[13] = -worldY[i]; it[14] = -worldZ[i]
            }
            bones.add(
                BoneDef(
                    index = i,
                    name = names[i],
                    parentIndex = p,
                    restTranslation = floatArrayOf(lx, ly, lz),
                    restRotation = floatArrayOf(0f, 0f, 0f, 1f),
                    restScale = floatArrayOf(1f, 1f, 1f),
                    inverseBindMatrix = ibm
                )
            )
        }
        return SkeletonLayout(bones, worldY, worldX, worldZ)
    }

    private fun buildLeg(
        pantsMesh: MeshAccum,
        bootMesh: MeshAccum,
        lx: Float,
        hipY: Float,
        kneeY: Float,
        ankleY: Float,
        scale: Float,
        thighBone: Int,
        shinBone: Int,
        footBone: Int
    ) {
        addCylinderSegment(pantsMesh, lx, kneeY, 0f, 0.068f * scale, lx, hipY, 0f, 0.086f * scale, shinBone, thighBone, 8)
        addCylinderSegment(pantsMesh, lx, ankleY, 0f, 0.052f * scale, lx, kneeY, 0f, 0.066f * scale, footBone, shinBone, 8)
        addBoxToBone(bootMesh, lx - 0.058f * scale, 0f, -0.07f * scale, lx + 0.058f * scale, ankleY + 0.03f * scale, 0.14f * scale, footBone)
    }

    private fun buildArm(
        sleeveMesh: MeshAccum,
        handMesh: MeshAccum,
        ax: Float,
        shoulderY: Float,
        elbowY: Float,
        scale: Float,
        armBone: Int,
        foreBone: Int,
        isLeft: Boolean
    ) {
        val xOut = if (isLeft) ax + 0.02f * scale else ax - 0.02f * scale
        addCylinderSegment(sleeveMesh, xOut, elbowY, 0f, 0.050f * scale, ax, shoulderY, 0f, 0.064f * scale, foreBone, armBone, 8)
        val wristY = elbowY - 0.25f * scale
        addCylinderSegment(sleeveMesh, xOut, wristY + 0.04f * scale, 0.02f * scale, 0.040f * scale, xOut, elbowY, 0f, 0.048f * scale, foreBone, foreBone, 8)
        addEllipsoid(handMesh, xOut, wristY, 0.02f * scale, 0.036f * scale, 0.048f * scale, 0.036f * scale, foreBone, 6, 4)
    }

    private class MeshAccum(val material: PbrMaterialDef) {
        private val verts = ArrayList<Float>(1024)
        private val idxs = ArrayList<Short>(512)

        fun pushVertex(
            x: Float, y: Float, z: Float,
            nx: Float, ny: Float, nz: Float,
            u: Float, v: Float,
            b0: Int, w0: Float,
            b1: Int = 0, w1: Float = 0f
        ): Short {
            val idx = (verts.size / SKINNED_STRIDE_FLOATS).toShort()
            // Tangent orthogonal to normal
            var tx = nz
            var ty = 0f
            var tz = -nx
            val tLen = sqrt(tx * tx + ty * ty + tz * tz)
            if (tLen < 0.001f) {
                tx = 1f; ty = 0f; tz = 0f
            } else {
                tx /= tLen; tz /= tLen
            }
            verts.add(x); verts.add(y); verts.add(z)
            verts.add(nx); verts.add(ny); verts.add(nz)
            verts.add(u); verts.add(v)
            verts.add(tx); verts.add(ty); verts.add(tz)
            verts.add(b0.toFloat()); verts.add(b1.toFloat()); verts.add(0f); verts.add(0f)
            verts.add(w0); verts.add(w1); verts.add(0f); verts.add(0f)
            return idx
        }

        fun addTri(a: Short, b: Short, c: Short) {
            idxs.add(a); idxs.add(b); idxs.add(c)
        }

        fun toPrimitiveOrNull(): SkinnedPrimitive? {
            if (idxs.isEmpty()) return null
            return SkinnedPrimitive(verts.toFloatArray(), idxs.toShortArray(), material)
        }
    }

    private fun addCylinderSegment(
        out: MeshAccum,
        x0: Float, y0: Float, z0: Float, r0: Float,
        x1: Float, y1: Float, z1: Float, r1: Float,
        boneBottom: Int,
        boneTop: Int,
        segs: Int
    ) {
        val bot = ShortArray(segs + 1)
        val top = ShortArray(segs + 1)
        for (i in 0..segs) {
            val a = (i.toFloat() / segs) * (2f * PI.toFloat())
            val ca = cos(a); val sa = sin(a)
            val u = i.toFloat() / segs
            bot[i] = out.pushVertex(x0 + ca * r0, y0, z0 + sa * r0, ca, 0f, sa, u, 1f, boneBottom, 0.78f, boneTop, 0.22f)
            top[i] = out.pushVertex(x1 + ca * r1, y1, z1 + sa * r1, ca, 0f, sa, u, 0f, boneTop, 0.78f, boneBottom, 0.22f)
        }
        for (i in 0 until segs) {
            out.addTri(bot[i], top[i], top[i + 1])
            out.addTri(bot[i], top[i + 1], bot[i + 1])
        }
    }

    private fun addEllipsoid(
        out: MeshAccum,
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        bone: Int,
        slices: Int,
        stacks: Int
    ) {
        val grid = Array(stacks + 1) { ShortArray(slices + 1) }
        for (st in 0..stacks) {
            val phi = (st.toFloat() / stacks) * PI.toFloat()
            val yN = cos(phi)
            val sinPhi = sin(phi)
            for (sl in 0..slices) {
                val theta = (sl.toFloat() / slices) * (2f * PI.toFloat())
                val xN = sinPhi * cos(theta)
                val zN = sinPhi * sin(theta)
                grid[st][sl] = out.pushVertex(
                    cx + xN * rx, cy + yN * ry, cz + zN * rz,
                    xN, yN, zN,
                    sl.toFloat() / slices, st.toFloat() / stacks,
                    bone, 1f
                )
            }
        }
        for (st in 0 until stacks) {
            for (sl in 0 until slices) {
                val a = grid[st][sl]
                val b = grid[st + 1][sl]
                val c = grid[st + 1][sl + 1]
                val d = grid[st][sl + 1]
                // Outward-facing CCW winding so back-face culling keeps outer surface solid
                out.addTri(a, c, b)
                out.addTri(a, d, c)
            }
        }
    }

    private fun addCurvedFacePlate(
        out: MeshAccum,
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        bone: Int,
        cols: Int,
        rows: Int
    ) {
        val grid = Array(rows + 1) { ShortArray(cols + 1) }
        val maxAz = 0.92f // ~53 deg left/right wrap so cheeks curve smoothly into 3D cranium
        val maxEl = 0.96f // ~55 deg top/bottom wrap
        for (r in 0..rows) {
            val v = r.toFloat() / rows // 0 = top of portrait, 1 = bottom
            val el = (0.5f - v) * 2f * maxEl
            val yN = sin(el)
            val cosEl = cos(el)
            for (c in 0..cols) {
                val u = c.toFloat() / cols // 0 = left (-X), 1 = right (+X)
                val az = (u - 0.5f) * 2f * maxAz
                val xN = cosEl * sin(az)
                val zN = cosEl * cos(az)
                grid[r][c] = out.pushVertex(
                    cx + xN * rx, cy + yN * ry, cz + zN * rz,
                    xN, yN, zN,
                    u, v,
                    bone, 1f
                )
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val tl = grid[r][c]
                val bl = grid[r + 1][c]
                val br = grid[r + 1][c + 1]
                val tr = grid[r][c + 1]
                out.addTri(tl, bl, br)
                out.addTri(tl, br, tr)
            }
        }
    }

    private fun addBoxToBone(
        out: MeshAccum,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        bone: Int
    ) {
        fun quad(
            ax: Float, ay: Float, az: Float,
            bx: Float, by: Float, bz: Float,
            cx: Float, cy: Float, cz: Float,
            dx: Float, dy: Float, dz: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            val ia = out.pushVertex(ax, ay, az, nx, ny, nz, 0f, 0f, bone, 1f)
            val ib = out.pushVertex(bx, by, bz, nx, ny, nz, 0f, 1f, bone, 1f)
            val ic = out.pushVertex(cx, cy, cz, nx, ny, nz, 1f, 1f, bone, 1f)
            val id = out.pushVertex(dx, dy, dz, nx, ny, nz, 1f, 0f, bone, 1f)
            out.addTri(ia, ib, ic)
            out.addTri(ia, ic, id)
        }
        quad(x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0f, 1f, 0f)
        quad(x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0f, -1f, 0f)
        quad(x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0f, 0f, 1f)
        quad(x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0f, 0f, -1f)
        quad(x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1f, 0f, 0f)
        quad(x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1f, 0f, 0f)
    }
}
