package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.round

/**
 * Repository managing persistent studio and visualizer preferences.
 * Uses Android SharedPreferences for fast synchronous startup and persistent storage across restarts.
 */
class StudioPreferencesRepository(context: Context) {

  private val prefs: SharedPreferences =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _visualizerSensitivity = MutableStateFlow(
    prefs.getFloat(KEY_VISUALIZER_SENSITIVITY, DEFAULT_SENSITIVITY)
      .coerceIn(MIN_SENSITIVITY, MAX_SENSITIVITY)
  )
  val visualizerSensitivity: StateFlow<Float> = _visualizerSensitivity.asStateFlow()

  private val _peakHoldEnabled = MutableStateFlow(
    prefs.getBoolean(KEY_PEAK_HOLD_ENABLED, DEFAULT_PEAK_HOLD_ENABLED)
  )
  val peakHoldEnabled: StateFlow<Boolean> = _peakHoldEnabled.asStateFlow()

  private val _favoriteStructureIds = MutableStateFlow(
    prefs.getStringSet(KEY_FAVORITE_STRUCTURE_IDS, emptySet())?.toSet() ?: emptySet()
  )
  val favoriteStructureIds: StateFlow<Set<String>> = _favoriteStructureIds.asStateFlow()

  private val _favoriteStyleIds = MutableStateFlow(
    prefs.getStringSet(KEY_FAVORITE_STYLE_IDS, emptySet())?.toSet() ?: emptySet()
  )
  val favoriteStyleIds: StateFlow<Set<String>> = _favoriteStyleIds.asStateFlow()

  fun setVisualizerSensitivity(multiplier: Float) {
    val clamped = multiplier.coerceIn(MIN_SENSITIVITY, MAX_SENSITIVITY)
    _visualizerSensitivity.value = clamped
    prefs.edit().putFloat(KEY_VISUALIZER_SENSITIVITY, clamped).apply()
  }

  fun resetVisualizerSensitivity() {
    setVisualizerSensitivity(DEFAULT_SENSITIVITY)
  }

  fun setPeakHoldEnabled(enabled: Boolean) {
    _peakHoldEnabled.value = enabled
    prefs.edit().putBoolean(KEY_PEAK_HOLD_ENABLED, enabled).apply()
  }

  fun toggleFavoriteStructure(id: String): Boolean {
    val current = _favoriteStructureIds.value.toMutableSet()
    val added = if (current.contains(id)) {
      current.remove(id)
      false
    } else {
      current.add(id)
      true
    }
    _favoriteStructureIds.value = current
    prefs.edit().putStringSet(KEY_FAVORITE_STRUCTURE_IDS, current).apply()
    return added
  }

  fun setFavoriteStructures(ids: Set<String>) {
    val copy = ids.toSet()
    _favoriteStructureIds.value = copy
    prefs.edit().putStringSet(KEY_FAVORITE_STRUCTURE_IDS, copy).apply()
  }

  fun toggleFavoriteStyle(id: String): Boolean {
    val current = _favoriteStyleIds.value.toMutableSet()
    val added = if (current.contains(id)) {
      current.remove(id)
      false
    } else {
      current.add(id)
      true
    }
    _favoriteStyleIds.value = current
    prefs.edit().putStringSet(KEY_FAVORITE_STYLE_IDS, current).apply()
    return added
  }

  fun setFavoriteStyles(ids: Set<String>) {
    val copy = ids.toSet()
    _favoriteStyleIds.value = copy
    prefs.edit().putStringSet(KEY_FAVORITE_STYLE_IDS, copy).apply()
  }

  fun getSavedSequencerSectionsJson(): String? =
    prefs.getString(KEY_SEQUENCER_SECTIONS_JSON, null)

  fun setSavedSequencerSectionsJson(json: String?) {
    prefs.edit().apply {
      if (json.isNullOrBlank()) remove(KEY_SEQUENCER_SECTIONS_JSON)
      else putString(KEY_SEQUENCER_SECTIONS_JSON, json)
    }.apply()
  }

  fun getSavedSequencerLaneAssignmentsJson(): String? =
    prefs.getString(KEY_SEQUENCER_LANES_JSON, null)

  fun setSavedSequencerLaneAssignmentsJson(json: String?) {
    prefs.edit().apply {
      if (json.isNullOrBlank()) remove(KEY_SEQUENCER_LANES_JSON)
      else putString(KEY_SEQUENCER_LANES_JSON, json)
    }.apply()
  }

  fun getSavedSyncedBpm(): Int? {
    val raw = prefs.getInt(KEY_SYNCED_BPM, -1)
    return raw.takeIf { it in 40..240 }
  }

  fun setSavedSyncedBpm(bpm: Int?) {
    prefs.edit().apply {
      if (bpm == null || bpm !in 40..240) remove(KEY_SYNCED_BPM)
      else putInt(KEY_SYNCED_BPM, bpm)
    }.apply()
  }

  fun getSavedSyncedKey(): String? =
    prefs.getString(KEY_SYNCED_KEY, null)?.takeIf { it.isNotBlank() }

  fun setSavedSyncedKey(keyName: String?) {
    val clean = keyName?.trim()?.takeIf { it.isNotEmpty() && !it.equals("Unread", ignoreCase = true) }
    prefs.edit().apply {
      if (clean == null) remove(KEY_SYNCED_KEY)
      else putString(KEY_SYNCED_KEY, clean)
    }.apply()
  }

  companion object {
    const val PREFS_NAME = "booda_studio_preferences"
    const val KEY_VISUALIZER_SENSITIVITY = "visualizer_sensitivity"
    const val KEY_PEAK_HOLD_ENABLED = "peak_hold_enabled"
    const val KEY_FAVORITE_STRUCTURE_IDS = "favorite_structure_ids"
    const val KEY_FAVORITE_STYLE_IDS = "favorite_style_ids"
    const val KEY_SEQUENCER_SECTIONS_JSON = "sequencer_sections_json"
    const val KEY_SEQUENCER_LANES_JSON = "sequencer_lanes_json"
    const val KEY_SYNCED_BPM = "sequencer_synced_bpm"
    const val KEY_SYNCED_KEY = "sequencer_synced_key"
    const val MIN_SENSITIVITY = 0.25f
    const val MAX_SENSITIVITY = 4.0f
    const val SENSITIVITY_STEP = 0.05f
    const val SENSITIVITY_SLIDER_STEPS = 74 // (4.0 - 0.25) / 0.05 = 75 intervals -> 74 intermediate stops
    const val DEFAULT_SENSITIVITY = 1.0f
    const val DEFAULT_PEAK_HOLD_ENABLED = true

    fun snapSensitivityStep(raw: Float): Float {
      val clamped = raw.coerceIn(MIN_SENSITIVITY, MAX_SENSITIVITY)
      val stepped = round((clamped - MIN_SENSITIVITY) / SENSITIVITY_STEP) * SENSITIVITY_STEP + MIN_SENSITIVITY
      return (round(stepped * 100f) / 100f).coerceIn(MIN_SENSITIVITY, MAX_SENSITIVITY)
    }
  }
}
