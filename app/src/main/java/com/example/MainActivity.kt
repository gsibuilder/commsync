package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.CommViewModel
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val viewModel: CommViewModel = viewModel()
                val navController = rememberNavController()

                val records by viewModel.records.collectAsState()
                val serverPackets by viewModel.serverPackets.collectAsState()
                val isConnected by viewModel.isConnected.collectAsState()
                val totalBytes by viewModel.totalBytes.collectAsState()
                val serverConfig by viewModel.serverConfig.collectAsState()
                val aiSummary by viewModel.aiSummary.collectAsState()
                val isAiLoading by viewModel.isAiLoading.collectAsState()

                NavHost(navController = navController, startDestination = "dashboard") {
                    composable("dashboard") {
                        DashboardScreen(
                            records = records,
                            isConnected = isConnected,
                            totalBytes = totalBytes,
                            aiSummary = aiSummary,
                            isAiLoading = isAiLoading,
                            onToggleConnection = { viewModel.toggleConnection() },
                            onSyncAll = { viewModel.syncAll() },
                            onGenerateAi = { viewModel.generateAiInsights() },
                            onNavigateToList = { navController.navigate("list") },
                            onNavigateToServerStream = { navController.navigate("server_stream") },
                            onNavigateToAdd = { navController.navigate("add") }
                        )
                    }
                    composable("list") {
                        CommListScreen(
                            records = records,
                            onDeleteRecord = { id -> viewModel.deleteRecord(id) },
                            onSyncAll = { viewModel.syncAll() },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("server_stream") {
                        ServerStreamScreen(
                            packets = serverPackets,
                            isConnected = isConnected,
                            totalBytes = totalBytes,
                            onToggleConnection = { viewModel.toggleConnection() },
                            onClearLogs = { viewModel.clearServerLogs() },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("add") {
                        AddLogScreen(
                            onAddRecord = { type, name, phone, content ->
                                viewModel.addRecord(type, name, phone, content)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            serverConfig = serverConfig,
                            onUpdateConfig = { url, polling ->
                                viewModel.updateServerConfig(url, polling)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
