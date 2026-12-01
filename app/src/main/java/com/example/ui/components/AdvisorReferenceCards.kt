package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.GeminiBeatService
import com.example.ai.SearchGroundedAnswer
import com.example.ai.SearchGroundingUiState
import com.example.data.model.ComplianceAuditReport
import com.example.data.model.LOCK_LINE
import com.example.ui.theme.*

@Composable
fun AdvisorLiveResearchCard(
  state: SearchGroundingUiState,
  onSearch: (String) -> Unit,
  onCopyAnswer: (String) -> Unit,
  onClear: () -> Unit
) {
  var queryInput by rememberSaveable { mutableStateOf("") }
  val researchContext = LocalContext.current
  val uriHandler = LocalUriHandler.current
  val quickQueries = listOf(
    "Suno v6 Extend rules",
    "Suno v6 808 mud fix",
    "Stop vocal hallucinations",
    "Sample BPM tempo lock"
  )

  Surface(
    color = StudioCard,
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, StudioCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
      .testTag("advisor_research_card")
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f).padding(end = 6.dp)) {
          Icon(Icons.Default.TravelExplore, contentDescription = "Google Search Grounding", tint = StudioCyan, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "LIVE STUDIO RESEARCH (SEARCH GROUNDED)",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = StudioCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Surface(color = StudioCyan.copy(alpha = 0.14f), shape = RoundedCornerShape(4.dp)) {
          Text(
            text = "GOOGLE SEARCH",
            style = MonospaceMetric.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = StudioCyan,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Query up-to-date Suno v6 tips, mixing techniques, and beat engineering guides backed by Google Search.",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
      )
      Spacer(modifier = Modifier.height(10.dp))

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
          value = queryInput,
          onValueChange = { queryInput = it },
          placeholder = { Text("Ask about Suno v6 Extend, 808 mix, structure tags...", color = TextMuted) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = { if (queryInput.isNotBlank()) onSearch(queryInput) }),
          shape = RoundedCornerShape(10.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = StudioBg,
            unfocusedContainerColor = StudioBg,
            focusedBorderColor = StudioCyan,
            unfocusedBorderColor = StudioBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
          ),
          modifier = Modifier.weight(1f).testTag("input_advisor_research")
        )

        Button(
          onClick = { onSearch(queryInput) },
          enabled = queryInput.isNotBlank() && state !is SearchGroundingUiState.Loading,
          colors = ButtonDefaults.buttonColors(containerColor = StudioCyan),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Run Google Search grounded research" }
            .testTag("action_advisor_research_search")
        ) {
          Icon(Icons.Default.Search, contentDescription = "Search", tint = Color.Black, modifier = Modifier.size(18.dp))
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        items(quickQueries, key = { it }) { preset ->
          Surface(
            color = StudioCardElevated,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .defaultMinSize(minHeight = 48.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable { queryInput = preset; onSearch(preset) }
              .border(0.5.dp, StudioBorder, RoundedCornerShape(10.dp))
              .semantics { contentDescription = "Research topic: $preset" }
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
              Text(preset, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = TextPrimary)
            }
          }
        }
      }

      when (state) {
        is SearchGroundingUiState.Idle -> Unit
        is SearchGroundingUiState.Loading -> {
          Spacer(modifier = Modifier.height(10.dp))
          Surface(color = StudioBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth().testTag("advisor_research_loading")) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
              CircularProgressIndicator(color = StudioCyan, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(10.dp))
              Text("Searching Google via gemini-4-hydrogen for \"${state.query}\"...", style = MaterialTheme.typography.labelMedium, color = StudioCyan)
            }
          }
        }
        is SearchGroundingUiState.Error -> {
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            color = Color(0x22EF4444),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, StudioMiss.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).testTag("advisor_research_error")
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text(state.message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
              Spacer(modifier = Modifier.height(6.dp))
              Button(
                onClick = { onSearch(state.query) },
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .semantics { contentDescription = "Retry search grounding query" }
                  .testTag("action_retry_advisor_research")
              ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry Search", color = Color.Black)
              }
            }
          }
        }
        is SearchGroundingUiState.Success -> {
          Spacer(modifier = Modifier.height(10.dp))
          SearchGroundedAnswerPanel(
            result = state.result,
            onCopyAnswer = { onCopyAnswer(state.result.answer) },
            onOpenUri = { uri ->
              if (GeminiBeatService.isSafeHttpUri(uri)) {
                try {
                  uriHandler.openUri(uri)
                } catch (_: Exception) {
                  Toast.makeText(researchContext, "No browser app available to open source link.", Toast.LENGTH_SHORT).show()
                }
              } else {
                Toast.makeText(researchContext, "Blocked unsafe or invalid source URL.", Toast.LENGTH_SHORT).show()
              }
            },
            onClear = onClear
          )
        }
      }
    }
  }
}

@Composable
private fun SearchGroundedAnswerPanel(
  result: SearchGroundedAnswer,
  onCopyAnswer: () -> Unit,
  onOpenUri: (String) -> Unit,
  onClear: () -> Unit
) {
  Surface(
    color = StudioBg,
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(0.5.dp, StudioCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
      .testTag("advisor_research_result")
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("GROUNDED SUMMARY", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StudioCyan)
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onCopyAnswer,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("action_copy_advisor_insight")
          ) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Copy grounded summary", tint = StudioCyan, modifier = Modifier.size(16.dp))
          }
          IconButton(
            onClick = onClear,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).semantics { contentDescription = "Clear research result" }
          ) {
            Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(16.dp))
          }
        }
      }

      Text(result.answer, style = MaterialTheme.typography.bodySmall, color = TextPrimary)

      if (result.webSearchQueries.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text("Google Search Queries: ${result.webSearchQueries.joinToString(" · ")}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextMuted)
      }

      if (result.sources.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text("GROUNDED SOURCES:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AmberGold)
        Spacer(modifier = Modifier.height(4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          result.sources.take(4).forEach { src ->
            Surface(
              color = StudioCardElevated,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onOpenUri(src.uri) }
                .border(0.5.dp, StudioBorder, RoundedCornerShape(8.dp))
                .semantics { contentDescription = "Open source ${src.title}" }
            ) {
              Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(src.title, style = MaterialTheme.typography.labelSmall, color = StudioCyan, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(14.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun ArtistNameHygieneCard(
  report: ComplianceAuditReport,
  onStripArtistNames: () -> Unit
) {
  Surface(
    color = StudioCard,
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, if (report.noArtistNames) StudioWinner.copy(alpha = 0.35f) else StudioMiss.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
      .testTag("advisor_artist_hygiene_card")
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("ARTIST NAME HYGIENE", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AmberGold, modifier = Modifier.weight(1f).padding(end = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Surface(color = if (report.noArtistNames) StudioWinner.copy(alpha = 0.16f) else StudioMiss.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
          Text(
            text = if (report.noArtistNames) "CLEAN" else "ARTISTS DETECTED",
            style = MonospaceMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = if (report.noArtistNames) StudioWinner else StudioMiss,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      if (report.noArtistNames) {
        Text("Zero artist or producer names in Style Prompt. Suno v6 style tags remain policy-clean.", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
      } else {
        Text("Detected reference(s): ${report.detectedArtistNames.joinToString(", ")}. Replace artist names with pure sonic descriptors.", style = MaterialTheme.typography.labelSmall, color = StudioMiss)
        Spacer(modifier = Modifier.height(10.dp))
        Button(
          onClick = onStripArtistNames,
          colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth().defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).semantics { contentDescription = "Strip artist names from Style Prompt" }.testTag("action_strip_artist_names")
        ) {
          Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Strip Artist Names", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.Black)
        }
      }
    }
  }
}

@Composable
fun OfficialLawsCard() {
  Surface(color = StudioCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(12.dp))) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text("OFFICIAL SUNO V6 LAWS", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AmberGold)
      Spacer(modifier = Modifier.height(8.dp))
      LawItem("1", "THE PRESERVE LAW", "Route MUST be Extend. Style box must carry the exact lock line: '$LOCK_LINE'. Audio Influence 75-85 (80-85 when vocals matter most). Variety MUST default to 0.")
      LawItem("2", "THE NEGATIVE SEPARATION LAW", "Never put 'no drums', 'no vocals', or negative commands in the Style box. Put all negative directives exclusively inside the Exclude Styles box.")
      LawItem("3", "THE LYRICS MAP CLOSURE LAW", "Every structure map in the Lyrics Box must end with [End] to prevent indefinite loop drift and hallucinated fadeouts.")
      LawItem("4", "ONE VARIABLE PER TAKE", "When optimizing generation takes, change only one parameter (e.g., Weirdness or 808 sub prompt) at a time to isolate cause and effect.")
    }
  }
}

@Composable
fun CreditsLimitsCard() {
  Surface(color = StudioCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(12.dp))) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text("CREDITS, LIMITS & SLIDER SEMANTICS", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = StudioCyan)
      Spacer(modifier = Modifier.height(10.dp))
      TroubleItem("Generation Cost", "Standard generation costs 10 credits (generates 2 songs). Max Mode costs double (20 credits) for long tracks or close covers.")
      TroubleItem("Upload Limits", "Free tier: up to 60 seconds. Pro/Premier tier: up to 8 minutes. Single v6 generation runs up to 8 minutes; Extend continues past it.")
      TroubleItem("Variety Slider", "Controls prompt rewriting. At Variety 0, Suno keeps your style text verbatim. Above 0, Suno dynamically rewrites the style prompt.")
      TroubleItem("Weirdness Slider", "Controls conventionality. 50% is normal expected result. The tested 20-30 band is safe-side for sample fidelity and tight bounce.")
    }
  }
}

@Composable
fun TroubleshootingCard() {
  Surface(color = StudioCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(12.dp))) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text("TROUBLESHOOTING CHEAT SHEET", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AmberGold)
      Spacer(modifier = Modifier.height(10.dp))
      TroubleItem("Suno drifts away from original sample melody", "Lower Variety to 0, raise Audio Influence to 80-85, ensure Lock Line is the very first sentence in Style.")
      TroubleItem("Muddy, boomy low end drowning the mix", "Use 'soft-clipped 808', 'ducking under kick transient', or choose 'Low-end only' Track 3 utility prompt.")
      TroubleItem("Vocal hallucinations over instrumental section", "Paste the 'Vocal-hallucination defense' Exclude bank and add '[Instrumental]' bracket to top of Lyrics map.")
      TroubleItem("Drop feels weak and lacks impact", "Add stop-time bar: '(Final bar: canvas cuts for one beat — stop-time silence — then the drop)'.")
    }
  }
}

@Composable
private fun LawItem(number: String, title: String, description: String) {
  Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
    Surface(color = AmberContainer, shape = RoundedCornerShape(4.dp), modifier = Modifier.size(20.dp)) {
      Box(contentAlignment = Alignment.Center) {
        Text(number, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AmberGold)
      }
    }
    Spacer(modifier = Modifier.width(8.dp))
    Column {
      Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AmberGold)
      Text(description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
  }
}

@Composable
private fun TroubleItem(issue: String, fix: String) {
  Column(modifier = Modifier.padding(vertical = 4.dp)) {
    Text("• $issue", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = StudioCyan)
    Text("  Fix: $fix", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
  }
}
