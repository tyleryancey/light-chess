package dev.tyler.chess.ui.game

import dev.tyler.chess.engine.BLACK

/**
 * Maps a display cell (row 0 = top, col 0 = left) to an engine square,
 * flipping the board so the human's pieces are at the bottom.
 */
fun displaySquare(row: Int, col: Int, humanColor: Int): Int {
    val rank = if (humanColor == BLACK) row else 7 - row
    val file = if (humanColor == BLACK) 7 - col else col
    return rank * 8 + file
}

/** a1 is a dark square: dark when rank + file is even. */
fun isDarkSquare(square: Int): Boolean = (((square shr 3) + square) and 1) == 0
