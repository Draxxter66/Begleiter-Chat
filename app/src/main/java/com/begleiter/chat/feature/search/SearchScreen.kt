package com.begleiter.chat.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.filled.Search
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
import com.begleiter.chat.core.database.entity.MessageEntity
import com.begleiter.chat.core.repository.MessageRepository
import com.begleiter.chat.ui.theme.BegleiterChatTheme
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val messageRepository: MessageRepository
) : androidx.lifecycle.ViewModel() {

    private val _query = mutableStateOf("")
    val query: androidx.compose.runtime.State<String> = _query

    private val _isSearching = mutableStateOf(false)
    val isSearching: androidx.compose.runtime.State<Boolean> = _isSearching

    private val _results = mutableStateOf(emptyList<MessageEntity>())
    val results: androidx.compose.runtime.State<List<MessageEntity>> = _results

    private val _error = mutableStateOf<String?>(null)
    val error: androidx.compose.runtime.State<String?> = _error

    fun updateQuery(text: String) {
        _query.value = text
    }

    fun search(conversationId: String? = null) {
        val q = _query.value
        if (q.isBlank()) {
            _results.value = emptyList()
            return
        }
        _isSearching.value = true
        _error.value = null

        viewModelScope.launch {
            try {
                val flow: Flow<List<MessageEntity>> = messageRepository.searchMessages(
                    conversationId ?: "default_conversation",
                    q
                )
                flow.first().let { results ->
                    _results.value = results
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Suche fehlgeschlagen"
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun clearResults() {
        _query.value = ""
        _results.value = emptyList()
        _error.value = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel = hiltViewModel(),
    conversationId: String? = null,
    onBack: () -> Unit = {},
    onMessageClick: (MessageEntity) -> Unit = {}
) {
    val query by viewModel.query.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val results by viewModel.results.collectAsState()
    val error by viewModel.error.collectAsState()

    var localQuery by remember { mutableStateOf("") }

    BegleiterChatTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Suche") },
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
                TextField(
                    value = localQuery,
                    onValueChange = {
                        localQuery = it
                        viewModel.updateQuery(it)
                    },
                    label = { Text("Nachrichten suchen") },
                    leadingIcon = {
                        Icon(
                            imageVector = Search,
                            contentDescription = "Suche"
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    // Enter/Submit trigger search
                }

                if (isSearching) {
                    androidx.compose.material3.LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                    )
                }

                if (error != null) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                    )
                }

                if (results.isNotEmpty()) {
                    Text(
                        text = "${results.size} Ergebnis${if (results.size != 1) "e" else ""}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        results.forEach { message ->
                            SearchResultItem(
                                message = message,
                                onClick = { onMessageClick(message) }
                            )
                        }
                    }
                } else if (!localQuery.isBlank() && !isSearching) {
                    Text(
                        text = "Keine Ergebnisse gefunden",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SearchResultItem(
    message: MessageEntity,
    onClick: () -> Unit
) {
    val isUser = message.role == com.begleiter.chat.core.database.entity.MessageRole.USER

    androidx.compose.material3.ListItem(
        onClick = { onClick() },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
    ) {
        androidx.compose.material3.ListItemText(
            text = {
                Text(
                    text = message.content.take(100),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            secondaryText = {
                Text(
                    text = if (isUser) "Du" else "Begleiter",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        )
    }
}
