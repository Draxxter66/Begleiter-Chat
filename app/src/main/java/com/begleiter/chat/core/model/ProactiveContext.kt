package com.begleiter.chat.core.model

import com.begleiter.chat.domain.model.DeviceState
import java.time.LocalTime
import java.util.List

data class ProactiveContext(
    val timeOfDay: LocalTime,
    val lastUserMessageAt: Long?,
    val userPreferences: UserPreferences,
    val recentTopics: List<String>,
    val deviceState: DeviceState? = null
)

data class UserPreferences(
    val name: String = "Begleiter",
    val language: String = "de",
    val proactiveEnabled: Boolean = true,
    val proactiveIntervalMinutes: Int = 30,
    val quietHoursStart: String? = "22:00",
    val quietHoursEnd: String? = "07:00"
)