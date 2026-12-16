package com.begleiter.chat.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.begleiter.chat.core.database.entity.MessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<MessageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: MessageEntity)

    @Update
    suspend fun update(message: MessageEntity)

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun getMessagesByConversation(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp DESC")
    fun getMessagesPaged(conversationId: String): PagingSource<Int, MessageEntity>

    @Query("SELECT * FROM messages WHERE id = :id")
    fun getById(id: String): Flow<MessageEntity?>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId AND isRead = 0")
    suspend fun getUnreadCount(conversationId: String): Int

    @Query("UPDATE messages SET isRead = 1 WHERE conversationId = :conversationId")
    suspend fun markAllRead(conversationId: String)

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastMessage(conversationId: String): MessageEntity?

    @Query("SELECT * FROM messages WHERE role = 'USER' ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastUserMessage(): MessageEntity?

    @Query("SELECT timestamp FROM messages WHERE role = 'USER' ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastUserMessageTimestamp(): Long?

    // Volltextsuche (LIKE-basiert, keine FTS5-Virtualtable nötig)
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId AND content LIKE '%' || :query || '%' ORDER BY timestamp DESC LIMIT 20")
    fun searchMessages(conversationId: String, query: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE role = 'USER' AND conversationId = :conversationId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentUserMessages(conversationId: String, limit: Int): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE isProactive = 1 ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentProactiveMessages(limit: Int): List<MessageEntity>

    @Query("SELECT timestamp FROM messages WHERE isProactive = 1 ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastProactiveMessageTimestamp(): Long?

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteByConversation(conversationId: String)

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp DESC")
    suspend fun getMessagesByConversation(conversationId: String): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId AND role = 'USER' ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentUserMessages(conversationId: String, limit: Int): List<MessageEntity>

    @Query("DELETE FROM messages WHERE timestamp < :beforeTimestamp")
    suspend fun deleteOldMessages(beforeTimestamp: Long): Int

    @Query("SELECT * FROM messages ORDER BY timestamp DESC")
    suspend fun getAllMessages(includeProactive: Boolean, includeImages: Boolean): List<MessageEntity>
}