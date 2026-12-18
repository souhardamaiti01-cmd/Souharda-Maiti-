package com.example.ui.lobby

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.AdMobBannerBar
import com.example.data.AppReleaseInfo
import com.example.game.ArenaTier
import com.example.game.AvatarStyle
import com.example.game.BoardTheme
import com.example.game.DailyClock
import com.example.game.GameMode
import com.example.game.PlayerProfile
import com.example.game.PuckSkin
import com.example.game.StrikerSkin
import com.example.ui.theme.DeepGoldText
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.MahoganySurface
import com.example.ui.theme.RubyQueen
import com.example.ui.theme.TournamentGold
import com.example.ui.theme.WalnutContainer
import com.example.ui.theme.WalnutElevated

private enum class HomeTab(val label: String, val icon: ImageVector) {
    PLAY("Play", Icons.Default.SportsEsports),
    ARSENAL("Arsenal", Icons.Default.Build),
    MISSIONS("Missions", Icons.Default.TaskAlt),
    PROFILE("Profile", Icons.Default.Person)
}

@Composable
fun DispoolHomeScreen(
    profile: PlayerProfile,
    accountEmail: String?,
    availableUpdate: AppReleaseInfo? = null,
    liveNowMs: Long = System.currentTimeMillis(),
    isAdSdkReady: Boolean,
    isRewardedAdReady: Boolean,
    onOpenUpdateDialog: () -> Unit = {},
    onWatchAdForCoins: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartArenaMatch: (GameMode, ArenaTier) -> Unit,
    onStartPassAndPlay: (GameMode) -> Unit,
    onStartLuckyShot: (Boolean) -> Unit,
    onClaimDailyBonus: () -> Unit,
    onOpenChest: (Int) -> Unit,
    onUnlockOrEquipStriker: (StrikerSkin) -> Unit,
    onUpgradeStriker: (StrikerSkin) -> Unit,
    onUnlockOrEquipPuck: (PuckSkin) -> Unit,
    onUnlockOrEquipBoard: (BoardTheme) -> Unit,
    onClaimMission: (String) -> Unit,
    onSelectAvatar: (AvatarStyle) -> Unit,
    onSaveName: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var currentTab by rememberSaveable { mutableStateOf(HomeTab.PLAY) }

    Scaffold(
        containerColor = EspressoDark,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Column(modifier = Modifier.background(MahoganySurface)) {
                AdMobBannerBar(isSdkReady = isAdSdkReady)
                NavigationBar(
                    containerColor = MahoganySurface,
                    contentColor = TournamentGold
                ) {
                    HomeTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DeepGoldText,
                                selectedTextColor = TournamentGold,
                                indicatorColor = TournamentGold,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(EspressoDark, MahoganySurface, EspressoDark)))
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .align(Alignment.Center)
            ) {
                // Top Currency & Profile Header
                DispoolTopBar(
                    profile = profile,
                    hasUpdateBadge = availableUpdate != null,
                    onProfileClick = { currentTab = HomeTab.PROFILE },
                    onOpenRules = onOpenRules,
                    onOpenSettings = onOpenSettings
                )

                if (availableUpdate != null) {
                    UpdateNotificationBanner(
                        update = availableUpdate,
                        onClick = onOpenUpdateDialog
                    )
                }

                when (currentTab) {
                    HomeTab.PLAY -> PlayArenaTab(
                        profile = profile,
                        liveNowMs = liveNowMs,
                        isRewardedAdReady = isRewardedAdReady,
                        onWatchAdForCoins = onWatchAdForCoins,
                        onStartArenaMatch = onStartArenaMatch,
                        onStartPassAndPlay = onStartPassAndPlay,
                        onStartLuckyShot = onStartLuckyShot,
                        onClaimDailyBonus = onClaimDailyBonus,
                        onOpenChest = onOpenChest
                    )
                    HomeTab.ARSENAL -> ArsenalScreen(
                        profile = profile,
                        onUnlockOrEquipStriker = onUnlockOrEquipStriker,
                        onUpgradeStriker = onUpgradeStriker,
                        onUnlockOrEquipPuck = onUnlockOrEquipPuck,
                        onUnlockOrEquipBoard = onUnlockOrEquipBoard
                    )
                    HomeTab.MISSIONS -> MissionsAndPassScreen(
                        profile = profile,
                        onClaimMission = onClaimMission
                    )
                    HomeTab.PROFILE -> ProfileAndLeaderboardScreen(
                        profile = profile,
                        accountEmail = accountEmail,
                        onSelectAvatar = onSelectAvatar,
                        onSaveName = onSaveName,
                        onSignOut = onSignOut
                    )
                }
            }
        }
    }
}

@Composable
private fun DispoolTopBar(
    profile: PlayerProfile,
    hasUpdateBadge: Boolean,
    onProfileClick: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onProfileClick)
                .padding(end = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(profile.avatar.bgHex))
                    .border(2.dp, Color(profile.avatar.ringHex), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(profile.avatar.code, color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = TournamentGold
                )
                Text(
                    text = "${profile.trophies} Trophies",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CurrencyPill(
                icon = Icons.Default.MonetizationOn,
                value = "${profile.coins}",
                tint = TournamentGold
            )
            CurrencyPill(
                icon = Icons.Default.Diamond,
                value = "${profile.gems}",
                tint = Color(0xFF64DFDF)
            )
            IconButton(
                onClick = onOpenRules,
                modifier = Modifier.testTag("lobby_rules_button")
            ) {
                Icon(Icons.Default.HelpOutline, contentDescription = stringResource(R.string.btn_rules))
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("lobby_settings_button")
            ) {
                Box {
                    Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.btn_settings))
                    if (hasUpdateBadge) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(EmeraldGlow)
                                .border(1.dp, EspressoDark, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateNotificationBanner(
    update: AppReleaseInfo,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = WalnutElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TournamentGold.copy(alpha = 0.75f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp)
            .testTag("in_app_update_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(TournamentGold.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = "Update available",
                    tint = TournamentGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Update Available • v${update.latestVersionName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = TournamentGold,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${update.apkSizeLabel} — Tap to update now",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                color = TournamentGold,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "Update",
                    style = MaterialTheme.typography.labelMedium,
                    color = DeepGoldText,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun CurrencyPill(icon: ImageVector, value: String, tint: Color) {
    Surface(
        color = WalnutContainer,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PlayArenaTab(
    profile: PlayerProfile,
    liveNowMs: Long,
    isRewardedAdReady: Boolean,
    onWatchAdForCoins: () -> Unit,
    onStartArenaMatch: (GameMode, ArenaTier) -> Unit,
    onStartPassAndPlay: (GameMode) -> Unit,
    onStartLuckyShot: (Boolean) -> Unit,
    onClaimDailyBonus: () -> Unit,
    onOpenChest: (Int) -> Unit
) {
    var selectedMode by rememberSaveable { mutableStateOf(GameMode.DISC_POOL) }
    var selectedArena by rememberSaveable { mutableStateOf(ArenaTier.KOLKATA_CLUB) }
    val todayKey = DailyClock.localDayKey(liveNowMs)
    val dailyBonusAvailable = profile.lastDailyBonusClaimDay < todayKey
    val dailyLuckyShotAvailable = profile.lastFreeLuckyShotDay < todayKey
    val resetCountdown = DailyClock.formatCountdown(DailyClock.millisUntilNextLocalMidnight(liveNowMs))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.5.dp, TournamentGold.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_carrom_lobby_hero),
                contentDescription = stringResource(R.string.lobby_hero_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(EspressoDark.copy(alpha = 0.9f), Color.Transparent)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(16.dp)
            ) {
                Surface(
                    color = TournamentGold,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = profile.league.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGoldText,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Dispool Championship",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = "Equipped: ${profile.equippedStriker.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TournamentGold
                )
            }
        }

        // Daily Bonus & Lucky Shot Row (strictly once per day with live countdown)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onClaimDailyBonus,
                color = WalnutContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (dailyBonusAvailable) TournamentGold.copy(alpha = 0.75f) else TournamentGold.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .testTag("daily_bonus_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CardGiftcard,
                        contentDescription = null,
                        tint = if (dailyBonusAvailable) TournamentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (dailyBonusAvailable) "Daily Reward" else "Claimed Today",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (dailyBonusAvailable) TournamentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (dailyBonusAvailable) "+500 Coins • +5 Gems" else "Next: $resetCountdown",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dailyBonusAvailable) EmeraldGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Surface(
                onClick = { onStartLuckyShot(false) },
                color = WalnutContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (dailyLuckyShotAvailable) RubyQueen.copy(alpha = 0.75f) else RubyQueen.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .testTag("lucky_shot_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CenterFocusStrong,
                        contentDescription = null,
                        tint = if (dailyLuckyShotAvailable) RubyQueen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Lucky Shot",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (dailyLuckyShotAvailable) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (dailyLuckyShotAvailable) "1 Free Daily" else "Next: $resetCountdown",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dailyLuckyShotAvailable) EmeraldGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Watch Rewarded Ad for Free Coins & Gems
        Surface(
            onClick = onWatchAdForCoins,
            color = WalnutElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("watch_ad_coins_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = null,
                        tint = EmeraldGlow,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Watch Ad • Free Rewards",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Text(
                            text = "+500 Coins & +5 Gems",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldGlow
                        )
                    }
                }
                Surface(
                    color = if (isRewardedAdReady) EmeraldGlow else WalnutContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (isRewardedAdReady) "WATCH" else "LOADING",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isRewardedAdReady) DeepGoldText else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Game Mode Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                GameMode.DISC_POOL to "Disc Pool",
                GameMode.CLASSIC_CARROM to "Carrom",
                GameMode.FREESTYLE to "Freestyle"
            ).forEach { (mode, label) ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { selectedMode = mode },
                    label = {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        .testTag("mode_${mode.name.lowercase()}")
                )
            }
        }

        // Arena Carousel
        Text(
            text = "Select Arena",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            items(ArenaTier.entries) { arena ->
                val isSelected = selectedArena == arena
                val locked = profile.trophies < arena.requiredTrophies
                Card(
                    modifier = Modifier
                        .width(166.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { selectedArena = arena }
                        .testTag("arena_${arena.id}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) WalnutElevated else WalnutContainer
                    ),
                    border = BorderStroke(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) TournamentGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    ),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(arena.boardTheme.surfaceMidHex))
                                    .border(3.dp, Color(arena.boardTheme.frameMidHex), RoundedCornerShape(8.dp))
                            )
                            if (locked) {
                                Icon(Icons.Default.Lock, null, tint = RubyQueen, modifier = Modifier.size(18.dp))
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.EmojiEvents, null, tint = TournamentGold, modifier = Modifier.size(14.dp))
                                    Text("+${arena.trophyReward}", style = MaterialTheme.typography.labelSmall, color = TournamentGold)
                                }
                            }
                        }
                        Text(
                            text = arena.city,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isSelected) TournamentGold else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = arena.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = MahoganySurface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (locked) "Need ${arena.requiredTrophies} Trophies" else "Prize: ${arena.prizePool} Coins",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (locked) RubyQueen else EmeraldGlow,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Play Arena & Pass & Play CTAs
        Button(
            onClick = { onStartArenaMatch(selectedMode, selectedArena) },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("play_match_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = TournamentGold,
                contentColor = DeepGoldText
            ),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Play ${selectedArena.city} (${selectedArena.entryFee} Coins)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedButton(
            onClick = { onStartPassAndPlay(selectedMode) },
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("pass_and_play_button")
        ) {
            Icon(Icons.Default.Group, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Pass & Play (2P Offline)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // 4 Victory Chest Slots
        Text(
            text = "Victory Chests (${profile.chestSlots.size}/4)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (slotIdx in 0..3) {
                val chest = profile.chestSlots.firstOrNull { it.slotIndex == slotIdx }
                Surface(
                    onClick = { if (chest != null) onOpenChest(slotIdx) },
                    enabled = chest != null,
                    color = if (chest != null) WalnutElevated else WalnutContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (chest != null) Color(chest.tier.accentHex) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(74.dp)
                        .testTag("chest_slot_$slotIdx")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (chest != null) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = chest.tier.title,
                                tint = Color(chest.tier.accentHex),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "OPEN",
                                style = MaterialTheme.typography.labelSmall,
                                color = TournamentGold,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Casino,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Empty",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
