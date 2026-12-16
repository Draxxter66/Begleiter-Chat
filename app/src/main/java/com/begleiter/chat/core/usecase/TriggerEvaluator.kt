package com.begleiter.chat.core.usecase

import com.begleiter.chat.core.model.*
import com.begleiter.chat.domain.model.DeviceState
import java.time.DayOfWeek
import java.time.LocalTime

/**
 * Bewertet, welche Trigger-Regeln im aktuellen Kontext feuern sollten.
 * Reine Kotlin-Logik ohne Android-Abhängigkeiten → einfach unit-testbar.
 */
class TriggerEvaluator {

    /**
     * Gibt alle Regeln zurück, deren Trigger im gegebenen Kontext zutrifft
     * und die nicht im Cooldown sind.
     */
    fun evaluate(
        rules: List<TriggerRule>,
        context: ProactiveContext,
        deviceState: DeviceState?,
        now: Long = System.currentTimeMillis()
    ): List<TriggerRule> {
        return rules.filter { rule ->
            if (!rule.enabled) return@filter false

            // Cooldown prüfen
            rule.lastFiredAt?.let { lastFired ->
                val minutesSinceLastFired = (now - lastFired) / (1000L * 60)
                if (minutesSinceLastFired < rule.cooldownMinutes) return@filter false
            }

            matches(rule.trigger, context, deviceState)
        }
    }

    private fun matches(
        trigger: ProactiveTrigger,
        context: ProactiveContext,
        deviceState: DeviceState?
    ): Boolean {
        return when (trigger) {
            is ProactiveTrigger.TimeBased -> {
                val now = LocalTime.now()
                now.hour == trigger.hour &&
                    now.minute == trigger.minute &&
                    trigger.daysOfWeek.contains(now.dayOfWeek.getValue())
            }

            is ProactiveTrigger.InactivityBased -> {
                context.lastUserMessageAt?.let { last ->
                    val hoursSince = (System.currentTimeMillis() - last) / (1000L * 60 * 60)
                    hoursSince >= trigger.hoursSinceLastMessage
                } ?: false
            }

            is ProactiveTrigger.TopicBased -> {
                context.recentTopics.any { trigger.tagNames.contains(it) }
            }

            is ProactiveTrigger.DeviceStateBased -> {
                deviceState?.let { ds ->
                    (trigger.batteryBelow == null || ds.batteryLevel <= trigger.batteryBelow) &&
                        (trigger.isCharging == null || ds.isCharging == trigger.isCharging) &&
                        (trigger.isOnWifi == null || ds.isOnWifi == trigger.isOnWifi) &&
                        (trigger.isScreenOn == null || ds.isScreenOn == trigger.isScreenOn)
                } ?: false
            }

            is ProactiveTrigger.RandomInterval -> {
                // Zufalls-Intervalle werden im Foreground Service gehandhabt,
                // nicht hier als sofortiger Check ausgewertet
                false
            }
        }
    }
}
