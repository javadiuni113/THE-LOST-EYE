package com.example.game.graphics

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.HudSnapshot
import com.example.game.model.InteractableType
import com.example.game.model.Vec3
import com.example.game.world.GameEngine
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

class HorrorGLRenderer(
    private val engine: GameEngine,
    private val onHudUpdated: (HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    private val shader = HorrorShaderProgram()
    private val textures = ProceduralTextureBank()

    private lateinit var cubeMesh: UnitCubeMesh
    private lateinit var sphereMesh: UnitSphereMesh
    private lateinit var cylinderMesh: UnitCylinderMesh
    private lateinit var coneMesh: UnitConeMesh
    private lateinit var characterRenderer: CharacterRenderer

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val viewProjMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNanos: Long = 0L
    private var hudEmitAccum: Float = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.024f, 0.022f, 0.034f, 1.0f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)

        shader.compile()
        textures.loadAll()
        cubeMesh = UnitCubeMesh()
        sphereMesh = UnitSphereMesh(stacks = 12, slices = 18)
        cylinderMesh = UnitCylinderMesh(segments = 16)
        coneMesh = UnitConeMesh(segments = 16)

        characterRenderer = CharacterRenderer { shape, mat, tex, r, g, b, emissive, rim ->
            drawWithMatrix(shape, mat, tex, 1f, 1f, r, g, b, emissive, rim)
        }
        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / maxOf(height, 1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 64f, aspect, 0.08f, 52f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = if (lastFrameNanos == 0L) 0.016f else ((now - lastFrameNanos) / 1_000_000_000.0).toFloat()
        lastFrameNanos = now

        engine.update(dt)

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.05f) {
            hudEmitAccum = 0f
            onHudUpdated(engine.snapshotHud())
        }

        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        if (shader.programId == 0) return

        GLES30.glUseProgram(shader.programId)

        // Setup First-Person Camera View Matrix
        val camPos = engine.cameraPosition()
        val yaw = engine.cameraYaw()
        val pitch = engine.cameraPitch()
        val lookX = sin(yaw) * cos(pitch)
        val lookY = sin(pitch)
        val lookZ = cos(yaw) * cos(pitch)

        Matrix.setLookAtM(
            viewMatrix, 0,
            camPos.x, camPos.y, camPos.z,
            camPos.x + lookX, camPos.y + lookY, camPos.z + lookZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(viewProjMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val flicker = 0.86f + 0.14f * sin(engine.elapsedTime * 7.8f) * cos(engine.elapsedTime * 3.3f)
        val settings = engine.settings
        val fogDensity = 0.115f * settings.graphicsQuality.fogMultiplier

        GLES30.glUniform3f(shader.uCameraPos, camPos.x, camPos.y, camPos.z)
        GLES30.glUniform3f(shader.uFlashPos, camPos.x, camPos.y - 0.08f, camPos.z)
        GLES30.glUniform3f(shader.uFlashDir, lookX, lookY, lookZ)
        GLES30.glUniform1f(shader.uFlashIntensity, engine.activeFlashlightIntensity())
        GLES30.glUniform1f(shader.uBrightness, settings.brightness.coerceIn(0.6f, 1.8f))
        GLES30.glUniform1f(shader.uFogDensity, fogDensity)
        GLES30.glUniform1f(shader.uSpecularEnabled, if (settings.graphicsQuality.specularEnabled) 1f else 0f)
        GLES30.glUniform1f(shader.uMabelVision, if (engine.isMabelControlled) 1f else 0f)
        GLES30.glUniform1i(shader.uTexture, 0)

        // Dynamically bind the 3 closest manor point lights to the player camera
        bindClosestThreeLights(camPos, flicker)

        // 1. Render Static Architecture & Multi-Part Furniture (with Z-range frustum culling for 60 FPS across 62m manor)
        val isMabelVision = engine.isMabelControlled
        for (box in engine.world.staticBoxes) {
            if (box.onlyInMabelVision && !isMabelVision) continue
            val dz = kotlin.math.abs(box.cz - camPos.z)
            if (dz > 28f + box.sz * 0.5f) continue

            drawShape(
                shape = box.shape,
                cx = box.cx, cy = box.cy, cz = box.cz,
                sx = box.sx, sy = box.sy, sz = box.sz,
                yawDeg = 0f,
                tex = box.texture,
                uvX = box.uvScaleX, uvY = box.uvScaleY,
                tintR = box.tintR, tintG = box.tintG, tintB = box.tintB,
                emissive = box.emissive,
                rim = 0f
            )
        }

        // 2. Render Dynamic Swinging Doors across all 5 chapter thresholds
        for (door in engine.world.doors.values) {
            if (kotlin.math.abs(door.hingePos.z - camPos.z) > 26f) continue
            val angleDeg = -door.openProgress * 96f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, door.hingePos.x, door.hingePos.y + door.height * 0.5f, door.hingePos.z)
            Matrix.rotateM(modelMatrix, 0, angleDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, door.width * 0.5f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, door.width, door.height, door.thickness)
            drawWithMatrix(MeshShape.CUBE, modelMatrix, door.texture, 1f, 1f, 1f, 1f, 1f, 0f, 0f)

            // Brass sphere doorknob
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, door.hingePos.x, door.hingePos.y + 1.08f, door.hingePos.z)
            Matrix.rotateM(modelMatrix, 0, angleDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, door.width - 0.18f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.11f, 0.11f, 0.24f)
            drawWithMatrix(MeshShape.SPHERE, modelMatrix, TextureId.BRASS_METAL, 1f, 1f, 1f, 1f, 1f, 0.18f, 0.15f)
        }

        // 3. Render Interactive Collectible Props
        renderInteractableProps(camPos)

        // 4. Render 6 Antique Porcelain Dolls in Chapter 5 Doll Room
        if (camPos.z in 36f..56f) {
            characterRenderer.renderWorkshopDolls(engine.world.antiqueDolls, engine.elapsedTime)
        }

        // 5. Render High-Detail Articulated 3D Mabel Doll (when not possessing her)
        if (!engine.isMabelControlled && kotlin.math.abs(engine.mabelPos.z - camPos.z) < 26f) {
            characterRenderer.renderMabelDoll(engine)
        }

        // 6. Render High-Detail 2.85m Articulated THE WATCHER
        if (engine.watcherAI.isActive && kotlin.math.abs(engine.watcherAI.position.z - camPos.z) < 28f) {
            characterRenderer.renderWatcherEntity(engine)
        }

        // 7. Render Lily's First-Person Hand & Tapered Brass Flashlight
        if (!engine.isMabelControlled && !engine.isHiding && engine.hasFlashlight) {
            characterRenderer.renderFirstPersonFlashlight(
                camPos = camPos,
                yaw = yaw,
                pitch = pitch,
                headBobPhase = engine.headBobPhase,
                walkSpeedFactor = engine.walkSpeedFactor,
                flashlightOn = engine.flashlightOn
            )
        }
    }

    private fun bindClosestThreeLights(camPos: Vec3, flicker: Float) {
        val sorted = engine.world.lights.sortedBy { it.pos.distanceTo(camPos) }
        val l1 = sorted.getOrNull(0)
        val l2 = sorted.getOrNull(1)
        val l3 = sorted.getOrNull(2)

        fun setLight(posUniform: Int, colUniform: Int, light: com.example.game.world.ManorLight?) {
            if (light == null) {
                GLES30.glUniform3f(posUniform, 0f, -50f, 0f)
                GLES30.glUniform3f(colUniform, 0f, 0f, 0f)
            } else {
                val mult = if (light.flickers) flicker else 1.0f
                GLES30.glUniform3f(posUniform, light.pos.x, light.pos.y, light.pos.z)
                GLES30.glUniform3f(colUniform, light.r * mult, light.g * mult, light.b * mult)
            }
        }
        setLight(shader.uLight1Pos, shader.uLight1Color, l1)
        setLight(shader.uLight2Pos, shader.uLight2Color, l2)
        setLight(shader.uLight3Pos, shader.uLight3Color, l3)
    }

    private fun renderInteractableProps(camPos: Vec3) {
        val pulse = 0.22f + 0.16f * sin(engine.elapsedTime * 3.8f)
        for (obj in engine.world.interactables.values) {
            if (!obj.isActive) continue
            if (kotlin.math.abs(obj.position.z - camPos.z) > 24f) continue
            when (obj.type) {
                InteractableType.FLASHLIGHT -> {
                    drawShape(MeshShape.CYLINDER, obj.position.x, obj.position.y, obj.position.z, 0.08f, 0.30f, 0.08f, 25f, TextureId.BRASS_METAL, 1f, 1f, 1f, 1f, 1f, pulse + 0.25f, 0.2f)
                }
                InteractableType.NOTE -> {
                    drawShape(MeshShape.CUBE, obj.position.x, obj.position.y, obj.position.z, 0.30f, 0.025f, 0.38f, 12f, TextureId.PARCHMENT, 1f, 1f, 1f, 1f, 1f, pulse + 0.20f, 0f)
                }
                InteractableType.PUZZLE_BOX -> {
                    drawShape(MeshShape.CUBE, obj.position.x, obj.position.y, obj.position.z, 0.38f, 0.22f, 0.28f, -6f, TextureId.BRASS_METAL, 1f, 1f, 0.92f, 0.86f, 0.74f, pulse + 0.16f, 0.2f)
                }
                InteractableType.BATTERY -> {
                    drawShape(MeshShape.CYLINDER, obj.position.x, obj.position.y, obj.position.z, 0.09f, 0.17f, 0.09f, 0f, TextureId.BRASS_METAL, 1f, 1f, 1f, 0.92f, 0.55f, pulse + 0.24f, 0.25f)
                }
                InteractableType.FUSE_ITEM -> {
                    drawShape(MeshShape.CYLINDER, obj.position.x, obj.position.y, obj.position.z, 0.10f, 0.24f, 0.10f, engine.elapsedTime * 40f, TextureId.PORCELAIN, 1f, 1f, 0.75f, 0.96f, 1f, pulse + 0.45f, 0.35f)
                }
                InteractableType.KEY -> {
                    val glow = if (engine.isMabelControlled) 0.80f + pulse else 0.30f
                    drawShape(MeshShape.CUBE, obj.position.x, obj.position.y, obj.position.z, 0.13f, 0.045f, 0.30f, engine.elapsedTime * 35f, TextureId.BRASS_METAL, 1f, 1f, 1f, 0.92f, 0.55f, glow, 0.3f)
                }
                else -> Unit
            }
        }
    }

    private fun drawShape(
        shape: MeshShape,
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        yawDeg: Float,
        tex: TextureId,
        uvX: Float, uvY: Float,
        tintR: Float, tintG: Float, tintB: Float,
        emissive: Float,
        rim: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, cy, cz)
        if (yawDeg != 0f) {
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        }
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawWithMatrix(shape, modelMatrix, tex, uvX, uvY, tintR, tintG, tintB, emissive, rim)
    }

    private fun drawWithMatrix(
        shape: MeshShape,
        mat: FloatArray,
        tex: TextureId,
        uvX: Float, uvY: Float,
        tintR: Float, tintG: Float, tintB: Float,
        emissive: Float,
        rim: Float
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, mat, 0)
        GLES30.glUniformMatrix4fv(shader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(shader.uModelMatrix, 1, false, mat, 0)
        GLES30.glUniform2f(shader.uUvScale, uvX, uvY)
        GLES30.glUniform3f(shader.uTintColor, tintR, tintG, tintB)
        GLES30.glUniform1f(shader.uEmissive, emissive)
        GLES30.glUniform1f(shader.uRimStrength, rim)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.get(tex))

        when (shape) {
            MeshShape.CUBE -> cubeMesh.draw()
            MeshShape.SPHERE -> sphereMesh.draw()
            MeshShape.CYLINDER -> cylinderMesh.draw()
            MeshShape.CONE -> coneMesh.draw()
        }
    }
}
