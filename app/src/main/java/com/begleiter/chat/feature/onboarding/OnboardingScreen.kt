package com.begleiter.chat.feature.onboarding

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.requestPermissions
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.visualTransformation
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ColumnDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ProgressIndicator
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.begleiter.chat.core.model.CompanionPersona
import com.begleiter.chat.core.repository.CompanionConfigRepository
import com.begleiter.chat.core.secure.SecureConfigManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = viewModel(),
    onComplete: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    
    // Permission state
    val notificationPermissionState = remember { mutableStateOf(false) }
    val batteryOptimizationState = remember { mutableStateOf(false) }
    val exactAlarmPermissionState = remember { mutableStateOf(false) }
    
    // API Key visibility
    val apiKeyVisible by remember { mutableStateOf(false) }
    
    // Request permissions
    val requestNotificationPermission = rememberLauncher(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationPermissionState.value = granted
    }
    
    val requestExactAlarmPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        rememberLauncher(ActivityResultContracts.RequestPermission()) { granted ->
            exactAlarmPermissionState.value = granted
        }
    } else null
    
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Progress indicator
            OnboardingProgressIndicator(currentStep = viewModel.currentStep)
            
            when (viewModel.currentStep) {
                OnboardingStep.WELCOME -> WelcomeStep(onNext = { viewModel.nextStep() })
                OnboardingStep.PERSONA -> PersonaSelectionStep(
                    selectedPersona = viewModel.selectedPersona,
                    onPersonaSelected = { viewModel.selectPersona(it) },
                    onNext = { viewModel.nextStep() }
                )
                OnboardingStep.API_KEY -> ApiKeyStep(
                    apiKey = viewModel.apiKey,
                    onApiKeyChange = { viewModel.updateApiKey(it) },
                    onTestConnection = { viewModel.testConnection(scope, snackbarHostState) },
                    onNext = { viewModel.nextStep() },
                    isTesting = viewModel.isTestingConnection,
                    apiKeyVisible = apiKeyVisible,
                    onVisibilityToggle = { apiKeyVisible = !apiKeyVisible }
                )
                OnboardingStep.PERMISSIONS -> PermissionsStep(
                    notificationPermissionGranted = notificationPermissionState.value,
                    onRequestNotificationPermission = { requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    batteryOptimizationRequested = batteryOptimizationState.value,
                    onRequestBatteryOptimization = { viewModel.requestBatteryOptimizationExemption() },
                    exactAlarmPermissionGranted = exactAlarmPermissionState.value,
                    onRequestExactAlarmPermission = { requestExactAlarmPermission?.launch(Manifest.permission.SCHEDULE_EXACT_ALARM) },
                    onNext = { viewModel.nextStep() }
                )
                OnboardingStep.COMPLETE -> CompleteStep(onFinish = onComplete)
            }
        }
    }
}

@Composable
fun OnboardingProgressIndicator(currentStep: OnboardingStep) {
    val steps = OnboardingStep.values()
    val currentIndex = steps.indexOf(currentStep)
    
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.foundation.layout.Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            steps.forEachIndexed { index, step ->
                val isCompleted = index < currentIndex
                val isCurrent = index == currentIndex
                
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = MaterialTheme.colorScheme.primary)
                    } else if (isCurrent) {
                        Text(text = "${index + 1}", color = MaterialTheme.colorScheme.onPrimary, fontSize = 16.sp)
                    } else {
                        Text(text = "${index + 1}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp)
                    }
                }
            }
        }
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            steps.dropLast(1).forEachIndexed { index, _ ->
                val isCompleted = index < currentIndex
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .weight(1f)
                        .background(if (isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
    }
}

@Composable
fun WelcomeStep(onNext: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            painter = androidx.compose.ui.res.painterResource(id = android.R.drawable.ic_dialog_info),
            contentDescription = "Welcome",
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Willkommen beim KI-Begleiter",
            fontSize = 28.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            textAlign = androidx.compose.ui.text.TextAlign.Center
        )
        Text(
            text = "Dein persönlicher KI-Assistent, der 24/7 für dich da ist. Proaktiv, privat, anpassbar.",
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.TextAlign.Center
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                FeatureRow(icon = Icons.Default.AutoAwesome, text = "Proaktive Nachrichten")
                FeatureRow(icon = Icons.Default.Chat, text = "Offline-fähiger Chat")
                FeatureRow(icon = Icons.Default.Image, text = "Bildgenerierung")
                FeatureRow(icon = Icons.Default.Security, text = "Lokale Verschlüsselung")
                FeatureRow(icon = Icons.Default.Tune, text = "Voll konfigurierbar")
            }
        }
        Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) {
            Text("Loslegen")
        }
    }
}

@Composable
fun FeatureRow(icon: androidx.compose.material.icons.filled.Icon, text: String) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = "", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Text(text = text, fontSize = 16.sp)
    }
}

@Composable
fun PersonaSelectionStep(
    selectedPersona: CompanionPersona,
    onPersonaSelected: (CompanionPersona) -> Unit,
    onNext: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = "Wähle die Persönlichkeit", fontSize = 24.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Text(text = "Du kannst dies später in den Einstellungen ändern", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompanionPersona.values().forEach { persona ->
                PersonaCard(
                    persona = persona,
                    isSelected = selectedPersona == persona,
                    onClick = { onPersonaSelected(persona) }
                )
            }
        }
        
        Button(onClick = onNext, modifier = Modifier.fillMaxWidth(), enabled = true) {
            Text("Weiter")
        }
    }
}

@Composable
fun PersonaCard(
    persona: CompanionPersona,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .pointerInput(Unit) {
                androidx.compose.foundation.gestures.detectTapGestures(onTap = onClick)
            },
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 8.dp else 2.dp,
            pressedElevation = if (isSelected) 12.dp else 4.dp
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
        ),
        border = if (isSelected) androidx.compose.ui.graphics.drawscope.Stroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = androidx.compose.ui.res.painterResource(id = persona.iconRes),
                contentDescription = persona.displayName,
                modifier = Modifier.size(48.dp),
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 8.dp))
            Text(text = persona.displayName, fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 4.dp))
            Text(text = persona.description, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiKeyStep(
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    onTestConnection: () -> Unit,
    onNext: () -> Unit,
    isTesting: Boolean,
    apiKeyVisible: Boolean,
    onVisibilityToggle: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = "API-Schlüssel eingeben", fontSize = 24.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Text(text = "Unterstützt jeden OpenAI-kompatiblen Endpunkt (OpenAI, Together, Ollama, LocalAI, ...)", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.TextAlign.Center)
        
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = onApiKeyChange,
                    label = { Text("API Key") },
                    placeholder = { Text("sk-... oder dein Custom Key") },
                    isError = apiKey.isNotBlank() && !apiKey.startsWith("sk-") && !apiKey.contains("custom"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    visualTransformation = if (apiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = onVisibilityToggle) {
                            Icon(
                                imageVector = if (apiKeyVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (apiKeyVisible) "Verstecken" else "Anzeigen"
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = onTestConnection, enabled = apiKey.isNotBlank() && !isTesting) {
                        if (isTesting) {
                            ProgressIndicator(modifier = Modifier.size(20.dp))
                        } else {
                            Text("Verbindung testen")
                        }
                    }
                    Button(onClick = onNext, enabled = apiKey.isNotBlank(), modifier = Modifier.weight(1f)) {
                        Text("Weiter")
                    }
                }
            }
        }
        
        // Endpoint Config (Advanced)
        ApiEndpointConfigCard()
    }
}

@Composable
fun ApiEndpointConfigCard() {
    var expanded by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Erweiterte Endpunkt-Einstellungen", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Erweitern"
                    )
                }
            }
            
            if (expanded) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = "",
                        onValueChange = {},
                        label = { Text("Base URL") },
                        placeholder = { Text("https://api.openai.com/v1") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = "",
                        onValueChange = {},
                        label = { Text("Modell ID") },
                        placeholder = { Text("z.B. gpt-4o, llama-3.1-70b") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionsStep(
    notificationPermissionGranted: Boolean,
    onRequestNotificationPermission: () -> Unit,
    batteryOptimizationRequested: Boolean,
    onRequestBatteryOptimization: () -> Unit,
    exactAlarmPermissionGranted: Boolean,
    onRequestExactAlarmPermission: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = "Berechtigungen", fontSize = 24.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Text(text = "Für volle Funktionalität benötigt die App folgende Rechte:", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.TextAlign.Center)
        
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PermissionRow(
                icon = Icons.Default.Notifications,
                title = "Benachrichtigungen",
                description = "Für proaktive Nachrichten & Chat-Benachrichtigungen",
                granted = notificationPermissionGranted,
                onRequest = onRequestNotificationPermission
            )
            PermissionRow(
                icon = Icons.Default.BatteryAlert,
                title = "Akku-Optimierung deaktivieren",
                description = "Damit der Begleiter 24/7 im Hintergrund laufen kann",
                granted = batteryOptimizationRequested,
                onRequest = onRequestBatteryOptimization
            )
            PermissionRow(
                icon = Icons.Default.Alarm,
                title = "Exakte Wecker",
                description = "Für zeitgenaue proaktive Checks (Android 12+)",
                granted = exactAlarmPermissionGranted,
                onRequest = onRequestExactAlarmPermission
            )
        }
        
        Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) {
            Text("Fertigstellen")
        }
    }
}

@Composable
fun PermissionRow(
    icon: androidx.compose.material.icons.filled.Icon,
    title: String,
    description: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = "", tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                Text(text = description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (granted) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Erteilt", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            } else {
                Button(onClick = onRequest) {
                    Text("Erlauben")
                }
            }
        }
    }
}

@Composable
fun CompleteStep(onFinish: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            painter = androidx.compose.ui.res.painterResource(id = android.R.drawable.ic_dialog_info),
            contentDescription = "Done",
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(text = "Alles eingerichtet!", fontSize = 28.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Text(text = "Dein KI-Begleiter ist bereit. Du kannst jederzeit in den Einstellungen Anpassungen vornehmen.", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.TextAlign.Center)
        
        Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
            Text("Zum Chat")
        }
    }
}

enum class OnboardingStep {
    WELCOME, PERSONA, API_KEY, PERMISSIONS, COMPLETE
}