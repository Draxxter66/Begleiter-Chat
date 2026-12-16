package com.begleiter.chat.feature.chat

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.collectAsLazyPagingItems
import com.begleiter.chat.core.database.entity.MessageEntity
import com.begleiter.chat.core.database.entity.MessageRole
import com.begleiter.chat.core.model.ChatMessage
import com.begleiter.chat.core.repository.AIRepository
import com.begleiter.chat.core.repository.ConversationRepository
import com.begleiter.chat.core.repository.MessageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "ChatViewModel"

data class UiMessage(
    val id: String,
    val role: MessageRole,
    val content: String,
    val timestamp: Long,
    val isRead: Boolean,
    val isProactive: Boolean,
    val metadata: String?,
    val status: MessageStatus = MessageStatus.SENT
) {
    val isUser: Boolean get() = role == MessageRole.USER
    val isAssistant: Boolean get() = role == MessageRole.ASSISTANT || role == MessageRole.PROACTIVE
}

enum class MessageStatus { SENDING, SENT, ERROR }

sealed class ChatEvent {
    object SendingMessage : ChatEvent()
    data class MessageSent(val message: UiMessage) : ChatEvent()
    data class StreamingChunk(val chunk: String) : ChatEvent()
    object StreamingComplete : ChatEvent()
    data class Error(val message: String) : ChatEvent()
}

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val messageRepository: MessageRepository,
    private val conversationRepository: ConversationRepository,
    private val aiRepository: AIRepository,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _events = MutableStateFlow<ChatEvent?>(null)
    val events: StateFlow<ChatEvent?> = _events.asStateFlow()

    private var currentConversationId: String? = null
    private var streamingJob: Job? = null
    private var accumulatedStreamingContent = ""

    private val _streamingMessageId = MutableStateFlow<String?>(null)
    val streamingMessageId: StateFlow<String?> = _streamingMessageId.asStateFlow()

    fun startConversation(conversationId: String) {
        currentConversationId = conversationId
        accumulatedStreamingContent = ""
        streamingJob?.cancel()
        _streamingMessageId.value = null
        _uiState.value = _uiState.value.copy(
            conversationId = conversationId,
            messages = null,
            isLoading = true,
            error = null
        )
        loadMessages(conversationId)
    }

    private fun loadMessages(conversationId: String) {
        val pagingSource = messageRepository.getMessagesPaged(conversationId)
        val pager = Pager(
            config = PagingConfig(pageSize = 20, initialLoadSize = 40, prefetchDistance = 20, enablePlaceholders = false)
        ) {
            pagingSource
        }
        viewModelScope.launch {
            pager.flow.collect { pagingData ->
                _uiState.value = _uiState.value.copy(
                    messages = pagingData.collectAsLazyPagingItems(),
                    isLoading = false
                )
            }
        }
    }

    fun sendMessage(content: String) {
        if (content.trim().isEmpty() || currentConversationId == null) return
        streamingJob?.cancel()

        val now = System.currentTimeMillis()
        val userMessageId = java.util.UUID.randomUUID().toString()

        val userMessage = MessageEntity(
            id = userMessageId,
            conversationId = currentConversationId!!,
            role = MessageRole.USER,
            content = content,
            timestamp = now,
            isRead = true,
            isProactive = false
        )

        viewModelScope.launch {
            try {
                messageRepository.insert(userMessage)
                conversationRepository.incrementMessageCount(currentConversationId!!, now)

                _events.value = ChatEvent.MessageSent(UiMessage(
                    id = userMessageId,
                    role = MessageRole.USER,
                    content = content,
                    timestamp = now,
                    isRead = true,
                    isProactive = false,
                    metadata = null
                ))

                val assistantMessageId = java.util.UUID.randomUUID().toString()
                _streamingMessageId.value = assistantMessageId
                accumulatedStreamingContent = ""

                val assistantUiMessage = UiMessage(
                    id = assistantMessageId,
                    role = MessageRole.ASSISTANT,
                    content = "",
                    timestamp = now + 1,
                    isRead = false,
                    isProactive = false,
                    metadata = null,
                    status = MessageStatus.SENDING
                )

                _events.value = ChatEvent.MessageSent(assistantUiMessage)

                // Fetch recent messages for context (last 50 USER messages)
                val recentUserMessages = messageRepository.getRecentUserMessages(currentConversationId!!, 50)
                val allMessages = messageRepository.getMessagesByConversationOnce(currentConversationId!!)
                val chatMessages = allMessages.map { it.toChatMessage() }

                streamingJob = viewModelScope.launch {
                    aiRepository.streamChat(chatMessages) { chunk ->
                        accumulatedStreamingContent += chunk
                        _events.value = ChatEvent.StreamingChunk(chunk)
                    }

                    val saved = MessageEntity(
                        id = assistantMessageId,
                        conversationId = currentConversationId!!,
                        role = MessageRole.ASSISTANT,
                        content = accumulatedStreamingContent,
                        timestamp = System.currentTimeMillis(),
                        isRead = false,
                        isProactive = false
                    )
                    messageRepository.insert(saved)
                    conversationRepository.incrementMessageCount(currentConversationId!!, System.currentTimeMillis())

                    _streamingMessageId.value = null
                    _events.value = ChatEvent.StreamingComplete
                }
            } catch (e: Exception) {
                Log.e(TAG, "Send message failed", e)
                _events.value = ChatEvent.Error(e.message ?: "Unbekannter Fehler")
                _streamingMessageId.value = null
            }
        }
    }

    fun sendProactiveMessage(content: String) {
        if (currentConversationId == null) return

        val now = System.currentTimeMillis()
        val messageId = java.util.UUID.randomUUID().toString()

        val proactiveMessage = MessageEntity(
            id = messageId,
            conversationId = currentConversationId!!,
            role = MessageRole.PROACTIVE,
            content = content,
            timestamp = now,
            isRead = false,
            isProactive = true
        )

        viewModelScope.launch {
            try {
                messageRepository.insert(proactiveMessage)
                conversationRepository.incrementMessageCount(currentConversationId!!, now)

                _events.value = ChatEvent.MessageSent(UiMessage(
                    id = messageId,
                    role = MessageRole.PROACTIVE,
                    content = content,
                    timestamp = now,
                    isRead = false,
                    isProactive = true,
                    metadata = null
                ))
            } catch (e: Exception) {
                Log.e(TAG, "Proactive message failed", e)
            }
        }
    }

    fun markConversationRead() {
        currentConversationId?.let { conversationId ->
            viewModelScope.launch {
                messageRepository.markAllRead(conversationId)
            }
        }
    }

    fun clearError() {
        _events.value = null
    }

    override fun onCleared() {
        super.onCleared()
        streamingJob?.cancel()
    }

    private fun MessageEntity.toChatMessage(): ChatMessage {
        return ChatMessage(
            role = role.name.lowercase(),
            content = content
        )
    }
}

data class ChatUiState(
    val conversationId: String? = null,
    val messages: androidx.paging.LazyPagingItems<MessageEntity>? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSending: Boolean = false
)
