package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.data.model.EXCLUDE_LIMIT
import com.example.data.model.JobType
import com.example.data.model.LOCK_LINE
import com.example.data.model.LYRICS_LIMIT
import com.example.data.model.PromptExportFormat
import com.example.data.model.PromptExportSource
import com.example.data.model.SIMPLE_WORKING_LIMIT
import com.example.data.model.STYLE_LIMIT
import com.example.data.model.SunoComplianceAuditor
import com.example.data.model.SunoPromptExportFormatter
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel

/**
 * Shared Suno v6 Prompt Export (.txt) & Clipboard Handoff Sheet.
 * Launched from the Header Bar, Build Actions Bar, or Simple Composer.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PromptExportSheet(
  viewModel: MainViewModel,
  initialSource: PromptExportSource = PromptExportSource.BUILD_BOXES,
  onSaveTxtFile: (suggestedFilename: String, formattedText: String) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val jobType by viewModel.jobType.collectAsStateWithLifecycle()
  val activeLane by viewModel.activeLane.collectAsStateWithLifecycle()
  val stylePrompt by viewModel.stylePrompt.collectAsStateWithLifecycle()
  val lyricsMap by viewModel.lyricsMap.collectAsStateWithLifecycle()
  val excludeText by viewModel.excludeText.collectAsStateWithLifecycle()
  val simplePrompt by viewModel.simplePrompt.collectAsStateWithLifecycle()
  val variety by viewModel.variety.collectAsStateWithLifecycle()
  val weirdness by viewModel.weirdness.collectAsStateWithLifecycle()
  val styleInfluence by viewModel.styleInfluence.collectAsStateWithLifecycle()
  val audioInfluence by viewModel.audioInfluence.collectAsStateWithLifecycle()
  val audioAnalysis by viewModel.audioAnalysis.collectAsStateWithLifecycle()
  val clipboardFeedback by viewModel.clipboardFeedback.collectAsStateWithLifecycle()

  var selectedSourceName by rememberSaveable(initialSource) { mutableStateOf(initialSource.name) }
  var selectedFormatName by rememberSaveable { mutableStateOf(PromptExportFormat.SUNO_READY.name) }
  val selectedSource = remember(selectedSourceName) {
    PromptExportSource.entries.firstOrNull { it.name == selectedSourceName } ?: PromptExportSource.BUILD_BOXES
  }
  val selectedFormat = remember(selectedFormatName) {
    PromptExportFormat.entries.firstOrNull { it.name == selectedFormatName } ?: PromptExportFormat.SUNO_READY
  }

  val autoFilename = remember(activeLane, jobType, audioAnalysis, selectedSource) {
    viewModel.buildDefaultExportFilename(selectedSource)
  }
  var filenameInput by rememberSaveable(selectedSourceName) { mutableStateOf(autoFilename) }
  var hasCustomFilename by rememberSaveable(selectedSourceName) { mutableStateOf(false) }

  LaunchedEffect(autoFilename) {
    if (!hasCustomFilename) {
      filenameInput = autoFilename
    }
  }

  val safeFilename = remember(filenameInput, autoFilename) {
    SunoPromptExportFormatter.ensureTxtExtension(filenameInput, autoFilename)
  }

  val generatedTimestamp = remember { SunoPromptExportFormatter.defaultTimestampLabel() }

  val formattedPreview = remember(
    jobType,
    activeLane,
    stylePrompt,
    lyricsMap,
    excludeText,
    simplePrompt,
    variety,
    weirdness,
    styleInfluence,
    audioInfluence,
    audioAnalysis,
    selectedSource,
    selectedFormat,
    generatedTimestamp
  ) {
    viewModel.formatPromptForExport(
      source = selectedSource,
      format = selectedFormat,
      generatedAtLabel = generatedTimestamp
    )
  }

  val auditReport = remember(jobType, stylePrompt, lyricsMap, excludeText, variety, audioInfluence) {
    SunoComplianceAuditor.audit(
      jobType = jobType,
      stylePrompt = stylePrompt,
      lyricsMap = lyricsMap,
      excludeText = excludeText,
      variety = variety,
      audioInfluence = audioInfluence
    )
  }

  val simpleHeader = remember(simplePrompt) {
    SunoPromptExportFormatter.extractSimpleStyleHeader(simplePrompt)
  }
  val simpleArtists = remember(simplePrompt) {
    SunoComplianceAuditor.findArtistNamesInStyle(simplePrompt)
  }
  val simpleLockOk = jobType != JobType.PRESERVE || simplePrompt.contains(LOCK_LINE)
  val simpleCapsOk = simplePrompt.length <= SIMPLE_WORKING_LIMIT && simpleHeader.length <= STYLE_LIMIT
  val isSimpleCompliant = simpleLockOk && simpleCapsOk && simpleArtists.isEmpty() && simplePrompt.isNotBlank()
  val isBuildCompliant = auditReport.allPassed && auditReport.noArtistNames
  val isPreCheckPassing = if (selectedSource == PromptExportSource.BUILD_BOXES) isBuildCompliant else isSimpleCompliant

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = StudioSurface,
    contentColor = TextPrimary,
    modifier = Modifier.testTag("prompt_export_sheet")
  ) {
    Box(
      modifier = Modifier.fillMaxWidth(),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxWidth()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Header Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            Icon(
              imageVector = Icons.Default.Description,
              contentDescription = null,
              tint = AmberGold,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = "EXPORT .TXT & CLIPBOARD",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = AmberGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "$activeLane · ${if (jobType == JobType.PRESERVE) "PRESERVE (Extend)" else "ORIGINAL (Create)"}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("export_sheet_close")
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close prompt export sheet",
              tint = TextSecondary
            )
          }
        }

        // 1. Source & Format Controls
        Surface(
          color = StudioCard,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = "SOURCE & .TXT LAYOUT",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = StudioCyan
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              PromptExportSource.entries.forEach { src ->
                val isSelected = selectedSource == src
                FilterChip(
                  selected = isSelected,
                  onClick = {
                    selectedSourceName = src.name
                    hasCustomFilename = false
                    filenameInput = viewModel.buildDefaultExportFilename(src)
                  },
                  label = {
                    Text(
                      text = src.label,
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      maxLines = 1
                    )
                  },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AmberContainer,
                    selectedLabelColor = AmberGold,
                    containerColor = StudioCardElevated,
                    labelColor = TextSecondary
                  ),
                  modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag(if (src == PromptExportSource.BUILD_BOXES) "export_source_build" else "export_source_simple")
                )
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              PromptExportFormat.entries.forEach { fmt ->
                val isSelected = selectedFormat == fmt
                FilterChip(
                  selected = isSelected,
                  onClick = { selectedFormatName = fmt.name },
                  label = {
                    Text(
                      text = fmt.label,
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      maxLines = 1
                    )
                  },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CyanContainer,
                    selectedLabelColor = StudioCyan,
                    containerColor = StudioCardElevated,
                    labelColor = TextSecondary
                  ),
                  modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag(
                      if (fmt == PromptExportFormat.SUNO_READY) "export_format_suno_ready" else "export_format_full_session"
                    )
                )
              }
            }
            Text(
              text = selectedFormat.subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = TextMuted
            )
          }
        }

        // 2. Suno v6 Compliance Pre-Check Card
        Surface(
          color = if (isPreCheckPassing) Color(0x1810B981) else Color(0x18EF4444),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(
              width = 1.dp,
              color = if (isPreCheckPassing) StudioWinner.copy(alpha = 0.45f) else StudioMiss.copy(alpha = 0.5f),
              shape = RoundedCornerShape(12.dp)
            )
            .testTag("export_compliance_precheck_card")
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
              ) {
                Icon(
                  imageVector = if (isPreCheckPassing) Icons.Default.CheckCircle else Icons.Default.Warning,
                  contentDescription = null,
                  tint = if (isPreCheckPassing) StudioWinner else StudioMiss,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (isPreCheckPassing) {
                    "SUNO V6 PRE-CHECK: READY TO PASTE"
                  } else {
                    "SUNO V6 PRE-CHECK: FIX RECOMMENDED"
                  },
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = if (isPreCheckPassing) StudioWinner else StudioMiss,
                  maxLines = 2
                )
              }
              if (selectedSource == PromptExportSource.BUILD_BOXES) {
                Surface(
                  color = (if (isPreCheckPassing) StudioWinner else StudioMiss).copy(alpha = 0.18f),
                  shape = RoundedCornerShape(4.dp)
                ) {
                  Text(
                    text = "${auditReport.passedCount}/${auditReport.totalCount}",
                    style = MonospaceMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = if (isPreCheckPassing) StudioWinner else StudioMiss,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  )
                }
              }
            }

            if (selectedSource == PromptExportSource.BUILD_BOXES) {
              Text(
                text = "Style ${stylePrompt.length}/$STYLE_LIMIT · Exclude ${excludeText.length}/$EXCLUDE_LIMIT · Lyrics ${lyricsMap.length}/$LYRICS_LIMIT",
                style = MonospaceMetric.copy(fontSize = 10.sp),
                color = TextSecondary
              )
              if (!isBuildCompliant) {
                val failingLabels = buildList {
                  auditReport.checks.filter { !it.passed }.forEach { add(it.label) }
                  if (auditReport.detectedArtistNames.isNotEmpty()) {
                    add("Artist names (${auditReport.detectedArtistNames.size})")
                  }
                }
                Text(
                  text = "Attention: ${failingLabels.joinToString(" · ")}",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary
                )
                Button(
                  onClick = { viewModel.autoFixAllCompliance(context) },
                  colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("export_action_autofix")
                ) {
                  Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Auto-Fix Before Export / Copy", color = Color.Black, fontWeight = FontWeight.Bold)
                }
              }
            } else {
              Text(
                text = "Simple Header ${simpleHeader.length}/$STYLE_LIMIT · Total ${simplePrompt.length}/$SIMPLE_WORKING_LIMIT · Artists ${simpleArtists.size}",
                style = MonospaceMetric.copy(fontSize = 10.sp),
                color = TextSecondary
              )
              if (!isSimpleCompliant) {
                val issues = buildList {
                  if (!simpleLockOk) add("Missing Preserve Lock Line")
                  if (!simpleCapsOk) add("Over character budget")
                  if (simpleArtists.isNotEmpty()) add("Artist names detected")
                }
                Text(
                  text = "Attention: ${issues.joinToString(" · ")}",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary
                )
                Button(
                  onClick = {
                    var fixed = SunoComplianceAuditor.stripArtistNames(simplePrompt)
                    if (jobType == JobType.PRESERVE && !fixed.contains(LOCK_LINE)) {
                      fixed = if (fixed.isBlank()) LOCK_LINE else "$LOCK_LINE. $fixed"
                    }
                    viewModel.updateSimplePrompt(fixed.take(SIMPLE_WORKING_LIMIT))
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("export_action_autofix_simple")
                ) {
                  Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Auto-Fix Simple Prompt", color = Color.Black, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }

        // 3. Quick Copy to Clipboard Strip + Feedback Badge
        Surface(
          color = StudioCard,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "QUICK COPY TO CLIPBOARD",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = AmberGold
              )
              AnimatedVisibility(visible = clipboardFeedback != null) {
                clipboardFeedback?.let { fb ->
                  Surface(
                    color = Color(0x2210B981),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("export_copied_status_chip")
                  ) {
                    Text(
                      text = "Copied ${fb.label} (${fb.charCount}c) ✓",
                      style = MonospaceMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                      color = StudioWinner,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                  }
                }
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              if (selectedSource == PromptExportSource.BUILD_BOXES) {
                QuickCopyButton(
                  label = "Copy Style",
                  isHighlighted = clipboardFeedback?.label == "Style Prompt",
                  tag = "export_copy_style",
                  onClick = { viewModel.copyToClipboard(context, "Style Prompt", stylePrompt) }
                )
                QuickCopyButton(
                  label = "Copy Lyrics",
                  isHighlighted = clipboardFeedback?.label == "Lyrics Map",
                  tag = "export_copy_lyrics",
                  onClick = { viewModel.copyToClipboard(context, "Lyrics Map", lyricsMap) }
                )
                QuickCopyButton(
                  label = "Copy Exclude",
                  isHighlighted = clipboardFeedback?.label == "Exclude Styles",
                  tag = "export_copy_exclude",
                  onClick = { viewModel.copyToClipboard(context, "Exclude Styles", excludeText) }
                )
                QuickCopyButton(
                  label = "Copy Bundle",
                  isHighlighted = clipboardFeedback?.label == "Suno Prompt Bundle",
                  tag = "export_copy_bundle",
                  onClick = { viewModel.copyFullBundle(context) }
                )
              } else {
                QuickCopyButton(
                  label = "Copy Style Header",
                  isHighlighted = clipboardFeedback?.label == "Simple Style Header",
                  tag = "export_copy_simple_header",
                  onClick = { viewModel.copySimpleStyleHeader(context) }
                )
                QuickCopyButton(
                  label = "Copy Full Simple",
                  isHighlighted = clipboardFeedback?.label == "Simple Prompt",
                  tag = "export_copy_simple_all",
                  onClick = { viewModel.copyToClipboard(context, "Simple Prompt", simplePrompt) }
                )
              }
            }
          }
        }

        // 4. Filename Editor + Live .txt Document Preview
        Surface(
          color = StudioCard,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "FINALIZED .TXT FILE PREVIEW",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = StudioCyan
              )
              val lineCount = formattedPreview.lines().size
              Text(
                text = "${formattedPreview.length} chars · $lineCount lines",
                style = MonospaceMetric.copy(fontSize = 10.sp),
                color = TextMuted
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedTextField(
                value = filenameInput,
                onValueChange = {
                  filenameInput = it
                  hasCustomFilename = true
                },
                singleLine = true,
                label = { Text("Export Filename (.txt)") },
                supportingText = {
                  Text("Saves as $safeFilename", color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = StudioCyan,
                  unfocusedBorderColor = StudioBorder,
                  focusedTextColor = TextPrimary,
                  unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("input_export_filename")
              )
              IconButton(
                onClick = {
                  hasCustomFilename = false
                  filenameInput = autoFilename
                },
                modifier = Modifier
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .testTag("export_reset_filename")
              ) {
                Icon(
                  imageVector = Icons.Default.RestartAlt,
                  contentDescription = "Reset export filename to lane default",
                  tint = TextSecondary
                )
              }
            }

            Surface(
              color = StudioBg,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 140.dp, max = 230.dp)
                .border(0.5.dp, StudioBorder, RoundedCornerShape(8.dp))
            ) {
              Text(
                text = formattedPreview,
                style = MonospacePrompt.copy(fontSize = 11.sp),
                color = TextPrimary,
                modifier = Modifier
                  .fillMaxWidth()
                  .verticalScroll(rememberScrollState())
                  .padding(10.dp)
                  .testTag("export_txt_preview")
              )
            }
          }
        }

        // 5. Primary Export & Share Actions
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = { onSaveTxtFile(safeFilename, formattedPreview) },
            colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .weight(1.2f)
              .defaultMinSize(minWidth = 128.dp, minHeight = 48.dp)
              .semantics { contentDescription = "Save finalized Suno v6 prompt as a .txt file" }
              .testTag("export_action_save_txt")
          ) {
            Icon(Icons.Default.Save, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save .txt", color = Color.Black, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false)
          }

          OutlinedButton(
            onClick = {
              viewModel.shareExportedPromptText(
                context = context,
                filename = safeFilename,
                content = formattedPreview,
                source = selectedSource
              )
            },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.7f)),
            modifier = Modifier
              .weight(1f)
              .defaultMinSize(minWidth = 104.dp, minHeight = 48.dp)
              .semantics { contentDescription = "Share finalized Suno v6 prompt text" }
              .testTag("export_action_share_txt")
          ) {
            Icon(Icons.Default.Share, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Share", color = StudioCyan, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
          }

          Button(
            onClick = { viewModel.copyToClipboard(context, "Finalized Suno Prompt", formattedPreview) },
            colors = ButtonDefaults.buttonColors(containerColor = StudioCardElevated),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .semantics { contentDescription = "Copy entire formatted .txt prompt preview to clipboard" }
              .testTag("export_action_copy_preview")
          ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Copy Preview to Clipboard", color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }
}

@Composable
private fun QuickCopyButton(
  label: String,
  isHighlighted: Boolean,
  tag: String,
  onClick: () -> Unit
) {
  OutlinedButton(
    onClick = onClick,
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(
      width = 1.dp,
      color = if (isHighlighted) StudioWinner else StudioBorder
    ),
    colors = ButtonDefaults.outlinedButtonColors(
      containerColor = if (isHighlighted) Color(0x1810B981) else StudioCardElevated
    ),
    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    modifier = Modifier
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .testTag(tag)
  ) {
    Icon(
      imageVector = if (isHighlighted) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
      contentDescription = null,
      tint = if (isHighlighted) StudioWinner else StudioCyan,
      modifier = Modifier.size(14.dp)
    )
    Spacer(modifier = Modifier.width(5.dp))
    Text(
      text = if (isHighlighted) "$label ✓" else label,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      color = if (isHighlighted) StudioWinner else TextPrimary,
      maxLines = 1,
      softWrap = false
    )
  }
}
