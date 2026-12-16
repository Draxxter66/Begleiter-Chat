package com.begleiter.chat.data.remote.ai

import com.begleiter.chat.data.remote.ai.dto.ChatCompletionRequest
import com.begleiter.chat.data.remote.ai.dto.ChatCompletionResponse
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Streaming
import retrofit2.http.Url

interface ChatApiService {

    @POST("chat/completions")
    suspend fun chatCompletion(@Body request: ChatCompletionRequest): ChatCompletionResponse

    @Streaming
    @POST("chat/completions")
    fun streamChatCompletion(@Body request: ChatCompletionRequest): Response<ResponseBody>

    // Für Custom Endpoints die volle URL erlauben
    @Streaming
    @POST
    fun streamChatCompletionUrl(@Url url: String, @Body request: ChatCompletionRequest): Response<ResponseBody>
}