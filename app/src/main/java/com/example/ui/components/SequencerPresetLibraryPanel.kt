package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

internal fun findHoveredSequencerLane(
  pointerRoot: Offset,
  laneBounds: Map<SequencerLaneType, Rect>
): SequencerLaneType? {
  laneBounds.entries.firstOrNull { (_, rect) -> rect.contains(pointerRoot) }?.let { return it.key }
  return laneBounds.entries.firstOrNull { (_, rect) ->
    pointerRoot.x in rect.left..rect.right &&
      pointerRoot.y in (rect.top - 10f)..(rect.bottom + 10f)
  }?.key
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SequencerPresetLibraryPanel(
  presetQuery: String,
  presetCategory: String,
  laneAssignments: Map<SequencerLaneType, SequencerGenrePreset>,
  presetUndoSnapshot: SequencerPresetUndoSnapshot?,
  onQueryChange: (String) -> Unit,
  onCategoryChange: (String) -> Unit,
  onDropPresetToLane: (SequencerGenrePreset, SequencerLaneType) -> Unit,
  onApplyPresetToAllLanes: (SequencerGenrePreset) -> Unit,
  onClearLane: (SequencerLaneType) -> Unit,
  onClearAllLanes: () -> Unit,
  onBlendStackToStyle: () -> Unit,
  onUndoPresetDrop: () -> Unit,
  onDismissUndo: () -> Unit,
  modifier: Modifier = Modifier,
  presets: List<SequencerGenrePreset> = SequencerPresetCatalog.PRESETS,
  deletedCustomPreset: CustomSequencerPresetEntity? = null,
  onOpenSaveCustomPreset: () -> Unit = {},
  onDeleteCustomPreset: (SequencerGenrePreset) -> Unit = {},
  onUndoDeleteCustomPreset: () -> Unit = {},
  onDismissDeleteCustomPreset: () -> Unit = {}
) {
  var libraryExpanded by rememberSaveable { mutableStateOf(true) }
  var selectedPresetId by rememberSaveable { mutableStateOf(SequencerPresetCatalog.PRESETS.first().id) }

  val filteredPresets = remember(presetQuery, presetCategory, presets) {
    SequencerPresetCatalog.filterPresets(presetQuery, presetCategory, presets)
  }
  val selectedPreset = remember(filteredPresets, presets, selectedPresetId) {
    filteredPresets.firstOrNull { it.id == selectedPresetId }
      ?: presets.firstOrNull { it.id == selectedPresetId }
      ?: filteredPresets.firstOrNull()
  }

  var containerRootPos by remember { mutableStateOf(Offset.Zero) }
  val laneBounds = remember { mutableStateMapOf<SequencerLaneType, Rect>() }
  var draggingPreset by remember { mutableStateOf<SequencerGenrePreset?>(null) }
  var dragPointerRoot by remember { mutableStateOf(Offset.Zero) }
  var hoveredLane by remember { mutableStateOf<SequencerLaneType?>(null) }

  val ghostHalfWidthPx = with(LocalDensity.current) { 86.dp.toPx() }
  val ghostHalfHeightPx = with(LocalDensity.current) { 26.dp.toPx() }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .onGloballyPositioned { coords -> containerRootPos = coords.positionInRoot() }
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      if (presetUndoSnapshot != null) {
        Surface(
          color = StudioCardElevated,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.7f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("sequencer_preset_undo_banner")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Loaded '${presetUndoSnapshot.presetName}' -> ${presetUndoSnapshot.targetDescription}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = NeonCyan,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            TextButton(
              onClick = onUndoPresetDrop,
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("action_undo_sequencer_preset")
            ) {
              Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Undo", color = NeonMagenta, fontWeight = FontWeight.Bold)
            }
            IconButton(
              onClick = onDismissUndo,
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
              Icon(Icons.Default.Close, contentDescription = "Dismiss preset undo banner", tint = TextMuted, modifier = Modifier.size(16.dp))
            }
          }
        }
      }

      if (deletedCustomPreset != null) {
        Surface(
          color = StudioCardElevated,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.7f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("sequencer_custom_preset_undo_delete")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Deleted preset '${deletedCustomPreset.name}'",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            TextButton(
              onClick = onUndoDeleteCustomPreset,
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("action_undo_delete_custom_preset")
            ) {
              Text("Undo", color = NeonMagenta, fontWeight = FontWeight.Bold)
            }
            IconButton(
              onClick = onDismissDeleteCustomPreset,
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
              Icon(Icons.Default.Close, contentDescription = "Dismiss deleted preset notice", tint = TextMuted, modifier = Modifier.size(16.dp))
            }
          }
        }
      }

      // Collapsible Genre & Style Preset Library Header
      Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.45f)),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("sequencer_preset_library_card")
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.weight(1f)
            ) {
              Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(18.dp))
              Column {
                Text(
                  text = "GENRE & STYLE PRESET LIBRARY",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                  color = NeonMagenta
                )
                Text(
                  text = "Drag any preset onto a lane, tap to quick-drop, or save custom presets.",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary
                )
              }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              OutlinedButton(
                onClick = onOpenSaveCustomPreset,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .testTag("sequencer_open_save_preset")
              ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "Save",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = NeonCyan
                )
              }
              TextButton(
                onClick = { libraryExpanded = !libraryExpanded },
                modifier = Modifier
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .testTag("sequencer_toggle_preset_library")
              ) {
                Text(
                  text = if (libraryExpanded) "Hide" else "Browse (${presets.size})",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = NeonCyan
                )
              }
            }
          }

          AnimatedVisibility(visible = libraryExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = presetQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Search Trap, Drill, House, Jazz, 140 BPM…", color = TextMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NeonCyan) },
                trailingIcon = {
                  if (presetQuery.isNotEmpty()) {
                    IconButton(
                      onClick = { onQueryChange("") },
                      modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                      Icon(Icons.Default.Clear, contentDescription = "Clear preset search", tint = TextSecondary)
                    }
                  }
                },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = NeonCyan,
                  unfocusedBorderColor = StudioBorder,
                  focusedContainerColor = StudioCard,
                  unfocusedContainerColor = StudioCard,
                  focusedTextColor = TextPrimary,
                  unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("sequencer_preset_search")
              )

              LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                items(SequencerPresetCatalog.CATEGORIES, key = { it }) { cat ->
                  val selected = presetCategory.equals(cat, ignoreCase = true)
                  val catTag = "sequencer_preset_cat_${cat.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')}"
                  FilterChip(
                    selected = selected,
                    onClick = { onCategoryChange(cat) },
                    label = {
                      Text(
                        text = cat,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                      )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = NeonMagentaContainer,
                      selectedLabelColor = OnNeonMagentaContainer,
                      containerColor = StudioCard,
                      labelColor = TextSecondary
                    ),
                    modifier = Modifier
                      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                      .testTag(catTag)
                  )
                }
              }

              if (filteredPresets.isEmpty()) {
                Surface(
                  color = StudioCard,
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(0.5.dp, StudioBorder),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = "No genre presets match '$presetQuery'.",
                      style = MaterialTheme.typography.bodySmall,
                      color = TextSecondary
                    )
                    TextButton(
                      onClick = {
                        onQueryChange("")
                        onCategoryChange("All")
                      },
                      modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                      Text("Reset", color = NeonCyan, fontWeight = FontWeight.Bold)
                    }
                  }
                }
              } else {
                LazyRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sequencer_preset_library_row")
                ) {
                  items(filteredPresets, key = { it.id }) { preset ->
                    val isSelected = selectedPreset?.id == preset.id
                    val isBeingDragged = draggingPreset?.id == preset.id
                    val accent = categoryAccentColor(preset.genreCategory)
                    var cardRootPos by remember { mutableStateOf(Offset.Zero) }
                    var handleRootPos by remember { mutableStateOf(Offset.Zero) }

                    Surface(
                      color = if (isSelected) StudioCardElevated else StudioCard,
                      shape = RoundedCornerShape(10.dp),
                      border = BorderStroke(
                        width = if (isSelected || isBeingDragged) 1.5.dp else 1.dp,
                        color = when {
                          isBeingDragged -> NeonMagenta
                          isSelected -> NeonCyan
                          else -> accent.copy(alpha = 0.55f)
                        }
                      ),
                      modifier = Modifier
                        .width(172.dp)
                        .defaultMinSize(minHeight = 98.dp)
                        .onGloballyPositioned { coords -> cardRootPos = coords.positionInRoot() }
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedPresetId = preset.id }
                        .pointerInput(preset.id) {
                          detectDragGesturesAfterLongPress(
                            onDragStart = { startOffset ->
                              selectedPresetId = preset.id
                              draggingPreset = preset
                              dragPointerRoot = cardRootPos + startOffset
                              hoveredLane = findHoveredSequencerLane(dragPointerRoot, laneBounds)
                            },
                            onDrag = { change, dragAmount ->
                              change.consume()
                              dragPointerRoot += dragAmount
                              hoveredLane = findHoveredSequencerLane(dragPointerRoot, laneBounds)
                            },
                            onDragEnd = {
                              val target = findHoveredSequencerLane(dragPointerRoot, laneBounds)
                              if (target != null) {
                                onDropPresetToLane(preset, target)
                              }
                              draggingPreset = null
                              hoveredLane = null
                            },
                            onDragCancel = {
                              draggingPreset = null
                              hoveredLane = null
                            }
                          )
                        }
                        .semantics {
                          contentDescription = "${preset.name}, ${preset.bpm} BPM, ${preset.genreCategory}. Hold and drag onto a sequencer lane or tap to select."
                        }
                        .testTag("sequencer_preset_card_${preset.id}")
                    ) {
                      Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                      ) {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically
                        ) {
                          Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                              color = accent.copy(alpha = 0.16f),
                              shape = RoundedCornerShape(4.dp)
                            ) {
                              Text(
                                text = "${preset.bpm} BPM",
                                style = MonospaceMetric.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                              )
                            }
                            if (preset.isCustom) {
                              Surface(
                                color = NeonMagentaContainer,
                                shape = RoundedCornerShape(4.dp)
                              ) {
                                Text(
                                  text = "CUSTOM",
                                  style = MonospaceMetric.copy(fontSize = 8.sp, fontWeight = FontWeight.Black),
                                  color = NeonMagenta,
                                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                              }
                            }
                          }
                          Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                              .size(28.dp)
                              .onGloballyPositioned { coords -> handleRootPos = coords.positionInRoot() }
                              .clip(RoundedCornerShape(6.dp))
                              .background(StudioSurface)
                              .pointerInput(preset.id) {
                                detectDragGestures(
                                  onDragStart = { startOffset ->
                                    selectedPresetId = preset.id
                                    draggingPreset = preset
                                    dragPointerRoot = handleRootPos + startOffset
                                    hoveredLane = findHoveredSequencerLane(dragPointerRoot, laneBounds)
                                  },
                                  onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragPointerRoot += dragAmount
                                    hoveredLane = findHoveredSequencerLane(dragPointerRoot, laneBounds)
                                  },
                                  onDragEnd = {
                                    val target = findHoveredSequencerLane(dragPointerRoot, laneBounds)
                                    if (target != null) {
                                      onDropPresetToLane(preset, target)
                                    }
                                    draggingPreset = null
                                    hoveredLane = null
                                  },
                                  onDragCancel = {
                                    draggingPreset = null
                                    hoveredLane = null
                                  }
                                )
                              }
                          ) {
                            Icon(
                              imageVector = Icons.Default.DragIndicator,
                              contentDescription = "Drag ${preset.name} to sequencer lane",
                              tint = if (isBeingDragged) NeonMagenta else TextSecondary,
                              modifier = Modifier.size(16.dp)
                            )
                          }
                        }

                        Text(
                          text = preset.name,
                          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                          color = if (isSelected) NeonCyan else TextPrimary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                        Text(
                          text = preset.structureBlueprintName,
                          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                          color = TextSecondary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically
                        ) {
                          Text(
                            text = "Drag or tap -> lane",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                          )
                          if (preset.isCustom && preset.dbId > 0L) {
                            Icon(
                              imageVector = Icons.Default.DeleteOutline,
                              contentDescription = "Delete custom preset ${preset.name}",
                              tint = StudioMiss,
                              modifier = Modifier
                                .size(18.dp)
                                .clickable { onDeleteCustomPreset(preset) }
                                .testTag("sequencer_delete_custom_${preset.dbId}")
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }

              // Quick-Drop Bar for Selected Preset (1-Tap Accessibility & Fast Mixing)
              if (selectedPreset != null) {
                Surface(
                  color = StudioCard,
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(0.5.dp, NeonCyan.copy(alpha = 0.4f)),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Text(
                      text = "QUICK-DROP '${selectedPreset.name.uppercase()}' TO LANE:",
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                      color = NeonCyan
                    )
                    FlowRow(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      SequencerLaneType.entries.forEach { lane ->
                        OutlinedButton(
                          onClick = { onDropPresetToLane(selectedPreset, lane) },
                          shape = RoundedCornerShape(8.dp),
                          border = BorderStroke(1.dp, laneAccentColor(lane).copy(alpha = 0.7f)),
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                          modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("sequencer_quick_drop_${lane.name.lowercase()}")
                        ) {
                          Text(
                            text = "+ ${lane.shortLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = laneAccentColor(lane),
                            maxLines = 1,
                            softWrap = false
                          )
                        }
                      }
                      Button(
                        onClick = { onApplyPresetToAllLanes(selectedPreset) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                          .testTag("sequencer_stack_all_button")
                      ) {
                        Icon(Icons.Default.Layers, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                          text = "Load All 4",
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                          color = Color.Black,
                          maxLines = 1,
                          softWrap = false
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 4 Visual Sequencer Drop Lanes
      Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("sequencer_lanes_drop_deck")
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = if (draggingPreset != null) {
              "DROP '${draggingPreset!!.name.uppercase()}' ONTO A LANE"
            } else {
              "SEQUENCER LANES (${laneAssignments.size}/4 LAYERED)"
            },
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
            color = if (draggingPreset != null) NeonMagenta else NeonCyan
          )
          if (laneAssignments.isNotEmpty()) {
            Text(
              text = "Mix different genres per lane",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = TextMuted
            )
          }
        }

        SequencerLaneType.entries.forEach { lane ->
          val assigned = laneAssignments[lane]
          val isHovered = hoveredLane == lane && draggingPreset != null
          val accent = laneAccentColor(lane)
          val borderColor by animateColorAsState(
            targetValue = when {
              isHovered -> NeonMagenta
              assigned != null -> accent
              draggingPreset != null -> accent.copy(alpha = 0.65f)
              else -> StudioBorder
            },
            animationSpec = spring(),
            label = "lane_border_${lane.name}"
          )

          Surface(
            color = when {
              isHovered -> NeonMagentaContainer.copy(alpha = 0.55f)
              assigned != null -> StudioCardElevated
              else -> StudioSurface
            },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(
              width = if (isHovered || assigned != null) 1.5.dp else 1.dp,
              color = borderColor
            ),
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 56.dp)
              .onGloballyPositioned { coords -> laneBounds[lane] = coords.boundsInRoot() }
              .clip(RoundedCornerShape(10.dp))
              .clickable(enabled = selectedPreset != null) {
                selectedPreset?.let { onDropPresetToLane(it, lane) }
              }
              .semantics {
                contentDescription = if (assigned != null) {
                  "${lane.label} sequencer lane, loaded with ${assigned.name}. Tap to replace with selected preset."
                } else {
                  "${lane.label} sequencer lane, empty drop zone. Drag a genre preset here or tap to load selected preset."
                }
              }
              .testTag("sequencer_lane_${lane.name.lowercase()}")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
              ) {
                Surface(
                  color = accent.copy(alpha = 0.16f),
                  shape = RoundedCornerShape(6.dp),
                  border = BorderStroke(0.5.dp, accent.copy(alpha = 0.6f))
                ) {
                  Text(
                    text = lane.badgeCode,
                    style = MonospaceMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Black),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                  )
                }

                Column(modifier = Modifier.weight(1f)) {
                  if (assigned != null) {
                    Text(
                      text = "${assigned.name} (${assigned.bpm} BPM)",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = TextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = when (lane) {
                        SequencerLaneType.ARRANGEMENT -> assigned.structureBlueprintName
                        SequencerLaneType.DRUMS -> assigned.drumsOriginalCue
                        SequencerLaneType.BASS_808 -> assigned.bassOriginalCue
                        SequencerLaneType.MELODY_FX -> assigned.melodyFxOriginalCue
                      },
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                      color = TextSecondary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  } else {
                    Text(
                      text = if (isHovered) "RELEASE TO DROP HERE" else lane.label,
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = if (isHovered) NeonMagenta else TextPrimary
                    )
                    Text(
                      text = lane.subtitle,
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                      color = TextMuted,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
              }

              if (assigned != null) {
                IconButton(
                  onClick = { onClearLane(lane) },
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("sequencer_clear_lane_${lane.name.lowercase()}")
                ) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear ${lane.label} lane",
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp)
                  )
                }
              } else {
                Icon(
                  imageVector = if (isHovered) Icons.Default.AddCircle else Icons.Default.MoveToInbox,
                  contentDescription = null,
                  tint = if (isHovered) NeonMagenta else TextMuted,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }
        }

        // Stack Action Row: Blend into Style Box + Clear All Lanes
        if (laneAssignments.isNotEmpty()) {
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Button(
              onClick = onBlendStackToStyle,
              colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
              shape = RoundedCornerShape(8.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("sequencer_blend_style_button")
            ) {
              Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Blend Lane Stack -> Style Box",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                color = Color.Black
              )
            }

            OutlinedButton(
              onClick = onClearAllLanes,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, StudioBorder),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("sequencer_clear_all_lanes")
            ) {
              Text("Clear Lanes", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
    }

    // Floating Drag Ghost Pill rendered over library and lanes during active drag
    val activeDragPreset = draggingPreset
    if (activeDragPreset != null) {
      val localX = (dragPointerRoot.x - containerRootPos.x - ghostHalfWidthPx).roundToInt()
      val localY = (dragPointerRoot.y - containerRootPos.y - ghostHalfHeightPx).roundToInt()
      Surface(
        color = StudioCardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(2.dp, if (hoveredLane != null) NeonMagenta else NeonCyan),
        shadowElevation = 10.dp,
        modifier = Modifier
          .offset { IntOffset(localX, localY) }
          .zIndex(10f)
          .width(172.dp)
          .testTag("sequencer_drag_ghost")
      ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
          Text(
            text = activeDragPreset.name,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = NeonCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = hoveredLane?.let { "Drop -> ${it.label}" } ?: "Drag onto a lane",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = if (hoveredLane != null) NeonMagenta else TextSecondary
          )
        }
      }
    }
  }
}

private fun laneAccentColor(lane: SequencerLaneType): Color = when (lane) {
  SequencerLaneType.ARRANGEMENT -> NeonCyan
  SequencerLaneType.DRUMS -> NeonMagenta
  SequencerLaneType.BASS_808 -> NeonPurple
  SequencerLaneType.MELODY_FX -> StudioWinner
}

private fun categoryAccentColor(category: String): Color = when (category) {
  "Hip-Hop & Trap" -> NeonCyan
  "Electronic & Dance" -> NeonMagenta
  "R&B, Soul & Jazz" -> NeonPurple
  "Global & Bounce" -> StudioWinner
  else -> StudioPending
}
