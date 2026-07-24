package dev.tyler.chess.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.lightClickable
import dev.tyler.chess.bot.Bot
import dev.tyler.chess.engine.BLACK
import dev.tyler.chess.engine.WHITE

/**
 * The entire new-game flow, per the charter: choose a color, choose a level,
 * start. Color and level live here — in game creation, never in settings.
 */
class NewGameScreen(sealedActivity: SealedLightActivity) : SimpleLightScreen<NewGameSpec>(sealedActivity) {

    private var colorChoice by mutableStateOf(COLOR_RANDOM)
    private var level by mutableStateOf(Bot.LEVEL_GENTLE)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        LightTheme(colors = themeColors) {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background)
            ) {
                LightTopBar(
                    leftButton = LightBarButton.LightIcon(LightIcons.BACK, onClick = { goBack() }),
                    center = LightTopBarCenter.Text("NEW GAME"),
                )
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    LightText(
                        "Play as",
                        variant = LightTextVariant.Fine,
                        lighten = true,
                        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp),
                    )
                    Row {
                        Option("WHITE", colorChoice == WHITE, Modifier.weight(1f)) { colorChoice = WHITE }
                        Option("RANDOM", colorChoice == COLOR_RANDOM, Modifier.weight(1f)) { colorChoice = COLOR_RANDOM }
                        Option("BLACK", colorChoice == BLACK, Modifier.weight(1f)) { colorChoice = BLACK }
                    }
                    LightText(
                        "The computer plays",
                        variant = LightTextVariant.Fine,
                        lighten = true,
                        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
                    )
                    Row {
                        Option("GENTLE", level == Bot.LEVEL_GENTLE, Modifier.weight(1f)) { level = Bot.LEVEL_GENTLE }
                        Option("FAIR", level == Bot.LEVEL_FAIR, Modifier.weight(1f)) { level = Bot.LEVEL_FAIR }
                        Option("STRONG", level == Bot.LEVEL_STRONG, Modifier.weight(1f)) { level = Bot.LEVEL_STRONG }
                    }
                }
                LightBottomBar(
                    items = listOf(
                        LightBarButton.Text("START", onClick = { goBack(NewGameSpec(colorChoice, level)) })
                    )
                )
            }
        }
    }
}

@Composable
private fun Option(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = LightThemeTokens.colors
    Box(
        modifier
            .padding(3.dp)
            .height(44.dp)
            .then(
                if (selected) Modifier.background(colors.content)
                else Modifier.border(1.dp, colors.contentSecondary)
            )
            .lightClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        LightText(
            text = label,
            variant = LightTextVariant.Fine,
            color = if (selected) colors.background else colors.content,
        )
    }
}
