package dev.tyler.chess.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.buildDatabase
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.lightClickable
import dev.tyler.chess.data.ChessDatabase
import dev.tyler.chess.data.RoomGameStore
import dev.tyler.chess.engine.BISHOP
import dev.tyler.chess.engine.KNIGHT
import dev.tyler.chess.engine.QUEEN
import dev.tyler.chess.engine.ROOK
import dev.tyler.chess.engine.WHITE
import dev.tyler.chess.engine.pieceOf
import dev.tyler.chess.ui.NewGameSpec
import dev.tyler.chess.ui.levelName

/**
 * One game against the computer. Opened either with an existing [gameId]
 * (games list, resume) or a [spec] for a brand-new game (the new-game flow).
 */
class GameScreen(
    sealedActivity: SealedLightActivity,
    private val gameId: Long?,
    private val spec: NewGameSpec?,
) : LightScreen<Unit, GameViewModel>(sealedActivity) {

    override val viewModelClass: Class<GameViewModel> get() = GameViewModel::class.java

    override fun createViewModel(): GameViewModel = GameViewModel(
        existingGameId = gameId,
        spec = spec,
        store = RoomGameStore.getInstance {
            lightContext.buildDatabase(ChessDatabase::class.java, RoomGameStore.DATABASE_NAME)
        },
    )

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val ui by viewModel.ui.collectAsState()
        LightTheme(colors = themeColors) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background)
            ) {
                Column(Modifier.fillMaxSize()) {
                    LightTopBar(
                        leftButton = LightBarButton.LightIcon(LightIcons.BACK, onClick = { goBack(Unit) }),
                        center = LightTopBarCenter.Text(
                            "${levelName(ui.level).uppercase()} · " +
                                if (ui.humanColor == WHITE) "WHITE" else "BLACK"
                        ),
                    )
                    LightText(
                        text = ui.statusLine,
                        variant = LightTextVariant.Copy,
                        align = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                    )
                    // Weighted box so the board aspect-fits the REMAINING
                    // height — a full-width board overflows the 1080x1240
                    // panel and pushes the move list and RESIGN off-screen.
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BoardView(ui = ui, onTap = viewModel::onSquareTap)
                    }
                    LightScrollView(
                        Modifier
                            .height(96.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        LightText(
                            text = movetext(ui.sans),
                            variant = LightTextVariant.Detail,
                            monospace = true,
                            lighten = true,
                        )
                    }
                    LightBottomBar(items = bottomItems(ui))
                }
                if (ui.promotionFrom >= 0) {
                    PromotionOverlay(ui.humanColor, viewModel::choosePromotion, viewModel::dismissPromotion)
                }
            }
        }
    }

    private fun bottomItems(ui: GameUiState): List<LightBarButton?> = when {
        ui.finished || ui.loading -> emptyList()
        ui.confirmingResign -> listOf(
            LightBarButton.Text("KEEP PLAYING", onClick = viewModel::cancelResign),
            LightBarButton.Text("RESIGN", onClick = viewModel::confirmResign),
        )
        else -> listOf(LightBarButton.Text("RESIGN", onClick = viewModel::requestResign))
    }

    private fun movetext(sans: List<String>): String = buildString {
        sans.forEachIndexed { i, san ->
            if (i % 2 == 0) {
                if (i > 0) append("   ")
                append(1 + i / 2).append(". ")
            } else {
                append(' ')
            }
            append(san)
        }
    }
}

@Composable
private fun PromotionOverlay(
    humanColor: Int,
    onChoose: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LightThemeTokens.colors
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.background.copy(alpha = 0.88f))
            .lightClickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LightText("Promote to", variant = LightTextVariant.Copy)
            Row(Modifier.padding(top = 12.dp)) {
                for (type in intArrayOf(QUEEN, ROOK, BISHOP, KNIGHT)) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .padding(4.dp)
                            .lightClickable { onChoose(type) }
                    ) {
                        Canvas(Modifier.fillMaxSize().aspectRatio(1f)) {
                            inset(size.minDimension * 0.08f) {
                                drawPiece(pieceOf(humanColor, type), colors.content, colors.background)
                            }
                        }
                    }
                }
            }
        }
    }
}
