package com.begleiter.chat.feature.tags

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Chip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.begleiter.chat.core.database.entity.TagEntity
import com.begleiter.chat.core.model.TagSource
import com.begleiter.chat.core.repository.TagRepository
import com.begleiter.chat.core.usecase.AutoTagMessageUseCase
import com.begleiter.chat.ui.theme.BegleiterChatTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TagsViewModel @Inject constructor(
    private val tagRepository: TagRepository,
    private val autoTagUseCase: AutoTagMessageUseCase
) : androidx.lifecycle.ViewModel() {

    private val _tags = mutableStateOf(emptyList<TagEntity>())
    val tags: androidx.compose.runtime.State<List<TagEntity>> = _tags

    private val _isLoading = mutableStateOf(false)
    val isLoading: androidx.compose.runtime.State<Boolean> = _isLoading

    private val _error = mutableStateOf<String?>(null)
    val error: androidx.compose.runtime.State<String?> = _error

    private val _newTagName = mutableStateOf("")
    val newTagName: androidx.compose.runtime.State<String> = _newTagName

    init {
        loadTags()
    }

    fun loadTags() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                _tags.value = autoTagUseCase.getTopTags(50)
            } catch (e: Exception) {
                _error.value = e.message ?: "Tags konnten nicht geladen werden"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateNewTagName(text: String) {
        _newTagName.value = text
    }

    fun addTag() {
        val name = _newTagName.value.trim()
        if (name.isEmpty()) return
        viewModelScope.launch {
            try {
                tagRepository.insert(
                    TagEntity(
                        id = java.util.UUID.randomUUID().toString(),
                        name = name,
                        source = TagSource.MANUAL,
                        usageCount = 0
                    )
                )
                _newTagName.value = ""
                loadTags()
            } catch (e: Exception) {
                _error.value = e.message ?: "Tag konnte nicht erstellt werden"
            }
        }
    }

    fun deleteTag(tag: TagEntity) {
        viewModelScope.launch {
            try {
                tagRepository.delete(tag.id)
                loadTags()
            } catch (e: Exception) {
                _error.value = e.message ?: "Tag konnte nicht gelöscht werden"
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagsManagementScreen(
    viewModel: TagsViewModel = hiltViewModel(),
    onBack: () -> Unit = {}
) {
    val tags by viewModel.tags.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val newTagName by viewModel.newTagName.collectAsState()

    var localNewTag by remember { mutableStateOf("") }

    BegleiterChatTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Tags verwalten") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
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
                    text = "Tags helfen dir, Gespräche zu organisieren und später wiederzufinden.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                )

                // Neuen Tag erstellen
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = localNewTag,
                        onValueChange = {
                            localNewTag = it
                            viewModel.updateNewTagName(it)
                        },
                        label = { Text("Neuer Tag") },
                        placeholder = { Text("z. B. arbeit/projekt-alpha") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { viewModel.addTag() },
                        enabled = localNewTag.isNotBlank()
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.filled.Add,
                            contentDescription = "Tag hinzufügen"
                        )
                    }
                }

                if (error != null) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp)
                    )
                }

                // Tag-Liste
                if (isLoading) {
                    androidx.compose.material3.LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (tags.isEmpty()) {
                    Text(
                        text = "Noch keine Tags vorhanden",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                    )
                } else {
                    Text(
                        text = "Alle Tags (${tags.size})",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items = tags, key = { it.id }) { tag ->
                            TagItem(
                                tag = tag,
                                onDelete = { viewModel.deleteTag(tag) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TagItem(
    tag: TagEntity,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Chip(
            label = {
                Text(
                    text = tag.name,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            onClick = { /* Tag auswählen */ },
            colors = androidx.compose.material3.ChipDefaults.colors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        )
        Text(
            text = "${tag.usageCount}x verwendet",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (tag.source == TagSource.AI_SUGGESTED || tag.source == TagSource.AI_CONFIRMED) {
            Icon(
                imageVector = androidx.compose.material.icons.filled.AutoAwesome,
                contentDescription = "KI-Tag",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
        IconButton(
            onClick = onDelete
        ) {
            Icon(
                imageVector = Delete,
                contentDescription = "Tag löschen",
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}
