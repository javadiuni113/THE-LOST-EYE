package com.example.game.graphics

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.HudSnapshot
import com.example.game.model.InteractableType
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
    private lateinit var cube: UnitCubeMesh

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val viewProjMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNanos: Long = 0L
    private var hudEmitAccum: Float = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.025f, 0.022f, 0.032f, 1.0f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)

        shader.compile()
        textures.loadAll()
        cube = UnitCubeMesh()
        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / maxOf(height, 1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 64f, aspect, 0.08f, 42f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = if (lastFrameNanos == 0L) 0.016f else ((now - lastFrameNanos) / 1_000_000_000.0).toFloat()
        lastFrameNanos = now

        engine.update(dt)

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.05f) { // 20Hz HUD updates to keep UI buttery smooth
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

        // Bind global lighting & atmosphere uniforms
        val flicker = 0.88f + 0.12f * sin(engine.elapsedTime * 7.5f) * cos(engine.elapsedTime * 3.1f)
        val settings = engine.settings
        val fogDensity = 0.145f * settings.graphicsQuality.fogMultiplier

        GLES30.glUniform3f(shader.uCameraPos, camPos.x, camPos.y, camPos.z)
        GLES30.glUniform3f(shader.uFlashPos, camPos.x, camPos.y - 0.08f, camPos.z)
        GLES30.glUniform3f(shader.uFlashDir, lookX, lookY, lookZ)
        GLES30.glUniform1f(shader.uFlashIntensity, engine.activeFlashlightIntensity())
        GLES30.glUniform3f(shader.uSconce1Pos, -1.57f, 1.05f, -3.50f)
        GLES30.glUniform3f(shader.uSconce2Pos, 1.95f, 2.38f, 8.50f)
        GLES30.glUniform1f(shader.uSconceFlicker, flicker)
        GLES30.glUniform1f(shader.uBrightness, settings.brightness.coerceIn(0.6f, 1.8f))
        GLES30.glUniform1f(shader.uFogDensity, fogDensity)
        GLES30.glUniform1f(shader.uSpecularEnabled, if (settings.graphicsQuality.specularEnabled) 1f else 0f)
        GLES30.glUniform1f(shader.uMabelVision, if (engine.isMabelControlled) 1f else 0f)
        GLES30.glUniform1i(shader.uTexture, 0)

        // 1. Render Static Architecture & Furniture
        val isMabelVision = engine.isMabelControlled
        for (box in engine.world.staticBoxes) {
            if (box.onlyInMabelVision && !isMabelVision) continue
            drawBox(
                cx = box.cx, cy = box.cy, cz = box.cz,
                sx = box.sx, sy = box.sy, sz = box.sz,
                yawDeg = 0f,
                tex = box.texture,
                tintR = box.tintR, tintG = box.tintG, tintB = box.tintB,
                emissive = box.emissive
            )
        }

        // 2. Render Dynamic Swinging Doors
        for (door in engine.world.doors.values) {
            val angleDeg = -door.openProgress * 96f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, door.hingePos.x, door.hingePos.y + door.height * 0.5f, door.hingePos.z)
            Matrix.rotateM(modelMatrix, 0, angleDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, door.width * 0.5f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, door.width, door.height, door.thickness)
            drawCurrentModel(TextureId.OAK_FURNITURE, 1f, 1f, 1f, 0f)

            // Brass doorknob on door
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, door.hingePos.x, door.hingePos.y + 1.02f, door.hingePos.z)
            Matrix.rotateM(modelMatrix, 0, angleDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, door.width - 0.18f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.10f, 0.10f, 0.24f)
            drawCurrentModel(TextureId.BRASS_METAL, 1f, 1f, 1f, 0.15f)
        }

        // 3. Render Interactive Collectible Props
        renderInteractableProps()

        // 4. Render Articulated 3D Mabel Doll (when not possessing her)
        if (!engine.isMabelControlled) {
            renderMabelDoll()
        }

        // 5. Render Articulated 3D THE WATCHER (when active in Hallway)
        if (engine.watcherAI.isActive) {
            renderWatcherEntity()
        }

        // 6. Render Lily's First-Person Hand & Brass Flashlight (when holding flashlight as Lily)
        if (!engine.isMabelControlled && !engine.isHiding && engine.hasFlashlight) {
            renderFirstPersonFlashlight(camPos.x, camPos.y, camPos.z, yaw, pitch)
        }
    }

    private fun renderInteractableProps() {
        val pulse = 0.20f + 0.15f * sin(engine.elapsedTime * 3.8f)
        for (obj in engine.world.interactables.values) {
            if (!obj.isActive) continue
            when (obj.type) {
                InteractableType.FLASHLIGHT -> {
                    drawBox(obj.position.x, obj.position.y, obj.position.z, 0.10f, 0.10f, 0.32f, 22f, TextureId.BRASS_METAL, 1f, 1f, 1f, pulse + 0.25f)
                }
                InteractableType.NOTE -> {
                    drawBox(obj.position.x, obj.position.y, obj.position.z, 0.28f, 0.02f, 0.36f, 12f, TextureId.PARCHMENT, 1f, 1f, 1f, pulse + 0.18f)
                }
                InteractableType.PUZZLE_BOX -> {
                    drawBox(obj.position.x, obj.position.y, obj.position.z, 0.34f, 0.20f, 0.26f, -6f, TextureId.BRASS_METAL, 0.9f, 0.85f, 0.75f, pulse + 0.15f)
                }
                InteractableType.BATTERY -> {
                    drawBox(obj.position.x, obj.position.y, obj.position.z, 0.09f, 0.16f, 0.09f, 0f, TextureId.BRASS_METAL, 1f, 0.9f, 0.55f, pulse + 0.22f)
                }
                InteractableType.KEY -> {
                    val glow = if (engine.isMabelControlled) 0.75f + pulse else 0.25f
                    drawBox(obj.position.x, obj.position.y, obj.position.z, 0.12f, 0.04f, 0.28f, engine.elapsedTime * 35f, TextureId.BRASS_METAL, 1f, 0.92f, 0.55f, glow)
                }
                else -> Unit
            }
        }
    }

    private fun renderMabelDoll() {
        val p = engine.mabelPos
        val deg = Math.toDegrees(engine.mabelYaw.toDouble()).toFloat()
        val headTilt = sin(engine.elapsedTime * 1.4f) * 4f

        // Vintage lace dress torso
        drawBox(p.x, p.y + 0.19f, p.z, 0.24f, 0.34f, 0.20f, deg, TextureId.PORCELAIN, 0.85f, 0.80f, 0.76f, 0.04f)
        // Crimson ribbon sash
        drawBox(p.x, p.y + 0.28f, p.z, 0.26f, 0.06f, 0.22f, deg, TextureId.CRIMSON_FABRIC, 1f, 1f, 1f, 0.06f)
        // Porcelain head
        drawBox(p.x, p.y + 0.46f, p.z, 0.19f, 0.21f, 0.19f, deg + headTilt, TextureId.PORCELAIN, 1f, 0.97f, 0.94f, 0.06f)
        // Dark brown curly hair crown
        drawBox(p.x, p.y + 0.54f, p.z, 0.21f, 0.09f, 0.21f, deg + headTilt, TextureId.OAK_FURNITURE, 0.55f, 0.42f, 0.35f, 0f)
        // Iconic crimson velvet bow atop Mabel's head
        drawBox(p.x, p.y + 0.60f, p.z, 0.20f, 0.07f, 0.08f, deg + headTilt, TextureId.CRIMSON_FABRIC, 1.1f, 1f, 1f, 0.12f)
        // Single eerie lifelike amber-crimson eye (Lily's lost eye!)
        val eyeOffsetX = sin(engine.mabelYaw) * 0.10f + cos(engine.mabelYaw) * 0.045f
        val eyeOffsetZ = cos(engine.mabelYaw) * 0.10f - sin(engine.mabelYaw) * 0.045f
        drawBox(p.x + eyeOffsetX, p.y + 0.47f, p.z + eyeOffsetZ, 0.045f, 0.045f, 0.03f, deg, TextureId.BRASS_METAL, 1.2f, 0.65f, 0.25f, 0.75f)
    }

    private fun renderWatcherEntity() {
        val ai = engine.watcherAI
        val p = ai.position
        val yawDeg = Math.toDegrees(ai.yaw.toDouble()).toFloat()
        val sway = sin(ai.gaitPhase) * 0.08f
        val armSwing = sin(ai.gaitPhase) * 0.18f

        // Impossibly tall gaunt legs (2.5m total height)
        drawBox(p.x - 0.14f, 0.62f, p.z, 0.13f, 1.24f, 0.15f, yawDeg, TextureId.WATCHER_SHADOW, 1f, 1f, 1f, 0f)
        drawBox(p.x + 0.14f, 0.62f, p.z, 0.13f, 1.24f, 0.15f, yawDeg, TextureId.WATCHER_SHADOW, 1f, 1f, 1f, 0f)

        // Elongated narrow torso with unsettling lateral sway
        drawBox(p.x + sway, 1.62f, p.z, 0.42f, 0.92f, 0.22f, yawDeg, TextureId.WATCHER_SHADOW, 1f, 1f, 1f, 0f)

        // Unnaturally long slender arms hanging past knees
        val rightX = cos(ai.yaw) * 0.30f
        val rightZ = -sin(ai.yaw) * 0.30f
        drawBox(p.x + rightX + sway, 1.38f + armSwing * 0.3f, p.z + rightZ, 0.10f, 1.18f, 0.11f, yawDeg, TextureId.WATCHER_SHADOW, 1f, 1f, 1f, 0f)
        drawBox(p.x - rightX + sway, 1.38f - armSwing * 0.3f, p.z - rightZ, 0.10f, 1.18f, 0.11f, yawDeg, TextureId.WATCHER_SHADOW, 1f, 1f, 1f, 0f)

        // Asymmetric pale gaunt head slightly tilted
        drawBox(p.x + sway * 1.4f, 2.26f, p.z, 0.26f, 0.38f, 0.25f, yawDeg + 8f, TextureId.WATCHER_FACE, 0.92f, 0.92f, 0.95f, 0.12f)
    }

    private fun renderFirstPersonFlashlight(camX: Float, camY: Float, camZ: Float, yaw: Float, pitch: Float) {
        val bobY = sin(engine.headBobPhase) * 0.015f * engine.walkSpeedFactor
        val fwdX = sin(yaw) * cos(pitch)
        val fwdY = sin(pitch)
        val fwdZ = cos(yaw) * cos(pitch)
        val rightX = -cos(yaw)
        val rightZ = sin(yaw)

        val fx = camX + fwdX * 0.36f + rightX * 0.19f
        val fy = camY + fwdY * 0.36f - 0.16f + bobY
        val fz = camZ + fwdZ * 0.36f + rightZ * 0.19f

        val yawDeg = Math.toDegrees(yaw.toDouble()).toFloat()
        // Brass flashlight body
        drawBox(fx, fy, fz, 0.055f, 0.055f, 0.22f, yawDeg, TextureId.BRASS_METAL, 0.95f, 0.85f, 0.65f, 0.12f)
        // Lily's sleeve / hand gripping the flashlight
        drawBox(fx + rightX * 0.02f, fy - 0.04f, fz - fwdZ * 0.05f, 0.068f, 0.065f, 0.12f, yawDeg, TextureId.PORCELAIN, 0.85f, 0.78f, 0.72f, 0.05f)
    }

    private fun drawBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        yawDeg: Float,
        tex: TextureId,
        tintR: Float, tintG: Float, tintB: Float,
        emissive: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, cy, cz)
        if (yawDeg != 0f) {
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        }
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawCurrentModel(tex, tintR, tintG, tintB, emissive)
    }

    private fun drawCurrentModel(
        tex: TextureId,
        tintR: Float, tintG: Float, tintB: Float,
        emissive: Float
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(shader.uModelMatrix, 1, false, modelMatrix, 0)
        GLES30.glUniform3f(shader.uTintColor, tintR, tintG, tintB)
        GLES30.glUniform1f(shader.uEmissive, emissive)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.get(tex))
        cube.draw()
    }
}
