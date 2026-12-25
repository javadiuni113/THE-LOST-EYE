package com.example.game.graphics

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.HudSnapshot
import com.example.game.model.InteractableType
import com.example.game.model.StoryFlag
import com.example.game.model.Vec3
import com.example.game.world.GameEngine
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class HorrorGLRenderer(
    private val context: Context,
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
        textures.loadAll(context)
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

        // Setup First-Person Camera View Matrix with physical strafe/turn roll tilt
        val camPos = engine.cameraPosition()
        val yaw = engine.cameraYaw()
        val pitch = engine.cameraPitch()
        val lookX = sin(yaw) * cos(pitch)
        val lookY = sin(pitch)
        val lookZ = cos(yaw) * cos(pitch)

        val rollRad = Math.toRadians(engine.cameraRollDeg.toDouble()).toFloat()
        val rightX = -cos(yaw)
        val rightZ = sin(yaw)
        val upX = rightX * sin(rollRad)
        val upY = cos(rollRad)
        val upZ = rightZ * sin(rollRad)

        Matrix.setLookAtM(
            viewMatrix, 0,
            camPos.x, camPos.y, camPos.z,
            camPos.x + lookX, camPos.y + lookY, camPos.z + lookZ,
            upX, upY, upZ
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

        // 1. Render Static Architecture, Framed Paintings & Multi-Part Furniture
        val isMabelVision = engine.isMabelControlled
        for (box in engine.world.staticBoxes) {
            if (box.onlyInMabelVision && !isMabelVision) continue
            val dz = abs(box.cz - camPos.z)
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

        // 2. Render Dynamic Swinging Doors + Twisting Brass Lever Handles across all 5 chapter thresholds
        for (door in engine.world.doors.values) {
            if (abs(door.hingePos.z - camPos.z) > 26f) continue
            val angleDeg = -door.openProgress * 96f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, door.hingePos.x, door.hingePos.y + door.height * 0.5f, door.hingePos.z)
            Matrix.rotateM(modelMatrix, 0, angleDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, door.width * 0.5f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, door.width, door.height, door.thickness)
            drawWithMatrix(MeshShape.CUBE, modelMatrix, door.texture, 1f, 1f, 1f, 1f, 1f, 0f, 0f)

            // Brass doorknob spindle + twisting latch lever
            val twistDeg = door.handleTurnProgress * 46f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, door.hingePos.x, door.hingePos.y + 1.08f, door.hingePos.z)
            Matrix.rotateM(modelMatrix, 0, angleDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, door.width - 0.18f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.10f, 0.10f, 0.24f)
            drawWithMatrix(MeshShape.SPHERE, modelMatrix, TextureId.BRASS_METAL, 1f, 1f, 1f, 1f, 1f, 0.18f, 0.18f)

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, door.hingePos.x, door.hingePos.y + 1.08f, door.hingePos.z)
            Matrix.rotateM(modelMatrix, 0, angleDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, door.width - 0.18f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, twistDeg, 0f, 0f, 1f)
            Matrix.translateM(modelMatrix, 0, -0.07f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.17f, 0.038f, 0.28f)
            drawWithMatrix(MeshShape.CUBE, modelMatrix, TextureId.BRASS_METAL, 1f, 1f, 1f, 0.94f, 0.78f, 0.16f, 0.22f)
        }

        // 3. Render Swinging Hinged Double Doors on all 7 Hollow Wardrobes / Lockers
        renderWardrobeDoors(camPos)

        // 4. Render Animated Physical Interactive 3D Props (Lockbox, Phonograph, Library Books, Breaker Lever)
        renderAnimatedInteractiveProps(camPos)

        // 5. Render Collectible Props (Flashlight, Notes, Batteries, Fuses, Keys)
        renderInteractableProps(camPos)

        // 6. Render 6 Antique Porcelain Dolls in Chapter 5 Doll Room (subtly turning heads toward Lily)
        if (camPos.z in 36f..56f) {
            characterRenderer.renderWorkshopDolls(engine.world.antiqueDolls, engine.lilyPos, engine.elapsedTime)
        }

        // 7. Render High-Detail Articulated 3D Mabel Doll with Real-Time Head Tracking
        if (!engine.isMabelControlled && abs(engine.mabelPos.z - camPos.z) < 26f) {
            characterRenderer.renderMabelDoll(engine)
        }

        // 8. Render High-Detail 2.85m Articulated THE WATCHER with Head Tracking & Chase Lunge
        if (engine.watcherAI.isActive && abs(engine.watcherAI.position.z - camPos.z) < 28f) {
            characterRenderer.renderWatcherEntity(engine)
        }

        // 9. Render Lily's Articulated First-Person Hands (Right Flashlight + Left Reaching Hand) & Lower Body
        if (!engine.isMabelControlled && !engine.isHiding) {
            characterRenderer.renderFirstPersonHandsAndBody(
                engine = engine,
                camPos = camPos,
                yaw = yaw,
                pitch = pitch
            )
        }
    }

    private fun renderWardrobeDoors(camPos: Vec3) {
        val doorHeight = 2.38f
        val doorThickness = 0.065f
        for (w in engine.world.wardrobes.values) {
            val midZ = (w.minZ + w.maxZ) * 0.5f
            if (abs(midZ - camPos.z) > 26f) continue

            val frontX = if (w.facingDirX > 0f) w.maxX - 0.03f else w.minX + 0.03f
            val leafWidth = ((w.maxZ - w.minZ) - 0.14f) * 0.5f
            val southHingeZ = w.minZ + 0.07f
            val northHingeZ = w.maxZ - 0.07f

            val southAngle = w.facingDirX * w.openProgress * 98f
            val northAngle = -w.facingDirX * w.openProgress * 98f

            // South Door Leaf
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, frontX, doorHeight * 0.5f + 0.02f, southHingeZ)
            Matrix.rotateM(modelMatrix, 0, southAngle, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, 0f, 0f, leafWidth * 0.5f)
            Matrix.scaleM(modelMatrix, 0, doorThickness, doorHeight, leafWidth)
            drawWithMatrix(MeshShape.CUBE, modelMatrix, w.texture, 1f, 1f, 0.92f, 0.88f, 0.84f, 0f, 0.08f)

            // South Brass Handle
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, frontX, 1.18f, southHingeZ)
            Matrix.rotateM(modelMatrix, 0, southAngle, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, w.facingDirX * 0.055f, 0f, leafWidth - 0.08f)
            Matrix.scaleM(modelMatrix, 0, 0.055f, 0.14f, 0.055f)
            drawWithMatrix(MeshShape.SPHERE, modelMatrix, TextureId.BRASS_METAL, 1f, 1f, 1f, 0.92f, 0.76f, 0.16f, 0.25f)

            // North Door Leaf
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, frontX, doorHeight * 0.5f + 0.02f, northHingeZ)
            Matrix.rotateM(modelMatrix, 0, northAngle, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, 0f, 0f, -leafWidth * 0.5f)
            Matrix.scaleM(modelMatrix, 0, doorThickness, doorHeight, leafWidth)
            drawWithMatrix(MeshShape.CUBE, modelMatrix, w.texture, 1f, 1f, 0.92f, 0.88f, 0.84f, 0f, 0.08f)

            // North Brass Handle
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, frontX, 1.18f, northHingeZ)
            Matrix.rotateM(modelMatrix, 0, northAngle, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, w.facingDirX * 0.055f, 0f, -(leafWidth - 0.08f))
            Matrix.scaleM(modelMatrix, 0, 0.055f, 0.14f, 0.055f)
            drawWithMatrix(MeshShape.SPHERE, modelMatrix, TextureId.BRASS_METAL, 1f, 1f, 1f, 0.92f, 0.76f, 0.16f, 0.25f)
        }
    }

    private fun renderAnimatedInteractiveProps(camPos: Vec3) {
        val pulse = 0.18f + 0.12f * sin(engine.elapsedTime * 3.6f)

        // A. CHAPTER 1: Ornate Hinged Brass Puzzle Lockbox on Bedroom Desk (4.18, 0.84, 0.58)
        if (abs(0.58f - camPos.z) < 20f) {
            val bx = 4.18f
            val by = 0.84f
            val bz = 0.58f
            val isSolved = StoryFlag.SOLVED_BOX_PUZZLE in engine.storyFlags
            // Base body
            drawShape(MeshShape.CUBE, bx, by + 0.075f, bz, 0.34f, 0.15f, 0.26f, 0f, TextureId.BRASS_METAL, 1f, 1f, 0.92f, 0.84f, 0.68f, if (isSolved) 0.12f else pulse + 0.14f, 0.24f)
            // Front combination lock dial plate (facing -X toward Lily)
            drawShape(MeshShape.CUBE, bx - 0.175f, by + 0.085f, bz, 0.025f, 0.075f, 0.14f, 0f, TextureId.OAK_FURNITURE, 1f, 1f, 0.95f, 0.86f, 0.65f, 0.18f, 0.2f)
            // Velvet interior lining visible as lid swings open!
            if (engine.bedroomBoxOpenProgress > 0.05f) {
                drawShape(MeshShape.CUBE, bx, by + 0.145f, bz, 0.29f, 0.02f, 0.21f, 0f, TextureId.CRIMSON_FABRIC, 1f, 1f, 1f, 0.9f, 0.9f, 0.24f, 0.1f)
            }
            // Hinged Brass Lid pivoted along East (+X) edge, swinging open up to 108 deg!
            val lidAngle = -engine.bedroomBoxOpenProgress * 108f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, bx + 0.17f, by + 0.15f, bz)
            Matrix.rotateM(modelMatrix, 0, lidAngle, 0f, 0f, 1f)
            Matrix.translateM(modelMatrix, 0, -0.17f, 0.025f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.35f, 0.05f, 0.27f)
            drawWithMatrix(MeshShape.CUBE, modelMatrix, TextureId.BRASS_METAL, 1f, 1f, 1f, 0.90f, 0.72f, if (isSolved) 0.14f else pulse + 0.18f, 0.28f)
        }

        // B. CHAPTER 3: Animated Library Brass Phonograph (0.90, 0.84, 25.85)
        if (abs(25.85f - camPos.z) < 22f) {
            val px = 0.90f
            val py = 0.84f
            val pz = 25.85f
            val vib = if (engine.isPhonographPlaying) sin(engine.elapsedTime * 32f) * 2.2f else 0f
            // Oak wooden base cabinet
            drawShape(MeshShape.CUBE, px, py + 0.11f, pz, 0.42f, 0.22f, 0.42f, 0f, TextureId.OAK_FURNITURE, 1f, 1f, 0.94f, 0.86f, 0.78f, 0.06f, 0.15f)
            // Rotating vinyl platter
            drawShape(MeshShape.CYLINDER, px, py + 0.24f, pz, 0.30f, 0.03f, 0.30f, engine.phonographSpinAngle, TextureId.WATCHER_SHADOW, 1f, 1f, 0.9f, 0.9f, 0.95f, if (engine.isPhonographPlaying) 0.22f else 0.06f, 0.30f)
            // Brass center spindle & tonearm
            drawShape(MeshShape.CYLINDER, px, py + 0.27f, pz, 0.04f, 0.06f, 0.04f, engine.phonographSpinAngle, TextureId.BRASS_METAL, 1f, 1f, 1f, 0.9f, 0.7f, 0.22f, 0.3f)
            // Curved horn stem + flared brass cone horn
            drawShape(MeshShape.CYLINDER, px + 0.12f, py + 0.36f, pz + 0.08f, 0.06f, 0.28f, 0.06f, 0f, TextureId.BRASS_METAL, 1f, 1f, 1f, 0.9f, 0.7f, 0.15f, 0.28f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, px + 0.02f, py + 0.56f, pz - 0.05f)
            Matrix.rotateM(modelMatrix, 0, -28f, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, 62f + vib, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.38f, 0.44f, 0.38f)
            drawWithMatrix(MeshShape.CONE, modelMatrix, TextureId.BRASS_METAL, 1f, 1f, 1.0f, 0.90f, 0.68f, if (engine.isPhonographPlaying) 0.28f else 0.14f, 0.35f)
        }

        // C. CHAPTER 3: Animated Arcane Library Books on Lectern (-1.45, 1.05, 28.8)
        if (abs(28.8f - camPos.z) < 22f) {
            val press = engine.libraryBooksPressedProgress * 0.085f
            val bookGlow = if (StoryFlag.SOLVED_LIBRARY_PUZZLE in engine.storyFlags) 0.42f else pulse + 0.12f
            drawShape(MeshShape.CUBE, -1.66f, 1.13f - press, 28.80f, 0.16f, 0.16f, 0.28f, 0f, TextureId.CRIMSON_FABRIC, 1f, 1f, 1.05f, 0.9f, 0.9f, bookGlow, 0.22f)
            drawShape(MeshShape.CUBE, -1.45f, 1.13f - press * 0.85f, 28.80f, 0.16f, 0.16f, 0.28f, 0f, TextureId.BRASS_METAL, 1f, 1f, 1f, 0.92f, 0.74f, bookGlow, 0.25f)
            drawShape(MeshShape.CUBE, -1.24f, 1.13f - press * 1.1f, 28.80f, 0.16f, 0.16f, 0.28f, 0f, TextureId.PORCELAIN, 1f, 1f, 0.88f, 0.90f, 0.96f, bookGlow, 0.25f)
        }

        // D. CHAPTER 4: Animated Basement Electrical Fuse Breaker & Lever (2.25, 1.60, 41.66)
        if (abs(41.66f - camPos.z) < 24f) {
            val powered = StoryFlag.RESTORED_BASEMENT_POWER in engine.storyFlags
            val hasFuse1 = "item_fuse_1" in engine.inventory || powered
            val hasFuse2 = "item_fuse_2" in engine.inventory || powered

            // Two ceramic fuse sockets & glowing installed fuses
            if (hasFuse1) {
                drawShape(MeshShape.CYLINDER, 1.98f, 1.56f, 41.64f, 0.08f, 0.22f, 0.08f, 0f, TextureId.PORCELAIN, 1f, 1f, 0.78f, 0.98f, 1f, if (powered) 0.85f else 0.35f, 0.3f)
            }
            if (hasFuse2) {
                drawShape(MeshShape.CYLINDER, 2.22f, 1.56f, 41.64f, 0.08f, 0.22f, 0.08f, 0f, TextureId.PORCELAIN, 1f, 1f, 0.78f, 0.98f, 1f, if (powered) 0.85f else 0.35f, 0.3f)
            }

            // Status Indicator Bulb (dim red when unpowered -> bright warm green/amber when powered)
            drawShape(
                MeshShape.SPHERE, 2.25f, 2.02f, 41.64f, 0.11f, 0.11f, 0.10f, 0f,
                TextureId.PORCELAIN, 1f, 1f,
                if (powered) 0.45f else 1.0f,
                if (powered) 1.0f else 0.25f,
                if (powered) 0.55f else 0.20f,
                emissive = if (powered) 1.45f else 0.55f + 0.25f * sin(engine.elapsedTime * 4f),
                rim = 0.25f
            )

            // Heavy Iron Breaker Lever pivoting down 82 deg when power is restored!
            val leverPitch = -42f + engine.fuseLeverProgress * 84f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 2.55f, 1.58f, 41.66f)
            Matrix.rotateM(modelMatrix, 0, leverPitch, 1f, 0f, 0f)
            Matrix.translateM(modelMatrix, 0, 0f, 0f, -0.18f)
            Matrix.scaleM(modelMatrix, 0, 0.055f, 0.055f, 0.36f)
            drawWithMatrix(MeshShape.CUBE, modelMatrix, TextureId.RUSTED_METAL, 1f, 1f, 0.85f, 0.82f, 0.80f, 0.12f, 0.25f)

            // Crimson insulated grip handle on lever tip
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 2.55f, 1.58f, 41.66f)
            Matrix.rotateM(modelMatrix, 0, leverPitch, 1f, 0f, 0f)
            Matrix.translateM(modelMatrix, 0, 0f, 0f, -0.35f)
            Matrix.scaleM(modelMatrix, 0, 0.14f, 0.08f, 0.08f)
            drawWithMatrix(MeshShape.CYLINDER, modelMatrix, TextureId.CRIMSON_FABRIC, 1f, 1f, 1.1f, 0.9f, 0.9f, 0.25f, 0.25f)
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
            if (abs(obj.position.z - camPos.z) > 24f) continue
            when (obj.type) {
                InteractableType.FLASHLIGHT -> {
                    drawShape(MeshShape.CYLINDER, obj.position.x, obj.position.y, obj.position.z, 0.08f, 0.30f, 0.08f, 25f, TextureId.BRASS_METAL, 1f, 1f, 1f, 1f, 1f, pulse + 0.25f, 0.2f)
                }
                InteractableType.NOTE -> {
                    drawShape(MeshShape.CUBE, obj.position.x, obj.position.y, obj.position.z, 0.30f, 0.025f, 0.38f, 12f, TextureId.PARCHMENT, 1f, 1f, 1f, 1f, 1f, pulse + 0.20f, 0f)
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

