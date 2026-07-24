package dev.tyler.chess.data

// Opponent kinds: v1 is LOCAL only; REMOTE arrives with correspondence (v2).
const val OPPONENT_LOCAL = "LOCAL"

// Outcomes; null outcome = ongoing.
const val OUTCOME_HUMAN_WIN = "HUMAN_WIN"
const val OUTCOME_BOT_WIN = "BOT_WIN"
const val OUTCOME_DRAW = "DRAW"
const val END_REASON_RESIGNED = "RESIGNED"

/** Snapshot of a game row. Display cache only — the moves are the truth. */
data class GameRecord(
    val id: Long,
    val opponent: String,
    val level: Int,
    val humanColor: Int,
    val outcome: String?,
    val endReason: String?,
    val moveCount: Int,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
)

data class MoveRecord(val ply: Int, val uci: String, val san: String)

/**
 * Persistence seam for games. The moves table is the source of truth —
 * every state is rebuilt by replaying a game's move list — while the game
 * row carries creation parameters plus derived display fields (and the one
 * fact replay cannot derive: resignation). Unit tests inject an in-memory
 * fake; the Room implementation is only exercised on a device.
 */
interface GameStore {
    suspend fun createGame(level: Int, humanColor: Int, nowMillis: Long): Long

    /** Newest first. */
    suspend fun games(): List<GameRecord>

    suspend fun game(id: Long): GameRecord?

    /** Ordered by ply. */
    suspend fun moves(gameId: Long): List<MoveRecord>

    suspend fun appendMove(gameId: Long, move: MoveRecord, nowMillis: Long)

    suspend fun finishGame(gameId: Long, outcome: String, endReason: String, nowMillis: Long)
}
