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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BlueprintDestination
import com.example.data.model.BlueprintPack
import com.example.data.model.JobType
import com.example.data.model.LOCK_LINE
import com.example.data.model.PromptTemplateEntity
import com.example.data.model.STYLE_LIMIT
import com.example.data.model.SunoComplianceAuditor
import com.example.data.model.SunoEngineeringBlueprint
import com.example.data.model.SunoEngineeringBlueprintCatalog
import com.example.data.model.UnifiedStyleBankItem
import com.example.data.repository.PromptTemplateRepository
import com.example.ui.components.BlueprintCard
import com.example.ui.components.BlueprintCustomizerSheet
import com.example.ui.components.BrandLogoImage
import com.example.ui.components.PromptTemplateCard
import com.example.ui.components.SaveTemplateDialog
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
  viewModel: MainViewModel,
  onOpenFullBackup: () -> Unit = {}
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  var librarySubMode by rememberSaveable { mutableStateOf("TEMPLATES") } // TEMPLATES | BLUEPRINTS | STYLE_BANK
  var showSaveTemplateDialog by rememberSaveable { mutableStateOf(false) }
  var showBlankPresetDialog by rememberSaveable { mutableStateOf(false) }
  var templateToEdit by remember { mutableStateOf<PromptTemplateEntity?>(null) }

  // Templates Sort & Mode filters
  var templateSortMode by rememberSaveable { mutableStateOf("Pinned") } // Pinned | Most Used | A-Z
  var templateModeFilter by rememberSaveable { mutableStateOf("All") } // All | Preserve | Original

  // Blueprints Catalog state
  var blueprintPackFilter by rememberSaveable { mutableStateOf(BlueprintPack.ALL.name) }
  var blueprintModeFilter by rememberSaveable { mutableStateOf("All") }
  var blueprintSearchQuery by rememberSaveable { mutableStateOf("") }
  var activeBlueprintForSheet by remember { mutableStateOf<SunoEngineeringBlueprint?>(null) }

  // Room Templates state
  val allTemplates by viewModel.promptTemplates.collectAsStateWithLifecycle()
  val dynamicCategories by viewModel.templateCategories.collectAsStateWithLifecycle()
  val templateQuery by viewModel.templateSearchQuery.collectAsStateWithLifecycle()
  val templateCategory by viewModel.templateCategoryFilter.collectAsStateWithLifecycle()

  // Verified + Expanded 41-Lane Style Bank state
  val query by viewModel.libraryQuery.collectAsStateWithLifecycle()
  val filterTrack by viewModel.libraryFilterTrack.collectAsStateWithLifecycle()
  val filterLane by viewModel.libraryFilterLane.collectAsStateWithLifecycle()
  val activeLane by viewModel.activeLane.collectAsStateWithLifecycle()
  val currentJobType by viewModel.jobType.collectAsStateWithLifecycle()
  val favoriteStyleIds by viewModel.favoriteStyleIds.collectAsStateWithLifecycle()
  val audioAnalysis by viewModel.audioAnalysis.collectAsStateWithLifecycle()
  var styleFavoritesOnly by rememberSaveable { mutableStateOf(false) }

  val allStyles = viewModel.bankRepo.stylePrompts
  val allUnifiedStyles = remember(viewModel.bankRepo.isLoaded, allStyles.size) {
    viewModel.bankRepo.getAllUnifiedStylePrompts()
  }
  val expandedStyleCount = remember(allUnifiedStyles) {
    allUnifiedStyles.count { it.isExpandedAddition }
  }
  val allBankLanes = viewModel.bankRepo.allLanes
  val allBlueprints = SunoEngineeringBlueprintCatalog.ALL_BLUEPRINTS

  val categoryOptions = remember(dynamicCategories) {
    (listOf("All", "Pinned") + dynamicCategories + PromptTemplateRepository.DEFAULT_CATEGORIES).distinct()
  }

  val filteredTemplates = remember(allTemplates, templateCategory, templateQuery, templateSortMode, templateModeFilter) {
    val base = if (templateCategory.equals("Pinned", ignoreCase = true)) {
      PromptTemplateRepository.filterTemplates(allTemplates.filter { it.isPinned }, "All", templateQuery)
    } else {
      PromptTemplateRepository.filterTemplates(allTemplates, templateCategory, templateQuery)
    }
    val modeFiltered = when (templateModeFilter) {
      "Preserve" -> base.filter { JobType.fromString(it.jobType) == JobType.PRESERVE }
      "Original" -> base.filter { JobType.fromString(it.jobType) == JobType.ORIGINAL }
      else -> base
    }
    when (templateSortMode) {
      "Most Used" -> modeFiltered.sortedWith(compareByDescending<PromptTemplateEntity> { it.useCount }.thenBy { it.title.lowercase() })
      "A-Z" -> modeFiltered.sortedBy { it.title.lowercase() }
      else -> modeFiltered.sortedWith(compareByDescending<PromptTemplateEntity> { it.isPinned }.thenByDescending { it.useCount }.thenByDescending { it.createdAt })
    }
  }

  val selectedPackEnum = remember(blueprintPackFilter) {
    try { BlueprintPack.valueOf(blueprintPackFilter) } catch (_: Exception) { BlueprintPack.ALL }
  }

  val filteredBlueprints = remember(allBlueprints, selectedPackEnum, blueprintModeFilter, blueprintSearchQuery) {
    val tokens = blueprintSearchQuery.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
    allBlueprints.filter { bp ->
      val matchesPack = selectedPackEnum == BlueprintPack.ALL || bp.pack == selectedPackEnum
      val matchesMode = when (blueprintModeFilter) {
        "Preserve" -> bp.recommendedJobType == JobType.PRESERVE
        "Original" -> bp.recommendedJobType == JobType.ORIGINAL
        else -> true
      }
      val matchesQuery = if (tokens.isEmpty()) true else {
        val hay = "${bp.title} ${bp.subtitle} ${bp.pack.label} ${bp.lane} ${bp.baseStyleTokens.joinToString(" ")}".lowercase()
        tokens.all { hay.contains(it) }
      }
      matchesPack && matchesMode && matchesQuery
    }
  }

  val filteredPrompts = remember(query, filterTrack, filterLane, allUnifiedStyles, favoriteStyleIds, styleFavoritesOnly) {
    viewModel.bankRepo.filterUnifiedStylePrompts(
      trackFilter = filterTrack,
      laneFilter = filterLane,
      query = query,
      favoriteIds = favoriteStyleIds,
      favoritesOnly = styleFavoritesOnly
    )
  }

  val resetBankFilters = {
    viewModel.setLibraryQuery("")
    viewModel.setLibraryFilterTrack("All")
    viewModel.setLibraryFilterLane("All")
    styleFavoritesOnly = false
  }

  val resetTemplateFilters = {
    viewModel.setTemplateSearchQuery("")
    viewModel.setTemplateCategoryFilter("All")
    templateModeFilter = "All"
    templateSortMode = "Pinned"
  }

  val modeToggleBlock: @Composable () -> Unit = {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      val templatesActive = librarySubMode == "TEMPLATES"
      val blueprintsActive = librarySubMode == "BLUEPRINTS"
      val bankActive = librarySubMode == "STYLE_BANK"

      Surface(
        color = if (templatesActive) AmberGold else StudioCardElevated,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .weight(1f)
          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          .clip(RoundedCornerShape(10.dp))
          .border(1.dp, if (templatesActive) AmberGold else StudioBorder, RoundedCornerShape(10.dp))
          .clickable { librarySubMode = "TEMPLATES" }
          .semantics {
            role = Role.Tab
            selected = templatesActive
            contentDescription = "Saved Room Prompt Templates (${allTemplates.size})"
          }
          .testTag("library_mode_templates")
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
          Text(
            text = "Templates (${allTemplates.size})",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
            color = if (templatesActive) Color.Black else TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Surface(
        color = if (blueprintsActive) StudioWinner else StudioCardElevated,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .weight(1f)
          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          .clip(RoundedCornerShape(10.dp))
          .border(1.dp, if (blueprintsActive) StudioWinner else StudioBorder, RoundedCornerShape(10.dp))
          .clickable { librarySubMode = "BLUEPRINTS" }
          .semantics {
            role = Role.Tab
            selected = blueprintsActive
            contentDescription = "Suno v6 Prompt Engineering Blueprints (${allBlueprints.size})"
          }
          .testTag("library_mode_blueprints")
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
          Text(
            text = "Blueprints (${allBlueprints.size})",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
            color = if (blueprintsActive) Color.Black else TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Surface(
        color = if (bankActive) StudioCyan else StudioCardElevated,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .weight(1f)
          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          .clip(RoundedCornerShape(10.dp))
          .border(1.dp, if (bankActive) StudioCyan else StudioBorder, RoundedCornerShape(10.dp))
          .clickable { librarySubMode = "STYLE_BANK" }
          .semantics {
            role = Role.Tab
            selected = bankActive
            contentDescription = "Verified & Expanded Suno Style Bank (${allUnifiedStyles.size})"
          }
          .testTag("library_mode_bank")
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
          Text(
            text = "Style Bank (${allUnifiedStyles.size})",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
            color = if (bankActive) Color.Black else TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  }

  val templatesHeaderAndFilters: @Composable () -> Unit = {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Column {
        Text(
          text = "SUNO PROMPT TEMPLATES",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = AmberGold
        )
        Text(
          text = "Room-backed categorized presets with sliders, lane, edit metadata, and one-tap Build apply.",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary
        )
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        OutlinedButton(
          onClick = { showSaveTemplateDialog = true },
          border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.7f)),
          shape = RoundedCornerShape(8.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Save current Build setup as a prompt template" }
            .testTag("library_save_build_template")
        ) {
          Icon(Icons.Default.Add, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Save Build", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AmberGold)
        }

        OutlinedButton(
          onClick = { showBlankPresetDialog = true },
          border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.7f)),
          shape = RoundedCornerShape(8.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Create a new blank preset template" }
            .testTag("action_create_blank_template")
        ) {
          Icon(Icons.Default.Add, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("+ Blank Preset", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StudioCyan)
        }

        OutlinedButton(
          onClick = onOpenFullBackup,
          border = BorderStroke(1.dp, StudioBorder),
          shape = RoundedCornerShape(8.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Open Full Studio Backup and Sync v2" }
            .testTag("library_action_full_backup")
        ) {
          Icon(Icons.Default.Backup, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Full Backup (v2)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
        }
      }

      OutlinedTextField(
        value = templateQuery,
        onValueChange = { viewModel.setTemplateSearchQuery(it) },
        placeholder = { Text("Search Lo-Fi Hip Hop, Dark Synthwave, 808...", color = TextMuted) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search prompt templates", tint = TextSecondary) },
        trailingIcon = {
          if (templateQuery.isNotEmpty()) {
            IconButton(
              onClick = { viewModel.setTemplateSearchQuery("") },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
              Icon(Icons.Default.Close, contentDescription = "Clear template search", tint = TextSecondary)
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = StudioCard,
          unfocusedContainerColor = StudioCard,
          focusedBorderColor = StudioCyan,
          unfocusedBorderColor = StudioBorder
        ),
        modifier = Modifier
          .fillMaxWidth()
          .semantics { contentDescription = "Search saved Room prompt templates" }
          .testTag("input_template_search")
      )

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        items(categoryOptions) { cat ->
          val isSelected = cat.equals(templateCategory, ignoreCase = true)
          Surface(
            color = if (isSelected) StudioCyan else StudioCardElevated,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .clip(RoundedCornerShape(16.dp))
              .semantics {
                role = Role.Button
                selected = isSelected
                contentDescription = "Filter templates by $cat"
              }
              .clickable { viewModel.setTemplateCategoryFilter(cat) }
              .border(0.5.dp, if (isSelected) StudioCyan else StudioBorder, RoundedCornerShape(16.dp))
              .testTag("template_category_chip_$cat")
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
              Text(
                text = cat,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isSelected) Color.Black else TextPrimary
              )
            }
          }
        }
      }

      // Sort & Route Mode row
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        items(listOf("Pinned", "Most Used", "A-Z")) { sortOpt ->
          val isSel = templateSortMode == sortOpt
          FilterChip(
            selected = isSel,
            onClick = { templateSortMode = sortOpt },
            label = { Text("Sort: $sortOpt", style = MaterialTheme.typography.labelSmall) },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
          )
        }
        items(listOf("All", "Preserve", "Original")) { modeOpt ->
          val isSel = templateModeFilter == modeOpt
          FilterChip(
            selected = isSel,
            onClick = { templateModeFilter = modeOpt },
            label = { Text("Mode: $modeOpt", style = MaterialTheme.typography.labelSmall) },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
          )
        }
      }
    }
  }

  val blueprintsHeaderAndFilters: @Composable () -> Unit = {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = "SUNO V6 PROMPT ENGINEERING BLUEPRINTS",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = StudioWinner
      )
      Text(
        text = "12 customizable Suno v6 production templates. Adjust BPM, Key, groove tokens & route before inserting.",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
      )

      OutlinedTextField(
        value = blueprintSearchQuery,
        onValueChange = { blueprintSearchQuery = it },
        placeholder = { Text("Search Preserve Flips, 808, Gospel, Structures...", color = TextMuted) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search blueprints", tint = TextSecondary) },
        trailingIcon = {
          if (blueprintSearchQuery.isNotEmpty()) {
            IconButton(
              onClick = { blueprintSearchQuery = "" },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
              Icon(Icons.Default.Close, contentDescription = "Clear blueprint search", tint = TextSecondary)
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = StudioCard,
          unfocusedContainerColor = StudioCard,
          focusedBorderColor = StudioWinner,
          unfocusedBorderColor = StudioBorder
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_blueprint_search")
      )

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        items(BlueprintPack.entries) { pack ->
          val isSel = selectedPackEnum == pack
          Surface(
            color = if (isSel) StudioWinner else StudioCardElevated,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .clip(RoundedCornerShape(16.dp))
              .clickable { blueprintPackFilter = pack.name }
              .border(0.5.dp, if (isSel) StudioWinner else StudioBorder, RoundedCornerShape(16.dp))
              .testTag("library_blueprint_pack_${pack.name}")
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
              Text(
                text = pack.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isSel) Color.Black else TextPrimary
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        listOf("All", "Preserve", "Original").forEach { m ->
          val isSel = blueprintModeFilter == m
          Surface(
            color = if (isSel) AmberGold else StudioCardElevated,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .weight(1f)
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable { blueprintModeFilter = m }
              .border(0.5.dp, if (isSel) AmberGold else StudioBorder, RoundedCornerShape(10.dp))
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
              Text(
                text = m,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isSel) Color.Black else TextPrimary
              )
            }
          }
        }
      }
    }
  }

  val emptyTemplatesBlock: @Composable () -> Unit = {
    Surface(
      color = StudioCard,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        BrandLogoImage(
          height = 72.dp,
          contentDescription = "BooDa Beat Enhancer official logo",
          framed = true,
          modifier = Modifier.testTag("library_templates_empty_logo")
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text("No matching templates", style = MaterialTheme.typography.titleMedium, color = AmberGold)
        Spacer(modifier = Modifier.height(4.dp))
        Text("Reset search/category filters or restore the starter Suno templates.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = resetTemplateFilters,
            colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          ) {
            Text("Reset Filters", color = Color.Black, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = { viewModel.restoreStarterTemplates(context) },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          ) {
            Text("Restore Starters", color = StudioCyan, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }

  val bankHeaderAndSearchBlock: @Composable () -> Unit = {
    Column {
      Text(
        text = "UPGRADED STYLE BANK (${allUnifiedStyles.size})",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = AmberGold
      )
      Text(
        text = "${allStyles.size} immutable classic prompts + $expandedStyleCount dual-mode prompts across all ${allBankLanes.size} lanes (<= 1,000c, 0 artist names).",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
      )
      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = query,
        onValueChange = { viewModel.setLibraryQuery(it) },
        placeholder = { Text("Search all 41 lanes, 808s, gospel, drill, textures...", color = TextMuted) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search prompt library", tint = TextSecondary) },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(
              onClick = { viewModel.setLibraryQuery("") },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
              Icon(Icons.Default.Close, contentDescription = "Clear search", tint = TextSecondary)
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = StudioCard,
          unfocusedContainerColor = StudioCard,
          focusedBorderColor = StudioCyan,
          unfocusedBorderColor = StudioBorder
        ),
        modifier = Modifier
          .fillMaxWidth()
          .semantics { contentDescription = "Search across ${allUnifiedStyles.size} Suno style prompts" }
          .testTag("input_library_search")
      )

      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Showing ${filteredPrompts.size} of ${allUnifiedStyles.size} prompts",
          style = MaterialTheme.typography.labelSmall,
          color = StudioCyan
        )
        if (query.isNotEmpty() || filterTrack != "All" || filterLane != "All" || styleFavoritesOnly) {
          TextButton(
            onClick = resetBankFilters,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .semantics { contentDescription = "Reset all library filters and search" }
          ) {
            Text("Reset Filters", style = MaterialTheme.typography.labelSmall, color = AmberGold)
          }
        }
      }
    }
  }

  val trackFilterBlock: @Composable () -> Unit = {
    val trackOptions = listOf(
      "All",
      "Dual-Mode (41 Lanes)",
      "Track 1 (Original)",
      "Track 2 (Preserve)",
      "Track 3 (Universal)"
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
      item {
        Surface(
          color = if (styleFavoritesOnly) AmberGold else StudioCardElevated,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .semantics {
              role = Role.Button
              selected = styleFavoritesOnly
              contentDescription = "Filter favorite style prompts"
            }
            .clickable { styleFavoritesOnly = !styleFavoritesOnly }
            .border(0.5.dp, if (styleFavoritesOnly) AmberGold else StudioBorder, RoundedCornerShape(16.dp))
            .testTag("bank_filter_favorites")
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
          ) {
            Icon(
              imageVector = if (styleFavoritesOnly) Icons.Default.Star else Icons.Default.StarBorder,
              contentDescription = null,
              tint = if (styleFavoritesOnly) Color.Black else AmberGold,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Favorites (${favoriteStyleIds.size})",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = if (styleFavoritesOnly) Color.Black else TextPrimary
            )
          }
        }
      }
      items(trackOptions) { t ->
        val isSelected = t == filterTrack
        Surface(
          color = if (isSelected) AmberGold else StudioCardElevated,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .semantics {
              role = Role.Button
              selected = isSelected
              contentDescription = "Filter by $t"
            }
            .clickable { viewModel.setLibraryFilterTrack(t) }
            .border(0.5.dp, if (isSelected) AmberGold else StudioBorder, RoundedCornerShape(16.dp))
            .testTag("bank_track_chip_$t")
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(t, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (isSelected) Color.Black else TextPrimary)
          }
        }
      }
    }
  }

  val laneFilterBlock: @Composable () -> Unit = {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
      item {
        val isSelected = filterLane == "All"
        Surface(
          color = if (isSelected) StudioCyan else StudioCardElevated,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .semantics {
              role = Role.Button
              selected = isSelected
              contentDescription = "Filter by All Lanes"
            }
            .clickable { viewModel.setLibraryFilterLane("All") }
            .border(0.5.dp, StudioBorder, RoundedCornerShape(16.dp))
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text("All ${allBankLanes.size} Lanes", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (isSelected) Color.Black else TextPrimary)
          }
        }
      }
      items(allBankLanes) { lane ->
        val isSelected = lane == filterLane
        Surface(
          color = if (isSelected) StudioCyan else StudioCardElevated,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .semantics {
              role = Role.Button
              selected = isSelected
              contentDescription = "Filter library by $lane lane"
            }
            .clickable { viewModel.setLibraryFilterLane(lane) }
            .border(0.5.dp, StudioBorder, RoundedCornerShape(16.dp))
            .testTag("bank_lane_chip_$lane")
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(lane, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (isSelected) Color.Black else TextPrimary)
          }
        }
      }
    }
  }

  val emptyLibraryBlock: @Composable () -> Unit = {
    Surface(
      color = StudioCard,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
    ) {
      Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BrandLogoImage(
          height = 72.dp,
          contentDescription = "BooDa Beat Enhancer official logo",
          framed = true,
          modifier = Modifier.testTag("library_bank_empty_logo")
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text("No matching style prompts", style = MaterialTheme.typography.titleMedium, color = AmberGold)
        Spacer(modifier = Modifier.height(4.dp))
        Text("Clear the search query or switch Track/Lane/Favorites filters to inspect all ${allUnifiedStyles.size} prompts.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(modifier = Modifier.height(12.dp))
        Button(
          onClick = resetBankFilters,
          colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        ) {
          Text("Reset Filters", color = Color.Black, fontWeight = FontWeight.Bold)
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
          .padding(horizontal = 16.dp)
          .testTag("library_wide_layout"),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        LazyColumn(
          modifier = Modifier.weight(0.9f).fillMaxHeight(),
          contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          item { modeToggleBlock() }
          when (librarySubMode) {
            "TEMPLATES" -> item { templatesHeaderAndFilters() }
            "BLUEPRINTS" -> item { blueprintsHeaderAndFilters() }
            else -> {
              item { bankHeaderAndSearchBlock() }
              item { trackFilterBlock() }
              item { laneFilterBlock() }
            }
          }
        }

        LazyColumn(
          modifier = Modifier.weight(1.1f).fillMaxHeight(),
          contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          when (librarySubMode) {
            "TEMPLATES" -> {
              item {
                Text(
                  text = "Showing ${filteredTemplates.size} of ${allTemplates.size} saved templates",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextMuted
                )
              }
              if (filteredTemplates.isEmpty()) {
                item { emptyTemplatesBlock() }
              } else {
                items(filteredTemplates, key = { it.id }) { template ->
                  PromptTemplateCard(
                    template = template,
                    onApply = { viewModel.applyPromptTemplate(template, context = context, switchToBuild = true) },
                    onTogglePin = { viewModel.toggleTemplatePinned(template) },
                    onDelete = { viewModel.deletePromptTemplate(template) },
                    onDuplicate = { viewModel.duplicatePromptTemplate(template, context) },
                    onEdit = { templateToEdit = template }
                  )
                }
              }
            }
            "BLUEPRINTS" -> {
              item {
                Text(
                  text = "Showing ${filteredBlueprints.size} of ${allBlueprints.size} engineering blueprints",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextMuted
                )
              }
              items(filteredBlueprints, key = { it.id }) { bp ->
                BlueprintCard(
                  blueprint = bp,
                  onCustomizeClick = { activeBlueprintForSheet = bp }
                )
              }
            }
            else -> {
              item {
                Text(
                  text = "Showing ${filteredPrompts.size} prompts",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextMuted
                )
              }
              if (filteredPrompts.isEmpty()) {
                item { emptyLibraryBlock() }
              } else {
                items(filteredPrompts, key = { it.id }) { item ->
                  UnifiedStyleBankCard(
                    item = item,
                    activeBuildJobType = currentJobType,
                    isFavorite = favoriteStyleIds.contains(item.id),
                    onToggleFavorite = { viewModel.toggleFavoriteStyle(item.id, context = context) },
                    onCopy = { resolved -> viewModel.copyToClipboard(context, "Style Prompt · ${item.subgenre}", resolved) },
                    onApply = { targetMode -> viewModel.applyUnifiedStylePrompt(item, targetMode = targetMode, context = context) }
                  )
                }
              }
            }
          }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 14.dp)
          .testTag("library_list"),
        contentPadding = PaddingValues(top = 10.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        item { modeToggleBlock() }
        when (librarySubMode) {
          "TEMPLATES" -> {
            item { templatesHeaderAndFilters() }
            item {
              Text(
                text = "Showing ${filteredTemplates.size} of ${allTemplates.size} saved templates",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
              )
            }
            if (filteredTemplates.isEmpty()) {
              item { emptyTemplatesBlock() }
            } else {
              items(filteredTemplates, key = { it.id }) { template ->
                PromptTemplateCard(
                  template = template,
                  onApply = { viewModel.applyPromptTemplate(template, context = context, switchToBuild = true) },
                  onTogglePin = { viewModel.toggleTemplatePinned(template) },
                  onDelete = { viewModel.deletePromptTemplate(template) },
                  onDuplicate = { viewModel.duplicatePromptTemplate(template, context) },
                  onEdit = { templateToEdit = template }
                )
              }
            }
          }
          "BLUEPRINTS" -> {
            item { blueprintsHeaderAndFilters() }
            item {
              Text(
                text = "Showing ${filteredBlueprints.size} of ${allBlueprints.size} engineering blueprints",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
              )
            }
            items(filteredBlueprints, key = { it.id }) { bp ->
              BlueprintCard(
                blueprint = bp,
                onCustomizeClick = { activeBlueprintForSheet = bp }
              )
            }
          }
          else -> {
            item { bankHeaderAndSearchBlock() }
            item { trackFilterBlock() }
            item { laneFilterBlock() }
            item {
              Text(
                text = "Showing ${filteredPrompts.size} prompts",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
              )
            }
            if (filteredPrompts.isEmpty()) {
              item { emptyLibraryBlock() }
            } else {
              items(filteredPrompts, key = { it.id }) { item ->
                UnifiedStyleBankCard(
                  item = item,
                  activeBuildJobType = currentJobType,
                  isFavorite = favoriteStyleIds.contains(item.id),
                  onToggleFavorite = { viewModel.toggleFavoriteStyle(item.id, context = context) },
                  onCopy = { resolved -> viewModel.copyToClipboard(context, "Style Prompt · ${item.subgenre}", resolved) },
                  onApply = { targetMode -> viewModel.applyUnifiedStylePrompt(item, targetMode = targetMode, context = context) }
                )
              }
            }
          }
        }
      }
    }
  }

  activeBlueprintForSheet?.let { blueprint ->
    val measuredBpm = audioAnalysis?.takeIf { it.isAudioMeasured }?.bpm?.toInt()
    val measuredKey = audioAnalysis?.takeIf { it.isAudioMeasured && it.keyClear }?.keyName
    BlueprintCustomizerSheet(
      blueprint = blueprint,
      measuredBpm = measuredBpm,
      measuredKey = measuredKey,
      initialDestination = BlueprintDestination.BUILD,
      onDismiss = { activeBlueprintForSheet = null },
      onInsertBlueprint = { draft ->
        viewModel.applyCustomizedBlueprint(blueprint, draft, context = context)
        activeBlueprintForSheet = null
      },
      onSaveAsPreset = { draft, customTitle ->
        viewModel.saveCustomizedBlueprintAsTemplate(blueprint, draft, customTitle, context = context)
      }
    )
  }

  if (showSaveTemplateDialog) {
    val defaultBpm = audioAnalysis?.takeIf { it.isAudioMeasured }?.bpm?.let { "${it.toInt()} BPM" } ?: ""
    SaveTemplateDialog(
      defaultTitle = "$activeLane Preset",
      defaultCategory = if (templateCategory != "All" && templateCategory != "Pinned") templateCategory else "Custom",
      defaultBpmHint = defaultBpm,
      onDismiss = { showSaveTemplateDialog = false },
      onSave = { title, category, bpmHint ->
        viewModel.saveCurrentAsTemplate(title = title, category = category, bpmHint = bpmHint, context = context)
        showSaveTemplateDialog = false
      }
    )
  }

  if (showBlankPresetDialog) {
    val defaultBpm = audioAnalysis?.takeIf { it.isAudioMeasured }?.bpm?.let { "${it.toInt()} BPM" } ?: ""
    SaveTemplateDialog(
      defaultTitle = "New $activeLane Blank Preset",
      defaultCategory = if (templateCategory != "All" && templateCategory != "Pinned") templateCategory else "Custom",
      defaultBpmHint = defaultBpm,
      onDismiss = { showBlankPresetDialog = false },
      onSave = { title, category, bpmHint ->
        val cleanTitle = title.trim().ifBlank { "$activeLane Preset" }
        val cleanCat = category.trim().ifBlank { "Custom" }
        val starterStyle = "$LOCK_LINE. Add $activeLane drums underneath only, punchy 808, crisp snare, sample stays lead."
        val safeStyle = SunoComplianceAuditor.stripArtistNames(starterStyle).take(STYLE_LIMIT)
        val defaultLyrics = viewModel.bankRepo.buildV6LyricsMap(activeLane, JobType.PRESERVE)
        coroutineScope.launch(Dispatchers.IO) {
          viewModel.promptTemplateRepo.saveTemplate(
            title = cleanTitle,
            category = cleanCat,
            lane = activeLane,
            jobType = JobType.PRESERVE,
            bpmHint = bpmHint.trim(),
            stylePrompt = safeStyle,
            lyricsMap = defaultLyrics,
            excludeText = viewModel.bankRepo.excludeBanks.firstOrNull()?.text.orEmpty(),
            variety = 0,
            weirdness = 25,
            styleInfluence = 70,
            audioInfluence = 80,
            isPinned = true
          )
        }
        showBlankPresetDialog = false
      }
    )
  }

  templateToEdit?.let { target ->
    EditTemplateMetadataDialog(
      template = target,
      onDismiss = { templateToEdit = null },
      onSave = { title, category, bpmHint, lane ->
        viewModel.updateTemplateMetadata(
          id = target.id,
          title = title,
          category = category,
          bpmHint = bpmHint,
          lane = lane,
          context = context
        )
        templateToEdit = null
      }
    )
  }
}

@Composable
private fun EditTemplateMetadataDialog(
  template: PromptTemplateEntity,
  onDismiss: () -> Unit,
  onSave: (title: String, category: String, bpmHint: String, lane: String) -> Unit
) {
  var title by rememberSaveable(template.id) { mutableStateOf(template.title) }
  var category by rememberSaveable(template.id) { mutableStateOf(template.category) }
  var bpmHint by rememberSaveable(template.id) { mutableStateOf(template.bpmHint) }
  var lane by rememberSaveable(template.id) { mutableStateOf(template.lane) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = StudioCardElevated,
    title = {
      Text(
        text = "Edit Preset Metadata",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = AmberGold
      )
    },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag("edit_template_dialog")
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it.take(60) },
          label = { Text("Template Title", color = TextSecondary) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("input_edit_template_title")
        )
        OutlinedTextField(
          value = category,
          onValueChange = { category = it.take(40) },
          label = { Text("Category", color = TextSecondary) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("input_edit_template_category")
        )
        OutlinedTextField(
          value = bpmHint,
          onValueChange = { bpmHint = it.take(24) },
          label = { Text("BPM / Tag", color = TextSecondary) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("input_edit_template_bpm")
        )
        OutlinedTextField(
          value = lane,
          onValueChange = { lane = it.take(40) },
          label = { Text("Subgenre Lane", color = TextSecondary) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("input_edit_template_lane")
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(title, category, bpmHint, lane) },
        colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
        modifier = Modifier
          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          .testTag("action_confirm_edit_template")
      ) {
        Text("Save Changes", color = Color.Black, fontWeight = FontWeight.Bold)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnifiedStyleBankCard(
  item: UnifiedStyleBankItem,
  activeBuildJobType: JobType,
  isFavorite: Boolean,
  onToggleFavorite: () -> Unit,
  onCopy: (String) -> Unit,
  onApply: (JobType) -> Unit
) {
  var previewMode by remember(item.id, activeBuildJobType) {
    mutableStateOf(
      if (item.isDualMode || item.isExpandedAddition) activeBuildJobType
      else if (item.trackNumber == 2) JobType.PRESERVE
      else JobType.ORIGINAL
    )
  }
  val resolvedText = item.resolveForMode(previewMode)
  val lockPresent = resolvedText.contains(LOCK_LINE)
  val applyTagId = item.legacyId?.toString() ?: item.id

  Surface(
    color = StudioCard,
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, if (isFavorite) AmberGold.copy(alpha = 0.55f) else StudioBorder, RoundedCornerShape(10.dp))
      .testTag("bank_card_${item.id}")
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        FlowRow(
          verticalArrangement = Arrangement.spacedBy(4.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier
            .weight(1f)
            .padding(end = 4.dp)
        ) {
          Surface(
            color = when {
              item.isExpandedAddition -> StudioWinner.copy(alpha = 0.18f)
              item.trackNumber == 2 -> AmberContainer
              else -> CyanContainer
            },
            shape = RoundedCornerShape(4.dp)
          ) {
            Text(
              text = item.trackBadge,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
              color = when {
                item.isExpandedAddition -> StudioWinner
                item.trackNumber == 2 -> AmberGold
                else -> StudioCyan
              },
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
          Text(
            text = item.subgenre,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          if (item.isExpandedAddition) {
            Text(
              text = "· ${item.focusLabel}",
              style = MaterialTheme.typography.labelSmall,
              color = TextMuted,
              maxLines = 1,
              softWrap = false
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "${resolvedText.length}/$STYLE_LIMIT",
            style = MonospaceMetric.copy(fontSize = 11.sp),
            color = if (resolvedText.length <= STYLE_LIMIT) TextMuted else StudioMiss
          )
          IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("bank_fav_${item.id}")
          ) {
            Icon(
              imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
              contentDescription = if (isFavorite) "Remove ${item.subgenre} style from favorites" else "Pin ${item.subgenre} style to favorites",
              tint = if (isFavorite) AmberGold else TextMuted,
              modifier = Modifier.size(18.dp)
            )
          }
          IconButton(
            onClick = { onCopy(resolvedText) },
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          ) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Copy ${item.subgenre} style prompt", tint = TextSecondary, modifier = Modifier.size(16.dp))
          }
          IconButton(
            onClick = { onApply(previewMode) },
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("bank_prompt_apply_$applyTagId")
          ) {
            Icon(Icons.Default.PlayArrow, contentDescription = "Apply ${item.subgenre} style prompt to Build", tint = AmberGold, modifier = Modifier.size(18.dp))
          }
        }
      }

      if (item.isDualMode || item.isExpandedAddition) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          listOf(JobType.PRESERVE to "Preserve (Auto Lock Line)", JobType.ORIGINAL to "Original (Create)").forEach { (mode, label) ->
            val selected = previewMode == mode
            val accent = if (mode == JobType.PRESERVE) AmberGold else StudioCyan
            Surface(
              color = if (selected) accent.copy(alpha = 0.2f) else StudioCardElevated,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(0.75.dp, if (selected) accent else StudioBorder, RoundedCornerShape(8.dp))
                .clickable { previewMode = mode }
                .testTag("bank_mode_switch_${item.id}_${mode.value}")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
              ) {
                if (mode == JobType.PRESERVE && lockPresent && selected) {
                  Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StudioWinner, modifier = Modifier.size(13.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                  color = if (selected) accent else TextSecondary,
                  maxLines = 1,
                  softWrap = false
                )
              }
            }
          }
        }
      }

      Text(
        text = resolvedText,
        style = MonospacePrompt.copy(fontSize = 13.sp),
        color = TextPrimary
      )
    }
  }
}
