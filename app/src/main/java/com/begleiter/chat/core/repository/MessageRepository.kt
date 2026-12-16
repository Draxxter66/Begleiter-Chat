package com.begleiter.chat.core.repository

import androidx.paging.PagingSource
import com.begleiter.chat.core.database.entity.MessageEntity
import kotlinx.coroutines.flow.Flow

interface MessageRepository {

    suspend fun insertAll(messages: List<MessageEntity>)

    suspend fun insert(message: MessageEntity)

    suspend fun update(message: MessageEntity)

    fun getMessagesByConversation(conversationId: String): Flow<List<MessageEntity>>

    fun getMessagesPaged(conversationId: String): PagingSource<Int, MessageEntity>

    fun getById(id: String): Flow<MessageEntity?>

    suspend fun getUnreadCount(conversationId: String): Int

    suspend fun markAllRead(conversationId: String)

    suspend fun getLastMessage(conversationId: String): MessageEntity?

    suspend fun getLastUserMessage(): MessageEntity?

    suspend fun getLastUserMessageTimestamp(): Long?

    suspend fun getRecentUserMessages(conversationId: String, limit: Int): List<MessageEntity>

    suspend fun getRecentProactiveMessages(limit: Int): List<MessageEntity>

    suspend fun getLastProactiveMessageTimestamp(): Long?

    fun searchMessages(conversationId: String, query: String): Flow<List<MessageEntity>>

    suspend fun deleteByConversation(conversationId: String)

    suspend fun getMessagesByConversation(conversationId: String): List<MessageEntity>

    suspend fun getRecentUserMessages(conversationId: String, limit: Int): List<MessageEntity>

    suspend fun deleteOldMessages(beforeTimestamp: Long): Int

    suspend fun getAllMessages(
        includeProactive: Boolean = true,
        includeImages: Boolean = true
    ): List<MessageEntity>
}