package com.begleiter.chat.core.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCallback
import android.net.NetworkRequest
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.begleiter.chat.R
import com.begleiter.chat.feature.chat.ChatActivity
import com.begleiter.chat.feature.proactive.ProactiveEngine
import com.begleiter.chat.core.repository.CompanionConfigRepository
import com.begleiter.chat.core.secure.SecureConfigManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CompanionForegroundService @Inject constructor(
    private val proactiveEngine: ProactiveEngine,
    private val configRepository: CompanionConfigRepository,
    private val secureConfigManager: SecureConfigManager
) : Service(), CoroutineScope {

    override val coroutineContext = SupervisorJob() + Dispatchers.IO

    companion object {
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "companion_service_channel"
        const val ACTION_PAUSE = "com.begleiter.chat.ACTION_PAUSE"
        const val ACTION_RESUME = "com.begleiter.chat.ACTION_RESUME"
        const val ACTION_OPEN_SETTINGS = "com.begleiter.chat.ACTION_OPEN_SETTINGS"
    }

    private var notificationManager: NotificationManager? = null
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: NetworkCallback? = null
    private var proactiveJob: kotlinx.coroutines.Job? = null
    private var isPaused = false

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        createNotificationChannel()
        registerNetworkCallback()
        startProactiveLoop()
        syncFcmTokenIfNeeded()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.action?.let { action ->
            when (action) {
                ACTION_PAUSE -> pauseService()
                ACTION_RESUME -> resumeService()
                ACTION_OPEN_SETTINGS -> openSettings()
            }
        }
        updateNotification()
        return START_STICKY
    }

    override fun onDestroy() {
        proactiveJob?.cancel()
        networkCallback?.let { connectivityManager?.unregisterNetworkCallback(it) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "KI-Begleiter Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Hält den Begleiter aktiv für proaktive Nachrichten"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
            }
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val config = configRepository.getConfigBlocking() ?: return buildDefaultNotification()

        val title = if (isPaused) "Begleiter pausiert" else "Begleiter aktiv"
        val text = if (isPaused) "Tippen zum Fortsetzen" else "Bereit für proaktive Nachrichten"

        val contentIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, ChatActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val pauseIntent = PendingIntent.getService(
            this, 1,
            Intent(this, CompanionForegroundService::class.java).setAction(ACTION_PAUSE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val resumeIntent = PendingIntent.getService(
            this, 2,
            Intent(this, CompanionForegroundService::class.java).setAction(ACTION_RESUME),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val settingsIntent = PendingIntent.getService(
            this, 3,
            Intent(this, CompanionForegroundService::class.java).setAction(ACTION_OPEN_SETTINGS),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_companion_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(contentIntent)
            .setShowWhen(false)
            .addAction(
                if (isPaused) R.drawable.ic_play_arrow else R.drawable.ic_pause,
                if (isPaused) "Fortsetzen" else "Pausieren",
                if (isPaused) resumeIntent else pauseIntent
            )
            .addAction(R.drawable.ic_settings, "Einstellungen", settingsIntent)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .build()
    }

    private fun buildDefaultNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_companion_notification)
            .setContentTitle("Begleiter")
            .setContentText("Dienst läuft")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun updateNotification() {
        notificationManager?.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun pauseService() {
        isPaused = true
        proactiveJob?.cancel()
        updateNotification()
        secureConfigManager.saveBoolean("service_paused", true)
    }

    private fun resumeService() {
        isPaused = false
        startProactiveLoop()
        updateNotification()
        secureConfigManager.saveBoolean("service_paused", false)
    }

    private fun openSettings() {
        // Wird über PendingIntent in der App gehandhabt
    }

    private fun startProactiveLoop() {
        proactiveJob?.cancel()
        proactiveJob = launch {
            while (isActive) {
                if (!isPaused) {
                    val config = configRepository.getConfigBlocking()
                    config?.let { cfg ->
                        if (cfg.proactiveEnabled && !isInQuietHours(cfg)) {
                            try {
                                proactiveEngine.checkAndEnqueueProactiveMessage()
                            } catch (e: Exception) {
                                // Log error, continue loop
                            }
                        }
                    }
                }
                val intervalMinutes = configRepository.getConfigBlocking()?.proactiveIntervalMinutes ?: 30
                delay(intervalMinutes.minutes)
            }
        }
    }

    private fun isInQuietHours(config: com.begleiter.chat.core.database.entity.CompanionConfigEntity): Boolean {
        val quietStart = config.proactiveQuietHoursStart ?: "22:00"
        val quietEnd = config.proactiveQuietHoursEnd ?: "07:00"
        val now = java.time.LocalTime.now()
        val start = java.time.LocalTime.parse(quietStart)
        val end = java.time.LocalTime.parse(quietEnd)
        
        if (start == end) return false
        if (start < end) {
            return now >= start && now < end
        } else {
            // Über Mitternacht
            return now >= start || now < end
        }
    }

    private fun registerNetworkCallback() {
        val request = NetworkRequest.Builder()
            .addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        networkCallback = object : NetworkCallback() {
            override fun onAvailable(network: Network) {
                // Wieder online - proaktiven Check triggern
                if (!isPaused) {
                    launch { proactiveEngine.checkAndEnqueueProactiveMessage() }
                }
                syncFcmTokenIfNeeded()
            }

            override fun onLost(network: Network) {
                // Offline - Queue wird später verarbeitet
            }
        }

        connectivityManager?.registerNetworkCallback(request, networkCallback!!)
    }

    private fun syncFcmTokenIfNeeded() {
        // FCM Token Sync wird über Repository gemacht
        // Hier nur Platzhalter
    }
}