package com.begleiter.chat.core.repository

import com.begleiter.chat.domain.model.ImageGenRequest
import com.begleiter.chat.domain.model.ImageGenResponse

interface ImageGenerationRepository {
    suspend fun generate(request: ImageGenRequest): Result<ImageGenResponse>
    fun getSupportedModels(provider: String): List<String>
    val availableProviders: List<String>
}