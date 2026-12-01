package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.TranscriptionTarget
import com.example.ai.TranscriptionUiState
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel

@Composable
fun AnalyzeScreen(viewModel: MainViewModel) {
  val context = LocalContext.current
  val analysis by viewModel.audioAnalysis.collectAsStateWithLifecycle()
  val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
  val recordingDb by viewModel.recordingDb.collectAsStateWithLifecycle()
  val recordingPeak by viewModel.recordingPeak.collectAsStateWithLifecycle()
  val isAnalyzing by viewModel.isAnalyzing.collectAsStateWithLifecycle()
  val aiConsultation by viewModel.aiConsultation.collectAsStateWithLifecycle()
  val aiConsultationState by viewModel.aiConsultationState.collectAsStateWithLifecycle()
  val micTranscriptionState by viewModel.micTranscriptionState.collectAsStateWithLifecycle()
  val activeLane by viewModel.activeLane.collectAsStateWithLifecycle()
  val audioError by viewModel.audioError.collectAsStateWithLifecycle()
  val playbackError by viewModel.playbackError.collectAsStateWithLifecycle()
  val micPermissionDenied by viewModel.micPermissionDenied.collectAsStateWithLifecycle()
  val syncedBpm by viewModel.syncedBpm.collectAsStateWithLifecycle()
  val syncedKey by viewModel.syncedKey.collectAsStateWithLifecycle()
  val combinedAudioError = audioError ?: playbackError

  val liveWaveformState = viewModel.liveWaveform.collectAsStateWithLifecycle()
  val sensitivityState = viewModel.visualizerSensitivity.collectAsStateWithLifecycle()
  val peakHoldState = viewModel.peakHoldEnabled.collectAsStateWithLifecycle()
  val playbackProgressState = viewModel.playbackProgress.collectAsStateWithLifecycle()

  val isPlayingAudio by viewModel.isPlayingAudio.collectAsStateWithLifecycle()
  val playbackPositionMs by viewModel.playbackPositionMs.collectAsStateWithLifecycle()
  val playbackDurationMs by viewModel.playbackDurationMs.collectAsStateWithLifecycle()
  val hasPlayableAudio by viewModel.hasPlayableAudio.collectAsStateWithLifecycle()
  val isLoopingAudio by viewModel.isLoopingAudio.collectAsStateWithLifecycle()
  val isScrubbingAudio by viewModel.isScrubbingAudio.collectAsStateWithLifecycle()
  val loopRegion by viewModel.loopRegion.collectAsStateWithLifecycle()
  val snapLoopToBeat by viewModel.snapLoopToBeat.collectAsStateWithLifecycle()

  var showWordsDialog by rememberSaveable { mutableStateOf(false) }
  var wordsInput by rememberSaveable(analysis?.fileName, analysis?.sampleWordsText) {
    mutableStateOf(analysis?.sampleWordsText ?: "")
  }
  var wordsKind by rememberSaveable(analysis?.fileName, analysis?.sampleWordsKind) {
    mutableStateOf(analysis?.sampleWordsKind ?: "Heard clearly")
  }

  val audioPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent()
  ) { uri: Uri? ->
    if (uri != null) {
      val fileName = queryFileName(context, uri) ?: "Selected Beat Audio"
      viewModel.analyzeFile(uri, fileName)
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    viewModel.onMicrophonePermissionResult(isGranted)
    if (isGranted) viewModel.startRecording()
    else Toast.makeText(context, "Microphone permission is required for live recording", Toast.LENGTH_SHORT).show()
  }

  val transcribePermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    viewModel.onMicrophonePermissionResult(isGranted)
    if (isGranted) viewModel.startMicTranscription(TranscriptionTarget.ANALYZE_SAMPLE_WORDS)
    else Toast.makeText(context, "Microphone permission is required to transcribe audio", Toast.LENGTH_SHORT).show()
  }

  val openAppSettingsAction: () -> Unit = {
    try {
      context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
          .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      )
    } catch (_: Exception) {
      Toast.makeText(context, "Open device Settings > Apps to allow Microphone access.", Toast.LENGTH_SHORT).show()
    }
  }

  val renderHero = @Composable { hasItem: Boolean ->
    IngestionHeroCard(
      isRecording = isRecording,
      isAnalyzing = isAnalyzing,
      hasAnalysis = hasItem,
      recordingDb = recordingDb,
      recordingPeak = recordingPeak,
      activeLane = activeLane,
      liveWaveformState = liveWaveformState,
      sensitivityState = sensitivityState,
      peakHoldState = peakHoldState,
      onPickAudio = { audioPickerLauncher.launch("audio/*") },
      onToggleRecord = {
        if (isRecording) viewModel.stopRecording() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
      }
    )
  }

  val renderWaveform = @Composable { item: com.example.audio.AudioAnalysisResult ->
    AnalyzedWaveformSection(
      analysis = item,
      activeLane = activeLane,
      isRecording = isRecording,
      hasPlayableAudio = hasPlayableAudio,
      isPlayingAudio = isPlayingAudio,
      isLoopingAudio = isLoopingAudio,
      isScrubbingAudio = isScrubbingAudio,
      playbackPositionMs = playbackPositionMs,
      playbackDurationMs = playbackDurationMs,
      playbackProgressState = playbackProgressState,
      sensitivityState = sensitivityState,
      peakHoldState = peakHoldState,
      loopRegion = loopRegion,
      isBeatSnapEnabled = snapLoopToBeat,
      onSeek = { viewModel.seekAudioToFraction(it) },
      onScrubStart = { viewModel.beginAudioScrub(it) },
      onScrubPreview = { viewModel.previewAudioScrub(it) },
      onScrubEnd = { viewModel.endAudioScrub(it) },
      onTogglePlayPause = { viewModel.togglePlayPauseAudio() },
      onStop = { viewModel.stopAudioPlayback() },
      onToggleLoop = { viewModel.toggleAudioLoop() },
      onLoopStartChanged = { viewModel.setLoopStartFraction(it) },
      onLoopEndChanged = { viewModel.setLoopEndFraction(it) },
      onMarkLoopA = { viewModel.markLoopStartAtPlayhead(context) },
      onMarkLoopB = { viewModel.markLoopEndAtPlayhead(context) },
      onClearLoop = { viewModel.clearLoopRegion() },
      onToggleBeatSnap = { viewModel.toggleSnapLoopToBeat() }
    )
  }

  val renderSampleCard = @Composable { item: com.example.audio.AudioAnalysisResult ->
    SampleHonestyCard(
      analysis = item,
      heardVocalText = aiConsultation?.heardVocalText,
      transcriptionState = micTranscriptionState,
      onToggleTranscribeMic = {
        if (micTranscriptionState is TranscriptionUiState.Recording) viewModel.stopMicTranscription()
        else transcribePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
      },
      onRetryTranscribe = { viewModel.retryLastTranscription() },
      onClearWords = { viewModel.setSampleWords(null) },
      onOpenEditWords = {
        wordsInput = item.sampleWordsText ?: ""
        wordsKind = item.sampleWordsKind ?: "Heard clearly"
        showWordsDialog = true
      },
      onPushWordsToBuild = { viewModel.pushSampleWordsToBuildMap(context) }
    )
  }

  val renderAiAnalyst = @Composable { item: com.example.audio.AudioAnalysisResult ->
    GeminiAnalystCard(
      analysis = item,
      aiConsultation = aiConsultation,
      aiState = aiConsultationState,
      onRetryAi = { viewModel.retryAiConsultation() },
      onCopyPrompt = { title, prompt ->
        viewModel.copyToClipboard(context, title, prompt)
        viewModel.recordGeneratedPrompt(
          prompt = prompt,
          source = "Analyze",
          lane = item.suggestedLane,
          bpm = item.bpm?.toInt()
        )
      },
      onSendPromptToBuild = { prompt -> viewModel.applyAiPromptToBuild(prompt, context) },
      onSendPromptToSimple = { prompt -> viewModel.applyAiPromptToSimple(prompt, context) }
    )
  }

  val renderFastHandoff = @Composable { item: com.example.audio.AudioAnalysisResult ->
    AnalyzeFastHandoffDeck(
      analysis = item,
      heardVocalText = aiConsultation?.heardVocalText,
      syncedBpm = syncedBpm,
      syncedKey = syncedKey,
      onSyncBpmAndKey = { viewModel.syncAnalysisBpmAndKey(context) },
      onFullPreserve = { viewModel.loadFullPreservePackageFromAnalysis() },
      onSendToBuild = { viewModel.sendAnalysisToBuild() },
      onSendToSimple = { viewModel.sendAnalysisToSimple() },
      onCopyReport = { viewModel.copyToClipboard(context, "Beat Analysis Report", it) }
    )
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(StudioBg)) {
    val isWideLayout = maxWidth >= 760.dp
    val currentAnalysis = analysis

    if (isWideLayout && currentAnalysis != null) {
      Row(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        LazyColumn(modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          if (combinedAudioError != null) item { AudioErrorNoticeBanner(combinedAudioError) { viewModel.dismissAudioError() } }
          if (micPermissionDenied) item { MicPermissionDeniedBanner(openAppSettingsAction) { viewModel.dismissMicPermissionDenied() } }
          item { renderHero(true) }
          item { renderWaveform(currentAnalysis) }
          item { AudioMeterCard(analysis = currentAnalysis, onBpmMultiplier = { viewModel.adjustBpmMultiplier(it) }) }
          if (currentAnalysis.analysisNote != null || !currentAnalysis.isAudioMeasured) {
            item { AnalysisHonestNoticeBanner(currentAnalysis.analysisNote ?: "Audio signal metrics could not be reliably measured; fields show Unread or Estimate.") }
          }
        }

        LazyColumn(modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          item { renderFastHandoff(currentAnalysis) }
          item { renderSampleCard(currentAnalysis) }
          item { renderAiAnalyst(currentAnalysis) }
        }
      }
    } else {
      LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), contentPadding = PaddingValues(top = 10.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (combinedAudioError != null) item { AudioErrorNoticeBanner(combinedAudioError) { viewModel.dismissAudioError() } }
        if (micPermissionDenied) item { MicPermissionDeniedBanner(openAppSettingsAction) { viewModel.dismissMicPermissionDenied() } }
        item { renderHero(currentAnalysis != null) }

        if (currentAnalysis != null) {
          item { renderWaveform(currentAnalysis) }
          item { AudioMeterCard(analysis = currentAnalysis, onBpmMultiplier = { viewModel.adjustBpmMultiplier(it) }) }
          if (currentAnalysis.analysisNote != null || !currentAnalysis.isAudioMeasured) {
            item { AnalysisHonestNoticeBanner(currentAnalysis.analysisNote ?: "Audio signal metrics could not be reliably measured; fields show Unread or Estimate.") }
          }
          item { renderFastHandoff(currentAnalysis) }
          item { renderSampleCard(currentAnalysis) }
          item { renderAiAnalyst(currentAnalysis) }
        }
      }
    }
  }

  if (showWordsDialog) {
    AlertDialog(
      onDismissRequest = { showWordsDialog = false },
      title = { Text("What The Sample Says", color = TextPrimary) },
      text = {
        Column {
          Text("Honesty rule: Only enter words you actually heard. Max 120 characters, no guessed completions.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = wordsInput,
            onValueChange = { if (it.length <= 120) wordsInput = it },
            placeholder = { Text("e.g. hold on to faith, I need you...") },
            label = { Text("Identified Words (${wordsInput.length}/120)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = MonospacePrompt.copy(color = TextPrimary)
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text("Confidence Label:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
          Spacer(modifier = Modifier.height(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Heard clearly", "Fragment only").forEach { kind ->
              val selected = wordsKind == kind
              Surface(
                color = if (selected) AmberGold else StudioCardElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { wordsKind = kind }
                  .border(0.5.dp, StudioBorder, RoundedCornerShape(12.dp))
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                  Text(kind, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (selected) Color.Black else TextPrimary)
                }
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = { viewModel.setSampleWords(wordsInput, wordsKind); showWordsDialog = false },
          colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
          modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        ) { Text("Save Words", color = Color.Black) }
      },
      dismissButton = {
        TextButton(onClick = { showWordsDialog = false }, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
          Text("Cancel", color = TextSecondary)
        }
      },
      containerColor = StudioCardElevated
    )
  }
}

private fun queryFileName(context: Context, uri: Uri): String? {
  var name: String? = null
  val cursor = context.contentResolver.query(uri, null, null, null, null)
  cursor?.use {
    if (it.moveToFirst()) {
      val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
      if (index >= 0) name = it.getString(index)
    }
  }
  return name
}
