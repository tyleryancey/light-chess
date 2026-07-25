package dev.tyler.chess.ui

import dev.tyler.chess.bot.Bot
import dev.tyler.chess.data.InMemoryGameStore
import dev.tyler.chess.data.MoveRecord
import dev.tyler.chess.data.OUTCOME_BOT_WIN
import dev.tyler.chess.engine.BLACK
import dev.tyler.chess.engine.WHITE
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
class HomeViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun rowsAreNewestFirstWithReadableSubtitles() = runTest(dispatcher) {
        val store = InMemoryGameStore()
        val ongoing = store.createGame(Bot.LEVEL_GENTLE, WHITE, nowMillis = 100L)
        store.appendMove(ongoing, MoveRecord(0, "e2e4", "e4"), nowMillis = 300L)
        val resignedGame = store.createGame(Bot.LEVEL_STRONG, BLACK, nowMillis = 200L)
        store.finishGame(resignedGame, OUTCOME_BOT_WIN, "RESIGNED", nowMillis = 250L)

        val vm = HomeViewModel(store)
        vm.refresh()
        advanceUntilIdle()

        val ui = vm.ui.value
        assertFalse(ui.loading, "loaded")
        assertEquals(1, ui.ongoing.size, "one live game")
        assertEquals(1, ui.finished.size, "one archived game")
        assertEquals(ongoing, ui.ongoing[0].id, "live game in the live section")
        assertEquals("Gentle — playing White", ui.ongoing[0].title, "level and side")
        assertEquals("The computer is to move", ui.ongoing[0].subtitle, "one ply in, black to move")
        assertTrue(ui.ongoing[0].ongoing, "still live")
        assertEquals("Resigned", ui.finished[0].subtitle, "archived state")
        assertFalse(ui.finished[0].ongoing, "archived")
    }
}
