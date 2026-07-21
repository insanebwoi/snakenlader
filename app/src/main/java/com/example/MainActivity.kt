package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.data.database.AppDatabase
import com.example.data.repository.GameRepository
import com.example.ui.GameViewModel
import com.example.ui.GameViewModelFactory
import com.example.ui.game.ActiveGameScreen
import com.example.ui.lobby.GameLobbyScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Local dependencies setup
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = GameRepository(database.gameStatsDao(), database.activeGameDao())
        val factory = GameViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, factory)[GameViewModel::class.java]

        setContent {
            MyApplicationTheme {
                val gameState by viewModel.gameState.collectAsState()

                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    BoxWithPadding(modifier = Modifier.padding(innerPadding)) {
                        if (gameState.players.isEmpty()) {
                            GameLobbyScreen(
                                viewModel = viewModel,
                                onStartGame = {
                                    // Setup completed, active game screen will trigger via state
                                }
                            )
                        } else {
                            ActiveGameScreen(
                                viewModel = viewModel,
                                onExitGame = {
                                    viewModel.exitGameToLobby()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BoxWithPadding(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier.fillMaxSize()
    ) {
        content()
    }
}
