package dev.tyler.chess.data

/** Test double: same contract as the Room store, no Android involved. */
class InMemoryGameStore : GameStore {
    private var nextId = 1L
    private val gamesById = LinkedHashMap<Long, GameRecord>()
    private val movesById = HashMap<Long, MutableList<MoveRecord>>()

    override suspend fun createGame(level: Int, humanColor: Int, nowMillis: Long): Long {
        val id = nextId++
        gamesById[id] = GameRecord(
            id = id,
            opponent = OPPONENT_LOCAL,
            level = level,
            humanColor = humanColor,
            outcome = null,
            endReason = null,
            moveCount = 0,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis,
        )
        movesById[id] = mutableListOf()
        return id
    }

    override suspend fun games(): List<GameRecord> =
        gamesById.values.sortedByDescending { it.updatedAtMillis }

    override suspend fun game(id: Long): GameRecord? = gamesById[id]

    override suspend fun moves(gameId: Long): List<MoveRecord> = movesById[gameId].orEmpty().toList()

    override suspend fun appendMove(gameId: Long, move: MoveRecord, nowMillis: Long) {
        movesById.getValue(gameId).add(move)
        gamesById[gameId] = gamesById.getValue(gameId).copy(
            moveCount = move.ply + 1,
            updatedAtMillis = nowMillis,
        )
    }

    override suspend fun finishGame(gameId: Long, outcome: String, endReason: String, nowMillis: Long) {
        gamesById[gameId] = gamesById.getValue(gameId).copy(
            outcome = outcome,
            endReason = endReason,
            updatedAtMillis = nowMillis,
        )
    }
}
