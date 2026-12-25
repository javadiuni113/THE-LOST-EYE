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

enum class GraphicsQuality(
    val labelFa: String,
    val labelEn: String,
    val fogMultiplier: Float,
    val specularEnabled: Boolean
) {
    LOW("پایین (عملکرد بالا)", "Low (High FPS)", 1.25f, false),
    MEDIUM("متوسط (متعادل)", "Medium (Balanced)", 1.0f, true),
    HIGH("بالا (سینمایی)", "High (Cinematic)", 0.80f, true);

    fun label(isFa: Boolean): String = if (isFa) labelFa else labelEn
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
    // Chapter 1: Awakening Bedroom
    FOUND_FLASHLIGHT,
    SAW_MIRROR_BANDAGE,
    MET_MABEL,
    READ_BEDROOM_NOTE,
    SOLVED_BOX_PUZZLE,
    UNLOCKED_BEDROOM_DOOR,
    HEARD_HALLWAY_STEPS,
    // Chapter 2: Dark Hallways
    SAW_WATCHER,
    HID_FROM_WATCHER,
    USED_MABEL_VENT,
    READ_MABEL_ORIGIN_NOTE,
    FOUND_LIBRARY_KEY,
    ENTERED_LIBRARY,
    // Chapter 3: The Library
    HEARD_LIBRARY_RECORDING,
    READ_LIBRARY_NOTE,
    SOLVED_LIBRARY_PUZZLE,
    UNLOCKED_BASEMENT_DOOR,
    // Chapter 4: The Basement
    READ_BASEMENT_TRUTH,
    RESTORED_BASEMENT_POWER,
    UNLOCKED_DOLL_ROOM_DOOR,
    // Chapter 5: The Doll Room
    READ_DOLL_ROOM_NOTE,
    DOLL_ROOM_CHOICE_MADE,
    UNLOCKED_FOYER_DOOR,
    // Chapter 6: The Final Truth & Choices
    TRUSTED_MABEL_CHOICE,
    DOUBTED_MABEL_CHOICE,
    FINAL_CHOICE_TAKE_MABEL,
    FINAL_CHOICE_LEAVE_MABEL,
    FINAL_CHOICE_DEMAND_TRUTH,
    GAME_COMPLETED
}

enum class EndingType(
    val code: String,
    val titleFa: String,
    val titleEn: String,
    val subtitleFa: String,
    val subtitleEn: String,
    val epilogueFa: String,
    val epilogueEn: String
) {
    THE_ESCAPE(
        code = "THE_ESCAPE",
        titleFa = "پایان اول: فرار (THE ESCAPE)",
        titleEn = "Ending I: THE ESCAPE",
        subtitleFa = "الی از عمارت می‌گریزد، اما صدای میبل در تاریکی همراه اوست.",
        subtitleEn = "Lily escapes the manor, yet Mabel's voice still echoes behind her.",
        epilogueFa = "درهای سنگین عمارت با صدای لولای زنگ‌زده گشوده می‌شوند و باد سرد شبانه صورت الی را لمس می‌کند. " +
            "او بی‌وقفه به سوی جادهٔ مه‌آلود می‌دود و سایهٔ ناظر در آستانهٔ در محو می‌شود.\n\n" +
            "الی نفس عمیقی می‌کشد و تصور می‌کند بالاخره آزاد شده است... تا آنکه از درون کوله‌پشتی‌اش صدای خش‌دار و آشنایی زمزمه می‌کند:\n" +
            "«خِش... خوب دویدی، الی. بیرون از این خانه هم چیزهای زیادی برای دیدن هست... با چشم ما.»",
        epilogueEn = "The heavy manor doors groan open and cold night air rushes across Lily's face. " +
            "She runs toward the misty road as The Watcher's silhouette fades behind the threshold.\n\n" +
            "Lily catches her breath, believing she is finally free... until a familiar raspy static whispers from behind her shoulder:\n" +
            "\"Kshh... you ran well, Lily. There is so much to see outside this house... with our eye.\""
    ),
    THE_BETRAYAL(
        code = "THE_BETRAYAL",
        titleFa = "پایان دوم: خیانت (THE BETRAYAL)",
        titleEn = "Ending II: THE BETRAYAL",
        subtitleFa = "اعتماد بی‌چون‌وچرا به میبل، درِ حقیقتی تاریک‌تر را می‌گشاید.",
        subtitleEn = "Blind trust in Mabel opens the door to a darker design.",
        epilogueFa = "الی دست میبل را محکم می‌گیرد و بی‌هیچ تردیدی قفل نهایی را به دستور عروسک می‌چرخاند. " +
            "اما بیرون در، نه جاده‌ای هست و نه آسمان شب؛ تنها تالار آینه‌کاری‌شدهٔ عروسک‌ساز پیش رویش باز می‌شود.\n\n" +
            "چشم کهربایی میبل در تاریکی می‌درخشد و صدایش دیگر هیچ خشی ندارد:\n" +
            "«ممنونم الی... عمارت فقط به کسی اجازهٔ خروج می‌دهد که چشمِ بیدار را کامل در اختیار داشته باشد. نگران نباش؛ جایت در قفسهٔ اول را گرم نگه داشته‌ام.»",
        epilogueEn = "Lily holds Mabel close and turns the final bolt exactly as the doll instructed. " +
            "Yet beyond the grand doors lies no road and no night sky—only the mirrored atrium of the Dollmaker.\n\n" +
            "Mabel's amber eye gleams in the dark, her voice suddenly clear without a hint of static:\n" +
            "\"Thank you, Lily... the manor only releases whoever holds the waking sight completely. Don't worry; I kept the brightest shelf warm for you.\""
    ),
    THE_TRUTH(
        code = "THE_TRUTH",
        titleFa = "پایان سوم: حقیقت (THE TRUTH)",
        titleEn = "Ending III: THE TRUTH",
        subtitleFa = "سرنخ‌ها کنار هم قرار می‌گیرند؛ پیوند چشم و عروسک آشکار می‌شود.",
        subtitleEn = "The clues align, unveiling the true bond between Lily's eye and Mabel.",
        epilogueFa = "با کنار هم گذاشتن یادداشت‌های اتاق خواب، کتابخانه، زیرزمین و کارگاه عروسک‌ها، الی بالاخره حقیقت را به یاد می‌آورد: " +
            "ناظر نگهبانِ نابینای عمارت است و پیوند بینایی به میبل سپری بود که پدرِ عروسک‌ساز پیش از ناپدید شدن برای پنهان کردن الی ساخت—تا میبل به جای او تاریکی را ببیند.\n\n" +
            "الی رو به میبل زانو می‌زند و نام واقعی‌اش را صدا می‌زند. برق کهربایی در چشم عروسک آرام می‌گیرد، درهای عمارت به سوی سپیده‌دم باز می‌شوند و هر دو—دیگر نه اسیر، بلکه هم‌پیمان—به سوی نور صبح گام برمی‌دارند.",
        epilogueEn = "Piecing together the diaries from the bedroom, library, basement, and doll workshop, Lily finally remembers the truth: " +
            "The Watcher is the manor's blind warden, and the sight-bond placed inside Mabel was a shield crafted by the Dollmaker before he vanished—letting Mabel watch the dark in Lily's stead.\n\n" +
            "Lily kneels beside Mabel and speaks the forgotten promise aloud. The crimson glow softens into calm dawn light as the grand doors open, and together—no longer prisoner and puppet—they step into morning."
    ),
    THE_LOOP(
        code = "THE_LOOP",
        titleFa = "پایان چهارم: چرخه (THE LOOP)",
        titleEn = "Ending IV: THE LOOP",
        subtitleFa = "در گشوده می‌شود... اما الی دوباره در همان اتاق خواب بیدار می‌شود.",
        subtitleEn = "The exit opens... only for Lily to wake in the same bedroom once more.",
        epilogueFa = "الی میبل را در سرسرا رها می‌کند و به تنهایی درهای بزرگ خروجی را هل می‌دهد. " +
            "نوری سفید و کورکننده چشمانش را می‌زند و صدای ساعتی قدیمی در گوشش می‌پیچد...\n\n" +
            "لحظه‌ای بعد، الی با نفس‌های تند روی تشک زرشکی بیدار می‌شود. همان اتاق خواب، همان آینهٔ ترک‌خورده، همان پارچهٔ سفید روی چشم—جز یک تفاوت کوچک: " +
            "این بار پاپیون زرشکی میبل دقیقاً روی بالش کنار سر الی گذاشته شده و صدایی از راهرو می‌گوید: «دوباره شروع می‌کنیم، الی...»",
        epilogueEn = "Lily leaves Mabel behind in the foyer and forces open the towering exit doors alone. " +
            "A blinding white flash floods her vision as a grandfather clock strikes once...\n\n" +
            "A heartbeat later, Lily gasps awake on the crimson mattress. The same bedroom, the same cracked mirror, the same white cloth—except for one chilling detail: " +
            "Mabel's crimson bow rests neatly on the pillow beside her, and a voice whispers from the hall: \"Let's try again, Lily...\""
    );

    fun title(isFa: Boolean): String = if (isFa) titleFa else titleEn
    fun subtitle(isFa: Boolean): String = if (isFa) subtitleFa else subtitleEn
    fun epilogue(isFa: Boolean): String = if (isFa) epilogueFa else epilogueEn
}

object EndingEvaluator {
    /**
     * Evaluates one of the four endings based on Trust Score + Story Flags + Clue Count + Final Choice.
     * Supports both full 6-chapter playthroughs and mid-story trajectory evaluation.
     */
    fun evaluate(
        trustScore: Int,
        flags: Set<StoryFlag>,
        discoveredNotesCount: Int
    ): EndingType {
        val hasFullTruthClues = discoveredNotesCount >= 3 &&
            StoryFlag.READ_BASEMENT_TRUTH in flags &&
            StoryFlag.READ_DOLL_ROOM_NOTE in flags

        val hasEarlyDeepClues = discoveredNotesCount >= 2 &&
            StoryFlag.READ_MABEL_ORIGIN_NOTE in flags &&
            StoryFlag.SAW_MIRROR_BANDAGE in flags

        // Explicit Chapter 6 Final Choice resolution
        if (StoryFlag.FINAL_CHOICE_DEMAND_TRUTH in flags) {
            return if (hasFullTruthClues || hasEarlyDeepClues) EndingType.THE_TRUTH else EndingType.THE_ESCAPE
        }
        if (StoryFlag.FINAL_CHOICE_TAKE_MABEL in flags) {
            return when {
                hasFullTruthClues && trustScore in 40..78 -> EndingType.THE_TRUTH
                trustScore >= 65 -> EndingType.THE_BETRAYAL
                else -> EndingType.THE_ESCAPE
            }
        }
        if (StoryFlag.FINAL_CHOICE_LEAVE_MABEL in flags) {
            return if (trustScore <= 45 || StoryFlag.DOUBTED_MABEL_CHOICE in flags) {
                EndingType.THE_LOOP
            } else {
                EndingType.THE_ESCAPE
            }
        }

        // Trajectory fallback (mid-game or unit tests without explicit Chapter 6 choice flag)
        return when {
            (hasFullTruthClues || hasEarlyDeepClues) && trustScore in 35..75 -> EndingType.THE_TRUTH
            StoryFlag.TRUSTED_MABEL_CHOICE in flags && trustScore >= 70 && !hasEarlyDeepClues -> EndingType.THE_BETRAYAL
            StoryFlag.DOUBTED_MABEL_CHOICE in flags && trustScore <= 30 && StoryFlag.HID_FROM_WATCHER !in flags -> EndingType.THE_LOOP
            else -> EndingType.THE_ESCAPE
        }
    }
}

data class SaveData(
    val saveVersion: Int = CURRENT_SAVE_VERSION,
    val chapterId: Int = 1,
    val checkpointNameFa: String = "اتاق خواب — بیداری",
    val playerPos: Vec3 = Vec3(-3.0f, 0f, -2.5f),
    val playerYaw: Float = 0.45f,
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
        const val CURRENT_SAVE_VERSION = 2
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
    KEY,
    AUDIO_RECORDER,
    LIBRARY_PUZZLE,
    FUSE_ITEM,
    FUSE_PANEL,
    MABEL_DOLL_ROOM,
    MANOR_EXIT
}

data class InteractableObject(
    val id: String,
    val titleFa: String,
    val titleEn: String = titleFa,
    val promptFa: String,
    val promptEn: String = promptFa,
    val type: InteractableType,
    val position: Vec3,
    val interactRadius: Float = 2.0f,
    val isActive: Boolean = true,
    val mabelOnly: Boolean = false,
    val lilyOnly: Boolean = false,
    val requiresItemId: String? = null,
    val noteId: String? = null,
    val doorId: String? = null,
    val hidingExitPos: Vec3? = null,
    val hidingInsidePos: Vec3? = null,
    val hidingLookYaw: Float = 0f
) {
    fun title(isFa: Boolean): String = if (isFa) titleFa else titleEn
    fun prompt(isFa: Boolean): String = if (isFa) promptFa else promptEn
}

data class DialogueChoice(
    val id: String,
    val labelFa: String,
    val labelEn: String,
    val trustDelta: Int,
    val grantedFlag: StoryFlag? = null,
    val mabelReplyFa: String,
    val mabelReplyEn: String
) {
    fun label(isFa: Boolean): String = if (isFa) labelFa else labelEn
    fun mabelReply(isFa: Boolean): String = if (isFa) mabelReplyFa else mabelReplyEn
}

data class DialogueNode(
    val id: String,
    val speakerFa: String,
    val speakerEn: String,
    val isMabel: Boolean,
    val textFa: String,
    val textEn: String,
    val choices: List<DialogueChoice> = emptyList()
) {
    fun speaker(isFa: Boolean): String = if (isFa) speakerFa else speakerEn
    fun text(isFa: Boolean): String = if (isFa) textFa else textEn
}

data class LoreNote(
    val id: String,
    val titleFa: String,
    val titleEn: String,
    val locationFa: String,
    val locationEn: String,
    val bodyFa: String,
    val bodyEn: String,
    val clueSummaryFa: String,
    val clueSummaryEn: String,
    val isSpoiler: Boolean = false
) {
    fun title(isFa: Boolean): String = if (isFa) titleFa else titleEn
    fun location(isFa: Boolean): String = if (isFa) locationFa else locationEn
    fun body(isFa: Boolean): String = if (isFa) bodyFa else bodyEn
    fun clueSummary(isFa: Boolean): String = if (isFa) clueSummaryFa else clueSummaryEn
}

enum class WatcherState(val labelFa: String, val labelEn: String) {
    PATROL("گشت‌زنی", "Patrol"),
    SUSPICIOUS("مشکوک", "Suspicious"),
    INVESTIGATE("بررسی صدا", "Investigate"),
    CHASE("تعقیب", "Chase"),
    SEARCH("جست‌وجو", "Search"),
    RETURN("بازگشت", "Return")
}

data class NoiseEvent(
    val position: Vec3,
    val radius: Float,
    val loudness: Float
)

data class HudSnapshot(
    val chapterTitleFa: String = "مرحله اول: بیداری",
    val objectiveFa: String = "روی میز کنار تخت به دنبال چراغ‌قوه بگرد.",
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
    val discoveredNotesCount: Int = 0,
    val isCaught: Boolean = false,
    val isSliceCompleted: Boolean = false,
    val endingPreview: EndingType? = null
)
