package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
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
import com.example.ai.TranscriptionTarget
import com.example.ai.TranscriptionUiState
import com.example.audio.PlaybackMath
import com.example.data.model.*
import com.example.data.repository.HistoryImportMode
import com.example.ui.components.BeatIntensityCanvasMeter
import com.example.ui.components.BlueprintCustomizerSheet
import com.example.ui.components.BlueprintLibraryPickerModal
import com.example.ui.components.CompactWaveformMeter
import com.example.ui.components.PromptBox
import com.example.ui.components.PromptExportSheet
import com.example.ui.components.QuickTemplatesBar
import com.example.ui.components.RecentPromptsHistoryCard
import com.example.ui.components.SaveTemplateDialog
import com.example.ui.components.SettingsCardView
import com.example.ui.components.StructuresPickerSheet
import com.example.ui.components.SunoPromptWorkstation
import com.example.ui.components.TrackSequencerCard
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.RandomizeScope
import com.example.viewmodel.StudioTab

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuildScreen(
  viewModel: MainViewModel,
  onOpenExportSheet: (() -> Unit)? = null
) {
  val context = LocalContext.current
  val jobType by viewModel.jobType.collectAsStateWithLifecycle()
  val activeLane by viewModel.activeLane.collectAsStateWithLifecycle()
  val stylePrompt by viewModel.stylePrompt.collectAsStateWithLifecycle()
  val lyricsMap by viewModel.lyricsMap.collectAsStateWithLifecycle()
  val excludeText by viewModel.excludeText.collectAsStateWithLifecycle()

  val variety by viewModel.variety.collectAsStateWithLifecycle()
  val weirdness by viewModel.weirdness.collectAsStateWithLifecycle()
  val styleInfluence by viewModel.styleInfluence.collectAsStateWithLifecycle()
  val audioInfluence by viewModel.audioInfluence.collectAsStateWithLifecycle()

  val audioAnalysisState = viewModel.audioAnalysis.collectAsStateWithLifecycle()
  val liveWaveformState = viewModel.liveWaveform.collectAsStateWithLifecycle()
  val sensitivityState = viewModel.visualizerSensitivity.collectAsStateWithLifecycle()
  val peakHoldState = viewModel.peakHoldEnabled.collectAsStateWithLifecycle()
  val playbackProgressState = viewModel.playbackProgress.collectAsStateWithLifecycle()

  val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
  val hasPlayableAudio by viewModel.hasPlayableAudio.collectAsStateWithLifecycle()
  val isPlayingAudio by viewModel.isPlayingAudio.collectAsStateWithLifecycle()
  val playbackPositionMs by viewModel.playbackPositionMs.collectAsStateWithLifecycle()
  val playbackDurationMs by viewModel.playbackDurationMs.collectAsStateWithLifecycle()
  val isLoopingAudio by viewModel.isLoopingAudio.collectAsStateWithLifecycle()
  val isScrubbingAudio by viewModel.isScrubbingAudio.collectAsStateWithLifecycle()
  val loopRegion by viewModel.loopRegion.collectAsStateWithLifecycle()
  val snapLoopToBeat by viewModel.snapLoopToBeat.collectAsStateWithLifecycle()
  val handoffStepsDone by viewModel.handoffStepsDone.collectAsStateWithLifecycle()
  val recentHistory by viewModel.recentPromptHistory.collectAsStateWithLifecycle()
  val promptTemplates by viewModel.promptTemplates.collectAsStateWithLifecycle()
  val appliedTemplateId by viewModel.appliedTemplateId.collectAsStateWithLifecycle()
  val beatMeterSnapshot by viewModel.beatMeterSnapshot.collectAsStateWithLifecycle()
  val micTranscriptionState by viewModel.micTranscriptionState.collectAsStateWithLifecycle()
  val micPermissionDenied by viewModel.micPermissionDenied.collectAsStateWithLifecycle()
  val modeSwitchUndoSnapshot by viewModel.modeSwitchUndoSnapshot.collectAsStateWithLifecycle()
  val randomizeUndoSnapshot by viewModel.randomizeUndoSnapshot.collectAsStateWithLifecycle()
  val randomizeLocks by viewModel.randomizeLocks.collectAsStateWithLifecycle()
  val blueprintUndoSnapshot by viewModel.blueprintUndoSnapshot.collectAsStateWithLifecycle()
  val structureUndoSnapshot by viewModel.structureUndoSnapshot.collectAsStateWithLifecycle()
  val favoriteStructureIds by viewModel.favoriteStructureIds.collectAsStateWithLifecycle()
  val clipboardFeedback by viewModel.clipboardFeedback.collectAsStateWithLifecycle()
  val templatePickerUndoSnapshot by viewModel.templatePickerUndoSnapshot.collectAsStateWithLifecycle()
  val sequencerSections by viewModel.sequencerSections.collectAsStateWithLifecycle()
  val selectedSequencerSectionId by viewModel.selectedSequencerSectionId.collectAsStateWithLifecycle()
  val unifiedStructures = remember(viewModel.bankRepo.isLoaded) {
    viewModel.bankRepo.getAllUnifiedStructures()
  }

  var showSaveModal by rememberSaveable { mutableStateOf(false) }
  var showSaveSessionModal by rememberSaveable { mutableStateOf(false) }
  var sessionTitleInput by rememberSaveable { mutableStateOf("") }
  var showSaveTemplateModal by rememberSaveable { mutableStateOf(false) }
  var showBlueprintPicker by rememberSaveable { mutableStateOf(false) }
  var showStructuresPicker by rememberSaveable { mutableStateOf(false) }
  var showLocalExportSheet by rememberSaveable { mutableStateOf(false) }
  var pendingLocalExportText by rememberSaveable { mutableStateOf("") }
  var pendingLocalExportFilename by rememberSaveable { mutableStateOf("suno_v6_prompt.txt") }
  var selectedBlueprintForCustomizer by remember { mutableStateOf<SunoEngineeringBlueprint?>(null) }
  var showSlotCustomizerModal by rememberSaveable { mutableStateOf(false) }
  var customSlotIndex by rememberSaveable { mutableIntStateOf(0) }
  var takeNameInput by rememberSaveable { mutableStateOf("") }
  var beatTitleInput by rememberSaveable { mutableStateOf("") }
  var showExcludeDropdown by remember { mutableStateOf(false) }
  var showSlotPickerMenu by remember { mutableStateOf(false) }
  var showRandomizeScopeMenu by remember { mutableStateOf(false) }
  var selectedRandomizeScope by rememberSaveable { mutableStateOf(RandomizeScope.FULL) }
  var pendingTranscriptionTarget by rememberSaveable { mutableStateOf(TranscriptionTarget.BUILD_LYRICS) }
  var pendingExportIncludeSnapshot by rememberSaveable { mutableStateOf(true) }
  var pendingImportMode by rememberSaveable { mutableStateOf(HistoryImportMode.MERGE) }
  var pendingImportRestoreSnapshot by rememberSaveable { mutableStateOf(true) }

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

  val exportHistoryLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri: Uri? ->
    if (uri != null) {
      viewModel.exportPromptHistoryToUri(context, uri, includeSnapshot = pendingExportIncludeSnapshot)
    }
  }

  val importHistoryLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      viewModel.importPromptHistoryFromUri(
        context = context,
        uri = uri,
        restoreSnapshot = pendingImportRestoreSnapshot,
        mode = pendingImportMode
      )
    }
  }

  val dictatePermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    viewModel.onMicrophonePermissionResult(isGranted)
    if (isGranted) {
      viewModel.startMicTranscription(pendingTranscriptionTarget)
    } else {
      Toast.makeText(context, "Microphone permission is required for voice dictation", Toast.LENGTH_SHORT).show()
    }
  }

  val isPreserve = jobType == JobType.PRESERVE
  val hasLockLine = stylePrompt.contains(LOCK_LINE)
  val hasEndTag = lyricsMap.trim().endsWith("[End]")
  val isStyleOk = stylePrompt.length <= STYLE_LIMIT
  val isLyricsOk = lyricsMap.length <= LYRICS_LIMIT
  val isExcludeOk = excludeText.length <= EXCLUDE_LIMIT

  val allClear = (!isPreserve || hasLockLine) && hasEndTag && isStyleOk && isLyricsOk && isExcludeOk
  val audioAnalysis = audioAnalysisState.value

  val monitorCard: @Composable () -> Unit = {
    Surface(
      color = StudioCard,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
        .testTag("build_groove_monitor")
    ) {
      Column(modifier = Modifier.padding(12.dp)) {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Equalizer,
              contentDescription = null,
              tint = StudioCyan,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "GROOVE PREVIEW MONITOR",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = StudioCyan,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            if (hasPlayableAudio && !isRecording) {
              Text(
                text = PlaybackMath.formatDurationMmSs(playbackPositionMs),
                style = MonospaceMetric.copy(fontSize = 10.sp),
                color = StudioCyan,
                maxLines = 1,
                softWrap = false
              )
              FilledIconButton(
                onClick = { viewModel.togglePlayPauseAudio() },
                colors = IconButtonDefaults.filledIconButtonColors(
                  containerColor = if (isPlayingAudio) AmberGold else StudioCyan,
                  contentColor = Color.Black
                ),
                modifier = Modifier
                  .size(48.dp)
                  .testTag("build_monitor_play_pause")
              ) {
                Icon(
                  imageVector = if (isPlayingAudio) Icons.Default.Pause else Icons.Default.PlayArrow,
                  contentDescription = if (isPlayingAudio) "Pause groove preview" else "Play groove preview",
                  modifier = Modifier.size(18.dp)
                )
              }
            }
            IconButton(
              onClick = { viewModel.toggleAudioLoop() },
              enabled = hasPlayableAudio && !isRecording,
              modifier = Modifier
                .size(48.dp)
                .testTag("build_monitor_loop")
            ) {
              Icon(
                imageVector = Icons.Default.Repeat,
                contentDescription = if (isLoopingAudio) "Disable groove loop" else "Enable groove loop",
                tint = when {
                  !(hasPlayableAudio && !isRecording) -> TextMuted.copy(alpha = 0.5f)
                  isLoopingAudio -> AmberGold
                  else -> TextMuted
                },
                modifier = Modifier.size(18.dp)
              )
            }

            val isMeasuredMonitor = audioAnalysis != null && audioAnalysis.isAudioMeasured
            val monitorBadgeText = when {
              audioAnalysis != null && audioAnalysis.isAudioMeasured -> {
                val bpmPart = audioAnalysis.bpm?.let {
                  val estSuffix = if (audioAnalysis.isTempoEstimate) " (Est.)" else ""
                  "%.1f BPM%s".format(it, estSuffix)
                } ?: "Unread BPM"
                val keyPart = audioAnalysis.keyName ?: "Unread Key"
                "$bpmPart • $keyPart"
              }
              audioAnalysis != null -> "AUDIO UNREAD · ESTIMATE"
              isRecording -> "LIVE MIC"
              else -> "PARAM EST. · NO AUDIO"
            }
            val monitorBadgeBg = when {
              isMeasuredMonitor -> AmberGold.copy(alpha = 0.15f)
              audioAnalysis != null -> StudioMiss.copy(alpha = 0.14f)
              else -> StudioCardElevated
            }
            val monitorBadgeColor = when {
              isMeasuredMonitor -> AmberGold
              audioAnalysis != null -> StudioMiss
              else -> TextSecondary
            }
            Surface(
              color = monitorBadgeBg,
              shape = RoundedCornerShape(4.dp)
            ) {
              Text(
                text = monitorBadgeText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = monitorBadgeColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }
            if (audioAnalysis?.isAudioMeasured == true && audioAnalysis.peakDb > -1.0) {
              Surface(
                color = Color(0x28EF4444),
                shape = RoundedCornerShape(4.dp)
              ) {
                Text(
                  text = "Peak Clipping (> -1 dBFS)",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                  color = StudioMiss,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        CompactWaveformMeter(
          amplitudesProvider = {
            val analyzed = audioAnalysisState.value
            if (analyzed != null && analyzed.waveformPeaks.isNotEmpty() && !isRecording) {
              analyzed.waveformPeaksArray
            } else {
              liveWaveformState.value
            }
          },
          sensitivityProvider = { sensitivityState.value },
          peakHoldEnabledProvider = { peakHoldState.value },
          playheadProgressProvider = if (hasPlayableAudio && !isRecording) {
            { playbackProgressState.value }
          } else null,
          onSeek = if (hasPlayableAudio && !isRecording) {
            { fraction -> viewModel.seekAudioToFraction(fraction) }
          } else null,
          playbackDurationMs = if (hasPlayableAudio && !isRecording) playbackDurationMs else 0L,
          isPlayingAudio = isPlayingAudio,
          isLoopingAudio = isLoopingAudio,
          isScrubbingAudio = isScrubbingAudio,
          onScrubStart = if (hasPlayableAudio && !isRecording) {
            { viewModel.beginAudioScrub(it) }
          } else null,
          onScrubPreview = if (hasPlayableAudio && !isRecording) {
            { viewModel.previewAudioScrub(it) }
          } else null,
          onScrubEnd = if (hasPlayableAudio && !isRecording) {
            { viewModel.endAudioScrub(it) }
          } else null,
          activeLane = activeLane,
          beatResetKey = audioAnalysis?.fileName ?: activeLane,
          loopStartFraction = loopRegion.startFraction,
          loopEndFraction = loopRegion.endFraction,
          isLoopRegionEnabled = loopRegion.enabled,
          onLoopStartChanged = if (hasPlayableAudio && !isRecording) {
            { viewModel.setLoopStartFraction(it) }
          } else null,
          onLoopEndChanged = if (hasPlayableAudio && !isRecording) {
            { viewModel.setLoopEndFraction(it) }
          } else null,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
        )

        if (hasPlayableAudio && !isRecording && playbackDurationMs > 0L) {
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Tap or drag waveform to scrub (${PlaybackMath.formatDurationMmSs(playbackPositionMs)} / ${PlaybackMath.formatDurationMmSs(playbackDurationMs)})",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextMuted
          )
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            OutlinedButton(
              onClick = { viewModel.markLoopStartAtPlayhead(context) },
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("build_action_set_loop_a")
            ) {
              Text(
                text = if (loopRegion.enabled) "Set A (${PlaybackMath.formatDurationMmSs((loopRegion.startFraction * playbackDurationMs).toLong())})" else "Set A",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = StudioCyan
              )
            }
            OutlinedButton(
              onClick = { viewModel.markLoopEndAtPlayhead(context) },
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("build_action_set_loop_b")
            ) {
              Text(
                text = if (loopRegion.enabled) "Set B (${PlaybackMath.formatDurationMmSs((loopRegion.endFraction * playbackDurationMs).toLong())})" else "Set B",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = AmberGold
              )
            }
            if (loopRegion.enabled) {
              OutlinedButton(
                onClick = { viewModel.clearLoopRegion() },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .testTag("build_action_clear_loop")
              ) {
                Text("Clear A-B", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              }
            }
            val hasBpm = audioAnalysis?.takeIf { it.isAudioMeasured }?.bpm != null
            FilterChip(
              selected = snapLoopToBeat && hasBpm,
              enabled = hasBpm,
              onClick = { viewModel.toggleSnapLoopToBeat() },
              label = {
                Text(
                  text = if (hasBpm) "Beat Snap" else "Beat Snap (Unread BPM)",
                  style = MaterialTheme.typography.labelSmall
                )
              },
              modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("build_action_beat_snap")
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        BeatIntensityCanvasMeter(
          snapshot = beatMeterSnapshot,
          sensitivity = sensitivityState.value,
          peakHoldEnabled = peakHoldState.value,
          isLiveAudio = isPlayingAudio || isRecording
        )
      }
    }
  }

  val undoBannersSection: @Composable () -> Unit = {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      modeSwitchUndoSnapshot?.let { snap ->
        Surface(
          color = StudioCardElevated,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AmberGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .testTag("build_mode_switch_undo_banner")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = snap.fixSummary.ifBlank { "Mode switched" },
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = TextPrimary,
              modifier = Modifier.weight(1f)
            )
            TextButton(
              onClick = { viewModel.undoModeSwitch(context) },
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("action_undo_mode_switch")
            ) {
              Text("Undo", color = AmberGold, fontWeight = FontWeight.Bold)
            }
            IconButton(
              onClick = { viewModel.dismissModeSwitchUndo() },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
              Icon(Icons.Default.Close, contentDescription = "Dismiss mode switch notice", tint = TextMuted, modifier = Modifier.size(16.dp))
            }
          }
        }
      }

      blueprintUndoSnapshot?.let { snap ->
        Surface(
          color = StudioCardElevated,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .testTag("build_blueprint_undo_banner")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = snap.fixSummary.ifBlank { "Blueprint inserted" },
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = StudioCyan,
              modifier = Modifier.weight(1f)
            )
            TextButton(
              onClick = { viewModel.undoBlueprintInsertion(context) },
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("action_undo_blueprint")
            ) {
              Text("Undo", color = AmberGold, fontWeight = FontWeight.Bold)
            }
            IconButton(
              onClick = { viewModel.dismissBlueprintUndo() },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
              Icon(Icons.Default.Close, contentDescription = "Dismiss blueprint insertion notice", tint = TextMuted, modifier = Modifier.size(16.dp))
            }
          }
        }
      }

      structureUndoSnapshot?.let { snap ->
        Surface(
          color = StudioCardElevated,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioWinner.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .testTag("build_structure_undo_banner")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = snap.fixSummary.ifBlank { "Structure applied" },
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = StudioWinner,
              modifier = Modifier.weight(1f)
            )
            TextButton(
              onClick = { viewModel.undoStructureApplication(context) },
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("action_undo_structure")
            ) {
              Text("Undo", color = AmberGold, fontWeight = FontWeight.Bold)
            }
            IconButton(
              onClick = { viewModel.dismissStructureUndo() },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
              Icon(Icons.Default.Close, contentDescription = "Dismiss structure application notice", tint = TextMuted, modifier = Modifier.size(16.dp))
            }
          }
        }
      }

      templatePickerUndoSnapshot?.let { snap ->
        Surface(
          color = StudioCardElevated,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, NeonMagenta.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .testTag("build_template_undo_banner")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Loaded template '${snap.templateTitle}'",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = NeonMagenta,
              modifier = Modifier.weight(1f)
            )
            TextButton(
              onClick = { viewModel.undoGenreTemplateApply(context) },
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("action_undo_template_apply_in_build")
            ) {
              Text("Undo", color = NeonCyan, fontWeight = FontWeight.Bold)
            }
            IconButton(
              onClick = { viewModel.dismissGenreTemplateUndo() },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
              Icon(Icons.Default.Close, contentDescription = "Dismiss template apply notice", tint = TextMuted, modifier = Modifier.size(16.dp))
            }
          }
        }
      }
    }
  }

  val quickTemplatesSection: @Composable () -> Unit = {
    QuickTemplatesBar(
      templates = promptTemplates,
      appliedTemplateId = appliedTemplateId,
      onApplyTemplate = { template ->
        viewModel.applyPromptTemplate(template, context = context, switchToBuild = false)
      },
      onSaveCurrentClick = { showSaveTemplateModal = true },
      onBrowseAllClick = { viewModel.setTab(StudioTab.LIBRARY) },
      onBrowseBlueprintsClick = { showBlueprintPicker = true }
    )
  }

  val quickActionsRow: @Composable () -> Unit = {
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
            onClick = { viewModel.injectSlotTemplate(context = context) },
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
                  showSlotCustomizerModal = true
                }
              )
              HorizontalDivider(color = StudioBorder)
              viewModel.bankRepo.slotTemplates.forEachIndexed { idx, slot ->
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
                    customSlotIndex = idx
                    viewModel.injectSlotTemplate(templateIndex = idx, context = context)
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
            onClick = { viewModel.randomizeAll(scope = selectedRandomizeScope, context = context) },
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
                    selectedRandomizeScope = scope
                    showRandomizeScopeMenu = false
                    viewModel.randomizeAll(scope = scope, context = context)
                  }
                )
              }
              HorizontalDivider(color = StudioBorder)
              DropdownMenuItem(
                text = {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = randomizeLocks.lockLane, onCheckedChange = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Lock Lane", color = TextPrimary)
                  }
                },
                onClick = { viewModel.setRandomizeLocks(randomizeLocks.copy(lockLane = !randomizeLocks.lockLane)) }
              )
              DropdownMenuItem(
                text = {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = randomizeLocks.lockExclude, onCheckedChange = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Lock Exclude", color = TextPrimary)
                  }
                },
                onClick = { viewModel.setRandomizeLocks(randomizeLocks.copy(lockExclude = !randomizeLocks.lockExclude)) }
              )
              DropdownMenuItem(
                text = {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = randomizeLocks.lockSliders, onCheckedChange = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Lock Sliders", color = TextPrimary)
                  }
                },
                onClick = { viewModel.setRandomizeLocks(randomizeLocks.copy(lockSliders = !randomizeLocks.lockSliders)) }
              )
              DropdownMenuItem(
                text = {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = randomizeLocks.bpmAwareMatching, onCheckedChange = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("BPM-Aware Matching", color = StudioCyan)
                  }
                },
                onClick = { viewModel.setRandomizeLocks(randomizeLocks.copy(bpmAwareMatching = !randomizeLocks.bpmAwareMatching)) }
              )
            }
          }
        }
      }

      if (randomizeUndoSnapshot != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End
        ) {
          OutlinedButton(
            onClick = { viewModel.undoLastRandomize(context) },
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

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        OutlinedButton(
          onClick = { showStructuresPicker = true },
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
            text = "Structures (${unifiedStructures.size})",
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
          onClick = { viewModel.setTab(StudioTab.TEMPLATE_PICKER) },
          border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
          shape = RoundedCornerShape(8.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .weight(1f)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("build_shortcut_templates")
        ) {
          Icon(Icons.Default.DashboardCustomize, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(5.dp))
          Text("Genre Templates", color = NeonCyan, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
        }

        OutlinedButton(
          onClick = { viewModel.setTab(StudioTab.SESSIONS) },
          border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.65f)),
          shape = RoundedCornerShape(8.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .weight(1f)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("build_shortcut_sessions")
        ) {
          Icon(Icons.Default.History, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(5.dp))
          Text("Saved Sessions", color = NeonPurple, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
        }

        OutlinedButton(
          onClick = {
            sessionTitleInput = ""
            showSaveSessionModal = true
          },
          border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.7f)),
          shape = RoundedCornerShape(8.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("build_shortcut_save_session")
        ) {
          Icon(Icons.Default.Save, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(5.dp))
          Text("Save Session", color = NeonMagenta, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
        }
      }
    }
  }

  val voiceDictationCard: @Composable () -> Unit = {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      if (micPermissionDenied) {
        Surface(
          color = StudioCardElevated,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AmberGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .testTag("mic_permission_denied_banner")
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Microphone access denied. Enable it in App Settings to use voice dictation.",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
              modifier = Modifier.weight(1f)
            )
            TextButton(
              onClick = {
                try {
                  context.startActivity(
                    Intent(
                      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                      Uri.fromParts("package", context.packageName, null)
                    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                  )
                } catch (_: Exception) {
                  Toast.makeText(context, "Open Settings > Apps to grant Microphone permission.", Toast.LENGTH_SHORT).show()
                }
              },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
              Text("Settings", color = StudioCyan, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
            IconButton(
              onClick = { viewModel.dismissMicPermissionDenied() },
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("action_dismiss_mic_denied")
            ) {
              Icon(Icons.Default.Close, contentDescription = "Dismiss microphone permission notice", tint = TextMuted, modifier = Modifier.size(16.dp))
            }
          }
        }
      }
      BuildVoiceTranscriptionCard(
        state = micTranscriptionState,
        onToggleDictate = { target ->
          if (micTranscriptionState is TranscriptionUiState.Recording) {
            viewModel.stopMicTranscription()
          } else {
            pendingTranscriptionTarget = target
            dictatePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
          }
        },
        onApplyToLyrics = { text, sectionTag, replaceExisting ->
          viewModel.applyTranscriptToLyrics(
            transcript = text,
            sectionTag = sectionTag,
            replaceExisting = replaceExisting,
            context = context
          )
        },
        onApplyToStyle = { text, replaceExisting ->
          viewModel.applyTranscriptToStyle(
            transcript = text,
            replaceExisting = replaceExisting,
            context = context
          )
        },
        onRetry = { viewModel.retryLastTranscription() },
        onDismiss = { viewModel.dismissTranscriptionState() }
      )
    }
  }

  val openExportWorkflow = {
    if (onOpenExportSheet != null) {
      onOpenExportSheet.invoke()
    } else {
      showLocalExportSheet = true
    }
  }

  val bundleActionButtons: @Composable () -> Unit = {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        val bundleCopied = clipboardFeedback?.label == "Suno Prompt Bundle"
        Button(
          onClick = { viewModel.copyFullBundle(context) },
          colors = ButtonDefaults.buttonColors(containerColor = if (bundleCopied) StudioWinner else AmberGold),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1.25f)
            .defaultMinSize(minWidth = 112.dp, minHeight = 48.dp)
            .testTag("action_copy_bundle")
        ) {
          Icon(
            imageVector = if (bundleCopied) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
            contentDescription = null,
            tint = Color.Black,
            modifier = Modifier.size(18.dp)
          )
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
          onClick = openExportWorkflow,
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
          Text(
            text = "Export .txt",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = AmberGold,
            maxLines = 1,
            softWrap = false
          )
        }

        Button(
          onClick = {
            takeNameInput = "$activeLane Take"
            beatTitleInput = audioAnalysis?.fileName ?: ""
            showSaveModal = true
          },
          colors = ButtonDefaults.buttonColors(containerColor = StudioCyan),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(0.95f)
            .defaultMinSize(minWidth = 104.dp, minHeight = 48.dp)
            .testTag("action_save_take")
        ) {
          Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Save Take",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
            color = Color.Black,
            maxLines = 1,
            softWrap = false
          )
        }
      }

      // Quick Copy & Compliance Strip
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        val styleCopied = clipboardFeedback?.label == "Style Prompt"
        val lyricsCopied = clipboardFeedback?.label == "Lyrics Map"
        val excludeCopied = clipboardFeedback?.label == "Exclude Styles"

        OutlinedButton(
          onClick = { viewModel.copyToClipboard(context, "Style Prompt", stylePrompt) },
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, if (styleCopied) StudioWinner else StudioBorder),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (styleCopied) Color(0x1810B981) else StudioCard
          ),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("build_quick_copy_style")
        ) {
          Icon(
            imageVector = if (styleCopied) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
            contentDescription = null,
            tint = if (styleCopied) StudioWinner else StudioCyan,
            modifier = Modifier.size(14.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (styleCopied) "Style ✓" else "Copy Style",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (styleCopied) StudioWinner else TextPrimary,
            maxLines = 1,
            softWrap = false
          )
        }

        OutlinedButton(
          onClick = { viewModel.copyToClipboard(context, "Lyrics Map", lyricsMap) },
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, if (lyricsCopied) StudioWinner else StudioBorder),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (lyricsCopied) Color(0x1810B981) else StudioCard
          ),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("build_quick_copy_lyrics")
        ) {
          Icon(
            imageVector = if (lyricsCopied) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
            contentDescription = null,
            tint = if (lyricsCopied) StudioWinner else StudioCyan,
            modifier = Modifier.size(14.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (lyricsCopied) "Lyrics ✓" else "Copy Lyrics",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (lyricsCopied) StudioWinner else TextPrimary,
            maxLines = 1,
            softWrap = false
          )
        }

        OutlinedButton(
          onClick = { viewModel.copyToClipboard(context, "Exclude Styles", excludeText) },
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, if (excludeCopied) StudioWinner else StudioBorder),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (excludeCopied) Color(0x1810B981) else StudioCard
          ),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("build_quick_copy_exclude")
        ) {
          Icon(
            imageVector = if (excludeCopied) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
            contentDescription = null,
            tint = if (excludeCopied) StudioWinner else StudioCyan,
            modifier = Modifier.size(14.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (excludeCopied) "Exclude ✓" else "Copy Exclude",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (excludeCopied) StudioWinner else TextPrimary,
            maxLines = 1,
            softWrap = false
          )
        }
      }
    }
  }

  val handoffCard: @Composable () -> Unit = {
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
          Surface(
            color = if (doneCount == 5) Color(0x3310B981) else StudioCardElevated,
            shape = RoundedCornerShape(6.dp)
          ) {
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
          onToggle = { viewModel.toggleHandoffStep(1) },
          onCopy = { viewModel.copyHandoffStep(context, 1) }
        )

        HandoffStepItem(
          title = "Style of Music Box (${stylePrompt.length}/1000c)",
          sub = if (isPreserve && hasLockLine) "Preserve lock line included" else "Base style + lane sound design",
          isDone = handoffStepsDone.contains(2),
          onToggle = { viewModel.toggleHandoffStep(2) },
          onCopy = { viewModel.copyHandoffStep(context, 2) }
        )

        HandoffStepItem(
          title = "Exclude Styles Box (${excludeText.length}/1000c)",
          sub = "Anti-hallucination & clean textures",
          isDone = handoffStepsDone.contains(3),
          onToggle = { viewModel.toggleHandoffStep(3) },
          onCopy = { viewModel.copyHandoffStep(context, 3) }
        )

        HandoffStepItem(
          title = "Lyrics Box Structure (${lyricsMap.length}/5000c)",
          sub = if (hasEndTag) "16-section map ending with [End]" else "Structure map",
          isDone = handoffStepsDone.contains(4),
          onToggle = { viewModel.toggleHandoffStep(4) },
          onCopy = { viewModel.copyHandoffStep(context, 4) }
        )

        HandoffStepItem(
          title = "Tested Parameter Sliders",
          sub = "Variety $variety · Weirdness $weirdness · Style $styleInfluence · Audio $audioInfluence",
          isDone = handoffStepsDone.contains(5),
          onToggle = { viewModel.toggleHandoffStep(5) },
          onCopy = { viewModel.copyHandoffStep(context, 5) }
        )
      }
    }
  }

  val detectedArtists = remember(stylePrompt) {
    SunoComplianceAuditor.findArtistNamesInStyle(stylePrompt)
  }

  val preFlightAuditCard: @Composable () -> Unit = {
    val fullyReady = allClear && detectedArtists.isEmpty()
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
            modifier = Modifier
              .weight(1f)
              .padding(end = 8.dp)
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
          note = "Style: ${stylePrompt.length}/1000 · Lyrics: ${lyricsMap.length}/5000 · Exclude: ${excludeText.length}/1000"
        )

        ChecklistItem(
          title = "No Artist Names in Style",
          isOk = detectedArtists.isEmpty(),
          note = if (detectedArtists.isEmpty()) {
            "Verified (zero blocked artist names)"
          } else {
            "Found: ${detectedArtists.joinToString(", ")} — strip before Suno submit"
          }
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
            onClick = { viewModel.autoFixAllCompliance(context) },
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
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        // Left Pane: Monitor + Actions + Engine Controls + Checklists
        LazyColumn(
          modifier = Modifier.weight(0.95f).fillMaxHeight(),
          contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          if (modeSwitchUndoSnapshot != null || blueprintUndoSnapshot != null || structureUndoSnapshot != null) {
            item { undoBannersSection() }
          }
          item { monitorCard() }
          item { quickTemplatesSection() }
          item { quickActionsRow() }
          item {
            SettingsCardView(
              jobType = jobType,
              variety = variety,
              onVarietyChange = { viewModel.setVariety(it) },
              weirdness = weirdness,
              onWeirdnessChange = { viewModel.setWeirdness(it) },
              styleInfluence = styleInfluence,
              onStyleInfluenceChange = { viewModel.setStyleInfluence(it) },
              audioInfluence = audioInfluence,
              onAudioInfluenceChange = { viewModel.setAudioInfluence(it) },
              onResetToDefaults = { viewModel.resetSlidersForCurrentJob(context) }
            )
          }
          item { handoffCard() }
          item { preFlightAuditCard() }
        }

        // Right Pane: Recent 20 Recall + Prompt Boxes + Copy/Save Bundle
        LazyColumn(
          modifier = Modifier.weight(1.05f).fillMaxHeight(),
          contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          item { voiceDictationCard() }
          item {
            RecentPromptsHistoryCard(
              history = recentHistory,
              onRecallVariation = { entry ->
                viewModel.recallPromptVariation(entry, navigateToBuild = false, context = context)
              },
              onCopyPrompt = { entry ->
                viewModel.copyToClipboard(context, "Suno Prompt", entry.prompt)
              },
              onDeleteEntry = { id -> viewModel.deletePromptHistoryEntry(id) },
              onClearAll = { viewModel.clearPromptHistory() },
              onExportBackupFile = { includeSnap ->
                pendingExportIncludeSnapshot = includeSnap
                exportHistoryLauncher.launch("booda_prompt_history.json")
              },
              onCopyBackupJson = { includeSnap ->
                viewModel.copyPromptHistoryToClipboard(context, includeSnapshot = includeSnap)
              },
              onImportBackupFile = { mode, restoreSnap ->
                pendingImportMode = mode
                pendingImportRestoreSnapshot = restoreSnap
                importHistoryLauncher.launch(arrayOf("application/json", "text/plain"))
              },
              onImportBackupJson = { json, mode, restore ->
                viewModel.importPromptHistoryFromJson(context, json, restoreSnapshot = restore, mode = mode)
              },
              onSaveAsTemplate = { entry -> viewModel.saveHistoryEntryAsTemplate(entry, context) },
              validateSchema = viewModel::validateHistoryBackupSchema
            )
          }
          item {
            SunoPromptWorkstation(
              title = "Style of Music · Workstation",
              promptText = stylePrompt,
              onPromptChanged = { viewModel.updateStylePrompt(it) },
              onToggleChip = { chip -> viewModel.toggleWorkstationChipForBuild(chip, context) },
              onCopy = { viewModel.copyToClipboard(context, "Style Prompt", stylePrompt) },
              maxChars = STYLE_LIMIT,
              styleHeaderCap = STYLE_LIMIT,
              isSimpleBoxMode = false,
              isPreserve = isPreserve,
              activeLane = activeLane,
              minLines = 3,
              onInsertLockLine = { viewModel.autoFixComplianceRule(ComplianceRuleId.PRESERVE_LOCK_LINE, context) },
              onStripArtists = { viewModel.autoFixAllCompliance(context) },
              onOpenLaneGrid = { viewModel.setTab(StudioTab.LANES) },
              inputTestTag = "input_style_of_music",
              copyTestTag = "copy_style_of_music"
            )
          }
          item {
            PromptBox(
              title = "Exclude Styles (Negatives)",
              text = excludeText,
              onTextChanged = { viewModel.updateExcludeText(it) },
              limit = EXCLUDE_LIMIT,
              minLines = 2,
              extraHeaderAction = {
                Box {
                  TextButton(
                    onClick = { showExcludeDropdown = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                  ) {
                    Text("Banks ▾", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                  }
                  DropdownMenu(
                    expanded = showExcludeDropdown,
                    onDismissRequest = { showExcludeDropdown = false }
                  ) {
                    viewModel.bankRepo.excludeBanks.forEach { eb ->
                      DropdownMenuItem(
                        text = { Text(eb.name) },
                        onClick = {
                          viewModel.selectExcludeBank(eb.name)
                          showExcludeDropdown = false
                        }
                      )
                    }
                  }
                }
              },
              onCopy = { viewModel.copyToClipboard(context, "Exclude Styles", excludeText) }
            )
          }
          item {
            TrackSequencerCard(
              sections = sequencerSections,
              selectedSectionId = selectedSequencerSectionId,
              activeLane = activeLane,
              jobType = jobType,
              compiledCharCount = lyricsMap.length,
              onSelectSection = { viewModel.selectSequencerSection(it) },
              onMoveSection = { fromIdx, toIdx -> viewModel.moveSequencerSection(fromIdx, toIdx) },
              onToggleFill = { id, fill -> viewModel.toggleSequencerFill(id, fill) },
              onToggleTransition = { id, trans -> viewModel.toggleSequencerTransition(id, trans) },
              onToggleEnabled = { id -> viewModel.toggleSequencerSectionEnabled(id) },
              onClearSectionModifiers = { id -> viewModel.clearSequencerSectionModifiers(id) },
              onResetSequencer = { viewModel.resetTrackSequencer(context) }
            )
          }
          item {
            PromptBox(
              title = "Lyrics Box (Structure Map)",
              text = lyricsMap,
              onTextChanged = { viewModel.updateLyricsMap(it) },
              limit = LYRICS_LIMIT,
              minLines = 6,
              extraHeaderAction = {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  TextButton(
                    onClick = { showStructuresPicker = true },
                    modifier = Modifier
                      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                      .testTag("action_lyrics_pick_structure")
                  ) {
                    Text("Pick Structure", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StudioWinner)
                  }
                  TextButton(
                    onClick = { viewModel.updateLyricsMap(viewModel.bankRepo.buildV6LyricsMap(activeLane, jobType)) },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  ) {
                    Text("Regen Map", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                  }
                }
              },
              onCopy = { viewModel.copyToClipboard(context, "Lyrics Map", lyricsMap) }
            )
          }
          item { bundleActionButtons() }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 14.dp)
          .testTag("build_list"),
        contentPadding = PaddingValues(top = 10.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        if (modeSwitchUndoSnapshot != null || blueprintUndoSnapshot != null || structureUndoSnapshot != null) {
          item { undoBannersSection() }
        }
        item { monitorCard() }
        item { quickTemplatesSection() }
        item { quickActionsRow() }
        item { voiceDictationCard() }
        item {
          RecentPromptsHistoryCard(
            history = recentHistory,
            onRecallVariation = { entry ->
              viewModel.recallPromptVariation(entry, navigateToBuild = false, context = context)
            },
            onCopyPrompt = { entry ->
              viewModel.copyToClipboard(context, "Suno Prompt", entry.prompt)
            },
            onDeleteEntry = { id -> viewModel.deletePromptHistoryEntry(id) },
            onClearAll = { viewModel.clearPromptHistory() },
            onExportBackupFile = { includeSnap ->
              pendingExportIncludeSnapshot = includeSnap
              exportHistoryLauncher.launch("booda_prompt_history.json")
            },
            onCopyBackupJson = { includeSnap ->
              viewModel.copyPromptHistoryToClipboard(context, includeSnapshot = includeSnap)
            },
            onImportBackupFile = { mode, restoreSnap ->
              pendingImportMode = mode
              pendingImportRestoreSnapshot = restoreSnap
              importHistoryLauncher.launch(arrayOf("application/json", "text/plain"))
            },
            onImportBackupJson = { json, mode, restore ->
              viewModel.importPromptHistoryFromJson(context, json, restoreSnapshot = restore, mode = mode)
            },
            onSaveAsTemplate = { entry -> viewModel.saveHistoryEntryAsTemplate(entry, context) },
            validateSchema = viewModel::validateHistoryBackupSchema
          )
        }
        item {
          SunoPromptWorkstation(
            title = "Style of Music · Workstation",
            promptText = stylePrompt,
            onPromptChanged = { viewModel.updateStylePrompt(it) },
            onToggleChip = { chip -> viewModel.toggleWorkstationChipForBuild(chip, context) },
            onCopy = { viewModel.copyToClipboard(context, "Style Prompt", stylePrompt) },
            maxChars = STYLE_LIMIT,
            styleHeaderCap = STYLE_LIMIT,
            isSimpleBoxMode = false,
            isPreserve = isPreserve,
            activeLane = activeLane,
            minLines = 3,
            onInsertLockLine = { viewModel.autoFixComplianceRule(ComplianceRuleId.PRESERVE_LOCK_LINE, context) },
            onStripArtists = { viewModel.autoFixAllCompliance(context) },
            onOpenLaneGrid = { viewModel.setTab(StudioTab.LANES) },
            inputTestTag = "input_style_of_music",
            copyTestTag = "copy_style_of_music"
          )
        }
        item {
          PromptBox(
            title = "Exclude Styles (Negatives)",
            text = excludeText,
            onTextChanged = { viewModel.updateExcludeText(it) },
            limit = EXCLUDE_LIMIT,
            minLines = 2,
            extraHeaderAction = {
              Box {
                TextButton(
                  onClick = { showExcludeDropdown = true },
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Text("Banks ▾", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                }
                DropdownMenu(
                  expanded = showExcludeDropdown,
                  onDismissRequest = { showExcludeDropdown = false }
                ) {
                  viewModel.bankRepo.excludeBanks.forEach { eb ->
                    DropdownMenuItem(
                      text = { Text(eb.name) },
                      onClick = {
                        viewModel.selectExcludeBank(eb.name)
                        showExcludeDropdown = false
                      }
                    )
                  }
                }
              }
            },
            onCopy = { viewModel.copyToClipboard(context, "Exclude Styles", excludeText) }
          )
        }
        item {
          TrackSequencerCard(
            sections = sequencerSections,
            selectedSectionId = selectedSequencerSectionId,
            activeLane = activeLane,
            jobType = jobType,
            compiledCharCount = lyricsMap.length,
            onSelectSection = { viewModel.selectSequencerSection(it) },
            onMoveSection = { fromIdx, toIdx -> viewModel.moveSequencerSection(fromIdx, toIdx) },
            onToggleFill = { id, fill -> viewModel.toggleSequencerFill(id, fill) },
            onToggleTransition = { id, trans -> viewModel.toggleSequencerTransition(id, trans) },
            onToggleEnabled = { id -> viewModel.toggleSequencerSectionEnabled(id) },
            onClearSectionModifiers = { id -> viewModel.clearSequencerSectionModifiers(id) },
            onResetSequencer = { viewModel.resetTrackSequencer(context) }
          )
        }
        item {
          PromptBox(
            title = "Lyrics Box (Structure Map)",
            text = lyricsMap,
            onTextChanged = { viewModel.updateLyricsMap(it) },
            limit = LYRICS_LIMIT,
            minLines = 6,
            extraHeaderAction = {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                TextButton(
                  onClick = { showStructuresPicker = true },
                  modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("action_lyrics_pick_structure")
                ) {
                  Text("Pick Structure", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StudioWinner)
                }
                TextButton(
                  onClick = { viewModel.updateLyricsMap(viewModel.bankRepo.buildV6LyricsMap(activeLane, jobType)) },
                  modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                  Text("Regen Map", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                }
              }
            },
            onCopy = { viewModel.copyToClipboard(context, "Lyrics Map", lyricsMap) }
          )
        }
        item {
          SettingsCardView(
            jobType = jobType,
            variety = variety,
            onVarietyChange = { viewModel.setVariety(it) },
            weirdness = weirdness,
            onWeirdnessChange = { viewModel.setWeirdness(it) },
            styleInfluence = styleInfluence,
            onStyleInfluenceChange = { viewModel.setStyleInfluence(it) },
            audioInfluence = audioInfluence,
            onAudioInfluenceChange = { viewModel.setAudioInfluence(it) },
            onResetToDefaults = { viewModel.resetSlidersForCurrentJob(context) }
          )
        }
        item { handoffCard() }
        item { preFlightAuditCard() }
        item { bundleActionButtons() }
      }
    }
  }

  // Save Session Modal (Optional Title with Auto Lane/BPM/Mode Fallback)
  if (showSaveSessionModal) {
    val autoLabel = PromptSessionEntity.buildFallbackTitle(
      activeLane = activeLane,
      bpmHint = audioAnalysis?.takeIf { it.isAudioMeasured }?.bpm?.let { "${it.toInt()} BPM" } ?: "",
      jobType = jobType
    )
    AlertDialog(
      onDismissRequest = { showSaveSessionModal = false },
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
            value = sessionTitleInput,
            onValueChange = { if (it.length <= 80) sessionTitleInput = it },
            label = { Text("Session Title (Optional)") },
            placeholder = { Text(autoLabel, color = TextMuted) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("build_save_session_title_input")
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.saveCurrentSession(title = sessionTitleInput, captureSource = "Manual", context = context)
            showSaveSessionModal = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("build_save_session_confirm")
        ) {
          Text("Save Session", color = Color.Black, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showSaveSessionModal = false },
          modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        ) {
          Text("Cancel", color = TextSecondary)
        }
      }
    )
  }

  // Save Take Modal
  if (showSaveModal) {
    AlertDialog(
      onDismissRequest = { showSaveModal = false },
      title = { Text("Save Take to Logbook", color = TextPrimary) },
      text = {
        Column {
          Text("Assign a name to log this Suno package and track its generation outcome (max 120 chars):", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = takeNameInput,
            onValueChange = { if (it.length <= 120) takeNameInput = it },
            label = { Text("Take Name (${takeNameInput.length}/120)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_save_take_name")
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = beatTitleInput,
            onValueChange = { if (it.length <= 120) beatTitleInput = it },
            label = { Text("Beat Title / Project (${beatTitleInput.length}/120)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_save_beat_title")
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.saveCurrentTake(
              takeName = takeNameInput,
              beatTitle = beatTitleInput,
              context = context
            )
            showSaveModal = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
          modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        ) {
          Text("Save Take", color = Color.Black)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showSaveModal = false },
          modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        ) {
          Text("Cancel", color = TextSecondary)
        }
      },
      containerColor = StudioCardElevated
    )
  }

  if (showSaveTemplateModal) {
    val defaultBpm = audioAnalysis?.bpm?.let { "${it.toInt()} BPM" } ?: ""
    val defaultCat = when {
      activeLane.contains("lo-fi", ignoreCase = true) || activeLane.contains("jazz", ignoreCase = true) -> "Lo-Fi Hip Hop"
      activeLane.contains("dark", ignoreCase = true) || activeLane.contains("phonk", ignoreCase = true) -> "Dark Synthwave"
      activeLane.contains("drill", ignoreCase = true) -> "UK Drill"
      activeLane.contains("boom bap", ignoreCase = true) -> "Boom Bap"
      activeLane.contains("afro", ignoreCase = true) -> "Afro-Trap"
      activeLane.contains("trap", ignoreCase = true) -> "Trap"
      else -> "Custom"
    }
    SaveTemplateDialog(
      defaultTitle = "$activeLane Preset",
      defaultCategory = defaultCat,
      defaultBpmHint = defaultBpm,
      onDismiss = { showSaveTemplateModal = false },
      onSave = { title, category, bpmHint ->
        viewModel.saveCurrentAsTemplate(title = title, category = category, bpmHint = bpmHint, context = context)
        showSaveTemplateModal = false
      }
    )
  }

  if (showBlueprintPicker) {
    BlueprintLibraryPickerModal(
      onSelectBlueprint = { bp ->
        showBlueprintPicker = false
        selectedBlueprintForCustomizer = bp
      },
      onDismiss = { showBlueprintPicker = false }
    )
  }

  selectedBlueprintForCustomizer?.let { bp ->
    val measuredBpm = audioAnalysis?.takeIf { it.isAudioMeasured }?.bpm?.toInt()
    val measuredKey = audioAnalysis?.takeIf { it.isAudioMeasured }?.keyName?.takeIf { !it.equals("Unread", ignoreCase = true) }
    BlueprintCustomizerSheet(
      blueprint = bp,
      measuredBpm = measuredBpm,
      measuredKey = measuredKey,
      initialDestination = BlueprintDestination.BUILD,
      onDismiss = { selectedBlueprintForCustomizer = null },
      onInsertBlueprint = { draft ->
        viewModel.applyCustomizedBlueprint(bp, draft, context = context)
        selectedBlueprintForCustomizer = null
      },
      onSaveAsPreset = { draft, customTitle ->
        viewModel.saveCustomizedBlueprintAsTemplate(bp, draft, customTitle, context = context)
      }
    )
  }

  if (showStructuresPicker) {
    StructuresPickerSheet(
      allStructures = unifiedStructures,
      favoriteStructureIds = favoriteStructureIds,
      currentJobType = jobType,
      onToggleFavorite = { id -> viewModel.toggleFavoriteStructure(id, context = context) },
      onCopyStructure = { item -> viewModel.copyToClipboard(context, "Structure · ${item.title}", item.text) },
      onApplyStructure = { item, syncMode ->
        viewModel.applyStructureFromPicker(item, syncMode = syncMode, context = context)
        showStructuresPicker = false
      },
      onDismiss = { showStructuresPicker = false }
    )
  }

  if (showLocalExportSheet) {
    PromptExportSheet(
      viewModel = viewModel,
      initialSource = PromptExportSource.BUILD_BOXES,
      onSaveTxtFile = { suggestedFilename, formattedText ->
        pendingLocalExportFilename = suggestedFilename
        pendingLocalExportText = formattedText
        localExportTxtLauncher.launch(suggestedFilename)
      },
      onDismiss = { showLocalExportSheet = false }
    )
  }

  if (showSlotCustomizerModal) {
    SlotInjectCustomizerDialog(
      viewModel = viewModel,
      initialSlotIdx = customSlotIndex,
      onDismiss = { showSlotCustomizerModal = false },
      onInject = { idx, drum, sub808, texture, genre, append ->
        viewModel.injectCustomSlotTemplate(
          templateIndex = idx,
          customDrumMove = drum,
          custom808Move = sub808,
          customTexture = texture,
          customGenre = genre,
          appendToStyle = append,
          context = context
        )
        showSlotCustomizerModal = false
      }
    )
  }
}

@Composable
private fun SlotInjectCustomizerDialog(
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
    title = {
      Text("Customize Slot Inject", color = AmberGold, fontWeight = FontWeight.Bold)
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("slot_inject_customizer_dialog"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        if (templates.isNotEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Template #${templates[slotIdx].id} (${slotIdx + 1}/${templates.size})",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = StudioCyan
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              TextButton(
                onClick = { slotIdx = if (slotIdx <= 0) templates.lastIndex else slotIdx - 1 },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              ) { Text("Prev", color = TextPrimary) }
              TextButton(
                onClick = { slotIdx = (slotIdx + 1) % templates.size },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              ) { Text("Next", color = AmberGold) }
            }
          }
        }
        OutlinedTextField(
          value = genreOverride,
          onValueChange = { genreOverride = it.take(40) },
          label = { Text("[GENRE] / Lane", color = TextSecondary) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = drumMove,
          onValueChange = { drumMove = it.take(80) },
          label = { Text("[DRUM MOVE] (blank = lane default)", color = TextSecondary) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = bass808Move,
          onValueChange = { bass808Move = it.take(80) },
          label = { Text("[808 MOVE] (blank = lane default)", color = TextSecondary) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = textureMove,
          onValueChange = { textureMove = it.take(80) },
          label = { Text("[TEXTURE] (blank = lane default)", color = TextSecondary) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth()
        ) {
          Checkbox(checked = appendToStyle, onCheckedChange = { appendToStyle = it })
          Spacer(modifier = Modifier.width(6.dp))
          Text("Append to current Style instead of replacing", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
        }
        Surface(color = StudioBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
          Text(
            text = previewText,
            style = MonospacePrompt.copy(fontSize = 11.sp),
            color = StudioCyan,
            modifier = Modifier.padding(8.dp)
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onInject(slotIdx, drumMove, bass808Move, textureMove, genreOverride, appendToStyle) },
        colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
        modifier = Modifier
          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          .testTag("action_confirm_custom_slot_inject")
      ) {
        Text("Inject Slot", color = Color.Black, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      ) {
        Text("Cancel", color = TextSecondary)
      }
    }
  )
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
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.weight(1f)
    ) {
      IconButton(
        onClick = onToggle,
        modifier = Modifier.minimumInteractiveComponentSize()
      ) {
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
    IconButton(
      onClick = onCopy,
      modifier = Modifier.minimumInteractiveComponentSize()
    ) {
      Icon(Icons.Default.ContentCopy, contentDescription = "Copy $title", tint = StudioCyan, modifier = Modifier.size(18.dp))
    }
  }
}

@Composable
private fun ChecklistItem(title: String, isOk: Boolean, note: String) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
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
private fun BuildVoiceTranscriptionCard(
  state: TranscriptionUiState,
  onToggleDictate: (TranscriptionTarget) -> Unit,
  onApplyToLyrics: (text: String, sectionTag: String, replaceExisting: Boolean) -> Unit,
  onApplyToStyle: (text: String, replaceExisting: Boolean) -> Unit,
  onRetry: () -> Unit,
  onDismiss: () -> Unit
) {
  val isRecording = state is TranscriptionUiState.Recording
  val isTranscribing = state is TranscriptionUiState.Transcribing
  var selectedSectionTag by rememberSaveable { mutableStateOf("Hook (Dictated)") }
  var replaceExistingMode by rememberSaveable { mutableStateOf(false) }

  Surface(
    color = StudioCard,
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, StudioCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
      .testTag("build_mic_transcribe_card")
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Mic,
            contentDescription = "Microphone dictation",
            tint = AmberGold,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "VOICE HOOK & PROMPT DICTATION",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = AmberGold
          )
        }
        Surface(
          color = StudioCardElevated,
          shape = RoundedCornerShape(4.dp)
        ) {
          Text(
            text = "GEMINI-3.5-TRANSCRIBE",
            style = MonospaceMetric.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = StudioCyan,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        val recordingLyrics = state is TranscriptionUiState.Recording && state.target == TranscriptionTarget.BUILD_LYRICS
        val recordingStyle = state is TranscriptionUiState.Recording && state.target == TranscriptionTarget.BUILD_STYLE

        Button(
          onClick = { onToggleDictate(TranscriptionTarget.BUILD_LYRICS) },
          enabled = !isTranscribing && (!isRecording || recordingLyrics),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (recordingLyrics) StudioMiss else StudioCardElevated
          ),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .weight(1f)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics {
              contentDescription = if (recordingLyrics) "Stop dictating lyrics hook" else "Dictate lyrics hook with microphone"
            }
            .testTag("action_build_dictate_lyrics")
        ) {
          Icon(
            imageVector = if (recordingLyrics) Icons.Default.Stop else Icons.Default.RecordVoiceOver,
            contentDescription = null,
            tint = if (recordingLyrics) Color.White else AmberGold,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (recordingLyrics) "Stop (${(state as TranscriptionUiState.Recording).dbLevel.toInt()}dB)" else "Dictate Lyrics",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (recordingLyrics) Color.White else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Button(
          onClick = { onToggleDictate(TranscriptionTarget.BUILD_STYLE) },
          enabled = !isTranscribing && (!isRecording || recordingStyle),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (recordingStyle) StudioMiss else StudioCardElevated
          ),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .weight(1f)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics {
              contentDescription = if (recordingStyle) "Stop dictating style cue" else "Dictate style cue with microphone"
            }
            .testTag("action_build_dictate_style")
        ) {
          Icon(
            imageVector = if (recordingStyle) Icons.Default.Stop else Icons.Default.GraphicEq,
            contentDescription = null,
            tint = if (recordingStyle) Color.White else StudioCyan,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (recordingStyle) "Stop (${(state as TranscriptionUiState.Recording).dbLevel.toInt()}dB)" else "Dictate Style",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (recordingStyle) Color.White else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      when (state) {
        is TranscriptionUiState.Transcribing -> {
          Spacer(modifier = Modifier.height(8.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(color = StudioCyan, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Transcribing microphone audio via gemini-3.5-transcribe...",
              style = MaterialTheme.typography.labelSmall,
              color = StudioCyan
            )
          }
        }

        is TranscriptionUiState.Error -> {
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = state.message,
              style = MaterialTheme.typography.labelSmall,
              color = StudioMiss,
              modifier = Modifier.weight(1f)
            )
            if (state.canRetry) {
              TextButton(
                onClick = onRetry,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              ) {
                Text("Retry", color = AmberGold, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
              }
            }
          }
        }

        is TranscriptionUiState.Success -> {
          Spacer(modifier = Modifier.height(8.dp))
          var draftText by remember(state.text) { mutableStateOf(state.text) }
          Surface(
            color = StudioBg,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("build_transcript_result")
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("TRANSCRIBED AUDIO (EDIT DRAFT)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StudioWinner)
                IconButton(
                  onClick = onDismiss,
                  modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                  Icon(Icons.Default.Close, contentDescription = "Dismiss transcript", tint = TextMuted, modifier = Modifier.size(16.dp))
                }
              }
              OutlinedTextField(
                value = draftText,
                onValueChange = { draftText = it.take(600) },
                minLines = 2,
                maxLines = 4,
                textStyle = MonospacePrompt.copy(fontSize = 12.sp, color = TextPrimary),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = StudioCard,
                  unfocusedContainerColor = StudioCard,
                  focusedBorderColor = StudioCyan,
                  unfocusedBorderColor = StudioBorder
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("input_dictation_draft")
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Note: Style insertion enforces 1,000c cap, Preserve Lock Line, and auto-strips artist names.",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextMuted
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "TARGET SECTION & MODE",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = TextMuted
              )
              Spacer(modifier = Modifier.height(4.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                listOf("Hook (Dictated)", "Verse 1", "Chorus", "Bridge", "Ad-Libs").forEach { tag ->
                  FilterChip(
                    selected = selectedSectionTag == tag,
                    onClick = { selectedSectionTag = tag },
                    label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                  )
                }
                FilterChip(
                  selected = replaceExistingMode,
                  onClick = { replaceExistingMode = !replaceExistingMode },
                  label = {
                    Text(
                      text = if (replaceExistingMode) "Mode: Replace" else "Mode: Append",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                  },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                OutlinedButton(
                  onClick = { onApplyToLyrics(draftText, selectedSectionTag, replaceExistingMode) },
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("action_apply_transcript_lyrics")
                ) {
                  Text("Insert to Lyrics", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AmberGold)
                }
                OutlinedButton(
                  onClick = { onApplyToStyle(draftText, replaceExistingMode) },
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("action_apply_transcript_style")
                ) {
                  Text("Add to Style", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StudioCyan)
                }
              }
            }
          }
        }

        else -> Unit
      }
    }
  }
}
