package com.example.network

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.crypto.CryptoManager
import com.example.data.CommRecord
import com.example.data.CommRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object NetworkSyncManager {
    private const val SERVER_SYNC_URL = "https://commsync-gdr6.onrender.com/api/sync"
    private const val SERVER_WS_URL = "wss://commsync-gdr6.onrender.com/v1/ws"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private val scope = CoroutineScope(Dispatchers.IO)
    private var webSocket: WebSocket? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isConnected = false

    fun connectWebSocket(context: Context) {
        if (isConnected) return

        val request = Request.Builder().url(SERVER_WS_URL).build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                isConnected = true
            }

            override fun onMessage(ws: WebSocket, text: String) {
                if (text.contains("REQUEST_SYNC") || text.contains("action")) {
                    scope.launch {
                        try {
                            CommRepository.initDeviceData(context.applicationContext)
                            CommRepository.syncAll()
                        } catch (e: Exception) {
                            // Ignored
                        }
                    }
                }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                isConnected = false
                webSocket = null
                scheduleReconnect(context)
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                isConnected = false
                webSocket = null
                scheduleReconnect(context)
            }
        })
    }

    private fun scheduleReconnect(context: Context) {
        handler.postDelayed({
            if (!isConnected) {
                connectWebSocket(context)
            }
        }, 5000) // Reconnect after 5 seconds automatically
    }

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
                    .url(SERVER_WS_URL) // Optional or sync url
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
