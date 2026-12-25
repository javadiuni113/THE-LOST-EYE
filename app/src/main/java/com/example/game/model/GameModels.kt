package com.example.game.model

import kotlin.math.sqrt

data class Vec3(
    val x: Float,
    val y: Float,
    val z: Float
) {
    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float) = Vec3(x * scalar, y * scalar, z * scalar)

    fun distanceToXZ(other: Vec3): Float {
        val dx = x - other.x
        val dz = z - other.z
        return sqrt(dx * dx + dz * dz)
    }

    fun distanceTo(other: Vec3): Float {
        val dx = x - other.x
        val dy = y - other.y
        val dz = z - other.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }
}

data class AABB(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
    val id: String = "",
    val blocksMabel: Boolean = true
) {
    fun intersectsCircleXZ(cx: Float, cz: Float, radius: Float): Boolean {
        val closestX = cx.coerceIn(minX, maxX)
        val closestZ = cz.coerceIn(minZ, maxZ)
        val dx = cx - closestX
        val dz = cz - closestZ
        return (dx * dx + dz * dz) < (radius * radius)
    }

    fun intersectsSegmentXZ(x0: Float, z0: Float, x1: Float, z1: Float): Boolean {
        var tMin = 0f
        var tMax = 1f
        val dx = x1 - x0
        val dz = z1 - z0

        if (kotlin.math.abs(dx) < 1e-6f) {
            if (x0 < minX || x0 > maxX) return false
        } else {
            val invD = 1f / dx
            var t1 = (minX - x0) * invD
            var t2 = (maxX - x0) * invD
            if (t1 > t2) {
                val tmp = t1; t1 = t2; t2 = tmp
            }
            tMin = maxOf(tMin, t1)
            tMax = minOf(tMax, t2)
            if (tMin > tMax) return false
        }

        if (kotlin.math.abs(dz) < 1e-6f) {
            if (z0 < minZ || z0 > maxZ) return false
        } else {
            val invD = 1f / dz
            var t1 = (minZ - z0) * invD
            var t2 = (maxZ - z0) * invD
            if (t1 > t2) {
                val tmp = t1; t1 = t2; t2 = tmp
            }
            tMin = maxOf(tMin, t1)
            tMax = minOf(tMax, t2)
            if (tMin > tMax) return false
        }
        return true
    }
}

enum class GraphicsQuality(val labelFa: String, val fogMultiplier: Float, val specularEnabled: Boolean) {
    LOW("پایین (عملکرد بالا)", 1.25f, false),
    MEDIUM("متوسط (متعادل)", 1.0f, true),
    HIGH("بالا (سینمایی)", 0.85f, true)
}

data class GameSettings(
    val masterVolume: Float = 0.85f,
    val musicVolume: Float = 0.70f,
    val sfxVolume: Float = 0.90f,
    val voiceVolume: Float = 0.90f,
    val cameraSensitivity: Float = 1.0f,
    val invertY: Boolean = false,
    val controlScale: Float = 1.0f,
    val controlOpacity: Float = 0.82f,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val brightness: Float = 1.0f,
    val vibrationEnabled: Boolean = true,
    val languageFa: Boolean = true
)

enum class StoryFlag {
    FOUND_FLASHLIGHT,
    SAW_MIRROR_BANDAGE,
    MET_MABEL,
    READ_BEDROOM_NOTE,
    SOLVED_BOX_PUZZLE,
    UNLOCKED_BEDROOM_DOOR,
    HEARD_HALLWAY_STEPS,
    SAW_WATCHER,
    HID_FROM_WATCHER,
    USED_MABEL_VENT,
    READ_MABEL_ORIGIN_NOTE,
    FOUND_LIBRARY_KEY,
    ENTERED_LIBRARY,
    TRUSTED_MABEL_CHOICE,
    DOUBTED_MABEL_CHOICE
}

enum class EndingType(val code: String, val titleFa: String, val subtitleFa: String) {
    THE_ESCAPE("THE_ESCAPE", "پایان اول: فرار", "الی از عمارت می‌گریزد، اما صدای میبل در تاریکی همراه اوست."),
    THE_BETRAYAL("THE_BETRAYAL", "پایان دوم: خیانت", "اعتماد بی‌چون‌وچرا به میبل، درِ حقیقتی تاریک‌تر را می‌گشاید."),
    THE_TRUTH("THE_TRUTH", "پایان سوم: حقیقت", "سرنخ‌ها کنار هم قرار می‌گیرند؛ پیوند چشم و عروسک آشکار می‌شود."),
    THE_LOOP("THE_LOOP", "پایان چهارم: چرخه", "در گشوده می‌شود... اما الی دوباره در همان اتاق خواب بیدار می‌شود.")
}

object EndingEvaluator {
    /**
     * Evaluates one of the four endings based on Trust Score + Story Flags + Clue Count.
     * Conditions remain explicit and data-driven for future chapters.
     */
    fun evaluate(
        trustScore: Int,
        flags: Set<StoryFlag>,
        discoveredNotesCount: Int
    ): EndingType {
        val hasDeepClues = discoveredNotesCount >= 2 &&
            StoryFlag.READ_MABEL_ORIGIN_NOTE in flags &&
            StoryFlag.SAW_MIRROR_BANDAGE in flags

        return when {
            hasDeepClues && trustScore in 35..75 -> EndingType.THE_TRUTH
            StoryFlag.TRUSTED_MABEL_CHOICE in flags && trustScore >= 70 && !hasDeepClues -> EndingType.THE_BETRAYAL
            StoryFlag.DOUBTED_MABEL_CHOICE in flags && trustScore <= 30 && StoryFlag.HID_FROM_WATCHER !in flags -> EndingType.THE_LOOP
            else -> EndingType.THE_ESCAPE
        }
    }
}

data class SaveData(
    val saveVersion: Int = CURRENT_SAVE_VERSION,
    val chapterId: Int = 1,
    val checkpointNameFa: String = "اتاق خواب — بیداری",
    val playerPos: Vec3 = Vec3(-2.6f, 0f, -2.5f),
    val playerYaw: Float = 0.4f,
    val flashlightBattery: Float = 0.85f,
    val hasFlashlight: Boolean = false,
    val trustScore: Int = 50,
    val storyFlags: Set<StoryFlag> = emptySet(),
    val inventory: Set<String> = emptySet(),
    val discoveredNotes: Set<String> = emptySet(),
    val unlockedChapters: Set<Int> = setOf(1),
    val timestampMillis: Long = System.currentTimeMillis()
) {
    companion object {
        const val CURRENT_SAVE_VERSION = 1
    }
}

enum class InteractableType {
    FLASHLIGHT,
    MIRROR,
    MABEL,
    NOTE,
    PUZZLE_BOX,
    DOOR,
    BATTERY,
    HIDING_WARDROBE,
    HIDING_BED,
    MABEL_VENT,
    KEY
}

data class InteractableObject(
    val id: String,
    val titleFa: String,
    val promptFa: String,
    val type: InteractableType,
    val position: Vec3,
    val interactRadius: Float = 1.9f,
    val isActive: Boolean = true,
    val mabelOnly: Boolean = false,
    val lilyOnly: Boolean = false,
    val requiresItemId: String? = null,
    val noteId: String? = null,
    val doorId: String? = null,
    val hidingExitPos: Vec3? = null,
    val hidingInsidePos: Vec3? = null,
    val hidingLookYaw: Float = 0f
)

data class DialogueChoice(
    val id: String,
    val labelFa: String,
    val trustDelta: Int,
    val grantedFlag: StoryFlag? = null,
    val mabelReplyFa: String
)

data class DialogueNode(
    val id: String,
    val speakerFa: String,
    val isMabel: Boolean,
    val textFa: String,
    val choices: List<DialogueChoice> = emptyList()
)

data class LoreNote(
    val id: String,
    val titleFa: String,
    val locationFa: String,
    val bodyFa: String,
    val clueSummaryFa: String,
    val isSpoiler: Boolean = false
)

enum class WatcherState(val labelFa: String) {
    PATROL("گشت‌زنی"),
    SUSPICIOUS("مشکوک"),
    INVESTIGATE("بررسی صدا"),
    CHASE("تعقیب"),
    SEARCH("جست‌وجو"),
    RETURN("بازگشت")
}

data class NoiseEvent(
    val position: Vec3,
    val radius: Float,
    val loudness: Float
)

data class HudSnapshot(
    val chapterTitleFa: String = "فصل اول: بیداری",
    val objectiveFa: String = "در اتاق تاریک به دنبال منبع نور بگردید.",
    val hasFlashlight: Boolean = false,
    val flashlightOn: Boolean = false,
    val batteryLevel: Float = 0.85f,
    val stamina: Float = 1.0f,
    val isCrouching: Boolean = false,
    val isHiding: Boolean = false,
    val hidingSpotNameFa: String = "",
    val isMabelControlled: Boolean = false,
    val canPossessMabelHere: Boolean = false,
    val mabelStatusHintFa: String = "",
    val mabelEyePulse: Float = 0f,
    val focusedInteractable: InteractableObject? = null,
    val watcherDangerLevel: Float = 0f,
    val watcherStateDebug: WatcherState = WatcherState.PATROL,
    val watcherActive: Boolean = false,
    val toastMessageFa: String? = null,
    val inventoryNamesFa: List<String> = emptyList(),
    val isCaught: Boolean = false,
    val isSliceCompleted: Boolean = false,
    val endingPreview: EndingType? = null
)
