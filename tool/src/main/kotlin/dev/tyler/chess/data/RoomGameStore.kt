package dev.tyler.chess.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Room-backed [GameStore]. Process-wide singleton so every screen shares one
 * database (authenticator precedent); the database itself is built lazily by
 * the first screen through `lightContext.buildDatabase`.
 */
internal class RoomGameStore private constructor(
    databaseProvider: () -> ChessDatabase,
) : GameStore {
    private val dao by lazy { databaseProvider().gameDao() }

    override suspend fun createGame(level: Int, humanColor: Int, nowMillis: Long): Long =
        withContext(Dispatchers.IO) {
            dao.insertGame(
                GameEntity(
                    opponent = OPPONENT_LOCAL,
                    level = level,
                    humanColor = humanColor,
                    outcome = null,
                    endReason = null,
                    moveCount = 0,
                    createdAtMillis = nowMillis,
                    updatedAtMillis = nowMillis,
                )
            )
        }

    override suspend fun games(): List<GameRecord> =
        withContext(Dispatchers.IO) { dao.games().map { it.toRecord() } }

    override suspend fun game(id: Long): GameRecord? =
        withContext(Dispatchers.IO) { dao.game(id)?.toRecord() }

    override suspend fun moves(gameId: Long): List<MoveRecord> =
        withContext(Dispatchers.IO) { dao.moves(gameId).map { MoveRecord(it.ply, it.uci, it.san) } }

    override suspend fun appendMove(gameId: Long, move: MoveRecord, nowMillis: Long) =
        withContext(Dispatchers.IO) {
            dao.insertMove(MoveEntity(gameId, move.ply, move.uci, move.san))
            dao.touchGame(gameId, move.ply + 1, nowMillis)
        }

    override suspend fun finishGame(gameId: Long, outcome: String, endReason: String, nowMillis: Long) =
        withContext(Dispatchers.IO) { dao.finishGame(gameId, outcome, endReason, nowMillis) }

    private fun GameEntity.toRecord() = GameRecord(
        id = id,
        opponent = opponent,
        level = level,
        humanColor = humanColor,
        outcome = outcome,
        endReason = endReason,
        moveCount = moveCount,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
    )

    companion object {
        const val DATABASE_NAME = "chess-games"

        @Volatile
        private var instance: RoomGameStore? = null

        fun getInstance(databaseProvider: () -> ChessDatabase): RoomGameStore =
            instance ?: synchronized(this) {
                instance ?: RoomGameStore(databaseProvider).also { instance = it }
            }
    }
}
