package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.JobType
import com.example.data.model.LYRICS_LIMIT
import com.example.data.model.StructureArchetype
import com.example.data.model.UnifiedStructureItem
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.MonospaceMetric
import com.example.ui.theme.MonospacePrompt
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCardElevated
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioMiss
import com.example.ui.theme.StudioWinner
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StructuresPickerSheet(
  allStructures: List<UnifiedStructureItem>,
  favoriteStructureIds: Set<String>,
  currentJobType: JobType,
  onToggleFavorite: (String) -> Unit,
  onCopyStructure: (UnifiedStructureItem) -> Unit,
  onApplyStructure: (structure: UnifiedStructureItem, syncMode: Boolean) -> Unit,
  onDismiss: () -> Unit
) {
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var modeFilter by rememberSaveable { mutableStateOf("All") } // All | Preserve | Original
  var archetypeFilter by rememberSaveable { mutableStateOf(StructureArchetype.ALL.name) }
  var favoritesOnly by rememberSaveable { mutableStateOf(false) }
  var syncBuildMode by rememberSaveable { mutableStateOf(true) }
  var selectedId by rememberSaveable { mutableStateOf<String?>(null) }

  val selectedArchetype = remember(archetypeFilter) {
    try { StructureArchetype.valueOf(archetypeFilter) } catch (_: Exception) { StructureArchetype.ALL }
  }

  val filteredStructures = remember(
    allStructures,
    favoriteStructureIds,
    searchQuery,
    modeFilter,
    selectedArchetype,
    favoritesOnly
  ) {
    val tokens = searchQuery.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
    allStructures
      .filter { item ->
        val matchesMode = when (modeFilter) {
          "Preserve" -> item.mode == JobType.PRESERVE
          "Original" -> item.mode == JobType.ORIGINAL
          else -> true
        }
        val matchesArch = selectedArchetype == StructureArchetype.ALL || item.archetype == selectedArchetype
        val matchesFav = !favoritesOnly || favoriteStructureIds.contains(item.id)
        val matchesQuery = if (tokens.isEmpty()) true else {
          val hay = "${item.title} ${item.subtitle} ${item.laneOrTopic} ${item.archetype.label} ${item.mode.value} ${item.text}".lowercase()
          tokens.all { hay.contains(it) }
        }
        matchesMode && matchesArch && matchesFav && matchesQuery
      }
      .sortedWith(
        compareByDescending<UnifiedStructureItem> { favoriteStructureIds.contains(it.id) }
          .thenByDescending { it.isExpandedAddition }
      )
  }

  val preserveItems = remember(filteredStructures) {
    filteredStructures.filter { it.mode == JobType.PRESERVE }
  }
  val originalItems = remember(filteredStructures) {
    filteredStructures.filter { it.mode == JobType.ORIGINAL }
  }

  LaunchedEffect(filteredStructures) {
    if (selectedId == null || filteredStructures.none { it.id == selectedId }) {
      selectedId = filteredStructures.firstOrNull { it.mode == currentJobType }?.id
        ?: filteredStructures.firstOrNull()?.id
    }
  }

  val selectedStructure = remember(filteredStructures, selectedId) {
    filteredStructures.firstOrNull { it.id == selectedId }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.7f))
        .padding(horizontal = 10.dp, vertical = 14.dp)
        .imePadding()
    ) {
      Surface(
        color = StudioBg,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 880.dp)
          .fillMaxHeight(0.94f)
          .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
          .testTag("structures_picker_modal")
      ) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
          // Header
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(
                text = "SUNO V6 STRUCTURES PICKER",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = AmberGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "${filteredStructures.size}/${allStructures.size} meta-tag arrangements · 5,000c max · [End] verified",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                color = if (favoritesOnly) AmberContainer else StudioCardElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .border(1.dp, if (favoritesOnly) AmberGold else StudioBorder, RoundedCornerShape(10.dp))
                  .clickable { favoritesOnly = !favoritesOnly }
                  .semantics {
                    role = Role.Button
                    selected = favoritesOnly
                    contentDescription = "Filter favorite structures"
                  }
                  .testTag("structures_favorites_toggle")
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                  Icon(
                    imageVector = if (favoritesOnly) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = null,
                    tint = if (favoritesOnly) AmberGold else TextSecondary,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "${favoriteStructureIds.size}",
                    style = MonospaceMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = if (favoritesOnly) AmberGold else TextPrimary
                  )
                }
              }
              Spacer(modifier = Modifier.width(4.dp))
              IconButton(
                onClick = onDismiss,
                modifier = Modifier
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .testTag("action_close_structures_picker")
              ) {
                Icon(Icons.Default.Close, contentDescription = "Close structures picker", tint = TextSecondary)
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          // Search Box
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search drops, chops, minimal, Trap, 3-verse...", color = TextMuted) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { searchQuery = "" },
                  modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                  Icon(Icons.Default.Close, contentDescription = "Clear structure search", tint = TextSecondary)
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = StudioCard,
              unfocusedContainerColor = StudioCard,
              focusedBorderColor = StudioCyan,
              unfocusedBorderColor = StudioBorder
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_structures_search")
          )

          Spacer(modifier = Modifier.height(8.dp))

          // Mode Filter Row (All | Preserve | Original)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf(
              Triple("All", "All (${allStructures.size})", "structures_mode_all"),
              Triple("Preserve", "Preserve (Extend)", "structures_mode_preserve"),
              Triple("Original", "Original (Create)", "structures_mode_original")
            ).forEach { (key, label, tag) ->
              val isSel = modeFilter == key
              val accent = when (key) {
                "Preserve" -> AmberGold
                "Original" -> StudioCyan
                else -> StudioWinner
              }
              Surface(
                color = if (isSel) accent else StudioCardElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .weight(1f)
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .border(1.dp, if (isSel) accent else StudioBorder, RoundedCornerShape(10.dp))
                  .clickable { modeFilter = key }
                  .semantics {
                    role = Role.Tab
                    selected = isSel
                    contentDescription = "Filter structures by $label"
                  }
                  .testTag(tag)
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                    color = if (isSel) Color.Black else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          // Archetype Chips
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            items(StructureArchetype.entries) { arch ->
              val isSel = selectedArchetype == arch
              Surface(
                color = if (isSel) StudioCyan else StudioCardElevated,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .border(0.75.dp, if (isSel) StudioCyan else StudioBorder, RoundedCornerShape(16.dp))
                  .clickable { archetypeFilter = arch.name }
                  .semantics {
                    role = Role.Button
                    selected = isSel
                    contentDescription = "Filter archetype ${arch.label}"
                  }
                  .testTag("structures_archetype_${arch.name}")
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                  Text(
                    text = arch.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isSel) Color.Black else TextPrimary,
                    maxLines = 1,
                    softWrap = false
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          // Grouped & Labeled Structure List
          LazyColumn(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .testTag("structures_picker_list"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
          ) {
            if (filteredStructures.isEmpty()) {
              item {
                Surface(
                  color = StudioCard,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                ) {
                  Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                  ) {
                    Text("No structures match these filters", style = MaterialTheme.typography.titleSmall, color = AmberGold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                      text = "Reset search, mode, or favorites to view all ${allStructures.size} structures.",
                      style = MaterialTheme.typography.bodySmall,
                      color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                      onClick = {
                        searchQuery = ""
                        modeFilter = "All"
                        archetypeFilter = StructureArchetype.ALL.name
                        favoritesOnly = false
                      },
                      modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                      Text("Reset Filters", color = StudioCyan, fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
            } else {
              if (preserveItems.isNotEmpty()) {
                item(key = "header_preserve_group") {
                  StructureModeGroupHeader(
                    title = "PRESERVE (Extend) · Sample-Locked Arrangements",
                    count = preserveItems.size,
                    accent = AmberGold
                  )
                }
                items(preserveItems, key = { it.id }) { item ->
                  StructureOptionCard(
                    item = item,
                    isSelected = item.id == selectedStructure?.id,
                    isFavorite = favoriteStructureIds.contains(item.id),
                    onSelect = { selectedId = item.id },
                    onToggleFavorite = { onToggleFavorite(item.id) }
                  )
                }
              }
              if (originalItems.isNotEmpty()) {
                item(key = "header_original_group") {
                  StructureModeGroupHeader(
                    title = "ORIGINAL (Create) · Original Beat Arrangements",
                    count = originalItems.size,
                    accent = StudioCyan
                  )
                }
                items(originalItems, key = { it.id }) { item ->
                  StructureOptionCard(
                    item = item,
                    isSelected = item.id == selectedStructure?.id,
                    isFavorite = favoriteStructureIds.contains(item.id),
                    onSelect = { selectedId = item.id },
                    onToggleFavorite = { onToggleFavorite(item.id) }
                  )
                }
              }
            }
          }

          // Live Preview & Insertion Panel
          AnimatedVisibility(visible = selectedStructure != null) {
            selectedStructure?.let { sel ->
              val isSelPreserve = sel.mode == JobType.PRESERVE
              val accent = if (isSelPreserve) AmberGold else StudioCyan
              val charFraction = (sel.chars.toFloat() / LYRICS_LIMIT.toFloat()).coerceIn(0f, 1f)
              val previewScroll = rememberScrollState()

              Surface(
                color = StudioCard,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                  .testTag("structure_live_preview_panel")
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                      Text(
                        text = "LIVE PREVIEW · ${sel.title}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                          imageVector = Icons.Default.CheckCircle,
                          contentDescription = null,
                          tint = if (sel.endsWithEndTag && sel.withinLimit) StudioWinner else StudioMiss,
                          modifier = Modifier.size(13.dp)
                        )
                        Text(
                          text = if (sel.endsWithEndTag) "Meta-tags only · Ends with [End]" else "Missing [End] closure",
                          style = MaterialTheme.typography.labelSmall,
                          color = if (sel.endsWithEndTag) StudioWinner else StudioMiss,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                    }

                    Text(
                      text = "${sel.chars} / $LYRICS_LIMIT c",
                      style = MonospaceMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                      color = if (sel.withinLimit) StudioCyan else StudioMiss,
                      modifier = Modifier.testTag("structure_preview_char_count")
                    )
                  }

                  LinearProgressIndicator(
                    progress = { charFraction },
                    color = if (sel.withinLimit) accent else StudioMiss,
                    trackColor = StudioCardElevated,
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(4.dp)
                      .clip(RoundedCornerShape(2.dp))
                  )

                  Surface(
                    color = StudioBg,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .heightIn(min = 72.dp, max = 148.dp)
                      .border(0.75.dp, StudioBorder, RoundedCornerShape(8.dp))
                  ) {
                    Text(
                      text = sel.text,
                      style = MonospacePrompt.copy(fontSize = 11.sp, lineHeight = 16.sp),
                      color = TextPrimary,
                      modifier = Modifier
                        .verticalScroll(previewScroll)
                        .padding(10.dp)
                        .testTag("structure_preview_text")
                    )
                  }

                  FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Surface(
                      color = if (syncBuildMode) AmberContainer else StudioCardElevated,
                      shape = RoundedCornerShape(8.dp),
                      modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, if (syncBuildMode) AmberGold else StudioBorder, RoundedCornerShape(8.dp))
                        .clickable { syncBuildMode = !syncBuildMode }
                        .testTag("structure_sync_mode_toggle")
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                      ) {
                        if (syncBuildMode) {
                          Icon(Icons.Default.Check, contentDescription = null, tint = AmberGold, modifier = Modifier.size(14.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                          text = if (syncBuildMode) "Sync Route: ${if (isSelPreserve) "Preserve" else "Original"}" else "Lyrics Box Only",
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                          color = if (syncBuildMode) AmberGold else TextSecondary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      OutlinedButton(
                        onClick = { onCopyStructure(sel) },
                        border = BorderStroke(1.dp, StudioBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                          .testTag("action_copy_selected_structure")
                      ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                      }

                      Button(
                        onClick = { onApplyStructure(sel, syncBuildMode) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                          .testTag("action_apply_selected_structure")
                      ) {
                        Text(
                          text = "Apply Structure",
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
    }
  }
}

@Composable
private fun StructureModeGroupHeader(
  title: String,
  count: Int,
  accent: Color
) {
  Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f).padding(end = 8.dp)
      )
      Text(
        text = "$count",
        style = MonospaceMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
        color = accent
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    HorizontalDivider(color = accent.copy(alpha = 0.35f))
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StructureOptionCard(
  item: UnifiedStructureItem,
  isSelected: Boolean,
  isFavorite: Boolean,
  onSelect: () -> Unit,
  onToggleFavorite: () -> Unit
) {
  val isPreserve = item.mode == JobType.PRESERVE
  val accent = if (isPreserve) AmberGold else StudioCyan
  Surface(
    color = if (isSelected) StudioCardElevated else StudioCard,
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 48.dp)
      .clip(RoundedCornerShape(10.dp))
      .border(
        width = if (isSelected) 1.5.dp else 1.dp,
        color = if (isSelected) accent else StudioBorder,
        shape = RoundedCornerShape(10.dp)
      )
      .clickable(onClick = onSelect)
      .testTag("structure_item_${item.id}")
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Surface(
            color = if (isPreserve) AmberContainer else CyanContainer,
            shape = RoundedCornerShape(4.dp)
          ) {
            Text(
              text = if (isPreserve) "PRESERVE" else "ORIGINAL",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
              color = accent,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
          Surface(
            color = StudioBg,
            shape = RoundedCornerShape(4.dp)
          ) {
            Text(
              text = item.archetype.label,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = TextSecondary,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
          if (item.isExpandedAddition) {
            Surface(
              color = StudioWinner.copy(alpha = 0.2f),
              shape = RoundedCornerShape(4.dp)
            ) {
              Text(
                text = "NEW V6",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = StudioWinner,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }
          }
          Text(
            text = "${item.chars}c",
            style = MonospaceMetric.copy(fontSize = 10.sp),
            color = TextMuted
          )
        }

        Text(
          text = item.title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = TextPrimary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = item.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }

      IconButton(
        onClick = onToggleFavorite,
        modifier = Modifier
          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          .testTag("structure_fav_${item.id}")
      ) {
        Icon(
          imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
          contentDescription = if (isFavorite) "Unfavorite ${item.title}" else "Favorite ${item.title}",
          tint = if (isFavorite) AmberGold else TextMuted
        )
      }
    }
  }
}
