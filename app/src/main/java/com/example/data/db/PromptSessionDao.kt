package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.PromptSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PromptSessionDao {

  @Query("SELECT * FROM prompt_sessions ORDER BY updatedAt DESC, id DESC")
  fun observeAllSessions(): Flow<List<PromptSessionEntity>>

  @Query("SELECT * FROM prompt_sessions WHERE jobType = :jobType ORDER BY updatedAt DESC, id DESC")
  fun observeSessionsByMode(jobType: String): Flow<List<PromptSessionEntity>>

  @Query("SELECT * FROM prompt_sessions ORDER BY updatedAt DESC, id DESC")
  suspend fun getAllSessionsOnce(): List<PromptSessionEntity>

  @Query("SELECT * FROM prompt_sessions ORDER BY updatedAt DESC, id DESC LIMIT 1")
  suspend fun getLatestSession(): PromptSessionEntity?

  @Query("SELECT * FROM prompt_sessions WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): PromptSessionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSession(session: PromptSessionEntity): Long

  @Update
  suspend fun updateSession(session: PromptSessionEntity)

  @Query("UPDATE prompt_sessions SET title = :title, updatedAt = :updatedAt WHERE id = :id")
  suspend fun renameSession(id: Long, title: String, updatedAt: Long)

  @Query("DELETE FROM prompt_sessions WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM prompt_sessions")
  suspend fun clearAllSessions()
}
