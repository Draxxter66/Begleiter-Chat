package com.begleiter.chat.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ChatMessage(
    val role: String,           // "user", "assistant", "system", "tool"
    val content: String?,
    val name: String? = null,
    val toolCalls: List<ToolCall>? = null,
    val toolCallId: String? = null
)

@Serializable
data class ToolCall(
    val id: String,
    val type: String = "function",
    val function: FunctionCall
)

@Serializable
data class FunctionCall(
    val name: String,
    val arguments: String
)