package com.example.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.CarromBoardConfig
import com.example.game.CarromGameState
import com.example.game.GameMode
import com.example.game.MatchSettings
import com.example.game.OpponentType
import com.example.game.PlayerProfile
import com.example.game.PlayerTurn
import com.example.game.QueenState
import com.example.game.TurnPhase
import com.example.game.Vec2
import com.example.ui.theme.DeepGoldText
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.MahoganySurface
import com.example.ui.theme.RubyQueen
import com.example.ui.theme.TournamentGold
import com.example.ui.theme.WalnutContainer
import com.example.ui.theme.WalnutElevated

@Composable
fun CarromGameScreen(
    gameState: CarromGameState,
    profile: PlayerProfile,
    settings: MatchSettings,
    onBackToLobby: () -> Unit,
    onOpenRules: () -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onSlideStriker: (Float) -> Unit,
    onAimUpdate: (Vec2?) -> Unit,
    onReleaseShot: () -> Unit,
    onSendReaction: (String) -> Unit,
    onWatchAdDoublePrize: () -> Unit,
    onRematch: () -> Unit
) {
    BackHandler { onBackToLobby() }

    val isHumanTurn = gameState.turnPhase == TurnPhase.AIMING &&
        !(gameState.opponentType == OpponentType.VS_AI && gameState.currentTurn == PlayerTurn.PLAYER_TWO)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(EspressoDark, MahoganySurface, EspressoDark)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.Center)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBackToLobby,
                    modifier = Modifier.testTag("game_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.btn_back_lobby),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val headerText = if (gameState.arena != null) {
                        "${gameState.arena.city} • ${gameState.arena.prizePool} Prize"
                    } else {
                        when (gameState.mode) {
                            GameMode.DISC_POOL -> stringResource(R.string.mode_disc_pool)
                            GameMode.CLASSIC_CARROM -> stringResource(R.string.mode_classic_carrom)
                            GameMode.FREESTYLE -> stringResource(R.string.mode_freestyle)
                            GameMode.LUCKY_SHOT -> stringResource(R.string.mode_lucky_shot)
                        }
                    }
                    Text(
                        text = headerText,
                        style = MaterialTheme.typography.titleMedium,
                        color = TournamentGold
                    )
                    if (gameState.mode == GameMode.CLASSIC_CARROM || gameState.mode == GameMode.FREESTYLE) {
                        val queenLabel = when (gameState.queenState) {
                            QueenState.ON_BOARD -> "Queen On Board"
                            QueenState.PENDING_COVER_P1 -> "Cover Queen Now!"
                            QueenState.PENDING_COVER_P2 -> "Opponent Covering Queen"
                            QueenState.COVERED_P1 -> "Queen Covered (${profile.playerName})"
                            QueenState.COVERED_P2 -> "Queen Covered (Opponent)"
                        }
                        Text(
                            text = queenLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = RubyQueen
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onToggleSound(!settings.soundEnabled) },
                        modifier = Modifier.testTag("game_sound_button")
                    ) {
                        Icon(
                            imageVector = if (settings.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = stringResource(R.string.settings_sound),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onOpenRules,
                        modifier = Modifier.testTag("game_rules_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = stringResource(R.string.btn_rules),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Player HUD Cards with Turn Timer Arc & Puck Visuals
            if (gameState.mode != GameMode.LUCKY_SHOT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val p1Active = gameState.currentTurn == PlayerTurn.PLAYER_ONE && gameState.turnPhase != TurnPhase.MATCH_OVER
                    val p2Active = gameState.currentTurn == PlayerTurn.PLAYER_TWO && gameState.turnPhase != TurnPhase.MATCH_OVER
                    val timerFrac = (gameState.turnTimeRemaining / gameState.turnTimeMax).coerceIn(0f, 1f)

                    PlayerHudCard(
                        name = profile.playerName,
                        avatarCode = profile.avatar.code,
                        avatarBg = Color(profile.avatar.bgHex),
                        scoreText = if (gameState.mode == GameMode.FREESTYLE) "${gameState.p1Score}" else "${gameState.p1PocketedCount}/9",
                        puckColor = Color(gameState.puckSkin.p1BaseHex),
                        pocketedCount = gameState.p1PocketedCount,
                        hasQueen = gameState.queenState == QueenState.COVERED_P1,
                        isActive = p1Active,
                        timerProgress = if (p1Active && gameState.opponentType == OpponentType.VS_AI) timerFrac else 1f,
                        reaction = gameState.p1Reaction,
                        modifier = Modifier.weight(1f)
                    )

                    val p2Name = when {
                        gameState.arena != null -> gameState.arena.botName
                        gameState.opponentType == OpponentType.VS_AI -> stringResource(R.string.label_bot_name)
                        else -> stringResource(R.string.label_player_two)
                    }
                    PlayerHudCard(
                        name = p2Name,
                        avatarCode = if (gameState.opponentType == OpponentType.VS_AI) "AI" else "P2",
                        avatarBg = Color(0xFF282038),
                        scoreText = if (gameState.mode == GameMode.FREESTYLE) "${gameState.p2Score}" else "${gameState.p2PocketedCount}/9",
                        puckColor = Color(gameState.puckSkin.p2BaseHex),
                        pocketedCount = gameState.p2PocketedCount,
                        hasQueen = gameState.queenState == QueenState.COVERED_P2,
                        isActive = p2Active,
                        timerProgress = if (p2Active && gameState.opponentType == OpponentType.VS_AI) timerFrac else 1f,
                        reaction = gameState.p2Reaction,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Status Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp),
                contentAlignment = Alignment.Center
            ) {
                val statusText = when {
                    gameState.turnPhase == TurnPhase.AI_THINKING -> stringResource(R.string.label_bot_thinking)
                    !gameState.canPlaceStriker && isHumanTurn -> "Slide striker to a clear spot"
                    gameState.bannerMessage != null -> gameState.bannerMessage
                    isHumanTurn -> stringResource(R.string.label_drag_to_aim)
                    else -> ""
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = statusText.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        color = WalnutElevated.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TournamentGold.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!gameState.canPlaceStriker && isHumanTurn) RubyQueen else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Interactive Board
            CarromBoardCanvas(
                gameState = gameState,
                aimGuideEnabled = settings.aimGuideEnabled,
                onAimUpdate = onAimUpdate,
                onReleaseShot = onReleaseShot,
                onSlideStriker = onSlideStriker,
                modifier = Modifier.widthIn(max = 500.dp)
            )

            // Quick Reaction Strip + Striker Slider
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (gameState.mode != GameMode.LUCKY_SHOT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        listOf("Nice!", "Oops!", "Good Luck", "Well Played").forEach { msg ->
                            Surface(
                                onClick = { onSendReaction(msg) },
                                color = WalnutContainer,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = WalnutContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.label_striker_slider),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = gameState.strikerSliderX,
                            onValueChange = onSlideStriker,
                            enabled = isHumanTurn,
                            valueRange = CarromBoardConfig.BASELINE_MIN_X..CarromBoardConfig.BASELINE_MAX_X,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(gameState.strikerSkin.primaryHex),
                                activeTrackColor = TournamentGold,
                                inactiveTrackColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("striker_position_slider")
                        )
                    }
                }
            }
        }

        if (gameState.turnPhase == TurnPhase.MATCH_OVER && gameState.winner != null) {
            MatchOverOverlay(
                gameState = gameState,
                playerName = profile.playerName,
                onWatchAdDoublePrize = onWatchAdDoublePrize,
                onRematch = onRematch,
                onBackToLobby = onBackToLobby
            )
        }
    }
}

@Composable
private fun PlayerHudCard(
    name: String,
    avatarCode: String,
    avatarBg: Color,
    scoreText: String,
    puckColor: Color,
    pocketedCount: Int,
    hasQueen: Boolean,
    isActive: Boolean,
    timerProgress: Float,
    reaction: String?,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isActive) TournamentGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    Box(modifier = modifier) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (isActive) WalnutElevated else WalnutContainer
            ),
            border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        // Avatar with Circular Turn Timer Arc
                        Box(
                            modifier = Modifier.size(34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.12f),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                                if (isActive) {
                                    val arcColor = if (timerProgress < 0.3f) RubyQueen else EmeraldGlow
                                    drawArc(
                                        color = arcColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * timerProgress,
                                        useCenter = false,
                                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(avatarBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = avatarCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(7.dp))

                        Column {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (isActive) TournamentGold else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isActive) "TURN" else "WAIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) EmeraldGlow else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (hasQueen) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(RubyQueen)
                                    .border(1.dp, TournamentGold, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = scoreText,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Mini pocketed disc dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    repeat(9) { idx ->
                        val filled = idx < pocketedCount
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (filled) puckColor else Color.White.copy(alpha = 0.1f)
                                )
                        )
                    }
                }
            }
        }

        if (reaction != null) {
            Surface(
                color = TournamentGold,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 6.dp)
            ) {
                Text(
                    text = reaction,
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGoldText,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun MatchOverOverlay(
    gameState: CarromGameState,
    playerName: String,
    onWatchAdDoublePrize: () -> Unit,
    onRematch: () -> Unit,
    onBackToLobby: () -> Unit
) {
    val isLucky = gameState.mode == GameMode.LUCKY_SHOT
    val p1Won = gameState.winner == PlayerTurn.PLAYER_ONE
    val titleText = when {
        isLucky && p1Won -> "Target Hit!"
        isLucky -> "Missed Target"
        p1Won -> "$playerName Wins!"
        gameState.arena != null -> "${gameState.arena.botName} Wins"
        gameState.opponentType == OpponentType.VS_AI -> "Challenger Wins"
        else -> "Player 2 Wins!"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.76f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = WalnutContainer),
            border = BorderStroke(2.dp, TournamentGold),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(TournamentGold.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = TournamentGold,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TournamentGold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = gameState.winReason,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (gameState.coinsReward > 0 || gameState.trophyDelta != 0 || gameState.chestAwarded != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = MahoganySurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                if (gameState.coinsReward > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.MonetizationOn,
                                            contentDescription = null,
                                            tint = TournamentGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "+${gameState.coinsReward}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TournamentGold
                                        )
                                    }
                                }
                                if (gameState.trophyDelta != 0) {
                                    val sign = if (gameState.trophyDelta > 0) "+" else ""
                                    Text(
                                        text = "$sign${gameState.trophyDelta} Trophies",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (gameState.trophyDelta > 0) EmeraldGlow else RubyQueen
                                    )
                                }
                            }
                            if (gameState.chestAwarded != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Inventory2,
                                        contentDescription = null,
                                        tint = Color(gameState.chestAwarded.accentHex),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${gameState.chestAwarded.title} earned!",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(gameState.chestAwarded.accentHex)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (gameState.coinsReward > 0 && !gameState.prizeDoubled) {
                    Button(
                        onClick = onWatchAdDoublePrize,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("double_prize_ad_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGlow,
                            contentColor = DeepGoldText
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(imageVector = Icons.Default.PlayCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Watch Ad • 2x Coins (+${gameState.coinsReward})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (!isLucky) {
                    Button(
                        onClick = onRematch,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("rematch_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TournamentGold,
                            contentColor = DeepGoldText
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_rematch),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }

                OutlinedButton(
                    onClick = onBackToLobby,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("lobby_return_button"),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.btn_back_lobby),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
