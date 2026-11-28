package com.roohu.ludonight.engine

/** Pure rule queries. No state, no UI. */
class Rules(val config: RuleConfig) {

    fun canMove(progress: Int, roll: Int): Boolean = when {
        progress == Board.YARD -> roll == config.entryRoll
        progress >= Board.FINISH -> false
        else -> progress + roll <= Board.FINISH   // exact roll needed to finish
    }

    fun destination(progress: Int, roll: Int): Int = if (progress == Board.YARD) 0 else progress + roll

    fun legalTokens(state: GameState, color: PlayerColor, roll: Int): List<Int> =
        state.tokens.getValue(color).withIndex().filter { canMove(it.value, roll) }.map { it.index }

    fun isSafe(cell: Int): Boolean = config.safeSquaresProtect &&
        ((config.startSquaresSafe && cell in Board.START_CELLS) ||
            (config.starSquaresSafe && cell in Board.STAR_CELLS))
}
