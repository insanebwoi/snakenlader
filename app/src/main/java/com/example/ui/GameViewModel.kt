package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.GameStats
import com.example.data.model.BoardConfig
import com.example.data.model.BoardTheme
import com.example.data.model.GameLog
import com.example.data.model.GameState
import com.example.data.model.LogType
import com.example.data.model.Player
import com.example.data.model.SpecialTileType
import com.example.data.repository.GameRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

class GameViewModel(private val repository: GameRepository) : ViewModel() {

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _hasSavedGame = MutableStateFlow(false)
    val hasSavedGame: StateFlow<Boolean> = _hasSavedGame.asStateFlow()

    private val _isRolling = MutableStateFlow(false)
    val isRolling: StateFlow<Boolean> = _isRolling.asStateFlow()

    val leaderboardStats: StateFlow<List<GameStats>> = repository.allStats
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private var botJob: Job? = null

    init {
        checkForSavedGame()
    }

    fun checkForSavedGame() {
        viewModelScope.launch {
            val saved = repository.getActiveGame()
            _hasSavedGame.value = saved != null
        }
    }

    fun resumeSavedGame() {
        viewModelScope.launch {
            val saved = repository.getActiveGame()
            if (saved != null) {
                _gameState.value = saved
                addLog("Resumed previously saved game!", LogType.GENERAL)
                _hasSavedGame.value = false
                triggerBotCheck()
            }
        }
    }

    fun discardSavedGame() {
        viewModelScope.launch {
            repository.deleteActiveGame()
            _hasSavedGame.value = false
        }
    }

    fun setupNewGame(
        playersSetup: List<PlayerSetupData>,
        boardSize: Int,
        theme: BoardTheme,
        enablePowerUps: Boolean
    ) {
        val boardConfig = generateBoard(boardSize, enablePowerUps)
        val initialPlayers = playersSetup.mapIndexed { index, data ->
            Player(
                id = index + 1,
                name = data.name.ifBlank { "Player ${index + 1}" },
                tokenColorHex = data.colorHex,
                emojiAvatar = data.emoji,
                isBot = data.isBot,
                position = 1
            )
        }

        _gameState.value = GameState(
            players = initialPlayers,
            currentPlayerIndex = 0,
            boardConfig = boardConfig,
            theme = theme,
            powerUpsEnabled = enablePowerUps,
            isGameOver = false,
            lastRollValue = 0,
            logs = listOf(GameLog(message = "New game started! Theme: ${theme.name}, Board size: ${boardSize}x${boardSize}", type = LogType.GENERAL))
        )

        _hasSavedGame.value = false
        triggerBotCheck()
    }

    private fun generateBoard(size: Int, enablePowerUps: Boolean): BoardConfig {
        val totalCells = size * size
        val snakes = mutableMapOf<String, Int>()
        val ladders = mutableMapOf<String, Int>()
        val specialCells = mutableMapOf<String, SpecialTileType>()

        val random = Random(System.currentTimeMillis())

        // Choose number of snakes and ladders based on board size
        val pairCount = if (size == 8) 5 else 8

        val snakePairs = mutableSetOf<Pair<Int, Int>>()
        val ladderPairs = mutableSetOf<Pair<Int, Int>>()

        // Generate Ladders
        while (ladderPairs.size < pairCount) {
            val start = random.nextInt(2, totalCells - size)
            val end = start + random.nextInt(size, size * 3)
            if (end < totalCells && start % size != end % size) {
                // Ensure no conflict with existing ladders
                if (ladderPairs.none { it.first == start || it.second == start || it.first == end || it.second == end }) {
                    ladderPairs.add(Pair(start, end))
                    ladders[start.toString()] = end
                }
            }
        }

        // Generate Snakes (make sure heads don't land on ladder starts/ends)
        while (snakePairs.size < pairCount) {
            val end = random.nextInt(2, totalCells - size)
            val start = end + random.nextInt(size, size * 3)
            if (start < totalCells && start % size != end % size) {
                val isConflict = ladderPairs.any { it.first == start || it.second == start || it.first == end || it.second == end } ||
                        snakePairs.any { it.first == start || it.second == start || it.first == end || it.second == end }
                if (!isConflict) {
                    snakePairs.add(Pair(start, end))
                    snakes[start.toString()] = end
                }
            }
        }

        // Generate Special Tiles if enabled
        if (enablePowerUps) {
            val specialCount = if (size == 8) 6 else 10
            val types = listOf(SpecialTileType.SHIELD, SpecialTileType.FREEZE, SpecialTileType.EXTRA_TURN, SpecialTileType.TRAMPOLINE)
            while (specialCells.size < specialCount) {
                val cell = random.nextInt(5, totalCells - 5)
                val cellStr = cell.toString()
                if (!snakes.containsKey(cellStr) && !ladders.containsKey(cellStr) &&
                    !snakes.containsValue(cell) && !ladders.containsValue(cell) &&
                    !specialCells.containsKey(cellStr)
                ) {
                    val randomType = types[random.nextInt(types.size)]
                    specialCells[cellStr] = randomType
                }
            }
        }

        return BoardConfig(
            size = size,
            snakes = snakes,
            ladders = ladders,
            specialCells = specialCells
        )
    }

    fun rollDiceAndPlay() {
        if (_gameState.value.isGameOver || _gameState.value.isMovingAnimated || _isRolling.value) return

        viewModelScope.launch {
            // Cancel active bot checks during human actions
            botJob?.cancel()

            val currentPlayer = _gameState.value.players[_gameState.value.currentPlayerIndex]

            // Check if player is frozen
            if (currentPlayer.isFrozen) {
                addLog("${currentPlayer.name} ${currentPlayer.emojiAvatar} is frozen and misses this turn!", LogType.SPECIAL)
                // Unfreeze player for next turn
                updatePlayer(currentPlayer.copy(isFrozen = false))
                delay(1000)
                nextTurn()
                return@launch
            }

            _isRolling.value = true
            addLog("${currentPlayer.name} ${currentPlayer.emojiAvatar} is rolling the dice...", LogType.GENERAL)

            // Simulate dice rolling animation with multiple rapid random values
            repeat(10) {
                _gameState.update { it.copy(lastRollValue = Random.nextInt(1, 7)) }
                delay(80)
            }

            val finalRoll = Random.nextInt(1, 7)
            _isRolling.value = false
            _gameState.update { it.copy(lastRollValue = finalRoll) }

            addLog("${currentPlayer.name} rolled a $finalRoll!", LogType.ROLL)
            updatePlayer(currentPlayer.copy(totalRolls = currentPlayer.totalRolls + 1))

            // Perform piece movement cell-by-cell
            movePlayerCellByCell(currentPlayer, finalRoll)
        }
    }

    private suspend fun movePlayerCellByCell(player: Player, steps: Int) {
        val totalCells = _gameState.value.boardConfig.size * _gameState.value.boardConfig.size
        val currentPos = player.position

        _gameState.update { it.copy(isMovingAnimated = true) }

        var targetPos = currentPos + steps
        if (targetPos > totalCells) {
            // Overshot the winning cell, player doesn't move (needs exact count)
            addLog("${player.name} needs exact roll to win! No move made.", LogType.GENERAL)
            delay(1000)
            _gameState.update { it.copy(isMovingAnimated = false) }
            nextTurn()
            return
        }

        // Walk cell-by-cell
        var tempPos = currentPos
        while (tempPos < targetPos) {
            tempPos++
            _gameState.update { state ->
                state.copy(
                    animationTargetCell = tempPos,
                    players = state.players.map { if (it.id == player.id) it.copy(position = tempPos) else it }
                )
            }
            delay(150) // Speed of cell-by-cell walking
        }

        // Landing cell reached, check for Snakes, Ladders, or Power-Ups
        delay(300)
        val finalPos = applyBoardRules(player.id, tempPos)

        _gameState.update { it.copy(isMovingAnimated = false) }

        // Check for Win condition
        if (finalPos == totalCells) {
            handleWinner(player.id)
            return
        }

        // Handle extra turn if the player landed on an extra turn tile
        val lastState = _gameState.value
        val hasExtraTurn = lastState.players[lastState.currentPlayerIndex].position == tempPos &&
                lastState.boardConfig.specialCells[tempPos.toString()] == SpecialTileType.EXTRA_TURN

        if (hasExtraTurn && lastState.powerUpsEnabled) {
            addLog("${player.name} gets an extra turn!", LogType.SPECIAL)
            delay(1000)
            // Trigger automatic bot turn or let player roll again without switching turn
            triggerBotCheck()
        } else {
            nextTurn()
        }
    }

    private suspend fun applyBoardRules(playerId: Int, position: Int): Int {
        val state = _gameState.value
        val player = state.players.first { it.id == playerId }
        val cellStr = position.toString()

        var currentPos = position

        // 1. Check for Powerups
        if (state.powerUpsEnabled) {
            val specialType = state.boardConfig.specialCells[cellStr]
            if (specialType != null && specialType != SpecialTileType.NONE) {
                when (specialType) {
                    SpecialTileType.SHIELD -> {
                        addLog("${player.name} landed on a SHIELD cell! Got a shield protection against snake bites 🛡️", LogType.SPECIAL)
                        updatePlayer(player.copy(shieldCount = player.shieldCount + 1))
                        delay(1000)
                    }
                    SpecialTileType.FREEZE -> {
                        addLog("${player.name} stepped on a ICE trap! Frozen for the next turn ❄️", LogType.SPECIAL)
                        updatePlayer(player.copy(isFrozen = true))
                        delay(1000)
                    }
                    SpecialTileType.TRAMPOLINE -> {
                        val bouncePos = (position + 3).coerceAtMost(state.boardConfig.size * state.boardConfig.size)
                        addLog("${player.name} hit a TRAMPOLINE! Bounced forward 3 steps 🚀", LogType.SPECIAL)
                        delay(500)
                        // Walk the bounce steps
                        var tempBounce = position
                        while (tempBounce < bouncePos) {
                            tempBounce++
                            _gameState.update { s ->
                                s.copy(players = s.players.map { if (it.id == playerId) it.copy(position = tempBounce) else it })
                            }
                            delay(150)
                        }
                        currentPos = bouncePos
                        delay(300)
                    }
                    SpecialTileType.EXTRA_TURN -> {
                        addLog("${player.name} landed on an EXTRA ROLL tile! 🎲", LogType.SPECIAL)
                        delay(500)
                    }
                    SpecialTileType.NONE -> {}
                }
            }
        }

        // 2. Check for Ladders
        val ladderEnd = state.boardConfig.ladders[currentPos.toString()]
        if (ladderEnd != null) {
            addLog("Amazing! ${player.name} climbed a ladder from $currentPos to $ladderEnd! 🪜", LogType.LADDER)
            updatePlayer(player.copy(laddersClimbed = player.laddersClimbed + 1))
            delay(500)

            // Animate climbing (teleport with slide delay for visual beauty)
            _gameState.update { s ->
                s.copy(players = s.players.map { if (it.id == playerId) it.copy(position = ladderEnd) else it })
            }
            currentPos = ladderEnd
            delay(1000)
        }

        // 3. Check for Snakes
        val snakeEnd = state.boardConfig.snakes[currentPos.toString()]
        if (snakeEnd != null) {
            // Check if player has a shield
            val currentPlayer = _gameState.value.players.first { it.id == playerId }
            if (currentPlayer.shieldCount > 0 && state.powerUpsEnabled) {
                addLog("${currentPlayer.name} used their SHIELD to block the snake bite! 🛡️🐍", LogType.SPECIAL)
                updatePlayer(currentPlayer.copy(shieldCount = currentPlayer.shieldCount - 1))
                delay(1000)
            } else {
                addLog("Oh no! ${currentPlayer.name} got bitten by a snake at $currentPos! Slid down to $snakeEnd 🐍", LogType.SNAKE)
                updatePlayer(currentPlayer.copy(snakesHit = currentPlayer.snakesHit + 1))
                delay(500)

                // Animate sliding down
                _gameState.update { s ->
                    s.copy(players = s.players.map { if (it.id == playerId) it.copy(position = snakeEnd) else it })
                }
                currentPos = snakeEnd
                delay(1000)
            }
        }

        return currentPos
    }

    private fun updatePlayer(updated: Player) {
        _gameState.update { state ->
            state.copy(
                players = state.players.map { if (it.id == updated.id) updated else it }
            )
        }
    }

    private fun handleWinner(winnerId: Int) {
        val winner = _gameState.value.players.first { it.id == winnerId }
        addLog("🎉🎉 CONGRATULATIONS! ${winner.name} ${winner.emojiAvatar} HAS WON THE GAME! 🎉🎉", LogType.WINNER)

        _gameState.update { it.copy(isGameOver = true) }

        viewModelScope.launch {
            // Delete active saved game
            repository.deleteActiveGame()
            _hasSavedGame.value = false

            // Record completed game to stats
            repository.insertGameStats(
                GameStats(
                    winnerName = winner.name,
                    winnerColor = winner.tokenColorHex,
                    totalTurns = winner.totalRolls,
                    playerCount = _gameState.value.players.size,
                    boardSize = _gameState.value.boardConfig.size,
                    totalLaddersClimbed = winner.laddersClimbed,
                    totalSnakesHit = winner.snakesHit
                )
            )
        }
    }

    private fun nextTurn() {
        val state = _gameState.value
        if (state.isGameOver) return

        val nextIndex = (state.currentPlayerIndex + 1) % state.players.size
        _gameState.update { it.copy(currentPlayerIndex = nextIndex) }

        // Save progress locally in Room Database so user never loses their progress
        viewModelScope.launch {
            repository.saveActiveGame(_gameState.value)
        }

        triggerBotCheck()
    }

    private fun triggerBotCheck() {
        botJob?.cancel()
        val state = _gameState.value
        if (state.isGameOver) return

        val currentPlayer = state.players[state.currentPlayerIndex]
        if (currentPlayer.isBot && state.autoPlayBots) {
            botJob = viewModelScope.launch {
                delay(1000) // Bot delay before roll
                rollDiceAndPlay()
            }
        }
    }

    private fun addLog(message: String, type: LogType) {
        _gameState.update { state ->
            val newLogs = state.logs.toMutableList()
            newLogs.add(0, GameLog(message = message, type = type)) // Add to top/front
            state.copy(logs = newLogs.take(50)) // Limit to last 50 logs
        }
    }

    fun restartGame() {
        botJob?.cancel()
        val current = _gameState.value
        if (current.players.isEmpty()) return

        // Reset positions
        val resetPlayers = current.players.map {
            it.copy(
                position = 1,
                shieldCount = 0,
                isFrozen = false,
                totalRolls = 0,
                snakesHit = 0,
                laddersClimbed = 0
            )
        }

        // Re-generate board with same parameters for a fresh layout
        val freshBoard = generateBoard(current.boardConfig.size, current.powerUpsEnabled)

        _gameState.value = GameState(
            players = resetPlayers,
            currentPlayerIndex = 0,
            boardConfig = freshBoard,
            theme = current.theme,
            powerUpsEnabled = current.powerUpsEnabled,
            isGameOver = false,
            lastRollValue = 0,
            logs = listOf(GameLog(message = "Match restarted! Let's play again!", type = LogType.GENERAL))
        )

        viewModelScope.launch {
            repository.deleteActiveGame()
        }
        _hasSavedGame.value = false

        triggerBotCheck()
    }

    fun exitGameToLobby() {
        botJob?.cancel()
        _gameState.value = GameState() // Empty state indicates Lobby
        checkForSavedGame()
    }

    fun clearStats() {
        viewModelScope.launch {
            repository.clearAllStats()
        }
    }

    fun setAutoPlayBots(enabled: Boolean) {
        _gameState.update { it.copy(autoPlayBots = enabled) }
        if (enabled) {
            triggerBotCheck()
        } else {
            botJob?.cancel()
        }
    }
}

data class PlayerSetupData(
    val name: String,
    val colorHex: String,
    val emoji: String,
    val isBot: Boolean = false
)

class GameViewModelFactory(private val repository: GameRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GameViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return GameViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
