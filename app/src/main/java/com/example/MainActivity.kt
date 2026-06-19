package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.data.local.AppDatabase
import com.example.data.repository.ChatRepository
import com.example.ui.MainAppScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.utils.VoiceController

class MainActivity : ComponentActivity() {

    private lateinit var voiceController: VoiceController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize local persistent Room SQLite database
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = ChatRepository(database.chatDao())

        // 2. Initialize Voice recognition (STT) and voice synthesize (TTS) engines safely
        voiceController = VoiceController(applicationContext)

        // 3. Setup state manager using Simple Factory pattern
        val factory = VoxDocViewModelFactory(repository)
        val viewModel: VoxDocViewModel by viewModels { factory }

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    MainAppScreen(
                        viewModel = viewModel,
                        voiceController = voiceController
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Prevent system background leaks of audio synthesis or microphone interfaces
        voiceController.shutdown()
    }
}
