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
    data object OpenLibraryPuzzle : GameUiEvent()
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

enum class HandActionKind {
    NONE,
    REACH_PICKUP,
    TURN_LOCK,
    PULL_LEVER,
    OPEN_DOOR
}

class GameEngine(
    private val onUiEvent: (GameUiEvent) -> Unit
) {
    val world: VerticalSliceWorldData = VerticalSliceLevelBuilder.build()
    val watcherAI: WatcherAI = WatcherAI(world.hallwayZone)
    val trustManager: TrustManager = TrustManager()

    // Player (Lily) transform & movement
    var lilyPos: Vec3 = Vec3(-3.0f, 0f, -2.1f)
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

    // Grounded movement physics, camera roll & first-person hand motion
    var velX: Float = 0f
        private set
    var velZ: Float = 0f
        private set
    var cameraRollDeg: Float = 0f
        private set
    var handSwayYaw: Float = 0f
        private set
    var handSwayPitch: Float = 0f
        private set
    var handReachProgress: Float = 0f
        private set
    var handActionKind: HandActionKind = HandActionKind.NONE
        private set
    private var lookTurnRateAccum: Float = 0f

    // Real-time articulated head tracking for Mabel & The Watcher
    var mabelHeadYawOffsetDeg: Float = 0f
        private set
    var mabelHeadPitchDeg: Float = 0f
        private set
    var watcherHeadYawOffsetDeg: Float = 0f
        private set

    // Physical 3D interactive prop animations
    var bedroomBoxOpenProgress: Float = 0f
        private set
    var libraryBooksPressedProgress: Float = 0f
        private set
    var phonographSpinAngle: Float = 0f
        private set
    var isPhonographPlaying: Boolean = false
        private set
    var fuseLeverProgress: Float = 0f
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

    // Story & Progression across all 6 Chapters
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
        flashlightBattery = 0.90f
        mabelPos = world.mabelDefaultPos
        mabelYaw = 0.25f
        mabelUnpromptedTurnDone = false
        velX = 0f
        velZ = 0f
        cameraRollDeg = 0f
        handSwayYaw = 0f
        handSwayPitch = 0f
        handReachProgress = 0f
        handActionKind = HandActionKind.NONE
        lookTurnRateAccum = 0f
        mabelHeadYawOffsetDeg = 0f
        mabelHeadPitchDeg = 0f
        watcherHeadYawOffsetDeg = 0f
        bedroomBoxOpenProgress = 0f
        libraryBooksPressedProgress = 0f
        phonographSpinAngle = 0f
        isPhonographPlaying = false
        fuseLeverProgress = 0f
        watcherAI.configureZone(world.hallwayZone, active = false)

        fun unlockDoorImmediate(doorId: String, interactId: String) {
            world.doors[doorId]?.let {
                it.isUnlocked = true
                it.openProgress = 1f
            }
            deactivateInteractable(interactId)
        }

        val ch = startChapter.coerceIn(1, 6)
        currentChapterId = ch
        for (c in 1..ch) unlockedChapters.add(c)

        if (ch >= 2) {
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
            deactivateInteractable("item_flashlight")
            deactivateInteractable("puzzle_bedroom_box")
            bedroomBoxOpenProgress = 1f
            unlockDoorImmediate(VerticalSliceLevelBuilder.BEDROOM_DOOR_ID, "interact_door_bedroom")
        }
        if (ch >= 3) {
            storyFlags.addAll(listOf(StoryFlag.SAW_WATCHER, StoryFlag.USED_MABEL_VENT, StoryFlag.FOUND_LIBRARY_KEY, StoryFlag.ENTERED_LIBRARY))
            deactivateInteractable("key_library")
            unlockDoorImmediate(VerticalSliceLevelBuilder.LIBRARY_DOOR_ID, "interact_door_library")
        }
        if (ch >= 4) {
            storyFlags.addAll(listOf(StoryFlag.SOLVED_LIBRARY_PUZZLE, StoryFlag.UNLOCKED_BASEMENT_DOOR))
            deactivateInteractable("puzzle_library_books")
            libraryBooksPressedProgress = 1f
            unlockDoorImmediate(VerticalSliceLevelBuilder.BASEMENT_DOOR_ID, "interact_door_basement")
        }
        if (ch >= 5) {
            storyFlags.addAll(listOf(StoryFlag.RESTORED_BASEMENT_POWER, StoryFlag.UNLOCKED_DOLL_ROOM_DOOR))
            deactivateInteractable("item_fuse_1")
            deactivateInteractable("item_fuse_2")
            deactivateInteractable("obj_fuse_panel")
            fuseLeverProgress = 1f
            unlockDoorImmediate(VerticalSliceLevelBuilder.DOLL_ROOM_DOOR_ID, "interact_door_doll_room")
            mabelPos = world.mabelDollRoomPos
            mabelYaw = PI.toFloat()
        }
        if (ch >= 6) {
            storyFlags.addAll(listOf(StoryFlag.DOLL_ROOM_CHOICE_MADE, StoryFlag.UNLOCKED_FOYER_DOOR))
            deactivateInteractable("npc_mabel_doll_room")
            unlockDoorImmediate(VerticalSliceLevelBuilder.FOYER_DOOR_ID, "interact_door_foyer")
            mabelPos = world.mabelFoyerPos
            mabelYaw = PI.toFloat()
        }

        when (ch) {
            1 -> {
                hasFlashlight = false
                flashlightOn = false
                lilyPos = Vec3(-3.0f, 0f, -2.1f)
                lilyYaw = 0.55f
                lilyPitch = -0.04f
                currentCheckpointFa = "اتاق خواب — بیداری"
                showToast(tr("سرت سنگین است... روی میز کنار تخت به دنبال چراغ‌قوه بگرد.", "Your head aches... look for a flashlight on the bedside nightstand."))
            }
            2 -> {
                lilyPos = Vec3(0.0f, 0f, 4.1f)
                lilyYaw = 0f
                lilyPitch = 0f
                currentCheckpointFa = "ورودی راهروی تاریک"
                showToast(tr("مرحله دوم: راهروهای تاریک — به صداها گوش بده...", "Chapter 2: The Hallways — Listen closely to the dark..."))
            }
            3 -> {
                lilyPos = Vec3(0.0f, 0f, 22.3f)
                lilyYaw = 0f
                lilyPitch = 0f
                currentCheckpointFa = "ورودی کتابخانه بزرگ"
                showToast(tr("مرحله سوم: کتابخانه — گرامافون و دفترچه روی میز مطالعه را بررسی کن.", "Chapter 3: The Library — Inspect the phonograph and ledger on the study desk."))
            }
            4 -> {
                lilyPos = Vec3(0.0f, 0f, 32.2f)
                lilyYaw = 0f
                lilyPitch = 0f
                currentCheckpointFa = "زیرزمین نمور"
                showToast(tr("مرحله چهارم: زیرزمین — دو فیوز سرامیکی پیدا کن و برق تابلو را وصل کن.", "Chapter 4: The Basement — Find 2 ceramic fuses and restore breaker power."))
            }
            5 -> {
                lilyPos = Vec3(0.0f, 0f, 43.2f)
                lilyYaw = 0f
                lilyPitch = 0f
                currentCheckpointFa = "ورودی اتاق عروسک‌ها"
                showToast(tr("مرحله پنجم: اتاق عروسک‌ها — شش عروسک ساکت به تو خیره شده‌اند...", "Chapter 5: The Doll Room — Six silent dolls watch from the shelves..."))
            }
            else -> {
                lilyPos = Vec3(0.0f, 0f, 53.2f)
                lilyYaw = 0f
                lilyPitch = 0f
                currentCheckpointFa = "سرسرای بزرگ خروجی"
                watcherAI.configureZone(world.foyerZone, active = true)
                showToast(tr("مرحله ششم: حقیقت نهایی — از میان ستون‌ها به درهای خروجی برس!", "Chapter 6: The Final Truth — Slip past The Watcher to the Grand Exit Doors!"))
            }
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
        currentChapterId = save.chapterId.coerceIn(1, 6)
        currentCheckpointFa = save.checkpointNameFa
        isMabelControlled = false
        isHiding = false
        activeHidingSpot = null
        isCrouching = false
        isCaught = false
        isSliceCompleted = StoryFlag.GAME_COMPLETED in storyFlags
        isPaused = false
        velX = 0f
        velZ = 0f
        cameraRollDeg = 0f
        handSwayYaw = 0f
        handSwayPitch = 0f
        handReachProgress = 0f
        handActionKind = HandActionKind.NONE
        lookTurnRateAccum = 0f
        bedroomBoxOpenProgress = if (StoryFlag.SOLVED_BOX_PUZZLE in storyFlags) 1f else 0f
        libraryBooksPressedProgress = if (StoryFlag.SOLVED_LIBRARY_PUZZLE in storyFlags) 1f else 0f
        isPhonographPlaying = StoryFlag.HEARD_LIBRARY_RECORDING in storyFlags
        fuseLeverProgress = if (StoryFlag.RESTORED_BASEMENT_POWER in storyFlags) 1f else 0f

        // Sync world state from flags & inventory
        if (hasFlashlight) deactivateInteractable("item_flashlight")
        if (StoryFlag.SOLVED_BOX_PUZZLE in storyFlags) deactivateInteractable("puzzle_bedroom_box")
        if (StoryFlag.UNLOCKED_BEDROOM_DOOR in storyFlags) {
            world.doors[VerticalSliceLevelBuilder.BEDROOM_DOOR_ID]?.apply { isUnlocked = true; openProgress = 1f }
            deactivateInteractable("interact_door_bedroom")
        }
        if (StoryFlag.FOUND_LIBRARY_KEY in storyFlags) deactivateInteractable("key_library")
        if (StoryFlag.ENTERED_LIBRARY in storyFlags) {
            world.doors[VerticalSliceLevelBuilder.LIBRARY_DOOR_ID]?.apply { isUnlocked = true; openProgress = 1f }
            deactivateInteractable("interact_door_library")
        }
        if (StoryFlag.SOLVED_LIBRARY_PUZZLE in storyFlags) deactivateInteractable("puzzle_library_books")
        if (StoryFlag.UNLOCKED_BASEMENT_DOOR in storyFlags) {
            world.doors[VerticalSliceLevelBuilder.BASEMENT_DOOR_ID]?.apply { isUnlocked = true; openProgress = 1f }
            deactivateInteractable("interact_door_basement")
        }
        if ("item_fuse_1" in inventory || StoryFlag.RESTORED_BASEMENT_POWER in storyFlags) deactivateInteractable("item_fuse_1")
        if ("item_fuse_2" in inventory || StoryFlag.RESTORED_BASEMENT_POWER in storyFlags) deactivateInteractable("item_fuse_2")
        if (StoryFlag.RESTORED_BASEMENT_POWER in storyFlags) {
            deactivateInteractable("obj_fuse_panel")
            world.doors[VerticalSliceLevelBuilder.DOLL_ROOM_DOOR_ID]?.apply { isUnlocked = true; openProgress = 1f }
            deactivateInteractable("interact_door_doll_room")
        }
        if (StoryFlag.DOLL_ROOM_CHOICE_MADE in storyFlags) deactivateInteractable("npc_mabel_doll_room")
        if (StoryFlag.UNLOCKED_FOYER_DOOR in storyFlags) {
            world.doors[VerticalSliceLevelBuilder.FOYER_DOOR_ID]?.apply { isUnlocked = true; openProgress = 1f }
            deactivateInteractable("interact_door_foyer")
        }

        // Sync Mabel visual position and Watcher zone based on chapter
        when {
            currentChapterId >= 6 -> {
                mabelPos = world.mabelFoyerPos
                mabelYaw = PI.toFloat()
                watcherAI.configureZone(world.foyerZone, active = !isSliceCompleted)
            }
            currentChapterId == 5 -> {
                mabelPos = world.mabelDollRoomPos
                mabelYaw = PI.toFloat()
                watcherAI.configureZone(world.basementZone, active = false)
            }
            currentChapterId == 4 -> {
                mabelPos = world.mabelDollRoomPos
                mabelYaw = PI.toFloat()
                watcherAI.configureZone(world.basementZone, active = StoryFlag.RESTORED_BASEMENT_POWER in storyFlags)
            }
            currentChapterId == 3 -> {
                mabelPos = Vec3(-2.35f, 0f, 12.50f)
                watcherAI.configureZone(world.hallwayZone, active = false)
            }
            else -> {
                mabelPos = world.mabelDefaultPos
                watcherAI.configureZone(world.hallwayZone, active = StoryFlag.SAW_WATCHER in storyFlags && currentChapterId == 2)
            }
        }

        lastCheckpointSave = save
    }

    fun reloadLastCheckpoint() {
        loadFromSave(lastCheckpointSave)
        showToast(tr("بازگشت به آخرین نقطه ذخیره: $currentCheckpointFa", "Returned to last checkpoint: ${localizedCheckpoint(currentCheckpointFa)}"))
    }

    fun applyLookDelta(deltaX: Float, deltaY: Float) {
        if (isPaused || isCaught || isSliceCompleted) return
        val sens = 0.0042f * settings.cameraSensitivity
        val ySign = if (settings.invertY) -1f else 1f
        val dYaw = deltaX * sens
        val dPitch = deltaY * sens * ySign
        if (isMabelControlled) {
            mabelYaw -= dYaw
            mabelEyePitch = (mabelEyePitch - dPitch).coerceIn(-0.95f, 0.85f)
        } else {
            lilyYaw -= dYaw
            lilyPitch = (lilyPitch - dPitch).coerceIn(-1.15f, 1.05f)
            // Physical hand inertia lag & subtle turn roll
            handSwayYaw = (handSwayYaw + dYaw * 0.45f).coerceIn(-0.14f, 0.14f)
            handSwayPitch = (handSwayPitch + dPitch * 0.35f).coerceIn(-0.10f, 0.10f)
            lookTurnRateAccum = (lookTurnRateAccum + dYaw * 2.5f).coerceIn(-1.4f, 1.4f)
        }
    }

    fun triggerHandAction(kind: HandActionKind) {
        if (isMabelControlled) return
        handActionKind = kind
        handReachProgress = 0.01f
    }

    fun toggleFlashlight() {
        if (!hasFlashlight || isMabelControlled) {
            if (!hasFlashlight) showToast(tr("هنوز چراغ‌قوه را پیدا نکرده‌ای.", "You haven't found a flashlight yet."))
            return
        }
        if (flashlightBattery <= 0.01f) {
            flashlightOn = false
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.FLASHLIGHT_CLICK))
            showToast(tr("باتری چراغ‌قوه تمام شده! دنبال باتری یدکی بگرد.", "Flashlight battery depleted! Search for a spare battery."))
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
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.MABEL_GLITCH_VOICE))
            onUiEvent(GameUiEvent.OpenDialogue(StoryRepository.mabelHallwayDialogue(trustManager.currentMood())))
        } else {
            showToast(tr("ابتدا با میبل در اتاق خواب صحبت کن.", "Speak with Mabel in the bedroom first."))
        }
    }

    fun canPossessMabelNow(): Boolean {
        if (isMabelControlled) return true
        val vent = world.interactables["vent_mabel_gap"] ?: return false
        return lilyPos.distanceToXZ(vent.position) <= 2.9f && StoryFlag.MET_MABEL in storyFlags
    }

    private fun enterMabelPossession() {
        isMabelControlled = true
        isCrouching = false
        velX = 0f
        velZ = 0f
        mabelPos = world.mabelVentSpawnPos
        mabelYaw = -(PI.toFloat() / 2f) // Facing -X into the crawl vent
        mabelEyePitch = -0.05f
        storyFlags.add(StoryFlag.USED_MABEL_VENT)
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.MABEL_GLITCH_VOICE))
        showToast(tr("کنترل میبل فعال شد — از شکاف عبور کن و نشانه‌های سرخ را ببین.", "Mabel control active — crawl through the vent and follow the crimson runes."))
    }

    fun exitMabelPossession() {
        if (!isMabelControlled) return
        isMabelControlled = false
        velX = 0f
        velZ = 0f
        lilyPos = world.lilyVentReturnPos
        mabelPos = Vec3(-2.35f, 0f, 11.75f)
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.MABEL_GLITCH_VOICE))
        showToast(tr("کنترل به الی بازگشت.", "Control returned to Lily."))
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
                triggerHandAction(HandActionKind.REACH_PICKUP)
                onUiEvent(GameUiEvent.PlaySfx(SoundEffect.PICKUP))
                onUiEvent(GameUiEvent.TriggerHaptic)
                showToast(tr("چراغ‌قوه برنجی برداشته شد. اکنون اتاق روشن‌تر است.", "Picked up the brass flashlight. The room grows clearer."))
                saveCheckpoint("اتاق خواب — یافتن چراغ‌قوه")
            }

            InteractableType.MIRROR -> {
                storyFlags.add(StoryFlag.SAW_MIRROR_BANDAGE)
                triggerHandAction(HandActionKind.REACH_PICKUP)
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
                when (noteId) {
                    "note_bedroom_diary" -> storyFlags.add(StoryFlag.READ_BEDROOM_NOTE)
                    "note_mabel_origin" -> storyFlags.add(StoryFlag.READ_MABEL_ORIGIN_NOTE)
                    "note_library_symbols" -> storyFlags.add(StoryFlag.READ_LIBRARY_NOTE)
                    "note_basement_truth" -> storyFlags.add(StoryFlag.READ_BASEMENT_TRUTH)
                    "note_doll_room_past" -> storyFlags.add(StoryFlag.READ_DOLL_ROOM_NOTE)
                }
                triggerHandAction(HandActionKind.REACH_PICKUP)
                onUiEvent(GameUiEvent.PlaySfx(SoundEffect.PICKUP))
                onUiEvent(GameUiEvent.OpenNote(note))
            }

            InteractableType.PUZZLE_BOX -> {
                triggerHandAction(HandActionKind.TURN_LOCK)
                onUiEvent(GameUiEvent.OpenBedroomPuzzle)
            }

            InteractableType.AUDIO_RECORDER -> {
                storyFlags.add(StoryFlag.HEARD_LIBRARY_RECORDING)
                isPhonographPlaying = true
                triggerHandAction(HandActionKind.TURN_LOCK)
                onUiEvent(GameUiEvent.PlaySfx(SoundEffect.MABEL_GLITCH_VOICE))
                onUiEvent(GameUiEvent.OpenDialogue(StoryRepository.libraryPhonographDialogue()))
            }

            InteractableType.LIBRARY_PUZZLE -> {
                triggerHandAction(HandActionKind.REACH_PICKUP)
                onUiEvent(GameUiEvent.OpenLibraryPuzzle)
            }

            InteractableType.FUSE_ITEM -> {
                inventory.add(target.id)
                deactivateInteractable(target.id)
                triggerHandAction(HandActionKind.REACH_PICKUP)
                onUiEvent(GameUiEvent.PlaySfx(SoundEffect.PICKUP))
                onUiEvent(GameUiEvent.TriggerHaptic)
                val fuseCount = listOf("item_fuse_1", "item_fuse_2").count { it in inventory }
                showToast(
                    tr(
                        "فیوز سرامیکی برداشته شد ($fuseCount از ۲). آن را در تابلوی برق شمال‌شرقی زیرزمین نصب کن.",
                        "Ceramic Fuse collected ($fuseCount of 2). Install both in the North-East Breaker Panel."
                    )
                )
            }

            InteractableType.FUSE_PANEL -> {
                val hasBothFuses = "item_fuse_1" in inventory && "item_fuse_2" in inventory
                if (!hasBothFuses) {
                    triggerHandAction(HandActionKind.PULL_LEVER)
                    onUiEvent(GameUiEvent.PlaySfx(SoundEffect.DOOR_LOCKED))
                    val count = listOf("item_fuse_1", "item_fuse_2").count { it in inventory }
                    showToast(
                        tr(
                            "تابلوی برق بدون فیوز کار نمی‌کند ($count از ۲ فیوز پیدا شده). لوله‌های غرب و قفسهٔ شرق زیرزمین را بگرد.",
                            "Breaker panel missing fuses ($count of 2 found). Search the west pipes and east boiler shelf."
                        )
                    )
                } else {
                    inventory.remove("item_fuse_1")
                    inventory.remove("item_fuse_2")
                    inventory.add("power_restored")
                    storyFlags.add(StoryFlag.RESTORED_BASEMENT_POWER)
                    deactivateInteractable(target.id)
                    triggerHandAction(HandActionKind.PULL_LEVER)
                    // Unlock Doll Room door immediately and summon The Watcher into the Basement!
                    world.doors[VerticalSliceLevelBuilder.DOLL_ROOM_DOOR_ID]?.apply {
                        isUnlocked = true
                        handleTurnProgress = 1f
                    }
                    deactivateInteractable("interact_door_doll_room")
                    storyFlags.add(StoryFlag.UNLOCKED_DOLL_ROOM_DOOR)
                    watcherAI.configureZone(world.basementZone, active = true)
                    emitNoise(target.position, radius = 14f, loudness = 1.0f)
                    onUiEvent(GameUiEvent.PlaySfx(SoundEffect.DOOR_UNLOCK))
                    onUiEvent(GameUiEvent.PlaySfx(SoundEffect.WATCHER_STING))
                    onUiEvent(GameUiEvent.TriggerHaptic)
                    showToast(
                        tr(
                            "برق وصل شد و درِ اتاق عروسک‌ها باز شد! اما صدای ژنراتور «ناظر» را به زیرزمین کشاند—سریع فرار کن!",
                            "Power restored and Doll Room unlocked! Generator noise drew The Watcher into the Basement—run!"
                        )
                    )
                    saveCheckpoint("زیرزمین — وصل برق و فرار از ناظر")
                }
            }

            InteractableType.MABEL_DOLL_ROOM -> {
                onUiEvent(GameUiEvent.PlaySfx(SoundEffect.MABEL_GLITCH_VOICE))
                onUiEvent(GameUiEvent.OpenDialogue(StoryRepository.mabelDollRoomDialogue(trustManager.currentMood())))
            }

            InteractableType.MANOR_EXIT -> {
                triggerHandAction(HandActionKind.OPEN_DOOR)
                onUiEvent(GameUiEvent.PlaySfx(SoundEffect.MABEL_GLITCH_VOICE))
                val hasTruthClues = StoryFlag.READ_BASEMENT_TRUTH in storyFlags && StoryFlag.READ_DOLL_ROOM_NOTE in storyFlags
                onUiEvent(GameUiEvent.OpenDialogue(StoryRepository.finalManorExitDialogue(hasTruthClues)))
            }

            InteractableType.BATTERY -> {
                flashlightBattery = (flashlightBattery + 0.55f).coerceAtMost(1.0f)
                deactivateInteractable(target.id)
                triggerHandAction(HandActionKind.REACH_PICKUP)
                onUiEvent(GameUiEvent.PlaySfx(SoundEffect.PICKUP))
                onUiEvent(GameUiEvent.TriggerHaptic)
                showToast(tr("باتری یدکی جایگزین شد.", "Spare battery installed."))
            }

            InteractableType.HIDING_WARDROBE, InteractableType.HIDING_BED -> {
                enterHidingSpot(target)
            }

            InteractableType.MABEL_VENT -> {
                if (StoryFlag.MET_MABEL !in storyFlags) {
                    showToast(tr("شکاف خیلی باریک است... شاید عروسک بتواند رد شود.", "The gap is too narrow... maybe the doll can slip through."))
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
                    showToast(tr("کلید برنجی کتابخانه برداشته شد! اکنون به الی برگرد.", "Library Brass Key collected! Return control to Lily now."))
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
        triggerHandAction(HandActionKind.TURN_LOCK)
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.PICKUP))
        onUiEvent(GameUiEvent.TriggerHaptic)
        showToast(tr("قفل جعبه باز شد! کلید بلوطی اتاق خواب را برداشتی.", "Lockbox opened! You obtained the Bedroom Oak Key."))
        saveCheckpoint("اتاق خواب — یافتن کلید در")
    }

    fun onLibraryPuzzleSolved() {
        if (StoryFlag.SOLVED_LIBRARY_PUZZLE in storyFlags) return
        storyFlags.add(StoryFlag.SOLVED_LIBRARY_PUZZLE)
        inventory.add("key_basement")
        deactivateInteractable("puzzle_library_books")
        triggerHandAction(HandActionKind.PULL_LEVER)
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.PICKUP))
        onUiEvent(GameUiEvent.TriggerHaptic)
        showToast(tr("کتاب‌های نمادین به حرکت درآمدند! کلید آهنی زیرزمین را برداشتی.", "The arcane tomes shift! You obtained the Iron Basement Key."))
        saveCheckpoint("کتابخانه — یافتن کلید زیرزمین")
    }

    fun onDialogueChoiceSelected(choice: DialogueChoice) {
        trustManager.applyDelta(choice.trustDelta, "choice:${choice.id}")
        choice.grantedFlag?.let { storyFlags.add(it) }
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.MABEL_GLITCH_VOICE))
        showToast(choice.mabelReply(settings.languageFa))

        // Chapter 5 Doll Room choice grants the Foyer Key!
        if (choice.grantedFlag == StoryFlag.DOLL_ROOM_CHOICE_MADE) {
            inventory.add("key_foyer")
            deactivateInteractable("npc_mabel_doll_room")
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.PICKUP))
            onUiEvent(GameUiEvent.TriggerHaptic)
            saveCheckpoint("اتاق عروسک‌ها — کلید سرسرای خروجی")
            return
        }

        // Chapter 6 Grand Manor Exit Final Choice completes the 6-chapter game & unlocks an Ending!
        if (choice.grantedFlag == StoryFlag.FINAL_CHOICE_TAKE_MABEL ||
            choice.grantedFlag == StoryFlag.FINAL_CHOICE_LEAVE_MABEL ||
            choice.grantedFlag == StoryFlag.FINAL_CHOICE_DEMAND_TRUTH
        ) {
            storyFlags.add(StoryFlag.GAME_COMPLETED)
            isSliceCompleted = true
            watcherAI.isActive = false
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.DOOR_UNLOCK))
            onUiEvent(GameUiEvent.TriggerHaptic)
            saveCheckpoint("پایان عمارت — حقیقت نهایی")
            return
        }

        saveCheckpoint(currentCheckpointFa)
    }

    private fun handleDoorInteraction(target: InteractableObject) {
        val doorId = target.doorId ?: return
        val door = world.doors[doorId] ?: return
        if (door.isUnlocked) return

        val required = door.requiredKeyId
        if (required !in inventory) {
            door.handleTurnProgress = 0.65f
            triggerHandAction(HandActionKind.OPEN_DOOR)
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.DOOR_LOCKED))
            val msg = when (doorId) {
                VerticalSliceLevelBuilder.BEDROOM_DOOR_ID ->
                    tr("در قفل است. کلید اتاق را در جعبهٔ روی میز پیدا کن.", "Locked. Find the bedroom key inside the brass box on the desk.")
                VerticalSliceLevelBuilder.LIBRARY_DOOR_ID ->
                    tr("درِ کتابخانه قفل است. از میبل برای عبور از دریچهٔ باریک راهرو کمک بگیر.", "Library door is locked. Use Mabel to crawl through the narrow hallway vent.")
                VerticalSliceLevelBuilder.BASEMENT_DOOR_ID ->
                    tr("درِ زیرزمین قفل است. معمای سه‌نمادی کتاب‌ها را روی سکوی کتابخانه حل کن.", "Basement door is locked. Solve the 3-symbol book lectern puzzle in the Library.")
                VerticalSliceLevelBuilder.DOLL_ROOM_DOOR_ID ->
                    tr("قفل مغناطیسی بی‌برق است. دو فیوز سرامیکی پیدا کن و در تابلوی برق نصب کن.", "Magnetic lock unpowered. Install 2 ceramic fuses in the Basement Breaker Panel.")
                else ->
                    tr("درِ سرسرای خروجی قفل است. با میبل روی سکوی اتاق عروسک‌ها صحبت کن.", "Grand Foyer door is locked. Confront Mabel on the Doll Room pedestal.")
            }
            showToast(msg)
            return
        }

        door.isUnlocked = true
        door.handleTurnProgress = 1.0f
        triggerHandAction(HandActionKind.TURN_LOCK)
        deactivateInteractable(target.id)
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.DOOR_UNLOCK))
        onUiEvent(GameUiEvent.TriggerHaptic)
        emitNoise(target.position, radius = 8.0f, loudness = 0.85f)

        when (doorId) {
            VerticalSliceLevelBuilder.BEDROOM_DOOR_ID -> {
                storyFlags.add(StoryFlag.UNLOCKED_BEDROOM_DOOR)
                storyFlags.add(StoryFlag.HEARD_HALLWAY_STEPS)
                currentChapterId = 2
                unlockedChapters.add(2)
                showToast(tr("در باز شد... صدای قدم‌های سنگین از انتهای راهرو می‌آید!", "The door unlocks... heavy footsteps echo down the corridor!"))
                saveCheckpoint("ورودی راهروی تاریک")
            }
            VerticalSliceLevelBuilder.LIBRARY_DOOR_ID -> {
                storyFlags.add(StoryFlag.ENTERED_LIBRARY)
                currentChapterId = 3
                unlockedChapters.add(3)
                watcherAI.isActive = false
                showToast(tr("مرحله سوم: کتابخانه — درِ سنگین پشت سرت آرام گرفت. میز مطالعه را بگرد.", "Chapter 3: The Library — The hall grows quiet behind you. Inspect the study desk."))
                saveCheckpoint("ورودی کتابخانه بزرگ")
            }
            VerticalSliceLevelBuilder.BASEMENT_DOOR_ID -> {
                storyFlags.add(StoryFlag.UNLOCKED_BASEMENT_DOOR)
                currentChapterId = 4
                unlockedChapters.add(4)
                watcherAI.configureZone(world.basementZone, active = false)
                showToast(tr("مرحله چهارم: زیرزمین نمور — دو فیوز سرامیکی و پروندهٔ آزمایشگاه را پیدا کن.", "Chapter 4: The Damp Basement — Find 2 ceramic fuses and the lab dossier."))
                saveCheckpoint("زیرزمین نمور")
            }
            VerticalSliceLevelBuilder.FOYER_DOOR_ID -> {
                storyFlags.add(StoryFlag.UNLOCKED_FOYER_DOOR)
                currentChapterId = 6
                unlockedChapters.add(6)
                mabelPos = world.mabelFoyerPos
                mabelYaw = PI.toFloat()
                watcherAI.configureZone(world.foyerZone, active = true)
                onUiEvent(GameUiEvent.PlaySfx(SoundEffect.WATCHER_STING))
                showToast(tr("مرحله ششم: سرسرای خروجی! «ناظر» پشت ستون‌هاست—خودت را به درهای بزرگ برسان!", "Chapter 6: Grand Exit Foyer! The Watcher stalks the pillars—reach the Grand Doors!"))
                saveCheckpoint("سرسرای بزرگ خروجی")
            }
        }
    }

    private fun enterHidingSpot(spot: InteractableObject) {
        val inside = spot.hidingInsidePos ?: return
        isHiding = true
        activeHidingSpot = spot
        velX = 0f
        velZ = 0f
        lilyPos = inside
        lilyYaw = spot.hidingLookYaw
        lilyPitch = 0f
        // Swing hollow wardrobe doors open as Lily steps in, then close smoothly to a peek slit!
        world.wardrobes[spot.id]?.apply {
            openProgress = 0.96f
            targetOpen = 0.14f
        }
        triggerHandAction(HandActionKind.OPEN_DOOR)
        if (watcherAI.isActive && watcherDangerLevel > 0.25f) {
            storyFlags.add(StoryFlag.HID_FROM_WATCHER)
        }
        onUiEvent(GameUiEvent.PlaySfx(SoundEffect.HIDE_RUSTLE))
        showToast(tr("نفس‌ات را حبس کن... (${spot.titleFa})", "Hold your breath... (${spot.titleEn})"))
    }

    private fun exitHidingSpot() {
        val spot = activeHidingSpot
        isHiding = false
        activeHidingSpot = null
        velX = 0f
        velZ = 0f
        if (spot?.hidingExitPos != null) {
            lilyPos = spot.hidingExitPos
        }
        spot?.id?.let { id ->
            world.wardrobes[id]?.apply {
                openProgress = 0.96f
                targetOpen = 0f
            }
        }
        triggerHandAction(HandActionKind.OPEN_DOOR)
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

        // 1. Animate unlocked doors swinging smoothly open & doorknob twist returning
        world.doors.values.forEach { door ->
            if (door.handleTurnProgress > 0f) {
                door.handleTurnProgress = (door.handleTurnProgress - dt * 2.4f).coerceAtLeast(0f)
            }
            if (door.isUnlocked && door.openProgress < 1f) {
                door.openProgress = (door.openProgress + dt * 1.45f).coerceAtMost(1f)
            }
        }

        // 2. Animate hinged double doors on all 7 wardrobes/lockers
        world.wardrobes.values.forEach { w ->
            val diff = w.targetOpen - w.openProgress
            if (kotlin.math.abs(diff) > 0.004f) {
                val step = dt * 2.8f
                w.openProgress = if (kotlin.math.abs(diff) <= step) w.targetOpen else w.openProgress + kotlin.math.sign(diff) * step
            }
        }

        // 3. Animate physical interactive 3D props (lockbox lid, library books, phonograph, breaker lever)
        if (StoryFlag.SOLVED_BOX_PUZZLE in storyFlags && bedroomBoxOpenProgress < 1f) {
            bedroomBoxOpenProgress = (bedroomBoxOpenProgress + dt * 1.85f).coerceAtMost(1f)
        }
        if (StoryFlag.SOLVED_LIBRARY_PUZZLE in storyFlags && libraryBooksPressedProgress < 1f) {
            libraryBooksPressedProgress = (libraryBooksPressedProgress + dt * 1.9f).coerceAtMost(1f)
        }
        if (isPhonographPlaying) {
            phonographSpinAngle = (phonographSpinAngle + dt * 115f) % 360f
        }
        if (StoryFlag.RESTORED_BASEMENT_POWER in storyFlags && fuseLeverProgress < 1f) {
            fuseLeverProgress = (fuseLeverProgress + dt * 2.2f).coerceAtMost(1f)
        }

        // 4. First-person hand sway inertia, reach interaction animation & camera roll
        val swayDamp = (1f - dt * 9.5f).coerceIn(0f, 1f)
        handSwayYaw *= swayDamp
        handSwayPitch *= swayDamp
        lookTurnRateAccum *= swayDamp
        if (handReachProgress > 0f) {
            handReachProgress += dt * 2.15f
            if (handReachProgress >= 1f) {
                handReachProgress = 0f
                handActionKind = HandActionKind.NONE
            }
        }
        val targetRoll = if (isHiding || isMabelControlled) {
            0f
        } else {
            (-inputMoveX * 2.1f - lookTurnRateAccum * 1.25f).coerceIn(-3.0f, 3.0f)
        }
        cameraRollDeg += (targetRoll - cameraRollDeg) * minOf(1f, dt * 8f)

        // 5. Real-time articulated head-tracking for Mabel & The Watcher
        updateCharacterHeadTracking(dt)

        // Subtle eerie Mabel unprompted body turn when Lily looks away in bedroom
        if (!isMabelControlled && currentChapterId == 1 && StoryFlag.MET_MABEL in storyFlags && !mabelUnpromptedTurnDone) {
            val toMabelX = mabelPos.x - lilyPos.x
            val toMabelZ = mabelPos.z - lilyPos.z
            val lookDot = sin(lilyYaw) * toMabelX + cos(lilyYaw) * toMabelZ
            if (lookDot < -0.5f && lilyPos.z > -1.0f) {
                mabelYaw = atan2(lilyPos.x - mabelPos.x, lilyPos.z - mabelPos.z)
                mabelUnpromptedTurnDone = true
            }
        }

        updateFlashlight(dt)

        val activeColliders = collectActiveColliders()
        if (isMabelControlled) {
            updateMabelMovement(dt, activeColliders)
        } else if (!isHiding) {
            updateLilyMovement(dt, activeColliders)
        } else {
            walkSpeedFactor = 0f
            val targetH = if (activeHidingSpot?.type == InteractableType.HIDING_BED) 0.48f else 1.18f
            currentEyeHeight += (targetH - currentEyeHeight) * minOf(1f, dt * 8f)
        }

        // Seamless spatial chapter triggers when walking across unlocked thresholds
        if (!isMabelControlled) {
            // Chapter 2 Hallway Watcher First Appearance
            if (currentChapterId == 2 && !watcherAI.isActive && lilyPos.z in 4.8f..20.4f && StoryFlag.ENTERED_LIBRARY !in storyFlags) {
                watcherAI.configureZone(world.hallwayZone, active = true)
                storyFlags.add(StoryFlag.SAW_WATCHER)
                onUiEvent(GameUiEvent.PlaySfx(SoundEffect.WATCHER_STING))
                onUiEvent(GameUiEvent.TriggerHaptic)
                showToast(tr("سایه‌ای بلندقد در انتهای راهرو حرکت کرد! بی‌صدا باش یا در کمد مخفی شو.", "A tall shadow stirred at the end of the hall! Stay quiet or hide inside a wardrobe."))
            }
            // Entering Chapter 5 Doll Room safely shuts off Basement Watcher & positions Mabel on the central pedestal
            if (currentChapterId == 4 && lilyPos.z >= 42.4f) {
                currentChapterId = 5
                unlockedChapters.add(5)
                watcherAI.isActive = false
                mabelPos = world.mabelDollRoomPos
                mabelYaw = PI.toFloat()
                showToast(tr("مرحله پنجم: اتاق عروسک‌ها — شش عروسک ساکت روی قفسه‌ها نشسته‌اند و میبل روی سکو منتظر توست.", "Chapter 5: The Doll Room — Six silent dolls line the shelves while Mabel waits on the pedestal."))
                saveCheckpoint("ورودی اتاق عروسک‌ها")
            }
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
        if (watcherAI.didStepThisFrame && aiResult.distanceToPlayer < 16f) {
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.FOOTSTEP_WATCHER))
        }

        // Mabel contextual proximity warning (reliability governed by TrustManager!)
        if (mabelWarningCooldown > 0f) mabelWarningCooldown -= dt
        if (watcherAI.isActive && aiResult.dangerLevel > 0.62f && mabelWarningCooldown <= 0f && !isHiding) {
            mabelWarningCooldown = 14f
            if (trustManager.isWarningReliable()) {
                showToast(tr("میبل: «هیس! نزدیک شده... سریع توی کمد یا پشت ستون قایم شو!»", "Mabel: \"Shh! He's close... hide inside a wardrobe or behind a pillar!\""))
            } else {
                showToast(tr("میبل: «خِش... نترس، فقط صدای باد است... یا شاید نه؟»", "Mabel: \"Kshh... don't worry, it's only the wind... or is it?\""))
            }
        }

        if (aiResult.caughtPlayer) {
            isCaught = true
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.WATCHER_STING))
            onUiEvent(GameUiEvent.TriggerHaptic)
        }

        focusedInteractable = findFocusedInteractable()
    }

    private fun updateFlashlight(dt: Float) {
        if (flashlightOn && hasFlashlight && !isMabelControlled) {
            flashlightBattery = (flashlightBattery - dt * 0.0036f).coerceAtLeast(0f)
            if (flashlightBattery <= 0f) {
                flashlightOn = false
                flashlightFlickerMultiplier = 0f
                showToast(tr("باتری چراغ‌قوه تمام شد.", "Flashlight battery ran out."))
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

    private fun updateCharacterHeadTracking(dt: Float) {
        val trackRate = minOf(1f, dt * 5.8f)
        // Mabel turns her porcelain head smoothly to follow Lily's eyes when nearby
        if (!isMabelControlled) {
            val dx = lilyPos.x - mabelPos.x
            val dz = lilyPos.z - mabelPos.z
            val distXZ = sqrt(dx * dx + dz * dz)
            if (distXZ in 0.25f..8.5f) {
                val desiredYaw = atan2(dx, dz)
                val deltaYawRad = normalizeAngleRad(desiredYaw - mabelYaw)
                val targetYawDeg = Math.toDegrees(deltaYawRad.toDouble()).toFloat().coerceIn(-58f, 58f)
                val dy = currentEyeHeight - (mabelPos.y + 0.54f)
                val targetPitchDeg = (-Math.toDegrees(atan2(dy.toDouble(), distXZ.toDouble())).toFloat()).coerceIn(-22f, 18f)
                mabelHeadYawOffsetDeg += (targetYawDeg - mabelHeadYawOffsetDeg) * trackRate
                mabelHeadPitchDeg += (targetPitchDeg - mabelHeadPitchDeg) * trackRate
            } else {
                mabelHeadYawOffsetDeg += (0f - mabelHeadYawOffsetDeg) * trackRate
                mabelHeadPitchDeg += (0f - mabelHeadPitchDeg) * trackRate
            }
        }

        // The Watcher turns its gaunt head toward Lily during alert/chase states
        val watcherTrackTarget = if (
            watcherAI.isActive &&
            watcherAI.state in setOf(
                com.example.game.model.WatcherState.SUSPICIOUS,
                com.example.game.model.WatcherState.INVESTIGATE,
                com.example.game.model.WatcherState.CHASE
            )
        ) {
            val wdx = lilyPos.x - watcherAI.position.x
            val wdz = lilyPos.z - watcherAI.position.z
            val desired = atan2(wdx, wdz)
            val delta = normalizeAngleRad(desired - watcherAI.yaw)
            Math.toDegrees(delta.toDouble()).toFloat().coerceIn(-44f, 44f)
        } else {
            0f
        }
        watcherHeadYawOffsetDeg += (watcherTrackTarget - watcherHeadYawOffsetDeg) * minOf(1f, dt * 6.5f)
    }

    private fun normalizeAngleRad(angle: Float): Float {
        var a = angle
        val twoPi = (2.0 * PI).toFloat()
        while (a > PI) a -= twoPi
        while (a < -PI) a += twoPi
        return a
    }

    private fun updateLilyMovement(dt: Float, colliders: List<AABB>) {
        val targetEyeY = if (isCrouching) LILY_CROUCH_EYE_Y else LILY_STAND_EYE_Y
        currentEyeHeight += (targetEyeY - currentEyeHeight) * minOf(1f, dt * 8f)

        val mag = sqrt(inputMoveX * inputMoveX + inputMoveY * inputMoveY)
        val isInputActive = mag >= 0.06f
        val canRun = isInputActive && inputRunning && !isCrouching && stamina > 0.08f
        val maxSpeed = when {
            canRun -> LILY_RUN_SPEED
            isCrouching -> LILY_CROUCH_SPEED
            else -> LILY_WALK_SPEED
        }

        val targetVx: Float
        val targetVz: Float
        if (isInputActive) {
            val normX = inputMoveX / maxOf(mag, 1f)
            val normY = inputMoveY / maxOf(mag, 1f)
            val sinY = sin(lilyYaw)
            val cosY = cos(lilyYaw)
            targetVx = (sinY * normY - cosY * normX) * maxSpeed
            targetVz = (cosY * normY + sinY * normX) * maxSpeed
            if (canRun) {
                stamina = (stamina - dt * 0.25f).coerceAtLeast(0f)
            } else {
                stamina = (stamina + dt * 0.18f).coerceAtMost(1f)
            }
        } else {
            targetVx = 0f
            targetVz = 0f
            stamina = (stamina + dt * 0.22f).coerceAtMost(1f)
        }

        // Grounded acceleration when pushing joystick, natural friction damping when stopping
        val accelRate = if (isInputActive) 13.5f else 10.5f
        val blend = minOf(1f, dt * accelRate)
        velX += (targetVx - velX) * blend
        velZ += (targetVz - velZ) * blend
        if (!isInputActive && kotlin.math.abs(velX) < 0.02f) velX = 0f
        if (!isInputActive && kotlin.math.abs(velZ) < 0.02f) velZ = 0f

        val horizSpeed = sqrt(velX * velX + velZ * velZ)
        if (horizSpeed < 0.02f) {
            walkSpeedFactor = 0f
            return
        }

        val prev = lilyPos
        val next = moveWithSlidingCollision(prev, velX * dt, velZ * dt, LILY_RADIUS, colliders, isMabel = false)
        // Kill velocity along blocked wall axis so player slides crisply without sticky rebound
        if (kotlin.math.abs(next.x - prev.x) < kotlin.math.abs(velX * dt) * 0.25f) velX = 0f
        if (kotlin.math.abs(next.z - prev.z) < kotlin.math.abs(velZ * dt) * 0.25f) velZ = 0f
        lilyPos = next

        walkSpeedFactor = (horizSpeed / LILY_RUN_SPEED).coerceIn(0.08f, 1f)
        headBobPhase += dt * (if (canRun) 11.5f else 7.2f) * (horizSpeed / maxOf(maxSpeed, 0.5f)).coerceIn(0.35f, 1.1f)
        lilyStepAccum += dt * horizSpeed
        if (lilyStepAccum >= 1.15f) {
            lilyStepAccum = 0f
            onUiEvent(GameUiEvent.PlaySfx(SoundEffect.FOOTSTEP_LILY))
            val noiseRadius = when {
                canRun -> 10.0f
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
        mabelPos = Vec3(
            x = next.x.coerceIn(-6.50f, -1.60f),
            y = 0f,
            z = next.z.coerceIn(10.75f, 14.25f)
        )
        walkSpeedFactor = 0.45f
        headBobPhase += dt * 8.5f
    }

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
        if (collidesAny(newX, newZ, radius, colliders, isMabel)) newX = current.x
        newZ = current.z + dz
        if (collidesAny(newX, newZ, radius, colliders, isMabel)) newZ = current.z
        return Vec3(newX, current.y, newZ)
    }

    private fun collidesAny(x: Float, z: Float, radius: Float, colliders: List<AABB>, isMabel: Boolean): Boolean {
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
            if (dot < 0.25f && dist > 1.0f) continue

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
        if (isMabelControlled) return 0.45f
        if (!hasFlashlight || !flashlightOn) return 0f
        return (1.35f * flashlightFlickerMultiplier).coerceAtLeast(0f)
    }

    fun snapshotHud(): HudSnapshot {
        val isFa = settings.languageFa
        val invLabels = inventory.mapNotNull { id ->
            when (id) {
                "key_bedroom" -> tr("کلید اتاق خواب", "Bedroom Key")
                "key_library" -> tr("کلید کتابخانه", "Library Key")
                "key_basement" -> tr("کلید زیرزمین", "Basement Key")
                "item_fuse_1" -> tr("فیوز برق ۱", "Fuse #1")
                "item_fuse_2" -> tr("فیوز برق ۲", "Fuse #2")
                "power_restored" -> tr("برق زیرزمین وصل شد", "Basement Power On")
                "key_foyer" -> tr("کلید سرسرای خروجی", "Grand Foyer Key")
                else -> null
            }
        }
        val objective = when {
            isSliceCompleted -> tr("داستان THE LOST EYE به پایان رسید.", "THE LOST EYE story concluded.")
            currentChapterId == 6 -> tr("از میان ستون‌های سرسرا از ناظر بگریز و به درهای بزرگ خروجی برس.", "Slip past The Watcher through the foyer pillars to the Grand Exit Doors.")
            currentChapterId == 5 && "key_foyer" in inventory -> tr("با کلید سرسرا، درِ شمالی اتاق عروسک‌ها را بگشا.", "Unlock the north Foyer door with the Grand Foyer Key.")
            currentChapterId == 5 -> tr("دفترچه عروسک‌ساز را بخوان و با میبل روی سکوی میانی روبه‌رو شو.", "Read the Dollmaker's journal and confront Mabel on the central pedestal.")
            currentChapterId == 4 && StoryFlag.RESTORED_BASEMENT_POWER in storyFlags -> tr("از ناظر فرار کن و از درِ بازشدهٔ اتاق عروسک‌ها عبور کن!", "Evade The Watcher and sprint through the unlocked Doll Room door!")
            currentChapterId == 4 -> {
                val fc = listOf("item_fuse_1", "item_fuse_2").count { it in inventory }
                tr("دو فیوز سرامیکی پیدا کن ($fc/2)، پروندهٔ آزمایشگاه را بخوان و برق تابلو را وصل کن.", "Find 2 ceramic fuses ($fc/2), read the lab file, and restore breaker power.")
            }
            currentChapterId == 3 && "key_basement" in inventory -> tr("با کلید آهنی، درِ زیرزمین را در شمال کتابخانه باز کن.", "Unlock the north Iron Basement door with the Basement Key.")
            currentChapterId == 3 -> tr("نوار گرامافون و دفترچه کتابدار را بررسی کن و معمای کتاب‌ها را حل کن.", "Play the phonograph, read the ledger, and solve the book lectern puzzle.")
            StoryFlag.FOUND_LIBRARY_KEY in storyFlags -> tr("به انتهای راهرو برو و درِ کتابخانه را باز کن.", "Head to the end of the corridor and unlock the Library door.")
            isMabelControlled -> tr("از شکاف عبور کن، نشانه‌های سرخ را دنبال کن و کلید کتابخانه را بردار.", "Crawl through the vent, follow the crimson runes, and grab the Library Key.")
            StoryFlag.UNLOCKED_BEDROOM_DOOR in storyFlags -> tr("در راهروی تاریک از ناظر پنهان شو و راهی برای باز کردن درِ کتابخانه بیاب.", "Hide from The Watcher in the dark hallway and find a way to unlock the Library.")
            "key_bedroom" in inventory -> tr("با کلید بلوطی، درِ اتاق خواب را باز کن.", "Unlock the oak bedroom door with your key.")
            StoryFlag.MET_MABEL in storyFlags -> tr("میز تحریر را بررسی کن و قفل جعبه برنجی را بگشا.", "Inspect the writing desk and open the brass lockbox.")
            hasFlashlight -> tr("اتاق را بگرد؛ با میبل روی صندلی صحبت کن و به آینه نگاه بینداز.", "Explore the room; speak with Mabel on the chair and check the mirror.")
            else -> tr("روی میز کنار تخت به دنبال چراغ‌قوه بگرد.", "Search the bedside nightstand for a flashlight.")
        }

        val chapterTitle = when (currentChapterId) {
            1 -> tr("مرحله ۱: بیداری", "Chapter 1: AWAKENING")
            2 -> tr("مرحله ۲: راهروهای تاریک", "Chapter 2: THE HALLWAYS")
            3 -> tr("مرحله ۳: کتابخانه", "Chapter 3: THE LIBRARY")
            4 -> tr("مرحله ۴: زیرزمین", "Chapter 4: THE BASEMENT")
            5 -> tr("مرحله ۵: اتاق عروسک‌ها", "Chapter 5: THE DOLL ROOM")
            else -> tr("مرحله ۶: حقیقت نهایی", "Chapter 6: THE FINAL TRUTH")
        }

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
            hidingSpotNameFa = activeHidingSpot?.title(isFa) ?: "",
            isMabelControlled = isMabelControlled,
            canPossessMabelHere = canPossessMabelNow(),
            mabelStatusHintFa = if (StoryFlag.MET_MABEL in storyFlags) trustManager.currentMood().statusHint(isFa) else "",
            mabelEyePulse = if (watcherDangerLevel > 0.35f) watcherDangerLevel else 0.15f,
            focusedInteractable = focusedInteractable,
            watcherDangerLevel = watcherDangerLevel,
            watcherStateDebug = watcherAI.state,
            watcherActive = watcherAI.isActive,
            toastMessageFa = toastMessage,
            inventoryNamesFa = invLabels,
            discoveredNotesCount = discoveredNotes.size,
            isCaught = isCaught,
            isSliceCompleted = isSliceCompleted,
            endingPreview = endingPreview
        )
    }

    private fun tr(fa: String, en: String): String = if (settings.languageFa) fa else en

    fun localizedCheckpoint(checkpointFa: String = currentCheckpointFa): String {
        if (settings.languageFa) return checkpointFa
        return when (checkpointFa) {
            "اتاق خواب — بیداری" -> "Bedroom — Awakening"
            "اتاق خواب — یافتن چراغ‌قوه" -> "Bedroom — Found Flashlight"
            "اتاق خواب — یافتن کلید در" -> "Bedroom — Found Door Key"
            "ورودی راهروی تاریک" -> "Dark Hallway Entrance"
            "راهرو — یافتن کلید کتابخانه" -> "Hallway — Found Library Key"
            "ورودی کتابخانه بزرگ" -> "Grand Library Entrance"
            "کتابخانه — یافتن کلید زیرزمین" -> "Library — Found Basement Key"
            "زیرزمین نمور" -> "Damp Basement"
            "زیرزمین — وصل برق و فرار از ناظر" -> "Basement — Power Restored"
            "ورودی اتاق عروسک‌ها" -> "Doll Room Entrance"
            "اتاق عروسک‌ها — کلید سرسرای خروجی" -> "Doll Room — Grand Foyer Key"
            "سرسرای بزرگ خروجی" -> "Grand Exit Foyer"
            "پایان عمارت — حقیقت نهایی" -> "Manor Ending — Final Truth"
            else -> checkpointFa
        }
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
        toastTimer = 5.5f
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
        world.wardrobes.clear()
        world.wardrobes.putAll(fresh.wardrobes)
        world.interactables.clear()
        world.interactables.putAll(fresh.interactables)
    }

    companion object {
        const val LILY_STAND_EYE_Y = 1.38f
        const val LILY_CROUCH_EYE_Y = 0.76f
        const val MABEL_EYE_Y = 0.44f
        const val LILY_WALK_SPEED = 2.45f
        const val LILY_RUN_SPEED = 3.95f
        const val LILY_CROUCH_SPEED = 1.40f
        const val MABEL_SPEED = 1.85f
        const val LILY_RADIUS = 0.34f
        const val MABEL_RADIUS = 0.18f
    }
}
