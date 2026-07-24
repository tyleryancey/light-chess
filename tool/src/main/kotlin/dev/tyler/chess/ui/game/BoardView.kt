package dev.tyler.chess.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.lightClickable
import dev.tyler.chess.engine.EMPTY

/**
 * The monochrome board. Cells are weighted boxes, so the framework does the
 * tap hit-testing (sudoku precedent — no pixel math); dark squares carry a
 * translucent content-color wash (the charter's "texture/weight in
 * grayscale"), and the board flips so the human plays up from the bottom.
 */
@Composable
fun BoardView(ui: GameUiState, onTap: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = LightThemeTokens.colors
    Column(modifier.aspectRatio(1f)) {
        for (row in 0..7) {
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                for (col in 0..7) {
                    val square = displaySquare(row, col, ui.humanColor)
                    val piece = ui.squares[square]
                    androidx.compose.foundation.layout.Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .lightClickable { onTap(square) }
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            if (isDarkSquare(square)) {
                                drawRect(colors.content.copy(alpha = 0.15f))
                            }
                            if (square == ui.lastMoveFrom || square == ui.lastMoveTo) {
                                drawRect(colors.content.copy(alpha = 0.10f))
                            }
                            if (square == ui.selected) {
                                drawRect(colors.content, style = Stroke(width = size.minDimension * 0.07f))
                            }
                            if (piece != EMPTY) {
                                inset(size.minDimension * 0.10f) {
                                    drawPiece(piece, colors.content, colors.background)
                                }
                            }
                            if (square in ui.legalTargets) {
                                if (piece == EMPTY) {
                                    drawCircle(
                                        colors.content.copy(alpha = 0.55f),
                                        radius = size.minDimension * 0.13f,
                                        center = Offset(size.width / 2f, size.height / 2f),
                                    )
                                } else {
                                    drawCircle(
                                        colors.content,
                                        radius = size.minDimension * 0.42f,
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        style = Stroke(width = size.minDimension * 0.05f),
                                    )
                                }
                            }
                            if (square == ui.checkSquare) {
                                drawCircle(
                                    colors.content,
                                    radius = size.minDimension * 0.46f,
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    style = Stroke(width = size.minDimension * 0.035f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
