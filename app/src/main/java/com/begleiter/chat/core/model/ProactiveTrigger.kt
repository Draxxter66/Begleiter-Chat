package com.begleiter.chat.core.model

import kotlinx.serialization.Serializable

@Serializable
sealed class ProactiveTrigger {
    @Serializable
    data class TimeBased(
        val hour: Int,
        val minute: Int = 0,
        val daysOfWeek: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7)
    ) : ProactiveTrigger()

    @Serializable
    data class InactivityBased(
        val hoursSinceLastMessage: Int
    ) : ProactiveTrigger()

    @Serializable
    data class TopicBased(
        val tagNames: List<String>,
        val lookbackMessages: Int = 20
    ) : ProactiveTrigger()

    @Serializable
    data class DeviceStateBased(
        val batteryBelow: Int? = null,
        val isCharging: Boolean? = null,
        val isOnWifi: Boolean? = null,
        val isScreenOn: Boolean? = null
    ) : ProactiveTrigger()

    @Serializable
    data class RandomInterval(
        val minMinutes: Int,
        val maxMinutes: Int
    ) : ProactiveTrigger()
}

data class TriggerRule(
    val id: String = java.util.UUID.randomUUID().toString(),
    val trigger: ProactiveTrigger,
    val enabled: Boolean = true,
    val messageTemplate: String? = null,
    val cooldownMinutes: Int = 60,
    val lastFiredAt: Long? = null
)
