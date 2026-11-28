package com.roohu.ludonight.engine

import kotlin.random.Random

enum class Difficulty { EASY, MEDIUM, HARD }

/**
 * Real heuristic AI (not just delays).
 * EASY: random legal move. MEDIUM: greedy (capture > finish > enter > safety > progress) with noise.
 * HARD: same plus danger awareness (avoids squares opponents can hit with 1-6, escapes threatened tokens).
 */
class Ai(private val rules: Rules, private val difficulty: Difficulty, private val rng: Random = Random.Default) {

    fun choose(state: GameState, color: PlayerColor, legal: List<Int>, roll: Int): Int {
        require(legal.isNotEmpty()) { "No legal moves to choose from" }
        if (difficulty == Difficulty.EASY) return legal[rng.nextInt(legal.size)]
        val noise = if (difficulty == Difficulty.MEDIUM) 12.0 else 1.0
        return legal.maxByOrNull { score(state, color, it, roll) + rng.nextDouble() * noise }!!
    }

    private fun score(state: GameState, color: PlayerColor, idx: Int, roll: Int): Double {
        val from = state.tokens.getValue(color)[idx]
        val to = rules.destination(from, roll)
        val cell = Board.globalIndex(color, to)
        var s = to * 0.4
        if (cell != null && !rules.isSafe(cell)) {
            var caps = 0
            for (o in state.colors) if (o != color) caps += state.tokens.getValue(o).count { Board.globalIndex(o, it) == cell }
            s += 100.0 * caps
        }
        if (to == Board.FINISH) s += 80.0
        if (from == Board.YARD) s += 45.0
        if (to >= Board.HOME_COLUMN_START) s += 25.0 else if (cell != null && rules.isSafe(cell)) s += 20.0
        if (difficulty == Difficulty.HARD) {
            s -= 60.0 * risk(state, color, to)
            s += 35.0 * risk(state, color, from)
        }
        return s
    }

    /** 0..1: how exposed a token at [progress] is to opponents 1-6 cells behind it (approximation). */
    private fun risk(state: GameState, color: PlayerColor, progress: Int): Double {
        val cell = Board.globalIndex(color, progress) ?: return 0.0
        if (rules.isSafe(cell)) return 0.0
        var n = 0
        for (o in state.colors) {
            if (o == color) continue
            for (p in state.tokens.getValue(o)) {
                val g = Board.globalIndex(o, p) ?: continue
                val d = (cell - g + Board.TRACK_LENGTH) % Board.TRACK_LENGTH
                if (d in 1..6) n++
            }
        }
        return minOf(n, 2) / 2.0
    }
}
