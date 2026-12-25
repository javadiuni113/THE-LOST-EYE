package com.example.game.graphics

import android.opengl.Matrix
import com.example.game.model.Vec3
import com.example.game.model.WatcherState
import com.example.game.world.AntiqueDollProp
import com.example.game.world.GameEngine
import com.example.game.world.HandActionKind
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * High-detail articulated 3D character renderer using smooth Spheres, Cylinders, Cones,
 * Fresnel rim lighting, real-time head tracking, and full first-person hand motion:
 * - Mabel (sculpted porcelain doll whose head smoothly tracks Lily's eyes)
 * - 6 Antique Workshop Dolls in Chapter 5 (subtly turning their heads toward Lily)
 * - THE WATCHER (2.85m gaunt entity with tracking head & forward-reaching chase pose)
 * - Lily's First-Person Right Flashlight Hand + Left Interactive Hand (reach, turn lock, pull lever, open door) & lower body
 */
class CharacterRenderer(
    private val drawMesh: (
        shape: MeshShape,
        modelMatrix: FloatArray,
        tex: TextureId,
        tintR: Float,
        tintG: Float,
        tintB: Float,
        emissive: Float,
        rimStrength: Float
    ) -> Unit
) {
    private val mat = FloatArray(16)

    private fun part(
        shape: MeshShape,
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        yawDeg: Float = 0f,
        pitchDeg: Float = 0f,
        rollDeg: Float = 0f,
        tex: TextureId,
        tintR: Float = 1f,
        tintG: Float = 1f,
        tintB: Float = 1f,
        emissive: Float = 0f,
        rim: Float = 0.25f
    ) {
        Matrix.setIdentityM(mat, 0)
        Matrix.translateM(mat, 0, cx, cy, cz)
        if (yawDeg != 0f) Matrix.rotateM(mat, 0, yawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(mat, 0, pitchDeg, 1f, 0f, 0f)
        if (rollDeg != 0f) Matrix.rotateM(mat, 0, rollDeg, 0f, 0f, 1f)
        Matrix.scaleM(mat, 0, sx, sy, sz)
        drawMesh(shape, mat, tex, tintR, tintG, tintB, emissive, rim)
    }

    fun renderMabelDoll(engine: GameEngine) {
        val p = engine.mabelPos
        val yawRad = engine.mabelYaw
        val deg = Math.toDegrees(yawRad.toDouble()).toFloat()
        val headYawDeg = deg + engine.mabelHeadYawOffsetDeg
        val headYawRad = Math.toRadians(headYawDeg.toDouble()).toFloat()
        val headPitchDeg = engine.mabelHeadPitchDeg
        val t = engine.elapsedTime
        val headTilt = sin(t * 1.35f) * 5.5f
        val breathe = sin(t * 2.1f) * 0.008f
        val armSway = sin(t * 1.8f) * 5.5f
        val rightX = cos(yawRad)
        val rightZ = -sin(yawRad)
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)

        val headRightX = cos(headYawRad)
        val headRightZ = -sin(headYawRad)
        val headFwdX = sin(headYawRad)
        val headFwdZ = cos(headYawRad)

        // Small Victorian lace shoes & tapered legs
        part(MeshShape.CYLINDER, p.x - rightX * 0.055f, p.y + 0.09f, p.z - rightZ * 0.055f, 0.052f, 0.18f, 0.052f, deg, 0f, 0f, TextureId.PORCELAIN, 0.94f, 0.90f, 0.86f, rim = 0.2f)
        part(MeshShape.CYLINDER, p.x + rightX * 0.055f, p.y + 0.09f, p.z + rightZ * 0.055f, 0.052f, 0.18f, 0.052f, deg, 0f, 0f, TextureId.PORCELAIN, 0.94f, 0.90f, 0.86f, rim = 0.2f)
        part(MeshShape.SPHERE, p.x - rightX * 0.055f + fwdX * 0.02f, p.y + 0.025f, p.z - rightZ * 0.055f + fwdZ * 0.02f, 0.06f, 0.045f, 0.09f, deg, 0f, 0f, TextureId.WATCHER_SHADOW, 0.8f, 0.7f, 0.7f, rim = 0.1f)
        part(MeshShape.SPHERE, p.x + rightX * 0.055f + fwdX * 0.02f, p.y + 0.025f, p.z + rightZ * 0.055f + fwdZ * 0.02f, 0.06f, 0.045f, 0.09f, deg, 0f, 0f, TextureId.WATCHER_SHADOW, 0.8f, 0.7f, 0.7f, rim = 0.1f)

        // Vintage flared Victorian cone dress + delicate bodice
        part(MeshShape.CONE, p.x, p.y + 0.24f + breathe, p.z, 0.34f, 0.34f, 0.30f, deg, 0f, 0f, TextureId.PORCELAIN, 0.88f, 0.83f, 0.78f, emissive = 0.03f, rim = 0.32f)
        part(MeshShape.CYLINDER, p.x, p.y + 0.38f + breathe, p.z, 0.17f, 0.16f, 0.15f, deg, 0f, 0f, TextureId.PORCELAIN, 0.90f, 0.86f, 0.82f, rim = 0.28f)
        // Crimson velvet waist sash
        part(MeshShape.CYLINDER, p.x, p.y + 0.33f + breathe, p.z, 0.21f, 0.055f, 0.19f, deg, 0f, 0f, TextureId.CRIMSON_FABRIC, 1.05f, 0.95f, 0.95f, emissive = 0.07f, rim = 0.30f)

        // Porcelain arms & tiny sculpted hands with gentle breathing sway
        part(MeshShape.CYLINDER, p.x - rightX * 0.125f, p.y + 0.34f, p.z - rightZ * 0.125f, 0.052f, 0.22f, 0.052f, deg, 12f + armSway, 18f, TextureId.PORCELAIN, 0.95f, 0.90f, 0.86f, rim = 0.28f)
        part(MeshShape.CYLINDER, p.x + rightX * 0.125f, p.y + 0.34f, p.z + rightZ * 0.125f, 0.052f, 0.22f, 0.052f, deg, 12f - armSway, -18f, TextureId.PORCELAIN, 0.95f, 0.90f, 0.86f, rim = 0.28f)
        part(MeshShape.SPHERE, p.x - rightX * 0.15f + fwdX * 0.03f, p.y + 0.23f, p.z - rightZ * 0.15f + fwdZ * 0.03f, 0.055f, 0.055f, 0.055f, deg, 0f, 0f, TextureId.PORCELAIN, 0.98f, 0.92f, 0.88f, rim = 0.25f)
        part(MeshShape.SPHERE, p.x + rightX * 0.15f + fwdX * 0.03f, p.y + 0.23f, p.z + rightZ * 0.15f + fwdZ * 0.03f, 0.055f, 0.055f, 0.055f, deg, 0f, 0f, TextureId.PORCELAIN, 0.98f, 0.92f, 0.88f, rim = 0.25f)

        // Delicate porcelain neck + head smoothly tracking Lily's eyes!
        val headY = p.y + 0.54f + breathe
        part(MeshShape.CYLINDER, p.x, p.y + 0.46f, p.z, 0.068f, 0.07f, 0.068f, deg, 0f, 0f, TextureId.PORCELAIN, 0.96f, 0.92f, 0.88f, rim = 0.22f)
        part(MeshShape.SPHERE, p.x, headY, p.z, 0.21f, 0.225f, 0.205f, headYawDeg + 180f, headPitchDeg, headTilt, TextureId.MABEL_FACE, 1f, 0.98f, 0.95f, emissive = 0.06f, rim = 0.42f)

        // Curly dark brown Victorian hair clusters rotating with Mabel's head
        part(MeshShape.SPHERE, p.x - headFwdX * 0.03f, headY + 0.055f, p.z - headFwdZ * 0.03f, 0.225f, 0.145f, 0.21f, headYawDeg, headPitchDeg, headTilt, TextureId.OAK_FURNITURE, 0.52f, 0.36f, 0.26f, rim = 0.22f)
        part(MeshShape.SPHERE, p.x - headRightX * 0.095f - headFwdX * 0.02f, headY - 0.01f, p.z - headRightZ * 0.095f - headFwdZ * 0.02f, 0.105f, 0.155f, 0.11f, headYawDeg, 0f, 0f, TextureId.OAK_FURNITURE, 0.48f, 0.33f, 0.24f, rim = 0.22f)
        part(MeshShape.SPHERE, p.x + headRightX * 0.095f - headFwdX * 0.02f, headY - 0.01f, p.z + headRightZ * 0.095f - headFwdZ * 0.02f, 0.105f, 0.155f, 0.11f, headYawDeg, 0f, 0f, TextureId.OAK_FURNITURE, 0.48f, 0.33f, 0.24f, rim = 0.22f)

        // Sculpted Double-Loop Crimson Velvet Bow rotating atop Mabel's head
        val bowY = headY + 0.125f
        part(MeshShape.SPHERE, p.x, bowY, p.z, 0.06f, 0.055f, 0.06f, headYawDeg, headPitchDeg, headTilt, TextureId.CRIMSON_FABRIC, 1.12f, 1f, 1f, emissive = 0.14f, rim = 0.35f)
        part(MeshShape.CONE, p.x - headRightX * 0.07f, bowY + 0.01f, p.z - headRightZ * 0.07f, 0.075f, 0.13f, 0.065f, headYawDeg, headPitchDeg, -72f + headTilt, TextureId.CRIMSON_FABRIC, 1.1f, 0.95f, 0.95f, emissive = 0.12f, rim = 0.35f)
        part(MeshShape.CONE, p.x + headRightX * 0.07f, bowY + 0.01f, p.z + headRightZ * 0.07f, 0.075f, 0.13f, 0.065f, headYawDeg, headPitchDeg, 72f + headTilt, TextureId.CRIMSON_FABRIC, 1.1f, 0.95f, 0.95f, emissive = 0.12f, rim = 0.35f)

        // Subtle lifelike glint on Lily's lost eye embedded in Mabel's tracking face
        val eyePulse = 0.65f + 0.25f * sin(t * 2.8f)
        val eyeX = p.x + headFwdX * 0.098f + headRightX * 0.042f
        val eyeZ = p.z + headFwdZ * 0.098f + headRightZ * 0.042f
        part(MeshShape.SPHERE, eyeX, headY + 0.01f, eyeZ, 0.036f, 0.036f, 0.025f, headYawDeg, 0f, 0f, TextureId.BRASS_METAL, 1.25f, 0.68f, 0.22f, emissive = eyePulse, rim = 0.4f)
    }

    fun renderWorkshopDolls(dolls: List<AntiqueDollProp>, lilyPos: Vec3, elapsedTime: Float) {
        for ((idx, d) in dolls.withIndex()) {
            val baseDeg = Math.toDegrees(d.yaw.toDouble()).toFloat()
            val tilt = sin(elapsedTime * 0.7f + idx * 1.3f) * 3.5f
            val p = d.pos

            // Eerie subtle head turn toward Lily when she walks nearby!
            val dx = lilyPos.x - p.x
            val dz = lilyPos.z - p.z
            val dist = sqrt(dx * dx + dz * dz)
            var headDeg = baseDeg
            if (dist in 0.4f..6.5f) {
                var delta = atan2(dx, dz) - d.yaw
                val twoPi = (2.0 * PI).toFloat()
                while (delta > PI) delta -= twoPi
                while (delta < -PI) delta += twoPi
                val clampedDeg = Math.toDegrees(delta.toDouble()).toFloat().coerceIn(-36f, 36f)
                headDeg = baseDeg + clampedDeg * ((6.5f - dist) / 4.5f).coerceIn(0f, 1f)
            }

            // Cone dress
            part(MeshShape.CONE, p.x, p.y + 0.21f, p.z, 0.30f, 0.40f, 0.28f, baseDeg, 0f, 0f, TextureId.PORCELAIN, d.dressR, d.dressG, d.dressB, rim = 0.26f)
            // Porcelain sphere head turning toward Lily
            part(MeshShape.SPHERE, p.x, p.y + 0.49f, p.z, 0.185f, 0.20f, 0.185f, headDeg + 180f, 0f, tilt, TextureId.MABEL_FACE, 0.90f, 0.87f, 0.85f, emissive = 0.04f, rim = 0.35f)
            // Hair cap
            part(MeshShape.SPHERE, p.x, p.y + 0.54f, p.z, 0.20f, 0.12f, 0.19f, headDeg, 0f, tilt, TextureId.OAK_FURNITURE, 0.42f, 0.30f, 0.22f, rim = 0.18f)
        }
    }

    fun renderWatcherEntity(engine: GameEngine) {
        val ai = engine.watcherAI
        val p = ai.position
        val yawRad = ai.yaw
        val yawDeg = Math.toDegrees(yawRad.toDouble()).toFloat()
        val headYawDeg = yawDeg + engine.watcherHeadYawOffsetDeg
        val gait = ai.gaitPhase
        val t = engine.elapsedTime
        val isChasing = ai.state == WatcherState.CHASE
        val rightX = cos(yawRad)
        val rightZ = -sin(yawRad)
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)

        val lurch = sin(gait) * (if (isChasing) 0.15f else 0.11f)
        val legSwing = sin(gait) * (if (isChasing) 28f else 20f)
        val armSwing = sin(gait) * 24f
        val headTwitch = sin(t * 5.7f) * sin(t * 2.3f) * (if (isChasing) 14f else 9f)
        val chaseArmPitch = if (isChasing) -52f else 0f

        // 2.85m Impossibly Tall Gaunt Articulated Legs (Thighs + Knees + Shins)
        val hipSpan = 0.19f
        part(MeshShape.CYLINDER, p.x - rightX * hipSpan, 0.98f, p.z - rightZ * hipSpan, 0.12f, 0.72f, 0.13f, yawDeg, legSwing, 0f, TextureId.WATCHER_SHADOW, rim = 0.45f)
        part(MeshShape.SPHERE, p.x - rightX * hipSpan, 0.64f, p.z - rightZ * hipSpan, 0.135f, 0.14f, 0.135f, yawDeg, 0f, 0f, TextureId.WATCHER_SHADOW, rim = 0.45f)
        part(MeshShape.CYLINDER, p.x - rightX * hipSpan, 0.32f, p.z - rightZ * hipSpan, 0.10f, 0.66f, 0.11f, yawDeg, -legSwing * 0.6f, 0f, TextureId.WATCHER_SHADOW, rim = 0.45f)

        part(MeshShape.CYLINDER, p.x + rightX * hipSpan, 0.98f, p.z + rightZ * hipSpan, 0.12f, 0.72f, 0.13f, yawDeg, -legSwing, 0f, TextureId.WATCHER_SHADOW, rim = 0.45f)
        part(MeshShape.SPHERE, p.x + rightX * hipSpan, 0.64f, p.z + rightZ * hipSpan, 0.135f, 0.14f, 0.135f, yawDeg, 0f, 0f, TextureId.WATCHER_SHADOW, rim = 0.45f)
        part(MeshShape.CYLINDER, p.x + rightX * hipSpan, 0.32f, p.z + rightZ * hipSpan, 0.10f, 0.66f, 0.11f, yawDeg, legSwing * 0.6f, 0f, TextureId.WATCHER_SHADOW, rim = 0.45f)

        // Hunched Gaunt Torso & Tattered Gothic Cloak Skirt
        val torsoX = p.x + rightX * lurch
        val torsoZ = p.z + rightZ * lurch
        part(MeshShape.CONE, torsoX, 1.38f, torsoZ, 0.66f, 1.15f, 0.44f, yawDeg, 5f, 0f, TextureId.WATCHER_SHADOW, 0.92f, 0.92f, 0.98f, rim = 0.52f)
        part(MeshShape.CYLINDER, torsoX + fwdX * 0.04f, 1.98f, torsoZ + fwdZ * 0.04f, 0.48f, 0.74f, 0.28f, yawDeg, if (isChasing) 16f else 9f, 0f, TextureId.WATCHER_SHADOW, rim = 0.55f)
        // Broad Bony Shoulders
        part(MeshShape.SPHERE, torsoX - rightX * 0.28f + fwdX * 0.05f, 2.26f, torsoZ - rightZ * 0.28f + fwdZ * 0.05f, 0.20f, 0.19f, 0.20f, yawDeg, 0f, 0f, TextureId.WATCHER_SHADOW, rim = 0.55f)
        part(MeshShape.SPHERE, torsoX + rightX * 0.28f + fwdX * 0.05f, 2.26f, torsoZ + rightZ * 0.28f + fwdZ * 0.05f, 0.20f, 0.19f, 0.20f, yawDeg, 0f, 0f, TextureId.WATCHER_SHADOW, rim = 0.55f)

        // Unnaturally Elongated Articulated Arms + Clawed Fingers (lunge forward during CHASE!)
        val armOffsets = listOf(Pair(-0.34f, armSwing), Pair(0.34f, -armSwing))
        val reachFwd = if (isChasing) 0.34f else 0.06f
        val elbowY = if (isChasing) 1.72f else 1.44f
        val forearmY = if (isChasing) 1.48f else 1.06f
        val fingerY = if (isChasing) 1.24f else 0.58f
        for ((side, swing) in armOffsets) {
            val sx = torsoX + rightX * side + fwdX * 0.06f
            val sz = torsoZ + rightZ * side + fwdZ * 0.06f
            part(MeshShape.CYLINDER, sx + fwdX * (reachFwd * 0.4f), if (isChasing) 1.96f else 1.84f, sz + fwdZ * (reachFwd * 0.4f), 0.095f, 0.76f, 0.095f, yawDeg, chaseArmPitch + swing * 0.6f, 0f, TextureId.WATCHER_SHADOW, rim = 0.50f)
            part(MeshShape.SPHERE, sx + fwdX * (reachFwd * 0.75f), elbowY, sz + fwdZ * (reachFwd * 0.75f), 0.105f, 0.105f, 0.105f, yawDeg, 0f, 0f, TextureId.WATCHER_SHADOW, rim = 0.45f)
            part(MeshShape.CYLINDER, sx + fwdX * (reachFwd * 1.2f), forearmY, sz + fwdZ * (reachFwd * 1.2f), 0.075f, 0.74f, 0.075f, yawDeg, chaseArmPitch + 16f + swing * 0.5f, 0f, TextureId.WATCHER_SHADOW, rim = 0.52f)
            for (fIdx in -1..1) {
                part(
                    MeshShape.CONE,
                    sx + fwdX * (reachFwd * 1.65f + 0.08f) + rightX * (fIdx * 0.032f),
                    fingerY,
                    sz + fwdZ * (reachFwd * 1.65f + 0.08f) + rightZ * (fIdx * 0.032f),
                    0.028f, 0.26f, 0.028f,
                    yawDeg, if (isChasing) 110f else 180f, fIdx * 8f,
                    TextureId.PORCELAIN, 0.52f, 0.50f, 0.55f,
                    rim = 0.65f
                )
            }
        }

        // Gaunt Curved Neck + Elongated Asymmetric Pale Oval Head turning toward Lily
        val headX = torsoX + fwdX * 0.12f
        val headZ = torsoZ + fwdZ * 0.12f
        part(MeshShape.CYLINDER, headX - fwdX * 0.02f, 2.42f, headZ - fwdZ * 0.02f, 0.12f, 0.24f, 0.12f, yawDeg, 15f, 0f, TextureId.WATCHER_SHADOW, rim = 0.48f)
        part(
            MeshShape.SPHERE,
            headX, 2.66f, headZ,
            0.29f, 0.44f, 0.27f,
            headYawDeg + 180f, 8f, 9f + headTwitch,
            TextureId.WATCHER_FACE,
            0.94f, 0.94f, 0.98f,
            emissive = if (isChasing) 0.24f else 0.15f,
            rim = 0.72f
        )
    }

    /**
     * Renders Lily's articulated first-person hands & lower body:
     * - Right hand holding the antique brass flashlight (with turn sway inertia & walking bob)
     * - Left hand reaching, twisting locks, pulling levers, or pushing doors/wardrobes open
     * - Subtle lower nightgown & Victorian shoes when looking downward
     */
    fun renderFirstPersonHandsAndBody(
        engine: GameEngine,
        camPos: Vec3,
        yaw: Float,
        pitch: Float
    ) {
        val walkFactor = engine.walkSpeedFactor
        val bobPhase = engine.headBobPhase
        val t = engine.elapsedTime
        val breathY = sin(t * 2.2f) * 0.004f
        val bobY = sin(bobPhase) * 0.015f * walkFactor + breathY
        val bobX = cos(bobPhase * 0.5f) * 0.009f * walkFactor

        val effYaw = yaw + engine.handSwayYaw
        val effPitch = (pitch + engine.handSwayPitch).coerceIn(-1.25f, 1.15f)
        val fwdX = sin(effYaw) * cos(effPitch)
        val fwdY = sin(effPitch)
        val fwdZ = cos(effYaw) * cos(effPitch)
        val rightX = -cos(effYaw)
        val rightZ = sin(effYaw)

        val yawDeg = Math.toDegrees(effYaw.toDouble()).toFloat()
        val pitchDeg = -Math.toDegrees(effPitch.toDouble()).toFloat()
        val rollDeg = engine.cameraRollDeg * 1.4f

        // 1. RIGHT HAND + BRASS FLASHLIGHT (when collected)
        if (engine.hasFlashlight) {
            val fx = camPos.x + fwdX * 0.37f + rightX * (0.20f + bobX)
            val fy = camPos.y + fwdY * 0.37f - 0.17f + bobY
            val fz = camPos.z + fwdZ * 0.37f + rightZ * (0.20f + bobX)

            part(MeshShape.CYLINDER, fx, fy, fz, 0.052f, 0.23f, 0.052f, yawDeg, pitchDeg + 90f, rollDeg, TextureId.BRASS_METAL, 0.96f, 0.86f, 0.65f, emissive = 0.10f, rim = 0.30f)
            part(MeshShape.CONE, fx + fwdX * 0.12f, fy + fwdY * 0.12f, fz + fwdZ * 0.12f, 0.078f, 0.06f, 0.078f, yawDeg, pitchDeg - 90f, rollDeg, TextureId.BRASS_METAL, 1.0f, 0.90f, 0.70f, emissive = 0.14f, rim = 0.35f)
            if (engine.flashlightOn) {
                part(MeshShape.SPHERE, fx + fwdX * 0.135f, fy + fwdY * 0.135f, fz + fwdZ * 0.135f, 0.052f, 0.052f, 0.018f, yawDeg, pitchDeg, rollDeg, TextureId.PORCELAIN, 1.0f, 0.96f, 0.84f, emissive = 1.6f, rim = 0.2f)
            }
            // Right palm + cuffed nightgown sleeve
            part(MeshShape.SPHERE, fx - fwdX * 0.03f, fy - 0.025f, fz - fwdZ * 0.03f, 0.074f, 0.066f, 0.086f, yawDeg, pitchDeg, rollDeg, TextureId.LILY_SKIN, 0.98f, 0.94f, 0.90f, emissive = 0.04f, rim = 0.22f)
            part(MeshShape.CYLINDER, fx - fwdX * 0.13f + rightX * 0.02f, fy - 0.065f, fz - fwdZ * 0.13f + rightZ * 0.02f, 0.072f, 0.20f, 0.072f, yawDeg, pitchDeg + 78f, rollDeg, TextureId.PORCELAIN, 0.84f, 0.82f, 0.80f, emissive = 0.04f, rim = 0.20f)
        }

        // 2. LEFT INTERACTIVE HAND + FOREARM (subtle balance when walking + full animated reach/turn/pull on interact!)
        val p = engine.handReachProgress
        val arc = if (p > 0f) sin(p * PI.toFloat()) else 0f
        var reachForward = 0.28f + arc * 0.24f
        var sideOffset = -0.22f - bobX * 0.8f
        var vertOffset = -0.23f - bobY * 0.6f
        var wristTwist = 0f

        when (engine.handActionKind) {
            HandActionKind.REACH_PICKUP -> {
                sideOffset += arc * 0.11f
                vertOffset += arc * 0.12f
            }
            HandActionKind.TURN_LOCK -> {
                sideOffset += arc * 0.14f
                vertOffset += arc * 0.11f
                wristTwist = sin(p * PI.toFloat() * 2f) * 58f
            }
            HandActionKind.PULL_LEVER -> {
                sideOffset += arc * 0.12f
                vertOffset += (0.14f - p * 0.18f) * arc
            }
            HandActionKind.OPEN_DOOR -> {
                reachForward += arc * 0.08f
                sideOffset += arc * 0.06f
                vertOffset += arc * 0.10f
                wristTwist = arc * 32f
            }
            HandActionKind.NONE -> {
                // Rests gently near bottom-left edge when walking or exploring
                vertOffset -= 0.03f
            }
        }

        if (p > 0.005f || walkFactor > 0.15f || !engine.hasFlashlight) {
            val lx = camPos.x + fwdX * reachForward + rightX * sideOffset
            val ly = camPos.y + fwdY * reachForward + vertOffset
            val lz = camPos.z + fwdZ * reachForward + rightZ * sideOffset

            // Sculpted left palm + reaching fingers
            part(MeshShape.SPHERE, lx, ly, lz, 0.068f, 0.056f, 0.084f, yawDeg, pitchDeg, rollDeg + wristTwist, TextureId.LILY_SKIN, 0.98f, 0.94f, 0.90f, emissive = 0.05f, rim = 0.24f)
            part(MeshShape.CYLINDER, lx + fwdX * 0.055f, ly + fwdY * 0.055f, lz + fwdZ * 0.055f, 0.042f, 0.075f, 0.025f, yawDeg, pitchDeg + 88f, rollDeg + wristTwist, TextureId.LILY_SKIN, 0.96f, 0.91f, 0.87f, emissive = 0.04f, rim = 0.22f)
            // Left forearm + white cotton nightgown cuff
            part(MeshShape.CYLINDER, lx - fwdX * 0.11f - rightX * 0.03f, ly - 0.055f, lz - fwdZ * 0.11f - rightZ * 0.03f, 0.068f, 0.21f, 0.068f, yawDeg, pitchDeg + 74f, rollDeg + wristTwist * 0.4f, TextureId.PORCELAIN, 0.84f, 0.82f, 0.80f, emissive = 0.04f, rim = 0.20f)
        }

        // 3. LILY'S LOWER BODY & SHOES (visible when looking downward!)
        if (pitch < -0.45f) {
            val bodyYawDeg = Math.toDegrees(yaw.toDouble()).toFloat()
            val bRightX = -cos(yaw)
            val bRightZ = sin(yaw)
            val bFwdX = sin(yaw)
            val bFwdZ = cos(yaw)
            val stride = sin(bobPhase) * 0.09f * walkFactor
            val lp = engine.lilyPos

            // Vintage light nightgown hem
            part(MeshShape.CONE, lp.x - bFwdX * 0.05f, lp.y + 0.48f, lp.z - bFwdZ * 0.05f, 0.42f, 0.68f, 0.36f, bodyYawDeg, 0f, 0f, TextureId.PORCELAIN, 0.82f, 0.80f, 0.78f, rim = 0.18f)
            // Left & right walking Victorian shoes
            part(MeshShape.SPHERE, lp.x - bRightX * 0.11f + bFwdX * (0.06f + stride), lp.y + 0.05f, lp.z - bRightZ * 0.11f + bFwdZ * (0.06f + stride), 0.11f, 0.08f, 0.21f, bodyYawDeg, 0f, 0f, TextureId.WATCHER_SHADOW, 0.85f, 0.78f, 0.76f, rim = 0.15f)
            part(MeshShape.SPHERE, lp.x + bRightX * 0.11f + bFwdX * (0.06f - stride), lp.y + 0.05f, lp.z + bRightZ * 0.11f + bFwdZ * (0.06f - stride), 0.11f, 0.08f, 0.21f, bodyYawDeg, 0f, 0f, TextureId.WATCHER_SHADOW, 0.85f, 0.78f, 0.76f, rim = 0.15f)
        }
    }
}

