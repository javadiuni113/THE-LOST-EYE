package com.example.game.world

import com.example.game.graphics.RenderBox
import com.example.game.graphics.TextureId
import com.example.game.model.AABB
import com.example.game.model.InteractableObject
import com.example.game.model.InteractableType
import com.example.game.model.Vec3

data class DoorState(
    val id: String,
    val titleFa: String,
    val hingePos: Vec3,
    val closedCollider: AABB,
    val width: Float,
    val height: Float,
    val thickness: Float,
    val requiredKeyId: String,
    var isUnlocked: Boolean = false,
    var openProgress: Float = 0f // 0 = closed, 1 = fully swung open
)

data class VerticalSliceWorldData(
    val staticBoxes: List<RenderBox>,
    val staticColliders: List<AABB>,
    val doors: MutableMap<String, DoorState>,
    val interactables: MutableMap<String, InteractableObject>,
    val watcherWaypoints: List<Vec3>,
    val mabelDefaultPos: Vec3,
    val mabelVentSpawnPos: Vec3,
    val lilyVentReturnPos: Vec3
)

object VerticalSliceLevelBuilder {

    const val BEDROOM_DOOR_ID = "door_bedroom"
    const val LIBRARY_DOOR_ID = "door_library"

    fun build(): VerticalSliceWorldData {
        val boxes = mutableListOf<RenderBox>()
        val colliders = mutableListOf<AABB>()

        fun addWall(
            id: String,
            minX: Float, minY: Float, minZ: Float,
            maxX: Float, maxY: Float, maxZ: Float,
            tex: TextureId = TextureId.WALLPAPER,
            addCollider: Boolean = true,
            blocksMabel: Boolean = true,
            tint: Float = 1f,
            emissive: Float = 0f,
            onlyInMabelVision: Boolean = false
        ) {
            boxes.add(
                RenderBox(
                    id = id,
                    cx = (minX + maxX) * 0.5f,
                    cy = (minY + maxY) * 0.5f,
                    cz = (minZ + maxZ) * 0.5f,
                    sx = maxX - minX,
                    sy = maxY - minY,
                    sz = maxZ - minZ,
                    texture = tex,
                    tintR = tint,
                    tintG = tint,
                    tintB = tint,
                    emissive = emissive,
                    onlyInMabelVision = onlyInMabelVision
                )
            )
            if (addCollider) {
                colliders.add(AABB(minX, minY, minZ, maxX, maxY, maxZ, id = id, blocksMabel = blocksMabel))
            }
        }

        // ============================================================
        // ROOM 1: BEDROOM (X: -4..4, Z: -4..2, Y: 0..3.1)
        // ============================================================
        // Floor & Ceiling
        addWall("bed_floor", -4.2f, -0.2f, -4.2f, 4.2f, 0.0f, 2.2f, TextureId.WOOD_FLOOR, addCollider = false)
        addWall("bed_ceiling", -4.2f, 3.1f, -4.2f, 4.2f, 3.3f, 2.2f, TextureId.CEILING, addCollider = false)
        // Center Victorian Crimson Rug
        addWall("bed_rug", -1.6f, 0.005f, -2.2f, 1.8f, 0.025f, 0.8f, TextureId.CRIMSON_RUG, addCollider = false)

        // Perimeter Walls
        addWall("bed_south_wall", -4.2f, 0f, -4.2f, 4.2f, 3.1f, -3.95f)
        addWall("bed_west_wall", -4.2f, 0f, -4.0f, -3.95f, 3.1f, 2.2f)
        addWall("bed_east_wall", 3.95f, 0f, -4.0f, 4.2f, 3.1f, 2.2f)
        // North wall split for Bedroom Doorway (X: -0.9..0.9)
        addWall("bed_north_left", -4.2f, 0f, 1.95f, -0.9f, 3.1f, 2.2f)
        addWall("bed_north_right", 0.9f, 0f, 1.95f, 4.2f, 3.1f, 2.2f)
        addWall("bed_north_lintel", -0.95f, 2.35f, 1.95f, 0.95f, 3.1f, 2.2f, TextureId.OAK_FURNITURE, addCollider = false)

        // Antique Bed (SW corner, X: -3.8..-2.1, Z: -3.8..-2.1)
        addWall("bed_frame", -3.8f, 0.25f, -3.8f, -2.1f, 0.55f, -2.1f, TextureId.OAK_FURNITURE)
        addWall("bed_mattress", -3.72f, 0.55f, -3.72f, -2.18f, 0.78f, -2.18f, TextureId.CRIMSON_FABRIC, addCollider = false)
        addWall("bed_headboard", -3.85f, 0f, -3.88f, -2.05f, 1.65f, -3.74f, TextureId.OAK_FURNITURE, addCollider = false)
        addWall("bed_pillow", -3.45f, 0.78f, -3.65f, -2.45f, 0.94f, -3.22f, TextureId.PORCELAIN, addCollider = false)

        // Bedside Nightstand (holds Candle + Flashlight)
        addWall("nightstand", -1.85f, 0f, -3.82f, -1.05f, 0.72f, -3.12f, TextureId.OAK_FURNITURE)
        // Candle base & flickering flame glow
        addWall("candle_wax", -1.62f, 0.72f, -3.55f, -1.52f, 0.90f, -3.45f, TextureId.PORCELAIN, addCollider = false)
        addWall("candle_flame", -1.59f, 0.90f, -3.52f, -1.55f, 0.97f, -3.48f, TextureId.BRASS_METAL, addCollider = false, emissive = 1.4f)

        // Antique Cracked Mirror on West Wall
        addWall("mirror_frame", -3.95f, 0.82f, -0.78f, -3.84f, 2.18f, 0.58f, TextureId.OAK_FURNITURE, addCollider = false)
        addWall("mirror_glass", -3.84f, 0.94f, -0.66f, -3.80f, 2.06f, 0.46f, TextureId.MIRROR_GLASS, addCollider = false, emissive = 0.08f)

        // Mabel's Wooden Chair (South-East center)
        addWall("mabel_chair_seat", 0.35f, 0.45f, -3.45f, 1.05f, 0.53f, -2.75f, TextureId.OAK_FURNITURE)
        addWall("mabel_chair_back", 0.35f, 0.53f, -3.45f, 1.05f, 1.25f, -3.36f, TextureId.OAK_FURNITURE, addCollider = false)

        // Bedroom Wardrobe (Hiding Spot, East-South)
        addWall("bed_wardrobe", 2.95f, 0f, -3.75f, 3.88f, 2.28f, -2.25f, TextureId.OAK_FURNITURE)

        // Writing Desk (East-North — holds Diary Note & Brass Puzzle Box)
        addWall("bed_desk", 2.85f, 0f, -0.75f, 3.88f, 0.80f, 0.95f, TextureId.OAK_FURNITURE)

        // Low Wooden Trunk near North-West (holds Spare Battery)
        addWall("bed_trunk", -2.95f, 0f, 0.95f, -1.75f, 0.52f, 1.72f, TextureId.OAK_FURNITURE)

        // ============================================================
        // ROOM 2: DARK GOTHIC HALLWAY (X: -2.2..2.2, Z: 2.0..16.5, Y: 0..3.1)
        // ============================================================
        addWall("hall_floor", -2.35f, -0.2f, 2.0f, 2.35f, 0.0f, 16.7f, TextureId.WOOD_FLOOR, addCollider = false)
        addWall("hall_ceiling", -2.35f, 3.1f, 2.0f, 2.35f, 3.3f, 16.7f, TextureId.CEILING, addCollider = false)
        addWall("hall_runner", -0.75f, 0.005f, 2.4f, 0.75f, 0.025f, 16.0f, TextureId.CRIMSON_RUG, addCollider = false)

        // East Hallway Wall
        addWall("hall_east_wall", 2.2f, 0f, 2.0f, 2.45f, 3.1f, 16.7f)
        // West Hallway Wall — split around Mabel's narrow crawl-vent at Z: 9.2..10.4
        addWall("hall_west_south", -2.45f, 0f, 2.0f, -2.2f, 3.1f, 9.2f)
        addWall("hall_west_north", -2.45f, 0f, 10.4f, -2.2f, 3.1f, 16.7f)
        // Upper wall above the low crawl-vent (Lily can't pass, Mabel crawls under!)
        addWall("hall_vent_upper", -2.45f, 0.78f, 9.2f, -2.2f, 3.1f, 10.4f, TextureId.WALLPAPER, addCollider = true, blocksMabel = false)
        // Visual barred grate at top of vent slot + Lily-blocking low threshold
        addWall("hall_vent_grate", -2.34f, 0.65f, 9.2f, -2.22f, 0.85f, 10.4f, TextureId.VENT_GRATE, addCollider = true, blocksMabel = false)

        // Hallway North Wall split for Library Doorway (X: -0.9..0.9, Z: 16.5)
        addWall("hall_north_left", -2.45f, 0f, 16.45f, -0.9f, 3.1f, 16.7f)
        addWall("hall_north_right", 0.9f, 0f, 16.45f, 2.45f, 3.1f, 16.7f)
        addWall("hall_north_lintel", -0.95f, 2.35f, 16.45f, 0.95f, 3.1f, 16.7f, TextureId.OAK_FURNITURE, addCollider = false)

        // Hallway Sconce Lantern Glow
        addWall("hall_sconce_mount", 2.08f, 2.25f, 8.38f, 2.20f, 2.55f, 8.62f, TextureId.BRASS_METAL, addCollider = false)
        addWall("hall_sconce_bulb", 2.00f, 2.32f, 8.43f, 2.12f, 2.48f, 8.57f, TextureId.PORCELAIN, addCollider = false, emissive = 1.25f)

        // Framed Gothic Paintings along Hallway
        addWall("painting_1", -2.19f, 1.35f, 3.6f, -2.14f, 2.25f, 4.9f, TextureId.OAK_FURNITURE, addCollider = false)
        addWall("painting_2", 2.14f, 1.35f, 6.2f, 2.19f, 2.25f, 7.5f, TextureId.OAK_FURNITURE, addCollider = false)
        addWall("painting_3", -2.19f, 1.35f, 12.2f, -2.14f, 2.25f, 13.5f, TextureId.OAK_FURNITURE, addCollider = false)

        // Hallway Console Table (East side — holds Mabel Origin Note)
        addWall("hall_console", 1.45f, 0f, 3.7f, 2.15f, 0.82f, 4.9f, TextureId.OAK_FURNITURE)

        // Hallway Hiding Wardrobe 1 (West side, Z: 5.7..6.9)
        addWall("hall_wardrobe_west", -2.15f, 0f, 5.7f, -1.35f, 2.25f, 6.95f, TextureId.OAK_FURNITURE)

        // Hallway Hiding Wardrobe 2 (East side, Z: 10.8..12.0)
        addWall("hall_wardrobe_east", 1.35f, 0f, 10.8f, 2.15f, 2.25f, 12.05f, TextureId.OAK_FURNITURE)

        // Hallway Stool (West-North — holds Spare Battery)
        addWall("hall_stool", -2.05f, 0f, 13.8f, -1.45f, 0.60f, 14.4f, TextureId.OAK_FURNITURE)

        // ============================================================
        // ROOM 3: HIDDEN UTILITY ALCOVE (MABEL-ONLY CRAWL SPACE)
        // Bounds: X: -5.2..-2.2, Z: 8.2..11.4, Y: 0..2.4
        // ============================================================
        addWall("vent_floor", -5.2f, -0.2f, 8.2f, -2.2f, 0.0f, 11.4f, TextureId.WOOD_FLOOR, addCollider = false)
        addWall("vent_ceiling", -5.2f, 2.4f, 8.2f, -2.2f, 2.6f, 11.4f, TextureId.CEILING, addCollider = false)
        addWall("vent_west", -5.35f, 0f, 8.1f, -5.15f, 2.4f, 11.5f)
        addWall("vent_south", -5.2f, 0f, 8.05f, -2.2f, 2.4f, 8.25f)
        addWall("vent_north", -5.2f, 0f, 11.35f, -2.2f, 2.4f, 11.55f)

        // Hidden Glowing Crimson Eye Runes (ONLY visible in Mabel Possession Vision!)
        addWall(
            id = "mabel_hidden_rune_1",
            minX = -5.14f, minY = 0.25f, minZ = 9.35f,
            maxX = -5.09f, maxY = 0.95f, maxZ = 10.25f,
            tex = TextureId.MABEL_RUNE,
            addCollider = false,
            emissive = 1.1f,
            onlyInMabelVision = true
        )
        addWall(
            id = "mabel_hidden_rune_2",
            minX = -2.19f, minY = 0.20f, minZ = 9.45f,
            maxX = -2.15f, maxY = 0.72f, maxZ = 10.15f,
            tex = TextureId.MABEL_RUNE,
            addCollider = false,
            emissive = 0.9f,
            onlyInMabelVision = true
        )

        // ============================================================
        // INTERACTIVE DOORS
        // ============================================================
        val doors = mutableMapOf(
            BEDROOM_DOOR_ID to DoorState(
                id = BEDROOM_DOOR_ID,
                titleFa = "درِ بلوطی اتاق خواب",
                hingePos = Vec3(-0.9f, 0f, 2.05f),
                closedCollider = AABB(-0.92f, 0f, 1.92f, 0.92f, 2.38f, 2.22f, id = BEDROOM_DOOR_ID),
                width = 1.8f,
                height = 2.35f,
                thickness = 0.14f,
                requiredKeyId = "key_bedroom"
            ),
            LIBRARY_DOOR_ID to DoorState(
                id = LIBRARY_DOOR_ID,
                titleFa = "درِ سنگین کتابخانه",
                hingePos = Vec3(-0.9f, 0f, 16.52f),
                closedCollider = AABB(-0.92f, 0f, 16.40f, 0.92f, 2.38f, 16.72f, id = LIBRARY_DOOR_ID),
                width = 1.8f,
                height = 2.35f,
                thickness = 0.16f,
                requiredKeyId = "key_library"
            )
        )

        // ============================================================
        // INTERACTABLE OBJECTS
        // ============================================================
        val interactables = mutableMapOf(
            "item_flashlight" to InteractableObject(
                id = "item_flashlight",
                titleFa = "چراغ‌قوه برنجی",
                promptFa = "برداشتن چراغ‌قوه قدیمی",
                type = InteractableType.FLASHLIGHT,
                position = Vec3(-1.35f, 0.78f, -3.45f),
                interactRadius = 2.1f,
                lilyOnly = true
            ),
            "obj_mirror" to InteractableObject(
                id = "obj_mirror",
                titleFa = "آینه ترک‌خورده",
                promptFa = "نگاه کردن در آینه",
                type = InteractableType.MIRROR,
                position = Vec3(-3.75f, 1.45f, -0.10f),
                interactRadius = 2.1f,
                lilyOnly = true
            ),
            "npc_mabel" to InteractableObject(
                id = "npc_mabel",
                titleFa = "عروسک میبل",
                promptFa = "گفت‌وگو با میبل",
                type = InteractableType.MABEL,
                position = Vec3(0.70f, 0.78f, -3.05f),
                interactRadius = 2.2f,
                lilyOnly = true
            ),
            "note_bedroom_diary" to InteractableObject(
                id = "note_bedroom_diary",
                titleFa = "برگهٔ یادداشت",
                promptFa = "خواندن یادداشت روی میز",
                type = InteractableType.NOTE,
                position = Vec3(3.28f, 0.85f, -0.25f),
                interactRadius = 2.1f,
                noteId = "note_bedroom_diary",
                lilyOnly = true
            ),
            "puzzle_bedroom_box" to InteractableObject(
                id = "puzzle_bedroom_box",
                titleFa = "جعبه برنجی قفل‌دار",
                promptFa = "بررسی قفل سه‌رقمی جعبه",
                type = InteractableType.PUZZLE_BOX,
                position = Vec3(3.28f, 0.90f, 0.45f),
                interactRadius = 2.1f,
                lilyOnly = true
            ),
            "item_battery_bedroom" to InteractableObject(
                id = "item_battery_bedroom",
                titleFa = "باتری چراغ‌قوه",
                promptFa = "برداشتن باتری یدکی",
                type = InteractableType.BATTERY,
                position = Vec3(-2.35f, 0.58f, 1.32f),
                interactRadius = 2.0f,
                lilyOnly = true
            ),
            "hiding_bed" to InteractableObject(
                id = "hiding_bed",
                titleFa = "زیر تخت قدیمی",
                promptFa = "مخفی شدن زیر تخت",
                type = InteractableType.HIDING_BED,
                position = Vec3(-2.05f, 0.45f, -2.55f),
                interactRadius = 1.9f,
                lilyOnly = true,
                hidingInsidePos = Vec3(-2.95f, 0f, -2.95f),
                hidingExitPos = Vec3(-1.45f, 0f, -2.35f),
                hidingLookYaw = 0.8f
            ),
            "hiding_bedroom_wardrobe" to InteractableObject(
                id = "hiding_bedroom_wardrobe",
                titleFa = "کمد چوبی اتاق",
                promptFa = "مخفی شدن داخل کمد",
                type = InteractableType.HIDING_WARDROBE,
                position = Vec3(2.85f, 1.15f, -3.0f),
                interactRadius = 1.9f,
                lilyOnly = true,
                hidingInsidePos = Vec3(3.38f, 0f, -3.0f),
                hidingExitPos = Vec3(2.35f, 0f, -3.0f),
                hidingLookYaw = -1.57f
            ),
            "interact_door_bedroom" to InteractableObject(
                id = "interact_door_bedroom",
                titleFa = "درِ اتاق خواب",
                promptFa = "باز کردن درِ اتاق خواب",
                type = InteractableType.DOOR,
                position = Vec3(0.0f, 1.15f, 1.95f),
                interactRadius = 2.1f,
                doorId = BEDROOM_DOOR_ID,
                requiresItemId = "key_bedroom",
                lilyOnly = true
            ),
            // Hallway interactables
            "note_mabel_origin" to InteractableObject(
                id = "note_mabel_origin",
                titleFa = "یادداشت آزمایش شماره ۷",
                promptFa = "خواندن یادداشت مچاله‌شده",
                type = InteractableType.NOTE,
                position = Vec3(1.78f, 0.88f, 4.30f),
                interactRadius = 2.0f,
                noteId = "note_mabel_origin",
                lilyOnly = true
            ),
            "hiding_hall_west" to InteractableObject(
                id = "hiding_hall_west",
                titleFa = "کمد راهرو (غرب)",
                promptFa = "مخفی شدن داخل کمد",
                type = InteractableType.HIDING_WARDROBE,
                position = Vec3(-1.30f, 1.15f, 6.32f),
                interactRadius = 2.0f,
                lilyOnly = true,
                hidingInsidePos = Vec3(-1.75f, 0f, 6.32f),
                hidingExitPos = Vec3(-0.75f, 0f, 6.32f),
                hidingLookYaw = 1.57f
            ),
            "hiding_hall_east" to InteractableObject(
                id = "hiding_hall_east",
                titleFa = "کمد راهرو (شرق)",
                promptFa = "مخفی شدن داخل کمد",
                type = InteractableType.HIDING_WARDROBE,
                position = Vec3(1.30f, 1.15f, 11.42f),
                interactRadius = 2.0f,
                lilyOnly = true,
                hidingInsidePos = Vec3(1.75f, 0f, 11.42f),
                hidingExitPos = Vec3(0.75f, 0f, 11.42f),
                hidingLookYaw = -1.57f
            ),
            "vent_mabel_gap" to InteractableObject(
                id = "vent_mabel_gap",
                titleFa = "دریچهٔ باریک انباری",
                promptFa = "کنترل میبل برای عبور از شکاف",
                type = InteractableType.MABEL_VENT,
                position = Vec3(-2.05f, 0.48f, 9.80f),
                interactRadius = 2.3f,
                lilyOnly = true
            ),
            "key_library" to InteractableObject(
                id = "key_library",
                titleFa = "کلید برنجی کتابخانه",
                promptFa = "برداشتن کلید کتابخانه (با میبل)",
                type = InteractableType.KEY,
                position = Vec3(-4.35f, 0.20f, 9.80f),
                interactRadius = 1.9f,
                mabelOnly = true
            ),
            "item_battery_hall" to InteractableObject(
                id = "item_battery_hall",
                titleFa = "باتری چراغ‌قوه",
                promptFa = "برداشتن باتری یدکی",
                type = InteractableType.BATTERY,
                position = Vec3(-1.75f, 0.66f, 14.1f),
                interactRadius = 2.0f,
                lilyOnly = true
            ),
            "interact_door_library" to InteractableObject(
                id = "interact_door_library",
                titleFa = "درِ سنگین کتابخانه",
                promptFa = "ورود به کتابخانه",
                type = InteractableType.DOOR,
                position = Vec3(0.0f, 1.15f, 16.35f),
                interactRadius = 2.2f,
                doorId = LIBRARY_DOOR_ID,
                requiresItemId = "key_library",
                lilyOnly = true
            )
        )

        val waypoints = listOf(
            Vec3(0.0f, 0f, 14.8f),
            Vec3(-0.35f, 0f, 11.2f),
            Vec3(0.35f, 0f, 7.6f),
            Vec3(-0.20f, 0f, 4.8f),
            Vec3(0.25f, 0f, 10.0f)
        )

        return VerticalSliceWorldData(
            staticBoxes = boxes,
            staticColliders = colliders,
            doors = doors,
            interactables = interactables,
            watcherWaypoints = waypoints,
            mabelDefaultPos = Vec3(0.70f, 0.53f, -3.05f),
            mabelVentSpawnPos = Vec3(-1.80f, 0f, 9.80f),
            lilyVentReturnPos = Vec3(-1.35f, 0f, 9.80f)
        )
    }
}
