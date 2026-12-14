package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.CrosslineViewModel
import com.example.ui.screens.CrosslineGameScreen
import com.example.ui.theme.CrosslineDartsTheme

class MainActivity : ComponentActivity() {
    private var incomingInviteUri by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        incomingInviteUri = intent?.dataString
        setContent {
            CrosslineDartsTheme {
                val gameViewModel: CrosslineViewModel = viewModel()
                val pendingUri = incomingInviteUri
                LaunchedEffect(pendingUri) {
                    if (!pendingUri.isNullOrBlank()) {
                        gameViewModel.handleIncomingPubTeamInvite(pendingUri)
                        incomingInviteUri = null
                    }
                }
                CrosslineGameScreen(viewModel = gameViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.dataString?.takeIf { it.isNotBlank() }?.let { uri ->
            incomingInviteUri = uri
        }
    }
}
