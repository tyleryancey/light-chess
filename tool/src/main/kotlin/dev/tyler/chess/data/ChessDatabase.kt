package dev.tyler.chess.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

@Entity(tableName = "games")
internal data class GameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val opponent: String,
    val level: Int,
    @ColumnInfo(name = "human_color") val humanColor: Int,
    val outcome: String?,
    @ColumnInfo(name = "end_reason") val endReason: String?,
    @ColumnInfo(name = "move_count") val moveCount: Int,
    @ColumnInfo(name = "created_at") val createdAtMillis: Long,
    @ColumnInfo(name = "updated_at") val updatedAtMillis: Long,
)

@Entity(tableName = "moves", primaryKeys = ["game_id", "ply"])
internal data class MoveEntity(
    @ColumnInfo(name = "game_id") val gameId: Long,
    val ply: Int,
    val uci: String,
    val san: String,
)

// Blocking methods by design; RoomGameStore hops to Dispatchers.IO.
@Dao
internal interface GameDao {
    @Insert
    fun insertGame(game: GameEntity): Long

    @Query("SELECT * FROM games ORDER BY updated_at DESC")
    fun games(): List<GameEntity>

    @Query("SELECT * FROM games WHERE id = :id")
    fun game(id: Long): GameEntity?

    @Query("SELECT * FROM moves WHERE game_id = :gameId ORDER BY ply")
    fun moves(gameId: Long): List<MoveEntity>

    @Insert
    fun insertMove(move: MoveEntity)

    @Query("UPDATE games SET move_count = :moveCount, updated_at = :nowMillis WHERE id = :id")
    fun touchGame(id: Long, moveCount: Int, nowMillis: Long)

    @Query("UPDATE games SET outcome = :outcome, end_reason = :endReason, updated_at = :nowMillis WHERE id = :id")
    fun finishGame(id: Long, outcome: String, endReason: String, nowMillis: Long)
}

@Database(entities = [GameEntity::class, MoveEntity::class], version = 1, exportSchema = false)
internal abstract class ChessDatabase : RoomDatabase() {
    internal abstract fun gameDao(): GameDao
}
