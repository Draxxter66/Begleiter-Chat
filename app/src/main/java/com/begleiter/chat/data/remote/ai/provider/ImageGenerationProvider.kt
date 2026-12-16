package com.begleiter.chat.data.remote.ai.provider

import com.begleiter.chat.core.repository.ImageGenerationRepository
import com.begleiter.chat.domain.model.ImageGenRequest
import com.begleiter.chat.domain.model.ImageGenResponse

interface ImageGenerationProvider {
    val providerId: String
    suspend fun generate(request: ImageGenRequest): Result<ImageGenResponse>
    fun getSupportedModels(): List<String>
}