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
import androidx.compose.ui.platform.LocalContext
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
                val context = LocalContext.current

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
                    val isBackgroundSyncing by viewModel.isBackgroundSyncing.collectAsState()
                    val aiSummary by viewModel.aiSummary.collectAsState()
                    val isAiLoading by viewModel.isAiLoading.collectAsState()

                    // Automatically initialize device data on start
                    LaunchedEffect(Unit) {
                        viewModel.refreshDeviceData(context)
                    }

                    NavHost(navController = navController, startDestination = "dashboard") {
                        composable("dashboard") {
                            DashboardScreen(
                                records = records,
                                isBackgroundSyncing = isBackgroundSyncing,
                                aiSummary = aiSummary,
                                isAiLoading = isAiLoading,
                                onRefreshDeviceData = { viewModel.refreshDeviceData(context) },
                                onGenerateAi = { viewModel.generateAiInsights() },
                                onNavigateToList = { navController.navigate("list") },
                                onNavigateToAdd = { navController.navigate("add") }
                            )
                        }
                        composable("list") {
                            CommListScreen(
                                records = records,
                                onDeleteRecord = { id -> viewModel.deleteRecord(id) },
                                onSyncAll = { viewModel.refreshDeviceData(context) },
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
                text = "SpyX Install Consent & Device Monitor",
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
                        Text(text = "Device Contents & Background Process", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "SpyX operates via a local background process to display what is on your device (messages, calls, photos, and contacts) in real-time.",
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
                Text("Accept & Start Device Monitor")
            }
        }
    }
}
