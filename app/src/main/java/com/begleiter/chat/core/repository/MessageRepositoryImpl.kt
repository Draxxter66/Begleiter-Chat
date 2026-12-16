package com.begleiter.chat.core.repository

import com.begleiter.chat.core.database.dao.MessageDao
import com.begleiter.chat.core.database.entity.MessageEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessageRepositoryImpl @Inject constructor(
    private val messageDao: MessageDao
) : MessageRepository {

    override suspend fun insertAll(messages: List<MessageEntity>) = messageDao.insertAll(messages)

    override suspend fun insert(message: MessageEntity) = messageDao.insert(message)

    override suspend fun update(message: MessageEntity) = messageDao.update(message)

    override fun getMessagesByConversation(conversationId: String) = messageDao.getMessagesByConversation(conversationId)

    override fun getMessagesPaged(conversationId: String) = messageDao.getMessagesPaged(conversationId)

    override fun getById(id: String) = messageDao.getById(id)

    override suspend fun getUnreadCount(conversationId: String) = messageDao.getUnreadCount(conversationId)

    override suspend fun markAllRead(conversationId: String) = messageDao.markAllRead(conversationId)

    override suspend fun getLastMessage(conversationId: String) = messageDao.getLastMessage(conversationId)

    override suspend fun getLastUserMessage() = messageDao.getLastUserMessage()

    override suspend fun getLastUserMessageTimestamp() = messageDao.getLastUserMessageTimestamp()

    override suspend fun getRecentUserMessages(conversationId: String, limit: Int) = messageDao.getRecentUserMessages(conversationId, limit)

    override suspend fun getRecentProactiveMessages(limit: Int) = messageDao.getRecentProactiveMessages(limit)

    override suspend fun getLastProactiveMessageTimestamp() = messageDao.getLastProactiveMessageTimestamp()

    override fun searchMessages(conversationId: String, query: String) = messageDao.searchMessages(conversationId, query)

    override suspend fun deleteByConversation(conversationId: String) = messageDao.deleteByConversation(conversationId)

    override suspend fun deleteOldMessages(beforeTimestamp: Long) = messageDao.deleteOldMessages(beforeTimestamp)

    override suspend fun getMessagesByConversation(conversationId: String) =
        messageDao.getMessagesByConversation(conversationId)

    override suspend fun getRecentUserMessages(conversationId: String, limit: Int) =
        messageDao.getRecentUserMessages(conversationId, limit)

    override suspend fun getAllMessages(
        includeProactive: Boolean = true,
        includeImages: Boolean = true
    ) = messageDao.getAllMessages(includeProactive, includeImages)
}