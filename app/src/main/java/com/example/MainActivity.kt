package com.example

import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.EquippedTool
import com.example.data.ScreenOrientationMode
import com.example.ui.AppScreen
import com.example.ui.ArchivesScreen
import com.example.ui.ChapterSelectScreen
import com.example.ui.GamePlayScreen
import com.example.ui.HorrorViewModel
import com.example.ui.MainMenuScreen
import com.example.ui.ProtagonistSelectScreen
import com.example.ui.SettingsScreen
import com.example.ui.StalkerDossierScreen
import com.example.ui.theme.CorridorDreadTheme

class MainActivity : ComponentActivity() {

    private val viewModel: HorrorViewModel by viewModels()
    private val heldKeys = HashSet<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        configureCutoutFullscreen()
        enableImmersivePortrait()

        setContent {
            CorridorDreadTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(state.settings.screenOrientation) {
                    requestedOrientation = when (state.settings.screenOrientation) {
                        ScreenOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        ScreenOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        ScreenOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_FULL_USER
                    }
                }

                // Keep screen awake ONLY during active live gameplay (never waste battery in menus/pause)
                val keepScreenAwake = state.screen == AppScreen.PLAYING &&
                    !state.isPaused &&
                    !state.showBriefingOverlay &&
                    !state.hud.died &&
                    !state.hud.escaped
                LaunchedEffect(keepScreenAwake) {
                    if (keepScreenAwake) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                when (state.screen) {
                    AppScreen.MAIN_MENU -> MainMenuScreen(
                        settings = state.settings,
                        progress = state.progress,
                        textureVersion = state.customTextureVersion,
                        onUpdateSettings = {
                            viewModel.playUiClick()
                            viewModel.updateSettings(it)
                        },
                        onPlayClick = {
                            viewModel.playUiClick()
                            viewModel.startRecommendedLevel()
                        },
                        onSelectLevel = { level ->
                            viewModel.playUiClick()
                            viewModel.startLevel(level)
                        },
                        onProtagonistClick = {
                            viewModel.playUiClick()
                            viewModel.navigateTo(AppScreen.PROTAGONIST_SELECT)
                        },
                        onChaptersClick = {
                            viewModel.playUiClick()
                            viewModel.navigateTo(AppScreen.CHAPTER_SELECT)
                        },
                        onDossierClick = {
                            viewModel.playUiClick()
                            viewModel.navigateTo(AppScreen.STALKER_DOSSIER)
                        },
                        onArchivesClick = {
                            viewModel.playUiClick()
                            viewModel.navigateTo(AppScreen.ARCHIVES)
                        },
                        onSettingsClick = {
                            viewModel.playUiClick()
                            viewModel.navigateTo(AppScreen.SETTINGS)
                        }
                    )
                    AppScreen.PROTAGONIST_SELECT -> ProtagonistSelectScreen(
                        settings = state.settings,
                        progress = state.progress,
                        onUpdate = {
                            viewModel.playUiClick()
                            viewModel.updateSettings(it)
                        },
                        onBack = {
                            viewModel.playUiClick()
                            viewModel.navigateTo(AppScreen.MAIN_MENU)
                        }
                    )
                    AppScreen.CHAPTER_SELECT -> ChapterSelectScreen(
                        settings = state.settings,
                        progress = state.progress,
                        textureVersion = state.customTextureVersion,
                        onSelectLevel = { level ->
                            viewModel.playUiClick()
                            viewModel.startLevel(level)
                        },
                        onBack = {
                            viewModel.playUiClick()
                            viewModel.navigateTo(AppScreen.MAIN_MENU)
                        }
                    )
                    AppScreen.STALKER_DOSSIER -> StalkerDossierScreen(
                        settings = state.settings,
                        textureVersion = state.customTextureVersion,
                        onUpdateSettings = {
                            viewModel.playUiClick()
                            viewModel.updateSettings(it)
                        },
                        onKillerTextureChanged = {
                            viewModel.notifyKillerTextureUpdated()
                        },
                        onHuntKiller = { level ->
                            viewModel.playUiClick()
                            viewModel.startLevel(level)
                        },
                        onBack = {
                            viewModel.playUiClick()
                            viewModel.navigateTo(AppScreen.MAIN_MENU)
                        }
                    )
                    AppScreen.ARCHIVES -> ArchivesScreen(
                        progress = state.progress,
                        onBack = {
                            viewModel.playUiClick()
                            viewModel.navigateTo(AppScreen.MAIN_MENU)
                        }
                    )
                    AppScreen.SETTINGS -> SettingsScreen(
                        settings = state.settings,
                        onUpdate = { viewModel.updateSettings(it) },
                        onBack = {
                            viewModel.playUiClick()
                            viewModel.navigateTo(AppScreen.MAIN_MENU)
                        }
                    )
                    AppScreen.PLAYING -> GamePlayScreen(
                        state = state,
                        simulation = viewModel.simulation,
                        onBeginAfterBriefing = {
                            viewModel.playUiClick()
                            viewModel.beginAfterBriefing()
                        },
                        onDismissTutorial = {
                            viewModel.playUiClick()
                            viewModel.markTutorialSeen()
                        },
                        onPause = {
                            viewModel.playUiClick()
                            viewModel.pauseGame()
                        },
                        onResume = {
                            viewModel.playUiClick()
                            viewModel.resumeGame()
                        },
                        onOpenSettings = {
                            viewModel.playUiClick()
                            viewModel.openInGameSettings()
                        },
                        onCloseSettings = {
                            viewModel.playUiClick()
                            viewModel.closeInGameSettings()
                        },
                        onUpdateSettings = { viewModel.updateSettings(it) },
                        onRetry = {
                            viewModel.playUiClick()
                            viewModel.retryLevel()
                        },
                        onNextLevel = {
                            viewModel.playUiClick()
                            viewModel.startNextLevel()
                        },
                        onExitToMenu = {
                            viewModel.playUiClick()
                            viewModel.navigateTo(AppScreen.MAIN_MENU)
                        }
                    )
                }
            }
        }
    }

    /**
     * Hardware Keyboard FPS Controls (WASD/Arrows Move, Shift Sprint, Ctrl/C Crouch,
     * Space Jump, E Interact/Door, L Lock Door, B Barricade Door, F Flashlight, N Night Vision,
     * Q Strobe, H Medkit, G Flare, ESC Pause/Back).
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val state = viewModel.uiState.value
        if (state.screen != AppScreen.PLAYING || state.showBriefingOverlay) {
            return super.onKeyDown(keyCode, event)
        }
        if (event?.repeatCount == 0 && keyCode == KeyEvent.KEYCODE_ESCAPE) {
            when {
                state.inGameSettingsOpen -> viewModel.closeInGameSettings()
                state.hud.equipmentWheelOpen -> viewModel.simulation.toggleEquipmentWheel()
                state.hud.activeDocument != null -> viewModel.simulation.dismissDocumentModal()
                state.isPaused -> viewModel.resumeGame()
                else -> {
                    clearHeldKeyboardMovement()
                    viewModel.pauseGame()
                }
            }
            return true
        }
        if (state.isPaused || state.inGameSettingsOpen || state.hud.activeDocument != null || state.hud.died || state.hud.escaped) {
            return super.onKeyDown(keyCode, event)
        }
        if (event?.repeatCount == 0) {
            when (keyCode) {
                KeyEvent.KEYCODE_SPACE -> {
                    if (state.hud.isHiding) {
                        heldKeys.add(keyCode)
                        syncKeyboardMovement()
                    } else {
                        viewModel.simulation.triggerJump()
                    }
                    return true
                }
                KeyEvent.KEYCODE_C, KeyEvent.KEYCODE_CTRL_LEFT -> { viewModel.simulation.toggleCrouch(); return true }
                KeyEvent.KEYCODE_E -> { viewModel.simulation.triggerContextAction(); return true }
                KeyEvent.KEYCODE_L -> { viewModel.simulation.triggerDoorLockToggle(); return true }
                KeyEvent.KEYCODE_B -> { viewModel.simulation.triggerDoorBarricade(); return true }
                KeyEvent.KEYCODE_F -> { viewModel.simulation.toggleFlashlight(); return true }
                KeyEvent.KEYCODE_N -> { viewModel.simulation.toggleNightVision(); return true }
                KeyEvent.KEYCODE_T -> { viewModel.simulation.triggerStrobeBurst(); return true }
                KeyEvent.KEYCODE_H -> { viewModel.simulation.useMedkit(); return true }
                KeyEvent.KEYCODE_G -> { viewModel.simulation.throwDecoyFlare(); return true }
                KeyEvent.KEYCODE_V -> { viewModel.simulation.toggleCameraMode(); return true }
                KeyEvent.KEYCODE_TAB -> { viewModel.simulation.toggleEquipmentWheel(); return true }
                KeyEvent.KEYCODE_U, KeyEvent.KEYCODE_ENTER -> { viewModel.simulation.useActiveTool(); return true }
                KeyEvent.KEYCODE_1 -> { viewModel.simulation.selectTool(EquippedTool.FLASHLIGHT); return true }
                KeyEvent.KEYCODE_2 -> { viewModel.simulation.selectTool(EquippedTool.FLARE_REVOLVER); return true }
                KeyEvent.KEYCODE_3 -> { viewModel.simulation.selectTool(EquippedTool.BINOCULARS); return true }
                KeyEvent.KEYCODE_4 -> { viewModel.simulation.selectTool(EquippedTool.MEDKIT); return true }
                KeyEvent.KEYCODE_5 -> { viewModel.simulation.selectTool(EquippedTool.DECOY_BOTTLE); return true }
                KeyEvent.KEYCODE_6 -> { viewModel.simulation.selectTool(EquippedTool.TASER); return true }
                KeyEvent.KEYCODE_7 -> { viewModel.simulation.selectTool(EquippedTool.SHOTGUN_SALT); return true }
            }
        }
        if (keyCode in setOf(
                KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_D,
                KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_R, KeyEvent.KEYCODE_SPACE,
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT
            )
        ) {
            heldKeys.add(keyCode)
            syncKeyboardMovement()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (heldKeys.remove(keyCode)) {
            syncKeyboardMovement()
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun clearHeldKeyboardMovement() {
        heldKeys.clear()
        viewModel.simulation.clearMovementInputs()
    }

    private fun syncKeyboardMovement() {
        var fwd = 0f
        var right = 0f
        if (KeyEvent.KEYCODE_W in heldKeys || KeyEvent.KEYCODE_DPAD_UP in heldKeys) fwd += 1f
        if (KeyEvent.KEYCODE_S in heldKeys || KeyEvent.KEYCODE_DPAD_DOWN in heldKeys) fwd -= 1f
        if (KeyEvent.KEYCODE_D in heldKeys || KeyEvent.KEYCODE_DPAD_RIGHT in heldKeys) right += 1f
        if (KeyEvent.KEYCODE_A in heldKeys || KeyEvent.KEYCODE_DPAD_LEFT in heldKeys) right -= 1f
        viewModel.simulation.moveForwardInput = fwd
        viewModel.simulation.moveRightInput = right
        viewModel.simulation.sprintHeld = KeyEvent.KEYCODE_SHIFT_LEFT in heldKeys || KeyEvent.KEYCODE_SHIFT_RIGHT in heldKeys
        var peek = 0f
        if (KeyEvent.KEYCODE_Q in heldKeys) peek -= 1f
        if (KeyEvent.KEYCODE_R in heldKeys) peek += 1f
        viewModel.simulation.peekInput = peek
        viewModel.simulation.holdBreathHeld = KeyEvent.KEYCODE_SPACE in heldKeys
    }

    private fun configureCutoutFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val attrs = window.attributes
            attrs.layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            window.attributes = attrs
        }
    }

    private fun enableImmersivePortrait() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enableImmersivePortrait()
        }
    }

    override fun onPause() {
        super.onPause()
        clearHeldKeyboardMovement()
        viewModel.onAppPause()
    }

    override fun onResume() {
        super.onResume()
        enableImmersivePortrait()
        viewModel.onAppResume()
    }
}
