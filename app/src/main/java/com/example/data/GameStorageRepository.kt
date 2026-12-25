package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsQuality
import com.example.game.model.SaveData
import com.example.game.model.StoryFlag
import com.example.game.model.Vec3
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.lostEyeDataStore: DataStore<Preferences> by preferencesDataStore(name = "the_lost_eye_prefs")

object SaveDataSerializer {
    fun toJson(save: SaveData): String {
        val root = JSONObject()
        root.put("saveVersion", save.saveVersion)
        root.put("chapterId", save.chapterId)
        root.put("checkpointNameFa", save.checkpointNameFa)
        root.put("playerX", save.playerPos.x.toDouble())
        root.put("playerY", save.playerPos.y.toDouble())
        root.put("playerZ", save.playerPos.z.toDouble())
        root.put("playerYaw", save.playerYaw.toDouble())
        root.put("flashlightBattery", save.flashlightBattery.toDouble())
        root.put("hasFlashlight", save.hasFlashlight)
        root.put("trustScore", save.trustScore)
        root.put("storyFlags", JSONArray(save.storyFlags.map { it.name }))
        root.put("inventory", JSONArray(save.inventory.toList()))
        root.put("discoveredNotes", JSONArray(save.discoveredNotes.toList()))
        root.put("unlockedChapters", JSONArray(save.unlockedChapters.toList()))
        root.put("timestampMillis", save.timestampMillis)
        return root.toString()
    }

    fun fromJson(json: String): SaveData? = runCatching {
        val root = JSONObject(json)
        val version = root.optInt("saveVersion", 1)
        val flagsArray = root.optJSONArray("storyFlags") ?: JSONArray()
        val flags = mutableSetOf<StoryFlag>()
        for (i in 0 until flagsArray.length()) {
            runCatching { StoryFlag.valueOf(flagsArray.getString(i)) }.getOrNull()?.let { flags.add(it) }
        }
        val invArray = root.optJSONArray("inventory") ?: JSONArray()
        val inventory = (0 until invArray.length()).map { invArray.getString(it) }.toSet()

        val notesArray = root.optJSONArray("discoveredNotes") ?: JSONArray()
        val notes = (0 until notesArray.length()).map { notesArray.getString(it) }.toSet()

        val chaptersArray = root.optJSONArray("unlockedChapters") ?: JSONArray()
        val chapters = (0 until chaptersArray.length()).map { chaptersArray.getInt(it) }.toSet().ifEmpty { setOf(1) }

        SaveData(
            saveVersion = version,
            chapterId = root.optInt("chapterId", 1),
            checkpointNameFa = root.optString("checkpointNameFa", "اتاق خواب — بیداری"),
            playerPos = Vec3(
                root.optDouble("playerX", -2.3).toFloat(),
                root.optDouble("playerY", 0.0).toFloat(),
                root.optDouble("playerZ", -1.8).toFloat()
            ),
            playerYaw = root.optDouble("playerYaw", 0.55).toFloat(),
            flashlightBattery = root.optDouble("flashlightBattery", 0.85).toFloat(),
            hasFlashlight = root.optBoolean("hasFlashlight", false),
            trustScore = root.optInt("trustScore", 50),
            storyFlags = flags,
            inventory = inventory,
            discoveredNotes = notes,
            unlockedChapters = chapters,
            timestampMillis = root.optLong("timestampMillis", System.currentTimeMillis())
        )
    }.getOrNull()
}

class GameStorageRepository(private val context: Context) {

    private object Keys {
        val MASTER_VOL = floatPreferencesKey("master_volume")
        val MUSIC_VOL = floatPreferencesKey("music_volume")
        val SFX_VOL = floatPreferencesKey("sfx_volume")
        val VOICE_VOL = floatPreferencesKey("voice_volume")
        val CAMERA_SENS = floatPreferencesKey("camera_sensitivity")
        val INVERT_Y = booleanPreferencesKey("invert_y")
        val CONTROL_SCALE = floatPreferencesKey("control_scale")
        val CONTROL_OPACITY = floatPreferencesKey("control_opacity")
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val BRIGHTNESS = floatPreferencesKey("brightness")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val LANGUAGE_FA = booleanPreferencesKey("language_fa")
        val SAVE_JSON = stringPreferencesKey("save_slot_primary_json")
    }

    val settingsFlow: Flow<GameSettings> = context.lostEyeDataStore.data.map { prefs ->
        val qualityName = prefs[Keys.GRAPHICS_QUALITY] ?: GraphicsQuality.MEDIUM.name
        val quality = runCatching { GraphicsQuality.valueOf(qualityName) }.getOrDefault(GraphicsQuality.MEDIUM)
        GameSettings(
            masterVolume = prefs[Keys.MASTER_VOL] ?: 0.85f,
            musicVolume = prefs[Keys.MUSIC_VOL] ?: 0.70f,
            sfxVolume = prefs[Keys.SFX_VOL] ?: 0.90f,
            voiceVolume = prefs[Keys.VOICE_VOL] ?: 0.90f,
            cameraSensitivity = prefs[Keys.CAMERA_SENS] ?: 1.0f,
            invertY = prefs[Keys.INVERT_Y] ?: false,
            controlScale = prefs[Keys.CONTROL_SCALE] ?: 1.0f,
            controlOpacity = prefs[Keys.CONTROL_OPACITY] ?: 0.82f,
            graphicsQuality = quality,
            brightness = prefs[Keys.BRIGHTNESS] ?: 1.0f,
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            languageFa = prefs[Keys.LANGUAGE_FA] ?: true
        )
    }

    val saveDataFlow: Flow<SaveData?> = context.lostEyeDataStore.data.map { prefs ->
        prefs[Keys.SAVE_JSON]?.let { SaveDataSerializer.fromJson(it) }
    }

    suspend fun saveSettings(settings: GameSettings) {
        context.lostEyeDataStore.edit { prefs ->
            prefs[Keys.MASTER_VOL] = settings.masterVolume
            prefs[Keys.MUSIC_VOL] = settings.musicVolume
            prefs[Keys.SFX_VOL] = settings.sfxVolume
            prefs[Keys.VOICE_VOL] = settings.voiceVolume
            prefs[Keys.CAMERA_SENS] = settings.cameraSensitivity
            prefs[Keys.INVERT_Y] = settings.invertY
            prefs[Keys.CONTROL_SCALE] = settings.controlScale
            prefs[Keys.CONTROL_OPACITY] = settings.controlOpacity
            prefs[Keys.GRAPHICS_QUALITY] = settings.graphicsQuality.name
            prefs[Keys.BRIGHTNESS] = settings.brightness
            prefs[Keys.VIBRATION] = settings.vibrationEnabled
            prefs[Keys.LANGUAGE_FA] = settings.languageFa
        }
    }

    suspend fun writeSave(save: SaveData) {
        context.lostEyeDataStore.edit { prefs ->
            prefs[Keys.SAVE_JSON] = SaveDataSerializer.toJson(save)
        }
    }

    suspend fun clearSave() {
        context.lostEyeDataStore.edit { prefs ->
            prefs.remove(Keys.SAVE_JSON)
        }
    }

    suspend fun readSaveOnce(): SaveData? = saveDataFlow.first()
}
