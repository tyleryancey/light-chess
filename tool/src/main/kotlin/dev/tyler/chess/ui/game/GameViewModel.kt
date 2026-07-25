package dev.tyler.chess.ui.game

import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.LightViewModel
import dev.tyler.chess.bot.Bot
import dev.tyler.chess.bot.SearchLimits
import dev.tyler.chess.data.END_REASON_RESIGNED
import dev.tyler.chess.data.GameRecord
import dev.tyler.chess.data.GameStore
import dev.tyler.chess.data.MoveRecord
import dev.tyler.chess.data.OUTCOME_BOT_WIN
import dev.tyler.chess.data.OUTCOME_DRAW
import dev.tyler.chess.data.OUTCOME_HUMAN_WIN
import dev.tyler.chess.engine.BISHOP
import dev.tyler.chess.engine.Board
import dev.tyler.chess.engine.EMPTY
import dev.tyler.chess.engine.GameStatus
import dev.tyler.chess.engine.KNIGHT
import dev.tyler.chess.engine.NO_MOVE
import dev.tyler.chess.engine.PAWN
import dev.tyler.chess.engine.ROOK
import dev.tyler.chess.engine.WHITE
import dev.tyler.chess.engine.San
import dev.tyler.chess.engine.colorOf
import dev.tyler.chess.engine.moveFrom
import dev.tyler.chess.engine.moveTo
import dev.tyler.chess.engine.moveToUci
import dev.tyler.chess.engine.parseSquare
import dev.tyler.chess.engine.rankOf
import dev.tyler.chess.engine.squareName
import dev.tyler.chess.engine.typeOf
import dev.tyler.chess.ui.COLOR_RANDOM
import dev.tyler.chess.ui.NewGameSpec
import kotlin.coroutines.coroutineContext
import kotlin.random.Random
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class GameUiState(
    val loading: Boolean = true,
    val gameId: Long = 0,
    val level: Int = Bot.LEVEL_GENTLE,
    val humanColor: Int = WHITE,
    val squares: List<Int> = List(64) { EMPTY },
    val sideToMove: Int = WHITE,
    val selected: Int = -1,
    val legalTargets: Set<Int> = emptySet(),
    val lastMoveFrom: Int = -1,
    val lastMoveTo: Int = -1,
    val checkSquare: Int = -1,
    val sans: List<String> = emptyList(),
    val thinking: Boolean = false,
    val statusLine: String = "",
    val finished: Boolean = false,
    val promotionFrom: Int = -1,
    val promotionTo: Int = -1,
    val confirmingResign: Boolean = false,
)

/**
 * Solo game logic. The board is rebuilt by replaying the persisted move list
 * (the charter's resume rule: ViewModels are in-memory only, so process death
 * loses everything except the moves table). If the computer is to move after
 * a replay — including a relaunch that interrupted its think — it simply
 * recomputes; no transient search state is ever persisted.
 *
 * Bot searches run on [botDispatcher] with cancellation wired to this
 * coroutine's job, so backing out of the screen aborts the search within a
 * few thousand nodes and the interrupted move is never written.
 *
 * Seeds derive from (gameId, ply), so a resumed think recomputes the same
 * move the interrupted process would have chosen — unless the wall-clock
 * deadline backstop fired, which by design trades that determinism for the
 * charter's ~2 s think promise.
 */
class GameViewModel(
    private val existingGameId: Long?,
    private val spec: NewGameSpec?,
    private val store: GameStore,
    private val botDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val now: () -> Long = System::currentTimeMillis,
    private val pickRandomColor: () -> Int = { Random.nextInt(2) },
    private val thinkDeadlineNanos: Long = 1_900_000_000L,
) : LightViewModel<Unit>() {

    private val _ui = MutableStateFlow(GameUiState())
    val ui = _ui.asStateFlow()

    private lateinit var board: Board
    private var gameId = 0L
    private var humanColor = WHITE
    private var level = Bot.LEVEL_GENTLE
    private var resigned = false

    init {
        viewModelScope.launch { open() }
    }

    private suspend fun open() {
        val record: GameRecord? = if (existingGameId != null) {
            gameId = existingGameId
            store.game(existingGameId)
        } else {
            val chosen = spec ?: NewGameSpec(COLOR_RANDOM, Bot.LEVEL_GENTLE)
            val color = if (chosen.colorChoice == COLOR_RANDOM) pickRandomColor() else chosen.colorChoice
            gameId = store.createGame(chosen.level, color, now())
            store.game(gameId)
        }
        if (record == null) {
            _ui.update { it.copy(loading = false, finished = true, statusLine = "This game could not be opened.") }
            return
        }
        humanColor = record.humanColor
        level = record.level
        resigned = record.endReason == END_REASON_RESIGNED
        val moves = store.moves(gameId)
        board = try {
            withContext(botDispatcher) { Board.replay(moves.map { it.uci }) }
        } catch (invalid: IllegalArgumentException) {
            // Charter rule: an unreadable record voids the game, never crashes.
            _ui.update { it.copy(loading = false, finished = true, statusLine = "This game's record is unreadable.") }
            return
        }
        // Heal a games row orphaned by process death between the final move's
        // insert and finishGame: the moves are the truth, the row is cache.
        val replayedStatus = board.status()
        if (!resigned && record.outcome == null && replayedStatus != GameStatus.ONGOING) {
            val outcome = when {
                replayedStatus == GameStatus.CHECKMATE && board.sideToMove == humanColor -> OUTCOME_BOT_WIN
                replayedStatus == GameStatus.CHECKMATE -> OUTCOME_HUMAN_WIN
                else -> OUTCOME_DRAW
            }
            withContext(NonCancellable) {
                store.finishGame(gameId, outcome, replayedStatus.name, now())
            }
        }
        _ui.update {
            it.copy(
                loading = false,
                gameId = gameId,
                level = level,
                humanColor = humanColor,
                sans = moves.map { move -> move.san },
            )
        }
        val last = moves.lastOrNull()
        publish(
            lastFrom = last?.let { move -> parseSquare(move.uci.substring(0, 2)) } ?: -1,
            lastTo = last?.let { move -> parseSquare(move.uci.substring(2, 4)) } ?: -1,
        )
        maybeThink()
    }

    fun onSquareTap(square: Int) {
        val s = _ui.value
        if (s.loading || s.finished || s.thinking || s.promotionFrom >= 0) return
        if (board.sideToMove != humanColor) return
        if (s.selected >= 0 && square in s.legalTargets) {
            beginHumanMove(s.selected, square)
            return
        }
        val piece = board.pieceAt(square)
        if (piece != EMPTY && colorOf(piece) == humanColor) {
            val targets = HashSet<Int>()
            for (m in board.legalMovesFrom(square)) targets.add(moveTo(m))
            _ui.update { it.copy(selected = square, legalTargets = targets) }
        } else {
            _ui.update { it.copy(selected = -1, legalTargets = emptySet()) }
        }
    }

    private fun beginHumanMove(from: Int, to: Int) {
        if (typeOf(board.pieceAt(from)) == PAWN && (rankOf(to) == 7 || rankOf(to) == 0)) {
            _ui.update {
                it.copy(promotionFrom = from, promotionTo = to, selected = -1, legalTargets = emptySet())
            }
            return
        }
        playHuman(squareName(from) + squareName(to))
    }

    fun choosePromotion(pieceType: Int) {
        val s = _ui.value
        if (s.promotionFrom < 0) return
        val suffix = when (pieceType) {
            KNIGHT -> "n"
            BISHOP -> "b"
            ROOK -> "r"
            else -> "q"
        }
        val uci = squareName(s.promotionFrom) + squareName(s.promotionTo) + suffix
        _ui.update { it.copy(promotionFrom = -1, promotionTo = -1) }
        playHuman(uci)
    }

    fun dismissPromotion() {
        _ui.update { it.copy(promotionFrom = -1, promotionTo = -1, selected = -1, legalTargets = emptySet()) }
    }

    private fun playHuman(uci: String) {
        viewModelScope.launch {
            // Same boundary onSquareTap guards: a resign (or any finish) can
            // land while a promotion picker is pending — never move after it.
            if (resigned || _ui.value.finished) return@launch
            val m = board.uciToMove(uci)
            if (m == NO_MOVE) {
                _ui.update { it.copy(selected = -1, legalTargets = emptySet()) }
                return@launch
            }
            commitMove(m)
            maybeThink()
        }
    }

    fun requestResign() {
        if (_ui.value.loading || _ui.value.finished) return
        _ui.update { it.copy(confirmingResign = true) }
    }

    fun cancelResign() {
        _ui.update { it.copy(confirmingResign = false) }
    }

    fun confirmResign() {
        if (_ui.value.finished || resigned) return
        resigned = true
        viewModelScope.launch {
            withContext(NonCancellable) {
                store.finishGame(gameId, OUTCOME_BOT_WIN, END_REASON_RESIGNED, now())
            }
            // No publish(): a resign can land while the search is mutating the
            // board on another thread, and publish snapshots the board. Only
            // status fields change; the last stable position stays on screen.
            _ui.update {
                it.copy(
                    confirmingResign = false,
                    promotionFrom = -1,
                    promotionTo = -1,
                    selected = -1,
                    legalTargets = emptySet(),
                    checkSquare = -1,
                    thinking = false,
                    finished = true,
                    statusLine = "Resigned — the computer wins.",
                )
            }
        }
    }

    /** Persists the move (shielded — screen teardown must not lose it), then re-renders. */
    private suspend fun commitMove(m: Int) {
        val san = San.render(board, m)
        val ply = _ui.value.sans.size
        board.makeMove(m)
        val status = board.status()
        withContext(NonCancellable) {
            store.appendMove(gameId, MoveRecord(ply, moveToUci(m), san), now())
            if (status != GameStatus.ONGOING) {
                val outcome = when {
                    status == GameStatus.CHECKMATE && board.sideToMove == humanColor -> OUTCOME_BOT_WIN
                    status == GameStatus.CHECKMATE -> OUTCOME_HUMAN_WIN
                    else -> OUTCOME_DRAW
                }
                store.finishGame(gameId, outcome, status.name, now())
            }
        }
        _ui.update { it.copy(sans = it.sans + san) }
        publish(lastFrom = moveFrom(m), lastTo = moveTo(m))
    }

    private suspend fun maybeThink() {
        if (resigned || _ui.value.finished) return
        if (board.status() != GameStatus.ONGOING) return
        if (board.sideToMove == humanColor) return
        publish(lastFrom = _ui.value.lastMoveFrom, lastTo = _ui.value.lastMoveTo, thinking = true)
        val seed = gameId * 100_000L + _ui.value.sans.size
        val thinkingJob = coroutineContext.job
        val started = now()
        val chosen = withContext(botDispatcher) {
            val base = Bot.limitsFor(level)
            val limits = SearchLimits(base.maxDepth, base.maxNodes, System.nanoTime() + thinkDeadlineNanos)
            Bot.chooseMove(board, level, seed, limits, cancelled = { !thinkingJob.isActive })
        }
        if (!thinkingJob.isActive || resigned || _ui.value.finished) return
        // M3 device timing measurement; shows in logcat under System.out.
        println("chess think: level $level ply ${_ui.value.sans.size} took ${now() - started} ms")
        if (chosen == NO_MOVE) {
            publish(lastFrom = _ui.value.lastMoveFrom, lastTo = _ui.value.lastMoveTo)
            return
        }
        commitMove(chosen)
    }

    private fun publish(lastFrom: Int = -1, lastTo: Int = -1, thinking: Boolean = false) {
        val status = if (resigned) GameStatus.ONGOING else board.status()
        val finished = resigned || status != GameStatus.ONGOING
        val inCheck = !finished && board.isCheck()
        val line = when {
            resigned -> "Resigned — the computer wins."
            status == GameStatus.CHECKMATE ->
                if (board.sideToMove == humanColor) "Checkmate — the computer wins." else "Checkmate — you win."
            status == GameStatus.STALEMATE -> "Stalemate — drawn."
            status == GameStatus.DRAW_FIFTY -> "Drawn — fifty quiet moves."
            status == GameStatus.DRAW_THREEFOLD -> "Drawn — threefold repetition."
            status == GameStatus.DRAW_MATERIAL -> "Drawn — no mating material."
            thinking || board.sideToMove != humanColor -> "Thinking…"
            inCheck -> "Check — your move."
            else -> "Your move."
        }
        _ui.update {
            it.copy(
                squares = List(64) { sq -> board.pieceAt(sq) },
                sideToMove = board.sideToMove,
                selected = -1,
                legalTargets = emptySet(),
                lastMoveFrom = lastFrom,
                lastMoveTo = lastTo,
                checkSquare = if (inCheck) board.kingSq[board.sideToMove] else -1,
                thinking = thinking,
                finished = finished,
                statusLine = line,
            )
        }
    }
}
