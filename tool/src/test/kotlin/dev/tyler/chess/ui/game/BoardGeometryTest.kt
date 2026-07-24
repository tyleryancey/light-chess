package dev.tyler.chess.ui.game

import dev.tyler.chess.engine.BLACK
import dev.tyler.chess.engine.WHITE
import dev.tyler.chess.engine.parseSquare
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BoardGeometryTest {
    @Test
    fun whiteAtBottomOrientation() {
        assertEquals(parseSquare("a8"), displaySquare(row = 0, col = 0, humanColor = WHITE), "top-left is a8")
        assertEquals(parseSquare("h8"), displaySquare(row = 0, col = 7, humanColor = WHITE), "top-right is h8")
        assertEquals(parseSquare("a1"), displaySquare(row = 7, col = 0, humanColor = WHITE), "bottom-left is a1")
        assertEquals(parseSquare("e2"), displaySquare(row = 6, col = 4, humanColor = WHITE), "white pawns near bottom")
    }

    @Test
    fun blackAtBottomOrientation() {
        assertEquals(parseSquare("h1"), displaySquare(row = 0, col = 0, humanColor = BLACK), "top-left is h1")
        assertEquals(parseSquare("a1"), displaySquare(row = 0, col = 7, humanColor = BLACK), "top-right is a1")
        assertEquals(parseSquare("h8"), displaySquare(row = 7, col = 0, humanColor = BLACK), "bottom-left is h8")
        assertEquals(parseSquare("e7"), displaySquare(row = 6, col = 3, humanColor = BLACK), "black pawns near bottom")
    }

    @Test
    fun everySquareAppearsExactlyOnceInBothOrientations() {
        for (color in intArrayOf(WHITE, BLACK)) {
            val seen = HashSet<Int>()
            for (row in 0..7) for (col in 0..7) seen.add(displaySquare(row, col, color))
            assertEquals(64, seen.size, "bijective mapping for color $color")
        }
    }

    @Test
    fun squareShading() {
        assertTrue(isDarkSquare(parseSquare("a1")), "a1 is dark")
        assertFalse(isDarkSquare(parseSquare("h1")), "h1 is light")
        assertFalse(isDarkSquare(parseSquare("a8")), "a8 is light")
        assertTrue(isDarkSquare(parseSquare("h8")), "h8 is dark")
        assertTrue(isDarkSquare(parseSquare("d4")), "d4 is dark")
        assertFalse(isDarkSquare(parseSquare("e4")), "e4 is light")
    }
}
