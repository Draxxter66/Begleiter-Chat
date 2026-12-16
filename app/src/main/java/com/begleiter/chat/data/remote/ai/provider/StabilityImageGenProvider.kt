package com.begleiter.chat.data.remote.ai.provider

import com.begleiter.chat.domain.model.ImageGenRequest
import com.begleiter.chat.domain.model.ImageGenResponse
import com.begleiter.chat.domain.model.ImageGenImage
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.MediaType.Companion.toMediaType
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
class StabilityImageGenProvider @Inject constructor(
    @Named("StabilityBaseUrl") private val baseUrl: String,
    @Named("StabilityApiKey") private val apiKey: String
) : ImageGenerationProvider {

    override val providerId = "stability"

    private val service = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(StabilityImageApi::class.java)

    override suspend fun generate(request: ImageGenRequest): Result<ImageGenResponse> {
        return try {
            val dtoRequest = StabilityImageGenRequest(
                prompt = request.prompt,
                model = request.model ?: "stable-diffusion-xl-1024-v1-0",
                width = request.size.split("x")[0].toIntOrNull() ?: 1024,
                height = request.size.split("x")[1].toIntOrNull() ?: 1024,
                samples = request.n,
                cfg_scale = 7.0,
                steps = 30
            )
            val response = service.generate("Bearer $apiKey", dtoRequest)
            Result.success(toDomainResponse(response))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getSupportedModels(): List<String> = listOf(
        "stable-diffusion-xl-1024-v1-0",
        "stable-diffusion-v1-6",
        "stable-diffusion-512-v2-1",
        "sdxl-beta-v2-2-2"
    )

    private fun toDomainResponse(response: StabilityImageGenResponse): ImageGenResponse = ImageGenResponse(
        images = response.artifacts.map { artifact ->
            ImageGenImage(
                url = null,
                b64Json = artifact.base64,
                revisedPrompt = null
            )
        },
        provider = providerId,
        model = "stable-diffusion"
    )

    interface StabilityImageApi {
        @POST("v1/generation/{model}/text-to-image")
        suspend fun generate(
            @Header("Authorization") auth: String,
            @Header("Accept") accept: String = "application/json",
            @Body request: StabilityImageGenRequest
        ): StabilityImageGenResponse
    }
}

@Serializable
data class StabilityImageGenRequest(
    val prompt: String,
    val model: String,
    val width: Int,
    val height: Int,
    val samples: Int? = null,
    val cfg_scale: Double? = null,
    val steps: Int? = null
)

@Serializable
data class StabilityImageGenResponse(
    val artifacts: List<StabilityArtifact>
)

@Serializable
data class StabilityArtifact(
    val base64: String,
    val seed: Long,
    @SerialName("finish_reason") val finishReason: String? = null
)