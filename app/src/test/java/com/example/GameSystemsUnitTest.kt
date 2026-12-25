package com.example

import com.example.game.model.AABB
import com.example.game.model.EndingEvaluator
import com.example.game.model.EndingType
import com.example.game.model.NoiseEvent
import com.example.game.model.StoryFlag
import com.example.game.model.Vec3
import com.example.game.model.WatcherState
import com.example.game.story.MabelMood
import com.example.game.story.StoryRepository
import com.example.game.story.TrustManager
import com.example.game.world.GameEngine
import com.example.game.world.VerticalSliceLevelBuilder
import com.example.game.world.WatcherAI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSystemsUnitTest {

    @Test
    fun slidingCollisionPreventsWallTunnelingAndAllowsLateralSlide() {
        val engine = GameEngine {}
        val wall = listOf(AABB(minX = 0f, minY = 0f, minZ = 2f, maxX = 4f, maxY = 3f, maxZ = 2.5f))
        val start = Vec3(1.0f, 0f, 1.6f)
        val result = engine.moveWithSlidingCollision(start, dx = 0.4f, dz = 0.6f, radius = 0.34f, colliders = wall, isMabel = false)
        assertTrue("Expected lateral slide along X", result.x > 1.35f)
        assertEquals("Expected Z blocked before wall", 1.6f, result.z, 0.01f)
    }

    @Test
    fun trustManagerClampsBoundsAndUpdatesMoodDeterministically() {
        val trust = TrustManager()
        assertEquals(50, trust.score)
        assertEquals(MabelMood.NEUTRAL, trust.currentMood())

        trust.applyDelta(+30, "trusted_mabel")
        assertEquals(80, trust.score)
        assertEquals(MabelMood.WARM, trust.currentMood())
        assertTrue(trust.isWarningReliable())

        trust.applyDelta(-120, "doubted_repeatedly")
        assertEquals(0, trust.score)
        assertEquals(MabelMood.UNSETTLING, trust.currentMood())
        assertFalse(trust.isWarningReliable())
    }

    @Test
    fun endingEvaluatorResolvesAllFourEndingsAcrossFullStory() {
        val truthEnding = EndingEvaluator.evaluate(
            trustScore = 55,
            flags = setOf(
                StoryFlag.READ_BASEMENT_TRUTH,
                StoryFlag.READ_DOLL_ROOM_NOTE,
                StoryFlag.FINAL_CHOICE_DEMAND_TRUTH
            ),
            discoveredNotesCount = 4
        )
        assertEquals(EndingType.THE_TRUTH, truthEnding)
        assertTrue(truthEnding.epilogue(true).isNotBlank())
        assertTrue(truthEnding.epilogue(false).isNotBlank())

        val betrayalEnding = EndingEvaluator.evaluate(
            trustScore = 78,
            flags = setOf(StoryFlag.TRUSTED_MABEL_CHOICE, StoryFlag.FINAL_CHOICE_TAKE_MABEL),
            discoveredNotesCount = 1
        )
        assertEquals(EndingType.THE_BETRAYAL, betrayalEnding)

        val loopEnding = EndingEvaluator.evaluate(
            trustScore = 25,
            flags = setOf(StoryFlag.DOUBTED_MABEL_CHOICE, StoryFlag.FINAL_CHOICE_LEAVE_MABEL),
            discoveredNotesCount = 0
        )
        assertEquals(EndingType.THE_LOOP, loopEnding)

        val escapeEnding = EndingEvaluator.evaluate(
            trustScore = 52,
            flags = setOf(StoryFlag.HID_FROM_WATCHER, StoryFlag.FINAL_CHOICE_TAKE_MABEL),
            discoveredNotesCount = 1
        )
        assertEquals(EndingType.THE_ESCAPE, escapeEnding)
    }

    @Test
    fun watcherAiTransitionsThroughStatesAndSupportsMultipleManorZones() {
        val world = VerticalSliceLevelBuilder.build()
        val ai = WatcherAI(world.hallwayZone)
        ai.reset(active = true)
        assertEquals(WatcherState.PATROL, ai.state)

        // Solid wall between Watcher and Player prevents unfair vision through walls
        val wall = listOf(AABB(-3f, 0f, 15f, 3f, 3.5f, 15.4f))
        ai.update(
            dt = 0.05f,
            playerPos = Vec3(0f, 0f, 12f),
            playerIsHiding = false,
            playerFlashlightOn = true,
            playerIsMabel = false,
            solidColliders = wall
        )
        assertEquals("Watcher must not see through solid walls", WatcherState.PATROL, ai.state)

        // Loud noise in hallway triggers SUSPICIOUS -> INVESTIGATE
        ai.onNoiseHeard(NoiseEvent(Vec3(0f, 0f, 16f), radius = 10f, loudness = 1f))
        assertEquals(WatcherState.SUSPICIOUS, ai.state)
        repeat(40) {
            ai.update(0.05f, Vec3(0f, 0f, 1f), true, false, false, emptyList())
        }
        assertTrue(ai.state == WatcherState.INVESTIGATE || ai.state == WatcherState.SEARCH)

        // Switching Watcher to Basement zone repositions cleanly inside Basement bounds
        ai.configureZone(world.basementZone, active = true)
        assertEquals("basement", ai.activeZone.id)
        assertTrue(ai.position.z in world.basementZone.minZ..world.basementZone.maxZ)

        // Direct unobstructed sight inside Basement zone triggers CHASE
        val playerInBasement = Vec3(0f, 0f, 35.0f)
        ai.update(
            dt = 0.05f,
            playerPos = playerInBasement,
            playerIsHiding = false,
            playerFlashlightOn = true,
            playerIsMabel = false,
            solidColliders = emptyList()
        )
        assertEquals(WatcherState.CHASE, ai.state)

        // When player hides, Watcher loses sight and transitions to SEARCH then RETURN
        repeat(240) {
            ai.update(0.05f, playerInBasement, playerIsHiding = true, playerFlashlightOn = false, playerIsMabel = false, solidColliders = emptyList())
        }
        assertTrue(
            "Expected Watcher to stop chasing hidden player (got ${ai.state})",
            ai.state == WatcherState.SEARCH || ai.state == WatcherState.RETURN || ai.state == WatcherState.PATROL
        )
    }

    @Test
    fun mabelCanPassExpandedCrawlVentWhileLilyIsBlockedAndAllSixChaptersPlay() {
        val engine = GameEngine {}
        engine.startNewGame(startChapter = 2)
        val colliders = engine.collectActiveColliders()

        // Expanded Hallway vent upper/grate collider at X in [-3.05..-2.8], Z = 12.5 blocks Lily but allows Mabel
        val lilyBlocked = engine.moveWithSlidingCollision(
            current = Vec3(-2.40f, 0f, 12.50f),
            dx = -0.85f,
            dz = 0f,
            radius = GameEngine.LILY_RADIUS,
            colliders = colliders,
            isMabel = false
        )
        assertEquals("Lily should not squeeze through narrow vent", -2.40f, lilyBlocked.x, 0.01f)

        val mabelPassed = engine.moveWithSlidingCollision(
            current = Vec3(-2.40f, 0f, 12.50f),
            dx = -0.85f,
            dz = 0f,
            radius = GameEngine.MABEL_RADIUS,
            colliders = colliders,
            isMabel = true
        )
        assertTrue("Mabel must pass through narrow vent", mabelPassed.x < -3.0f)

        // Verify all 6 chapters are marked playable and initialize cleanly
        assertEquals(6, StoryRepository.chapters.size)
        assertTrue(StoryRepository.chapters.all { it.playableInSlice })
        for (ch in 1..6) {
            engine.startNewGame(startChapter = ch)
            assertEquals(ch, engine.currentChapterId)
        }
    }

    @Test
    fun libraryPuzzleDollRoomChoiceAndFinalExitCompleteFullStory() {
        // Chapter 1 bedroom puzzle
        val engine = GameEngine {}
        engine.startNewGame(startChapter = 1)
        assertEquals("314", StoryRepository.BEDROOM_BOX_CODE)
        engine.onBedroomPuzzleSolved()
        assertTrue("key_bedroom" in engine.inventory)

        // Chapter 3 library 3-symbol book puzzle
        engine.startNewGame(startChapter = 3)
        assertEquals(listOf("MOON", "EYE", "KEY"), StoryRepository.LIBRARY_BOOK_SEQUENCE)
        engine.onLibraryPuzzleSolved()
        assertTrue("key_basement" in engine.inventory)
        assertTrue(StoryFlag.SOLVED_LIBRARY_PUZZLE in engine.storyFlags)

        // Chapter 5 Doll Room Mabel choice grants Foyer Key
        engine.startNewGame(startChapter = 5)
        val dollChoice = StoryRepository.mabelDollRoomDialogue(MabelMood.NEUTRAL).choices.first()
        engine.onDialogueChoiceSelected(dollChoice)
        assertTrue("key_foyer" in engine.inventory)
        assertTrue(StoryFlag.DOLL_ROOM_CHOICE_MADE in engine.storyFlags)

        // Chapter 6 Final Exit choice completes the game with a resolved Ending
        engine.startNewGame(startChapter = 6)
        assertTrue("Watcher should guard the Grand Exit Foyer", engine.watcherAI.isActive)
        val finalChoice = StoryRepository.finalManorExitDialogue(hasTruthClues = true).choices[1]
        engine.onDialogueChoiceSelected(finalChoice)
        assertTrue(engine.isSliceCompleted)
        assertNotNull(engine.snapshotHud().endingPreview)
    }

    @Test
    fun bilingualSwitchingUpdatesEngineHudAndStoryStrings() {
        val engine = GameEngine {}
        engine.startNewGame(startChapter = 1)

        engine.settings = engine.settings.copy(languageFa = true)
        val faHud = engine.snapshotHud()
        assertTrue(faHud.chapterTitleFa.contains("بیداری"))
        assertEquals("اتاق خواب — بیداری", engine.localizedCheckpoint())

        engine.settings = engine.settings.copy(languageFa = false)
        val enHud = engine.snapshotHud()
        assertTrue(enHud.chapterTitleFa.contains("AWAKENING"))
        assertEquals("Bedroom — Awakening", engine.localizedCheckpoint())

        val intro = StoryRepository.mabelFirstDialogue()
        assertTrue(intro.text(isFa = true).contains("الی"))
        assertTrue(intro.text(isFa = false).contains("Lily"))
    }

    @Test
    fun physicsHeadTrackingHandMotionAndInteractiveAnimationsWorkCorrectly() {
        val engine = GameEngine {}
        engine.startNewGame(startChapter = 1)

        // 1. Grounded physics acceleration & friction damping + camera roll
        engine.inputMoveY = 1.0f
        engine.inputMoveX = 0.8f
        repeat(10) { engine.update(0.03f) }
        val speedWhilePushing = kotlin.math.sqrt(engine.velX * engine.velX + engine.velZ * engine.velZ)
        assertTrue("Expected Lily velocity to accelerate smoothly", speedWhilePushing > 1.2f)
        assertTrue("Expected subtle strafe camera roll", kotlin.math.abs(engine.cameraRollDeg) > 0.4f)

        engine.inputMoveY = 0f
        engine.inputMoveX = 0f
        repeat(35) { engine.update(0.03f) }
        assertEquals("Expected friction damping to stop velocity X", 0f, engine.velX, 0.05f)
        assertEquals("Expected friction damping to stop velocity Z", 0f, engine.velZ, 0.05f)

        // 2. First-person hand sway inertia & reach/turn animation
        engine.applyLookDelta(45f, -20f)
        assertTrue("Expected hand sway yaw inertia", kotlin.math.abs(engine.handSwayYaw) > 0.01f)
        engine.onBedroomPuzzleSolved()
        assertEquals(com.example.game.world.HandActionKind.TURN_LOCK, engine.handActionKind)
        assertTrue("Expected hand reach animation to start", engine.handReachProgress > 0f)
        repeat(30) { engine.update(0.03f) }
        assertTrue("Expected brass lockbox lid to swing fully open", engine.bedroomBoxOpenProgress >= 0.99f)
        assertEquals("Expected hand action to finish cleanly", 0f, engine.handReachProgress, 0.001f)

        // 3. Mabel head tracking turns smoothly toward Lily in Bedroom
        assertTrue("Expected Mabel head yaw tracking toward Lily", kotlin.math.abs(engine.mabelHeadYawOffsetDeg) > 2.0f)

        // 4. All 7 hollow wardrobes exist and animate doors smoothly
        assertEquals(7, engine.world.wardrobes.size)
        val bedWardrobe = engine.world.wardrobes["hiding_bedroom_wardrobe"]
        assertNotNull(bedWardrobe)
        bedWardrobe!!.openProgress = 0.95f
        bedWardrobe.targetOpen = 0.14f
        repeat(20) { engine.update(0.03f) }
        assertEquals("Expected wardrobe doors to close smoothly to peek slit", 0.14f, bedWardrobe.openProgress, 0.03f)

        // 5. Library books depress smoothly when puzzle solved
        engine.onLibraryPuzzleSolved()
        repeat(25) { engine.update(0.03f) }
        assertTrue("Expected library books to depress into lectern", engine.libraryBooksPressedProgress >= 0.99f)
    }
}
