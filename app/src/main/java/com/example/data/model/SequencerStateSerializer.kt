package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure JSON serializer/deserializer for persisting the active 16-section Track Sequencer layout
 * and 4-lane genre preset stack across cold app restarts.
 */
object SequencerStateSerializer {

  fun serializeSections(sections: List<TrackSequencerSection>): String {
    val arr = JSONArray()
    sections.forEach { sec ->
      val obj = JSONObject().apply {
        put("id", sec.id)
        put("isEnabled", sec.isEnabled)
        put("barLength", sec.barLength.coerceIn(2, 16))
        put("basePreserveCue", sec.basePreserveCue)
        put("baseOriginalCue", sec.baseOriginalCue)
        put("fills", JSONArray(sec.selectedFills.map { it.name }))
        put("transitions", JSONArray(sec.selectedTransitions.map { it.name }))
      }
      arr.put(obj)
    }
    return arr.toString()
  }

  fun deserializeSections(json: String?): List<TrackSequencerSection> {
    val defaults = TrackSequencerEngine.default16Sections()
    if (json.isNullOrBlank()) return defaults
    return try {
      val arr = JSONArray(json)
      if (arr.length() == 0) return defaults
      val defaultById = defaults.associateBy { it.id }
      val restored = mutableListOf<TrackSequencerSection>()
      val seenIds = mutableSetOf<String>()

      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val id = obj.optString("id", "").trim()
        val template = defaultById[id] ?: continue
        if (!seenIds.add(id)) continue

        val fillsArr = obj.optJSONArray("fills")
        val fills = buildSet {
          if (fillsArr != null) {
            for (j in 0 until fillsArr.length()) {
              val name = fillsArr.optString(j, "")
              DrumFillOption.entries.firstOrNull { it.name == name }?.let { add(it) }
            }
          }
        }

        val transArr = obj.optJSONArray("transitions")
        val transitions = buildSet {
          if (transArr != null) {
            for (j in 0 until transArr.length()) {
              val name = transArr.optString(j, "")
              TransitionOption.entries.firstOrNull { it.name == name }?.let { add(it) }
            }
          }
        }

        val preserveCue = obj.optString("basePreserveCue", template.basePreserveCue)
          .ifBlank { template.basePreserveCue }
        val originalCue = obj.optString("baseOriginalCue", template.baseOriginalCue)
          .ifBlank { template.baseOriginalCue }
        val barLength = obj.optInt("barLength", TrackSequencerEngine.DEFAULT_BAR_LENGTH).coerceIn(2, 16)
        val isEnabled = obj.optBoolean("isEnabled", true)

        restored.add(
          template.copy(
            basePreserveCue = preserveCue,
            baseOriginalCue = originalCue,
            selectedFills = fills,
            selectedTransitions = transitions,
            isEnabled = isEnabled,
            barLength = barLength
          )
        )
      }

      defaults.forEach { def ->
        if (def.id !in seenIds) restored.add(def)
      }

      if (restored.none { it.isEnabled }) {
        restored.mapIndexed { idx, s -> if (idx == 0) s.copy(isEnabled = true) else s }
      } else {
        restored
      }
    } catch (_: Exception) {
      defaults
    }
  }

  fun serializeLaneAssignments(assignments: Map<SequencerLaneType, SequencerGenrePreset>): String {
    val root = JSONObject()
    assignments.forEach { (laneType, preset) ->
      val pObj = JSONObject().apply {
        put("id", preset.id)
        put("name", preset.name)
        put("genreCategory", preset.genreCategory)
        put("subgenreTag", preset.subgenreTag)
        put("bpm", preset.bpm)
        put("laneHint", preset.laneHint)
        put("structureBlueprintName", preset.structureBlueprintName)
        put("arrangementOrder", JSONArray(preset.arrangementOrder))
        put("mutedSectionIds", JSONArray(preset.mutedSectionIds.toList()))
        put("drumsPreserveCue", preset.drumsPreserveCue)
        put("drumsOriginalCue", preset.drumsOriginalCue)
        put("bassPreserveCue", preset.bassPreserveCue)
        put("bassOriginalCue", preset.bassOriginalCue)
        put("melodyFxPreserveCue", preset.melodyFxPreserveCue)
        put("melodyFxOriginalCue", preset.melodyFxOriginalCue)
        put("styleTagSnippet", preset.styleTagSnippet)
        put("excludeHints", preset.excludeHints)
        put("isCustom", preset.isCustom)
        put("dbId", preset.dbId)
      }
      root.put(laneType.name, pObj)
    }
    return root.toString()
  }

  fun deserializeLaneAssignments(
    json: String?,
    availablePresets: List<SequencerGenrePreset> = SequencerPresetCatalog.PRESETS
  ): Map<SequencerLaneType, SequencerGenrePreset> {
    if (json.isNullOrBlank()) return emptyMap()
    return try {
      val root = JSONObject(json)
      val byId = availablePresets.associateBy { it.id }
      val result = linkedMapOf<SequencerLaneType, SequencerGenrePreset>()

      SequencerLaneType.entries.forEach { lane ->
        val pObj = root.optJSONObject(lane.name) ?: return@forEach
        val id = pObj.optString("id", "").trim()
        if (id.isEmpty()) return@forEach

        val matched = byId[id]
        if (matched != null) {
          result[lane] = matched
        } else {
          val orderArr = pObj.optJSONArray("arrangementOrder")
          val order = buildList {
            if (orderArr != null) {
              for (i in 0 until orderArr.length()) {
                val secId = orderArr.optString(i, "")
                if (secId.isNotBlank()) add(secId)
              }
            }
          }.ifEmpty { TrackSequencerEngine.default16Sections().map { it.id } }

          val mutedArr = pObj.optJSONArray("mutedSectionIds")
          val muted = buildSet {
            if (mutedArr != null) {
              for (i in 0 until mutedArr.length()) {
                val secId = mutedArr.optString(i, "")
                if (secId.isNotBlank()) add(secId)
              }
            }
          }

          result[lane] = SequencerGenrePreset(
            id = id,
            name = pObj.optString("name", "Custom Preset"),
            genreCategory = pObj.optString("genreCategory", "Custom"),
            subgenreTag = pObj.optString("subgenreTag", "Custom"),
            bpm = pObj.optInt("bpm", 120).coerceIn(50, 220),
            laneHint = pObj.optString("laneHint", "Trap"),
            structureBlueprintName = pObj.optString("structureBlueprintName", "Custom Stack"),
            arrangementOrder = order,
            mutedSectionIds = muted,
            drumsPreserveCue = pObj.optString("drumsPreserveCue", ""),
            drumsOriginalCue = pObj.optString("drumsOriginalCue", ""),
            bassPreserveCue = pObj.optString("bassPreserveCue", ""),
            bassOriginalCue = pObj.optString("bassOriginalCue", ""),
            melodyFxPreserveCue = pObj.optString("melodyFxPreserveCue", ""),
            melodyFxOriginalCue = pObj.optString("melodyFxOriginalCue", ""),
            styleTagSnippet = pObj.optString("styleTagSnippet", ""),
            excludeHints = pObj.optString("excludeHints", ""),
            isCustom = pObj.optBoolean("isCustom", false),
            dbId = pObj.optLong("dbId", 0L)
          )
        }
      }
      result
    } catch (_: Exception) {
      emptyMap()
    }
  }
}
