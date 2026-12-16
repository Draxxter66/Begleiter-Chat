package com.begleiter.chat.data.remote.ai

import com.begleiter.chat.core.model.ProactiveContext
import com.begleiter.chat.core.repository.AIRepository
import com.begleiter.chat.core.repository.ChatChunk
import com.begleiter.chat.core.repository.ChatMessage
import com.begleiter.chat.core.repository.ChatResponse
import com.begleiter.chat.core.repository.TokenUsage
import com.begleiter.chat.data.remote.ai.dto.ChatCompletionChunk
import com.begleiter.chat.data.remote.ai.dto.ChatCompletionRequest
import com.begleiter.chat.data.remote.ai.dto.ChatCompletionResponse
import com.begleiter.chat.data.remote.ai.dto.ChatMessage as DtoChatMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okio.ByteString
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class AIRepositoryImpl @Inject constructor(
    private val chatApiService: ChatApiService,
    @Named("BaseUrl") private val baseUrl: String,
    @Named("ApiKey") private val apiKey: String,
    @Named("ModelId") private val modelId: String
) : AIRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun sendChat(messages: List<ChatMessage>): Result<ChatResponse> {
        return try {
            val request = toRequest(messages, stream = false)
            val response = chatApiService.chatCompletion(request)
            Result.success(toChatResponse(response))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun streamChat(messages: List<ChatMessage>): Flow<ChatChunk> {
        return flow {
            val request = toRequest(messages, stream = true)
            val response = try {
                chatApiService.streamChatCompletion(request)
            } catch (e: Exception) {
                emit(ChatChunk(content = "", isComplete = true, finishReason = "error: ${e.message}"))
                return@flow
            }

            if (!response.isSuccessful) {
                val errorBody = response.errorBody()?.string() ?: "HTTP ${response.code()}"
                emit(ChatChunk(content = "", isComplete = true, finishReason = "error: $errorBody"))
                response.close()
                return@flow
            }

            val body = response.body() ?: run {
                emit(ChatChunk(content = "", isComplete = true, finishReason = "error: empty body"))
                return@flow
            }

            val source = body.byteStream()
            val reader = okio.Okio.buffer(okio.Okio.source(source))
            
            try {
                while (true) {
                    val line = reader.readUtf8LineOrNull() ?: break
                    if (line.startsWith("data: ")) {
                        val data = line.substring(6).trim()
                        if (data == "[DONE]") {
                            emit(ChatChunk(content = "", isComplete = true, finishReason = "stop"))
                            break
                        }
                        if (data.isNotEmpty()) {
                            try {
                                val chunk = json.decodeFromString<ChatCompletionChunk>(data)
                                val content = chunk.choices.firstOrNull()?.delta?.content ?: ""
                                val finishReason = chunk.choices.firstOrNull()?.finish_reason
                                if (content.isNotEmpty() || finishReason != null) {
                                    emit(ChatChunk(
                                        content = content,
                                        isComplete = finishReason != null,
                                        finishReason = finishReason
                                    ))
                                }
                                if (finishReason != null) break
                            } catch (e: Exception) {
                                // Parse error, skip line
                            }
                        }
                    }
                }
            } finally {
                reader.close()
            }
        }
    }

    override suspend fun generateProactive(context: ProactiveContext): Result<String> {
        return try {
            val prompt = buildProactivePrompt(context)
            val request = ChatCompletionRequest(
                model = modelId,
                messages = listOf(
                    DtoChatMessage(role = "system", content = "Du bist ein proaktiver KI-Begleiter. Schreibe eine kurze, natürliche Nachricht an den Nutzer basierend auf dem Kontext. Keine Erklärungen, nur die Nachricht."),
                    DtoChatMessage(role = "user", content = prompt)
                ),
                temperature = 0.8f,
                max_tokens = 500,
                stream = false
            )
            val response = chatApiService.chatCompletion(request)
            val content = response.choices.firstOrNull()?.message?.content ?: ""
            Result.success(content.trim())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun generateTags(prompt: String): Result<List<String>> {
        return try {
            val request = ChatCompletionRequest(
                model = modelId,
                messages = listOf(
                    DtoChatMessage(role = "system", content = "Analysiere den Text und gib NUR ein JSON-Array mit 3-5 hierarchischen Tags zurück (Format: 'kategorie/unterkategorie'). Beispiel: [\"arbeit/projekt-alpha\", \"privat/gesundheit\", \"lernen/kotlin\"]"),
                    DtoChatMessage(role = "user", content = prompt)
                ),
                temperature = 0.3f,
                max_tokens = 200,
                stream = false
            )
            val response = chatApiService.chatCompletion(request)
            val content = response.choices.firstOrNull()?.message?.content ?: "[]"
            val tags = try {
                json.decodeFromString<List<String>>(content)
            } catch (e: Exception) {
                emptyList()
            }
            Result.success(tags)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun testConnection(): Result<Unit> {
        return try {
            val request = ChatCompletionRequest(
                model = modelId,
                messages = listOf(DtoChatMessage(role = "user", content = "ping")),
                max_tokens = 5,
                stream = false
            )
            chatApiService.chatCompletion(request)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAvailableModels(): Result<List<String>> {
        // OpenAI-kompatible Endpoints haben oft kein /models - Fallback auf hartcodierte Liste
        return Result.success(listOf("gpt-4o", "gpt-4o-mini", "gpt-4-turbo", "gpt-3.5-turbo", "llama-3.1-70b", "llama-3.1-8b", "mistral-large", "mixtral-8x7b"))
    }

    private fun toRequest(messages: List<ChatMessage>, stream: Boolean): ChatCompletionRequest {
        val dtoMessages = messages.map { msg ->
            DtoChatMessage(
                role = msg.role,
                content = msg.content,
                name = msg.name,
                tool_calls = msg.toolCalls?.map { tc ->
                    dto.ToolCall(
                        id = tc.id,
                        type = tc.type,
                        function = dto.FunctionCall(name = tc.function.name, arguments = tc.function.arguments)
                    )
                },
                tool_call_id = msg.toolCallId
            )
        }
        return ChatCompletionRequest(
            model = modelId,
            messages = dtoMessages,
            temperature = 0.7f,
            max_tokens = 4096,
            top_p = 1.0f,
            presence_penalty = 0.0f,
            frequency_penalty = 0.0f,
            stream = stream
        )
    }

    private fun toChatResponse(response: ChatCompletionResponse): ChatResponse {
        val choice = response.choices.firstOrNull()
        return ChatResponse(
            content = choice?.message?.content ?: "",
            model = response.model,
            usage = response.usage?.let { TokenUsage(it.prompt_tokens, it.completion_tokens, it.total_tokens) },
            finishReason = choice?.finish_reason
        )
    }

    private fun buildProactivePrompt(context: ProactiveContext): String {
        return """
            Kontext für proaktive Nachricht:
            - Uhrzeit: ${context.timeOfDay}
            - Letzte User-Nachricht: ${context.lastUserMessageAt?.let { java.time.Instant.ofEpochMilli(it).toString() } ?: "nie"}
            - Kürzliche Themen: ${context.recentTopics.joinToString(", ") { it } ?: "keine"}
            - Gerätestatus: ${context.deviceState?.let { "Akku ${it.batteryLevel}%, Laden: ${it.isCharging}, WLAN: ${it.isOnWifi}" } ?: "unbekannt"}
            
            Schreibe EINE kurze, natürliche Nachricht (max 2-3 Sätze), die zum Kontext passt. Sei freundlich, nicht aufdringlich.
            """.trimIndent()
    }
}