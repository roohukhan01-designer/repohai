package com.roohu.ludonight.engine

enum class PlayerColor(val startOffset: Int) { RED(0), GREEN(13), YELLOW(26), BLUE(39) }

/**
 * Token progress model (per token, relative to its own colour):
 *  -1      = in yard
 *  0..50   = on the 52-cell main ring (0 = own start cell; ring cell 51 is never entered)
 *  51..55  = private home column
 *  56      = finished (centre)
 */
object Board {
    const val TRACK_LENGTH = 52
    const val TOKENS_PER_PLAYER = 4
    const val YARD = -1
    const val LAST_TRACK_PROGRESS = 50
    const val HOME_COLUMN_START = 51
    const val FINISH = 56
    val START_CELLS: Set<Int> = setOf(0, 13, 26, 39)
    val STAR_CELLS: Set<Int> = setOf(8, 21, 34, 47)

    /** Ring cell (0..51) shared by all colours, or null if yard / home column / finished. */
    fun globalIndex(color: PlayerColor, progress: Int): Int? =
        if (progress in 0..LAST_TRACK_PROGRESS) (color.startOffset + progress) % TRACK_LENGTH else null
}
