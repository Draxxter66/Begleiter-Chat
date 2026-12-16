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