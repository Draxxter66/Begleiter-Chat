package com.begleiter.chat.data.remote.ai.dto

import kotlinx.serialization.Serializable

@Serializable
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val temperature: Float? = null,
    val max_tokens: Int? = null,
    val top_p: Float? = null,
    val presence_penalty: Float? = null,
    val frequency_penalty: Float? = null,
    val stream: Boolean = false,
    val tools: List<Tool>? = null,
    val tool_choice: Any? = null
)

@Serializable
data class ChatMessage(
    val role: String,           // "user", "assistant", "system", "tool"
    val content: String?,       // Null für tool_calls
    val name: String? = null,   // Für tool role
    val tool_calls: List<ToolCall>? = null,
    val tool_call_id: String? = null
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

@Serializable
data class Tool(
    val type: String = "function",
    val function: FunctionDefinition
)

@Serializable
data class FunctionDefinition(
    val name: String,
    val description: String,
    val parameters: Map<String, Any>
)