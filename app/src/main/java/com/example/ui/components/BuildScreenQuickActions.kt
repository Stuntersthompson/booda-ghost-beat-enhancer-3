package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SlotTemplate
import com.example.ui.theme.*
import com.example.viewmodel.RandomizeLockOptions
import com.example.viewmodel.RandomizeScope

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuildQuickActionsSection(
  slotTemplates: List<SlotTemplate>,
  selectedRandomizeScope: RandomizeScope,
  randomizeLocks: RandomizeLockOptions,
  hasRandomizeUndo: Boolean,
  structuresCount: Int,
  onInjectSlot: () -> Unit,
  onOpenSlotCustomizer: () -> Unit,
  onSelectSlotTemplate: (Int) -> Unit,
  onRandomizeAll: (RandomizeScope) -> Unit,
  onSelectRandomizeScope: (RandomizeScope) -> Unit,
  onUpdateRandomizeLocks: (RandomizeLockOptions) -> Unit,
  onUndoRandomize: () -> Unit,
  onOpenStructuresPicker: () -> Unit,
  onOpenGenreTemplates: () -> Unit,
  onOpenSavedSessions: () -> Unit,
  onOpenSaveSession: () -> Unit
) {
  var showSlotPickerMenu by remember { mutableStateOf(false) }
  var showRandomizeScopeMenu by remember { mutableStateOf(false) }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Button(
          onClick = onInjectSlot,
          colors = ButtonDefaults.buttonColors(containerColor = StudioCardElevated),
          shape = RoundedCornerShape(8.dp),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
          modifier = Modifier
            .weight(1f)
            .defaultMinSize(minHeight = 48.dp)
            .testTag("action_inject_slot")
        ) {
          Icon(Icons.Default.Bolt, contentDescription = null, tint = AmberGold, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Slot Inject", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary, maxLines = 1, softWrap = false)
        }
        Box {
          FilledTonalIconButton(
            onClick = { showSlotPickerMenu = true },
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = StudioCardElevated),
            modifier = Modifier
              .size(48.dp)
              .testTag("action_slot_picker")
          ) {
            Icon(
              imageVector = Icons.Default.ArrowDropDown,
              contentDescription = "Choose or customize slot template",
              tint = AmberGold
            )
          }
          DropdownMenu(
            expanded = showSlotPickerMenu,
            onDismissRequest = { showSlotPickerMenu = false }
          ) {
            DropdownMenuItem(
              text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Tune, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Customize Slots…", fontWeight = FontWeight.Bold, color = StudioCyan)
                }
              },
              onClick = {
                showSlotPickerMenu = false
                onOpenSlotCustomizer()
              }
            )
            HorizontalDivider(color = StudioBorder)
            slotTemplates.forEachIndexed { idx, slot ->
              DropdownMenuItem(
                text = {
                  Column {
                    Text(
                      text = "Slot #${slot.id} · ${slot.applicability}",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = AmberGold
                    )
                    Text(
                      text = slot.slots.joinToString(", ").ifBlank { slot.text },
                      style = MaterialTheme.typography.labelSmall,
                      color = TextSecondary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                },
                onClick = {
                  onSelectSlotTemplate(idx)
                  showSlotPickerMenu = false
                }
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Button(
          onClick = { onRandomizeAll(selectedRandomizeScope) },
          colors = ButtonDefaults.buttonColors(containerColor = StudioCardElevated),
          shape = RoundedCornerShape(8.dp),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
          modifier = Modifier
            .weight(1f)
            .defaultMinSize(minHeight = 48.dp)
            .testTag("action_randomize_all")
        ) {
          Icon(Icons.Default.Shuffle, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = when (selectedRandomizeScope) {
              RandomizeScope.FULL -> "Randomize"
              RandomizeScope.DRUMS_AND_EXCLUDE -> "Drums+Excl"
              RandomizeScope.SLIDERS_ONLY -> "Sliders"
              RandomizeScope.TWIST_CURRENT_LANE -> "Twist Lane"
            },
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
            maxLines = 1,
            softWrap = false
          )
        }
        Box {
          FilledTonalIconButton(
            onClick = { showRandomizeScopeMenu = true },
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = StudioCardElevated),
            modifier = Modifier
              .size(48.dp)
              .testTag("action_randomize_scope")
          ) {
            Icon(
              imageVector = Icons.Default.Tune,
              contentDescription = "Choose Randomize scope and locks",
              tint = StudioCyan,
              modifier = Modifier.size(18.dp)
            )
          }
          DropdownMenu(
            expanded = showRandomizeScopeMenu,
            onDismissRequest = { showRandomizeScopeMenu = false }
          ) {
            RandomizeScope.entries.forEach { scope ->
              DropdownMenuItem(
                text = {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = scope.label,
                      fontWeight = if (scope == selectedRandomizeScope) FontWeight.Bold else FontWeight.Normal,
                      color = if (scope == selectedRandomizeScope) StudioCyan else TextPrimary
                    )
                    if (scope == selectedRandomizeScope) {
                      Spacer(modifier = Modifier.width(6.dp))
                      Icon(Icons.Default.Check, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(14.dp))
                    }
                  }
                },
                onClick = {
                  onSelectRandomizeScope(scope)
                  showRandomizeScopeMenu = false
                  onRandomizeAll(scope)
                }
              )
            }
            HorizontalDivider(color = StudioBorder)
            LockMenuCheckboxItem("Lock Lane", randomizeLocks.lockLane, TextPrimary) {
              onUpdateRandomizeLocks(randomizeLocks.copy(lockLane = !randomizeLocks.lockLane))
            }
            LockMenuCheckboxItem("Lock Exclude", randomizeLocks.lockExclude, TextPrimary) {
              onUpdateRandomizeLocks(randomizeLocks.copy(lockExclude = !randomizeLocks.lockExclude))
            }
            LockMenuCheckboxItem("Lock Sliders", randomizeLocks.lockSliders, TextPrimary) {
              onUpdateRandomizeLocks(randomizeLocks.copy(lockSliders = !randomizeLocks.lockSliders))
            }
            LockMenuCheckboxItem("BPM-Aware Matching", randomizeLocks.bpmAwareMatching, StudioCyan) {
              onUpdateRandomizeLocks(randomizeLocks.copy(bpmAwareMatching = !randomizeLocks.bpmAwareMatching))
            }
          }
        }
      }
    }

    if (hasRandomizeUndo) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        OutlinedButton(
          onClick = onUndoRandomize,
          border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.65f)),
          shape = RoundedCornerShape(8.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("action_undo_randomize")
        ) {
          Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Undo Roll", color = StudioCyan, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
        }
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
      OutlinedButton(
        onClick = onOpenStructuresPicker,
        border = BorderStroke(1.dp, StudioWinner.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier
          .weight(1f)
          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          .testTag("action_open_structures_picker")
      ) {
        Icon(Icons.AutoMirrored.Filled.PlaylistAddCheck, contentDescription = null, tint = StudioWinner, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Structures ($structuresCount)",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = StudioWinner,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }

    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      OutlinedButton(
        onClick = onOpenGenreTemplates,
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        modifier = Modifier.weight(1f).defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("build_shortcut_templates")
      ) {
        Icon(Icons.Default.DashboardCustomize, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text("Genre Templates", color = NeonCyan, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
      }

      OutlinedButton(
        onClick = onOpenSavedSessions,
        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        modifier = Modifier.weight(1f).defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("build_shortcut_sessions")
      ) {
        Icon(Icons.Default.History, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text("Saved Sessions", color = NeonPurple, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
      }

      OutlinedButton(
        onClick = onOpenSaveSession,
        border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("build_shortcut_save_session")
      ) {
        Icon(Icons.Default.Save, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text("Save Session", color = NeonMagenta, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
      }
    }
  }
}

@Composable
private fun LockMenuCheckboxItem(
  label: String,
  checked: Boolean,
  textColor: androidx.compose.ui.graphics.Color,
  onToggle: () -> Unit
) {
  DropdownMenuItem(
    text = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, color = textColor)
      }
    },
    onClick = onToggle
  )
}
