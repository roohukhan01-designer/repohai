package com.roohu.ludonight.engine

import com.roohu.ludonight.engine.PlayerColor.*
import org.junit.Assert.*
import org.junit.Test

class RulesTest {
    private fun GameState.red(vararg p: Int) = withTokens(RED, p.toList())
    private fun GameState.green(vararg p: Int) = withTokens(GREEN, p.toList())

    @Test fun tokenCannotLeaveYardWithoutSix() {
        val e = engineOf(3)
        val r = e.roll(RED) as EngineResult.Accepted
        assertTrue(r.legalTokens.isEmpty())
        assertTrue(r.events.any { it is GameEvent.NoLegalMoves })
        assertEquals(GREEN, e.state.current)
        assertEquals(Phase.AWAITING_ROLL, e.state.phase)
    }

    @Test fun sixLetsTokenLeaveAndGrantsExtraTurn() {
        val e = engineOf(6)
        val r = e.roll(RED) as EngineResult.Accepted
        assertEquals(listOf(0, 1, 2, 3), r.legalTokens)
        e.move(RED, 2)
        assertEquals(0, e.state.tokens.getValue(RED)[2])
        assertEquals(RED, e.state.current)
        assertEquals(Phase.AWAITING_ROLL, e.state.phase)
    }

    @Test fun tokenMovesRolledSteps_thenTurnPasses() {
        val e = engineOf(4) { it.red(5, -1, -1, -1) }
        e.roll(RED); e.move(RED, 0)
        assertEquals(9, e.state.tokens.getValue(RED)[0])
        assertEquals(GREEN, e.state.current)
    }

    @Test fun tokenCannotExceedFinish() {
        val e = engineOf(3) { it.red(54, -1, -1, -1) }
        val r = e.roll(RED) as EngineResult.Accepted
        assertTrue(r.legalTokens.isEmpty())
        assertEquals(54, e.state.tokens.getValue(RED)[0])
        assertEquals(GREEN, e.state.current)
    }

    @Test fun exactRollFinishesToken() {
        val e = engineOf(2) { it.red(54, -1, -1, -1) }
        e.roll(RED); e.move(RED, 0)
        assertEquals(Board.FINISH, e.state.tokens.getValue(RED)[0])
        assertEquals(RED, e.state.current) // extra turn on finish
    }

    @Test fun homeColumnExactRollRules() {
        val e = engineOf(5, 4) { it.red(52, -1, -1, -1) }
        assertTrue((e.roll(RED) as EngineResult.Accepted).legalTokens.isEmpty())
        e.roll(GREEN) // green has nothing, passes
    }

    @Test fun starSquareIsSafe() {
        // red at ring 7 -> 8 (star); green at ring 8 (progress 47)
        val e = engineOf(1) { it.red(7, -1, -1, -1).green(47, -1, -1, -1) }
        e.roll(RED); e.move(RED, 0)
        assertEquals(47, e.state.tokens.getValue(GREEN)[0])
        assertEquals(GREEN, e.state.current)
    }

    @Test fun startSquareIsSafe() {
        // green token sits on its start (ring 13); red lands on ring 13
        val e = engineOf(3) { it.red(10, -1, -1, -1).green(0, -1, -1, -1) }
        e.roll(RED); e.move(RED, 0)
        assertEquals(0, e.state.tokens.getValue(GREEN)[0])
    }

    @Test fun opponentCapturedAndReturnedHome_withExtraTurn() {
        // red 3 +2 -> ring 5; green progress 44 -> ring 5
        val e = engineOf(2) { it.red(3, -1, -1, -1).green(44, -1, -1, -1) }
        e.roll(RED)
        val r = e.move(RED, 0) as EngineResult.Accepted
        assertTrue(r.events.any { it is GameEvent.Captured && it.victim == GREEN && it.victimToken == 0 })
        assertEquals(Board.YARD, e.state.tokens.getValue(GREEN)[0])
        assertEquals(RED, e.state.current)
    }

    @Test fun captureWithoutExtraTurnWhenDisabled() {
        val e = engineOf(2, config = RuleConfig(extraTurnOnCapture = false)) {
            it.red(3, -1, -1, -1).green(44, -1, -1, -1)
        }
        e.roll(RED); e.move(RED, 0)
        assertEquals(GREEN, e.state.current)
    }

    @Test fun stackedOpponentsAreAllCaptured() {
        val e = engineOf(2) { it.red(3, -1, -1, -1).green(44, 44, -1, -1) }
        e.roll(RED); e.move(RED, 0)
        assertEquals(listOf(-1, -1, -1, -1), e.state.tokens.getValue(GREEN))
    }

    @Test fun winnerDetectedAndGameLocks() {
        val e = engineOf(6, 1, 1) { it.red(56, 56, 56, 50) }
        e.roll(RED)
        val r = e.move(RED, 3) as EngineResult.Accepted
        assertTrue(r.events.any { it is GameEvent.GameWon })
        assertEquals(RED, e.state.winner)
        assertEquals(Phase.GAME_OVER, e.state.phase)
        assertEquals(EngineResult.Rejected(RejectReason.GAME_OVER), e.roll(RED))
        assertEquals(EngineResult.Rejected(RejectReason.GAME_OVER), e.roll(GREEN))
        assertEquals(EngineResult.Rejected(RejectReason.GAME_OVER), e.move(RED, 0))
    }

    @Test fun turnsRotateThroughAllPlayersAndWrap() {
        val e = engineOf(1, 1, 1, 1)
        val order = mutableListOf<PlayerColor>()
        repeat(4) { order += e.state.current; e.roll(e.state.current) }
        assertEquals(FOUR, order)
        assertEquals(RED, e.state.current)
    }

    @Test fun twoPlayerGameWraps() {
        val e = engineOf(2, 3, colors = listOf(RED, YELLOW)) { it.red(5, -1, -1, -1) }
        e.roll(RED); e.move(RED, 0)
        assertEquals(YELLOW, e.state.current)
        e.roll(YELLOW)
        assertEquals(RED, e.state.current)
    }

    @Test fun threePlayerGameRotates() {
        val e = engineOf(1, 1, 1, colors = listOf(RED, GREEN, BLUE))
        repeat(3) { e.roll(e.state.current) }
        assertEquals(RED, e.state.current)
    }

    @Test fun threeSixesForfeitTurn() {
        val e = engineOf(6, 6, 6) { it.red(10, -1, -1, -1) }
        e.roll(RED); e.move(RED, 0)
        e.roll(RED); e.move(RED, 0)
        val r = e.roll(RED) as EngineResult.Accepted
        assertTrue(r.events.any { it is GameEvent.ThreeSixesForfeit })
        assertEquals(22, e.state.tokens.getValue(RED)[0])
        assertEquals(GREEN, e.state.current)
        assertEquals(0, e.state.consecutiveSixes)
    }

    @Test fun threeSixesNoPenaltyWhenConfigured() {
        val cfg = RuleConfig(threeSixes = ThreeSixesRule.NO_PENALTY)
        val e = engineOf(6, 6, 6, config = cfg) { it.red(10, -1, -1, -1) }
        e.roll(RED); e.move(RED, 0)
        e.roll(RED); e.move(RED, 0)
        e.roll(RED)
        assertEquals(Phase.AWAITING_MOVE, e.state.phase)
        assertEquals(RED, e.state.current)
    }

    @Test fun extraTurnOnFinishIsConfigurable() {
        val on = engineOf(6, config = RuleConfig(extraTurnOnSix = false)) { it.red(50, -1, -1, -1) }
        on.roll(RED); on.move(RED, 0)
        assertEquals(RED, on.state.current)
        val off = engineOf(6, config = RuleConfig(extraTurnOnSix = false, extraTurnOnFinish = false)) { it.red(50, -1, -1, -1) }
        off.roll(RED); off.move(RED, 0)
        assertEquals(GREEN, off.state.current)
    }

    @Test fun sixWithNoLegalMoveStillGivesExtraRoll_andCountsTowardThree() {
        val e = engineOf(6) { it.red(56, 56, 56, 55) }
        e.roll(RED) // 55+6 illegal, 56s finished -> no legal moves
        assertEquals(RED, e.state.current)
        assertEquals(1, e.state.consecutiveSixes)
    }

    // ---- validation / multiplayer-safety ----
    @Test fun outOfTurnRollRejected() {
        val e = engineOf(3)
        assertEquals(EngineResult.Rejected(RejectReason.NOT_YOUR_TURN), e.roll(GREEN))
        assertEquals(0, e.state.version)
    }

    @Test fun unknownPlayerRejected() {
        val e = engineOf(3, colors = listOf(RED, YELLOW))
        assertEquals(EngineResult.Rejected(RejectReason.UNKNOWN_PLAYER), e.roll(GREEN))
    }

    @Test fun duplicateRollRejected() {
        val e = engineOf(4, 4) { it.red(5, -1, -1, -1) }
        e.roll(RED)
        assertEquals(EngineResult.Rejected(RejectReason.ALREADY_ROLLED), e.roll(RED))
    }

    @Test fun duplicateMoveDoesNotMoveTwice() {
        val e = engineOf(4) { it.red(5, -1, -1, -1) }
        e.roll(RED); e.move(RED, 0)
        assertTrue(e.move(RED, 0) is EngineResult.Rejected)
        assertEquals(9, e.state.tokens.getValue(RED)[0])
    }

    @Test fun moveBeforeRollRejected() {
        val e = engineOf(4) { it.red(5, -1, -1, -1) }
        assertEquals(EngineResult.Rejected(RejectReason.MUST_ROLL_FIRST), e.move(RED, 0))
    }

    @Test fun illegalAndInvalidTokensRejected() {
        val e = engineOf(3) { it.red(5, -1, -1, -1) }
        e.roll(RED)
        assertEquals(EngineResult.Rejected(RejectReason.ILLEGAL_MOVE), e.move(RED, 1))
        assertEquals(EngineResult.Rejected(RejectReason.INVALID_TOKEN), e.move(RED, 9))
        assertEquals(Phase.AWAITING_MOVE, e.state.phase)
    }

    @Test fun staleVersionRejectedWithoutStateChange() {
        val e = engineOf(3)
        assertEquals(EngineResult.Rejected(RejectReason.STALE_VERSION), e.roll(RED, expectedVersion = 99))
        assertEquals(0, e.state.version)
        assertTrue(e.roll(RED, expectedVersion = 0) is EngineResult.Accepted)
    }
}
