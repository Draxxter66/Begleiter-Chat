package com.begleiter.chat.feature.proactive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.begleiter.chat.core.model.ProactiveTrigger
import com.begleiter.chat.core.model.TriggerRule
import com.begleiter.chat.ui.theme.BegleiterTheme

@Composable
fun TriggerBuilderScreen(
    viewModel: TriggerBuilderViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Trigger-Regeln") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { /* Info-Dialog */ }) {
                        Icon(
                            imageVector = Icons.Default.InfoOutline,
                            contentDescription = "Informationen"
                        )
                    }
                }
            )
        },
        floatingActionButton = if (rules.size < 10) {
            FloatingActionButton(
                onClick = { showAddRuleDialog() },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Neue Regel"
                )
            }
        } else {
            null
        }
    ) { padding ->
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (rules.isEmpty()) {
            EmptyState(
                onAddRule = { showAddRuleDialog() },
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding)
            ) {
                items(
                    items = rules,
                    key = { it.id }
                ) { rule ->
                    RuleCard(
                        rule = rule,
                        onToggle = { enabled ->
                            viewModel.toggleRule(rule.id, enabled)
                        },
                        onEdit = {
                            showEditRuleDialog(rule)
                        },
                        onDelete = {
                            viewModel.deleteRule(rule.id)
                        }
                    )
                }
            }
        }
    }

    // Add Rule Dialog
    var addDialogOpen by remember { mutableStateOf(false) }
    if (addDialogOpen) {
        AddRuleDialog(
            onDismiss = { addDialogOpen = false },
            onConfirm = { trigger ->
                viewModel.addRule(trigger)
                addDialogOpen = false
            }
        )
    }

    // Edit Rule Dialog
    var editDialogOpen by remember { mutableStateOf(false) }
    var editingRule by rememberSaveable { mutableStateOf<TriggerRule?>(null) }
    if (editDialogOpen && editingRule != null) {
        EditRuleDialog(
            rule = editingRule!!,
            onDismiss = { editDialogOpen = false; editingRule = null },
            onConfirm = { updatedRule ->
                viewModel.updateRule(editingRule!!.id) { updatedRule }
                editDialogOpen = false
                editingRule = null
            },
            onDelete = {
                viewModel.deleteRule(editingRule!!.id)
                editDialogOpen = false
                editingRule = null
            }
        )
    }

    // Helper to show add dialog
    fun showAddRuleDialog() {
        addDialogOpen = true
    }

    // Helper to show edit dialog
    fun showEditRuleDialog(rule: TriggerRule) {
        editingRule = rule
        editDialogOpen = true
    }
}

@Composable
private fun EmptyState(
    onAddRule: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Schedule,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Noch keine Trigger-Regeln",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Füge Regeln hinzu, um proaktive Nachrichten zu steuern.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onAddRule,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Text("Erste Regel hinzufügen")
        }
    }
}

@Composable
fun RuleCard(
    rule: TriggerRule,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isEnabled = rule.enabled
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isEnabled) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    text = triggerLabel(rule.trigger),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.primary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = triggerDescription(rule.trigger),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (rule.messageTemplate.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Vorlage: ${rule.messageTemplate}",
                    style = MaterialTheme.typography.bodySmall.copy(italic = true),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                if (rule.cooldownMinutes > 0) {
                    Text(
                        text = "Cooldown: ${rule.cooldownMinutes} Min",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Bearbeiten"
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Löschen"
                    )
                }
            }
        }
    }
}

@Composable
private fun triggerLabel(trigger: ProactiveTrigger): String {
    return when (trigger) {
        is ProactiveTrigger.TimeBased ->
            "Zeit: ${trigger.hour.toString().padStart(2, '0')}:${trigger.minute.toString().padStart(2, '0')}"
        is ProactiveTrigger.InactivityBased ->
            "Inaktivität: ${trigger.hoursSinceLastMessage} Std."
        is ProactiveTrigger.TopicBased ->
            "Thema: ${trigger.tagNames.joinToString(", ")}"
        is ProactiveTrigger.DeviceStateBased ->
            "Gerätezustand"
        is ProactiveTrigger.RandomInterval ->
            "Zufall: ${trigger.minMinutes}-${trigger.maxMinutes} Min"
    }
}

@Composable
private fun triggerDescription(trigger: ProactiveTrigger): String {
    return when (trigger) {
        is ProactiveTrigger.TimeBased ->
            "Jeden Tag zur eingestellten Uhrzeit"
        is ProactiveTrigger.InactivityBased ->
            "Wenn seit der letzten Nutzer-Nachricht keine Aktivität"
        is ProactiveTrigger.TopicBased ->
            "Wenn eines der gewählten Themen in der Unterhaltung vorkommt"
        is ProactiveTrigger.DeviceStateBased ->
            "Basierend auf Batterie, Laden, WLAN oder Bildschirm"
        is ProactiveTrigger.RandomInterval ->
            "In zufälligen Intervallen zwischen Min und Max Minuten"
    }
}

@Composable
fun AddRuleDialog(
    onDismiss: () -> Unit,
    onConfirm: (ProactiveTrigger) -> Unit
) {
    val selectedTrigger by remember { mutableStateOf<ProactiveTrigger?>(null) }
    val triggerType by remember { mutableStateOf("time") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Neue Trigger-Regel") },
        text = { Text("Wähle den Auslöser für proaktive Nachrichten") },
        confirmButton = {
            TextButton(onClick = { selectedTrigger?.let { onConfirm(it) } }) {
                Text("Hinzufügen")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    ) {
        Column(modifier = Modifier.width(320.dp)) {
            OutlinedChoice(
                value = triggerType,
                onValueChange = { triggerType = it },
                label = "Zeitbasiert",
                valueName = "time",
                description = "Jeden Tag zur eingestellten Uhrzeit"
            )
            if (triggerType == "time" && selectedTrigger == null) {
                TimeBasedConfig(selectedTrigger -> Unit) // Placeholder für Time Picker
            }

            OutlinedChoice(
                value = triggerType,
                onValueChange = { triggerType = it },
                label = "Inaktivität",
                valueName = "inactivity",
                description = "Wenn keine Nutzer-Nachricht seit X Stunden"
            )
            if (triggerType == "inactivity") {
                // NumberPicker für Stunden
            }

            OutlinedChoice(
                value = triggerType,
                onValueChange = { triggerType = it },
                label = "Thema",
                valueName = "topic",
                description = "Wenn bestimmte Tags in der Unterhaltung vorkommen"
            )

            OutlinedChoice(
                value = triggerType,
                onValueChange = { triggerType = it },
                label = "Gerätezustand",
                valueName = "device",
                description = "Basierend auf Batterie, WLAN, Ladezustand"
            )

            OutlinedChoice(
                value = triggerType,
                onValueChange = { triggerType = it },
                label = "Zufallsintervall",
                valueName = "random",
                description = "In zufälligen Zeitabständen"
            )

            Spacer(modifier = Modifier.height(16.dp))

            when (triggerType) {
                "time" -> TimeConfigPicker(
                    onTriggerCreated = { trigger ->
                        selectedTrigger = trigger
                    }
                )
                "inactivity" -> InactivityConfigPicker(
                    onTriggerCreated = { trigger ->
                        selectedTrigger = trigger
                    }
                )
                "topic" -> TopicConfigPicker(
                    onTriggerCreated = { trigger ->
                        selectedTrigger = trigger
                    }
                )
                "device" -> DeviceConfigPicker(
                    onTriggerCreated = { trigger ->
                        selectedTrigger = trigger
                    }
                )
                "random" -> RandomIntervalConfigPicker(
                    onTriggerCreated = { trigger ->
                        selectedTrigger = trigger
                    }
                )
            }
        }
    }
}

@Composable
private fun EditRuleDialog(
    rule: TriggerRule,
    onDismiss: () -> Unit,
    onConfirm: (TriggerRule) -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Regel bearbeiten") },
        confirmButton = {
            TextButton(onClick = { onConfirm(rule) }) {
                Text("Speichern")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        },
        secondaryConfirmButton = {
            TextButton(onClick = onDelete) {
                Text("Löschen", style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.error))
            }
        }
    ) {
        Column(modifier = Modifier.width(320.dp)) {
            Text(
                text = triggerLabel(rule.trigger),
                style = MaterialTheme.typography.titleMedium
            )
            Switch(
                checked = rule.enabled,
                onCheckedChange = { /* handled by parent */ },
                enabled = false
            )
            Slider(
                value = rule.cooldownMinutes.toFloat(),
                onValueChange = { /* handled by parent */ },
                valueRange = 0f..1440f,
                onValueChangeFinished = { /* handled by parent */ }
            )
        }
    }
}

// Hilfskomponenten für die Add-Dialogs

@Composable
private fun OutlinedChoice(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    valueName: String,
    description: String
) {
    val isSelected = value == valueName
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onValueChange(valueName) }
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.medium
            )
            .background(
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                else MaterialTheme.colorScheme.surface
            )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun TimeConfigPicker(
    onTriggerCreated: (ProactiveTrigger) -> Unit
) {
    val hour by remember { mutableStateOf(9) }
    val minute by remember { mutableStateOf(0) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(
            text = "Uhrzeit",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.width(16.dp))
        OutlinedTextField(
            value = hour.toString(),
            onValueChange = { it.toIntOrNull()?.let { hour.value = it.coerceIn(0, 23) } },
            modifier = Modifier.width(60.dp),
            singleLine = true,
            label = { Text("Stunde") }
        )
        Text(text = ":", style = MaterialTheme.typography.bodyLarge)
        OutlinedTextField(
            value = minute.toString(),
            onValueChange = { it.toIntOrNull()?.let { minute.value = it.coerceIn(0, 59) } },
            modifier = Modifier.width(60.dp),
            singleLine = true,
            label = { Text("Minute") }
        )
    }
    Spacer(modifier = Modifier.height(16.dp))
    Button(
        onClick = {
            onTriggerCreated(ProactiveTrigger.TimeBased(hour = hour, minute = minute))
        }
    ) {
        Text("Regel erstellen")
    }
}

@Composable
private fun InactivityConfigPicker(
    onTriggerCreated: (ProactiveTrigger) -> Unit
) {
    val hours by remember { mutableStateOf(4) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Stunden seit letzter Nachricht",
            style = MaterialTheme.typography.bodyMedium
        )
        Slider(
            value = hours.toFloat(),
            onValueChange = { hours.value = it.toInt() },
            valueRange = 1f..72f,
            steps = 71
        )
        Text(text = "${hours} Stunde(n)", style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                onTriggerCreated(ProactiveTrigger.InactivityBased(hoursSinceLastMessage = hours))
            }
        ) {
            Text("Regel erstellen")
        }
    }
}

@Composable
private fun TopicConfigPicker(
    onTriggerCreated: (ProactiveTrigger) -> Unit
) {
    val tags by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Tags (komma-getrennt)",
            style = MaterialTheme.typography.bodyMedium
        )
        OutlinedTextField(
            value = tags,
            onValueChange = { tags = it },
            label = { Text("z. B. arbeit, gesundheit") }
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                val tagList = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                if (tagList.isNotEmpty()) {
                    onTriggerCreated(ProactiveTrigger.TopicBased(tagNames = tagList))
                }
            }
        ) {
            Text("Regel erstellen")
        }
    }
}

@Composable
private fun DeviceConfigPicker(
    onTriggerCreated: (ProactiveTrigger) -> Unit
) {
    val batteryBelow by remember { mutableStateOf<Int?>(null) }
    val isCharging by remember { mutableStateOf(false) }
    val isOnWifi by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Checkbox(
            checked = batteryBelow != null,
            onCheckedChange = { if (it) batteryBelow = 20 else batteryBelow = null }
        )
        if (batteryBelow != null) {
            Slider(
                value = batteryBelow!!.toFloat(),
                onValueChange = { batteryBelow = it.toInt() },
                valueRange = 0f..100f,
                steps = 100
            )
            Text(text = "Batterie unter ${batteryBelow}%")
        }
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isCharging,
                onCheckedChange = { isCharging = it }
            )
            Text(text = "Wird geladen")
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isOnWifi,
                onCheckedChange = { isOnWifi = it }
            )
            Text(text = "Mit WLAN verbunden")
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                onTriggerCreated(ProactiveTrigger.DeviceStateBased(
                    batteryBelow = batteryBelow,
                    isCharging = if (isCharging) true else null,
                    isOnWifi = if (isOnWifi) true else null
                ))
            }
        ) {
            Text("Regel erstellen")
        }
    }
}

@Composable
private fun RandomIntervalConfigPicker(
    onTriggerCreated: (ProactiveTrigger) -> Unit
) {
    val minMinutes by remember { mutableStateOf(15) }
    val maxMinutes by remember { mutableStateOf(60) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = "Minimale Minuten", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = minMinutes.toFloat(),
            onValueChange = { minMinutes.value = it.coerceAtMost(maxMinutes - 1).toInt() },
            valueRange = 1f..1439f,
            steps = 1438
        )
        Text(text = "${minMinutes} Min")

        Spacer(modifier = Modifier.height(12.dp))

        Text(text = "Maximale Minuten", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = maxMinutes.toFloat(),
            onValueChange = { maxMinutes.value = it.coerceAtLeast(minMinutes + 1).toInt() },
            valueRange = 2f..1440f,
            steps = 1438
        )
        Text(text = "${maxMinutes} Min")

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                onTriggerCreated(ProactiveTrigger.RandomInterval(
                    minMinutes = minMinutes,
                    maxMinutes = maxMinutes
                ))
            }
        ) {
            Text("Regel erstellen")
        }
    }
}
