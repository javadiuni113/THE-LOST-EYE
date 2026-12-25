package com.example.game.world

import com.example.game.model.AABB
import com.example.game.model.NoiseEvent
import com.example.game.model.Vec3
import com.example.game.model.WatcherState
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 6-state Finite State Machine for THE WATCHER:
 * Patrol -> Suspicious -> Investigate -> Chase -> Search -> Return.
 * Enforces fair line-of-sight wall occlusion and bounded search timers.
 */
class WatcherAI(
    private val waypoints: List<Vec3>
) {
    var isActive: Boolean = false
    var state: WatcherState = WatcherState.PATROL
        private set

    var position: Vec3 = waypoints.firstOrNull() ?: Vec3(0f, 0f, 14.8f)
        private set
    var yaw: Float = Math.PI.toFloat() // Facing -Z (down the hallway toward bedroom)
        private set
    var gaitPhase: Float = 0f
        private set

    private var currentWaypointIndex: Int = 0
    private var targetPos: Vec3 = position
    private var stateTimer: Float = 0f
    private var stepAudioAccumulator: Float = 0f

    var didStepThisFrame: Boolean = false
        private set

    fun reset(active: Boolean = false) {
        isActive = active
        state = WatcherState.PATROL
        currentWaypointIndex = 0
        position = waypoints.firstOrNull() ?: Vec3(0f, 0f, 14.8f)
        targetPos = waypoints.getOrElse(1) { position }
        yaw = Math.PI.toFloat()
        stateTimer = 0f
        gaitPhase = 0f
        stepAudioAccumulator = 0f
        didStepThisFrame = false
    }

    fun onNoiseHeard(event: NoiseEvent) {
        if (!isActive) return
        val dist = position.distanceToXZ(event.position)
        if (dist <= event.radius && event.position.z >= HALLWAY_MIN_Z) {
            if (state == WatcherState.PATROL || state == WatcherState.RETURN) {
                state = WatcherState.SUSPICIOUS
                targetPos = clampToHallway(event.position)
                stateTimer = 1.4f
            } else if (state == WatcherState.SUSPICIOUS || state == WatcherState.INVESTIGATE || state == WatcherState.SEARCH) {
                state = WatcherState.INVESTIGATE
                targetPos = clampToHallway(event.position)
                stateTimer = 5.5f
            }
        }
    }

    data class UpdateResult(
        val caughtPlayer: Boolean,
        val dangerLevel: Float,
        val distanceToPlayer: Float
    )

    fun update(
        dt: Float,
        playerPos: Vec3,
        playerIsHiding: Boolean,
        playerFlashlightOn: Boolean,
        playerIsMabel: Boolean,
        solidColliders: List<AABB>
    ): UpdateResult {
        didStepThisFrame = false
        if (!isActive) {
            return UpdateResult(caughtPlayer = false, dangerLevel = 0f, distanceToPlayer = 99f)
        }

        val distToPlayer = position.distanceToXZ(playerPos)
        val canSeePlayer = !playerIsHiding &&
            !playerIsMabel &&
            playerPos.z >= HALLWAY_MIN_Z &&
            hasLineOfSight(playerPos, playerFlashlightOn, solidColliders)

        if (canSeePlayer) {
            state = WatcherState.CHASE
            targetPos = clampToHallway(playerPos)
            stateTimer = 4.0f
        }

        when (state) {
            WatcherState.PATROL -> {
                val wp = waypoints[currentWaypointIndex]
                if (moveToward(wp, PATROL_SPEED, dt)) {
                    currentWaypointIndex = (currentWaypointIndex + 1) % waypoints.size
                }
            }

            WatcherState.SUSPICIOUS -> {
                faceTarget(targetPos, dt * 3.5f)
                stateTimer -= dt
                if (stateTimer <= 0f) {
                    state = WatcherState.INVESTIGATE
                    stateTimer = 5.0f
                }
            }

            WatcherState.INVESTIGATE -> {
                val reached = moveToward(targetPos, INVESTIGATE_SPEED, dt)
                stateTimer -= dt
                if (reached || stateTimer <= 0f) {
                    state = WatcherState.SEARCH
                    stateTimer = 4.2f
                }
            }

            WatcherState.CHASE -> {
                if (canSeePlayer) {
                    targetPos = clampToHallway(playerPos)
                    stateTimer = 2.8f
                } else {
                    stateTimer -= dt
                }
                val reachedLastKnown = moveToward(targetPos, CHASE_SPEED, dt)
                if (!canSeePlayer && (reachedLastKnown || stateTimer <= 0f)) {
                    state = WatcherState.SEARCH
                    stateTimer = 4.5f
                }
            }

            WatcherState.SEARCH -> {
                // Eerie head-sweep scanning the hallway before giving up fairly
                yaw += sin(stateTimer * 2.3f) * dt * 1.1f
                stateTimer -= dt
                if (stateTimer <= 0f) {
                    state = WatcherState.RETURN
                    targetPos = waypoints[currentWaypointIndex]
                }
            }

            WatcherState.RETURN -> {
                val wp = waypoints[currentWaypointIndex]
                if (moveToward(wp, PATROL_SPEED, dt)) {
                    state = WatcherState.PATROL
                }
            }
        }

        val caught = !playerIsHiding && !playerIsMabel &&
            playerPos.z >= HALLWAY_MIN_Z &&
            distToPlayer < CATCH_RADIUS &&
            state == WatcherState.CHASE

        val proximityDanger = (1f - (distToPlayer / 11.5f)).coerceIn(0f, 1f)
        val stateBoost = when (state) {
            WatcherState.CHASE -> 0.35f
            WatcherState.SEARCH, WatcherState.INVESTIGATE -> 0.15f
            else -> 0f
        }
        val danger = (proximityDanger + stateBoost).coerceIn(0f, 1f)
        return UpdateResult(caughtPlayer = caught, dangerLevel = danger, distanceToPlayer = distToPlayer)
    }

    private fun hasLineOfSight(
        playerPos: Vec3,
        flashlightOn: Boolean,
        colliders: List<AABB>
    ): Boolean {
        val dist = position.distanceToXZ(playerPos)
        val maxSight = if (flashlightOn) 9.8f else 6.2f
        if (dist > maxSight) return false

        // Vision cone check (115 deg FOV) unless very close
        if (dist > 2.2f) {
            val dx = playerPos.x - position.x
            val dz = playerPos.z - position.z
            val inv = 1f / maxOf(dist, 0.001f)
            val fwdX = sin(yaw)
            val fwdZ = cos(yaw)
            val dot = (dx * inv) * fwdX + (dz * inv) * fwdZ
            if (dot < 0.35f) return false
        }

        // Fair wall occlusion check: never sees through solid walls or closed doors
        for (box in colliders) {
            if (box.maxY < 1.1f) continue // Low furniture doesn't fully block tall Watcher
            if (box.intersectsSegmentXZ(position.x, position.z, playerPos.x, playerPos.z)) {
                return false
            }
        }
        return true
    }

    private fun moveToward(dest: Vec3, speed: Float, dt: Float): Boolean {
        val dx = dest.x - position.x
        val dz = dest.z - position.z
        val dist = sqrt(dx * dx + dz * dz)
        if (dist < 0.25f) return true

        faceTarget(dest, dt * 6f)
        val step = minOf(speed * dt, dist)
        position = Vec3(
            x = (position.x + (dx / dist) * step).coerceIn(-1.1f, 1.1f),
            y = 0f,
            z = (position.z + (dz / dist) * step).coerceIn(HALLWAY_MIN_Z + 0.5f, 15.6f)
        )
        gaitPhase += dt * speed * 3.1f
        stepAudioAccumulator += dt * speed
        if (stepAudioAccumulator >= 1.15f) {
            stepAudioAccumulator = 0f
            didStepThisFrame = true
        }
        return false
    }

    private fun faceTarget(dest: Vec3, rate: Float) {
        val desiredYaw = atan2(dest.x - position.x, dest.z - position.z)
        var diff = desiredYaw - yaw
        while (diff > Math.PI) diff -= (2.0 * Math.PI).toFloat()
        while (diff < -Math.PI) diff += (2.0 * Math.PI).toFloat()
        yaw += diff * rate.coerceIn(0f, 1f)
    }

    private fun clampToHallway(pos: Vec3): Vec3 = Vec3(
        x = pos.x.coerceIn(-1.1f, 1.1f),
        y = 0f,
        z = pos.z.coerceIn(HALLWAY_MIN_Z + 0.6f, 15.6f)
    )

    companion object {
        const val HALLWAY_MIN_Z = 2.4f
        const val PATROL_SPEED = 1.25f
        const val INVESTIGATE_SPEED = 1.65f
        const val CHASE_SPEED = 2.55f
        const val CATCH_RADIUS = 1.05f
    }
}
