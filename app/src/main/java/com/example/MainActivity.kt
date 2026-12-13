package com.example

import android.Manifest
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

        val prefs = getSharedPreferences("spyx_prefs", Context.MODE_PRIVATE)
        val initialConsent = prefs.getBoolean("user_consent_granted", false)

        setContent {
            MyApplicationTheme {
                var hasConsented by remember { mutableStateOf(initialConsent) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { _ ->
                    prefs.edit().putBoolean("user_consent_granted", true).apply()
                    hasConsented = true
                }

                if (!hasConsented) {
                    ConsentOnboardingScreen(
                        onAcceptConsent = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.READ_SMS,
                                    Manifest.permission.RECEIVE_SMS,
                                    Manifest.permission.READ_CALL_LOG,
                                    Manifest.permission.READ_CONTACTS,
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.CAMERA,
                                    Manifest.permission.RECORD_AUDIO,
                                    Manifest.permission.READ_EXTERNAL_STORAGE
                                )
                            )
                        }
                    )
                } else {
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
}

@Composable
fun ConsentOnboardingScreen(onAcceptConsent: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "SpyX Install Consent & Full Monitoring",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Comprehensive Android Permissions", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "SpyX requests full monitoring permissions (SMS, Call Logs, Contacts, Location, Camera, Audio, and Storage) to securely capture and sync all telemetry and communication data via AES-256 encryption.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onAcceptConsent,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Accept All Permissions & Start Monitoring")
            }
        }
    }
}
