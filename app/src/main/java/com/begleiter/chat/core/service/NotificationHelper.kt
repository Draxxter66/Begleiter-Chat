package com.begleiter.chat.core.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.begleiter.chat.R
import com.begleiter.chat.feature.chat.ChatActivity
import com.begleiter.chat.core.database.entity.MessageEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    private val context: Context
) {

    companion object {
        const val CHANNEL_PROACTIVE_HIGH = "proactive_high"
        const val CHANNEL_PROACTIVE_LOW = "proactive_low"
        const val CHANNEL_CHAT = "chat_messages"
        const val NOTIFICATION_ID_PROACTIVE = 2001
        const val NOTIFICATION_ID_CHAT = 2002
    }

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            
            // High priority für proaktive Nachrichten
            val highChannel = NotificationChannel(
                CHANNEL_PROACTIVE_HIGH,
                "Proaktive Nachrichten (Wichtig)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Wichtige proaktive Nachrichten vom Begleiter"
                enableVibration(true)
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            
            // Low priority für weniger dringende proaktive Nachrichten
            val lowChannel = NotificationChannel(
                CHANNEL_PROACTIVE_LOW,
                "Proaktive Nachrichten (Normal)",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Normale proaktive Nachrichten vom Begleiter"
                enableVibration(false)
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            
            // Chat Nachrichten
            val chatChannel = NotificationChannel(
                CHANNEL_CHAT,
                "Chat-Nachrichten",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Nachrichten im Chat"
                enableVibration(true)
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
            
            manager.createNotificationChannels(listOf(highChannel, lowChannel, chatChannel))
        }
    }

    fun showProactiveNotification(message: MessageEntity) {
        val isHighPriority = shouldUseHighPriority(message)
        val channelId = if (isHighPriority) CHANNEL_PROACTIVE_HIGH else CHANNEL_PROACTIVE_LOW
        
        val contentIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, ChatActivity::class.java)
                .putExtra("conversationId", message.conversationId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_companion_notification)
            .setContentTitle("💭 ${context.getString(R.string.app_name)}")
            .setContentText(message.content.take(100))
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.content))
            .setPriority(if (isHighPriority) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setShowWhen(true)
            .setWhen(message.timestamp)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID_PROACTIVE + message.id.hashCode(), notification)
    }

    fun showChatNotification(message: MessageEntity) {
        val contentIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, ChatActivity::class.java)
                .putExtra("conversationId", message.conversationId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_CHAT)
            .setSmallIcon(R.drawable.ic_companion_notification)
            .setContentTitle("Neue Nachricht")
            .setContentText(message.content.take(100))
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.content))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setShowWhen(true)
            .setWhen(message.timestamp)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID_CHAT + message.id.hashCode(), notification)
    }

    fun cancelProactiveNotification(messageId: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(NOTIFICATION_ID_PROACTIVE + messageId.hashCode())
    }

    fun cancelAllNotifications() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancelAll()
    }

    private fun shouldUseHighPriority(message: MessageEntity): Boolean {
        // High priority für: erste proaktive Nachricht, bestimmte Keywords, lange Inaktivität
        val content = message.content.lowercase()
        return content.contains("wichtig") || content.contains("dringend") || 
               content.contains("erinnerung") || content.contains("termin")
    }
}