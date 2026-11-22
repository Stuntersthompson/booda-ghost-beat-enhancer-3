package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.example.audio.TapTempoConfidence
import com.example.data.model.EXCLUDE_LIMIT
import com.example.data.model.JobType
import com.example.data.model.LYRICS_LIMIT
import com.example.data.model.STYLE_LIMIT
import com.example.data.model.SunoComplianceAuditor
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.StudioTab

/**
 * Interactive Studio Tools Sheet launched from the TopBar & Overflow Menu / Drawer:
 * 1) Tap Tempo & Groove Sync (honest UNREAD / ESTIMATE / LOCKED readout)
 * 2) Suno v6 Character Budget & Hygiene Checker (1000 / 5000 / 1000 + Lock Line + Artists)
 * 3) Batch Workspace Cleanup + Full Studio Backup (v2) shortcut
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudioToolsSheet(
  viewModel: MainViewModel,
  onOpenFullBackup: () -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val tapTempo by viewModel.tapTempoState.collectAsStateWithLifecycle()
  val stylePrompt by viewModel.stylePrompt.collectAsStateWithLifecycle()
  val lyricsMap by viewModel.lyricsMap.collectAsStateWithLifecycle()
  val excludeText by viewModel.excludeText.collectAsStateWithLifecycle()
  val jobType by viewModel.jobType.collectAsStateWithLifecycle()
  val activeLane by viewModel.activeLane.collectAsStateWithLifecycle()
  val variety by viewModel.variety.collectAsStateWithLifecycle()
  val audioInfluence by viewModel.audioInfluence.collectAsStateWithLifecycle()
  val recentHistory by viewModel.recentPromptHistory.collectAsStateWithLifecycle()

  val auditReport = remember(
    jobType, stylePrompt, lyricsMap, excludeText,
    variety, audioInfluence
  ) {
    SunoComplianceAuditor.audit(
      jobType = jobType,
      stylePrompt = stylePrompt,
      lyricsMap = lyricsMap,
      excludeText = excludeText,
      variety = variety,
      audioInfluence = audioInfluence
    )
  }
  val isFullyCompliant = auditReport.allPassed && auditReport.noArtistNames

  val cleanupStats = remember(recentHistory, stylePrompt) {
    viewModel.computeWorkspaceCleanupStats()
  }

  val detectedArtists = remember(stylePrompt) {
    SunoComplianceAuditor.findArtistNamesInStyle(stylePrompt)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = StudioSurface,
    contentColor = TextPrimary,
    modifier = Modifier.testTag("studio_tools_sheet")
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
          Icon(Icons.Default.Handyman, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "STUDIO TOOLS CONSOLE",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
              color = AmberGold
            )
            Text(
              text = "Tap Tempo, Budget Hygiene & Workspace Cleanup",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary
            )
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize()
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close Studio Tools", tint = TextSecondary)
        }
      }

      // 1. Tap Tempo & Groove Sync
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
              text = "1. TAP TEMPO & GROOVE SYNC",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = StudioCyan
            )
            val badgeColor = when (tapTempo.confidence) {
              TapTempoConfidence.LOCKED -> StudioWinner
              TapTempoConfidence.ESTIMATE -> AmberGold
              TapTempoConfidence.UNREAD -> TextMuted
            }
            Surface(
              color = badgeColor.copy(alpha = 0.16f),
              shape = RoundedCornerShape(4.dp)
            ) {
              Text(
                text = tapTempo.confidence.label,
                style = MonospaceMetric.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = badgeColor,
                modifier = Modifier
                  .padding(horizontal = 6.dp, vertical = 2.dp)
                  .testTag("tap_tempo_confidence_badge")
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = tapTempo.measuredBpm?.let { "${it.toInt()} BPM" } ?: "UNREAD",
                style = MonospaceMetric.copy(fontSize = 26.sp, fontWeight = FontWeight.Black),
                color = if (tapTempo.measuredBpm != null) AmberGold else TextMuted,
                modifier = Modifier.testTag("tap_tempo_bpm_readout")
              )
              Text(
                text = "Taps recorded: ${tapTempo.tapCount} · Active lane: $activeLane",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
              )
            }
            OutlinedButton(
              onClick = { viewModel.resetTapTempo() },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, StudioBorder),
              modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("action_reset_tap_tempo")
            ) {
              Icon(Icons.Default.Refresh, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Reset", color = TextSecondary)
            }
          }

          Button(
            onClick = { viewModel.recordTempoTap() },
            colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 56.dp)
              .testTag("action_tap_tempo_pad")
          ) {
            Icon(Icons.Default.TouchApp, contentDescription = null, tint = Color.Black)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (tapTempo.tapCount == 0) "TAP BEAT TEMPO (MIN 3 TAPS)" else "TAP BEAT (${tapTempo.tapCount})",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
              color = Color.Black
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedButton(
              onClick = { viewModel.applyTapTempoToStyle(0.5, context) },
              enabled = tapTempo.measuredBpm != null,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.5f)),
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("action_apply_tap_half")
            ) {
              Text("Apply x0.5", color = if (tapTempo.measuredBpm != null) StudioCyan else TextMuted)
            }
            Button(
              onClick = { viewModel.applyTapTempoToStyle(1.0, context) },
              enabled = tapTempo.measuredBpm != null,
              colors = ButtonDefaults.buttonColors(
                containerColor = StudioCyan,
                disabledContainerColor = StudioCardElevated
              ),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .weight(1.3f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("action_apply_tap_bpm")
            ) {
              Text(
                text = "Apply BPM",
                color = if (tapTempo.measuredBpm != null) Color.Black else TextMuted,
                fontWeight = FontWeight.Bold
              )
            }
            OutlinedButton(
              onClick = { viewModel.applyTapTempoToStyle(2.0, context) },
              enabled = tapTempo.measuredBpm != null,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.5f)),
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("action_apply_tap_double")
            ) {
              Text("Apply x2.0", color = if (tapTempo.measuredBpm != null) StudioCyan else TextMuted)
            }
          }
        }
      }

      // 2. Suno v6 Budget & Hygiene Checker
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
              text = "2. SUNO V6 BUDGET & HYGIENE CHECKER",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = AmberGold
            )
            Surface(
              color = if (isFullyCompliant) Color(0x2210B981) else Color(0x22EF4444),
              shape = RoundedCornerShape(4.dp)
            ) {
              Text(
                text = "${auditReport.passedCount}/${auditReport.checks.size} PASS",
                style = MonospaceMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = if (isFullyCompliant) StudioWinner else StudioMiss,
                modifier = Modifier
                  .padding(horizontal = 6.dp, vertical = 2.dp)
                  .testTag("tools_budget_score_badge")
              )
            }
          }

          BudgetMeterRow("Style Field", stylePrompt.length, STYLE_LIMIT)
          BudgetMeterRow("Lyrics Box", lyricsMap.length, LYRICS_LIMIT)
          BudgetMeterRow("Exclude Field", excludeText.length, EXCLUDE_LIMIT)

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            val lockOk = jobType != JobType.PRESERVE || stylePrompt.contains("Preserve the original sample and sampled vocals exactly as performed")
            val endOk = lyricsMap.trimEnd().endsWith("[End]")
            HygieneChip(label = if (lockOk) "Lock Line OK" else "Missing Lock Line", ok = lockOk)
            HygieneChip(label = if (endOk) "[End] Tag OK" else "Missing [End]", ok = endOk)
            HygieneChip(
              label = if (detectedArtists.isEmpty()) "0 Artist Names" else "${detectedArtists.size} Artist Name(s)",
              ok = detectedArtists.isEmpty()
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Button(
              onClick = { viewModel.autoFixAllCompliance(context) },
              enabled = !isFullyCompliant,
              colors = ButtonDefaults.buttonColors(
                containerColor = AmberGold,
                disabledContainerColor = StudioCardElevated
              ),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("action_tools_autofix")
            ) {
              Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = if (!isFullyCompliant) Color.Black else TextMuted, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (isFullyCompliant) "All Compliant" else "Auto-Fix Compliance",
                color = if (!isFullyCompliant) Color.Black else TextMuted,
                fontWeight = FontWeight.Bold
              )
            }

            OutlinedButton(
              onClick = {
                viewModel.setTab(StudioTab.ADVISOR)
                onDismiss()
              },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.6f)),
              modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("action_tools_open_advisor")
            ) {
              Text("Advisor", color = StudioCyan)
            }
          }
        }
      }

      // 3. Batch Workspace Cleanup & Full Backup (v2)
      Surface(
        color = StudioCard,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "3. BATCH WORKSPACE CLEANUP & BACKUP",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = StudioCyan
          )
          Text(
            text = "Duplicates in Recent History: ${cleanupStats.duplicateHistoryCount} · Artist-name hits: ${cleanupStats.artistTaintedFieldsCount}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Button(
              onClick = { viewModel.performBatchWorkspaceCleanup(context = context) },
              colors = ButtonDefaults.buttonColors(containerColor = StudioCardElevated),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("action_run_batch_cleanup")
            ) {
              Icon(Icons.Default.CleaningServices, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Clean Workspace", color = TextPrimary)
            }

            Button(
              onClick = {
                onDismiss()
                onOpenFullBackup()
              },
              colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("action_tools_open_full_backup")
            ) {
              Icon(Icons.Default.Backup, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Backup v2", color = Color.Black, fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
    }
  }
}

@Composable
private fun BudgetMeterRow(label: String, used: Int, limit: Int) {
  val ratio = (used.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
  val over = used > limit
  val color = when {
    over -> StudioMiss
    ratio >= 0.85f -> AmberGold
    else -> StudioCyan
  }
  Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
      Text("$used / $limit", style = MonospaceMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold), color = color)
    }
    LinearProgressIndicator(
      progress = { ratio },
      color = color,
      trackColor = StudioBg,
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(RoundedCornerShape(3.dp))
    )
  }
}

@Composable
private fun HygieneChip(label: String, ok: Boolean) {
  Surface(
    color = if (ok) Color(0x2210B981) else Color(0x22EF4444),
    shape = RoundedCornerShape(6.dp),
    modifier = Modifier.border(0.5.dp, if (ok) StudioWinner.copy(alpha = 0.5f) else StudioMiss.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
      color = if (ok) StudioWinner else StudioMiss,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    )
  }
}
