package com.example.data

import com.example.network.ServerSimulator
import com.example.network.NetworkSyncManager
import com.example.crypto.CryptoManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object CommRepository {
    private val initialRecords = listOf(
        CommRecord(
            type = LogType.WHATSAPP,
            contactName = "WhatsApp Dev Chat",
            phoneNumber = "+1 (555) 111-2222",
            timestamp = System.currentTimeMillis() - 100_000,
            content = "WhatsApp Chat: API gateway successfully synchronized with latest schema.",
            syncStatus = SyncStatus.SYNCED
        ),
        CommRecord(
            type = LogType.MESSENGER,
            contactName = "Messenger: David Miller",
            phoneNumber = "messenger.id/david.m",
            timestamp = System.currentTimeMillis() - 250_000,
            content = "Facebook Messenger: Sent code review notes for the new dashboard.",
            syncStatus = SyncStatus.SYNCED
        ),
        CommRecord(
            type = LogType.SIGNAL,
            contactName = "Signal Secure Channel",
            phoneNumber = "+1 (555) 333-4444",
            timestamp = System.currentTimeMillis() - 400_000,
            content = "Signal End-to-End Encrypted Message: Key exchange verified successfully.",
            syncStatus = SyncStatus.SYNCED
        ),
        CommRecord(
            type = LogType.PHOTO,
            contactName = "Gallery Capture",
            phoneNumber = "Camera Roll",
            timestamp = System.currentTimeMillis() - 600_000,
            content = "Photo Attachment: Whiteboard system architecture diagram 📸",
            mediaUrl = "photo_architecture_v2.png",
            syncStatus = SyncStatus.SYNCED
        ),
        CommRecord(
            type = LogType.CALL,
            contactName = "Sarah Jenkins",
            phoneNumber = "+1 (555) 234-5678",
            timestamp = System.currentTimeMillis() - 800_000,
            content = "Outgoing call duration: 4m 32s. Topic: Project Alpha sync.",
            syncStatus = SyncStatus.SYNCED
        ),
        CommRecord(
            type = LogType.SMS,
            contactName = "Alex Rivera",
            phoneNumber = "+1 (555) 987-6543",
            timestamp = System.currentTimeMillis() - 1_200_000,
            content = "SMS: Hey, are we still on for the 3 PM architecture review meeting?",
            syncStatus = SyncStatus.SYNCED
        ),
        CommRecord(
            type = LogType.TEXT,
            contactName = "Client Support",
            phoneNumber = "+1 (555) 456-7890",
            timestamp = System.currentTimeMillis() - 2_000_000,
            content = "Secure server connection established successfully. SSL/TLS Certificate verified.",
            syncStatus = SyncStatus.SYNCED
        )
    )

    private val _records = MutableStateFlow<List<CommRecord>>(initialRecords)
    val records: StateFlow<List<CommRecord>> = _records.asStateFlow()

    init {
        // Push initial records to server simulator & real remote Render server
        initialRecords.forEach { record ->
            ServerSimulator.pushRecordToServer(record)
            NetworkSyncManager.syncRecordToServer(record)
        }
    }

    fun addRecord(record: CommRecord) {
        val (cipherText, _) = CryptoManager.encryptData(record.content)
        val packet = ServerSimulator.pushRecordToServer(record)

        val syncedRecord = record.copy(
            isEncrypted = true,
            encryptedPayload = cipherText,
            syncStatus = SyncStatus.SYNCED,
            remoteServerId = packet.packetId
        )
        val current = _records.value.toMutableList()
        current.add(0, syncedRecord)
        _records.value = current

        // Direct HTTP network post to Render server
        NetworkSyncManager.syncRecordToServer(syncedRecord)
    }

    fun deleteRecord(id: String) {
        _records.value = _records.value.filter { it.id != id }
    }

    fun syncAll() {
        val updated = _records.value.map { record ->
            val packet = ServerSimulator.pushRecordToServer(record)
            val updatedRecord = record.copy(syncStatus = SyncStatus.SYNCED, remoteServerId = packet.packetId)
            NetworkSyncManager.syncRecordToServer(updatedRecord)
            updatedRecord
        }
        _records.value = updated
    }
}
