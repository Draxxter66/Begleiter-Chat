package com.begleiter.chat.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.begleiter.chat.core.model.TagSource
import kotlinx.serialization.Serializable

@Entity(
    tableName = "tags",
    indices = [Index("name", unique = true), Index("source"), Index("usageCount")]
)
@Serializable
data class TagEntity(
    @PrimaryKey val id: String,
    val name: String,
    val source: TagSource = TagSource.MANUAL,
    val createdAt: Long = System.currentTimeMillis(),
    val usageCount: Int = 1
)