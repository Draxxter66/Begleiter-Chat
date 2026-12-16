package com.begleiter.chat.core.repository

import com.begleiter.chat.core.database.entity.CompanionConfigEntity
import kotlinx.coroutines.flow.Flow

interface CompanionConfigRepository {

    fun getConfig(): Flow<CompanionConfigEntity>

    fun getConfigBlocking(): CompanionConfigEntity?

    suspend fun updateConfig(config: CompanionConfigEntity)

    suspend fun saveConfig(
        name: String,
        systemPrompt: String,
        modelId: String,
        baseUrl: String,
        apiKey: String,
        temperature: Float,
        maxTokens: Int
    )

    suspend fun updateApiKey(apiKey: String)

    suspend fun updateImageGenApiKey(apiKey: String)

    suspend fun updateProactiveSettings(
        enabled: Boolean,
        intervalMinutes: Int,
        quietHoursStart: String?,
        quietHoursEnd: String?,
        maxPerDay: Int
    )

    suspend fun updateProactiveTriggers(triggers: List<com.begleiter.chat.core.model.TriggerRule>)

    suspend fun updateModelSettings(
        modelId: String,
        baseUrl: String,
        temperature: Float,
        maxTokens: Int,
        topP: Float,
        presencePenalty: Float,
        frequencyPenalty: Float
    )

    suspend fun setOnboardingComplete(complete: Boolean)

    suspend fun isOnboardingComplete(): Boolean
}