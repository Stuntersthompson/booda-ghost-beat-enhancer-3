package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.CustomSequencerPresetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomSequencerPresetDao {

  @Query("SELECT * FROM custom_sequencer_presets ORDER BY updatedAt DESC, id DESC")
  fun observeAllPresets(): Flow<List<CustomSequencerPresetEntity>>

  @Query("SELECT * FROM custom_sequencer_presets ORDER BY updatedAt DESC, id DESC")
  suspend fun getAllOnce(): List<CustomSequencerPresetEntity>

  @Query("SELECT * FROM custom_sequencer_presets WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): CustomSequencerPresetEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPreset(entity: CustomSequencerPresetEntity): Long

  @Query("DELETE FROM custom_sequencer_presets WHERE id = :id")
  suspend fun deleteById(id: Long)
}
