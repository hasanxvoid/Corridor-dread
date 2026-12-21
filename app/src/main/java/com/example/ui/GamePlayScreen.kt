package com.example.ui

import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionOff
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WineBar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.mutableStateOf
import com.example.data.CameraMode
import com.example.data.Difficulty
import com.example.data.EquippedTool
import com.example.data.GameMode
import com.example.data.GameSettings
import com.example.data.HideSpotType
import com.example.data.HudSnapshot
import com.example.data.InteractionPromptType
import com.example.data.LevelCatalog
import com.example.data.ScreenOrientationMode
import com.example.engine.GameSimulation
import com.example.engine.HorrorGLRenderer
import com.example.ui.theme.AshGray
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrightScarlet
import com.example.ui.theme.DeepWine
import com.example.ui.theme.FlickerAmber
import com.example.ui.theme.MutedStone
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * 9:16 Vertical Portrait Blackwood, Ohio Survival Horror Gameplay Screen & HUD.
 * - True multi-touch: simultaneous left-thumb movement joystick + right-thumb 360° camera look + sprint
 * - Proper GLSurfaceView Android Lifecycle observer (prevents EGL crashes & background GPU drain)
 * - Safe cutout, status bar & navigation bar insets across all modern Android aspect ratios
 * - Ergonomic two-thumb portrait controls with >=48dp touch targets and zero overlap
 */
@Composable
fun GamePlayScreen(
    state: AppUiState,
    simulation: GameSimulation,
    onBeginAfterBriefing: () -> Unit,
    onDismissTutorial: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onUpdateSettings: (GameSettings) -> Unit,
    onRetry: () -> Unit,
    onNextLevel: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val hud = state.hud
    val level = remember(state.activeLevelNumber) { LevelCatalog.getLevel(state.activeLevelNumber) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val btnScale = state.settings.controlScale.coerceIn(0.85f, 1.15f)
    var quickDrawerOpen by remember { mutableStateOf(false) }

    BackHandler {
        when {
            state.inGameSettingsOpen -> onCloseSettings()
            hud.cctvOpen -> simulation.toggleCctv(false)
            hud.equipmentWheelOpen -> simulation.toggleEquipmentWheel()
            state.showTutorialOverlay -> onDismissTutorial()
            hud.activeDocument != null -> simulation.dismissDocumentModal()
            hud.died || hud.escaped -> onExitToMenu()
            state.showBriefingOverlay -> onExitToMenu()
            state.isPaused -> onResume()
            else -> onPause()
        }
    }

    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            preserveEGLContextOnPause = true
            setRenderer(HorrorGLRenderer(context, simulation))
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    // Properly synchronize GLSurfaceView with Activity ON_PAUSE / ON_RESUME lifecycle events
    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        glView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.onPause()
        }
    }

    val controlsBlocked = state.isPaused || state.showBriefingOverlay || state.showTutorialOverlay ||
        state.inGameSettingsOpen || hud.equipmentWheelOpen || hud.cctvOpen || hud.died || hud.escaped || hud.activeDocument != null

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
        val isLandscape = maxWidth > maxHeight
        val toggleOrientation: () -> Unit = {
            val next = if (isLandscape) ScreenOrientationMode.PORTRAIT else ScreenOrientationMode.LANDSCAPE
            onUpdateSettings(state.settings.copy(screenOrientation = next))
        }

        // 1. Live Hardware-Accelerated 3D OpenGL ES 2.0 Blackwood Viewport (supports both Portrait & Landscape!)
        AndroidView(factory = { glView }, modifier = Modifier.fillMaxSize())

        // 2. Multi-Touch 360° Free-Look Layer (tracks its own pointer independently of joystick/buttons)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(controlsBlocked, isLandscape) {
                    if (controlsBlocked) return@pointerInput
                    awaitPointerEventScope {
                        var lookPointerId: PointerId? = null
                        while (true) {
                            val event = awaitPointerEvent()
                            for (change in event.changes) {
                                if (lookPointerId == null && change.changedToDownIgnoreConsumed() && !change.isConsumed) {
                                    val pos = change.position
                                    val inJoystickBox = if (isLandscape) {
                                        pos.x < size.width * 0.30f && pos.y > size.height * 0.40f
                                    } else {
                                        pos.x < size.width * 0.46f && pos.y > size.height * 0.64f
                                    }
                                    if (!inJoystickBox) {
                                        lookPointerId = change.id
                                    }
                                }
                                if (change.id == lookPointerId) {
                                    if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                                        lookPointerId = null
                                    } else if (!change.isConsumed) {
                                        val delta = change.positionChange()
                                        if (delta.x != 0f || delta.y != 0f) {
                                            change.consume()
                                            simulation.addLookDelta(delta.x, delta.y)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
        )

        // 3. First-Person Animated Journalist Hand & Flashlight Overlay
        FirstPersonHandsOverlay(
            hud = hud,
            gender = state.settings.protagonistGender,
            outfit = state.settings.protagonistOutfit
        )

        // 4. Bodycam Horror Viewfinder (REC Clock, Film Grain, Chromatic Aberration & EMF Glitch!)
        if (state.settings.vhsCameraOverlay && !hud.isHiding) {
            BodycamHorrorOverlay(hud = hud, isLandscape = isLandscape)
        }

        // 5. Hiding Overlays (Steel Locker slats vs. Under-Table wooden edge!)
        if (hud.isHiding) {
            if (hud.hideSpotType == HideSpotType.UNDER_TABLE) {
                UnderTableHidingOverlay()
            } else {
                LockerPeepholeOverlay()
            }
        }

        // 6. Blood-Red Proximity Vignette + Directional Killer Threat Arc + Teal Mist + Hurt/Strobe/Flare Flashes
        HorrorAtmosphericOverlays(hud = hud)

        // 6b. 2.5x Binoculars Dual-Lens Optical Scope Overlay
        if (hud.binocularsActive && !hud.isHiding && !hud.died && !hud.escaped) {
            BinocularsScopeOverlay(hud = hud)
        }

        // 6c. Floating Waypoint Pin (tucked cleanly under top-left HUD in landscape so center stays clear!)
        if (!controlsBlocked && !hud.isHiding && hud.waypointLabel.isNotBlank() && hud.waypointDistanceMeters > 0) {
            FloatingWaypointPin(
                hud = hud,
                isLandscape = isLandscape,
                hasVhsStamp = state.settings.vhsCameraOverlay
            )
        }

        // 7. Center Subtle Reticle (upgrades to crimson crosshair + X hit-marker in Shooter Mode!)
        if (!controlsBlocked && !hud.isHiding && !hud.binocularsActive) {
            val isInteractable = hud.interactionPrompt != InteractionPromptType.NONE
            if (hud.shooterMode) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.align(Alignment.Center).size(30.dp)
                ) {
                    // Horizontal crosshair bar
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.dp)
                            .background(if (isInteractable) Color(0xFF5CE1E6) else BrightScarlet.copy(alpha = 0.85f))
                    )
                    // Vertical crosshair bar
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(18.dp)
                            .background(if (isInteractable) Color(0xFF5CE1E6) else BrightScarlet.copy(alpha = 0.85f))
                    )
                    // Center dot
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(BoneWhite)
                    )
                    // Crisp hit-marker X flash
                    if (hud.hitMarkerAlpha > 0.02f) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            val c = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                            val col = Color.White.copy(alpha = hud.hitMarkerAlpha.coerceIn(0f, 1f))
                            val d1 = size.minDimension * 0.18f
                            val d2 = size.minDimension * 0.42f
                            drawLine(col, androidx.compose.ui.geometry.Offset(c.x - d2, c.y - d2), androidx.compose.ui.geometry.Offset(c.x - d1, c.y - d1), strokeWidth = 3.5f)
                            drawLine(col, androidx.compose.ui.geometry.Offset(c.x + d1, c.y - d1), androidx.compose.ui.geometry.Offset(c.x + d2, c.y - d2), strokeWidth = 3.5f)
                            drawLine(col, androidx.compose.ui.geometry.Offset(c.x - d2, c.y + d2), androidx.compose.ui.geometry.Offset(c.x - d1, c.y + d1), strokeWidth = 3.5f)
                            drawLine(col, androidx.compose.ui.geometry.Offset(c.x + d1, c.y + d1), androidx.compose.ui.geometry.Offset(c.x + d2, c.y + d2), strokeWidth = 3.5f)
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(if (isInteractable) 11.dp else 7.dp)
                        .clip(if (isInteractable) RoundedCornerShape(2.dp) else CircleShape)
                        .background(if (isInteractable) Color.Transparent else BoneWhite.copy(alpha = 0.70f))
                        .border(
                            width = if (isInteractable) 1.6.dp else 0.dp,
                            color = if (isInteractable) Color(0xFF5CE1E6) else Color.Transparent,
                            shape = RoundedCornerShape(2.dp)
                        )
                )
            }
        }

        // 8. Survival Horror HUD (hidden cleanly in Creator Mode for YouTube Shorts / Reels / TikTok recording!)
        if (!state.showBriefingOverlay && !hud.died && !hud.escaped && hud.activeDocument == null && !state.inGameSettingsOpen) {
            if (state.settings.creatorMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .displayCutoutPadding()
                        .statusBarsPadding()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 8.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(VoidBlack.copy(alpha = 0.45f))
                            .border(0.8.dp, BoneWhite.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .clickable { onUpdateSettings(state.settings.copy(creatorMode = false)) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("exit_creator_mode_button")
                    ) {
                        Text(
                            text = "EXIT REC",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = BoneWhite.copy(alpha = 0.80f)
                        )
                    }
                }
            } else {
            // TOP HUD ZONE (Status bar + cutout safe)
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .displayCutoutPadding()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val showSubtitles = state.settings.showSubtitles
                val toggleSubtitles: () -> Unit = {
                    onUpdateSettings(state.settings.copy(showSubtitles = !showSubtitles))
                }
                TopPortraitHudBar(
                    hud = hud,
                    showMinimap = state.settings.showMinimapHint,
                    showSubtitles = showSubtitles,
                    levelGrid = if (hud.activeFloorGrid.isNotEmpty()) hud.activeFloorGrid else level.gridRows,
                    isLandscape = isLandscape,
                    onToggleSubtitles = toggleSubtitles,
                    onToggleOrientation = toggleOrientation,
                    onPause = onPause
                )

                // Compact Horror Shooter Status Pill (KILLS X/Y + nearest killer HP bar)
                if (hud.shooterMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(VoidBlack.copy(alpha = 0.80f))
                            .border(1.dp, BrightScarlet.copy(alpha = 0.80f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("shooter_kills_badge")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GpsFixed,
                            contentDescription = "Shooter mode",
                            tint = BrightScarlet,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "KILLS ${hud.killsCount}/${hud.killsTarget}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = BoneWhite
                        )
                        if (hud.activeKillerHpRatio > 0f) {
                            LinearProgressIndicator(
                                progress = { hud.activeKillerHpRatio.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = BrightScarlet,
                                trackColor = MutedStone.copy(alpha = 0.35f)
                            )
                        }
                    }
                }

                // Portrait keeps Room banner + alert below top bar; Landscape already embeds them inline at top-center!
                if (!isLandscape) {
                    RoomCompassBanner(hud = hud)

                    AnimatedVisibility(
                        visible = hud.doorSiegeActive && hud.doorSiegeWarning != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(DeepWine.copy(alpha = 0.94f))
                                .border(1.5.dp, BrightScarlet, RoundedCornerShape(6.dp))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = FlickerAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = hud.doorSiegeWarning ?: "",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                color = BoneWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showSubtitles && hud.statusBanner != null && !hud.doorSiegeActive,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        hud.statusBanner?.let { banner ->
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                color = if (hud.isBeingChased) BrightScarlet else FlickerAmber,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(VoidBlack.copy(alpha = 0.80f))
                                    .border(1.dp, BloodCrimson.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // BOTTOM PORTRAIT CONTROL DECK + SUBTITLES + CONTEXTUAL DOOR & INTERACT BAR
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Subtitles tucked cleanly near bottom edge — can be toggled OFF anytime via CC button or Settings!
                AnimatedVisibility(
                    visible = state.settings.showSubtitles && hud.killerSubtitleText != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    if (hud.killerSubtitleText != null) {
                        val speakerUpper = hud.killerSubtitleSpeaker?.uppercase() ?: ""
                        val speakerColor = when {
                            speakerUpper.contains("SURVIVOR") -> Color(0xFF5CE1E6)
                            speakerUpper.contains("UNKNOWN") || speakerUpper.contains("BEACON") || speakerUpper.contains("COAST") -> FlickerAmber
                            speakerUpper.contains("VEILED") || speakerUpper.contains("CINDER") || speakerUpper.contains("VALAK") || speakerUpper.contains("FREDDY") -> Color(0xFFC084FC)
                            else -> BrightScarlet
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .widthIn(max = if (isLandscape) 340.dp else 330.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(VoidBlack.copy(alpha = 0.82f))
                                .border(1.dp, speakerColor.copy(alpha = 0.70f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            hud.killerSubtitleSpeaker?.let { speaker ->
                                Text(
                                    text = "$speaker:",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = speakerColor,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = hud.killerSubtitleText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp, fontStyle = FontStyle.Italic),
                                color = BoneWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Contextual Door Security Bar (LOCK & BARRICADE with Plank Counter & Cooldown)
                if (hud.nearbyDoorExists && !hud.nearbyDoorOpen && !hud.nearbyDoorBroken && !hud.isHiding) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DOOR ${hud.nearbyDoorDurability}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hud.nearbyDoorDurability < 50) BrightScarlet else FlickerAmber,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(VoidBlack.copy(alpha = 0.82f))
                                .border(1.dp, MutedStone.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Button(
                            onClick = { simulation.triggerDoorLockToggle() },
                            modifier = Modifier.height(48.dp).testTag("door_lock_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (hud.nearbyDoorLocked) SafeEmerald else FlickerAmber,
                                contentColor = VoidBlack
                            )
                        ) {
                            Icon(
                                if (hud.nearbyDoorLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (hud.nearbyDoorLocked) "LOCKED" else "LOCK", style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.width(6.dp))
                        val barricadeReady = hud.barricadePlanks > 0 && hud.barricadeCooldown <= 0.05f && !hud.nearbyDoorBarricaded
                        val barricadeLabel = when {
                            hud.nearbyDoorBarricaded -> "REINFORCED"
                            hud.barricadeCooldown > 0.1f -> "WAIT ${hud.barricadeCooldown.toInt() + 1}s"
                            else -> "PLANK x${hud.barricadePlanks}"
                        }
                        Button(
                            onClick = { simulation.triggerDoorBarricade() },
                            modifier = Modifier.height(48.dp).testTag("door_barricade_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    hud.nearbyDoorBarricaded -> SafeEmerald
                                    barricadeReady -> BloodCrimson
                                    else -> MutedStone.copy(alpha = 0.55f)
                                },
                                contentColor = if (hud.nearbyDoorBarricaded) VoidBlack else BoneWhite
                            )
                        ) {
                            Icon(Icons.Filled.Construction, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(barricadeLabel, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // IT-Style Storm Drain Slow Paper Boat Pull Mini-Game (Hold when calm, LET GO on Red Eyes!)
                if (hud.drainBoatActive && !hud.isHiding) {
                    StormDrainPullPanel(
                        progress = hud.drainBoatProgress,
                        dangerEyesRed = hud.drainBoatDangerEyesRed,
                        onPullHeldChanged = { held -> simulation.drainPullHeld = held }
                    )
                }

                // Primary Context Action Button
                if (hud.interactionPrompt != InteractionPromptType.NONE) {
                    val accent = when (hud.interactionPrompt) {
                        InteractionPromptType.UNLOCK_EXIT, InteractionPromptType.PICKUP_MEDKIT -> SafeEmerald
                        InteractionPromptType.EXIT_LOCKED -> BrightScarlet
                        InteractionPromptType.PICKUP_ITEM, InteractionPromptType.PICKUP_DOCUMENT, InteractionPromptType.FLIP_BREAKER -> FlickerAmber
                        InteractionPromptType.PICKUP_BATTERY, InteractionPromptType.USE_CCTV -> Color(0xFF5CE1E6)
                        else -> BoneWhite
                    }
                    val icon = when (hud.interactionPrompt) {
                        InteractionPromptType.PICKUP_ITEM -> Icons.Filled.Key
                        InteractionPromptType.PICKUP_DOCUMENT -> Icons.Filled.Description
                        InteractionPromptType.PICKUP_MEDKIT -> Icons.Filled.MedicalServices
                        InteractionPromptType.PICKUP_BATTERY -> Icons.Filled.BatteryChargingFull
                        InteractionPromptType.ENTER_LOCKER, InteractionPromptType.HIDE_UNDER_TABLE -> Icons.Filled.VisibilityOff
                        InteractionPromptType.LEAVE_LOCKER, InteractionPromptType.LEAVE_TABLE -> Icons.Filled.MeetingRoom
                        InteractionPromptType.FLIP_BREAKER -> Icons.Filled.Power
                        InteractionPromptType.USE_CCTV -> Icons.Filled.Videocam
                        else -> Icons.Filled.DoorFront
                    }
                    Button(
                        onClick = { simulation.triggerContextAction() },
                        modifier = Modifier.height(48.dp).testTag("context_action_button"),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = VoidBlack)
                    ) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(hud.promptLabel, style = MaterialTheme.typography.labelLarge)
                    }
                }

                // TWO-THUMB ERGONOMIC CONTROL DECK (adapts to Free Fire Horizontal vs Vertical Portrait!)
                val toolIcon = when (hud.equippedTool) {
                    EquippedTool.FLASHLIGHT -> Icons.Filled.FlashlightOn
                    EquippedTool.FLARE_REVOLVER -> Icons.Filled.LocalFireDepartment
                    EquippedTool.BINOCULARS -> Icons.Filled.Search
                    EquippedTool.MEDKIT -> Icons.Filled.MedicalServices
                    EquippedTool.DECOY_BOTTLE -> Icons.Filled.WineBar
                    EquippedTool.TASER -> Icons.Filled.Bolt
                    EquippedTool.SHOTGUN_SALT -> Icons.Filled.GpsFixed
                }
                val toolCount = when (hud.equippedTool) {
                    EquippedTool.FLARE_REVOLVER -> hud.flareAmmo
                    EquippedTool.MEDKIT -> hud.medkitsHeld
                    EquippedTool.DECOY_BOTTLE -> hud.decoyBottles
                    EquippedTool.TASER -> hud.taserCharges
                    EquippedTool.SHOTGUN_SALT -> hud.shotgunAmmo
                    else -> 1
                }
                val toolLabel = when (hud.equippedTool) {
                    EquippedTool.FLARE_REVOLVER -> "FLARE"
                    EquippedTool.BINOCULARS -> if (hud.binocularsActive) "EXIT 2.5x" else "SCOPE"
                    EquippedTool.DECOY_BOTTLE -> "BOTTLE"
                    EquippedTool.MEDKIT -> "MEDKIT"
                    EquippedTool.FLASHLIGHT -> "LIGHT"
                    EquippedTool.TASER -> "TASER"
                    EquippedTool.SHOTGUN_SALT -> "FIRE"
                }

                if (isLandscape) {
                    // FREE FIRE–STYLE HORIZONTAL LAYOUT: joystick left-bottom, big FIRE/USE trigger + utility ring right-bottom
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .displayCutoutPadding()
                            .padding(bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // LEFT THUMB ZONE (Horizontal)
                        if (!hud.isHiding) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VirtualJoystick(
                                    sizeDp = (108 * btnScale).toInt().coerceIn(96, 122),
                                    onMove = { fwd, right ->
                                        simulation.moveForwardInput = fwd
                                        simulation.moveRightInput = right
                                    }
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        HoldPeekButton(
                                            label = "◀ PEEK",
                                            active = hud.peekAmount < -0.15f,
                                            onHeldChanged = { held ->
                                                simulation.peekInput = if (held) -1f else if (simulation.peekInput < 0f) 0f else simulation.peekInput
                                            },
                                            tag = "peek_left_button"
                                        )
                                        HoldPeekButton(
                                            label = "PEEK ▶",
                                            active = hud.peekAmount > 0.15f,
                                            onHeldChanged = { held ->
                                                simulation.peekInput = if (held) 1f else if (simulation.peekInput > 0f) 0f else simulation.peekInput
                                            },
                                            tag = "peek_right_button"
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TactileCircleButton(
                                            icon = Icons.Filled.RotateLeft,
                                            label = "180°",
                                            active = true,
                                            accentColor = FlickerAmber,
                                            sizeDp = 48,
                                            onClick = { simulation.triggerQuickTurn180() },
                                            tag = "quick_turn_button"
                                        )
                                        TactileCircleButton(
                                            icon = Icons.Filled.AccessibilityNew,
                                            label = if (hud.isCrouching) "LOW" else "CROUCH",
                                            active = hud.isCrouching,
                                            accentColor = SafeEmerald,
                                            sizeDp = 48,
                                            onClick = { simulation.toggleCrouch() },
                                            tag = "crouch_button"
                                        )
                                        TactileCircleButton(
                                            icon = Icons.Filled.ArrowUpward,
                                            label = "JUMP",
                                            active = hud.isJumping,
                                            accentColor = BoneWhite,
                                            sizeDp = 48,
                                            onClick = { simulation.triggerJump() },
                                            tag = "jump_button"
                                        )
                                    }
                                }
                            }
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.widthIn(max = 220.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(VoidBlack.copy(alpha = 0.84f))
                                        .border(1.dp, if (hud.holdingBreath) SafeEmerald else FlickerAmber.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        if (hud.hideSpotType == HideSpotType.UNDER_TABLE) "UNDER TABLE" else "IN LOCKER",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = FlickerAmber
                                    )
                                    LinearProgressIndicator(
                                        progress = { hud.breathLevel },
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                                        color = if (hud.breathLevel < 0.25f) BrightScarlet else Color(0xFF60E0FF),
                                        trackColor = MutedStone.copy(alpha = 0.3f)
                                    )
                                }
                                HoldBreathButton(
                                    holding = hud.holdingBreath,
                                    breathLevel = hud.breathLevel,
                                    onHeldChanged = { held -> simulation.holdBreathHeld = held }
                                )
                            }
                        }

                        // RIGHT THUMB ZONE (Horizontal Free Fire Cluster)
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (quickDrawerOpen) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TactileCircleButton(
                                            icon = Icons.Filled.Videocam,
                                            label = hud.cameraMode.shortLabel,
                                            active = hud.cameraMode == CameraMode.THIRD_PERSON,
                                            accentColor = Color(0xFF5CE1E6),
                                            sizeDp = 48,
                                            onClick = { simulation.toggleCameraMode() },
                                            tag = "camera_toggle_button"
                                        )
                                        TactileCircleButton(
                                            icon = Icons.Filled.GridView,
                                            label = "WHEEL",
                                            active = hud.equipmentWheelOpen,
                                            accentColor = Color(0xFF5CE1E6),
                                            sizeDp = 48,
                                            onClick = { simulation.toggleEquipmentWheel() },
                                            tag = "equipment_wheel_button"
                                        )
                                        TactileCircleButton(
                                            icon = Icons.Filled.NightlightRound,
                                            label = "NV",
                                            active = hud.nightVisionOn,
                                            accentColor = SafeEmerald,
                                            sizeDp = 48,
                                            onClick = { simulation.toggleNightVision() },
                                            tag = "night_vision_button"
                                        )
                                        if (!hud.oneHitJumpscareActive && hud.medkitsHeld > 0) {
                                            InventorySlotButton(
                                                icon = Icons.Filled.MedicalServices,
                                                label = "HEAL",
                                                count = hud.medkitsHeld,
                                                accentColor = SafeEmerald,
                                                enabled = hud.health < hud.maxHealth,
                                                onClick = { simulation.useMedkit() },
                                                tag = "use_medkit_button"
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TactileCircleButton(
                                        icon = Icons.Filled.GridView,
                                        label = if (quickDrawerOpen) "HIDE" else "TOOLS",
                                        active = quickDrawerOpen,
                                        accentColor = Color(0xFF5CE1E6),
                                        sizeDp = 48,
                                        onClick = { quickDrawerOpen = !quickDrawerOpen },
                                        tag = "quick_drawer_button"
                                    )
                                    InventorySlotButton(
                                        icon = Icons.Filled.LocalFireDepartment,
                                        label = "DECOY",
                                        count = hud.flaresHeld,
                                        accentColor = FlickerAmber,
                                        enabled = hud.flaresHeld > 0 && !hud.isHiding,
                                        onClick = { simulation.throwDecoyFlare() },
                                        tag = "throw_flare_button"
                                    )
                                    val strobeReady = hud.strobeCooldown <= 0.05f && !hud.isHiding
                                    val strobeUrgent = strobeReady && hud.nearestKillerDistance < 10.0f
                                    TactileCircleButton(
                                        icon = Icons.Filled.Bolt,
                                        label = if (hud.strobeCooldown > 0.1f) "${hud.strobeCooldown.toInt() + 1}s" else "STROBE",
                                        active = strobeReady,
                                        accentColor = if (strobeUrgent) BrightScarlet else FlickerAmber,
                                        sizeDp = 48,
                                        onClick = { simulation.triggerStrobeBurst() },
                                        tag = "strobe_button"
                                    )
                                    TactileCircleButton(
                                        icon = if (hud.flashlightOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                                        label = "${(hud.battery * 100).toInt()}%",
                                        active = hud.flashlightOn,
                                        accentColor = BoneWhite,
                                        sizeDp = 48,
                                        onClick = { simulation.toggleFlashlight() },
                                        tag = "flashlight_button"
                                    )
                                }
                            }

                            // Primary Trigger + Sprint Stack (Free Fire Thumb Anchor)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val hasWeaponAmmo = hud.shooterMode || hud.shotgunAmmo > 0 || hud.flareAmmo > 0 || hud.taserCharges > 0
                                if (!hud.isHiding && hasWeaponAmmo) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(BloodCrimson.copy(alpha = 0.88f))
                                            .border(2.dp, FlickerAmber, CircleShape)
                                            .clickable { simulation.fireActiveGun() }
                                            .testTag("shooter_fire_button")
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = if (hud.shooterMode) Icons.Filled.GpsFixed else Icons.Filled.Bolt,
                                                contentDescription = if (hud.shooterMode) "Fire Weapon" else "Fire Taser",
                                                tint = BoneWhite,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = if (hud.shooterMode) "FIRE" else "TASER",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                                color = if (hud.shooterMode) FlickerAmber else Color(0xFF5CE1E6),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                if (!hud.isHiding) {
                                    HoldSprintButton(
                                        stamina = hud.stamina,
                                        sizeDp = 52,
                                        onSprintChanged = { held -> simulation.sprintHeld = held }
                                    )
                                }
                                val primaryAccent = when (hud.equippedTool) {
                                    EquippedTool.SHOTGUN_SALT -> BrightScarlet
                                    EquippedTool.TASER -> Color(0xFF5CE1E6)
                                    EquippedTool.FLARE_REVOLVER -> FlickerAmber
                                    else -> if (hud.equippedTool.isWeapon) FlickerAmber else Color(0xFF5CE1E6)
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size((68 * btnScale).toInt().coerceIn(62, 76).dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (toolCount > 0 && !hud.isHiding) primaryAccent.copy(alpha = 0.28f)
                                            else VoidBlack.copy(alpha = 0.55f)
                                        )
                                        .border(
                                            width = 2.4.dp,
                                            color = if (toolCount > 0 && !hud.isHiding) primaryAccent else MutedStone.copy(alpha = 0.45f),
                                            shape = CircleShape
                                        )
                                        .clickable(enabled = toolCount > 0 && !hud.isHiding) { simulation.useActiveTool() }
                                        .testTag("use_tool_button")
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = toolIcon,
                                            contentDescription = hud.equippedTool.displayName,
                                            tint = if (toolCount > 0 && !hud.isHiding) BoneWhite else AshGray,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Text(
                                            text = if (hud.equippedTool == EquippedTool.SHOTGUN_SALT || hud.equippedTool == EquippedTool.TASER || hud.equippedTool == EquippedTool.FLARE_REVOLVER) "$toolLabel $toolCount" else toolLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                            color = primaryAccent,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // EXISTING FULL PORTRAIT CONTROL DECK (Preserved intact!)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // LEFT THUMB ZONE: Doorway Peek L/R + Micro Evade Bar (180° / Crouch / Jump) + Virtual Joystick
                        Column(
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!hud.isHiding) {
                                // Doorway Peek L / R Hold Pills
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HoldPeekButton(
                                        label = "◀ PEEK L",
                                        active = hud.peekAmount < -0.15f,
                                        onHeldChanged = { held ->
                                            simulation.peekInput = if (held) -1f else if (simulation.peekInput < 0f) 0f else simulation.peekInput
                                        },
                                        tag = "peek_left_button"
                                    )
                                    HoldPeekButton(
                                        label = "PEEK R ▶",
                                        active = hud.peekAmount > 0.15f,
                                        onHeldChanged = { held ->
                                            simulation.peekInput = if (held) 1f else if (simulation.peekInput > 0f) 0f else simulation.peekInput
                                        },
                                        tag = "peek_right_button"
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TactileCircleButton(
                                        icon = Icons.Filled.RotateLeft,
                                        label = "180°",
                                        active = true,
                                        accentColor = FlickerAmber,
                                        sizeDp = (48 * btnScale).toInt(),
                                        onClick = { simulation.triggerQuickTurn180() },
                                        tag = "quick_turn_button"
                                    )
                                    TactileCircleButton(
                                        icon = Icons.Filled.AccessibilityNew,
                                        label = if (hud.isCrouching) "LOW" else "CROUCH",
                                        active = hud.isCrouching,
                                        accentColor = SafeEmerald,
                                        sizeDp = (48 * btnScale).toInt(),
                                        onClick = { simulation.toggleCrouch() },
                                        tag = "crouch_button"
                                    )
                                    TactileCircleButton(
                                        icon = Icons.Filled.ArrowUpward,
                                        label = "JUMP",
                                        active = hud.isJumping,
                                        accentColor = BoneWhite,
                                        sizeDp = (48 * btnScale).toInt(),
                                        onClick = { simulation.triggerJump() },
                                        tag = "jump_button"
                                    )
                                }
                                VirtualJoystick(
                                    sizeDp = (114 * btnScale).toInt().coerceIn(102, 130),
                                    onMove = { fwd, right ->
                                        simulation.moveForwardInput = fwd
                                        simulation.moveRightInput = right
                                    }
                                )
                            } else {
                                // Hiding Status + Live Breath Gauge + Tactile HOLD BREATH Button!
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.widthIn(max = 186.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(VoidBlack.copy(alpha = 0.84f))
                                            .border(1.dp, if (hud.holdingBreath) SafeEmerald else FlickerAmber.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            if (hud.hideSpotType == HideSpotType.UNDER_TABLE) "UNDER TABLE" else "IN CLOSET / LOCKER",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = FlickerAmber
                                        )
                                        Text(
                                            when {
                                                hud.flashlightOn -> "TURN OFF LIGHT!"
                                                hud.holdingBreath -> "HOLDING BREATH • SILENT"
                                                else -> "BREATHING AUDIBLE — HOLD BREATH"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                hud.flashlightOn -> BrightScarlet
                                                hud.holdingBreath -> SafeEmerald
                                                else -> FlickerAmber
                                            }
                                        )
                                        Spacer(Modifier.height(5.dp))
                                        LinearProgressIndicator(
                                            progress = { hud.breathLevel },
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                            color = if (hud.breathLevel < 0.25f) BrightScarlet else Color(0xFF60E0FF),
                                            trackColor = MutedStone.copy(alpha = 0.3f)
                                        )
                                    }
                                    HoldBreathButton(
                                        holding = hud.holdingBreath,
                                        breathLevel = hud.breathLevel,
                                        onHeldChanged = { held -> simulation.holdBreathHeld = held }
                                    )
                                }
                            }
                        }

                        // RIGHT THUMB ZONE (Decluttered Mobile Horror Cluster + Collapsible TOOLS Drawer)
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (quickDrawerOpen) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    TactileCircleButton(
                                        icon = Icons.Filled.Videocam,
                                        label = hud.cameraMode.shortLabel,
                                        active = hud.cameraMode == CameraMode.THIRD_PERSON,
                                        accentColor = Color(0xFF5CE1E6),
                                        sizeDp = (48 * btnScale).toInt(),
                                        onClick = { simulation.toggleCameraMode() },
                                        tag = "camera_toggle_button"
                                    )
                                    TactileCircleButton(
                                        icon = Icons.Filled.GridView,
                                        label = "WHEEL",
                                        active = hud.equipmentWheelOpen,
                                        accentColor = Color(0xFF5CE1E6),
                                        sizeDp = (48 * btnScale).toInt(),
                                        onClick = { simulation.toggleEquipmentWheel() },
                                        tag = "equipment_wheel_button"
                                    )
                                    TactileCircleButton(
                                        icon = Icons.Filled.NightlightRound,
                                        label = "NV",
                                        active = hud.nightVisionOn,
                                        accentColor = SafeEmerald,
                                        sizeDp = (48 * btnScale).toInt(),
                                        onClick = { simulation.toggleNightVision() },
                                        tag = "night_vision_button"
                                    )
                                    if (!hud.oneHitJumpscareActive && hud.medkitsHeld > 0) {
                                        InventorySlotButton(
                                            icon = Icons.Filled.MedicalServices,
                                            label = "HEAL",
                                            count = hud.medkitsHeld,
                                            accentColor = SafeEmerald,
                                            enabled = hud.health < hud.maxHealth,
                                            onClick = { simulation.useMedkit() },
                                            tag = "use_medkit_button"
                                        )
                                    }
                                }
                            }

                            // Row 1: Compact TOOLS drawer + Decoy + Active Tool
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                TactileCircleButton(
                                    icon = Icons.Filled.GridView,
                                    label = if (quickDrawerOpen) "HIDE" else "TOOLS",
                                    active = quickDrawerOpen,
                                    accentColor = Color(0xFF5CE1E6),
                                    sizeDp = (48 * btnScale).toInt(),
                                    onClick = { quickDrawerOpen = !quickDrawerOpen },
                                    tag = "quick_drawer_button"
                                )
                                InventorySlotButton(
                                    icon = Icons.Filled.LocalFireDepartment,
                                    label = "DECOY",
                                    count = hud.flaresHeld,
                                    accentColor = FlickerAmber,
                                    enabled = hud.flaresHeld > 0 && !hud.isHiding,
                                    onClick = { simulation.throwDecoyFlare() },
                                    tag = "throw_flare_button"
                                )
                                InventorySlotButton(
                                    icon = toolIcon,
                                    label = toolLabel,
                                    count = toolCount,
                                    accentColor = if (hud.equippedTool.isWeapon) FlickerAmber else Color(0xFF5CE1E6),
                                    enabled = toolCount > 0 && !hud.isHiding,
                                    onClick = { simulation.useActiveTool() },
                                    tag = "use_tool_button"
                                )
                            }

                            // Row 2: Strobe (pulses red inside 10m!) + Flashlight
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val strobeReady = hud.strobeCooldown <= 0.05f && !hud.isHiding
                                val strobeUrgent = strobeReady && hud.nearestKillerDistance < 10.0f
                                TactileCircleButton(
                                    icon = Icons.Filled.Bolt,
                                    label = if (hud.strobeCooldown > 0.1f) "${hud.strobeCooldown.toInt() + 1}s" else "STROBE",
                                    active = strobeReady,
                                    accentColor = if (strobeUrgent) BrightScarlet else FlickerAmber,
                                    sizeDp = (48 * btnScale).toInt(),
                                    onClick = { simulation.triggerStrobeBurst() },
                                    tag = "strobe_button"
                                )
                                TactileCircleButton(
                                    icon = if (hud.flashlightOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                                    label = "${(hud.battery * 100).toInt()}%",
                                    active = hud.flashlightOn,
                                    accentColor = BoneWhite,
                                    sizeDp = (48 * btnScale).toInt(),
                                    onClick = { simulation.toggleFlashlight() },
                                    tag = "flashlight_button"
                                )
                            }

                            if (!hud.isHiding) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val hasWeaponAmmo = hud.shooterMode || hud.shotgunAmmo > 0 || hud.flareAmmo > 0 || hud.taserCharges > 0
                                    if (hasWeaponAmmo) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size((58 * btnScale).toInt().coerceIn(52, 66).dp)
                                                .clip(CircleShape)
                                                .background(if (hud.shooterMode) BloodCrimson.copy(alpha = 0.90f) else Color(0xFF0E3A47).copy(alpha = 0.90f))
                                                .border(2.2.dp, if (hud.shooterMode) FlickerAmber else Color(0xFF5CE1E6), CircleShape)
                                                .clickable { simulation.fireActiveGun() }
                                                .testTag("shooter_fire_button")
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(
                                                    imageVector = if (hud.shooterMode) Icons.Filled.GpsFixed else Icons.Filled.Bolt,
                                                    contentDescription = if (hud.shooterMode) "Fire Weapon" else "Fire Taser",
                                                    tint = BoneWhite,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Text(
                                                    text = if (hud.shooterMode) "FIRE" else "TASER",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                                    color = if (hud.shooterMode) FlickerAmber else Color(0xFF5CE1E6),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    HoldSprintButton(
                                        stamina = hud.stamina,
                                        sizeDp = (60 * btnScale).toInt().coerceIn(54, 68),
                                        onSprintChanged = { held -> simulation.sprintHeld = held }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        // 8b. Slow-Mo Radial/Grid Equipment Wheel Modal (WEAPONS | ITEMS)
        if (hud.equipmentWheelOpen && !hud.died && !hud.escaped && !state.isPaused) {
            EquipmentWheelOverlay(
                hud = hud,
                onSelectTool = { tool -> simulation.selectTool(tool) },
                onDismiss = { simulation.toggleEquipmentWheel() }
            )
        }

        // 8c. Episode 4 Security Office CCTV Anomaly Monitor Modal
        if (hud.cctvOpen && !hud.died && !hud.escaped && !state.isPaused) {
            CctvMonitorOverlay(
                hud = hud,
                onPrevFeed = { simulation.cycleCctvFeed(-1) },
                onNextFeed = { simulation.cycleCctvFeed(1) },
                onDismiss = { simulation.toggleCctv(false) }
            )
        }

        // 9. Document Reader Modal (when player discovers a Blackwood clue!)
        hud.activeDocument?.let { doc ->
            DocumentReaderModal(
                doc = doc,
                docsCollected = hud.docsCollected,
                docsTotal = hud.docsTotal,
                onDismiss = { simulation.dismissDocumentModal() }
            )
        }

        // 10. Real-Time Photorealistic Jumpscare Attack Overlay
        if (hud.jumpscareActive && hud.jumpscareKiller != null) {
            JumpscareOverlay(
                killer = hud.jumpscareKiller,
                progress = hud.jumpscareProgress,
                textureVersion = state.customTextureVersion
            )
        }

        // 11. Chapter Briefing Overlay
        if (state.showBriefingOverlay) {
            ChapterBriefingOverlay(
                levelNumber = level.levelNumber,
                episodeNumber = level.episodeNumber,
                title = level.title,
                subtitle = level.subtitle,
                locationBanner = level.locationBanner,
                mode = state.settings.selectedMode,
                killer = level.primaryKiller,
                allKillers = level.killers,
                objectiveItemName = level.objectiveItemName,
                briefing = level.briefing,
                textureVersion = state.customTextureVersion,
                onStart = onBeginAfterBriefing,
                onBack = onExitToMenu
            )
        }

        // 12. First-Time Chapter 1 Portrait Controls Tutorial
        if (state.showTutorialOverlay && !state.showBriefingOverlay && !hud.died && !hud.escaped) {
            Chapter1TutorialOverlay(onDismiss = onDismissTutorial)
        }

        // 13. Pause Overlay (now includes quick access to In-Game Settings!)
        if (state.isPaused && !state.inGameSettingsOpen && !state.showTutorialOverlay && !hud.died && !hud.escaped && hud.activeDocument == null) {
            PauseOverlay(
                levelTitle = level.title,
                onResume = onResume,
                onSettings = onOpenSettings,
                onRetry = onRetry,
                onExit = onExitToMenu
            )
        }

        // 14. In-Game Settings Modal (accessible directly from Pause menu!)
        if (state.inGameSettingsOpen) {
            SettingsScreen(
                settings = state.settings,
                onUpdate = onUpdateSettings,
                onBack = onCloseSettings,
                title = "IN-GAME SETTINGS"
            )
        }

        // 15. Game Over Overlay
        if (hud.died && !hud.jumpscareActive) {
            GameOverOverlay(
                killer = hud.jumpscareKiller ?: level.primaryKiller,
                mode = hud.gameMode,
                itemsCollected = hud.itemsCollected,
                itemsTotal = hud.itemsTotal,
                elapsedSeconds = hud.elapsedSeconds,
                survivalScore = hud.survivalScore,
                textureVersion = state.customTextureVersion,
                onRetry = onRetry,
                onMenu = onExitToMenu
            )
        }

        // 16. Escaped Victory / Secret Truth Ending Overlay
        if (hud.escaped) {
            LevelEscapedOverlay(
                levelNumber = level.levelNumber,
                episodeNumber = level.episodeNumber,
                nextEpisodeNumber = level.nextEpisodeNumber,
                endingSummary = level.endingSummary,
                nextEpisodeTeaser = level.nextEpisodeTeaser,
                levelTitle = level.title,
                endingType = hud.endingType,
                elapsedSeconds = hud.elapsedSeconds,
                docsCollected = hud.docsCollected,
                docsTotal = hud.docsTotal,
                closeCalls = hud.closeCalls,
                doorsSurvived = hud.doorsSurvivedCount,
                hasNextLevel = level.nextEpisodeNumber != null || (level.episodeNumber == null && level.levelNumber < 17),
                onNextLevel = onNextLevel,
                onRetry = onRetry,
                onMenu = onExitToMenu
            )
        }
    }
}

@Composable
private fun TopPortraitHudBar(
    hud: HudSnapshot,
    showMinimap: Boolean,
    showSubtitles: Boolean,
    levelGrid: List<String>,
    isLandscape: Boolean,
    onToggleSubtitles: () -> Unit,
    onToggleOrientation: () -> Unit,
    onPause: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        // Left: Compact Survival Telemetry Card (weighted so right buttons never clip off narrow portrait screens!)
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(8.dp))
                .background(VoidBlack.copy(alpha = 0.80f))
                .border(1.dp, if (hud.isBeingChased || hud.doorSiegeActive) BrightScarlet else MutedStone.copy(alpha = 0.48f), RoundedCornerShape(8.dp))
                .padding(horizontal = if (isLandscape) 10.dp else 7.dp, vertical = 5.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Key, contentDescription = null, tint = FlickerAmber, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
                Text(
                    text = when {
                        hud.gameMode == GameMode.SURVIVAL -> "SCORE ${hud.survivalScore} • ${hud.itemsCollected}/${hud.itemsTotal}"
                        hud.itemsCollected >= hud.itemsTotal -> "EXIT UNLOCKED!"
                        isLandscape -> "${hud.itemsCollected}/${hud.itemsTotal} ${hud.objectiveItemName}S • ${hud.docsCollected}/${hud.docsTotal} CLUES"
                        else -> "${hud.itemsCollected}/${hud.itemsTotal} KEYS • ${hud.docsCollected}/${hud.docsTotal} CLUES"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = if (isLandscape) 10.5.sp else 9.5.sp),
                    color = if (hud.itemsCollected >= hud.itemsTotal) SafeEmerald else BoneWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hud.oneHitJumpscareActive) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(BloodCrimson.copy(alpha = 0.85f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                            .testTag("one_hit_badge")
                    ) {
                        Icon(
                            imageVector = if (hud.health > 0) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "1-Hit Life",
                            tint = BoneWhite,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "1-HIT",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                            color = BoneWhite,
                            maxLines = 1
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(hud.maxHealth) { idx ->
                            Icon(
                                imageVector = if (idx < hud.health) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Health",
                                tint = if (idx < hud.health) BrightScarlet else MutedStone,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = { hud.stamina },
                    modifier = Modifier.width(56.dp).height(5.dp).clip(RoundedCornerShape(3.dp)),
                    color = if (hud.stamina < 0.25f) BrightScarlet else SafeEmerald,
                    trackColor = MutedStone.copy(alpha = 0.3f)
                )
                EcgPulseMonitor(dreadLevel = hud.dreadLevel, isBeingChased = hud.isBeingChased || hud.doorSiegeActive)
            }
        }

        // In Landscape: embed a single crisp inline status/room strip at top-center (zero center screen clutter!)
        if (isLandscape) {
            val cleanRoom = if (hud.activeZoneName.isNotBlank() && !hud.activeZoneName.equals(hud.currentRoomName, ignoreCase = true)) {
                "${hud.currentRoomName} • ${hud.activeZoneName}"
            } else hud.currentRoomName
            val topMsg = when {
                hud.doorSiegeActive && hud.doorSiegeWarning != null -> hud.doorSiegeWarning
                hud.isBeingChased -> "RUN! KILLER CHASING — USE TASER / HIDE"
                showSubtitles && hud.statusBanner != null -> hud.statusBanner
                else -> cleanRoom
            }
            val topColor = when {
                hud.doorSiegeActive || hud.isBeingChased -> BrightScarlet
                showSubtitles && hud.statusBanner != null -> FlickerAmber
                else -> BoneWhite
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = topMsg,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.5.sp),
                    color = topColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(VoidBlack.copy(alpha = 0.72f))
                        .border(1.dp, topColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        } else {
            Spacer(Modifier.width(4.dp))
        }

        // Right: Compact Radar + 48dp CC Toggle + 48dp Rotate + 48dp Pause Button (fits 360dp portrait cleanly!)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Top) {
            if (showMinimap) {
                CorridorMiniRadar(grid = levelGrid, hud = hud, sizeDp = if (isLandscape) 56 else 48)
            }
            IconButton(
                onClick = onToggleSubtitles,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(VoidBlack.copy(alpha = 0.84f))
                    .border(
                        1.dp,
                        if (showSubtitles) Color(0xFF5CE1E6).copy(alpha = 0.78f) else MutedStone.copy(alpha = 0.45f),
                        RoundedCornerShape(8.dp)
                    )
                    .testTag("toggle_subtitles_button")
            ) {
                Icon(
                    if (showSubtitles) Icons.Filled.ClosedCaption else Icons.Filled.ClosedCaptionOff,
                    contentDescription = if (showSubtitles) "Hide text & subtitles" else "Show text & subtitles",
                    tint = if (showSubtitles) Color(0xFF5CE1E6) else AshGray
                )
            }
            IconButton(
                onClick = onToggleOrientation,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(VoidBlack.copy(alpha = 0.84f))
                    .border(1.dp, FlickerAmber.copy(alpha = 0.80f), RoundedCornerShape(8.dp))
                    .testTag("rotate_screen_button")
            ) {
                Icon(
                    Icons.Filled.ScreenRotation,
                    contentDescription = if (isLandscape) "Switch to Vertical" else "Switch to Horizontal",
                    tint = FlickerAmber
                )
            }
            IconButton(
                onClick = onPause,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(VoidBlack.copy(alpha = 0.76f))
                    .border(1.dp, MutedStone.copy(alpha = 0.50f), RoundedCornerShape(8.dp))
                    .testTag("pause_button")
            ) {
                Icon(Icons.Filled.Pause, contentDescription = "Pause", tint = BoneWhite)
            }
        }
    }
}

@Composable
private fun RoomCompassBanner(hud: HudSnapshot) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(VoidBlack.copy(alpha = 0.70f))
            .border(1.dp, MutedStone.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (hud.isMultiFloor) {
                Text(
                    text = hud.currentFloorLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = VoidBlack,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(FlickerAmber)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
            val cleanRoomTitle = if (hud.activeZoneName.isNotBlank() && !hud.activeZoneName.equals(hud.currentRoomName, ignoreCase = true)) {
                "${hud.currentRoomName} • ${hud.activeZoneName}"
            } else hud.currentRoomName
            Text(
                text = cleanRoomTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.sp),
                color = BoneWhite,
                letterSpacing = 1.4.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        val exitBearingHint = when {
            hud.doorSiegeActive -> "HOLD THE DOOR OR ESCAPE ANOTHER WAY!"
            hud.isBeingChased -> "CHASE IN PROGRESS — STUN FLARE OR HIDE!"
            hud.coastalMode && !hud.partyTriggered -> "PARTY IN PROGRESS • STAY LOW OR TRIGGER AMBUSH!"
            hud.itemsCollected >= hud.itemsTotal -> {
                val dirWord = when {
                    hud.exitAngleDelta in -0.5f..0.5f -> "AHEAD ▲"
                    hud.exitAngleDelta > 0.5f && hud.exitAngleDelta < 2.2f -> "TO YOUR LEFT ◀"
                    hud.exitAngleDelta < -0.5f && hud.exitAngleDelta > -2.2f -> "TO YOUR RIGHT ▶"
                    else -> "BEHIND YOU ▼"
                }
                if (hud.levelNumber == 11) "RESCUE SPEEDBOAT: $dirWord" else "GREEN EXIT GATE: $dirWord"
            }
            else -> "${hud.gameMode.displayName.replace(" MODE", "")} • FLARES ${hud.flareAmmo} • ${formatTime(hud.elapsedSeconds)}"
        }
        Text(
            text = exitBearingHint,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = when {
                hud.isBeingChased || hud.doorSiegeActive -> BrightScarlet
                hud.coastalMode && !hud.partyTriggered -> Color(0xFF5CE1E6)
                hud.itemsCollected >= hud.itemsTotal -> SafeEmerald
                else -> AshGray
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EcgPulseMonitor(dreadLevel: Float, isBeingChased: Boolean) {
    var phase by remember { mutableFloatStateOf(0f) }
    val latestDread by rememberUpdatedState(dreadLevel)

    // Single steady coroutine loop — never restarts when dreadLevel updates!
    LaunchedEffect(Unit) {
        while (true) {
            phase = (phase + 0.08f + latestDread * 0.14f) % 1f
            delay(40)
        }
    }
    val lineColor = when {
        isBeingChased || dreadLevel > 0.65f -> BrightScarlet
        dreadLevel > 0.30f -> FlickerAmber
        else -> SafeEmerald
    }
    Canvas(modifier = Modifier.width(42.dp).height(20.dp)) {
        val midY = size.height / 2f
        val path = Path()
        val steps = 24
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * size.width
            val p = ((t - phase) + 1f) % 1f
            val spike = when {
                p in 0.10f..0.15f -> -0.35f
                p in 0.15f..0.20f -> 1.0f
                p in 0.20f..0.25f -> -0.65f
                p in 0.25f..0.32f -> 0.28f
                else -> 0f
            }
            val y = midY - spike * (size.height * 0.42f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = lineColor, style = Stroke(width = 2.0f))
    }
}

@Composable
private fun BodycamHorrorOverlay(hud: HudSnapshot, isLandscape: Boolean) {
    val bracketColor = if (hud.nightVisionOn) SafeEmerald.copy(alpha = 0.58f) else BoneWhite.copy(alpha = 0.34f)
    val glitch = maxOf(hud.emfGlitchLevel, (hud.dreadLevel - 0.35f).coerceAtLeast(0f))
    val frameTick = (hud.smoothTimeSec * 18f).toInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .displayCutoutPadding()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 10.dp.toPx()
            val len = 20.dp.toPx()
            val sw = 2.dp.toPx()
            drawLine(bracketColor, Offset(pad, pad), Offset(pad + len, pad), sw)
            drawLine(bracketColor, Offset(pad, pad), Offset(pad, pad + len), sw)
            drawLine(bracketColor, Offset(size.width - pad, pad), Offset(size.width - pad - len, pad), sw)
            drawLine(bracketColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + len), sw)
            drawLine(bracketColor, Offset(pad, size.height - pad), Offset(pad + len, size.height - pad), sw)
            drawLine(bracketColor, Offset(pad, size.height - pad), Offset(pad, size.height - pad - len), sw)
            drawLine(bracketColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - len, size.height - pad), sw)
            drawLine(bracketColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - len), sw)

            // Subtle animated bodycam film grain
            val rng = Random(frameTick * 97 + 13)
            val grainCount = 26 + (glitch * 38).toInt()
            for (g in 0 until grainCount) {
                val gx = rng.nextFloat() * size.width
                val gy = rng.nextFloat() * size.height
                val gAlpha = 0.05f + glitch * 0.14f
                drawRect(
                    color = if (g % 2 == 0) BoneWhite.copy(alpha = gAlpha) else Color.Black.copy(alpha = gAlpha * 1.4f),
                    topLeft = Offset(gx, gy),
                    size = Size(2.2f, 2.2f)
                )
            }

            // Chromatic aberration RGB edge split + EMF interference static bars when killer is within 8m!
            if (glitch > 0.14f) {
                val edgeW = (6f + glitch * 16f).dp.toPx()
                drawRect(
                    color = Color(0xFFFF1744).copy(alpha = glitch * 0.22f),
                    topLeft = Offset.Zero,
                    size = Size(edgeW, size.height)
                )
                drawRect(
                    color = Color(0xFF00E5FF).copy(alpha = glitch * 0.20f),
                    topLeft = Offset(size.width - edgeW, 0f),
                    size = Size(edgeW, size.height)
                )
                val barCount = (2 + glitch * 7).toInt()
                repeat(barCount) {
                    val y = rng.nextFloat() * size.height
                    val h = 1.5f + rng.nextFloat() * (2.5f + glitch * 6f)
                    val barColor = when (rng.nextInt(3)) {
                        0 -> BoneWhite.copy(alpha = glitch * 0.22f)
                        1 -> Color(0xFF00E5FF).copy(alpha = glitch * 0.18f)
                        else -> Color(0xFFD500F9).copy(alpha = glitch * 0.18f)
                    }
                    drawRect(barColor, Offset(0f, y), Size(size.width, h))
                }
            }
        }

        // Authentic Bodycam Telemetry Stamp: REC ● 02:14:09 AM | USA-SECTOR 4 | CAM-01 | BAT 100%
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = if (isLandscape) 12.dp else 14.dp, top = if (isLandscape) 66.dp else 80.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(VoidBlack.copy(alpha = 0.56f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (hud.elapsedSeconds % 2 == 0) BrightScarlet else Color.Transparent)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "REC ${hud.bodycamTimeString} | USA-SEC 4 | CAM-01 | BAT ${(hud.battery * 100).toInt()}%" +
                    if (hud.emfGlitchLevel > 0.22f) " | EMF!" else "",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = when {
                    hud.emfGlitchLevel > 0.35f -> BrightScarlet
                    hud.nightVisionOn -> SafeEmerald
                    else -> BoneWhite.copy(alpha = 0.78f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InventorySlotButton(
    icon: ImageVector,
    label: String,
    count: Int,
    accentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (enabled) accentColor.copy(alpha = 0.24f) else VoidBlack.copy(alpha = 0.64f))
            .border(1.2.dp, if (enabled) accentColor else MutedStone.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .clickable(enabled = count > 0) { onClick() }
            .padding(horizontal = 10.dp)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = label, tint = if (count > 0) accentColor else MutedStone, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("$label x$count", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = if (count > 0) BoneWhite else MutedStone)
    }
}

@Composable
private fun CorridorMiniRadar(grid: List<String>, hud: HudSnapshot, sizeDp: Int = 72) {
    val radiusCells = 5
    Canvas(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(VoidBlack.copy(alpha = 0.76f))
            .border(1.dp, if (hud.isBeingChased || hud.doorSiegeActive) BrightScarlet else MutedStone.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
    ) {
        val cellPx = size.width / (radiusCells * 2 + 1)
        val cx = size.width / 2f
        val cy = size.height / 2f

        for (dz in -radiusCells..radiusCells) {
            for (dx in -radiusCells..radiusCells) {
                val gx = hud.playerGridX + dx
                val gz = hud.playerGridZ + dz
                val rx = cx + dx * cellPx - cellPx / 2f
                val ry = cy + dz * cellPx - cellPx / 2f
                val isWall = gz < 0 || gz >= grid.size || gx < 0 || gx >= grid[0].length || grid[gz][gx] == '#'
                if (!isWall) {
                    drawRect(Color(0xFF34323D), Offset(rx, ry), Size(cellPx, cellPx))
                }
            }
        }

        hud.doorPositions.forEach { dp ->
            val dx = dp.x - hud.playerGridX; val dz = dp.z - hud.playerGridZ
            if (dx in -radiusCells..radiusCells && dz in -radiusCells..radiusCells) {
                drawRect(
                    Color(0xFFB57A42),
                    Offset(cx + dx * cellPx - cellPx * 0.3f, cy + dz * cellPx - cellPx * 0.3f),
                    Size(cellPx * 0.6f, cellPx * 0.6f)
                )
            }
        }
        hud.lockerPositions.forEach { lp ->
            val dx = lp.x - hud.playerGridX; val dz = lp.z - hud.playerGridZ
            if (dx in -radiusCells..radiusCells && dz in -radiusCells..radiusCells) {
                drawCircle(Color(0xFF5FA8D3), cellPx * 0.24f, Offset(cx + dx * cellPx, cy + dz * cellPx))
            }
        }
        hud.underTablePositions.forEach { up ->
            val dx = up.x - hud.playerGridX; val dz = up.z - hud.playerGridZ
            if (dx in -radiusCells..radiusCells && dz in -radiusCells..radiusCells) {
                drawCircle(Color(0xFF4CC9B0), cellPx * 0.24f, Offset(cx + dx * cellPx, cy + dz * cellPx))
            }
        }
        hud.documentPositions.forEach { docp ->
            val dx = docp.x - hud.playerGridX; val dz = docp.z - hud.playerGridZ
            if (dx in -radiusCells..radiusCells && dz in -radiusCells..radiusCells) {
                drawCircle(Color(0xFFF4E6C8), cellPx * 0.26f, Offset(cx + dx * cellPx, cy + dz * cellPx))
            }
        }
        hud.medkitPositions.forEach { mp ->
            val dx = mp.x - hud.playerGridX; val dz = mp.z - hud.playerGridZ
            if (dx in -radiusCells..radiusCells && dz in -radiusCells..radiusCells) {
                drawCircle(SafeEmerald, cellPx * 0.25f, Offset(cx + dx * cellPx, cy + dz * cellPx))
            }
        }
        hud.remainingItemPositions.forEach { ip ->
            val dx = ip.x - hud.playerGridX; val dz = ip.z - hud.playerGridZ
            if (dx in -radiusCells..radiusCells && dz in -radiusCells..radiusCells) {
                drawCircle(FlickerAmber, cellPx * 0.32f, Offset(cx + dx * cellPx, cy + dz * cellPx))
            }
        }
        val stairTriRadius = cellPx * 0.34f
        hud.stairUpPositions.forEach { sp ->
            val dx = sp.x - hud.playerGridX; val dz = sp.z - hud.playerGridZ
            if (dx in -radiusCells..radiusCells && dz in -radiusCells..radiusCells) {
                val px = cx + dx * cellPx
                val py = cy + dz * cellPx
                val tri = Path().apply {
                    moveTo(px, py - stairTriRadius)
                    lineTo(px + stairTriRadius, py + stairTriRadius)
                    lineTo(px - stairTriRadius, py + stairTriRadius)
                    close()
                }
                drawPath(tri, color = FlickerAmber)
            }
        }
        hud.stairDownPositions.forEach { sp ->
            val dx = sp.x - hud.playerGridX; val dz = sp.z - hud.playerGridZ
            if (dx in -radiusCells..radiusCells && dz in -radiusCells..radiusCells) {
                val px = cx + dx * cellPx
                val py = cy + dz * cellPx
                val tri = Path().apply {
                    moveTo(px, py + stairTriRadius)
                    lineTo(px + stairTriRadius, py - stairTriRadius)
                    lineTo(px - stairTriRadius, py - stairTriRadius)
                    close()
                }
                drawPath(tri, color = Color(0xFF5CE1E6))
            }
        }
        if (!hud.isMultiFloor || hud.currentFloorIndex == 0) {
            val exDx = hud.exitGridPos.x - hud.playerGridX
            val exDz = hud.exitGridPos.z - hud.playerGridZ
            if (exDx in -radiusCells..radiusCells && exDz in -radiusCells..radiusCells) {
                drawCircle(
                    if (hud.remainingItemPositions.isEmpty()) SafeEmerald else BrightScarlet,
                    cellPx * 0.35f,
                    Offset(cx + exDx * cellPx, cy + exDz * cellPx)
                )
            }
        }

        drawCircle(BoneWhite, cellPx * 0.28f, Offset(cx, cy))
        drawLine(
            BoneWhite,
            Offset(cx, cy),
            Offset(cx + sin(hud.playerYaw) * cellPx * 1.15f, cy + cos(hud.playerYaw) * cellPx * 1.15f),
            strokeWidth = 2.0f
        )
    }
}

@Composable
private fun VirtualJoystick(sizeDp: Int = 118, onMove: (forward: Float, right: Float) -> Unit) {
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val maxRadiusPx = remember(sizeDp, density) { with(density) { (sizeDp * 0.40f).dp.toPx() } }
    val latestOnMove by rememberUpdatedState(onMove)

    DisposableEffect(Unit) {
        onDispose { latestOnMove(0f, 0f) }
    }

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .testTag("movement_joystick")
            .pointerInput(maxRadiusPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f

                    fun updateFromPos(pos: Offset) {
                        val dx = pos.x - centerX
                        val dy = pos.y - centerY
                        val dist = hypot(dx, dy)
                        if (dist > maxRadiusPx && dist > 0.001f) {
                            knobX = (dx / dist) * maxRadiusPx
                            knobY = (dy / dist) * maxRadiusPx
                        } else {
                            knobX = dx
                            knobY = dy
                        }
                        latestOnMove(-knobY / maxRadiusPx, knobX / maxRadiusPx)
                    }

                    updateFromPos(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            updateFromPos(change.position)
                        }
                    } finally {
                        knobX = 0f
                        knobY = 0f
                        latestOnMove(0f, 0f)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(VoidBlack.copy(alpha = 0.52f), size.minDimension / 2f)
            drawCircle(BoneWhite.copy(alpha = 0.36f), size.minDimension / 2f, style = Stroke(width = 2.5f))
            drawCircle(BloodCrimson.copy(alpha = 0.82f), 22.dp.toPx(), Offset(center.x + knobX * 0.65f, center.y + knobY * 0.65f))
            drawCircle(BoneWhite.copy(alpha = 0.74f), 22.dp.toPx(), Offset(center.x + knobX * 0.65f, center.y + knobY * 0.65f), style = Stroke(width = 2f))
        }
    }
}

@Composable
private fun TactileCircleButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accentColor: Color,
    sizeDp: Int = 48,
    onClick: () -> Unit,
    tag: String
) {
    val clampedSize = sizeDp.coerceAtLeast(48)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .size(clampedSize.dp)
            .clip(CircleShape)
            .background(if (active) accentColor.copy(alpha = 0.26f) else VoidBlack.copy(alpha = 0.68f))
            .border(1.5.dp, if (active) accentColor else MutedStone.copy(alpha = 0.55f), CircleShape)
            .clickable { onClick() }
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) accentColor else AshGray, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), color = if (active) BoneWhite else AshGray, maxLines = 1)
    }
}

@Composable
private fun HoldSprintButton(stamina: Float, sizeDp: Int = 60, onSprintChanged: (Boolean) -> Unit) {
    var pressed by remember { mutableFloatStateOf(0f) }
    val clamped = sizeDp.coerceAtLeast(54)
    val latestOnSprint by rememberUpdatedState(onSprintChanged)

    DisposableEffect(Unit) {
        onDispose { latestOnSprint(false) }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .size(clamped.dp)
            .clip(CircleShape)
            .background(if (pressed > 0.5f) BloodCrimson.copy(alpha = 0.80f) else VoidBlack.copy(alpha = 0.70f))
            .border(2.dp, if (pressed > 0.5f) BrightScarlet else if (stamina > 0.25f) SafeEmerald else MutedStone, CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = 1f
                        latestOnSprint(true)
                        try {
                            tryAwaitRelease()
                        } finally {
                            pressed = 0f
                            latestOnSprint(false)
                        }
                    }
                )
            }
            .testTag("sprint_button")
    ) {
        Icon(Icons.Filled.DirectionsRun, contentDescription = "Sprint", tint = BoneWhite, modifier = Modifier.size(22.dp))
        Text("RUN", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = BoneWhite)
    }
}

@Composable
private fun LockerPeepholeOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val slitAreaTop = size.height * 0.20f
        val slitAreaBottom = size.height * 0.76f
        drawRect(Color(0xEE08090B), Offset.Zero, Size(size.width, slitAreaTop))
        drawRect(Color(0xEE08090B), Offset(0f, slitAreaBottom), Size(size.width, size.height - slitAreaBottom))
        val sideW = size.width * 0.16f
        drawRect(Color(0xEE08090B), Offset.Zero, Size(sideW, size.height))
        drawRect(Color(0xEE08090B), Offset(size.width - sideW, 0f), Size(sideW, size.height))
        val slatCount = 4
        val bandH = (slitAreaBottom - slitAreaTop) / slatCount
        for (i in 0 until slatCount) {
            val y = slitAreaTop + i * bandH
            drawRect(Color(0xE8101316), Offset(sideW, y), Size(size.width - sideW * 2f, bandH * 0.34f))
        }
    }
}

@Composable
private fun HoldPeekButton(
    label: String,
    active: Boolean,
    onHeldChanged: (Boolean) -> Unit,
    tag: String
) {
    var pressed by remember { mutableFloatStateOf(0f) }
    val latestOnHeld by rememberUpdatedState(onHeldChanged)

    DisposableEffect(Unit) {
        onDispose { latestOnHeld(false) }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (pressed > 0.5f || active) FlickerAmber.copy(alpha = 0.35f) else VoidBlack.copy(alpha = 0.68f))
            .border(1.2.dp, if (pressed > 0.5f || active) FlickerAmber else MutedStone.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = 1f
                        latestOnHeld(true)
                        try {
                            tryAwaitRelease()
                        } finally {
                            pressed = 0f
                            latestOnHeld(false)
                        }
                    }
                )
            }
            .padding(horizontal = 10.dp)
            .testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = if (pressed > 0.5f || active) FlickerAmber else BoneWhite
        )
    }
}

@Composable
private fun HoldBreathButton(
    holding: Boolean,
    breathLevel: Float,
    onHeldChanged: (Boolean) -> Unit
) {
    var pressed by remember { mutableFloatStateOf(0f) }
    val latestOnHeld by rememberUpdatedState(onHeldChanged)

    DisposableEffect(Unit) {
        onDispose { latestOnHeld(false) }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (pressed > 0.5f || holding) Color(0xFF0E4D64) else VoidBlack.copy(alpha = 0.78f))
            .border(1.5.dp, if (breathLevel < 0.25f) BrightScarlet else Color(0xFF60E0FF), RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = 1f
                        latestOnHeld(true)
                        try {
                            tryAwaitRelease()
                        } finally {
                            pressed = 0f
                            latestOnHeld(false)
                        }
                    }
                )
            }
            .testTag("hold_breath_button")
    ) {
        Text(
            text = if (pressed > 0.5f || holding) "HOLDING BREATH (${(breathLevel * 100).toInt()}%)" else "HOLD TO SILENCE BREATH",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
            color = if (breathLevel < 0.25f) BrightScarlet else BoneWhite
        )
    }
}

@Composable
private fun HorrorAtmosphericOverlays(hud: HudSnapshot) {
    val vignetteAlpha = (hud.dreadLevel * 0.42f + hud.hurtFlashAlpha * 0.36f + hud.nightmareRedFactor * 0.16f).coerceIn(0f, 0.72f)
    if (vignetteAlpha > 0.03f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            BloodCrimson.copy(alpha = vignetteAlpha * 0.28f),
                            DeepWine.copy(alpha = vignetteAlpha * 0.74f)
                        )
                    )
                )
        )
    }

    // Eerie Purple Strobe Mist Corridor Overlay (Freddy / Valak Nightmare Dimension Shift!)
    if (hud.nightmarePurpleFactor > 0.05f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF8E24AA).copy(alpha = hud.nightmarePurpleFactor * 0.06f),
                            Color(0xFF4A0072).copy(alpha = hud.nightmarePurpleFactor * 0.24f)
                        )
                    )
                )
        )
    }

    if (hud.nearestKillerDistance < 8.0f && !hud.died && !hud.escaped) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dangerAlpha = ((8.0f - hud.nearestKillerDistance) / 6.5f).coerceIn(0.15f, 0.85f)
            val deg = Math.toDegrees(-hud.nearestKillerAngleDelta.toDouble()).toFloat() - 90f
            val r = size.minDimension * 0.28f
            drawArc(
                color = BrightScarlet.copy(alpha = dangerAlpha),
                startAngle = deg - 24f,
                sweepAngle = 48f,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 4.dp.toPx())
            )
        }
    }

    // Eerie Glowing Teal/Cyan Spectral Mist Overlay (Foggy Lighthouse & Haunted Stairs!)
    if (hud.tealMistFactor > 0.05f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF00B8D4).copy(alpha = hud.tealMistFactor * 0.14f),
                            Color(0xFF006064).copy(alpha = hud.tealMistFactor * 0.36f)
                        )
                    )
                )
        )
    }

    if (hud.strobeFlashAlpha > 0.03f) {
        Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = hud.strobeFlashAlpha * 0.72f)))
    }
    if (hud.flareFlashAlpha > 0.03f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF5D1).copy(alpha = hud.flareFlashAlpha * 0.78f),
                            Color(0xFFFF9100).copy(alpha = hud.flareFlashAlpha * 0.42f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
    if (hud.taserFlashAlpha > 0.03f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFE0F7FA).copy(alpha = hud.taserFlashAlpha * 0.65f),
                            Color(0xFF00B8D4).copy(alpha = hud.taserFlashAlpha * 0.36f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
    if (hud.thunderFlashAlpha > 0.05f) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFFBBD8FF).copy(alpha = hud.thunderFlashAlpha * 0.32f)))
    }
    // Subtle diegetic VHS bodycam corner brackets (crisp low-cost Canvas lines)
    if (!hud.died && !hud.escaped) {
        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            val len = 18.dp.toPx()
            val stroke = 1.6.dp.toPx()
            val c = Color(0xFFD6E2EA).copy(alpha = if (hud.isBeingChased) 0.45f else 0.24f)
            drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke)
            drawLine(c, Offset(0f, 0f), Offset(0f, len), stroke)
            drawLine(c, Offset(size.width, 0f), Offset(size.width - len, 0f), stroke)
            drawLine(c, Offset(size.width, 0f), Offset(size.width, len), stroke)
            drawLine(c, Offset(0f, size.height), Offset(len, size.height), stroke)
            drawLine(c, Offset(0f, size.height), Offset(0f, size.height - len), stroke)
            drawLine(c, Offset(size.width, size.height), Offset(size.width - len, size.height), stroke)
            drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - len), stroke)
        }
    }
}

/**
 * Live Rotating Directional Arrows showing exact distance & direction to BOTH the Objective (e.g. 20m KEY)
 * and the nearest Killer (e.g. 22m THE PALE SHAPE) so players always know where to go and what hunts them!
 */
@Composable
private fun FloatingWaypointPin(hud: HudSnapshot, isLandscape: Boolean, hasVhsStamp: Boolean) {
    val cyan = Color(0xFF5CE1E6)
    val objArrowDeg = Math.toDegrees((-hud.waypointAngleDelta).toDouble()).toFloat()
    val hasKillerArrow = hud.nearestKillerName.isNotEmpty() && hud.nearestKillerDistanceMeters in 1..40
    val killerArrowDeg = Math.toDegrees((-hud.nearestKillerAngleDelta).toDouble()).toFloat()

    if (isLandscape) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .statusBarsPadding()
                .padding(start = 12.dp, top = if (hasVhsStamp) 88.dp else 66.dp)
                .testTag("floating_waypoint_pin")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(VoidBlack.copy(alpha = 0.78f))
                    .border(1.dp, cyan.copy(alpha = 0.82f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Navigation,
                    contentDescription = "Objective direction",
                    tint = cyan,
                    modifier = Modifier.size(13.dp).rotate(objArrowDeg)
                )
                Text(
                    text = "${hud.waypointDistanceMeters}m ${hud.waypointLabel}",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.sp),
                    color = BoneWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val showExactDistance = hud.difficulty == Difficulty.EASY
            if (hasKillerArrow && (showExactDistance || hud.nearestKillerDistanceMeters <= 16)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(DeepWine.copy(alpha = 0.82f))
                        .border(1.dp, BrightScarlet, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("killer_compass_arrow")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Navigation,
                        contentDescription = if (showExactDistance) "Killer direction" else "EMF signal",
                        tint = BrightScarlet,
                        modifier = Modifier.size(13.dp).rotate(if (showExactDistance) killerArrowDeg else 0f)
                    )
                    Text(
                        text = if (showExactDistance) {
                            "${hud.nearestKillerDistanceMeters}m ${hud.nearestKillerName}"
                        } else {
                            if (hud.nearestKillerDistanceMeters <= 8) "EMF CRITICAL!" else "EMF SPIKE"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = FlickerAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        return
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .displayCutoutPadding()
            .statusBarsPadding()
            .testTag("floating_waypoint_pin")
    ) {
        val density = LocalDensity.current
        val maxWpx = with(density) { maxWidth.toPx() }
        val maxHpx = with(density) { maxHeight.toPx() }
        val pinWidthPx = with(density) { 142.dp.toPx() }
        val targetX = (hud.waypointScreenX.coerceIn(0.08f, 0.92f) * maxWpx - pinWidthPx * 0.5f)
            .coerceIn(12f, (maxWpx - pinWidthPx - 12f).coerceAtLeast(12f))
        val targetY = (maxHpx * 0.24f).coerceIn(158f, maxHpx * 0.34f)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.offset { IntOffset(targetX.roundToInt(), targetY.roundToInt()) }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .widthIn(min = 112.dp, max = 148.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(VoidBlack.copy(alpha = 0.78f))
                    .border(1.dp, cyan.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Navigation,
                    contentDescription = "Objective direction",
                    tint = cyan,
                    modifier = Modifier.size(14.dp).rotate(objArrowDeg)
                )
                Column {
                    Text(
                        text = "${hud.waypointDistanceMeters}m",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                        color = cyan,
                        maxLines = 1
                    )
                    Text(
                        text = hud.waypointLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.2.sp),
                        color = BoneWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val showExactDistance = hud.difficulty == Difficulty.EASY
            if (hasKillerArrow && (showExactDistance || hud.nearestKillerDistanceMeters <= 16)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .widthIn(max = 152.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(DeepWine.copy(alpha = 0.84f))
                        .border(1.dp, BrightScarlet, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag("killer_compass_arrow")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Navigation,
                        contentDescription = if (showExactDistance) "Killer direction" else "EMF signal",
                        tint = BrightScarlet,
                        modifier = Modifier.size(12.dp).rotate(if (showExactDistance) killerArrowDeg else 0f)
                    )
                    Text(
                        text = if (showExactDistance) {
                            "${hud.nearestKillerDistanceMeters}m ${hud.nearestKillerName}"
                        } else {
                            if (hud.nearestKillerDistanceMeters <= 8) "EMF CRITICAL!" else "EMF SPIKE"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        color = FlickerAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StormDrainPullPanel(
    progress: Float,
    dangerEyesRed: Boolean,
    onPullHeldChanged: (Boolean) -> Unit
) {
    val latestOnHeld by rememberUpdatedState(onPullHeldChanged)
    DisposableEffect(Unit) {
        onDispose { latestOnHeld(false) }
    }
    val borderCol = if (dangerEyesRed) BrightScarlet else FlickerAmber
    val bgCol = if (dangerEyesRed) DeepWine.copy(alpha = 0.94f) else VoidBlack.copy(alpha = 0.88f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .widthIn(max = 260.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgCol)
            .border(1.8.dp, borderCol, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        latestOnHeld(true)
                        try {
                            tryAwaitRelease()
                        } finally {
                            latestOnHeld(false)
                        }
                    }
                )
            }
            .testTag("storm_drain_pull_button")
    ) {
        Text(
            text = if (dangerEyesRed) "⚠ RED EYES — LET GO NOW!" else "HOLD SLOW: PULL PAPER BOAT",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
            color = if (dangerEyesRed) BoneWhite else FlickerAmber,
            maxLines = 1
        )
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = if (dangerEyesRed) BrightScarlet else Color(0xFF5CE1E6),
            trackColor = MutedStone.copy(alpha = 0.35f)
        )
        Text(
            text = "${(progress * 100).toInt()}% • ONE SLIP = INSTANT GRAB",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
            color = if (dangerEyesRed) FlickerAmber else AshGray,
            maxLines = 1
        )
    }
}
