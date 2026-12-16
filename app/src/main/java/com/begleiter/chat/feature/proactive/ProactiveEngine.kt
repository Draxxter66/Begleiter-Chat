package com.begleiter.chat.feature.proactive

import com.begleiter.chat.core.model.ProactiveContext
import com.begleiter.chat.core.model.TriggerRule
import com.begleiter.chat.core.repository.AIRepository
import com.begleiter.chat.core.repository.CompanionConfigRepository
import com.begleiter.chat.core.repository.MessageRepository
import com.begleiter.chat.core.service.NotificationHelper
import com.begleiter.chat.core.usecase.TriggerEvaluator
import com.begleiter.chat.domain.model.DeviceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProactiveEngine @Inject constructor(
    private val aiRepository: AIRepository,
    private val messageRepository: MessageRepository,
    private val notificationHelper: NotificationHelper,
    private val configRepository: CompanionConfigRepository,
    private val triggerEvaluator: TriggerEvaluator
) : CoroutineScope {

    override val coroutineContext = SupervisorJob() + Dispatchers.IO

    suspend fun checkAndEnqueueProactiveMessage() {
        val config = configRepository.getConfigBlocking() ?: return
        if (!config.proactiveEnabled) return

        // Trigger-Evaluation mit TriggerEvaluator
        val context = buildProactiveContext(config)
        val rules = parseTriggerRules(config)
        val triggeredRules = triggerEvaluator.evaluate(rules, context, context.deviceState)

        if (triggeredRules.isEmpty()) return

        // Proaktive Nachricht generieren (erstes passende Trigger-Regel verwenden)
        val firstRule = triggeredRules.first()
        val template = firstRule.messageTemplate
        val result = if (template.isNotBlank()) {
            // Wenn Template vorhanden, direkt verwenden
            kotlinx.coroutines.result.success(template)
        } else {
            aiRepository.generateProactive(context)
        }
        result.onSuccess { content ->
            if (content.isNotBlank()) {
                val conversationId = getOrCreateActiveConversation()
                val messageId = UUID.randomUUID().toString()

                val message = com.begleiter.chat.core.database.entity.MessageEntity(
                    id = messageId,
                    conversationId = conversationId,
                    role = com.begleiter.chat.core.model.MessageRole.PROACTIVE,
                    content = content,
                    timestamp = System.currentTimeMillis(),
                    isProactive = true,
                    metadata = "{\"trigger\": \"${firstRule.trigger::class.simpleName}\"}",
                    tagIds = "[]"
                )

                messageRepository.insert(message)
                notificationHelper.showProactiveNotification(message)

                // Event für UI-Update posten
                ProactiveEventBus.post(ProactiveMessageReceived(message))

                // Cooldown der getriggerten Regel aktualisieren
                val updatedRule = firstRule.copy(lastFiredAt = System.currentTimeMillis())
                updateRuleLastFired(updatedRule)
            }
        }
    }

    private fun buildProactiveContext(config: com.begleiter.chat.core.database.entity.CompanionConfigEntity): ProactiveContext {
        return ProactiveContext(
            timeOfDay = java.time.LocalTime.now(),
            lastUserMessageAt = messageRepository.getLastUserMessageTimestamp(),
            userPreferences = config.toUserPrefs(),
            recentTopics = messageRepository.getRecentTopics(20),
            deviceState = DeviceStateProvider.getCurrentState()
        )
    }

    private fun parseTriggerRules(config: com.begleiter.chat.core.database.entity.CompanionConfigEntity): List<TriggerRule> {
        return config.proactiveTriggersJson
            .takeIf { it.isNotBlank() }
            ?.let { Json.decodeFromString(TriggerRule.serializer(), it) }
            ?: emptyList()
    }

    private suspend fun updateRuleLastFired(updatedRule: TriggerRule) {
        val currentRules = parseTriggerRules(configRepository.getConfigBlocking() ?: return)
        val updated = currentRules.map { rule ->
            if (rule.id == updatedRule.id) updatedRule else rule
        }
        configRepository.updateProactiveTriggers(updated)
    }

    private fun getOrCreateActiveConversation(): String {
        // Für v1: Default-Konversation
        return "default_conversation"
    }
}

// Event Bus für Proactive Messages
object ProactiveEventBus {
    private val subscribers = mutableListOf<(ProactiveMessageReceived) -> Unit>()

    fun subscribe(callback: (ProactiveMessageReceived) -> Unit) {
        subscribers.add(callback)
    }

    fun unsubscribe(callback: (ProactiveMessageReceived) -> Unit) {
        subscribers.remove(callback)
    }

    fun post(event: ProactiveMessageReceived) {
        subscribers.forEach { it(event) }
    }
}

data class ProactiveMessageReceived(val message: com.begleiter.chat.core.database.entity.MessageEntity)

// Device State Provider
object DeviceStateProvider {
    fun getCurrentState(): DeviceState? {
        // TODO: Battery, Network, etc. auslesen
        return null
    }
}