package com.begleiter.chat.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.begleiter.chat.core.database.entity.CompanionConfigEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CompanionConfigDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(config: CompanionConfigEntity)

    @Update
    suspend fun update(config: CompanionConfigEntity)

    @Query("SELECT * FROM companion_configs WHERE id = :id")
    fun getById(id: String): Flow<CompanionConfigEntity?>

    @Query("SELECT * FROM companion_configs WHERE id = 'default'")
    fun getDefault(): Flow<CompanionConfigEntity?>

    @Query("SELECT * FROM companion_configs WHERE id = 'default'")
    suspend fun getDefaultOnce(): CompanionConfigEntity?

    @Query("DELETE FROM companion_configs WHERE id = :id")
    suspend fun delete(id: String)
}