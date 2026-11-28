package com.roohu.ludonight

import com.roohu.ludonight.engine.Difficulty
import com.roohu.ludonight.engine.PlayerColor

enum class Mode { PASS_PLAY, VS_CPU }

data class Seat(val color: PlayerColor, val name: String, val cpu: Boolean)

data class MatchConfig(val mode: Mode, val seats: List<Seat>, val difficulty: Difficulty)

/** 2 players sit opposite each other; 3 players skip blue. */
fun colorsFor(count: Int): List<PlayerColor> = when (count) {
    2 -> listOf(PlayerColor.RED, PlayerColor.YELLOW)
    3 -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW)
    else -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE)
}

val CPU_NAMES = listOf("Nova", "Blaze", "Echo")
