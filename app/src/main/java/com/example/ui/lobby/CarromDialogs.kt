package com.example.ui.lobby

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppReleaseInfo
import com.example.game.ChestRewardResult
import com.example.game.MatchSettings
import com.example.ui.theme.DeepGoldText
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MahoganySurface
import com.example.ui.theme.TournamentGold
import com.example.ui.theme.WalnutContainer

@Composable
fun ChestRewardDialog(
    reward: ChestRewardResult,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WalnutContainer,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(reward.tier.accentHex).copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        tint = Color(reward.tier.accentHex),
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${reward.tier.title} Opened!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TournamentGold,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MahoganySurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TournamentGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MonetizationOn, null, tint = TournamentGold)
                            Spacer(Modifier.width(6.dp))
                            Text("+${reward.coinsEarned}", style = MaterialTheme.typography.titleLarge, color = TournamentGold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Diamond, null, tint = Color(0xFF64DFDF))
                            Spacer(Modifier.width(6.dp))
                            Text("+${reward.gemsEarned}", style = MaterialTheme.typography.titleLarge, color = Color(0xFF64DFDF))
                        }
                    }
                }
                Text(
                    text = reward.bonusStrikerTip,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TournamentGold,
                    contentColor = DeepGoldText
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Collect", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun CarromRulesDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WalnutContainer,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "How to Play Dispool",
                style = MaterialTheme.typography.headlineMedium,
                color = TournamentGold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RuleSection(
                    title = "1. Striker & Slingshot Aim",
                    body = "Slide the striker along your baseline. Pull back on the striker to aim & adjust power, then release to shoot before the turn timer runs out!"
                )
                RuleSection(
                    title = "2. Disc Pool & Classic Carrom",
                    body = "In Disc Pool, sink all 9 of your pucks first. In Classic Carrom, pocketing the Red Queen requires sinking one of your pucks on the same or next shot to lock +3 bonus."
                )
                RuleSection(
                    title = "3. Freestyle & Lucky Shot",
                    body = "Freestyle awards 10 pts per puck and 50 pts for a covered Queen (first to 120 wins). Lucky Shot challenges you to land the Queen inside the golden bullseye!"
                )
                RuleSection(
                    title = "4. Upgrade Strikers & Arenas",
                    body = "Win Arena matches to earn Coins, Trophies, and Victory Chests. Upgrade your Striker in the Arsenal to boost Force, Aim guide length, and Turn Time!"
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("rules_close_button")
            ) {
                Text("Got It", color = TournamentGold, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun RuleSection(title: String, body: String) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun AppUpdateDialog(
    update: AppReleaseInfo,
    onUpdateNow: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!update.isForceUpdate) onDismiss() },
        containerColor = WalnutContainer,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(TournamentGold.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = TournamentGold,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = update.releaseTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TournamentGold,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MahoganySurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TournamentGold.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}  →  v${update.latestVersionName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldGlow,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = update.apkSizeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "What's New",
                    style = MaterialTheme.typography.labelLarge,
                    color = TournamentGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = update.releaseNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateNow,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TournamentGold,
                    contentColor = DeepGoldText
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("update_now_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Update Now", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = if (!update.isForceUpdate) {
            {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("update_later_button")
                ) {
                    Text("Later", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else null
    )
}

@Composable
fun CarromSettingsDialog(
    settings: MatchSettings,
    accountEmail: String?,
    availableUpdate: AppReleaseInfo? = null,
    onSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onAimGuideChange: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit = {},
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WalnutContainer,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.btn_settings),
                style = MaterialTheme.typography.headlineMedium,
                color = TournamentGold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingToggleRow(
                    label = stringResource(R.string.settings_sound),
                    checked = settings.soundEnabled,
                    onCheckedChange = onSoundChange,
                    testTag = "setting_sound_switch"
                )
                SettingToggleRow(
                    label = stringResource(R.string.settings_haptics),
                    checked = settings.hapticsEnabled,
                    onCheckedChange = onHapticsChange,
                    testTag = "setting_haptics_switch"
                )
                SettingToggleRow(
                    label = stringResource(R.string.settings_aim_guide),
                    checked = settings.aimGuideEnabled,
                    onCheckedChange = onAimGuideChange,
                    testTag = "setting_aim_guide_switch"
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                if (!accountEmail.isNullOrBlank()) {
                    Text(
                        text = "Signed in as $accountEmail",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Dispool v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onCheckForUpdates,
                    border = BorderStroke(
                        1.dp,
                        if (availableUpdate != null) EmeraldGlow else TournamentGold.copy(alpha = 0.55f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_check_update_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = if (availableUpdate != null) EmeraldGlow else TournamentGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (availableUpdate != null) {
                            "Update Available (v${availableUpdate.latestVersionName})"
                        } else {
                            "Check for Updates"
                        },
                        color = if (availableUpdate != null) EmeraldGlow else TournamentGold,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, TournamentGold.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = TournamentGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out", color = TournamentGold, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("settings_close_button")
            ) {
                Text("Done", color = TournamentGold, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = WalnutContainer,
                checkedTrackColor = TournamentGold
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
