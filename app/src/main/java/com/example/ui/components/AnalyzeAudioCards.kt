package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioAnalysisResult
import com.example.audio.LoopRegion
import com.example.audio.PlaybackMath
import com.example.ui.theme.*

@Composable
fun AudioErrorNoticeBanner(
  message: String,
  onDismiss: () -> Unit
) {
  Surface(
    color = Color(0x22EF4444),
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, StudioMiss.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
      .testTag("analyze_audio_error_banner")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Icon(Icons.Default.ErrorOutline, contentDescription = "Audio error", tint = StudioMiss, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
      }
      IconButton(
        onClick = onDismiss,
        modifier = Modifier
          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          .testTag("action_dismiss_audio_error")
      ) {
        Icon(Icons.Default.Close, contentDescription = "Dismiss audio error", tint = TextSecondary, modifier = Modifier.size(18.dp))
      }
    }
  }
}

@Composable
fun AnalysisHonestNoticeBanner(note: String) {
  Surface(
    color = NeonCyan.copy(alpha = 0.12f),
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, AmberGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
      .testTag("analyze_honest_dsp_notice")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(Icons.Default.Info, contentDescription = "DSP measurement notice", tint = AmberGold, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text(text = note, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
    }
  }
}

@Composable
fun MicPermissionDeniedBanner(
  onOpenSettings: () -> Unit,
  onDismiss: () -> Unit
) {
  Surface(
    color = StudioCardElevated,
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, AmberGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
      .testTag("mic_permission_denied_banner")
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Default.MicOff, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Microphone Access Denied", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AmberGold)
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("action_dismiss_mic_denied")
        ) {
          Icon(Icons.Default.Close, contentDescription = "Dismiss microphone permission notice", tint = TextSecondary, modifier = Modifier.size(16.dp))
        }
      }
      Text(
        text = "You can still import audio files and edit all Suno prompts offline. To enable live mic recording or dictation, allow Microphone in App Settings.",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
      )
      Spacer(modifier = Modifier.height(8.dp))
      OutlinedButton(
        onClick = onOpenSettings,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      ) {
        Text("Open App Settings", color = StudioCyan, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
      }
    }
  }
}

@Composable
fun IngestionHeroCard(
  isRecording: Boolean,
  isAnalyzing: Boolean,
  hasAnalysis: Boolean,
  recordingDb: Float,
  recordingPeak: Float,
  activeLane: String,
  liveWaveformState: State<FloatArray>,
  sensitivityState: State<Float>,
  peakHoldState: State<Boolean>,
  onPickAudio: () -> Unit,
  onToggleRecord: () -> Unit
) {
  Surface(
    color = StudioCard,
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = "AUDIO BEAT INGESTION",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = AmberGold
      )
      Text(
        text = "Import a sample audio file or record directly with the studio mic to analyze tempo, musical key, and vocal fragments.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary
      )

      Spacer(modifier = Modifier.height(14.dp))

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onPickAudio,
          colors = ButtonDefaults.buttonColors(containerColor = StudioCardElevated),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("action_pick_audio")
        ) {
          Icon(Icons.Default.AudioFile, contentDescription = "Import audio file", tint = StudioCyan)
          Spacer(modifier = Modifier.width(6.dp))
          Text("Import File", color = TextPrimary)
        }

        Button(
          onClick = onToggleRecord,
          colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) StudioMiss else AmberGold),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("action_mic_record")
        ) {
          Icon(
            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
            contentDescription = if (isRecording) "Stop recording" else "Start live mic recording",
            tint = if (isRecording) Color.White else Color.Black
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (isRecording) "Stop (${recordingDb.toInt()}dB)" else "Live Record",
            color = if (isRecording) Color.White else Color.Black
          )
        }
      }

      if (isRecording) {
        Spacer(modifier = Modifier.height(12.dp))
        RealtimeWaveformVisualizer(
          amplitudesProvider = { liveWaveformState.value },
          isLiveRecording = true,
          sensitivityProvider = { sensitivityState.value },
          peakHoldEnabledProvider = { peakHoldState.value },
          activeLane = activeLane,
          beatResetKey = "live_recording",
          currentPeakDb = recordingPeak,
          currentRmsDb = recordingDb
        )
      } else if (!hasAnalysis && !isAnalyzing) {
        Spacer(modifier = Modifier.height(12.dp))
        RealtimeWaveformVisualizer(
          amplitudesProvider = { liveWaveformState.value },
          isLiveRecording = false,
          sensitivityProvider = { sensitivityState.value },
          peakHoldEnabledProvider = { peakHoldState.value },
          activeLane = activeLane,
          beatResetKey = "standby",
          bpm = null,
          durationSec = 0.0
        )
      }

      if (isAnalyzing) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically
        ) {
          CircularProgressIndicator(color = StudioCyan, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(10.dp))
          Text("Analyzing FFT, Chromagram, and Transient Flux...", style = MaterialTheme.typography.labelMedium, color = StudioCyan)
        }
      }
    }
  }
}

@Composable
fun AnalyzedWaveformSection(
  analysis: AudioAnalysisResult,
  activeLane: String,
  isRecording: Boolean,
  hasPlayableAudio: Boolean,
  isPlayingAudio: Boolean,
  isLoopingAudio: Boolean,
  isScrubbingAudio: Boolean,
  playbackPositionMs: Long,
  playbackDurationMs: Long,
  playbackProgressState: State<Float>,
  sensitivityState: State<Float>,
  peakHoldState: State<Boolean>,
  loopRegion: LoopRegion,
  isBeatSnapEnabled: Boolean,
  onSeek: (Float) -> Unit,
  onScrubStart: (Float) -> Unit,
  onScrubPreview: (Float) -> Unit,
  onScrubEnd: (Float) -> Unit,
  onTogglePlayPause: () -> Unit,
  onStop: () -> Unit,
  onToggleLoop: () -> Unit,
  onLoopStartChanged: (Float) -> Unit,
  onLoopEndChanged: (Float) -> Unit,
  onMarkLoopA: () -> Unit,
  onMarkLoopB: () -> Unit,
  onClearLoop: () -> Unit,
  onToggleBeatSnap: () -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    RealtimeWaveformVisualizer(
      amplitudesProvider = { analysis.waveformPeaksArray },
      isLiveRecording = false,
      sensitivityProvider = { sensitivityState.value },
      peakHoldEnabledProvider = { peakHoldState.value },
      playheadProgressProvider = if (hasPlayableAudio && !isRecording) {
        { playbackProgressState.value }
      } else null,
      onSeek = if (hasPlayableAudio && !isRecording) onSeek else null,
      playbackDurationMs = if (hasPlayableAudio && !isRecording) playbackDurationMs else 0L,
      isPlayingAudio = isPlayingAudio,
      isLoopingAudio = isLoopingAudio,
      isScrubbingAudio = isScrubbingAudio,
      onScrubStart = if (hasPlayableAudio && !isRecording) onScrubStart else null,
      onScrubPreview = if (hasPlayableAudio && !isRecording) onScrubPreview else null,
      onScrubEnd = if (hasPlayableAudio && !isRecording) onScrubEnd else null,
      activeLane = activeLane,
      beatResetKey = analysis.fileName,
      bpm = analysis.bpm,
      durationSec = analysis.durationSec,
      loopStartFraction = loopRegion.startFraction,
      loopEndFraction = loopRegion.endFraction,
      isLoopRegionEnabled = loopRegion.enabled,
      onLoopStartChanged = if (hasPlayableAudio && !isRecording) onLoopStartChanged else null,
      onLoopEndChanged = if (hasPlayableAudio && !isRecording) onLoopEndChanged else null
    )

    if (loopRegion.enabled && playbackDurationMs > 0L) {
      val aTime = PlaybackMath.formatDurationMmSs((loopRegion.startFraction * playbackDurationMs).toLong())
      val bTime = PlaybackMath.formatDurationMmSs((loopRegion.endFraction * playbackDurationMs).toLong())
      Surface(
        color = StudioCardElevated,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .border(0.5.dp, StudioCyan.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
          .testTag("analyze_loop_region_chip")
      ) {
        Text(
          text = "A-B Loop Active: $aTime -> $bTime${if (isBeatSnapEnabled && analysis.isAudioMeasured && analysis.bpm != null) " (Beat Snapped)" else ""}",
          style = MonospaceMetric.copy(fontSize = 11.sp),
          color = StudioCyan,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
      }
    }

    if (hasPlayableAudio && !isRecording) {
      WaveformTransportBar(
        isPlaying = isPlayingAudio,
        isLooping = isLoopingAudio,
        positionMs = playbackPositionMs,
        durationMs = playbackDurationMs,
        progress = playbackProgressState.value,
        onTogglePlayPause = onTogglePlayPause,
        onStop = onStop,
        onToggleLoop = onToggleLoop,
        onSeekFraction = onSeek,
        isLoopRegionEnabled = loopRegion.enabled,
        loopStartFraction = loopRegion.startFraction,
        loopEndFraction = loopRegion.endFraction,
        isBeatSnapEnabled = isBeatSnapEnabled,
        hasMeasuredBpm = analysis.isAudioMeasured && analysis.bpm != null,
        onMarkLoopA = onMarkLoopA,
        onMarkLoopB = onMarkLoopB,
        onClearLoop = onClearLoop,
        onToggleBeatSnap = onToggleBeatSnap
      )
    }
  }
}
