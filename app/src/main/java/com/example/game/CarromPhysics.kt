package com.example.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class PhysicsStepResult(
    val pucks: List<Puck>,
    val striker: Puck,
    val newlyPocketed: List<Pair<Puck, Vec2>>,
    val maxCollisionIntensity: Float,
    val wallHitIntensity: Float,
    val isMoving: Boolean
)

data class AimPreview(
    val hitPoint: Vec2,
    val targetPuckCenter: Vec2?,
    val targetDirection: Vec2?,
    val hitPuckType: PuckType?
)

object CarromPhysics {
    private const val SUBSTEPS = 6
    private const val RESTITUTION_PUCK = 0.89f
    private const val RESTITUTION_WALL = 0.78f
    private const val LINEAR_DAMPING = 2.05f
    private const val COULOMB_DRAG = 0.17f
    private const val STOP_SPEED = 0.014f

    fun createInitialRack(): List<Puck> {
        val list = mutableListOf<Puck>()
        var nextId = 1
        val cx = 0.5f
        val cy = 0.5f
        val r = CarromBoardConfig.PUCK_RADIUS
        val spacing = r * 2.03f

        list.add(
            Puck(
                id = nextId++,
                type = PuckType.QUEEN,
                x = cx,
                y = cy,
                radius = r,
                mass = CarromBoardConfig.PUCK_MASS
            )
        )

        for (i in 0 until 6) {
            val angle = (i * 60.0 - 90.0) * PI / 180.0
            val type = if (i % 2 == 0) PuckType.WHITE else PuckType.BLACK
            list.add(
                Puck(
                    id = nextId++,
                    type = type,
                    x = cx + (spacing * cos(angle)).toFloat(),
                    y = cy + (spacing * sin(angle)).toFloat(),
                    radius = r,
                    mass = CarromBoardConfig.PUCK_MASS
                )
            )
        }

        for (i in 0 until 12) {
            val angle = (i * 30.0 - 90.0) * PI / 180.0
            val dist = if (i % 2 == 0) spacing * 2.0f else spacing * 1.73205f
            val type = if (i % 2 == 0) PuckType.WHITE else PuckType.BLACK
            list.add(
                Puck(
                    id = nextId++,
                    type = type,
                    x = cx + (dist * cos(angle)).toFloat(),
                    y = cy + (dist * sin(angle)).toFloat(),
                    radius = r,
                    mass = CarromBoardConfig.PUCK_MASS
                )
            )
        }
        return list
    }

    /**
     * Creates a skill-based Lucky Shot layout with 1 Queen target puck and 2 obstacle pucks.
     */
    fun createLuckyShotSetup(variant: Int): Pair<List<Puck>, Vec2> {
        val r = CarromBoardConfig.PUCK_RADIUS
        return when (variant % 3) {
            0 -> {
                val targetCenter = Vec2(0.5f, 0.28f)
                val pucks = listOf(
                    Puck(id = 999, type = PuckType.QUEEN, x = 0.5f, y = 0.55f, radius = r, mass = CarromBoardConfig.PUCK_MASS),
                    Puck(id = 991, type = PuckType.BLACK, x = 0.38f, y = 0.42f, radius = r, mass = CarromBoardConfig.PUCK_MASS),
                    Puck(id = 992, type = PuckType.BLACK, x = 0.62f, y = 0.42f, radius = r, mass = CarromBoardConfig.PUCK_MASS)
                )
                pucks to targetCenter
            }
            1 -> {
                val targetCenter = Vec2(0.70f, 0.30f)
                val pucks = listOf(
                    Puck(id = 999, type = PuckType.QUEEN, x = 0.44f, y = 0.56f, radius = r, mass = CarromBoardConfig.PUCK_MASS),
                    Puck(id = 991, type = PuckType.BLACK, x = 0.57f, y = 0.46f, radius = r, mass = CarromBoardConfig.PUCK_MASS),
                    Puck(id = 992, type = PuckType.WHITE, x = 0.35f, y = 0.38f, radius = r, mass = CarromBoardConfig.PUCK_MASS)
                )
                pucks to targetCenter
            }
            else -> {
                val targetCenter = Vec2(0.30f, 0.30f)
                val pucks = listOf(
                    Puck(id = 999, type = PuckType.QUEEN, x = 0.56f, y = 0.54f, radius = r, mass = CarromBoardConfig.PUCK_MASS),
                    Puck(id = 991, type = PuckType.BLACK, x = 0.44f, y = 0.46f, radius = r, mass = CarromBoardConfig.PUCK_MASS),
                    Puck(id = 992, type = PuckType.WHITE, x = 0.66f, y = 0.36f, radius = r, mass = CarromBoardConfig.PUCK_MASS)
                )
                pucks to targetCenter
            }
        }
    }

    fun findFreeStrikerX(
        desiredX: Float,
        turn: PlayerTurn,
        pucks: List<Puck>
    ): Pair<Float, Boolean> {
        val y = CarromBoardConfig.baselineYFor(turn)
        val clamped = desiredX.coerceIn(
            CarromBoardConfig.BASELINE_MIN_X,
            CarromBoardConfig.BASELINE_MAX_X
        )
        if (isPositionClear(clamped, y, CarromBoardConfig.STRIKER_RADIUS, pucks)) {
            return clamped to true
        }
        val step = 0.012f
        for (i in 1..60) {
            val right = clamped + i * step
            if (right <= CarromBoardConfig.BASELINE_MAX_X &&
                isPositionClear(right, y, CarromBoardConfig.STRIKER_RADIUS, pucks)
            ) {
                return right to true
            }
            val left = clamped - i * step
            if (left >= CarromBoardConfig.BASELINE_MIN_X &&
                isPositionClear(left, y, CarromBoardConfig.STRIKER_RADIUS, pucks)
            ) {
                return left to true
            }
        }
        return clamped to false
    }

    fun isPositionClear(x: Float, y: Float, radius: Float, pucks: List<Puck>): Boolean {
        for (p in pucks) {
            if (p.isPocketed) continue
            val dx = x - p.x
            val dy = y - p.y
            val minDist = radius + p.radius + 0.002f
            if (dx * dx + dy * dy < minDist * minDist) {
                return false
            }
        }
        return true
    }

    fun findNearestFreeCenterSpot(pucks: List<Puck>): Vec2 {
        val candidates = mutableListOf(Vec2(0.5f, 0.5f))
        val step = CarromBoardConfig.PUCK_RADIUS * 2.15f
        for (ring in 1..6) {
            val count = ring * 6
            for (i in 0 until count) {
                val angle = (2.0 * PI * i) / count
                candidates.add(
                    Vec2(
                        0.5f + (ring * step * cos(angle)).toFloat(),
                        0.5f + (ring * step * sin(angle)).toFloat()
                    )
                )
            }
        }
        for (c in candidates) {
            if (isPositionClear(c.x, c.y, CarromBoardConfig.PUCK_RADIUS, pucks)) {
                return c
            }
        }
        return Vec2(0.5f, 0.5f)
    }

    fun step(
        pucksInput: List<Puck>,
        strikerInput: Puck,
        dtSeconds: Float
    ): PhysicsStepResult {
        val dt = dtSeconds.coerceIn(0.001f, 0.032f)
        val subDt = dt / SUBSTEPS

        val bodies = ArrayList<MutableBody>(pucksInput.size + 1)
        for (p in pucksInput) {
            if (!p.isPocketed) {
                bodies.add(MutableBody.fromPuck(p, isStriker = false))
            }
        }
        val strikerBody = if (!strikerInput.isPocketed) {
            MutableBody.fromPuck(strikerInput, isStriker = true).also { bodies.add(it) }
        } else null

        val pocketedMap = mutableMapOf<Int, Pair<Puck, Vec2>>()
        var maxCollision = 0f
        var maxWallHit = 0f

        repeat(SUBSTEPS) {
            val dampingFactor = exp(-LINEAR_DAMPING * subDt)
            for (b in bodies) {
                if (b.pocketed) continue
                b.x += b.vx * subDt
                b.y += b.vy * subDt

                val speed = sqrt(b.vx * b.vx + b.vy * b.vy)
                if (speed > STOP_SPEED) {
                    val newSpeed = max(0f, speed * dampingFactor - COULOMB_DRAG * subDt)
                    val ratio = newSpeed / speed
                    b.vx *= ratio
                    b.vy *= ratio
                } else {
                    b.vx = 0f
                    b.vy = 0f
                }

                for (pocket in CarromBoardConfig.POCKETS) {
                    val dx = b.x - pocket.x
                    val dy = b.y - pocket.y
                    val captureRadius = CarromBoardConfig.POCKET_RADIUS * 0.88f
                    if (dx * dx + dy * dy <= captureRadius * captureRadius) {
                        b.pocketed = true
                        b.vx = 0f
                        b.vy = 0f
                        pocketedMap[b.id] = b.toPuck() to pocket
                        break
                    }
                }

                if (b.pocketed) continue

                val r = b.radius
                if (b.x < r) {
                    b.x = r
                    if (b.vx < 0f) {
                        maxWallHit = max(maxWallHit, -b.vx)
                        b.vx = -b.vx * RESTITUTION_WALL
                    }
                } else if (b.x > 1f - r) {
                    b.x = 1f - r
                    if (b.vx > 0f) {
                        maxWallHit = max(maxWallHit, b.vx)
                        b.vx = -b.vx * RESTITUTION_WALL
                    }
                }

                if (b.y < r) {
                    b.y = r
                    if (b.vy < 0f) {
                        maxWallHit = max(maxWallHit, -b.vy)
                        b.vy = -b.vy * RESTITUTION_WALL
                    }
                } else if (b.y > 1f - r) {
                    b.y = 1f - r
                    if (b.vy > 0f) {
                        maxWallHit = max(maxWallHit, b.vy)
                        b.vy = -b.vy * RESTITUTION_WALL
                    }
                }
            }

            val n = bodies.size
            for (i in 0 until n) {
                val a = bodies[i]
                if (a.pocketed) continue
                for (j in i + 1 until n) {
                    val b = bodies[j]
                    if (b.pocketed) continue

                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val minDist = a.radius + b.radius
                    val distSq = dx * dx + dy * dy
                    if (distSq < minDist * minDist) {
                        val dist = sqrt(distSq)
                        val nx: Float
                        val ny: Float
                        if (dist > 1e-6f) {
                            nx = dx / dist
                            ny = dy / dist
                        } else {
                            nx = 1f
                            ny = 0f
                        }

                        val overlap = minDist - dist
                        val invMassA = 1f / a.mass
                        val invMassB = 1f / b.mass
                        val invMassSum = invMassA + invMassB
                        val correction = max(overlap - 0.0001f, 0f) / invMassSum * 0.85f
                        a.x -= nx * correction * invMassA
                        a.y -= ny * correction * invMassA
                        b.x += nx * correction * invMassB
                        b.y += ny * correction * invMassB

                        val rvx = b.vx - a.vx
                        val rvy = b.vy - a.vy
                        val velAlongNormal = rvx * nx + rvy * ny
                        if (velAlongNormal < 0f) {
                            val jImpulse = -(1f + RESTITUTION_PUCK) * velAlongNormal / invMassSum
                            val impulseX = jImpulse * nx
                            val impulseY = jImpulse * ny
                            a.vx -= impulseX * invMassA
                            a.vy -= impulseY * invMassA
                            b.vx += impulseX * invMassB
                            b.vy += impulseY * invMassB

                            maxCollision = max(maxCollision, -velAlongNormal)
                        }
                    }
                }
            }
        }

        val updatedActiveById = bodies.filter { !it.isStriker }.associateBy { it.id }
        val finalPucks = pucksInput.map { orig ->
            updatedActiveById[orig.id]?.toPuck() ?: orig
        }
        val finalStriker = strikerBody?.toPuck() ?: strikerInput

        var anyMoving = false
        for (b in bodies) {
            if (!b.pocketed && (b.vx * b.vx + b.vy * b.vy > STOP_SPEED * STOP_SPEED)) {
                anyMoving = true
                break
            }
        }

        return PhysicsStepResult(
            pucks = finalPucks,
            striker = finalStriker,
            newlyPocketed = pocketedMap.values.toList(),
            maxCollisionIntensity = min(1f, maxCollision / 2.0f),
            wallHitIntensity = min(1f, maxWallHit / 2.0f),
            isMoving = anyMoving
        )
    }

    fun computeAimPreview(
        strikerPos: Vec2,
        direction: Vec2,
        pucks: List<Puck>,
        maxRayLength: Float = 1.4f
    ): AimPreview {
        val dir = direction.normalized()
        if (dir.lengthSq() < 0.5f) {
            return AimPreview(strikerPos, null, null, null)
        }

        val sr = CarromBoardConfig.STRIKER_RADIUS
        var bestT = maxRayLength
        var hitPuck: Puck? = null

        if (dir.x > 1e-5f) bestT = min(bestT, (1f - sr - strikerPos.x) / dir.x)
        if (dir.x < -1e-5f) bestT = min(bestT, (sr - strikerPos.x) / dir.x)
        if (dir.y > 1e-5f) bestT = min(bestT, (1f - sr - strikerPos.y) / dir.y)
        if (dir.y < -1e-5f) bestT = min(bestT, (sr - strikerPos.y) / dir.y)

        for (p in pucks) {
            if (p.isPocketed) continue
            val ocX = strikerPos.x - p.x
            val ocY = strikerPos.y - p.y
            val combinedR = sr + p.radius
            val b = ocX * dir.x + ocY * dir.y
            val c = (ocX * ocX + ocY * ocY) - combinedR * combinedR
            val disc = b * b - c
            if (disc >= 0f) {
                val t = -b - sqrt(disc)
                if (t > 0.001f && t < bestT) {
                    bestT = t
                    hitPuck = p
                }
            }
        }

        val hitPoint = Vec2(strikerPos.x + dir.x * bestT, strikerPos.y + dir.y * bestT)
        val targetDir = hitPuck?.let {
            Vec2(it.x - hitPoint.x, it.y - hitPoint.y).normalized()
        }
        return AimPreview(
            hitPoint = hitPoint,
            targetPuckCenter = hitPuck?.let { Vec2(it.x, it.y) },
            targetDirection = targetDir,
            hitPuckType = hitPuck?.type
        )
    }

    private class MutableBody(
        val id: Int,
        val type: PuckType,
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        val radius: Float,
        val mass: Float,
        var pocketed: Boolean,
        val isStriker: Boolean
    ) {
        fun toPuck() = Puck(
            id = id,
            type = type,
            x = x,
            y = y,
            vx = vx,
            vy = vy,
            radius = radius,
            mass = mass,
            isPocketed = pocketed
        )

        companion object {
            fun fromPuck(p: Puck, isStriker: Boolean) = MutableBody(
                id = p.id,
                type = p.type,
                x = p.x,
                y = p.y,
                vx = p.vx,
                vy = p.vy,
                radius = p.radius,
                mass = p.mass,
                pocketed = p.isPocketed,
                isStriker = isStriker
            )
        }
    }
}
