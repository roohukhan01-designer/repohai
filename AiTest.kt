package com.roohu.ludonight.engine

import com.roohu.ludonight.engine.PlayerColor.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class AiTest {
    @Test fun hardAndMediumPreferCapture() {
        val colors = listOf(RED, GREEN)
        val st = GameState.initial(colors)
            .withTokens(RED, listOf(3, 20, -1, -1))
            .withTokens(GREEN, listOf(44, -1, -1, -1)) // green ring 5
        for (d in listOf(Difficulty.MEDIUM, Difficulty.HARD)) {
            val ai = Ai(Rules(RuleConfig()), d, Random(1))
            assertEquals(0, ai.choose(st, RED, listOf(0, 1), 2))
        }
    }

    @Test fun hardAvoidsStepIntoDanger() {
        val colors = listOf(RED, GREEN)
        // red token0 -> ring 10 with green 3 cells behind (ring 7=progress 46); token1 -> ring 31 (quiet)
        val st = GameState.initial(colors)
            .withTokens(RED, listOf(5, 25, -1, -1))
            .withTokens(GREEN, listOf(46, -1, -1, -1))
        val ai = Ai(Rules(RuleConfig()), Difficulty.HARD, Random(2))
        assertEquals(1, ai.choose(st, RED, listOf(0, 1), 5))
    }

    @Test fun easyAlwaysReturnsLegal() {
        val st = GameState.initial(listOf(RED, GREEN))
        val ai = Ai(Rules(RuleConfig()), Difficulty.EASY, Random(3))
        repeat(50) { assertTrue(ai.choose(st, RED, listOf(0, 3), 6) in listOf(0, 3)) }
    }

    @Test fun fullAiGamesAlwaysFinishWithValidMoves() {
        repeat(30) { seed ->
            val rng = Random(seed)
            val e = LudoEngine(RuleConfig(), FOUR, DiceSource { rng.nextInt(6) + 1 })
            val ai = Ai(Rules(RuleConfig()), Difficulty.values()[seed % 3], rng)
            var steps = 0
            while (e.state.phase != Phase.GAME_OVER && steps++ < 60000) {
                val cur = e.state.current
                val r = e.roll(cur) as EngineResult.Accepted
                if (r.legalTokens.isNotEmpty()) {
                    val pick = ai.choose(e.state, cur, r.legalTokens, e.state.lastRoll!!)
                    assertTrue(e.move(cur, pick) is EngineResult.Accepted)
                }
            }
            assertEquals(Phase.GAME_OVER, e.state.phase)
            assertNotNull(e.state.winner)
        }
    }
}
