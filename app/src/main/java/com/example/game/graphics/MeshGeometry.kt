package com.example.game.graphics

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

data class RenderBox(
    val id: String = "",
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val texture: TextureId,
    val uvScaleX: Float = 1f,
    val uvScaleY: Float = 1f,
    val tintR: Float = 1f,
    val tintG: Float = 1f,
    val tintB: Float = 1f,
    val emissive: Float = 0f,
    val onlyInMabelVision: Boolean = false
)

/**
 * Unit cube centered at (0,0,0) with side length 1.0, outward normals, and per-face UVs.
 * Layout per vertex: [x, y, z, nx, ny, nz, u, v] (8 floats).
 */
class UnitCubeMesh {
    private val vertexBuffer: FloatBuffer
    private val vertexCount = 36

    init {
        val data = buildCubeVertices()
        vertexBuffer = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(data)
        vertexBuffer.position(0)
    }

    fun draw() {
        val stride = 8 * 4
        vertexBuffer.position(0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, vertexBuffer)

        vertexBuffer.position(3)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, vertexBuffer)

        vertexBuffer.position(6)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, vertexBuffer)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, vertexCount)
    }

    private fun buildCubeVertices(): FloatArray {
        val h = 0.5f
        return floatArrayOf(
            // Front (+Z)
            -h, -h,  h,  0f,  0f,  1f, 0f, 1f,
             h, -h,  h,  0f,  0f,  1f, 1f, 1f,
             h,  h,  h,  0f,  0f,  1f, 1f, 0f,
            -h, -h,  h,  0f,  0f,  1f, 0f, 1f,
             h,  h,  h,  0f,  0f,  1f, 1f, 0f,
            -h,  h,  h,  0f,  0f,  1f, 0f, 0f,
            // Back (-Z)
             h, -h, -h,  0f,  0f, -1f, 0f, 1f,
            -h, -h, -h,  0f,  0f, -1f, 1f, 1f,
            -h,  h, -h,  0f,  0f, -1f, 1f, 0f,
             h, -h, -h,  0f,  0f, -1f, 0f, 1f,
            -h,  h, -h,  0f,  0f, -1f, 1f, 0f,
             h,  h, -h,  0f,  0f, -1f, 0f, 0f,
            // Left (-X)
            -h, -h, -h, -1f,  0f,  0f, 0f, 1f,
            -h, -h,  h, -1f,  0f,  0f, 1f, 1f,
            -h,  h,  h, -1f,  0f,  0f, 1f, 0f,
            -h, -h, -h, -1f,  0f,  0f, 0f, 1f,
            -h,  h,  h, -1f,  0f,  0f, 1f, 0f,
            -h,  h, -h, -1f,  0f,  0f, 0f, 0f,
            // Right (+X)
             h, -h,  h,  1f,  0f,  0f, 0f, 1f,
             h, -h, -h,  1f,  0f,  0f, 1f, 1f,
             h,  h, -h,  1f,  0f,  0f, 1f, 0f,
             h, -h,  h,  1f,  0f,  0f, 0f, 1f,
             h,  h, -h,  1f,  0f,  0f, 1f, 0f,
             h,  h,  h,  1f,  0f,  0f, 0f, 0f,
            // Top (+Y)
            -h,  h,  h,  0f,  1f,  0f, 0f, 1f,
             h,  h,  h,  0f,  1f,  0f, 1f, 1f,
             h,  h, -h,  0f,  1f,  0f, 1f, 0f,
            -h,  h,  h,  0f,  1f,  0f, 0f, 1f,
             h,  h, -h,  0f,  1f,  0f, 1f, 0f,
            -h,  h, -h,  0f,  1f,  0f, 0f, 0f,
            // Bottom (-Y)
            -h, -h, -h,  0f, -1f,  0f, 0f, 1f,
             h, -h, -h,  0f, -1f,  0f, 1f, 1f,
             h, -h,  h,  0f, -1f,  0f, 1f, 0f,
            -h, -h, -h,  0f, -1f,  0f, 0f, 1f,
             h, -h,  h,  0f, -1f,  0f, 1f, 0f,
            -h, -h,  h,  0f, -1f,  0f, 0f, 0f
        )
    }
}
