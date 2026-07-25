package dev.tyler.chess.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.buildDatabase
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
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
import dev.tyler.chess.ui.game.GameScreen

/** Games list — every game, live and finished, newest first. */
@InitialScreen
class HomeScreen(sealedActivity: SealedLightActivity) : LightScreen<Unit, HomeViewModel>(sealedActivity) {

    override val viewModelClass: Class<HomeViewModel> get() = HomeViewModel::class.java

    override fun createViewModel(): HomeViewModel = HomeViewModel(
        RoomGameStore.getInstance {
            lightContext.buildDatabase(ChessDatabase::class.java, RoomGameStore.DATABASE_NAME)
        }
    )

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val ui by viewModel.ui.collectAsState()
        LightTheme(colors = themeColors) {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background)
            ) {
                LightTopBar(center = LightTopBarCenter.Text("CHESS"))
                if (ui.ongoing.isEmpty() && ui.finished.isEmpty()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!ui.loading) {
                            LightText("No games yet.", variant = LightTextVariant.Copy, lighten = true)
                        }
                    }
                } else {
                    LightScrollView(
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp)
                    ) {
                        ui.ongoing.forEach { row ->
                            GameRowView(row) { openGame(row.id) }
                        }
                        if (ui.finished.isNotEmpty()) {
                            LightText(
                                "FINISHED",
                                variant = LightTextVariant.Fine,
                                lighten = true,
                                modifier = Modifier.padding(top = 18.dp, bottom = 4.dp),
                            )
                            ui.finished.forEach { row ->
                                GameRowView(row) { openGame(row.id) }
                            }
                        }
                    }
                }
                LightBottomBar(
                    items = listOf(LightBarButton.Text("NEW GAME", onClick = { openNewGame() }))
                )
            }
        }
    }

    private fun openGame(id: Long) {
        navigateTo({ sealed -> GameScreen(sealed, gameId = id, spec = null) })
    }

    private fun openNewGame() {
        navigateTo({ sealed -> NewGameScreen(sealed) }) { spec ->
            navigateTo({ sealed -> GameScreen(sealed, gameId = null, spec = spec) })
        }
    }
}

@Composable
private fun GameRowView(row: GameRow, onClick: () -> Unit) {
    val colors = LightThemeTokens.colors
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .border(1.dp, if (row.ongoing) colors.content else colors.contentSecondary)
            .lightClickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        LightText(row.title, variant = LightTextVariant.Copy)
        LightText(row.subtitle, variant = LightTextVariant.Fine, lighten = true)
    }
}
