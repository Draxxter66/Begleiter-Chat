package com.begleiter.chat.feature.settings

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.begleiter.chat.core.model.CompanionPersona
import com.begleiter.chat.core.model.TagSource
import com.begleiter.chat.core.repository.CompanionConfigRepository
import com.begleiter.chat.core.repository.MessageRepository
import com.begleiter.chat.core.repository.TagRepository
import com.begleiter.chat.core.secure.SecureConfigManager
import com.begleiter.chat.core.usecase.AutoTagMessageUseCase
import com.begleiter.chat.ui.theme.BegleiterChatTheme
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val configRepository: CompanionConfigRepository,
    private val messageRepository: MessageRepository,
    private val tagRepository: TagRepository,
    private val autoTagUseCase: AutoTagMessageUseCase,
    private val secureConfigManager: SecureConfigManager,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context
) : androidx.lifecycle.ViewModel() {

    private val _isAdvancedMode = mutableStateOf(false)
    val isAdvancedMode: androidx.compose.runtime.State<Boolean> = _isAdvancedMode

    private val _config = mutableStateOf(com.begleiter.chat.core.database.entity.CompanionConfigEntity())
    val config: androidx.compose.runtime.State<com.begleiter.chat.core.database.entity.CompanionConfigEntity> = _config

    private val _isLoading = mutableStateOf(true)
    val isLoading: androidx.compose.runtime.State<Boolean> = _isLoading

    private val _error = mutableStateOf<String?>(null)
    val error: androidx.compose.runtime.State<String?> = _error

    private val _apiKeyVisible = mutableStateOf(false)
    val apiKeyVisible: androidx.compose.runtime.State<Boolean> = _apiKeyVisible

    private val _imageGenApiKeyVisible = mutableStateOf(false)
    val imageGenApiKeyVisible: androidx.compose.runtime.State<Boolean> = _imageGenApiKeyVisible

    init {
        loadConfig()
    }

    private fun loadConfig() {
        viewModelScope.launch {
            try {
                configRepository.getConfig().first().let { config ->
                    _config.value = config
                }
                _isLoading.value = false
            } catch (e: Exception) {
                _error.value = e.message ?: "Konfiguration konnte nicht geladen werden"
                _isLoading.value = false
            }
        }
    }

    fun toggleAdvancedMode() {
        _isAdvancedMode.value = !_isAdvancedMode.value
    }

    fun updateName(name: String) {
        _config.value = _config.value.copy(name = name)
    }

    fun updateSystemPrompt(prompt: String) {
        _config.value = _config.value.copy(systemPrompt = prompt)
    }

    fun updateModelId(modelId: String) {
        _config.value = _config.value.copy(modelId = modelId)
    }

    fun updateBaseUrl(baseUrl: String) {
        _config.value = _config.value.copy(baseUrl = baseUrl)
    }

    fun updateTemperature(temp: Float) {
        _config.value = _config.value.copy(temperature = temp)
    }

    fun updateMaxTokens(tokens: Int) {
        _config.value = _config.value.copy(maxTokens = tokens)
    }

    fun updateTopP(topP: Float) {
        _config.value = _config.value.copy(topP = topP)
    }

    fun updatePresencePenalty(penalty: Float) {
        _config.value = _config.value.copy(presencePenalty = penalty)
    }

    fun updateFrequencyPenalty(penalty: Float) {
        _config.value = _config.value.copy(frequencyPenalty = penalty)
    }

    fun updateProactiveEnabled(enabled: Boolean) {
        _config.value = _config.value.copy(proactiveEnabled = enabled)
    }

    fun updateProactiveInterval(minutes: Int) {
        _config.value = _config.value.copy(proactiveIntervalMinutes = minutes)
    }

    fun updateQuietHours(start: String?, end: String?) {
        _config.value = _config.value.copy(
            proactiveQuietHoursStart = start,
            proactiveQuietHoursEnd = end
        )
    }

    fun updateMaxPerDay(max: Int) {
        _config.value = _config.value.copy(proactiveMaxPerDay = max)
    }

    fun updateImageGenProvider(provider: String) {
        _config.value = _config.value.copy(imageGenProvider = provider)
    }

    fun updateImageGenBaseUrl(url: String?) {
        _config.value = _config.value.copy(imageGenBaseUrl = url)
    }

    fun updateImageGenModel(model: String) {
        _config.value = _config.value.copy(imageGenModel = model)
    }

    fun updateAutoTagEnabled(enabled: Boolean) {
        _config.value = _config.value.copy(autoTagEnabled = enabled)
    }

    fun updateMemoryWindowMessages(count: Int) {
        _config.value = _config.value.copy(memoryWindowMessages = count)
    }

    fun updateLanguage(lang: String) {
        _config.value = _config.value.copy(language = lang)
    }

    fun toggleApiKeyVisibility() {
        _apiKeyVisible.value = !_apiKeyVisible.value
    }

    fun toggleImageGenApiKeyVisibility() {
        _imageGenApiKeyVisible.value = !_imageGenApiKeyVisible.value
    }

    fun saveConfig() {
        viewModelScope.launch {
            try {
                configRepository.updateConfig(_config.value)
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message ?: "Speichern fehlgeschlagen"
            }
        }
    }

    fun testConnection() {
        viewModelScope.launch {
            _error.value = null
            try {
                // Test-Verbindung über AIRepository würde hier gehen
                _error.value = "Verbindung getestet (Platzhalter)"
            } catch (e: Exception) {
                _error.value = "Verbindung fehlgeschlagen: ${e.message}"
            }
        }
    }

    fun clearAllMessages() {
        // Todo: Implement message clearing
    }

    fun exportData() {
        // Todo: Implement export
    }

    fun requestBatteryOptimizationExemption(activity: ComponentActivity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            intent.data = Uri.parse("package:${context.packageName}")
            activity.startActivityForResult(intent, 1001)
        }
    }

    val availablePersonas: List<CompanionPersona> = CompanionPersona.values().toList()

    val tagSources: List<TagSource> = TagSource.values().toList()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onBack: () -> Unit = {}
) {
    val isAdvancedMode by viewModel.isAdvancedMode.collectAsState()
    val config by viewModel.config.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val apiKeyVisible by viewModel.apiKeyVisible.collectAsState()
    val imageGenApiKeyVisible by viewModel.imageGenApiKeyVisible.collectAsState()

    BegleiterChatTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Einstellungen") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = androidx.compose.material.icons.filled.ArrowBack,
                                contentDescription = "Zurück"
                            )
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = { viewModel.toggleAdvancedMode() }
                        ) {
                            Text(if (isAdvancedMode) "Einfach" else "Erweitert")
                        }
                    },
                    colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors()
                )
            }
        ) { paddingValues ->
            if (isLoading) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    LinearProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Identität
                    item {
                        SettingsSection(title = "Identität") {
                            TextField(
                                value = config.name,
                                onValueChange = { viewModel.updateName(it) },
                                label = { Text("Name des Begleiters") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // System Prompt
                    item {
                        SettingsSection(title = "System-Prompt (Persönlichkeit)") {
                            TextField(
                                value = config.systemPrompt,
                                onValueChange = { viewModel.updateSystemPrompt(it) },
                                label = { Text("Anweisungen für den Begleiter") },
                                singleLine = false,
                                maxLines = 5,
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (isAdvancedMode) {
                        // Modell & API
                        item {
                            SettingsSection(title = "Modell & Endpunkt") {
                                TextField(
                                    value = config.baseUrl,
                                    onValueChange = { viewModel.updateBaseUrl(it) },
                                    label = { Text("Base URL (OpenAI-kompatibel)") },
                                    placeholder = { Text("https://api.openai.com/v1") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TextField(
                                    value = config.modelId,
                                    onValueChange = { viewModel.updateModelId(it) },
                                    label = { Text("Modell ID") },
                                    placeholder = { Text("gpt-4o-mini") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Temperatur: ${config.temperature}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    androidx.compose.material3.Slider(
                                        value = config.temperature,
                                        onValueChange = { viewModel.updateTemperature(it) },
                                        valueRange = 0.0f..2.0f,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Max Tokens: ${config.maxTokens}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    androidx.compose.material3.Slider(
                                        value = config.maxTokens.toFloat(),
                                        onValueChange = { viewModel.updateMaxTokens(it.toInt()) },
                                        valueRange = 256f..8192f,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                TextField(
                                    value = config.apiKeyEncrypted,
                                    onValueChange = { /* API Key wird über gesichertes Feld bearbeitet */ },
                                    label = { Text("API Key") },
                                    visualTransformation = if (apiKeyVisible) null else androidx.compose.foundation.text.VisualTransformation.Password,
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                        imeAction = androidx.compose.ui.text.input.ImeAction.Done
                                    ),
                                    trailingIcon = {
                                        IconButton(onClick = { viewModel.toggleApiKeyVisibility() }) {
                                            Icon(
                                                imageVector = if (apiKeyVisible) androidx.compose.material.icons.outlined.Visibility else androidx.compose.material.icons.outlined.VisibilityOff,
                                                contentDescription = "API Key sichtbar machen"
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Proaktivität
                        item {
                            SettingsSection(title = "Proaktivität") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    Switch(
                                        checked = config.proactiveEnabled,
                                        onCheckedChange = { viewModel.updateProactiveEnabled(it) }
                                    )
                                    Column {
                                        Text(text = "Proaktive Nachrichten", style = MaterialTheme.typography.bodyMedium)
                                        Text(text = "Begleiter schreibt selbst aktiv", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                TextField(
                                    value = config.proactiveIntervalMinutes.toString(),
                                    onValueChange = { viewModel.updateProactiveInterval(it.toIntOrNull() ?: 30) },
                                    label = { Text("Intervall (Minuten)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TextField(
                                        value = config.proactiveQuietHoursStart ?: "",
                                        onValueChange = { viewModel.updateQuietHours(it, config.proactiveQuietHoursEnd) },
                                        label = { Text("Ruhezeit von") },
                                        placeholder = { Text("22:00") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextField(
                                        value = config.proactiveQuietHoursEnd ?: "",
                                        onValueChange = { viewModel.updateQuietHours(config.proactiveQuietHoursStart, it) },
                                        label = { Text("bis") },
                                        placeholder = { Text("07:00") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                TextField(
                                    value = config.proactiveMaxPerDay.toString(),
                                    onValueChange = { viewModel.updateMaxPerDay(it.toIntOrNull() ?: 10) },
                                    label = { Text("Max pro Tag") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Bildgenerierung
                        item {
                            SettingsSection(title = "Bildgenerierung") {
                                TextField(
                                    value = config.imageGenProvider,
                                    onValueChange = { viewModel.updateImageGenProvider(it) },
                                    label = { Text("Provider") },
                                    placeholder = { Text("openai, stability, replicate") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TextField(
                                    value = config.imageGenBaseUrl ?: "",
                                    onValueChange = { viewModel.updateImageGenBaseUrl(it) },
                                    label = { Text("Base URL") },
                                    placeholder = { Text("https://api.openai.com/v1") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TextField(
                                    value = config.imageGenModel,
                                    onValueChange = { viewModel.updateImageGenModel(it) },
                                    label = { Text("Modell") },
                                    placeholder = { Text("dall-e-3") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TextField(
                                    value = config.imageGenApiKeyEncrypted ?: "",
                                    onValueChange = { /* gesicherter Input */ },
                                    label = { Text("API Key") },
                                    visualTransformation = if (imageGenApiKeyVisible) null else androidx.compose.foundation.text.VisualTransformation.Password,
                                    trailingIcon = {
                                        IconButton(onClick = { viewModel.toggleImageGenApiKeyVisibility() }) {
                                            Icon(
                                                imageVector = if (imageGenApiKeyVisible) androidx.compose.material.icons.outlined.Visibility else androidx.compose.material.icons.outlined.VisibilityOff,
                                                contentDescription = "API Key sichtbar machen"
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Auto-Tagging
                        item {
                            SettingsSection(title = "Auto-Tagging") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    Switch(
                                        checked = config.autoTagEnabled,
                                        onCheckedChange = { viewModel.updateAutoTagEnabled(it) }
                                    )
                                    Column {
                                        Text(text = "Automatische Tags", style = MaterialTheme.typography.bodyMedium)
                                        Text(text = "KI schlägt Tags für Nachrichten vor", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        // Memory & Context
                        item {
                            SettingsSection(title = "Memory & Kontext") {
                                TextField(
                                    value = config.memoryWindowMessages.toString(),
                                    onValueChange = { viewModel.updateMemoryWindowMessages(it.toIntOrNull() ?: 50) },
                                    label = { Text("Nachrichten im Kontext") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Sprache
                        item {
                            SettingsSection(title = "Sprache") {
                                TextField(
                                    value = config.language,
                                    onValueChange = { viewModel.updateLanguage(it) },
                                    label = { Text("Sprache (z. B. de, en)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Datenschutz & Export
                        item {
                            SettingsSection(title = "Datenschutz & Daten") {
                                Button(
                                    onClick = { viewModel.exportData() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Daten exportieren (JSON)")
                                }
                                Button(
                                    onClick = { viewModel.clearAllMessages() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(text = "Alle Nachrichten löschen", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        // Battery Optimization
                        item {
                            SettingsSection(title = "Hintergrundbetrieb") {
                                Text(text = "Damit der Begleiter 24/7 laufen kann, sollte die Akku-Optimierung deaktiviert werden.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Button(
                                    onClick = {
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Akku-Optimierung deaktivieren")
                                }
                            }
                        }
                    }

                    // Speichern Button (immer sichtbar)
                    item {
                        androidx.compose.material3.Button(
                            onClick = { viewModel.saveConfig() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Einstellungen speichern")
                        }
                    }

                    if (error != null) {
                        item {
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        content()
    }
}
