package com.example.data

import java.util.UUID

enum class LogType {
    SMS, CALL, TEXT, WHATSAPP, MESSENGER, SIGNAL, PHOTO, TIKTOK, INSTAGRAM, EMAIL, LOCATION, APP_USAGE
}

enum class SyncStatus {
    PENDING, SYNCED, ERROR
}

data class CommRecord(
    val id: String = UUID.randomUUID().toString(),
    val type: LogType,
    val contactName: String,
    val phoneNumber: String,
    val timestamp: Long = System.currentTimeMillis(),
    val content: String,
    val isEncrypted: Boolean = true,
    val encryptedPayload: String = "",
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val remoteServerId: String? = null,
    val mediaUrl: String? = null
)

data class EncryptedPayload(
    val recordId: String,
    val cipherText: String,
    val initializationVector: String,
    val algorithm: String = "AES/GCM/NoPadding",
    val timestamp: Long
)

data class ServerConfig(
    val serverUrl: String = "wss://commsync-gdr6.onrender.com/v1/ws",
    val pollingIntervalSeconds: Long = 5,
    val useWebSocket: Boolean = true,
    val isEncryptionEnabled: Boolean = true
)
