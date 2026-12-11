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
    var selectedType by remember { mutableStateOf(LogType.WHATSAPP) }
    var contactName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Communication / Media Log", fontWeight = FontWeight.Bold) },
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
                text = "Select Type (WhatsApp, Signal, Messenger, Photo, SMS, Call)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == LogType.WHATSAPP,
                        onClick = { selectedType = LogType.WHATSAPP },
                        label = { Text("WhatsApp") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedType == LogType.MESSENGER,
                        onClick = { selectedType = LogType.MESSENGER },
                        label = { Text("Messenger") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedType == LogType.SIGNAL,
                        onClick = { selectedType = LogType.SIGNAL },
                        label = { Text("Signal") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == LogType.PHOTO,
                        onClick = { selectedType = LogType.PHOTO },
                        label = { Text("Photo") },
                        modifier = Modifier.weight(1f)
                    )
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
                        selected = selectedType == LogType.TEXT,
                        onClick = { selectedType = LogType.TEXT },
                        label = { Text("Text") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = contactName,
                onValueChange = { contactName = it },
                label = { Text("Contact Name / Group") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it },
                label = { Text("Phone Number / Handle / Media URI") },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text(if (selectedType == LogType.PHOTO) "Photo Caption / Description" else "Message / Log Content") },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (contactName.isNotBlank() && content.isNotBlank()) {
                        onAddRecord(
                            selectedType,
                            contactName,
                            phoneNumber.ifBlank { "+1 (555) 000-0000" },
                            content
                        )
                        onBack()
                    }
                },
                enabled = contactName.isNotBlank() && content.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Encrypt & Sync to Server", fontWeight = FontWeight.Bold)
            }
        }
    }
}
