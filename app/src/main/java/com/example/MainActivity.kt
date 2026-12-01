package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.CrosslineViewModel
import com.example.ui.screens.CrosslineGameScreen
import com.example.ui.theme.CrosslineDartsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        val initialInviteUri = intent?.dataString
        setContent {
            CrosslineDartsTheme {
                val gameViewModel: CrosslineViewModel = viewModel()
                LaunchedEffect(initialInviteUri) {
                    if (!initialInviteUri.isNullOrBlank()) {
                        gameViewModel.handleIncomingPubTeamInvite(initialInviteUri)
                    }
                }
                CrosslineGameScreen(viewModel = gameViewModel)
            }
        }
    }
}
