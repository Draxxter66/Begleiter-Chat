package com.begleiter.chat.core.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.startup.AppStartupHelper
import com.begleiter.chat.core.secure.SecureConfigManager
import dagger.hilt.android.AndroidEntryPoint

/**
 * BroadcastReceiver, der den CompanionForegroundService nach einem Geräteneustart
 * automatisch startet, sodass der Begleiter weiterhin proaktiv Nachrichten senden kann.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED ||
            intent?.action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            intent?.action == "android.intent.action.MY_PACKAGE_REPLACED"
        ) {
            val secureConfigManager = SecureConfigManager(context)
            val servicePaused = secureConfigManager.getBoolean("service_paused", false)

            if (!servicePaused) {
                val serviceIntent = Intent(context, CompanionForegroundService::class.java)
                // Android 8.0+ benötigt startForegroundService
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            }
        }
    }
}
