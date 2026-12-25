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
}
