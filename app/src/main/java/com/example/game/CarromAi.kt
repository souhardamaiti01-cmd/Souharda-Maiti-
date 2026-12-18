package com.example.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

data class AiShotPlan(
    val strikerX: Float,
    val velocity: Vec2
)

object CarromAi {

    fun chooseShot(state: CarromGameState): AiShotPlan {
        val pucks = state.pucks.filter { !it.isPocketed }
        val baseY = CarromBoardConfig.P2_BASELINE_Y

        // Break shot on turn 1/2 if rack is tight
        val candidateTargets = when (state.mode) {
            GameMode.FREESTYLE -> pucks.sortedByDescending { if (it.type == PuckType.QUEEN) 5 else 1 }
            GameMode.DISC_POOL -> pucks.filter { it.type == PuckType.BLACK }
            GameMode.CLASSIC_CARROM -> {
                val blacks = pucks.filter { it.type == PuckType.BLACK }
                val queen = pucks.firstOrNull { it.type == PuckType.QUEEN }
                if (state.queenState == QueenState.PENDING_COVER_P2) {
                    blacks
                } else if (queen != null && blacks.size <= 6) {
                    listOf(queen) + blacks
                } else {
                    blacks
                }
            }
            GameMode.LUCKY_SHOT -> emptyList()
        }

        var bestScore = Float.NEGATIVE_INFINITY
        var bestStrikerX = 0.5f
        var bestDir = Vec2(0f, 1f)
        var bestPower = 0.72f

        val xSteps = 13
        for (target in candidateTargets) {
            for (pocket in CarromBoardConfig.POCKETS) {
                val toPocket = Vec2(pocket.x - target.x, pocket.y - target.y)
                val distToPocket = toPocket.length()
                if (distToPocket < 0.01f) continue
                val pocketDir = toPocket / distToPocket

                // Ghost ball position behind target puck
                val ghostDist = CarromBoardConfig.STRIKER_RADIUS + target.radius
                val ghostPos = Vec2(
                    target.x - pocketDir.x * ghostDist,
                    target.y - pocketDir.y * ghostDist
                )

                // Check if target -> pocket lane is relatively clear
                if (!isLaneClear(Vec2(target.x, target.y), pocket, target.radius * 1.6f, pucks, ignoreId = target.id)) {
                    continue
                }

                for (sIdx in 0 until xSteps) {
                    val sx = CarromBoardConfig.BASELINE_MIN_X +
                        (CarromBoardConfig.BASELINE_MAX_X - CarromBoardConfig.BASELINE_MIN_X) *
                        (sIdx.toFloat() / (xSteps - 1))

                    if (!CarromPhysics.isPositionClear(sx, baseY, CarromBoardConfig.STRIKER_RADIUS, pucks)) {
                        continue
                    }

                    val strikerPos = Vec2(sx, baseY)
                    val toGhost = ghostPos - strikerPos
                    val distToGhost = toGhost.length()
                    if (distToGhost < 0.04f) continue
                    val shotDir = toGhost / distToGhost

                    // Cut angle alignment (1.0 = straight shot, 0.0 = 90 deg cut)
                    val alignment = shotDir.dot(pocketDir)
                    if (alignment < 0.34f) continue

                    val laneClear = isLaneClear(
                        strikerPos,
                        ghostPos,
                        CarromBoardConfig.STRIKER_RADIUS * 1.35f,
                        pucks,
                        ignoreId = target.id
                    )
                    if (!laneClear) continue

                    val queenBonus = if (target.type == PuckType.QUEEN) 0.35f else 0f
                    val score = alignment * 2.2f - distToPocket * 0.9f - distToGhost * 0.45f + queenBonus
                    if (score > bestScore) {
                        bestScore = score
                        bestStrikerX = sx
                        bestDir = shotDir
                        bestPower = (0.52f + distToPocket * 0.48f + (1f - alignment) * 0.25f)
                            .coerceIn(0.45f, 0.92f)
                    }
                }
            }
        }

        // Fallback: hit a cluster or nearest target puck
        if (bestScore == Float.NEGATIVE_INFINITY) {
            val (safeX, _) = CarromPhysics.findFreeStrikerX(0.5f, PlayerTurn.PLAYER_TWO, pucks)
            bestStrikerX = safeX
            val fallbackTarget = candidateTargets.firstOrNull()
            if (fallbackTarget != null) {
                bestDir = Vec2(fallbackTarget.x - safeX, fallbackTarget.y - baseY).normalized()
                bestPower = 0.78f
            } else {
                bestDir = Vec2(0f, 1f)
                bestPower = 0.75f
            }
        }

        // Apply difficulty-based aim inaccuracy
        val maxErrorRad = when (state.difficulty) {
            BotDifficulty.CASUAL -> 0.095f
            BotDifficulty.CLUB_PRO -> 0.038f
            BotDifficulty.MASTER -> 0.012f
        }
        val angleJitter = (Random.nextFloat() * 2f - 1f) * maxErrorRad
        val rotatedDir = rotateVec(bestDir, angleJitter)
        val speed = bestPower * CarromBoardConfig.BASE_SHOT_SPEED

        return AiShotPlan(
            strikerX = bestStrikerX,
            velocity = rotatedDir * speed
        )
    }

    private fun isLaneClear(
        from: Vec2,
        to: Vec2,
        clearanceRadius: Float,
        pucks: List<Puck>,
        ignoreId: Int
    ): Boolean {
        val seg = to - from
        val segLenSq = seg.lengthSq()
        if (segLenSq < 1e-6f) return true
        for (p in pucks) {
            if (p.id == ignoreId || p.isPocketed) continue
            val ap = Vec2(p.x - from.x, p.y - from.y)
            val t = (ap.dot(seg) / segLenSq).coerceIn(0f, 1f)
            val closest = from + seg * t
            val distSq = Vec2(p.x - closest.x, p.y - closest.y).lengthSq()
            val minDist = clearanceRadius + p.radius * 0.75f
            if (distSq < minDist * minDist) {
                return false
            }
        }
        return true
    }

    private fun rotateVec(v: Vec2, radians: Float): Vec2 {
        val c = cos(radians.toDouble()).toFloat()
        val s = sin(radians.toDouble()).toFloat()
        return Vec2(v.x * c - v.y * s, v.x * s + v.y * c).normalized()
    }
}
