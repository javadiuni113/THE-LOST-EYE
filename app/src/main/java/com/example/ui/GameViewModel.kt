package com.example.ui

import android.app.Application
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameStorageRepository
import com.example.game.audio.HorrorAudioEngine
import com.example.game.model.DialogueChoice
import com.example.game.model.DialogueNode
import com.example.game.model.GameSettings
import com.example.game.model.HudSnapshot
import com.example.game.model.LoreNote
import com.example.game.model.SaveData
import com.example.game.story.StoryRepository
import com.example.game.world.GameEngine
import com.example.game.world.GameUiEvent
import com.example.game.world.SoundEffect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    MAIN_MENU,
    PLAYING,
    COMPANION,
    SETTINGS,
    CONTROLS_GUIDE,
    ABOUT
}

data class GameOverlayState(
    val activeNote: LoreNote? = null,
    val activeDialogue: DialogueNode? = null,
    val isPuzzleOpen: Boolean = false,
    val isLibraryPuzzleOpen: Boolean = false,
    val isPauseMenuOpen: Boolean = false
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = GameStorageRepository(application.applicationContext)
    val audioEngine = HorrorAudioEngine()

    private val _currentScreen = MutableStateFlow(AppScreen.MAIN_MENU)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _hudState = MutableStateFlow(HudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    private val _overlays = MutableStateFlow(GameOverlayState())
    val overlays: StateFlow<GameOverlayState> = _overlays.asStateFlow()

    private var returnScreenAfterSettings: AppScreen = AppScreen.MAIN_MENU

    val settings: StateFlow<GameSettings> = storage.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, GameSettings())

    val savedGame: StateFlow<SaveData?> = storage.saveDataFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val engine: GameEngine = GameEngine { event -> handleEngineEvent(event) }

    init {
        viewModelScope.launch {
            settings.collect { latest ->
                engine.settings = latest
                audioEngine.settings = latest
            }
        }
        audioEngine.start()
    }

    private fun handleEngineEvent(event: GameUiEvent) {
        when (event) {
            is GameUiEvent.OpenNote -> {
                engine.isPaused = true
                _overlays.update { it.copy(activeNote = event.note) }
            }
            is GameUiEvent.OpenDialogue -> {
                engine.isPaused = true
                _overlays.update { it.copy(activeDialogue = event.dialogue) }
            }
            is GameUiEvent.OpenBedroomPuzzle -> {
                engine.isPaused = true
                _overlays.update { it.copy(isPuzzleOpen = true) }
            }
            is GameUiEvent.OpenLibraryPuzzle -> {
                engine.isPaused = true
                _overlays.update { it.copy(isLibraryPuzzleOpen = true) }
            }
            is GameUiEvent.AutoSaveRequested -> {
                viewModelScope.launch {
                    storage.writeSave(event.saveData)
                }
            }
            is GameUiEvent.PlaySfx -> {
                audioEngine.playSfx(event.sfx)
            }
            is GameUiEvent.TriggerHaptic -> {
                triggerLightHaptic()
            }
        }
    }

    fun onHudSnapshotFromRenderer(snapshot: HudSnapshot) {
        _hudState.value = snapshot
        audioEngine.watcherDangerLevel = snapshot.watcherDangerLevel
    }

    fun startNewGame(chapterId: Int = 1) {
        engine.startNewGame(chapterId)
        _overlays.value = GameOverlayState()
        _hudState.value = engine.snapshotHud()
        audioEngine.isInGameplay = true
        _currentScreen.value = AppScreen.PLAYING
        viewModelScope.launch {
            storage.writeSave(engine.buildSaveData())
        }
    }

    fun continueSavedGame() {
        val save = savedGame.value
        if (save != null) {
            engine.loadFromSave(save)
        } else {
            engine.startNewGame(1)
        }
        _overlays.value = GameOverlayState()
        _hudState.value = engine.snapshotHud()
        audioEngine.isInGameplay = true
        _currentScreen.value = AppScreen.PLAYING
    }

    fun openCompanion() {
        audioEngine.isInGameplay = false
        _currentScreen.value = AppScreen.COMPANION
    }

    fun openSettings(from: AppScreen = _currentScreen.value) {
        returnScreenAfterSettings = from
        if (from == AppScreen.PLAYING) {
            engine.isPaused = true
        }
        _currentScreen.value = AppScreen.SETTINGS
    }

    fun openControlsGuide() {
        _currentScreen.value = AppScreen.CONTROLS_GUIDE
    }

    fun openAbout() {
        _currentScreen.value = AppScreen.ABOUT
    }

    fun navigateBack() {
        when (_currentScreen.value) {
            AppScreen.SETTINGS -> {
                _currentScreen.value = returnScreenAfterSettings
                if (returnScreenAfterSettings == AppScreen.PLAYING) {
                    engine.isPaused = _overlays.value.isPauseMenuOpen
                }
            }
            AppScreen.PLAYING -> {
                if (hasOpenOverlay()) {
                    dismissOverlays()
                } else {
                    togglePauseMenu()
                }
            }
            AppScreen.COMPANION, AppScreen.CONTROLS_GUIDE, AppScreen.ABOUT -> {
                audioEngine.isInGameplay = false
                _currentScreen.value = AppScreen.MAIN_MENU
            }
            AppScreen.MAIN_MENU -> Unit
        }
    }

    fun returnToMainMenu() {
        val save = engine.buildSaveData()
        viewModelScope.launch { storage.writeSave(save) }
        engine.isPaused = true
        _overlays.value = GameOverlayState()
        audioEngine.isInGameplay = false
        _currentScreen.value = AppScreen.MAIN_MENU
    }

    fun togglePauseMenu() {
        val next = !_overlays.value.isPauseMenuOpen
        _overlays.update { it.copy(isPauseMenuOpen = next) }
        engine.isPaused = next
    }

    fun dismissOverlays() {
        _overlays.value = GameOverlayState()
        engine.isPaused = false
        _hudState.value = engine.snapshotHud()
    }

    private fun hasOpenOverlay(): Boolean {
        val o = _overlays.value
        return o.activeNote != null || o.activeDialogue != null || o.isPuzzleOpen || o.isLibraryPuzzleOpen || o.isPauseMenuOpen
    }

    fun selectDialogueChoice(choice: DialogueChoice) {
        engine.onDialogueChoiceSelected(choice)
        _overlays.update { it.copy(activeDialogue = null) }
        engine.isPaused = false
        _hudState.value = engine.snapshotHud()
    }

    fun playPuzzleDialClick() {
        audioEngine.playSfx(SoundEffect.PUZZLE_DIAL)
    }

    fun submitBedroomPuzzleCode(code: String): Boolean {
        return if (code == StoryRepository.BEDROOM_BOX_CODE) {
            engine.onBedroomPuzzleSolved()
            _overlays.update { it.copy(isPuzzleOpen = false) }
            engine.isPaused = false
            _hudState.value = engine.snapshotHud()
            true
        } else {
            audioEngine.playSfx(SoundEffect.DOOR_LOCKED)
            false
        }
    }

    fun submitLibraryPuzzleSequence(sequence: List<String>): Boolean {
        return if (sequence == StoryRepository.LIBRARY_BOOK_SEQUENCE) {
            engine.onLibraryPuzzleSolved()
            _overlays.update { it.copy(isLibraryPuzzleOpen = false) }
            engine.isPaused = false
            _hudState.value = engine.snapshotHud()
            true
        } else {
            audioEngine.playSfx(SoundEffect.DOOR_LOCKED)
            false
        }
    }

    fun reloadLastCheckpoint() {
        engine.reloadLastCheckpoint()
        _overlays.value = GameOverlayState()
        _hudState.value = engine.snapshotHud()
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val updated = transform(settings.value)
        engine.settings = updated
        audioEngine.settings = updated
        _hudState.value = engine.snapshotHud()
        viewModelScope.launch {
            storage.saveSettings(updated)
        }
    }

    fun toggleLanguage() {
        updateSettings { it.copy(languageFa = !it.languageFa) }
    }

    fun resetSaveData() {
        viewModelScope.launch {
            storage.clearSave()
        }
    }

    fun onAppBackgrounded() {
        audioEngine.stop()
        if (_currentScreen.value == AppScreen.PLAYING) {
            engine.isPaused = true
        }
    }

    fun onAppForegrounded() {
        audioEngine.start()
        if (_currentScreen.value == AppScreen.PLAYING && !hasOpenOverlay()) {
            engine.isPaused = false
        }
    }

    private fun triggerLightHaptic() {
        if (!settings.value.vibrationEnabled) return
        val ctx = getApplication<Application>().applicationContext
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = ctx.getSystemService(VibratorManager::class.java)
                manager?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(38L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = ctx.getSystemService(Vibrator::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(38L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(38L)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.stop()
    }
}
