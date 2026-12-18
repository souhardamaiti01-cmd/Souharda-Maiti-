package com.example.ui.lobby

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.ArenaTier
import com.example.game.AvatarStyle
import com.example.game.DailyMission
import com.example.game.LeagueRank
import com.example.game.PlayerProfile
import com.example.ui.theme.DeepGoldText
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MahoganySurface
import com.example.ui.theme.TournamentGold
import com.example.ui.theme.WalnutContainer
import com.example.ui.theme.WalnutElevated

@Composable
fun MissionsAndPassScreen(
    profile: PlayerProfile,
    onClaimMission: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Daily Quests",
                style = MaterialTheme.typography.titleLarge,
                color = TournamentGold
            )
        }

        items(profile.missions) { mission ->
            MissionCard(mission = mission, onClaim = { onClaimMission(mission.id) })
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Dispool League Road",
                style = MaterialTheme.typography.titleLarge,
                color = TournamentGold
            )
        }

        items(LeagueRank.entries) { rank ->
            val reached = profile.trophies >= rank.minTrophies
            val isCurrent = profile.league == rank
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isCurrent) WalnutElevated else WalnutContainer
                ),
                border = BorderStroke(
                    if (isCurrent) 2.dp else 1.dp,
                    if (isCurrent) TournamentGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(rank.badgeHex).copy(alpha = 0.22f))
                                .border(2.dp, Color(rank.badgeHex), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MilitaryTech,
                                contentDescription = null,
                                tint = Color(rank.badgeHex),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = rank.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${rank.minTrophies}+ Trophies",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (reached) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Unlocked",
                            tint = EmeraldGlow
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun MissionCard(
    mission: DailyMission,
    onClaim: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = WalnutContainer),
        border = BorderStroke(
            1.dp,
            if (mission.isComplete && !mission.claimed) TournamentGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mission.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MonetizationOn, null, tint = TournamentGold, modifier = Modifier.size(14.dp))
                        Text(" +${mission.rewardCoins}  ", style = MaterialTheme.typography.labelSmall, color = TournamentGold)
                        Icon(Icons.Default.Diamond, null, tint = Color(0xFF64DFDF), modifier = Modifier.size(14.dp))
                        Text(" +${mission.rewardGems}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64DFDF))
                    }
                }

                Button(
                    onClick = onClaim,
                    enabled = mission.isComplete && !mission.claimed,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TournamentGold,
                        contentColor = DeepGoldText,
                        disabledContainerColor = MahoganySurface,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        when {
                            mission.claimed -> "Claimed"
                            mission.isComplete -> "Claim"
                            else -> "${mission.progress}/${mission.target}"
                        }
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (mission.progress.toFloat() / mission.target.toFloat()).coerceIn(0f, 1f) },
                color = if (mission.isComplete) EmeraldGlow else TournamentGold,
                trackColor = MahoganySurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
fun ProfileAndLeaderboardScreen(
    profile: PlayerProfile,
    accountEmail: String?,
    onSelectAvatar: (AvatarStyle) -> Unit,
    onSaveName: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var nameDraft by remember(profile.playerName) { mutableStateOf(profile.playerName) }
    val winRate = if (profile.matchesPlayed > 0) {
        (profile.matchesWon * 100) / profile.matchesPlayed
    } else 0

    val leaderboard = remember(profile.playerName, profile.trophies) {
        val rivals = ArenaTier.entries.mapIndexed { idx, arena ->
            Triple(arena.botName, 80 + idx * 115, arena.city)
        } + Triple(profile.playerName, profile.trophies, profile.league.title)
        rivals.sortedByDescending { it.second }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = WalnutElevated),
                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = EmeraldGlow,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Private Account",
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldGlow
                            )
                            Text(
                                text = accountEmail ?: "Signed in with Google",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        border = BorderStroke(1.dp, TournamentGold.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("profile_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = TournamentGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out", color = TournamentGold)
                    }
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = WalnutContainer),
                border = BorderStroke(1.5.dp, TournamentGold.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color(profile.avatar.bgHex))
                                .border(2.5.dp, Color(profile.avatar.ringHex), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = profile.avatar.code,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${profile.playerName} • Lv.${profile.level}",
                                style = MaterialTheme.typography.titleLarge,
                                color = TournamentGold
                            )
                            Text(
                                text = "${profile.league.title} (${profile.trophies} Trophies)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            singleLine = true,
                            label = { Text("Display Name") },
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onSaveName(nameDraft) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TournamentGold,
                                contentColor = DeepGoldText
                            ),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text("Save")
                        }
                    }

                    Text(
                        text = "Choose Avatar",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AvatarStyle.entries.forEach { av ->
                            val selected = profile.avatar == av
                            Surface(
                                color = Color(av.bgHex),
                                shape = CircleShape,
                                border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) TournamentGold else Color(av.ringHex)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onSelectAvatar(av) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(av.code, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Career Stats",
                style = MaterialTheme.typography.titleLarge,
                color = TournamentGold
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile("Matches", "${profile.matchesPlayed}", Modifier.weight(1f))
                StatTile("Win Rate", "$winRate%", Modifier.weight(1f))
                StatTile("Best Streak", "${profile.bestWinStreak}", Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile("Wins", "${profile.matchesWon}", Modifier.weight(1f))
                StatTile("Pucks Sunk", "${profile.totalPucksPocketed}", Modifier.weight(1f))
                StatTile("Queens", "${profile.queensCovered}", Modifier.weight(1f))
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Arena Pro Benchmarks",
                style = MaterialTheme.typography.titleLarge,
                color = TournamentGold
            )
        }

        items(leaderboard.size) { index ->
            val (name, trophies, subtitle) = leaderboard[index]
            val isMe = name == profile.playerName
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isMe) WalnutElevated else WalnutContainer
                ),
                border = BorderStroke(
                    if (isMe) 1.5.dp else 1.dp,
                    if (isMe) TournamentGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "#${index + 1}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (index < 3) TournamentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(34.dp)
                        )
                        Column {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isMe) TournamentGold else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.EmojiEvents, null, tint = TournamentGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$trophies",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = WalnutContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = TournamentGold,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
