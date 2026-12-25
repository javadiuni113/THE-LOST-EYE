package com.example.game.world

import com.example.game.graphics.MeshShape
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
    val texture: TextureId = TextureId.OAK_FURNITURE,
    var isUnlocked: Boolean = false,
    var openProgress: Float = 0f, // 0 = closed, 1 = fully swung open
    var handleTurnProgress: Float = 0f // 0..1 physical brass doorknob twist animation
)

data class WardrobeState(
    val id: String,
    val interactableId: String,
    val minX: Float,
    val minZ: Float,
    val maxX: Float,
    val maxZ: Float,
    val facingDirX: Float, // +1 opens toward +X, -1 opens toward -X
    val texture: TextureId = TextureId.OAK_FURNITURE,
    var openProgress: Float = 0f, // 0 = closed, 1 = wide open
    var targetOpen: Float = 0f
)

data class ManorLight(
    val pos: Vec3,
    val r: Float,
    val g: Float,
    val b: Float,
    val flickers: Boolean = false
)

data class AntiqueDollProp(
    val pos: Vec3,
    val yaw: Float,
    val dressR: Float,
    val dressG: Float,
    val dressB: Float
)

data class WatcherZone(
    val id: String,
    val waypoints: List<Vec3>,
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float
)

data class VerticalSliceWorldData(
    val staticBoxes: List<RenderBox>,
    val staticColliders: List<AABB>,
    val doors: MutableMap<String, DoorState>,
    val wardrobes: MutableMap<String, WardrobeState>,
    val interactables: MutableMap<String, InteractableObject>,
    val lights: List<ManorLight>,
    val antiqueDolls: List<AntiqueDollProp>,
    val hallwayZone: WatcherZone,
    val basementZone: WatcherZone,
    val foyerZone: WatcherZone,
    val watcherWaypoints: List<Vec3>,
    val mabelDefaultPos: Vec3,
    val mabelVentSpawnPos: Vec3,
    val lilyVentReturnPos: Vec3,
    val mabelDollRoomPos: Vec3,
    val mabelFoyerPos: Vec3
)

/**
 * Full 6-Chapter Gothic Manor Builder (~62 meters long along +Z) with multi-part Victorian
 * furniture, tiled HD textures, cylindrical Gothic columns, steam pipes, bookshelves,
 * chandeliers, and 6 distinct interconnected horror zones.
 */
object VerticalSliceLevelBuilder {

    const val BEDROOM_DOOR_ID = "door_bedroom"
    const val LIBRARY_DOOR_ID = "door_library"
    const val BASEMENT_DOOR_ID = "door_basement"
    const val DOLL_ROOM_DOOR_ID = "door_doll_room"
    const val FOYER_DOOR_ID = "door_final_foyer"

    fun build(): VerticalSliceWorldData {
        val boxes = mutableListOf<RenderBox>()
        val colliders = mutableListOf<AABB>()
        val lights = mutableListOf<ManorLight>()
        val antiqueDolls = mutableListOf<AntiqueDollProp>()
        val wardrobes = mutableMapOf<String, WardrobeState>()

        fun addBox(
            id: String,
            minX: Float, minY: Float, minZ: Float,
            maxX: Float, maxY: Float, maxZ: Float,
            tex: TextureId = TextureId.WALLPAPER,
            shape: MeshShape = MeshShape.CUBE,
            uvScaleX: Float = 1f,
            uvScaleY: Float = 1f,
            addCollider: Boolean = true,
            blocksMabel: Boolean = true,
            tintR: Float = 1f,
            tintG: Float = 1f,
            tintB: Float = 1f,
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
                    shape = shape,
                    uvScaleX = uvScaleX,
                    uvScaleY = uvScaleY,
                    tintR = tintR,
                    tintG = tintG,
                    tintB = tintB,
                    emissive = emissive,
                    onlyInMabelVision = onlyInMabelVision
                )
            )
            if (addCollider) {
                colliders.add(AABB(minX, minY, minZ, maxX, maxY, maxZ, id = id, blocksMabel = blocksMabel))
            }
        }

        fun addTiledWall(
            id: String,
            minX: Float, minY: Float, minZ: Float,
            maxX: Float, maxY: Float, maxZ: Float,
            tex: TextureId = TextureId.WALLPAPER,
            addCollider: Boolean = true,
            blocksMabel: Boolean = true,
            tileMeters: Float = 2.6f
        ) {
            val spanX = maxX - minX
            val spanY = maxY - minY
            val spanZ = maxZ - minZ
            val horizontalSpan = maxOf(spanX, spanZ)
            val uvX = (horizontalSpan / tileMeters).coerceAtLeast(1f)
            val uvY = (spanY / tileMeters).coerceAtLeast(1f)
            addBox(
                id = id,
                minX = minX, minY = minY, minZ = minZ,
                maxX = maxX, maxY = maxY, maxZ = maxZ,
                tex = tex,
                uvScaleX = uvX,
                uvScaleY = uvY,
                addCollider = addCollider,
                blocksMabel = blocksMabel
            )
        }

        fun addChandelier(id: String, cx: Float, ceilingY: Float, cz: Float) {
            val rodBottom = ceilingY - 0.85f
            addBox("${id}_rod", cx - 0.05f, rodBottom, cz - 0.05f, cx + 0.05f, ceilingY, cz + 0.05f, TextureId.BRASS_METAL, MeshShape.CYLINDER, addCollider = false)
            addBox("${id}_hub", cx - 0.24f, rodBottom - 0.14f, cz - 0.24f, cx + 0.24f, rodBottom + 0.04f, cz + 0.24f, TextureId.BRASS_METAL, MeshShape.SPHERE, addCollider = false)
            addBox("${id}_arm_x", cx - 0.65f, rodBottom - 0.06f, cz - 0.04f, cx + 0.65f, rodBottom + 0.02f, cz + 0.04f, TextureId.BRASS_METAL, addCollider = false)
            addBox("${id}_arm_z", cx - 0.04f, rodBottom - 0.06f, cz - 0.65f, cx + 0.04f, rodBottom + 0.02f, cz + 0.65f, TextureId.BRASS_METAL, addCollider = false)
            val offsets = listOf(Pair(0.62f, 0f), Pair(-0.62f, 0f), Pair(0f, 0.62f), Pair(0f, -0.62f))
            offsets.forEachIndexed { idx, (ox, oz) ->
                addBox("${id}_bulb_$idx", cx + ox - 0.07f, rodBottom + 0.02f, cz + oz - 0.07f, cx + ox + 0.07f, rodBottom + 0.16f, cz + oz + 0.07f, TextureId.PORCELAIN, MeshShape.SPHERE, addCollider = false, tintR = 1f, tintG = 0.92f, tintB = 0.72f, emissive = 1.2f)
            }
        }

        fun addDetailedWardrobe(
            id: String,
            interactableId: String,
            minX: Float, minZ: Float, maxX: Float, maxZ: Float,
            facingDirX: Float,
            tex: TextureId = TextureId.OAK_FURNITURE
        ) {
            // Hollow interior cabinet (back, sides, top, bottom) so Lily actually sits INSIDE while swinging double doors open/close!
            val wallT = 0.08f
            val backMinX = if (facingDirX < 0f) maxX - wallT else minX
            val backMaxX = if (facingDirX < 0f) maxX else minX + wallT
            addBox("${id}_back", backMinX, 0f, minZ, backMaxX, 2.45f, maxZ, tex, addCollider = false, tintR = 0.72f, tintG = 0.70f, tintB = 0.68f)
            addBox("${id}_side_s", minX, 0f, minZ, maxX, 2.45f, minZ + wallT, tex, addCollider = false)
            addBox("${id}_side_n", minX, 0f, maxZ - wallT, maxX, 2.45f, maxZ, tex, addCollider = false)
            addBox("${id}_top", minX - 0.05f, 2.42f, minZ - 0.05f, maxX + 0.05f, 2.60f, maxZ + 0.05f, tex, addCollider = false, tintR = 0.85f, tintG = 0.80f, tintB = 0.75f)
            // Solid collider footprint for outside navigation
            colliders.add(AABB(minX, 0f, minZ, maxX, 2.55f, maxZ, id = id))
            wardrobes[interactableId] = WardrobeState(
                id = id,
                interactableId = interactableId,
                minX = minX,
                minZ = minZ,
                maxX = maxX,
                maxZ = maxZ,
                facingDirX = facingDirX,
                texture = tex
            )
        }

        fun addFramedPainting(
            id: String,
            wallX: Float,
            centerY: Float,
            centerZ: Float,
            halfWidthZ: Float,
            halfHeightY: Float,
            facingDirX: Float,
            artTex: TextureId,
            emissive: Float = 0.08f
        ) {
            val frameMinX = if (facingDirX > 0f) wallX else wallX - 0.08f
            val frameMaxX = if (facingDirX > 0f) wallX + 0.08f else wallX
            addBox("${id}_frame", frameMinX, centerY - halfHeightY - 0.09f, centerZ - halfWidthZ - 0.09f, frameMaxX, centerY + halfHeightY + 0.09f, centerZ + halfWidthZ + 0.09f, TextureId.OAK_FURNITURE, addCollider = false, tintR = 0.82f, tintG = 0.70f, tintB = 0.50f)
            val artMinX = if (facingDirX > 0f) wallX + 0.08f else wallX - 0.105f
            val artMaxX = if (facingDirX > 0f) wallX + 0.105f else wallX - 0.08f
            addBox("${id}_canvas", artMinX, centerY - halfHeightY, centerZ - halfWidthZ, artMaxX, centerY + halfHeightY, centerZ + halfWidthZ, artTex, addCollider = false, emissive = emissive)
        }

        fun addTableWithLegs(id: String, minX: Float, minZ: Float, maxX: Float, maxZ: Float, topY: Float, tex: TextureId = TextureId.OAK_FURNITURE) {
            // Tabletop + collider for whole footprint
            addBox(id, minX, topY - 0.09f, minZ, maxX, topY, maxZ, tex, addCollider = false)
            colliders.add(AABB(minX, 0f, minZ, maxX, topY, maxZ, id = id))
            val legW = 0.10f
            val legs = listOf(
                Pair(minX + 0.08f, minZ + 0.08f),
                Pair(maxX - 0.08f - legW, minZ + 0.08f),
                Pair(minX + 0.08f, maxZ - 0.08f - legW),
                Pair(maxX - 0.08f - legW, maxZ - 0.08f - legW)
            )
            legs.forEachIndexed { idx, (lx, lz) ->
                addBox("${id}_leg_$idx", lx, 0f, lz, lx + legW, topY - 0.09f, lz + legW, tex, MeshShape.CYLINDER, addCollider = false, tintR = 0.85f, tintG = 0.82f, tintB = 0.78f)
            }
        }

        // ============================================================
        // CHAPTER 1: GRAND VICTORIAN BEDROOM (X: -5..5, Z: -5..3, Y: 0..3.6)
        // ============================================================
        addBox("bed_floor", -5.2f, -0.2f, -5.2f, 5.2f, 0f, 3.2f, TextureId.WOOD_FLOOR, uvScaleX = 4f, uvScaleY = 3.2f, addCollider = false)
        addBox("bed_ceiling", -5.2f, 3.6f, -5.2f, 5.2f, 3.85f, 3.2f, TextureId.CEILING, uvScaleX = 3f, uvScaleY = 2.5f, addCollider = false)
        addBox("bed_rug", -2.2f, 0.005f, -2.8f, 2.3f, 0.028f, 1.3f, TextureId.CRIMSON_RUG, addCollider = false)

        // Perimeter Walls
        addTiledWall("bed_south_wall", -5.2f, 0f, -5.2f, 5.2f, 3.6f, -4.95f)
        addTiledWall("bed_west_wall", -5.2f, 0f, -5.0f, -4.95f, 3.6f, 3.2f)
        addTiledWall("bed_east_wall", 4.95f, 0f, -5.0f, 5.2f, 3.6f, 3.2f)
        // North wall split for Bedroom Doorway (X: -1.0..1.0, Z: 3.0)
        addTiledWall("bed_north_left", -5.2f, 0f, 2.95f, -1.0f, 3.6f, 3.2f)
        addTiledWall("bed_north_right", 1.0f, 0f, 2.95f, 5.2f, 3.6f, 3.2f)
        addBox("bed_north_lintel", -1.1f, 2.48f, 2.92f, 1.1f, 3.6f, 3.22f, TextureId.OAK_FURNITURE, addCollider = false)

        // Bedroom Chandelier + Warm Candle Light
        addChandelier("bed_chandelier", 0f, 3.6f, -0.8f)
        lights.add(ManorLight(Vec3(0f, 2.75f, -0.8f), 0.72f, 0.58f, 0.40f, flickers = false))
        lights.add(ManorLight(Vec3(-1.82f, 1.15f, -4.32f), 1.05f, 0.68f, 0.34f, flickers = true))

        // Grand Four-Poster Victorian Canopy Bed (SW corner, X: -4.75..-2.65, Z: -4.75..-2.45)
        addBox("bed_frame", -4.75f, 0.36f, -4.75f, -2.65f, 0.62f, -2.45f, TextureId.OAK_FURNITURE)
        addBox("bed_mattress", -4.65f, 0.62f, -4.65f, -2.75f, 0.88f, -2.55f, TextureId.CRIMSON_FABRIC, uvScaleX = 1.4f, uvScaleY = 1.4f, addCollider = false)
        addBox("bed_headboard", -4.78f, 0f, -4.85f, -2.62f, 1.95f, -4.68f, TextureId.OAK_FURNITURE, addCollider = false)
        addBox("bed_pillow_1", -4.45f, 0.88f, -4.52f, -3.72f, 1.08f, -4.05f, TextureId.PORCELAIN, MeshShape.SPHERE, addCollider = false)
        addBox("bed_pillow_2", -3.65f, 0.88f, -4.52f, -2.92f, 1.08f, -4.05f, TextureId.PORCELAIN, MeshShape.SPHERE, addCollider = false)
        // Four carved cylindrical canopy posts + top canopy rails
        val bedPosts = listOf(Pair(-4.72f, -4.72f), Pair(-2.68f, -4.72f), Pair(-4.72f, -2.48f), Pair(-2.68f, -2.48f))
        bedPosts.forEachIndexed { idx, (px, pz) ->
            addBox("bed_post_$idx", px - 0.07f, 0f, pz - 0.07f, px + 0.07f, 2.75f, pz + 0.07f, TextureId.OAK_FURNITURE, MeshShape.CYLINDER, addCollider = false)
            addBox("bed_finial_$idx", px - 0.09f, 2.75f, pz - 0.09f, px + 0.09f, 2.93f, pz + 0.09f, TextureId.BRASS_METAL, MeshShape.SPHERE, addCollider = false)
        }
        addBox("bed_canopy_n", -4.75f, 2.66f, -2.54f, -2.65f, 2.76f, -2.42f, TextureId.OAK_FURNITURE, addCollider = false)
        addBox("bed_canopy_s", -4.75f, 2.66f, -4.78f, -2.65f, 2.76f, -4.66f, TextureId.OAK_FURNITURE, addCollider = false)
        addBox("bed_canopy_e", -2.74f, 2.66f, -4.75f, -2.62f, 2.76f, -2.45f, TextureId.OAK_FURNITURE, addCollider = false)
        addBox("bed_canopy_w", -4.78f, 2.66f, -4.75f, -4.66f, 2.76f, -2.45f, TextureId.OAK_FURNITURE, addCollider = false)

        // Bedside Nightstand (holds Brass Candlestick + Flashlight)
        addTableWithLegs("nightstand", -2.25f, -4.72f, -1.25f, -3.92f, 0.76f)
        addBox("candle_holder", -1.92f, 0.76f, -4.42f, -1.72f, 0.84f, -4.22f, TextureId.BRASS_METAL, MeshShape.CYLINDER, addCollider = false)
        addBox("candle_wax", -1.86f, 0.84f, -4.36f, -1.78f, 1.04f, -4.28f, TextureId.PORCELAIN, MeshShape.CYLINDER, addCollider = false)
        addBox("candle_flame", -1.85f, 1.04f, -4.35f, -1.79f, 1.14f, -4.29f, TextureId.BRASS_METAL, MeshShape.SPHERE, addCollider = false, emissive = 1.6f)

        // Ornate Tall Cracked Mirror on West Wall
        addBox("mirror_frame", -4.95f, 0.72f, -0.95f, -4.82f, 2.48f, 0.75f, TextureId.OAK_FURNITURE, addCollider = false)
        addBox("mirror_glass", -4.82f, 0.86f, -0.82f, -4.78f, 2.34f, 0.62f, TextureId.MIRROR_GLASS, addCollider = false, emissive = 0.09f)

        // Mabel's Antique Wooden Armchair (South-East)
        addTableWithLegs("mabel_chair_seat", 0.65f, -4.05f, 1.55f, -3.15f, 0.54f)
        addBox("mabel_chair_back", 0.65f, 0.54f, -4.05f, 1.55f, 1.48f, -3.94f, TextureId.OAK_FURNITURE, addCollider = false)
        addBox("mabel_chair_cushion", 0.72f, 0.54f, -3.92f, 1.48f, 0.62f, -3.22f, TextureId.CRIMSON_FABRIC, addCollider = false)

        // Grand Bedroom Wardrobe (Animated Hiding Spot, East-South)
        addDetailedWardrobe("bed_wardrobe", "hiding_bedroom_wardrobe", 3.85f, -4.65f, 4.88f, -2.95f, facingDirX = -1f)
        // Framed Gothic Manor Painting above Bedroom South Wall
        addBox("bed_painting_frame", -0.65f, 1.55f, -4.95f, 0.85f, 2.85f, -4.86f, TextureId.OAK_FURNITURE, addCollider = false, tintR = 0.82f, tintG = 0.70f, tintB = 0.50f)
        addBox("bed_painting_art", -0.55f, 1.65f, -4.86f, 0.75f, 2.75f, -4.83f, TextureId.ART_HALLWAY, addCollider = false, emissive = 0.09f)

        // Ornate Writing Desk (East-North — holds Diary Note & Brass Puzzle Box)
        addTableWithLegs("bed_desk", 3.65f, -0.95f, 4.88f, 1.25f, 0.82f)
        addBox("bed_desk_lamp_base", 4.45f, 0.82f, -0.78f, 4.67f, 0.90f, -0.56f, TextureId.BRASS_METAL, MeshShape.CYLINDER, addCollider = false)
        addBox("bed_desk_lamp_stem", 4.53f, 0.90f, -0.70f, 4.59f, 1.28f, -0.64f, TextureId.BRASS_METAL, MeshShape.CYLINDER, addCollider = false)
        addBox("bed_desk_lamp_shade", 4.38f, 1.22f, -0.85f, 4.74f, 1.46f, -0.49f, TextureId.CRIMSON_FABRIC, MeshShape.CONE, addCollider = false, emissive = 0.25f)

        // Wooden Travel Trunk (North-West — holds Spare Battery)
        addBox("bed_trunk", -3.95f, 0f, 1.72f, -2.35f, 0.62f, 2.65f, TextureId.OAK_FURNITURE)
        addBox("bed_trunk_trim", -3.97f, 0.54f, 1.70f, -2.33f, 0.64f, 2.67f, TextureId.BRASS_METAL, addCollider = false)

        // ============================================================
        // CHAPTER 2: GRAND GOTHIC HALLWAY (X: -2.8..2.8, Z: 3.0..21.0, Y: 0..3.8)
        // + WEST MABEL CRAWL-VENT ALCOVE (X: -6.8..-2.8, Z: 10.5..14.5, Y: 0..2.5)
        // ============================================================
        addBox("hall_floor", -2.95f, -0.2f, 3.0f, 2.95f, 0f, 21.2f, TextureId.WOOD_FLOOR, uvScaleX = 2.4f, uvScaleY = 7.5f, addCollider = false)
        addBox("hall_ceiling", -2.95f, 3.8f, 3.0f, 2.95f, 4.05f, 21.2f, TextureId.CEILING, uvScaleX = 2f, uvScaleY = 6f, addCollider = false)
        addBox("hall_runner", -0.95f, 0.005f, 3.4f, 0.95f, 0.025f, 20.5f, TextureId.CRIMSON_RUG, uvScaleX = 1f, uvScaleY = 5.5f, addCollider = false)

        // East Hallway Wall + Gothic Pilasters
        addTiledWall("hall_east_wall", 2.8f, 0f, 3.0f, 3.05f, 3.8f, 21.2f)
        // West Hallway Wall split around Mabel's narrow crawl-vent at Z: 11.8..13.2
        addTiledWall("hall_west_south", -3.05f, 0f, 3.0f, -2.8f, 3.8f, 11.8f)
        addTiledWall("hall_west_north", -3.05f, 0f, 13.2f, -2.8f, 3.8f, 21.2f)
        // Upper wall & grate above low crawl-vent (blocks Lily, lets Mabel pass!)
        addBox("hall_vent_upper", -3.05f, 0.80f, 11.8f, -2.8f, 3.8f, 13.2f, TextureId.WALLPAPER, uvScaleX = 1f, uvScaleY = 1.2f, addCollider = true, blocksMabel = false)
        addBox("hall_vent_grate", -2.94f, 0.66f, 11.8f, -2.82f, 0.88f, 13.2f, TextureId.VENT_GRATE, addCollider = true, blocksMabel = false)

        // Hallway North Wall split for Library Doorway (X: -1.0..1.0, Z: 21.0)
        addTiledWall("hall_north_left", -3.05f, 0f, 20.95f, -1.0f, 3.8f, 21.2f)
        addTiledWall("hall_north_right", 1.0f, 0f, 20.95f, 3.05f, 3.8f, 21.2f)
        addBox("hall_north_lintel", -1.1f, 2.52f, 20.92f, 1.1f, 3.8f, 21.22f, TextureId.OAK_FURNITURE, addCollider = false)

        // Architectural Gothic Hallway Columns & Sconces
        listOf(5.8f, 10.6f, 15.8f, 19.6f).forEachIndexed { idx, zPos ->
            addBox("hall_pilaster_w_$idx", -2.78f, 0f, zPos - 0.16f, -2.52f, 3.8f, zPos + 0.16f, TextureId.OAK_FURNITURE, addCollider = false)
            addBox("hall_pilaster_e_$idx", 2.52f, 0f, zPos - 0.16f, 2.78f, 3.8f, zPos + 0.16f, TextureId.OAK_FURNITURE, addCollider = false)
        }
        // Hallway Wall Sconces + Dynamic Lights
        addBox("hall_sconce1_mount", 2.66f, 2.35f, 9.2f, 2.80f, 2.70f, 9.48f, TextureId.BRASS_METAL, addCollider = false)
        addBox("hall_sconce1_globe", 2.52f, 2.46f, 9.25f, 2.70f, 2.64f, 9.43f, TextureId.PORCELAIN, MeshShape.SPHERE, addCollider = false, emissive = 1.3f)
        lights.add(ManorLight(Vec3(2.40f, 2.55f, 9.34f), 0.96f, 0.72f, 0.44f, flickers = true))

        addBox("hall_sconce2_mount", -2.80f, 2.35f, 17.4f, -2.66f, 2.70f, 17.68f, TextureId.BRASS_METAL, addCollider = false)
        addBox("hall_sconce2_globe", -2.70f, 2.46f, 17.45f, -2.52f, 2.64f, 17.63f, TextureId.PORCELAIN, MeshShape.SPHERE, addCollider = false, emissive = 1.2f)
        lights.add(ManorLight(Vec3(-2.35f, 2.55f, 17.54f), 0.84f, 0.64f, 0.42f, flickers = true))

        // Framed Gothic Artworks along the Grand Hallway
        addFramedPainting("hall_art_1", -2.80f, 1.90f, 4.7f, 0.65f, 0.82f, facingDirX = 1f, artTex = TextureId.ART_MABEL, emissive = 0.10f)
        addFramedPainting("hall_art_2", 2.80f, 1.92f, 11.4f, 0.72f, 0.88f, facingDirX = -1f, artTex = TextureId.ART_WATCHER, emissive = 0.09f)
        addFramedPainting("hall_art_3", -2.80f, 1.90f, 15.2f, 0.78f, 0.68f, facingDirX = 1f, artTex = TextureId.ART_HALLWAY, emissive = 0.10f)
        addFramedPainting("hall_art_4", 2.80f, 1.90f, 18.2f, 0.62f, 0.82f, facingDirX = -1f, artTex = TextureId.ART_LILY, emissive = 0.10f)

        // Hallway Console Table (East side — holds Mabel Origin Note)
        addTableWithLegs("hall_console", 1.85f, 4.3f, 2.72f, 5.75f, 0.86f)
        // Hallway Hiding Wardrobes (Animated Double Doors)
        addDetailedWardrobe("hall_wardrobe_west", "hiding_hall_west", -2.75f, 6.45f, -1.78f, 7.85f, facingDirX = 1f)
        addDetailedWardrobe("hall_wardrobe_east", "hiding_hall_east", 1.78f, 13.85f, 2.75f, 15.25f, facingDirX = -1f)
        // Hallway Side Stool (West-North — holds Spare Battery)
        addTableWithLegs("hall_stool", -2.65f, 17.8f, -1.95f, 18.5f, 0.64f)

        // Mabel-Only Crawl-Vent Alcove (X: -6.8..-2.8, Z: 10.5..14.5, Y: 0..2.5)
        addBox("vent_floor", -6.8f, -0.2f, 10.5f, -2.8f, 0f, 14.5f, TextureId.WOOD_FLOOR, uvScaleX = 2f, uvScaleY = 2f, addCollider = false)
        addBox("vent_ceiling", -6.8f, 2.5f, 10.5f, -2.8f, 2.7f, 14.5f, TextureId.CEILING, addCollider = false)
        addTiledWall("vent_west", -6.95f, 0f, 10.4f, -6.75f, 2.5f, 14.6f)
        addTiledWall("vent_south", -6.8f, 0f, 10.35f, -2.8f, 2.5f, 10.55f)
        addTiledWall("vent_north", -6.8f, 0f, 14.45f, -2.8f, 2.5f, 14.65f)
        // Hidden Glowing Crimson Eye Runes (ONLY visible when possessing Mabel!)
        addBox("mabel_hidden_rune_1", -6.74f, 0.25f, 12.0f, -6.68f, 1.05f, 13.0f, TextureId.MABEL_RUNE, addCollider = false, emissive = 1.25f, onlyInMabelVision = true)
        addBox("mabel_hidden_rune_2", -2.79f, 0.20f, 12.1f, -2.74f, 0.78f, 12.9f, TextureId.MABEL_RUNE, addCollider = false, emissive = 1.0f, onlyInMabelVision = true)

        // ============================================================
        // CHAPTER 3: THE GRAND LIBRARY (X: -6..6, Z: 21.0..31.0, Y: 0..4.0)
        // ============================================================
        addBox("lib_floor", -6.2f, -0.2f, 21.0f, 6.2f, 0f, 31.2f, TextureId.WOOD_FLOOR, uvScaleX = 5f, uvScaleY = 4.2f, addCollider = false)
        addBox("lib_ceiling", -6.2f, 4.0f, 21.0f, 6.2f, 4.25f, 31.2f, TextureId.CEILING, uvScaleX = 4f, uvScaleY = 3.5f, addCollider = false)
        addBox("lib_rug", -3.2f, 0.005f, 23.0f, 3.2f, 0.025f, 29.0f, TextureId.CRIMSON_RUG, uvScaleX = 2f, uvScaleY = 2f, addCollider = false)

        // Perimeter Walls
        addTiledWall("lib_south_left", -6.2f, 0f, 20.95f, -2.8f, 4.0f, 21.2f)
        addTiledWall("lib_south_right", 2.8f, 0f, 20.95f, 6.2f, 4.0f, 21.2f)
        addTiledWall("lib_west_wall", -6.2f, 0f, 21.0f, -5.95f, 4.0f, 31.2f)
        addTiledWall("lib_east_wall", 5.95f, 0f, 21.0f, 6.2f, 4.0f, 31.2f)
        addTiledWall("lib_north_left", -6.2f, 0f, 30.95f, -1.0f, 4.0f, 31.2f)
        addTiledWall("lib_north_right", 1.0f, 0f, 30.95f, 6.2f, 4.0f, 31.2f)
        addBox("lib_north_lintel", -1.1f, 2.52f, 30.92f, 1.1f, 4.0f, 31.22f, TextureId.OAK_FURNITURE, addCollider = false)

        // Towering Floor-to-Ceiling Filled Bookshelves along West, East, and Mid Aisles
        addBox("lib_shelf_west_1", -5.92f, 0f, 22.0f, -5.15f, 3.55f, 25.6f, TextureId.BOOKSHELF, uvScaleX = 2f, uvScaleY = 2f)
        addBox("lib_shelf_west_2", -5.92f, 0f, 26.4f, -5.15f, 3.55f, 30.0f, TextureId.BOOKSHELF, uvScaleX = 2f, uvScaleY = 2f)
        addBox("lib_shelf_east_1", 5.15f, 0f, 22.0f, 5.92f, 3.55f, 25.6f, TextureId.BOOKSHELF, uvScaleX = 2f, uvScaleY = 2f)
        addBox("lib_shelf_east_2", 5.15f, 0f, 26.4f, 5.92f, 3.55f, 30.0f, TextureId.BOOKSHELF, uvScaleX = 2f, uvScaleY = 2f)
        // Interior Study Alcove Bookcases
        addBox("lib_aisle_west", -3.4f, 0f, 24.4f, -2.65f, 3.1f, 27.6f, TextureId.BOOKSHELF, uvScaleX = 1.6f, uvScaleY = 1.8f)
        addBox("lib_aisle_east", 2.65f, 0f, 24.4f, 3.4f, 3.1f, 27.6f, TextureId.BOOKSHELF, uvScaleX = 1.6f, uvScaleY = 1.8f)

        // Central Library Study Desk (holds Librarian Ledger & Animated Brass Phonograph)
        addTableWithLegs("lib_study_desk", -1.45f, 25.1f, 1.45f, 26.7f, 0.84f)
        // Arcane Book Symbol Lectern base (3 interactive books & glowing eye seal rendered dynamically in HorrorGLRenderer)
        addBox("lib_lectern_base", -1.85f, 0f, 28.4f, -1.05f, 1.05f, 29.2f, TextureId.OAK_FURNITURE)
        addBox("lib_eye_seal", -1.75f, 0.45f, 28.36f, -1.15f, 0.95f, 28.41f, TextureId.ART_EYE_SEAL, addCollider = false, emissive = 0.25f)

        addChandelier("lib_chandelier", 0f, 4.0f, 26.0f)
        lights.add(ManorLight(Vec3(0f, 3.1f, 26.0f), 0.92f, 0.74f, 0.45f, flickers = false))
        lights.add(ManorLight(Vec3(-1.45f, 1.65f, 28.8f), 0.80f, 0.56f, 0.35f, flickers = true))

        // ============================================================
        // CHAPTER 4: THE DAMP BASEMENT (X: -6..6, Z: 31.0..42.0, Y: 0..3.3)
        // ============================================================
        addBox("base_floor", -6.2f, -0.2f, 31.0f, 6.2f, 0f, 42.2f, TextureId.BASEMENT_STONE, uvScaleX = 5f, uvScaleY = 4.5f, addCollider = false)
        addBox("base_ceiling", -6.2f, 3.3f, 31.0f, 6.2f, 3.55f, 42.2f, TextureId.BASEMENT_STONE, uvScaleX = 4f, uvScaleY = 4f, addCollider = false, tintR = 0.75f, tintG = 0.75f, tintB = 0.8f)

        addTiledWall("base_west_wall", -6.2f, 0f, 31.0f, -5.95f, 3.3f, 42.2f, TextureId.BASEMENT_STONE)
        addTiledWall("base_east_wall", 5.95f, 0f, 31.0f, 6.2f, 3.3f, 42.2f, TextureId.BASEMENT_STONE)
        addTiledWall("base_north_left", -6.2f, 0f, 41.95f, -1.0f, 3.3f, 42.2f, TextureId.BASEMENT_STONE)
        addTiledWall("base_north_right", 1.0f, 0f, 41.95f, 6.2f, 3.3f, 42.2f, TextureId.BASEMENT_STONE)
        addBox("base_north_lintel", -1.1f, 2.48f, 41.92f, 1.1f, 3.3f, 42.22f, TextureId.RUSTED_METAL, addCollider = false)

        // Heavy Cylindrical Stone Support Pillars (Provide Stealth Cover from Watcher!)
        listOf(
            Pair(-2.8f, 34.4f), Pair(2.8f, 34.4f),
            Pair(-2.8f, 38.6f), Pair(2.8f, 38.6f)
        ).forEachIndexed { idx, (px, pz) ->
            addBox("base_col_$idx", px - 0.36f, 0f, pz - 0.36f, px + 0.36f, 3.3f, pz + 0.36f, TextureId.BASEMENT_STONE, MeshShape.CYLINDER, uvScaleX = 1.5f, uvScaleY = 2.2f)
        }

        // Industrial Rusted Steam Pipes running along ceiling & West/East walls
        addBox("base_pipe_west", -5.65f, 0f, 32.8f, -5.35f, 3.3f, 33.1f, TextureId.RUSTED_METAL, MeshShape.CYLINDER, addCollider = false)
        addBox("base_pipe_west_2", -5.65f, 0f, 36.2f, -5.35f, 3.3f, 36.5f, TextureId.RUSTED_METAL, MeshShape.CYLINDER, addCollider = false)
        addBox("base_pipe_east", 5.35f, 0f, 35.0f, 5.65f, 3.3f, 35.3f, TextureId.RUSTED_METAL, MeshShape.CYLINDER, addCollider = false)
        addBox("base_boiler", 4.15f, 0f, 37.0f, 5.80f, 2.35f, 38.8f, TextureId.RUSTED_METAL, MeshShape.CYLINDER)

        // Abandoned Lab Desk (holds Symbolic Eye-Bond Dossier & Glassware)
        addTableWithLegs("base_lab_desk", -5.45f, 37.4f, -3.95f, 39.8f, 0.86f, TextureId.RUSTED_METAL)
        addBox("base_flask_1", -5.15f, 0.86f, 38.9f, -4.95f, 1.18f, 39.1f, TextureId.MIRROR_GLASS, MeshShape.CYLINDER, addCollider = false, emissive = 0.15f)
        addBox("base_flask_2", -4.85f, 0.86f, 39.15f, -4.65f, 1.10f, 39.35f, TextureId.MIRROR_GLASS, MeshShape.SPHERE, addCollider = false, emissive = 0.15f)

        // West Fuse Crate & East Boiler Shelf
        addBox("base_fuse_crate", -5.65f, 0f, 33.4f, -4.65f, 0.72f, 34.4f, TextureId.OAK_FURNITURE)
        addTableWithLegs("base_east_shelf", 4.65f, 33.2f, 5.75f, 34.8f, 0.82f, TextureId.RUSTED_METAL)

        // Main Electrical Fuse Breaker Panel (North-East wall)
        addBox("base_fuse_panel", 1.75f, 1.05f, 41.68f, 2.75f, 2.15f, 41.94f, TextureId.FUSE_PANEL, addCollider = false, emissive = 0.18f)

        // Basement Metal Hiding Lockers (2 Animated Stealth Spots)
        addDetailedWardrobe("base_locker_west", "hiding_basement_west", -5.85f, 35.0f, -4.90f, 36.2f, facingDirX = 1f, tex = TextureId.RUSTED_METAL)
        addDetailedWardrobe("base_locker_east", "hiding_basement_east", 4.90f, 39.5f, 5.85f, 40.7f, facingDirX = -1f, tex = TextureId.RUSTED_METAL)

        // Cold Industrial Flickering Basement Lights
        lights.add(ManorLight(Vec3(0f, 3.05f, 35.5f), 0.62f, 0.72f, 0.78f, flickers = true))
        lights.add(ManorLight(Vec3(2.25f, 2.4f, 40.5f), 0.78f, 0.50f, 0.36f, flickers = true))

        // ============================================================
        // CHAPTER 5: THE DOLL ROOM (X: -5.5..5.5, Z: 42.0..52.0, Y: 0..3.6)
        // ============================================================
        addBox("doll_floor", -5.7f, -0.2f, 42.0f, 5.7f, 0f, 52.2f, TextureId.WOOD_FLOOR, uvScaleX = 4.5f, uvScaleY = 4.2f, addCollider = false)
        addBox("doll_ceiling", -5.7f, 3.6f, 42.0f, 5.7f, 3.85f, 52.2f, TextureId.CEILING, uvScaleX = 3.5f, uvScaleY = 3.5f, addCollider = false)
        addBox("doll_rug", -2.6f, 0.005f, 44.5f, 2.6f, 0.025f, 49.8f, TextureId.CRIMSON_RUG, addCollider = false)

        addTiledWall("doll_west_wall", -5.7f, 0f, 42.0f, -5.45f, 3.6f, 52.2f)
        addTiledWall("doll_east_wall", 5.45f, 0f, 42.0f, 5.7f, 3.6f, 52.2f)
        addTiledWall("doll_north_left", -5.7f, 0f, 51.95f, -1.0f, 3.6f, 52.2f)
        addTiledWall("doll_north_right", 1.0f, 0f, 51.95f, 5.7f, 3.6f, 52.2f)
        addBox("doll_north_lintel", -1.1f, 2.52f, 51.92f, 1.1f, 3.6f, 52.22f, TextureId.OAK_FURNITURE, addCollider = false)

        // Display Shelves along West and East walls holding 6 silent antique porcelain dolls!
        addBox("doll_shelf_west", -5.40f, 0f, 43.4f, -4.45f, 0.92f, 50.6f, TextureId.OAK_FURNITURE)
        addBox("doll_shelf_east", 4.45f, 0f, 43.4f, 5.40f, 0.92f, 50.6f, TextureId.OAK_FURNITURE)

        // 6 Antique Workshop Dolls sitting on the display benches facing Lily
        antiqueDolls.add(AntiqueDollProp(Vec3(-4.85f, 0.92f, 44.6f), yaw = 1.45f, dressR = 0.72f, dressG = 0.65f, dressB = 0.78f))
        antiqueDolls.add(AntiqueDollProp(Vec3(-4.85f, 0.92f, 47.0f), yaw = 1.57f, dressR = 0.58f, dressG = 0.68f, dressB = 0.66f))
        antiqueDolls.add(AntiqueDollProp(Vec3(-4.85f, 0.92f, 49.4f), yaw = 1.72f, dressR = 0.78f, dressG = 0.70f, dressB = 0.60f))
        antiqueDolls.add(AntiqueDollProp(Vec3(4.85f, 0.92f, 44.6f), yaw = -1.45f, dressR = 0.68f, dressG = 0.54f, dressB = 0.62f))
        antiqueDolls.add(AntiqueDollProp(Vec3(4.85f, 0.92f, 47.0f), yaw = -1.57f, dressR = 0.60f, dressG = 0.62f, dressB = 0.76f))
        antiqueDolls.add(AntiqueDollProp(Vec3(4.85f, 0.92f, 49.4f), yaw = -1.72f, dressR = 0.76f, dressG = 0.62f, dressB = 0.58f))

        // Dollmaker's Workbench (South-West — holds Doll Room Journal)
        addTableWithLegs("doll_workbench", -3.9f, 42.6f, -2.0f, 43.6f, 0.84f)
        // Framed Portraits of Mabel & Lily watching over the Doll Room
        addFramedPainting("doll_art_mabel", -5.45f, 2.25f, 47.0f, 0.72f, 0.90f, facingDirX = 1f, artTex = TextureId.ART_MABEL, emissive = 0.14f)
        addFramedPainting("doll_art_lily", 5.45f, 2.25f, 47.0f, 0.72f, 0.90f, facingDirX = -1f, artTex = TextureId.ART_LILY, emissive = 0.14f)
        // Central Velvet Pedestal where Mabel confronts Lily
        addBox("doll_pedestal_base", -0.65f, 0f, 46.75f, 0.65f, 0.68f, 48.05f, TextureId.OAK_FURNITURE, MeshShape.CYLINDER)
        addBox("doll_pedestal_velvet", -0.58f, 0.68f, 46.82f, 0.58f, 0.76f, 47.98f, TextureId.CRIMSON_FABRIC, MeshShape.CYLINDER, addCollider = false)

        addChandelier("doll_chandelier", 0f, 3.6f, 47.4f)
        lights.add(ManorLight(Vec3(0f, 2.75f, 47.4f), 0.96f, 0.60f, 0.54f, flickers = false))

        // ============================================================
        // CHAPTER 6: GRAND EXIT FOYER (X: -6..6, Z: 52.0..62.0, Y: 0..4.4)
        // ============================================================
        addBox("foyer_floor", -6.2f, -0.2f, 52.0f, 6.2f, 0f, 62.2f, TextureId.BASEMENT_STONE, uvScaleX = 5f, uvScaleY = 4.5f, addCollider = false, tintR = 1.05f, tintG = 1.02f, tintB = 0.98f)
        addBox("foyer_ceiling", -6.2f, 4.4f, 52.0f, 6.2f, 4.65f, 62.2f, TextureId.CEILING, uvScaleX = 4f, uvScaleY = 4f, addCollider = false)
        addBox("foyer_runner", -1.4f, 0.005f, 52.4f, 1.4f, 0.025f, 61.5f, TextureId.CRIMSON_RUG, uvScaleX = 1.2f, uvScaleY = 3.5f, addCollider = false)

        addTiledWall("foyer_west_wall", -6.2f, 0f, 52.0f, -5.95f, 4.4f, 62.2f)
        addTiledWall("foyer_east_wall", 5.95f, 0f, 52.0f, 6.2f, 4.4f, 62.2f)
        addTiledWall("foyer_north_wall", -6.2f, 0f, 61.95f, 6.2f, 4.4f, 62.25f)

        // Towering Grand Manor Exit Double Doors on North Wall (X: -1.65..1.65, Z: 61.82) + Glowing Eye Medallion
        addBox("grand_exit_frame", -1.85f, 0f, 61.70f, 1.85f, 3.45f, 61.95f, TextureId.OAK_FURNITURE, addCollider = false)
        addBox("grand_exit_door_mesh", -1.62f, 0f, 61.66f, 1.62f, 3.22f, 61.86f, TextureId.GRAND_EXIT_DOOR, addCollider = false, emissive = 0.14f)
        addBox("grand_exit_eye_seal", -0.52f, 1.58f, 61.60f, 0.52f, 2.52f, 61.66f, TextureId.ART_EYE_SEAL, addCollider = false, emissive = 0.45f)

        // 4 Towering Gothic Cylindrical Pillars (Provide Cover during Final Watcher Encounter!)
        listOf(
            Pair(-3.1f, 55.2f), Pair(3.1f, 55.2f),
            Pair(-3.1f, 59.0f), Pair(3.1f, 59.0f)
        ).forEachIndexed { idx, (px, pz) ->
            addBox("foyer_col_$idx", px - 0.42f, 0f, pz - 0.42f, px + 0.42f, 4.4f, pz + 0.42f, TextureId.BASEMENT_STONE, MeshShape.CYLINDER, uvScaleX = 1.5f, uvScaleY = 2.8f)
        }

        // Foyer Hiding Wardrobes (Animated Double Doors)
        addDetailedWardrobe("foyer_wardrobe_west", "hiding_foyer_west", -5.85f, 56.2f, -4.88f, 57.6f, facingDirX = 1f)
        addDetailedWardrobe("foyer_wardrobe_east", "hiding_foyer_east", 4.88f, 56.2f, 5.85f, 57.6f, facingDirX = -1f)

        addChandelier("foyer_chandelier", 0f, 4.4f, 57.2f)
        lights.add(ManorLight(Vec3(0f, 3.45f, 57.2f), 1.05f, 0.85f, 0.62f, flickers = false))
        lights.add(ManorLight(Vec3(0f, 2.8f, 61.1f), 0.85f, 0.90f, 1.05f, flickers = false))

        // ============================================================
        // INTERACTIVE DOORS (5 Interconnected Chapter Thresholds)
        // ============================================================
        val doors = mutableMapOf(
            BEDROOM_DOOR_ID to DoorState(
                id = BEDROOM_DOOR_ID,
                titleFa = "درِ بلوطی اتاق خواب",
                hingePos = Vec3(-1.0f, 0f, 3.05f),
                closedCollider = AABB(-1.02f, 0f, 2.90f, 1.02f, 2.50f, 3.24f, id = BEDROOM_DOOR_ID),
                width = 2.0f,
                height = 2.48f,
                thickness = 0.15f,
                requiredKeyId = "key_bedroom"
            ),
            LIBRARY_DOOR_ID to DoorState(
                id = LIBRARY_DOOR_ID,
                titleFa = "درِ سنگین کتابخانه",
                hingePos = Vec3(-1.0f, 0f, 21.05f),
                closedCollider = AABB(-1.02f, 0f, 20.90f, 1.02f, 2.52f, 21.24f, id = LIBRARY_DOOR_ID),
                width = 2.0f,
                height = 2.50f,
                thickness = 0.16f,
                requiredKeyId = "key_library"
            ),
            BASEMENT_DOOR_ID to DoorState(
                id = BASEMENT_DOOR_ID,
                titleFa = "درِ آهنی زیرزمین",
                hingePos = Vec3(-1.0f, 0f, 31.05f),
                closedCollider = AABB(-1.02f, 0f, 30.90f, 1.02f, 2.52f, 31.24f, id = BASEMENT_DOOR_ID),
                width = 2.0f,
                height = 2.50f,
                thickness = 0.16f,
                requiredKeyId = "key_basement",
                texture = TextureId.RUSTED_METAL
            ),
            DOLL_ROOM_DOOR_ID to DoorState(
                id = DOLL_ROOM_DOOR_ID,
                titleFa = "درِ مغناطیسی اتاق عروسک‌ها",
                hingePos = Vec3(-1.0f, 0f, 42.05f),
                closedCollider = AABB(-1.02f, 0f, 41.90f, 1.02f, 2.48f, 42.24f, id = DOLL_ROOM_DOOR_ID),
                width = 2.0f,
                height = 2.46f,
                thickness = 0.16f,
                requiredKeyId = "power_restored",
                texture = TextureId.RUSTED_METAL
            ),
            FOYER_DOOR_ID to DoorState(
                id = FOYER_DOOR_ID,
                titleFa = "درِ سرسرای بزرگ خروجی",
                hingePos = Vec3(-1.0f, 0f, 52.05f),
                closedCollider = AABB(-1.02f, 0f, 51.90f, 1.02f, 2.52f, 52.24f, id = FOYER_DOOR_ID),
                width = 2.0f,
                height = 2.50f,
                thickness = 0.16f,
                requiredKeyId = "key_foyer",
                texture = TextureId.GRAND_EXIT_DOOR
            )
        )

        // ============================================================
        // INTERACTABLE OBJECTS ACROSS ALL 6 CHAPTERS
        // ============================================================
        val interactables = mutableMapOf(
            // --- Chapter 1: Bedroom ---
            "item_flashlight" to InteractableObject(
                id = "item_flashlight",
                titleFa = "چراغ‌قوه برنجی",
                titleEn = "Brass Flashlight",
                promptFa = "برداشتن چراغ‌قوه قدیمی",
                promptEn = "Pick up antique flashlight",
                type = InteractableType.FLASHLIGHT,
                position = Vec3(-1.55f, 0.82f, -4.25f),
                interactRadius = 2.2f,
                lilyOnly = true
            ),
            "obj_mirror" to InteractableObject(
                id = "obj_mirror",
                titleFa = "آینه ترک‌خورده",
                titleEn = "Cracked Mirror",
                promptFa = "نگاه کردن در آینه",
                promptEn = "Look into the mirror",
                type = InteractableType.MIRROR,
                position = Vec3(-4.72f, 1.50f, -0.10f),
                interactRadius = 2.2f,
                lilyOnly = true
            ),
            "npc_mabel" to InteractableObject(
                id = "npc_mabel",
                titleFa = "عروسک میبل",
                titleEn = "Mabel the Doll",
                promptFa = "گفت‌وگو با میبل",
                promptEn = "Speak with Mabel",
                type = InteractableType.MABEL,
                position = Vec3(1.10f, 0.85f, -3.55f),
                interactRadius = 2.3f,
                lilyOnly = true
            ),
            "note_bedroom_diary" to InteractableObject(
                id = "note_bedroom_diary",
                titleFa = "برگهٔ یادداشت",
                titleEn = "Torn Diary Note",
                promptFa = "خواندن یادداشت روی میز",
                promptEn = "Read note on desk",
                type = InteractableType.NOTE,
                position = Vec3(4.18f, 0.88f, -0.25f),
                interactRadius = 2.2f,
                noteId = "note_bedroom_diary",
                lilyOnly = true
            ),
            "puzzle_bedroom_box" to InteractableObject(
                id = "puzzle_bedroom_box",
                titleFa = "جعبه برنجی قفل‌دار",
                titleEn = "Locked Brass Box",
                promptFa = "بررسی قفل سه‌رقمی جعبه",
                promptEn = "Inspect 3-digit lockbox",
                type = InteractableType.PUZZLE_BOX,
                position = Vec3(4.18f, 0.94f, 0.58f),
                interactRadius = 2.2f,
                lilyOnly = true
            ),
            "item_battery_bedroom" to InteractableObject(
                id = "item_battery_bedroom",
                titleFa = "باتری چراغ‌قوه",
                titleEn = "Flashlight Battery",
                promptFa = "برداشتن باتری یدکی",
                promptEn = "Pick up spare battery",
                type = InteractableType.BATTERY,
                position = Vec3(-3.15f, 0.70f, 2.15f),
                interactRadius = 2.1f,
                lilyOnly = true
            ),
            "hiding_bed" to InteractableObject(
                id = "hiding_bed",
                titleFa = "زیر تخت قدیمی",
                titleEn = "Under the Bed",
                promptFa = "مخفی شدن زیر تخت",
                promptEn = "Hide under the bed",
                type = InteractableType.HIDING_BED,
                position = Vec3(-2.55f, 0.45f, -3.50f),
                interactRadius = 2.0f,
                lilyOnly = true,
                hidingInsidePos = Vec3(-3.65f, 0f, -3.50f),
                hidingExitPos = Vec3(-1.95f, 0f, -3.10f),
                hidingLookYaw = 1.2f
            ),
            "hiding_bedroom_wardrobe" to InteractableObject(
                id = "hiding_bedroom_wardrobe",
                titleFa = "کمد چوبی اتاق",
                titleEn = "Bedroom Wardrobe",
                promptFa = "مخفی شدن داخل کمد",
                promptEn = "Hide inside wardrobe",
                type = InteractableType.HIDING_WARDROBE,
                position = Vec3(3.75f, 1.15f, -3.80f),
                interactRadius = 2.0f,
                lilyOnly = true,
                hidingInsidePos = Vec3(4.32f, 0f, -3.80f),
                hidingExitPos = Vec3(3.20f, 0f, -3.80f),
                hidingLookYaw = -1.57f
            ),
            "interact_door_bedroom" to InteractableObject(
                id = "interact_door_bedroom",
                titleFa = "درِ اتاق خواب",
                titleEn = "Bedroom Door",
                promptFa = "باز کردن درِ اتاق خواب",
                promptEn = "Open bedroom door",
                type = InteractableType.DOOR,
                position = Vec3(0.0f, 1.20f, 2.95f),
                interactRadius = 2.2f,
                doorId = BEDROOM_DOOR_ID,
                requiresItemId = "key_bedroom",
                lilyOnly = true
            ),

            // --- Chapter 2: Grand Hallway & Mabel Vent ---
            "note_mabel_origin" to InteractableObject(
                id = "note_mabel_origin",
                titleFa = "یادداشت آزمایش شماره ۷",
                titleEn = "Experiment No. 7 Note",
                promptFa = "خواندن یادداشت مچاله‌شده",
                promptEn = "Read crumpled note",
                type = InteractableType.NOTE,
                position = Vec3(2.25f, 0.92f, 5.02f),
                interactRadius = 2.1f,
                noteId = "note_mabel_origin",
                lilyOnly = true
            ),
            "hiding_hall_west" to InteractableObject(
                id = "hiding_hall_west",
                titleFa = "کمد راهرو (غرب)",
                titleEn = "West Hallway Wardrobe",
                promptFa = "مخفی شدن داخل کمد",
                promptEn = "Hide inside wardrobe",
                type = InteractableType.HIDING_WARDROBE,
                position = Vec3(-1.72f, 1.15f, 7.15f),
                interactRadius = 2.1f,
                lilyOnly = true,
                hidingInsidePos = Vec3(-2.22f, 0f, 7.15f),
                hidingExitPos = Vec3(-1.15f, 0f, 7.15f),
                hidingLookYaw = 1.57f
            ),
            "hiding_hall_east" to InteractableObject(
                id = "hiding_hall_east",
                titleFa = "کمد راهرو (شرق)",
                titleEn = "East Hallway Wardrobe",
                promptFa = "مخفی شدن داخل کمد",
                promptEn = "Hide inside wardrobe",
                type = InteractableType.HIDING_WARDROBE,
                position = Vec3(1.72f, 1.15f, 14.55f),
                interactRadius = 2.1f,
                lilyOnly = true,
                hidingInsidePos = Vec3(2.22f, 0f, 14.55f),
                hidingExitPos = Vec3(1.15f, 0f, 14.55f),
                hidingLookYaw = -1.57f
            ),
            "vent_mabel_gap" to InteractableObject(
                id = "vent_mabel_gap",
                titleFa = "دریچهٔ باریک انباری",
                titleEn = "Narrow Utility Vent",
                promptFa = "کنترل میبل برای عبور از شکاف",
                promptEn = "Possess Mabel to crawl through",
                type = InteractableType.MABEL_VENT,
                position = Vec3(-2.65f, 0.50f, 12.50f),
                interactRadius = 2.5f,
                lilyOnly = true
            ),
            "key_library" to InteractableObject(
                id = "key_library",
                titleFa = "کلید برنجی کتابخانه",
                titleEn = "Brass Library Key",
                promptFa = "برداشتن کلید کتابخانه (با میبل)",
                promptEn = "Pick up Library Key (as Mabel)",
                type = InteractableType.KEY,
                position = Vec3(-5.75f, 0.22f, 12.50f),
                interactRadius = 2.0f,
                mabelOnly = true
            ),
            "item_battery_hall" to InteractableObject(
                id = "item_battery_hall",
                titleFa = "باتری چراغ‌قوه",
                titleEn = "Flashlight Battery",
                promptFa = "برداشتن باتری یدکی",
                promptEn = "Pick up spare battery",
                type = InteractableType.BATTERY,
                position = Vec3(-2.30f, 0.72f, 18.15f),
                interactRadius = 2.1f,
                lilyOnly = true
            ),
            "interact_door_library" to InteractableObject(
                id = "interact_door_library",
                titleFa = "درِ سنگین کتابخانه",
                titleEn = "Heavy Library Door",
                promptFa = "باز کردن درِ کتابخانه",
                promptEn = "Unlock the Library",
                type = InteractableType.DOOR,
                position = Vec3(0.0f, 1.20f, 20.90f),
                interactRadius = 2.3f,
                doorId = LIBRARY_DOOR_ID,
                requiresItemId = "key_library",
                lilyOnly = true
            ),

            // --- Chapter 3: The Library ---
            "note_library_symbols" to InteractableObject(
                id = "note_library_symbols",
                titleFa = "دفتر ثبت کتابدار",
                titleEn = "Librarian's Ledger",
                promptFa = "خواندن دفترچه روی میز مطالعه",
                promptEn = "Read study desk ledger",
                type = InteractableType.NOTE,
                position = Vec3(-0.65f, 0.90f, 25.85f),
                interactRadius = 2.2f,
                noteId = "note_library_symbols",
                lilyOnly = true
            ),
            "obj_library_phonograph" to InteractableObject(
                id = "obj_library_phonograph",
                titleFa = "گرامافون قدیمی",
                titleEn = "Antique Phonograph",
                promptFa = "پخش نوار صوتی ضبط‌شده",
                promptEn = "Play recorded memory",
                type = InteractableType.AUDIO_RECORDER,
                position = Vec3(0.90f, 1.22f, 25.85f),
                interactRadius = 2.2f,
                lilyOnly = true
            ),
            "puzzle_library_books" to InteractableObject(
                id = "puzzle_library_books",
                titleFa = "سکو و کتاب‌های نمادین",
                titleEn = "Arcane Book Lectern",
                promptFa = "حل معمای ترتیب کتاب‌ها",
                promptEn = "Solve the book symbol puzzle",
                type = InteractableType.LIBRARY_PUZZLE,
                position = Vec3(-1.45f, 1.12f, 28.80f),
                interactRadius = 2.3f,
                lilyOnly = true
            ),
            "item_battery_library" to InteractableObject(
                id = "item_battery_library",
                titleFa = "باتری چراغ‌قوه",
                titleEn = "Flashlight Battery",
                promptFa = "برداشتن باتری یدکی",
                promptEn = "Pick up spare battery",
                type = InteractableType.BATTERY,
                position = Vec3(1.10f, 0.92f, 25.35f),
                interactRadius = 2.1f,
                lilyOnly = true
            ),
            "interact_door_basement" to InteractableObject(
                id = "interact_door_basement",
                titleFa = "درِ آهنی زیرزمین",
                titleEn = "Iron Basement Door",
                promptFa = "باز کردن درِ زیرزمین",
                promptEn = "Unlock Basement door",
                type = InteractableType.DOOR,
                position = Vec3(0.0f, 1.20f, 30.90f),
                interactRadius = 2.3f,
                doorId = BASEMENT_DOOR_ID,
                requiresItemId = "key_basement",
                lilyOnly = true
            ),

            // --- Chapter 4: The Damp Basement ---
            "note_basement_truth" to InteractableObject(
                id = "note_basement_truth",
                titleFa = "سند پیوند بینایی",
                titleEn = "Sight-Bond Dossier",
                promptFa = "خواندن پروندهٔ آزمایشگاه",
                promptEn = "Read lab dossier",
                type = InteractableType.NOTE,
                position = Vec3(-4.55f, 0.92f, 38.4f),
                interactRadius = 2.3f,
                noteId = "note_basement_truth",
                lilyOnly = true
            ),
            "item_fuse_1" to InteractableObject(
                id = "item_fuse_1",
                titleFa = "فیوز سرامیکی (۱)",
                titleEn = "Ceramic Fuse (1)",
                promptFa = "برداشتن فیوز برق اول",
                promptEn = "Pick up first ceramic fuse",
                type = InteractableType.FUSE_ITEM,
                position = Vec3(-5.10f, 0.80f, 33.9f),
                interactRadius = 2.2f,
                lilyOnly = true
            ),
            "item_fuse_2" to InteractableObject(
                id = "item_fuse_2",
                titleFa = "فیوز سرامیکی (۲)",
                titleEn = "Ceramic Fuse (2)",
                promptFa = "برداشتن فیوز برق دوم",
                promptEn = "Pick up second ceramic fuse",
                type = InteractableType.FUSE_ITEM,
                position = Vec3(5.15f, 0.90f, 34.0f),
                interactRadius = 2.2f,
                lilyOnly = true
            ),
            "obj_fuse_panel" to InteractableObject(
                id = "obj_fuse_panel",
                titleFa = "تابلوی برق زیرزمین",
                titleEn = "Main Breaker Panel",
                promptFa = "نصب فیوزها و وصل برق",
                promptEn = "Install fuses & restore power",
                type = InteractableType.FUSE_PANEL,
                position = Vec3(2.25f, 1.55f, 41.55f),
                interactRadius = 2.4f,
                lilyOnly = true
            ),
            "hiding_basement_west" to InteractableObject(
                id = "hiding_basement_west",
                titleFa = "کمد فلزی زیرزمین (غرب)",
                titleEn = "West Basement Locker",
                promptFa = "مخفی شدن داخل کمد فلزی",
                promptEn = "Hide inside metal locker",
                type = InteractableType.HIDING_WARDROBE,
                position = Vec3(-4.85f, 1.15f, 35.6f),
                interactRadius = 2.1f,
                lilyOnly = true,
                hidingInsidePos = Vec3(-5.35f, 0f, 35.6f),
                hidingExitPos = Vec3(-4.25f, 0f, 35.6f),
                hidingLookYaw = 1.57f
            ),
            "hiding_basement_east" to InteractableObject(
                id = "hiding_basement_east",
                titleFa = "کمد فلزی زیرزمین (شرق)",
                titleEn = "East Basement Locker",
                promptFa = "مخفی شدن داخل کمد فلزی",
                promptEn = "Hide inside metal locker",
                type = InteractableType.HIDING_WARDROBE,
                position = Vec3(4.85f, 1.15f, 40.1f),
                interactRadius = 2.1f,
                lilyOnly = true,
                hidingInsidePos = Vec3(5.35f, 0f, 40.1f),
                hidingExitPos = Vec3(4.25f, 0f, 40.1f),
                hidingLookYaw = -1.57f
            ),
            "interact_door_doll_room" to InteractableObject(
                id = "interact_door_doll_room",
                titleFa = "درِ اتاق عروسک‌ها",
                titleEn = "Doll Room Door",
                promptFa = "ورود به اتاق عروسک‌ها",
                promptEn = "Open Doll Room door",
                type = InteractableType.DOOR,
                position = Vec3(0.0f, 1.20f, 41.90f),
                interactRadius = 2.3f,
                doorId = DOLL_ROOM_DOOR_ID,
                requiresItemId = "power_restored",
                lilyOnly = true
            ),

            // --- Chapter 5: The Doll Room ---
            "note_doll_room_past" to InteractableObject(
                id = "note_doll_room_past",
                titleFa = "دفترچه کارگاه عروسک‌ساز",
                titleEn = "Dollmaker's Journal",
                promptFa = "خواندن دفترچه عروسک‌ساز",
                promptEn = "Read Dollmaker's journal",
                type = InteractableType.NOTE,
                position = Vec3(-2.95f, 0.90f, 43.1f),
                interactRadius = 2.2f,
                noteId = "note_doll_room_past",
                lilyOnly = true
            ),
            "item_battery_doll_room" to InteractableObject(
                id = "item_battery_doll_room",
                titleFa = "باتری چراغ‌قوه",
                titleEn = "Flashlight Battery",
                promptFa = "برداشتن باتری یدکی",
                promptEn = "Pick up spare battery",
                type = InteractableType.BATTERY,
                position = Vec3(-2.35f, 0.90f, 43.1f),
                interactRadius = 2.1f,
                lilyOnly = true
            ),
            "npc_mabel_doll_room" to InteractableObject(
                id = "npc_mabel_doll_room",
                titleFa = "میبل (روی سکو)",
                titleEn = "Mabel (On Pedestal)",
                promptFa = "روبه‌رو شدن با میبل",
                promptEn = "Confront Mabel",
                type = InteractableType.MABEL_DOLL_ROOM,
                position = Vec3(0.0f, 0.95f, 47.4f),
                interactRadius = 2.5f,
                lilyOnly = true
            ),
            "interact_door_foyer" to InteractableObject(
                id = "interact_door_foyer",
                titleFa = "درِ سرسرای خروجی",
                titleEn = "Grand Exit Foyer Door",
                promptFa = "ورود به سرسرای نهایی",
                promptEn = "Enter Grand Exit Foyer",
                type = InteractableType.DOOR,
                position = Vec3(0.0f, 1.20f, 51.90f),
                interactRadius = 2.3f,
                doorId = FOYER_DOOR_ID,
                requiresItemId = "key_foyer",
                lilyOnly = true
            ),

            // --- Chapter 6: Grand Exit Foyer ---
            "hiding_foyer_west" to InteractableObject(
                id = "hiding_foyer_west",
                titleFa = "کمد سرسرا (غرب)",
                titleEn = "West Foyer Wardrobe",
                promptFa = "مخفی شدن داخل کمد",
                promptEn = "Hide inside wardrobe",
                type = InteractableType.HIDING_WARDROBE,
                position = Vec3(-4.82f, 1.15f, 56.9f),
                interactRadius = 2.2f,
                lilyOnly = true,
                hidingInsidePos = Vec3(-5.35f, 0f, 56.9f),
                hidingExitPos = Vec3(-4.20f, 0f, 56.9f),
                hidingLookYaw = 1.57f
            ),
            "hiding_foyer_east" to InteractableObject(
                id = "hiding_foyer_east",
                titleFa = "کمد سرسرا (شرق)",
                titleEn = "East Foyer Wardrobe",
                promptFa = "مخفی شدن داخل کمد",
                promptEn = "Hide inside wardrobe",
                type = InteractableType.HIDING_WARDROBE,
                position = Vec3(4.82f, 1.15f, 56.9f),
                interactRadius = 2.2f,
                lilyOnly = true,
                hidingInsidePos = Vec3(5.35f, 0f, 56.9f),
                hidingExitPos = Vec3(4.20f, 0f, 56.9f),
                hidingLookYaw = -1.57f
            ),
            "obj_manor_exit" to InteractableObject(
                id = "obj_manor_exit",
                titleFa = "درهای بزرگ خروجی عمارت",
                titleEn = "Grand Manor Exit Doors",
                promptFa = "تصمیم نهایی و خروج از عمارت",
                promptEn = "Make Final Choice & Exit Manor",
                type = InteractableType.MANOR_EXIT,
                position = Vec3(0.0f, 1.40f, 61.45f),
                interactRadius = 2.8f,
                lilyOnly = true
            )
        )

        val hallwayZone = WatcherZone(
            id = "hallway",
            waypoints = listOf(
                Vec3(0.0f, 0f, 19.2f),
                Vec3(-0.65f, 0f, 14.8f),
                Vec3(0.65f, 0f, 10.2f),
                Vec3(-0.40f, 0f, 5.8f),
                Vec3(0.45f, 0f, 12.6f)
            ),
            minX = -1.6f, maxX = 1.6f,
            minZ = 3.5f, maxZ = 20.2f
        )

        val basementZone = WatcherZone(
            id = "basement",
            waypoints = listOf(
                Vec3(0.0f, 0f, 33.2f),
                Vec3(-1.2f, 0f, 36.5f),
                Vec3(1.2f, 0f, 39.8f),
                Vec3(0.0f, 0f, 36.8f)
            ),
            minX = -4.2f, maxX = 4.2f,
            minZ = 31.8f, maxZ = 41.2f
        )

        val foyerZone = WatcherZone(
            id = "foyer",
            waypoints = listOf(
                Vec3(0.0f, 0f, 59.5f),
                Vec3(-1.8f, 0f, 57.0f),
                Vec3(1.8f, 0f, 57.0f),
                Vec3(0.0f, 0f, 54.4f)
            ),
            minX = -4.2f, maxX = 4.2f,
            minZ = 52.8f, maxZ = 60.8f
        )

        return VerticalSliceWorldData(
            staticBoxes = boxes,
            staticColliders = colliders,
            doors = doors,
            wardrobes = wardrobes,
            interactables = interactables,
            lights = lights,
            antiqueDolls = antiqueDolls,
            hallwayZone = hallwayZone,
            basementZone = basementZone,
            foyerZone = foyerZone,
            watcherWaypoints = hallwayZone.waypoints,
            mabelDefaultPos = Vec3(1.10f, 0.62f, -3.55f),
            mabelVentSpawnPos = Vec3(-2.35f, 0f, 12.50f),
            lilyVentReturnPos = Vec3(-1.65f, 0f, 12.50f),
            mabelDollRoomPos = Vec3(0.0f, 0.76f, 47.40f),
            mabelFoyerPos = Vec3(0.85f, 0.0f, 60.85f)
        )
    }
}
