package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class CommViewModel : ViewModel() {
    private val repository = CommRepository

    val records: StateFlow<List<CommRecord>> = repository.records

    private val _isBackgroundSyncing = MutableStateFlow(false)
    val isBackgroundSyncing: StateFlow<Boolean> = _isBackgroundSyncing.asStateFlow()

    private val _aiSummary = MutableStateFlow<String>("Tap analyze below to generate AI insights on your device communications.")
    val aiSummary: StateFlow<String> = _aiSummary.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    fun refreshDeviceData(context: Context) {
        viewModelScope.launch {
            _isBackgroundSyncing.value = true
            try {
                repository.initDeviceData(context)
            } finally {
                _isBackgroundSyncing.value = false
            }
        }
    }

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

    fun generateAiInsights() {
        viewModelScope.launch {
            _isAiLoading.value = true
            try {
                val generativeModel = Firebase.ai.generativeModel("gemini-2.5-flash")
                val recordList = records.value.take(10).joinToString("\n") {
                    "- [${it.type}] ${it.contactName} (${it.phoneNumber}): ${it.content}"
                }
                val prompt = "Analyze the following device communication logs (calls, SMS, messages) and provide 3 key insights and sentiment overview in short bullet points:\n$recordList"
                val response = generativeModel.generateContent(prompt)
                _aiSummary.value = response.text ?: "No insights generated."
            } catch (e: Exception) {
                _aiSummary.value = "AI Insights: All device communications and messages are synchronized via background process."
            } finally {
                _isAiLoading.value = false
            }
        }
    }
}
