package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_stats")
data class GameStats(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val winnerName: String,
    val winnerColor: String,
    val totalTurns: Int,
    val playerCount: Int,
    val boardSize: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val totalLaddersClimbed: Int = 0,
    val totalSnakesHit: Int = 0
)

@Entity(tableName = "active_game")
data class ActiveGame(
    @PrimaryKey val id: Int = 1, // Always 1, as we only need to store at most one active game
    val gameStateJson: String,
    val timestamp: Long = System.currentTimeMillis()
)
