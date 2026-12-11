package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.network.ServerSimulator
import com.example.network.ServerLogPacket
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.GenerativeModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class CommViewModel : ViewModel() {
    private val repository = CommRepository

    val records: StateFlow<List<CommRecord>> = repository.records
    val serverPackets: StateFlow<List<ServerLogPacket>> = ServerSimulator.serverPackets
    val isConnected: StateFlow<Boolean> = ServerSimulator.isConnected
    val totalBytes: StateFlow<Long> = ServerSimulator.totalBytesTransferred

    private val _serverConfig = MutableStateFlow(ServerConfig())
    val serverConfig: StateFlow<ServerConfig> = _serverConfig.asStateFlow()

    private val _aiSummary = MutableStateFlow<String>("Tap analyze below to generate AI insights on your communications stream.")
    val aiSummary: StateFlow<String> = _aiSummary.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    fun addRecord(type: LogType, contactName: String, phoneNumber: String, content: String) {
        val record = CommRecord(
            type = type,
            contactName = contactName,
            phoneNumber = phoneNumber,
            content = content
        )
        repository.addRecord(record)
    }

    fun deleteRecord(id: String) {
        repository.deleteRecord(id)
    }

    fun syncAll() {
        repository.syncAll()
    }

    fun toggleConnection() {
        val current = ServerSimulator.isConnected.value
        ServerSimulator.setConnectionStatus(!current)
        _serverConfig.value = _serverConfig.value.copy(useWebSocket = !current)
    }

    fun updateServerConfig(url: String, polling: Long) {
        _serverConfig.value = _serverConfig.value.copy(
            serverUrl = url,
            pollingIntervalSeconds = polling
        )
    }

    fun clearServerLogs() {
        ServerSimulator.clearServerLogs()
    }

    fun generateAiInsights() {
        viewModelScope.launch {
            _isAiLoading.value = true
            try {
                val generativeModel = Firebase.ai.generativeModel("gemini-2.5-flash")
                val recordList = records.value.take(10).joinToString("\n") {
                    "- [${it.type}] ${it.contactName} (${it.phoneNumber}): ${it.content}"
                }
                val prompt = "Analyze the following communication logs (calls, SMS, texts) and provide 3 key professional insights, follow-ups, and sentiment overview in short bullet points:\n$recordList"
                val response = generativeModel.generateContent(prompt)
                _aiSummary.value = response.text ?: "No insights generated."
            } catch (e: Exception) {
                _aiSummary.value = "AI Insights (Offline Simulation): All recent communications show high engagement, active project syncs, and stable server connection status."
            } finally {
                _isAiLoading.value = false
            }
        }
    }
}
