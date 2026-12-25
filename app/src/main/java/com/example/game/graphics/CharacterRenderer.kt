package com.example.game.graphics

import android.opengl.Matrix
import com.example.game.model.Vec3
import com.example.game.world.AntiqueDollProp
import com.example.game.world.GameEngine
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-detail articulated 3D character renderer using smooth Spheres, Cylinders, Cones,
 * and Fresnel rim lighting for realistic silhouettes in atmospheric darkness:
 * - Mabel (sculpted porcelain doll with curly brown hair, lace bell dress, crimson velvet bow & glowing lost eye)
 * - 6 Antique Workshop Dolls in Chapter 5
 * - THE WATCHER (2.85m tall gaunt entity with multi-jointed limbs, tattered cloak, clawed fingers & oval asymmetric head)
 * - Lily's First-Person Forearm, Hand & Tapered Brass Flashlight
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
        val t = engine.elapsedTime
        val headTilt = sin(t * 1.35f) * 6.5f
        val breathe = sin(t * 2.1f) * 0.008f
        val rightX = cos(yawRad)
        val rightZ = -sin(yawRad)
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)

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

        // Porcelain arms & tiny sculpted hands
        part(MeshShape.CYLINDER, p.x - rightX * 0.125f, p.y + 0.34f, p.z - rightZ * 0.125f, 0.052f, 0.22f, 0.052f, deg, 12f, 18f, TextureId.PORCELAIN, 0.95f, 0.90f, 0.86f, rim = 0.28f)
        part(MeshShape.CYLINDER, p.x + rightX * 0.125f, p.y + 0.34f, p.z + rightZ * 0.125f, 0.052f, 0.22f, 0.052f, deg, 12f, -18f, TextureId.PORCELAIN, 0.95f, 0.90f, 0.86f, rim = 0.28f)
        part(MeshShape.SPHERE, p.x - rightX * 0.15f + fwdX * 0.03f, p.y + 0.23f, p.z - rightZ * 0.15f + fwdZ * 0.03f, 0.055f, 0.055f, 0.055f, deg, 0f, 0f, TextureId.PORCELAIN, 0.98f, 0.92f, 0.88f, rim = 0.25f)
        part(MeshShape.SPHERE, p.x + rightX * 0.15f + fwdX * 0.03f, p.y + 0.23f, p.z + rightZ * 0.15f + fwdZ * 0.03f, 0.055f, 0.055f, 0.055f, deg, 0f, 0f, TextureId.PORCELAIN, 0.98f, 0.92f, 0.88f, rim = 0.25f)

        // Delicate porcelain neck + smooth sculpted sphere head with MABEL_FACE texture
        val headY = p.y + 0.54f + breathe
        part(MeshShape.CYLINDER, p.x, p.y + 0.46f, p.z, 0.068f, 0.07f, 0.068f, deg, 0f, 0f, TextureId.PORCELAIN, 0.96f, 0.92f, 0.88f, rim = 0.22f)
        part(MeshShape.SPHERE, p.x, headY, p.z, 0.21f, 0.225f, 0.205f, deg + 180f, 0f, headTilt, TextureId.MABEL_FACE, 1f, 0.98f, 0.95f, emissive = 0.06f, rim = 0.42f)

        // Curly dark brown Victorian hair clusters framing head & back
        part(MeshShape.SPHERE, p.x - fwdX * 0.03f, headY + 0.055f, p.z - fwdZ * 0.03f, 0.225f, 0.145f, 0.21f, deg, 0f, headTilt, TextureId.OAK_FURNITURE, 0.52f, 0.36f, 0.26f, rim = 0.22f)
        part(MeshShape.SPHERE, p.x - rightX * 0.095f - fwdX * 0.02f, headY - 0.01f, p.z - rightZ * 0.095f - fwdZ * 0.02f, 0.105f, 0.155f, 0.11f, deg, 0f, 0f, TextureId.OAK_FURNITURE, 0.48f, 0.33f, 0.24f, rim = 0.22f)
        part(MeshShape.SPHERE, p.x + rightX * 0.095f - fwdX * 0.02f, headY - 0.01f, p.z + rightZ * 0.095f - fwdZ * 0.02f, 0.105f, 0.155f, 0.11f, deg, 0f, 0f, TextureId.OAK_FURNITURE, 0.48f, 0.33f, 0.24f, rim = 0.22f)

        // Sculpted Double-Loop Crimson Velvet Bow atop Mabel's head
        val bowY = headY + 0.125f
        part(MeshShape.SPHERE, p.x, bowY, p.z, 0.06f, 0.055f, 0.06f, deg, 0f, headTilt, TextureId.CRIMSON_FABRIC, 1.12f, 1f, 1f, emissive = 0.14f, rim = 0.35f)
        part(MeshShape.CONE, p.x - rightX * 0.07f, bowY + 0.01f, p.z - rightZ * 0.07f, 0.075f, 0.13f, 0.065f, deg, 0f, -72f + headTilt, TextureId.CRIMSON_FABRIC, 1.1f, 0.95f, 0.95f, emissive = 0.12f, rim = 0.35f)
        part(MeshShape.CONE, p.x + rightX * 0.07f, bowY + 0.01f, p.z + rightZ * 0.07f, 0.075f, 0.13f, 0.065f, deg, 0f, 72f + headTilt, TextureId.CRIMSON_FABRIC, 1.1f, 0.95f, 0.95f, emissive = 0.12f, rim = 0.35f)

        // Subtle lifelike glint on Lily's lost eye embedded in Mabel's face
        val eyePulse = 0.65f + 0.25f * sin(t * 2.8f)
        val eyeX = p.x + fwdX * 0.098f + rightX * 0.042f
        val eyeZ = p.z + fwdZ * 0.098f + rightZ * 0.042f
        part(MeshShape.SPHERE, eyeX, headY + 0.01f, eyeZ, 0.036f, 0.036f, 0.025f, deg, 0f, 0f, TextureId.BRASS_METAL, 1.25f, 0.68f, 0.22f, emissive = eyePulse, rim = 0.4f)
    }

    fun renderWorkshopDolls(dolls: List<AntiqueDollProp>, elapsedTime: Float) {
        for ((idx, d) in dolls.withIndex()) {
            val deg = Math.toDegrees(d.yaw.toDouble()).toFloat()
            val tilt = sin(elapsedTime * 0.7f + idx * 1.3f) * 3.5f
            val p = d.pos
            // Cone dress
            part(MeshShape.CONE, p.x, p.y + 0.21f, p.z, 0.30f, 0.40f, 0.28f, deg, 0f, 0f, TextureId.PORCELAIN, d.dressR, d.dressG, d.dressB, rim = 0.26f)
            // Porcelain sphere head
            part(MeshShape.SPHERE, p.x, p.y + 0.49f, p.z, 0.185f, 0.20f, 0.185f, deg, 0f, tilt, TextureId.PORCELAIN, 0.94f, 0.90f, 0.87f, emissive = 0.04f, rim = 0.35f)
            // Hair cap
            part(MeshShape.SPHERE, p.x, p.y + 0.54f, p.z, 0.20f, 0.12f, 0.19f, deg, 0f, tilt, TextureId.OAK_FURNITURE, 0.42f, 0.30f, 0.22f, rim = 0.18f)
        }
    }

    fun renderWatcherEntity(engine: GameEngine) {
        val ai = engine.watcherAI
        val p = ai.position
        val yawRad = ai.yaw
        val yawDeg = Math.toDegrees(yawRad.toDouble()).toFloat()
        val gait = ai.gaitPhase
        val t = engine.elapsedTime
        val rightX = cos(yawRad)
        val rightZ = -sin(yawRad)
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)

        val lurch = sin(gait) * 0.11f
        val legSwing = sin(gait) * 20f
        val armSwing = sin(gait) * 24f
        val headTwitch = sin(t * 5.7f) * sin(t * 2.3f) * 11f

        // 2.85m Impossibly Tall Gaunt Articulated Legs (Thighs + Knees + Shins)
        val hipSpan = 0.19f
        // Left leg
        part(MeshShape.CYLINDER, p.x - rightX * hipSpan, 0.98f, p.z - rightZ * hipSpan, 0.12f, 0.72f, 0.13f, yawDeg, legSwing, 0f, TextureId.WATCHER_SHADOW, rim = 0.45f)
        part(MeshShape.SPHERE, p.x - rightX * hipSpan, 0.64f, p.z - rightZ * hipSpan, 0.135f, 0.14f, 0.135f, yawDeg, 0f, 0f, TextureId.WATCHER_SHADOW, rim = 0.45f)
        part(MeshShape.CYLINDER, p.x - rightX * hipSpan, 0.32f, p.z - rightZ * hipSpan, 0.10f, 0.66f, 0.11f, yawDeg, -legSwing * 0.6f, 0f, TextureId.WATCHER_SHADOW, rim = 0.45f)
        // Right leg
        part(MeshShape.CYLINDER, p.x + rightX * hipSpan, 0.98f, p.z + rightZ * hipSpan, 0.12f, 0.72f, 0.13f, yawDeg, -legSwing, 0f, TextureId.WATCHER_SHADOW, rim = 0.45f)
        part(MeshShape.SPHERE, p.x + rightX * hipSpan, 0.64f, p.z + rightZ * hipSpan, 0.135f, 0.14f, 0.135f, yawDeg, 0f, 0f, TextureId.WATCHER_SHADOW, rim = 0.45f)
        part(MeshShape.CYLINDER, p.x + rightX * hipSpan, 0.32f, p.z + rightZ * hipSpan, 0.10f, 0.66f, 0.11f, yawDeg, legSwing * 0.6f, 0f, TextureId.WATCHER_SHADOW, rim = 0.45f)

        // Hunched Gaunt Torso & Tattered Gothic Cloak Skirt
        val torsoX = p.x + rightX * lurch
        val torsoZ = p.z + rightZ * lurch
        part(MeshShape.CONE, torsoX, 1.38f, torsoZ, 0.66f, 1.15f, 0.44f, yawDeg, 5f, 0f, TextureId.WATCHER_SHADOW, 0.92f, 0.92f, 0.98f, rim = 0.52f)
        part(MeshShape.CYLINDER, torsoX + fwdX * 0.04f, 1.98f, torsoZ + fwdZ * 0.04f, 0.48f, 0.74f, 0.28f, yawDeg, 9f, 0f, TextureId.WATCHER_SHADOW, rim = 0.55f)
        // Broad Bony Shoulders
        part(MeshShape.SPHERE, torsoX - rightX * 0.28f + fwdX * 0.05f, 2.26f, torsoZ - rightZ * 0.28f + fwdZ * 0.05f, 0.20f, 0.19f, 0.20f, yawDeg, 0f, 0f, TextureId.WATCHER_SHADOW, rim = 0.55f)
        part(MeshShape.SPHERE, torsoX + rightX * 0.28f + fwdX * 0.05f, 2.26f, torsoZ + rightZ * 0.28f + fwdZ * 0.05f, 0.20f, 0.19f, 0.20f, yawDeg, 0f, 0f, TextureId.WATCHER_SHADOW, rim = 0.55f)

        // Unnaturally Elongated Articulated Arms + Clawed Cone Fingers hanging past knees
        val armOffsets = listOf(Pair(-0.34f, armSwing), Pair(0.34f, -armSwing))
        for ((side, swing) in armOffsets) {
            val sx = torsoX + rightX * side + fwdX * 0.06f
            val sz = torsoZ + rightZ * side + fwdZ * 0.06f
            // Upper arm
            part(MeshShape.CYLINDER, sx, 1.84f, sz, 0.095f, 0.76f, 0.095f, yawDeg, swing * 0.7f, 0f, TextureId.WATCHER_SHADOW, rim = 0.50f)
            // Elbow joint
            part(MeshShape.SPHERE, sx, 1.44f, sz, 0.105f, 0.105f, 0.105f, yawDeg, 0f, 0f, TextureId.WATCHER_SHADOW, rim = 0.45f)
            // Long Forearm
            part(MeshShape.CYLINDER, sx + fwdX * 0.06f, 1.06f, sz + fwdZ * 0.06f, 0.075f, 0.74f, 0.075f, yawDeg, 16f + swing, 0f, TextureId.WATCHER_SHADOW, rim = 0.52f)
            // 3 Elongated Clawed Fingers
            for (fIdx in -1..1) {
                part(
                    MeshShape.CONE,
                    sx + fwdX * 0.11f + rightX * (fIdx * 0.032f),
                    0.58f,
                    sz + fwdZ * 0.11f + rightZ * (fIdx * 0.032f),
                    0.028f, 0.26f, 0.028f,
                    yawDeg, 180f, fIdx * 8f,
                    TextureId.PORCELAIN, 0.52f, 0.50f, 0.55f,
                    rim = 0.65f
                )
            }
        }

        // Gaunt Curved Neck + Elongated Asymmetric Pale Oval Head
        val headX = torsoX + fwdX * 0.12f
        val headZ = torsoZ + fwdZ * 0.12f
        part(MeshShape.CYLINDER, headX - fwdX * 0.02f, 2.42f, headZ - fwdZ * 0.02f, 0.12f, 0.24f, 0.12f, yawDeg, 15f, 0f, TextureId.WATCHER_SHADOW, rim = 0.48f)
        part(
            MeshShape.SPHERE,
            headX, 2.66f, headZ,
            0.29f, 0.44f, 0.27f,
            yawDeg + 180f, 8f, 9f + headTwitch,
            TextureId.WATCHER_FACE,
            0.94f, 0.94f, 0.98f,
            emissive = 0.15f,
            rim = 0.72f
        )
    }

    fun renderFirstPersonFlashlight(
        camPos: Vec3,
        yaw: Float,
        pitch: Float,
        headBobPhase: Float,
        walkSpeedFactor: Float,
        flashlightOn: Boolean
    ) {
        val bobY = sin(headBobPhase) * 0.014f * walkSpeedFactor
        val bobX = cos(headBobPhase * 0.5f) * 0.008f * walkSpeedFactor
        val fwdX = sin(yaw) * cos(pitch)
        val fwdY = sin(pitch)
        val fwdZ = cos(yaw) * cos(pitch)
        val rightX = -cos(yaw)
        val rightZ = sin(yaw)

        val fx = camPos.x + fwdX * 0.37f + rightX * (0.20f + bobX)
        val fy = camPos.y + fwdY * 0.37f - 0.17f + bobY
        val fz = camPos.z + fwdZ * 0.37f + rightZ * (0.20f + bobX)

        val yawDeg = Math.toDegrees(yaw.toDouble()).toFloat()
        val pitchDeg = -Math.toDegrees(pitch.toDouble()).toFloat()

        // Tapered Antique Brass Flashlight Barrel (Cylinder rotated forward along Z)
        part(MeshShape.CYLINDER, fx, fy, fz, 0.052f, 0.23f, 0.052f, yawDeg, pitchDeg + 90f, 0f, TextureId.BRASS_METAL, 0.96f, 0.86f, 0.65f, emissive = 0.10f, rim = 0.30f)
        // Flared Flashlight Head Rim + Glowing Lens
        part(MeshShape.CONE, fx + fwdX * 0.12f, fy + fwdY * 0.12f, fz + fwdZ * 0.12f, 0.078f, 0.06f, 0.078f, yawDeg, pitchDeg - 90f, 0f, TextureId.BRASS_METAL, 1.0f, 0.90f, 0.70f, emissive = 0.14f, rim = 0.35f)
        if (flashlightOn) {
            part(MeshShape.SPHERE, fx + fwdX * 0.135f, fy + fwdY * 0.135f, fz + fwdZ * 0.135f, 0.052f, 0.052f, 0.018f, yawDeg, pitchDeg, 0f, TextureId.PORCELAIN, 1.0f, 0.96f, 0.84f, emissive = 1.6f, rim = 0.2f)
        }

        // Lily's Realistic Hand & Nightgown Sleeve gripping the barrel
        part(MeshShape.SPHERE, fx - fwdX * 0.03f, fy - 0.025f, fz - fwdZ * 0.03f, 0.075f, 0.068f, 0.088f, yawDeg, pitchDeg, 0f, TextureId.LILY_SKIN, 0.98f, 0.94f, 0.90f, emissive = 0.04f, rim = 0.22f)
        part(MeshShape.CYLINDER, fx - fwdX * 0.13f + rightX * 0.02f, fy - 0.065f, fz - fwdZ * 0.13f + rightZ * 0.02f, 0.072f, 0.20f, 0.072f, yawDeg, pitchDeg + 78f, 0f, TextureId.PORCELAIN, 0.84f, 0.82f, 0.80f, emissive = 0.04f, rim = 0.20f)
    }
}
