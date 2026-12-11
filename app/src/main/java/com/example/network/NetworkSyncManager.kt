package com.example.network

import com.example.crypto.CryptoManager
import com.example.data.CommRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object NetworkSyncManager {
    private const val SERVER_SYNC_URL = "https://commsync-gdr6.onrender.com/api/sync"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val scope = CoroutineScope(Dispatchers.IO)

    fun syncRecordToServer(record: CommRecord, onResult: ((Boolean, String?) -> Unit)? = null) {
        scope.launch {
            try {
                val (cipherText, iv) = CryptoManager.encryptData(
                    "Type: ${record.type} | Contact: ${record.contactName} (${record.phoneNumber}) | Content: ${record.content}"
                )

                val payloadJson = JSONObject().apply {
                    put("recordId", record.id)
                    put("cipherText", cipherText)
                    put("initializationVector", iv)
                    put("algorithm", "AES/GCM/NoPadding")
                    put("timestamp", record.timestamp)
                }

                val packetJson = JSONObject().apply {
                    put("packetId", record.remoteServerId ?: record.id)
                    put("receivedAt", record.timestamp)
                    put("sourceDevice", "Android-Client-01")
                    put("encryptedPayload", payloadJson)
                    put("decryptedPreview", "[${record.type.name}] ${record.contactName}: ${record.content}")
                    put("status", "ACCEPTED_200_OK")
                }

                val body = packetJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                val request = Request.Builder()
                    .url(SERVER_SYNC_URL)
                    .post(body)
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        onResult?.invoke(true, null)
                    } else {
                        onResult?.invoke(false, "Server HTTP ${response.code}")
                    }
                }
            } catch (e: Exception) {
                onResult?.invoke(false, e.localizedMessage)
            }
        }
    }
}
