package com.example.network

import com.example.data.CommRecord
import com.example.data.EncryptedPayload
import com.example.crypto.CryptoManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class ServerLogPacket(
    val packetId: String = UUID.randomUUID().toString(),
    val receivedAt: Long = System.currentTimeMillis(),
    val sourceDevice: String = "Android-Client-01",
    val encryptedPayload: EncryptedPayload,
    val decryptedPreview: String,
    val status: String = "ACCEPTED_200_OK"
)

object ServerSimulator {
    private val _serverPackets = MutableStateFlow<List<ServerLogPacket>>(emptyList())
    val serverPackets: StateFlow<List<ServerLogPacket>> = _serverPackets.asStateFlow()

    private val _isConnected = MutableStateFlow(true)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _totalBytesTransferred = MutableStateFlow(1048L)
    val totalBytesTransferred: StateFlow<Long> = _totalBytesTransferred.asStateFlow()

    fun setConnectionStatus(connected: Boolean) {
        _isConnected.value = connected
    }

    fun pushRecordToServer(record: CommRecord): ServerLogPacket {
        val (cipherText, iv) = CryptoManager.encryptData(
            "Type: ${record.type} | Contact: ${record.contactName} (${record.phoneNumber}) | Content: ${record.content}"
        )
        val encryptedPayload = EncryptedPayload(
            recordId = record.id,
            cipherText = cipherText,
            initializationVector = iv,
            timestamp = record.timestamp
        )
        val decryptedPreview = CryptoManager.decryptData(cipherText, iv)

        val packet = ServerLogPacket(
            encryptedPayload = encryptedPayload,
            decryptedPreview = decryptedPreview
        )

        val currentList = _serverPackets.value.toMutableList()
        currentList.add(0, packet)
        if (currentList.size > 100) {
            currentList.removeAt(currentList.size - 1)
        }
        _serverPackets.value = currentList
        _totalBytesTransferred.value += cipherText.length.toLong() + 128

        return packet
    }

    fun clearServerLogs() {
        _serverPackets.value = emptyList()
    }
}
