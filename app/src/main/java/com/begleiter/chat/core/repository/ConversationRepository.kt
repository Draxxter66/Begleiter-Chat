package com.begleiter.chat.core.repository

import androidx.paging.PagingSource
import com.begleiter.chat.core.database.entity.ConversationEntity
import kotlinx.coroutines.flow.Flow

interface ConversationRepository {

    suspend fun insertAll(conversations: List<ConversationEntity>)

    suspend fun insert(conversation: ConversationEntity)

    suspend fun update(conversation: ConversationEntity)

    fun getById(id: String): Flow<ConversationEntity?>

    fun getAllActive(): Flow<List<ConversationEntity>>

    fun getAllActivePaged(): PagingSource<Int, ConversationEntity>

    fun getAllArchived(): Flow<List<ConversationEntity>>

    suspend fun getMostRecent(): ConversationEntity?

    suspend fun incrementMessageCount(id: String, now: Long)

    suspend fun setMessageCount(id: String, count: Int, now: Long)

    suspend fun updateTitle(id: String, title: String, now: Long)

    suspend fun setArchived(id: String, archived: Boolean)

    suspend fun delete(id: String)
}