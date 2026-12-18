package com.example.ui.lobby

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.BoardTheme
import com.example.game.PlayerProfile
import com.example.game.PuckSkin
import com.example.game.StrikerSkin
import com.example.ui.game.drawStrikerFlower
import com.example.ui.theme.DeepGoldText
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MahoganySurface
import com.example.ui.theme.RubyQueen
import com.example.ui.theme.TournamentGold
import com.example.ui.theme.WalnutContainer
import com.example.ui.theme.WalnutElevated

private enum class ArsenalTab(val title: String) {
    STRIKERS("Strikers"),
    PUCKS("Pucks"),
    BOARDS("Boards")
}

@Composable
fun ArsenalScreen(
    profile: PlayerProfile,
    onUnlockOrEquipStriker: (StrikerSkin) -> Unit,
    onUpgradeStriker: (StrikerSkin) -> Unit,
    onUnlockOrEquipPuck: (PuckSkin) -> Unit,
    onUnlockOrEquipBoard: (BoardTheme) -> Unit
) {
    var activeTab by rememberSaveable { mutableStateOf(ArsenalTab.STRIKERS) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ArsenalTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = {
                        Text(
                            text = tab.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TournamentGold,
                        selectedLabelColor = DeepGoldText,
                        containerColor = WalnutContainer,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("arsenal_tab_${tab.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                ArsenalTab.STRIKERS -> {
                    items(StrikerSkin.entries) { skin ->
                        val unlocked = skin in profile.unlockedStrikers
                        val equipped = profile.equippedStriker == skin
                        val level = profile.strikerLevels[skin] ?: 1
                        StrikerArsenalCard(
                            skin = skin,
                            level = level,
                            unlocked = unlocked,
                            equipped = equipped,
                            onAction = { onUnlockOrEquipStriker(skin) },
                            onUpgrade = { onUpgradeStriker(skin) }
                        )
                    }
                }
                ArsenalTab.PUCKS -> {
                    items(PuckSkin.entries) { skin ->
                        val unlocked = skin in profile.unlockedPucks
                        val equipped = profile.equippedPuckSkin == skin
                        PuckArsenalCard(
                            skin = skin,
                            unlocked = unlocked,
                            equipped = equipped,
                            onAction = { onUnlockOrEquipPuck(skin) }
                        )
                    }
                }
                ArsenalTab.BOARDS -> {
                    items(BoardTheme.entries) { theme ->
                        val unlocked = theme in profile.unlockedBoards
                        val equipped = profile.equippedBoardTheme == theme
                        BoardArsenalCard(
                            theme = theme,
                            unlocked = unlocked,
                            equipped = equipped,
                            onAction = { onUnlockOrEquipBoard(theme) }
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun StrikerArsenalCard(
    skin: StrikerSkin,
    level: Int,
    unlocked: Boolean,
    equipped: Boolean,
    onAction: () -> Unit,
    onUpgrade: () -> Unit
) {
    val force = skin.effectiveForce(level)
    val aim = skin.effectiveAim(level)
    val time = skin.effectiveTime(level)
    val upgradeCost = skin.upgradeCost(level)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (equipped) WalnutElevated else WalnutContainer
        ),
        border = BorderStroke(
            if (equipped) 2.dp else 1.dp,
            if (equipped) TournamentGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Canvas(modifier = Modifier.size(52.dp)) {
                    drawStrikerFlower(
                        center = center,
                        radius = size.minDimension * 0.48f,
                        alpha = 1f,
                        strikerSkin = skin
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = skin.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (equipped) TournamentGold else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = MahoganySurface,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (unlocked) "${skin.rarity} • Lv.$level" else skin.rarity,
                                style = MaterialTheme.typography.labelSmall,
                                color = TournamentGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    StatBarRow(label = "Force", value = force, color = RubyQueen)
                    StatBarRow(label = "Aim", value = aim, color = EmeraldGlow)
                    StatBarRow(label = "Time", value = time, color = TournamentGold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAction,
                    enabled = !equipped,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (unlocked) TournamentGold else Color(0xFF3E6B48),
                        contentColor = if (unlocked) DeepGoldText else Color.White,
                        disabledContainerColor = MahoganySurface,
                        disabledContentColor = EmeraldGlow
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    if (equipped) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Equipped")
                    } else if (unlocked) {
                        Text("Equip")
                    } else {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Unlock ${skin.unlockCost}")
                    }
                }

                if (unlocked && level < 5) {
                    OutlinedButton(
                        onClick = onUpgrade,
                        border = BorderStroke(1.dp, TournamentGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = TournamentGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Upgrade $upgradeCost", color = TournamentGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBarRow(label: String, value: Int, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(42.dp)
        )
        LinearProgressIndicator(
            progress = { (value / 10f).coerceIn(0f, 1f) },
            color = color,
            trackColor = MahoganySurface,
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "$value",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PuckArsenalCard(
    skin: PuckSkin,
    unlocked: Boolean,
    equipped: Boolean,
    onAction: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = if (equipped) WalnutElevated else WalnutContainer),
        border = BorderStroke(
            if (equipped) 2.dp else 1.dp,
            if (equipped) TournamentGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(skin.p1BaseHex))
                        .border(3.dp, Color(skin.p1RingHex), CircleShape)
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(skin.p2BaseHex))
                        .border(3.dp, Color(skin.p2RingHex), CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = skin.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (equipped) TournamentGold else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (unlocked) "Owned" else "${skin.unlockCost} Coins",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = onAction,
                enabled = !equipped,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TournamentGold,
                    contentColor = DeepGoldText,
                    disabledContainerColor = MahoganySurface,
                    disabledContentColor = EmeraldGlow
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (equipped) "Equipped" else if (unlocked) "Equip" else "${skin.unlockCost}")
            }
        }
    }
}

@Composable
private fun BoardArsenalCard(
    theme: BoardTheme,
    unlocked: Boolean,
    equipped: Boolean,
    onAction: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = if (equipped) WalnutElevated else WalnutContainer),
        border = BorderStroke(
            if (equipped) 2.dp else 1.dp,
            if (equipped) TournamentGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(theme.surfaceMidHex))
                        .border(5.dp, Color(theme.frameMidHex), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .border(2.dp, Color(theme.inkAccentHex), CircleShape)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = theme.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (equipped) TournamentGold else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = theme.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = onAction,
                enabled = !equipped,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TournamentGold,
                    contentColor = DeepGoldText,
                    disabledContainerColor = MahoganySurface,
                    disabledContentColor = EmeraldGlow
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                if (!unlocked) {
                    Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(if (equipped) "Active" else if (unlocked) "Use" else "${theme.unlockCost}")
            }
        }
    }
}
