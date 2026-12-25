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
 * Supports multiple interconnected manor zones (Grand Hallway, Damp Basement, Grand Exit Foyer)
 * with fair line-of-sight wall/pillar occlusion and bounded search timers.
 */
class WatcherAI(
    initialZone: WatcherZone
) {
    constructor(waypoints: List<Vec3>) : this(
        WatcherZone(
            id = "hallway",
            waypoints = waypoints,
            minX = -1.6f,
            maxX = 1.6f,
            minZ = HALLWAY_MIN_Z,
            maxZ = 20.2f
        )
    )

    var activeZone: WatcherZone = initialZone
        private set

    var isActive: Boolean = false
    var state: WatcherState = WatcherState.PATROL
        private set

    var position: Vec3 = initialZone.waypoints.firstOrNull() ?: Vec3(0f, 0f, 18.5f)
        private set
    var yaw: Float = Math.PI.toFloat() // Facing -Z initially
        private set
    var gaitPhase: Float = 0f
        private set

    private var currentWaypointIndex: Int = 0
    private var targetPos: Vec3 = position
    private var stateTimer: Float = 0f
    private var stepAudioAccumulator: Float = 0f

    var didStepThisFrame: Boolean = false
        private set

    fun configureZone(zone: WatcherZone, active: Boolean) {
        activeZone = zone
        reset(active)
    }

    fun reset(active: Boolean = false) {
        isActive = active
        state = WatcherState.PATROL
        currentWaypointIndex = 0
        position = activeZone.waypoints.firstOrNull() ?: Vec3(0f, 0f, activeZone.maxZ - 1f)
        targetPos = activeZone.waypoints.getOrElse(1) { position }
        yaw = Math.PI.toFloat()
        stateTimer = 0f
        gaitPhase = 0f
        stepAudioAccumulator = 0f
        didStepThisFrame = false
    }

    fun onNoiseHeard(event: NoiseEvent) {
        if (!isActive) return
        val dist = position.distanceToXZ(event.position)
        val inZoneZ = event.position.z in activeZone.minZ..activeZone.maxZ
        if (dist <= event.radius && inZoneZ) {
            if (state == WatcherState.PATROL || state == WatcherState.RETURN) {
                state = WatcherState.SUSPICIOUS
                targetPos = clampToZone(event.position)
                stateTimer = 1.4f
            } else if (state == WatcherState.SUSPICIOUS || state == WatcherState.INVESTIGATE || state == WatcherState.SEARCH) {
                state = WatcherState.INVESTIGATE
                targetPos = clampToZone(event.position)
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

        val playerInZone = playerPos.z in (activeZone.minZ - 0.3f)..(activeZone.maxZ + 0.3f)
        val distToPlayer = position.distanceToXZ(playerPos)
        val canSeePlayer = !playerIsHiding &&
            !playerIsMabel &&
            playerInZone &&
            hasLineOfSight(playerPos, playerFlashlightOn, solidColliders)

        if (canSeePlayer) {
            state = WatcherState.CHASE
            targetPos = clampToZone(playerPos)
            stateTimer = 4.0f
        }

        val waypoints = activeZone.waypoints
        when (state) {
            WatcherState.PATROL -> {
                val wp = waypoints[currentWaypointIndex % waypoints.size]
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
                    targetPos = clampToZone(playerPos)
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
                yaw += sin(stateTimer * 2.3f) * dt * 1.1f
                stateTimer -= dt
                if (stateTimer <= 0f) {
                    state = WatcherState.RETURN
                    targetPos = waypoints[currentWaypointIndex % waypoints.size]
                }
            }

            WatcherState.RETURN -> {
                val wp = waypoints[currentWaypointIndex % waypoints.size]
                if (moveToward(wp, PATROL_SPEED, dt)) {
                    state = WatcherState.PATROL
                }
            }
        }

        val caught = !playerIsHiding && !playerIsMabel &&
            playerInZone &&
            distToPlayer < CATCH_RADIUS &&
            state == WatcherState.CHASE

        val proximityDanger = if (playerInZone) {
            (1f - (distToPlayer / 13.0f)).coerceIn(0f, 1f)
        } else 0f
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
        val maxSight = if (flashlightOn) 10.5f else 6.4f
        if (dist > maxSight) return false

        if (dist > 2.2f) {
            val dx = playerPos.x - position.x
            val dz = playerPos.z - position.z
            val inv = 1f / maxOf(dist, 0.001f)
            val fwdX = sin(yaw)
            val fwdZ = cos(yaw)
            val dot = (dx * inv) * fwdX + (dz * inv) * fwdZ
            if (dot < 0.35f) return false
        }

        // Fair wall & pillar occlusion check
        for (box in colliders) {
            if (box.maxY < 1.1f) continue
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
        if (dist < 0.28f) return true

        faceTarget(dest, dt * 6f)
        val step = minOf(speed * dt, dist)
        position = Vec3(
            x = (position.x + (dx / dist) * step).coerceIn(activeZone.minX, activeZone.maxX),
            y = 0f,
            z = (position.z + (dz / dist) * step).coerceIn(activeZone.minZ, activeZone.maxZ)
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

    private fun clampToZone(pos: Vec3): Vec3 = Vec3(
        x = pos.x.coerceIn(activeZone.minX, activeZone.maxX),
        y = 0f,
        z = pos.z.coerceIn(activeZone.minZ, activeZone.maxZ)
    )

    companion object {
        const val HALLWAY_MIN_Z = 3.5f
        const val PATROL_SPEED = 1.28f
        const val INVESTIGATE_SPEED = 1.68f
        const val CHASE_SPEED = 2.55f
        const val CATCH_RADIUS = 1.05f
    }
}
