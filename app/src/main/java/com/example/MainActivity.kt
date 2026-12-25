package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.CompanionScreen
import com.example.ui.screens.ControlsGuideScreen
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.TheLostEyeTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
            val hud by viewModel.hudState.collectAsStateWithLifecycle()
            val overlays by viewModel.overlays.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val savedGame by viewModel.savedGame.collectAsStateWithLifecycle()

            TheLostEyeTheme(isRtl = settings.languageFa) {
                BackHandler(enabled = screen != AppScreen.MAIN_MENU) {
                    viewModel.navigateBack()
                }

                val isFa = settings.languageFa

                when (screen) {
                    AppScreen.MAIN_MENU -> MainMenuScreen(
                        isFa = isFa,
                        savedGame = savedGame,
                        onToggleLanguage = { viewModel.toggleLanguage() },
                        onStartNewGame = { chapter -> viewModel.startNewGame(chapter) },
                        onContinueGame = { viewModel.continueSavedGame() },
                        onOpenCompanion = { viewModel.openCompanion() },
                        onOpenSettings = { viewModel.openSettings(AppScreen.MAIN_MENU) },
                        onOpenControls = { viewModel.openControlsGuide() },
                        onOpenAbout = { viewModel.openAbout() },
                        onExitApp = { finish() }
                    )

                    AppScreen.PLAYING -> GamePlayScreen(
                        engine = viewModel.engine,
                        hud = hud,
                        settings = settings,
                        overlays = overlays,
                        onHudSnapshot = { viewModel.onHudSnapshotFromRenderer(it) },
                        onTogglePause = { viewModel.togglePauseMenu() },
                        onDismissOverlays = { viewModel.dismissOverlays() },
                        onDialogueChoice = { viewModel.selectDialogueChoice(it) },
                        onPuzzleDialClick = { viewModel.playPuzzleDialClick() },
                        onSubmitPuzzleCode = { viewModel.submitBedroomPuzzleCode(it) },
                        onSubmitLibrarySequence = { viewModel.submitLibraryPuzzleSequence(it) },
                        onReloadCheckpoint = { viewModel.reloadLastCheckpoint() },
                        onOpenSettings = { viewModel.openSettings(AppScreen.PLAYING) },
                        onOpenCompanion = { viewModel.openCompanion() },
                        onReplaySlice = { viewModel.startNewGame(1) },
                        onReturnMainMenu = { viewModel.returnToMainMenu() }
                    )

                    AppScreen.COMPANION -> CompanionScreen(
                        isFa = isFa,
                        savedGame = savedGame,
                        onBack = { viewModel.navigateBack() },
                        onLaunchGame = { viewModel.continueSavedGame() },
                        onOpenSettings = { viewModel.openSettings(AppScreen.COMPANION) }
                    )

                    AppScreen.SETTINGS -> SettingsScreen(
                        settings = settings,
                        onUpdateSettings = { viewModel.updateSettings(it) },
                        onResetSave = { viewModel.resetSaveData() },
                        onBack = { viewModel.navigateBack() }
                    )

                    AppScreen.CONTROLS_GUIDE -> ControlsGuideScreen(
                        isFa = isFa,
                        onBack = { viewModel.navigateBack() }
                    )

                    AppScreen.ABOUT -> AboutScreen(
                        isFa = isFa,
                        onBack = { viewModel.navigateBack() }
                    )
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppBackgrounded()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppForegrounded()
    }
}
