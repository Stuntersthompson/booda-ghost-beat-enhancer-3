package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.*
import com.example.data.repository.PromptSessionRepository
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavedSessionsScreen(viewModel: MainViewModel) {
  val context = LocalContext.current
  val sessions by viewModel.savedSessions.collectAsStateWithLifecycle()
  val searchQuery by viewModel.sessionSearchQuery.collectAsStateWithLifecycle()
  val modeFilter by viewModel.sessionModeFilter.collectAsStateWithLifecycle()
  val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
  val lastDeletedSession by viewModel.lastDeletedSession.collectAsStateWithLifecycle()
  val batchSelectedIds by viewModel.batchSelectedSessionIds.collectAsStateWithLifecycle()

  val activeLane by viewModel.activeLane.collectAsStateWithLifecycle()
  val jobType by viewModel.jobType.collectAsStateWithLifecycle()
  val audioAnalysis by viewModel.audioAnalysis.collectAsStateWithLifecycle()

  var batchMode by rememberSaveable { mutableStateOf(false) }
  var pendingBatchFilename by rememberSaveable { mutableStateOf("booda_sessions_batch.txt") }
  var pendingBatchIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }

  var showSaveDialog by rememberSaveable { mutableStateOf(false) }
  var saveTitleInput by rememberSaveable { mutableStateOf("") }
  var sessionBeingRenamed by remember { mutableStateOf<PromptSessionEntity?>(null) }
  var renameTitleInput by rememberSaveable { mutableStateOf("") }

  val filteredSessions = remember(sessions, searchQuery, modeFilter) {
    PromptSessionRepository.filterSessions(
      sessions = sessions,
      query = searchQuery,
      modeFilter = modeFilter
    )
  }

  val selectedBatchSessions = remember(sessions, filteredSessions, batchSelectedIds, batchMode) {
    if (batchMode && batchSelectedIds.isNotEmpty()) {
      sessions.filter { it.id in batchSelectedIds }
    } else {
      filteredSessions
    }
  }

  val batchExportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/plain")
  ) { uri: Uri? ->
    if (uri != null) {
      val chosen = if (pendingBatchIds.isNotEmpty()) {
        sessions.filter { it.id in pendingBatchIds }
      } else {
        filteredSessions
      }
      if (chosen.isNotEmpty()) {
        viewModel.exportSessionsBatchToUri(
          context = context,
          uri = uri,
          sessionsToExport = chosen,
          filename = pendingBatchFilename
        )
      }
    }
  }

  val autoFallbackPreview = remember(activeLane, jobType, audioAnalysis) {
    val bpmHint = audioAnalysis?.takeIf { it.isAudioMeasured }?.bpm?.let { "${it.toInt()} BPM" } ?: ""
    PromptSessionEntity.buildFallbackTitle(
      activeLane = activeLane,
      bpmHint = bpmHint,
      jobType = jobType
    )
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(StudioBg)
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 14.dp)
        .testTag("saved_sessions_list"),
      contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "SAVED PROMPT SESSIONS",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
              color = NeonCyan
            )
            Text(
              text = "Auto-captured on copy/export or saved manually with full sliders & 3-box state.",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              saveTitleInput = ""
              showSaveDialog = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("action_open_save_session_dialog")
          ) {
            Icon(Icons.Default.Save, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Save Now",
              color = Color.Black,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black)
            )
          }
        }
      }

      if (lastDeletedSession != null) {
        val deleted = lastDeletedSession!!
        item {
          Surface(
            color = StudioCardElevated,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.7f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("sessions_undo_delete_banner")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Deleted '${deleted.resolveDisplayTitle()}'",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
              TextButton(
                onClick = { viewModel.undoDeleteSavedSession(context) },
                modifier = Modifier
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .testTag("action_undo_delete_session")
              ) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Undo", color = NeonMagenta, fontWeight = FontWeight.Bold)
              }
              IconButton(
                onClick = { viewModel.dismissSessionDeleteUndo() },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              ) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss delete banner", tint = TextMuted, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.setSessionSearchQuery(it) },
            placeholder = { Text("Search session title, lane, prompt, or BPM…", color = TextMuted) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NeonCyan) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { viewModel.setSessionSearchQuery("") },
                  modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                  Icon(Icons.Default.Clear, contentDescription = "Clear session search", tint = TextSecondary)
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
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
              .testTag("sessions_search_input")
          )

          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            listOf("All" to "All (${sessions.size})", "Preserve" to "Preserve", "Original" to "Original").forEach { (key, label) ->
              val selected = modeFilter.equals(key, ignoreCase = true)
              FilterChip(
                selected = selected,
                onClick = { viewModel.setSessionModeFilter(key) },
                label = {
                  Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = if (key == "Original") NeonMagentaContainer else NeonCyanContainer,
                  selectedLabelColor = if (key == "Original") OnNeonMagentaContainer else OnNeonCyanContainer,
                  containerColor = StudioCard,
                  labelColor = TextSecondary
                ),
                modifier = Modifier
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .testTag("sessions_mode_${key.lowercase()}")
              )
            }
          }

          if (filteredSessions.isNotEmpty()) {
            Surface(
              color = StudioCard,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, if (batchMode) NeonMagenta.copy(alpha = 0.65f) else StudioBorder),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("sessions_batch_toolbar")
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  OutlinedButton(
                    onClick = {
                      batchMode = !batchMode
                      if (!batchMode) viewModel.clearSessionBatchSelection()
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (batchMode) NeonMagenta else NeonCyan.copy(alpha = 0.65f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                      .testTag("sessions_toggle_batch_mode")
                  ) {
                    Icon(
                      imageVector = if (batchMode) Icons.Default.DoneAll else Icons.Default.Checklist,
                      contentDescription = null,
                      tint = if (batchMode) NeonMagenta else NeonCyan,
                      modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = if (batchMode) "Done (${batchSelectedIds.size})" else "Batch Select",
                      color = if (batchMode) NeonMagenta else NeonCyan,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                  }

                  Button(
                    onClick = {
                      val list = selectedBatchSessions
                      val fname = SessionBatchExportFormatter.buildBatchFilename(list.size)
                      pendingBatchFilename = fname
                      pendingBatchIds = list.map { it.id }
                      batchExportLauncher.launch(fname)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                      .testTag("sessions_batch_export_txt")
                  ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "Export .txt (${selectedBatchSessions.size})",
                      color = Color.Black,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black)
                    )
                  }

                  OutlinedButton(
                    onClick = { viewModel.shareSavedSessionsBatch(context, selectedBatchSessions) },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.65f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                      .testTag("sessions_batch_share")
                  ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "Quick Share",
                      color = NeonMagenta,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                  }
                }

                AnimatedVisibility(visible = batchMode) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    TextButton(
                      onClick = { viewModel.selectAllFilteredSessions(filteredSessions) },
                      modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("sessions_select_all_filtered")
                    ) {
                      Text("Select Filtered (${filteredSessions.size})", color = NeonCyan, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    if (batchSelectedIds.isNotEmpty()) {
                      TextButton(
                        onClick = { viewModel.clearSessionBatchSelection() },
                        modifier = Modifier
                          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                          .testTag("sessions_clear_batch_selection")
                      ) {
                        Text("Clear", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      if (filteredSessions.isEmpty()) {
        item {
          Surface(
            color = StudioCard,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Default.History, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(28.dp))
              Text(
                text = if (sessions.isEmpty()) "No saved prompt sessions yet" else "No matching sessions",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
              )
              Text(
                text = if (sessions.isEmpty()) {
                  "Tap 'Save Now' or copy/export any prompt in Build or Simple to capture your full workstation session."
                } else {
                  "Try clearing your search or switching mode filters."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
              )
            }
          }
        }
      } else {
        items(filteredSessions, key = { it.id }) { session ->
          SavedSessionCard(
            session = session,
            isActive = activeSessionId == session.id,
            batchMode = batchMode,
            isSelectedForBatch = batchSelectedIds.contains(session.id),
            onToggleBatchSelect = { viewModel.toggleSessionBatchSelection(session.id) },
            onReopen = { viewModel.reopenSavedSession(session, navigateToBuild = true, context = context) },
            onShare = { viewModel.shareSavedSession(context, session) },
            onRename = {
              sessionBeingRenamed = session
              renameTitleInput = session.title
            },
            onDelete = { viewModel.deleteSavedSession(session, context = context) }
          )
        }
      }
    }
  }

  if (showSaveDialog) {
    AlertDialog(
      onDismissRequest = { showSaveDialog = false },
      containerColor = StudioCardElevated,
      titleContentColor = NeonCyan,
      title = { Text("Save Prompt Session", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Assign an optional title, or leave blank to use auto label: $autoFallbackPreview",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
          OutlinedTextField(
            value = saveTitleInput,
            onValueChange = { saveTitleInput = it },
            label = { Text("Session title (optional)") },
            placeholder = { Text(autoFallbackPreview, color = TextMuted) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("save_session_title_input")
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.saveCurrentSession(title = saveTitleInput, captureSource = "Manual", context = context)
            showSaveDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("save_session_confirm_button")
        ) {
          Text("Save Session", color = Color.Black, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showSaveDialog = false },
          modifier = Modifier.defaultMinSize(minHeight = 48.dp)
        ) {
          Text("Cancel", color = TextSecondary)
        }
      }
    )
  }

  val renaming = sessionBeingRenamed
  if (renaming != null) {
    AlertDialog(
      onDismissRequest = { sessionBeingRenamed = null },
      containerColor = StudioCardElevated,
      titleContentColor = NeonMagenta,
      title = { Text("Rename Prompt Session", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Enter a new title (leave empty to revert to auto lane/BPM label).",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
          OutlinedTextField(
            value = renameTitleInput,
            onValueChange = { renameTitleInput = it },
            label = { Text("Session title") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("session_rename_input")
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.renameSavedSession(renaming.id, renameTitleInput, context)
            sessionBeingRenamed = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("session_rename_confirm")
        ) {
          Text("Save Name", color = Color.Black, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { sessionBeingRenamed = null },
          modifier = Modifier.defaultMinSize(minHeight = 48.dp)
        ) {
          Text("Cancel", color = TextSecondary)
        }
      }
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedSessionCard(
  session: PromptSessionEntity,
  isActive: Boolean,
  batchMode: Boolean,
  isSelectedForBatch: Boolean,
  onToggleBatchSelect: () -> Unit,
  onReopen: () -> Unit,
  onShare: () -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit
) {
  val mode = session.resolveJobType()
  val isPreserve = mode == JobType.PRESERVE
  val dateFmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.US) }
  val createdStr = remember(session.createdAt) { dateFmt.format(Date(session.createdAt)) }
  val updatedStr = remember(session.updatedAt) { dateFmt.format(Date(session.updatedAt)) }

  Surface(
    color = if (isActive || isSelectedForBatch) StudioCardElevated else StudioCard,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(
      width = if (isActive || isSelectedForBatch) 1.5.dp else 1.dp,
      color = when {
        isSelectedForBatch -> NeonMagenta
        isActive -> NeonCyan
        else -> StudioBorder
      }
    ),
    modifier = Modifier
      .fillMaxWidth()
      .then(if (batchMode) Modifier.clip(RoundedCornerShape(12.dp)).clickable { onToggleBatchSelect() } else Modifier)
      .testTag("saved_session_card_${session.id}")
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        if (batchMode) {
          Checkbox(
            checked = isSelectedForBatch,
            onCheckedChange = { onToggleBatchSelect() },
            colors = CheckboxDefaults.colors(checkedColor = NeonMagenta, checkmarkColor = Color.Black),
            modifier = Modifier
              .size(48.dp)
              .testTag("session_batch_checkbox_${session.id}")
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = session.resolveDisplayTitle(),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
            color = if (isActive) NeonCyan else TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${session.activeLane} · ${if (isPreserve) "Preserve (Extend)" else "Original (Create)"} · ${session.captureSource}",
            style = MaterialTheme.typography.labelSmall,
            color = if (isPreserve) NeonCyan else NeonMagenta
          )
          Text(
            text = "Created $createdStr · Modified $updatedStr",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextMuted
          )
        }
        Surface(
          color = StudioSurface,
          shape = RoundedCornerShape(6.dp),
          border = BorderStroke(0.5.dp, StudioBorder)
        ) {
          Text(
            text = "V${session.variety} W${session.weirdness} S${session.styleInfluence} A${session.audioInfluence}",
            style = MonospaceMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
          )
        }
      }

      if (session.stylePrompt.isNotBlank()) {
        Text(
          text = "Style: ${session.stylePrompt}",
          style = MaterialTheme.typography.bodySmall,
          color = TextPrimary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }

      Text(
        text = "Style ${session.stylePrompt.length}c · Map ${session.lyricsMap.length}c · Excl ${session.excludeText.length}c",
        style = MonospaceMetric.copy(fontSize = 10.sp),
        color = TextMuted
      )

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Button(
          onClick = onReopen,
          colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
          shape = RoundedCornerShape(8.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Reopen session ${session.resolveDisplayTitle()}" }
            .testTag("session_reopen_${session.id}")
        ) {
          Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Reopen", color = Color.Black, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black))
        }

        OutlinedButton(
          onClick = onShare,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Share session ${session.resolveDisplayTitle()}" }
            .testTag("session_share_${session.id}")
        ) {
          Icon(Icons.Default.Share, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Share", color = NeonCyan, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
        }

        OutlinedButton(
          onClick = onRename,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.6f)),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Rename session ${session.resolveDisplayTitle()}" }
            .testTag("session_rename_${session.id}")
        ) {
          Icon(Icons.Default.Edit, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Rename", color = NeonPurple, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
        }

        OutlinedButton(
          onClick = onDelete,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, StudioMiss.copy(alpha = 0.55f)),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Delete session ${session.resolveDisplayTitle()}" }
            .testTag("session_delete_${session.id}")
        ) {
          Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = StudioMiss, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Delete", color = StudioMiss, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
        }
      }
    }
  }
}
