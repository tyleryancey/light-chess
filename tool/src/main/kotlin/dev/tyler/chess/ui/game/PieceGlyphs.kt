package dev.tyler.chess.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.tyler.chess.engine.BISHOP
import dev.tyler.chess.engine.BLACK
import dev.tyler.chess.engine.KING
import dev.tyler.chess.engine.KNIGHT
import dev.tyler.chess.engine.PAWN
import dev.tyler.chess.engine.QUEEN
import dev.tyler.chess.engine.ROOK
import dev.tyler.chess.engine.colorOf
import dev.tyler.chess.engine.typeOf

/**
 * Original piece glyphs as simple geometric line art — designed here, lifted
 * from no existing chess set (the charter's license rule). Both sides draw in
 * the theme's content color; the black side is filled solid, the white side
 * is an outline knocked out with the background color — the classic
 * monochrome distinction. Coordinates are normalized 0..1, y down.
 */
internal fun DrawScope.drawPiece(piece: Int, content: Color, background: Color) {
    val filled = colorOf(piece) == BLACK
    val s = size.minDimension
    val stroke = Stroke(width = s * 0.05f)
    val detail = if (filled) background else content

    fun poly(vararg pts: Float) {
        val path = Path()
        path.moveTo(pts[0] * s, pts[1] * s)
        var i = 2
        while (i < pts.size) {
            path.lineTo(pts[i] * s, pts[i + 1] * s)
            i += 2
        }
        path.close()
        drawPath(path, if (filled) content else background, style = Fill)
        drawPath(path, content, style = stroke)
    }

    fun disc(cx: Float, cy: Float, r: Float) {
        drawCircle(if (filled) content else background, r * s, Offset(cx * s, cy * s), style = Fill)
        drawCircle(content, r * s, Offset(cx * s, cy * s), style = stroke)
    }

    fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
        drawLine(detail, Offset(x1 * s, y1 * s), Offset(x2 * s, y2 * s), strokeWidth = s * 0.045f)
    }

    when (typeOf(piece)) {
        PAWN -> {
            poly(0.26f, 0.82f, 0.74f, 0.82f, 0.74f, 0.92f, 0.26f, 0.92f)
            poly(0.40f, 0.44f, 0.60f, 0.44f, 0.68f, 0.82f, 0.32f, 0.82f)
            disc(0.50f, 0.30f, 0.14f)
        }
        ROOK -> {
            poly(0.24f, 0.86f, 0.76f, 0.86f, 0.76f, 0.94f, 0.24f, 0.94f)
            poly(
                0.30f, 0.86f, 0.30f, 0.40f, 0.26f, 0.40f, 0.26f, 0.22f, 0.38f, 0.22f, 0.38f, 0.30f,
                0.45f, 0.30f, 0.45f, 0.22f, 0.55f, 0.22f, 0.55f, 0.30f, 0.62f, 0.30f, 0.62f, 0.22f,
                0.74f, 0.22f, 0.74f, 0.40f, 0.70f, 0.40f, 0.70f, 0.86f
            )
        }
        KNIGHT -> {
            poly(0.28f, 0.86f, 0.74f, 0.86f, 0.74f, 0.94f, 0.28f, 0.94f)
            poly(
                0.32f, 0.86f, 0.34f, 0.72f, 0.42f, 0.56f, 0.36f, 0.46f, 0.28f, 0.40f, 0.34f, 0.30f,
                0.46f, 0.24f, 0.52f, 0.10f, 0.58f, 0.22f, 0.70f, 0.30f, 0.72f, 0.46f, 0.66f, 0.62f,
                0.62f, 0.74f, 0.66f, 0.86f
            )
            line(0.52f, 0.30f, 0.58f, 0.32f)
        }
        BISHOP -> {
            poly(0.28f, 0.84f, 0.72f, 0.84f, 0.72f, 0.92f, 0.28f, 0.92f)
            poly(0.34f, 0.68f, 0.66f, 0.68f, 0.66f, 0.76f, 0.34f, 0.76f)
            poly(0.50f, 0.16f, 0.64f, 0.38f, 0.58f, 0.62f, 0.42f, 0.62f, 0.36f, 0.38f)
            disc(0.50f, 0.09f, 0.045f)
            line(0.46f, 0.30f, 0.57f, 0.44f)
        }
        QUEEN -> {
            poly(0.22f, 0.84f, 0.78f, 0.84f, 0.78f, 0.92f, 0.22f, 0.92f)
            poly(0.28f, 0.62f, 0.72f, 0.62f, 0.78f, 0.84f, 0.22f, 0.84f)
            poly(
                0.26f, 0.62f, 0.20f, 0.28f, 0.37f, 0.44f, 0.50f, 0.22f, 0.63f, 0.44f, 0.80f, 0.28f,
                0.74f, 0.62f
            )
            disc(0.20f, 0.21f, 0.04f)
            disc(0.50f, 0.14f, 0.04f)
            disc(0.80f, 0.21f, 0.04f)
        }
        KING -> {
            poly(0.22f, 0.84f, 0.78f, 0.84f, 0.78f, 0.92f, 0.22f, 0.92f)
            poly(0.30f, 0.46f, 0.70f, 0.46f, 0.76f, 0.84f, 0.24f, 0.84f)
            poly(0.34f, 0.30f, 0.66f, 0.30f, 0.70f, 0.46f, 0.30f, 0.46f)
            poly(0.47f, 0.06f, 0.53f, 0.06f, 0.53f, 0.26f, 0.47f, 0.26f)
            poly(0.40f, 0.13f, 0.60f, 0.13f, 0.60f, 0.19f, 0.40f, 0.19f)
        }
    }
}
