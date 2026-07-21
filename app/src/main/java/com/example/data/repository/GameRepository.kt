package com.example.data.repository

import com.example.data.database.ActiveGame
import com.example.data.database.ActiveGameDao
import com.example.data.database.GameStats
import com.example.data.database.GameStatsDao
import com.example.data.model.GameState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow

class GameRepository(
    private val gameStatsDao: GameStatsDao,
    private val activeGameDao: ActiveGameDao
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val gameStateAdapter = moshi.adapter(GameState::class.java)

    val allStats: Flow<List<GameStats>> = gameStatsDao.getAllStats()

    suspend fun saveActiveGame(gameState: GameState) {
        val json = gameStateAdapter.toJson(gameState)
        activeGameDao.insertActiveGame(ActiveGame(gameStateJson = json))
    }

    suspend fun getActiveGame(): GameState? {
        val activeGame = activeGameDao.getActiveGame() ?: return null
        return try {
            gameStateAdapter.fromJson(activeGame.gameStateJson)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun deleteActiveGame() {
        activeGameDao.deleteActiveGame()
    }

    suspend fun insertGameStats(stats: GameStats) {
        gameStatsDao.insertStats(stats)
    }

    suspend fun clearAllStats() {
        gameStatsDao.clearAllStats()
    }
}
