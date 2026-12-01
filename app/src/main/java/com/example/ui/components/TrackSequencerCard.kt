package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.data.model.*
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackSequencerCard(
  sections: List<TrackSequencerSection>,
  selectedSectionId: String,
  activeLane: String,
  jobType: JobType,
  compiledCharCount: Int,
  onSelectSection: (String) -> Unit,
  onMoveSection: (fromIndex: Int, toIndex: Int) -> Unit,
  onToggleFill: (sectionId: String, fill: DrumFillOption) -> Unit,
  onToggleTransition: (sectionId: String, transition: TransitionOption) -> Unit,
  onToggleEnabled: (sectionId: String) -> Unit,
  onClearSectionModifiers: (sectionId: String) -> Unit,
  onResetSequencer: () -> Unit,
  modifier: Modifier = Modifier,
  presetQuery: String = "",
  presetCategory: String = "All",
  laneAssignments: Map<SequencerLaneType, SequencerGenrePreset> = emptyMap(),
  presetUndoSnapshot: SequencerPresetUndoSnapshot? = null,
  onPresetQueryChange: (String) -> Unit = {},
  onPresetCategoryChange: (String) -> Unit = {},
  onDropPresetToLane: (SequencerGenrePreset, SequencerLaneType) -> Unit = { _, _ -> },
  onApplyPresetToAllLanes: (SequencerGenrePreset) -> Unit = {},
  onClearLane: (SequencerLaneType) -> Unit = {},
  onClearAllLanes: () -> Unit = {},
  onBlendStackToStyle: () -> Unit = {},
  onUndoPresetDrop: () -> Unit = {},
  onDismissPresetUndo: () -> Unit = {},
  syncedBpm: Int? = null,
  syncedKey: String? = null,
  onSetBarLength: (sectionId: String, barLength: Int) -> Unit = { _, _ -> },
  availablePresets: List<SequencerGenrePreset> = SequencerPresetCatalog.PRESETS,
  deletedCustomPreset: CustomSequencerPresetEntity? = null,
  onSaveCustomPreset: (name: String, category: String, bpm: Int?) -> Unit = { _, _, _ -> },
  onDeleteCustomPreset: (SequencerGenrePreset) -> Unit = {},
  onUndoDeleteCustomPreset: () -> Unit = {},
  onDismissDeleteCustomPreset: () -> Unit = {},
  onClearSyncedBpmKey: () -> Unit = {}
) {
  val selectedIndex = sections.indexOfFirst { it.id == selectedSectionId }.coerceAtLeast(0)
  val selectedSection = sections.getOrNull(selectedIndex)
  val activeCount = remember(sections) { sections.count { it.isEnabled } }
  val totalBars = remember(sections) { TrackSequencerEngine.totalActiveBars(sections) }
  val effectiveBpm = remember(syncedBpm, laneAssignments) {
    TrackSequencerEngine.resolveEffectiveBpm(syncedBpm, laneAssignments)
  }
  val estimatedDuration = remember(sections, effectiveBpm) {
    val sec = TrackSequencerEngine.estimateDurationSeconds(sections, effectiveBpm)
    TrackSequencerEngine.formatDurationShort(sec)
  }

  var showSaveCustomDialog by rememberSaveable { mutableStateOf(false) }
  var draggingSectionId by remember { mutableStateOf<String?>(null) }
  var dragOffsetX by remember { mutableFloatStateOf(0f) }
  val slotStepPx = with(LocalDensity.current) { 100.dp.toPx() }

  Surface(
    color = StudioCard,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, StudioBorder),
    modifier = modifier
      .fillMaxWidth()
      .testTag("track_sequencer_card")
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.ViewTimeline, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
            Text(
              text = "16-SECTION TRACK SEQUENCER",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
              color = NeonCyan
            )
          }
          Text(
            text = "Drag genre presets into sequencer lanes, or long-press pads to reorder.",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Surface(
            color = NeonCyanContainer,
            shape = RoundedCornerShape(6.dp)
          ) {
            Text(
              text = "$activeCount/16 · ${compiledCharCount}c",
              style = MonospaceMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
              color = OnNeonCyanContainer,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
            )
          }
          TextButton(
            onClick = onResetSequencer,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("sequencer_reset_button")
          ) {
            Text("Reset 16", color = NeonMagenta, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
          }
        }
      }

      // Live Bar Count, Duration & Synced BPM/Key Telemetry Strip
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Surface(
          color = StudioSurface,
          shape = RoundedCornerShape(6.dp),
          border = BorderStroke(0.5.dp, NeonCyan.copy(alpha = 0.5f)),
          modifier = Modifier.testTag("sequencer_timeline_summary")
        ) {
          Text(
            text = "$totalBars Bars · ~$estimatedDuration @ $effectiveBpm BPM",
            style = MonospaceMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = NeonCyan,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
        if (syncedBpm != null || !syncedKey.isNullOrBlank()) {
          Surface(
            color = NeonMagentaContainer,
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(0.5.dp, NeonMagenta.copy(alpha = 0.7f)),
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .clickable { onClearSyncedBpmKey() }
              .testTag("sequencer_synced_bpm_key_badge")
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
              Icon(Icons.Default.Sync, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(12.dp))
              Spacer(modifier = Modifier.width(4.dp))
              val label = listOfNotNull(
                syncedBpm?.let { "$it BPM" },
                syncedKey?.takeIf { it.isNotBlank() }
              ).joinToString(" · ")
              Text(
                text = "Synced: $label ×",
                style = MonospaceMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = NeonMagenta
              )
            }
          }
        }
      }

      SequencerPresetLibraryPanel(
        presetQuery = presetQuery,
        presetCategory = presetCategory,
        laneAssignments = laneAssignments,
        presetUndoSnapshot = presetUndoSnapshot,
        onQueryChange = onPresetQueryChange,
        onCategoryChange = onPresetCategoryChange,
        onDropPresetToLane = onDropPresetToLane,
        onApplyPresetToAllLanes = onApplyPresetToAllLanes,
        onClearLane = onClearLane,
        onClearAllLanes = onClearAllLanes,
        onBlendStackToStyle = onBlendStackToStyle,
        onUndoPresetDrop = onUndoPresetDrop,
        onDismissUndo = onDismissPresetUndo,
        presets = availablePresets,
        deletedCustomPreset = deletedCustomPreset,
        onOpenSaveCustomPreset = { showSaveCustomDialog = true },
        onDeleteCustomPreset = onDeleteCustomPreset,
        onUndoDeleteCustomPreset = onUndoDeleteCustomPreset,
        onDismissDeleteCustomPreset = onDismissDeleteCustomPreset
      )

      HorizontalDivider(color = StudioBorder)

      // Horizontal Draggable 16-Section Timeline Strip
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        sections.forEachIndexed { index, section ->
          val isSelected = section.id == selectedSection?.id
          val isDragging = draggingSectionId == section.id
          val roleColor = roleAccentColor(section.role)

          Surface(
            color = when {
              !section.isEnabled -> StudioSurface
              isSelected -> StudioCardElevated
              else -> StudioSurface
            },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(
              width = if (isSelected || isDragging) 1.75.dp else 1.dp,
              color = when {
                isDragging -> NeonMagenta
                isSelected -> NeonCyan
                !section.isEnabled -> StudioBorder.copy(alpha = 0.45f)
                else -> roleColor.copy(alpha = 0.55f)
              }
            ),
            modifier = Modifier
              .width(94.dp)
              .defaultMinSize(minHeight = 72.dp)
              .zIndex(if (isDragging) 2f else 0f)
              .graphicsLayer {
                translationX = if (isDragging) dragOffsetX else 0f
                scaleX = if (isDragging) 1.05f else 1f
                scaleY = if (isDragging) 1.05f else 1f
                alpha = if (section.isEnabled) 1f else 0.5f
              }
              .clip(RoundedCornerShape(10.dp))
              .clickable { onSelectSection(section.id) }
              .pointerInput(section.id, sections) {
                detectDragGesturesAfterLongPress(
                  onDragStart = {
                    draggingSectionId = section.id
                    dragOffsetX = 0f
                    onSelectSection(section.id)
                  },
                  onDragCancel = {
                    draggingSectionId = null
                    dragOffsetX = 0f
                  },
                  onDragEnd = {
                    draggingSectionId = null
                    dragOffsetX = 0f
                  },
                  onDrag = { change, dragAmount ->
                    change.consume()
                    dragOffsetX += dragAmount.x
                    val currentIdx = sections.indexOfFirst { it.id == section.id }
                    if (currentIdx >= 0) {
                      if (dragOffsetX > slotStepPx * 0.7f && currentIdx < sections.lastIndex) {
                        onMoveSection(currentIdx, currentIdx + 1)
                        dragOffsetX -= slotStepPx
                      } else if (dragOffsetX < -slotStepPx * 0.7f && currentIdx > 0) {
                        onMoveSection(currentIdx, currentIdx - 1)
                        dragOffsetX += slotStepPx
                      }
                    }
                  }
                )
              }
              .semantics {
                contentDescription = "Section ${index + 1}: ${section.shortLabel}, ${if (section.isEnabled) "active" else "muted"}"
              }
              .testTag("sequencer_block_${section.id}")
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
              verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "${index + 1}·${section.role.shortCode}",
                  style = MonospaceMetric.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                  color = roleColor
                )
                if (section.selectedFills.isNotEmpty() || section.selectedTransitions.isNotEmpty()) {
                  val badgeCount = section.selectedFills.size + section.selectedTransitions.size
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(4.dp))
                      .background(NeonMagentaContainer)
                      .padding(horizontal = 4.dp, vertical = 1.dp)
                  ) {
                    Text(
                      text = "+$badgeCount",
                      style = MonospaceMetric.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                      color = NeonMagenta
                    )
                  }
                }
              }

              Text(
                text = section.shortLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isSelected) NeonCyan else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )

              Text(
                text = if (!section.isEnabled) "MUTED" else "${section.barLength}b · #${section.barOrderLabel}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (!section.isEnabled) StudioMiss else TextMuted
              )
            }
          }
        }
      }

      // Selected Section Inspector: Reorder Controls, Fills, Transitions & Preview
      if (selectedSection != null) {
        val compiledLine = remember(selectedSection, activeLane, jobType) {
          val cue = TrackSequencerEngine.compileSectionCue(selectedSection, activeLane, jobType)
          "${selectedSection.sunoTag} ($cue)"
        }

        Surface(
          color = StudioSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("sequencer_inspector")
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${selectedSection.sunoTag} · Slot ${selectedIndex + 1}/${sections.size}",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                  color = NeonCyan
                )
                Text(
                  text = selectedSection.role.label,
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary
                )
              }

              Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(
                  onClick = { onMoveSection(selectedIndex, selectedIndex - 1) },
                  enabled = selectedIndex > 0,
                  colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = StudioCardElevated),
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("sequencer_move_left")
                ) {
                  Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Move section earlier",
                    tint = if (selectedIndex > 0) NeonCyan else TextMuted,
                    modifier = Modifier.size(18.dp)
                  )
                }

                FilledTonalIconButton(
                  onClick = { onMoveSection(selectedIndex, selectedIndex + 1) },
                  enabled = selectedIndex < sections.lastIndex,
                  colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = StudioCardElevated),
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("sequencer_move_right")
                ) {
                  Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Move section later",
                    tint = if (selectedIndex < sections.lastIndex) NeonCyan else TextMuted,
                    modifier = Modifier.size(18.dp)
                  )
                }

                OutlinedButton(
                  onClick = { onToggleEnabled(selectedSection.id) },
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, if (selectedSection.isEnabled) StudioWinner else StudioMiss),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("sequencer_toggle_enabled")
                ) {
                  Text(
                    text = if (selectedSection.isEnabled) "Active" else "Muted",
                    color = if (selectedSection.isEnabled) StudioWinner else StudioMiss,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                  )
                }
              }
            }

            // Section Bar Length Controls (2 / 4 / 8 / 16 bars)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "SECTION LENGTH (BARS)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = NeonPurple
              )
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                TrackSequencerEngine.VALID_BAR_LENGTHS.forEach { bars ->
                  val isCurrentBars = selectedSection.barLength == bars
                  FilterChip(
                    selected = isCurrentBars,
                    onClick = { onSetBarLength(selectedSection.id, bars) },
                    label = {
                      Text(
                        text = "$bars Bars",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                      )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = NeonPurpleContainer,
                      selectedLabelColor = NeonPurple,
                      containerColor = StudioCard,
                      labelColor = TextSecondary
                    ),
                    modifier = Modifier
                      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                      .testTag("sequencer_bars_$bars")
                  )
                }
              }
            }

            // Drum Fills
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "DRUM FILLS (TAP TO TOGGLE)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = NeonCyan
              )
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                DrumFillOption.entries.forEach { fill ->
                  val active = selectedSection.selectedFills.contains(fill)
                  FilterChip(
                    selected = active,
                    onClick = { onToggleFill(selectedSection.id, fill) },
                    label = {
                      Text(
                        text = fill.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                      )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = NeonCyanContainer,
                      selectedLabelColor = NeonCyan,
                      containerColor = StudioCard,
                      labelColor = TextSecondary
                    ),
                    modifier = Modifier
                      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                      .testTag("sequencer_fill_${fill.name.lowercase()}")
                  )
                }
              }
            }

            // Transitions
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "TRANSITIONS & CUTS",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = NeonMagenta
                )
                if (selectedSection.selectedFills.isNotEmpty() || selectedSection.selectedTransitions.isNotEmpty()) {
                  TextButton(
                    onClick = { onClearSectionModifiers(selectedSection.id) },
                    modifier = Modifier
                      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                      .testTag("sequencer_clear_modifiers")
                  ) {
                    Text("Clear Fx", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                  }
                }
              }
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                TransitionOption.entries.forEach { transition ->
                  val active = selectedSection.selectedTransitions.contains(transition)
                  FilterChip(
                    selected = active,
                    onClick = { onToggleTransition(selectedSection.id, transition) },
                    label = {
                      Text(
                        text = transition.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                      )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = NeonMagentaContainer,
                      selectedLabelColor = NeonMagenta,
                      containerColor = StudioCard,
                      labelColor = TextSecondary
                    ),
                    modifier = Modifier
                      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                      .testTag("sequencer_transition_${transition.name.lowercase()}")
                  )
                }
              }
            }

            Surface(
              color = StudioCard,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(0.5.dp, StudioBorder),
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = compiledLine,
                style = MaterialTheme.typography.bodySmall,
                color = if (selectedSection.isEnabled) TextPrimary else TextMuted,
                modifier = Modifier.padding(8.dp)
              )
            }
          }
        }
      }
    }
  }

  if (showSaveCustomDialog) {
    val suggestedName = laneAssignments.values.firstOrNull()?.let { "${it.subgenreTag} Mix" }
      ?: "$activeLane Custom"
    SequencerCustomPresetDialog(
      defaultName = suggestedName,
      defaultBpm = effectiveBpm,
      activeSectionCount = activeCount,
      totalBars = totalBars,
      onDismiss = { showSaveCustomDialog = false },
      onSave = { name, category, bpm ->
        onSaveCustomPreset(name, category, bpm)
        showSaveCustomDialog = false
      }
    )
  }
}

private fun roleAccentColor(role: SequencerSectionRole): Color = when (role) {
  SequencerSectionRole.INTRO -> NeonCyan
  SequencerSectionRole.BUILD -> NeonPurple
  SequencerSectionRole.VERSE -> StudioWinner
  SequencerSectionRole.CHORUS -> NeonMagenta
  SequencerSectionRole.BREAKDOWN -> StudioPending
  SequencerSectionRole.OUTRO -> NeonCyanDark
}
