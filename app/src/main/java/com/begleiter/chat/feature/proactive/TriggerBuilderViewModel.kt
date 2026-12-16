package com.begleiter.chat.feature.proactive

import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.viewModelScope
import com.begleiter.chat.core.model.ProactiveTrigger
import com.begleiter.chat.core.model.TriggerRule
import com.begleiter.chat.core.repository.CompanionConfigRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import javax.inject.Inject

class TriggerBuilderViewModel @Inject constructor(
    private val configRepository: CompanionConfigRepository
) : androidx.lifecycle.ViewModel() {

    private val _rules = MutableStateFlow<List<TriggerRule>>(emptyList())
    val rules: StateFlow<List<TriggerRule>> = _rules.stateIn(
        viewModelScope,
        androidx.lifecycle.SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.stateIn(
        viewModelScope,
        androidx.lifecycle.SharingStarted.WhileSubscribed(5000),
        false
    )

    init {
        loadRules()
    }

    fun loadRules() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val config = configRepository.getConfigBlocking()
                val rules = config?.proactiveTriggers?.let { json ->
                    if (json.isNullOrBlank()) emptyList()
                    else Json.decodeFromString(TriggerRule.serializer(), json)
                } ?: emptyList()
                _rules.value = rules
            } catch (e: Exception) {
                _rules.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun addRule(trigger: ProactiveTrigger.TimeBased = ProactiveTrigger.TimeBased(hour = 9, minute = 0)) {
        val newRule = TriggerRule(trigger = trigger)
        val updated = _rules.value + newRule
        _rules.value = updated
        saveRules(updated)
    }

    fun toggleRule(id: String, enabled: Boolean) {
        val updated = _rules.value.map { rule ->
            if (rule.id == id) rule.copy(enabled = enabled) else rule
        }
        _rules.value = updated
        saveRules(updated)
    }

    fun updateRule(id: String, update: (TriggerRule) -> TriggerRule) {
        val updated = _rules.value.map { rule ->
            if (rule.id == id) update(rule) else rule
        }
        _rules.value = updated
        saveRules(updated)
    }

    fun deleteRule(id: String) {
        val updated = _rules.value.filter { it.id != id }
        _rules.value = updated
        saveRules(updated)
    }

    private fun saveRules(rules: List<TriggerRule>) {
        viewModelScope.launch {
            configRepository.updateProactiveTriggers(rules)
        }
    }

    // Default-Templates für neue Regeln
    fun defaultTimeRule(hour: Int, minute: Int): TriggerRule =
        TriggerRule(trigger = ProactiveTrigger.TimeBased(hour = hour, minute = minute))

    fun defaultInactivityRule(hours: Int): TriggerRule =
        TriggerRule(trigger = ProactiveTrigger.InactivityBased(hoursSinceLastMessage = hours))

    fun defaultTopicRule(tags: List<String>): TriggerRule =
        TriggerRule(trigger = ProactiveTrigger.TopicBased(tagNames = tags))

    fun defaultDeviceRule(batteryBelow: Int? = null): TriggerRule =
        TriggerRule(trigger = ProactiveTrigger.DeviceStateBased(batteryBelow = batteryBelow))

    fun defaultRandomIntervalRule(minMinutes: Int, maxMinutes: Int): TriggerRule =
        TriggerRule(trigger = ProactiveTrigger.RandomInterval(minMinutes = minMinutes, maxMinutes = maxMinutes))
}
