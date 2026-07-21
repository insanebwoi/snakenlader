package com.example.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.LocalActivity
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.BoardTheme
import com.example.data.model.GameLog
import com.example.data.model.GameState
import com.example.data.model.LogType
import com.example.data.model.Player
import com.example.ui.GameViewModel
import com.example.ui.board.SnakeLadderBoard

@Composable
fun ActiveGameScreen(
    viewModel: GameViewModel,
    onExitGame: () -> Unit
) {
    val state by viewModel.gameState.collectAsState()
    val isRolling by viewModel.isRolling.collectAsState()

    // Smooth log auto-scrolling
    val logListState = rememberLazyListState()
    LaunchedEffect(state.logs.size) {
        if (state.logs.isNotEmpty()) {
            logListState.animateScrollToItem(0)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Top Control Bar
            ActiveGameTopBar(
                players = state.players,
                currentIndex = state.currentPlayerIndex,
                onSaveAndQuit = {
                    onExitGame()
                }
            )

            // 2. Main Game Board
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                SnakeLadderBoard(
                    boardConfig = state.boardConfig,
                    players = state.players,
                    theme = state.theme,
                    powerUpsEnabled = state.powerUpsEnabled,
                    modifier = Modifier.fillMaxWidth(0.95f)
                )
            }

            // 3. Mini Scoreboard Row (Vertical compact or horizontal row)
            ScoreboardRow(players = state.players, activeIndex = state.currentPlayerIndex)

            // 4. Interactive Bottom Panel (Dice, Autoplay switch, Action button)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Dice Roller Component
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .padding(bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    InteractiveDice(
                        value = state.lastRollValue,
                        isRolling = isRolling,
                        onRoll = { viewModel.rollDiceAndPlay() },
                        enabled = !state.isGameOver && !state.isMovingAnimated && !isRolling && !state.players.getOrNull(state.currentPlayerIndex)?.isBot!!
                    )
                }

                // Log Panel
                Card(
                    modifier = Modifier
                        .weight(1.9f)
                        .height(130.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Game Logs 🎲",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Mini Bot Autoplay Controller
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Bot Auto", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Switch(
                                    checked = state.autoPlayBots,
                                    onCheckedChange = { viewModel.setAutoPlayBots(it) },
                                    modifier = Modifier
                                        .rotate(0f)
                                        .scale(0.6f)
                                        .testTag("bot_auto_play_switch")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        LazyColumn(
                            state = logListState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(state.logs) { log ->
                                LogItemRow(log = log)
                            }
                        }
                    }
                }
            }
        }
    }

    // 5. Game Over / Win Dialog
    if (state.isGameOver) {
        val winner = state.players.getOrNull(state.currentPlayerIndex)
        if (winner != null) {
            WinDialog(
                winner = winner,
                onPlayAgain = { viewModel.restartGame() },
                onExitToLobby = {
                    viewModel.exitGameToLobby()
                    onExitGame()
                }
            )
        }
    }
}

@Composable
fun ActiveGameTopBar(
    players: List<Player>,
    currentIndex: Int,
    onSaveAndQuit: () -> Unit
) {
    val activePlayer = players.getOrNull(currentIndex) ?: return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Rounded-xl primary container with casino icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Casino,
                    contentDescription = "Casino",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column {
                Text(
                    text = "Serpents & Ascents",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${activePlayer.name}'s Turn",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(android.graphics.Color.parseColor(activePlayer.tokenColorHex))
                    )
                    if (activePlayer.isBot) {
                        Icon(
                            Icons.Default.SmartToy,
                            contentDescription = "Bot",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        // Close / Save & Quit on the right
        IconButton(
            onClick = onSaveAndQuit,
            modifier = Modifier
                .size(36.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                .testTag("exit_game_button")
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Exit Match",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun ScoreboardRow(
    players: List<Player>,
    activeIndex: Int
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(players) { player ->
            val index = players.indexOf(player)
            val isActive = index == activeIndex

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isActive) Color(android.graphics.Color.parseColor(player.tokenColorHex)).copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp),
                border = borderStroke(isActive, player.tokenColorHex),
                modifier = Modifier
                    .width(96.dp)
                    .shadow(if (isActive) 4.dp else 1.dp, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(android.graphics.Color.parseColor(player.tokenColorHex))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(player.emojiAvatar, fontSize = 14.sp)
                    }

                    Text(
                        text = player.name,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "Cell: ${player.position}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(android.graphics.Color.parseColor(player.tokenColorHex))
                    )

                    // Powerup indicators
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (player.shieldCount > 0) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = "Shield",
                                tint = Color(0xFF0EA5E9),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        if (player.isFrozen) {
                            Icon(
                                Icons.Default.AcUnit,
                                contentDescription = "Frozen",
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun borderStroke(isActive: Boolean, colorHex: String) =
    if (isActive) androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF6750A4))
    else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCAC4D0).copy(alpha = 0.5f))

@Composable
fun InteractiveDice(
    value: Int,
    isRolling: Boolean,
    onRoll: () -> Unit,
    enabled: Boolean
) {
    // Rotation Animation
    val angle by animateFloatAsState(
        targetValue = if (isRolling) 360f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "dice_rotation"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .rotate(angle)
                .shadow(if (enabled) 6.dp else 1.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(if (enabled) Color.White else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .border(2.dp, if (enabled) MaterialTheme.colorScheme.primary else Color(0xFFCAC4D0), RoundedCornerShape(16.dp))
                .clickable(enabled = enabled) { onRoll() }
                .testTag("dice_button"),
            contentAlignment = Alignment.Center
        ) {
            if (isRolling) {
                Icon(
                    Icons.Default.Casino,
                    contentDescription = "Rolling",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
            } else {
                DiceFaceDrawing(value = if (value == 0) 1 else value)
            }
        }

        Text(
            text = if (isRolling) "Rolling..." else if (!enabled) "Waiting..." else "Tap to Roll!",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) MaterialTheme.colorScheme.primary else Color.Gray
        )
    }
}

@Composable
fun DiceFaceDrawing(value: Int) {
    val dotColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .size(48.dp)
            .padding(4.dp)
    ) {
        // Positions: (row, col)
        // Draw dots based on the dice face value
        when (value) {
            1 -> {
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.Center))
            }
            2 -> {
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.TopStart))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.BottomEnd))
            }
            3 -> {
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.TopStart))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.Center))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.BottomEnd))
            }
            4 -> {
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.TopStart))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.TopEnd))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.BottomStart))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.BottomEnd))
            }
            5 -> {
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.TopStart))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.TopEnd))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.Center))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.BottomStart))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.BottomEnd))
            }
            6 -> {
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.TopStart))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.TopEnd))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.CenterStart))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.CenterEnd))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.BottomStart))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor).align(Alignment.BottomEnd))
            }
        }
    }
}

@Composable
fun LogItemRow(log: GameLog) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val icon = when (log.type) {
            LogType.ROLL -> "🎲"
            LogType.SNAKE -> "🐍"
            LogType.LADDER -> "🪜"
            LogType.SPECIAL -> "⚡"
            LogType.WINNER -> "🏆"
            else -> "⚙️"
        }

        Text(text = icon, fontSize = 11.sp)
        Text(
            text = log.message,
            fontSize = 11.sp,
            fontWeight = if (log.type == LogType.WINNER) FontWeight.ExtraBold else FontWeight.Medium,
            color = when (log.type) {
                LogType.SNAKE -> Color(0xFFDC2626) // Red
                LogType.LADDER -> Color(0xFF16A34A) // Green
                LogType.SPECIAL -> Color(0xFF0284C7) // Blue
                LogType.WINNER -> Color(0xFFD97706) // Golden
                else -> Color.Unspecified
            }
        )
    }
}

@Composable
fun WinDialog(
    winner: Player,
    onPlayAgain: () -> Unit,
    onExitToLobby: () -> Unit
) {
    Dialog(onDismissRequest = {}) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "🏆 MATCH COMPLETE! 🏆",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                // Winner token representation
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(Color(android.graphics.Color.parseColor(winner.tokenColorHex)))
                        .border(3.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(winner.emojiAvatar, fontSize = 44.sp)
                }

                Text(
                    text = "${winner.name} Has Won!",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Finished in ${winner.totalRolls} rolls\nClimbed ${winner.laddersClimbed} ladders 🪜\nAvoided ${winner.snakesHit} snakes 🐍",
                    fontSize = 13.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onExitToLobby,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("exit_lobby_dialog_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Lobby")
                    }

                    Button(
                        onClick = onPlayAgain,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("play_again_dialog_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Restart")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Play Again", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
