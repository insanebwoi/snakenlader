package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameStatsDao {
    @Query("SELECT * FROM game_stats ORDER BY timestamp DESC")
    fun getAllStats(): Flow<List<GameStats>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStats(stats: GameStats)

    @Query("DELETE FROM game_stats")
    suspend fun clearAllStats()
}

@Dao
interface ActiveGameDao {
    @Query("SELECT * FROM active_game WHERE id = 1 LIMIT 1")
    suspend fun getActiveGame(): ActiveGame?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActiveGame(activeGame: ActiveGame)

    @Query("DELETE FROM active_game WHERE id = 1")
    suspend fun deleteActiveGame()
}
