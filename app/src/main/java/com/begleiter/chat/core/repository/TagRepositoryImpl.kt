package com.begleiter.chat.core.repository

import com.begleiter.chat.core.database.dao.TagDao
import com.begleiter.chat.core.database.entity.MessageTagCrossRef
import com.begleiter.chat.core.database.entity.TagEntity
import com.begleiter.chat.core.model.TagSource
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TagRepositoryImpl @Inject constructor(
    private val tagDao: TagDao
) : TagRepository {

    override suspend fun insertAll(tags: List<TagEntity>) = tagDao.insertAll(tags)

    override suspend fun insert(tag: TagEntity) = tagDao.insert(tag)

    override suspend fun insertCrossRefs(crossRefs: List<MessageTagCrossRef>) = tagDao.insertCrossRefs(crossRefs)

    override suspend fun update(tag: TagEntity) = tagDao.update(tag)

    override fun getById(id: String) = tagDao.getById(id)

    override fun getByName(name: String) = tagDao.getByName(name)

    override fun getAll() = tagDao.getAll()

    override fun getBySource(source: String) = tagDao.getBySource(source)

    override fun search(query: String) = tagDao.search("%$query%")

    override suspend fun getTopTags(limit: Int) = tagDao.getTopTags(limit)

    override suspend fun getTagsForMessage(messageId: String) = tagDao.getTagsForMessage(messageId)

    override suspend fun getTagsWithUsageCount() = tagDao.getTagsWithUsageCount()

    override suspend fun deleteCrossRefsForMessage(messageId: String) = tagDao.deleteCrossRefsForMessage(messageId)

    override suspend fun delete(id: String) = tagDao.delete(id)

    override suspend fun incrementUsageCount(id: String) = tagDao.incrementUsageCount(id)

    override suspend fun decrementUsageCount(id: String) = tagDao.decrementUsageCount(id)

    override suspend fun upsertTag(name: String, source: TagSource): TagEntity {
        val existing = tagDao.getByName(name).firstOrNull()
        return if (existing != null) {
            val updated = existing.copy(
                source = if (existing.source == TagSource.MANUAL) source else existing.source,
                usageCount = existing.usageCount + 1
            )
            tagDao.update(updated)
            tagDao.incrementUsageCount(existing.id)
            updated
        } else {
            val newTag = TagEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                source = source,
                usageCount = 1
            )
            tagDao.insert(newTag)
            newTag
        }
    }
}