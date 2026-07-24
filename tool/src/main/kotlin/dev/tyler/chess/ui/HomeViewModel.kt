package dev.tyler.chess.ui

import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SimpleLightScreen
import dev.tyler.chess.data.END_REASON_RESIGNED
import dev.tyler.chess.data.GameStore
import dev.tyler.chess.data.OUTCOME_BOT_WIN
import dev.tyler.chess.data.OUTCOME_HUMAN_WIN
import dev.tyler.chess.engine.WHITE
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GameRow(
    val id: Long,
    val title: String,
    val subtitle: String,
    val ongoing: Boolean,
)

data class HomeUiState(
    val loading: Boolean = true,
    val rows: List<GameRow> = emptyList(),
)

class HomeViewModel(private val store: GameStore) : LightViewModel<Unit>() {
    private val _ui = MutableStateFlow(HomeUiState())
    val ui = _ui.asStateFlow()

    init {
        refresh()
    }

    // Refresh on every show: returning from a game must reflect its new state.
    override fun onScreenShow(screen: SimpleLightScreen<Unit>) {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val rows = store.games().map { g ->
                val side = if (g.humanColor == WHITE) "White" else "Black"
                val subtitle = when {
                    g.outcome == null -> {
                        val humanToMove = (g.moveCount % 2 == 0) == (g.humanColor == WHITE)
                        if (humanToMove) "Your move" else "The computer is to move"
                    }
                    g.endReason == END_REASON_RESIGNED -> "Resigned"
                    g.outcome == OUTCOME_HUMAN_WIN -> "You won"
                    g.outcome == OUTCOME_BOT_WIN -> "The computer won"
                    else -> "Drawn"
                }
                GameRow(
                    id = g.id,
                    title = "${levelName(g.level)} — playing $side",
                    subtitle = subtitle,
                    ongoing = g.outcome == null,
                )
            }
            _ui.update { HomeUiState(loading = false, rows = rows) }
        }
    }
}
