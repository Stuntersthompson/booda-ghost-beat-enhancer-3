package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.model.*
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TemplatePickerScreen(viewModel: MainViewModel) {
  val context = LocalContext.current
  val roomTemplates by viewModel.promptTemplates.collectAsStateWithLifecycle()
  val query by viewModel.templatePickerQuery.collectAsStateWithLifecycle()
  val selectedGenre by viewModel.templatePickerGenre.collectAsStateWithLifecycle()
  val selectedLane by viewModel.templatePickerLane.collectAsStateWithLifecycle()
  val selectedMode by viewModel.templatePickerMode.collectAsStateWithLifecycle()
  val applyTarget by viewModel.templatePickerTarget.collectAsStateWithLifecycle()
  val undoSnapshot by viewModel.templatePickerUndoSnapshot.collectAsStateWithLifecycle()
  val lastAppliedId by viewModel.lastAppliedGenreTemplateId.collectAsStateWithLifecycle()

  val catalog = remember(roomTemplates) {
    GenreTemplateCatalog.buildUnifiedCatalog(roomTemplates)
  }
  val genres = remember(catalog) { GenreTemplateCatalog.distinctGenres(catalog) }
  val lanes = remember(catalog) { GenreTemplateCatalog.distinctLanes(catalog) }
  val filteredTemplates = remember(catalog, query, selectedGenre, selectedLane, selectedMode) {
    GenreTemplateCatalog.filterTemplates(
      items = catalog,
      query = query,
      genre = selectedGenre,
      lane = selectedLane,
      modeFilter = selectedMode
    )
  }

  var previewedTemplateId by rememberSaveable { mutableStateOf("") }
  var previewModeOverrideName by rememberSaveable { mutableStateOf<String?>(null) }

  val selectedTemplate = remember(filteredTemplates, catalog, previewedTemplateId) {
    filteredTemplates.firstOrNull { it.id == previewedTemplateId }
      ?: filteredTemplates.firstOrNull()
      ?: catalog.firstOrNull()
  }

  val resolvedPreviewMode = remember(selectedTemplate, selectedMode, previewModeOverrideName) {
    when (previewModeOverrideName) {
      JobType.PRESERVE.value -> JobType.PRESERVE
      JobType.ORIGINAL.value -> JobType.ORIGINAL
      else -> when (selectedMode.lowercase()) {
        "preserve" -> JobType.PRESERVE
        "original" -> JobType.ORIGINAL
        else -> selectedTemplate?.recommendedMode ?: JobType.PRESERVE
      }
    }
  }

  val headerAndFilters: @Composable () -> Unit = {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "GENRE & STYLE TEMPLATES",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
            color = NeonCyan
          )
          Text(
            text = "Preview & load Suno v6 genre packs into Build and Simple.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
        }
        Surface(
          color = NeonCyanContainer,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
        ) {
          Text(
            text = "${filteredTemplates.size} / ${catalog.size}",
            style = MonospaceMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = OnNeonCyanContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }

      OutlinedTextField(
        value = query,
        onValueChange = { viewModel.setTemplatePickerQuery(it) },
        placeholder = { Text("Search genre, lane, BPM, drum pocket...", color = TextMuted) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NeonCyan) },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(
              onClick = { viewModel.setTemplatePickerQuery("") },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
              Icon(Icons.Default.Clear, contentDescription = "Clear template search", tint = TextSecondary)
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = NeonCyan,
          unfocusedBorderColor = StudioBorder,
          focusedContainerColor = StudioCard,
          unfocusedContainerColor = StudioCard,
          focusedTextColor = TextPrimary,
          unfocusedTextColor = TextPrimary
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("template_picker_search")
      )

      // Route Mode Filter + Apply Target Selector
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        listOf("All" to "All Modes", "Preserve" to "Preserve", "Original" to "Original").forEach { (key, label) ->
          val isSelected = selectedMode.equals(key, ignoreCase = true)
          FilterChip(
            selected = isSelected,
            onClick = {
              previewModeOverrideName = null
              viewModel.setTemplatePickerMode(key)
            },
            label = {
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = if (key == "Original") NeonMagentaContainer else NeonCyanContainer,
              selectedLabelColor = if (key == "Original") OnNeonMagentaContainer else OnNeonCyanContainer,
              containerColor = StudioCard,
              labelColor = TextSecondary
            ),
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("template_mode_${key.lowercase()}")
          )
        }
      }

      // Genre Filter Chips
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "GENRE",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = TextMuted
        )
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          items(genres, key = { it }) { genre ->
            val isSelected = selectedGenre == genre
            FilterChip(
              selected = isSelected,
              onClick = { viewModel.setTemplatePickerGenre(genre) },
              label = { Text(genre, style = MaterialTheme.typography.labelSmall) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = NeonCyanContainer,
                selectedLabelColor = NeonCyan,
                containerColor = StudioCard,
                labelColor = TextSecondary
              ),
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("template_genre_$genre")
            )
          }
        }
      }

      // Lane Filter Chips
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "STUDIO LANE",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = TextMuted
        )
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          items(lanes, key = { it }) { lane ->
            val isSelected = selectedLane == lane
            FilterChip(
              selected = isSelected,
              onClick = { viewModel.setTemplatePickerLane(lane) },
              label = { Text(lane, style = MaterialTheme.typography.labelSmall) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = NeonMagentaContainer,
                selectedLabelColor = NeonMagenta,
                containerColor = StudioCard,
                labelColor = TextSecondary
              ),
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("template_lane_$lane")
            )
          }
        }
      }

      // Load Target Selector (Both Build & Simple / Build Only / Simple Only)
      Surface(
        color = StudioCard,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "LOAD DESTINATION TARGET",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = NeonPurple
          )
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            TemplateApplyTarget.entries.forEach { target ->
              val isSelected = applyTarget == target
              OutlinedButton(
                onClick = { viewModel.setTemplatePickerTarget(target) },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(
                  width = if (isSelected) 1.5.dp else 1.dp,
                  color = if (isSelected) NeonCyan else StudioBorder
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                  containerColor = if (isSelected) NeonCyanContainer else StudioCardElevated
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .testTag("template_target_${target.name.lowercase()}")
              ) {
                Text(
                  text = target.label,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (isSelected) NeonCyan else TextSecondary,
                  maxLines = 1,
                  softWrap = false
                )
              }
            }
          }
        }
      }
    }
  }

  val livePreviewCard: @Composable () -> Unit = {
    val item = selectedTemplate
    if (item != null) {
      val stylePreview = remember(item, resolvedPreviewMode) { item.resolveStyle(resolvedPreviewMode) }
      val lyricsPreview = remember(item, resolvedPreviewMode) { item.resolveLyrics(resolvedPreviewMode) }
      val sliders = remember(item, resolvedPreviewMode) { item.resolveSliders(resolvedPreviewMode) }
      val isPreserveMode = resolvedPreviewMode == JobType.PRESERVE

      Surface(
        color = StudioCardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.65f)),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("template_live_preview_card")
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "LIVE PREVIEW · ${item.genre.uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = NeonMagenta
              )
              Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "${item.lane}${if (item.bpmHint.isNotBlank()) " · ${item.bpmHint}" else ""} · ${item.sourceLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
              )
            }
          }

          // Mode Switch inside Live Preview
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            listOf(JobType.PRESERVE to "Preserve (Extend)", JobType.ORIGINAL to "Original (Create)").forEach { (mode, label) ->
              val active = resolvedPreviewMode == mode
              OutlinedButton(
                onClick = { previewModeOverrideName = mode.value },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (active) NeonMagenta else StudioBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                  containerColor = if (active) NeonMagentaContainer else StudioCard
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                  .weight(1f)
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("preview_mode_${mode.value}")
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (active) OnNeonMagentaContainer else TextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }

          PreviewBoxSection(
            label = "STYLE PROMPT (${stylePreview.length}/$STYLE_LIMIT)",
            body = stylePreview,
            accent = NeonCyan
          )
          PreviewBoxSection(
            label = "EXCLUDE STYLES (${item.excludeText.length}/$EXCLUDE_LIMIT)",
            body = item.excludeText.ifBlank { "None" },
            accent = NeonMagenta
          )
          PreviewBoxSection(
            label = "LYRICS / STRUCTURE MAP (${lyricsPreview.length}/$LYRICS_LIMIT)",
            body = lyricsPreview.lines().take(5).joinToString("\n") +
              if (lyricsPreview.lines().size > 5) "\n… (+${lyricsPreview.lines().size - 5} lines)" else "",
            accent = NeonPurple
          )

          Text(
            text = "Sliders (${if (isPreserveMode) "Extend" else "Create"}): Variety ${sliders.variety} · Weirdness ${sliders.weirdness} · Style ${sliders.styleInfluence} · Audio ${sliders.audioInfluence}",
            style = MonospaceMetric.copy(fontSize = 11.sp),
            color = TextSecondary
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Button(
              onClick = {
                viewModel.applyGenreTemplate(
                  item = item,
                  modeOverride = resolvedPreviewMode,
                  target = applyTarget,
                  navigateAfterApply = true,
                  context = context
                )
              },
              colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("action_apply_selected_template")
            ) {
              Icon(Icons.Default.Bolt, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Load into ${applyTarget.label}",
                color = Color.Black,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(StudioBg)
  ) {
    if (undoSnapshot != null) {
      val snap = undoSnapshot!!
      Surface(
        color = StudioCardElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.7f)),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 8.dp)
          .testTag("template_picker_undo_banner")
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Applied '${snap.templateTitle}'",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = NeonCyan,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Target: ${snap.target.label}",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary
            )
          }
          TextButton(
            onClick = { viewModel.undoGenreTemplateApply(context) },
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("action_undo_template_apply")
          ) {
            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Undo", color = NeonMagenta, fontWeight = FontWeight.Bold)
          }
          IconButton(
            onClick = { viewModel.dismissGenreTemplateUndo() },
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          ) {
            Icon(Icons.Default.Close, contentDescription = "Dismiss undo banner", tint = TextMuted, modifier = Modifier.size(16.dp))
          }
        }
      }
    }

    BoxWithConstraints(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .background(StudioBg)
    ) {
    val isWide = maxWidth >= 760.dp

    if (isWide) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        LazyColumn(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .testTag("template_picker_list"),
          contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          item { headerAndFilters() }
          if (filteredTemplates.isEmpty()) {
            item {
              EmptyTemplateState(onReset = { viewModel.clearTemplatePickerFilters() })
            }
          } else {
            items(filteredTemplates, key = { it.id }) { item ->
              GenreTemplateRowCard(
                item = item,
                isPreviewed = selectedTemplate?.id == item.id,
                isApplied = lastAppliedId == item.id,
                targetLabel = applyTarget.label,
                onSelectPreview = {
                  previewedTemplateId = item.id
                  previewModeOverrideName = null
                },
                onQuickApply = {
                  previewedTemplateId = item.id
                  val modeToApply = previewModeOverrideName?.let { JobType.fromString(it) } ?: item.recommendedMode
                  viewModel.applyGenreTemplate(
                    item = item,
                    modeOverride = modeToApply,
                    target = applyTarget,
                    navigateAfterApply = false,
                    context = context
                  )
                }
              )
            }
          }
        }

        LazyColumn(
          modifier = Modifier
            .weight(0.95f)
            .fillMaxHeight(),
          contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          item { livePreviewCard() }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 14.dp)
          .testTag("template_picker_list"),
        contentPadding = PaddingValues(top = 10.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        item { headerAndFilters() }
        item { livePreviewCard() }
        if (filteredTemplates.isEmpty()) {
          item {
            EmptyTemplateState(onReset = { viewModel.clearTemplatePickerFilters() })
          }
        } else {
          items(filteredTemplates, key = { it.id }) { item ->
            GenreTemplateRowCard(
              item = item,
              isPreviewed = selectedTemplate?.id == item.id,
              isApplied = lastAppliedId == item.id,
              targetLabel = applyTarget.label,
              onSelectPreview = {
                previewedTemplateId = item.id
                previewModeOverrideName = null
              },
              onQuickApply = {
                previewedTemplateId = item.id
                val modeToApply = when (selectedMode.lowercase()) {
                  "preserve" -> JobType.PRESERVE
                  "original" -> JobType.ORIGINAL
                  else -> item.recommendedMode
                }
                viewModel.applyGenreTemplate(
                  item = item,
                  modeOverride = modeToApply,
                  target = applyTarget,
                  navigateAfterApply = false,
                  context = context
                )
              }
            )
          }
        }
      }
    }
    }
  }
}

@Composable
private fun GenreTemplateRowCard(
  item: GenreTemplateItem,
  isPreviewed: Boolean,
  isApplied: Boolean,
  targetLabel: String,
  onSelectPreview: () -> Unit,
  onQuickApply: () -> Unit
) {
  Surface(
    color = if (isPreviewed) StudioCardElevated else StudioCard,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(
      width = if (isPreviewed) 1.5.dp else 1.dp,
      color = when {
        isApplied -> StudioWinner
        isPreviewed -> NeonCyan
        else -> StudioBorder
      }
    ),
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 48.dp)
      .clip(RoundedCornerShape(10.dp))
      .clickable { onSelectPreview() }
      .semantics { contentDescription = "Preview ${item.title} template (${item.genre}, ${item.lane})" }
      .testTag("template_picker_card_${item.id}")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = item.genre,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = NeonMagenta
          )
          Text(
            text = "• ${item.lane}",
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "${if (item.recommendedMode == JobType.PRESERVE) "Preserve" else "Original"}${if (item.bpmHint.isNotBlank()) " · ${item.bpmHint}" else ""}",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      Button(
        onClick = onQuickApply,
        colors = ButtonDefaults.buttonColors(
          containerColor = if (isApplied) StudioWinner else NeonCyan
        ),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier
          .defaultMinSize(minWidth = 76.dp, minHeight = 48.dp)
          .semantics { contentDescription = "Apply ${item.title} to $targetLabel" }
          .testTag("template_apply_button_${item.id}")
      ) {
        Text(
          text = if (isApplied) "Loaded ✓" else "Apply",
          color = Color.Black,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black)
        )
      }
    }
  }
}

@Composable
private fun PreviewBoxSection(
  label: String,
  body: String,
  accent: Color
) {
  Surface(
    color = StudioSurface,
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(0.75.dp, accent.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = accent
      )
      Text(
        text = body,
        style = MaterialTheme.typography.bodySmall,
        color = TextPrimary
      )
    }
  }
}

@Composable
private fun EmptyTemplateState(onReset: () -> Unit) {
  Surface(
    color = StudioCard,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.dp, StudioBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text(
        text = "No matching genre templates",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = TextPrimary
      )
      Text(
        text = "Try clearing search or resetting Genre, Lane, and Mode filters.",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
      )
      OutlinedButton(
        onClick = onReset,
        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      ) {
        Text("Reset Filters", color = NeonCyan)
      }
    }
  }
}
