package com.roohu.ludonight

import androidx.compose.ui.geometry.Offset
import com.roohu.ludonight.engine.Board
import com.roohu.ludonight.engine.PlayerColor

/** 15x15 grid geometry. Coordinates are in grid units; ring index 0 = red start. */
object BoardLayout {
    val ring: List<Pair<Int, Int>> = buildList {
        for (c in 1..5) add(c to 6)
        for (r in 5 downTo 0) add(6 to r)
        add(7 to 0); add(8 to 0)
        for (r in 1..5) add(8 to r)
        for (c in 9..14) add(c to 6)
        add(14 to 7); add(14 to 8)
        for (c in 13 downTo 9) add(c to 8)
        for (r in 9..14) add(8 to r)
        add(7 to 14); add(6 to 14)
        for (r in 13 downTo 9) add(6 to r)
        for (c in 5 downTo 0) add(c to 8)
        add(0 to 7); add(0 to 6)
    }.also { check(it.size == Board.TRACK_LENGTH) }

    val homeColumn: Map<PlayerColor, List<Pair<Int, Int>>> = mapOf(
        PlayerColor.RED to (1..5).map { it to 7 },
        PlayerColor.GREEN to (1..5).map { 7 to it },
        PlayerColor.YELLOW to (13 downTo 9).map { it to 7 },
        PlayerColor.BLUE to (13 downTo 9).map { 7 to it }
    )

    val yardOrigin: Map<PlayerColor, Pair<Int, Int>> = mapOf(
        PlayerColor.RED to (0 to 0), PlayerColor.GREEN to (9 to 0),
        PlayerColor.YELLOW to (9 to 9), PlayerColor.BLUE to (0 to 9)
    )

    val yardSlots = listOf(2f to 2f, 4f to 2f, 2f to 4f, 4f to 4f)

    fun ringCenter(cell: Int): Offset = ring[cell].let { Offset(it.first + 0.5f, it.second + 0.5f) }

    /** Centre of a token in grid units. */
    fun center(color: PlayerColor, progress: Int, idx: Int): Offset = when {
        progress == Board.YARD -> {
            val o = yardOrigin.getValue(color); val s = yardSlots[idx]
            Offset(o.first + s.first, o.second + s.second)
        }
        progress <= Board.LAST_TRACK_PROGRESS -> ringCenter((color.startOffset + progress) % Board.TRACK_LENGTH)
        progress < Board.FINISH -> homeColumn.getValue(color)[progress - Board.HOME_COLUMN_START]
            .let { Offset(it.first + 0.5f, it.second + 0.5f) }
        else -> {
            val d = when (color) {
                PlayerColor.RED -> Offset(-0.85f, 0f); PlayerColor.GREEN -> Offset(0f, -0.85f)
                PlayerColor.YELLOW -> Offset(0.85f, 0f); PlayerColor.BLUE -> Offset(0f, 0.85f)
            }
            Offset(7.5f + d.x + ((idx % 2) - 0.5f) * 0.4f, 7.5f + d.y + ((idx / 2) - 0.5f) * 0.4f)
        }
    }
}
