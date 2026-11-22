package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.*
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlueprintCard(
  blueprint: SunoEngineeringBlueprint,
  onCustomizeClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val isPreserve = blueprint.recommendedJobType == JobType.PRESERVE
  val accentColor = if (isPreserve) AmberGold else StudioCyan
  Surface(
    color = StudioCard,
    shape = RoundedCornerShape(12.dp),
    modifier = modifier
      .fillMaxWidth()
      .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
      .testTag("blueprint_card_${blueprint.id}")
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Surface(
          color = if (isPreserve) AmberContainer else CyanContainer,
          shape = RoundedCornerShape(4.dp)
        ) {
          Text(
            text = if (isPreserve) "PRESERVE (EXTEND)" else "ORIGINAL (CREATE)",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = accentColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
          )
        }
        Surface(
          color = StudioCardElevated,
          shape = RoundedCornerShape(4.dp)
        ) {
          Text(
            text = blueprint.pack.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
            color = TextSecondary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
          )
        }
        Surface(
          color = StudioCardElevated,
          shape = RoundedCornerShape(4.dp)
        ) {
          Text(
            text = "${blueprint.defaultBpm} BPM · ${blueprint.defaultKey}",
            style = MonospaceMetric.copy(fontSize = 10.sp),
            color = StudioCyan,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
          )
        }
      }

      Text(
        text = blueprint.title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = TextPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )

      Text(
        text = blueprint.subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
      )

      Surface(
        color = StudioBg,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = "Lane: ${blueprint.lane} · ${blueprint.structureMapLines.size} sections · ${blueprint.tokenGroups.size} customizable token groups",
          style = MaterialTheme.typography.labelSmall,
          color = TextMuted,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
      ) {
        Button(
          onClick = onCustomizeClick,
          colors = ButtonDefaults.buttonColors(containerColor = accentColor),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Customize and insert ${blueprint.title} blueprint" }
            .testTag("action_customize_blueprint_${blueprint.id}")
        ) {
          Icon(Icons.Default.Tune, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Customize & Insert",
            color = Color.Black,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
          )
        }
      }
    }
  }
}

@Composable
fun BlueprintLibraryPickerModal(
  blueprints: List<SunoEngineeringBlueprint> = SunoEngineeringBlueprintCatalog.ALL_BLUEPRINTS,
  onSelectBlueprint: (SunoEngineeringBlueprint) -> Unit,
  onDismiss: () -> Unit
) {
  var selectedPack by rememberSaveable { mutableStateOf(BlueprintPack.ALL) }
  var modeFilter by rememberSaveable { mutableStateOf("All") }
  var searchQuery by rememberSaveable { mutableStateOf("") }

  val filteredBlueprints = remember(blueprints, selectedPack, modeFilter, searchQuery) {
    val tokens = searchQuery.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
    blueprints.filter { bp ->
      val matchesPack = selectedPack == BlueprintPack.ALL || bp.pack == selectedPack
      val matchesMode = when (modeFilter) {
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

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      color = StudioCardElevated,
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 20.dp)
        .fillMaxHeight(0.88f)
        .border(1.dp, StudioCyan.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
        .testTag("blueprint_library_picker_modal")
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "SUNO V6 BLUEPRINT PICKER",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = StudioCyan
              )
            }
            Text(
              text = "Choose an engineering blueprint to customize BPM, Key & groove tokens.",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("action_close_blueprint_picker")
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close blueprint picker", tint = TextSecondary)
          }
        }

        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search Preserve Flips, 808, Gospel, Stop-Time...", color = TextMuted) },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(
                onClick = { searchQuery = "" },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              ) {
                Icon(Icons.Default.Close, contentDescription = "Clear blueprint search", tint = TextSecondary)
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(10.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = StudioBg,
            unfocusedContainerColor = StudioBg,
            focusedBorderColor = StudioCyan,
            unfocusedBorderColor = StudioBorder
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_blueprint_picker_search")
        )

        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          items(BlueprintPack.entries) { pack ->
            val selectedPackFlag = selectedPack == pack
            Surface(
              color = if (selectedPackFlag) StudioCyan else StudioBg,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { selectedPack = pack }
                .border(0.5.dp, if (selectedPackFlag) StudioCyan else StudioBorder, RoundedCornerShape(14.dp))
                .semantics {
                  role = Role.Button
                  selected = selectedPackFlag
                  contentDescription = "Filter blueprints by ${pack.label}"
                }
                .testTag("blueprint_pack_chip_${pack.name}")
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                  text = pack.label,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (selectedPackFlag) Color.Black else TextPrimary,
                  maxLines = 1,
                  softWrap = false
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
            val isSel = modeFilter == m
            Surface(
              color = if (isSel) AmberGold else StudioBg,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { modeFilter = m }
                .border(0.5.dp, if (isSel) AmberGold else StudioBorder, RoundedCornerShape(10.dp))
                .testTag("blueprint_mode_filter_$m")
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

        Text(
          text = "Showing ${filteredBlueprints.size} of ${blueprints.size} engineering blueprints",
          style = MaterialTheme.typography.labelSmall,
          color = TextMuted
        )

        LazyColumn(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          items(filteredBlueprints, key = { it.id }) { bp ->
            BlueprintCard(
              blueprint = bp,
              onCustomizeClick = { onSelectBlueprint(bp) }
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BlueprintCustomizerSheet(
  blueprint: SunoEngineeringBlueprint,
  measuredBpm: Int?,
  measuredKey: String?,
  initialDestination: BlueprintDestination = BlueprintDestination.BUILD,
  onDismiss: () -> Unit,
  onInsertBlueprint: (BlueprintCustomizationDraft) -> Unit,
  onSaveAsPreset: (BlueprintCustomizationDraft, String) -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var jobType by rememberSaveable(blueprint.id) { mutableStateOf(blueprint.recommendedJobType) }
  var bpm by rememberSaveable(blueprint.id) { mutableIntStateOf(blueprint.defaultBpm) }
  var bpmText by rememberSaveable(blueprint.id) { mutableStateOf(blueprint.defaultBpm.toString()) }
  var keySignature by rememberSaveable(blueprint.id) { mutableStateOf(blueprint.defaultKey) }
  var insertMode by rememberSaveable(blueprint.id) { mutableStateOf(BlueprintInsertMode.REPLACE) }
  var destination by rememberSaveable(blueprint.id) { mutableStateOf(initialDestination) }
  var selectedTokens by remember(blueprint.id) {
    mutableStateOf(
      blueprint.tokenGroups.associate { g -> g.id to (g.options.firstOrNull() ?: "") }
        .filterValues { it.isNotBlank() }
    )
  }

  val draft = remember(blueprint.id, jobType, bpm, keySignature, selectedTokens, insertMode, destination) {
    BlueprintCustomizationDraft(
      blueprintId = blueprint.id,
      jobType = jobType,
      bpm = bpm.coerceIn(55, 200),
      keySignature = keySignature.ifBlank { blueprint.defaultKey },
      selectedTokensByGroup = selectedTokens,
      insertMode = insertMode,
      destination = destination
    )
  }

  val assembled = remember(blueprint, draft) {
    SunoEngineeringBlueprintCatalog.assemble(blueprint, draft)
  }

  val hasMeasuredAudio = measuredBpm != null || !measuredKey.isNullOrBlank()

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = StudioCardElevated,
    contentColor = TextPrimary
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp)
        .padding(bottom = 28.dp)
        .testTag("blueprint_customizer_sheet"),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${blueprint.pack.label.uppercase()} · BLUEPRINT",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = StudioCyan
          )
          Text(
            text = blueprint.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = AmberGold
          )
          Text(
            text = blueprint.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("action_close_blueprint_customizer")
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close blueprint customizer", tint = TextSecondary)
        }
      }

      HorizontalDivider(color = StudioBorder)

      // 1. Track Mode Toggle (Preserve vs Original)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "1. SUNO V6 TRACK ROUTE",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = AmberGold
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          val isPreserveSelected = jobType == JobType.PRESERVE
          Surface(
            color = if (isPreserveSelected) AmberGold else StudioBg,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .weight(1f)
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable { jobType = JobType.PRESERVE }
              .border(1.dp, if (isPreserveSelected) AmberGold else StudioBorder, RoundedCornerShape(10.dp))
              .testTag("blueprint_mode_preserve")
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
              Text(
                text = "PRESERVE (Extend)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isPreserveSelected) Color.Black else TextPrimary
              )
            }
          }
          Surface(
            color = if (!isPreserveSelected) StudioCyan else StudioBg,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .weight(1f)
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable { jobType = JobType.ORIGINAL }
              .border(1.dp, if (!isPreserveSelected) StudioCyan else StudioBorder, RoundedCornerShape(10.dp))
              .testTag("blueprint_mode_original")
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
              Text(
                text = "ORIGINAL (Create)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (!isPreserveSelected) Color.Black else TextPrimary
              )
            }
          }
        }
      }

      // 2. BPM & Musical Key Controls + Honest Measured Audio Sync
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "2. TEMPO (BPM) & MUSICAL KEY",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = AmberGold
          )
          if (hasMeasuredAudio) {
            OutlinedButton(
              onClick = {
                measuredBpm?.let {
                  val clamped = it.coerceIn(55, 200)
                  bpm = clamped
                  bpmText = clamped.toString()
                }
                measuredKey?.takeIf { it.isNotBlank() }?.let {
                  keySignature = it
                }
              },
              border = BorderStroke(1.dp, StudioWinner.copy(alpha = 0.7f)),
              shape = RoundedCornerShape(8.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("action_use_measured_audio_blueprint")
            ) {
              Icon(Icons.Default.GraphicEq, contentDescription = null, tint = StudioWinner, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Use Measured Audio",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = StudioWinner
              )
            }
          } else {
            Surface(
              color = StudioBg,
              shape = RoundedCornerShape(6.dp)
            ) {
              Text(
                text = "Audio: Unread (Manual defaults)",
                style = MonospaceMetric.copy(fontSize = 10.sp),
                color = TextMuted,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          FilledTonalIconButton(
            onClick = {
              val next = (bpm - 2).coerceIn(55, 200)
              bpm = next
              bpmText = next.toString()
            },
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = StudioBg),
            modifier = Modifier
              .size(48.dp)
              .testTag("action_blueprint_bpm_minus")
          ) {
            Icon(Icons.Default.Remove, contentDescription = "Decrease BPM", tint = AmberGold)
          }

          OutlinedTextField(
            value = bpmText,
            onValueChange = { raw ->
              val digits = raw.filter { it.isDigit() }.take(3)
              bpmText = digits
              digits.toIntOrNull()?.let { parsed ->
                if (parsed in 55..200) {
                  bpm = parsed
                }
              }
            },
            label = { Text("BPM (55-200)", color = TextSecondary) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = StudioBg,
              unfocusedContainerColor = StudioBg,
              focusedBorderColor = StudioCyan,
              unfocusedBorderColor = StudioBorder
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("input_blueprint_bpm")
          )

          FilledTonalIconButton(
            onClick = {
              val next = (bpm + 2).coerceIn(55, 200)
              bpm = next
              bpmText = next.toString()
            },
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = StudioBg),
            modifier = Modifier
              .size(48.dp)
              .testTag("action_blueprint_bpm_plus")
          ) {
            Icon(Icons.Default.Add, contentDescription = "Increase BPM", tint = StudioCyan)
          }
        }

        val keyOptions = remember(blueprint.defaultKey, measuredKey) {
          (listOfNotNull(blueprint.defaultKey, measuredKey?.takeIf { it.isNotBlank() }) +
            SunoEngineeringBlueprintCatalog.DEFAULT_KEYS)
            .distinct()
        }
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          itemsIndexed(keyOptions) { idx, keyOpt ->
            val isSel = keySignature.equals(keyOpt, ignoreCase = true)
            Surface(
              color = if (isSel) StudioCyan else StudioBg,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { keySignature = keyOpt }
                .border(0.5.dp, if (isSel) StudioCyan else StudioBorder, RoundedCornerShape(14.dp))
                .testTag("blueprint_key_chip_$idx")
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                  text = keyOpt,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (isSel) Color.Black else TextPrimary
                )
              }
            }
          }
        }
      }

      // 3. Groove / 808 / Drum Token Groups
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "3. CUSTOMIZE GROOVE, 808 & TEXTURE TOKENS",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = AmberGold
        )
        blueprint.tokenGroups.forEach { group ->
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = group.label,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = TextSecondary
            )
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              itemsIndexed(group.options) { idx, option ->
                val isSel = selectedTokens[group.id] == option
                Surface(
                  color = if (isSel) AmberContainer else StudioBg,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                      selectedTokens = selectedTokens.toMutableMap().apply { put(group.id, option) }
                    }
                    .border(
                      width = if (isSel) 1.dp else 0.5.dp,
                      color = if (isSel) AmberGold else StudioBorder,
                      shape = RoundedCornerShape(10.dp)
                    )
                    .testTag("blueprint_token_${group.id}_$idx")
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                      text = option,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium),
                      color = if (isSel) AmberGold else TextPrimary,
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

      // 4. Insertion Strategy & Destination
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "4. INSERTION MODE & WORKSPACE TARGET",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = AmberGold
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          BlueprintInsertMode.entries.forEach { mode ->
            val isSel = insertMode == mode
            Surface(
              color = if (isSel) StudioCyan else StudioBg,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { insertMode = mode }
                .border(0.5.dp, if (isSel) StudioCyan else StudioBorder, RoundedCornerShape(10.dp))
                .testTag("blueprint_insert_mode_${mode.name}")
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
                Text(
                  text = mode.label,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (isSel) Color.Black else TextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }
        Text(
          text = insertMode.subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = TextMuted
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          BlueprintDestination.entries.forEach { dest ->
            val isSel = destination == dest
            Surface(
              color = if (isSel) AmberContainer else StudioBg,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { destination = dest }
                .border(1.dp, if (isSel) AmberGold else StudioBorder, RoundedCornerShape(10.dp))
                .testTag("blueprint_dest_${dest.name}")
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                Text(
                  text = "Target: ${dest.label}",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (isSel) AmberGold else TextPrimary
                )
              }
            }
          }
        }
      }

      // 5. Live Suno v6 Compliance & Prompt Preview
      val isPass = assembled.auditReport.allPassed
      Surface(
        color = StudioBg,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, if (isPass) StudioWinner.copy(alpha = 0.55f) else AmberGold, RoundedCornerShape(10.dp))
          .testTag("blueprint_compliance_preview")
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = if (isPass) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (isPass) StudioWinner else AmberGold,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "SUNO V6 LIVE PREVIEW",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isPass) StudioWinner else AmberGold
              )
            }
            Surface(
              color = if (isPass) Color(0x2810B981) else Color(0x28F5A524),
              shape = RoundedCornerShape(4.dp)
            ) {
              Text(
                text = "${assembled.auditReport.passedCount}/${assembled.auditReport.totalCount} PASS",
                style = MonospaceMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = if (isPass) StudioWinner else AmberGold,
                modifier = Modifier
                  .padding(horizontal = 6.dp, vertical = 2.dp)
                  .testTag("blueprint_compliance_badge")
              )
            }
          }

          Text(
            text = "Style (${assembled.stylePrompt.length}/$STYLE_LIMIT) · Lyrics (${assembled.lyricsMap.length}/$LYRICS_LIMIT) · Exclude (${assembled.excludeText.length}/$EXCLUDE_LIMIT)",
            style = MonospaceMetric.copy(fontSize = 10.sp),
            color = StudioCyan
          )

          Text(
            text = assembled.stylePrompt,
            style = MonospacePrompt.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
            color = TextPrimary
          )

          Text(
            text = "Structure: ${assembled.lyricsMap.lines().size} lines · AudioInf ${assembled.audioInfluence} · Variety ${assembled.variety}",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
          )
        }
      }

      // Action Buttons: Save Preset + Insert Template
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = { onSaveAsPreset(draft, "") },
          border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.7f)),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(0.9f)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("action_save_blueprint_preset")
        ) {
          Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Save Preset", color = StudioCyan, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
        }

        Button(
          onClick = { onInsertBlueprint(draft) },
          colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1.2f)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("action_confirm_insert_blueprint")
        ) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Insert to ${destination.label}",
            color = Color.Black,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
          )
        }
      }
    }
  }
}
