package com.begleiter.chat.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.begleiter.chat.core.database.entity.MessageTagCrossRef
import com.begleiter.chat.core.database.entity.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tags: List<TagEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: TagEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRefs(crossRefs: List<MessageTagCrossRef>)

    @Update
    suspend fun update(tag: TagEntity)

    @Query("SELECT * FROM tags WHERE id = :id")
    fun getById(id: String): Flow<TagEntity?>

    @Query("SELECT * FROM tags WHERE name = :name")
    fun getByName(name: String): Flow<TagEntity?>

    @Query("SELECT * FROM tags ORDER BY usageCount DESC, name ASC")
    fun getAll(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE source = :source ORDER BY usageCount DESC")
    fun getBySource(source: String): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE name LIKE :query ORDER BY usageCount DESC LIMIT 20")
    fun search(query: String): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY usageCount DESC LIMIT :limit")
    suspend fun getTopTags(limit: Int): List<TagEntity>

    @Query("SELECT t.* FROM tags t INNER JOIN message_tags mt ON t.id = mt.tagId WHERE mt.messageId = :messageId")
    suspend fun getTagsForMessage(messageId: String): List<TagEntity>

    @Query("SELECT t.*, COUNT(mt.messageId) as usageCount FROM tags t LEFT JOIN message_tags mt ON t.id = mt.tagId GROUP BY t.id ORDER BY usageCount DESC")
    suspend fun getTagsWithUsageCount(): List<TagEntity>

    @Query("DELETE FROM message_tags WHERE messageId = :messageId")
    suspend fun deleteCrossRefsForMessage(messageId: String)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE tags SET usageCount = usageCount + 1 WHERE id = :id")
    suspend fun incrementUsageCount(id: String)

    @Query("UPDATE tags SET usageCount = usageCount - 1 WHERE id = :id AND usageCount > 0")
    suspend fun decrementUsageCount(id: String)
}