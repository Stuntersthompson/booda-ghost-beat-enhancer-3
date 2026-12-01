package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiBeatConsultation
import com.example.ai.AiConsultationUiState
import com.example.ai.GeminiBeatService
import com.example.ai.TranscriptionTarget
import com.example.ai.TranscriptionUiState
import com.example.audio.AudioAnalysisResult
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SampleHonestyCard(
  analysis: AudioAnalysisResult,
  heardVocalText: String?,
  transcriptionState: TranscriptionUiState,
  onToggleTranscribeMic: () -> Unit,
  onRetryTranscribe: () -> Unit,
  onClearWords: () -> Unit,
  onOpenEditWords: () -> Unit,
  onPushWordsToBuild: () -> Unit
) {
  val isRecordingMic = transcriptionState is TranscriptionUiState.Recording &&
    transcriptionState.target == TranscriptionTarget.ANALYZE_SAMPLE_WORDS
  val isTranscribingMic = transcriptionState is TranscriptionUiState.Transcribing &&
    transcriptionState.target == TranscriptionTarget.ANALYZE_SAMPLE_WORDS
  val transcribeError = (transcriptionState as? TranscriptionUiState.Error)
    ?.takeIf { it.target == TranscriptionTarget.ANALYZE_SAMPLE_WORDS }
  val hasPushableWords = !analysis.sampleWordsText.isNullOrBlank() ||
    (!heardVocalText.isNullOrBlank() && !heardVocalText.contains("No intelligible", ignoreCase = true))

  Surface(
    color = StudioCard,
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "WHAT THE SAMPLE SAYS",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = AmberGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Surface(color = Color(0x3310B981), shape = RoundedCornerShape(4.dp)) {
          Text(
            text = "HONESTY LAW: NO GUESSING",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = StudioWinner,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Surface(color = StudioBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(modifier = Modifier.padding(10.dp)) {
          if (analysis.sampleWordsText != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(color = StudioCardElevated, shape = RoundedCornerShape(4.dp)) {
                Text(
                  text = analysis.sampleWordsKind ?: "Heard clearly",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                  color = StudioCyan,
                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
              }
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = "\"${analysis.sampleWordsText}\"", style = MonospacePrompt.copy(fontSize = 12.sp), color = TextPrimary)
            }
          } else {
            Text(
              text = heardVocalText ?: "No words made out. (Sampled vocals remain preservation-locked)",
              style = MonospacePrompt.copy(fontSize = 12.sp),
              color = TextSecondary
            )
          }
        }
      }

      if (isTranscribingMic) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          CircularProgressIndicator(color = StudioCyan, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Transcribing vocal hook with gemini-3.5-transcribe...", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
        }
      } else if (transcribeError != null) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text(transcribeError.message, style = MaterialTheme.typography.labelSmall, color = StudioMiss, modifier = Modifier.weight(1f))
          if (transcribeError.canRetry) {
            TextButton(onClick = onRetryTranscribe, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
              Text("Retry", color = AmberGold, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        if (analysis.sampleWordsText != null) {
          TextButton(onClick = onClearWords, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
            Text("Clear", style = MaterialTheme.typography.labelSmall, color = StudioMiss)
          }
        }
        if (hasPushableWords) {
          OutlinedButton(
            onClick = onPushWordsToBuild,
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("action_push_words_to_build")
          ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Push to Build", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = NeonCyan)
          }
        }
        Button(
          onClick = onToggleTranscribeMic,
          enabled = !isTranscribingMic,
          colors = ButtonDefaults.buttonColors(containerColor = if (isRecordingMic) StudioMiss else StudioCardElevated),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = if (isRecordingMic) "Stop microphone transcription" else "Transcribe sample hook from microphone" }
            .testTag("action_analyze_transcribe_mic")
        ) {
          Icon(
            imageVector = if (isRecordingMic) Icons.Default.Stop else Icons.Default.GraphicEq,
            contentDescription = null,
            tint = if (isRecordingMic) Color.White else AmberGold,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (isRecordingMic) "Stop (${(transcriptionState as TranscriptionUiState.Recording).dbLevel.toInt()}dB)" else "Transcribe Mic",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (isRecordingMic) Color.White else AmberGold
          )
        }
        OutlinedButton(
          onClick = onOpenEditWords,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        ) {
          Icon(Icons.Default.Edit, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(14.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = if (analysis.sampleWordsText != null) "Edit" else "Type", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeminiAnalystCard(
  analysis: AudioAnalysisResult,
  aiConsultation: AiBeatConsultation?,
  aiState: AiConsultationUiState,
  onRetryAi: () -> Unit,
  onCopyPrompt: (String, String) -> Unit,
  onSendPromptToBuild: (String) -> Unit,
  onSendPromptToSimple: (String) -> Unit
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
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "GEMINI MULTIMODAL BEAT ANALYST",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = StudioCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        val (statusLabel, statusColor) = when (aiState) {
          is AiConsultationUiState.Loading -> "LIVE" to AmberGold
          is AiConsultationUiState.Success -> "AI VERIFIED" to StudioWinner
          is AiConsultationUiState.Error -> "ERROR" to StudioMiss
          is AiConsultationUiState.Idle -> "READY" to TextMuted
        }
        Surface(color = statusColor.copy(alpha = 0.16f), shape = RoundedCornerShape(4.dp)) {
          Text(
            text = statusLabel,
            style = MonospaceMetric.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = statusColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
          )
        }
      }

      if (aiState is AiConsultationUiState.Loading) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(color = StudioBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth().testTag("ai_loading_banner")) {
          Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(color = StudioCyan, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(aiState.stage, style = MaterialTheme.typography.labelMedium, color = StudioCyan)
          }
        }
      } else if (aiState is AiConsultationUiState.Error) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
          color = Color(0x22EF4444),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth().border(1.dp, StudioMiss.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).testTag("ai_error_banner")
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Warning, contentDescription = null, tint = StudioMiss, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Cloud AI Consultation Unavailable", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = StudioMiss)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            if (aiState.canRetry) {
              Spacer(modifier = Modifier.height(8.dp))
              Button(
                onClick = onRetryAi,
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("action_retry_ai_analysis")
              ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry AI Analysis", color = Color.Black)
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = aiConsultation?.tacticalAdvice ?: "Keep the uploaded sample leading at full dynamic range. Add crisp half-time snare and tuned 808 sub.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextPrimary
      )

      if (!aiConsultation?.suggestedSettings.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(aiConsultation?.suggestedSettings.orEmpty(), style = MonospaceMetric.copy(fontSize = 11.sp), color = AmberGoldLight)
      }

      if (!aiConsultation?.recommendedStylePrompt.isNullOrBlank()) {
        val recPrompt = aiConsultation?.recommendedStylePrompt.orEmpty()
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
          color = StudioBg,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(0.5.dp, NeonCyan.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("PRIMARY AI STYLE PROMPT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = NeonCyan)
            Text(recPrompt, style = MonospacePrompt.copy(fontSize = 12.sp), color = TextPrimary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedButton(
                onClick = { onSendPromptToBuild(recPrompt) },
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("action_apply_ai_style_build")
              ) {
                Text("-> Build", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = NeonCyan)
              }
              OutlinedButton(
                onClick = { onSendPromptToSimple(recPrompt) },
                border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.7f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("action_apply_ai_style_simple")
              ) {
                Text("-> Simple", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = NeonMagenta)
              }
            }
          }
        }
      }

      val cardContext = LocalContext.current
      val uriHandler = LocalUriHandler.current
      if (!aiConsultation?.searchGroundingSummary.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(color = StudioBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth().testTag("analyze_search_grounding_box")) {
          Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Language, contentDescription = "Google Search Grounding", tint = StudioCyan, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("SEARCH-GROUNDED SUNO V6 INSIGHT (GEMINI-4-HYDROGEN)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = StudioCyan)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(aiConsultation?.searchGroundingSummary.orEmpty(), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            aiConsultation?.groundedSources.orEmpty().take(3).forEach { src ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .clip(RoundedCornerShape(6.dp))
                  .clickable {
                    if (GeminiBeatService.isSafeHttpUri(src.uri)) {
                      try {
                        uriHandler.openUri(src.uri)
                      } catch (_: Exception) {
                        Toast.makeText(cardContext, "No browser app available to open link.", Toast.LENGTH_SHORT).show()
                      }
                    } else {
                      Toast.makeText(cardContext, "Invalid or unsupported link URL.", Toast.LENGTH_SHORT).show()
                    }
                  }
                  .padding(horizontal = 4.dp, vertical = 8.dp)
                  .semantics { contentDescription = "Open grounded source ${src.title}" },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(src.title, style = MaterialTheme.typography.labelSmall, color = StudioCyan, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(14.dp))
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Text("Suggested Lane Match:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
      Text(analysis.suggestedLane, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = AmberGold)

      val suggestions = aiConsultation?.suggestions ?: emptyList()
      if (suggestions.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        Text("SUGGESTED SUNO V6 PROMPTS (<= 200 CHARS):", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AmberGold)
        Spacer(modifier = Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          suggestions.forEach { sug ->
            val slug = sug.title.lowercase().replace(" ", "_")
            Surface(color = StudioCardElevated, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth().border(0.5.dp, StudioBorder, RoundedCornerShape(8.dp))) {
              Column(modifier = Modifier.padding(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Text(sug.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AmberGold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 6.dp))
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    var sugCopiedFlash by remember { mutableStateOf(false) }
                    LaunchedEffect(sugCopiedFlash) {
                      if (sugCopiedFlash) {
                        delay(1200L)
                        sugCopiedFlash = false
                      }
                    }
                    Text("${sug.chars} / 200c", style = MonospaceMetric.copy(fontSize = 11.sp), color = StudioCyan)
                    IconButton(
                      onClick = { sugCopiedFlash = true; onCopyPrompt(sug.title, sug.prompt) },
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("action_copy_ai_suggestion_$slug")
                    ) {
                      Icon(if (sugCopiedFlash) Icons.Default.Check else Icons.Default.ContentCopy, contentDescription = "Copy Prompt: ${sug.title}", tint = if (sugCopiedFlash) StudioWinner else TextSecondary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                      onClick = { onSendPromptToBuild(sug.prompt) },
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("action_send_ai_suggestion_build_$slug")
                    ) {
                      Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send ${sug.title} to Build", tint = AmberGold, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                      onClick = { onSendPromptToSimple(sug.prompt) },
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("action_send_ai_suggestion_simple_$slug")
                    ) {
                      Icon(Icons.Default.Tune, contentDescription = "Send ${sug.title} to Simple", tint = NeonMagenta, modifier = Modifier.size(16.dp))
                    }
                  }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(sug.prompt, style = MonospacePrompt.copy(fontSize = 12.sp), color = TextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text("• ${sug.focusNote}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun AnalyzeFastHandoffDeck(
  analysis: AudioAnalysisResult,
  heardVocalText: String?,
  syncedBpm: Int?,
  syncedKey: String?,
  onSyncBpmAndKey: () -> Unit,
  onFullPreserve: () -> Unit,
  onSendToBuild: () -> Unit,
  onSendToSimple: () -> Unit,
  onCopyReport: (String) -> Unit
) {
  val detectedBpm = analysis.bpm?.toInt()?.takeIf { it in 40..240 }
  val detectedKey = analysis.keyName?.takeIf { !it.equals("Unread", ignoreCase = true) }
  val isSynced = (detectedBpm != null && syncedBpm == detectedBpm) ||
    (!detectedKey.isNullOrBlank() && syncedKey == detectedKey)

  Surface(
    color = StudioCard,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth().testTag("analyze_fast_handoff_deck")
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("FAST STUDIO HANDOFF & SYNC", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = NeonCyan)
        if (isSynced) {
          Surface(color = StudioWinner.copy(alpha = 0.16f), shape = RoundedCornerShape(4.dp)) {
            Text(
              text = "SYNCED TO STUDIO",
              style = MonospaceMetric.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
              color = StudioWinner,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
        }
      }

      OutlinedButton(
        onClick = onSyncBpmAndKey,
        enabled = detectedBpm != null || !detectedKey.isNullOrBlank(),
        border = BorderStroke(1.dp, if (isSynced) StudioWinner else NeonCyan),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("action_sync_bpm_key")
      ) {
        Icon(Icons.Default.Sync, contentDescription = null, tint = if (isSynced) StudioWinner else NeonCyan, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        val metricsLabel = listOfNotNull(detectedBpm?.let { "$it BPM" }, detectedKey).joinToString(" · ")
        Text(
          text = if (metricsLabel.isNotBlank()) "Sync $metricsLabel -> Sequencer & Style" else "BPM/Key Unread (Measure Audio First)",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = if (isSynced) StudioWinner else NeonCyan
        )
      }

      Button(
        onClick = onFullPreserve,
        colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("action_load_full_preserve")
      ) {
        Icon(Icons.Default.Bolt, contentDescription = null, tint = Color.Black)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Build Full Preserve Package", style = MaterialTheme.typography.titleMedium, color = Color.Black)
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onSendToBuild,
          colors = ButtonDefaults.buttonColors(containerColor = StudioCardElevated),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("action_send_to_build")
        ) {
          Icon(Icons.Default.Build, contentDescription = null, tint = AmberGold)
          Spacer(modifier = Modifier.width(6.dp))
          Text("1-Tap -> Build", color = TextPrimary)
        }

        Button(
          onClick = onSendToSimple,
          colors = ButtonDefaults.buttonColors(containerColor = StudioCardElevated),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("action_send_to_simple")
        ) {
          Icon(Icons.Default.Tune, contentDescription = null, tint = StudioCyan)
          Spacer(modifier = Modifier.width(6.dp))
          Text("1-Tap -> Simple", color = TextPrimary)
        }
      }

      OutlinedButton(
        onClick = {
          val tempoText = analysis.bpm?.let {
            val est = if (analysis.isTempoEstimate) " (estimate)" else ""
            "${it.toInt()} BPM$est (${analysis.bpmConfidence} confidence)"
          } ?: "Unread"
          val centroidText = if (analysis.isAudioMeasured && analysis.isSpectralMeasured) {
            "${analysis.centroidHz.toInt()} Hz (${analysis.pocketLabel})"
          } else {
            "Unread (${analysis.pocketLabel})"
          }
          val levelText = if (analysis.isAudioMeasured) {
            "Peak ${"%.1f".format(analysis.peakDb)} dBFS · RMS ${"%.1f".format(analysis.rmsDb)} dBFS"
          } else {
            "Unread"
          }
          val report = """=== BOODA BEAT ANALYSIS REPORT ===
File: ${analysis.fileName}
Tempo: $tempoText
Musical Key: ${analysis.keyName ?: "Unread"}
Levels: $levelText
Brightness Centroid: $centroidText
Onset Density: ${if (analysis.isAudioMeasured) "${analysis.onsetRate} hits/sec" else "Unread"}
Suggested Lane: ${analysis.suggestedLane}
Sample Vocals: ${heardVocalText ?: (analysis.sampleWordsText ?: "No clear words isolated")}

[SUGGESTED SUNO PRESERVE PROMPT]
${analysis.promptPreserve}

[SUGGESTED SUNO ORIGINAL PROMPT]
${analysis.promptOriginal}
===================================""".trimIndent()
          onCopyReport(report)
        },
        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioCyan),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("action_copy_analysis_report")
      ) {
        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Copy Full Analysis Report", style = MaterialTheme.typography.labelLarge, color = StudioCyan)
      }
    }
  }
}
