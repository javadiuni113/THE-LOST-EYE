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
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSystemsUnitTest {

    @Test
    fun slidingCollisionPreventsWallTunnelingAndAllowsLateralSlide() {
        val engine = GameEngine {}
        val wall = listOf(AABB(minX = 0f, minY = 0f, minZ = 2f, maxX = 4f, maxY = 3f, maxZ = 2.5f))
        val start = Vec3(1.0f, 0f, 1.6f)
        // Move diagonally into the wall (+Z blocked, +X should slide cleanly)
        val result = engine.moveWithSlidingCollision(start, dx = 0.4f, dz = 0.6f, radius = 0.32f, colliders = wall, isMabel = false)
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
    fun endingEvaluatorResolvesAllFourEndings() {
        val truthEnding = EndingEvaluator.evaluate(
            trustScore = 55,
            flags = setOf(StoryFlag.READ_MABEL_ORIGIN_NOTE, StoryFlag.SAW_MIRROR_BANDAGE),
            discoveredNotesCount = 2
        )
        assertEquals(EndingType.THE_TRUTH, truthEnding)

        val betrayalEnding = EndingEvaluator.evaluate(
            trustScore = 78,
            flags = setOf(StoryFlag.TRUSTED_MABEL_CHOICE),
            discoveredNotesCount = 1
        )
        assertEquals(EndingType.THE_BETRAYAL, betrayalEnding)

        val loopEnding = EndingEvaluator.evaluate(
            trustScore = 20,
            flags = setOf(StoryFlag.DOUBTED_MABEL_CHOICE),
            discoveredNotesCount = 0
        )
        assertEquals(EndingType.THE_LOOP, loopEnding)

        val escapeEnding = EndingEvaluator.evaluate(
            trustScore = 52,
            flags = setOf(StoryFlag.HID_FROM_WATCHER),
            discoveredNotesCount = 1
        )
        assertEquals(EndingType.THE_ESCAPE, escapeEnding)
    }

    @Test
    fun watcherAiTransitionsThroughStatesAndRespectsWallOcclusion() {
        val waypoints = listOf(Vec3(0f, 0f, 14f), Vec3(0f, 0f, 8f))
        val ai = WatcherAI(waypoints)
        ai.reset(active = true)
        assertEquals(WatcherState.PATROL, ai.state)

        // Solid wall between Watcher (z=14) and Player (z=9) prevents unfair vision through walls
        val wall = listOf(AABB(-2f, 0f, 11f, 2f, 3f, 11.4f))
        ai.update(
            dt = 0.05f,
            playerPos = Vec3(0f, 0f, 9f),
            playerIsHiding = false,
            playerFlashlightOn = true,
            playerIsMabel = false,
            solidColliders = wall
        )
        assertEquals("Watcher must not see through solid walls", WatcherState.PATROL, ai.state)

        // Loud noise in hallway triggers SUSPICIOUS -> INVESTIGATE
        ai.onNoiseHeard(NoiseEvent(Vec3(0f, 0f, 10f), radius = 9f, loudness = 1f))
        assertEquals(WatcherState.SUSPICIOUS, ai.state)
        repeat(40) {
            ai.update(0.05f, Vec3(0f, 0f, 1f), true, false, false, emptyList())
        }
        assertTrue(ai.state == WatcherState.INVESTIGATE || ai.state == WatcherState.SEARCH)

        // Direct unobstructed sight triggers CHASE
        ai.update(
            dt = 0.05f,
            playerPos = Vec3(0f, 0f, 10.5f),
            playerIsHiding = false,
            playerFlashlightOn = true,
            playerIsMabel = false,
            solidColliders = emptyList()
        )
        assertEquals(WatcherState.CHASE, ai.state)

        // When player hides, Watcher loses sight and transitions to SEARCH then RETURN
        repeat(240) {
            ai.update(0.05f, Vec3(0f, 0f, 10.5f), playerIsHiding = true, playerFlashlightOn = false, playerIsMabel = false, solidColliders = emptyList())
        }
        assertTrue(
            "Expected Watcher to stop chasing hidden player (got ${ai.state})",
            ai.state == WatcherState.SEARCH || ai.state == WatcherState.RETURN || ai.state == WatcherState.PATROL
        )
    }

    @Test
    fun mabelCanPassCrawlVentWhileLilyIsBlockedAndCanExitCleanly() {
        val engine = GameEngine {}
        engine.startNewGame(startChapter = 2)
        val colliders = engine.collectActiveColliders()

        // Vent upper/grate collider at X in [-2.45..-2.2], Z = 9.8 blocks Lily but allows Mabel
        val lilyBlocked = engine.moveWithSlidingCollision(
            current = Vec3(-1.85f, 0f, 9.8f),
            dx = -0.8f,
            dz = 0f,
            radius = GameEngine.LILY_RADIUS,
            colliders = colliders,
            isMabel = false
        )
        assertEquals("Lily should not squeeze through narrow vent", -1.85f, lilyBlocked.x, 0.01f)

        val mabelPassed = engine.moveWithSlidingCollision(
            current = Vec3(-1.85f, 0f, 9.8f),
            dx = -0.8f,
            dz = 0f,
            radius = GameEngine.MABEL_RADIUS,
            colliders = colliders,
            isMabel = true
        )
        assertTrue("Mabel must pass through narrow vent", mabelPassed.x < -2.3f)

        // Solving bedroom puzzle in Chapter 1 grants bedroom key cleanly
        val ch1Engine = GameEngine {}
        ch1Engine.startNewGame(startChapter = 1)
        assertEquals("314", StoryRepository.BEDROOM_BOX_CODE)
        ch1Engine.onBedroomPuzzleSolved()
        assertTrue("key_bedroom" in ch1Engine.inventory)
        assertTrue(VerticalSliceLevelBuilder.BEDROOM_DOOR_ID in ch1Engine.world.doors)
    }
}
