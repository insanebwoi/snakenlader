package com.example.ui.lobby

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.GameStats
import com.example.data.model.BoardTheme
import com.example.ui.GameViewModel
import com.example.ui.PlayerSetupData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GameLobbyScreen(
    viewModel: GameViewModel,
    onStartGame: () -> Unit
) {
    val hasSavedGame by viewModel.hasSavedGame.collectAsState()
    val leaderboardStats by viewModel.leaderboardStats.collectAsState()

    var showStats by remember { mutableStateOf(false) }

    // Color palettes for players
    val tokenColors = listOf(
        "#EF4444", // Red
        "#3B82F6", // Blue
        "#10B981", // Green
        "#F59E0B", // Yellow
        "#8B5CF6", // Purple
        "#EC4899", // Pink
        "#14B8A6", // Teal
        "#F97316"  // Orange
    )

    val tokenEmojis = listOf("🦊", "🐉", "🐼", "🐯", "🦖", "🐸", "🐙", "🦄", "🐵", "🦁")

    // Lobby local state
    val playersList = remember {
        mutableStateListOf(
            PlayerSetupData("Player 1", tokenColors[0], tokenEmojis[0], isBot = false),
            PlayerSetupData("Bot Bob", tokenColors[1], tokenEmojis[1], isBot = true)
        )
    }

    var boardSize by remember { mutableStateOf(10) }
    var selectedTheme by remember { mutableStateOf(BoardTheme.CLASSIC) }
    var enablePowerUps by remember { mutableStateOf(true) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (showStats) {
            StatsView(
                stats = leaderboardStats,
                onBack = { showStats = false },
                onClear = { viewModel.clearStats() }
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Banner
                item {
                    LobbyHeader(onShowStats = { showStats = true })
                }

                // Saved Game Resume Alert
                if (hasSavedGame) {
                    item {
                        SavedGameAlert(
                            onResume = {
                                viewModel.resumeSavedGame()
                                onStartGame()
                            },
                            onDiscard = { viewModel.discardSavedGame() }
                        )
                    }
                }

                // Player List Setup
                item {
                    Text(
                        text = "Players (${playersList.size}/4)",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                items(playersList.toList()) { player ->
                    val index = playersList.indexOf(player)
                    if (index != -1) {
                        PlayerSetupCard(
                            player = player,
                            colorPalette = tokenColors,
                            emojiPalette = tokenEmojis,
                            onUpdate = { updated ->
                                playersList[index] = updated
                            },
                            onDelete = {
                                if (playersList.size > 2) {
                                    playersList.removeAt(index)
                                }
                            },
                            canDelete = playersList.size > 2
                        )
                    }
                }

                // Add Player Button
                if (playersList.size < 4) {
                    item {
                        OutlinedButton(
                            onClick = {
                                val nextColor = tokenColors[playersList.size % tokenColors.size]
                                val nextEmoji = tokenEmojis[playersList.size % tokenEmojis.size]
                                val isBot = playersList.size >= 2 // Default bots for 3rd and 4th
                                val name = if (isBot) "Bot ${playersList.size + 1}" else "Player ${playersList.size + 1}"
                                playersList.add(PlayerSetupData(name, nextColor, nextEmoji, isBot))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("add_player_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Player")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add Player (Human / Bot)", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Game Options Settings
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "Game Settings",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Board Size Selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Board Size", fontWeight = FontWeight.Medium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BoardSizeChip(
                                        label = "Classic (10x10)",
                                        selected = boardSize == 10,
                                        onClick = { boardSize = 10 }
                                    )
                                    BoardSizeChip(
                                        label = "Mini (8x8)",
                                        selected = boardSize == 8,
                                        onClick = { boardSize = 8 }
                                    )
                                }
                            }

                            Divider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f))

                            // Theme Selector
                            Column {
                                Text("Board Theme", fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThemeOptionChip(
                                        theme = BoardTheme.CLASSIC,
                                        label = "Classic 🪵",
                                        selected = selectedTheme == BoardTheme.CLASSIC,
                                        onClick = { selectedTheme = BoardTheme.CLASSIC }
                                    )
                                    ThemeOptionChip(
                                        theme = BoardTheme.JUNGLE,
                                        label = "Jungle 🌿",
                                        selected = selectedTheme == BoardTheme.JUNGLE,
                                        onClick = { selectedTheme = BoardTheme.JUNGLE }
                                    )
                                    ThemeOptionChip(
                                        theme = BoardTheme.NEON_SCIFI,
                                        label = "Sci-Fi 🌌",
                                        selected = selectedTheme == BoardTheme.NEON_SCIFI,
                                        onClick = { selectedTheme = BoardTheme.NEON_SCIFI }
                                    )
                                }
                            }

                            Divider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f))

                            // Special Tiles Toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Active Power-Ups", fontWeight = FontWeight.Medium)
                                    Text(
                                        text = "Spawns Shields, Freeze traps, Trampolines, and Extra turns!",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                                Switch(
                                    checked = enablePowerUps,
                                    onCheckedChange = { enablePowerUps = it },
                                    modifier = Modifier.testTag("powerups_switch")
                                )
                            }
                        }
                    }
                }

                // Start Game Action
                item {
                    Button(
                        onClick = {
                            viewModel.setupNewGame(
                                playersSetup = playersList.toList(),
                                boardSize = boardSize,
                                theme = selectedTheme,
                                enablePowerUps = enablePowerUps
                            )
                            onStartGame()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .shadow(4.dp, RoundedCornerShape(20.dp))
                            .testTag("start_game_button"),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = "Start Match")
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Start Match", fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun LobbyHeader(onShowStats: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        Color(0xFF9A82DB),
                        MaterialTheme.colorScheme.primaryContainer
                    )
                )
            )
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            Text(
                text = "Serpents & Ascents",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp
            )
            Text(
                text = "Advanced Local Multiplayer • Geometric Balance",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp
            )
        }

        IconButton(
            onClick = onShowStats,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .background(Color.White.copy(alpha = 0.2f), CircleShape)
                .testTag("view_stats_button")
        ) {
            Icon(Icons.Default.History, contentDescription = "View History", tint = Color.White)
        }
    }
}

@Composable
fun SavedGameAlert(
    onResume: () -> Unit,
    onDiscard: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = "Info", tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Saved Match Detected!",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = "You have an ongoing game in progress. Would you like to resume it?",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDiscard,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Discard", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Resume Game", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun PlayerSetupCard(
    player: PlayerSetupData,
    colorPalette: List<String>,
    emojiPalette: List<String>,
    onUpdate: (PlayerSetupData) -> Unit,
    onDelete: () -> Unit,
    canDelete: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp)
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Name Input
                OutlinedTextField(
                    value = player.name,
                    onValueChange = { onUpdate(player.copy(name = it)) },
                    placeholder = { Text("Player Name") },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("player_name_input_${player.colorHex}"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                // Human / Bot Selector
                IconButton(
                    onClick = { onUpdate(player.copy(isBot = !player.isBot, name = if(!player.isBot) "Bot Bob" else "Player")) },
                    modifier = Modifier
                        .background(
                            if (player.isBot) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                            RoundedCornerShape(12.dp)
                        )
                        .size(44.dp)
                        .testTag("toggle_bot_button_${player.colorHex}")
                ) {
                    Icon(
                        imageVector = if (player.isBot) Icons.Default.SmartToy else Icons.Default.Person,
                        contentDescription = "Bot Toggle",
                        tint = if (player.isBot) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                if (canDelete) {
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(44.dp).testTag("delete_player_button_${player.colorHex}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RemoveCircleOutline,
                            contentDescription = "Delete Player",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Emoji Selection Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Token:", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(48.dp))
                emojiPalette.take(8).forEach { emoji ->
                    val isSelected = player.emoji == emoji
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
                            .border(2.dp, if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                            .clickable { onUpdate(player.copy(emoji = emoji)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 16.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Color Selection Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Color:", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(48.dp))
                colorPalette.forEach { colorStr ->
                    val isSelected = player.colorHex == colorStr
                    val color = Color(android.graphics.Color.parseColor(colorStr))
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(2.dp, if (isSelected) Color.White else Color.Transparent, CircleShape)
                            .clickable { onUpdate(player.copy(colorHex = colorStr)) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BoardSizeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (selected) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun ThemeOptionChip(
    theme: BoardTheme,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) {
                    when (theme) {
                        BoardTheme.CLASSIC -> Color(0xFFD7CCC8)
                        BoardTheme.JUNGLE -> Color(0xFFC8E6C9)
                        BoardTheme.NEON_SCIFI -> Color(0xFF1E293B)
                    }
                } else MaterialTheme.colorScheme.surface
            )
            .border(
                width = 1.5.dp,
                color = if (selected) {
                    when (theme) {
                        BoardTheme.CLASSIC -> Color(0xFF8D6E63)
                        BoardTheme.JUNGLE -> Color(0xFF4CAF50)
                        BoardTheme.NEON_SCIFI -> Color(0xFF06B6D4)
                    }
                } else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) {
                when (theme) {
                    BoardTheme.NEON_SCIFI -> Color(0xFF06B6D4)
                    else -> Color.Black
                }
            } else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun StatsView(
    stats: List<GameStats>,
    onBack: () -> Unit,
    onClear: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("stats_back_button")) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Match History & Leaderboard",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (stats.isNotEmpty()) {
                IconButton(onClick = onClear, modifier = Modifier.testTag("stats_clear_button")) {
                    Icon(Icons.Default.Delete, contentDescription = "Clear History", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        if (stats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("No matches played yet 🎮", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    Text("Complete a game to see stats here!", fontSize = 12.sp, color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(stats) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Colored token representation for winner
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(android.graphics.Color.parseColor(item.winnerColor)))
                            )
                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.winnerName} won!",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Turns: ${item.totalTurns} | Players: ${item.playerCount} | Board: ${item.boardSize}x${item.boardSize}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                                Text(
                                    text = "Climbs: ${item.totalLaddersClimbed} 🪜 | Bites: ${item.totalSnakesHit} 🐍",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }

                            // Date formatting
                            val dateStr = try {
                                val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
                                sdf.format(Date(item.timestamp))
                            } catch (e: Exception) {
                                ""
                            }

                            Text(
                                text = dateStr,
                                fontSize = 10.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }
        }
    }
}
