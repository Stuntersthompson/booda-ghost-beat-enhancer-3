package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.*
import com.example.ui.theme.*
import com.example.viewmodel.ClipboardFeedbackState
import com.example.viewmodel.MainViewModel

@Composable
fun BuildHandoffChecklistCard(
  isPreserve: Boolean,
  hasLockLine: Boolean,
  hasEndTag: Boolean,
  styleLength: Int,
  excludeLength: Int,
  lyricsLength: Int,
  variety: Int,
  weirdness: Int,
  styleInfluence: Int,
  audioInfluence: Int,
  handoffStepsDone: Set<Int>,
  onToggleStep: (Int) -> Unit,
  onCopyStep: (Int) -> Unit
) {
  val doneCount = handoffStepsDone.size
  Surface(
    color = StudioCard,
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
      .testTag("suno_handoff_card")
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.AutoMirrored.Filled.PlaylistAddCheck, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("SUNO V6 HANDOFF CHECKLIST", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AmberGold)
        }
        Surface(color = if (doneCount == 5) Color(0x3310B981) else StudioCardElevated, shape = RoundedCornerShape(6.dp)) {
          Text(
            text = "$doneCount OF 5 READY",
            style = MonospaceMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = if (doneCount == 5) StudioWinner else StudioCyan,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      HandoffStepItem(
        title = if (isPreserve) "Route: Extend (Audio Influence $audioInfluence)" else "Route: Create (Standard)",
        sub = if (isPreserve) "Locks uploaded audio backbone" else "Fresh generative beat",
        isDone = handoffStepsDone.contains(1),
        onToggle = { onToggleStep(1) },
        onCopy = { onCopyStep(1) }
      )
      HandoffStepItem(
        title = "Style of Music Box ($styleLength/1000c)",
        sub = if (isPreserve && hasLockLine) "Preserve lock line included" else "Base style + lane sound design",
        isDone = handoffStepsDone.contains(2),
        onToggle = { onToggleStep(2) },
        onCopy = { onCopyStep(2) }
      )
      HandoffStepItem(
        title = "Exclude Styles Box ($excludeLength/1000c)",
        sub = "Anti-hallucination & clean textures",
        isDone = handoffStepsDone.contains(3),
        onToggle = { onToggleStep(3) },
        onCopy = { onCopyStep(3) }
      )
      HandoffStepItem(
        title = "Lyrics Box Structure ($lyricsLength/5000c)",
        sub = if (hasEndTag) "16-section map ending with [End]" else "Structure map",
        isDone = handoffStepsDone.contains(4),
        onToggle = { onToggleStep(4) },
        onCopy = { onCopyStep(4) }
      )
      HandoffStepItem(
        title = "Tested Parameter Sliders",
        sub = "Variety $variety · Weirdness $weirdness · Style $styleInfluence · Audio $audioInfluence",
        isDone = handoffStepsDone.contains(5),
        onToggle = { onToggleStep(5) },
        onCopy = { onCopyStep(5) }
      )
    }
  }
}

@Composable
private fun HandoffStepItem(
  title: String,
  sub: String,
  isDone: Boolean,
  onToggle: () -> Unit,
  onCopy: () -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      IconButton(onClick = onToggle, modifier = Modifier.minimumInteractiveComponentSize()) {
        Icon(
          imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
          contentDescription = if (isDone) "Mark $title incomplete" else "Mark $title complete",
          tint = if (isDone) StudioWinner else TextMuted,
          modifier = Modifier.size(20.dp)
        )
      }
      Spacer(modifier = Modifier.width(4.dp))
      Column {
        Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
        Text(sub, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
      }
    }
    IconButton(onClick = onCopy, modifier = Modifier.minimumInteractiveComponentSize()) {
      Icon(Icons.Default.ContentCopy, contentDescription = "Copy $title", tint = StudioCyan, modifier = Modifier.size(18.dp))
    }
  }
}

@Composable
fun BuildPreFlightAuditCard(
  isPreserve: Boolean,
  hasLockLine: Boolean,
  hasEndTag: Boolean,
  isStyleOk: Boolean,
  isLyricsOk: Boolean,
  isExcludeOk: Boolean,
  styleLength: Int,
  lyricsLength: Int,
  excludeLength: Int,
  detectedArtists: List<String>,
  variety: Int,
  fullyReady: Boolean,
  onAutoFixAll: () -> Unit
) {
  Surface(
    color = StudioCard,
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "PRE-FLIGHT READINESS AUDIT",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Surface(
          color = if (fullyReady) Color(0x3310B981) else Color(0x33EF4444),
          shape = RoundedCornerShape(6.dp)
        ) {
          Text(
            text = if (fullyReady) "READY FOR SUNO" else "NEEDS ATTENTION",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (fullyReady) StudioWinner else StudioMiss,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      ChecklistItem(
        title = if (isPreserve) "Preserve Lock Line Present" else "Original Route (No Lock Line Required)",
        isOk = !isPreserve || hasLockLine,
        note = if (isPreserve && !hasLockLine) "Required lock line missing from Style Box" else "Verified"
      )
      ChecklistItem(
        title = "Lyrics Box Closes With [End]",
        isOk = hasEndTag,
        note = if (!hasEndTag) "Missing closing [End] tag" else "Verified"
      )
      ChecklistItem(
        title = "Character Caps Under Limit",
        isOk = isStyleOk && isLyricsOk && isExcludeOk,
        note = "Style: $styleLength/1000 · Lyrics: $lyricsLength/5000 · Exclude: $excludeLength/1000"
      )
      ChecklistItem(
        title = "No Artist Names in Style",
        isOk = detectedArtists.isEmpty(),
        note = if (detectedArtists.isEmpty()) "Verified (zero blocked artist names)" else "Found: ${detectedArtists.joinToString(", ")} — strip before Suno submit"
      )
      if (variety > 0) {
        ChecklistItem(
          title = "Variety Slider Advisory",
          isOk = false,
          note = "Variety is $variety (>0 triggers Suno's prompt rewriter; set to 0 for verbatim prompt adherence)"
        )
      }

      if (!fullyReady) {
        Spacer(modifier = Modifier.height(10.dp))
        Button(
          onClick = onAutoFixAll,
          colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("action_build_autofix_all")
        ) {
          Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Auto-Fix All Issues", color = Color.Black, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
        }
      }
    }
  }
}

@Composable
private fun ChecklistItem(title: String, isOk: Boolean, note: String) {
  Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    Icon(
      imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.Cancel,
      contentDescription = if (isOk) "$title passed" else "$title needs attention",
      tint = if (isOk) StudioWinner else StudioMiss,
      modifier = Modifier.size(16.dp)
    )
    Spacer(modifier = Modifier.width(8.dp))
    Column {
      Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
      Text(note, style = MaterialTheme.typography.labelSmall, color = if (isOk) TextSecondary else StudioMiss)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuildBundleActionsBar(
  clipboardFeedback: ClipboardFeedbackState?,
  onCopyBundle: () -> Unit,
  onOpenExport: () -> Unit,
  onOpenSaveTake: () -> Unit,
  onCopyStyle: () -> Unit,
  onCopyLyrics: () -> Unit,
  onCopyExclude: () -> Unit
) {
  Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      val bundleCopied = clipboardFeedback?.label == "Suno Prompt Bundle"
      Button(
        onClick = onCopyBundle,
        colors = ButtonDefaults.buttonColors(containerColor = if (bundleCopied) StudioWinner else AmberGold),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .weight(1.25f)
          .defaultMinSize(minWidth = 112.dp, minHeight = 48.dp)
          .testTag("action_copy_bundle")
      ) {
        Icon(if (bundleCopied) Icons.Default.CheckCircle else Icons.Default.ContentCopy, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (bundleCopied) "Bundle Copied ✓" else "Copy Bundle",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
          color = Color.Black,
          maxLines = 1,
          softWrap = false
        )
      }

      OutlinedButton(
        onClick = onOpenExport,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.7f)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = StudioCardElevated),
        modifier = Modifier
          .weight(1f)
          .defaultMinSize(minWidth = 104.dp, minHeight = 48.dp)
          .semantics { contentDescription = "Preview, share, or save finalized Suno v6 prompt as .txt file" }
          .testTag("action_open_export_txt")
      ) {
        Icon(Icons.Default.Description, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Export .txt", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = AmberGold, maxLines = 1, softWrap = false)
      }

      Button(
        onClick = onOpenSaveTake,
        colors = ButtonDefaults.buttonColors(containerColor = StudioCyan),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .weight(0.95f)
          .defaultMinSize(minWidth = 104.dp, minHeight = 48.dp)
          .testTag("action_save_take")
      ) {
        Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Save Take", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = Color.Black, maxLines = 1, softWrap = false)
      }
    }

    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      QuickCopyStripChip(label = "Copy Style", copiedLabel = "Style ✓", isCopied = clipboardFeedback?.label == "Style Prompt", testTag = "build_quick_copy_style", onClick = onCopyStyle)
      QuickCopyStripChip(label = "Copy Lyrics", copiedLabel = "Lyrics ✓", isCopied = clipboardFeedback?.label == "Lyrics Map", testTag = "build_quick_copy_lyrics", onClick = onCopyLyrics)
      QuickCopyStripChip(label = "Copy Exclude", copiedLabel = "Exclude ✓", isCopied = clipboardFeedback?.label == "Exclude Styles", testTag = "build_quick_copy_exclude", onClick = onCopyExclude)
    }
  }
}

@Composable
private fun QuickCopyStripChip(
  label: String,
  copiedLabel: String,
  isCopied: Boolean,
  testTag: String,
  onClick: () -> Unit
) {
  OutlinedButton(
    onClick = onClick,
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(1.dp, if (isCopied) StudioWinner else StudioBorder),
    colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isCopied) Color(0x1810B981) else StudioCard),
    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag(testTag)
  ) {
    Icon(if (isCopied) Icons.Default.CheckCircle else Icons.Default.ContentCopy, contentDescription = null, tint = if (isCopied) StudioWinner else StudioCyan, modifier = Modifier.size(14.dp))
    Spacer(modifier = Modifier.width(4.dp))
    Text(if (isCopied) copiedLabel else label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (isCopied) StudioWinner else TextPrimary, maxLines = 1, softWrap = false)
  }
}

@Composable
fun BuildSaveSessionDialog(
  titleInput: String,
  onTitleChange: (String) -> Unit,
  autoLabel: String,
  onConfirmSave: () -> Unit,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = StudioCardElevated,
    titleContentColor = NeonCyan,
    title = { Text("Save Prompt Session", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Captures Style, Lyrics Map, Exclude, Simple prompt, lane, mode & all 4 sliders. Auto label if blank: $autoLabel",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary
        )
        OutlinedTextField(
          value = titleInput,
          onValueChange = { if (it.length <= 80) onTitleChange(it) },
          label = { Text("Session Title (Optional)") },
          placeholder = { Text(autoLabel, color = TextMuted) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("build_save_session_title_input")
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirmSave,
        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("build_save_session_confirm")
      ) {
        Text("Save Session", color = Color.Black, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
        Text("Cancel", color = TextSecondary)
      }
    }
  )
}

@Composable
fun BuildSaveTakeDialog(
  takeNameInput: String,
  onTakeNameChange: (String) -> Unit,
  beatTitleInput: String,
  onBeatTitleChange: (String) -> Unit,
  onConfirmSave: () -> Unit,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Save Take to Logbook", color = TextPrimary) },
    text = {
      Column {
        Text("Assign a name to log this Suno package and track its generation outcome (max 120 chars):", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = takeNameInput,
          onValueChange = { if (it.length <= 120) onTakeNameChange(it) },
          label = { Text("Take Name (${takeNameInput.length}/120)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("input_save_take_name")
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = beatTitleInput,
          onValueChange = { if (it.length <= 120) onBeatTitleChange(it) },
          label = { Text("Beat Title / Project (${beatTitleInput.length}/120)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("input_save_beat_title")
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirmSave,
        colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      ) {
        Text("Save Take", color = Color.Black)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
        Text("Cancel", color = TextSecondary)
      }
    },
    containerColor = StudioCardElevated
  )
}

@Composable
fun SlotInjectCustomizerDialog(
  viewModel: MainViewModel,
  initialSlotIdx: Int,
  onDismiss: () -> Unit,
  onInject: (slotIndex: Int, drum: String, bass808: String, texture: String, genre: String, append: Boolean) -> Unit
) {
  val activeLane by viewModel.activeLane.collectAsStateWithLifecycle()
  val templates = viewModel.bankRepo.slotTemplates
  var slotIdx by rememberSaveable { mutableIntStateOf(initialSlotIdx.coerceIn(0, (templates.size - 1).coerceAtLeast(0))) }
  var drumMove by rememberSaveable { mutableStateOf("") }
  var bass808Move by rememberSaveable { mutableStateOf("") }
  var textureMove by rememberSaveable { mutableStateOf("") }
  var genreOverride by rememberSaveable { mutableStateOf(activeLane) }
  var appendToStyle by rememberSaveable { mutableStateOf(false) }

  val previewText = remember(slotIdx, drumMove, bass808Move, textureMove, genreOverride) {
    viewModel.previewSlotInjection(slotIdx, drumMove, bass808Move, textureMove, genreOverride)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = StudioCardElevated,
    title = { Text("Customize Slot Inject", color = AmberGold, fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().testTag("slot_inject_customizer_dialog"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        if (templates.isNotEmpty()) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Template #${templates[slotIdx].id} (${slotIdx + 1}/${templates.size})", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = StudioCyan)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              TextButton(onClick = { slotIdx = if (slotIdx <= 0) templates.lastIndex else slotIdx - 1 }, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                Text("Prev", color = TextPrimary)
              }
              TextButton(onClick = { slotIdx = (slotIdx + 1) % templates.size }, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                Text("Next", color = AmberGold)
              }
            }
          }
        }
        OutlinedTextField(value = genreOverride, onValueChange = { genreOverride = it.take(40) }, label = { Text("[GENRE] / Lane", color = TextSecondary) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = drumMove, onValueChange = { drumMove = it.take(80) }, label = { Text("[DRUM MOVE] (blank = lane default)", color = TextSecondary) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = bass808Move, onValueChange = { bass808Move = it.take(80) }, label = { Text("[808 MOVE] (blank = lane default)", color = TextSecondary) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = textureMove, onValueChange = { textureMove = it.take(80) }, label = { Text("[TEXTURE] (blank = lane default)", color = TextSecondary) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
          Checkbox(checked = appendToStyle, onCheckedChange = { appendToStyle = it })
          Spacer(modifier = Modifier.width(6.dp))
          Text("Append to current Style instead of replacing", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
        }
        Surface(color = StudioBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
          Text(previewText, style = MonospacePrompt.copy(fontSize = 11.sp), color = StudioCyan, modifier = Modifier.padding(8.dp))
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onInject(slotIdx, drumMove, bass808Move, textureMove, genreOverride, appendToStyle) },
        colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("action_confirm_custom_slot_inject")
      ) {
        Text("Inject Slot", color = Color.Black, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
        Text("Cancel", color = TextSecondary)
      }
    }
  )
}
