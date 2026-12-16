package com.begleiter.chat.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.begleiter.chat.core.model.UserPreferences
import kotlinx.serialization.Serializable

@Entity(tableName = "companion_configs")
@Serializable
data class CompanionConfigEntity(
    @PrimaryKey val id: String = "default",
    val name: String = "Begleiter",
    val systemPrompt: String = "Du bist ein hilfreicher, freundlicher KI-Begleiter. Du sprichst Deutsch und bist 24/7 für den Nutzer da.",
    val modelId: String = "gpt-4o-mini",
    val baseUrl: String = "https://api.openai.com/v1",
    val apiKeyEncrypted: String = "",
    val temperature: Float = 0.7f,
    val maxTokens: Int = 4096,
    val topP: Float = 1.0f,
    val presencePenalty: Float = 0.0f,
    val frequencyPenalty: Float = 0.0f,
    // Proaktivität
    val proactiveEnabled: Boolean = true,
    val proactiveIntervalMinutes: Int = 30,
    val proactiveTriggers: String = "[]", // JSON array of TriggerConfig
    val proactiveQuietHoursStart: String? = "22:00",
    val proactiveQuietHoursEnd: String? = "07:00",
    val proactiveMaxPerDay: Int = 10,
    // Bildgenerierung
    val imageGenProvider: String = "openai",
    val imageGenBaseUrl: String? = null,
    val imageGenApiKeyEncrypted: String? = null,
    val imageGenModel: String = "dall-e-3",
    // Memory & Context
    val memoryWindowMessages: Int = 50,
    val memoryWindowTokens: Int = 8000,
    val autoTagEnabled: Boolean = true,
    val language: String = "de",
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toUserPrefs(): UserPreferences = UserPreferences(
        name = name,
        language = language,
        proactiveEnabled = proactiveEnabled,
        proactiveIntervalMinutes = proactiveIntervalMinutes,
        quietHoursStart = proactiveQuietHoursStart,
        quietHoursEnd = proactiveQuietHoursEnd
    )

    val proactiveTriggersJson: String get() = proactiveTriggers
}