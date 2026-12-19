package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WineBar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CameraMode
import com.example.data.EquippedTool
import com.example.data.EscapeEndingType
import com.example.data.GameMode
import com.example.data.HudSnapshot
import com.example.data.KillerType
import com.example.data.LoreDocument
import com.example.data.ProtagonistGender
import com.example.data.ProtagonistOutfit
import com.example.ui.theme.AshGray
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrightScarlet
import com.example.ui.theme.CorridorCharcoal
import com.example.ui.theme.DeepWine
import com.example.ui.theme.FlickerAmber
import com.example.ui.theme.MutedStone
import com.example.ui.theme.RustSurface
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * First-Person Animated Journalist Hand + Tactical Flashlight overlay tuned for 9:16 Portrait.
 * Automatically hidden in 3rd-Person Over-the-Shoulder mode or when Binoculars are active.
 */
@Composable
fun FirstPersonHandsOverlay(
    hud: HudSnapshot,
    gender: ProtagonistGender,
    outfit: ProtagonistOutfit
) {
    if (hud.isHiding || hud.died || hud.escaped || hud.jumpscareActive ||
        hud.cameraMode == CameraMode.THIRD_PERSON || hud.binocularsActive
    ) return

    val sleeveColor = Color(outfit.sleeveColorHex)
    val cuffColor = Color(outfit.cuffColorHex)
    val skinColor = if (gender == ProtagonistGender.FEMALE) Color(0xFFD6AE96) else Color(0xFFC89B80)
    val skinShadow = if (gender == ProtagonistGender.FEMALE) Color(0xFFA88068) else Color(0xFF9C725A)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val bobY = hud.handMoveBob * 16f
        val bobX = hud.handMoveBob * 7f
        val sprintDrop = hud.handSprintTilt * 30f
        val interactReach = hud.handInteractPulse * 34f
        val turnSwayPx = hud.handTurnSway * 24f

        val t = hud.smoothTimeSec
        val fearMag = ((hud.dreadLevel - 0.35f) / 0.65f).coerceIn(0f, 1f)
        val fearShakeX = if (fearMag > 0.01f) (sin(t * 29f) * 2.8f + cos(t * 17f) * 1.6f) * fearMag else 0f
        val fearShakeY = if (fearMag > 0.01f) (cos(t * 25f) * 2.2f + sin(t * 13f) * 1.2f) * fearMag else 0f

        val armW = (size.width * 0.135f).coerceIn(44f, 86f)
        val armH = size.height * 0.28f
        val baseX = size.width * 0.68f + bobX + turnSwayPx + fearShakeX
        val baseY = size.height * 0.77f + bobY + sprintDrop - interactReach + fearShakeY

        rotate(
            degrees = -12f + hud.handSprintTilt * 16f - hud.handInteractPulse * 11f + hud.handTurnSway * 6f,
            pivot = Offset(baseX + armW * 0.5f, baseY + armH * 0.35f)
        ) {
            // Subtle warm muzzle spill on screen when flashlight is ON
            if (hud.flashlightOn) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x36FFF3C4), Color.Transparent),
                        center = Offset(baseX + armW * 0.48f, baseY - 62f),
                        radius = armW * 2.1f
                    ),
                    radius = armW * 2.1f,
                    center = Offset(baseX + armW * 0.48f, baseY - 62f)
                )
            }

            // Shaded sleeved forearm
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(sleeveColor.copy(alpha = 0.90f), sleeveColor, Color.Black.copy(alpha = 0.58f)),
                    startX = baseX,
                    endX = baseX + armW
                ),
                topLeft = Offset(baseX, baseY),
                size = Size(armW, armH),
                cornerRadius = CornerRadius(16f, 16f)
            )
            // Stitched jacket cuff
            drawRoundRect(
                color = cuffColor,
                topLeft = Offset(baseX - 3f, baseY),
                size = Size(armW + 6f, 14f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            when (hud.equippedTool) {
                EquippedTool.SHOTGUN_SALT -> {
                    // Tactical 12-Gauge Rock-Salt Pump Shotgun silhouette
                    if (hud.flareFlashAlpha > 0.08f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xCCFFF2C2), Color(0x88FF7A00), Color.Transparent),
                                center = Offset(baseX + armW * 0.42f, baseY - 126f),
                                radius = armW * 2.4f
                            ),
                            radius = armW * 2.4f,
                            center = Offset(baseX + armW * 0.42f, baseY - 126f)
                        )
                    }
                    // Wooden stock / receiver grip
                    drawRoundRect(
                        color = Color(0xFF3B2416),
                        topLeft = Offset(baseX + armW * 0.14f, baseY - 16f),
                        size = Size(armW * 0.62f, 52f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    // Heavy blued steel barrel
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFF3B434E), Color(0xFF1A1E24), Color(0xFF0A0C0F)),
                            startX = baseX + armW * 0.24f,
                            endX = baseX + armW * 0.64f
                        ),
                        topLeft = Offset(baseX + armW * 0.24f, baseY - 122f),
                        size = Size(armW * 0.40f, 112f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    // Pump forend grip
                    drawRoundRect(
                        color = Color(0xFF4A2E1B),
                        topLeft = Offset(baseX + armW * 0.16f, baseY - 82f),
                        size = Size(armW * 0.56f, 34f),
                        cornerRadius = CornerRadius(7f, 7f)
                    )
                    // Brass front bead sight
                    drawCircle(
                        color = Color(0xFFF6C445),
                        radius = 4f,
                        center = Offset(baseX + armW * 0.44f, baseY - 120f)
                    )
                }
                EquippedTool.TASER -> {
                    // USA Police Yellow & Black Stun Taser silhouette
                    if (hud.taserFlashAlpha > 0.08f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xDDE0F7FA), Color(0x8800E5FF), Color.Transparent),
                                center = Offset(baseX + armW * 0.48f, baseY - 76f),
                                radius = armW * 2.0f
                            ),
                            radius = armW * 2.0f,
                            center = Offset(baseX + armW * 0.48f, baseY - 76f)
                        )
                    }
                    // High-vis police yellow polymer chassis
                    drawRoundRect(
                        color = Color(0xFFE0B422),
                        topLeft = Offset(baseX + armW * 0.18f, baseY - 62f),
                        size = Size(armW * 0.60f, 56f),
                        cornerRadius = CornerRadius(9f, 9f)
                    )
                    // Black grip trim & cartridge nose
                    drawRoundRect(
                        color = Color(0xFF15181D),
                        topLeft = Offset(baseX + armW * 0.22f, baseY - 72f),
                        size = Size(armW * 0.52f, 18f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    // Twin electric prongs
                    drawRect(
                        color = if (hud.taserFlashAlpha > 0.1f) Color(0xFF80F0FF) else Color(0xFF9EA8B4),
                        topLeft = Offset(baseX + armW * 0.26f, baseY - 82f),
                        size = Size(6f, 12f)
                    )
                    drawRect(
                        color = if (hud.taserFlashAlpha > 0.1f) Color(0xFF80F0FF) else Color(0xFF9EA8B4),
                        topLeft = Offset(baseX + armW * 0.62f, baseY - 82f),
                        size = Size(6f, 12f)
                    )
                }
                else -> {
                    // Metallic tactical flashlight body
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFF3E4550), Color(0xFF1F242B), Color(0xFF0E1014)),
                            startX = baseX + armW * 0.22f,
                            endX = baseX + armW * 0.76f
                        ),
                        topLeft = Offset(baseX + armW * 0.22f, baseY - 60f),
                        size = Size(armW * 0.54f, 56f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    // Flashlight bezel head
                    drawRoundRect(
                        color = Color(0xFF4C5562),
                        topLeft = Offset(baseX + armW * 0.16f, baseY - 68f),
                        size = Size(armW * 0.66f, 13f),
                        cornerRadius = CornerRadius(5f, 5f)
                    )
                    // Lens glass
                    drawRect(
                        color = if (hud.flashlightOn) Color(0xFFFFF6CA) else Color(0xFF4A5058),
                        topLeft = Offset(baseX + armW * 0.20f, baseY - 71f),
                        size = Size(armW * 0.58f, 5f)
                    )
                }
            }
            // Anatomical palm + curled fingers gripping active gear
            drawCircle(
                color = skinColor,
                radius = armW * 0.42f,
                center = Offset(baseX + armW * 0.50f, baseY - 10f)
            )
            for (i in 0 until 3) {
                drawRoundRect(
                    color = if (i % 2 == 0) skinColor else skinShadow,
                    topLeft = Offset(baseX + armW * 0.18f, baseY - 32f + i * 9f),
                    size = Size(armW * 0.48f, 7.5f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
    }
}

@Composable
fun UnderTableHidingOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val topBar = size.height * 0.24f
        drawRect(Color(0xF01C120B), Offset.Zero, Size(size.width, topBar))
        drawRect(Color(0xFF3E2718), Offset(0f, topBar - 8.dp.toPx()), Size(size.width, 8.dp.toPx()))
        val legW = size.width * 0.10f
        drawRect(Color(0xE8160E08), Offset.Zero, Size(legW, size.height))
        drawRect(Color(0xE8160E08), Offset(size.width - legW, 0f), Size(legW, size.height))
    }
}

/**
 * First-time Chapter 1 Portrait Quick-Controls Tutorial Card.
 */
@Composable
fun Chapter1TutorialOverlay(
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.86f))
            .displayCutoutPadding()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("tutorial_overlay"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CorridorCharcoal),
            border = BorderStroke(1.5.dp, FlickerAmber)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("SURVIVAL FIELD BRIEFING", style = MaterialTheme.typography.headlineSmall, color = FlickerAmber)
                Text(
                    "Blackwood corridors are unforgiving. Master your portrait thumb layout:",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = AshGray
                )
                HorizontalDivider(color = MutedStone.copy(alpha = 0.35f))

                TutorialTipRow(
                    icon = Icons.Filled.Gamepad,
                    title = "LEFT THUMB — MOVE, PEEK L/R & EVADE",
                    desc = "Use the joystick to move. Hold PEEK L or PEEK R to lean around doorways safely. Tap CROUCH, JUMP, or 180°."
                )
                TutorialTipRow(
                    icon = Icons.Filled.TouchApp,
                    title = "SWIPE SCREEN — 360° BODYCAM LOOK",
                    desc = "Drag anywhere above or right of the joystick to look around. Watch for EMF static when killers get within 8m!"
                )
                TutorialTipRow(
                    icon = Icons.Filled.Construction,
                    title = "DOORS, LOCKS & HOLD BREATH IN CLOSETS",
                    desc = "Slam doors shut, LOCK or BARRICADE them, and inside lockers/under tables hold BREATH so stalkers walk right past!"
                )
                TutorialTipRow(
                    icon = Icons.Filled.FlashlightOn,
                    title = "RIGHT THUMB — SPRINT & OPTICS",
                    desc = "Hold RUN to sprint. Use STROBE to stun vulnerable killers, NV in blackouts, and turn OFF your light when hiding!"
                )

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("dismiss_tutorial_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson)
                ) {
                    Text("GOT IT — STAY ALIVE", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun TutorialTipRow(
    icon: ImageVector,
    title: String,
    desc: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = FlickerAmber, modifier = Modifier.size(20.dp).padding(top = 2.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = BoneWhite)
            Text(desc, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp, lineHeight = 16.sp), color = AshGray)
        }
    }
}

@Composable
fun DocumentReaderModal(
    doc: LoreDocument,
    docsCollected: Int,
    docsTotal: Int,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.90f))
            .displayCutoutPadding()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .testTag("document_modal"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1714)),
            border = BorderStroke(1.5.dp, FlickerAmber)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Description, contentDescription = null, tint = FlickerAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CASE FILE ($docsCollected/$docsTotal)", style = MaterialTheme.typography.labelLarge, color = FlickerAmber)
                    }
                    Text(doc.location.uppercase(), style = MaterialTheme.typography.labelSmall, color = AshGray)
                }
                Spacer(Modifier.height(8.dp))
                Text(doc.title, style = MaterialTheme.typography.headlineSmall, color = BoneWhite)
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = MutedStone.copy(alpha = 0.4f))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = doc.body,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 21.sp, fontStyle = FontStyle.Italic),
                    color = BoneWhite
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("dismiss_document_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson)
                ) {
                    Text("KEEP IN EVIDENCE & RESUME", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun JumpscareOverlay(
    killer: KillerType,
    progress: Float = 0.5f,
    textureVersion: Int = 0
) {
    val clamped = progress.coerceIn(0f, 1f)
    val lungeScale = 1.06f + clamped * 0.42f + sin(clamped * 34f) * 0.045f
    val shakeX = sin(clamped * 58f) * (22f * (1f - clamped * 0.35f))
    val shakeY = cos(clamped * 47f) * (16f * (1f - clamped * 0.35f))
    val tiltDeg = sin(clamped * 29f) * 4.2f
    val strobeWhite = if (((clamped * 22f).toInt() % 2) == 0 && clamped < 0.38f) 0.42f else 0f
    val bloodPulse = (0.28f + (1f - clamped) * 0.28f).coerceIn(0.18f, 0.58f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .testTag("jumpscare_overlay")
    ) {
        // Dark creepy USA horror background behind the lunging killer
        Image(
            painter = painterResource(id = R.drawable.bg_usa_horror),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.55f)
                .graphicsLayer {
                    scaleX = 1.12f
                    scaleY = 1.12f
                    translationX = -shakeX * 0.4f
                }
        )

        // Photorealistic horror killer portrait lunging straight at the camera
        KillerPortraitImage(
            killer = killer,
            contentDescription = killer.displayName,
            contentScale = ContentScale.Crop,
            textureVersion = textureVersion,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = 0.90f
                    scaleX = lungeScale
                    scaleY = lungeScale
                    translationX = shakeX
                    translationY = shakeY
                    rotationZ = tiltDeg
                }
        )

        // Gritty horror vignette + crimson attack flash + brief strobe burst
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = strobeWhite),
                            BrightScarlet.copy(alpha = bloodPulse * 0.45f),
                            VoidBlack.copy(alpha = 0.72f),
                            VoidBlack.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        // Subtle VHS attack scanlines
        Canvas(modifier = Modifier.fillMaxSize()) {
            var y = 0f
            while (y < size.height) {
                drawLine(Color(0x32000000), Offset(0f, y), Offset(size.width, y), 2f)
                y += 7f
            }
            if (clamped < 0.25f) {
                drawRect(
                    color = BrightScarlet.copy(alpha = 0.16f),
                    topLeft = Offset(0f, size.height * (0.18f + clamped * 1.4f)),
                    size = Size(size.width, 18f)
                )
            }
        }

        Text(
            text = "! ${killer.displayName} !",
            style = MaterialTheme.typography.headlineSmall,
            color = BrightScarlet,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(VoidBlack.copy(alpha = 0.84f))
                .border(1.5.dp, BrightScarlet, RoundedCornerShape(8.dp))
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )
    }
}

/**
 * Episode 4 (Night Shift Hospital): Interactive 4-Camera Security CCTV Monitor Overlay.
 * Shows live anomaly alerts across 1F Triage, 1F Morgue Corridor, 2F Surgical Ward, and North Stairwell.
 */
@Composable
fun CctvMonitorOverlay(
    hud: HudSnapshot,
    onPrevFeed: () -> Unit,
    onNextFeed: () -> Unit,
    onDismiss: () -> Unit
) {
    val cyan = Color(0xFF5CE1E6)
    val feedNames = hud.cctvFeedNames.ifEmpty {
        listOf("CAM 01 • 1F TRIAGE LOBBY", "CAM 02 • 1F MORGUE CORRIDOR", "CAM 03 • 2F SURGICAL WARD", "CAM 04 • NORTH STAIRWELL")
    }
    val curIdx = hud.cctvFeedIndex.coerceIn(0, feedNames.lastIndex)
    val hasAnomaly = curIdx == hud.cctvAnomalyFeedIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.86f))
            .displayCutoutPadding()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .testTag("cctv_monitor_overlay"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1114)),
            border = BorderStroke(1.8.dp, if (hasAnomaly) BrightScarlet else cyan.copy(alpha = 0.82f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ST. JUDE SECURITY CCTV",
                            style = MaterialTheme.typography.titleMedium,
                            color = cyan
                        )
                        Text(
                            text = "${feedNames[curIdx]} • ${hud.bodycamTimeString}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasAnomaly) BrightScarlet else SafeEmerald
                        )
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(48.dp).testTag("cctv_close_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MutedStone)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close CCTV", tint = BoneWhite, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("EXIT", style = MaterialTheme.typography.labelSmall, color = BoneWhite)
                    }
                }

                // Live Surveillance Feed Viewport with scanlines & shifting anomaly silhouette
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (hasAnomaly) Color(0xFF1B090C) else Color(0xFF081612))
                        .border(1.2.dp, if (hasAnomaly) BrightScarlet else SafeEmerald.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Perspective corridor wireframe walls
                        val w = size.width
                        val h = size.height
                        val insetX = w * 0.28f
                        val insetY = h * 0.24f
                        val lineCol = if (hasAnomaly) Color(0x66FF5566) else Color(0x555CE1E6)
                        drawRect(lineCol, Offset(insetX, insetY), Size(w - insetX * 2f, h - insetY * 2f), style = Stroke(2f))
                        drawLine(lineCol, Offset.Zero, Offset(insetX, insetY), 2f)
                        drawLine(lineCol, Offset(w, 0f), Offset(w - insetX, insetY), 2f)
                        drawLine(lineCol, Offset(0f, h), Offset(insetX, h - insetY), 2f)
                        drawLine(lineCol, Offset(w, h), Offset(w - insetX, h - insetY), 2f)

                        // Anomaly silhouette: shifted mannequin / Valak shadow in frame!
                        if (hasAnomaly) {
                            val shiftX = w * (0.45f + (curIdx % 2) * 0.14f)
                            drawOval(
                                color = Color(0xCC050507),
                                topLeft = Offset(shiftX - 24f, h * 0.26f),
                                size = Size(48f, h * 0.62f)
                            )
                            drawCircle(Color(0xFFEAE5DD), 14f, Offset(shiftX, h * 0.30f))
                            drawCircle(Color(0xFFFF2438), 3f, Offset(shiftX - 5f, h * 0.29f))
                            drawCircle(Color(0xFFFF2438), 3f, Offset(shiftX + 5f, h * 0.29f))
                        } else {
                            // Calm ward doorway silhouette
                            drawRect(Color(0x335CE1E6), Offset(w * 0.44f, insetY + 12f), Size(w * 0.12f, h - insetY * 2f - 12f))
                        }

                        // Horizontal CCTV scanlines
                        var sy = 0f
                        while (sy < h) {
                            drawLine(Color(0x28000000), Offset(0f, sy), Offset(w, sy), 1.5f)
                            sy += 6f
                        }
                    }

                    Text(
                        text = "REC ● ${if (hasAnomaly) "SIGNAL ANOMALY" else "NOMINAL"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasAnomaly) BrightScarlet else SafeEmerald,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(VoidBlack.copy(alpha = 0.72f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = if (hasAnomaly) hud.cctvAnomalyMessage else "NO ACTIVE ANOMALIES ON ${feedNames[curIdx]}. SWITCH FEEDS TO SCAN OTHER WINGS.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = if (hasAnomaly) BrightScarlet else AshGray
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPrevFeed,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("cctv_prev_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, cyan.copy(alpha = 0.7f))
                    ) {
                        Text("◀ PREV CAM", style = MaterialTheme.typography.labelLarge, color = cyan)
                    }
                    Button(
                        onClick = onNextFeed,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("cctv_next_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson, contentColor = BoneWhite)
                    ) {
                        Text("NEXT CAM ▶", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun ChapterBriefingOverlay(
    levelNumber: Int,
    episodeNumber: Int? = null,
    title: String,
    subtitle: String,
    locationBanner: String,
    mode: GameMode,
    killer: KillerType,
    allKillers: List<KillerType> = listOf(killer),
    objectiveItemName: String = "KEY",
    briefing: String,
    textureVersion: Int = 0,
    onStart: () -> Unit,
    onBack: () -> Unit
) {
    val cast = remember(killer, allKillers) {
        (listOf(killer) + allKillers).distinct()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.94f))
            .displayCutoutPadding()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CorridorCharcoal),
            border = BorderStroke(1.5.dp, BloodCrimson)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "$locationBanner • ${mode.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = FlickerAmber,
                    textAlign = TextAlign.Center
                )

                // Featured Horror Cast Intro (shows all killers stalking this episode!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KillerPortraitImage(
                        killer = killer,
                        contentDescription = killer.displayName,
                        contentScale = ContentScale.Crop,
                        textureVersion = textureVersion,
                        modifier = Modifier
                            .weight(if (cast.size > 1) 1.1f else 1f)
                            .height(148.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.5.dp, BloodCrimson, RoundedCornerShape(10.dp))
                    )
                    if (cast.size > 1) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "HUNTERS IN THIS EPISODE (${cast.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = BrightScarlet
                            )
                            cast.drop(1).take(3).forEach { k ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(VoidBlack.copy(alpha = 0.65f))
                                        .border(1.dp, MutedStone.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                        .padding(4.dp)
                                ) {
                                    KillerPortraitImage(
                                        killer = k,
                                        contentDescription = k.displayName,
                                        contentScale = ContentScale.Crop,
                                        textureVersion = textureVersion,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                    )
                                    Text(
                                        text = k.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = BoneWhite,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (cast.size > 4) {
                                Text(
                                    "+${cast.size - 4} MORE STALKERS INSIDE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = FlickerAmber
                                )
                            }
                        }
                    }
                }

                // Crystal-clear 3-Step Survival Mission Goal (USA Audience clarity!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        Triple("1. COLLECT", "${objectiveItemName}S", FlickerAmber),
                        Triple("2. SURVIVE", "TASER / HIDE", Color(0xFF5CE1E6)),
                        Triple("3. ESCAPE", "UNLOCK EXIT", SafeEmerald)
                    ).forEach { (step, desc, col) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(VoidBlack.copy(alpha = 0.72f))
                                .border(1.dp, col.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Text(step, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = col)
                            Text(desc, style = MaterialTheme.typography.labelLarge.copy(fontSize = 9.5.sp), color = BoneWhite, maxLines = 1)
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                    val stageTag = if (episodeNumber != null) "EPISODE $episodeNumber" else "CHAPTER $levelNumber"
                    Text("$stageTag • $subtitle", style = MaterialTheme.typography.labelSmall, color = AshGray)
                    Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp), color = BoneWhite)
                    Text(
                        "MAIN THREAT: ${killer.displayName} • DANGER ${killer.threatRating}/5",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                        color = BrightScarlet
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(briefing, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 17.sp), color = BoneWhite)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Survival Tip: ${killer.survivalTip}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                        color = SafeEmerald
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.weight(0.42f).height(48.dp).testTag("briefing_back_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MutedStone)
                    ) {
                        Text("MENU", color = BoneWhite)
                    }
                    Button(
                        onClick = onStart,
                        modifier = Modifier.weight(0.58f).height(48.dp).testTag("briefing_start_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("PLAY NOW", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun PauseOverlay(
    levelTitle: String,
    onResume: () -> Unit,
    onSettings: () -> Unit,
    onRetry: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.88f))
            .displayCutoutPadding()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().widthIn(max = 380.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CorridorCharcoal),
            border = BorderStroke(1.2.dp, MutedStone)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("PAUSED", style = MaterialTheme.typography.headlineMedium, color = BoneWhite)
                Text(levelTitle, style = MaterialTheme.typography.labelLarge, color = FlickerAmber, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_resume_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("RESUME", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onSettings,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_settings_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, FlickerAmber.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, tint = FlickerAmber)
                    Spacer(Modifier.width(8.dp))
                    Text("GRAPHICS, AUDIO & CONTROLS", color = FlickerAmber)
                }
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_retry_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MutedStone)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = BoneWhite)
                    Spacer(Modifier.width(6.dp))
                    Text("RESTART CHAPTER", color = BoneWhite)
                }
                OutlinedButton(
                    onClick = onExit,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_exit_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BloodCrimson.copy(alpha = 0.65f))
                ) {
                    Text("EXIT TO MAIN MENU", color = BrightScarlet)
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    killer: KillerType,
    mode: GameMode,
    itemsCollected: Int,
    itemsTotal: Int,
    elapsedSeconds: Int,
    survivalScore: Int,
    textureVersion: Int = 0,
    onRetry: () -> Unit,
    onMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepWine.copy(alpha = 0.92f))
            .displayCutoutPadding()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().widthIn(max = 400.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CorridorCharcoal),
            border = BorderStroke(1.5.dp, BrightScarlet)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KillerPortraitImage(
                    killer = killer,
                    contentDescription = killer.displayName,
                    contentScale = ContentScale.Crop,
                    textureVersion = textureVersion,
                    modifier = Modifier
                        .width(134.dp)
                        .height(166.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.5.dp, BrightScarlet, RoundedCornerShape(10.dp))
                )
                Text("YOU DID NOT SURVIVE", style = MaterialTheme.typography.headlineSmall, color = BrightScarlet, textAlign = TextAlign.Center)
                Text("CAUGHT BY ${killer.displayName}", style = MaterialTheme.typography.labelLarge, color = BoneWhite, textAlign = TextAlign.Center)
                Text(
                    if (mode == GameMode.SURVIVAL) "Survival Score: $survivalScore PTS • Survived ${formatTime(elapsedSeconds)}"
                    else "Objectives: $itemsCollected/$itemsTotal • Time: ${formatTime(elapsedSeconds)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AshGray,
                    textAlign = TextAlign.Center
                )
                Text(
                    killer.survivalTip,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = FlickerAmber,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("gameover_retry_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson)
                ) {
                    Text("TRY AGAIN", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onMenu,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gameover_menu_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("MAIN MENU", color = BoneWhite)
                }
            }
        }
    }
}

@Composable
fun LevelEscapedOverlay(
    levelNumber: Int,
    episodeNumber: Int? = null,
    nextEpisodeNumber: Int? = null,
    endingSummary: String = "",
    nextEpisodeTeaser: String = "",
    levelTitle: String,
    endingType: EscapeEndingType,
    elapsedSeconds: Int,
    docsCollected: Int,
    docsTotal: Int,
    closeCalls: Int,
    doorsSurvived: Int,
    hasNextLevel: Boolean,
    onNextLevel: () -> Unit,
    onRetry: () -> Unit,
    onMenu: () -> Unit
) {
    val isTruth = endingType == EscapeEndingType.SECRET_TRUTH_ENDING
    val isBoatEscape = endingType == EscapeEndingType.BOAT_ESCAPE
    val accentColor = when {
        isBoatEscape -> Color(0xFF5CE1E6)
        isTruth -> FlickerAmber
        else -> SafeEmerald
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.92f))
            .displayCutoutPadding()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CorridorCharcoal),
            border = BorderStroke(1.5.dp, accentColor)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isBoatEscape) {
                    CoastalBoatEscapeBanner()
                } else if (isTruth) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = FlickerAmber, modifier = Modifier.size(36.dp))
                }
                Text(
                    text = if (episodeNumber != null) "EPISODE $episodeNumber SURVIVED" else endingType.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = accentColor,
                    textAlign = TextAlign.Center
                )
                Text(levelTitle, style = MaterialTheme.typography.titleMedium, color = BoneWhite, textAlign = TextAlign.Center)
                Text(
                    text = endingSummary.ifBlank { endingType.subtitle },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AshGray,
                    textAlign = TextAlign.Center
                )
                val speedrunRank = when {
                    elapsedSeconds <= 120 -> "S"
                    elapsedSeconds <= 240 -> "A"
                    else -> "B"
                }
                val rankColor = when (speedrunRank) {
                    "S" -> SafeEmerald
                    "A" -> FlickerAmber
                    else -> AshGray
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(rankColor.copy(alpha = 0.16f))
                        .border(1.dp, rankColor.copy(alpha = 0.80f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "RANK $speedrunRank",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = rankColor
                    )
                    Text(
                        text = "• ${formatTime(elapsedSeconds)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = BoneWhite
                    )
                }
                Text(
                    "Clues: $docsCollected/$docsTotal • Door Sieges: $doorsSurvived • Close Calls: $closeCalls",
                    style = MaterialTheme.typography.labelSmall,
                    color = FlickerAmber,
                    textAlign = TextAlign.Center
                )
                if (nextEpisodeTeaser.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(VoidBlack.copy(alpha = 0.68f))
                            .border(1.dp, FlickerAmber.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = nextEpisodeTeaser,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp, fontStyle = FontStyle.Italic),
                            color = BoneWhite,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (hasNextLevel) {
                    val nextLabel = when {
                        nextEpisodeNumber != null -> "CONTINUE TO EPISODE $nextEpisodeNumber"
                        levelNumber == 9 -> "CONTINUE TO LVL 2 • LIGHTHOUSE"
                        levelNumber == 10 -> "CONTINUE TO LVL 3 • FINAL GAUNTLET"
                        levelNumber == 13 -> "CONTINUE TO EP. 2 • FROSTBITE MOTEL"
                        levelNumber == 14 -> "CONTINUE TO EP. 3 • BLACKWOOD RAINSTORM"
                        levelNumber == 15 -> "CONTINUE TO EP. 4 • NIGHT SHIFT HOSPITAL"
                        levelNumber == 16 -> "CONTINUE TO EP. 5 • USA CROSSOVER"
                        else -> "NEXT CHAPTER (CH. ${levelNumber + 1})"
                    }
                    Button(
                        onClick = onNextLevel,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("escaped_next_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = VoidBlack)
                    ) {
                        Text(nextLabel, style = MaterialTheme.typography.labelLarge)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onRetry, modifier = Modifier.weight(1f).height(48.dp).testTag("escaped_retry_button"), shape = RoundedCornerShape(8.dp)) {
                        Text("REPLAY", color = BoneWhite)
                    }
                    OutlinedButton(onClick = onMenu, modifier = Modifier.weight(1f).height(48.dp).testTag("escaped_menu_button"), shape = RoundedCornerShape(8.dp)) {
                        Text("MENU", color = BoneWhite)
                    }
                }
            }
        }
    }
}

@Composable
private fun CoastalBoatEscapeBanner() {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(136.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, Color(0xFF5CE1E6).copy(alpha = 0.7f), RoundedCornerShape(10.dp))
    ) {
        val horizonY = size.height * 0.56f
        // Deep coastal night sky
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF040914), Color(0xFF0C1E33), Color(0xFF143146))
            ),
            size = Size(size.width, horizonY)
        )
        // Sweeping volumetric lighthouse cone from left cliff
        val beamPath = Path().apply {
            moveTo(size.width * 0.14f, horizonY - 26f)
            lineTo(size.width * 0.85f, size.height * 0.08f)
            lineTo(size.width * 0.96f, size.height * 0.28f)
            close()
        }
        drawPath(
            path = beamPath,
            brush = Brush.horizontalGradient(
                listOf(Color(0x669CF7FF), Color(0x145CE1E6), Color.Transparent)
            )
        )
        // Lighthouse silhouette on left shore
        drawRect(Color(0xFF1B242E), Offset(size.width * 0.10f, horizonY - 36f), Size(14f, 36f))
        drawCircle(Color(0xFFE0FFFF), 4.5f, Offset(size.width * 0.10f + 7f, horizonY - 34f))

        // Distant glowing American coastal city skyline across the bay
        val skylineX = size.width * 0.44f
        val towerHeights = listOf(18f, 30f, 22f, 40f, 28f, 35f, 20f, 32f, 24f)
        towerHeights.forEachIndexed { idx, h ->
            val bx = skylineX + idx * 18f
            drawRect(Color(0xFF0D1420), Offset(bx, horizonY - h), Size(14f, h))
            // Warm glowing skyline windows
            for (wy in 4 until h.toInt() - 3 step 7) {
                drawRect(Color(0xFFFFD57A), Offset(bx + 3f, horizonY - wy), Size(3f, 2.5f))
                drawRect(Color(0xFFFFB74D), Offset(bx + 8f, horizonY - wy), Size(3f, 2.5f))
            }
        }

        // Dark ocean water + golden skyline shimmer
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF081B29), Color(0xFF040D15))
            ),
            topLeft = Offset(0f, horizonY),
            size = Size(size.width, size.height - horizonY)
        )
        for (i in 0 until 9) {
            val rx = skylineX + i * 18f
            drawRect(
                Color(0x44FFD57A),
                Offset(rx, horizonY + 5f + (i % 3) * 5f),
                Size(11f, 2.5f)
            )
        }

        // Rescue Speedboat silhouette + foaming white ocean wake
        val wakePath = Path().apply {
            moveTo(size.width * 0.16f, size.height * 0.88f)
            lineTo(size.width * 0.56f, size.height * 0.74f)
            lineTo(size.width * 0.60f, size.height * 0.82f)
            lineTo(size.width * 0.24f, size.height * 0.96f)
            close()
        }
        drawPath(wakePath, Color(0x66A8F4FF))

        val hullPath = Path().apply {
            moveTo(size.width * 0.52f, size.height * 0.75f)
            lineTo(size.width * 0.74f, size.height * 0.69f)
            lineTo(size.width * 0.70f, size.height * 0.80f)
            lineTo(size.width * 0.50f, size.height * 0.80f)
            close()
        }
        drawPath(hullPath, Color(0xFFEAF2F8))
        drawRect(Color(0xFFFF5252), Offset(size.width * 0.54f, size.height * 0.75f), Size(34f, 4f))
        drawRect(Color(0xFF1F2B38), Offset(size.width * 0.56f, size.height * 0.67f), Size(20f, 8f))
    }
}

/**
 * AAA Minimalist Slow-Mo Radial/Grid Equipment Wheel (WEAPONS | ITEMS).
 * Tap any slot to equip Flashlight, Stun Flare Revolver, Binoculars, Medkit, or Noise Decoy Bottle.
 */
@Composable
fun EquipmentWheelOverlay(
    hud: HudSnapshot,
    onSelectTool: (EquippedTool) -> Unit,
    onDismiss: () -> Unit
) {
    val cyan = Color(0xFF5CE1E6)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.74f))
            .clickable { onDismiss() }
            .displayCutoutPadding()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .clickable(enabled = false) {}
                .testTag("equipment_wheel_overlay"),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = CorridorCharcoal.copy(alpha = 0.96f)),
            border = BorderStroke(1.5.dp, cyan.copy(alpha = 0.82f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "WEAPONS  |  ITEMS",
                            style = MaterialTheme.typography.titleMedium,
                            color = cyan,
                            letterSpacing = 1.6.sp
                        )
                        Text(
                            text = "SLOW-MO ACTIVE • TAP GEAR TO EQUIP",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = AshGray
                        )
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(48.dp).testTag("close_equipment_wheel_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MutedStone)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = BoneWhite, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CLOSE", style = MaterialTheme.typography.labelSmall, color = BoneWhite)
                    }
                }

                HorizontalDivider(color = MutedStone.copy(alpha = 0.35f))

                EquippedTool.entries.forEach { tool ->
                    val selected = hud.equippedTool == tool
                    val icon = when (tool) {
                        EquippedTool.FLASHLIGHT -> Icons.Filled.FlashlightOn
                        EquippedTool.FLARE_REVOLVER -> Icons.Filled.LocalFireDepartment
                        EquippedTool.BINOCULARS -> Icons.Filled.Search
                        EquippedTool.MEDKIT -> Icons.Filled.MedicalServices
                        EquippedTool.DECOY_BOTTLE -> Icons.Filled.WineBar
                        EquippedTool.TASER -> Icons.Filled.Bolt
                        EquippedTool.SHOTGUN_SALT -> Icons.Filled.GpsFixed
                    }
                    val countBadge = when (tool) {
                        EquippedTool.FLASHLIGHT -> "${(hud.battery * 100).toInt()}% BAT"
                        EquippedTool.FLARE_REVOLVER -> "${hud.flareAmmo} RDS"
                        EquippedTool.BINOCULARS -> "2.5x ZOOM"
                        EquippedTool.MEDKIT -> "x${hud.medkitsHeld}"
                        EquippedTool.DECOY_BOTTLE -> "x${hud.decoyBottles}"
                        EquippedTool.TASER -> "${hud.taserCharges} CHG"
                        EquippedTool.SHOTGUN_SALT -> "${hud.shotgunAmmo} SHL"
                    }
                    val accent = if (tool.isWeapon) FlickerAmber else cyan
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) accent.copy(alpha = 0.22f)
                                else RustSurface.copy(alpha = 0.85f)
                            )
                            .border(
                                width = if (selected) 1.6.dp else 1.dp,
                                color = if (selected) accent else MutedStone.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectTool(tool) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("tool_${tool.name.lowercase()}")
                    ) {
                        Icon(icon, contentDescription = tool.displayName, tint = accent, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tool.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                    color = BoneWhite
                                )
                                Text(
                                    text = countBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                            Text(
                                text = tool.description,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp, lineHeight = 14.sp),
                                color = AshGray
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 2.5x Tactical Binoculars Dual-Lens Optical Scope with live distant killer scanner readout.
 */
@Composable
fun BinocularsScopeOverlay(hud: HudSnapshot) {
    val cyan = Color(0xFF5CE1E6)
    Box(modifier = Modifier.fillMaxSize().testTag("binoculars_scope_overlay")) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.44f
            val leftCenter = Offset(size.width * 0.34f, size.height * 0.46f)
            val rightCenter = Offset(size.width * 0.66f, size.height * 0.46f)

            // Dark peripheral binocular housing mask
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Transparent, VoidBlack.copy(alpha = 0.94f)),
                    center = Offset(size.width * 0.5f, size.height * 0.46f),
                    radius = r * 1.48f
                )
            )
            // Dual optical lens rings
            drawCircle(cyan.copy(alpha = 0.45f), r, leftCenter, style = Stroke(width = 3.dp.toPx()))
            drawCircle(cyan.copy(alpha = 0.45f), r, rightCenter, style = Stroke(width = 3.dp.toPx()))

            // Precision tactical crosshair & rangefinder ticks
            val cx = size.width * 0.5f
            val cy = size.height * 0.46f
            val crossLen = 44.dp.toPx()
            drawLine(cyan.copy(alpha = 0.72f), Offset(cx - crossLen, cy), Offset(cx - 10.dp.toPx(), cy), 1.5.dp.toPx())
            drawLine(cyan.copy(alpha = 0.72f), Offset(cx + 10.dp.toPx(), cy), Offset(cx + crossLen, cy), 1.5.dp.toPx())
            drawLine(cyan.copy(alpha = 0.72f), Offset(cx, cy - crossLen), Offset(cx, cy - 10.dp.toPx()), 1.5.dp.toPx())
            drawLine(cyan.copy(alpha = 0.72f), Offset(cx, cy + 10.dp.toPx()), Offset(cx, cy + crossLen), 1.5.dp.toPx())
            for (t in -3..3) {
                if (t == 0) continue
                val tx = cx + t * 14.dp.toPx()
                drawLine(cyan.copy(alpha = 0.50f), Offset(tx, cy - 5.dp.toPx()), Offset(tx, cy + 5.dp.toPx()), 1.dp.toPx())
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .displayCutoutPadding()
                .statusBarsPadding()
                .padding(top = 136.dp)
        ) {
            Text(
                text = "OPTICAL ZOOM 2.5x • COASTAL RANGEFINDER",
                style = MaterialTheme.typography.labelSmall,
                color = cyan,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(VoidBlack.copy(alpha = 0.80f))
                    .border(1.dp, cyan.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
            hud.binocularsTargetInfo?.let { target ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "TARGET LOCKED: $target",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
                    color = BrightScarlet,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(DeepWine.copy(alpha = 0.90f))
                        .border(1.dp, BrightScarlet, RoundedCornerShape(6.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

