package com.example.ui.game

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import com.example.game.BoardTheme
import com.example.game.CarromBoardConfig
import com.example.game.CarromGameState
import com.example.game.CarromPhysics
import com.example.game.GameMode
import com.example.game.OpponentType
import com.example.game.PlayerTurn
import com.example.game.PuckSkin
import com.example.game.PuckType
import com.example.game.StrikerSkin
import com.example.game.TurnPhase
import com.example.game.Vec2
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.PocketDark
import com.example.ui.theme.QueenPuckBase
import com.example.ui.theme.QueenPuckRing
import com.example.ui.theme.RubyQueen
import com.example.ui.theme.TournamentGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun CarromBoardCanvas(
    gameState: CarromGameState,
    aimGuideEnabled: Boolean,
    onAimUpdate: (Vec2?) -> Unit,
    onReleaseShot: () -> Unit,
    onSlideStriker: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "strikerPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    var boardInnerOrigin by remember { mutableStateOf(Offset.Zero) }
    var boardInnerSize by remember { mutableStateOf(1f) }
    var dragMode by remember { mutableStateOf(DragMode.NONE) }
    var dragAnchorNorm by remember { mutableStateOf(Vec2(0.5f, 0.5f)) }

    val isHumanTurn = gameState.turnPhase == TurnPhase.AIMING &&
        !(gameState.opponentType == OpponentType.VS_AI && gameState.currentTurn == PlayerTurn.PLAYER_TWO)

    val theme = gameState.boardTheme
    val puckSkin = gameState.puckSkin
    val strikerSkin = gameState.strikerSkin

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("carrom_board_canvas")
            .pointerInput(isHumanTurn, gameState.currentTurn, gameState.striker.x, gameState.striker.y, gameState.canPlaceStriker) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        if (!isHumanTurn) {
                            dragMode = DragMode.NONE
                            return@detectDragGestures
                        }
                        val normX = (startOffset.x - boardInnerOrigin.x) / boardInnerSize
                        val normY = (startOffset.y - boardInnerOrigin.y) / boardInnerSize
                        val sPos = Vec2(gameState.striker.x, gameState.striker.y)
                        val distToStriker = Vec2(normX - sPos.x, normY - sPos.y).length()

                        if (distToStriker <= 0.14f) {
                            dragMode = DragMode.AIMING
                            dragAnchorNorm = sPos
                            onAimUpdate(Vec2(0f, 0f))
                        } else if (kotlin.math.abs(normY - CarromBoardConfig.baselineYFor(gameState.currentTurn)) <= 0.10f) {
                            dragMode = DragMode.SLIDING
                            onSlideStriker(normX)
                        } else {
                            dragMode = DragMode.AIMING
                            dragAnchorNorm = Vec2(normX, normY)
                            onAimUpdate(Vec2(0f, 0f))
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        if (!isHumanTurn) return@detectDragGestures
                        val normX = (change.position.x - boardInnerOrigin.x) / boardInnerSize
                        val normY = (change.position.y - boardInnerOrigin.y) / boardInnerSize
                        when (dragMode) {
                            DragMode.SLIDING -> onSlideStriker(normX)
                            DragMode.AIMING -> {
                                val rawPull = Vec2(normX - dragAnchorNorm.x, normY - dragAnchorNorm.y)
                                val len = rawPull.length()
                                val clampedPull = if (len > CarromBoardConfig.MAX_PULL_DISTANCE) {
                                    rawPull * (CarromBoardConfig.MAX_PULL_DISTANCE / len)
                                } else {
                                    rawPull
                                }
                                onAimUpdate(clampedPull)
                            }
                            DragMode.NONE -> Unit
                        }
                    },
                    onDragEnd = {
                        if (dragMode == DragMode.AIMING) {
                            onReleaseShot()
                        }
                        dragMode = DragMode.NONE
                    },
                    onDragCancel = {
                        onAimUpdate(null)
                        dragMode = DragMode.NONE
                    }
                )
            }
    ) {
        val totalSize = min(size.width, size.height)
        val frameWidth = totalSize * 0.068f
        val innerSize = totalSize - frameWidth * 2f
        val innerTopLeft = Offset(frameWidth, frameWidth)
        boardInnerOrigin = innerTopLeft
        boardInnerSize = innerSize

        fun toScreen(nx: Float, ny: Float): Offset =
            Offset(innerTopLeft.x + nx * innerSize, innerTopLeft.y + ny * innerSize)

        // 1. Outer Frame
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(theme.frameLightHex),
                    Color(theme.frameMidHex),
                    Color(theme.frameDarkHex)
                ),
                start = Offset.Zero,
                end = Offset(totalSize, totalSize)
            ),
            topLeft = Offset.Zero,
            size = Size(totalSize, totalSize),
            cornerRadius = CornerRadius(totalSize * 0.048f, totalSize * 0.048f)
        )

        val brass = Color(theme.brassHex)
        drawRoundRect(
            color = brass.copy(alpha = 0.28f),
            topLeft = Offset(2f, 2f),
            size = Size(totalSize - 4f, totalSize - 4f),
            cornerRadius = CornerRadius(totalSize * 0.046f, totalSize * 0.046f),
            style = Stroke(width = totalSize * 0.004f)
        )

        val cornerSpan = frameWidth * 1.6f
        val cornerStroke = frameWidth * 0.22f
        val cornerOffsets = listOf(
            Offset(cornerStroke, cornerStroke),
            Offset(totalSize - cornerSpan - cornerStroke, cornerStroke),
            Offset(cornerStroke, totalSize - cornerSpan - cornerStroke),
            Offset(totalSize - cornerSpan - cornerStroke, totalSize - cornerSpan - cornerStroke)
        )
        for (cOff in cornerOffsets) {
            drawRoundRect(
                color = brass.copy(alpha = 0.55f),
                topLeft = cOff,
                size = Size(cornerSpan, cornerSpan),
                cornerRadius = CornerRadius(frameWidth * 0.35f, frameWidth * 0.35f),
                style = Stroke(width = totalSize * 0.005f)
            )
        }

        // 2. Inner Playing Surface
        val innerCorner = totalSize * 0.022f
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(theme.surfaceLightHex),
                    Color(theme.surfaceMidHex),
                    Color(theme.surfaceShadowHex)
                ),
                center = Offset(totalSize / 2f, totalSize / 2f),
                radius = innerSize * 0.78f
            ),
            topLeft = innerTopLeft,
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(innerCorner, innerCorner)
        )

        for (i in 1..14) {
            val yPos = innerTopLeft.y + (innerSize / 15f) * i
            drawLine(
                color = Color(theme.surfaceShadowHex).copy(alpha = if (i % 2 == 0) 0.16f else 0.09f),
                start = Offset(innerTopLeft.x + innerCorner * 0.5f, yPos),
                end = Offset(innerTopLeft.x + innerSize - innerCorner * 0.5f, yPos),
                strokeWidth = totalSize * 0.002f
            )
        }

        drawRoundRect(
            color = Color(theme.frameDarkHex).copy(alpha = 0.55f),
            topLeft = innerTopLeft,
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(innerCorner, innerCorner),
            style = Stroke(width = totalSize * 0.008f)
        )

        // 3. Traditional Carrom Markings
        drawCarromMarkings(innerTopLeft, innerSize, theme)

        // 3b. Lucky Shot Target Bullseye
        if (gameState.mode == GameMode.LUCKY_SHOT) {
            val tc = toScreen(gameState.luckyTargetCenter.x, gameState.luckyTargetCenter.y)
            drawCircle(
                color = Color(0xFFCD7F32).copy(alpha = 0.32f),
                radius = 0.135f * innerSize,
                center = tc
            )
            drawCircle(
                color = Color(0xFFCD7F32),
                radius = 0.135f * innerSize,
                center = tc,
                style = Stroke(width = innerSize * 0.005f)
            )
            drawCircle(
                color = Color(0xFFFFD700).copy(alpha = 0.38f),
                radius = 0.092f * innerSize,
                center = tc
            )
            drawCircle(
                color = Color(0xFFFFD700),
                radius = 0.092f * innerSize,
                center = tc,
                style = Stroke(width = innerSize * 0.005f)
            )
            drawCircle(
                color = RubyQueen.copy(alpha = 0.72f),
                radius = 0.048f * innerSize,
                center = tc
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.9f),
                radius = 0.048f * innerSize,
                center = tc,
                style = Stroke(width = innerSize * 0.004f)
            )
        }

        // 4. Corner Pockets
        for (pocket in CarromBoardConfig.POCKETS) {
            val center = toScreen(pocket.x, pocket.y)
            val pr = CarromBoardConfig.POCKET_RADIUS * innerSize
            drawCircle(
                color = brass.copy(alpha = 0.7f),
                radius = pr * 1.12f,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF050302), PocketDark, Color(0xFF28170F)),
                    center = center,
                    radius = pr
                ),
                radius = pr,
                center = center
            )
        }

        // 5. Aiming Trajectory & Power Ring
        val pull = gameState.aimPullVector
        if (isHumanTurn && pull != null && gameState.canPlaceStriker) {
            val pullLen = pull.length()
            val powerFrac = (pullLen / CarromBoardConfig.MAX_PULL_DISTANCE).coerceIn(0f, 1f)
            val sCenter = toScreen(gameState.striker.x, gameState.striker.y)

            if (pullLen > 0.005f) {
                val gaugeColor = when {
                    powerFrac < 0.45f -> EmeraldGlow
                    powerFrac < 0.8f -> TournamentGold
                    else -> RubyQueen
                }
                val maxRingR = innerSize * (CarromBoardConfig.STRIKER_RADIUS + powerFrac * 0.13f)
                drawCircle(
                    color = gaugeColor.copy(alpha = 0.16f),
                    radius = maxRingR,
                    center = sCenter
                )
                drawCircle(
                    color = gaugeColor.copy(alpha = 0.85f),
                    radius = maxRingR,
                    center = sCenter,
                    style = Stroke(width = innerSize * 0.0055f)
                )

                val pullEnd = toScreen(gameState.striker.x + pull.x, gameState.striker.y + pull.y)
                drawLine(
                    color = gaugeColor.copy(alpha = 0.75f),
                    start = sCenter,
                    end = pullEnd,
                    strokeWidth = innerSize * 0.006f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = gaugeColor,
                    radius = innerSize * 0.014f,
                    center = pullEnd
                )

                if (aimGuideEnabled && pullLen >= CarromBoardConfig.MIN_SHOT_PULL) {
                    val dir = Vec2(-pull.x, -pull.y).normalized()
                    val aimStat = strikerSkin.effectiveAim(gameState.strikerLevel)
                    val maxRay = CarromBoardConfig.aimLengthFactorForStat(aimStat)
                    val preview = CarromPhysics.computeAimPreview(
                        Vec2(gameState.striker.x, gameState.striker.y),
                        dir,
                        gameState.pucks,
                        maxRayLength = maxRay
                    )
                    val hitScreen = toScreen(preview.hitPoint.x, preview.hitPoint.y)

                    drawLine(
                        color = Color.White.copy(alpha = 0.88f),
                        start = sCenter,
                        end = hitScreen,
                        strokeWidth = innerSize * 0.0055f,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(innerSize * 0.018f, innerSize * 0.014f),
                            0f
                        ),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = CarromBoardConfig.STRIKER_RADIUS * innerSize,
                        center = hitScreen,
                        style = Stroke(width = innerSize * 0.0035f)
                    )
                    if (preview.targetPuckCenter != null && preview.targetDirection != null) {
                        val tStart = toScreen(preview.targetPuckCenter.x, preview.targetPuckCenter.y)
                        val deflectLen = 0.10f + aimStat * 0.012f
                        val tEnd = toScreen(
                            preview.targetPuckCenter.x + preview.targetDirection.x * deflectLen,
                            preview.targetPuckCenter.y + preview.targetDirection.y * deflectLen
                        )
                        drawLine(
                            color = TournamentGold.copy(alpha = 0.92f),
                            start = tStart,
                            end = tEnd,
                            strokeWidth = innerSize * 0.006f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // 6. Pocket Shrink Animations
        for (anim in gameState.pocketAnims) {
            val t = anim.progress.coerceIn(0f, 1f)
            val cx = anim.x + (anim.targetPocket.x - anim.x) * t
            val cy = anim.y + (anim.targetPocket.y - anim.y) * t
            val scale = (1f - t).coerceAtLeast(0.1f)
            val baseR = if (anim.type == PuckType.STRIKER) CarromBoardConfig.STRIKER_RADIUS else CarromBoardConfig.PUCK_RADIUS
            drawPuckVisual(
                type = anim.type,
                center = toScreen(cx, cy),
                radius = baseR * innerSize * scale,
                alpha = 1f - t * 0.8f,
                puckSkin = puckSkin,
                strikerSkin = strikerSkin
            )
        }

        // 6b. Pocket Burst Particles
        for (pt in gameState.particles) {
            drawCircle(
                color = Color(pt.colorHex).copy(alpha = pt.life.coerceIn(0f, 1f)),
                radius = innerSize * 0.008f * pt.life.coerceIn(0.3f, 1f),
                center = toScreen(pt.x, pt.y)
            )
        }

        // 7. Active Carrom Pucks
        for (puck in gameState.pucks) {
            if (puck.isPocketed) continue
            drawPuckVisual(
                type = puck.type,
                center = toScreen(puck.x, puck.y),
                radius = puck.radius * innerSize,
                alpha = 1f,
                puckSkin = puckSkin,
                strikerSkin = strikerSkin
            )
        }

        // 8. Striker
        if (!gameState.striker.isPocketed) {
            val sCenter = toScreen(gameState.striker.x, gameState.striker.y)
            val sRadius = gameState.striker.radius * innerSize

            if (isHumanTurn) {
                val indicatorColor = if (gameState.canPlaceStriker) {
                    Color(strikerSkin.glowHex).copy(alpha = pulseAlpha)
                } else {
                    RubyQueen.copy(alpha = 0.9f)
                }
                drawCircle(
                    color = indicatorColor,
                    radius = sRadius * 1.28f,
                    center = sCenter,
                    style = Stroke(width = innerSize * 0.0055f)
                )
            }

            drawPuckVisual(
                type = PuckType.STRIKER,
                center = sCenter,
                radius = sRadius,
                alpha = if (gameState.canPlaceStriker) 1f else 0.6f,
                puckSkin = puckSkin,
                strikerSkin = strikerSkin
            )
        }
    }
}

private enum class DragMode {
    NONE,
    AIMING,
    SLIDING
}

private fun DrawScope.drawCarromMarkings(origin: Offset, innerSize: Float, theme: BoardTheme) {
    fun pt(nx: Float, ny: Float) = Offset(origin.x + nx * innerSize, origin.y + ny * innerSize)

    val thinStroke = innerSize * 0.0032f
    val thickStroke = innerSize * 0.0055f
    val inkPrimary = Color(theme.inkPrimaryHex)
    val inkAccent = Color(theme.inkAccentHex)

    val center = pt(0.5f, 0.5f)
    val starRadius = innerSize * 0.145f
    drawCircle(
        color = inkAccent.copy(alpha = 0.78f),
        radius = starRadius,
        center = center,
        style = Stroke(width = thickStroke)
    )
    drawCircle(
        color = inkPrimary.copy(alpha = 0.65f),
        radius = starRadius * 0.88f,
        center = center,
        style = Stroke(width = thinStroke * 0.8f)
    )

    val starPath = Path()
    for (i in 0 until 16) {
        val angle = i * PI / 8.0 - PI / 2.0
        val r = if (i % 2 == 0) starRadius * 0.85f else starRadius * 0.34f
        val px = center.x + (r * cos(angle)).toFloat()
        val py = center.y + (r * sin(angle)).toFloat()
        if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
    }
    starPath.close()
    drawPath(path = starPath, color = inkAccent.copy(alpha = 0.22f))
    drawPath(
        path = starPath,
        color = inkPrimary.copy(alpha = 0.55f),
        style = Stroke(width = thinStroke * 0.75f)
    )

    drawCircle(
        color = inkAccent.copy(alpha = 0.85f),
        radius = innerSize * CarromBoardConfig.PUCK_RADIUS * 0.9f,
        center = center
    )

    val minB = CarromBoardConfig.BASELINE_MIN_X
    val maxB = CarromBoardConfig.BASELINE_MAX_X
    val endR = innerSize * 0.025f
    val offsetLine = 0.024f

    listOf(CarromBoardConfig.P1_BASELINE_Y, CarromBoardConfig.P2_BASELINE_Y).forEach { by ->
        val sign = if (by > 0.5f) 1f else -1f
        drawLine(
            color = inkPrimary.copy(alpha = 0.8f),
            start = pt(minB, by + sign * offsetLine),
            end = pt(maxB, by + sign * offsetLine),
            strokeWidth = thickStroke
        )
        drawLine(
            color = inkPrimary.copy(alpha = 0.65f),
            start = pt(minB, by - sign * offsetLine),
            end = pt(maxB, by - sign * offsetLine),
            strokeWidth = thinStroke
        )
        listOf(minB, maxB).forEach { ex ->
            val c = pt(ex, by)
            drawCircle(color = inkAccent, radius = endR, center = c)
            drawCircle(color = inkPrimary, radius = endR, center = c, style = Stroke(width = thinStroke))
        }
    }

    listOf(0.165f, 0.835f).forEach { bx ->
        val sign = if (bx > 0.5f) 1f else -1f
        drawLine(
            color = inkPrimary.copy(alpha = 0.8f),
            start = pt(bx + sign * offsetLine, minB),
            end = pt(bx + sign * offsetLine, maxB),
            strokeWidth = thickStroke
        )
        drawLine(
            color = inkPrimary.copy(alpha = 0.65f),
            start = pt(bx - sign * offsetLine, minB),
            end = pt(bx - sign * offsetLine, maxB),
            strokeWidth = thinStroke
        )
        listOf(minB, maxB).forEach { ey ->
            val c = pt(bx, ey)
            drawCircle(color = inkAccent, radius = endR, center = c)
            drawCircle(color = inkPrimary, radius = endR, center = c, style = Stroke(width = thinStroke))
        }
    }

    val arrowCorners = listOf(
        Pair(pt(0.24f, 0.24f), pt(0.105f, 0.105f)),
        Pair(pt(0.76f, 0.24f), pt(0.895f, 0.105f)),
        Pair(pt(0.24f, 0.76f), pt(0.105f, 0.895f)),
        Pair(pt(0.76f, 0.76f), pt(0.895f, 0.895f))
    )
    for ((startPt, endPt) in arrowCorners) {
        drawLine(
            color = inkPrimary.copy(alpha = 0.6f),
            start = startPt,
            end = endPt,
            strokeWidth = thinStroke,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawPuckVisual(
    type: PuckType,
    center: Offset,
    radius: Float,
    alpha: Float,
    puckSkin: PuckSkin,
    strikerSkin: StrikerSkin
) {
    drawCircle(
        color = Color.Black.copy(alpha = 0.28f * alpha),
        radius = radius * 1.04f,
        center = Offset(center.x + radius * 0.12f, center.y + radius * 0.18f)
    )

    when (type) {
        PuckType.WHITE -> {
            val ringCol = Color(puckSkin.p1RingHex)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(puckSkin.p1LightHex), Color(puckSkin.p1BaseHex), ringCol),
                    center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                    radius = radius * 1.25f
                ),
                radius = radius,
                center = center,
                alpha = alpha
            )
            drawCircle(
                color = ringCol.copy(alpha = alpha),
                radius = radius * 0.68f,
                center = center,
                style = Stroke(width = radius * 0.11f)
            )
            drawCircle(
                color = ringCol.copy(alpha = 0.85f * alpha),
                radius = radius * 0.34f,
                center = center,
                style = Stroke(width = radius * 0.08f)
            )
        }
        PuckType.BLACK -> {
            val ringCol = Color(puckSkin.p2RingHex)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(puckSkin.p2LightHex), Color(puckSkin.p2BaseHex), Color(0xFF100E0D)),
                    center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                    radius = radius * 1.25f
                ),
                radius = radius,
                center = center,
                alpha = alpha
            )
            drawCircle(
                color = ringCol.copy(alpha = alpha),
                radius = radius * 0.68f,
                center = center,
                style = Stroke(width = radius * 0.11f)
            )
            drawCircle(
                color = ringCol.copy(alpha = 0.9f * alpha),
                radius = radius * 0.34f,
                center = center,
                style = Stroke(width = radius * 0.08f)
            )
        }
        PuckType.QUEEN -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF6678), QueenPuckBase, Color(0xFF8C0D1F)),
                    center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                    radius = radius * 1.25f
                ),
                radius = radius,
                center = center,
                alpha = alpha
            )
            drawCircle(
                color = QueenPuckRing.copy(alpha = alpha),
                radius = radius * 0.66f,
                center = center,
                style = Stroke(width = radius * 0.12f)
            )
            drawCircle(
                color = TournamentGold.copy(alpha = 0.9f * alpha),
                radius = radius * 0.24f,
                center = center
            )
        }
        PuckType.STRIKER -> {
            drawStrikerFlower(
                center = center,
                radius = radius,
                alpha = alpha,
                strikerSkin = strikerSkin
            )
        }
    }
}

internal fun DrawScope.drawStrikerFlower(
    center: Offset,
    radius: Float,
    alpha: Float,
    strikerSkin: StrikerSkin
) {
    val primary = Color(strikerSkin.primaryHex)
    val ring = Color(strikerSkin.ringHex)
    val glow = Color(strikerSkin.glowHex)

    // Base beveled disc
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, primary, ring),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.28f
        ),
        radius = radius,
        center = center,
        alpha = alpha
    )

    // Outer engraved rim
    drawCircle(
        color = ring.copy(alpha = alpha),
        radius = radius * 0.90f,
        center = center,
        style = Stroke(width = radius * 0.08f)
    )

    // Symmetrical flower petals radiating from center
    val petalCount = when (strikerSkin) {
        StrikerSkin.ROYAL_IVORY -> 6
        StrikerSkin.EMERALD_JADE -> 6
        StrikerSkin.CRIMSON_EMBER -> 8
        StrikerSkin.COBALT_STRIKE -> 8
        StrikerSkin.PHOENIX_CROWN -> 10
        StrikerSkin.GALAXY_PRISM -> 12
    }
    val innerR = radius * 0.20f
    val outerR = radius * 0.78f
    val spreadAngle = (PI / petalCount) * 0.78

    for (i in 0 until petalCount) {
        val midAngle = i * (2.0 * PI / petalCount) - PI / 2.0
        val leftAngle = midAngle - spreadAngle
        val rightAngle = midAngle + spreadAngle

        val tipX = center.x + (outerR * cos(midAngle)).toFloat()
        val tipY = center.y + (outerR * sin(midAngle)).toFloat()

        val ctrlLeftX = center.x + (outerR * 0.72f * cos(leftAngle)).toFloat()
        val ctrlLeftY = center.y + (outerR * 0.72f * sin(leftAngle)).toFloat()
        val ctrlRightX = center.x + (outerR * 0.72f * cos(rightAngle)).toFloat()
        val ctrlRightY = center.y + (outerR * 0.72f * sin(rightAngle)).toFloat()

        val baseX = center.x + (innerR * cos(midAngle)).toFloat()
        val baseY = center.y + (innerR * sin(midAngle)).toFloat()

        val petalPath = Path().apply {
            moveTo(baseX, baseY)
            quadraticTo(ctrlLeftX, ctrlLeftY, tipX, tipY)
            quadraticTo(ctrlRightX, ctrlRightY, baseX, baseY)
            close()
        }

        drawPath(
            path = petalPath,
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.92f * alpha), ring.copy(alpha = 0.85f * alpha)),
                center = center,
                radius = outerR
            )
        )
        drawPath(
            path = petalPath,
            color = Color.White.copy(alpha = 0.72f * alpha),
            style = Stroke(width = radius * 0.032f)
        )
    }

    // Inner floral filament ring & luminous stamen center
    drawCircle(
        color = glow.copy(alpha = 0.92f * alpha),
        radius = radius * 0.28f,
        center = center
    )
    drawCircle(
        color = ring.copy(alpha = 0.95f * alpha),
        radius = radius * 0.28f,
        center = center,
        style = Stroke(width = radius * 0.055f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.95f * alpha),
        radius = radius * 0.13f,
        center = center
    )
}

