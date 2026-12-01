package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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
import com.example.ai.TranscriptionTarget
import com.example.ai.TranscriptionUiState
import com.example.audio.AudioAnalysisResult
import com.example.audio.BeatMeterSnapshot
import com.example.audio.LoopRegion
import com.example.audio.PlaybackMath
import com.example.data.model.*
import com.example.ui.theme.*
import com.example.viewmodel.ClipboardFeedbackState
import com.example.viewmodel.RandomizeLockOptions
import com.example.viewmodel.RandomizeScope

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuildGrooveMonitorCard(
  audioAnalysis: AudioAnalysisResult?,
  activeLane: String,
  isRecording: Boolean,
  hasPlayableAudio: Boolean,
  isPlayingAudio: Boolean,
  playbackPositionMs: Long,
  playbackDurationMs: Long,
  isLoopingAudio: Boolean,
  isScrubbingAudio: Boolean,
  loopRegion: LoopRegion,
  snapLoopToBeat: Boolean,
  beatMeterSnapshot: BeatMeterSnapshot,
  syncedBpm: Int?,
  syncedKey: String?,
  liveWaveformState: State<FloatArray>,
  sensitivityState: State<Float>,
  peakHoldState: State<Boolean>,
  playbackProgressState: State<Float>,
  onTogglePlayPause: () -> Unit,
  onToggleLoop: () -> Unit,
  onSeekFraction: (Float) -> Unit,
  onScrubStart: (Float) -> Unit,
  onScrubPreview: (Float) -> Unit,
  onScrubEnd: (Float) -> Unit,
  onLoopStartChanged: (Float) -> Unit,
  onLoopEndChanged: (Float) -> Unit,
  onMarkLoopStart: () -> Unit,
  onMarkLoopEnd: () -> Unit,
  onClearLoopRegion: () -> Unit,
  onToggleBeatSnap: () -> Unit,
  onSyncAudioBpmKey: () -> Unit
) {
  val isMeasured = audioAnalysis?.isAudioMeasured == true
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
              onClick = onTogglePlayPause,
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
            onClick = onToggleLoop,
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

          val monitorBadgeText = when {
            audioAnalysis != null && isMeasured -> {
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
          Surface(
            color = when {
              isMeasured -> AmberGold.copy(alpha = 0.15f)
              audioAnalysis != null -> StudioMiss.copy(alpha = 0.14f)
              else -> StudioCardElevated
            },
            shape = RoundedCornerShape(4.dp)
          ) {
            Text(
              text = monitorBadgeText,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = when {
                isMeasured -> AmberGold
                audioAnalysis != null -> StudioMiss
                else -> TextSecondary
              },
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }

          if (isMeasured && (audioAnalysis?.bpm != null || !audioAnalysis?.keyName.isNullOrBlank())) {
            val isAlreadySynced = syncedBpm == audioAnalysis?.bpm?.toInt() &&
              (syncedKey == audioAnalysis?.keyName || audioAnalysis?.keyName == "Unread")
            OutlinedButton(
              onClick = onSyncAudioBpmKey,
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
              border = BorderStroke(1.dp, if (isAlreadySynced) StudioWinner else NeonCyan.copy(alpha = 0.7f)),
              shape = RoundedCornerShape(6.dp),
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("build_quick_sync_bpm_key")
            ) {
              Icon(
                imageVector = if (isAlreadySynced) Icons.Default.CheckCircle else Icons.Default.Sync,
                contentDescription = "Sync BPM and Key to Sequencer and Style",
                tint = if (isAlreadySynced) StudioWinner else NeonCyan,
                modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (isAlreadySynced) "Synced" else "Sync BPM/Key",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isAlreadySynced) StudioWinner else NeonCyan,
                maxLines = 1,
                softWrap = false
              )
            }
          }

          if (isMeasured && (audioAnalysis?.peakDb ?: -99.0) > -1.0) {
            Surface(color = Color(0x28EF4444), shape = RoundedCornerShape(4.dp)) {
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
          if (audioAnalysis != null && audioAnalysis.waveformPeaks.isNotEmpty() && !isRecording) {
            audioAnalysis.waveformPeaksArray
          } else {
            liveWaveformState.value
          }
        },
        sensitivityProvider = { sensitivityState.value },
        peakHoldEnabledProvider = { peakHoldState.value },
        playheadProgressProvider = if (hasPlayableAudio && !isRecording) {
          { playbackProgressState.value }
        } else null,
        onSeek = if (hasPlayableAudio && !isRecording) onSeekFraction else null,
        playbackDurationMs = if (hasPlayableAudio && !isRecording) playbackDurationMs else 0L,
        isPlayingAudio = isPlayingAudio,
        isLoopingAudio = isLoopingAudio,
        isScrubbingAudio = isScrubbingAudio,
        onScrubStart = if (hasPlayableAudio && !isRecording) onScrubStart else null,
        onScrubPreview = if (hasPlayableAudio && !isRecording) onScrubPreview else null,
        onScrubEnd = if (hasPlayableAudio && !isRecording) onScrubEnd else null,
        activeLane = activeLane,
        beatResetKey = audioAnalysis?.fileName ?: activeLane,
        loopStartFraction = loopRegion.startFraction,
        loopEndFraction = loopRegion.endFraction,
        isLoopRegionEnabled = loopRegion.enabled,
        onLoopStartChanged = if (hasPlayableAudio && !isRecording) onLoopStartChanged else null,
        onLoopEndChanged = if (hasPlayableAudio && !isRecording) onLoopEndChanged else null,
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
            onClick = onMarkLoopStart,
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
            onClick = onMarkLoopEnd,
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
              onClick = onClearLoopRegion,
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("build_action_clear_loop")
            ) {
              Text("Clear A-B", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
          }
          val hasBpm = isMeasured && audioAnalysis?.bpm != null
          FilterChip(
            selected = snapLoopToBeat && hasBpm,
            enabled = hasBpm,
            onClick = onToggleBeatSnap,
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

@Composable
fun BuildUndoBannersCard(
  modeSwitchUndoSnapshot: ComplianceSnapshot?,
  blueprintUndoSnapshot: ComplianceSnapshot?,
  structureUndoSnapshot: ComplianceSnapshot?,
  templatePickerUndoSnapshot: TemplateWorkspaceUndoSnapshot?,
  audioSyncUndoSnapshot: AudioSyncUndoSnapshot?,
  onUndoModeSwitch: () -> Unit,
  onDismissModeSwitch: () -> Unit,
  onUndoBlueprint: () -> Unit,
  onDismissBlueprint: () -> Unit,
  onUndoStructure: () -> Unit,
  onDismissStructure: () -> Unit,
  onUndoTemplate: () -> Unit,
  onDismissTemplate: () -> Unit,
  onUndoAudioSync: () -> Unit,
  onDismissAudioSync: () -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    modeSwitchUndoSnapshot?.let { snap ->
      BuildUndoBannerRow(
        message = snap.fixSummary.ifBlank { "Mode switched" },
        borderColor = AmberGold.copy(alpha = 0.6f),
        textColor = TextPrimary,
        bannerTag = "build_mode_switch_undo_banner",
        undoTag = "action_undo_mode_switch",
        dismissDescription = "Dismiss mode switch notice",
        onUndo = onUndoModeSwitch,
        onDismiss = onDismissModeSwitch
      )
    }
    blueprintUndoSnapshot?.let { snap ->
      BuildUndoBannerRow(
        message = snap.fixSummary.ifBlank { "Blueprint inserted" },
        borderColor = StudioCyan.copy(alpha = 0.6f),
        textColor = StudioCyan,
        bannerTag = "build_blueprint_undo_banner",
        undoTag = "action_undo_blueprint",
        dismissDescription = "Dismiss blueprint insertion notice",
        onUndo = onUndoBlueprint,
        onDismiss = onDismissBlueprint
      )
    }
    structureUndoSnapshot?.let { snap ->
      BuildUndoBannerRow(
        message = snap.fixSummary.ifBlank { "Structure applied" },
        borderColor = StudioWinner.copy(alpha = 0.65f),
        textColor = StudioWinner,
        bannerTag = "build_structure_undo_banner",
        undoTag = "action_undo_structure",
        dismissDescription = "Dismiss structure application notice",
        onUndo = onUndoStructure,
        onDismiss = onDismissStructure
      )
    }
    templatePickerUndoSnapshot?.let { snap ->
      BuildUndoBannerRow(
        message = "Loaded template '${snap.templateTitle}'",
        borderColor = NeonMagenta.copy(alpha = 0.65f),
        textColor = NeonMagenta,
        bannerTag = "build_template_undo_banner",
        undoTag = "action_undo_template_apply_in_build",
        dismissDescription = "Dismiss template apply notice",
        onUndo = onUndoTemplate,
        onDismiss = onDismissTemplate
      )
    }
    audioSyncUndoSnapshot?.let { snap ->
      BuildUndoBannerRow(
        message = snap.summary.ifBlank { "Synced audio BPM & Key" },
        borderColor = NeonCyan.copy(alpha = 0.7f),
        textColor = NeonCyan,
        bannerTag = "build_audio_sync_undo_banner",
        undoTag = "action_undo_audio_sync",
        dismissDescription = "Dismiss BPM and Key sync notice",
        onUndo = onUndoAudioSync,
        onDismiss = onDismissAudioSync
      )
    }
  }
}

@Composable
private fun BuildUndoBannerRow(
  message: String,
  borderColor: Color,
  textColor: Color,
  bannerTag: String,
  undoTag: String,
  dismissDescription: String,
  onUndo: () -> Unit,
  onDismiss: () -> Unit
) {
  Surface(
    color = StudioCardElevated,
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, borderColor, RoundedCornerShape(10.dp))
      .testTag(bannerTag)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = message,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = textColor,
        modifier = Modifier.weight(1f)
      )
      TextButton(
        onClick = onUndo,
        modifier = Modifier
          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          .testTag(undoTag)
      ) {
        Text("Undo", color = NeonCyan, fontWeight = FontWeight.Bold)
      }
      IconButton(
        onClick = onDismiss,
        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      ) {
        Icon(Icons.Default.Close, contentDescription = dismissDescription, tint = TextMuted, modifier = Modifier.size(16.dp))
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuildVoiceDictationSection(
  micPermissionDenied: Boolean,
  micTranscriptionState: TranscriptionUiState,
  onDismissMicDenied: () -> Unit,
  onToggleDictate: (TranscriptionTarget) -> Unit,
  onApplyToLyrics: (text: String, sectionTag: String, replaceExisting: Boolean) -> Unit,
  onApplyToStyle: (text: String, replaceExisting: Boolean) -> Unit,
  onRetry: () -> Unit,
  onDismissTranscript: () -> Unit
) {
  val context = LocalContext.current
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
            onClick = onDismissMicDenied,
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("action_dismiss_mic_denied")
          ) {
            Icon(Icons.Default.Close, contentDescription = "Dismiss microphone permission notice", tint = TextMuted, modifier = Modifier.size(16.dp))
          }
        }
      }
    }

    val isRecording = micTranscriptionState is TranscriptionUiState.Recording
    val isTranscribing = micTranscriptionState is TranscriptionUiState.Transcribing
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
            Icon(Icons.Default.Mic, contentDescription = "Microphone dictation", tint = AmberGold, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("VOICE HOOK & PROMPT DICTATION", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AmberGold)
          }
          Surface(color = StudioCardElevated, shape = RoundedCornerShape(4.dp)) {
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

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val recordingLyrics = micTranscriptionState is TranscriptionUiState.Recording && micTranscriptionState.target == TranscriptionTarget.BUILD_LYRICS
          val recordingStyle = micTranscriptionState is TranscriptionUiState.Recording && micTranscriptionState.target == TranscriptionTarget.BUILD_STYLE

          Button(
            onClick = { onToggleDictate(TranscriptionTarget.BUILD_LYRICS) },
            enabled = !isTranscribing && (!isRecording || recordingLyrics),
            colors = ButtonDefaults.buttonColors(containerColor = if (recordingLyrics) StudioMiss else StudioCardElevated),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .weight(1f)
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .semantics { contentDescription = if (recordingLyrics) "Stop dictating lyrics hook" else "Dictate lyrics hook with microphone" }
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
              text = if (recordingLyrics) "Stop (${(micTranscriptionState as TranscriptionUiState.Recording).dbLevel.toInt()}dB)" else "Dictate Lyrics",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = if (recordingLyrics) Color.White else TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }

          Button(
            onClick = { onToggleDictate(TranscriptionTarget.BUILD_STYLE) },
            enabled = !isTranscribing && (!isRecording || recordingStyle),
            colors = ButtonDefaults.buttonColors(containerColor = if (recordingStyle) StudioMiss else StudioCardElevated),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .weight(1f)
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .semantics { contentDescription = if (recordingStyle) "Stop dictating style cue" else "Dictate style cue with microphone" }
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
              text = if (recordingStyle) "Stop (${(micTranscriptionState as TranscriptionUiState.Recording).dbLevel.toInt()}dB)" else "Dictate Style",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = if (recordingStyle) Color.White else TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        when (micTranscriptionState) {
          is TranscriptionUiState.Transcribing -> {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              CircularProgressIndicator(color = StudioCyan, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Transcribing microphone audio via gemini-3.5-transcribe...", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
            }
          }
          is TranscriptionUiState.Error -> {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(micTranscriptionState.message, style = MaterialTheme.typography.labelSmall, color = StudioMiss, modifier = Modifier.weight(1f))
              if (micTranscriptionState.canRetry) {
                TextButton(onClick = onRetry, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                  Text("Retry", color = AmberGold, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
              }
            }
          }
          is TranscriptionUiState.Success -> {
            Spacer(modifier = Modifier.height(8.dp))
            var draftText by remember(micTranscriptionState.text) { mutableStateOf(micTranscriptionState.text) }
            Surface(color = StudioBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth().testTag("build_transcript_result")) {
              Column(modifier = Modifier.padding(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Text("TRANSCRIBED AUDIO (EDIT DRAFT)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StudioWinner)
                  IconButton(onClick = onDismissTranscript, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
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
                  modifier = Modifier.fillMaxWidth().testTag("input_dictation_draft")
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Note: Style insertion enforces 1,000c cap, Preserve Lock Line, and auto-strips artist names.",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  color = TextMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    label = { Text(if (replaceExistingMode) "Mode: Replace" else "Mode: Append", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                  )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(
                    onClick = { onApplyToLyrics(draftText, selectedSectionTag, replaceExistingMode) },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("action_apply_transcript_lyrics")
                  ) {
                    Text("Insert to Lyrics", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AmberGold)
                  }
                  OutlinedButton(
                    onClick = { onApplyToStyle(draftText, replaceExistingMode) },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("action_apply_transcript_style")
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
}
