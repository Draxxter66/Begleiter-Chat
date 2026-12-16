package com.begleiter.chat.feature.chat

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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.icons.filled.Send
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.begleiter.chat.core.database.entity.MessageEntity
import com.begleiter.chat.core.database.entity.MessageRole
import com.begleiter.chat.feature.navigation.NavGraph
import com.begleiter.chat.ui.theme.Theme.BegleiterChatTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel = hiltViewModel(),
    conversationId: String? = null,
    onNavigationBack: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    BegleiterChatTheme {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { paddingValues ->
            val uiState by viewModel.uiState.collectAsState()
            val events by viewModel.events.collectAsState()
            val streamingMessageId by viewModel.streamingMessageId.collectAsState()

            LaunchedEffect(conversationId) {
                if (conversationId != null) {
                    viewModel.startConversation(conversationId)
                } else if (uiState.conversationId == null) {
                    viewModel.startConversation("default")
                }
            }

            LaunchedEffect(events) {
                val event = events
                if (event != null) {
                    when (event) {
                        is ChatEvent.Error -> {
                            SnackbarKt.ShowSnackbar(
                                hostState = snackbarHostState,
                                message = event.message,
                                duration = SnackbarDuration.Long
                            )
                            viewModel.clearError()
                        }
                        ChatEvent.StreamingComplete -> { /* done */ }
                        is ChatEvent.MessageSent -> { /* handled in list */ }
                        ChatEvent.SendingMessage -> { /* handled */ }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    TopAppBar(
                        title = { Text("Begleiter") },
                        navigationIcon = {
                            IconButton(onClick = onNavigationBack) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.filled.ArrowBack,
                                    contentDescription = "Zurück"
                                )
                            }
                        },
                        colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (uiState.isLoading) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(text = "Lade Gespräche...", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        val lazyItems = uiState.messages
                        if (lazyItems != null) {
                            ChatMessageList(
                                messages = lazyItems,
                                streamingMessageId = streamingMessageId,
                                streamingContent = "",
                                onMessageClick = { /* TODO: message click */ }
                            )
                        } else {
                            Text(text = "Keine Nachrichten", modifier = Modifier.padding(top = 16.dp))
                        }
                    }

                    if (uiState.error != null) {
                        Text(
                            text = uiState.error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    ChatInputBar(
                        onSend = { text ->
                            viewModel.sendMessage(text)
                        },
                        isSending = streamingMessageId != null
                    )
                }
            }
        }
    }
}

@Composable
fun ChatMessageList(
    messages: androidx.paging.LazyPagingItems<MessageEntity>,
    streamingMessageId: String?,
    streamingContent: String,
    onMessageClick: (MessageEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(items = messages, key = { _, item -> item.id }) { index, message ->
            MessageItem(
                message = message,
                isStreaming = streamingMessageId == message.id,
                streamingContent = if (streamingMessageId == message.id) streamingContent else "",
                onClick = { onMessageClick(message) }
            )
        }
    }
}

@Composable
fun MessageItem(
    message: MessageEntity,
    isStreaming: Boolean = false,
    streamingContent: String = "",
    onClick: () -> Unit = {}
) {
    val isUser = message.role == MessageRole.USER
    val isAssistant = message.role == MessageRole.ASSISTANT || message.role == MessageRole.PROACTIVE

    val content = if (isStreaming && streamingContent.isNotEmpty()) streamingContent else message.content
    val showProactiveLabel = message.isProactive && message.role == MessageRole.PROACTIVE

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .align(if (isUser) Alignment.End else Alignment.Start)
        ) {
            if (showProactiveLabel) {
                Text(
                    text = "💫 Proaktiv",
                    style = androidx.compose.material3.Typography.captionSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .align(Alignment.CenterStart)
                )
            }

            androidx.compose.foundation.layout.Box(
                modifier = androidx.compose.foundation.layout.BoxModifier
                    .fillMaxWidth()
                    .background(
                        color = if (isUser)
                            MaterialTheme.colorScheme.primaryContainer
                        else
                            MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    .padding(12.dp)
                    .clip(androidx.compose.ui.graphics.shape.RoundedCornerShape(16.dp))
            ) {
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser)
                        MaterialTheme.colorScheme.onPrimaryContainer
                    else
                        MaterialTheme.colorScheme.onSurfaceContainerHighest
                )
            }

            Text(
                text = formatTimestamp(message.timestamp),
                style = androidx.compose.material3.Typography.captionSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .align(Alignment.CenterEnd)
            )
        }
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val time = java.time.Instant.ofEpochMilli(timestamp)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalTime()
    return "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInputBar(
    onSend: (String) -> Unit,
    isSending: Boolean = false
) {
    var text by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Nachricht eingeben...") },
                singleLine = false,
                maxLines = 4,
                minLines = 1,
                keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Send),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )

            IconButton(
                onClick = {
                    if (text.isNotBlank() && !isSending) {
                        onSend(text)
                        text = ""
                    }
                },
                enabled = text.isNotBlank() && !isSending
            ) {
                Icon(
                    imageVector = Send,
                    contentDescription = "Senden",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}