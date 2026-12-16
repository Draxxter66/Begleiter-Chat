package com.begleiter.chat.core.repository

import com.begleiter.chat.core.database.entity.TagEntity
import kotlinx.coroutines.flow.Flow

interface TagRepository {

    suspend fun insertAll(tags: List<TagEntity>)

    suspend fun insert(tag: TagEntity)

    suspend fun insertCrossRefs(crossRefs: List<com.begleiter.chat.core.database.entity.MessageTagCrossRef>)

    suspend fun update(tag: TagEntity)

    fun getById(id: String): Flow<TagEntity?>

    fun getByName(name: String): Flow<TagEntity?>

    fun getAll(): Flow<List<TagEntity>>

    fun getBySource(source: String): Flow<List<TagEntity>>

    fun search(query: String): Flow<List<TagEntity>>

    suspend fun getTopTags(limit: Int): List<TagEntity>

    suspend fun getTagsForMessage(messageId: String): List<TagEntity>

    suspend fun getTagsWithUsageCount(): List<TagEntity>

    suspend fun deleteCrossRefsForMessage(messageId: String)

    suspend fun delete(id: String)

    suspend fun incrementUsageCount(id: String)

    suspend fun decrementUsageCount(id: String)

    // Upsert tag by name, returns the tag entity
    suspend fun upsertTag(name: String, source: com.begleiter.chat.core.model.TagSource): TagEntity
}