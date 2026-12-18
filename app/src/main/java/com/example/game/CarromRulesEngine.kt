package com.example.game

object CarromRulesEngine {

    fun resolveTurn(state: CarromGameState): CarromGameState {
        if (state.mode == GameMode.LUCKY_SHOT) {
            return resolveLuckyShot(state)
        }

        val pocketed = state.pocketedThisTurn
        val strikerPocketed = pocketed.any { it == PuckType.STRIKER }
        val whitePocketed = pocketed.count { it == PuckType.WHITE }
        val blackPocketed = pocketed.count { it == PuckType.BLACK }
        val queenPocketed = pocketed.any { it == PuckType.QUEEN }

        var pucks = state.pucks
        var queenState = state.queenState
        var p1Score = state.p1Score
        var p2Score = state.p2Score
        val current = state.currentTurn
        val ownType = if (current == PlayerTurn.PLAYER_ONE) PuckType.WHITE else PuckType.BLACK

        var keepTurn = false
        var message: String? = null

        if (queenPocketed) {
            if (state.mode == GameMode.DISC_POOL) {
                pucks = returnPuckTypeToCenter(pucks, PuckType.QUEEN)
            } else if (strikerPocketed) {
                pucks = returnPuckTypeToCenter(pucks, PuckType.QUEEN)
                queenState = QueenState.ON_BOARD
            } else {
                val ownSunkSameTurn = (current == PlayerTurn.PLAYER_ONE && whitePocketed > 0) ||
                    (current == PlayerTurn.PLAYER_TWO && blackPocketed > 0) ||
                    (state.mode == GameMode.FREESTYLE && (whitePocketed + blackPocketed) > 0)

                if (ownSunkSameTurn) {
                    queenState = if (current == PlayerTurn.PLAYER_ONE) QueenState.COVERED_P1 else QueenState.COVERED_P2
                    if (state.mode == GameMode.FREESTYLE) {
                        if (current == PlayerTurn.PLAYER_ONE) p1Score += 50 else p2Score += 50
                    } else {
                        if (current == PlayerTurn.PLAYER_ONE) p1Score += 3 else p2Score += 3
                    }
                    message = "Queen covered! Bonus locked"
                    keepTurn = true
                } else {
                    queenState = if (current == PlayerTurn.PLAYER_ONE) QueenState.PENDING_COVER_P1 else QueenState.PENDING_COVER_P2
                    message = "Queen pocketed! Sink a puck to cover it"
                    keepTurn = true
                }
            }
        } else {
            val wasPendingForCurrent =
                (current == PlayerTurn.PLAYER_ONE && queenState == QueenState.PENDING_COVER_P1) ||
                    (current == PlayerTurn.PLAYER_TWO && queenState == QueenState.PENDING_COVER_P2)

            if (wasPendingForCurrent) {
                val coveredNow = !strikerPocketed && when (state.mode) {
                    GameMode.FREESTYLE -> (whitePocketed + blackPocketed) > 0
                    else -> (current == PlayerTurn.PLAYER_ONE && whitePocketed > 0) ||
                        (current == PlayerTurn.PLAYER_TWO && blackPocketed > 0)
                }

                if (coveredNow) {
                    queenState = if (current == PlayerTurn.PLAYER_ONE) QueenState.COVERED_P1 else QueenState.COVERED_P2
                    if (state.mode == GameMode.FREESTYLE) {
                        if (current == PlayerTurn.PLAYER_ONE) p1Score += 50 else p2Score += 50
                    } else {
                        if (current == PlayerTurn.PLAYER_ONE) p1Score += 3 else p2Score += 3
                    }
                    message = "Queen covered! Bonus locked"
                    keepTurn = true
                } else {
                    pucks = returnPuckTypeToCenter(pucks, PuckType.QUEEN)
                    queenState = QueenState.ON_BOARD
                    message = "Queen returned to center"
                }
            }
        }

        if (state.mode == GameMode.FREESTYLE) {
            val points = (whitePocketed + blackPocketed) * 10
            if (current == PlayerTurn.PLAYER_ONE) p1Score += points else p2Score += points
        }

        if (strikerPocketed) {
            val penaltyType = when (state.mode) {
                GameMode.FREESTYLE -> {
                    if (current == PlayerTurn.PLAYER_ONE) p1Score = maxOf(0, p1Score - 10)
                    else p2Score = maxOf(0, p2Score - 10)
                    when {
                        pucks.any { it.isPocketed && it.type == PuckType.WHITE } -> PuckType.WHITE
                        pucks.any { it.isPocketed && it.type == PuckType.BLACK } -> PuckType.BLACK
                        else -> null
                    }
                }
                else -> ownType
            }
            if (penaltyType != null) {
                pucks = returnPuckTypeToCenter(pucks, penaltyType)
            }
            keepTurn = false
            message = "Foul! Striker pocketed"
        } else if (!queenPocketed) {
            val ownSunk = when (state.mode) {
                GameMode.FREESTYLE -> (whitePocketed + blackPocketed) > 0
                else -> if (current == PlayerTurn.PLAYER_ONE) whitePocketed > 0 else blackPocketed > 0
            }
            if (ownSunk) {
                keepTurn = true
                if (message == null) {
                    message = "Clean pocket! Shoot again"
                }
            }
        }

        val whitesLeft = pucks.count { !it.isPocketed && it.type == PuckType.WHITE }
        val blacksLeft = pucks.count { !it.isPocketed && it.type == PuckType.BLACK }
        val p1PocketedCount = 9 - whitesLeft
        val p2PocketedCount = 9 - blacksLeft

        if (state.mode != GameMode.FREESTYLE) {
            val queenBonusP1 = if (queenState == QueenState.COVERED_P1) 3 else 0
            val queenBonusP2 = if (queenState == QueenState.COVERED_P2) 3 else 0
            p1Score = p1PocketedCount + queenBonusP1
            p2Score = p2PocketedCount + queenBonusP2
        }

        var winner: PlayerTurn? = null
        var winReason = ""
        when (state.mode) {
            GameMode.DISC_POOL -> {
                if (whitesLeft == 0) {
                    winner = PlayerTurn.PLAYER_ONE
                    winReason = "All White pucks cleared!"
                } else if (blacksLeft == 0) {
                    winner = PlayerTurn.PLAYER_TWO
                    winReason = "All Black pucks cleared!"
                }
            }
            GameMode.CLASSIC_CARROM -> {
                if (whitesLeft == 0 || blacksLeft == 0) {
                    if (queenState == QueenState.PENDING_COVER_P1 || queenState == QueenState.PENDING_COVER_P2) {
                        pucks = returnPuckTypeToCenter(pucks, PuckType.QUEEN)
                        queenState = QueenState.ON_BOARD
                    }
                    val queenOnBoard = pucks.any { !it.isPocketed && it.type == PuckType.QUEEN }
                    if (!queenOnBoard) {
                        winner = if (whitesLeft == 0 && p1Score >= p2Score) {
                            PlayerTurn.PLAYER_ONE
                        } else if (blacksLeft == 0 && p2Score >= p1Score) {
                            PlayerTurn.PLAYER_TWO
                        } else if (p1Score >= p2Score) {
                            PlayerTurn.PLAYER_ONE
                        } else {
                            PlayerTurn.PLAYER_TWO
                        }
                        winReason = if (winner == PlayerTurn.PLAYER_ONE) {
                            "Victory with $p1Score points!"
                        } else {
                            "Opponent won with $p2Score points!"
                        }
                    } else if (whitesLeft == 0) {
                        winner = PlayerTurn.PLAYER_ONE
                        winReason = "All White pucks pocketed!"
                    } else if (blacksLeft == 0) {
                        winner = PlayerTurn.PLAYER_TWO
                        winReason = "All Black pucks pocketed!"
                    }
                }
            }
            GameMode.FREESTYLE -> {
                val allCleared = whitesLeft == 0 && blacksLeft == 0 &&
                    pucks.none { !it.isPocketed && it.type == PuckType.QUEEN }
                if (p1Score >= 120) {
                    winner = PlayerTurn.PLAYER_ONE
                    winReason = "Reached $p1Score points!"
                } else if (p2Score >= 120) {
                    winner = PlayerTurn.PLAYER_TWO
                    winReason = "Opponent reached $p2Score points!"
                } else if (allCleared) {
                    winner = if (p1Score >= p2Score) PlayerTurn.PLAYER_ONE else PlayerTurn.PLAYER_TWO
                    winReason = "Board cleared! Score $p1Score - $p2Score"
                }
            }
            GameMode.LUCKY_SHOT -> Unit
        }

        if (winner != null) {
            return state.copy(
                pucks = pucks,
                queenState = queenState,
                p1Score = p1Score,
                p2Score = p2Score,
                p1PocketedCount = p1PocketedCount,
                p2PocketedCount = p2PocketedCount,
                turnPhase = TurnPhase.MATCH_OVER,
                winner = winner,
                winReason = winReason,
                bannerMessage = null,
                pocketedThisTurn = emptyList()
            )
        }

        val nextTurn = if (keepTurn) current else {
            if (current == PlayerTurn.PLAYER_ONE) PlayerTurn.PLAYER_TWO else PlayerTurn.PLAYER_ONE
        }
        val (safeX, clear) = CarromPhysics.findFreeStrikerX(0.5f, nextTurn, pucks)
        val nextStriker = CarromBoardConfig.createDefaultStriker(nextTurn, safeX)
        val nextPhase = if (state.opponentType == OpponentType.VS_AI && nextTurn == PlayerTurn.PLAYER_TWO) {
            TurnPhase.AI_THINKING
        } else {
            TurnPhase.AIMING
        }

        return state.copy(
            pucks = pucks,
            striker = nextStriker,
            currentTurn = nextTurn,
            turnPhase = nextPhase,
            queenState = queenState,
            p1Score = p1Score,
            p2Score = p2Score,
            p1PocketedCount = p1PocketedCount,
            p2PocketedCount = p2PocketedCount,
            strikerSliderX = safeX,
            canPlaceStriker = clear,
            aimPullVector = null,
            bannerMessage = message,
            turnTimeRemaining = state.turnTimeMax,
            turnNumber = state.turnNumber + 1,
            pocketedThisTurn = emptyList()
        )
    }

    private fun resolveLuckyShot(state: CarromGameState): CarromGameState {
        val targetPuck = state.pucks.firstOrNull { it.id == 999 }
        val strikerFoul = state.pocketedThisTurn.any { it == PuckType.STRIKER }

        var coins = 0
        var gems = 0
        val reason: String

        if (strikerFoul || targetPuck == null || targetPuck.isPocketed) {
            reason = if (strikerFoul) "Striker pocketed! Foul shot." else "Queen dropped into pocket — missed bullseye!"
        } else {
            val dist = Vec2(
                targetPuck.x - state.luckyTargetCenter.x,
                targetPuck.y - state.luckyTargetCenter.y
            ).length()
            when {
                dist <= 0.048f -> {
                    coins = 1000
                    gems = 15
                    reason = "BULLSEYE JACKPOT! +1,000 Coins & +15 Gems"
                }
                dist <= 0.092f -> {
                    coins = 450
                    gems = 6
                    reason = "GOLDEN RING! +450 Coins & +6 Gems"
                }
                dist <= 0.135f -> {
                    coins = 200
                    gems = 2
                    reason = "OUTER RING! +200 Coins & +2 Gems"
                }
                else -> {
                    reason = "Just outside the target ring. Try again!"
                }
            }
        }

        return state.copy(
            turnPhase = TurnPhase.MATCH_OVER,
            winner = if (coins > 0) PlayerTurn.PLAYER_ONE else PlayerTurn.PLAYER_TWO,
            winReason = reason,
            luckyPrizeCoins = coins,
            luckyPrizeGems = gems,
            coinsReward = coins,
            pocketedThisTurn = emptyList()
        )
    }

    private fun returnPuckTypeToCenter(pucks: List<Puck>, type: PuckType): List<Puck> {
        val target = pucks.firstOrNull { it.isPocketed && it.type == type } ?: return pucks
        val spot = CarromPhysics.findNearestFreeCenterSpot(pucks)
        return pucks.map { p ->
            if (p.id == target.id) {
                p.copy(x = spot.x, y = spot.y, vx = 0f, vy = 0f, isPocketed = false)
            } else {
                p
            }
        }
    }
}
