package com.example.game.graphics

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.opengl.GLES30
import android.opengl.GLUtils
import kotlin.math.sin

enum class TextureId {
    WALLPAPER,
    WOOD_FLOOR,
    CEILING,
    OAK_FURNITURE,
    CRIMSON_RUG,
    MIRROR_GLASS,
    PORCELAIN,
    CRIMSON_FABRIC,
    PARCHMENT,
    BRASS_METAL,
    WATCHER_SHADOW,
    WATCHER_FACE,
    MABEL_RUNE,
    VENT_GRATE
}

class ProceduralTextureBank {
    private val textureHandles = mutableMapOf<TextureId, Int>()

    fun loadAll() {
        release()
        TextureId.entries.forEach { id ->
            val bmp = generateBitmap(id)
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

    private fun generateBitmap(id: TextureId): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        when (id) {
            TextureId.WALLPAPER -> {
                c.drawColor(Color.rgb(46, 40, 44))
                // Vertical faded Victorian stripes
                p.color = Color.rgb(34, 29, 34)
                for (x in 0 until size step 32) {
                    c.drawRect(x.toFloat(), 0f, (x + 14).toFloat(), size.toFloat(), p)
                }
                // Subtle damask diamond motif
                p.color = Color.argb(70, 96, 78, 72)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2f
                for (y in 16 until size step 48) {
                    for (x in 16 until size step 32) {
                        val path = Path().apply {
                            moveTo(x.toFloat(), (y - 12).toFloat())
                            lineTo((x + 10).toFloat(), y.toFloat())
                            lineTo(x.toFloat(), (y + 12).toFloat())
                            lineTo((x - 10).toFloat(), y.toFloat())
                            close()
                        }
                        c.drawPath(path, p)
                    }
                }
                // Damp water stains & wainscoting trim
                p.style = Paint.Style.FILL
                p.color = Color.argb(65, 16, 12, 14)
                c.drawRect(0f, 0f, size.toFloat(), 24f, p)
                c.drawRect(0f, (size - 56).toFloat(), size.toFloat(), size.toFloat(), p)
                p.color = Color.rgb(66, 52, 44)
                c.drawRect(0f, (size - 60).toFloat(), size.toFloat(), (size - 54).toFloat(), p)
            }

            TextureId.WOOD_FLOOR -> {
                c.drawColor(Color.rgb(52, 38, 30))
                val plankH = 32
                for (row in 0 until size / plankH) {
                    val y = row * plankH
                    val shade = if (row % 2 == 0) 6 else -5
                    p.color = Color.rgb(52 + shade, 38 + shade, 30 + shade)
                    c.drawRect(0f, y.toFloat(), size.toFloat(), (y + plankH).toFloat(), p)
                    // Wood grain lines
                    p.color = Color.argb(55, 22, 14, 10)
                    p.strokeWidth = 1.5f
                    for (g in 4 until plankH step 6) {
                        val wobble = (sin((row + g).toDouble()) * 3).toFloat()
                        c.drawLine(0f, y + g + wobble, size.toFloat(), y + g - wobble, p)
                    }
                    // Plank seam
                    p.color = Color.rgb(20, 14, 11)
                    p.strokeWidth = 2.5f
                    c.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), p)
                    val jointX = ((row * 97 + 40) % size).toFloat()
                    c.drawLine(jointX, y.toFloat(), jointX, (y + plankH).toFloat(), p)
                }
            }

            TextureId.CEILING -> {
                c.drawColor(Color.rgb(36, 34, 38))
                p.color = Color.argb(50, 18, 16, 20)
                for (i in 0..18) {
                    val cx = ((i * 53) % size).toFloat()
                    val cy = ((i * 89) % size).toFloat()
                    c.drawCircle(cx, cy, 18f + (i % 4) * 9f, p)
                }
                p.color = Color.argb(90, 15, 13, 16)
                p.strokeWidth = 2f
                c.drawLine(24f, 18f, 118f, 94f, p)
                c.drawLine(118f, 94f, 168f, 145f, p)
                c.drawLine(118f, 94f, 94f, 185f, p)
            }

            TextureId.OAK_FURNITURE -> {
                c.drawColor(Color.rgb(68, 46, 34))
                p.color = Color.argb(65, 34, 20, 14)
                p.strokeWidth = 2f
                for (x in 0 until size step 8) {
                    c.drawLine(x.toFloat(), 0f, x.toFloat(), size.toFloat(), p)
                }
                // Carved Victorian inset frame
                p.style = Paint.Style.STROKE
                p.strokeWidth = 8f
                p.color = Color.rgb(42, 26, 18)
                c.drawRect(14f, 14f, (size - 14).toFloat(), (size - 14).toFloat(), p)
                p.strokeWidth = 3f
                p.color = Color.rgb(92, 66, 48)
                c.drawRect(24f, 24f, (size - 24).toFloat(), (size - 24).toFloat(), p)
            }

            TextureId.CRIMSON_RUG -> {
                c.drawColor(Color.rgb(92, 22, 32))
                p.style = Paint.Style.STROKE
                p.color = Color.rgb(168, 136, 82)
                p.strokeWidth = 10f
                c.drawRect(16f, 16f, (size - 16).toFloat(), (size - 16).toFloat(), p)
                p.strokeWidth = 4f
                p.color = Color.rgb(54, 14, 20)
                c.drawRect(32f, 32f, (size - 32).toFloat(), (size - 32).toFloat(), p)
                // Ornate center medallion
                p.color = Color.argb(140, 180, 148, 92)
                c.drawCircle(size / 2f, size / 2f, 52f, p)
                c.drawCircle(size / 2f, size / 2f, 28f, p)
            }

            TextureId.MIRROR_GLASS -> {
                c.drawColor(Color.rgb(94, 108, 122))
                p.color = Color.argb(80, 180, 200, 215)
                val sheen = Path().apply {
                    moveTo(0f, 40f); lineTo(120f, 0f); lineTo(185f, 0f); lineTo(0f, 120f); close()
                }
                c.drawPath(sheen, p)
                // Dust vignette + subtle diagonal crack
                p.style = Paint.Style.STROKE
                p.strokeWidth = 14f
                p.color = Color.rgb(52, 42, 36)
                c.drawRect(7f, 7f, (size - 7).toFloat(), (size - 7).toFloat(), p)
                p.strokeWidth = 2.5f
                p.color = Color.rgb(22, 26, 30)
                c.drawLine(36f, 28f, 148f, 124f, p)
                c.drawLine(148f, 124f, 214f, 178f, p)
                c.drawLine(148f, 124f, 118f, 210f, p)
            }

            TextureId.PORCELAIN -> {
                c.drawColor(Color.rgb(218, 208, 196))
                p.color = Color.argb(50, 145, 130, 120)
                p.strokeWidth = 1.5f
                c.drawLine(64f, 20f, 92f, 110f, p)
                c.drawLine(180f, 140f, 210f, 220f, p)
            }

            TextureId.CRIMSON_FABRIC -> {
                c.drawColor(Color.rgb(122, 24, 38))
                p.color = Color.argb(45, 50, 8, 14)
                for (y in 0 until size step 12) {
                    c.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), p)
                }
            }

            TextureId.PARCHMENT -> {
                c.drawColor(Color.rgb(216, 198, 166))
                p.color = Color.argb(85, 135, 108, 72)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 12f
                c.drawRect(6f, 6f, (size - 6).toFloat(), (size - 6).toFloat(), p)
                p.color = Color.rgb(58, 42, 32)
                p.strokeWidth = 3f
                for (y in 44 until size - 36 step 24) {
                    c.drawLine(34f, y.toFloat(), (size - 40 - (y % 30)).toFloat(), y.toFloat(), p)
                }
            }

            TextureId.BRASS_METAL -> {
                c.drawColor(Color.rgb(176, 142, 78))
                p.color = Color.argb(70, 232, 204, 138)
                c.drawRect(0f, 40f, size.toFloat(), 96f, p)
                p.color = Color.argb(60, 74, 54, 24)
                c.drawRect(0f, 165f, size.toFloat(), 215f, p)
            }

            TextureId.WATCHER_SHADOW -> {
                c.drawColor(Color.rgb(22, 20, 24))
                p.color = Color.argb(70, 44, 42, 48)
                p.strokeWidth = 3f
                for (x in 8 until size step 14) {
                    c.drawLine(x.toFloat(), 0f, (x + 6).toFloat(), size.toFloat(), p)
                }
            }

            TextureId.WATCHER_FACE -> {
                c.drawColor(Color.rgb(156, 152, 146))
                // Asymmetric hollow eyes & gaunt shadow contours
                p.color = Color.rgb(14, 12, 16)
                c.drawOval(54f, 76f, 108f, 128f, p)
                c.drawOval(146f, 62f, 196f, 106f, p)
                // Faint dim glint in one eye
                p.color = Color.rgb(185, 185, 196)
                c.drawCircle(170f, 84f, 6f, p)
                // Hollow vertical shadow mouth
                p.color = Color.rgb(24, 20, 24)
                c.drawOval(104f, 162f, 152f, 218f, p)
            }

            TextureId.MABEL_RUNE -> {
                c.drawColor(Color.rgb(22, 12, 16))
                p.style = Paint.Style.STROKE
                p.strokeWidth = 8f
                p.color = Color.rgb(224, 52, 72)
                // Eye symbol with Roman III-I-IV hint arcs
                val eyePath = Path().apply {
                    moveTo(28f, 128f)
                    quadTo(128f, 46f, 228f, 128f)
                    quadTo(128f, 210f, 28f, 128f)
                    close()
                }
                c.drawPath(eyePath, p)
                p.style = Paint.Style.FILL
                c.drawCircle(128f, 128f, 28f, p)
                p.color = Color.rgb(255, 220, 180)
                c.drawCircle(128f, 128f, 10f, p)
            }

            TextureId.VENT_GRATE -> {
                c.drawColor(Color.rgb(18, 16, 20))
                p.color = Color.rgb(72, 68, 76)
                for (x in 16 until size step 38) {
                    c.drawRect(x.toFloat(), 0f, (x + 12).toFloat(), size.toFloat(), p)
                }
                p.style = Paint.Style.STROKE
                p.strokeWidth = 14f
                c.drawRect(7f, 7f, (size - 7).toFloat(), (size - 7).toFloat(), p)
            }
        }
        return bmp
    }
}
