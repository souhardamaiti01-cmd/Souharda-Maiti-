package com.example.game

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.audio.CarromSoundEngine
import com.example.data.AppReleaseInfo
import com.example.data.AppUpdateRepository
import com.example.data.FirestoreProfileRepository
import com.example.data.SettingsRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

sealed interface GameFeedbackEvent {
    data object ShotFired : GameFeedbackEvent
    data object PuckPocketed : GameFeedbackEvent
    data object FoulCommitted : GameFeedbackEvent
    data object MatchWon : GameFeedbackEvent
}

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Ready(val profile: PlayerProfile) : ProfileUiState
    data class Error(val message: String) : ProfileUiState
}

class CarromViewModel(
    private val settingsRepo: SettingsRepository,
    private val profileRepo: FirestoreProfileRepository,
    private val currentUserId: String,
    private val defaultDisplayName: String?,
    private val updateRepo: AppUpdateRepository? = null
) : ViewModel() {

    private val soundEngine = CarromSoundEngine()

    val settings: StateFlow<MatchSettings> = settingsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MatchSettings()
    )

    private val _initError = MutableStateFlow<String?>(null)

    val profileState: StateFlow<ProfileUiState> = profileRepo.observeProfile(currentUserId)
        .map { loaded ->
            if (loaded != null) {
                ProfileUiState.Ready(loaded)
            } else {
                val err = _initError.value
                if (err != null) ProfileUiState.Error(err) else ProfileUiState.Loading
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing player profile", rootError)
            emit(ProfileUiState.Error(rootError.localizedMessage ?: "Failed to load your private profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ProfileUiState.Loading
        )

    val profile: StateFlow<PlayerProfile> = profileState
        .map { state -> (state as? ProfileUiState.Ready)?.profile ?: PlayerProfile() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = PlayerProfile()
        )

    private val _gameState = MutableStateFlow(CarromGameState())
    val gameState: StateFlow<CarromGameState> = _gameState.asStateFlow()

    private val _inMatch = MutableStateFlow(false)
    val inMatch: StateFlow<Boolean> = _inMatch.asStateFlow()

    private val _chestReward = MutableStateFlow<ChestRewardResult?>(null)
    val chestReward: StateFlow<ChestRewardResult?> = _chestReward.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val availableUpdate: StateFlow<AppReleaseInfo?> = (
        updateRepo?.observeReleaseUpdate() ?: flowOf(null)
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null
    )

    val liveNowMs: StateFlow<Long> = flow {
        while (true) {
            emit(profileRepo.currentServerNowMs())
            delay(1000L)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = profileRepo.currentServerNowMs()
    )

    private val _feedbackEvents = MutableSharedFlow<GameFeedbackEvent>(extraBufferCapacity = 16)
    val feedbackEvents: SharedFlow<GameFeedbackEvent> = _feedbackEvents.asSharedFlow()

    private var simulationJob: Job? = null
    private var aiJob: Job? = null
    private var timerJob: Job? = null
    private var luckyVariant = 0

    init {
        ensureProfileSetup()
    }

    fun retryProfileSync() {
        _initError.value = null
        ensureProfileSetup()
    }

    private fun ensureProfileSetup() {
        viewModelScope.launch {
            val result = profileRepo.ensureProfileInitialized(currentUserId, defaultDisplayName)
            result.onSuccess { isNewUser ->
                val todayKey = DailyClock.localDayKey(profileRepo.currentServerNowMs())
                mutateProfile { p ->
                    val shouldResetMissions = p.lastDailyMissionsDay < todayKey &&
                        (p.lastDailyMissionsDay == 0L || p.missions.any { it.progress > 0 || it.claimed })
                    val expectedLucky = if (p.lastFreeLuckyShotDay < todayKey) 1 else 0
                    if (shouldResetMissions || p.luckyShotsRemaining != expectedLucky || p.lastDailyMissionsDay < todayKey) {
                        p.copy(
                            missions = if (shouldResetMissions) PlayerProfile.defaultMissions() else p.missions,
                            lastDailyMissionsDay = todayKey,
                            luckyShotsRemaining = expectedLucky
                        )
                    } else {
                        p
                    }
                }
                if (isNewUser) {
                    _toastMessage.value = "Welcome to Dispool! +1000 Starter Coins added!"
                }
            }.onFailure { err ->
                _initError.value = err.localizedMessage ?: "Unable to initialize your private profile."
            }
        }
    }

    fun cancelActiveJobsForSignOut() {
        simulationJob?.cancel()
        aiJob?.cancel()
        timerJob?.cancel()
        _inMatch.value = false
    }

    private suspend fun mutateProfile(transform: (PlayerProfile) -> PlayerProfile) {
        val res = profileRepo.updateProfile(currentUserId, defaultDisplayName, transform)
        res.onFailure {
            _toastMessage.value = "Sync failed. Check connection and try again."
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun dismissChestReward() {
        _chestReward.value = null
    }

    fun startArenaMatch(mode: GameMode, arena: ArenaTier) {
        val prof = profile.value
        if (prof.trophies < arena.requiredTrophies) {
            _toastMessage.value = "Need ${arena.requiredTrophies} Trophies to unlock ${arena.city}!"
            return
        }
        if (prof.coins < arena.entryFee) {
            _toastMessage.value = "Not enough coins! Claim Daily Bonus or play Pass & Play."
            return
        }

        viewModelScope.launch {
            mutateProfile { it.copy(coins = (it.coins - arena.entryFee).coerceAtLeast(0)) }
        }

        launchBoardMatch(
            mode = mode,
            opponentType = OpponentType.VS_AI,
            difficulty = arena.botDifficulty,
            arena = arena,
            boardTheme = arena.boardTheme
        )
    }

    fun startPassAndPlay(mode: GameMode) {
        launchBoardMatch(
            mode = mode,
            opponentType = OpponentType.PASS_AND_PLAY,
            difficulty = BotDifficulty.CLUB_PRO,
            arena = null,
            boardTheme = profile.value.equippedBoardTheme
        )
    }

    fun startLuckyShot(@Suppress("UNUSED_PARAMETER") useGemsIfEmpty: Boolean = false) {
        val prof = profile.value
        val nowMs = profileRepo.currentServerNowMs()
        val todayKey = DailyClock.localDayKey(nowMs)
        if (prof.lastFreeLuckyShotDay >= todayKey) {
            val remaining = DailyClock.formatCountdown(DailyClock.millisUntilNextLocalMidnight(nowMs))
            _toastMessage.value = "Daily Lucky Shot used! Next chance in $remaining"
            return
        }

        viewModelScope.launch {
            mutateProfile { p ->
                if (p.lastFreeLuckyShotDay >= todayKey) p
                else p.copy(
                    luckyShotsRemaining = 0,
                    lastFreeLuckyShotDay = todayKey
                )
            }
        }

        simulationJob?.cancel()
        aiJob?.cancel()
        timerJob?.cancel()

        val (setupPucks, targetCenter) = CarromPhysics.createLuckyShotSetup(luckyVariant++)
        val profNow = profile.value
        val striker = profNow.equippedStriker
        val strikerLvl = profNow.strikerLevels[striker] ?: 1
        val (safeX, clear) = CarromPhysics.findFreeStrikerX(0.5f, PlayerTurn.PLAYER_ONE, setupPucks)

        _gameState.value = CarromGameState(
            mode = GameMode.LUCKY_SHOT,
            opponentType = OpponentType.PASS_AND_PLAY,
            arena = null,
            boardTheme = profNow.equippedBoardTheme,
            puckSkin = profNow.equippedPuckSkin,
            strikerSkin = striker,
            strikerLevel = strikerLvl,
            pucks = setupPucks,
            striker = CarromBoardConfig.createDefaultStriker(PlayerTurn.PLAYER_ONE, safeX),
            currentTurn = PlayerTurn.PLAYER_ONE,
            turnPhase = TurnPhase.AIMING,
            strikerSliderX = safeX,
            canPlaceStriker = clear,
            luckyTargetCenter = targetCenter,
            turnTimeRemaining = 30f,
            turnTimeMax = 30f,
            bannerMessage = "Land the Red Queen inside the Golden Target!"
        )
        _inMatch.value = true
    }

    private fun launchBoardMatch(
        mode: GameMode,
        opponentType: OpponentType,
        difficulty: BotDifficulty,
        arena: ArenaTier?,
        boardTheme: BoardTheme
    ) {
        simulationJob?.cancel()
        aiJob?.cancel()
        timerJob?.cancel()

        val prof = profile.value
        val striker = prof.equippedStriker
        val strikerLvl = prof.strikerLevels[striker] ?: 1
        val turnMax = CarromBoardConfig.turnSecondsForTimeStat(striker.effectiveTime(strikerLvl))

        val initialPucks = CarromPhysics.createInitialRack().let { rack ->
            if (mode == GameMode.DISC_POOL) rack.filter { it.type != PuckType.QUEEN } else rack
        }
        val (safeX, clear) = CarromPhysics.findFreeStrikerX(0.5f, PlayerTurn.PLAYER_ONE, initialPucks)

        _gameState.value = CarromGameState(
            mode = mode,
            opponentType = opponentType,
            difficulty = difficulty,
            arena = arena,
            boardTheme = boardTheme,
            puckSkin = prof.equippedPuckSkin,
            strikerSkin = striker,
            strikerLevel = strikerLvl,
            pucks = initialPucks,
            striker = CarromBoardConfig.createDefaultStriker(PlayerTurn.PLAYER_ONE, safeX),
            currentTurn = PlayerTurn.PLAYER_ONE,
            turnPhase = TurnPhase.AIMING,
            queenState = QueenState.ON_BOARD,
            strikerSliderX = safeX,
            canPlaceStriker = clear,
            turnTimeRemaining = turnMax,
            turnTimeMax = turnMax,
            bannerMessage = "Break the rack!"
        )
        _inMatch.value = true
        startTurnTimerIfNeeded()
    }

    private fun startTurnTimerIfNeeded() {
        timerJob?.cancel()
        val state = _gameState.value
        if (state.opponentType != OpponentType.VS_AI || state.mode == GameMode.LUCKY_SHOT) return
        if (state.turnPhase != TurnPhase.AIMING) return

        timerJob = viewModelScope.launch {
            while (true) {
                delay(100L)
                val cur = _gameState.value
                if (cur.turnPhase != TurnPhase.AIMING) break
                val nextTime = cur.turnTimeRemaining - 0.1f
                if (nextTime <= 0f) {
                    val nextTurn = if (cur.currentTurn == PlayerTurn.PLAYER_ONE) PlayerTurn.PLAYER_TWO else PlayerTurn.PLAYER_ONE
                    val (safeX, clear) = CarromPhysics.findFreeStrikerX(0.5f, nextTurn, cur.pucks)
                    val nextPhase = if (nextTurn == PlayerTurn.PLAYER_TWO) TurnPhase.AI_THINKING else TurnPhase.AIMING
                    _gameState.update {
                        it.copy(
                            currentTurn = nextTurn,
                            turnPhase = nextPhase,
                            striker = CarromBoardConfig.createDefaultStriker(nextTurn, safeX),
                            strikerSliderX = safeX,
                            canPlaceStriker = clear,
                            aimPullVector = null,
                            turnTimeRemaining = it.turnTimeMax,
                            bannerMessage = "Time's up! Turn switched"
                        )
                    }
                    if (nextPhase == TurnPhase.AI_THINKING) {
                        scheduleAiTurn()
                    }
                    break
                } else {
                    _gameState.update { it.copy(turnTimeRemaining = nextTime) }
                }
            }
        }
    }

    fun exitToLobby() {
        simulationJob?.cancel()
        aiJob?.cancel()
        timerJob?.cancel()
        _inMatch.value = false
    }

    fun moveStrikerSlider(targetX: Float) {
        val state = _gameState.value
        if (state.turnPhase != TurnPhase.AIMING) return
        if (state.opponentType == OpponentType.VS_AI && state.currentTurn == PlayerTurn.PLAYER_TWO) return

        val clamped = targetX.coerceIn(
            CarromBoardConfig.BASELINE_MIN_X,
            CarromBoardConfig.BASELINE_MAX_X
        )
        val y = CarromBoardConfig.baselineYFor(state.currentTurn)
        val clear = CarromPhysics.isPositionClear(clamped, y, CarromBoardConfig.STRIKER_RADIUS, state.pucks)

        _gameState.update { cur ->
            cur.copy(
                strikerSliderX = clamped,
                canPlaceStriker = clear,
                striker = cur.striker.copy(x = clamped, y = y, vx = 0f, vy = 0f, isPocketed = false)
            )
        }
    }

    fun updateAimPull(pullVector: Vec2?) {
        val state = _gameState.value
        if (state.turnPhase != TurnPhase.AIMING) return
        if (!state.canPlaceStriker) {
            _gameState.update { it.copy(aimPullVector = null) }
            return
        }
        _gameState.update { it.copy(aimPullVector = pullVector) }
    }

    fun releaseShot() {
        val state = _gameState.value
        if (state.turnPhase != TurnPhase.AIMING || !state.canPlaceStriker) {
            _gameState.update { it.copy(aimPullVector = null) }
            return
        }
        val pull = state.aimPullVector ?: return
        val pullLen = pull.length()
        if (pullLen < CarromBoardConfig.MIN_SHOT_PULL) {
            _gameState.update { it.copy(aimPullVector = null) }
            return
        }

        val powerFraction = (pullLen / CarromBoardConfig.MAX_PULL_DISTANCE).coerceIn(0f, 1f)
        val dir = Vec2(-pull.x, -pull.y).normalized()
        val forceStat = state.strikerSkin.effectiveForce(state.strikerLevel)
        val maxSpeed = CarromBoardConfig.maxSpeedForForce(forceStat)
        val curvedSpeed = (powerFraction * powerFraction * 0.65f + powerFraction * 0.35f) * maxSpeed

        launchShot(Vec2(dir.x * curvedSpeed, dir.y * curvedSpeed))
    }

    fun sendPlayerReaction(text: String) {
        val cur = _gameState.value
        val isP1 = cur.opponentType == OpponentType.VS_AI || cur.currentTurn == PlayerTurn.PLAYER_ONE
        viewModelScope.launch {
            if (isP1) {
                _gameState.update { it.copy(p1Reaction = text) }
                delay(2200L)
                _gameState.update { if (it.p1Reaction == text) it.copy(p1Reaction = null) else it }
            } else {
                _gameState.update { it.copy(p2Reaction = text) }
                delay(2200L)
                _gameState.update { if (it.p2Reaction == text) it.copy(p2Reaction = null) else it }
            }
        }
    }

    private fun triggerBotReaction(text: String) {
        if (_gameState.value.opponentType != OpponentType.VS_AI) return
        viewModelScope.launch {
            _gameState.update { it.copy(p2Reaction = text) }
            delay(2000L)
            _gameState.update { if (it.p2Reaction == text) it.copy(p2Reaction = null) else it }
        }
    }

    private fun launchShot(velocity: Vec2) {
        timerJob?.cancel()
        if (settings.value.soundEnabled) {
            soundEngine.playClack(0.6f)
        }
        _feedbackEvents.tryEmit(GameFeedbackEvent.ShotFired)

        _gameState.update { cur ->
            cur.copy(
                striker = cur.striker.copy(vx = velocity.x, vy = velocity.y, isPocketed = false),
                turnPhase = TurnPhase.SHOOTING,
                aimPullVector = null,
                bannerMessage = null,
                pocketedThisTurn = emptyList()
            )
        }

        simulationJob?.cancel()
        simulationJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            var restFrames = 0

            while (true) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0.008f, 0.025f)
                lastTimeNs = nowNs

                val current = _gameState.value
                val step = CarromPhysics.step(current.pucks, current.striker, dt)

                if (settings.value.soundEnabled) {
                    if (step.maxCollisionIntensity > 0.05f) {
                        soundEngine.playClack(step.maxCollisionIntensity)
                    } else if (step.wallHitIntensity > 0.08f) {
                        soundEngine.playWallHit(step.wallHitIntensity)
                    }
                    if (step.newlyPocketed.isNotEmpty()) {
                        soundEngine.playPocket()
                    }
                }

                if (step.newlyPocketed.isNotEmpty()) {
                    val hasStrikerFoul = step.newlyPocketed.any { it.first.type == PuckType.STRIKER }
                    _feedbackEvents.tryEmit(
                        if (hasStrikerFoul) GameFeedbackEvent.FoulCommitted else GameFeedbackEvent.PuckPocketed
                    )
                }

                val newAnims = step.newlyPocketed.map { (puck, pocket) ->
                    PocketAnim(
                        id = puck.id,
                        type = puck.type,
                        x = puck.x,
                        y = puck.y,
                        targetPocket = pocket,
                        progress = 0f
                    )
                }
                val newParticles = step.newlyPocketed.flatMap { (puck, pocket) ->
                    val pColor = when (puck.type) {
                        PuckType.QUEEN -> 0xFFD93044
                        PuckType.STRIKER -> 0xFFFF5252
                        PuckType.WHITE -> current.puckSkin.p1BaseHex
                        PuckType.BLACK -> 0xFFE7B64C
                    }
                    List(10) { idx ->
                        val angle = idx * (2.0 * PI / 10.0)
                        val spd = 0.25f + Random.nextFloat() * 0.35f
                        PocketParticle(
                            x = pocket.x,
                            y = pocket.y,
                            vx = (cos(angle) * spd).toFloat(),
                            vy = (sin(angle) * spd).toFloat(),
                            colorHex = pColor,
                            life = 1f
                        )
                    }
                }

                val updatedAnims = (current.pocketAnims + newAnims)
                    .map { it.copy(progress = it.progress + dt * 3.8f) }
                    .filter { it.progress < 1f }

                val updatedParticles = (current.particles + newParticles)
                    .map {
                        it.copy(
                            x = it.x + it.vx * dt,
                            y = it.y + it.vy * dt,
                            life = it.life - dt * 2.4f
                        )
                    }
                    .filter { it.life > 0f }

                val newlyPocketedTypes = step.newlyPocketed.map { it.first.type }

                _gameState.update { cur ->
                    cur.copy(
                        pucks = step.pucks,
                        striker = step.striker,
                        pocketAnims = updatedAnims,
                        particles = updatedParticles,
                        pocketedThisTurn = cur.pocketedThisTurn + newlyPocketedTypes
                    )
                }

                if (!step.isMoving && updatedAnims.isEmpty() && updatedParticles.isEmpty()) {
                    restFrames++
                    if (restFrames >= 4) break
                } else {
                    restFrames = 0
                }
            }

            val preResolve = _gameState.value
            val p1SunkCount = if (preResolve.currentTurn == PlayerTurn.PLAYER_ONE) {
                preResolve.pocketedThisTurn.count { it != PuckType.STRIKER }
            } else 0

            var resolved = CarromRulesEngine.resolveTurn(preResolve)

            if (resolved.opponentType == OpponentType.VS_AI && resolved.turnPhase != TurnPhase.MATCH_OVER) {
                if (p1SunkCount >= 2) triggerBotReaction("Nice shot!")
                else if (preResolve.pocketedThisTurn.any { it == PuckType.STRIKER }) triggerBotReaction("Oops!")
            }

            if (resolved.turnPhase == TurnPhase.MATCH_OVER) {
                resolved = applyMatchCompletionRewards(resolved)
                _gameState.value = resolved
                if (settings.value.soundEnabled && resolved.winner == PlayerTurn.PLAYER_ONE) {
                    soundEngine.playWin()
                }
                _feedbackEvents.tryEmit(GameFeedbackEvent.MatchWon)
            } else {
                _gameState.value = resolved
                if (resolved.turnPhase == TurnPhase.AI_THINKING) {
                    scheduleAiTurn()
                } else {
                    startTurnTimerIfNeeded()
                }
            }
        }
    }

    private suspend fun applyMatchCompletionRewards(resolved: CarromGameState): CarromGameState {
        if (resolved.mode == GameMode.LUCKY_SHOT) {
            if (resolved.luckyPrizeCoins > 0 || resolved.luckyPrizeGems > 0) {
                mutateProfile { p ->
                    p.copy(
                        coins = p.coins + resolved.luckyPrizeCoins,
                        gems = p.gems + resolved.luckyPrizeGems,
                        xp = p.xp + 30
                    )
                }
            }
            return resolved
        }

        if (resolved.opponentType == OpponentType.PASS_AND_PLAY) {
            mutateProfile { p -> p.copy(xp = p.xp + 25) }
            return resolved
        }

        val arena = resolved.arena
        val won = resolved.winner == PlayerTurn.PLAYER_ONE
        val prize = if (won && arena != null) arena.prizePool else 0
        val trophyDelta = if (arena != null) {
            if (won) arena.trophyReward else -(arena.trophyReward / 2).coerceAtLeast(5)
        } else 0

        val awardedChest = if (won && arena != null) {
            when {
                arena.ordinal >= 4 -> ChestTier.CROWN
                arena.ordinal >= 2 -> ChestTier.GOLD
                else -> ChestTier.SILVER
            }
        } else null

        val p1QueenCovered = resolved.queenState == QueenState.COVERED_P1
        val p1PucksSunk = resolved.p1PocketedCount

        var addedChest = false
        mutateProfile { p ->
            val newStreak = if (won) p.currentWinStreak + 1 else 0
            val newChests = if (awardedChest != null && p.chestSlots.size < 4) {
                addedChest = true
                val usedIndices = p.chestSlots.map { it.slotIndex }.toSet()
                val nextIdx = (0..3).first { it !in usedIndices }
                p.chestSlots + ChestSlot(nextIdx, awardedChest, arena?.city ?: "Arena")
            } else {
                p.chestSlots
            }

            val updatedMissions = p.missions.map { m ->
                when (m.id) {
                    "puck_hunter" -> m.copy(progress = (m.progress + p1PucksSunk).coerceAtMost(m.target))
                    "arena_winner" -> if (won) m.copy(progress = (m.progress + 1).coerceAtMost(m.target)) else m
                    "queen_master" -> if (p1QueenCovered) m.copy(progress = (m.progress + 1).coerceAtMost(m.target)) else m
                    "freestyle_pro" -> if (resolved.mode == GameMode.FREESTYLE) m.copy(progress = (m.progress + 1).coerceAtMost(m.target)) else m
                    else -> m
                }
            }

            p.copy(
                coins = p.coins + prize,
                trophies = (p.trophies + trophyDelta).coerceAtLeast(0),
                xp = p.xp + if (won) 55 else 20,
                matchesPlayed = p.matchesPlayed + 1,
                matchesWon = p.matchesWon + if (won) 1 else 0,
                currentWinStreak = newStreak,
                bestWinStreak = maxOf(p.bestWinStreak, newStreak),
                totalPucksPocketed = p.totalPucksPocketed + p1PucksSunk,
                queensCovered = p.queensCovered + if (p1QueenCovered) 1 else 0,
                chestSlots = newChests,
                missions = updatedMissions
            )
        }

        return resolved.copy(
            coinsReward = prize,
            trophyDelta = trophyDelta,
            chestAwarded = if (addedChest) awardedChest else null
        )
    }

    private fun scheduleAiTurn() {
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            delay(700L)
            val state = _gameState.value
            if (state.turnPhase != TurnPhase.AI_THINKING) return@launch

            val plan = CarromAi.chooseShot(state)
            val startX = state.striker.x
            val steps = 12
            for (i in 1..steps) {
                val t = i.toFloat() / steps
                val interpX = startX + (plan.strikerX - startX) * t
                _gameState.update { cur ->
                    cur.copy(
                        strikerSliderX = interpX,
                        striker = cur.striker.copy(x = interpX, y = CarromBoardConfig.P2_BASELINE_Y)
                    )
                }
                delay(22L)
            }
            delay(280L)
            launchShot(plan.velocity)
        }
    }

    fun unlockOrEquipStriker(skin: StrikerSkin) {
        viewModelScope.launch {
            mutateProfile { p ->
                if (skin in p.unlockedStrikers) {
                    p.copy(equippedStriker = skin)
                } else if (p.coins >= skin.unlockCost) {
                    p.copy(
                        coins = p.coins - skin.unlockCost,
                        unlockedStrikers = p.unlockedStrikers + skin,
                        strikerLevels = p.strikerLevels + (skin to 1),
                        equippedStriker = skin
                    )
                } else {
                    _toastMessage.value = "Need ${skin.unlockCost} Coins to unlock ${skin.title}!"
                    p
                }
            }
        }
    }

    fun upgradeStriker(skin: StrikerSkin) {
        viewModelScope.launch {
            mutateProfile { p ->
                val curLvl = p.strikerLevels[skin] ?: 1
                if (curLvl >= 5) return@mutateProfile p
                val cost = skin.upgradeCost(curLvl)
                if (p.coins >= cost) {
                    p.copy(
                        coins = p.coins - cost,
                        strikerLevels = p.strikerLevels + (skin to (curLvl + 1)),
                        xp = p.xp + 35
                    )
                } else {
                    _toastMessage.value = "Need $cost Coins to upgrade!"
                    p
                }
            }
        }
    }

    fun unlockOrEquipPuckSkin(skin: PuckSkin) {
        viewModelScope.launch {
            mutateProfile { p ->
                if (skin in p.unlockedPucks) {
                    p.copy(equippedPuckSkin = skin)
                } else if (p.coins >= skin.unlockCost) {
                    p.copy(
                        coins = p.coins - skin.unlockCost,
                        unlockedPucks = p.unlockedPucks + skin,
                        equippedPuckSkin = skin
                    )
                } else {
                    _toastMessage.value = "Need ${skin.unlockCost} Coins!"
                    p
                }
            }
        }
    }

    fun unlockOrEquipBoardTheme(theme: BoardTheme) {
        viewModelScope.launch {
            mutateProfile { p ->
                if (theme in p.unlockedBoards) {
                    p.copy(equippedBoardTheme = theme)
                } else if (p.coins >= theme.unlockCost) {
                    p.copy(
                        coins = p.coins - theme.unlockCost,
                        unlockedBoards = p.unlockedBoards + theme,
                        equippedBoardTheme = theme
                    )
                } else {
                    _toastMessage.value = "Need ${theme.unlockCost} Coins!"
                    p
                }
            }
        }
    }

    fun openChest(slotIndex: Int) {
        val slot = profile.value.chestSlots.firstOrNull { it.slotIndex == slotIndex } ?: return
        val coins = Random.nextInt(slot.tier.minCoins, slot.tier.maxCoins + 1)
        val gems = slot.tier.gems
        val reward = ChestRewardResult(
            tier = slot.tier,
            coinsEarned = coins,
            gemsEarned = gems,
            bonusStrikerTip = "+${coins} Coins & +${gems} Gems added to your vault!"
        )
        viewModelScope.launch {
            mutateProfile { p ->
                p.copy(
                    coins = p.coins + coins,
                    gems = p.gems + gems,
                    xp = p.xp + 25,
                    chestSlots = p.chestSlots.filterNot { it.slotIndex == slotIndex }
                )
            }
            _chestReward.value = reward
            if (settings.value.soundEnabled) soundEngine.playWin()
        }
    }

    fun claimMission(missionId: String) {
        viewModelScope.launch {
            mutateProfile { p ->
                val target = p.missions.firstOrNull { it.id == missionId } ?: return@mutateProfile p
                if (!target.isComplete || target.claimed) return@mutateProfile p
                val updated = p.missions.map {
                    if (it.id == missionId) it.copy(claimed = true) else it
                }
                p.copy(
                    coins = p.coins + target.rewardCoins,
                    gems = p.gems + target.rewardGems,
                    xp = p.xp + 40,
                    missions = updated
                )
            }
            if (settings.value.soundEnabled) soundEngine.playWin()
        }
    }

    fun claimDailyBonus() {
        val nowMs = profileRepo.currentServerNowMs()
        val todayKey = DailyClock.localDayKey(nowMs)
        viewModelScope.launch {
            val prof = profile.value
            if (prof.lastDailyBonusClaimDay >= todayKey) {
                val remaining = DailyClock.formatCountdown(DailyClock.millisUntilNextLocalMidnight(nowMs))
                _toastMessage.value = "Daily Reward already claimed! Next in $remaining"
                return@launch
            }
            val bonusCoins = 500
            mutateProfile { p ->
                if (p.lastDailyBonusClaimDay >= todayKey) p
                else p.copy(
                    coins = p.coins + bonusCoins,
                    gems = p.gems + 5,
                    lastDailyBonusClaimDay = todayKey
                )
            }
            _toastMessage.value = "Daily Reward claimed: +500 Coins & +5 Gems!"
            if (settings.value.soundEnabled) soundEngine.playWin()
        }
    }

    fun setAvatar(avatar: AvatarStyle) {
        viewModelScope.launch { mutateProfile { it.copy(avatar = avatar) } }
    }

    fun setPlayerName(name: String) {
        val clean = name.trim().take(20).ifEmpty { "Striker" }
        viewModelScope.launch { mutateProfile { it.copy(playerName = clean) } }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setSoundEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setHapticsEnabled(enabled) }
    }

    fun setAimGuideEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAimGuideEnabled(enabled) }
    }

    fun grantWatchAdCoinsReward() {
        viewModelScope.launch {
            mutateProfile { p ->
                p.copy(
                    coins = p.coins + 500,
                    gems = p.gems + 5,
                    xp = p.xp + 15
                )
            }
            _toastMessage.value = "Reward Earned: +500 Coins & +5 Gems!"
            if (settings.value.soundEnabled) soundEngine.playWin()
        }
    }

    fun doubleMatchPrize() {
        val state = _gameState.value
        if (state.prizeDoubled || state.coinsReward <= 0) return
        val extra = state.coinsReward
        _gameState.update { it.copy(prizeDoubled = true, coinsReward = it.coinsReward + extra) }
        viewModelScope.launch {
            mutateProfile { p -> p.copy(coins = p.coins + extra) }
            _toastMessage.value = "2x Reward! +$extra Extra Coins added!"
            if (settings.value.soundEnabled) soundEngine.playWin()
        }
    }

    fun notifyAdNotReady() {
        _toastMessage.value = "Ad is still loading, please try again in a moment."
    }

    fun checkForUpdatesManually(onUpdateFound: (AppReleaseInfo) -> Unit) {
        val cached = availableUpdate.value
        if (cached != null) {
            onUpdateFound(cached)
            return
        }
        val repo = updateRepo
        if (repo == null) {
            _toastMessage.value = "Dispool v${BuildConfig.VERSION_NAME} is up to date."
            return
        }
        viewModelScope.launch {
            repo.checkReleaseOnce()
                .onSuccess { info ->
                    if (info != null) {
                        onUpdateFound(info)
                    } else {
                        _toastMessage.value = "Dispool v${BuildConfig.VERSION_NAME} is up to date!"
                    }
                }
                .onFailure {
                    _toastMessage.value = "Unable to check updates right now. Check your connection."
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }

    private companion object {
        const val TAG = "CarromViewModel"
    }
}
