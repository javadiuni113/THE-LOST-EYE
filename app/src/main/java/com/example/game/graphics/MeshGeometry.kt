package com.example.game.graphics

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class MeshShape {
    CUBE,
    SPHERE,
    CYLINDER,
    CONE
}

data class RenderBox(
    val id: String = "",
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val texture: TextureId,
    val shape: MeshShape = MeshShape.CUBE,
    val uvScaleX: Float = 1f,
    val uvScaleY: Float = 1f,
    val tintR: Float = 1f,
    val tintG: Float = 1f,
    val tintB: Float = 1f,
    val emissive: Float = 0f,
    val onlyInMabelVision: Boolean = false
)

/**
 * Reusable Vertex Buffer Mesh (stride = 8 floats: pos3, norm3, uv2).
 */
open class GlMesh(vertices: FloatArray) {
    private val vertexBuffer: FloatBuffer
    private val vertexCount: Int = vertices.size / 8

    init {
        vertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertices)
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
}

class UnitCubeMesh : GlMesh(buildCubeVertices()) {
    companion object {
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
}

/**
 * Smooth UV sphere (radius = 0.5, diameter = 1.0) with outward normals for realistic
 * character heads, eyes, hair curls, lamp globes, and sculpted joints.
 */
class UnitSphereMesh(stacks: Int = 12, slices: Int = 18) : GlMesh(buildSphere(stacks, slices)) {
    companion object {
        private fun buildSphere(stacks: Int, slices: Int): FloatArray {
            val verts = ArrayList<Float>(stacks * slices * 6 * 8)
            fun addV(phi: Float, theta: Float, u: Float, v: Float) {
                val nx = sin(phi) * sin(theta)
                val ny = cos(phi)
                val nz = sin(phi) * cos(theta)
                verts.add(nx * 0.5f); verts.add(ny * 0.5f); verts.add(nz * 0.5f)
                verts.add(nx); verts.add(ny); verts.add(nz)
                verts.add(u); verts.add(v)
            }
            for (i in 0 until stacks) {
                val phi0 = (PI * i / stacks).toFloat()
                val phi1 = (PI * (i + 1) / stacks).toFloat()
                val v0 = i.toFloat() / stacks
                val v1 = (i + 1).toFloat() / stacks
                for (j in 0 until slices) {
                    val th0 = (2.0 * PI * j / slices).toFloat()
                    val th1 = (2.0 * PI * (j + 1) / slices).toFloat()
                    val u0 = j.toFloat() / slices
                    val u1 = (j + 1).toFloat() / slices

                    addV(phi0, th0, u0, v0)
                    addV(phi1, th0, u0, v1)
                    addV(phi1, th1, u1, v1)

                    addV(phi0, th0, u0, v0)
                    addV(phi1, th1, u1, v1)
                    addV(phi0, th1, u1, v0)
                }
            }
            return verts.toFloatArray()
        }
    }
}

/**
 * Smooth vertical cylinder (height = 1.0, diameter = 1.0) for Gothic stone columns,
 * bedposts, pipes, realistic arms/legs, candlesticks, and flashlight barrel.
 */
class UnitCylinderMesh(segments: Int = 16) : GlMesh(buildCylinder(segments)) {
    companion object {
        private fun buildCylinder(segments: Int): FloatArray {
            val verts = ArrayList<Float>(segments * 12 * 8)
            val r = 0.5f
            val h = 0.5f
            fun put(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
                verts.add(x); verts.add(y); verts.add(z)
                verts.add(nx); verts.add(ny); verts.add(nz)
                verts.add(u); verts.add(v)
            }
            for (i in 0 until segments) {
                val a0 = (2.0 * PI * i / segments).toFloat()
                val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
                val s0 = sin(a0); val c0 = cos(a0)
                val s1 = sin(a1); val c1 = cos(a1)
                val u0 = i.toFloat() / segments
                val u1 = (i + 1).toFloat() / segments

                // Side quad
                put(s0 * r, -h, c0 * r, s0, 0f, c0, u0, 1f)
                put(s1 * r, -h, c1 * r, s1, 0f, c1, u1, 1f)
                put(s1 * r,  h, c1 * r, s1, 0f, c1, u1, 0f)

                put(s0 * r, -h, c0 * r, s0, 0f, c0, u0, 1f)
                put(s1 * r,  h, c1 * r, s1, 0f, c1, u1, 0f)
                put(s0 * r,  h, c0 * r, s0, 0f, c0, u0, 0f)

                // Top cap
                put(0f, h, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
                put(s0 * r, h, c0 * r, 0f, 1f, 0f, 0.5f + s0 * 0.5f, 0.5f + c0 * 0.5f)
                put(s1 * r, h, c1 * r, 0f, 1f, 0f, 0.5f + s1 * 0.5f, 0.5f + c1 * 0.5f)

                // Bottom cap
                put(0f, -h, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
                put(s1 * r, -h, c1 * r, 0f, -1f, 0f, 0.5f + s1 * 0.5f, 0.5f + c1 * 0.5f)
                put(s0 * r, -h, c0 * r, 0f, -1f, 0f, 0.5f + s0 * 0.5f, 0.5f + c0 * 0.5f)
            }
            return verts.toFloatArray()
        }
    }
}

/**
 * Smooth vertical cone (height = 1.0, base diameter = 1.0, apex at +0.5Y) for Victorian
 * doll dresses, lampshades, Watcher cloak, and clawed fingers.
 */
class UnitConeMesh(segments: Int = 16) : GlMesh(buildCone(segments)) {
    companion object {
        private fun buildCone(segments: Int): FloatArray {
            val verts = ArrayList<Float>(segments * 6 * 8)
            val r = 0.5f
            val h = 0.5f
            val slopeNormY = r / sqrt(r * r + 1f)
            val slopeNormXZ = 1f / sqrt(r * r + 1f)
            fun put(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
                verts.add(x); verts.add(y); verts.add(z)
                verts.add(nx); verts.add(ny); verts.add(nz)
                verts.add(u); verts.add(v)
            }
            for (i in 0 until segments) {
                val a0 = (2.0 * PI * i / segments).toFloat()
                val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
                val aMid = (a0 + a1) * 0.5f
                val s0 = sin(a0); val c0 = cos(a0)
                val s1 = sin(a1); val c1 = cos(a1)
                val u0 = i.toFloat() / segments
                val u1 = (i + 1).toFloat() / segments

                put(s0 * r, -h, c0 * r, s0 * slopeNormXZ, slopeNormY, c0 * slopeNormXZ, u0, 1f)
                put(s1 * r, -h, c1 * r, s1 * slopeNormXZ, slopeNormY, c1 * slopeNormXZ, u1, 1f)
                put(0f, h, 0f, sin(aMid) * slopeNormXZ, slopeNormY, cos(aMid) * slopeNormXZ, (u0 + u1) * 0.5f, 0f)

                // Base cap
                put(0f, -h, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
                put(s1 * r, -h, c1 * r, 0f, -1f, 0f, 0.5f + s1 * 0.5f, 0.5f + c1 * 0.5f)
                put(s0 * r, -h, c0 * r, 0f, -1f, 0f, 0.5f + s0 * 0.5f, 0.5f + c0 * 0.5f)
            }
            return verts.toFloatArray()
        }
    }
}
