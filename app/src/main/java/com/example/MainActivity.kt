package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.MainWorkplaceScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.WriterViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val viewModel: WriterViewModel = viewModel()
                var isEditingChapter by remember { mutableStateOf(false) }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val user by viewModel.currentUser.collectAsState()

                    Surface(modifier = Modifier.fillMaxSize()) {
                        when {
                            user == null -> {
                                AuthScreen(
                                    viewModel = viewModel,
                                    onAuthSuccess = {
                                        // Auto transitions to dashboard
                                    }
                                )
                            }
                            isEditingChapter -> {
                                BackHandler {
                                    viewModel.saveActiveChapterImmediately()
                                    isEditingChapter = false
                                }
                                Box(modifier = Modifier.fillMaxSize()) {
                                    EditorScreen(
                                        viewModel = viewModel,
                                        onBack = {
                                            viewModel.saveActiveChapterImmediately()
                                            isEditingChapter = false
                                        }
                                    )
                                }
                            }
                            else -> {
                                MainWorkplaceScreen(
                                    viewModel = viewModel,
                                    onNavigateToEditor = {
                                        isEditingChapter = true
                                    },
                                    onLogout = {
                                        viewModel.logout()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
