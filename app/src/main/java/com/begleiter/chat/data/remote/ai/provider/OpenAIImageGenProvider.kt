package com.begleiter.chat.data.remote.ai.provider

import com.begleiter.chat.core.repository.ImageGenerationRepository
import com.begleiter.chat.data.remote.ai.dto.ImageGenRequest as DtoImageGenRequest
import com.begleiter.chat.data.remote.ai.dto.ImageGenResponse as DtoImageGenResponse
import com.begleiter.chat.domain.model.ImageGenRequest
import com.begleiter.chat.domain.model.ImageGenResponse
import com.begleiter.chat.domain.model.ImageGenImage
import kotlinx.coroutines.flow.flow
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class OpenAIImageGenProvider @Inject constructor(
    @Named("ImageGenBaseUrl") private val baseUrl: String,
    @Named("ImageGenApiKey") private val apiKey: String
) : ImageGenerationProvider {

    override val providerId = "openai"

    private val service = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(OpenAIImageApi::class.java)

    override suspend fun generate(request: ImageGenRequest): Result<ImageGenResponse> {
        return try {
            val dtoRequest = DtoImageGenRequest(
                prompt = request.prompt,
                model = request.model ?: "dall-e-3",
                size = request.size,
                quality = request.quality,
                style = request.style,
                n = request.n,
                response_format = request.responseFormat
            )
            val response = service.generate("Bearer $apiKey", dtoRequest)
            Result.success(toDomainResponse(response))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getSupportedModels(): List<String> = listOf("dall-e-2", "dall-e-3", "gpt-image-1")

    private fun toDomainResponse(response: DtoImageGenResponse): ImageGenResponse = ImageGenResponse(
        images = response.data.map { dto ->
            ImageGenImage(url = dto.url, b64Json = dto.b64_json, revisedPrompt = dto.revised_prompt)
        },
        provider = providerId,
        model = response.data.firstOrNull()?.revised_prompt?.let { "" } ?: "dall-e-3"
    )

    interface OpenAIImageApi {
        @POST("images/generations")
        suspend fun generate(
            @Header("Authorization") auth: String,
            @Body request: DtoImageGenRequest
        ): DtoImageGenResponse
    }
}

// DTOs für OpenAI Image API
package com.begleiter.chat.data.remote.ai.dto

import kotlinx.serialization.Serializable

@Serializable
data class ImageGenRequest(
    val prompt: String,
    val model: String? = null,
    val size: String? = null,
    val quality: String? = null,
    val style: String? = null,
    val n: Int? = null,
    val response_format: String? = null
)

@Serializable
data class ImageGenResponse(
    val created: Long,
    val data: List<ImageGenData>
)

@Serializable
data class ImageGenData(
    val url: String?,
    val b64_json: String?,
    val revised_prompt: String?
)