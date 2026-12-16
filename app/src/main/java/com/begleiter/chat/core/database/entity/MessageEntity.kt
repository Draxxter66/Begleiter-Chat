package com.begleiter.chat.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.begleiter.chat.core.model.MessageRole
import kotlinx.serialization.Serializable

@Entity(
    tableName = "messages",
    indices = [
        Index("conversationId"),
        Index("timestamp"),
        Index("isProactive"),
        Index("isRead")
    ]
)
@Serializable
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: MessageRole,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val isProactive: Boolean = false,
    val metadata: String? = null,
    val tagIds: String = "[]" // JSON array of tag IDs
)