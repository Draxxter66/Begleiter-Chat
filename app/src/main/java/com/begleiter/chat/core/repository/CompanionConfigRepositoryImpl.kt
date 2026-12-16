package com.begleiter.chat.core.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.begleiter.chat.core.datastore.companionPreferencesDataStore
import com.begleiter.chat.core.database.dao.CompanionConfigDao
import com.begleiter.chat.core.database.entity.CompanionConfigEntity
import com.begleiter.chat.core.secure.SecureConfigManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CompanionConfigRepositoryImpl @Inject constructor(
    private val companionConfigDao: CompanionConfigDao,
    private val secureConfigManager: SecureConfigManager,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context
) : CompanionConfigRepository {

    private val dataStore = context.companionPreferencesDataStore
    private val KEY_PROACTIVE_ENABLED = booleanPreferencesKey("proactive_enabled")
    private val KEY_PROACTIVE_INTERVAL = intPreferencesKey("proactive_interval_minutes")
    private val KEY_QUIET_HOURS_START = stringPreferencesKey("quiet_hours_start")
    private val KEY_QUIET_HOURS_END = stringPreferencesKey("quiet_hours_end")
    private val KEY_MAX_PER_DAY = intPreferencesKey("proactive_max_per_day")
    private val KEY_ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")

    override fun getConfig(): Flow<CompanionConfigEntity> {
        return companionConfigDao.getDefault()
            .map { config ->
                if (config == null) {
                    CompanionConfigEntity()
                } else {
                    config
                }
            }
    }

    override fun getConfigBlocking(): CompanionConfigEntity? {
        return companionConfigDao.getDefault().firstOrNull()
    }

    override suspend fun updateConfig(config: CompanionConfigEntity) {
        companionConfigDao.insert(config.copy(updatedAt = System.currentTimeMillis()))
    }

    override suspend fun saveConfig(
        name: String,
        systemPrompt: String,
        modelId: String,
        baseUrl: String,
        apiKey: String,
        temperature: Float,
        maxTokens: Int
    ) {
        val config = CompanionConfigEntity(
            name = name,
            systemPrompt = systemPrompt,
            modelId = modelId,
            baseUrl = baseUrl,
            apiKeyEncrypted = apiKey,
            temperature = temperature,
            maxTokens = maxTokens
        )
        companionConfigDao.insert(config)
        secureConfigManager.saveString("api_key", apiKey)
    }

    override suspend fun updateApiKey(apiKey: String) {
        secureConfigManager.saveString("api_key", apiKey)
        companionConfigDao.getDefaultOnce()?.let { config ->
            companionConfigDao.insert(config.copy(apiKeyEncrypted = apiKey, updatedAt = System.currentTimeMillis()))
        }
    }

    override suspend fun updateImageGenApiKey(apiKey: String) {
        secureConfigManager.saveString("imagegen_api_key", apiKey)
        companionConfigDao.getDefaultOnce()?.let { config ->
            companionConfigDao.insert(config.copy(imageGenApiKeyEncrypted = apiKey, updatedAt = System.currentTimeMillis()))
        }
    }

    override suspend fun updateProactiveSettings(
        enabled: Boolean,
        intervalMinutes: Int,
        quietHoursStart: String?,
        quietHoursEnd: String?,
        maxPerDay: Int
    ) {
        dataStore.edit {
            it[KEY_PROACTIVE_ENABLED] = enabled
            it[KEY_PROACTIVE_INTERVAL] = intervalMinutes
            it[KEY_QUIET_HOURS_START] = quietHoursStart ?: ""
            it[KEY_QUIET_HOURS_END] = quietHoursEnd ?: ""
            it[KEY_MAX_PER_DAY] = maxPerDay
        }
        companionConfigDao.getDefault().firstOrNull()?.let { config ->
            companionConfigDao.insert(config.copy(
                proactiveEnabled = enabled,
                proactiveIntervalMinutes = intervalMinutes,
                proactiveQuietHoursStart = quietHoursStart,
                proactiveQuietHoursEnd = quietHoursEnd,
                proactiveMaxPerDay = maxPerDay,
                updatedAt = System.currentTimeMillis()
            ))
        }
    }

    override suspend fun updateProactiveTriggers(triggers: List<com.begleiter.chat.core.model.TriggerRule>) {
        val json = kotlinx.serialization.json.Json.encodeToString(com.begleiter.chat.core.model.TriggerRule.serializer(), triggers)
        companionConfigDao.getDefault().firstOrNull()?.let { config ->
            companionConfigDao.insert(config.copy(
                proactiveTriggers = json,
                updatedAt = System.currentTimeMillis()
            ))
        }
    }

    override suspend fun updateModelSettings(
        modelId: String,
        baseUrl: String,
        temperature: Float,
        maxTokens: Int,
        topP: Float,
        presencePenalty: Float,
        frequencyPenalty: Float
    ) {
        companionConfigDao.getDefault().firstOrNull()?.let { config ->
            companionConfigDao.insert(config.copy(
                modelId = modelId,
                baseUrl = baseUrl,
                temperature = temperature,
                maxTokens = maxTokens,
                topP = topP,
                presencePenalty = presencePenalty,
                frequencyPenalty = frequencyPenalty,
                updatedAt = System.currentTimeMillis()
            ))
        }
    }

    override suspend fun setOnboardingComplete(complete: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_COMPLETE] = complete }
    }

    override suspend fun isOnboardingComplete(): Boolean {
        return dataStore.data.map { it[KEY_ONBOARDING_COMPLETE] ?: false }.first()
    }
}