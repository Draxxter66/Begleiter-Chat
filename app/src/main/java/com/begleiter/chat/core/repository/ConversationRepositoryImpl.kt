package com.begleiter.chat.core.repository

import com.begleiter.chat.core.database.dao.ConversationDao
import com.begleiter.chat.core.database.entity.ConversationEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConversationRepositoryImpl @Inject constructor(
    private val conversationDao: ConversationDao
) : ConversationRepository {

    override suspend fun insertAll(conversations: List<ConversationEntity>) = conversationDao.insertAll(conversations)

    override suspend fun insert(conversation: ConversationEntity) = conversationDao.insert(conversation)

    override suspend fun update(conversation: ConversationEntity) = conversationDao.update(conversation)

    override fun getById(id: String) = conversationDao.getById(id)

    override fun getAllActive() = conversationDao.getAllActive()

    override fun getAllActivePaged() = conversationDao.getAllActivePaged()

    override fun getAllArchived() = conversationDao.getAllArchived()

    override suspend fun getMostRecent() = conversationDao.getMostRecent()

    override suspend fun incrementMessageCount(id: String, now: Long) = conversationDao.incrementMessageCount(id, now)

    override suspend fun setMessageCount(id: String, count: Int, now: Long) = conversationDao.setMessageCount(id, count, now)

    override suspend fun updateTitle(id: String, title: String, now: Long) = conversationDao.updateTitle(id, title, now)

    override suspend fun setArchived(id: String, archived: Boolean) = conversationDao.setArchived(id, archived)

    override suspend fun delete(id: String) = conversationDao.delete(id)
}