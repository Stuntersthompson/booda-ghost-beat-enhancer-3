package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.JobType
import com.example.data.model.LOCK_LINE
import com.example.data.model.PromptExportSource
import com.example.data.model.SIMPLE_WORKING_LIMIT
import com.example.data.model.STYLE_LIMIT
import com.example.data.model.SunoComplianceAuditor
import com.example.ui.components.PromptExportSheet
import com.example.ui.components.SunoPromptWorkstation
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.StudioTab

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SimpleScreen(
  viewModel: MainViewModel,
  onOpenExportSheet: (() -> Unit)? = null
) {
  val context = LocalContext.current
  val jobType by viewModel.jobType.collectAsStateWithLifecycle()
  val activeLane by viewModel.activeLane.collectAsStateWithLifecycle()
  val simplePrompt by viewModel.simplePrompt.collectAsStateWithLifecycle()
  val clipboardFeedback by viewModel.clipboardFeedback.collectAsStateWithLifecycle()

  var showLocalExportSheet by rememberSaveable { mutableStateOf(false) }
  var pendingLocalExportText by rememberSaveable { mutableStateOf("") }
  var pendingLocalExportFilename by rememberSaveable { mutableStateOf("suno_v6_simple.txt") }

  val localExportTxtLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/plain")
  ) { uri: Uri? ->
    if (uri != null) {
      viewModel.exportPromptTextToUri(
        context = context,
        uri = uri,
        content = pendingLocalExportText,
        filename = pendingLocalExportFilename
      )
    }
  }

  BackHandler(enabled = showLocalExportSheet) { showLocalExportSheet = false }

  val isPreserve = jobType == JobType.PRESERVE
  val remixTemplates = remember(activeLane) { viewModel.bankRepo.getRemixTemplates(activeLane) }

  val headerBlock: @Composable () -> Unit = {
    Column {
      Text(
        text = "SIMPLE COMPOSER (SINGLE BOX)",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = AmberGold
      )
      Text(
        text = "Unified all-in-one prompt combining lane texture, drum moves, and full-song arrangement directives. Working limit ~3,000 characters.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary
      )
    }
  }

  val quickActionsBlock: @Composable () -> Unit = {
    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Button(
        onClick = { viewModel.updateSimplePrompt() },
        colors = ButtonDefaults.buttonColors(containerColor = StudioCardElevated),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier
          .weight(1f)
          .defaultMinSize(minWidth = 104.dp, minHeight = 48.dp)
          .semantics { contentDescription = "Regenerate Simple composer prompt" }
          .testTag("action_regen_simple")
      ) {
        Icon(Icons.Default.Bolt, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Regenerate", color = TextPrimary, maxLines = 1, softWrap = false)
      }

      Button(
        onClick = { viewModel.randomizeAll() },
        colors = ButtonDefaults.buttonColors(containerColor = StudioCardElevated),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier
          .weight(1f)
          .defaultMinSize(minWidth = 104.dp, minHeight = 48.dp)
          .semantics { contentDescription = "Randomize lane and Simple composer prompt" }
          .testTag("action_random_simple")
      ) {
        Icon(Icons.Default.Shuffle, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Randomize", color = TextPrimary, maxLines = 1, softWrap = false)
      }

      OutlinedButton(
        onClick = { viewModel.loadBuildToSimple(context) },
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          .semantics { contentDescription = "Import active Build boxes into Simple composer" }
          .testTag("action_load_build_to_simple")
      ) {
        Icon(Icons.Default.Download, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Load Active Build -> Simple", color = AmberGold, maxLines = 1, softWrap = false)
      }
    }
  }

  val remixFamiliesBlock: @Composable () -> Unit = {
    Column {
      Text(
        text = "REMIX FAMILIES FOR $activeLane",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = TextMuted
      )
      Spacer(modifier = Modifier.height(6.dp))
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        items(remixTemplates, key = { it.id }) { rt ->
          Surface(
            color = StudioCardElevated,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .clip(RoundedCornerShape(14.dp))
              .semantics {
                role = Role.Button
                contentDescription = "Load ${rt.family} remix template for $activeLane"
              }
              .clickable {
                val newPrompt = if (isPreserve) {
                  "${rt.prompt}\n\n[Instrumental]\n[Intro] (uploaded sample plays solo exactly as performed)\n[Verse 1] (canvas drums enter underneath)\n[Build-Up] (tension builds into chorus drop)\n[Chorus 1] (full canvas drop at peak weight)\n[Breakdown] (sample plays solo untouched)\n[Chorus 2] (final heaviest drop)\n[Outro] (canvas drums fade, sample finishes solo)\n[End]"
                } else {
                  "${rt.prompt.replace("$LOCK_LINE. ", "")}\n\n[Instrumental]\n[Intro] (melodic atmosphere)\n[Verse 1] (full groove enters)\n[Build-Up] (build into chorus)\n[Chorus 1] (peak drop energy)\n[Breakdown] (melody solo)\n[Chorus 2] (heaviest finish)\n[Outro] (clean fade)\n[End]"
                }
                viewModel.updateSimplePrompt(newPrompt)
              }
              .border(0.5.dp, StudioBorder, RoundedCornerShape(14.dp))
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
              Text(
                text = rt.family,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = StudioCyan
              )
            }
          }
        }
      }
    }
  }

  val promptEditorCard: @Composable () -> Unit = {
    SunoPromptWorkstation(
      title = "Simple Composer · v6 Workstation",
      promptText = simplePrompt,
      onPromptChanged = { viewModel.updateSimplePrompt(it) },
      onToggleChip = { chip -> viewModel.toggleWorkstationChipForSimple(chip, context) },
      onCopy = { viewModel.copyToClipboard(context, "Simple Prompt", simplePrompt) },
      maxChars = SIMPLE_WORKING_LIMIT,
      styleHeaderCap = STYLE_LIMIT,
      isSimpleBoxMode = true,
      isPreserve = isPreserve,
      activeLane = activeLane,
      minLines = 8,
      placeholderText = "Style header (<= 1,000c) followed by [Instrumental] and Suno v6 song structure tags...",
      onInsertLockLine = {
        val body = simplePrompt.trimStart()
        val prefix = "$LOCK_LINE. "
        val next = if (body.isBlank()) prefix.trimEnd() else "$prefix$body"
        viewModel.updateSimplePrompt(next.take(SIMPLE_WORKING_LIMIT))
      },
      onStripArtists = {
        val cleaned = SunoComplianceAuditor.stripArtistNames(simplePrompt)
        viewModel.updateSimplePrompt(cleaned)
      },
      onOpenLaneGrid = { viewModel.setTab(StudioTab.LANES) },
      inputTestTag = "input_simple_prompt",
      copyTestTag = "action_copy_simple"
    )
  }

  val openSimpleExportWorkflow = {
    if (onOpenExportSheet != null) {
      onOpenExportSheet.invoke()
    } else {
      showLocalExportSheet = true
    }
  }

  val primaryCopyButton: @Composable () -> Unit = {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      val simpleCopied = clipboardFeedback?.label == "Simple Prompt"
      val headerCopied = clipboardFeedback?.label == "Simple Style Header"

      Button(
        onClick = { viewModel.copyToClipboard(context, "Simple Prompt", simplePrompt) },
        colors = ButtonDefaults.buttonColors(containerColor = if (simpleCopied) StudioWinner else AmberGold),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          .semantics { contentDescription = "Copy full Simple Prompt to clipboard" }
          .testTag("action_copy_simple_main")
      ) {
        Icon(
          imageVector = if (simpleCopied) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
          contentDescription = null,
          tint = Color.Black
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (simpleCopied) "Copied Simple Prompt (${simplePrompt.length}c) ✓" else "Copy Simple Prompt to Clipboard",
          style = MaterialTheme.typography.titleMedium,
          color = Color.Black,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = { viewModel.copySimpleStyleHeader(context) },
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, if (headerCopied) StudioWinner else StudioBorder),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (headerCopied) Color(0x1810B981) else StudioCardElevated
          ),
          modifier = Modifier
            .weight(1f)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Copy Simple Style header only" }
            .testTag("action_copy_simple_style")
        ) {
          Icon(
            imageVector = if (headerCopied) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
            contentDescription = null,
            tint = if (headerCopied) StudioWinner else StudioCyan,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (headerCopied) "Header ✓" else "Copy Header",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (headerCopied) StudioWinner else TextPrimary,
            maxLines = 1,
            softWrap = false
          )
        }

        OutlinedButton(
          onClick = openSimpleExportWorkflow,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.7f)),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = StudioCardElevated),
          modifier = Modifier
            .weight(1f)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Export Simple Composer prompt as .txt file or Share" }
            .testTag("action_open_simple_export_txt")
        ) {
          Icon(Icons.Default.Description, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Export .txt",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = AmberGold,
            maxLines = 1,
            softWrap = false
          )
        }
      }

      OutlinedButton(
        onClick = { viewModel.sendSimplePromptToBuild(context) },
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          .semantics { contentDescription = "Split Simple Prompt into Style and Lyrics boxes in Build" }
          .testTag("action_send_simple_to_build")
      ) {
        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Send to Build (Split Boxes)",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = StudioCyan,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(StudioBg)
  ) {
    val isWideLayout = maxWidth >= 760.dp

    if (isWideLayout) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 16.dp)
          .testTag("simple_wide_layout"),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        LazyColumn(
          modifier = Modifier
            .weight(0.95f)
            .fillMaxHeight(),
          contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          item { headerBlock() }
          item { quickActionsBlock() }
          item { remixFamiliesBlock() }
          item { primaryCopyButton() }
        }

        LazyColumn(
          modifier = Modifier
            .weight(1.05f)
            .fillMaxHeight(),
          contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          item { promptEditorCard() }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 14.dp)
          .testTag("simple_list"),
        contentPadding = PaddingValues(top = 10.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        item { headerBlock() }
        item { quickActionsBlock() }
        item { remixFamiliesBlock() }
        item { promptEditorCard() }
        item { primaryCopyButton() }
      }
    }
  }

  if (showLocalExportSheet) {
    PromptExportSheet(
      viewModel = viewModel,
      initialSource = PromptExportSource.SIMPLE_COMPOSER,
      onSaveTxtFile = { suggestedFilename, formattedText ->
        pendingLocalExportFilename = suggestedFilename
        pendingLocalExportText = formattedText
        localExportTxtLauncher.launch(suggestedFilename)
      },
      onDismiss = { showLocalExportSheet = false }
    )
  }
}
