package com.begleiter.chat.data.remote.ai.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChatCompletionResponse(
    val id: String,
    @SerialName("object") val objectType: String,
    val created: Long,
    val model: String,
    val choices: List<ChatChoice>,
    val usage: Usage? = null,
    val system_fingerprint: String? = null
)

@Serializable
data class ChatChoice(
    val index: Int,
    val message: ChatMessage,
    val finish_reason: String?,
    val logprobs: Any? = null
)

@Serializable
data class Usage(
    val prompt_tokens: Int,
    val completion_tokens: Int,
    val total_tokens: Int
)

// Für Streaming Chunks
@Serializable
data class ChatCompletionChunk(
    val id: String,
    @SerialName("object") val objectType: String,
    val created: Long,
    val model: String,
    val choices: List<ChunkChoice>,
    val system_fingerprint: String? = null
)

@Serializable
data class ChunkChoice(
    val index: Int,
    val delta: DeltaMessage,
    val finish_reason: String?,
    val logprobs: Any? = null
)

@Serializable
data class DeltaMessage(
    val role: String? = null,
    val content: String? = null,
    val tool_calls: List<ToolCall>? = null
)