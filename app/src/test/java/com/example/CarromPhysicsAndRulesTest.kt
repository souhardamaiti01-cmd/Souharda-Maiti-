package com.example

import com.example.game.CarromBoardConfig
import com.example.game.CarromGameState
import com.example.game.CarromPhysics
import com.example.game.CarromRulesEngine
import com.example.game.GameMode
import com.example.game.PlayerTurn
import com.example.game.Puck
import com.example.game.PuckType
import com.example.game.QueenState
import com.example.game.StrikerSkin
import com.example.game.TurnPhase
import com.example.game.Vec2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CarromPhysicsAndRulesTest {

    @Test
    fun initialRack_has19PucksWithCorrectCounts() {
        val rack = CarromPhysics.createInitialRack()
        assertEquals(19, rack.size)
        assertEquals(9, rack.count { it.type == PuckType.WHITE })
        assertEquals(9, rack.count { it.type == PuckType.BLACK })
        assertEquals(1, rack.count { it.type == PuckType.QUEEN })
    }

    @Test
    fun physicsStep_pocketsPuckHeadingToCorner() {
        val pocket = CarromBoardConfig.POCKETS.first()
        val puck = Puck(
            id = 1,
            type = PuckType.WHITE,
            x = pocket.x + 0.08f,
            y = pocket.y + 0.08f,
            vx = -1.2f,
            vy = -1.2f,
            radius = CarromBoardConfig.PUCK_RADIUS,
            mass = CarromBoardConfig.PUCK_MASS
        )
        val striker = CarromBoardConfig.createDefaultStriker(PlayerTurn.PLAYER_ONE)

        var currentPucks = listOf(puck)
        var currentStriker = striker
        var pocketed = false
        repeat(40) {
            val res = CarromPhysics.step(currentPucks, currentStriker, 0.016f)
            currentPucks = res.pucks
            currentStriker = res.striker
            if (res.newlyPocketed.any { it.first.id == 1 }) {
                pocketed = true
            }
        }
        assertTrue("Expected puck to be pocketed in corner", pocketed)
        assertTrue(currentPucks.first().isPocketed)
    }

    @Test
    fun classicCarrom_queenCoveredOnNextShotAddsBonus() {
        val rack = CarromPhysics.createInitialRack().toMutableList()
        val afterQueenRack = rack.map {
            if (it.type == PuckType.QUEEN) it.copy(isPocketed = true) else it
        }
        val stateAfterQueen = CarromRulesEngine.resolveTurn(
            CarromGameState(
                mode = GameMode.CLASSIC_CARROM,
                pucks = afterQueenRack,
                currentTurn = PlayerTurn.PLAYER_ONE,
                pocketedThisTurn = listOf(PuckType.QUEEN)
            )
        )
        assertEquals(QueenState.PENDING_COVER_P1, stateAfterQueen.queenState)
        assertEquals(PlayerTurn.PLAYER_ONE, stateAfterQueen.currentTurn)

        val firstWhiteId = stateAfterQueen.pucks.first { it.type == PuckType.WHITE }.id
        val rackWithWhitePocketed = stateAfterQueen.pucks.map {
            if (it.id == firstWhiteId) it.copy(isPocketed = true) else it
        }
        val coveredState = CarromRulesEngine.resolveTurn(
            stateAfterQueen.copy(
                pucks = rackWithWhitePocketed,
                pocketedThisTurn = listOf(PuckType.WHITE)
            )
        )
        assertEquals(QueenState.COVERED_P1, coveredState.queenState)
        assertEquals(4, coveredState.p1Score)
        assertEquals(TurnPhase.AIMING, coveredState.turnPhase)
    }

    @Test
    fun luckyShot_bullseyeAwardsJackpot() {
        val target = Vec2(0.5f, 0.28f)
        val queen = Puck(
            id = 999,
            type = PuckType.QUEEN,
            x = target.x + 0.01f,
            y = target.y + 0.01f,
            radius = CarromBoardConfig.PUCK_RADIUS,
            mass = CarromBoardConfig.PUCK_MASS
        )
        val res = CarromRulesEngine.resolveTurn(
            CarromGameState(
                mode = GameMode.LUCKY_SHOT,
                pucks = listOf(queen),
                luckyTargetCenter = target
            )
        )
        assertEquals(TurnPhase.MATCH_OVER, res.turnPhase)
        assertEquals(1000, res.luckyPrizeCoins)
        assertEquals(15, res.luckyPrizeGems)
    }

    @Test
    fun strikerStats_scaleWithUpgradeLevel() {
        val baseForce = StrikerSkin.ROYAL_IVORY.effectiveForce(1)
        val upgradedForce = StrikerSkin.ROYAL_IVORY.effectiveForce(3)
        assertTrue(upgradedForce > baseForce)
    }
}
