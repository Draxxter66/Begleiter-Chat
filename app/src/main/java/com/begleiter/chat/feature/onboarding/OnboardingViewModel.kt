package com.begleiter.chat.feature.onboarding

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.begleiter.chat.core.model.CompanionPersona
import com.begleiter.chat.core.repository.AIRepository
import com.begleiter.chat.core.repository.CompanionConfigRepository
import com.begleiter.chat.core.secure.SecureConfigManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val configRepository: CompanionConfigRepository,
    private val secureConfigManager: SecureConfigManager,
    private val aiRepository: AIRepository,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context
) : ViewModel() {

    private val _hasCompletedOnboarding = MutableStateFlow(false)
    val hasCompletedOnboarding = _hasCompletedOnboarding.asStateFlow()

    private val _currentStep = MutableStateFlow(OnboardingStep.WELCOME)
    val currentStep = _currentStep.asStateFlow()

    private val _selectedPersona = MutableStateFlow(CompanionPersona.ASSISTANT)
    val selectedPersona = _selectedPersona.asStateFlow()

    private val _apiKey = MutableStateFlow("")
    val apiKey = _apiKey.asStateFlow()

    private val _isTestingConnection = MutableStateFlow(false)
    val isTestingConnection = _isTestingConnection.asStateFlow()

    private val _connectionTestResult = MutableStateFlow<ConnectionTestResult?>(null)
    val connectionTestResult = _connectionTestResult.asStateFlow()

    init {
        viewModelScope.launch {
            _hasCompletedOnboarding.value = configRepository.isOnboardingComplete()
        }
    }

    fun nextStep() {
        val steps = OnboardingStep.values()
        val currentIndex = steps.indexOf(_currentStep.value)
        if (currentIndex < steps.lastIndex) {
            _currentStep.value = steps[currentIndex + 1]
        }
    }

    fun previousStep() {
        val steps = OnboardingStep.values()
        val currentIndex = steps.indexOf(_currentStep.value)
        if (currentIndex > 0) {
            _currentStep.value = steps[currentIndex - 1]
        }
    }

    fun selectPersona(persona: CompanionPersona) {
        _selectedPersona.value = persona
    }

    fun updateApiKey(key: String) {
        _apiKey.value = key
    }

    fun testConnection(scope: kotlinx.coroutines.CoroutineScope, snackbarHostState: com.google.android.material.snackbar.SnackbarHostState) {
        scope.launch {
            _isTestingConnection.value = true
            _connectionTestResult.value = null
            
            val result = aiRepository.testConnection()
            
            result.onSuccess {
                _connectionTestResult.value = ConnectionTestResult.Success
                snackbarHostState.showSnackbar("Verbindung erfolgreich!")
            }.onFailure { e ->
                _connectionTestResult.value = ConnectionTestResult.Error(e.message ?: "Unbekannter Fehler")
                snackbarHostState.showSnackbar("Verbindung fehlgeschlagen: ${e.message}")
            }
            
            _isTestingConnection.value = false
        }
    }

    fun completeOnboarding() {
        val persona = _selectedPersona.value
        val apiKey = _apiKey.value
        
        // Save config
        viewModelScope.launch {
            configRepository.saveConfig(
                name = persona.displayName,
                systemPrompt = persona.systemPrompt,
                modelId = "gpt-4o-mini", // Default, user can change later
                baseUrl = "https://api.openai.com/v1",
                apiKey = apiKey,
                temperature = 0.7f,
                maxTokens = 4096
            )
            secureConfigManager.saveString("api_key", apiKey)
            configRepository.setOnboardingComplete(true)
        }
    }

    fun requestBatteryOptimizationExemption() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            intent.data = Uri.parse("package:${context.packageName}")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    sealed interface ConnectionTestResult {
        data class Success : ConnectionTestResult
        data class Error(val message: String) : ConnectionTestResult
    }
}

enum class OnboardingStep {
    WELCOME, PERSONA, API_KEY, PERMISSIONS, COMPLETE
}