package com.begleiter.chat.domain.model

data class DeviceState(
    val batteryLevel: Int,           // 0-100
    val isCharging: Boolean,
    val isOnWifi: Boolean,
    val isScreenOn: Boolean,
    val currentTimeMillis: Long = System.currentTimeMillis()
)