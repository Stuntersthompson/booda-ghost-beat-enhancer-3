package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ComplianceAuditReport
import com.example.data.model.ComplianceCheckResult
import com.example.data.model.ComplianceRuleId
import com.example.data.model.ComplianceSnapshot
import com.example.data.model.SunoComplianceAuditor
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.StudioTab

@Composable
fun AdvisorScreen(viewModel: MainViewModel) {
  val context = LocalContext.current
  val jobType by viewModel.jobType.collectAsStateWithLifecycle()
  val stylePrompt by viewModel.stylePrompt.collectAsStateWithLifecycle()
  val lyricsMap by viewModel.lyricsMap.collectAsStateWithLifecycle()
  val excludeText by viewModel.excludeText.collectAsStateWithLifecycle()
  val variety by viewModel.variety.collectAsStateWithLifecycle()
  val audioInfluence by viewModel.audioInfluence.collectAsStateWithLifecycle()
  val undoSnapshot by viewModel.complianceUndoSnapshot.collectAsStateWithLifecycle()
  val searchGroundingState by viewModel.searchGroundingState.collectAsStateWithLifecycle()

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

  val renderHeader = @Composable {
    Column {
      Text("SUNO V6 ADVISOR & AUDITOR", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = AmberGold)
      Text("Real-time compliance auditor with 1-tap Auto-Fix repairs and live Search-grounded Suno engineering research.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
  }

  val renderLiveAudit = @Composable {
    LiveAuditReportCard(
      report = auditReport,
      undoSnapshot = undoSnapshot,
      onAutoFixRule = { viewModel.autoFixComplianceRule(it, context) },
      onAutoFixAll = { viewModel.autoFixAllCompliance(context) },
      onUndoFix = { viewModel.undoLastComplianceFix(context) },
      onDismissUndo = { viewModel.dismissComplianceUndo() },
      onOpenBuild = { viewModel.setTab(StudioTab.BUILD) }
    )
  }

  val renderArtistHygiene = @Composable {
    ArtistNameHygieneCard(
      report = auditReport,
      onStripArtistNames = { viewModel.autoFixAllCompliance(context) }
    )
  }

  val renderLiveResearch = @Composable {
    AdvisorLiveResearchCard(
      state = searchGroundingState,
      onSearch = { viewModel.searchSunoKnowledge(it) },
      onCopyAnswer = { viewModel.copyToClipboard(context, "Suno Research Insight", it) },
      onClear = { viewModel.clearSearchGrounding() }
    )
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(StudioBg)) {
    val isWideLayout = maxWidth >= 760.dp

    if (isWideLayout) {
      Row(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        LazyColumn(modifier = Modifier.weight(0.95f).fillMaxHeight().testTag("advisor_list"), contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          item { renderHeader() }
          item { renderLiveAudit() }
          item { renderArtistHygiene() }
          item { renderLiveResearch() }
        }
        LazyColumn(modifier = Modifier.weight(1.05f).fillMaxHeight(), contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          item { OfficialLawsCard() }
          item { CreditsLimitsCard() }
          item { TroubleshootingCard() }
        }
      }
    } else {
      LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp).testTag("advisor_list"), contentPadding = PaddingValues(top = 10.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { renderHeader() }
        item { renderLiveAudit() }
        item { renderArtistHygiene() }
        item { renderLiveResearch() }
        item { OfficialLawsCard() }
        item { CreditsLimitsCard() }
        item { TroubleshootingCard() }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveAuditReportCard(
  report: ComplianceAuditReport,
  undoSnapshot: ComplianceSnapshot?,
  onAutoFixRule: (ComplianceRuleId) -> Unit,
  onAutoFixAll: () -> Unit,
  onUndoFix: () -> Unit,
  onDismissUndo: () -> Unit,
  onOpenBuild: () -> Unit
) {
  Surface(
    color = StudioCard,
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, if (report.allPassed) StudioWinner.copy(alpha = 0.4f) else AmberGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
      .testTag("live_audit_report_card")
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("LIVE AUDIT REPORT", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = StudioCyan)
        Surface(color = if (report.allPassed) StudioWinner.copy(alpha = 0.16f) else StudioMiss.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
          Text(
            text = "${report.passedCount}/${report.totalCount} PASS",
            style = MonospaceMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = if (report.allPassed) StudioWinner else StudioMiss,
            modifier = Modifier
              .padding(horizontal = 8.dp, vertical = 3.dp)
              .semantics { contentDescription = "Compliance score ${report.passedCount} of ${report.totalCount} rules passing" }
              .testTag("advisor_score_badge")
          )
        }
      }

      if (!report.allPassed) {
        Spacer(modifier = Modifier.height(10.dp))
        Button(
          onClick = onAutoFixAll,
          colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Auto-Fix all ${report.totalCount - report.passedCount} failing Suno v6 compliance rules" }
            .testTag("action_autofix_all")
        ) {
          Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Auto-Fix All Issues (${report.totalCount - report.passedCount})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color.Black)
        }
      }

      AnimatedVisibility(visible = undoSnapshot != null) {
        if (undoSnapshot != null) {
          Surface(
            color = StudioCardElevated,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).border(0.5.dp, StudioCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).testTag("advisor_undo_banner")
          ) {
            FlowRow(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Text(undoSnapshot.fixSummary.ifBlank { "Applied compliance fix" }, style = MaterialTheme.typography.labelSmall, color = StudioCyan, modifier = Modifier.weight(1f, fill = false))
              Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                  onClick = onUndoFix,
                  modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .semantics { contentDescription = "Undo Last Auto-Fix and restore prior prompts and sliders" }
                    .testTag("action_undo_autofix")
                ) {
                  Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo Auto-Fix", tint = AmberGold, modifier = Modifier.size(15.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Undo Last Auto-Fix", color = AmberGold, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
                IconButton(
                  onClick = onDismissUndo,
                  modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).semantics { contentDescription = "Dismiss undo banner" }
                ) {
                  Icon(Icons.Default.Close, contentDescription = "Dismiss undo notice", tint = TextMuted, modifier = Modifier.size(14.dp))
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      report.checks.forEach { check ->
        AuditCheckItem(check = check, onAutoFix = { onAutoFixRule(check.id) }, onOpenBuild = onOpenBuild)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuditCheckItem(
  check: ComplianceCheckResult,
  onAutoFix: () -> Unit,
  onOpenBuild: () -> Unit
) {
  Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
      Icon(
        imageVector = if (check.passed) Icons.Default.CheckCircle else Icons.Default.Cancel,
        contentDescription = if (check.passed) "${check.label} passed" else "${check.label} failed",
        tint = if (check.passed) StudioWinner else StudioMiss,
        modifier = Modifier.padding(top = 2.dp).size(16.dp)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(check.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
        Text(check.detail, style = MaterialTheme.typography.labelSmall, color = if (check.passed) TextSecondary else StudioMiss)
      }
    }

    if (!check.passed) {
      FlowRow(modifier = Modifier.fillMaxWidth().padding(start = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (check.fixLabel != null) {
          OutlinedButton(
            onClick = onAutoFix,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberGold),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .semantics { contentDescription = "Auto-fix ${check.label}: ${check.fixLabel}" }
              .testTag("action_autofix_${check.id.name.lowercase()}")
          ) {
            Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = AmberGold, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(check.fixLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AmberGold)
          }
        }
        OutlinedButton(
          onClick = onOpenBuild,
          colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioCyan),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Fix ${check.label} directly in Build screen" }
            .testTag("action_advisor_open_build_${check.id.name.lowercase()}")
        ) {
          Text("Open in Build", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StudioCyan)
        }
      }
    }
  }
}
