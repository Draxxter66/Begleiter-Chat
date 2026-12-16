package com.begleiter.chat.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.begleiter.chat.core.database.dao.CompanionConfigDao
import com.begleiter.chat.core.database.dao.ConversationDao
import com.begleiter.chat.core.database.dao.MessageDao
import com.begleiter.chat.core.database.dao.TagDao
import com.begleiter.chat.core.database.entity.CompanionConfigEntity
import com.begleiter.chat.core.database.entity.ConversationEntity
import com.begleiter.chat.core.database.entity.MessageEntity
import com.begleiter.chat.core.database.entity.MessageTagCrossRef
import com.begleiter.chat.core.database.entity.TagEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        MessageEntity::class,
        ConversationEntity::class,
        TagEntity::class,
        MessageTagCrossRef::class,
        CompanionConfigEntity::class
    ],
    version = 1,
    exportSchema = false,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class BegleiterDatabase : RoomDatabase() {

    abstract fun messageDao(): MessageDao
    abstract fun conversationDao(): ConversationDao
    abstract fun tagDao(): TagDao
    abstract fun companionConfigDao(): CompanionConfigDao

    companion object {
        @Volatile private var INSTANCE: BegleiterDatabase? = null

        fun getDatabase(context: Context): BegleiterDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BegleiterDatabase::class.java,
                    "begleiter.db"
                )
                    .addCallback(DatabaseCallback())
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    // Create FTS5 virtual table for full-text search
                    db.execSQL("""
                        CREATE VIRTUAL TABLE IF NOT EXISTS messages_fts USING fts5(
                            id UNINDEXED,
                            content,
                            conversationId UNINDEXED,
                            content='messages',
                            content_rowid='rowid',
                            tokenize='porter unicode61'
                        );
                    """.trimIndent())

                    // Triggers to keep FTS in sync
                    db.execSQL("""
                        CREATE TRIGGER IF NOT EXISTS messages_ai AFTER INSERT ON messages BEGIN
                            INSERT INTO messages_fts(rowid, id, content, conversationId)
                            VALUES (new.rowid, new.id, new.content, new.conversationId);
                        END;
                    """.trimIndent())

                    db.execSQL("""
                        CREATE TRIGGER IF NOT EXISTS messages_ad AFTER DELETE ON messages BEGIN
                            INSERT INTO messages_fts(messages_fts, rowid, id, content, conversationId)
                            VALUES ('delete', old.rowid, old.id, old.content, old.conversationId);
                        END;
                    """.trimIndent())

                    db.execSQL("""
                        CREATE TRIGGER IF NOT EXISTS messages_au AFTER UPDATE ON messages BEGIN
                            INSERT INTO messages_fts(messages_fts, rowid, id, content, conversationId)
                            VALUES ('delete', old.rowid, old.id, old.content, old.conversationId);
                            INSERT INTO messages_fts(rowid, id, content, conversationId)
                            VALUES (new.rowid, new.id, new.content, new.conversationId);
                        END;
                    """.trimIndent())

                    // Insert default companion config if not exists
                    db.execSQL("""
                        INSERT OR IGNORE INTO companion_configs (id, name, systemPrompt, modelId, baseUrl, apiKeyEncrypted, temperature, maxTokens, topP, presencePenalty, frequencyPenalty, proactiveEnabled, proactiveIntervalMinutes, proactiveTriggers, proactiveQuietHoursStart, proactiveQuietHoursEnd, proactiveMaxPerDay, imageGenProvider, imageGenModel, memoryWindowMessages, memoryWindowTokens, autoTagEnabled, language, updatedAt)
                        VALUES ('default', 'Begleiter', 'Du bist ein hilfreicher, freundlicher KI-Begleiter. Du sprichst Deutsch und bist 24/7 für den Nutzer da.', 'gpt-4o-mini', 'https://api.openai.com/v1', '', 0.7, 4096, 1.0, 0.0, 0.0, 1, 30, '[]', '22:00', '07:00', 10, 'openai', 'dall-e-3', 50, 8000, 1, 'de', ${System.currentTimeMillis()});
                    """.trimIndent())
                }
            }
        }
    }
}