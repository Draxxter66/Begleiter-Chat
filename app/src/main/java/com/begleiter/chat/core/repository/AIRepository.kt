package com.begleiter.chat.core.repository

import com.begleiter.chat.core.model.ProactiveContext
import com.begleiter.chat.domain.model.ChatMessage
import kotlinx.coroutines.flow.Flow

interface AIRepository {
    
    // Normaler Chat (non-streaming)
    suspend fun sendChat(messages: List<ChatMessage>): Result<ChatResponse>
    
    // Streaming Chat
    fun streamChat(messages: List<ChatMessage>): Flow<ChatChunk>
    
    // Proaktive Nachricht generieren
    suspend fun generateProactive(context: ProactiveContext): Result<String>
    
    // Tags generieren (für Auto-Tagging)
    suspend fun generateTags(prompt: String): Result<List<String>>
    
    // Verbindung testen
    suspend fun testConnection(): Result<Unit>
    
    // Verfügbare Modelle laden
    suspend fun getAvailableModels(): Result<List<String>>
}

data class ChatResponse(
    val content: String,
    val model: String,
    val usage: TokenUsage? = null,
    val finishReason: String? = null
)

data class ChatChunk(
    val content: String,
    val isComplete: Boolean,
    val finishReason: String? = null
)

data class TokenUsage(
    val promptTokens: Int,
    val completionTokens: Int,
    val totalTokens: Int
)