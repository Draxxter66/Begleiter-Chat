package com.begleiter.chat.feature.imagegen

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Send
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.begleiter.chat.core.repository.ImageGenerationRepository
import com.begleiter.chat.domain.model.ImageGenRequest
import com.begleiter.chat.ui.theme.BegleiterChatTheme
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ImageGenViewModel @Inject constructor(
    private val imageGenerationRepository: ImageGenerationRepository
) : androidx.lifecycle.ViewModel() {

    private val _prompt = mutableStateOf("")
    val prompt: androidx.compose.runtime.State<String> = _prompt

    private val _selectedProvider = mutableStateOf("openai")
    val selectedProvider: androidx.compose.runtime.State<String> = _selectedProvider

    private val _selectedModel = mutableStateOf("dall-e-3")
    val selectedModel: androidx.compose.runtime.State<String> = _selectedModel

    private val _size = mutableStateOf("1024x1024")
    val size: androidx.compose.runtime.State<String> = _size

    private val _isGenerating = mutableStateOf(false)
    val isGenerating: androidx.compose.runtime.State<Boolean> = _isGenerating

    private val _generatedImages = mutableStateOf(emptyList<ImageGenerationResult>())
    val generatedImages: androidx.compose.runtime.State<List<ImageGenerationResult>> = _generatedImages

    private val _error = mutableStateOf<String?>(null)
    val error: androidx.compose.runtime.State<String?> = _error

    fun updatePrompt(text: String) {
        _prompt.value = text
        _error.value = null
    }

    fun updateProvider(provider: String) {
        _selectedProvider.value = provider
    }

    fun updateModel(model: String) {
        _selectedModel.value = model
    }

    fun updateSize(size: String) {
        _size.value = size
    }

    fun generate() {
        if (_prompt.value.isBlank()) return
        _isGenerating.value = true
        _error.value = null
        _generatedImages.value = emptyList()

        viewModelScope.launch {
            val result = imageGenerationRepository.generate(
                ImageGenRequest(
                    prompt = _prompt.value,
                    provider = _selectedProvider.value,
                    model = _selectedModel.value,
                    size = _size.value
                )
            )

            _isGenerating.value = false

            result.onSuccess { response ->
                _generatedImages.value = response.images.mapIndexed { index, image ->
                    ImageGenerationResult(
                        index = index,
                        url = image.url,
                        b64Json = image.b64Json,
                        revisedPrompt = image.revisedPrompt
                    )
                }
            }.onFailure { e ->
                _error.value = e.message ?: "Bildgenerierung fehlgeschlagen"
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}

data class ImageGenerationResult(
    val index: Int,
    val url: String?,
    val b64Json: String?,
    val revisedPrompt: String?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageGenScreen(
    viewModel: ImageGenViewModel = hiltViewModel()
) {
    BegleiterChatTheme {
        androidx.compose.material3.Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Bildgenerierung") },
                    colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors()
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                Text(
                    text = "Erstelle Bilder mit KI",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Provider Auswahl
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ImageGenProviderChip(
                        provider = "openai",
                        selected = viewModel.selectedProvider.value,
                        onClick = { viewModel.updateProvider("openai") }
                    )
                    ImageGenProviderChip(
                        provider = "stability",
                        selected = viewModel.selectedProvider.value,
                        onClick = { viewModel.updateProvider("stability") }
                    )
                }

                // Einstellungen
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextField(
                        value = viewModel.prompt.value,
                        onValueChange = { viewModel.updatePrompt(it) },
                        label = { Text("Prompt") },
                        placeholder = { Text("z. B. Eine Katze im Weltraum, digitaler Kunststil") },
                        singleLine = false,
                        maxLines = 3,
                        minLines = 2,
                        keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextField(
                            value = viewModel.selectedModel.value,
                            onValueChange = { viewModel.updateModel(it) },
                            label = { Text("Modell") },
                            placeholder = { Text("dall-e-3") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextField(
                            value = viewModel.size.value,
                            onValueChange = { viewModel.updateSize(it) },
                            label = { Text("Größe") },
                            placeholder = { Text("1024x1024") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (viewModel.error.value != null) {
                    Text(
                        text = viewModel.error.value!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                    )
                }

                // Generieren Button
                androidx.compose.material3.Button(
                    onClick = { viewModel.generate() },
                    enabled = viewModel.prompt.value.isNotBlank() && !viewModel.isGenerating.value,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    if (viewModel.isGenerating.value) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else {
                        Text("Bild generieren")
                    }
                }

                // Ergebnisse
                if (viewModel.generatedImages.value.isNotEmpty()) {
                    Text(
                        text = "Ergebnisse",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(items = viewModel.generatedImages.value, key = { it.index }) { result ->
                            ImageGenerationItem(
                                result = result,
                                onImageLoad = { /* TODO: Image laden */ }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ImageGenProviderChip(
    provider: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    androidx.compose.material3.Chip(
        onClick = onClick,
        selected = selected,
        modifier = Modifier.width(80.dp)
    ) {
        Text(text = provider.uppercase())
    }
}

@Composable
fun ImageGenerationItem(
    result: ImageGenerationResult,
    onImageLoad: (ImageGenerationResult) -> Unit
) {
    val context = LocalContext.current
    val painter = remember {
        result.b64Json?.let { b64 ->
            try {
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                BitmapPainter(bitmap)
            } catch (e: Exception) {
                null
            }
        } ?: null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clip(RoundedCornerShape(12.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (painter != null) {
            Image(
                painter = painter,
                contentDescription = "Generiertes Bild ${result.index + 1}",
                modifier = Modifier.size(200.dp)
            )
        } else if (result.url != null) {
            // URL-Bild würde mit Coil geladen werden
            Text(text = "Bild-URL: ${result.url}", style = MaterialTheme.typography.bodySmall)
        } else {
            Box(
                modifier = Modifier.size(200.dp).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Image,
                    contentDescription = "Bild",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        result.revisedPrompt?.let { prompt ->
            Text(
                text = "Prompt: $prompt",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
            )
        }
    }
}

// Erweiterte Chat-Integration für Slash-Command /bild
data class ImageGenSlashCommand(
    val prompt: String,
    val originalMessage: String
)

fun parseImageGenCommand(message: String): ImageGenSlashCommand? {
    val trimmed = message.trim()
    if (trimmed.startsWith("/bild") || trimmed.startsWith("/img")) {
        val prompt = trimmed.removePrefix("/bild").removePrefix("/img").trim()
        if (prompt.isNotEmpty()) {
            return ImageGenSlashCommand(prompt = prompt, originalMessage = message)
        }
    }
    return null
}
