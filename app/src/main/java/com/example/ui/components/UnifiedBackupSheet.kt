package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.repository.HistoryImportMode
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel

/**
 * Unified Full-Studio Backup & Sync Sheet (Schema v2 + backward compatible with v1 backups).
 * Covers Templates, Takes, Recent 20 History, Favorites, 41-Lane Mix Grid, Preferences & Active Snapshot.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UnifiedBackupSheet(
  viewModel: MainViewModel,
  onLaunchExportFile: () -> Unit,
  onLaunchImportFile: () -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val templates by viewModel.promptTemplates.collectAsStateWithLifecycle()
  val takes by viewModel.takesList.collectAsStateWithLifecycle()
  val history by viewModel.recentPromptHistory.collectAsStateWithLifecycle()
  val favorites by viewModel.allFavorites.collectAsStateWithLifecycle()
  val laneLayers by viewModel.laneLayerStates.collectAsStateWithLifecycle()

  var importJsonInput by remember { mutableStateOf("") }
  var importMode by remember { mutableStateOf(HistoryImportMode.MERGE) }
  var restoreSnapshot by remember { mutableStateOf(true) }

  val validation = remember(importJsonInput) {
    viewModel.validateFullStudioBackup(importJsonInput)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = StudioSurface,
    contentColor = TextPrimary,
    modifier = Modifier.testTag("unified_backup_sheet")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Backup, contentDescription = null, tint = AmberGold, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "UNIFIED STUDIO BACKUP (v2)",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
              color = AmberGold
            )
            Text(
              text = "Templates · Takes · History · Favorites · 41 Lanes · DSP",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary
            )
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize()
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close Unified Backup", tint = TextSecondary)
        }
      }

      // Live Inventory Summary Card
      Surface(
        color = StudioCard,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "CURRENT STUDIO SNAPSHOT",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = StudioCyan
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            InventoryPill("Templates: ${templates.size}")
            InventoryPill("Takes: ${takes.size}")
            InventoryPill("History: ${history.size}/20")
            InventoryPill("Favorites: ${favorites.size}")
            InventoryPill("Lanes: ${laneLayers.size}")
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Button(
              onClick = { viewModel.copyFullStudioBackupToClipboard(context) },
              colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("action_copy_full_backup_json")
            ) {
              Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Copy JSON", color = Color.Black, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
              onClick = onLaunchExportFile,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.6f)),
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("action_export_full_backup_file")
            ) {
              Icon(Icons.Default.SaveAlt, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save File", color = StudioCyan)
            }
          }
        }
      }

      // Restore / Import Section
      Surface(
        color = StudioCard,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "RESTORE / IMPORT BACKUP",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = AmberGold
            )
            OutlinedButton(
              onClick = onLaunchImportFile,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.6f)),
              modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("action_import_full_backup_file")
            ) {
              Icon(Icons.Default.FolderOpen, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Load .json File", color = StudioCyan)
            }
          }

          OutlinedTextField(
            value = importJsonInput,
            onValueChange = { importJsonInput = it },
            label = { Text("Paste Full Studio v2 or legacy v1 JSON") },
            minLines = 3,
            maxLines = 5,
            textStyle = MonospacePrompt.copy(fontSize = 11.sp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = StudioCyan,
              unfocusedBorderColor = StudioBorder,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_unified_backup_json")
          )

          if (importJsonInput.isNotBlank()) {
            Surface(
              color = if (validation.isValid) Color(0x2210B981) else Color(0x22EF4444),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("unified_backup_validation_badge")
            ) {
              val text = if (validation.isValid && validation.payload != null) {
                val p = validation.payload
                "Valid ${p.formatLabel}: ${p.templates.size} templates, ${p.takes.size} takes, ${p.history.size} history, ${p.favorites.size} favorites"
              } else {
                validation.errorMessage ?: "Invalid JSON format"
              }
              Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = if (validation.isValid) StudioWinner else StudioMiss,
                modifier = Modifier.padding(10.dp)
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            ModeChoiceChip(
              label = "Merge",
              selected = importMode == HistoryImportMode.MERGE,
              onClick = { importMode = HistoryImportMode.MERGE },
              modifier = Modifier
                .weight(1f)
                .testTag("backup_mode_merge")
            )
            ModeChoiceChip(
              label = "Replace",
              selected = importMode == HistoryImportMode.REPLACE,
              onClick = { importMode = HistoryImportMode.REPLACE },
              modifier = Modifier
                .weight(1f)
                .testTag("backup_mode_replace")
            )
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 48.dp)
              .clip(RoundedCornerShape(8.dp))
              .clickable { restoreSnapshot = !restoreSnapshot }
              .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Restore Build prompts & slider snapshot",
              style = MaterialTheme.typography.bodySmall,
              color = TextPrimary,
              modifier = Modifier.weight(1f)
            )
            Checkbox(
              checked = restoreSnapshot,
              onCheckedChange = { restoreSnapshot = it }
            )
          }

          Button(
            onClick = {
              viewModel.importFullStudioBackupJson(
                context = context,
                jsonStr = importJsonInput,
                mode = importMode,
                restoreSnapshot = restoreSnapshot
              )
              onDismiss()
            },
            enabled = validation.isValid,
            colors = ButtonDefaults.buttonColors(
              containerColor = AmberGold,
              disabledContainerColor = StudioCardElevated
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 48.dp)
              .testTag("action_restore_full_backup")
          ) {
            Icon(Icons.Default.Restore, contentDescription = null, tint = if (validation.isValid) Color.Black else TextMuted)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (importMode == HistoryImportMode.MERGE) "Merge Backup into Studio" else "Replace Studio from Backup",
              color = if (validation.isValid) Color.Black else TextMuted,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
    }
  }
}

@Composable
private fun InventoryPill(text: String) {
  Surface(
    color = StudioCardElevated,
    shape = RoundedCornerShape(6.dp),
    modifier = Modifier.border(0.5.dp, StudioBorder, RoundedCornerShape(6.dp))
  ) {
    Text(
      text = text,
      style = MonospaceMetric.copy(fontSize = 10.sp),
      color = TextPrimary,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    )
  }
}

@Composable
private fun ModeChoiceChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    color = if (selected) AmberContainer else StudioBg,
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(1.dp, if (selected) AmberGold else StudioBorder),
    modifier = modifier
      .defaultMinSize(minHeight = 48.dp)
      .clip(RoundedCornerShape(8.dp))
      .clickable { onClick() }
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = if (selected) AmberGold else TextSecondary
      )
    }
  }
}
