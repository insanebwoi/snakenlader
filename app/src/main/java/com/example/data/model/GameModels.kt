package com.example.data.model

import com.squareup.moshi.JsonClass

enum class BoardTheme {
    CLASSIC, JUNGLE, NEON_SCIFI
}

enum class SpecialTileType {
    NONE, SHIELD, FREEZE, EXTRA_TURN, TRAMPOLINE
}

@JsonClass(generateAdapter = true)
data class Player(
    val id: Int,
    val name: String,
    val position: Int = 1, // 1-based index (1 to boardSize * boardSize)
    val tokenColorHex: String,
    val emojiAvatar: String,
    val isBot: Boolean = false,
    val shieldCount: Int = 0,
    val isFrozen: Boolean = false,
    val totalRolls: Int = 0,
    val snakesHit: Int = 0,
    val laddersClimbed: Int = 0
)

@JsonClass(generateAdapter = true)
data class BoardConfig(
    val size: Int, // 8 or 10 (8x8 or 10x10)
    val snakes: Map<String, Int> = emptyMap(), // Key as String for Moshi map compatibility (JSON keys must be strings)
    val ladders: Map<String, Int> = emptyMap(),
    val specialCells: Map<String, SpecialTileType> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class GameLog(
    val timestamp: Long = System.currentTimeMillis(),
    val message: String,
    val type: LogType = LogType.GENERAL
)

enum class LogType {
    GENERAL, ROLL, SNAKE, LADDER, SPECIAL, WINNER
}

@JsonClass(generateAdapter = true)
data class GameState(
    val players: List<Player> = emptyList(),
    val currentPlayerIndex: Int = 0,
    val boardConfig: BoardConfig = BoardConfig(size = 10),
    val theme: BoardTheme = BoardTheme.CLASSIC,
    val logs: List<GameLog> = emptyList(),
    val isGameOver: Boolean = false,
    val lastRollValue: Int = 0,
    val powerUpsEnabled: Boolean = true,
    val isMovingAnimated: Boolean = false,
    val animationTargetCell: Int = 0,
    val autoPlayBots: Boolean = true
)
