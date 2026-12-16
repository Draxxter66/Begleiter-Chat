package com.begleiter.chat.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ImageGenRequest(
    val prompt: String,
    val model: String? = null,
    val size: String = "1024x1024",
    val quality: String = "standard",
    val style: String? = null,
    val n: Int = 1,
    val responseFormat: String = "url",
    val provider: String? = null
)

@Serializable
data class ImageGenResponse(
    val images: List<ImageGenImage>,
    val provider: String,
    val model: String
)

@Serializable
data class ImageGenImage(
    val url: String?,
    val b64Json: String?,
    val revisedPrompt: String?
)