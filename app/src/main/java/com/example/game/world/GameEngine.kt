package com.example.game.world

import com.example.game.model.AABB
import com.example.game.model.DialogueChoice
import com.example.game.model.DialogueNode
import com.example.game.model.EndingEvaluator
import com.example.game.model.GameSettings
import com.example.game.model.HudSnapshot
import com.example.game.model.InteractableObject
import com.example.game.model.InteractableType
import com.example.game.model.LoreNote
import com.example.game.model.NoiseEvent
import com.example.game.model.SaveData
import com.example.game.model.StoryFlag
import com.example.game.model.Vec3
import com.example.game.story.StoryRepository
import com.example.game.story.TrustManager
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

sealed class GameUiEvent {
    data class OpenNote(val note: LoreNote) : GameUiEvent()
    data class OpenDialogue(val dialogue: DialogueNode) : GameUiEvent()
    data object OpenBedroomPuzzle : GameUiEvent()
    data class AutoSaveRequested(val saveData: SaveData) : GameUiEvent()
    data class PlaySfx(val sfx: SoundEffect) : GameUiEvent()
    data object TriggerHaptic : GameUiEvent()
}

enum class SoundEffect {
    FLASHLIGHT_CLICK,
    PICKUP,
    DOOR_UNLOCK,
    DOOR_LOCKED,
    FOOTSTEP_LILY,
    FOOTSTEP_WATCHER,
    MABEL_GLITCH_VOICE,
    PUZZLE_DIAL,
    HIDE_RUSTLE,
    WATCHER_STING
}

class GameEngine(
    private val onUiEvent: (GameUiEvent) -> Unit
) {
    val world: VerticalSliceWorldData = VerticalSliceLevelBuilder.build()
    val watcherAI: WatcherAI = WatcherAI(world.watcherWaypoints)
    val trustManager: TrustManager = TrustManager()

    // Player (Lily) transform & movement
    var lilyPos: Vec3 = Vec3(-2.3f, 0f, -1.8f)
        private set
    var lilyYaw: Float = 0.55f // radians; 0 = +Z, PI/2 = +X
        private set
    var lilyPitch: Float = -0.04f
        private set

    // Mabel transform & possession mode
    var mabelPos: Vec3 = world.mabelDefaultPos
        private set
    var mabelYaw: Float = 0.25f
        private set
    var isMabelControlled: Boolean = false
        private set
    private var mabelEyePitch: Float = 0f

    // Player physical state
    var isCrouching: Boolean = false
        private set
    var isHiding: Boolean = false
        private set
    private var activeHidingSpot: InteractableObject? = null
    var stamina: Float = 1.0f
        private set
    var currentEyeHeight: Float = LILY_STAND_EYE_Y
        private set
    var headBobPhase: Float = 0f
        private set
    var walkSpeedFactor: Float = 0f
        private set

    // Flashlight controller
    var hasFlashlight: Boolean = false
        private set
    var flashlightOn: Boolean = false
        private set
    var flashlightBattery: Float = 0.85f
        private set
    var flashlightFlickerMultiplier: Float = 1.0f
        private set

    // Story & Progression
    val storyFlags: MutableSet<StoryFlag> = mutableSetOf()
    val inventory: MutableSet<String> = mutableSetOf()
    val discoveredNotes: MutableSet<String> = mutableSetOf()
    val unlockedChapters: MutableSet<Int> = mutableSetOf(1)
    var currentChapterId: Int = 1
        private set
    var currentCheckpointFa: String = "اتاق خواب — بیداری"
        private set
    var isCaught: Boolean = false
        private set
    var isSliceCompleted: Boolean = false
        private set
    var isPaused: Boolean = false

    // Live inputs (written from UI touch thread, read on GL thread)
    @Volatile var inputMoveX: Float = 0f
    @Volatile var inputMoveY: Float = 0f // +1 forward, -1 backward
    @Volatile var inputRunning: Boolean = false
    @Volatile var settings: GameSettings = GameSettings()

    // Runtime visual/audio timers
    var elapsedTime: Float = 0f
        private set
    var watcherDangerLevel: Float = 0f
        private set
    private var lilyStepAccum: Float = 0f
    private var toastMessage: String? = null
    private var toastTimer: Float = 0f
    private var mabelWarningCooldown: Float = 0f
    private var mabelUnpromptedTurnDone: Boolean = false
    private var focusedInteractable: InteractableObject? = null

    private var lastCheckpointSave: SaveData = buildSaveData()

    fun startNewGame(startChapter: Int = 1) {
        resetWorldObjects()
        storyFlags.clear()
        inventory.clear()
        discoveredNotes.clear()
        trustManager.reset(TrustManager.DEFAULT_TRUST)
        isMabelControlled = false
        isHiding = false
        activeHidingSpot = null
        isCrouching = false
        isCaught = false
        isSliceCompleted = false
        isPaused = false
        stamina = 1.0f
        flashlightBattery = 0.85f
        mabelPos = world.mabelDefaultPos
        mabelYaw = 0.25f
        mabelUnpromptedTurnDone = false
        watcherAI.reset(active = false)

        if (startChapter >= 2) {
            // Direct Chapter 2 start (when unlocked)
            hasFlashlight = true
            flashlightOn = true
            storyFlags.addAll(
                listOf(
                    StoryFlag.FOUND_FLASHLIGHT,
                    StoryFlag.MET_MABEL,
                    StoryFlag.SOLVED_BOX_PUZZLE,
                    StoryFlag.UNLOCKED_BEDROOM_DOOR,
                    StoryFlag.HEARD_HALLWAY_STEPS
                )
            )
            world.interactables["item_flashlight"] = world.interactables["item_flashlight"]!!.copy(isActive = false)
            world.interactables["puzzle_bedroom_box"] = world.interactables["puzzle_bedroom_box"]!!.copy(isActive = false)
            world.doors[VerticalSliceLevelBuilder.BEDROOM_DOOR_ID]?.let {
                it.isUnlocked = true
                it.openProgress = 1f
            }
            lilyPos = Vec3(0.0f, 0f, 3.0f)
            lilyYaw = 0f
            lilyPitch = 0f
            currentChapterId = 2
            currentCheckpointFa = "ورودی راهروی تاریک"
            unlockedChapters.add(2)
            showToast("فصل دوم: راهروهای تاریک — به صداها گوش بده...")
        } else {
            hasFlashlight = false
            flashlightOn = false
            lilyPos = Vec3(-2.3f, 0f, -1.8f)
            lilyYaw = 0.55f
            lilyPitch = -0.04f
            currentChapterId = 1
            currentCheckpointFa = "اتاق خواب — بیداری"
            showToast("سرت سنگین است... روی میز کنار تخت به دنبال چراغ‌قوه بگرد.")
        }

        currentEyeHeight = LILY_STAND_EYE_Y
        lastCheckpointSave = buildSaveData()
    }

    fun loadFromSave(save: SaveData) {
        resetWorldObjects()
        storyFlags.clear()
        storyFlags.addAll(save.storyFlags)
        inventory.clear()
        inventory.addAll(save.inventory)
        discoveredNotes.clear()
        discoveredNotes.addAll(save.discoveredNotes)
        unlockedChapters.clear()
        unlockedChapters.addAll(save.unlockedChapters.ifEmpty { setOf(1) })
        trustManager.reset(save.trustScore)

        lilyPos = save.playerPos
        lilyYaw = save.playerYaw
        lilyPitch = 0f
        hasFlashlight = save.hasFlashlight
        flashlightOn = save.hasFlashlight && save.flashlightBattery > 0.02f
        flashlightBattery = save.flashlightBattery.coerceIn(0f, 1f)
        currentChapterId = save.chapterId
        currentCheckpointFa = save.checkpointNameFa
        isMabelControlled = false
        isHiding = false
        activeHidingSpot = null
        isCrouching = false
        isCaught = false
        isSliceCompleted = StoryFlag.ENTERED_LIBRARY in storyFlags
        isPaused = false

        // Sync world object active state from flags & inventory
        if (hasFlashlight) {
            deactivateInteractable("item_flashlight")
        }
        if (StoryFlag.SOLVED_BOX_PUZZLE in storyFlags) {
            deactivateInteractable("puzzle_bedroom_box")
        }
        if (StoryFlag.UNLOCKED_BEDROOM_DOOR in storyFlags) {
            world.doors[VerticalSliceLevelBuilder.BEDROOM_DOOR_ID]?.let {
                it.isUnlocked = true
                it.openProgress = 1f
            }
            deactivateInteractable("interact_door_bedroom")
        }
        if (StoryFlag.FOUND_LIBRARY_KEY in storyFlags) {
            deactivateInteractable("key_library")
        }
        if (StoryFlag.ENTERED_LIBRARY in storyFlags) {
            world.doors[VerticalSliceLevelBuilder.LIBRARY_DOOR_ID]?.let {
                it.isUnlocked = true
                it.openProgress = 1f
            }
        }

        watcherAI.reset(active = StoryFlag.SAW_WATCHER in storyFlags && !isSliceCompleted)
        lastCheckpointSave = save
    }

    fun reloadLastCheckpoint() {
        loadFromSave(lastCheckpointSave)
        showToast("بازگشت به آخرین نقطه ذخیره: $currentCheckpointFa")
    }

    fun applyLookDelta(deltaX: Float, deltaY: Float) {
        if (isPaused || isCaught || isSliceCompleted) return
        val sens = 0.0042f * settings.cameraSensitivity
        val ySign = if (settings.invertY) -1f else 1f
        if (isMabelControlled) {
            mabelYaw -= deltaX * sens
            mabelEyePitch = (mabelEyePitch - deltaY * sens * ySign).coerceIn(-0.95f, 0.85f)
        } else {
            lilyYaw -= deltaX * sens
            lilyPitch = (lilyPitch - deltaY * sens * ySign).coerceIn(-1.15f, 1.05f)
        }
    }

    fun toggleFlashlight() {
        if (!hasFlashlight || isMabelControlled) {
            if (!hasFlashlight) showToast("هنوز چراغ‌قوه را پیدا نکرده‌ای.")
            return
        }
        if (flashlightBattery <= 0.01f) {
            flashlightOn = false
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.FLASHLIGHT_CLICK))
            showToast("باتری چراغ‌قوه تمام شده! دنبال باتری یدکی بگرد.")
            return
        }
        flashlightOn = !flashlightOn
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.FLASHLIGHT_CLICK))
    }

    fun toggleCrouchOrExitHide() {
        if (isMabelControlled) return
        if (isHiding) {
            exitHidingSpot()
            return
        }
        isCrouching = !isCrouching
    }

    fun toggleMabelPossession() {
        if (isCaught || isSliceCompleted || isHiding) return
        if (isMabelControlled) {
            exitMabelPossession()
        } else if (canPossessMabelNow()) {
            enterMabelPossession()
        } else if (StoryFlag.MET_MABEL in storyFlags) {
            // Calling Mabel when not at a vent gives a subtle story hint
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.MABEL_GLITCH_VOICE))
            onUiEvent(GameUiEvent.OpenDialogue(StoryRepository.mabelHallwayDialogue(trustManager.currentMood())))
        } else {
            showToast("ابتدا با میبل در اتاق خواب صحبت کن.")
        }
    }

    fun canPossessMabelNow(): Boolean {
        if (isMabelControlled) return true
        val vent = world.interactables["vent_mabel_gap"] ?: return false
        return lilyPos.distanceToXZ(vent.position) <= 2.6f && StoryFlag.MET_MABEL in storyFlags
    }

    private fun enterMabelPossession() {
        isMabelControlled = true
        isCrouching = false
        mabelPos = world.mabelVentSpawnPos
        mabelYaw = -(PI.toFloat() / 2f) // Facing -X straight into the crawl vent
        mabelEyePitch = -0.05f
        storyFlags.add(StoryFlag.USED_MABEL_VENT)
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.MABEL_GLITCH_VOICE))
        showToast("کنترل میبل فعال شد — از شکاف عبور کن و نشانه‌های سرخ را ببین.")
    }

    fun exitMabelPossession() {
        if (!isMabelControlled) return
        isMabelControlled = false
        lilyPos = world.lilyVentReturnPos
        // Return Mabel visually near Lily or chair
        mabelPos = Vec3(-1.85f, 0f, 9.2f)
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.MABEL_GLITCH_VOICE))
        showToast("کنترل به الی بازگشت.")
    }

    fun interactWithFocused() {
        if (isPaused || isCaught || isSliceCompleted) return
        if (isHiding) {
            exitHidingSpot()
            return
        }
        val target = focusedInteractable ?: return
        when (target.type) {
            InteractableType.FLASHLIGHT -> {
                hasFlashlight = true
                flashlightOn = true
                storyFlags.add(StoryFlag.FOUND_FLASHLIGHT)
                deactivateInteractable(target.id)
                onUiEvent(GameUiEvent.PlaySfx(SoundEffect.PICKUP))
                onUiEvent(GameUiEvent.TriggerHaptic)
                showToast("چراغ‌قوه برنجی برداشته شد. اکنون اتاق روشن‌تر است.")
                saveCheckpoint("اتاق خواب — یافتن چراغ‌قوه")
            }

            InteractableType.MIRROR -> {
                storyFlags.add(StoryFlag.SAW_MIRROR_BANDAGE)
                onUiEvent(GameUiEvent.OpenDialogue(StoryRepository.mirrorReflectionDialogue))
            }

            InteractableType.MABEL -> {
                onUiEvent(GameUiEvent.PlaySfx(SoundEffect.MABEL_GLITCH_VOICE))
                if (StoryFlag.MET_MABEL !in storyFlags) {
                    storyFlags.add(StoryFlag.MET_MABEL)
                    onUiEvent(GameUiEvent.OpenDialogue(StoryRepository.mabelFirstDialogue()))
                } else {
                    onUiEvent(GameUiEvent.OpenDialogue(StoryRepository.mabelHallwayDialogue(trustManager.currentMood())))
                }
            }

            InteractableType.NOTE -> {
                val noteId = target.noteId ?: return
                val note = StoryRepository.notes[noteId] ?: return
                discoveredNotes.add(noteId)
                if (noteId == "note_bedroom_diary") storyFlags.add(StoryFlag.READ_BEDROOM_NOTE)
                if (noteId == "note_mabel_origin") storyFlags.add(StoryFlag.READ_MABEL_ORIGIN_NOTE)
                onUiEvent(GameUiEvent.PlaySfx(SoundEffect.PICKUP))
                onUiEvent(GameUiEvent.OpenNote(note))
            }

            InteractableType.PUZZLE_BOX -> {
                onUiEvent(GameUiEvent.OpenBedroomPuzzle)
            }

            InteractableType.BATTERY -> {
                flashlightBattery = (flashlightBattery + 0.55f).coerceAtMost(1.0f)
                deactivateInteractable(target.id)
                onUiEvent(GameUiEvent.PlaySfx(SoundEffect.PICKUP))
                onUiEvent(GameUiEvent.TriggerHaptic)
                showToast("باتری یدکی جایگزین شد.")
            }

            InteractableType.HIDING_WARDROBE, InteractableType.HIDING_BED -> {
                enterHidingSpot(target)
            }

            InteractableType.MABEL_VENT -> {
                if (StoryFlag.MET_MABEL !in storyFlags) {
                    showToast("شکاف خیلی باریک است... شاید عروسک بتواند رد شود.")
                } else {
                    enterMabelPossession()
                }
            }

            InteractableType.KEY -> {
                if (target.id == "key_library") {
                    inventory.add("key_library")
                    storyFlags.add(StoryFlag.FOUND_LIBRARY_KEY)
                    deactivateInteractable(target.id)
                    onUiEvent(GameUiEvent.PlaySfx(SoundEffect.PICKUP))
                    onUiEvent(GameUiEvent.TriggerHaptic)
                    showToast("کلید برنجی کتابخانه برداشته شد! اکنون به الی برگرد.")
                    saveCheckpoint("راهرو — یافتن کلید کتابخانه")
                }
            }

            InteractableType.DOOR -> {
                handleDoorInteraction(target)
            }
        }
    }

    fun onBedroomPuzzleSolved() {
        if (StoryFlag.SOLVED_BOX_PUZZLE in storyFlags) return
        storyFlags.add(StoryFlag.SOLVED_BOX_PUZZLE)
        inventory.add("key_bedroom")
        deactivateInteractable("puzzle_bedroom_box")
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.PICKUP))
        onUiEvent(GameUiEvent.TriggerHaptic)
        showToast("قفل جعبه باز شد! کلید بلوطی اتاق خواب را برداشتی.")
        saveCheckpoint("اتاق خواب — یافتن کلید در")
    }

    fun onDialogueChoiceSelected(choice: DialogueChoice) {
        trustManager.applyDelta(choice.trustDelta, "choice:${choice.id}")
        choice.grantedFlag?.let { storyFlags.add(it) }
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.MABEL_GLITCH_VOICE))
        showToast(choice.mabelReplyFa)
        saveCheckpoint(currentCheckpointFa)
    }

    private fun handleDoorInteraction(target: InteractableObject) {
        val doorId = target.doorId ?: return
        val door = world.doors[doorId] ?: return
        if (door.isUnlocked) return

        val required = door.requiredKeyId
        if (required !in inventory) {
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.DOOR_LOCKED))
            val msg = if (doorId == VerticalSliceLevelBuilder.BEDROOM_DOOR_ID) {
                "در قفل است. کلید اتاق را در جعبهٔ روی میز پیدا کن."
            } else {
                "درِ کتابخانه قفل است. از میبل برای عبور از دریچهٔ باریک راهرو کمک بگیر."
            }
            showToast(msg)
            return
        }

        door.isUnlocked = true
        deactivateInteractable(target.id)
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.DOOR_UNLOCK))
        onUiEvent(GameUiEvent.TriggerHaptic)
        emitNoise(target.position, radius = 7.5f, loudness = 0.8f)

        if (doorId == VerticalSliceLevelBuilder.BEDROOM_DOOR_ID) {
            storyFlags.add(StoryFlag.UNLOCKED_BEDROOM_DOOR)
            storyFlags.add(StoryFlag.HEARD_HALLWAY_STEPS)
            currentChapterId = 2
            unlockedChapters.add(2)
            showToast("در باز شد... صدای قدم‌های سنگین از انتهای راهرو می‌آید!")
            saveCheckpoint("ورودی راهروی تاریک")
        } else if (doorId == VerticalSliceLevelBuilder.LIBRARY_DOOR_ID) {
            storyFlags.add(StoryFlag.ENTERED_LIBRARY)
            isSliceCompleted = true
            watcherAI.isActive = false
            unlockedChapters.add(3)
            saveCheckpoint("دروازه کتابخانه — پایان نسخه اول")
        }
    }

    private fun enterHidingSpot(spot: InteractableObject) {
        val inside = spot.hidingInsidePos ?: return
        isHiding = true
        activeHidingSpot = spot
        lilyPos = inside
        lilyYaw = spot.hidingLookYaw
        lilyPitch = 0f
        if (watcherAI.isActive && watcherDangerLevel > 0.25f) {
            storyFlags.add(StoryFlag.HID_FROM_WATCHER)
        }
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.HIDE_RUSTLE))
        showToast("نفس‌ات را حبس کن... (${spot.titleFa})")
    }

    private fun exitHidingSpot() {
        val spot = activeHidingSpot
        isHiding = false
        activeHidingSpot = null
        if (spot?.hidingExitPos != null) {
            lilyPos = spot.hidingExitPos
        }
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.HIDE_RUSTLE))
    }

    fun emitNoise(pos: Vec3, radius: Float, loudness: Float) {
        watcherAI.onNoiseHeard(NoiseEvent(pos, radius, loudness))
    }

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        elapsedTime += dt

        if (toastTimer > 0f) {
            toastTimer -= dt
            if (toastTimer <= 0f) toastMessage = null
        }

        if (isPaused || isCaught || isSliceCompleted) return

        // Animate unlocked doors swinging smoothly open
        world.doors.values.forEach { door ->
            if (door.isUnlocked && door.openProgress < 1f) {
                door.openProgress = (door.openProgress + dt * 1.45f).coerceAtMost(1f)
            }
        }

        // Subtle eerie Mabel unprompted head turn when Lily looks away in bedroom
        if (!isMabelControlled && StoryFlag.MET_MABEL in storyFlags && !mabelUnpromptedTurnDone) {
            val toMabelX = mabelPos.x - lilyPos.x
            val toMabelZ = mabelPos.z - lilyPos.z
            val lookDot = sin(lilyYaw) * toMabelX + cos(lilyYaw) * toMabelZ
            if (lookDot < -0.5f && lilyPos.z > -1.0f) {
                mabelYaw = atan2(lilyPos.x - mabelPos.x, lilyPos.z - mabelPos.z)
                mabelUnpromptedTurnDone = true
            }
        }

        // Update Flashlight battery & low-battery cinematic flicker
        updateFlashlight(dt)

        // Update Movement & Collision
        val activeColliders = collectActiveColliders()
        if (isMabelControlled) {
            updateMabelMovement(dt, activeColliders)
        } else if (!isHiding) {
            updateLilyMovement(dt, activeColliders)
        } else {
            walkSpeedFactor = 0f
            val targetH = if (activeHidingSpot?.type == InteractableType.HIDING_BED) 0.48f else 1.15f
            currentEyeHeight += (targetH - currentEyeHeight) * minOf(1f, dt * 8f)
        }

        // Trigger THE WATCHER dramatic first appearance when stepping into hallway
        if (!watcherAI.isActive && !isMabelControlled && lilyPos.z >= 3.55f) {
            watcherAI.reset(active = true)
            storyFlags.add(StoryFlag.SAW_WATCHER)
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.WATCHER_STING))
            onUiEvent(GameUiEvent.TriggerHaptic)
            showToast("سایه‌ای بلندقد در انتهای راهرو حرکت کرد! بی‌صدا باش یا در کمد مخفی شو.")
        }

        // Update Watcher AI
        val aiResult = watcherAI.update(
            dt = dt,
            playerPos = lilyPos,
            playerIsHiding = isHiding,
            playerFlashlightOn = flashlightOn,
            playerIsMabel = isMabelControlled,
            solidColliders = activeColliders
        )
        watcherDangerLevel = aiResult.dangerLevel
        if (watcherAI.didStepThisFrame && aiResult.distanceToPlayer < 14f) {
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.FOOTSTEP_WATCHER))
        }

        // Mabel contextual proximity warning (reliability governed by TrustManager!)
        if (mabelWarningCooldown > 0f) mabelWarningCooldown -= dt
        if (watcherAI.isActive && aiResult.dangerLevel > 0.62f && mabelWarningCooldown <= 0f && !isHiding) {
            mabelWarningCooldown = 14f
            if (trustManager.isWarningReliable()) {
                showToast("میبل: «هیس! نزدیک شده... سریع توی کمد قایم شو!»")
            } else {
                showToast("میبل: «خِش... نترس، فقط صدای باد است... یا شاید نه؟»")
            }
        }

        if (aiResult.caughtPlayer) {
            isCaught = true
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.WATCHER_STING))
            onUiEvent(GameUiEvent.TriggerHaptic)
        }

        // Update focused interactable
        focusedInteractable = findFocusedInteractable()
    }

    private fun updateFlashlight(dt: Float) {
        if (flashlightOn && hasFlashlight && !isMabelControlled) {
            flashlightBattery = (flashlightBattery - dt * 0.0045f).coerceAtLeast(0f)
            if (flashlightBattery <= 0f) {
                flashlightOn = false
                flashlightFlickerMultiplier = 0f
                showToast("باتری چراغ‌قوه تمام شد.")
            } else if (flashlightBattery < 0.18f) {
                val wave = sin(elapsedTime * 27f) * sin(elapsedTime * 11.3f)
                flashlightFlickerMultiplier = if (wave > 0.55f) 0.25f else 0.92f
            } else {
                flashlightFlickerMultiplier = 1.0f
            }
        } else {
            flashlightFlickerMultiplier = 0f
        }
    }

    private fun updateLilyMovement(dt: Float, colliders: List<AABB>) {
        val targetEyeY = if (isCrouching) LILY_CROUCH_EYE_Y else LILY_STAND_EYE_Y
        currentEyeHeight += (targetEyeY - currentEyeHeight) * minOf(1f, dt * 8f)

        val mag = sqrt(inputMoveX * inputMoveX + inputMoveY * inputMoveY)
        if (mag < 0.06f) {
            walkSpeedFactor = 0f
            stamina = (stamina + dt * 0.22f).coerceAtMost(1f)
            return
        }

        val normX = inputMoveX / maxOf(mag, 1f)
        val normY = inputMoveY / maxOf(mag, 1f)
        val canRun = inputRunning && !isCrouching && stamina > 0.08f
        val speed = when {
            canRun -> LILY_RUN_SPEED
            isCrouching -> LILY_CROUCH_SPEED
            else -> LILY_WALK_SPEED
        }

        if (canRun) {
            stamina = (stamina - dt * 0.28f).coerceAtLeast(0f)
        } else {
            stamina = (stamina + dt * 0.18f).coerceAtMost(1f)
        }

        val sinY = sin(lilyYaw)
        val cosY = cos(lilyYaw)
        // Forward is (sin(yaw), cos(yaw)), Right is (-cos(yaw), sin(yaw)) in our right-handed camera
        val moveWorldX = (sinY * normY - cosY * normX) * speed * dt
        val moveWorldZ = (cosY * normY + sinY * normX) * speed * dt

        lilyPos = moveWithSlidingCollision(lilyPos, moveWorldX, moveWorldZ, LILY_RADIUS, colliders, isMabel = false)

        walkSpeedFactor = (speed / LILY_RUN_SPEED).coerceIn(0.2f, 1f)
        headBobPhase += dt * (if (canRun) 11.5f else 7.2f)
        lilyStepAccum += dt * speed
        if (lilyStepAccum >= 1.05f) {
            lilyStepAccum = 0f
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.FOOTSTEP_LILY))
            val noiseRadius = when {
                canRun -> 9.2f
                isCrouching -> 0.8f
                else -> 2.8f
            }
            emitNoise(lilyPos, radius = noiseRadius, loudness = if (canRun) 1.0f else 0.35f)
        }
    }

    private fun updateMabelMovement(dt: Float, colliders: List<AABB>) {
        currentEyeHeight += (MABEL_EYE_Y - currentEyeHeight) * minOf(1f, dt * 10f)
        val mag = sqrt(inputMoveX * inputMoveX + inputMoveY * inputMoveY)
        if (mag < 0.06f) {
            walkSpeedFactor = 0f
            return
        }
        val normX = inputMoveX / maxOf(mag, 1f)
        val normY = inputMoveY / maxOf(mag, 1f)
        val sinY = sin(mabelYaw)
        val cosY = cos(mabelYaw)
        val moveWorldX = (sinY * normY - cosY * normX) * MABEL_SPEED * dt
        val moveWorldZ = (cosY * normY + sinY * normX) * MABEL_SPEED * dt

        val next = moveWithSlidingCollision(mabelPos, moveWorldX, moveWorldZ, MABEL_RADIUS, colliders, isMabel = true)
        // Keep Mabel safely bounded inside the vent alcove & hallway vent entry so player never gets lost
        mabelPos = Vec3(
            x = next.x.coerceIn(-4.95f, -1.15f),
            y = 0f,
            z = next.z.coerceIn(8.35f, 11.20f)
        )
        walkSpeedFactor = 0.45f
        headBobPhase += dt * 8.5f
    }

    /**
     * Smooth axis-separated sliding collision against all solid AABBs.
     * Prevents player from getting stuck in corners or passing through walls.
     */
    fun moveWithSlidingCollision(
        current: Vec3,
        dx: Float,
        dz: Float,
        radius: Float,
        colliders: List<AABB>,
        isMabel: Boolean
    ): Vec3 {
        var newX = current.x + dx
        var newZ = current.z

        if (collidesAny(newX, newZ, radius, colliders, isMabel)) {
            newX = current.x
        }
        newZ = current.z + dz
        if (collidesAny(newX, newZ, radius, colliders, isMabel)) {
            newZ = current.z
        }
        return Vec3(newX, current.y, newZ)
    }

    private fun collidesAny(
        x: Float,
        z: Float,
        radius: Float,
        colliders: List<AABB>,
        isMabel: Boolean
    ): Boolean {
        for (box in colliders) {
            if (isMabel && !box.blocksMabel) continue
            if (box.intersectsCircleXZ(x, z, radius)) return true
        }
        return false
    }

    fun collectActiveColliders(): List<AABB> {
        val list = ArrayList<AABB>(world.staticColliders.size + world.doors.size)
        list.addAll(world.staticColliders)
        for (door in world.doors.values) {
            if (!door.isUnlocked || door.openProgress < 0.7f) {
                list.add(door.closedCollider)
            }
        }
        return list
    }

    private fun findFocusedInteractable(): InteractableObject? {
        if (isHiding) return null
        val actorPos = if (isMabelControlled) mabelPos else lilyPos
        val actorYaw = if (isMabelControlled) mabelYaw else lilyYaw
        val fwdX = sin(actorYaw)
        val fwdZ = cos(actorYaw)

        var best: InteractableObject? = null
        var bestScore = Float.MAX_VALUE

        for (obj in world.interactables.values) {
            if (!obj.isActive) continue
            if (isMabelControlled && obj.lilyOnly) continue
            if (!isMabelControlled && obj.mabelOnly) continue

            val dist = actorPos.distanceToXZ(obj.position)
            if (dist > obj.interactRadius) continue

            val dx = obj.position.x - actorPos.x
            val dz = obj.position.z - actorPos.z
            val len = maxOf(sqrt(dx * dx + dz * dz), 0.001f)
            val dot = (dx / len) * fwdX + (dz / len) * fwdZ
            if (dot < 0.30f && dist > 0.9f) continue

            val score = dist - dot * 0.65f
            if (score < bestScore) {
                bestScore = score
                best = obj
            }
        }
        return best
    }

    fun cameraPosition(): Vec3 {
        val bobOffset = if (walkSpeedFactor > 0.05f && !isHiding) {
            sin(headBobPhase) * (if (isMabelControlled) 0.018f else 0.042f) * walkSpeedFactor
        } else 0f
        return if (isMabelControlled) {
            Vec3(mabelPos.x, currentEyeHeight + bobOffset, mabelPos.z)
        } else {
            Vec3(lilyPos.x, currentEyeHeight + bobOffset, lilyPos.z)
        }
    }

    fun cameraYaw(): Float = if (isMabelControlled) mabelYaw else lilyYaw
    fun cameraPitch(): Float = if (isMabelControlled) mabelEyePitch else lilyPitch

    fun activeFlashlightIntensity(): Float {
        if (isMabelControlled) return 0.42f // Subtle eerie ambient eye glow for Mabel
        if (!hasFlashlight || !flashlightOn) return 0f
        return (1.25f * flashlightFlickerMultiplier).coerceAtLeast(0f)
    }

    fun snapshotHud(): HudSnapshot {
        val invLabels = inventory.map { id ->
            when (id) {
                "key_bedroom" -> "کلید اتاق خواب"
                "key_library" -> "کلید کتابخانه"
                else -> id
            }
        }
        val objective = when {
            isSliceCompleted -> "به درِ کتابخانه رسیدی — نسخه آزمایشی فاز ۱ تکمیل شد."
            StoryFlag.FOUND_LIBRARY_KEY in storyFlags -> "به انتهای راهرو برو و درِ کتابخانه را باز کن."
            isMabelControlled -> "از شکاف عبور کن، نشانه‌های سرخ را دنبال کن و کلید کتابخانه را بردار."
            StoryFlag.UNLOCKED_BEDROOM_DOOR in storyFlags -> "در راهروی تاریک از ناظر پنهان شو و راهی برای باز کردن درِ کتابخانه بیاب."
            "key_bedroom" in inventory -> "با کلید بلوطی، درِ اتاق خواب را باز کن."
            StoryFlag.MET_MABEL in storyFlags -> "میز تحریر را بررسی کن و قفل جعبه برنجی را بگشا."
            hasFlashlight -> "اتاق را بگرد؛ با میبل روی صندلی صحبت کن و به آینه نگاه بینداز."
            else -> "روی میز کنار تخت به دنبال چراغ‌قوه بگرد."
        }
        val chapterTitle = if (currentChapterId == 1) "مرحله اول: بیداری" else "مرحله دوم: راهروهای تاریک"
        val endingPreview = if (isSliceCompleted) {
            EndingEvaluator.evaluate(trustManager.score, storyFlags, discoveredNotes.size)
        } else null

        return HudSnapshot(
            chapterTitleFa = chapterTitle,
            objectiveFa = objective,
            hasFlashlight = hasFlashlight,
            flashlightOn = flashlightOn,
            batteryLevel = flashlightBattery,
            stamina = stamina,
            isCrouching = isCrouching,
            isHiding = isHiding,
            hidingSpotNameFa = activeHidingSpot?.titleFa ?: "",
            isMabelControlled = isMabelControlled,
            canPossessMabelHere = canPossessMabelNow(),
            mabelStatusHintFa = if (StoryFlag.MET_MABEL in storyFlags) trustManager.currentMood().statusHintFa else "",
            mabelEyePulse = if (watcherDangerLevel > 0.35f) watcherDangerLevel else 0.15f,
            focusedInteractable = focusedInteractable,
            watcherDangerLevel = watcherDangerLevel,
            watcherStateDebug = watcherAI.state,
            watcherActive = watcherAI.isActive,
            toastMessageFa = toastMessage,
            inventoryNamesFa = invLabels,
            isCaught = isCaught,
            isSliceCompleted = isSliceCompleted,
            endingPreview = endingPreview
        )
    }

    fun buildSaveData(): SaveData = SaveData(
        saveVersion = SaveData.CURRENT_SAVE_VERSION,
        chapterId = currentChapterId,
        checkpointNameFa = currentCheckpointFa,
        playerPos = lilyPos,
        playerYaw = lilyYaw,
        flashlightBattery = flashlightBattery,
        hasFlashlight = hasFlashlight,
        trustScore = trustManager.score,
        storyFlags = storyFlags.toSet(),
        inventory = inventory.toSet(),
        discoveredNotes = discoveredNotes.toSet(),
        unlockedChapters = unlockedChapters.toSet(),
        timestampMillis = System.currentTimeMillis()
    )

    private fun saveCheckpoint(labelFa: String) {
        currentCheckpointFa = labelFa
        val data = buildSaveData()
        lastCheckpointSave = data
        onUiEvent(GameUiEvent.AutoSaveRequested(data))
    }

    private fun showToast(messageFa: String) {
        toastMessage = messageFa
        toastTimer = 5.2f
    }

    private fun deactivateInteractable(id: String) {
        world.interactables[id]?.let {
            world.interactables[id] = it.copy(isActive = false)
        }
    }

    private fun resetWorldObjects() {
        val fresh = VerticalSliceLevelBuilder.build()
        world.doors.clear()
        world.doors.putAll(fresh.doors)
        world.interactables.clear()
        world.interactables.putAll(fresh.interactables)
    }

    companion object {
        const val LILY_STAND_EYE_Y = 1.32f
        const val LILY_CROUCH_EYE_Y = 0.72f
        const val MABEL_EYE_Y = 0.42f
        const val LILY_WALK_SPEED = 2.15f
        const val LILY_RUN_SPEED = 3.55f
        const val LILY_CROUCH_SPEED = 1.25f
        const val MABEL_SPEED = 1.65f
        const val LILY_RADIUS = 0.32f
        const val MABEL_RADIUS = 0.18f
    }
}
