package com.roohu.ludonight.engine

import com.roohu.ludonight.engine.PlayerColor.*
import org.junit.Assert.*
import org.junit.Test

class DiceTest {
    @Test fun secureDiceOnlyProducesOneToSixAndAllFaces() {
        val d = SecureRandomDice()
        val seen = (1..6000).map { d.roll() }
        assertTrue(seen.all { it in 1..6 })
        assertEquals(6, seen.toSet().size)
    }

    @Test fun invalidDiceValueThrowsAndLeavesStateUntouched() {
        val e = LudoEngine(RuleConfig(), FOUR, DiceSource { 7 })
        assertThrows(IllegalStateException::class.java) { e.roll(RED) }
        assertEquals(0, e.state.version)
        assertEquals(Phase.AWAITING_ROLL, e.state.phase)
    }

    @Test fun cannotRollTwiceDuringAnimation() {
        val e = engineOf(4, 4) { it.withTokens(RED, listOf(5, -1, -1, -1)) }
        val c = DiceController(e)
        assertTrue(c.onTap(RED) is DiceController.Tap.Rolled)
        assertEquals(DiceController.Tap.Ignored, c.onTap(RED))
        assertEquals(DiceController.Tap.Ignored, c.onTap(RED))
        assertEquals(1, e.state.version) // exactly one roll applied
    }

    @Test fun unlocksAfterAnimationFinished() {
        val e = engineOf(1, 1)
        val c = DiceController(e)
        assertTrue(c.onTap(RED) is DiceController.Tap.Rolled) // no move -> turn passes
        c.onAnimationFinished()
        assertTrue(c.onTap(GREEN) is DiceController.Tap.Rolled)
    }

    @Test fun rollOutOfTurnRejectedAndButtonStaysUsable() {
        val e = engineOf(1)
        val c = DiceController(e)
        assertEquals(DiceController.Tap.Rejected(RejectReason.NOT_YOUR_TURN), c.onTap(GREEN))
        assertFalse(c.isRolling)
        assertTrue(c.onTap(RED) is DiceController.Tap.Rolled)
    }

    @Test fun cannotRollAfterGameOver() {
        val e = engineOf(6) { it.withTokens(RED, listOf(56, 56, 56, 50)) }
        val c = DiceController(e)
        c.onTap(RED); c.onAnimationFinished()
        e.move(RED, 3)
        assertEquals(DiceController.Tap.Rejected(RejectReason.GAME_OVER), c.onTap(RED))
        assertFalse(c.isRolling)
    }

    @Test fun recoversAfterEngineFailure() {
        var fail = true
        val e = LudoEngine(RuleConfig(), FOUR, DiceSource { if (fail) { fail = false; 9 } else 3 })
        val c = DiceController(e)
        assertTrue(c.onTap(RED) is DiceController.Tap.Failed)
        assertFalse(c.isRolling)
        assertTrue(c.onTap(RED) is DiceController.Tap.Rolled)
    }

    @Test fun animationFinishedIsIdempotent() {
        val c = DiceController(engineOf(2))
        c.onAnimationFinished(); c.onAnimationFinished()
        assertFalse(c.isRolling)
    }
}
