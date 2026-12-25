package com.example.game.graphics

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.opengl.GLES30
import android.opengl.GLUtils
import com.example.R
import kotlin.math.sin

enum class TextureId {
    WALLPAPER,
    WOOD_FLOOR,
    CEILING,
    OAK_FURNITURE,
    CRIMSON_RUG,
    MIRROR_GLASS,
    PORCELAIN,
    MABEL_FACE,
    CRIMSON_FABRIC,
    PARCHMENT,
    BRASS_METAL,
    WATCHER_SHADOW,
    WATCHER_FACE,
    MABEL_RUNE,
    VENT_GRATE,
    BOOKSHELF,
    BASEMENT_STONE,
    RUSTED_METAL,
    FUSE_PANEL,
    GRAND_EXIT_DOOR,
    LILY_SKIN,
    // Real high-resolution Gothic artworks loaded from res/drawable
    ART_LILY,
    ART_MABEL,
    ART_WATCHER,
    ART_HALLWAY,
    ART_EYE_SEAL
}

class ProceduralTextureBank {
    private val textureHandles = mutableMapOf<TextureId, Int>()

    fun loadAll(context: Context? = null) {
        release()
        TextureId.entries.forEach { id ->
            val bmp = loadOrGenerateBitmap(context, id)
            val handle = uploadBitmap(bmp)
            bmp.recycle()
            textureHandles[id] = handle
        }
    }

    fun get(id: TextureId): Int = textureHandles[id] ?: 0

    fun release() {
        if (textureHandles.isNotEmpty()) {
            val ids = textureHandles.values.toIntArray()
            GLES30.glDeleteTextures(ids.size, ids, 0)
            textureHandles.clear()
        }
    }

    private fun uploadBitmap(bitmap: Bitmap): Int {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val texId = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        return texId
    }

    private fun decodeDrawableScaled(context: Context, resId: Int, targetSize: Int = 512): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            val raw = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
            if (raw.width == targetSize && raw.height == targetSize) {
                raw
            } else {
                val scaled = Bitmap.createScaledBitmap(raw, targetSize, targetSize, true)
                raw.recycle()
                scaled
            }
        }.getOrNull()
    }

    private fun loadOrGenerateBitmap(context: Context?, id: TextureId): Bitmap {
        if (context != null) {
            val directResId: Int? = when (id) {
                TextureId.WALLPAPER -> R.drawable.tex_victorian_wallpaper_1798233119537
                TextureId.WOOD_FLOOR, TextureId.OAK_FURNITURE -> R.drawable.tex_aged_oak_wood_1798233120081
                TextureId.BOOKSHELF -> R.drawable.tex_gothic_bookshelf_1798233153185
                TextureId.BASEMENT_STONE -> R.drawable.tex_basement_stone_1798233154423
                TextureId.ART_LILY -> R.drawable.img_char_lily_1798020597343
                TextureId.ART_MABEL -> R.drawable.img_char_mabel_1798020598171
                TextureId.ART_WATCHER -> R.drawable.img_char_watcher_1798020599113
                TextureId.ART_HALLWAY -> R.drawable.img_menu_hallway_1798020597209
                TextureId.ART_EYE_SEAL -> R.drawable.img_app_icon_eye_1798020594786
                else -> null
            }
            if (directResId != null) {
                decodeDrawableScaled(context, directResId, 512)?.let { return it }
            }
            // Special eerie composite: Lily's actual portrait faintly reflected behind smoky cracked mirror glass!
            if (id == TextureId.MIRROR_GLASS) {
                decodeDrawableScaled(context, R.drawable.img_char_lily_1798020597343, 512)?.let { lilyBmp ->
                    val out = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
                    val c = Canvas(out)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG)
                    c.drawColor(Color.rgb(34, 42, 48))
                    p.alpha = 155
                    c.drawBitmap(lilyBmp, null, Rect(0, 0, 512, 512), p)
                    lilyBmp.recycle()
                    // Glass sheen & cracks
                    p.alpha = 255
                    p.shader = LinearGradient(
                        0f, 0f, 512f, 512f,
                        Color.argb(120, 128, 146, 158),
                        Color.argb(145, 22, 28, 36),
                        Shader.TileMode.CLAMP
                    )
                    c.drawRect(0f, 0f, 512f, 512f, p)
                    p.shader = null
                    p.color = Color.argb(215, 230, 238, 245)
                    p.strokeWidth = 3f
                    c.drawLine(360f, 32f, 250f, 238f, p)
                    c.drawLine(250f, 238f, 385f, 382f, p)
                    c.drawLine(250f, 238f, 118f, 325f, p)
                    c.drawLine(250f, 238f, 224f, 476f, p)
                    return out
                }
            }
        }
        return generateBitmap(id)
    }

    private fun generateBitmap(id: TextureId): Bitmap {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        when (id) {
            TextureId.WALLPAPER, TextureId.ART_HALLWAY -> {
                c.drawColor(Color.rgb(52, 44, 48))
                // Victorian damask stripes
                p.color = Color.rgb(38, 32, 37)
                for (x in 0 until size step 48) {
                    c.drawRect(x.toFloat(), 0f, (x + 20).toFloat(), size.toFloat(), p)
                }
                // Filigree damask medallions
                p.color = Color.argb(85, 114, 92, 82)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2.5f
                for (y in 24 until size - 110 step 64) {
                    for (x in 24 until size step 48) {
                        val path = Path().apply {
                            moveTo(x.toFloat(), (y - 18).toFloat())
                            lineTo((x + 14).toFloat(), y.toFloat())
                            lineTo(x.toFloat(), (y + 18).toFloat())
                            lineTo((x - 14).toFloat(), y.toFloat())
                            close()
                        }
                        c.drawPath(path, p)
                        c.drawCircle(x.toFloat(), y.toFloat(), 5f, p)
                    }
                }
                // Crown molding + rich dark oak lower wainscoting panels
                p.style = Paint.Style.FILL
                p.color = Color.rgb(32, 24, 22)
                c.drawRect(0f, 0f, size.toFloat(), 32f, p)
                p.color = Color.rgb(48, 34, 26)
                c.drawRect(0f, (size - 126).toFloat(), size.toFloat(), size.toFloat(), p)
                p.color = Color.rgb(86, 66, 50)
                c.drawRect(0f, (size - 134).toFloat(), size.toFloat(), (size - 122).toFloat(), p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 4f
                p.color = Color.rgb(28, 19, 14)
                for (x in 16 until size step 128) {
                    c.drawRect(x.toFloat(), (size - 108).toFloat(), (x + 96).toFloat(), (size - 22).toFloat(), p)
                }
            }

            TextureId.WOOD_FLOOR -> {
                c.drawColor(Color.rgb(58, 42, 32))
                val plankH = 44
                for (row in 0 until (size / plankH) + 1) {
                    val y = row * plankH
                    val shade = ((row * 17) % 16) - 8
                    p.style = Paint.Style.FILL
                    p.color = Color.rgb(58 + shade, 42 + shade, 32 + shade)
                    c.drawRect(0f, y.toFloat(), size.toFloat(), (y + plankH).toFloat(), p)
                    // Fine wood grain
                    p.color = Color.argb(62, 24, 15, 10)
                    p.strokeWidth = 1.8f
                    for (g in 5 until plankH step 7) {
                        val wobble = (sin((row * 2 + g).toDouble()) * 4).toFloat()
                        c.drawLine(0f, y + g + wobble, size.toFloat(), y + g - wobble, p)
                    }
                    p.color = Color.rgb(22, 14, 10)
                    p.strokeWidth = 3f
                    c.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), p)
                    val jointX = ((row * 173 + 64) % size).toFloat()
                    c.drawLine(jointX, y.toFloat(), jointX, (y + plankH).toFloat(), p)
                }
            }

            TextureId.CEILING -> {
                c.drawColor(Color.rgb(42, 39, 44))
                // Coffered dark ceiling beams
                p.style = Paint.Style.STROKE
                p.strokeWidth = 18f
                p.color = Color.rgb(28, 22, 24)
                c.drawRect(9f, 9f, (size - 9).toFloat(), (size - 9).toFloat(), p)
                c.drawLine(size / 2f, 0f, size / 2f, size.toFloat(), p)
                c.drawLine(0f, size / 2f, size.toFloat(), size / 2f, p)
                p.strokeWidth = 3f
                p.color = Color.argb(95, 16, 14, 18)
                c.drawLine(45f, 38f, 180f, 142f, p)
                c.drawLine(180f, 142f, 290f, 248f, p)
            }

            TextureId.OAK_FURNITURE -> {
                c.drawColor(Color.rgb(74, 50, 36))
                p.color = Color.argb(70, 36, 22, 14)
                p.strokeWidth = 2.5f
                for (x in 0 until size step 10) {
                    c.drawLine(x.toFloat(), 0f, x.toFloat(), size.toFloat(), p)
                }
                p.style = Paint.Style.STROKE
                p.strokeWidth = 14f
                p.color = Color.rgb(44, 28, 19)
                c.drawRect(22f, 22f, (size - 22).toFloat(), (size - 22).toFloat(), p)
                p.strokeWidth = 5f
                p.color = Color.rgb(108, 78, 54)
                c.drawRect(40f, 40f, (size - 40).toFloat(), (size - 40).toFloat(), p)
            }

            TextureId.CRIMSON_RUG -> {
                c.drawColor(Color.rgb(104, 24, 34))
                p.style = Paint.Style.STROKE
                p.color = Color.rgb(184, 150, 92)
                p.strokeWidth = 16f
                c.drawRect(24f, 24f, (size - 24).toFloat(), (size - 24).toFloat(), p)
                p.strokeWidth = 6f
                p.color = Color.rgb(56, 12, 18)
                c.drawRect(52f, 52f, (size - 52).toFloat(), (size - 52).toFloat(), p)
                p.color = Color.argb(165, 196, 162, 102)
                c.drawCircle(size / 2f, size / 2f, 120f, p)
                c.drawCircle(size / 2f, size / 2f, 68f, p)
                c.drawCircle(size / 2f, size / 2f, 24f, p)
            }

            TextureId.MIRROR_GLASS -> {
                p.shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), Color.rgb(122, 138, 154), Color.rgb(66, 78, 92), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
                p.shader = null
                p.color = Color.argb(95, 210, 225, 238)
                val sheen = Path().apply {
                    moveTo(0f, 80f); lineTo(240f, 0f); lineTo(340f, 0f); lineTo(0f, 240f); close()
                }
                c.drawPath(sheen, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 22f
                p.color = Color.rgb(138, 110, 62)
                c.drawRect(11f, 11f, (size - 11).toFloat(), (size - 11).toFloat(), p)
                p.strokeWidth = 4f
                p.color = Color.rgb(24, 28, 34)
                c.drawLine(72f, 54f, 290f, 248f, p)
                c.drawLine(290f, 248f, 430f, 355f, p)
                c.drawLine(290f, 248f, 232f, 415f, p)
            }

            TextureId.PORCELAIN -> {
                c.drawColor(Color.rgb(228, 218, 206))
                // Vintage lace patterns & subtle antique hairline crazing
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2f
                p.color = Color.argb(60, 148, 132, 120)
                for (y in 20 until size step 36) {
                    c.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), p)
                }
                c.drawLine(120f, 36f, 185f, 210f, p)
                c.drawLine(340f, 250f, 410f, 440f, p)
            }

            TextureId.MABEL_FACE -> {
                // Smooth porcelain doll face UV mapped to front of sphere (around u=0.5, v=0.5)
                c.drawColor(Color.rgb(232, 220, 208))
                // Soft rosy antique porcelain cheeks
                p.shader = RadialGradient(195f, 295f, 46f, Color.argb(95, 198, 115, 112), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                c.drawCircle(195f, 295f, 46f, p)
                p.shader = RadialGradient(317f, 295f, 46f, Color.argb(95, 198, 115, 112), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                c.drawCircle(317f, 295f, 46f, p)
                p.shader = null

                // RIGHT EYE (viewer left): Lily's hyper-detailed lifelike amber-crimson eye!
                p.color = Color.rgb(244, 240, 235)
                c.drawOval(162f, 218f, 228f, 266f, p)
                p.color = Color.rgb(184, 92, 34) // rich amber-crimson iris
                c.drawCircle(195f, 242f, 19f, p)
                p.color = Color.rgb(122, 26, 36) // crimson inner ring
                c.drawCircle(195f, 242f, 13f, p)
                p.color = Color.rgb(14, 10, 12) // pupil
                c.drawCircle(195f, 242f, 8f, p)
                p.color = Color.WHITE // lifelike catchlight
                c.drawCircle(189f, 236f, 4f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 4.5f
                p.color = Color.rgb(34, 22, 20)
                c.drawOval(162f, 218f, 228f, 266f, p)

                // LEFT EYE (viewer right): Shadowed closed/damaged doll eye socket
                p.style = Paint.Style.FILL
                p.color = Color.rgb(38, 30, 34)
                c.drawOval(284f, 224f, 348f, 262f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 3f
                p.color = Color.rgb(92, 74, 72)
                c.drawLine(294f, 210f, 336f, 286f, p)

                // Delicate antique porcelain lips
                p.style = Paint.Style.FILL
                p.color = Color.rgb(142, 46, 56)
                c.drawOval(232f, 326f, 280f, 348f, p)
                // Fine porcelain hairline crack on forehead
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2f
                p.color = Color.argb(120, 96, 82, 78)
                c.drawLine(265f, 138f, 282f, 192f, p)
                c.drawLine(282f, 192f, 304f, 218f, p)
            }

            TextureId.CRIMSON_FABRIC -> {
                c.drawColor(Color.rgb(132, 24, 40))
                p.color = Color.argb(55, 48, 8, 14)
                p.strokeWidth = 3f
                for (y in 0 until size step 14) {
                    c.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), p)
                }
            }

            TextureId.PARCHMENT -> {
                c.drawColor(Color.rgb(222, 204, 170))
                p.color = Color.argb(95, 138, 108, 70)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 20f
                c.drawRect(10f, 10f, (size - 10).toFloat(), (size - 10).toFloat(), p)
                p.color = Color.rgb(54, 38, 28)
                p.strokeWidth = 4.5f
                for (y in 76 until size - 60 step 38) {
                    c.drawLine(56f, y.toFloat(), (size - 70 - (y % 55)).toFloat(), y.toFloat(), p)
                }
            }

            TextureId.BRASS_METAL -> {
                p.shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), Color.rgb(210, 176, 106), Color.rgb(122, 92, 46), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
                p.shader = null
                p.color = Color.argb(65, 250, 232, 175)
                c.drawRect(0f, 90f, size.toFloat(), 150f, p)
            }

            TextureId.WATCHER_SHADOW -> {
                c.drawColor(Color.rgb(18, 17, 22))
                p.color = Color.argb(85, 46, 44, 54)
                p.strokeWidth = 4f
                for (x in 10 until size step 18) {
                    c.drawLine(x.toFloat(), 0f, (x + 12).toFloat(), size.toFloat(), p)
                }
            }

            TextureId.WATCHER_FACE -> {
                // Sculpted gaunt pale face mapped onto sphere
                p.shader = RadialGradient(256f, 256f, 260f, Color.rgb(176, 172, 168), Color.rgb(62, 60, 66), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
                p.shader = null
                // Deep gaunt cheekbones
                p.color = Color.argb(120, 34, 32, 38)
                c.drawOval(132f, 275f, 198f, 365f, p)
                c.drawOval(314f, 275f, 380f, 365f, p)
                // Asymmetric hollow eye sockets
                p.color = Color.rgb(10, 9, 14)
                c.drawOval(162f, 198f, 234f, 262f, p)
                c.drawOval(282f, 178f, 348f, 238f, p)
                // Faint haunting pale pinpoint catchlights
                p.color = Color.rgb(220, 225, 238)
                c.drawCircle(198f, 228f, 7f, p)
                c.drawCircle(315f, 208f, 6f, p)
                // Elongated hollow whispering mouth
                p.color = Color.rgb(18, 15, 20)
                c.drawOval(222f, 304f, 290f, 396f, p)
            }

            TextureId.MABEL_RUNE -> {
                c.drawColor(Color.rgb(20, 10, 14))
                p.style = Paint.Style.STROKE
                p.strokeWidth = 14f
                p.color = Color.rgb(235, 54, 76)
                val eyePath = Path().apply {
                    moveTo(46f, 256f)
                    quadTo(256f, 88f, 466f, 256f)
                    quadTo(256f, 424f, 46f, 256f)
                    close()
                }
                c.drawPath(eyePath, p)
                p.style = Paint.Style.FILL
                c.drawCircle(256f, 256f, 54f, p)
                p.color = Color.rgb(255, 226, 186)
                c.drawCircle(256f, 256f, 20f, p)
            }

            TextureId.VENT_GRATE -> {
                c.drawColor(Color.rgb(16, 15, 18))
                p.color = Color.rgb(82, 78, 86)
                for (x in 24 until size step 64) {
                    c.drawRect(x.toFloat(), 0f, (x + 20).toFloat(), size.toFloat(), p)
                }
                p.style = Paint.Style.STROKE
                p.strokeWidth = 22f
                c.drawRect(11f, 11f, (size - 11).toFloat(), (size - 11).toFloat(), p)
            }

            TextureId.BOOKSHELF -> {
                c.drawColor(Color.rgb(42, 26, 18))
                val bookColors = intArrayOf(
                    Color.rgb(112, 28, 34),
                    Color.rgb(34, 62, 54),
                    Color.rgb(66, 48, 36),
                    Color.rgb(42, 46, 78),
                    Color.rgb(122, 92, 48)
                )
                val shelfH = 128
                for (shelf in 0 until 4) {
                    val topY = shelf * shelfH
                    var x = 18
                    var idx = shelf * 7
                    while (x < size - 24) {
                        val w = 22 + ((idx * 13) % 18)
                        val h = 84 + ((idx * 19) % 24)
                        p.style = Paint.Style.FILL
                        p.color = bookColors[idx % bookColors.size]
                        c.drawRect(x.toFloat(), (topY + shelfH - 16 - h).toFloat(), (x + w - 3).toFloat(), (topY + shelfH - 16).toFloat(), p)
                        // Gold spine band
                        p.color = Color.rgb(192, 160, 96)
                        c.drawRect(x.toFloat(), (topY + shelfH - 16 - h + 16).toFloat(), (x + w - 3).toFloat(), (topY + shelfH - 16 - h + 22).toFloat(), p)
                        x += w
                        idx++
                    }
                    // Thick oak shelf plank
                    p.color = Color.rgb(68, 46, 30)
                    c.drawRect(0f, (topY + shelfH - 16).toFloat(), size.toFloat(), (topY + shelfH).toFloat(), p)
                }
            }

            TextureId.BASEMENT_STONE -> {
                c.drawColor(Color.rgb(48, 50, 52))
                val blockH = 64
                for (row in 0 until size / blockH) {
                    val y = row * blockH
                    val offset = if (row % 2 == 0) 0 else 64
                    for (col in -1..5) {
                        val x = col * 128 + offset
                        val tone = 44 + ((row * 19 + col * 13) % 18)
                        p.style = Paint.Style.FILL
                        p.color = Color.rgb(tone, tone + 2, tone + 4)
                        c.drawRect(x + 4f, y + 4f, x + 124f, y + blockH - 4f, p)
                    }
                }
                // Damp greenish moss stains near floor
                p.color = Color.argb(72, 34, 52, 38)
                c.drawRect(0f, (size - 120).toFloat(), size.toFloat(), size.toFloat(), p)
            }

            TextureId.RUSTED_METAL -> {
                c.drawColor(Color.rgb(78, 66, 60))
                p.color = Color.argb(95, 118, 56, 32)
                for (i in 0..24) {
                    c.drawCircle(((i * 73) % size).toFloat(), ((i * 131) % size).toFloat(), 26f + (i % 5) * 10f, p)
                }
                p.color = Color.rgb(44, 42, 46)
                p.strokeWidth = 6f
                c.drawLine(0f, 128f, size.toFloat(), 128f, p)
                c.drawLine(0f, 384f, size.toFloat(), 384f, p)
            }

            TextureId.FUSE_PANEL -> {
                c.drawColor(Color.rgb(42, 46, 52))
                p.style = Paint.Style.STROKE
                p.strokeWidth = 14f
                p.color = Color.rgb(168, 134, 66)
                c.drawRect(24f, 24f, (size - 24).toFloat(), (size - 24).toFloat(), p)
                p.style = Paint.Style.FILL
                p.color = Color.rgb(24, 24, 28)
                c.drawRect(78f, 96f, 214f, 360f, p)
                c.drawRect(298f, 96f, 434f, 360f, p)
                // Brass fuse sockets
                p.color = Color.rgb(198, 162, 84)
                c.drawRect(108f, 146f, 184f, 310f, p)
                c.drawRect(328f, 146f, 404f, 310f, p)
            }

            TextureId.GRAND_EXIT_DOOR -> {
                c.drawColor(Color.rgb(58, 36, 26))
                p.style = Paint.Style.STROKE
                p.strokeWidth = 18f
                p.color = Color.rgb(166, 134, 74)
                c.drawRect(26f, 26f, (size - 26).toFloat(), (size - 26).toFloat(), p)
                p.strokeWidth = 8f
                c.drawRect(66f, 70f, (size - 66).toFloat(), 240f, p)
                c.drawRect(66f, 276f, (size - 66).toFloat(), (size - 66).toFloat(), p)
                // Gothic brass eye emblem in center
                c.drawCircle(size / 2f, 155f, 44f, p)
            }

            TextureId.LILY_SKIN -> {
                c.drawColor(Color.rgb(218, 190, 174))
                p.color = Color.argb(40, 178, 142, 128)
                c.drawRect(0f, 0f, size.toFloat(), 96f, p)
            }

            TextureId.ART_LILY,
            TextureId.ART_MABEL,
            TextureId.ART_WATCHER,
            TextureId.ART_EYE_SEAL -> {
                c.drawColor(Color.rgb(34, 24, 28))
            }
        }
        return bmp
    }
}
