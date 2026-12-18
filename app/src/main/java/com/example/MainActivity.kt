package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ads.AdMobManager
import com.example.data.AppUpdateRepository
import com.example.data.FirestoreProfileRepository
import com.example.data.SettingsRepository
import com.example.game.CarromViewModel
import com.example.game.GameFeedbackEvent
import com.example.game.GameMode
import com.example.game.OpponentType
import com.example.game.ProfileUiState
import com.example.game.TurnPhase
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutWithCleanup
import com.example.ui.game.CarromGameScreen
import com.example.ui.lobby.AppUpdateDialog
import com.example.ui.lobby.CarromRulesDialog
import com.example.ui.lobby.CarromSettingsDialog
import com.example.ui.lobby.ChestRewardDialog
import com.example.ui.lobby.DispoolHomeScreen
import com.example.ui.theme.CarromClubTheme
import com.example.ui.theme.DeepGoldText
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.MahoganySurface
import com.example.ui.theme.TournamentGold
import com.example.ui.theme.WalnutContainer
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {

    private lateinit var adMobManager: AdMobManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        adMobManager = AdMobManager(applicationContext).apply { initialize() }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            CarromClubTheme {
                DispoolRootApp(
                    activity = this,
                    adMobManager = adMobManager
                )
            }
        }
    }
}

@Composable
private fun DispoolRootApp(
    activity: ComponentActivity,
    adMobManager: AdMobManager,
    auth: FirebaseAuth = Firebase.auth
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener transitions automatically */ })
    } else {
        key(user.uid) {
            AuthenticatedDispoolApp(
                activity = activity,
                adMobManager = adMobManager,
                currentUserId = user.uid,
                accountEmail = user.email,
                defaultDisplayName = user.displayName
            )
        }
    }
}

@Composable
private fun AuthenticatedDispoolApp(
    activity: ComponentActivity,
    adMobManager: AdMobManager,
    currentUserId: String,
    accountEmail: String?,
    defaultDisplayName: String?
) {
    val vm: CarromViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CarromViewModel(
                    settingsRepo = SettingsRepository(app.applicationContext),
                    profileRepo = FirestoreProfileRepository(db),
                    currentUserId = currentUserId,
                    defaultDisplayName = defaultDisplayName,
                    updateRepo = AppUpdateRepository(db)
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val handleSignOut: () -> Unit = {
        signOutWithCleanup(
            credentialManager = credentialManager,
            scope = scope,
            onBeforeSignOut = { vm.cancelActiveJobsForSignOut() }
        )
    }

    val profileState by vm.profileState.collectAsStateWithLifecycle()

    when (val state = profileState) {
        is ProfileUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(EspressoDark, MahoganySurface, EspressoDark)))
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = TournamentGold,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Unlocking your private Dispool vault…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TournamentGold
                    )
                }
            }
        }

        is ProfileUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(EspressoDark, MahoganySurface, EspressoDark)))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = WalnutContainer),
                    border = BorderStroke(1.dp, TournamentGold.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.widthIn(max = 460.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Unable to Open Private Vault",
                            style = MaterialTheme.typography.titleLarge,
                            color = TournamentGold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { vm.retryProfileSync() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TournamentGold,
                                contentColor = DeepGoldText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Retry", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = handleSignOut,
                            border = BorderStroke(1.dp, TournamentGold.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Sign Out", color = TournamentGold)
                        }
                    }
                }
            }
        }

        is ProfileUiState.Ready -> {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val profile = state.profile
            val gameState by vm.gameState.collectAsStateWithLifecycle()
            val inMatch by vm.inMatch.collectAsStateWithLifecycle()
            val chestReward by vm.chestReward.collectAsStateWithLifecycle()
            val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
            val availableUpdate by vm.availableUpdate.collectAsStateWithLifecycle()
            val liveNowMs by vm.liveNowMs.collectAsStateWithLifecycle()
            val isAdSdkReady by adMobManager.isSdkReady.collectAsStateWithLifecycle()
            val isRewardedAdReady by adMobManager.isRewardedReady.collectAsStateWithLifecycle()

            var showRules by rememberSaveable { mutableStateOf(false) }
            var showSettings by rememberSaveable { mutableStateOf(false) }
            var showUpdateDialog by rememberSaveable { mutableStateOf(false) }
            var autoPromptedVersionCode by rememberSaveable { mutableStateOf<Int?>(null) }
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(availableUpdate, inMatch) {
                val update = availableUpdate
                if (update != null && !inMatch && autoPromptedVersionCode != update.latestVersionCode) {
                    autoPromptedVersionCode = update.latestVersionCode
                    showUpdateDialog = true
                }
            }

            LaunchedEffect(toastMessage) {
                val msg = toastMessage
                if (msg != null) {
                    snackbarHostState.showSnackbar(msg)
                    vm.clearToast()
                }
            }

            val haptics = LocalHapticFeedback.current
            LaunchedEffect(vm, settings.hapticsEnabled) {
                vm.feedbackEvents.collect { event ->
                    if (!settings.hapticsEnabled) return@collect
                    when (event) {
                        GameFeedbackEvent.ShotFired ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        GameFeedbackEvent.PuckPocketed,
                        GameFeedbackEvent.FoulCommitted,
                        GameFeedbackEvent.MatchWon ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (inMatch) {
                    CarromGameScreen(
                        gameState = gameState,
                        profile = profile,
                        settings = settings,
                        onBackToLobby = {
                            if (gameState.turnPhase == TurnPhase.MATCH_OVER) {
                                adMobManager.maybeShowInterstitial(activity) {
                                    vm.exitToLobby()
                                }
                            } else {
                                vm.exitToLobby()
                            }
                        },
                        onOpenRules = { showRules = true },
                        onToggleSound = { vm.setSoundEnabled(it) },
                        onSlideStriker = { vm.moveStrikerSlider(it) },
                        onAimUpdate = { vm.updateAimPull(it) },
                        onReleaseShot = { vm.releaseShot() },
                        onSendReaction = { vm.sendPlayerReaction(it) },
                        onWatchAdDoublePrize = {
                            adMobManager.showRewardedAd(
                                activity = activity,
                                onRewardEarned = { vm.doubleMatchPrize() },
                                onNotReady = { vm.notifyAdNotReady() }
                            )
                        },
                        onRematch = {
                            val launchRematch = {
                                when {
                                    gameState.mode == GameMode.LUCKY_SHOT -> vm.startLuckyShot(useGemsIfEmpty = true)
                                    gameState.arena != null -> vm.startArenaMatch(gameState.mode, gameState.arena!!)
                                    gameState.opponentType == OpponentType.PASS_AND_PLAY -> vm.startPassAndPlay(gameState.mode)
                                    else -> vm.exitToLobby()
                                }
                            }
                            adMobManager.maybeShowInterstitial(activity) {
                                launchRematch()
                            }
                        }
                    )
                } else {
                    DispoolHomeScreen(
                        profile = profile,
                        accountEmail = accountEmail,
                        availableUpdate = availableUpdate,
                        liveNowMs = liveNowMs,
                        isAdSdkReady = isAdSdkReady,
                        isRewardedAdReady = isRewardedAdReady,
                        onOpenUpdateDialog = { showUpdateDialog = true },
                        onWatchAdForCoins = {
                            adMobManager.showRewardedAd(
                                activity = activity,
                                onRewardEarned = { vm.grantWatchAdCoinsReward() },
                                onNotReady = { vm.notifyAdNotReady() }
                            )
                        },
                        onOpenRules = { showRules = true },
                        onOpenSettings = { showSettings = true },
                        onStartArenaMatch = { mode, arena -> vm.startArenaMatch(mode, arena) },
                        onStartPassAndPlay = { mode -> vm.startPassAndPlay(mode) },
                        onStartLuckyShot = { useGems -> vm.startLuckyShot(useGems) },
                        onClaimDailyBonus = { vm.claimDailyBonus() },
                        onOpenChest = { slotIdx -> vm.openChest(slotIdx) },
                        onUnlockOrEquipStriker = { vm.unlockOrEquipStriker(it) },
                        onUpgradeStriker = { vm.upgradeStriker(it) },
                        onUnlockOrEquipPuck = { vm.unlockOrEquipPuckSkin(it) },
                        onUnlockOrEquipBoard = { vm.unlockOrEquipBoardTheme(it) },
                        onClaimMission = { vm.claimMission(it) },
                        onSelectAvatar = { vm.setAvatar(it) },
                        onSaveName = { vm.setPlayerName(it) },
                        onSignOut = handleSignOut
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 136.dp)
                )
            }

            if (showRules) {
                CarromRulesDialog(onDismiss = { showRules = false })
            }
            if (showSettings) {
                CarromSettingsDialog(
                    settings = settings,
                    accountEmail = accountEmail,
                    availableUpdate = availableUpdate,
                    onSoundChange = { vm.setSoundEnabled(it) },
                    onHapticsChange = { vm.setHapticsEnabled(it) },
                    onAimGuideChange = { vm.setAimGuideEnabled(it) },
                    onCheckForUpdates = {
                        showSettings = false
                        vm.checkForUpdatesManually {
                            showUpdateDialog = true
                        }
                    },
                    onSignOut = {
                        showSettings = false
                        handleSignOut()
                    },
                    onDismiss = { showSettings = false }
                )
            }
            val updateInfo = availableUpdate
            if (showUpdateDialog && updateInfo != null) {
                AppUpdateDialog(
                    update = updateInfo,
                    onUpdateNow = {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo.downloadUrl))
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            // Fallback if no browser is installed
                        }
                    },
                    onDismiss = { showUpdateDialog = false }
                )
            }
            val reward = chestReward
            if (reward != null) {
                ChestRewardDialog(
                    reward = reward,
                    onDismiss = { vm.dismissChestReward() }
                )
            }
        }
    }
}
