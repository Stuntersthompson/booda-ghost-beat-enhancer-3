package com.example.data.repository

import com.example.data.db.CustomSequencerPresetDao
import com.example.data.model.CustomSequencerPresetEntity
import com.example.data.model.SequencerGenrePreset
import com.example.data.model.SequencerLaneType
import com.example.data.model.TrackSequencerSection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CustomSequencerPresetRepository(private val dao: CustomSequencerPresetDao) {

  val allCustomEntities: Flow<List<CustomSequencerPresetEntity>> = dao.observeAllPresets()

  val allCustomPresets: Flow<List<SequencerGenrePreset>> = dao.observeAllPresets()
    .map { rows -> rows.map { it.toSequencerGenrePreset() } }

  suspend fun getAllOnce(): List<CustomSequencerPresetEntity> = dao.getAllOnce()

  suspend fun saveCustomPreset(
    name: String,
    category: String,
    bpm: Int,
    activeLane: String,
    sections: List<TrackSequencerSection>,
    laneAssignments: Map<SequencerLaneType, SequencerGenrePreset>,
    stylePrompt: String,
    excludeText: String,
    nowMs: Long = System.currentTimeMillis()
  ): CustomSequencerPresetEntity {
    val built = CustomSequencerPresetEntity.buildFromWorkspace(
      name = name,
      category = category,
      bpm = bpm,
      activeLane = activeLane,
      sections = sections,
      laneAssignments = laneAssignments,
      stylePrompt = stylePrompt,
      excludeText = excludeText,
      nowMs = nowMs
    )
    val rowId = dao.insertPreset(built)
    return built.copy(id = rowId)
  }

  suspend fun deleteById(id: Long) {
    if (id > 0L) {
      dao.deleteById(id)
    }
  }

  suspend fun restore(entity: CustomSequencerPresetEntity): Long {
    return dao.insertPreset(entity.copy(id = 0L))
  }

  suspend fun getById(id: Long): CustomSequencerPresetEntity? = dao.getById(id)
}
