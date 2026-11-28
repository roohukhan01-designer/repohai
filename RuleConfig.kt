package com.roohu.ludonight.engine

enum class ThreeSixesRule {
    /** Third consecutive six: no move is made and the turn passes. */
    FORFEIT_TURN,
    NO_PENALTY
}

/** Ruleset fixed for the whole match. Defaults are the standard rules. */
data class RuleConfig(
    val entryRoll: Int = 6,
    val extraTurnOnSix: Boolean = true,
    val extraTurnOnCapture: Boolean = true,
    val extraTurnOnFinish: Boolean = true,
    val threeSixes: ThreeSixesRule = ThreeSixesRule.FORFEIT_TURN,
    val safeSquaresProtect: Boolean = true,
    val startSquaresSafe: Boolean = true,
    val starSquaresSafe: Boolean = true
)
