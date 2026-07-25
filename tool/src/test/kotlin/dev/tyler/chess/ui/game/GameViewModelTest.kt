package dev.tyler.chess.ui.game

import dev.tyler.chess.bot.Bot
import dev.tyler.chess.data.END_REASON_RESIGNED
import dev.tyler.chess.data.InMemoryGameStore
import dev.tyler.chess.data.MoveRecord
import dev.tyler.chess.data.OUTCOME_BOT_WIN
import dev.tyler.chess.engine.BLACK
import dev.tyler.chess.engine.KNIGHT
import dev.tyler.chess.engine.WHITE
import dev.tyler.chess.engine.parseSquare
import dev.tyler.chess.ui.COLOR_RANDOM
import dev.tyler.chess.ui.NewGameSpec
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var store: InMemoryGameStore

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        store = InMemoryGameStore()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun vm(
        gameId: Long? = null,
        spec: NewGameSpec? = NewGameSpec(WHITE, Bot.LEVEL_GENTLE),
        randomColor: Int = WHITE,
    ) = GameViewModel(
        existingGameId = gameId,
        spec = spec,
        store = store,
        botDispatcher = dispatcher,
        now = { 1_000L },
        pickRandomColor = { randomColor },
    )

    @Test
    fun newGameAsWhiteWaitsForTheHuman() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        val ui = vm.ui.value
        assertFalse(ui.loading, "loaded")
        assertEquals("Your move.", ui.statusLine, "white human moves first")
        assertEquals(0, ui.sans.size, "no moves yet")
        assertEquals(1, store.games().size, "game row created")
    }

    @Test
    fun newGameAsBlackGetsAnImmediateBotMove() = runTest(dispatcher) {
        val vm = vm(spec = NewGameSpec(BLACK, Bot.LEVEL_GENTLE))
        advanceUntilIdle()
        val ui = vm.ui.value
        assertEquals(1, ui.sans.size, "bot (white) moved first")
        assertEquals(1, store.moves(ui.gameId).size, "bot move persisted")
        assertEquals(BLACK, ui.sideToMove, "human (black) to move")
        assertEquals("Your move.", ui.statusLine, "back to the human")
    }

    @Test
    fun randomColorResolvesThroughInjectedPicker() = runTest(dispatcher) {
        val vm = vm(spec = NewGameSpec(COLOR_RANDOM, Bot.LEVEL_GENTLE), randomColor = BLACK)
        advanceUntilIdle()
        assertEquals(BLACK, vm.ui.value.humanColor, "picker decided the color")
        assertEquals(BLACK, store.games().first().humanColor, "and it was persisted")
    }

    @Test
    fun humanMoveDrawsABotReply() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.onSquareTap(parseSquare("e2"))
        assertTrue(parseSquare("e4") in vm.ui.value.legalTargets, "double push offered")
        vm.onSquareTap(parseSquare("e4"))
        advanceUntilIdle()
        val ui = vm.ui.value
        assertEquals(2, ui.sans.size, "human move + bot reply")
        assertEquals("e4", ui.sans.first(), "human SAN recorded")
        assertEquals(2, store.moves(ui.gameId).size, "both moves persisted")
        assertEquals(WHITE, ui.sideToMove, "human's turn again")
    }

    @Test
    fun tapOnOpponentPieceClearsSelection() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.onSquareTap(parseSquare("e2"))
        assertTrue(vm.ui.value.legalTargets.isNotEmpty(), "own piece selected")
        vm.onSquareTap(parseSquare("e7"))
        assertEquals(-1, vm.ui.value.selected, "opponent piece clears selection")
        assertTrue(vm.ui.value.legalTargets.isEmpty(), "no targets shown")
    }

    // The mid-think kill: a previous process died after the human's move was
    // persisted but before the bot replied. Resume replays and recomputes.
    @Test
    fun resumeRecomputesWhenBotIsToMove() = runTest(dispatcher) {
        val id = store.createGame(Bot.LEVEL_GENTLE, WHITE, 500L)
        store.appendMove(id, MoveRecord(0, "e2e4", "e4"), 600L)
        val vm = vm(gameId = id, spec = null)
        advanceUntilIdle()
        val ui = vm.ui.value
        assertEquals(2, store.moves(id).size, "bot recomputed and persisted its reply")
        assertEquals(WHITE, ui.sideToMove, "human to move after resume")
        assertEquals(2, ui.sans.size, "move list rebuilt plus reply")
    }

    @Test
    fun promotionOffersPickerAndPlaysChosenPiece() = runTest(dispatcher) {
        // 1.h4 g5 2.hxg5 e6 3.g6 e5 4.g7 e4 leaves g7 ready to capture-promote.
        val id = store.createGame(Bot.LEVEL_GENTLE, WHITE, 500L)
        val line = listOf("h2h4", "g7g5", "h4g5", "e7e6", "g5g6", "e6e5", "g6g7", "e5e4")
        line.forEachIndexed { i, uci -> store.appendMove(id, MoveRecord(i, uci, "-"), 600L + i) }
        val vm = vm(gameId = id, spec = null)
        advanceUntilIdle()
        vm.onSquareTap(parseSquare("g7"))
        assertTrue(parseSquare("h8") in vm.ui.value.legalTargets, "capture-promotion offered")
        vm.onSquareTap(parseSquare("h8"))
        assertTrue(vm.ui.value.promotionFrom >= 0, "promotion picker pending")
        vm.choosePromotion(KNIGHT)
        advanceUntilIdle()
        val moves = store.moves(id)
        assertEquals("g7h8n", moves[8].uci, "underpromotion persisted")
        assertEquals("gxh8=N", moves[8].san, "SAN rendered for the move list")
    }

    @Test
    fun resignConfirmsThenArchives() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.requestResign()
        assertTrue(vm.ui.value.confirmingResign, "confirmation required")
        vm.cancelResign()
        assertFalse(vm.ui.value.confirmingResign, "cancel keeps playing")
        vm.requestResign()
        vm.confirmResign()
        advanceUntilIdle()
        val ui = vm.ui.value
        assertTrue(ui.finished, "game over")
        assertEquals("Resigned — the computer wins.", ui.statusLine, "product voice")
        val record = store.game(ui.gameId)!!
        assertEquals(OUTCOME_BOT_WIN, record.outcome, "archived as a loss")
        assertEquals(END_REASON_RESIGNED, record.endReason, "reason recorded")
    }

    @Test
    fun finishedGameOpensAsArchiveWithoutThinking() = runTest(dispatcher) {
        val id = store.createGame(Bot.LEVEL_GENTLE, WHITE, 500L)
        val foolsMate = listOf("f2f3", "e7e5", "g2g4", "d8h4")
        foolsMate.forEachIndexed { i, uci -> store.appendMove(id, MoveRecord(i, uci, "-"), 600L + i) }
        val vm = vm(gameId = id, spec = null)
        advanceUntilIdle()
        val ui = vm.ui.value
        assertTrue(ui.finished, "checkmate on the board")
        assertEquals("Checkmate — the computer wins.", ui.statusLine, "white human was mated")
        assertEquals(4, store.moves(id).size, "no extra moves computed")
    }

    // Cross-module sweep regression: process death between the mating move's
    // insert and finishGame leaves outcome null — open() must heal the row
    // from the replayed truth so the games list stops showing it as live.
    @Test
    fun openHealsAGamesRowOrphanedBeforeFinishGame() = runTest(dispatcher) {
        val id = store.createGame(Bot.LEVEL_GENTLE, WHITE, 500L)
        val foolsMate = listOf("f2f3", "e7e5", "g2g4", "d8h4")
        foolsMate.forEachIndexed { i, uci -> store.appendMove(id, MoveRecord(i, uci, "-"), 600L + i) }
        // outcome deliberately left null: the "orphaned row" state.
        val vm = vm(gameId = id, spec = null)
        advanceUntilIdle()
        val record = store.game(id)!!
        assertEquals(OUTCOME_BOT_WIN, record.outcome, "outcome reconciled from replay")
        assertEquals("CHECKMATE", record.endReason, "end reason reconciled")
        assertTrue(vm.ui.value.finished, "opens as archive")
    }

    @Test
    fun resignDoesNotReRenderTheBoard() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.onSquareTap(parseSquare("e2"))
        vm.onSquareTap(parseSquare("e4"))
        advanceUntilIdle()
        val squaresBefore = vm.ui.value.squares
        vm.requestResign()
        vm.confirmResign()
        advanceUntilIdle()
        assertEquals(squaresBefore, vm.ui.value.squares, "resign must not snapshot the board")
        assertTrue(vm.ui.value.finished, "archived")
        assertEquals("Resigned — the computer wins.", vm.ui.value.statusLine, "status set directly")
    }

    @Test
    fun unreadableMoveListVoidsTheGameWithoutCrashing() = runTest(dispatcher) {
        val id = store.createGame(Bot.LEVEL_GENTLE, WHITE, 500L)
        store.appendMove(id, MoveRecord(0, "e2e5", "-"), 600L) // illegal
        val vm = vm(gameId = id, spec = null)
        advanceUntilIdle()
        val ui = vm.ui.value
        assertTrue(ui.finished, "voided, not playable")
        assertEquals("This game's record is unreadable.", ui.statusLine, "quiet failure")
    }

    // Rule-boundary regression: resigning while the promotion picker is
    // pending must not let the pending promotion append a move to the
    // archived game.
    @Test
    fun resignWhilePromotionPendingDropsThePromotion() = runTest(dispatcher) {
        val id = store.createGame(Bot.LEVEL_GENTLE, WHITE, 500L)
        val line = listOf("h2h4", "g7g5", "h4g5", "e7e6", "g5g6", "e6e5", "g6g7", "e5e4")
        line.forEachIndexed { i, uci -> store.appendMove(id, MoveRecord(i, uci, "-"), 600L + i) }
        val vm = vm(gameId = id, spec = null)
        advanceUntilIdle()
        vm.onSquareTap(parseSquare("g7"))
        vm.onSquareTap(parseSquare("h8"))
        assertTrue(vm.ui.value.promotionFrom >= 0, "promotion pending")
        vm.requestResign()
        vm.confirmResign()
        advanceUntilIdle()
        vm.choosePromotion(KNIGHT)
        advanceUntilIdle()
        assertEquals(8, store.moves(id).size, "no move appended after resign")
        assertTrue(vm.ui.value.finished, "still archived")
    }

    @Test
    fun missingGameShowsQuietError() = runTest(dispatcher) {
        val vm = vm(gameId = 999L, spec = null)
        advanceUntilIdle()
        assertTrue(vm.ui.value.finished, "nothing to play")
        assertEquals("This game could not be opened.", vm.ui.value.statusLine, "quiet failure")
    }
}
