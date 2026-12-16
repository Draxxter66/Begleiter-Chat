package com.begleiter.chat.feature.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.begleiter.chat.core.repository.MessageRepository
import com.begleiter.chat.ui.theme.BegleiterChatTheme
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class ExportViewModel @Inject constructor(
    private val messageRepository: MessageRepository,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context
) : androidx.lifecycle.ViewModel() {

    private val _includeProactive = mutableStateOf(true)
    val includeProactive: androidx.compose.runtime.State<Boolean> = _includeProactive

    private val _includeImages = mutableStateOf(true)
    val includeImages: androidx.compose.runtime.State<Boolean> = _includeImages

    private val _isExporting = mutableStateOf(false)
    val isExporting: androidx.compose.runtime.State<Boolean> = _isExporting

    private val _exportResult = mutableStateOf<String?>(null)
    val exportResult: androidx.compose.runtime.State<String?> = _exportResult

    private val _error = mutableStateOf<String?>(null)
    val error: androidx.compose.runtime.State<String?> = _error

    fun updateIncludeProactive(value: Boolean) {
        _includeProactive.value = value
    }

    fun updateIncludeImages(value: Boolean) {
        _includeImages.value = value
    }

    fun exportAsJson() {
        _isExporting.value = true
        _error.value = null
        _exportResult.value = null

        viewModelScope.launch {
            try {
                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val fileName = "begleiter_export_$timestamp.json"

                val messages = messageRepository.getAllMessages(
                    includeProactive = _includeProactive.value,
                    includeImages = _includeImages.value
                )

                val json = buildExportJson(messages)
                val file = saveToFile(json, fileName)

                _exportResult.value = file.absolutePath
            } catch (e: Exception) {
                _error.value = e.message ?: "Export fehlgeschlagen"
            } finally {
                _isExporting.value = false
            }
        }
    }

    private fun buildExportJson(messages: List<com.begleiter.chat.core.database.entity.MessageEntity>): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"exported_at\": ${System.currentTimeMillis()},\n")
        sb.append("  \"app\": \"Begleiter Chat\",\n")
        sb.append("  \"version\": \"1.0\",\n")
        sb.append("  \"messages\": [\n")
        messages.forEachIndexed { index, msg ->
            sb.append("    {\n")
            sb.append("      \"id\": \"${msg.id}\",\n")
            sb.append("      \"conversation_id\": \"${msg.conversationId}\",\n")
            sb.append("      \"role\": \"${msg.role.name}\",\n")
            sb.append("      \"content\": \"${msg.content.replace("\"", "\\\"")}\",\n")
            sb.append("      \"timestamp\": ${msg.timestamp},\n")
            sb.append("      \"is_proactive\": ${msg.isProactive},\n")
            sb.append("      \"metadata\": ${msg.metadata ?: "null"}\n")
            sb.append("    }${if (index < messages.size - 1) "," else ""}\n")
        }
        sb.append("  ]\n")
        sb.append("}\n")
        return sb.toString()
    }

    private fun saveToFile(content: String, fileName: String): File {
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val file = File(downloadsDir, fileName)
        file.writeText(content)
        return file
    }

    fun shareFile(filePath: String) {
        val file = File(filePath)
        val uri = Uri.fromFile(file)
        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "application/json"
        intent.putExtra(Intent.EXTRA_STREAM, uri)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, "Export teilen"))
    }

    fun clearError() {
        _error.value = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    viewModel: ExportViewModel = hiltViewModel(),
    onBack: () -> Unit = {}
) {
    val includeProactive by viewModel.includeProactive.collectAsState()
    val includeImages by viewModel.includeImages.collectAsState()
    val isExporting by viewModel.isExporting.collectAsState()
    val exportResult by viewModel.exportResult.collectAsState()
    val error by viewModel.error.collectAsState()

    androidx.compose.material3.Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Daten exportieren") },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onBack) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.filled.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors()
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(paddingValues)
        ) {
            Text(
                text = "Exportiere deinen Chat-Verlauf als JSON-Datei.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
            )

            androidx.compose.material3.Checkbox(
                checked = includeProactive,
                onCheckedChange = { viewModel.updateIncludeProactive(it) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Proaktive Nachrichten einschließen")
            }

            androidx.compose.material3.Checkbox(
                checked = includeImages,
                onCheckedChange = { viewModel.updateIncludeImages(it) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Bildgenerierungen einschließen")
            }

            if (error != null) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp)
                )
            }

            if (isExporting) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                )
            }

            Button(
                onClick = { viewModel.exportAsJson() },
                enabled = !isExporting,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Text(if (isExporting) "Exportiert..." else "Als JSON exportieren")
            }

            exportResult?.let { path ->
                Column(
                    modifier = Modifier.padding(top = 16.dp),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Erfolgreich exportiert!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = path,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Button(
                        onClick = { viewModel.shareFile(path) },
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Text("Datei teilen")
                    }
                }
            }
        }
    }
}
