package com.example.ui.board

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.LocalActivity
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BoardConfig
import com.example.data.model.BoardTheme
import com.example.data.model.Player
import com.example.data.model.SpecialTileType
import kotlin.math.sqrt

@Composable
fun SnakeLadderBoard(
    boardConfig: BoardConfig,
    players: List<Player>,
    theme: BoardTheme,
    powerUpsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    // Pick theme colors
    val themePalette = when (theme) {
        BoardTheme.CLASSIC -> BoardThemePalette(
            gridBgEven = Color(0xFFFFF3E0),
            gridBgOdd = Color(0xFFFFE0B2),
            gridBorder = Color(0xFFD7CCC8),
            snakeColor = Color(0xFFE53935),
            snakeGlow = Color(0xFFFF8A80),
            ladderColor = Color(0xFF8D6E63),
            ladderRungColor = Color(0xFF5D4037)
        )
        BoardTheme.JUNGLE -> BoardThemePalette(
            gridBgEven = Color(0xFFE8F5E9),
            gridBgOdd = Color(0xFFC8E6C9),
            gridBorder = Color(0xFF81C784),
            snakeColor = Color(0xFF2E7D32),
            snakeGlow = Color(0xFFA5D6A7),
            ladderColor = Color(0xFFCDDC39),
            ladderRungColor = Color(0xFFAFB42B)
        )
        BoardTheme.NEON_SCIFI -> BoardThemePalette(
            gridBgEven = Color(0xFF0F172A),
            gridBgOdd = Color(0xFF1E293B),
            gridBorder = Color(0xFF06B6D4),
            snakeColor = Color(0xFFD946EF),
            snakeGlow = Color(0xFFFF00FF),
            ladderColor = Color(0xFF06B6D4),
            ladderRungColor = Color(0xFF3B82F6)
        )
    }

    val size = boardConfig.size

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(8.dp, RoundedCornerShape(12.dp))
            .background(themePalette.gridBgEven, RoundedCornerShape(12.dp))
            .border(4.dp, themePalette.gridBorder, RoundedCornerShape(12.dp))
            .testTag("game_board")
    ) {
        val boardWidth = maxWidth
        val boardHeight = maxHeight
        val cellSize = boardWidth / size

        // 1. Draw Board Grid & Snakes & Ladders on Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellW = cellSize.toPx()
            val cellH = cellSize.toPx()

            // Draw backgrounds and grid borders
            for (cell in 1..(size * size)) {
                val coords = getCellCoords(cell, size)
                val left = coords.col * cellW
                val top = coords.row * cellH

                val isEven = (coords.row + coords.col) % 2 == 0
                val bgColor = if (isEven) themePalette.gridBgEven else themePalette.gridBgOdd

                drawRect(
                    color = bgColor,
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(cellW, cellH)
                )

                // Grid cell borders
                drawRect(
                    color = themePalette.gridBorder.copy(alpha = 0.4f),
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(cellW, cellH),
                    style = Stroke(width = 1f)
                )
            }

            // Draw Ladders
            boardConfig.ladders.forEach { (startStr, endVal) ->
                val start = startStr.toIntOrNull() ?: return@forEach
                val p1 = getCellCenterOffset(start, size, cellW, cellH)
                val p2 = getCellCenterOffset(endVal, size, cellW, cellH)

                // Draw Rails
                val dx = p2.x - p1.x
                val dy = p2.y - p1.y
                val dist = sqrt(dx * dx + dy * dy)
                if (dist > 0) {
                    val px = -dy / dist * 12f // Offset rails by 12px
                    val py = dx / dist * 12f

                    // Left Rail
                    drawLine(
                        color = themePalette.ladderColor,
                        start = Offset(p1.x + px, p1.y + py),
                        end = Offset(p2.x + px, p2.y + py),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )

                    // Right Rail
                    drawLine(
                        color = themePalette.ladderColor,
                        start = Offset(p1.x - px, p1.y - py),
                        end = Offset(p2.x - px, p2.y - py),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )

                    // Draw Rungs
                    val rungsCount = (dist / 24).toInt().coerceAtLeast(3)
                    for (i in 1..rungsCount) {
                        val t = i.toFloat() / (rungsCount + 1)
                        val rx = p1.x + t * dx
                        val ry = p1.y + t * dy

                        drawLine(
                            color = themePalette.ladderRungColor,
                            start = Offset(rx + px, ry + py),
                            end = Offset(rx - px, ry - py),
                            strokeWidth = 4f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Draw Snakes with beautiful wavy bezier curves
            boardConfig.snakes.forEach { (startStr, endVal) ->
                val start = startStr.toIntOrNull() ?: return@forEach
                val p1 = getCellCenterOffset(start, size, cellW, cellH) // Snake Head (Higher)
                val p2 = getCellCenterOffset(endVal, size, cellW, cellH) // Snake Tail (Lower)

                val dx = p2.x - p1.x
                val dy = p2.y - p1.y
                val dist = sqrt(dx * dx + dy * dy)

                if (dist > 0) {
                    // Perpendicular vector for wave curves
                    val px = -dy / dist * 25f
                    val py = dx / dist * 25f

                    // Generate a nice wavy path
                    val path = Path().apply {
                        moveTo(p1.x, p1.y)
                        // Standard s-curve using cubic bezier with perpendicular waves
                        val ctrl1 = Offset(
                            p1.x + dx * 0.25f + px,
                            p1.y + dy * 0.25f + py
                        )
                        val ctrl2 = Offset(
                            p1.x + dx * 0.75f - px,
                            p1.y + dy * 0.75f - py
                        )
                        cubicTo(ctrl1.x, ctrl1.y, ctrl2.x, ctrl2.y, p2.x, p2.y)
                    }

                    // Draw glowing outline
                    drawPath(
                        path = path,
                        color = themePalette.snakeGlow,
                        style = Stroke(width = 12f, cap = StrokeCap.Round)
                    )

                    // Draw main body
                    drawPath(
                        path = path,
                        color = themePalette.snakeColor,
                        style = Stroke(width = 8f, cap = StrokeCap.Round)
                    )

                    // Draw Snake Head (Circle at start)
                    drawCircle(
                        color = themePalette.snakeColor,
                        radius = 8f,
                        center = p1
                    )

                    // Draw eyes on head
                    val eyeOffsetL = Offset(p1.x - 3f, p1.y - 2f)
                    val eyeOffsetR = Offset(p1.x + 3f, p1.y - 2f)
                    drawCircle(color = Color.White, radius = 2f, center = eyeOffsetL)
                    drawCircle(color = Color.White, radius = 2f, center = eyeOffsetR)
                    drawCircle(color = Color.Black, radius = 1f, center = eyeOffsetL)
                    drawCircle(color = Color.Black, radius = 1f, center = eyeOffsetR)

                    // Draw a cute red snake tongue
                    drawLine(
                        color = Color.Red,
                        start = p1,
                        end = Offset(p1.x, p1.y - 8f),
                        strokeWidth = 2f
                    )
                }
            }
        }

        // 2. Render Cell Labels & Special Cell Icons
        for (cell in 1..(size * size)) {
            val coords = getCellCoords(cell, size)
            val left = cellSize * coords.col.toFloat()
            val top = cellSize * coords.row.toFloat()

            Box(
                modifier = Modifier
                    .size(cellSize)
                    .offset(x = left, y = top)
                    .padding(2.dp)
            ) {
                // Cell number label
                Text(
                    text = cell.toString(),
                    color = when (theme) {
                        BoardTheme.NEON_SCIFI -> Color.White.copy(alpha = 0.5f)
                        else -> Color.Black.copy(alpha = 0.4f)
                    },
                    fontSize = if (size == 10) 9.sp else 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.TopStart).padding(2.dp)
                )

                // If powerups are enabled, show badge
                if (powerUpsEnabled) {
                    val specialType = boardConfig.specialCells[cell.toString()]
                    if (specialType != null && specialType != SpecialTileType.NONE) {
                        Box(
                            modifier = Modifier
                                .size(if (size == 10) 20.dp else 24.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .background(
                                    when (specialType) {
                                        SpecialTileType.SHIELD -> Color(0xFF0EA5E9).copy(alpha = 0.9f)
                                        SpecialTileType.FREEZE -> Color(0xFF38BDF8).copy(alpha = 0.9f)
                                        SpecialTileType.TRAMPOLINE -> Color(0xFFF43F5E).copy(alpha = 0.9f)
                                        SpecialTileType.EXTRA_TURN -> Color(0xFFF59E0B).copy(alpha = 0.9f)
                                        else -> Color.Transparent
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (specialType) {
                                    SpecialTileType.SHIELD -> Icons.Default.Shield
                                    SpecialTileType.FREEZE -> Icons.Default.AcUnit
                                    SpecialTileType.TRAMPOLINE -> Icons.Default.LocalActivity
                                    SpecialTileType.EXTRA_TURN -> Icons.Default.Casino
                                    else -> Icons.Default.Casino
                                },
                                contentDescription = specialType.name,
                                tint = Color.White,
                                modifier = Modifier.size(if (size == 10) 12.dp else 14.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Render Player Tokens with Multi-Player Cell Distribution
        // Group players by cell position to calculate local offsets
        val playersByPosition = players.groupBy { it.position }

        playersByPosition.forEach { (position, cellPlayers) ->
            val coords = getCellCoords(position, size)
            val baseLeft = cellSize * coords.col.toFloat()
            val baseTop = cellSize * coords.row.toFloat()

            cellPlayers.forEachIndexed { index, player ->
                // Calculate non-overlapping token offsets inside the cell
                val offsetData = getMultiPlayerOffset(index, cellPlayers.size, cellSize)

                // Smoothly animate the token position
                val tokenX by animateDpAsState(targetValue = baseLeft + offsetData.offsetX)
                val tokenY by animateDpAsState(targetValue = baseTop + offsetData.offsetY)

                val tokenSize = if (size == 10) 18.dp else 24.dp

                Box(
                    modifier = Modifier
                        .size(tokenSize)
                        .offset(x = tokenX, y = tokenY)
                        .clip(CircleShape)
                        .background(Color(android.graphics.Color.parseColor(player.tokenColorHex)))
                        .border(1.5.dp, Color.White, CircleShape)
                        .shadow(4.dp, CircleShape)
                        .testTag("player_token_${player.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = player.emojiAvatar,
                        fontSize = if (size == 10) 10.sp else 13.sp
                    )
                }
            }
        }
    }
}

// Data holder for specific Board Theme parameters
data class BoardThemePalette(
    val gridBgEven: Color,
    val gridBgOdd: Color,
    val gridBorder: Color,
    val snakeColor: Color,
    val snakeGlow: Color,
    val ladderColor: Color,
    val ladderRungColor: Color
)

data class GridCoords(val row: Int, val col: Int)

// Zigzag movement coordinates calculation
fun getCellCoords(cell: Int, boardSize: Int): GridCoords {
    val r = (cell - 1) / boardSize
    val col = if (r % 2 == 0) {
        (cell - 1) % boardSize
    } else {
        (boardSize - 1) - ((cell - 1) % boardSize)
    }
    // Canvas rows go from 0 (top) to boardSize-1 (bottom)
    val canvasRow = boardSize - 1 - r
    return GridCoords(canvasRow, col)
}

fun getCellCenterOffset(cell: Int, boardSize: Int, cellW: Float, cellH: Float): Offset {
    val coords = getCellCoords(cell, boardSize)
    val cx = coords.col * cellW + cellW / 2f
    val cy = coords.row * cellH + cellH / 2f
    return Offset(cx, cy)
}

data class PlayerOffsetData(val offsetX: Dp, val offsetY: Dp)

// Perfect distribution inside cell
fun getMultiPlayerOffset(playerIndex: Int, totalInCell: Int, cellSize: Dp): PlayerOffsetData {
    if (totalInCell <= 1) {
        // Center of the cell
        return PlayerOffsetData(cellSize * 0.25f, cellSize * 0.25f)
    }

    // Distribute into quadrants depending on the index
    val padding = cellSize * 0.1f
    val offsetMin = cellSize * 0.1f
    val offsetMax = cellSize * 0.45f

    return when (totalInCell) {
        2 -> {
            if (playerIndex == 0) PlayerOffsetData(offsetMin, cellSize * 0.25f)
            else PlayerOffsetData(offsetMax, cellSize * 0.25f)
        }
        3 -> {
            when (playerIndex) {
                0 -> PlayerOffsetData(offsetMin, offsetMin)
                1 -> PlayerOffsetData(offsetMax, offsetMin)
                else -> PlayerOffsetData(cellSize * 0.25f, offsetMax)
            }
        }
        else -> { // 4 players
            when (playerIndex) {
                0 -> PlayerOffsetData(offsetMin, offsetMin)
                1 -> PlayerOffsetData(offsetMax, offsetMin)
                2 -> PlayerOffsetData(offsetMin, offsetMax)
                else -> PlayerOffsetData(offsetMax, offsetMax)
            }
        }
    }
}
