package com.begleiter.chat.data.remote.ai

import com.begleiter.chat.core.repository.ImageGenerationRepository
import com.begleiter.chat.data.remote.ai.provider.ImageGenerationProvider
import com.begleiter.chat.data.remote.ai.provider.OpenAIImageGenProvider
import com.begleiter.chat.data.remote.ai.provider.StabilityImageGenProvider
import com.begleiter.chat.domain.model.ImageGenRequest
import com.begleiter.chat.domain.model.ImageGenResponse
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImageGenerationRepositoryImpl @Inject constructor(
    private val openAIProvider: OpenAIImageGenProvider,
    private val stabilityProvider: StabilityImageGenProvider
) : ImageGenerationRepository {

    private val providersMap = mapOf(
        "openai" to openAIProvider,
        "stability" to stabilityProvider
    )

    override suspend fun generate(request: ImageGenRequest): Result<ImageGenResponse> {
        val providerId = request.provider ?: "openai"
        val provider = providersMap[providerId]
            ?: return Result.failure(IllegalArgumentException("Unknown provider: $providerId"))
        return provider.generate(request)
    }

    override fun getSupportedModels(provider: String): List<String> {
        return providersMap[provider]?.getSupportedModels() ?: emptyList()
    }

    override val availableProviders: List<String> = providersMap.keys.toList()
}