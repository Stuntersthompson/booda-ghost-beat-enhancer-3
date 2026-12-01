package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.TranscriptionTarget
import com.example.ai.TranscriptionUiState
import com.example.data.model.*
import com.example.data.repository.HistoryImportMode
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.RandomizeScope
import com.example.viewmodel.StudioTab

@Composable
fun BuildScreen(
  viewModel: MainViewModel,
  onOpenExportSheet: (() -> Unit)? = null
) {
  val context = LocalContext.current
  val jobType by viewModel.jobType.collectAsStateWithLifecycle()
  val activeLane by viewModel.activeLane.collectAsStateWithLifecycle()
  val stylePrompt by viewModel.stylePrompt.collectAsStateWithLifecycle()
  val lyricsMap by viewModel.lyricsMap.collectAsStateWithLifecycle()
  val excludeText by viewModel.excludeText.collectAsStateWithLifecycle()

  val variety by viewModel.variety.collectAsStateWithLifecycle()
  val weirdness by viewModel.weirdness.collectAsStateWithLifecycle()
  val styleInfluence by viewModel.styleInfluence.collectAsStateWithLifecycle()
  val audioInfluence by viewModel.audioInfluence.collectAsStateWithLifecycle()

  val audioAnalysisState = viewModel.audioAnalysis.collectAsStateWithLifecycle()
  val liveWaveformState = viewModel.liveWaveform.collectAsStateWithLifecycle()
  val sensitivityState = viewModel.visualizerSensitivity.collectAsStateWithLifecycle()
  val peakHoldState = viewModel.peakHoldEnabled.collectAsStateWithLifecycle()
  val playbackProgressState = viewModel.playbackProgress.collectAsStateWithLifecycle()

  val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
  val hasPlayableAudio by viewModel.hasPlayableAudio.collectAsStateWithLifecycle()
  val isPlayingAudio by viewModel.isPlayingAudio.collectAsStateWithLifecycle()
  val playbackPositionMs by viewModel.playbackPositionMs.collectAsStateWithLifecycle()
  val playbackDurationMs by viewModel.playbackDurationMs.collectAsStateWithLifecycle()
  val isLoopingAudio by viewModel.isLoopingAudio.collectAsStateWithLifecycle()
  val isScrubbingAudio by viewModel.isScrubbingAudio.collectAsStateWithLifecycle()
  val loopRegion by viewModel.loopRegion.collectAsStateWithLifecycle()
  val snapLoopToBeat by viewModel.snapLoopToBeat.collectAsStateWithLifecycle()
  val handoffStepsDone by viewModel.handoffStepsDone.collectAsStateWithLifecycle()
  val recentHistory by viewModel.recentPromptHistory.collectAsStateWithLifecycle()
  val promptTemplates by viewModel.promptTemplates.collectAsStateWithLifecycle()
  val appliedTemplateId by viewModel.appliedTemplateId.collectAsStateWithLifecycle()
  val beatMeterSnapshot by viewModel.beatMeterSnapshot.collectAsStateWithLifecycle()
  val micTranscriptionState by viewModel.micTranscriptionState.collectAsStateWithLifecycle()
  val micPermissionDenied by viewModel.micPermissionDenied.collectAsStateWithLifecycle()
  val modeSwitchUndoSnapshot by viewModel.modeSwitchUndoSnapshot.collectAsStateWithLifecycle()
  val randomizeUndoSnapshot by viewModel.randomizeUndoSnapshot.collectAsStateWithLifecycle()
  val randomizeLocks by viewModel.randomizeLocks.collectAsStateWithLifecycle()
  val blueprintUndoSnapshot by viewModel.blueprintUndoSnapshot.collectAsStateWithLifecycle()
  val structureUndoSnapshot by viewModel.structureUndoSnapshot.collectAsStateWithLifecycle()
  val favoriteStructureIds by viewModel.favoriteStructureIds.collectAsStateWithLifecycle()
  val clipboardFeedback by viewModel.clipboardFeedback.collectAsStateWithLifecycle()
  val templatePickerUndoSnapshot by viewModel.templatePickerUndoSnapshot.collectAsStateWithLifecycle()
  val sequencerSections by viewModel.sequencerSections.collectAsStateWithLifecycle()
  val selectedSequencerSectionId by viewModel.selectedSequencerSectionId.collectAsStateWithLifecycle()
  val sequencerLaneAssignments by viewModel.sequencerLaneAssignments.collectAsStateWithLifecycle()
  val sequencerPresetUndoSnapshot by viewModel.sequencerPresetUndoSnapshot.collectAsStateWithLifecycle()
  val sequencerPresetQuery by viewModel.sequencerPresetQuery.collectAsStateWithLifecycle()
  val sequencerPresetCategory by viewModel.sequencerPresetCategory.collectAsStateWithLifecycle()
  val allSequencerPresets by viewModel.allSequencerPresets.collectAsStateWithLifecycle()
  val lastDeletedCustomPreset by viewModel.lastDeletedCustomPreset.collectAsStateWithLifecycle()
  val syncedBpm by viewModel.syncedBpm.collectAsStateWithLifecycle()
  val syncedKey by viewModel.syncedKey.collectAsStateWithLifecycle()
  val audioSyncUndoSnapshot by viewModel.audioSyncUndoSnapshot.collectAsStateWithLifecycle()
  val unifiedStructures = remember(viewModel.bankRepo.isLoaded) {
    viewModel.bankRepo.getAllUnifiedStructures()
  }

  var showSaveModal by rememberSaveable { mutableStateOf(false) }
  var showSaveSessionModal by rememberSaveable { mutableStateOf(false) }
  var sessionTitleInput by rememberSaveable { mutableStateOf("") }
  var showSaveTemplateModal by rememberSaveable { mutableStateOf(false) }
  var showBlueprintPicker by rememberSaveable { mutableStateOf(false) }
  var showStructuresPicker by rememberSaveable { mutableStateOf(false) }
  var showLocalExportSheet by rememberSaveable { mutableStateOf(false) }
  var pendingLocalExportText by rememberSaveable { mutableStateOf("") }
  var pendingLocalExportFilename by rememberSaveable { mutableStateOf("suno_v6_prompt.txt") }
  var selectedBlueprintForCustomizer by remember { mutableStateOf<SunoEngineeringBlueprint?>(null) }
  var showSlotCustomizerModal by rememberSaveable { mutableStateOf(false) }
  var customSlotIndex by rememberSaveable { mutableIntStateOf(0) }
  var takeNameInput by rememberSaveable { mutableStateOf("") }
  var beatTitleInput by rememberSaveable { mutableStateOf("") }
  var showExcludeDropdown by remember { mutableStateOf(false) }
  var selectedRandomizeScope by rememberSaveable { mutableStateOf(RandomizeScope.FULL) }
  var pendingTranscriptionTarget by rememberSaveable { mutableStateOf(TranscriptionTarget.BUILD_LYRICS) }
  var pendingExportIncludeSnapshot by rememberSaveable { mutableStateOf(true) }
  var pendingImportMode by rememberSaveable { mutableStateOf(HistoryImportMode.MERGE) }
  var pendingImportRestoreSnapshot by rememberSaveable { mutableStateOf(true) }

  val localExportTxtLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/plain")
  ) { uri: Uri? ->
    if (uri != null) {
      viewModel.exportPromptTextToUri(context, uri, pendingLocalExportText, pendingLocalExportFilename)
    }
  }

  BackHandler(enabled = showLocalExportSheet) { showLocalExportSheet = false }

  val exportHistoryLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri: Uri? ->
    if (uri != null) {
      viewModel.exportPromptHistoryToUri(context, uri, includeSnapshot = pendingExportIncludeSnapshot)
    }
  }

  val importHistoryLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      viewModel.importPromptHistoryFromUri(context, uri, restoreSnapshot = pendingImportRestoreSnapshot, mode = pendingImportMode)
    }
  }

  val dictatePermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    viewModel.onMicrophonePermissionResult(isGranted)
    if (isGranted) {
      viewModel.startMicTranscription(pendingTranscriptionTarget)
    } else {
      Toast.makeText(context, "Microphone permission is required for voice dictation", Toast.LENGTH_SHORT).show()
    }
  }

  val isPreserve by remember(jobType) { derivedStateOf { jobType == JobType.PRESERVE } }
  val hasLockLine by remember(stylePrompt) { derivedStateOf { stylePrompt.contains(LOCK_LINE) } }
  val hasEndTag by remember(lyricsMap) { derivedStateOf { lyricsMap.trim().endsWith("[End]") } }
  val isStyleOk by remember(stylePrompt) { derivedStateOf { stylePrompt.length <= STYLE_LIMIT } }
  val isLyricsOk by remember(lyricsMap) { derivedStateOf { lyricsMap.length <= LYRICS_LIMIT } }
  val isExcludeOk by remember(excludeText) { derivedStateOf { excludeText.length <= EXCLUDE_LIMIT } }
  val detectedArtists = remember(stylePrompt) { SunoComplianceAuditor.findArtistNamesInStyle(stylePrompt) }
  val allClear by remember(isPreserve, hasLockLine, hasEndTag, isStyleOk, isLyricsOk, isExcludeOk) {
    derivedStateOf { (!isPreserve || hasLockLine) && hasEndTag && isStyleOk && isLyricsOk && isExcludeOk }
  }
  val audioAnalysis = audioAnalysisState.value

  val openExportWorkflow = {
    if (onOpenExportSheet != null) onOpenExportSheet.invoke() else showLocalExportSheet = true
  }

  val renderUndoBanners = @Composable {
    BuildUndoBannersCard(
      modeSwitchUndoSnapshot = modeSwitchUndoSnapshot,
      blueprintUndoSnapshot = blueprintUndoSnapshot,
      structureUndoSnapshot = structureUndoSnapshot,
      templatePickerUndoSnapshot = templatePickerUndoSnapshot,
      audioSyncUndoSnapshot = audioSyncUndoSnapshot,
      onUndoModeSwitch = { viewModel.undoModeSwitch(context) },
      onDismissModeSwitch = { viewModel.dismissModeSwitchUndo() },
      onUndoBlueprint = { viewModel.undoBlueprintInsertion(context) },
      onDismissBlueprint = { viewModel.dismissBlueprintUndo() },
      onUndoStructure = { viewModel.undoStructureApplication(context) },
      onDismissStructure = { viewModel.dismissStructureUndo() },
      onUndoTemplate = { viewModel.undoGenreTemplateApply(context) },
      onDismissTemplate = { viewModel.dismissGenreTemplateUndo() },
      onUndoAudioSync = { viewModel.undoAudioBpmKeySync(context) },
      onDismissAudioSync = { viewModel.dismissAudioSyncUndo() }
    )
  }

  val renderMonitorCard = @Composable {
    BuildGrooveMonitorCard(
      audioAnalysis = audioAnalysis,
      activeLane = activeLane,
      isRecording = isRecording,
      hasPlayableAudio = hasPlayableAudio,
      isPlayingAudio = isPlayingAudio,
      playbackPositionMs = playbackPositionMs,
      playbackDurationMs = playbackDurationMs,
      isLoopingAudio = isLoopingAudio,
      isScrubbingAudio = isScrubbingAudio,
      loopRegion = loopRegion,
      snapLoopToBeat = snapLoopToBeat,
      beatMeterSnapshot = beatMeterSnapshot,
      syncedBpm = syncedBpm,
      syncedKey = syncedKey,
      liveWaveformState = liveWaveformState,
      sensitivityState = sensitivityState,
      peakHoldState = peakHoldState,
      playbackProgressState = playbackProgressState,
      onTogglePlayPause = { viewModel.togglePlayPauseAudio() },
      onToggleLoop = { viewModel.toggleAudioLoop() },
      onSeekFraction = { viewModel.seekAudioToFraction(it) },
      onScrubStart = { viewModel.beginAudioScrub(it) },
      onScrubPreview = { viewModel.previewAudioScrub(it) },
      onScrubEnd = { viewModel.endAudioScrub(it) },
      onLoopStartChanged = { viewModel.setLoopStartFraction(it) },
      onLoopEndChanged = { viewModel.setLoopEndFraction(it) },
      onMarkLoopStart = { viewModel.markLoopStartAtPlayhead(context) },
      onMarkLoopEnd = { viewModel.markLoopEndAtPlayhead(context) },
      onClearLoopRegion = { viewModel.clearLoopRegion() },
      onToggleBeatSnap = { viewModel.toggleSnapLoopToBeat() },
      onSyncAudioBpmKey = { viewModel.syncAnalysisBpmAndKey(context) }
    )
  }

  val renderQuickActions = @Composable {
    BuildQuickActionsSection(
      slotTemplates = viewModel.bankRepo.slotTemplates,
      selectedRandomizeScope = selectedRandomizeScope,
      randomizeLocks = randomizeLocks,
      hasRandomizeUndo = randomizeUndoSnapshot != null,
      structuresCount = unifiedStructures.size,
      onInjectSlot = { viewModel.injectSlotTemplate(context = context) },
      onOpenSlotCustomizer = { showSlotCustomizerModal = true },
      onSelectSlotTemplate = { idx ->
        customSlotIndex = idx
        viewModel.injectSlotTemplate(templateIndex = idx, context = context)
      },
      onRandomizeAll = { scope -> viewModel.randomizeAll(scope = scope, context = context) },
      onSelectRandomizeScope = { selectedRandomizeScope = it },
      onUpdateRandomizeLocks = { viewModel.setRandomizeLocks(it) },
      onUndoRandomize = { viewModel.undoLastRandomize(context) },
      onOpenStructuresPicker = { showStructuresPicker = true },
      onOpenGenreTemplates = { viewModel.setTab(StudioTab.TEMPLATE_PICKER) },
      onOpenSavedSessions = { viewModel.setTab(StudioTab.SESSIONS) },
      onOpenSaveSession = {
        sessionTitleInput = ""
        showSaveSessionModal = true
      }
    )
  }

  val renderVoiceDictation = @Composable {
    BuildVoiceDictationSection(
      micPermissionDenied = micPermissionDenied,
      micTranscriptionState = micTranscriptionState,
      onDismissMicDenied = { viewModel.dismissMicPermissionDenied() },
      onToggleDictate = { target ->
        if (micTranscriptionState is TranscriptionUiState.Recording) {
          viewModel.stopMicTranscription()
        } else {
          pendingTranscriptionTarget = target
          dictatePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
      },
      onApplyToLyrics = { text, sectionTag, replace ->
        viewModel.applyTranscriptToLyrics(text, sectionTag, replace, context)
      },
      onApplyToStyle = { text, replace ->
        viewModel.applyTranscriptToStyle(text, replace, context)
      },
      onRetry = { viewModel.retryLastTranscription() },
      onDismissTranscript = { viewModel.dismissTranscriptionState() }
    )
  }

  val renderRecentHistory = @Composable {
    RecentPromptsHistoryCard(
      history = recentHistory,
      onRecallVariation = { viewModel.recallPromptVariation(it, navigateToBuild = false, context = context) },
      onCopyPrompt = { viewModel.copyToClipboard(context, "Suno Prompt", it.prompt) },
      onDeleteEntry = { viewModel.deletePromptHistoryEntry(it) },
      onClearAll = { viewModel.clearPromptHistory() },
      onExportBackupFile = { includeSnap ->
        pendingExportIncludeSnapshot = includeSnap
        exportHistoryLauncher.launch("booda_prompt_history.json")
      },
      onCopyBackupJson = { viewModel.copyPromptHistoryToClipboard(context, includeSnapshot = it) },
      onImportBackupFile = { mode, restore ->
        pendingImportMode = mode
        pendingImportRestoreSnapshot = restore
        importHistoryLauncher.launch(arrayOf("application/json", "text/plain"))
      },
      onImportBackupJson = { json, mode, restore ->
        viewModel.importPromptHistoryFromJson(context, json, restoreSnapshot = restore, mode = mode)
      },
      onSaveAsTemplate = { viewModel.saveHistoryEntryAsTemplate(it, context) },
      validateSchema = viewModel::validateHistoryBackupSchema
    )
  }

  val renderStyleWorkstation = @Composable {
    SunoPromptWorkstation(
      title = "Style of Music · Workstation",
      promptText = stylePrompt,
      onPromptChanged = { viewModel.updateStylePrompt(it) },
      onToggleChip = { viewModel.toggleWorkstationChipForBuild(it, context) },
      onCopy = { viewModel.copyToClipboard(context, "Style Prompt", stylePrompt) },
      maxChars = STYLE_LIMIT,
      styleHeaderCap = STYLE_LIMIT,
      isSimpleBoxMode = false,
      isPreserve = isPreserve,
      activeLane = activeLane,
      minLines = 3,
      onInsertLockLine = { viewModel.autoFixComplianceRule(ComplianceRuleId.PRESERVE_LOCK_LINE, context) },
      onStripArtists = { viewModel.autoFixAllCompliance(context) },
      onOpenLaneGrid = { viewModel.setTab(StudioTab.LANES) },
      inputTestTag = "input_style_of_music",
      copyTestTag = "copy_style_of_music"
    )
  }

  val renderExcludePromptBox = @Composable {
    PromptBox(
      title = "Exclude Styles (Negatives)",
      text = excludeText,
      onTextChanged = { viewModel.updateExcludeText(it) },
      limit = EXCLUDE_LIMIT,
      minLines = 2,
      extraHeaderAction = {
        Box {
          TextButton(onClick = { showExcludeDropdown = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
            Text("Banks ▾", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
          }
          DropdownMenu(expanded = showExcludeDropdown, onDismissRequest = { showExcludeDropdown = false }) {
            viewModel.bankRepo.excludeBanks.forEach { eb ->
              DropdownMenuItem(
                text = { Text(eb.name) },
                onClick = {
                  viewModel.selectExcludeBank(eb.name)
                  showExcludeDropdown = false
                }
              )
            }
          }
        }
      },
      onCopy = { viewModel.copyToClipboard(context, "Exclude Styles", excludeText) }
    )
  }

  val renderTrackSequencer = @Composable {
    TrackSequencerCard(
      sections = sequencerSections,
      selectedSectionId = selectedSequencerSectionId,
      activeLane = activeLane,
      jobType = jobType,
      compiledCharCount = lyricsMap.length,
      onSelectSection = { viewModel.selectSequencerSection(it) },
      onMoveSection = { fromIdx, toIdx -> viewModel.moveSequencerSection(fromIdx, toIdx) },
      onToggleFill = { id, fill -> viewModel.toggleSequencerFill(id, fill) },
      onToggleTransition = { id, trans -> viewModel.toggleSequencerTransition(id, trans) },
      onToggleEnabled = { viewModel.toggleSequencerSectionEnabled(it) },
      onClearSectionModifiers = { viewModel.clearSequencerSectionModifiers(it) },
      onResetSequencer = { viewModel.resetTrackSequencer(context) },
      presetQuery = sequencerPresetQuery,
      presetCategory = sequencerPresetCategory,
      laneAssignments = sequencerLaneAssignments,
      presetUndoSnapshot = sequencerPresetUndoSnapshot,
      onPresetQueryChange = { viewModel.setSequencerPresetQuery(it) },
      onPresetCategoryChange = { viewModel.setSequencerPresetCategory(it) },
      onDropPresetToLane = { preset, lane -> viewModel.dropPresetIntoSequencerLane(preset, lane, context) },
      onApplyPresetToAllLanes = { preset -> viewModel.applyPresetToAllSequencerLanes(preset, context) },
      onClearLane = { lane -> viewModel.clearSequencerLane(lane, context) },
      onClearAllLanes = { viewModel.clearAllSequencerLanes(context) },
      onBlendStackToStyle = { viewModel.blendSequencerStackIntoStylePrompt(context) },
      onUndoPresetDrop = { viewModel.undoSequencerPresetDrop(context) },
      onDismissPresetUndo = { viewModel.dismissSequencerPresetUndo() },
      syncedBpm = syncedBpm,
      syncedKey = syncedKey,
      onSetBarLength = { id, bars -> viewModel.setSequencerSectionBarLength(id, bars) },
      availablePresets = allSequencerPresets,
      deletedCustomPreset = lastDeletedCustomPreset,
      onSaveCustomPreset = { name, cat, bpm -> viewModel.saveCurrentSequencerAsCustomPreset(name, cat, bpm, context) },
      onDeleteCustomPreset = { preset -> viewModel.deleteCustomSequencerPreset(preset, context) },
      onUndoDeleteCustomPreset = { viewModel.undoDeleteCustomSequencerPreset(context) },
      onDismissDeleteCustomPreset = { viewModel.dismissDeleteCustomPresetUndo() },
      onClearSyncedBpmKey = { viewModel.clearSyncedBpmKey(context) }
    )
  }

  val renderLyricsPromptBox = @Composable {
    PromptBox(
      title = "Lyrics Box (Structure Map)",
      text = lyricsMap,
      onTextChanged = { viewModel.updateLyricsMap(it) },
      limit = LYRICS_LIMIT,
      minLines = 6,
      extraHeaderAction = {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          TextButton(
            onClick = { showStructuresPicker = true },
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("action_lyrics_pick_structure")
          ) {
            Text("Pick Structure", style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = StudioWinner)
          }
          TextButton(
            onClick = { viewModel.updateLyricsMap(viewModel.bankRepo.buildV6LyricsMap(activeLane, jobType)) },
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          ) {
            Text("Regen Map", style = MaterialTheme.typography.labelSmall, color = AmberGold)
          }
        }
      },
      onCopy = { viewModel.copyToClipboard(context, "Lyrics Map", lyricsMap) }
    )
  }

  val renderSlidersCard = @Composable {
    SettingsCardView(
      jobType = jobType,
      variety = variety,
      onVarietyChange = { viewModel.setVariety(it) },
      weirdness = weirdness,
      onWeirdnessChange = { viewModel.setWeirdness(it) },
      styleInfluence = styleInfluence,
      onStyleInfluenceChange = { viewModel.setStyleInfluence(it) },
      audioInfluence = audioInfluence,
      onAudioInfluenceChange = { viewModel.setAudioInfluence(it) },
      onResetToDefaults = { viewModel.resetSlidersForCurrentJob(context) }
    )
  }

  val renderHandoffAndAudit: LazyListScope.() -> Unit = {
    item {
      BuildHandoffChecklistCard(
        isPreserve = isPreserve,
        hasLockLine = hasLockLine,
        hasEndTag = hasEndTag,
        styleLength = stylePrompt.length,
        excludeLength = excludeText.length,
        lyricsLength = lyricsMap.length,
        variety = variety,
        weirdness = weirdness,
        styleInfluence = styleInfluence,
        audioInfluence = audioInfluence,
        handoffStepsDone = handoffStepsDone,
        onToggleStep = { viewModel.toggleHandoffStep(it) },
        onCopyStep = { viewModel.copyHandoffStep(context, it) }
      )
    }
    item {
      BuildPreFlightAuditCard(
        isPreserve = isPreserve,
        hasLockLine = hasLockLine,
        hasEndTag = hasEndTag,
        isStyleOk = isStyleOk,
        isLyricsOk = isLyricsOk,
        isExcludeOk = isExcludeOk,
        styleLength = stylePrompt.length,
        lyricsLength = lyricsMap.length,
        excludeLength = excludeText.length,
        detectedArtists = detectedArtists,
        variety = variety,
        fullyReady = allClear && detectedArtists.isEmpty(),
        onAutoFixAll = { viewModel.autoFixAllCompliance(context) }
      )
    }
  }

  val renderBundleActions = @Composable {
    BuildBundleActionsBar(
      clipboardFeedback = clipboardFeedback,
      onCopyBundle = { viewModel.copyFullBundle(context) },
      onOpenExport = openExportWorkflow,
      onOpenSaveTake = {
        takeNameInput = "$activeLane Take"
        beatTitleInput = audioAnalysis?.fileName ?: ""
        showSaveModal = true
      },
      onCopyStyle = { viewModel.copyToClipboard(context, "Style Prompt", stylePrompt) },
      onCopyLyrics = { viewModel.copyToClipboard(context, "Lyrics Map", lyricsMap) },
      onCopyExclude = { viewModel.copyToClipboard(context, "Exclude Styles", excludeText) }
    )
  }

  val hasAnyUndoBanner = modeSwitchUndoSnapshot != null ||
    blueprintUndoSnapshot != null ||
    structureUndoSnapshot != null ||
    templatePickerUndoSnapshot != null ||
    audioSyncUndoSnapshot != null

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(StudioBg)) {
    val isWideLayout = maxWidth >= 760.dp

    if (isWideLayout) {
      Row(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        LazyColumn(modifier = Modifier.weight(0.95f).fillMaxHeight(), contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          if (hasAnyUndoBanner) item { renderUndoBanners() }
          item { renderMonitorCard() }
          item {
            QuickTemplatesBar(
              templates = promptTemplates,
              appliedTemplateId = appliedTemplateId,
              onApplyTemplate = { viewModel.applyPromptTemplate(it, context = context, switchToBuild = false) },
              onSaveCurrentClick = { showSaveTemplateModal = true },
              onBrowseAllClick = { viewModel.setTab(StudioTab.LIBRARY) },
              onBrowseBlueprintsClick = { showBlueprintPicker = true }
            )
          }
          item { renderQuickActions() }
          item { renderSlidersCard() }
          renderHandoffAndAudit()
        }

        LazyColumn(modifier = Modifier.weight(1.05f).fillMaxHeight(), contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          item { renderVoiceDictation() }
          item { renderRecentHistory() }
          item { renderStyleWorkstation() }
          item { renderExcludePromptBox() }
          item { renderTrackSequencer() }
          item { renderLyricsPromptBox() }
          item { renderBundleActions() }
        }
      }
    } else {
      LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp).testTag("build_list"), contentPadding = PaddingValues(top = 10.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (hasAnyUndoBanner) item { renderUndoBanners() }
        item { renderMonitorCard() }
        item {
          QuickTemplatesBar(
            templates = promptTemplates,
            appliedTemplateId = appliedTemplateId,
            onApplyTemplate = { viewModel.applyPromptTemplate(it, context = context, switchToBuild = false) },
            onSaveCurrentClick = { showSaveTemplateModal = true },
            onBrowseAllClick = { viewModel.setTab(StudioTab.LIBRARY) },
            onBrowseBlueprintsClick = { showBlueprintPicker = true }
          )
        }
        item { renderQuickActions() }
        item { renderVoiceDictation() }
        item { renderRecentHistory() }
        item { renderStyleWorkstation() }
        item { renderExcludePromptBox() }
        item { renderTrackSequencer() }
        item { renderLyricsPromptBox() }
        item { renderSlidersCard() }
        renderHandoffAndAudit()
        item { renderBundleActions() }
      }
    }
  }

  if (showSaveSessionModal) {
    val bpmHint = syncedBpm?.let { "$it BPM" }
      ?: audioAnalysis?.takeIf { it.isAudioMeasured }?.bpm?.let { "${it.toInt()} BPM" }.orEmpty()
    val autoLabel = PromptSessionEntity.buildFallbackTitle(activeLane, bpmHint, jobType)
    BuildSaveSessionDialog(
      titleInput = sessionTitleInput,
      onTitleChange = { sessionTitleInput = it },
      autoLabel = autoLabel,
      onConfirmSave = {
        viewModel.saveCurrentSession(title = sessionTitleInput, captureSource = "Manual", context = context)
        showSaveSessionModal = false
      },
      onDismiss = { showSaveSessionModal = false }
    )
  }

  if (showSaveModal) {
    BuildSaveTakeDialog(
      takeNameInput = takeNameInput,
      onTakeNameChange = { takeNameInput = it },
      beatTitleInput = beatTitleInput,
      onBeatTitleChange = { beatTitleInput = it },
      onConfirmSave = {
        viewModel.saveCurrentTake(takeNameInput, beatTitleInput, context = context)
        showSaveModal = false
      },
      onDismiss = { showSaveModal = false }
    )
  }

  if (showSaveTemplateModal) {
    val defaultBpm = audioAnalysis?.bpm?.let { "${it.toInt()} BPM" } ?: ""
    val defaultCat = when {
      activeLane.contains("lo-fi", ignoreCase = true) || activeLane.contains("jazz", ignoreCase = true) -> "Lo-Fi Hip Hop"
      activeLane.contains("dark", ignoreCase = true) || activeLane.contains("phonk", ignoreCase = true) -> "Dark Synthwave"
      activeLane.contains("drill", ignoreCase = true) -> "UK Drill"
      activeLane.contains("boom bap", ignoreCase = true) -> "Boom Bap"
      activeLane.contains("afro", ignoreCase = true) -> "Afro-Trap"
      activeLane.contains("trap", ignoreCase = true) -> "Trap"
      else -> "Custom"
    }
    SaveTemplateDialog(
      defaultTitle = "$activeLane Preset",
      defaultCategory = defaultCat,
      defaultBpmHint = defaultBpm,
      onDismiss = { showSaveTemplateModal = false },
      onSave = { title, category, bpmHint ->
        viewModel.saveCurrentAsTemplate(title = title, category = category, bpmHint = bpmHint, context = context)
        showSaveTemplateModal = false
      }
    )
  }

  if (showBlueprintPicker) {
    BlueprintLibraryPickerModal(
      onSelectBlueprint = { bp -> showBlueprintPicker = false; selectedBlueprintForCustomizer = bp },
      onDismiss = { showBlueprintPicker = false }
    )
  }

  selectedBlueprintForCustomizer?.let { bp ->
    val measuredBpm = audioAnalysis?.takeIf { it.isAudioMeasured }?.bpm?.toInt()
    val measuredKey = audioAnalysis?.takeIf { it.isAudioMeasured }?.keyName?.takeIf { !it.equals("Unread", ignoreCase = true) }
    BlueprintCustomizerSheet(
      blueprint = bp,
      measuredBpm = measuredBpm,
      measuredKey = measuredKey,
      initialDestination = BlueprintDestination.BUILD,
      onDismiss = { selectedBlueprintForCustomizer = null },
      onInsertBlueprint = { draft -> viewModel.applyCustomizedBlueprint(bp, draft, context); selectedBlueprintForCustomizer = null },
      onSaveAsPreset = { draft, customTitle -> viewModel.saveCustomizedBlueprintAsTemplate(bp, draft, customTitle, context) }
    )
  }

  if (showStructuresPicker) {
    StructuresPickerSheet(
      allStructures = unifiedStructures,
      favoriteStructureIds = favoriteStructureIds,
      currentJobType = jobType,
      onToggleFavorite = { viewModel.toggleFavoriteStructure(it, context) },
      onCopyStructure = { viewModel.copyToClipboard(context, "Structure · ${it.title}", it.text) },
      onApplyStructure = { item, syncMode -> viewModel.applyStructureFromPicker(item, syncMode, context); showStructuresPicker = false },
      onDismiss = { showStructuresPicker = false }
    )
  }

  if (showLocalExportSheet) {
    PromptExportSheet(
      viewModel = viewModel,
      initialSource = PromptExportSource.BUILD_BOXES,
      onSaveTxtFile = { suggestedFilename, formattedText ->
        pendingLocalExportFilename = suggestedFilename
        pendingLocalExportText = formattedText
        localExportTxtLauncher.launch(suggestedFilename)
      },
      onDismiss = { showLocalExportSheet = false }
    )
  }

  if (showSlotCustomizerModal) {
    SlotInjectCustomizerDialog(
      viewModel = viewModel,
      initialSlotIdx = customSlotIndex,
      onDismiss = { showSlotCustomizerModal = false },
      onInject = { idx, drum, sub808, texture, genre, append ->
        viewModel.injectCustomSlotTemplate(idx, drum, sub808, texture, genre, append, context)
        showSlotCustomizerModal = false
      }
    )
  }
}
