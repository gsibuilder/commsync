package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LogType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddLogScreen(
    onAddRecord: (LogType, String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var selectedType by remember { mutableStateOf(LogType.TIKTOK) }
    var contactName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Inject Target Monitoring Feed", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Select Monitoring Module",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == LogType.TIKTOK,
                        onClick = { selectedType = LogType.TIKTOK },
                        label = { Text("TikTok") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedType == LogType.INSTAGRAM,
                        onClick = { selectedType = LogType.INSTAGRAM },
                        label = { Text("Instagram") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedType == LogType.WHATSAPP,
                        onClick = { selectedType = LogType.WHATSAPP },
                        label = { Text("WhatsApp") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == LogType.LOCATION,
                        onClick = { selectedType = LogType.LOCATION },
                        label = { Text("GPS / Loc") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedType == LogType.EMAIL,
                        onClick = { selectedType = LogType.EMAIL },
                        label = { Text("Email") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedType == LogType.APP_USAGE,
                        onClick = { selectedType = LogType.APP_USAGE },
                        label = { Text("Apps") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == LogType.SMS,
                        onClick = { selectedType = LogType.SMS },
                        label = { Text("SMS") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedType == LogType.CALL,
                        onClick = { selectedType = LogType.CALL },
                        label = { Text("Call") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedType == LogType.PHOTO,
                        onClick = { selectedType = LogType.PHOTO },
                        label = { Text("Photo") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = contactName,
                onValueChange = { contactName = it },
                label = { Text("Target / Handle / Location Name") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it },
                label = { Text("Identifier / Coordinates / Email") },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Monitoring Content / Details / Activity") },
                leadingIcon = { Icon(Icons.Default.Message, contentDescription = null) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                minLines = 4
            )

            Button(
                onClick = {
                    if (contactName.isNotBlank() && content.isNotBlank()) {
                        onAddRecord(selectedType, contactName, phoneNumber.ifBlank { "Target-01" }, content)
                        onBack()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Lock, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Encrypt & Sync to Google Cloud / C2")
            }
        }
    }
}
