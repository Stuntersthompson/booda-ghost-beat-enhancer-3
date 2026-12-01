package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "custom_sequencer_presets",
  indices = [
    Index(value = ["updatedAt"]),
    Index(value = ["genreCategory"])
  ]
)
data class CustomSequencerPresetEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val presetKey: String,
  val name: String,
  val genreCategory: String = "Custom",
  val subgenreTag: String,
  val bpm: Int = 120,
  val laneHint: String = "Trap",
  val structureBlueprintName: String = "Custom 16-Section Layout",
  val arrangementOrderCsv: String = "",
  val mutedSectionIdsCsv: String = "",
  val drumsPreserveCue: String = "",
  val drumsOriginalCue: String = "",
  val bassPreserveCue: String = "",
  val bassOriginalCue: String = "",
  val melodyFxPreserveCue: String = "",
  val melodyFxOriginalCue: String = "",
  val styleTagSnippet: String = "",
  val excludeHints: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis()
) {
  fun toSequencerGenrePreset(): SequencerGenrePreset {
    val parsedOrder = arrangementOrderCsv
      .split(",")
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .ifEmpty { TrackSequencerEngine.default16Sections().map { it.id } }
    val parsedMuted = mutedSectionIdsCsv
      .split(",")
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .toSet()
    return SequencerGenrePreset(
      id = presetKey,
      name = name,
      genreCategory = genreCategory.ifBlank { "Custom" },
      subgenreTag = subgenreTag.ifBlank { name },
      bpm = bpm.coerceIn(50, 220),
      laneHint = laneHint.ifBlank { "Trap" },
      structureBlueprintName = structureBlueprintName.ifBlank { "Custom Sequencer Stack" },
      arrangementOrder = parsedOrder,
      mutedSectionIds = parsedMuted,
      drumsPreserveCue = drumsPreserveCue,
      drumsOriginalCue = drumsOriginalCue,
      bassPreserveCue = bassPreserveCue,
      bassOriginalCue = bassOriginalCue,
      melodyFxPreserveCue = melodyFxPreserveCue,
      melodyFxOriginalCue = melodyFxOriginalCue,
      styleTagSnippet = styleTagSnippet,
      excludeHints = excludeHints,
      isCustom = true,
      dbId = id
    )
  }

  companion object {
    fun buildFromWorkspace(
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
      val cleanName = SunoComplianceAuditor.stripArtistNames(name.trim()).take(48).ifBlank { "$activeLane Custom" }
      val cleanCategory = category.trim().ifBlank { "Custom" }.take(32)
      val cleanLane = activeLane.trim().ifBlank { "Trap" }.take(40)
      val drumsPreset = laneAssignments[SequencerLaneType.DRUMS]
      val bassPreset = laneAssignments[SequencerLaneType.BASS_808]
      val melodyPreset = laneAssignments[SequencerLaneType.MELODY_FX]
      val safeSnippet = SunoComplianceAuditor.stripArtistNames(stylePrompt)
        .replace("$LOCK_LINE. ", "")
        .replace(LOCK_LINE, "")
        .trim()
        .take(160)
        .ifBlank { "$bpm BPM $cleanLane custom sequencer stack" }

      return CustomSequencerPresetEntity(
        presetKey = "custom_seq_${nowMs}",
        name = cleanName,
        genreCategory = cleanCategory,
        subgenreTag = cleanName.take(28),
        bpm = bpm.coerceIn(50, 220),
        laneHint = cleanLane,
        structureBlueprintName = "${sections.count { it.isEnabled }}/16 Active · ${TrackSequencerEngine.totalActiveBars(sections)} Bars",
        arrangementOrderCsv = sections.joinToString(",") { it.id },
        mutedSectionIdsCsv = sections.filter { !it.isEnabled }.joinToString(",") { it.id },
        drumsPreserveCue = drumsPreset?.drumsPreserveCue
          ?: "canvas $cleanLane drum pocket underneath untouched sample",
        drumsOriginalCue = drumsPreset?.drumsOriginalCue
          ?: "punchy $cleanLane kick, crisp snare and tight hi-hats",
        bassPreserveCue = bassPreset?.bassPreserveCue
          ?: "tuned 808 sub locking under original lead",
        bassOriginalCue = bassPreset?.bassOriginalCue
          ?: "deep tuned 808 sub bass with clean low-end punch",
        melodyFxPreserveCue = melodyPreset?.melodyFxPreserveCue
          ?: "subtle risers and filter sweeps without altering sample melody",
        melodyFxOriginalCue = melodyPreset?.melodyFxOriginalCue
          ?: "wide atmospheric harmonic layers and transition risers",
        styleTagSnippet = safeSnippet,
        excludeHints = excludeText.trim().take(160),
        createdAt = nowMs,
        updatedAt = nowMs
      )
    }
  }
}
