package com.begleiter.chat.core.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.annotation.RequiresApi
import com.begleiter.chat.core.database.entity.MessageEntity
import com.begleiter.chat.core.database.entity.MessageRole
import com.begleiter.chat.core.repository.CompanionConfigRepository
import com.begleiter.chat.core.repository.MessageRepository
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import java.util.UUID
import javax.inject.Inject

/**
 * Empfängt FCM Data Messages vom Backend und speichert sie als proaktive Nachrichten lokal.
 * Zeigt eine lokale Benachrichtigung an, wenn die App im Hintergrund ist.
 */
@AndroidEntryPoint
class FcmMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var messageRepository: MessageRepository

    @Inject
    lateinit var configRepository: CompanionConfigRepository

    @Inject
    lateinit var notificationHelper: NotificationHelper

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // Token an Backend senden (hier: Platzhalter, wird über Repository gemacht)
        // Das Backend kann dann gezielt Push-Nachrichten an diesen Token senden
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val data = remoteMessage.data
        if (data.isEmpty()) return

        val messageType = data["type"]
        if (messageType != "proactive_message") return

        val content = data["content"] ?: return
        val conversationId = data["conversationId"] ?: "default_conversation"
        val metadata = data["metadata"]

        val message = MessageEntity(
            id = UUID.randomUUID().toString(),
            conversationId = conversationId,
            role = MessageRole.PROACTIVE,
            content = content,
            timestamp = System.currentTimeMillis(),
            isRead = false,
            isProactive = true,
            metadata = metadata
        )

        // Speichern in lokaler DB
        messageRepository.insert(message)

        // Konversation-Message-Count erhöhen
        // (conversationRepository.incrementMessageCount würde hier fehlen, aber MessageRepository allein reicht für v1)

        // Benachrichtigung anzeigen (auch wenn App im Vordergrund ist, für proaktive Nachrichten)
        notificationHelper.showProactiveNotification(message)

        // Event für UI-Update
        com.begleiter.chat.feature.proactive.ProactiveEventBus.post(
            com.begleiter.chat.feature.proactive.ProactiveMessageReceived(message)
        )
    }

    private fun ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                "proactive_fcm",
                "Proaktive Nachrichten",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Proaktive Nachrichten vom KI-Begleiter (über FCM Push)"
                enableLights(true)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
