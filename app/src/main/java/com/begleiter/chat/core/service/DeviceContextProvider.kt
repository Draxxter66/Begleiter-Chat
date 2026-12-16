package com.begleiter.chat.core.service

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.begleiter.chat.domain.model.DeviceState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Liefert den aktuellen Gerätezustand (Batterie, Netzwerk, Screen) für die Proactive Engine.
 * Wird einmal initialisiert und hält den letzten bekannten Zustand im StateFlow.
 */
@Singleton
class DeviceContextProvider @Inject constructor(@androidx.hilt.android.qualifiers.ApplicationContext private val context: Context) {

    private val _deviceState = MutableStateFlow<DeviceState?>(null)
    val deviceState: StateFlow<DeviceState?> = _deviceState.asStateFlow()

    private var batteryReceiver: BroadcastReceiver? = null

    init {
        readCurrentState()
        registerBatteryReceiver()
    }

    private fun readCurrentState() {
        val battery = getBatteryState()
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivity.activeNetwork ?: return
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager

        _deviceState.value = DeviceState(
            batteryLevel = battery.first,
            isCharging = battery.second,
            isOnWifi = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
            isScreenOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.FROYO) {
                powerManager.isInteractive
            } else {
                powerManager.isScreenOn
            },
            currentTimeMillis = System.currentTimeMillis()
        )
    }

    private fun registerBatteryReceiver() {
        batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent?) {
                if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                    readCurrentState()
                }
            }
        }
        context.registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    fun getCurrentState(): DeviceState? = _deviceState.value

    fun refresh() {
        readCurrentState()
    }

    private fun getBatteryState(): Pair<Int, Boolean> {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return Pair(50, false)
        val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale) else 50
        val plug = batteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isCharging = plug == BatteryManager.BATTERY_PLUGGED_AC ||
            plug == BatteryManager.BATTERY_PLUGGED_USB ||
            plug == BatteryManager.BATTERY_PLUGGED_WIRELESS
        return Pair(batteryPct, isCharging)
    }

    fun shutdown() {
        batteryReceiver?.let { context.unregisterReceiver(it) }
        batteryReceiver = null
    }
}
