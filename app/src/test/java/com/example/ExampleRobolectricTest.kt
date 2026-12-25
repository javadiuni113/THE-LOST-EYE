package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SaveDataSerializer
import com.example.game.model.SaveData
import com.example.game.model.StoryFlag
import com.example.game.model.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from resources`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("THE LOST EYE", appName)
    }

    @Test
    fun `save data serializes and restores with version and story flags`() {
        val original = SaveData(
            saveVersion = SaveData.CURRENT_SAVE_VERSION,
            chapterId = 2,
            checkpointNameFa = "ورودی راهروی تاریک",
            playerPos = Vec3(0.4f, 0f, 5.2f),
            playerYaw = 1.25f,
            flashlightBattery = 0.64f,
            hasFlashlight = true,
            trustScore = 65,
            storyFlags = setOf(StoryFlag.FOUND_FLASHLIGHT, StoryFlag.MET_MABEL, StoryFlag.UNLOCKED_BEDROOM_DOOR),
            inventory = setOf("key_bedroom"),
            discoveredNotes = setOf("note_bedroom_diary"),
            unlockedChapters = setOf(1, 2)
        )

        val json = SaveDataSerializer.toJson(original)
        val restored = SaveDataSerializer.fromJson(json)
        assertNotNull(restored)
        assertEquals(SaveData.CURRENT_SAVE_VERSION, restored!!.saveVersion)
        assertEquals(2, restored.chapterId)
        assertEquals("ورودی راهروی تاریک", restored.checkpointNameFa)
        assertEquals(65, restored.trustScore)
        assertTrue(StoryFlag.UNLOCKED_BEDROOM_DOOR in restored.storyFlags)
        assertTrue("note_bedroom_diary" in restored.discoveredNotes)
        assertEquals(0.4f, restored.playerPos.x, 0.001f)
        assertEquals(5.2f, restored.playerPos.z, 0.001f)
    }
}
