package com.example.background

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.CommRecord
import com.example.data.CommRepository
import com.example.data.LogType

/**
 * Service to capture incoming notification events from client applications
 * (Google Messages, Calls, WhatsApp, Messenger, Signal) and automatically
 * encrypt and sync them to the remote server.
 */
class CommNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return

        val packageName = sbn.packageName ?: return
        val extras = sbn.notification
            ?.extras ?: return

        val title: String = extras.getCharSequence("android.title")?.toString() ?: "Unknown Contact"
        val text = extras.getCharSequence("android.text")?.toString() ?: return

        val logType = when {
            packageName.contains("whatsapp") -> LogType.WHATSAPP
            packageName.contains("facebook.orca") || packageName.contains("messenger") -> LogType.MESSENGER
            packageName.contains("securesms") || packageName.contains("signal") -> LogType.SIGNAL
            packageName.contains("dialer") || packageName.contains("telecom") || packageName.contains("phone") -> LogType.CALL
            packageName.contains("messaging") || packageName.contains("mms") || packageName.contains("sms") -> LogType.SMS
            else -> null
        }

        if (logType != null && text.isNotBlank()) {
            val record = CommRecord(
                type = logType,
                contactName = title,
                phoneNumber = packageName,
                timestamp = sbn.postTime,
                content = text
            )
            CommRepository.addRecord(record)
        }
    }
}
