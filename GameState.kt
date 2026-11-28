package com.roohu.ludonight.engine

enum class Phase { AWAITING_ROLL, AWAITING_MOVE, GAME_OVER }

/** Immutable snapshot. [version] increments on every accepted action (for stale-message detection). */
data class GameState(
    val colors: List<PlayerColor>,
    val tokens: Map<PlayerColor, List<Int>>,
    val currentIndex: Int = 0,
    val phase: Phase = Phase.AWAITING_ROLL,
    val lastRoll: Int? = null,
    val consecutiveSixes: Int = 0,
    val winner: PlayerColor? = null,
    val version: Int = 0
) {
    val current: PlayerColor get() = colors[currentIndex]

    fun withTokens(color: PlayerColor, progress: List<Int>): GameState {
        require(progress.size == Board.TOKENS_PER_PLAYER)
        return copy(tokens = tokens + (color to progress))
    }

    companion object {
        fun initial(colors: List<PlayerColor>): GameState {
            require(colors.size in 2..4) { "2-4 players required" }
            require(colors.distinct().size == colors.size) { "Duplicate colours" }
            return GameState(colors, colors.associateWith { List(Board.TOKENS_PER_PLAYER) { Board.YARD } })
        }
    }
}
