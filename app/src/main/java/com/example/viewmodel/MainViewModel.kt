package com.example.viewmodel

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.ai.AiBeatConsultation
import com.example.ai.AiConsultationUiState
import com.example.ai.GeminiBeatService
import com.example.ai.SearchGroundingUiState
import com.example.ai.TranscriptionTarget
import com.example.ai.TranscriptionUiState
import com.example.ai.configureAppCheck
import com.example.audio.AudioAnalysisResult
import com.example.audio.AudioAnalyzer
import com.example.audio.AudioRecorder
import com.example.audio.BeatIntensityCalculator
import com.example.audio.BeatMeterSnapshot
import com.example.audio.LoopRegion
import com.example.audio.PlaybackMath
import com.example.audio.StudioAudioPlayer
import com.example.audio.TapTempoState
import com.example.audio.TapTempoTracker
import com.example.data.db.AppDatabase
import com.example.data.model.*
import com.example.data.repository.CustomSequencerPresetRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.HistoryImportMode
import com.example.data.repository.HistorySchemaValidationResult
import com.example.data.repository.PromptBankRepository
import com.example.data.repository.PromptHistoryRepository
import com.example.data.repository.PromptSessionRepository
import com.example.data.repository.PromptTemplateRepository
import com.example.data.repository.StudioBackupManager
import com.example.data.repository.StudioPreferencesRepository
import com.example.data.repository.TakeRepository
import com.example.data.repository.UnifiedBackupValidationResult
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class StudioTab(val title: String) {
  ANALYZE("Analyze"),
  STYLES("Styles"),
  LIBRARY("Library"),
  BUILD("Build"),
  SIMPLE("Simple"),
  LANES("Lanes"),
  TAKES("Takes"),
  ADVISOR("Advisor"),
  TEMPLATE_PICKER("Templates"),
  SESSIONS("Sessions")
}

enum class RandomizeScope(val label: String) {
  FULL("Full Studio"),
  DRUMS_AND_EXCLUDE("Drums & Exclude"),
  SLIDERS_ONLY("Sliders Only"),
  TWIST_CURRENT_LANE("Twist Current Lane")
}

data class RandomizeLockOptions(
  val lockLane: Boolean = false,
  val lockExclude: Boolean = false,
  val lockSliders: Boolean = false,
  val bpmAwareMatching: Boolean = true
)

data class WorkspaceCleanupStats(
  val duplicateHistoryCount: Int,
  val artistTaintedFieldsCount: Int
)

data class EnvironmentStatus(
  val isOnline: Boolean,
  val isFirebaseReady: Boolean
)

data class ClipboardFeedbackState(
  val label: String,
  val charCount: Int,
  val timestampMs: Long = System.currentTimeMillis()
)

class MainViewModel(
  application: Application,
  private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : AndroidViewModel(application) {

  val bankRepo = PromptBankRepository(application)
  private val database = AppDatabase.getDatabase(application)
  val takeRepo = TakeRepository(database.takeDao())
  val favoriteRepo = FavoriteRepository(database.favoritePromptDao())
  val historyRepo = PromptHistoryRepository(database.promptHistoryDao())
  val promptTemplateRepo = PromptTemplateRepository(database.promptTemplateDao())
  val sessionRepo = PromptSessionRepository(database.promptSessionDao())
  val customSequencerPresetRepo = CustomSequencerPresetRepository(database.customSequencerPresetDao())
  val preferencesRepo = StudioPreferencesRepository(application)
  private val audioAnalyzer = AudioAnalyzer(application)
  private val audioRecorder = AudioRecorder()
  private val audioPlayer = StudioAudioPlayer(viewModelScope)
  private val geminiService = GeminiBeatService()

  internal var environmentStatusProvider: () -> EnvironmentStatus = { evaluateEnvironmentStatus() }

  private var analysisJob: Job? = null
  private var aiJob: Job? = null
  private var transcribeJob: Job? = null
  private var searchJob: Job? = null

  // Synced Waveform Playback & A-B Loop State
  val isPlayingAudio: StateFlow<Boolean> = audioPlayer.isPlaying
  val playbackProgress: StateFlow<Float> = audioPlayer.progress
  val playbackPositionMs: StateFlow<Long> = audioPlayer.positionMs
  val playbackDurationMs: StateFlow<Long> = audioPlayer.durationMs
  val hasPlayableAudio: StateFlow<Boolean> = audioPlayer.hasAudio
  val isLoopingAudio: StateFlow<Boolean> = audioPlayer.isLooping
  val isScrubbingAudio: StateFlow<Boolean> = audioPlayer.isScrubbing
  val loopRegion: StateFlow<LoopRegion> = audioPlayer.loopRegion

  private val _snapLoopToBeat = MutableStateFlow(false)
  val snapLoopToBeat: StateFlow<Boolean> = _snapLoopToBeat.asStateFlow()

  private val tapTempoTracker = TapTempoTracker()
  private val _tapTempoState = MutableStateFlow(TapTempoState())
  val tapTempoState: StateFlow<TapTempoState> = _tapTempoState.asStateFlow()

  // Studio Visualizer Preferences
  val visualizerSensitivity: StateFlow<Float> = preferencesRepo.visualizerSensitivity
  val peakHoldEnabled: StateFlow<Boolean> = preferencesRepo.peakHoldEnabled

  fun setVisualizerSensitivity(multiplier: Float) {
    preferencesRepo.setVisualizerSensitivity(multiplier)
  }

  fun resetVisualizerSensitivity() {
    preferencesRepo.resetVisualizerSensitivity()
  }

  fun setPeakHoldEnabled(enabled: Boolean) {
    preferencesRepo.setPeakHoldEnabled(enabled)
  }

  // Favorites System
  val allFavorites: StateFlow<List<FavoritePromptEntity>> = favoriteRepo.allFavorites
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val favoriteIds: StateFlow<Set<Long>> = favoriteRepo.favoriteIds
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

  val favoritesCount: StateFlow<Int> = favoriteRepo.favoritesCount
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  private val _lastDeletedFavorite = MutableStateFlow<FavoritePromptEntity?>(null)
  val lastDeletedFavorite: StateFlow<FavoritePromptEntity?> = _lastDeletedFavorite.asStateFlow()

  val favoriteStructureIds: StateFlow<Set<String>> = preferencesRepo.favoriteStructureIds
  val favoriteStyleIds: StateFlow<Set<String>> = preferencesRepo.favoriteStyleIds

  // Style Generator Search & Filter State
  private val _curatedSearchQuery = MutableStateFlow("")
  val curatedSearchQuery: StateFlow<String> = _curatedSearchQuery.asStateFlow()

  private val _curatedCategory = MutableStateFlow("All")
  val curatedCategory: StateFlow<String> = _curatedCategory.asStateFlow()

  // Room-backed Last 20 Generated Prompts History
  val recentPromptHistory: StateFlow<List<PromptHistoryEntity>> = historyRepo.recentPrompts
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val recentPrompts: StateFlow<List<String>> = historyRepo.recentPrompts
    .map { entries -> entries.map { it.prompt } }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  // Room-backed Categorized Suno Prompt Templates
  val promptTemplates: StateFlow<List<PromptTemplateEntity>> = promptTemplateRepo.allTemplates
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val templateCategories: StateFlow<List<String>> = promptTemplateRepo.categories
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _templateSearchQuery = MutableStateFlow(savedStateHandle.get<String>(KEY_TEMPLATE_QUERY) ?: "")
  val templateSearchQuery: StateFlow<String> = _templateSearchQuery.asStateFlow()

  private val _templateCategoryFilter = MutableStateFlow(savedStateHandle.get<String>(KEY_TEMPLATE_CATEGORY) ?: "All")
  val templateCategoryFilter: StateFlow<String> = _templateCategoryFilter.asStateFlow()

  private val _appliedTemplateId = MutableStateFlow<Long?>(null)
  val appliedTemplateId: StateFlow<Long?> = _appliedTemplateId.asStateFlow()

  // Feature 1: Genre & Style Template Picker State
  private val _templatePickerQuery = MutableStateFlow("")
  val templatePickerQuery: StateFlow<String> = _templatePickerQuery.asStateFlow()

  private val _templatePickerGenre = MutableStateFlow("All")
  val templatePickerGenre: StateFlow<String> = _templatePickerGenre.asStateFlow()

  private val _templatePickerLane = MutableStateFlow("All")
  val templatePickerLane: StateFlow<String> = _templatePickerLane.asStateFlow()

  private val _templatePickerMode = MutableStateFlow("All")
  val templatePickerMode: StateFlow<String> = _templatePickerMode.asStateFlow()

  private val _templatePickerTarget = MutableStateFlow(TemplateApplyTarget.BOTH)
  val templatePickerTarget: StateFlow<TemplateApplyTarget> = _templatePickerTarget.asStateFlow()

  private val _templatePickerUndoSnapshot = MutableStateFlow<TemplateWorkspaceUndoSnapshot?>(null)
  val templatePickerUndoSnapshot: StateFlow<TemplateWorkspaceUndoSnapshot?> = _templatePickerUndoSnapshot.asStateFlow()

  private val _lastAppliedGenreTemplateId = MutableStateFlow<String?>(null)
  val lastAppliedGenreTemplateId: StateFlow<String?> = _lastAppliedGenreTemplateId.asStateFlow()

  // Feature 2: Saved Prompt Sessions (Room Persistence)
  val savedSessions: StateFlow<List<PromptSessionEntity>> = sessionRepo.allSessions
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _sessionSearchQuery = MutableStateFlow("")
  val sessionSearchQuery: StateFlow<String> = _sessionSearchQuery.asStateFlow()

  private val _sessionModeFilter = MutableStateFlow("All")
  val sessionModeFilter: StateFlow<String> = _sessionModeFilter.asStateFlow()

  private val _activeSessionId = MutableStateFlow<Long?>(null)
  val activeSessionId: StateFlow<Long?> = _activeSessionId.asStateFlow()

  private val _lastDeletedSession = MutableStateFlow<PromptSessionEntity?>(null)
  val lastDeletedSession: StateFlow<PromptSessionEntity?> = _lastDeletedSession.asStateFlow()

  // Feature 3: Visual 16-Section Track Sequencer State
  private val _sequencerSections = MutableStateFlow(TrackSequencerEngine.default16Sections())
  val sequencerSections: StateFlow<List<TrackSequencerSection>> = _sequencerSections.asStateFlow()

  private val _selectedSequencerSectionId = MutableStateFlow("sec_01_intro")
  val selectedSequencerSectionId: StateFlow<String> = _selectedSequencerSectionId.asStateFlow()

  private val _sequencerLaneAssignments = MutableStateFlow<Map<SequencerLaneType, SequencerGenrePreset>>(emptyMap())
  val sequencerLaneAssignments: StateFlow<Map<SequencerLaneType, SequencerGenrePreset>> = _sequencerLaneAssignments.asStateFlow()

  private val _sequencerPresetUndoSnapshot = MutableStateFlow<SequencerPresetUndoSnapshot?>(null)
  val sequencerPresetUndoSnapshot: StateFlow<SequencerPresetUndoSnapshot?> = _sequencerPresetUndoSnapshot.asStateFlow()

  private val _sequencerPresetQuery = MutableStateFlow("")
  val sequencerPresetQuery: StateFlow<String> = _sequencerPresetQuery.asStateFlow()

  private val _sequencerPresetCategory = MutableStateFlow("All")
  val sequencerPresetCategory: StateFlow<String> = _sequencerPresetCategory.asStateFlow()

  val customSequencerPresets: StateFlow<List<SequencerGenrePreset>> = customSequencerPresetRepo.allCustomPresets
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allSequencerPresets: StateFlow<List<SequencerGenrePreset>> = customSequencerPresets
    .map { custom -> custom + SequencerPresetCatalog.PRESETS }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SequencerPresetCatalog.PRESETS)

  private val _lastDeletedCustomPreset = MutableStateFlow<CustomSequencerPresetEntity?>(null)
  val lastDeletedCustomPreset: StateFlow<CustomSequencerPresetEntity?> = _lastDeletedCustomPreset.asStateFlow()

  // Audio BPM/Key Sync & Batch Session Export State
  private val _syncedBpm = MutableStateFlow<Int?>(null)
  val syncedBpm: StateFlow<Int?> = _syncedBpm.asStateFlow()

  private val _syncedKey = MutableStateFlow<String?>(null)
  val syncedKey: StateFlow<String?> = _syncedKey.asStateFlow()

  private val _audioSyncUndoSnapshot = MutableStateFlow<AudioSyncUndoSnapshot?>(null)
  val audioSyncUndoSnapshot: StateFlow<AudioSyncUndoSnapshot?> = _audioSyncUndoSnapshot.asStateFlow()

  private val _batchSelectedSessionIds = MutableStateFlow<Set<Long>>(emptySet())
  val batchSelectedSessionIds: StateFlow<Set<Long>> = _batchSelectedSessionIds.asStateFlow()

  private val _clipboardFeedback = MutableStateFlow<ClipboardFeedbackState?>(null)
  val clipboardFeedback: StateFlow<ClipboardFeedbackState?> = _clipboardFeedback.asStateFlow()

  private var lastSlotTemplateIdx: Int = -1

  // Navigation
  private val _currentTab = MutableStateFlow(StudioTab.BUILD)
  val currentTab: StateFlow<StudioTab> = _currentTab.asStateFlow()

  // Studio Workflow State
  private val _jobType = MutableStateFlow(JobType.PRESERVE)
  val jobType: StateFlow<JobType> = _jobType.asStateFlow()

  private val _activeLane = MutableStateFlow("Trap")
  val activeLane: StateFlow<String> = _activeLane.asStateFlow()

  // 3-Box Build Prompts
  private val _stylePrompt = MutableStateFlow("")
  val stylePrompt: StateFlow<String> = _stylePrompt.asStateFlow()

  private val _lyricsMap = MutableStateFlow("")
  val lyricsMap: StateFlow<String> = _lyricsMap.asStateFlow()

  private val _excludeText = MutableStateFlow("")
  val excludeText: StateFlow<String> = _excludeText.asStateFlow()

  // Suno v6 Settings
  private val _variety = MutableStateFlow(0)
  val variety: StateFlow<Int> = _variety.asStateFlow()

  private val _weirdness = MutableStateFlow(25)
  val weirdness: StateFlow<Int> = _weirdness.asStateFlow()

  private val _styleInfluence = MutableStateFlow(70)
  val styleInfluence: StateFlow<Int> = _styleInfluence.asStateFlow()

  private val _audioInfluence = MutableStateFlow(80)
  val audioInfluence: StateFlow<Int> = _audioInfluence.asStateFlow()

  // Simple Mode Prompt
  private val _simplePrompt = MutableStateFlow("")
  val simplePrompt: StateFlow<String> = _simplePrompt.asStateFlow()

  // 41-Lane ProductionStudioGrid Audio Layer Organizer State
  private val _laneLayerStates = MutableStateFlow<List<StudioLaneLayerState>>(emptyList())
  val laneLayerStates: StateFlow<List<StudioLaneLayerState>> = _laneLayerStates.asStateFlow()

  // Audio Analysis & Live Recording
  private val _audioAnalysis = MutableStateFlow<AudioAnalysisResult?>(null)
  val audioAnalysis: StateFlow<AudioAnalysisResult?> = _audioAnalysis.asStateFlow()

  private val _isRecording = MutableStateFlow(false)
  val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

  private val _recordingPeak = MutableStateFlow(0f)
  val recordingPeak: StateFlow<Float> = _recordingPeak.asStateFlow()

  private val _recordingDb = MutableStateFlow(-60f)
  val recordingDb: StateFlow<Float> = _recordingDb.asStateFlow()

  private val rollingWaveformBuffer = FloatArray(80) { 0.05f }
  private val _liveWaveform = MutableStateFlow(FloatArray(80) { 0.05f })
  val liveWaveform: StateFlow<FloatArray> = _liveWaveform.asStateFlow()

  private val _isAnalyzing = MutableStateFlow(false)
  val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

  private val _aiConsultation = MutableStateFlow<AiBeatConsultation?>(null)
  val aiConsultation: StateFlow<AiBeatConsultation?> = _aiConsultation.asStateFlow()

  private val _aiConsultationState = MutableStateFlow<AiConsultationUiState>(AiConsultationUiState.Idle)
  val aiConsultationState: StateFlow<AiConsultationUiState> = _aiConsultationState.asStateFlow()

  private val _micTranscriptionState = MutableStateFlow<TranscriptionUiState>(TranscriptionUiState.Idle)
  val micTranscriptionState: StateFlow<TranscriptionUiState> = _micTranscriptionState.asStateFlow()

  private val _searchGroundingState = MutableStateFlow<SearchGroundingUiState>(SearchGroundingUiState.Idle)
  val searchGroundingState: StateFlow<SearchGroundingUiState> = _searchGroundingState.asStateFlow()

  private val _connectivityState = MutableStateFlow(GlobalConnectivityState())
  val connectivityState: StateFlow<GlobalConnectivityState> = _connectivityState.asStateFlow()

  private var lastAnalyzedWavBytes: ByteArray? = null
  private var lastTranscriptionWavBytes: ByteArray? = null
  private var lastTranscriptionTarget: TranscriptionTarget = TranscriptionTarget.ANALYZE_SAMPLE_WORDS
  private var lastSearchQuery: String = ""

  private var connectivityManagerRef: ConnectivityManager? = null
  private var networkCallback: ConnectivityManager.NetworkCallback? = null

  private val _complianceUndoSnapshot = MutableStateFlow<ComplianceSnapshot?>(null)
  val complianceUndoSnapshot: StateFlow<ComplianceSnapshot?> = _complianceUndoSnapshot.asStateFlow()

  private val _modeSwitchUndoSnapshot = MutableStateFlow<ComplianceSnapshot?>(null)
  val modeSwitchUndoSnapshot: StateFlow<ComplianceSnapshot?> = _modeSwitchUndoSnapshot.asStateFlow()

  private val _randomizeUndoSnapshot = MutableStateFlow<ComplianceSnapshot?>(null)
  val randomizeUndoSnapshot: StateFlow<ComplianceSnapshot?> = _randomizeUndoSnapshot.asStateFlow()

  private val _randomizeLocks = MutableStateFlow(RandomizeLockOptions())
  val randomizeLocks: StateFlow<RandomizeLockOptions> = _randomizeLocks.asStateFlow()

  private val _blueprintUndoSnapshot = MutableStateFlow<ComplianceSnapshot?>(null)
  val blueprintUndoSnapshot: StateFlow<ComplianceSnapshot?> = _blueprintUndoSnapshot.asStateFlow()

  private val _structureUndoSnapshot = MutableStateFlow<ComplianceSnapshot?>(null)
  val structureUndoSnapshot: StateFlow<ComplianceSnapshot?> = _structureUndoSnapshot.asStateFlow()

  // Library & Search Filters
  private val _libraryQuery = MutableStateFlow("")
  val libraryQuery: StateFlow<String> = _libraryQuery.asStateFlow()

  private val _libraryFilterTrack = MutableStateFlow("All")
  val libraryFilterTrack: StateFlow<String> = _libraryFilterTrack.asStateFlow()

  private val _libraryFilterLane = MutableStateFlow("All")
  val libraryFilterLane: StateFlow<String> = _libraryFilterLane.asStateFlow()

  // Takes & Persistence
  val takesList: StateFlow<List<TakeEntity>> = takeRepo.allTakes
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val bankLoadError: StateFlow<String?> = bankRepo.loadError
  val playbackError: StateFlow<String?> = audioPlayer.playbackError

  private val _audioError = MutableStateFlow<String?>(null)
  val audioError: StateFlow<String?> = _audioError.asStateFlow()

  private val _micPermissionDenied = MutableStateFlow(false)
  val micPermissionDenied: StateFlow<Boolean> = _micPermissionDenied.asStateFlow()

  private val _takeFilterResult = MutableStateFlow("ALL")
  val takeFilterResult: StateFlow<String> = _takeFilterResult.asStateFlow()

  // Suno Handoff Checklist Tracking (Steps 1..5) — declared before init so restoreFromSavedState() never sees null
  private val _handoffStepsDone = MutableStateFlow<Set<Int>>(emptySet())
  val handoffStepsDone: StateFlow<Set<Int>> = _handoffStepsDone.asStateFlow()

  private data class MeterSliderParams(
    val variety: Int,
    val weirdness: Int,
    val styleInfluence: Int,
    val audioInfluence: Int,
    val jobType: JobType
  )

  private data class MeterContentParams(
    val stylePrompt: String,
    val lyricsMap: String,
    val excludeText: String,
    val activeLane: String,
    val audioAnalysis: AudioAnalysisResult?
  )

  val beatMeterSnapshot: StateFlow<BeatMeterSnapshot> = combine(
    combine(_variety, _weirdness, _styleInfluence, _audioInfluence, _jobType) { v, w, s, a, j ->
      MeterSliderParams(v, w, s, a, j)
    },
    combine(_stylePrompt, _lyricsMap, _excludeText, _activeLane, _audioAnalysis) { sp, lm, ex, lane, aa ->
      MeterContentParams(sp, lm, ex, lane, aa)
    }
  ) { sliders, content ->
    BeatIntensityCalculator.compute(
      variety = sliders.variety,
      weirdness = sliders.weirdness,
      styleInfluence = sliders.styleInfluence,
      audioInfluence = sliders.audioInfluence,
      stylePrompt = content.stylePrompt,
      lyricsMap = content.lyricsMap,
      excludeText = content.excludeText,
      activeLane = content.activeLane,
      jobType = sliders.jobType,
      audioAnalysis = content.audioAnalysis
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = BeatIntensityCalculator.compute(
      variety = 0,
      weirdness = 25,
      styleInfluence = 70,
      audioInfluence = 80,
      stylePrompt = "",
      lyricsMap = "",
      excludeText = "",
      activeLane = "Trap",
      jobType = JobType.PRESERVE,
      audioAnalysis = null
    )
  )

  init {
    bankRepo.ensureLoaded()
    initializeLaneLayerStates()
    if (savedStateHandle.contains(KEY_JOB_TYPE)) {
      restoreFromSavedState()
    } else {
      resetToPreserveDefaults()
    }
    restorePersistedSequencerState()
    viewModelScope.launch(Dispatchers.IO) {
      promptTemplateRepo.ensureSeeded()
    }
    refreshConnectivityFromEnvironment()
    registerNetworkCallbackSafely()
  }

  fun retryPromptBankLoad() {
    bankRepo.retryLoad()
    if (bankRepo.isLoaded && _lyricsMap.value.isBlank()) {
      resetToPreserveDefaults()
    }
  }

  fun dismissAudioError() {
    _audioError.value = null
    audioPlayer.clearPlaybackError()
  }

  fun onMicrophonePermissionResult(granted: Boolean) {
    _micPermissionDenied.value = !granted
  }

  fun dismissMicPermissionDenied() {
    _micPermissionDenied.value = false
  }

  fun setTab(tab: StudioTab) {
    _currentTab.value = tab
    savedStateHandle[KEY_TAB] = tab.name
  }

  fun setJobType(job: JobType) {
    if (job != _jobType.value) {
      val modeLabel = if (job == JobType.PRESERVE) "Preserve (Extend)" else "Original (Create)"
      _modeSwitchUndoSnapshot.value = currentComplianceSnapshot().copy(
        fixSummary = "Switched to $modeLabel"
      )
    }
    _jobType.value = job
    savedStateHandle[KEY_JOB_TYPE] = job.value
    if (job == JobType.PRESERVE) {
      setVariety(0)
      setWeirdness(25)
      setStyleInfluence(70)
      setAudioInfluence(80)
      ensureLockLineInStyle()
    } else {
      setVariety(0)
      setWeirdness(20)
      setStyleInfluence(65)
      setAudioInfluence(0)
      removeLockLineFromStyle()
    }
    _lyricsMap.value = bankRepo.buildV6LyricsMap(_activeLane.value, job)
    savedStateHandle[KEY_LYRICS_MAP] = _lyricsMap.value
    updateSimplePrompt()
  }

  fun undoModeSwitch(context: Context? = null) {
    val prev = _modeSwitchUndoSnapshot.value ?: return
    applyComplianceSnapshot(prev)
    _modeSwitchUndoSnapshot.value = null
    if (context != null) {
      Toast.makeText(context, "Restored previous mode & prompts", Toast.LENGTH_SHORT).show()
    }
  }

  fun dismissModeSwitchUndo() {
    _modeSwitchUndoSnapshot.value = null
  }

  fun setLane(lane: String) {
    _activeLane.value = lane
    _appliedTemplateId.value = null
    savedStateHandle[KEY_LANE] = lane
    val drums = bankRepo.laneDrums(lane)
    val rawStyle = if (_jobType.value == JobType.PRESERVE) {
      "$LOCK_LINE. Add $lane drums underneath only ($drums), spice only, sample stays lead."
    } else {
      "$lane instrumental, $drums, high energy, crisp mix."
    }
    _stylePrompt.value = rawStyle.take(STYLE_LIMIT)
    savedStateHandle[KEY_STYLE_PROMPT] = _stylePrompt.value
    _lyricsMap.value = bankRepo.buildV6LyricsMap(lane, _jobType.value).take(LYRICS_LIMIT)
    savedStateHandle[KEY_LYRICS_MAP] = _lyricsMap.value
    updateSimplePrompt()
    resetHandoffSteps()
  }

  fun updateStylePrompt(text: String) {
    val clamped = text.take(STYLE_LIMIT)
    _stylePrompt.value = clamped
    _appliedTemplateId.value = null
    savedStateHandle[KEY_STYLE_PROMPT] = clamped
    resetHandoffSteps()
  }

  fun updateLyricsMap(text: String) {
    val clamped = text.take(LYRICS_LIMIT)
    _lyricsMap.value = clamped
    _appliedTemplateId.value = null
    savedStateHandle[KEY_LYRICS_MAP] = clamped
    resetHandoffSteps()
  }

  fun updateExcludeText(text: String) {
    val clamped = text.take(EXCLUDE_LIMIT)
    _excludeText.value = clamped
    _appliedTemplateId.value = null
    savedStateHandle[KEY_EXCLUDE_TEXT] = clamped
    resetHandoffSteps()
  }

  fun updateSimplePrompt(text: String? = null) {
    val nextPrompt = if (text != null) {
      text.take(SIMPLE_WORKING_LIMIT)
    } else {
      val lane = _activeLane.value
      val drums = bankRepo.laneDrums(lane)
      val raw = if (_jobType.value == JobType.PRESERVE) {
        """$LOCK_LINE. Turn this uploaded beat into a hard-hitting $lane canvas remix. Add $drums underneath only. Keep original sample and vocals 100% leading.
[Instrumental]
[Intro] (uploaded sample plays solo exactly as performed, canvas drums out)
[Verse 1] (canvas drums in only — $drums, sample untouched)
[Build-Up] (canvas riser and snare roll build into the hook)
[Chorus 1] (drop on bar 1 — canvas drums and 808 at peak spice weight, sample untouched)
[Breakdown] (all canvas drums out, sample plays solo untouched)
[Chorus 2] (heaviest canvas drop with full drum bounce)
[Outro] (canvas drums fade, sample plays out alone to a tape stop finish)
[End]"""
      } else {
        """High-energy $lane instrumental, $drums, heavy 808 bass, crisp percussion.
[Instrumental]
[Intro] (melodic hook establishes mood)
[Verse 1] (full drum groove enters — $drums)
[Build-Up] (snare roll builds, riser climbs)
[Chorus 1] (explosive drop, maximum drum and bass weight)
[Breakdown] (drums drop out, melody alone)
[Chorus 2] (final heaviest drop with full percussion)
[Outro] (drums fade to clean finish)
[End]"""
      }
      raw.take(SIMPLE_WORKING_LIMIT)
    }
    _simplePrompt.value = nextPrompt
    savedStateHandle[KEY_SIMPLE_PROMPT] = nextPrompt
  }

  fun sendSimplePromptToBuild(context: Context? = null) {
    val raw = _simplePrompt.value.trim()
    if (raw.isBlank()) return
    val firstTagIdx = raw.indexOf('[')
    val stylePart = (if (firstTagIdx > 0) raw.substring(0, firstTagIdx) else raw.lines().firstOrNull().orEmpty())
      .let { SunoComplianceAuditor.stripArtistNames(it) }
      .trim()
    val lyricsPart = if (firstTagIdx >= 0) raw.substring(firstTagIdx).trim() else ""

    val finalStyle = if (_jobType.value == JobType.PRESERVE && !stylePart.contains(LOCK_LINE)) {
      val prefix = "$LOCK_LINE. "
      val budget = (STYLE_LIMIT - prefix.length).coerceAtLeast(0)
      if (stylePart.isBlank()) "${prefix}Add ${_activeLane.value} drums underneath only."
      else "$prefix${stylePart.take(budget).trimEnd()}"
    } else {
      stylePart.ifBlank { "${_activeLane.value} instrumental" }.take(STYLE_LIMIT)
    }

    _stylePrompt.value = finalStyle
    savedStateHandle[KEY_STYLE_PROMPT] = finalStyle
    if (lyricsPart.isNotBlank()) {
      val normalizedLyrics = if (lyricsPart.endsWith("[End]")) {
        lyricsPart.take(LYRICS_LIMIT)
      } else {
        val body = lyricsPart.take((LYRICS_LIMIT - 6).coerceAtLeast(0)).trimEnd()
        "$body\n[End]"
      }
      _lyricsMap.value = normalizedLyrics
      savedStateHandle[KEY_LYRICS_MAP] = normalizedLyrics
    }
    _appliedTemplateId.value = null
    resetHandoffSteps()
    recordGeneratedPrompt(finalStyle, source = "Simple->Build", lane = _activeLane.value)
    setTab(StudioTab.BUILD)
    if (context != null) {
      Toast.makeText(context, "Loaded Simple prompt into Build boxes", Toast.LENGTH_SHORT).show()
    }
  }

  fun loadBuildToSimple(context: Context? = null) {
    val combined = buildString {
      val cleanStyle = _stylePrompt.value.trim()
      if (cleanStyle.isNotEmpty()) {
        append(cleanStyle)
      }
      val cleanLyrics = _lyricsMap.value.trim()
      if (cleanLyrics.isNotEmpty()) {
        if (isNotEmpty()) append("\n")
        append(cleanLyrics)
      }
    }.take(SIMPLE_WORKING_LIMIT)
    if (combined.isBlank()) return
    _simplePrompt.value = combined
    savedStateHandle[KEY_SIMPLE_PROMPT] = combined
    if (context != null) {
      Toast.makeText(context, "Synced current Build boxes into Simple Mode", Toast.LENGTH_SHORT).show()
    }
  }

  fun setVariety(v: Int) {
    val clamped = v.coerceIn(0, 100)
    _variety.value = clamped
    savedStateHandle[KEY_VARIETY] = clamped
  }

  fun setWeirdness(w: Int) {
    val clamped = w.coerceIn(0, 100)
    _weirdness.value = clamped
    savedStateHandle[KEY_WEIRDNESS] = clamped
  }

  fun setStyleInfluence(s: Int) {
    val clamped = s.coerceIn(0, 100)
    _styleInfluence.value = clamped
    savedStateHandle[KEY_STYLE_INFLUENCE] = clamped
  }

  fun setAudioInfluence(a: Int) {
    val clamped = a.coerceIn(0, 100)
    _audioInfluence.value = clamped
    savedStateHandle[KEY_AUDIO_INFLUENCE] = clamped
  }

  fun selectExcludeBank(name: String) {
    val bank = bankRepo.excludeBanks.find { it.name.equals(name, ignoreCase = true) }
    if (bank != null) {
      val clamped = bank.text.take(EXCLUDE_LIMIT)
      _excludeText.value = clamped
      _appliedTemplateId.value = null
      savedStateHandle[KEY_EXCLUDE_TEXT] = clamped
      resetHandoffSteps()
    }
  }

  fun previewSlotInjection(
    templateIndex: Int,
    customDrumMove: String = "",
    custom808Move: String = "",
    customTexture: String = "",
    customGenre: String = ""
  ): String {
    val templates = bankRepo.slotTemplates
    if (templates.isEmpty()) return _stylePrompt.value
    val safeIdx = templateIndex.coerceIn(0, templates.lastIndex)
    val tmpl = templates[safeIdx]
    val lane = customGenre.trim().ifBlank { _activeLane.value }
    val drums = customDrumMove.trim().ifBlank { bankRepo.laneDrums(lane) }
    val exp = bankRepo.expansionLanes.find { it.name.equals(lane, ignoreCase = true) }
    val fw = bankRepo.frameworks[lane]
    val default808 = exp?.bassProfile ?: when {
      lane.contains("drill", ignoreCase = true) -> "sliding 808 glides"
      lane.contains("boom", ignoreCase = true) || lane.contains("jazz", ignoreCase = true) -> "warm upright sub weight"
      else -> "tuned rolling 808 sub"
    }
    val move808 = custom808Move.trim().ifBlank { default808 }
    val defaultTexture = exp?.styleHint ?: fw?.signature ?: "analog warmth texture"
    val texture = customTexture.trim().ifBlank { defaultTexture }

    val replaced = tmpl.text
      .replace("[DRUM MOVE]", drums)
      .replace("[808 MOVE]", move808)
      .replace("[TEXTURE]", texture)
      .replace("[GENRE]", lane)
    return SunoComplianceAuditor.stripArtistNames(replaced).take(STYLE_LIMIT)
  }

  fun injectSlotTemplate(templateIndex: Int? = null, context: Context? = null) {
    val templates = bankRepo.slotTemplates
    if (templates.isEmpty()) return
    val pickedIdx = when {
      templateIndex != null && templateIndex in templates.indices -> templateIndex
      templates.size == 1 -> 0
      else -> (lastSlotTemplateIdx + 1) % templates.size
    }
    injectCustomSlotTemplate(
      templateIndex = pickedIdx,
      context = context
    )
  }

  fun injectCustomSlotTemplate(
    templateIndex: Int,
    customDrumMove: String = "",
    custom808Move: String = "",
    customTexture: String = "",
    customGenre: String = "",
    appendToStyle: Boolean = false,
    context: Context? = null
  ) {
    val templates = bankRepo.slotTemplates
    if (templates.isEmpty()) return
    val safeIdx = templateIndex.coerceIn(0, templates.lastIndex)
    lastSlotTemplateIdx = safeIdx
    val rendered = previewSlotInjection(safeIdx, customDrumMove, custom808Move, customTexture, customGenre)
    val lane = customGenre.trim().ifBlank { _activeLane.value }

    val nextPrompt = if (appendToStyle && _stylePrompt.value.isNotBlank()) {
      val currentBody = _stylePrompt.value.trimEnd('.', ' ')
      "$currentBody, $rendered"
    } else {
      rendered
    }
    _stylePrompt.value = SunoComplianceAuditor.stripArtistNames(nextPrompt).take(STYLE_LIMIT)
    if (_jobType.value == JobType.PRESERVE) ensureLockLineInStyle()
    _appliedTemplateId.value = null
    savedStateHandle[KEY_STYLE_PROMPT] = _stylePrompt.value
    updateSimplePrompt()
    resetHandoffSteps()
    recordGeneratedPrompt(_stylePrompt.value, source = "Slot Inject", lane = lane)
    if (context != null) {
      Toast.makeText(context, "Injected slot template #${safeIdx + 1} ($lane)", Toast.LENGTH_SHORT).show()
    }
  }

  fun setRandomizeLocks(locks: RandomizeLockOptions) {
    _randomizeLocks.value = locks
  }

  fun undoLastRandomize(context: Context? = null) {
    val prev = _randomizeUndoSnapshot.value ?: return
    applyComplianceSnapshot(prev)
    _randomizeUndoSnapshot.value = null
    if (context != null) {
      Toast.makeText(context, "Restored pre-randomize studio state", Toast.LENGTH_SHORT).show()
    }
  }

  fun randomizeAll(scope: RandomizeScope = RandomizeScope.FULL, context: Context? = null) {
    _randomizeUndoSnapshot.value = currentComplianceSnapshot().copy(fixSummary = "Pre-Randomize Snapshot")
    val locks = _randomizeLocks.value
    val lanePool = bankRepo.allLanes.ifEmpty { bankRepo.expansionLanes.map { it.name } }
    val measuredBpm = _audioAnalysis.value?.takeIf { it.isAudioMeasured }?.bpm
    val matchedPool = if (locks.bpmAwareMatching && measuredBpm != null && measuredBpm > 0.0) {
      bankRepo.rankLanesForBpm(measuredBpm, limit = 8).map { it.profile.lane }.ifEmpty { lanePool }
    } else {
      lanePool
    }

    val shouldChangeLane = scope == RandomizeScope.FULL && !locks.lockLane
    val lane = if (shouldChangeLane && matchedPool.size > 1) {
      matchedPool.filter { it != _activeLane.value }.random()
    } else if (shouldChangeLane) {
      matchedPool.firstOrNull() ?: _activeLane.value
    } else {
      _activeLane.value
    }

    if (shouldChangeLane) {
      _activeLane.value = lane
      savedStateHandle[KEY_LANE] = lane
    }

    if (scope == RandomizeScope.TWIST_CURRENT_LANE && bankRepo.slotTemplates.isNotEmpty()) {
      val pickedIdx = Random.nextInt(bankRepo.slotTemplates.size)
      lastSlotTemplateIdx = pickedIdx
      val rendered = previewSlotInjection(pickedIdx)
      _stylePrompt.value = SunoComplianceAuditor.stripArtistNames(rendered).take(STYLE_LIMIT)
      if (_jobType.value == JobType.PRESERVE) ensureLockLineInStyle()
      savedStateHandle[KEY_STYLE_PROMPT] = _stylePrompt.value
    } else if (scope == RandomizeScope.FULL || scope == RandomizeScope.DRUMS_AND_EXCLUDE) {
      val drums = bankRepo.laneDrums(lane)
      val exp = bankRepo.expansionLanes.find { it.name.equals(lane, ignoreCase = true) }
      val sig = bankRepo.frameworks[lane]?.signature ?: exp?.styleHint ?: "crisp stereo punch"
      val nextStyle = if (_jobType.value == JobType.PRESERVE) {
        "$LOCK_LINE. Add $lane drums underneath only ($drums, $sig), spice only, sample stays lead."
      } else {
        "$lane instrumental, $drums, $sig, crisp modern mix."
      }
      _stylePrompt.value = SunoComplianceAuditor.stripArtistNames(nextStyle).take(STYLE_LIMIT)
      savedStateHandle[KEY_STYLE_PROMPT] = _stylePrompt.value
      if (!locks.lockExclude && bankRepo.excludeBanks.isNotEmpty()) {
        val nextExclude = bankRepo.excludeBanks
          .filter { it.text != _excludeText.value || bankRepo.excludeBanks.size == 1 }
          .random().text.take(EXCLUDE_LIMIT)
        _excludeText.value = nextExclude
        savedStateHandle[KEY_EXCLUDE_TEXT] = nextExclude
      }
    }

    if (scope == RandomizeScope.FULL || scope == RandomizeScope.TWIST_CURRENT_LANE) {
      _lyricsMap.value = bankRepo.buildV6LyricsMap(lane, _jobType.value).take(LYRICS_LIMIT)
      savedStateHandle[KEY_LYRICS_MAP] = _lyricsMap.value
    }

    if (!locks.lockSliders && (scope == RandomizeScope.FULL || scope == RandomizeScope.SLIDERS_ONLY)) {
      if (_jobType.value == JobType.PRESERVE) {
        setAudioInfluence(Random.nextInt(75, 86))
        setWeirdness(Random.nextInt(20, 31))
        setStyleInfluence(Random.nextInt(65, 76))
        setVariety(0)
      } else {
        setAudioInfluence(0)
        setWeirdness(Random.nextInt(15, 28))
        setStyleInfluence(Random.nextInt(60, 74))
        setVariety(0)
      }
    }

    _appliedTemplateId.value = null
    updateSimplePrompt()
    resetHandoffSteps()
    recordGeneratedPrompt(_stylePrompt.value, source = "Randomize", lane = lane)
    if (context != null) {
      Toast.makeText(context, "Randomized ${scope.label}: $lane", Toast.LENGTH_SHORT).show()
    }
  }

  private fun ensureLockLineInStyle() {
    if (!_stylePrompt.value.contains(LOCK_LINE)) {
      val currentBody = _stylePrompt.value.trimStart()
      _stylePrompt.value = if (currentBody.isBlank()) {
        "$LOCK_LINE. Add ${_activeLane.value} drums underneath only."
      } else {
        val prefix = "$LOCK_LINE. "
        val budget = (STYLE_LIMIT - prefix.length).coerceAtLeast(0)
        val clippedBody = if (currentBody.length <= budget) currentBody else currentBody.take(budget).trimEnd()
        if (clippedBody.isEmpty()) LOCK_LINE else "$prefix$clippedBody"
      }
      savedStateHandle[KEY_STYLE_PROMPT] = _stylePrompt.value
    } else if (_stylePrompt.value.length > STYLE_LIMIT) {
      _stylePrompt.value = _stylePrompt.value.take(STYLE_LIMIT)
      savedStateHandle[KEY_STYLE_PROMPT] = _stylePrompt.value
    }
  }

  private fun removeLockLineFromStyle() {
    _stylePrompt.value = _stylePrompt.value
      .replace("$LOCK_LINE. ", "")
      .replace(LOCK_LINE, "")
      .trim()
      .take(STYLE_LIMIT)
    savedStateHandle[KEY_STYLE_PROMPT] = _stylePrompt.value
  }

  fun resetSlidersForCurrentJob(context: Context? = null) {
    if (_jobType.value == JobType.PRESERVE) {
      setVariety(0)
      setWeirdness(25)
      setStyleInfluence(70)
      setAudioInfluence(80)
    } else {
      setVariety(0)
      setWeirdness(20)
      setStyleInfluence(65)
      setAudioInfluence(0)
    }
    resetHandoffSteps()
    persistAllCoreState()
    if (context != null) {
      val modeName = if (_jobType.value == JobType.PRESERVE) "Preserve" else "Original"
      Toast.makeText(context, "Calibrated sliders for $modeName mode", Toast.LENGTH_SHORT).show()
    }
  }

  fun resetToPreserveDefaults() {
    _jobType.value = JobType.PRESERVE
    _activeLane.value = "Trap"
    _appliedTemplateId.value = null
    val drums = bankRepo.laneDrums("Trap")
    _stylePrompt.value = "$LOCK_LINE. Add Trap drums underneath only ($drums), spice only, sample stays lead.".take(STYLE_LIMIT)
    _lyricsMap.value = bankRepo.buildV6LyricsMap("Trap", JobType.PRESERVE).take(LYRICS_LIMIT)
    if (bankRepo.excludeBanks.isNotEmpty()) {
      _excludeText.value = bankRepo.excludeBanks[0].text.take(EXCLUDE_LIMIT)
    }
    _variety.value = 0
    _weirdness.value = 25
    _styleInfluence.value = 70
    _audioInfluence.value = 80
    updateSimplePrompt()
    persistAllCoreState()
  }

  // Audio Actions
  fun startRecording() {
    if (_isRecording.value) return
    _audioError.value = null
    _micPermissionDenied.value = false
    analysisJob?.cancel()
    aiJob?.cancel()
    audioPlayer.stop()
    val started = audioRecorder.startRecording { peak, db ->
      _recordingPeak.value = peak
      _recordingDb.value = db
    }
    if (!started) {
      _audioError.value = "Unable to access microphone. Check audio permissions or close other recording apps."
      return
    }
    _isRecording.value = true
    rollingWaveformBuffer.fill(0.05f)
    _liveWaveform.value = rollingWaveformBuffer.copyOf()
    analysisJob = viewModelScope.launch {
      try {
        val samples = audioRecorder.recordAudio(maxDurationSec = 15) { peak, db, blockPeaks ->
          _recordingPeak.value = peak
          _recordingDb.value = db
          val shift = blockPeaks.size.coerceAtMost(rollingWaveformBuffer.size)
          if (shift > 0) {
            val remaining = rollingWaveformBuffer.size - shift
            if (remaining > 0) {
              System.arraycopy(rollingWaveformBuffer, shift, rollingWaveformBuffer, 0, remaining)
            }
            for (k in 0 until shift) {
              rollingWaveformBuffer[remaining + k] = blockPeaks[k].coerceIn(0.04f, 1f)
            }
            _liveWaveform.value = rollingWaveformBuffer.copyOf()
          }
        }
        _isRecording.value = false
        if (samples.isNotEmpty()) {
          audioPlayer.loadPcm(samples, 44100)
          _isAnalyzing.value = true
          val result = audioAnalyzer.analyzeRecordedSamples("Live Mic Recording", samples)
          _audioAnalysis.value = result
          val wavBytes = audioAnalyzer.encodeWav16KhzMono(samples, 44100, maxSeconds = 15)
          lastAnalyzedWavBytes = wavBytes
          _isAnalyzing.value = false
          val analyzedPrompt = if (_jobType.value == JobType.PRESERVE) result.promptPreserve else result.promptOriginal
          recordGeneratedPrompt(
            prompt = analyzedPrompt,
            source = "Analyze",
            lane = result.suggestedLane,
            bpm = result.bpm?.toInt()
          )
          aiJob = launch {
            runAiBeatConsultation(result, wavBytes)
          }
        } else {
          _audioError.value = "No audio frames were captured from the microphone."
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _audioError.value = e.localizedMessage ?: "Audio recording analysis failed."
      } finally {
        _isRecording.value = false
        _isAnalyzing.value = false
      }
    }
  }

  fun stopRecording() {
    audioRecorder.stopRecording()
    _isRecording.value = false
  }

  fun analyzeFile(uri: Uri, fileName: String) {
    if (uri == Uri.EMPTY) {
      _audioError.value = "No valid audio file URI was provided."
      return
    }
    _audioError.value = null
    analysisJob?.cancel()
    aiJob?.cancel()
    analysisJob = viewModelScope.launch {
      audioPlayer.stop()
      _isAnalyzing.value = true
      try {
        val analyzedClip = audioAnalyzer.analyzeAudioUriWithClip(uri, fileName)
        val result = analyzedClip.result
        _audioAnalysis.value = result
        lastAnalyzedWavBytes = analyzedClip.multimodalWavBytes
        if (!result.isAudioMeasured) {
          _audioError.value = result.analysisNote ?: "Could not decode readable PCM audio from $fileName."
          _aiConsultationState.value = AiConsultationUiState.Idle
          _isAnalyzing.value = false
          return@launch
        }
        val fallbackMs = (result.durationSec * 1000.0).toLong().coerceAtLeast(1000L)
        audioPlayer.loadUri(getApplication(), uri, fallbackMs)
        _isAnalyzing.value = false
        val analyzedPrompt = if (_jobType.value == JobType.PRESERVE) result.promptPreserve else result.promptOriginal
        recordGeneratedPrompt(
          prompt = analyzedPrompt,
          source = "Analyze",
          lane = result.suggestedLane,
          bpm = result.bpm?.toInt()
        )
        aiJob = launch {
          runAiBeatConsultation(result, analyzedClip.multimodalWavBytes)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _audioError.value = e.localizedMessage ?: "Could not decode selected audio file."
      } finally {
        _isAnalyzing.value = false
      }
    }
  }

  fun retryAiConsultation() {
    val result = _audioAnalysis.value ?: return
    aiJob?.cancel()
    aiJob = viewModelScope.launch {
      runAiBeatConsultation(result, lastAnalyzedWavBytes)
    }
  }

  private suspend fun runAiBeatConsultation(result: AudioAnalysisResult, wavBytes: ByteArray?) {
    val env = environmentStatusProvider()
    if (!env.isOnline) {
      recordOfflineOrFirebasePreflightFailure(env, FailedCloudRequestType.BEAT_CONSULTATION)
      _aiConsultationState.value = AiConsultationUiState.Error(
        message = "Offline — reconnect to consult Cloud AI. Local DSP, 41 lanes, and Prompt Builder still work offline.",
        canRetry = true
      )
      return
    }
    if (!env.isFirebaseReady) {
      recordOfflineOrFirebasePreflightFailure(env, FailedCloudRequestType.BEAT_CONSULTATION)
      _aiConsultationState.value = AiConsultationUiState.Error(
        message = "Firebase AI service unavailable. Verify configuration and tap Retry.",
        canRetry = true
      )
      return
    }

    _aiConsultationState.value = AiConsultationUiState.Loading(
      if (wavBytes != null && wavBytes.isNotEmpty()) {
        "Listening to audio & consulting Gemini 3.8 Flash + Search Grounding..."
      } else {
        "Analyzing DSP metrics with Gemini 3.8 Flash + Search Grounding..."
      }
    )
    try {
      val consultation = coroutineScope {
        val coreDeferred = async {
          geminiService.consultBeatAnalyst(
            analysis = result,
            jobType = _jobType.value.value,
            audioBytes = wavBytes
          )
        }
        val groundedDeferred = async {
          try {
            geminiService.fetchGroundedBeatContext(result, _jobType.value.value)
          } catch (e: CancellationException) {
            throw e
          } catch (_: Exception) {
            null
          }
        }
        val core = coreDeferred.await()
        val grounded = groundedDeferred.await()
        if (grounded != null) {
          core.copy(
            searchGroundingSummary = grounded.answer.take(260),
            groundedSources = grounded.sources,
            groundedQueries = grounded.webSearchQueries
          )
        } else {
          core
        }
      }
      markCloudServicesHealthy()
      _aiConsultation.value = consultation
      _aiConsultationState.value = AiConsultationUiState.Success(consultation)

      if ((consultation.vocalConfidence == "Clear" || consultation.vocalConfidence == "Fragment") &&
        _audioAnalysis.value?.sampleWordsText == null
      ) {
        val current = _audioAnalysis.value
        if (current != null && !consultation.heardVocalText.contains("No intelligible", ignoreCase = true)) {
          _audioAnalysis.value = current.copy(
            sampleWordsText = consultation.heardVocalText.take(120),
            sampleWordsKind = if (consultation.vocalConfidence == "Clear") "Heard clearly" else "Fragment only"
          )
        }
      }

      val analyzedPrompt = if (_jobType.value == JobType.PRESERVE) result.promptPreserve else result.promptOriginal
      consultation.suggestions.firstOrNull()?.let { firstSug ->
        if (firstSug.prompt != analyzedPrompt) {
          recordGeneratedPrompt(
            prompt = firstSug.prompt,
            source = "Analyze",
            lane = result.suggestedLane,
            bpm = result.bpm?.toInt()
          )
        }
      }
    } catch (e: TimeoutCancellationException) {
      classifyAndRecordCloudFailure(e, FailedCloudRequestType.BEAT_CONSULTATION)
      _aiConsultationState.value = AiConsultationUiState.Error(
        message = "Gemini consultation timed out after 60 seconds. Please retry.",
        canRetry = true
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      classifyAndRecordCloudFailure(e, FailedCloudRequestType.BEAT_CONSULTATION)
      _aiConsultationState.value = AiConsultationUiState.Error(
        message = e.localizedMessage ?: "Firebase AI Logic request failed. Verify network/App Check and retry.",
        canRetry = true
      )
    }
  }

  fun startMicTranscription(target: TranscriptionTarget) {
    if (_isRecording.value) return
    _audioError.value = null
    _micPermissionDenied.value = false
    transcribeJob?.cancel()
    audioPlayer.stop()
    val started = audioRecorder.startRecording { peak, db ->
      _recordingPeak.value = peak
      _recordingDb.value = db
      _micTranscriptionState.value = TranscriptionUiState.Recording(target, db)
    }
    if (!started) {
      _micTranscriptionState.value = TranscriptionUiState.Error(
        message = "Microphone unavailable or permission denied.",
        target = target,
        canRetry = false
      )
      return
    }
    _isRecording.value = true
    lastTranscriptionTarget = target
    _micTranscriptionState.value = TranscriptionUiState.Recording(target, -60f)

    transcribeJob = viewModelScope.launch {
      try {
        val samples = audioRecorder.recordAudio(maxDurationSec = 12) { peak, db, _ ->
          _recordingPeak.value = peak
          _recordingDb.value = db
          _micTranscriptionState.value = TranscriptionUiState.Recording(target, db)
        }
        _isRecording.value = false
        if (samples.isEmpty()) {
          _micTranscriptionState.value = TranscriptionUiState.Error(
            message = "No audio captured from microphone.",
            target = target,
            canRetry = true
          )
          return@launch
        }
        val wavBytes = audioAnalyzer.encodeWav16KhzMono(samples, 44100, maxSeconds = 12)
        lastTranscriptionWavBytes = wavBytes
        executeTranscription(wavBytes, target)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _micTranscriptionState.value = TranscriptionUiState.Error(
          message = e.localizedMessage ?: "Microphone capture failed.",
          target = target,
          canRetry = true
        )
      } finally {
        _isRecording.value = false
      }
    }
  }

  fun stopMicTranscription() {
    audioRecorder.stopRecording()
    _isRecording.value = false
  }

  fun retryLastTranscription() {
    val wavBytes = lastTranscriptionWavBytes ?: return
    val target = lastTranscriptionTarget
    transcribeJob?.cancel()
    transcribeJob = viewModelScope.launch {
      executeTranscription(wavBytes, target)
    }
  }

  fun dismissTranscriptionState() {
    if (!_isRecording.value) {
      _micTranscriptionState.value = TranscriptionUiState.Idle
    }
  }

  private suspend fun executeTranscription(wavBytes: ByteArray, target: TranscriptionTarget) {
    val env = environmentStatusProvider()
    if (!env.isOnline) {
      recordOfflineOrFirebasePreflightFailure(env, FailedCloudRequestType.MIC_TRANSCRIPTION)
      _micTranscriptionState.value = TranscriptionUiState.Error(
        message = "Offline — reconnect to transcribe audio with Gemini. Saved audio is kept for Retry.",
        target = target,
        canRetry = true
      )
      return
    }
    if (!env.isFirebaseReady) {
      recordOfflineOrFirebasePreflightFailure(env, FailedCloudRequestType.MIC_TRANSCRIPTION)
      _micTranscriptionState.value = TranscriptionUiState.Error(
        message = "Firebase AI service unavailable. Tap Retry when configured.",
        target = target,
        canRetry = true
      )
      return
    }

    _micTranscriptionState.value = TranscriptionUiState.Transcribing(target)
    try {
      val transcript = geminiService.transcribeMicrophoneAudio(wavBytes, target)
      markCloudServicesHealthy()
      _micTranscriptionState.value = TranscriptionUiState.Success(transcript, target)
      if (target == TranscriptionTarget.ANALYZE_SAMPLE_WORDS &&
        !transcript.contains("No intelligible", ignoreCase = true)
      ) {
        val kind = if (transcript.length > 18) "Heard clearly" else "Fragment only"
        setSampleWords(transcript.take(120), kind)
      }
    } catch (e: TimeoutCancellationException) {
      classifyAndRecordCloudFailure(e, FailedCloudRequestType.MIC_TRANSCRIPTION)
      _micTranscriptionState.value = TranscriptionUiState.Error(
        message = "gemini-3.5-transcribe timed out after 60s. Tap Retry.",
        target = target,
        canRetry = true
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      classifyAndRecordCloudFailure(e, FailedCloudRequestType.MIC_TRANSCRIPTION)
      _micTranscriptionState.value = TranscriptionUiState.Error(
        message = e.localizedMessage ?: "Audio transcription failed.",
        target = target,
        canRetry = true
      )
    }
  }

  fun applyTranscriptToLyrics(
    transcript: String,
    sectionTag: String = "Hook (Dictated)",
    replaceExisting: Boolean = false,
    context: Context? = null
  ) {
    val clean = transcript.trim()
    if (clean.isEmpty()) return
    val cleanTag = sectionTag.trim().trimStart('[').trimEnd(']').ifEmpty { "Hook (Dictated)" }
    val baseBody = if (replaceExisting) {
      ""
    } else {
      val current = _lyricsMap.value.trimEnd()
      if (current.endsWith("[End]")) current.removeSuffix("[End]").trimEnd() else current
    }
    val insertionLine = "[$cleanTag] $clean"
    val suffix = "\n[End]"
    val bodyBudget = (LYRICS_LIMIT - suffix.length).coerceAtLeast(0)
    val combinedBody = buildString {
      if (baseBody.isNotBlank()) {
        append(baseBody)
        append("\n")
      }
      append(insertionLine)
    }.take(bodyBudget).trimEnd()
    val finalMap = if (combinedBody.isBlank()) "[End]" else "$combinedBody$suffix"
    updateLyricsMap(finalMap)
    if (context != null) {
      val verb = if (replaceExisting) "Replaced" else "Inserted"
      Toast.makeText(context, "$verb [$cleanTag] in Lyrics Box", Toast.LENGTH_SHORT).show()
    }
  }

  fun applyTranscriptToStyle(
    transcript: String,
    replaceExisting: Boolean = false,
    context: Context? = null
  ) {
    val clean = SunoComplianceAuditor.stripArtistNames(transcript.trim())
    if (clean.isEmpty()) return
    val current = if (replaceExisting) "" else _stylePrompt.value.trim()
    val combined = if (current.isBlank()) clean else "$current, $clean"
    val finalStyle = if (_jobType.value == JobType.PRESERVE && !combined.contains(LOCK_LINE)) {
      val prefix = "$LOCK_LINE. "
      val budget = (STYLE_LIMIT - prefix.length).coerceAtLeast(0)
      val body = if (combined.length <= budget) combined else combined.take(budget).trimEnd()
      if (body.isEmpty()) LOCK_LINE else "$prefix$body"
    } else {
      combined.take(STYLE_LIMIT)
    }
    updateStylePrompt(finalStyle)
    recordGeneratedPrompt(finalStyle, source = "Dictate Style", lane = _activeLane.value)
    if (context != null) {
      Toast.makeText(context, "Updated Style Prompt from dictation", Toast.LENGTH_SHORT).show()
    }
  }

  fun searchSunoKnowledge(query: String) {
    val clean = query.trim()
    if (clean.isEmpty()) return
    lastSearchQuery = clean
    searchJob?.cancel()
    val env = environmentStatusProvider()
    if (!env.isOnline) {
      recordOfflineOrFirebasePreflightFailure(env, FailedCloudRequestType.SEARCH_GROUNDING)
      _searchGroundingState.value = SearchGroundingUiState.Error(
        message = "Offline — reconnect to run Google Search Grounding, then tap Retry.",
        query = clean
      )
      return
    }
    if (!env.isFirebaseReady) {
      recordOfflineOrFirebasePreflightFailure(env, FailedCloudRequestType.SEARCH_GROUNDING)
      _searchGroundingState.value = SearchGroundingUiState.Error(
        message = "Firebase AI service unavailable. Tap Retry when configured.",
        query = clean
      )
      return
    }

    searchJob = viewModelScope.launch {
      _searchGroundingState.value = SearchGroundingUiState.Loading(clean)
      try {
        val result = geminiService.researchWithGoogleSearch(clean)
        markCloudServicesHealthy()
        _searchGroundingState.value = SearchGroundingUiState.Success(result)
      } catch (e: TimeoutCancellationException) {
        classifyAndRecordCloudFailure(e, FailedCloudRequestType.SEARCH_GROUNDING)
        _searchGroundingState.value = SearchGroundingUiState.Error(
          message = "Search grounding timed out after 60s. Tap Retry.",
          query = clean
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        classifyAndRecordCloudFailure(e, FailedCloudRequestType.SEARCH_GROUNDING)
        _searchGroundingState.value = SearchGroundingUiState.Error(
          message = e.localizedMessage ?: "Google Search grounding request failed.",
          query = clean
        )
      }
    }
  }

  fun clearSearchGrounding() {
    searchJob?.cancel()
    _searchGroundingState.value = SearchGroundingUiState.Idle
  }

  fun currentComplianceSnapshot(): ComplianceSnapshot {
    return ComplianceSnapshot(
      jobType = _jobType.value,
      stylePrompt = _stylePrompt.value,
      lyricsMap = _lyricsMap.value,
      excludeText = _excludeText.value,
      variety = _variety.value,
      weirdness = _weirdness.value,
      styleInfluence = _styleInfluence.value,
      audioInfluence = _audioInfluence.value
    )
  }

  fun autoFixComplianceRule(ruleId: ComplianceRuleId, context: Context? = null) {
    val before = currentComplianceSnapshot()
    val fixed = SunoComplianceAuditor.autoFixRule(ruleId, before, _activeLane.value)
    if (fixed == before) return
    val undoWithSummary = before.copy(fixSummary = fixed.fixSummary)
    _complianceUndoSnapshot.value = undoWithSummary
    savedStateHandle[KEY_COMPLIANCE_UNDO] = undoWithSummary.toJson()
    applyComplianceSnapshot(fixed)
    if (context != null && fixed.fixSummary.isNotBlank()) {
      Toast.makeText(context, fixed.fixSummary, Toast.LENGTH_SHORT).show()
    }
  }

  fun autoFixAllCompliance(context: Context? = null) {
    val before = currentComplianceSnapshot()
    val fixed = SunoComplianceAuditor.autoFixAll(before, _activeLane.value)
    if (fixed == before) return
    val undoWithSummary = before.copy(fixSummary = fixed.fixSummary)
    _complianceUndoSnapshot.value = undoWithSummary
    savedStateHandle[KEY_COMPLIANCE_UNDO] = undoWithSummary.toJson()
    applyComplianceSnapshot(fixed)
    if (context != null && fixed.fixSummary.isNotBlank()) {
      Toast.makeText(context, fixed.fixSummary, Toast.LENGTH_SHORT).show()
    }
  }

  fun undoLastComplianceFix(context: Context? = null) {
    val prev = _complianceUndoSnapshot.value ?: return
    applyComplianceSnapshot(prev)
    _complianceUndoSnapshot.value = null
    savedStateHandle.remove<String>(KEY_COMPLIANCE_UNDO)
    if (context != null) {
      Toast.makeText(context, "Reverted compliance auto-fix", Toast.LENGTH_SHORT).show()
    }
  }

  fun dismissComplianceUndo() {
    _complianceUndoSnapshot.value = null
    savedStateHandle.remove<String>(KEY_COMPLIANCE_UNDO)
  }

  private fun applyComplianceSnapshot(snapshot: ComplianceSnapshot) {
    _jobType.value = snapshot.jobType
    _stylePrompt.value = snapshot.stylePrompt
    _lyricsMap.value = snapshot.lyricsMap
    _excludeText.value = snapshot.excludeText
    _variety.value = snapshot.variety
    _weirdness.value = snapshot.weirdness
    _styleInfluence.value = snapshot.styleInfluence
    _audioInfluence.value = snapshot.audioInfluence
    updateSimplePrompt()
    resetHandoffSteps()
    persistAllCoreState()
  }

  fun loadTakeIntoBuild(take: TakeEntity, context: Context? = null) {
    val resolvedJobType = JobType.fromString(take.jobType)
    _jobType.value = resolvedJobType
    if (take.lane.isNotBlank() && bankRepo.allLanes.contains(take.lane)) {
      _activeLane.value = take.lane
    }
    _stylePrompt.value = take.style.take(STYLE_LIMIT)
    _excludeText.value = take.excludeText.take(EXCLUDE_LIMIT)
    _lyricsMap.value = take.lyrics.ifBlank { bankRepo.buildV6LyricsMap(_activeLane.value, resolvedJobType) }.take(LYRICS_LIMIT)
    if (resolvedJobType == JobType.PRESERVE) {
      _variety.value = 0
      _audioInfluence.value = 80
    } else {
      _variety.value = 0
      _audioInfluence.value = 0
    }
    updateSimplePrompt()
    resetHandoffSteps()
    setTab(StudioTab.BUILD)
    persistAllCoreState()
    if (context != null) {
      Toast.makeText(context, "Loaded take '${take.name}' into Build", Toast.LENGTH_SHORT).show()
    }
  }

  fun togglePlayPauseAudio() {
    if (_isRecording.value) return
    audioPlayer.togglePlayPause()
  }

  fun stopAudioPlayback() {
    audioPlayer.stop()
  }

  fun seekAudioToFraction(fraction: Float) {
    if (_isRecording.value) return
    audioPlayer.seekToFraction(fraction)
  }

  fun beginAudioScrub(initialFraction: Float) {
    if (_isRecording.value) return
    audioPlayer.beginScrub(initialFraction)
  }

  fun previewAudioScrub(fraction: Float) {
    if (_isRecording.value) return
    audioPlayer.previewScrub(fraction)
  }

  fun endAudioScrub(fraction: Float) {
    if (_isRecording.value) return
    audioPlayer.endScrub(fraction)
  }

  fun toggleAudioLoop() {
    audioPlayer.toggleLoop()
  }

  fun setLoopStartFraction(fraction: Float) {
    val bpm = if (_snapLoopToBeat.value) _audioAnalysis.value?.takeIf { it.isAudioMeasured }?.bpm else null
    val resolved = PlaybackMath.snapFractionToBeatGrid(fraction, playbackDurationMs.value, bpm)
    audioPlayer.setLoopStartFraction(resolved)
  }

  fun setLoopEndFraction(fraction: Float) {
    val bpm = if (_snapLoopToBeat.value) _audioAnalysis.value?.takeIf { it.isAudioMeasured }?.bpm else null
    val resolved = PlaybackMath.snapFractionToBeatGrid(fraction, playbackDurationMs.value, bpm)
    audioPlayer.setLoopEndFraction(resolved)
  }

  fun markLoopStartAtPlayhead(context: Context? = null) {
    setLoopStartFraction(playbackProgress.value)
    if (context != null) {
      Toast.makeText(context, "Loop Start (A) pinned", Toast.LENGTH_SHORT).show()
    }
  }

  fun markLoopEndAtPlayhead(context: Context? = null) {
    setLoopEndFraction(playbackProgress.value.coerceAtLeast(audioPlayer.loopRegion.value.startFraction + PlaybackMath.MIN_LOOP_SPAN_FRACTION))
    if (context != null) {
      Toast.makeText(context, "Loop End (B) pinned", Toast.LENGTH_SHORT).show()
    }
  }

  fun clearLoopRegion() {
    audioPlayer.clearLoopRegion()
  }

  fun toggleSnapLoopToBeat() {
    _snapLoopToBeat.value = !_snapLoopToBeat.value
  }

  fun recordTempoTap() {
    _tapTempoState.value = tapTempoTracker.recordTap()
  }

  fun resetTapTempo() {
    _tapTempoState.value = tapTempoTracker.reset()
  }

  fun applyTapTempoToStyle(multiplier: Double = 1.0, context: Context? = null) {
    val measured = _tapTempoState.value.measuredBpm ?: return
    val scaled = (measured * multiplier).coerceIn(40.0, 240.0).toInt()
    val current = _stylePrompt.value.trim()
    val bpmToken = "$scaled BPM"
    val updated = if (Regex("""\b\d{2,3}\s*BPM\b""", RegexOption.IGNORE_CASE).containsMatchIn(current)) {
      Regex("""\b\d{2,3}\s*BPM\b""", RegexOption.IGNORE_CASE).replace(current, bpmToken)
    } else if (current.isBlank()) {
      "${_activeLane.value} beat at $bpmToken"
    } else {
      "$current, $bpmToken"
    }
    val cleaned = SunoComplianceAuditor.stripArtistNames(updated).take(STYLE_LIMIT)
    updateStylePrompt(cleaned)
    if (_jobType.value == JobType.PRESERVE) ensureLockLineInStyle()
    recordGeneratedPrompt(_stylePrompt.value, source = "Tap Tempo", lane = _activeLane.value, bpm = scaled)
    if (context != null) {
      Toast.makeText(context, "Applied $bpmToken to Build Style", Toast.LENGTH_SHORT).show()
    }
  }

  fun applyBpmMatchedLanePreset(lane: String, overrideBpm: Double? = null) {
    _activeLane.value = lane
    _appliedTemplateId.value = null
    savedStateHandle[KEY_LANE] = lane
    val drums = bankRepo.laneDrums(lane)
    val analyzed = _audioAnalysis.value
    val bpmValue = overrideBpm ?: analyzed?.bpm
    val bpmTag = bpmValue?.toInt()?.let { " at $it BPM" } ?: ""
    val keyTag = analyzed?.keyName?.takeIf { it.isNotBlank() }?.let { " in $it" } ?: ""

    if (_jobType.value == JobType.PRESERVE) {
      _stylePrompt.value = SunoComplianceAuditor.stripArtistNames(
        "$LOCK_LINE. Add $lane drums underneath only ($drums)$bpmTag$keyTag, spice only, sample stays lead."
      ).take(STYLE_LIMIT)
      setVariety(0)
      setWeirdness(25)
      setStyleInfluence(70)
      setAudioInfluence(80)
    } else {
      _stylePrompt.value = SunoComplianceAuditor.stripArtistNames(
        "$lane instrumental$bpmTag$keyTag, $drums, high energy, crisp mix."
      ).take(STYLE_LIMIT)
      setVariety(0)
      setWeirdness(20)
      setStyleInfluence(65)
      setAudioInfluence(0)
    }
    savedStateHandle[KEY_STYLE_PROMPT] = _stylePrompt.value
    _lyricsMap.value = bankRepo.buildV6LyricsMap(lane, _jobType.value).take(LYRICS_LIMIT)
    savedStateHandle[KEY_LYRICS_MAP] = _lyricsMap.value
    updateSimplePrompt()
    resetHandoffSteps()
    recordGeneratedPrompt(
      prompt = _stylePrompt.value,
      source = "Preset",
      lane = lane,
      bpm = bpmValue?.toInt()
    )
  }

  fun adjustBpmMultiplier(multiplier: Double) {
    val current = _audioAnalysis.value ?: return
    val curBpm = current.bpm ?: return
    if (multiplier.isNaN() || multiplier.isInfinite() || multiplier <= 0.0) return
    val newBpm = (curBpm * multiplier).coerceIn(40.0, 260.0)
    val roundedBpm = kotlin.math.round(newBpm * 10.0) / 10.0
    val toneTag = if (!current.isSpectralMeasured) {
      "Spectrum Unread"
    } else {
      val lowTag = if (current.lowShare > 0.36) "Sub-heavy" else "Balanced"
      "${if (current.centroidHz > 2800) "Bright" else "Dark"} · $lowTag"
    }
    _audioAnalysis.value = current.copy(
      bpm = roundedBpm,
      pocketLabel = "${roundedBpm.toInt()} BPM · $toneTag"
    )
  }

  fun setSampleWords(words: String?, kind: String = "Heard clearly") {
    val current = _audioAnalysis.value ?: return
    val trimmed = words?.trim()?.take(120)
    val updated = if (trimmed.isNullOrBlank()) {
      current.copy(sampleWordsText = null, sampleWordsKind = null)
    } else {
      current.copy(sampleWordsText = trimmed, sampleWordsKind = kind)
    }
    _audioAnalysis.value = updated
  }

  fun syncAnalysisBpmAndKey(
    context: Context? = null,
    overrideBpm: Int? = null,
    overrideKey: String? = null
  ) {
    val analysis = _audioAnalysis.value
    val targetBpm = (overrideBpm ?: analysis?.bpm?.toInt())?.takeIf { it in 40..240 }
    val targetKey = (overrideKey ?: analysis?.keyName)
      ?.trim()
      ?.takeIf { it.isNotEmpty() && !it.equals("Unread", ignoreCase = true) }

    if (targetBpm == null && targetKey == null) {
      if (context != null) {
        Toast.makeText(context, "No measured BPM or Key detected to sync yet", Toast.LENGTH_SHORT).show()
      }
      return
    }

    _audioSyncUndoSnapshot.value = AudioSyncUndoSnapshot(
      previousStylePrompt = _stylePrompt.value,
      previousSimplePrompt = _simplePrompt.value,
      previousLyricsMap = _lyricsMap.value,
      previousSyncedBpm = _syncedBpm.value,
      previousSyncedKey = _syncedKey.value,
      summary = "Synced ${listOfNotNull(targetBpm?.let { "$it BPM" }, targetKey).joinToString(" · ")}"
    )

    val syncRes = AudioBpmKeySyncHelper.syncIntoPrompts(
      currentStylePrompt = _stylePrompt.value,
      currentSimplePrompt = _simplePrompt.value,
      jobType = _jobType.value,
      bpm = targetBpm,
      keyName = targetKey,
      activeLane = _activeLane.value
    )

    _syncedBpm.value = syncRes.syncedBpm
    _syncedKey.value = syncRes.syncedKey
    _stylePrompt.value = syncRes.nextStylePrompt
    _simplePrompt.value = syncRes.nextSimplePrompt
    savedStateHandle[KEY_STYLE_PROMPT] = syncRes.nextStylePrompt
    savedStateHandle[KEY_SIMPLE_PROMPT] = syncRes.nextSimplePrompt

    syncSequencerToLyricsMap()
    persistSequencerState()

    if (context != null) {
      Toast.makeText(context, syncRes.summary, Toast.LENGTH_SHORT).show()
    }
  }

  fun undoAudioBpmKeySync(context: Context? = null) {
    val snap = _audioSyncUndoSnapshot.value ?: return
    _stylePrompt.value = snap.previousStylePrompt
    _simplePrompt.value = snap.previousSimplePrompt
    _lyricsMap.value = snap.previousLyricsMap
    _syncedBpm.value = snap.previousSyncedBpm
    _syncedKey.value = snap.previousSyncedKey
    _audioSyncUndoSnapshot.value = null
    savedStateHandle[KEY_STYLE_PROMPT] = snap.previousStylePrompt
    savedStateHandle[KEY_SIMPLE_PROMPT] = snap.previousSimplePrompt
    savedStateHandle[KEY_LYRICS_MAP] = snap.previousLyricsMap
    persistSequencerState()
    if (context != null) {
      Toast.makeText(context, "Undid BPM/Key sync", Toast.LENGTH_SHORT).show()
    }
  }

  fun dismissAudioSyncUndo() {
    _audioSyncUndoSnapshot.value = null
  }

  fun clearSyncedBpmKey(context: Context? = null) {
    _syncedBpm.value = null
    _syncedKey.value = null
    syncSequencerToLyricsMap()
    persistSequencerState()
    if (context != null) {
      Toast.makeText(context, "Cleared sequencer BPM/Key lock", Toast.LENGTH_SHORT).show()
    }
  }

  fun applyAiPromptToBuild(prompt: String, context: Context? = null) {
    val clean = SunoComplianceAuditor.stripArtistNames(prompt.trim())
    if (clean.isEmpty()) return
    val finalStyle = if (_jobType.value == JobType.PRESERVE && !clean.contains(LOCK_LINE)) {
      val budget = (STYLE_LIMIT - LOCK_LINE.length - 2).coerceAtLeast(0)
      "$LOCK_LINE. ${clean.take(budget).trim()}"
    } else {
      clean.take(STYLE_LIMIT)
    }
    updateStylePrompt(finalStyle)
    _audioAnalysis.value?.let { a ->
      val bpm = a.bpm?.toInt()?.takeIf { it in 40..240 }
      val key = a.keyName?.takeIf { !it.equals("Unread", ignoreCase = true) }
      if (bpm != null || key != null) {
        _syncedBpm.value = bpm
        _syncedKey.value = key
        syncSequencerToLyricsMap()
        persistSequencerState()
      }
    }
    recordGeneratedPrompt(
      prompt = finalStyle,
      source = "AI-Analyst->Build",
      lane = _audioAnalysis.value?.suggestedLane ?: _activeLane.value,
      bpm = _audioAnalysis.value?.bpm?.toInt()
    )
    setTab(StudioTab.BUILD)
    if (context != null) {
      Toast.makeText(context, "Applied AI prompt into Build", Toast.LENGTH_SHORT).show()
    }
  }

  fun applyAiPromptToSimple(prompt: String, context: Context? = null) {
    val clean = SunoComplianceAuditor.stripArtistNames(prompt.trim())
    if (clean.isEmpty()) return
    val finalStyle = if (_jobType.value == JobType.PRESERVE && !clean.contains(LOCK_LINE)) {
      val budget = (STYLE_LIMIT - LOCK_LINE.length - 2).coerceAtLeast(0)
      "$LOCK_LINE. ${clean.take(budget).trim()}"
    } else {
      clean.take(STYLE_LIMIT)
    }
    val bpmPhrase = _audioAnalysis.value?.bpm?.toInt()?.let { "at $it BPM, " } ?: ""
    val composed = """$finalStyle
[Instrumental]
[Intro] (groove establishes ${bpmPhrase}mood)
[Verse 1] (tight drum pocket underneath)
[Chorus 1] (peak drop & 808 energy)
[Outro] (clean fade)
[End]""".take(SIMPLE_WORKING_LIMIT)
    updateSimplePrompt(composed)
    recordGeneratedPrompt(
      prompt = finalStyle,
      source = "AI-Analyst->Simple",
      lane = _audioAnalysis.value?.suggestedLane ?: _activeLane.value,
      bpm = _audioAnalysis.value?.bpm?.toInt()
    )
    setTab(StudioTab.SIMPLE)
    if (context != null) {
      Toast.makeText(context, "Loaded AI prompt into Simple", Toast.LENGTH_SHORT).show()
    }
  }

  fun pushSampleWordsToBuildMap(context: Context? = null) {
    val words = _audioAnalysis.value?.sampleWordsText?.trim().orEmpty()
      .ifBlank { _aiConsultation.value?.heardVocalText?.trim().orEmpty() }
    if (words.isBlank() || words.contains("No intelligible", ignoreCase = true)) {
      if (context != null) {
        Toast.makeText(context, "No audible vocal words to push yet", Toast.LENGTH_SHORT).show()
      }
      return
    }
    applyTranscriptToLyrics(
      transcript = words,
      sectionTag = "Sample Hook",
      replaceExisting = false,
      context = context
    )
    setTab(StudioTab.BUILD)
  }

  fun sendAnalysisToBuild() {
    val a = _audioAnalysis.value ?: return
    setLane(a.suggestedLane)
    val nextStyle = if (_jobType.value == JobType.PRESERVE) a.promptPreserve else a.promptOriginal
    _stylePrompt.value = nextStyle.take(STYLE_LIMIT)
    savedStateHandle[KEY_STYLE_PROMPT] = _stylePrompt.value
    val measuredBpm = a.bpm?.toInt()?.takeIf { it in 40..240 }
    val measuredKey = a.keyName?.takeIf { !it.equals("Unread", ignoreCase = true) }
    if (measuredBpm != null || measuredKey != null) {
      _syncedBpm.value = measuredBpm
      _syncedKey.value = measuredKey
      syncSequencerToLyricsMap()
      persistSequencerState()
    }
    recordGeneratedPrompt(
      prompt = _stylePrompt.value,
      source = "Send-to-Build",
      lane = a.suggestedLane,
      bpm = a.bpm?.toInt()
    )
    setTab(StudioTab.BUILD)
  }

  fun sendAnalysisToSimple() {
    val a = _audioAnalysis.value ?: return
    setLane(a.suggestedLane)
    val measuredBpm = a.bpm?.toInt()?.takeIf { it in 40..240 }
    val measuredKey = a.keyName?.takeIf { !it.equals("Unread", ignoreCase = true) }
    if (measuredBpm != null || measuredKey != null) {
      _syncedBpm.value = measuredBpm
      _syncedKey.value = measuredKey
      persistSequencerState()
    }
    val bpmPhrase = a.bpm?.toInt()?.let { "at $it BPM, " } ?: ""
    val keyPhrase = measuredKey?.let { "($it) " } ?: ""
    val rawSimple = if (_jobType.value == JobType.PRESERVE) {
      """${a.promptPreserve}
[Instrumental]
[Intro] (${keyPhrase}uploaded sample plays solo exactly as performed)
[Verse 1] (canvas drums enter under sample — ${bankRepo.laneDrums(a.suggestedLane)})
[Chorus 1] (full canvas drop ${bpmPhrase}heavy 808 weight)
[Breakdown] (sample plays solo untouched)
[Chorus 2] (heaviest drop, full bounce)
[Outro] (canvas strips back to sample solo finish)
[End]"""
    } else {
      """${a.promptOriginal}
[Instrumental]
[Intro] (${keyPhrase}main melodic motif establishes atmosphere)
[Verse 1] (full groove enters ${bpmPhrase}tight pocket)
[Chorus 1] (maximum hook energy, punchy 808)
[Breakdown] (drums out, melody only)
[Chorus 2] (final heaviest drop)
[Outro] (fade to clean finish)
[End]"""
    }
    _simplePrompt.value = rawSimple.take(SIMPLE_WORKING_LIMIT)
    savedStateHandle[KEY_SIMPLE_PROMPT] = _simplePrompt.value
    setTab(StudioTab.SIMPLE)
  }

  // Takes & Persistence Actions
  fun saveCurrentTake(
    takeName: String,
    beatTitle: String = "",
    audioFilePath: String? = null,
    context: Context
  ) {
    viewModelScope.launch {
      val name = if (takeName.isNotBlank()) takeName else "${_activeLane.value} Take #${System.currentTimeMillis() % 1000}"
      val title = if (beatTitle.isNotBlank()) beatTitle else (_audioAnalysis.value?.fileName ?: name)
      val currentBpm = _audioAnalysis.value?.bpm ?: 0.0
      val settingsStr = "Model v6 · Route: ${if (_jobType.value == JobType.PRESERVE) "Extend" else "Create"} · Variety ${_variety.value} · Weirdness ${_weirdness.value} · Style ${_styleInfluence.value} · Audio ${_audioInfluence.value}"

      val metadataJson = org.json.JSONObject().apply {
        _audioAnalysis.value?.let { a ->
          put("keyName", a.keyName ?: "Unread")
          put("keyClear", a.keyClear)
          put("rmsDb", a.rmsDb)
          put("peakDb", a.peakDb)
          put("lowShare", a.lowShare)
          put("centroidHz", a.centroidHz)
          put("onsetRate", a.onsetRate)
          put("suggestedLane", a.suggestedLane)
        }
        _aiConsultation.value?.let { c ->
          put("vocalText", c.heardVocalText)
          put("vocalConfidence", c.vocalConfidence)
          put("tacticalAdvice", c.tacticalAdvice)
        }
      }.toString()

      val take = TakeEntity(
        beatTitle = title,
        bpm = currentBpm,
        audioFilePath = audioFilePath ?: _audioAnalysis.value?.fileName,
        analysisMetadata = metadataJson,
        name = name,
        lane = _activeLane.value,
        jobType = _jobType.value.value,
        style = _stylePrompt.value,
        excludeText = _excludeText.value,
        lyrics = _lyricsMap.value,
        settings = settingsStr,
        result = "pending"
      )
      takeRepo.insertTake(take)
      Toast.makeText(context, "Take saved to Logbook with audio metadata!", Toast.LENGTH_SHORT).show()
    }
  }

  fun updateTakeResult(id: Long, result: String) {
    viewModelScope.launch {
      takeRepo.updateResult(id, result)
    }
  }

  fun updateTakeNextChange(id: Long, nextChange: String) {
    viewModelScope.launch {
      takeRepo.updateNextChange(id, nextChange)
    }
  }

  fun duplicateTake(id: Long) {
    viewModelScope.launch {
      takeRepo.duplicateTake(id)
    }
  }

  fun deleteTake(id: Long) {
    viewModelScope.launch {
      takeRepo.deleteTake(id)
    }
  }

  fun setTakeFilterResult(filter: String) {
    _takeFilterResult.value = filter
    savedStateHandle[KEY_TAKE_FILTER] = filter
  }

  fun setLibraryQuery(q: String) {
    _libraryQuery.value = q
    savedStateHandle[KEY_LIBRARY_QUERY] = q
  }

  fun setLibraryFilterTrack(track: String) {
    _libraryFilterTrack.value = track
    savedStateHandle[KEY_LIBRARY_TRACK] = track
  }

  fun setLibraryFilterLane(lane: String) {
    _libraryFilterLane.value = lane
    savedStateHandle[KEY_LIBRARY_LANE] = lane
  }

  fun setTemplateSearchQuery(query: String) {
    _templateSearchQuery.value = query
    savedStateHandle[KEY_TEMPLATE_QUERY] = query
  }

  fun setTemplateCategoryFilter(category: String) {
    _templateCategoryFilter.value = category
    savedStateHandle[KEY_TEMPLATE_CATEGORY] = category
  }

  fun applyPromptTemplate(
    template: PromptTemplateEntity,
    context: Context? = null,
    switchToBuild: Boolean = true
  ) {
    val resolvedJob = JobType.fromString(template.jobType)
    _jobType.value = resolvedJob
    if (template.lane.isNotBlank()) {
      _activeLane.value = template.lane
    }
    _appliedTemplateId.value = if (template.id > 0L) template.id else null
    _stylePrompt.value = template.stylePrompt.take(STYLE_LIMIT)
    _lyricsMap.value = template.lyricsMap.ifBlank {
      bankRepo.buildV6LyricsMap(_activeLane.value, resolvedJob)
    }.take(LYRICS_LIMIT)
    _excludeText.value = template.excludeText.take(EXCLUDE_LIMIT)
    _variety.value = template.variety.coerceIn(0, 100)
    _weirdness.value = template.weirdness.coerceIn(0, 100)
    _styleInfluence.value = template.styleInfluence.coerceIn(0, 100)
    _audioInfluence.value = template.audioInfluence.coerceIn(0, 100)
    _complianceUndoSnapshot.value = null
    savedStateHandle.remove<String>(KEY_COMPLIANCE_UNDO)
    updateSimplePrompt()
    resetHandoffSteps()
    persistAllCoreState()
    if (switchToBuild) {
      setTab(StudioTab.BUILD)
    }
    if (template.id > 0L) {
      viewModelScope.launch(Dispatchers.IO) {
        promptTemplateRepo.recordUsage(template.id)
      }
    }
    if (context != null) {
      Toast.makeText(context, "Applied template '${template.title}'", Toast.LENGTH_SHORT).show()
    }
  }

  fun duplicatePromptTemplate(template: PromptTemplateEntity, context: Context? = null) {
    val copyTitle = "${template.title} Copy".take(60)
    viewModelScope.launch(Dispatchers.IO) {
      promptTemplateRepo.saveTemplate(
        title = copyTitle,
        category = template.category,
        lane = template.lane,
        jobType = JobType.fromString(template.jobType),
        bpmHint = template.bpmHint,
        stylePrompt = template.stylePrompt,
        lyricsMap = template.lyricsMap,
        excludeText = template.excludeText,
        variety = template.variety,
        weirdness = template.weirdness,
        styleInfluence = template.styleInfluence,
        audioInfluence = template.audioInfluence,
        isPinned = true
      )
    }
    if (context != null) {
      Toast.makeText(context, "Saved copy '$copyTitle'", Toast.LENGTH_SHORT).show()
    }
  }

  fun saveHistoryEntryAsTemplate(entry: PromptHistoryEntity, context: Context? = null) {
    val lane = entry.lane.ifBlank { _activeLane.value }
    val job = JobType.fromString(entry.jobType)
    val title = "${entry.source} · $lane".take(60)
    viewModelScope.launch(Dispatchers.IO) {
      promptTemplateRepo.saveTemplate(
        title = title,
        category = lane.ifBlank { "Custom" },
        lane = lane,
        jobType = job,
        bpmHint = entry.bpm?.let { "$it BPM" } ?: "",
        stylePrompt = entry.prompt.take(STYLE_LIMIT),
        lyricsMap = bankRepo.buildV6LyricsMap(lane, job),
        excludeText = _excludeText.value,
        variety = _variety.value,
        weirdness = _weirdness.value,
        styleInfluence = _styleInfluence.value,
        audioInfluence = if (job == JobType.PRESERVE) _audioInfluence.value else 0,
        isPinned = true
      )
    }
    if (context != null) {
      Toast.makeText(context, "Saved variation to Quick Templates", Toast.LENGTH_SHORT).show()
    }
  }

  fun applyStylePromptFromBank(prompt: StylePrompt, context: Context? = null) {
    val resolvedJob = when (prompt.track) {
      2 -> JobType.PRESERVE
      1 -> JobType.ORIGINAL
      else -> _jobType.value
    }
    _jobType.value = resolvedJob
    _appliedTemplateId.value = null
    if (prompt.subgenre.isNotBlank() && bankRepo.allLanes.contains(prompt.subgenre)) {
      _activeLane.value = prompt.subgenre
    }
    val appliedStyle = if (resolvedJob == JobType.PRESERVE && !prompt.text.contains(LOCK_LINE)) {
      "$LOCK_LINE. ${prompt.text}"
    } else {
      prompt.text
    }
    _stylePrompt.value = appliedStyle.take(STYLE_LIMIT)
    _lyricsMap.value = bankRepo.buildV6LyricsMap(_activeLane.value, resolvedJob).take(LYRICS_LIMIT)
    if (resolvedJob == JobType.PRESERVE) {
      _audioInfluence.value = 80
    } else if (prompt.track == 1) {
      _audioInfluence.value = 0
    }
    updateSimplePrompt()
    resetHandoffSteps()
    persistAllCoreState()
    setTab(StudioTab.BUILD)
    if (context != null) {
      Toast.makeText(context, "Applied ${prompt.subgenre} prompt to Build", Toast.LENGTH_SHORT).show()
    }
  }

  fun applyUnifiedStylePrompt(
    item: UnifiedStyleBankItem,
    targetMode: JobType = _jobType.value,
    context: Context? = null
  ) {
    val resolvedJob = if (item.isDualMode || item.isExpandedAddition) {
      targetMode
    } else {
      when (item.trackNumber) {
        2 -> JobType.PRESERVE
        1 -> JobType.ORIGINAL
        else -> targetMode
      }
    }
    _jobType.value = resolvedJob
    savedStateHandle[KEY_JOB_TYPE] = resolvedJob.value
    _appliedTemplateId.value = null

    if (item.subgenre.isNotBlank() && bankRepo.allLanes.contains(item.subgenre)) {
      _activeLane.value = item.subgenre
      savedStateHandle[KEY_LANE] = item.subgenre
    }

    val resolvedStyle = item.resolveForMode(resolvedJob).take(STYLE_LIMIT)
    _stylePrompt.value = resolvedStyle
    savedStateHandle[KEY_STYLE_PROMPT] = resolvedStyle

    val nextLyrics = bankRepo.buildV6LyricsMap(_activeLane.value, resolvedJob).take(LYRICS_LIMIT)
    _lyricsMap.value = nextLyrics
    savedStateHandle[KEY_LYRICS_MAP] = nextLyrics

    if (resolvedJob == JobType.PRESERVE) {
      _variety.value = 0
      savedStateHandle[KEY_VARIETY] = 0
      _audioInfluence.value = if (_audioInfluence.value in 75..85) _audioInfluence.value else 80
      savedStateHandle[KEY_AUDIO_INFLUENCE] = _audioInfluence.value
    } else {
      _audioInfluence.value = 0
      savedStateHandle[KEY_AUDIO_INFLUENCE] = 0
    }

    updateSimplePrompt()
    resetHandoffSteps()
    persistAllCoreState()
    recordGeneratedPrompt(
      prompt = resolvedStyle,
      source = if (item.isExpandedAddition) "Style Bank (41-Lane)" else "Style Bank",
      lane = _activeLane.value,
      jobType = resolvedJob,
      bpm = _audioAnalysis.value?.takeIf { it.isAudioMeasured }?.bpm?.toInt()
    )
    setTab(StudioTab.BUILD)
    if (context != null) {
      val modeLabel = if (resolvedJob == JobType.PRESERVE) "Preserve" else "Original"
      Toast.makeText(context, "Applied ${item.subgenre} ($modeLabel) to Build", Toast.LENGTH_SHORT).show()
    }
  }

  fun applyStructureFromPicker(
    structure: UnifiedStructureItem,
    syncMode: Boolean = true,
    context: Context? = null
  ) {
    val before = currentComplianceSnapshot().copy(
      fixSummary = "Applied '${structure.title}' (${if (structure.mode == JobType.PRESERVE) "Preserve" else "Original"})"
    )
    _structureUndoSnapshot.value = before

    if (syncMode && structure.mode != _jobType.value) {
      _jobType.value = structure.mode
      savedStateHandle[KEY_JOB_TYPE] = structure.mode.value
      val adaptedStyle = ExpandedLibraryCatalog.adaptPromptForMode(_stylePrompt.value, structure.mode)
      _stylePrompt.value = adaptedStyle
      savedStateHandle[KEY_STYLE_PROMPT] = adaptedStyle
      if (structure.mode == JobType.PRESERVE) {
        _variety.value = 0
        savedStateHandle[KEY_VARIETY] = 0
        _audioInfluence.value = if (_audioInfluence.value in 75..85) _audioInfluence.value else 80
        savedStateHandle[KEY_AUDIO_INFLUENCE] = _audioInfluence.value
      } else {
        _audioInfluence.value = 0
        savedStateHandle[KEY_AUDIO_INFLUENCE] = 0
      }
    }

    val safeLyrics = structure.text.trimEnd().let { raw ->
      val ensured = if (raw.endsWith("[End]")) raw else "$raw\n[End]"
      if (ensured.length <= LYRICS_LIMIT) ensured else ensured.take(LYRICS_LIMIT - 6).trimEnd() + "\n[End]"
    }
    _lyricsMap.value = safeLyrics
    savedStateHandle[KEY_LYRICS_MAP] = safeLyrics
    _appliedTemplateId.value = null

    updateSimplePrompt()
    resetHandoffSteps()
    persistAllCoreState()
    if (context != null) {
      Toast.makeText(context, "Applied structure '${structure.title}'", Toast.LENGTH_SHORT).show()
    }
  }

  fun undoStructureApplication(context: Context? = null) {
    val prev = _structureUndoSnapshot.value ?: return
    applyComplianceSnapshot(prev)
    _structureUndoSnapshot.value = null
    if (context != null) {
      Toast.makeText(context, "Reverted structure change", Toast.LENGTH_SHORT).show()
    }
  }

  fun dismissStructureUndo() {
    _structureUndoSnapshot.value = null
  }

  fun toggleFavoriteStructure(id: String, context: Context? = null) {
    val added = preferencesRepo.toggleFavoriteStructure(id)
    if (context != null) {
      Toast.makeText(
        context,
        if (added) "Pinned structure to favorites" else "Removed structure from favorites",
        Toast.LENGTH_SHORT
      ).show()
    }
  }

  fun toggleFavoriteStyle(id: String, context: Context? = null) {
    val added = preferencesRepo.toggleFavoriteStyle(id)
    if (context != null) {
      Toast.makeText(
        context,
        if (added) "Pinned style prompt to favorites" else "Removed style prompt from favorites",
        Toast.LENGTH_SHORT
      ).show()
    }
  }

  fun saveCurrentAsTemplate(
    title: String,
    category: String,
    bpmHint: String = "",
    context: Context? = null
  ) {
    val cleanTitle = title.trim().ifEmpty { "${_activeLane.value} Preset" }
    val cleanCategory = category.trim().ifEmpty { _activeLane.value.ifBlank { "Custom" } }
    val resolvedBpm = bpmHint.trim().ifEmpty {
      _audioAnalysis.value?.bpm?.let { "${it.toInt()} BPM" } ?: ""
    }
    viewModelScope.launch(Dispatchers.IO) {
      val savedId = promptTemplateRepo.saveTemplate(
        title = cleanTitle,
        category = cleanCategory,
        lane = _activeLane.value,
        jobType = _jobType.value,
        bpmHint = resolvedBpm,
        stylePrompt = _stylePrompt.value,
        lyricsMap = _lyricsMap.value,
        excludeText = _excludeText.value,
        variety = _variety.value,
        weirdness = _weirdness.value,
        styleInfluence = _styleInfluence.value,
        audioInfluence = _audioInfluence.value
      )
      _appliedTemplateId.value = savedId
    }
    if (context != null) {
      Toast.makeText(context, "Saved '$cleanTitle' to Templates", Toast.LENGTH_SHORT).show()
    }
  }

  fun toggleTemplatePinned(template: PromptTemplateEntity) {
    viewModelScope.launch(Dispatchers.IO) {
      promptTemplateRepo.setPinned(template.id, !template.isPinned)
    }
  }

  fun updateTemplateMetadata(
    id: Long,
    title: String,
    category: String,
    bpmHint: String,
    lane: String,
    context: Context? = null
  ) {
    viewModelScope.launch(Dispatchers.IO) {
      promptTemplateRepo.updateTemplateMetadata(id, title, category, bpmHint, lane)
    }
    if (context != null) {
      Toast.makeText(context, "Updated preset metadata", Toast.LENGTH_SHORT).show()
    }
  }

  fun deletePromptTemplate(template: PromptTemplateEntity) {
    viewModelScope.launch(Dispatchers.IO) {
      promptTemplateRepo.deleteById(template.id)
      if (_appliedTemplateId.value == template.id) {
        _appliedTemplateId.value = null
      }
    }
  }

  fun restoreStarterTemplates(context: Context? = null) {
    viewModelScope.launch(Dispatchers.IO) {
      promptTemplateRepo.restoreStarterTemplates()
    }
    if (context != null) {
      Toast.makeText(context, "Restored starter Suno templates", Toast.LENGTH_SHORT).show()
    }
  }

  fun applyCustomizedBlueprint(
    blueprint: SunoEngineeringBlueprint,
    draft: BlueprintCustomizationDraft,
    context: Context? = null
  ) {
    val before = currentComplianceSnapshot().copy(
      fixSummary = "Inserted '${blueprint.title}' (${draft.insertMode.label})"
    )
    _blueprintUndoSnapshot.value = before

    val merge = SunoEngineeringBlueprintCatalog.applyToWorkspace(
      blueprint = blueprint,
      draft = draft,
      currentStyle = _stylePrompt.value,
      currentLyrics = _lyricsMap.value,
      currentExclude = _excludeText.value,
      currentVariety = _variety.value,
      currentWeirdness = _weirdness.value,
      currentStyleInfluence = _styleInfluence.value,
      currentAudioInfluence = _audioInfluence.value
    )

    _jobType.value = merge.jobType
    savedStateHandle[KEY_JOB_TYPE] = merge.jobType.value

    if (draft.insertMode == BlueprintInsertMode.REPLACE && merge.activeLane.isNotBlank()) {
      _activeLane.value = merge.activeLane
      savedStateHandle[KEY_LANE] = merge.activeLane
    }

    _stylePrompt.value = merge.stylePrompt
    savedStateHandle[KEY_STYLE_PROMPT] = merge.stylePrompt

    _lyricsMap.value = merge.lyricsMap
    savedStateHandle[KEY_LYRICS_MAP] = merge.lyricsMap

    _excludeText.value = merge.excludeText
    savedStateHandle[KEY_EXCLUDE_TEXT] = merge.excludeText

    _variety.value = merge.variety
    savedStateHandle[KEY_VARIETY] = merge.variety
    _weirdness.value = merge.weirdness
    savedStateHandle[KEY_WEIRDNESS] = merge.weirdness
    _styleInfluence.value = merge.styleInfluence
    savedStateHandle[KEY_STYLE_INFLUENCE] = merge.styleInfluence
    _audioInfluence.value = merge.audioInfluence
    savedStateHandle[KEY_AUDIO_INFLUENCE] = merge.audioInfluence

    _appliedTemplateId.value = null
    if (draft.destination == BlueprintDestination.SIMPLE) {
      _simplePrompt.value = merge.simplePrompt
      savedStateHandle[KEY_SIMPLE_PROMPT] = merge.simplePrompt
      if (_currentTab.value != StudioTab.SIMPLE) {
        setTab(StudioTab.SIMPLE)
      }
    } else {
      updateSimplePrompt()
      if (_currentTab.value != StudioTab.BUILD) {
        setTab(StudioTab.BUILD)
      }
    }

    resetHandoffSteps()
    persistAllCoreState()
    recordGeneratedPrompt(
      prompt = merge.stylePrompt,
      source = "Blueprint",
      lane = if (draft.insertMode == BlueprintInsertMode.REPLACE) merge.activeLane else _activeLane.value,
      jobType = merge.jobType,
      bpm = draft.bpm
    )
    if (context != null) {
      Toast.makeText(
        context,
        "Inserted '${blueprint.title}' (${draft.insertMode.label}) -> ${draft.destination.label}",
        Toast.LENGTH_SHORT
      ).show()
    }
  }

  fun undoBlueprintInsertion(context: Context? = null) {
    val prev = _blueprintUndoSnapshot.value ?: return
    applyComplianceSnapshot(prev)
    _blueprintUndoSnapshot.value = null
    if (context != null) {
      Toast.makeText(context, "Reverted blueprint insertion", Toast.LENGTH_SHORT).show()
    }
  }

  fun dismissBlueprintUndo() {
    _blueprintUndoSnapshot.value = null
  }

  fun saveCustomizedBlueprintAsTemplate(
    blueprint: SunoEngineeringBlueprint,
    draft: BlueprintCustomizationDraft,
    customTitle: String = "",
    context: Context? = null
  ) {
    val assembled = SunoEngineeringBlueprintCatalog.assemble(blueprint, draft)
    val resolvedTitle = customTitle.trim().ifBlank { "${blueprint.title} (${draft.bpm} BPM)" }.take(60)
    val resolvedCategory = when (blueprint.pack) {
      BlueprintPack.PRESERVE_FLIPS -> "Preserve Flips"
      BlueprintPack.BEEF_UP_808 -> "808 Beef-Up"
      BlueprintPack.GOSPEL_SOUL -> "Gospel & Soul"
      BlueprintPack.STRUCTURES -> "Structures"
      BlueprintPack.ALL -> "Custom"
    }
    viewModelScope.launch(Dispatchers.IO) {
      val savedId = promptTemplateRepo.saveTemplate(
        title = resolvedTitle,
        category = resolvedCategory,
        lane = blueprint.lane,
        jobType = draft.jobType,
        bpmHint = "${draft.bpm} BPM · ${draft.keySignature}".take(24),
        stylePrompt = assembled.stylePrompt,
        lyricsMap = assembled.lyricsMap,
        excludeText = assembled.excludeText,
        variety = assembled.variety,
        weirdness = assembled.weirdness,
        styleInfluence = assembled.styleInfluence,
        audioInfluence = assembled.audioInfluence,
        isPinned = true
      )
      _appliedTemplateId.value = savedId
    }
    if (context != null) {
      Toast.makeText(context, "Saved preset '$resolvedTitle' to Library Templates", Toast.LENGTH_SHORT).show()
    }
  }

  fun computeWorkspaceCleanupStats(): WorkspaceCleanupStats {
    val history = recentPromptHistory.value
    val dupCount = (history.size - history.map { it.prompt.trim().lowercase() }.distinct().size).coerceAtLeast(0)
    val styleArtist = SunoComplianceAuditor.findArtistNamesInStyle(_stylePrompt.value).isNotEmpty()
    val simpleArtist = SunoComplianceAuditor.findArtistNamesInStyle(_simplePrompt.value).isNotEmpty()
    return WorkspaceCleanupStats(
      duplicateHistoryCount = dupCount,
      artistTaintedFieldsCount = (if (styleArtist) 1 else 0) + (if (simpleArtist) 1 else 0)
    )
  }

  fun performBatchWorkspaceCleanup(
    dedupHistory: Boolean = true,
    stripArtistNames: Boolean = true,
    trimLongFields: Boolean = true,
    context: Context? = null
  ) {
    viewModelScope.launch {
      var actions = 0
      if (stripArtistNames) {
        val cleanedStyle = SunoComplianceAuditor.stripArtistNames(_stylePrompt.value)
        if (cleanedStyle != _stylePrompt.value) {
          _stylePrompt.value = cleanedStyle.take(STYLE_LIMIT)
          if (_jobType.value == JobType.PRESERVE) ensureLockLineInStyle()
          savedStateHandle[KEY_STYLE_PROMPT] = _stylePrompt.value
          actions++
        }
        val cleanedSimple = SunoComplianceAuditor.stripArtistNames(_simplePrompt.value)
        if (cleanedSimple != _simplePrompt.value) {
          _simplePrompt.value = cleanedSimple.take(SIMPLE_WORKING_LIMIT)
          savedStateHandle[KEY_SIMPLE_PROMPT] = _simplePrompt.value
          actions++
        }
      }
      if (trimLongFields) {
        if (_stylePrompt.value.length > STYLE_LIMIT) {
          _stylePrompt.value = _stylePrompt.value.take(STYLE_LIMIT)
          actions++
        }
        if (_lyricsMap.value.length > LYRICS_LIMIT) {
          _lyricsMap.value = _lyricsMap.value.take(LYRICS_LIMIT)
          actions++
        }
        if (_excludeText.value.length > EXCLUDE_LIMIT) {
          _excludeText.value = _excludeText.value.take(EXCLUDE_LIMIT)
          actions++
        }
      }
      if (dedupHistory) {
        val current = historyRepo.getRecentSnapshot()
        val seen = mutableSetOf<String>()
        val dups = current.filter { !seen.add(it.prompt.trim().lowercase()) }
        dups.forEach { historyRepo.deleteEntry(it.id) }
        if (dups.isNotEmpty()) actions++
      }
      if (context != null) {
        Toast.makeText(
          context,
          if (actions > 0) "Workspace cleaned ($actions update(s))" else "Workspace already clean!",
          Toast.LENGTH_SHORT
        ).show()
      }
    }
  }

  fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    clipboard.setPrimaryClip(clip)
    _clipboardFeedback.value = ClipboardFeedbackState(
      label = label,
      charCount = text.length,
      timestampMs = System.currentTimeMillis()
    )
    if (shouldAutoCaptureOnCopyLabel(label)) {
      autoCapturePromptSession(captureSource = "Copy")
    }
    Toast.makeText(context, "Copied $label to clipboard", Toast.LENGTH_SHORT).show()
  }

  private fun shouldAutoCaptureOnCopyLabel(label: String): Boolean {
    return label == "Style Prompt" ||
      label == "Lyrics Map" ||
      label == "Exclude Styles" ||
      label == "Simple Prompt" ||
      label == "Simple Style Header" ||
      label == "Suno Prompt Bundle" ||
      label == "Export Preview"
  }

  fun clearClipboardFeedback() {
    _clipboardFeedback.value = null
  }

  fun copySimpleStyleHeader(context: Context) {
    val header = SunoPromptExportFormatter.extractSimpleStyleHeader(_simplePrompt.value)
    if (header.isBlank()) {
      Toast.makeText(context, "Simple prompt style header is empty.", Toast.LENGTH_SHORT).show()
      return
    }
    copyToClipboard(context, "Simple Style Header", header)
  }

  fun buildExportSnapshot(): PromptExportSnapshot {
    val analysis = _audioAnalysis.value?.takeIf { it.isAudioMeasured }
    return PromptExportSnapshot(
      jobType = _jobType.value,
      activeLane = _activeLane.value,
      stylePrompt = _stylePrompt.value,
      excludeText = _excludeText.value,
      lyricsMap = _lyricsMap.value,
      simplePrompt = _simplePrompt.value,
      variety = _variety.value,
      weirdness = _weirdness.value,
      styleInfluence = _styleInfluence.value,
      audioInfluence = _audioInfluence.value,
      measuredBpm = analysis?.bpm?.toInt(),
      measuredKey = analysis?.keyName
    )
  }

  fun formatPromptForExport(
    source: PromptExportSource,
    format: PromptExportFormat,
    generatedAtLabel: String = SunoPromptExportFormatter.defaultTimestampLabel()
  ): String {
    return SunoPromptExportFormatter.formatDocument(
      snapshot = buildExportSnapshot(),
      source = source,
      format = format,
      generatedAtLabel = generatedAtLabel
    )
  }

  fun buildDefaultExportFilename(source: PromptExportSource): String {
    val snapshot = buildExportSnapshot()
    return SunoPromptExportFormatter.buildSafeFilename(
      activeLane = snapshot.activeLane,
      jobType = snapshot.jobType,
      measuredBpm = snapshot.measuredBpm,
      source = source
    )
  }

  fun exportPromptTextToUri(
    context: Context,
    uri: Uri,
    content: String,
    filename: String = "suno_v6_prompt.txt"
  ) {
    viewModelScope.launch {
      val error = withContext(Dispatchers.IO) {
        try {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
            out.flush()
          } ?: return@withContext "Unable to open destination file."
          null
        } catch (e: Exception) {
          e.localizedMessage ?: "Failed to save .txt prompt file."
        }
      }
      if (error == null) {
        autoCapturePromptSession(captureSource = "Export .txt")
        Toast.makeText(context, "Saved $filename (${content.length} chars)", Toast.LENGTH_LONG).show()
      } else {
        Toast.makeText(context, error, Toast.LENGTH_LONG).show()
      }
    }
  }

  fun shareExportedPromptText(
    context: Context,
    filename: String,
    content: String,
    source: PromptExportSource
  ) {
    val label = if (source == PromptExportSource.SIMPLE_COMPOSER) "Export .txt (Simple)" else "Export .txt (Build)"
    val promptBody = if (source == PromptExportSource.SIMPLE_COMPOSER) _simplePrompt.value else _stylePrompt.value
    if (promptBody.isNotBlank()) {
      addRecentPrompt(promptBody, source = label, lane = _activeLane.value)
    }
    autoCapturePromptSession(captureSource = "Export Share")
    val subject = "Suno v6 Prompt · ${filename.removeSuffix(".txt")}"
    val sendIntent = Intent().apply {
      action = Intent.ACTION_SEND
      putExtra(Intent.EXTRA_TITLE, subject)
      putExtra(Intent.EXTRA_SUBJECT, subject)
      putExtra(Intent.EXTRA_TEXT, content)
      type = "text/plain"
    }
    val chooser = Intent.createChooser(sendIntent, "Share Suno v6 Prompt (.txt)")
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    launchExternalChooser(context, chooser, "No share app available to receive text.")
  }

  fun copyFullBundle(context: Context) {
    val isPreserve = _jobType.value == JobType.PRESERVE
    val bundle = """=== BOODA BEAT ENHANCER · SUNO V6 BUNDLE ===
Route: ${if (isPreserve) "Extend (Upload Leading)" else "Create (Original Track)"}
Model: Model v6
Variety: ${_variety.value}
Weirdness: ${_weirdness.value}
Style Influence: ${_styleInfluence.value}
Audio Influence: ${_audioInfluence.value}

--- STYLE PROMPT (${_stylePrompt.value.length} / 1000 chars) ---
${_stylePrompt.value}

--- EXCLUDE STYLES (${_excludeText.value.length} / 1000 chars) ---
${_excludeText.value}

--- LYRICS MAP (${_lyricsMap.value.length} / 5000 chars) ---
${_lyricsMap.value}
=============================================""".trimIndent()
    copyToClipboard(context, "Suno Prompt Bundle", bundle)
  }

  fun setCuratedSearchQuery(q: String) {
    _curatedSearchQuery.value = q
    savedStateHandle[KEY_CURATED_QUERY] = q
  }

  fun setCuratedCategory(cat: String) {
    _curatedCategory.value = cat
    savedStateHandle[KEY_CURATED_CATEGORY] = cat
  }

  fun clearCuratedFilters() {
    _curatedSearchQuery.value = ""
    _curatedCategory.value = "All"
    savedStateHandle[KEY_CURATED_QUERY] = ""
    savedStateHandle[KEY_CURATED_CATEGORY] = "All"
  }

  fun toggleFavorite(prompt: CuratedSunoPrompt, onResult: ((isSaved: Boolean, removedEntity: FavoritePromptEntity?) -> Unit)? = null) {
    viewModelScope.launch {
      val isFav = favoriteIds.value.contains(prompt.id.toLong())
      if (isFav) {
        val existing = favoriteRepo.getFavoriteById(prompt.id.toLong())
        _lastDeletedFavorite.value = existing
        favoriteRepo.deleteFavorite(prompt.id.toLong())
        onResult?.invoke(false, existing)
      } else {
        favoriteRepo.insertFavorite(prompt)
        onResult?.invoke(true, null)
      }
    }
  }

  fun undoRemoveFavorite() {
    viewModelScope.launch {
      val removed = _lastDeletedFavorite.value ?: return@launch
      favoriteRepo.insertFavoriteEntity(removed)
      _lastDeletedFavorite.value = null
    }
  }

  fun recordGeneratedPrompt(
    prompt: String,
    source: String,
    lane: String = _activeLane.value,
    jobType: JobType = _jobType.value,
    bpm: Int? = _audioAnalysis.value?.bpm?.toInt()
  ) {
    if (prompt.isBlank()) return
    viewModelScope.launch {
      historyRepo.recordPrompt(
        prompt = prompt,
        source = source,
        lane = lane,
        jobType = jobType,
        bpm = bpm
      )
    }
  }

  fun addRecentPrompt(
    prompt: String,
    source: String = "Builder",
    lane: String = _activeLane.value
  ) {
    recordGeneratedPrompt(prompt = prompt, source = source, lane = lane)
  }

  fun recallPromptVariation(
    entry: PromptHistoryEntity,
    navigateToBuild: Boolean = false,
    context: Context? = null
  ) {
    val resolvedJobType = JobType.fromString(entry.jobType)
    _jobType.value = resolvedJobType
    _appliedTemplateId.value = null
    if (entry.lane.isNotBlank() && bankRepo.allLanes.contains(entry.lane)) {
      _activeLane.value = entry.lane
    }
    _stylePrompt.value = entry.prompt.take(STYLE_LIMIT)
    _lyricsMap.value = bankRepo.buildV6LyricsMap(_activeLane.value, resolvedJobType).take(LYRICS_LIMIT)
    updateSimplePrompt()
    resetHandoffSteps()
    if (navigateToBuild) {
      setTab(StudioTab.BUILD)
    }
    persistAllCoreState()
    if (context != null) {
      Toast.makeText(
        context,
        "Loaded ${entry.source} variation (${entry.lane}) into Build",
        Toast.LENGTH_SHORT
      ).show()
    }
  }

  fun deletePromptHistoryEntry(id: Long) {
    viewModelScope.launch {
      historyRepo.deleteEntry(id)
    }
  }

  fun clearPromptHistory() {
    viewModelScope.launch {
      historyRepo.clearHistory()
    }
  }

  fun copyPromptHistoryToClipboard(context: Context, includeSnapshot: Boolean = true) {
    viewModelScope.launch {
      val entries = historyRepo.getRecentSnapshot()
      val snapshot = if (includeSnapshot) currentComplianceSnapshot() else null
      if (entries.isEmpty() && snapshot == null) {
        Toast.makeText(context, "No prompt history entries to export.", Toast.LENGTH_SHORT).show()
        return@launch
      }
      val json = historyRepo.exportHistoryJson(entries, snapshot)
      copyToClipboard(context, "Prompt History JSON Backup", json)
    }
  }

  fun exportPromptHistoryToUri(context: Context, uri: Uri, includeSnapshot: Boolean = true) {
    viewModelScope.launch {
      val entries = historyRepo.getRecentSnapshot()
      val snapshot = if (includeSnapshot) currentComplianceSnapshot() else null
      val json = historyRepo.exportHistoryJson(entries, snapshot)
      val writeError: String? = withContext(Dispatchers.IO) {
        try {
          val stream = context.contentResolver.openOutputStream(uri)
          if (stream == null) {
            "Unable to open destination file."
          } else {
            stream.use { out ->
              out.write(json.toByteArray(Charsets.UTF_8))
              out.flush()
            }
            null
          }
        } catch (e: Exception) {
          e.localizedMessage ?: "Failed writing backup file."
        }
      }
      if (writeError == null) {
        Toast.makeText(context, "Saved ${entries.size} prompt(s) to JSON file", Toast.LENGTH_SHORT).show()
      } else {
        Toast.makeText(context, writeError, Toast.LENGTH_LONG).show()
      }
    }
  }

  fun validateHistoryBackupSchema(jsonStr: String): HistorySchemaValidationResult {
    return historyRepo.validateHistorySchema(jsonStr)
  }

  fun importPromptHistoryFromJson(
    context: Context,
    jsonStr: String,
    restoreSnapshot: Boolean = true,
    mode: HistoryImportMode = HistoryImportMode.MERGE
  ) {
    viewModelScope.launch {
      val result = historyRepo.importHistoryJson(jsonStr, mode = mode)
      if (restoreSnapshot && result.restoredSnapshot != null) {
        val before = currentComplianceSnapshot().copy(fixSummary = "Imported Backup Snapshot")
        _complianceUndoSnapshot.value = before
        savedStateHandle[KEY_COMPLIANCE_UNDO] = before.toJson()
        applyComplianceSnapshot(result.restoredSnapshot)
      }
      val modeWord = if (mode == HistoryImportMode.MERGE) "Merged" else "Replaced with"
      val msg = when {
        result.errorMessage != null && result.importedCount == 0 && result.restoredSnapshot == null ->
          result.errorMessage
        result.skippedCount > 0 ->
          "$modeWord ${result.importedCount} prompt(s) (${result.skippedCount} skipped)"
        result.restoredSnapshot != null && result.importedCount == 0 ->
          "Restored Studio Compliance Snapshot"
        result.restoredSnapshot != null ->
          "$modeWord ${result.importedCount} prompt(s) & restored snapshot"
        else ->
          "$modeWord ${result.importedCount} prompt(s) into Recent 20"
      }
      Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
  }

  fun importPromptHistoryFromUri(
    context: Context,
    uri: Uri,
    restoreSnapshot: Boolean = true,
    mode: HistoryImportMode = HistoryImportMode.MERGE
  ) {
    viewModelScope.launch {
      val readResult = withContext(Dispatchers.IO) {
        try {
          context.contentResolver.openInputStream(uri)?.use { stream ->
            val maxBytes = 2 * 1024 * 1024
            val bytes = stream.readNBytes(maxBytes)
            Pair(String(bytes, Charsets.UTF_8), null as String?)
          } ?: Pair("", "Unable to read selected JSON file.")
        } catch (e: Exception) {
          Pair("", e.localizedMessage ?: "Failed to open selected file.")
        }
      }
      val error = readResult.second
      if (error != null) {
        Toast.makeText(context, error, Toast.LENGTH_LONG).show()
        return@launch
      }
      importPromptHistoryFromJson(context, readResult.first, restoreSnapshot, mode)
    }
  }

  suspend fun buildFullStudioBackupJson(): String = withContext(Dispatchers.IO) {
    StudioBackupManager.exportFullStudioJson(
      activeLane = _activeLane.value,
      complianceSnapshot = currentComplianceSnapshot(),
      templates = promptTemplateRepo.getAllTemplatesSnapshot(),
      takes = takeRepo.getAllTakesSnapshot(),
      history = historyRepo.getRecentSnapshot(),
      favorites = favoriteRepo.getAllFavoritesSnapshot(),
      laneMixStates = _laneLayerStates.value,
      visualizerSensitivity = visualizerSensitivity.value,
      peakHoldEnabled = peakHoldEnabled.value,
      favoriteStructureIds = favoriteStructureIds.value,
      favoriteStyleIds = favoriteStyleIds.value
    )
  }

  fun copyFullStudioBackupToClipboard(context: Context) {
    viewModelScope.launch {
      val json = buildFullStudioBackupJson()
      copyToClipboard(context, "Full Studio Backup JSON", json)
    }
  }

  fun exportFullStudioBackupToUri(context: Context, uri: Uri) {
    viewModelScope.launch {
      val json = buildFullStudioBackupJson()
      val err: String? = withContext(Dispatchers.IO) {
        try {
          val stream = context.contentResolver.openOutputStream(uri)
          if (stream == null) "Unable to open destination file."
          else {
            stream.use { out ->
              out.write(json.toByteArray(Charsets.UTF_8))
              out.flush()
            }
            null
          }
        } catch (e: Exception) {
          e.localizedMessage ?: "Failed writing studio backup."
        }
      }
      Toast.makeText(
        context,
        err ?: "Saved Full Studio Backup (v2) JSON file",
        if (err == null) Toast.LENGTH_SHORT else Toast.LENGTH_LONG
      ).show()
    }
  }

  fun validateFullStudioBackup(jsonStr: String): UnifiedBackupValidationResult {
    return StudioBackupManager.validateBackup(jsonStr)
  }

  fun importFullStudioBackupJson(
    context: Context,
    jsonStr: String,
    mode: HistoryImportMode = HistoryImportMode.MERGE,
    restoreSnapshot: Boolean = true
  ) {
    viewModelScope.launch {
      val validation = StudioBackupManager.validateBackup(jsonStr)
      val payload = validation.payload
      if (!validation.isValid || payload == null) {
        Toast.makeText(context, validation.errorMessage ?: "Invalid studio backup JSON", Toast.LENGTH_LONG).show()
        return@launch
      }

      val replaceExisting = mode == HistoryImportMode.REPLACE
      withContext(Dispatchers.IO) {
        if (payload.templates.isNotEmpty() || replaceExisting) {
          promptTemplateRepo.restoreTemplates(payload.templates, replaceExisting)
          if (replaceExisting && payload.templates.isEmpty()) {
            promptTemplateRepo.ensureSeeded()
          }
        }
        if (payload.takes.isNotEmpty() || (replaceExisting && payload.version >= 2)) {
          takeRepo.restoreTakes(payload.takes, replaceExisting)
        }
        if (payload.favorites.isNotEmpty() || (replaceExisting && payload.version >= 2)) {
          favoriteRepo.restoreFavorites(payload.favorites, replaceExisting)
        }
        if (payload.history.isNotEmpty() || replaceExisting) {
          val histJson = historyRepo.exportHistoryJson(payload.history, null)
          if (payload.history.isNotEmpty()) {
            historyRepo.importHistoryJson(histJson, mode = mode)
          } else if (replaceExisting) {
            historyRepo.clearHistory()
          }
        }
      }

      if (payload.laneMix.isNotEmpty()) {
        val byName = payload.laneMix.associateBy { it.laneName }
        _laneLayerStates.value = _laneLayerStates.value.map { cur ->
          val m = byName[cur.laneName]
          if (m != null) cur.copy(isMuted = m.isMuted, isSoloed = m.isSoloed, level = m.level, layerTag = m.layerTag)
          else cur
        }
      }

      payload.preferences?.let { pref ->
        setVisualizerSensitivity(pref.visualizerSensitivity)
        setPeakHoldEnabled(pref.peakHoldEnabled)
      }

      if (payload.favoriteStructureIds.isNotEmpty() || replaceExisting) {
        val nextStructFavs = if (replaceExisting) payload.favoriteStructureIds else (favoriteStructureIds.value + payload.favoriteStructureIds)
        preferencesRepo.setFavoriteStructures(nextStructFavs)
      }
      if (payload.favoriteStyleIds.isNotEmpty() || replaceExisting) {
        val nextStyleFavs = if (replaceExisting) payload.favoriteStyleIds else (favoriteStyleIds.value + payload.favoriteStyleIds)
        preferencesRepo.setFavoriteStyles(nextStyleFavs)
      }

      if (restoreSnapshot && payload.complianceSnapshot != null) {
        payload.activeLane?.takeIf { bankRepo.allLanes.contains(it) }?.let { lane ->
          _activeLane.value = lane
          savedStateHandle[KEY_LANE] = lane
        }
        applyComplianceSnapshot(payload.complianceSnapshot)
      }

      val summary = listOfNotNull(
        if (payload.templates.isNotEmpty()) "${payload.templates.size} templates" else null,
        if (payload.takes.isNotEmpty()) "${payload.takes.size} takes" else null,
        if (payload.history.isNotEmpty()) "${payload.history.size} history" else null,
        if (payload.favorites.isNotEmpty()) "${payload.favorites.size} favorites" else null,
        if (payload.laneMix.isNotEmpty()) "${payload.laneMix.size} lanes" else null
      ).joinToString(", ").ifBlank { "Studio settings" }
      val verb = if (replaceExisting) "Restored" else "Merged"
      Toast.makeText(context, "$verb (${payload.formatLabel}): $summary", Toast.LENGTH_LONG).show()
    }
  }

  fun importFullStudioBackupFromUri(
    context: Context,
    uri: Uri,
    mode: HistoryImportMode = HistoryImportMode.MERGE,
    restoreSnapshot: Boolean = true
  ) {
    viewModelScope.launch {
      val readResult = withContext(Dispatchers.IO) {
        try {
          context.contentResolver.openInputStream(uri)?.use { stream ->
            val maxBytes = 4 * 1024 * 1024
            val bytes = stream.readNBytes(maxBytes)
            Pair(String(bytes, Charsets.UTF_8), null as String?)
          } ?: Pair("", "Unable to read selected backup file.")
        } catch (e: Exception) {
          Pair("", e.localizedMessage ?: "Failed to open backup file.")
        }
      }
      if (readResult.second != null) {
        Toast.makeText(context, readResult.second, Toast.LENGTH_LONG).show()
        return@launch
      }
      importFullStudioBackupJson(context, readResult.first, mode, restoreSnapshot)
    }
  }

  fun resetHandoffSteps() {
    _handoffStepsDone.value = emptySet()
    savedStateHandle[KEY_HANDOFF_STEPS] = intArrayOf()
  }

  fun copyHandoffStep(context: Context, step: Int) {
    val isPreserve = _jobType.value == JobType.PRESERVE
    when (step) {
      1 -> {
        val routeText = if (isPreserve) "Route: Extend | Audio Influence: ${_audioInfluence.value}" else "Route: Create (Standard)"
        copyToClipboard(context, "Route Guidance", routeText)
      }
      2 -> copyToClipboard(context, "Style Prompt", _stylePrompt.value)
      3 -> copyToClipboard(context, "Exclude Styles", _excludeText.value)
      4 -> copyToClipboard(context, "Lyrics Map", _lyricsMap.value)
      5 -> {
        val settingsText = "Model v6 · Variety ${_variety.value} · Weirdness ${_weirdness.value} · Style Influence ${_styleInfluence.value} · Audio Influence ${_audioInfluence.value}"
        copyToClipboard(context, "Suno Settings", settingsText)
      }
    }
    val next = _handoffStepsDone.value + step
    _handoffStepsDone.value = next
    savedStateHandle[KEY_HANDOFF_STEPS] = next.toIntArray()
  }

  fun toggleHandoffStep(step: Int) {
    val current = _handoffStepsDone.value
    val next = if (current.contains(step)) current - step else current + step
    _handoffStepsDone.value = next
    savedStateHandle[KEY_HANDOFF_STEPS] = next.toIntArray()
  }

  fun loadFullPreservePackageFromAnalysis() {
    val a = _audioAnalysis.value ?: return
    _jobType.value = JobType.PRESERVE
    setLane(a.suggestedLane)
    _stylePrompt.value = a.promptPreserve
    _lyricsMap.value = bankRepo.buildV6LyricsMap(a.suggestedLane, JobType.PRESERVE)
    if (bankRepo.excludeBanks.isNotEmpty()) {
      _excludeText.value = bankRepo.excludeBanks[0].text
    }
    setVariety(0)
    setWeirdness(25)
    setStyleInfluence(70)
    setAudioInfluence(80)
    updateSimplePrompt()
    resetHandoffSteps()
    persistAllCoreState()
    recordGeneratedPrompt(
      prompt = a.promptPreserve,
      source = "Send-to-Build",
      lane = a.suggestedLane,
      jobType = JobType.PRESERVE,
      bpm = a.bpm?.toInt()
    )
    setTab(StudioTab.BUILD)
  }

  fun exportTakes(context: Context, asJson: Boolean = true) {
    viewModelScope.launch {
      val takes = takesList.value
      if (takes.isEmpty()) {
        Toast.makeText(context, "No takes logged to export!", Toast.LENGTH_SHORT).show()
        return@launch
      }
      val content = if (asJson) {
        takeRepo.exportTakesJson(takes)
      } else {
        takeRepo.exportTakesPlainText(takes)
      }
      val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TITLE, "BooDa Beat Takes Export")
        putExtra(Intent.EXTRA_TEXT, content)
        type = if (asJson) "application/json" else "text/plain"
      }
      val shareIntent = Intent.createChooser(sendIntent, "Export Production Takes")
      shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      launchExternalChooser(context, shareIntent, "No share target app available on this device.")
    }
  }

  fun importTakes(context: Context, jsonStr: String) {
    viewModelScope.launch {
      val res = takeRepo.importTakesDetailed(jsonStr)
      val msg = when {
        res.errorMessage != null && res.importedCount == 0 -> res.errorMessage
        res.skippedCount > 0 -> "Imported ${res.importedCount} take(s) (${res.skippedCount} skipped)"
        else -> "Imported ${res.importedCount} take(s) into Logbook"
      }
      Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
  }

  fun sharePrompt(
    context: Context,
    title: String,
    text: String,
    source: String = "Share",
    lane: String = _activeLane.value
  ) {
    addRecentPrompt(text, source = source, lane = lane)
    val sendIntent = Intent().apply {
      action = Intent.ACTION_SEND
      putExtra(Intent.EXTRA_TITLE, title)
      putExtra(Intent.EXTRA_SUBJECT, title)
      putExtra(Intent.EXTRA_TEXT, text)
      type = "text/plain"
    }
    val shareIntent = Intent.createChooser(sendIntent, "Share Suno Style Prompt")
    shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    launchExternalChooser(context, shareIntent, "No share app available to handle text.")
  }

  fun exportFavorites(context: Context, asJson: Boolean = true) {
    viewModelScope.launch {
      val favs = allFavorites.value
      if (favs.isEmpty()) {
        Toast.makeText(context, "No favorites to export yet!", Toast.LENGTH_SHORT).show()
        return@launch
      }
      val content = if (asJson) {
        favoriteRepo.exportFavoritesJson(favs)
      } else {
        favoriteRepo.exportFavoritesPlainText(favs)
      }
      val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TITLE, "BooDa Beat Favorites Export")
        putExtra(Intent.EXTRA_TEXT, content)
        type = if (asJson) "application/json" else "text/plain"
      }
      val shareIntent = Intent.createChooser(sendIntent, "Export Favorite Prompts")
      shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      launchExternalChooser(context, shareIntent, "No share app available to handle favorites export.")
    }
  }

  fun importFavorites(context: Context, jsonStr: String) {
    viewModelScope.launch {
      val res = favoriteRepo.importFavoritesDetailed(jsonStr)
      val msg = when {
        res.errorMessage != null && res.importedCount == 0 -> res.errorMessage
        res.skippedCount > 0 -> "Imported ${res.importedCount} favorite(s) (${res.skippedCount} skipped)"
        else -> "Imported ${res.importedCount} favorite prompt(s)"
      }
      Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
  }

  private fun launchExternalChooser(context: Context, intent: Intent, fallbackMsg: String) {
    try {
      context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
      Toast.makeText(context, fallbackMsg, Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
      Toast.makeText(context, fallbackMsg, Toast.LENGTH_SHORT).show()
    }
  }

  private fun evaluateEnvironmentStatus(): EnvironmentStatus {
    val appCtx = getApplication<Application>()
    val isOnline = try {
      val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      val activeNet = cm?.activeNetwork
      val caps = if (activeNet != null) cm.getNetworkCapabilities(activeNet) else null
      caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    } catch (_: Exception) {
      true
    }
    val firebaseReady = try {
      if (FirebaseApp.getApps(appCtx).isEmpty()) {
        FirebaseApp.initializeApp(appCtx) != null
      } else {
        true
      }
    } catch (_: Exception) {
      false
    }
    return EnvironmentStatus(isOnline = isOnline, isFirebaseReady = firebaseReady)
  }

  private fun restoreFromSavedState() {
    val savedTabName = savedStateHandle.get<String>(KEY_TAB)
    _currentTab.value = savedTabName?.let {
      try { StudioTab.valueOf(it) } catch (_: Exception) { StudioTab.BUILD }
    } ?: StudioTab.BUILD

    val savedJob = savedStateHandle.get<String>(KEY_JOB_TYPE) ?: JobType.PRESERVE.value
    _jobType.value = JobType.fromString(savedJob)

    val savedLane = savedStateHandle.get<String>(KEY_LANE) ?: "Trap"
    _activeLane.value = savedLane

    _stylePrompt.value = savedStateHandle.get<String>(KEY_STYLE_PROMPT)
      ?: "$LOCK_LINE. Add $savedLane drums underneath only (${bankRepo.laneDrums(savedLane)}), spice only, sample stays lead."
    _lyricsMap.value = savedStateHandle.get<String>(KEY_LYRICS_MAP)
      ?: bankRepo.buildV6LyricsMap(savedLane, _jobType.value)
    _excludeText.value = savedStateHandle.get<String>(KEY_EXCLUDE_TEXT)
      ?: bankRepo.excludeBanks.firstOrNull()?.text.orEmpty()

    _variety.value = (savedStateHandle.get<Int>(KEY_VARIETY) ?: 0).coerceIn(0, 100)
    _weirdness.value = (savedStateHandle.get<Int>(KEY_WEIRDNESS) ?: 25).coerceIn(0, 100)
    _styleInfluence.value = (savedStateHandle.get<Int>(KEY_STYLE_INFLUENCE) ?: 70).coerceIn(0, 100)
    _audioInfluence.value = (savedStateHandle.get<Int>(KEY_AUDIO_INFLUENCE) ?: 80).coerceIn(0, 100)

    val savedSimple = savedStateHandle.get<String>(KEY_SIMPLE_PROMPT)
    if (savedSimple != null) {
      _simplePrompt.value = savedSimple
    } else {
      updateSimplePrompt()
    }

    _curatedSearchQuery.value = savedStateHandle.get<String>(KEY_CURATED_QUERY) ?: ""
    _curatedCategory.value = savedStateHandle.get<String>(KEY_CURATED_CATEGORY) ?: "All"
    _libraryQuery.value = savedStateHandle.get<String>(KEY_LIBRARY_QUERY) ?: ""
    _libraryFilterTrack.value = savedStateHandle.get<String>(KEY_LIBRARY_TRACK) ?: "All"
    _libraryFilterLane.value = savedStateHandle.get<String>(KEY_LIBRARY_LANE) ?: "All"
    _takeFilterResult.value = savedStateHandle.get<String>(KEY_TAKE_FILTER) ?: "ALL"
    _handoffStepsDone.value = savedStateHandle.get<IntArray>(KEY_HANDOFF_STEPS)?.toSet() ?: emptySet()
    _complianceUndoSnapshot.value = ComplianceSnapshot.fromJson(savedStateHandle.get<String>(KEY_COMPLIANCE_UNDO))
  }

  private fun persistAllCoreState() {
    savedStateHandle[KEY_TAB] = _currentTab.value.name
    savedStateHandle[KEY_JOB_TYPE] = _jobType.value.value
    savedStateHandle[KEY_LANE] = _activeLane.value
    savedStateHandle[KEY_STYLE_PROMPT] = _stylePrompt.value
    savedStateHandle[KEY_LYRICS_MAP] = _lyricsMap.value
    savedStateHandle[KEY_EXCLUDE_TEXT] = _excludeText.value
    savedStateHandle[KEY_VARIETY] = _variety.value
    savedStateHandle[KEY_WEIRDNESS] = _weirdness.value
    savedStateHandle[KEY_STYLE_INFLUENCE] = _styleInfluence.value
    savedStateHandle[KEY_AUDIO_INFLUENCE] = _audioInfluence.value
    savedStateHandle[KEY_SIMPLE_PROMPT] = _simplePrompt.value
  }

  internal fun setAnalysisForTest(result: AudioAnalysisResult) {
    _audioAnalysis.value = result
  }

  internal fun setPendingTranscriptionForTest(wavBytes: ByteArray, target: TranscriptionTarget) {
    lastTranscriptionWavBytes = wavBytes
    lastTranscriptionTarget = target
  }

  internal fun setPendingSearchQueryForTest(query: String) {
    lastSearchQuery = query
  }

  internal fun refreshConnectivityFromEnvironment() {
    val env = environmentStatusProvider()
    if (!env.isOnline) {
      _connectivityState.value = _connectivityState.value.copy(
        isNetworkOnline = false,
        firebaseHealth = FirebaseHealthStatus.OFFLINE,
        geminiHealth = GeminiHealthStatus.OFFLINE,
        lastErrorMessage = "Device offline — reconnect to reach Firebase & Gemini. Local studio tools stay active.",
        isRetrying = false
      )
    } else if (!env.isFirebaseReady) {
      _connectivityState.value = _connectivityState.value.copy(
        isNetworkOnline = true,
        firebaseHealth = FirebaseHealthStatus.UNREACHABLE,
        geminiHealth = GeminiHealthStatus.HEALTHY,
        lastErrorMessage = "Firebase service is unreachable. Local studio tools stay active.",
        isRetrying = false
      )
    } else {
      _connectivityState.value = _connectivityState.value.copy(
        isNetworkOnline = true,
        firebaseHealth = FirebaseHealthStatus.HEALTHY,
        geminiHealth = GeminiHealthStatus.HEALTHY,
        lastErrorMessage = null,
        isRetrying = false
      )
    }
  }

  private fun registerNetworkCallbackSafely() {
    try {
      val appCtx = getApplication<Application>()
      val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
      val cb = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
          updateConnectivityOnNetworkChange(isOnline = true)
        }

        override fun onLost(network: Network) {
          updateConnectivityOnNetworkChange(isOnline = false)
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
          val hasNet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
          updateConnectivityOnNetworkChange(isOnline = hasNet)
        }
      }
      cm.registerDefaultNetworkCallback(cb)
      connectivityManagerRef = cm
      networkCallback = cb
    } catch (_: Exception) {
      // Ignore on restricted environments
    }
  }

  internal fun updateConnectivityOnNetworkChange(isOnline: Boolean) {
    val current = _connectivityState.value
    if (!isOnline) {
      _connectivityState.value = current.copy(
        isNetworkOnline = false,
        firebaseHealth = FirebaseHealthStatus.OFFLINE,
        geminiHealth = GeminiHealthStatus.OFFLINE,
        lastErrorMessage = "Device offline — reconnect to use Cloud AI. Local DSP, 41 lanes, and Builder stay active.",
        isRetrying = false,
        isBannerDismissed = false
      )
    } else {
      val env = environmentStatusProvider()
      val nextFirebase = if (env.isFirebaseReady) {
        if (current.firebaseHealth == FirebaseHealthStatus.OFFLINE ||
          current.firebaseHealth == FirebaseHealthStatus.INITIALIZING
        ) {
          FirebaseHealthStatus.HEALTHY
        } else {
          current.firebaseHealth
        }
      } else {
        FirebaseHealthStatus.UNREACHABLE
      }
      val nextGemini = if (current.geminiHealth == GeminiHealthStatus.OFFLINE) {
        GeminiHealthStatus.HEALTHY
      } else {
        current.geminiHealth
      }
      val stillHasError = nextFirebase != FirebaseHealthStatus.HEALTHY || nextGemini != GeminiHealthStatus.HEALTHY
      _connectivityState.value = current.copy(
        isNetworkOnline = true,
        firebaseHealth = nextFirebase,
        geminiHealth = nextGemini,
        lastErrorMessage = if (stillHasError) current.lastErrorMessage else null,
        isRetrying = false
      )
    }
  }

  private fun recordOfflineOrFirebasePreflightFailure(
    env: EnvironmentStatus,
    failedRequest: FailedCloudRequestType
  ) {
    if (!env.isOnline) {
      _connectivityState.value = _connectivityState.value.copy(
        isNetworkOnline = false,
        firebaseHealth = FirebaseHealthStatus.OFFLINE,
        geminiHealth = GeminiHealthStatus.OFFLINE,
        lastErrorMessage = "Offline — reconnect for ${failedRequest.label}. Local tools stay usable.",
        lastFailedRequest = failedRequest,
        isRetrying = false,
        isBannerDismissed = false
      )
    } else if (!env.isFirebaseReady) {
      _connectivityState.value = _connectivityState.value.copy(
        isNetworkOnline = true,
        firebaseHealth = FirebaseHealthStatus.UNREACHABLE,
        geminiHealth = GeminiHealthStatus.HEALTHY,
        lastErrorMessage = "Firebase unavailable for ${failedRequest.label}. Local studio tools stay usable.",
        lastFailedRequest = failedRequest,
        isRetrying = false,
        isBannerDismissed = false
      )
    }
  }

  private fun classifyAndRecordCloudFailure(
    error: Throwable,
    failedRequest: FailedCloudRequestType
  ) {
    val msg = error.localizedMessage ?: error.message ?: ""
    val lower = msg.lowercase()
    val env = environmentStatusProvider()
    if (!env.isOnline) {
      recordOfflineOrFirebasePreflightFailure(env, failedRequest)
      return
    }
    if (error is TimeoutCancellationException) {
      _connectivityState.value = _connectivityState.value.copy(
        isNetworkOnline = true,
        firebaseHealth = if (env.isFirebaseReady) FirebaseHealthStatus.HEALTHY else FirebaseHealthStatus.UNREACHABLE,
        geminiHealth = GeminiHealthStatus.TIMED_OUT,
        lastErrorMessage = "Gemini timed out during ${failedRequest.label}. Local tools stay usable.",
        lastFailedRequest = failedRequest,
        isRetrying = false,
        isBannerDismissed = false
      )
    } else if (
      lower.contains("app check") ||
      lower.contains("appcheck") ||
      lower.contains("firebase") ||
      lower.contains("403") ||
      lower.contains("permission") ||
      lower.contains("unauthenticated")
    ) {
      _connectivityState.value = _connectivityState.value.copy(
        isNetworkOnline = true,
        firebaseHealth = FirebaseHealthStatus.UNREACHABLE,
        geminiHealth = GeminiHealthStatus.HEALTHY,
        lastErrorMessage = msg.ifBlank { "Firebase App Check/Auth unreachable. Tap Retry to re-probe." },
        lastFailedRequest = failedRequest,
        isRetrying = false,
        isBannerDismissed = false
      )
    } else {
      _connectivityState.value = _connectivityState.value.copy(
        isNetworkOnline = true,
        firebaseHealth = if (env.isFirebaseReady) FirebaseHealthStatus.HEALTHY else FirebaseHealthStatus.UNREACHABLE,
        geminiHealth = GeminiHealthStatus.UNREACHABLE,
        lastErrorMessage = msg.ifBlank { "Gemini unreachable during ${failedRequest.label}. Tap Retry." },
        lastFailedRequest = failedRequest,
        isRetrying = false,
        isBannerDismissed = false
      )
    }
  }

  private fun markCloudServicesHealthy() {
    _connectivityState.value = _connectivityState.value.copy(
      isNetworkOnline = true,
      firebaseHealth = FirebaseHealthStatus.HEALTHY,
      geminiHealth = GeminiHealthStatus.HEALTHY,
      lastErrorMessage = null,
      lastFailedRequest = null,
      isRetrying = false,
      isBannerDismissed = false
    )
  }

  fun dismissConnectivityBanner() {
    _connectivityState.value = _connectivityState.value.copy(isBannerDismissed = true)
  }

  fun retryConnectionAndLastRequest() {
    val pendingRequest = _connectivityState.value.lastFailedRequest
    _connectivityState.value = _connectivityState.value.copy(
      isRetrying = true,
      isBannerDismissed = false
    )

    var env = environmentStatusProvider()
    if (env.isOnline && !env.isFirebaseReady) {
      configureAppCheck(getApplication(), null)
      env = environmentStatusProvider()
    }

    if (!env.isOnline) {
      _connectivityState.value = _connectivityState.value.copy(
        isNetworkOnline = false,
        firebaseHealth = FirebaseHealthStatus.OFFLINE,
        geminiHealth = GeminiHealthStatus.OFFLINE,
        lastErrorMessage = "Still offline — reconnect and tap Retry. Local tools remain active.",
        isRetrying = false,
        isBannerDismissed = false
      )
      return
    }

    if (!env.isFirebaseReady) {
      _connectivityState.value = _connectivityState.value.copy(
        isNetworkOnline = true,
        firebaseHealth = FirebaseHealthStatus.UNREACHABLE,
        geminiHealth = GeminiHealthStatus.HEALTHY,
        lastErrorMessage = "Firebase still unreachable after re-probe. Tap Retry shortly.",
        isRetrying = false,
        isBannerDismissed = false
      )
      return
    }

    _connectivityState.value = _connectivityState.value.copy(
      isNetworkOnline = true,
      firebaseHealth = FirebaseHealthStatus.HEALTHY,
      geminiHealth = GeminiHealthStatus.HEALTHY,
      lastErrorMessage = null,
      isRetrying = false,
      isBannerDismissed = false
    )

    when (pendingRequest) {
      FailedCloudRequestType.BEAT_CONSULTATION -> retryAiConsultation()
      FailedCloudRequestType.MIC_TRANSCRIPTION -> retryLastTranscription()
      FailedCloudRequestType.SEARCH_GROUNDING -> {
        if (lastSearchQuery.isNotBlank()) {
          searchSunoKnowledge(lastSearchQuery)
        }
      }
      null -> Unit
    }
  }

  internal fun reportConnectivityStateForTest(state: GlobalConnectivityState) {
    _connectivityState.value = state
  }

  private fun initializeLaneLayerStates() {
    val lanes = bankRepo.allLanes.ifEmpty { bankRepo.expansionLanes.map { it.name } }
    _laneLayerStates.value = lanes.mapIndexed { index, laneName ->
      val profile = bankRepo.laneTempoProfile(laneName)
      val defaultTag = when {
        laneName.contains("808", ignoreCase = true) ||
          laneName.contains("slab", ignoreCase = true) ||
          laneName.contains("amapiano", ignoreCase = true) -> StudioLayerTag.EIGHT_OH_EIGHT
        laneName.contains("soul", ignoreCase = true) ||
          laneName.contains("gospel", ignoreCase = true) -> StudioLayerTag.SAMPLE_LOCK
        laneName.contains("rage", ignoreCase = true) ||
          laneName.contains("glitch", ignoreCase = true) ||
          laneName.contains("phonk", ignoreCase = true) -> StudioLayerTag.FX_RISER
        laneName.contains("plugg", ignoreCase = true) ||
          laneName.contains("jazz", ignoreCase = true) ||
          laneName.contains("cloud", ignoreCase = true) -> StudioLayerTag.CHOP_MELODY
        laneName.contains("detroit", ignoreCase = true) ||
          laneName.contains("florida", ignoreCase = true) -> StudioLayerTag.TOPS_HATS
        else -> StudioLayerTag.CANVAS_DRUMS
      }
      StudioLaneLayerState(
        laneIndex = index + 1,
        laneName = laneName,
        bpmRange = "${profile.bpmMin}-${profile.bpmMax} BPM",
        genreFamily = profile.genreFamily,
        regionTag = profile.regionTag,
        drumTexture = bankRepo.laneDrums(laneName),
        isVerified = profile.isVerified,
        isMuted = false,
        isSoloed = false,
        level = if (laneName == _activeLane.value) 0.90f else 0.80f,
        layerTag = defaultTag
      )
    }
  }

  fun toggleLaneMute(laneName: String) {
    _laneLayerStates.value = _laneLayerStates.value.map { layer ->
      if (layer.laneName == laneName) layer.copy(isMuted = !layer.isMuted) else layer
    }
  }

  fun toggleLaneSolo(laneName: String) {
    _laneLayerStates.value = _laneLayerStates.value.map { layer ->
      if (layer.laneName == laneName) layer.copy(isSoloed = !layer.isSoloed) else layer
    }
  }

  fun setLaneLevel(laneName: String, level: Float) {
    val clamped = level.coerceIn(0f, 1f)
    _laneLayerStates.value = _laneLayerStates.value.map { layer ->
      if (layer.laneName == laneName) layer.copy(level = clamped) else layer
    }
  }

  fun setLaneLayerTag(laneName: String, tag: StudioLayerTag) {
    _laneLayerStates.value = _laneLayerStates.value.map { layer ->
      if (layer.laneName == laneName) layer.copy(layerTag = tag) else layer
    }
  }

  fun resetAllLaneMixers() {
    initializeLaneLayerStates()
  }

  fun applyProductionGridMixToBuild(
    context: Context? = null,
    switchToBuild: Boolean = true
  ) {
    val layers = _laneLayerStates.value
    if (layers.isEmpty()) return
    val anySoloed = layers.any { it.isSoloed }
    val audible = layers.filter { it.isAudible(anySoloed) }
    val lead = audible.maxByOrNull { (if (it.isSoloed) 2f else 0f) + it.level }
    if (lead != null && lead.laneName != _activeLane.value) {
      _activeLane.value = lead.laneName
      savedStateHandle[KEY_LANE] = lead.laneName
      _lyricsMap.value = bankRepo.buildV6LyricsMap(lead.laneName, _jobType.value).take(LYRICS_LIMIT)
      savedStateHandle[KEY_LYRICS_MAP] = _lyricsMap.value
    }

    val synthesizedStyle = SunoWorkstationPromptEngine.synthesizeBuildStyleFromLayers(
      layers = layers,
      activeLane = _activeLane.value,
      jobType = _jobType.value
    )
    _stylePrompt.value = synthesizedStyle
    _appliedTemplateId.value = null
    savedStateHandle[KEY_STYLE_PROMPT] = synthesizedStyle
    updateSimplePrompt()
    resetHandoffSteps()
    recordGeneratedPrompt(synthesizedStyle, source = "Studio Grid", lane = _activeLane.value)
    if (switchToBuild) {
      setTab(StudioTab.BUILD)
    }
    if (context != null) {
      val count = audible.size
      Toast.makeText(
        context,
        "Synced $count active layer(s) from 41-Lane Studio Grid to Build",
        Toast.LENGTH_SHORT
      ).show()
    }
  }

  fun toggleWorkstationChipForBuild(
    chip: WorkstationTagChip,
    context: Context? = null
  ): String? {
    val outcome = SunoWorkstationPromptEngine.toggleTagInStylePrompt(
      currentStyle = _stylePrompt.value,
      token = chip.token,
      preserveLockLine = _jobType.value == JobType.PRESERVE,
      maxChars = STYLE_LIMIT
    )
    if (outcome.blockedReason != null) {
      if (context != null) {
        Toast.makeText(context, outcome.blockedReason, Toast.LENGTH_SHORT).show()
      }
      return outcome.blockedReason
    }
    if (outcome.updatedPrompt != _stylePrompt.value) {
      updateStylePrompt(outcome.updatedPrompt)
    }
    return null
  }

  fun toggleWorkstationChipForSimple(
    chip: WorkstationTagChip,
    context: Context? = null
  ): String? {
    val outcome = SunoWorkstationPromptEngine.toggleTagInSimplePrompt(
      currentSimple = _simplePrompt.value,
      token = chip.token,
      preserveLockLine = _jobType.value == JobType.PRESERVE,
      styleHeaderCap = STYLE_LIMIT,
      totalCap = SIMPLE_WORKING_LIMIT
    )
    if (outcome.blockedReason != null) {
      if (context != null) {
        Toast.makeText(context, outcome.blockedReason, Toast.LENGTH_SHORT).show()
      }
      return outcome.blockedReason
    }
    if (outcome.updatedPrompt != _simplePrompt.value) {
      updateSimplePrompt(outcome.updatedPrompt)
    }
    return null
  }

  // =========================================================================
  // Feature 1: Genre & Style Template Picker Actions
  // =========================================================================

  fun setTemplatePickerQuery(query: String) {
    _templatePickerQuery.value = query
  }

  fun setTemplatePickerGenre(genre: String) {
    _templatePickerGenre.value = genre
  }

  fun setTemplatePickerLane(lane: String) {
    _templatePickerLane.value = lane
  }

  fun setTemplatePickerMode(mode: String) {
    _templatePickerMode.value = mode
  }

  fun setTemplatePickerTarget(target: TemplateApplyTarget) {
    _templatePickerTarget.value = target
  }

  fun clearTemplatePickerFilters() {
    _templatePickerQuery.value = ""
    _templatePickerGenre.value = "All"
    _templatePickerLane.value = "All"
    _templatePickerMode.value = "All"
  }

  fun applyGenreTemplate(
    item: GenreTemplateItem,
    modeOverride: JobType? = null,
    target: TemplateApplyTarget = _templatePickerTarget.value,
    navigateAfterApply: Boolean = false,
    context: Context? = null
  ) {
    val resolvedMode = modeOverride ?: item.recommendedMode
    val priorSnapshot = TemplateWorkspaceUndoSnapshot(
      templateTitle = item.title,
      target = target,
      jobType = _jobType.value,
      activeLane = _activeLane.value,
      stylePrompt = _stylePrompt.value,
      lyricsMap = _lyricsMap.value,
      excludeText = _excludeText.value,
      simplePrompt = _simplePrompt.value,
      variety = _variety.value,
      weirdness = _weirdness.value,
      styleInfluence = _styleInfluence.value,
      audioInfluence = _audioInfluence.value,
      appliedTemplateId = _appliedTemplateId.value
    )
    _templatePickerUndoSnapshot.value = priorSnapshot

    val resolvedStyle = item.resolveStyle(resolvedMode)
    val resolvedLyrics = item.resolveLyrics(resolvedMode)
    val resolvedExclude = item.excludeText.trim().take(EXCLUDE_LIMIT)
    val sliders = item.resolveSliders(resolvedMode)
    val resolvedSimple = item.resolveSimplePrompt(resolvedMode)

    if (target == TemplateApplyTarget.BOTH || target == TemplateApplyTarget.BUILD_ONLY) {
      _jobType.value = resolvedMode
      if (item.lane.isNotBlank()) {
        _activeLane.value = item.lane
      }
      _stylePrompt.value = resolvedStyle
      _lyricsMap.value = resolvedLyrics
      _excludeText.value = resolvedExclude
      _variety.value = sliders.variety
      _weirdness.value = sliders.weirdness
      _styleInfluence.value = sliders.styleInfluence
      _audioInfluence.value = sliders.audioInfluence
      _appliedTemplateId.value = item.roomTemplateId
      _complianceUndoSnapshot.value = null
      savedStateHandle.remove<String>(KEY_COMPLIANCE_UNDO)
      resetHandoffSteps()
    }

    if (target == TemplateApplyTarget.BOTH || target == TemplateApplyTarget.SIMPLE_ONLY) {
      _simplePrompt.value = resolvedSimple
      if (target == TemplateApplyTarget.SIMPLE_ONLY && item.lane.isNotBlank()) {
        // Keep Simple prompt self-contained; leave Build 3-box fields untouched on SIMPLE_ONLY
      }
    }

    _lastAppliedGenreTemplateId.value = item.id
    persistAllCoreState()
    recordGeneratedPrompt(
      prompt = if (target == TemplateApplyTarget.SIMPLE_ONLY) resolvedSimple else resolvedStyle,
      source = "Template Picker",
      lane = item.lane,
      jobType = resolvedMode
    )

    item.roomTemplateId?.let { templateId ->
      viewModelScope.launch(Dispatchers.IO) {
        promptTemplateRepo.recordUsage(templateId)
      }
    }

    if (navigateAfterApply) {
      when (target) {
        TemplateApplyTarget.SIMPLE_ONLY -> setTab(StudioTab.SIMPLE)
        TemplateApplyTarget.BOTH, TemplateApplyTarget.BUILD_ONLY -> setTab(StudioTab.BUILD)
      }
    }

    if (context != null) {
      Toast.makeText(
        context,
        "Loaded '${item.title}' -> ${target.label}",
        Toast.LENGTH_SHORT
      ).show()
    }
  }

  fun undoGenreTemplateApply(context: Context? = null) {
    val prev = _templatePickerUndoSnapshot.value ?: return
    _jobType.value = prev.jobType
    _activeLane.value = prev.activeLane
    _stylePrompt.value = prev.stylePrompt
    _lyricsMap.value = prev.lyricsMap
    _excludeText.value = prev.excludeText
    _simplePrompt.value = prev.simplePrompt
    _variety.value = prev.variety
    _weirdness.value = prev.weirdness
    _styleInfluence.value = prev.styleInfluence
    _audioInfluence.value = prev.audioInfluence
    _appliedTemplateId.value = prev.appliedTemplateId
    _templatePickerUndoSnapshot.value = null
    _lastAppliedGenreTemplateId.value = null
    persistAllCoreState()
    if (context != null) {
      Toast.makeText(context, "Restored workstation prior to '${prev.templateTitle}'", Toast.LENGTH_SHORT).show()
    }
  }

  fun dismissGenreTemplateUndo() {
    _templatePickerUndoSnapshot.value = null
  }

  // =========================================================================
  // Feature 2: Saved Prompt Sessions (Room Persistence)
  // =========================================================================

  fun setSessionSearchQuery(query: String) {
    _sessionSearchQuery.value = query
  }

  fun setSessionModeFilter(mode: String) {
    _sessionModeFilter.value = mode
  }

  private fun extractCurrentBpmHint(): String {
    val measuredBpm = _audioAnalysis.value?.takeIf { it.isAudioMeasured }?.bpm
    if (measuredBpm != null && measuredBpm > 0.0) {
      return "${measuredBpm.toInt()} BPM"
    }
    val match = Regex("""\b(\d{2,3})\s*BPM\b""", RegexOption.IGNORE_CASE)
      .find("${_stylePrompt.value} ${_simplePrompt.value}")
    return match?.let { "${it.groupValues[1]} BPM" } ?: ""
  }

  fun autoCapturePromptSession(captureSource: String) {
    if (_stylePrompt.value.isBlank() && _lyricsMap.value.isBlank() && _simplePrompt.value.isBlank()) {
      return
    }
    val snapshotTitle = ""
    val snapshotStyle = _stylePrompt.value
    val snapshotLyrics = _lyricsMap.value
    val snapshotExclude = _excludeText.value
    val snapshotSimple = _simplePrompt.value
    val snapshotLane = _activeLane.value
    val snapshotJob = _jobType.value
    val snapshotVariety = _variety.value
    val snapshotWeirdness = _weirdness.value
    val snapshotStyleInf = _styleInfluence.value
    val snapshotAudioInf = _audioInfluence.value
    val snapshotBpm = extractCurrentBpmHint()

    viewModelScope.launch(Dispatchers.IO) {
      val id = sessionRepo.saveSession(
        title = snapshotTitle,
        stylePrompt = snapshotStyle,
        lyricsMap = snapshotLyrics,
        excludeText = snapshotExclude,
        simplePrompt = snapshotSimple,
        activeLane = snapshotLane,
        jobType = snapshotJob,
        variety = snapshotVariety,
        weirdness = snapshotWeirdness,
        styleInfluence = snapshotStyleInf,
        audioInfluence = snapshotAudioInf,
        bpmHint = snapshotBpm,
        captureSource = captureSource
      )
      _activeSessionId.value = id
    }
  }

  fun saveCurrentSession(
    title: String = "",
    captureSource: String = "Manual",
    context: Context? = null
  ) {
    val snapshotTitle = title.trim()
    val snapshotStyle = _stylePrompt.value
    val snapshotLyrics = _lyricsMap.value
    val snapshotExclude = _excludeText.value
    val snapshotSimple = _simplePrompt.value
    val snapshotLane = _activeLane.value
    val snapshotJob = _jobType.value
    val snapshotVariety = _variety.value
    val snapshotWeirdness = _weirdness.value
    val snapshotStyleInf = _styleInfluence.value
    val snapshotAudioInf = _audioInfluence.value
    val snapshotBpm = extractCurrentBpmHint()
    val labelForToast = snapshotTitle.ifBlank {
      PromptSessionEntity.buildFallbackTitle(snapshotLane, snapshotBpm, snapshotJob)
    }

    viewModelScope.launch(Dispatchers.IO) {
      val id = sessionRepo.saveSession(
        title = snapshotTitle,
        stylePrompt = snapshotStyle,
        lyricsMap = snapshotLyrics,
        excludeText = snapshotExclude,
        simplePrompt = snapshotSimple,
        activeLane = snapshotLane,
        jobType = snapshotJob,
        variety = snapshotVariety,
        weirdness = snapshotWeirdness,
        styleInfluence = snapshotStyleInf,
        audioInfluence = snapshotAudioInf,
        bpmHint = snapshotBpm,
        captureSource = captureSource
      )
      _activeSessionId.value = id
    }
    if (context != null) {
      Toast.makeText(context, "Saved session '$labelForToast'", Toast.LENGTH_SHORT).show()
    }
  }

  fun reopenSavedSession(
    session: PromptSessionEntity,
    navigateToBuild: Boolean = true,
    context: Context? = null
  ) {
    val resolvedJob = session.resolveJobType()
    _jobType.value = resolvedJob
    if (session.activeLane.isNotBlank()) {
      _activeLane.value = session.activeLane
    }
    _stylePrompt.value = session.stylePrompt.take(STYLE_LIMIT)
    _lyricsMap.value = session.lyricsMap.take(LYRICS_LIMIT)
    _excludeText.value = session.excludeText.take(EXCLUDE_LIMIT)
    _variety.value = session.variety.coerceIn(0, 100)
    _weirdness.value = session.weirdness.coerceIn(0, 100)
    _styleInfluence.value = session.styleInfluence.coerceIn(0, 100)
    _audioInfluence.value = session.audioInfluence.coerceIn(0, 100)
    if (session.simplePrompt.isNotBlank()) {
      _simplePrompt.value = session.simplePrompt.take(SIMPLE_WORKING_LIMIT)
    } else {
      updateSimplePrompt()
    }
    _activeSessionId.value = session.id
    _appliedTemplateId.value = null
    _complianceUndoSnapshot.value = null
    savedStateHandle.remove<String>(KEY_COMPLIANCE_UNDO)
    resetHandoffSteps()
    persistAllCoreState()
    if (navigateToBuild) {
      setTab(StudioTab.BUILD)
    }
    if (context != null) {
      Toast.makeText(context, "Reopened '${session.resolveDisplayTitle()}'", Toast.LENGTH_SHORT).show()
    }
  }

  fun renameSavedSession(
    id: Long,
    newTitle: String,
    context: Context? = null
  ) {
    val cleanTitle = newTitle.trim().take(80)
    viewModelScope.launch(Dispatchers.IO) {
      sessionRepo.renameSession(id = id, newTitle = cleanTitle)
    }
    if (context != null) {
      val msg = if (cleanTitle.isBlank()) "Reset session title to auto label" else "Renamed session to '$cleanTitle'"
      Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
  }

  fun deleteSavedSession(
    session: PromptSessionEntity,
    context: Context? = null
  ) {
    _lastDeletedSession.value = session
    viewModelScope.launch(Dispatchers.IO) {
      sessionRepo.deleteSession(session.id)
      if (_activeSessionId.value == session.id) {
        _activeSessionId.value = null
      }
    }
    if (context != null) {
      Toast.makeText(context, "Deleted '${session.resolveDisplayTitle()}'", Toast.LENGTH_SHORT).show()
    }
  }

  fun undoDeleteSavedSession(context: Context? = null) {
    val deleted = _lastDeletedSession.value ?: return
    _lastDeletedSession.value = null
    viewModelScope.launch(Dispatchers.IO) {
      val restoredId = sessionRepo.restoreSession(deleted)
      _activeSessionId.value = restoredId
    }
    if (context != null) {
      Toast.makeText(context, "Restored '${deleted.resolveDisplayTitle()}'", Toast.LENGTH_SHORT).show()
    }
  }

  fun dismissSessionDeleteUndo() {
    _lastDeletedSession.value = null
  }

  fun toggleSessionBatchSelection(sessionId: Long) {
    val current = _batchSelectedSessionIds.value
    _batchSelectedSessionIds.value = if (current.contains(sessionId)) {
      current - sessionId
    } else {
      current + sessionId
    }
  }

  fun selectAllFilteredSessions(filteredSessions: List<PromptSessionEntity>) {
    _batchSelectedSessionIds.value = filteredSessions.map { it.id }.toSet()
  }

  fun clearSessionBatchSelection() {
    _batchSelectedSessionIds.value = emptySet()
  }

  fun shareSavedSession(context: Context, session: PromptSessionEntity) {
    val text = SessionBatchExportFormatter.buildSingleShareText(session)
    sharePrompt(
      context = context,
      title = session.resolveDisplayTitle(),
      text = text,
      source = "Session Share",
      lane = session.activeLane
    )
  }

  fun shareSavedSessionsBatch(context: Context, sessionsToExport: List<PromptSessionEntity>) {
    if (sessionsToExport.isEmpty()) {
      Toast.makeText(context, "Select at least one session to share", Toast.LENGTH_SHORT).show()
      return
    }
    val bundleText = SessionBatchExportFormatter.buildBatchExportText(sessionsToExport)
    val sendIntent = Intent().apply {
      action = Intent.ACTION_SEND
      putExtra(Intent.EXTRA_TITLE, "BooDa Sessions Export (${sessionsToExport.size})")
      putExtra(Intent.EXTRA_SUBJECT, "BooDa Beat Enhancer · ${sessionsToExport.size} Suno v6 Sessions")
      putExtra(Intent.EXTRA_TEXT, bundleText)
      type = "text/plain"
    }
    val chooser = Intent.createChooser(sendIntent, "Share ${sessionsToExport.size} Prompt Session(s)")
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    launchExternalChooser(context, chooser, "No share app available on this device.")
  }

  fun exportSessionsBatchToUri(
    context: Context,
    uri: Uri,
    sessionsToExport: List<PromptSessionEntity>,
    filename: String
  ) {
    val payload = SessionBatchExportFormatter.buildBatchExportText(sessionsToExport)
    viewModelScope.launch {
      val error = withContext(Dispatchers.IO) {
        try {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(payload.toByteArray(Charsets.UTF_8))
            out.flush()
          } ?: return@withContext "Unable to open destination file."
          null
        } catch (e: Exception) {
          e.localizedMessage ?: "Failed to save batch sessions file."
        }
      }
      if (error == null) {
        Toast.makeText(
          context,
          "Exported ${sessionsToExport.size} session(s) to $filename",
          Toast.LENGTH_LONG
        ).show()
      } else {
        Toast.makeText(context, error, Toast.LENGTH_LONG).show()
      }
    }
  }

  // =========================================================================
  // Feature 3: Visual 16-Section Track Sequencer Actions + Cold-Start Persistence
  // =========================================================================

  private fun restorePersistedSequencerState() {
    val savedSectionsJson = preferencesRepo.getSavedSequencerSectionsJson()
    val savedLanesJson = preferencesRepo.getSavedSequencerLaneAssignmentsJson()
    val savedBpm = preferencesRepo.getSavedSyncedBpm()
    val savedKey = preferencesRepo.getSavedSyncedKey()

    _syncedBpm.value = savedBpm
    _syncedKey.value = savedKey

    if (!savedSectionsJson.isNullOrBlank()) {
      val restoredSections = SequencerStateSerializer.deserializeSections(savedSectionsJson)
      _sequencerSections.value = restoredSections
      if (restoredSections.none { it.id == _selectedSequencerSectionId.value }) {
        _selectedSequencerSectionId.value = restoredSections.firstOrNull()?.id ?: "sec_01_intro"
      }
    }

    if (!savedLanesJson.isNullOrBlank()) {
      val restoredLanes = SequencerStateSerializer.deserializeLaneAssignments(
        json = savedLanesJson,
        availablePresets = allSequencerPresets.value
      )
      _sequencerLaneAssignments.value = restoredLanes
    }
  }

  private fun persistSequencerState() {
    preferencesRepo.setSavedSequencerSectionsJson(
      SequencerStateSerializer.serializeSections(_sequencerSections.value)
    )
    preferencesRepo.setSavedSequencerLaneAssignmentsJson(
      SequencerStateSerializer.serializeLaneAssignments(_sequencerLaneAssignments.value)
    )
    preferencesRepo.setSavedSyncedBpm(_syncedBpm.value)
    preferencesRepo.setSavedSyncedKey(_syncedKey.value)
  }

  fun selectSequencerSection(sectionId: String) {
    if (_sequencerSections.value.any { it.id == sectionId }) {
      _selectedSequencerSectionId.value = sectionId
    }
  }

  fun moveSequencerSection(fromIndex: Int, toIndex: Int) {
    val updated = TrackSequencerEngine.reorderSections(_sequencerSections.value, fromIndex, toIndex)
    if (updated != _sequencerSections.value) {
      _sequencerSections.value = updated
      syncSequencerToLyricsMap(updated)
      persistSequencerState()
    }
  }

  fun setSequencerSectionBarLength(sectionId: String, barLength: Int) {
    val updated = TrackSequencerEngine.setSectionBarLength(_sequencerSections.value, sectionId, barLength)
    if (updated != _sequencerSections.value) {
      _sequencerSections.value = updated
      syncSequencerToLyricsMap(updated)
      persistSequencerState()
    }
  }

  fun toggleSequencerFill(sectionId: String, fill: DrumFillOption) {
    val updated = TrackSequencerEngine.toggleFill(_sequencerSections.value, sectionId, fill)
    _sequencerSections.value = updated
    syncSequencerToLyricsMap(updated)
    persistSequencerState()
  }

  fun toggleSequencerTransition(sectionId: String, transition: TransitionOption) {
    val updated = TrackSequencerEngine.toggleTransition(_sequencerSections.value, sectionId, transition)
    _sequencerSections.value = updated
    syncSequencerToLyricsMap(updated)
    persistSequencerState()
  }

  fun toggleSequencerSectionEnabled(sectionId: String) {
    val updated = TrackSequencerEngine.toggleSectionEnabled(_sequencerSections.value, sectionId)
    if (updated != _sequencerSections.value) {
      _sequencerSections.value = updated
      syncSequencerToLyricsMap(updated)
      persistSequencerState()
    }
  }

  fun clearSequencerSectionModifiers(sectionId: String) {
    val updated = TrackSequencerEngine.clearSectionModifiers(_sequencerSections.value, sectionId)
    _sequencerSections.value = updated
    syncSequencerToLyricsMap(updated)
    persistSequencerState()
  }

  fun syncSequencerToLyricsMap(
    sections: List<TrackSequencerSection> = _sequencerSections.value,
    laneAssignments: Map<SequencerLaneType, SequencerGenrePreset> = _sequencerLaneAssignments.value
  ) {
    val compiled = TrackSequencerEngine.compileToSunoLyricsMap(
      sections = sections,
      lane = _activeLane.value,
      jobType = _jobType.value,
      laneAssignments = laneAssignments,
      syncedBpm = _syncedBpm.value,
      syncedKey = _syncedKey.value
    )
    updateLyricsMap(compiled)
  }

  fun setSequencerPresetQuery(query: String) {
    _sequencerPresetQuery.value = query
  }

  fun setSequencerPresetCategory(category: String) {
    _sequencerPresetCategory.value = category
  }

  fun saveCurrentSequencerAsCustomPreset(
    name: String,
    category: String = "Custom",
    bpmOverride: Int? = null,
    context: Context? = null
  ) {
    val effectiveBpm = bpmOverride?.takeIf { it in 50..220 }
      ?: TrackSequencerEngine.resolveEffectiveBpm(_syncedBpm.value, _sequencerLaneAssignments.value)
    val sectionsSnapshot = _sequencerSections.value
    val lanesSnapshot = _sequencerLaneAssignments.value
    val activeLaneSnapshot = _activeLane.value
    val styleSnapshot = _stylePrompt.value
    val excludeSnapshot = _excludeText.value

    viewModelScope.launch(Dispatchers.IO) {
      customSequencerPresetRepo.saveCustomPreset(
        name = name,
        category = category,
        bpm = effectiveBpm,
        activeLane = activeLaneSnapshot,
        sections = sectionsSnapshot,
        laneAssignments = lanesSnapshot,
        stylePrompt = styleSnapshot,
        excludeText = excludeSnapshot
      )
    }
    if (context != null) {
      val clean = name.trim().ifBlank { "$activeLaneSnapshot Custom" }
      Toast.makeText(context, "Saved custom preset '$clean'", Toast.LENGTH_SHORT).show()
    }
  }

  fun deleteCustomSequencerPreset(preset: SequencerGenrePreset, context: Context? = null) {
    if (!preset.isCustom || preset.dbId <= 0L) return
    val dbId = preset.dbId
    viewModelScope.launch(Dispatchers.IO) {
      val existing = customSequencerPresetRepo.getById(dbId)
      if (existing != null) {
        _lastDeletedCustomPreset.value = existing
      }
      customSequencerPresetRepo.deleteById(dbId)
    }
    if (context != null) {
      Toast.makeText(context, "Deleted custom preset '${preset.name}'", Toast.LENGTH_SHORT).show()
    }
  }

  fun undoDeleteCustomSequencerPreset(context: Context? = null) {
    val deleted = _lastDeletedCustomPreset.value ?: return
    _lastDeletedCustomPreset.value = null
    viewModelScope.launch(Dispatchers.IO) {
      customSequencerPresetRepo.restore(deleted)
    }
    if (context != null) {
      Toast.makeText(context, "Restored '${deleted.name}'", Toast.LENGTH_SHORT).show()
    }
  }

  fun dismissDeleteCustomPresetUndo() {
    _lastDeletedCustomPreset.value = null
  }

  fun dropPresetIntoSequencerLane(
    preset: SequencerGenrePreset,
    targetLane: SequencerLaneType,
    context: Context? = null
  ) {
    _sequencerPresetUndoSnapshot.value = SequencerPresetUndoSnapshot(
      presetName = preset.name,
      targetDescription = targetLane.label,
      previousSections = _sequencerSections.value,
      previousLaneAssignments = _sequencerLaneAssignments.value,
      previousStylePrompt = _stylePrompt.value,
      previousLyricsMap = _lyricsMap.value
    )
    val result = SequencerPresetCatalog.applyPresetToSequencerLane(
      currentSections = _sequencerSections.value,
      currentLaneAssignments = _sequencerLaneAssignments.value,
      preset = preset,
      targetLane = targetLane,
      jobType = _jobType.value
    )
    _sequencerSections.value = result.sections
    _sequencerLaneAssignments.value = result.laneAssignments
    if (result.sections.none { it.id == _selectedSequencerSectionId.value }) {
      _selectedSequencerSectionId.value = result.sections.firstOrNull()?.id ?: "sec_01_intro"
    }
    syncSequencerToLyricsMap(result.sections, result.laneAssignments)
    persistSequencerState()
    if (context != null) {
      Toast.makeText(context, result.summary, Toast.LENGTH_SHORT).show()
    }
  }

  fun applyPresetToAllSequencerLanes(
    preset: SequencerGenrePreset,
    context: Context? = null
  ) {
    _sequencerPresetUndoSnapshot.value = SequencerPresetUndoSnapshot(
      presetName = preset.name,
      targetDescription = "All 4 Lanes",
      previousSections = _sequencerSections.value,
      previousLaneAssignments = _sequencerLaneAssignments.value,
      previousStylePrompt = _stylePrompt.value,
      previousLyricsMap = _lyricsMap.value
    )
    val result = SequencerPresetCatalog.applyPresetToAllLanes(
      currentSections = _sequencerSections.value,
      preset = preset,
      jobType = _jobType.value
    )
    _sequencerSections.value = result.sections
    _sequencerLaneAssignments.value = result.laneAssignments
    if (result.sections.none { it.id == _selectedSequencerSectionId.value }) {
      _selectedSequencerSectionId.value = result.sections.firstOrNull()?.id ?: "sec_01_intro"
    }
    syncSequencerToLyricsMap(result.sections, result.laneAssignments)
    persistSequencerState()
    if (context != null) {
      Toast.makeText(context, result.summary, Toast.LENGTH_SHORT).show()
    }
  }

  fun clearSequencerLane(targetLane: SequencerLaneType, context: Context? = null) {
    val current = _sequencerLaneAssignments.value
    if (!current.containsKey(targetLane)) return
    val removed = current[targetLane]
    _sequencerPresetUndoSnapshot.value = SequencerPresetUndoSnapshot(
      presetName = removed?.name ?: targetLane.label,
      targetDescription = "Cleared ${targetLane.label}",
      previousSections = _sequencerSections.value,
      previousLaneAssignments = current,
      previousStylePrompt = _stylePrompt.value,
      previousLyricsMap = _lyricsMap.value
    )
    val nextAssignments = current - targetLane
    _sequencerLaneAssignments.value = nextAssignments
    if (nextAssignments.isEmpty()) {
      val defaults = TrackSequencerEngine.default16Sections()
      _sequencerSections.value = defaults
      syncSequencerToLyricsMap(defaults, nextAssignments)
    } else {
      syncSequencerToLyricsMap(_sequencerSections.value, nextAssignments)
    }
    persistSequencerState()
    if (context != null) {
      Toast.makeText(context, "Cleared ${targetLane.label} lane", Toast.LENGTH_SHORT).show()
    }
  }

  fun clearAllSequencerLanes(context: Context? = null) {
    val defaults = TrackSequencerEngine.default16Sections()
    _sequencerPresetUndoSnapshot.value = SequencerPresetUndoSnapshot(
      presetName = "Lane Stack",
      targetDescription = "Reset All Lanes",
      previousSections = _sequencerSections.value,
      previousLaneAssignments = _sequencerLaneAssignments.value,
      previousStylePrompt = _stylePrompt.value,
      previousLyricsMap = _lyricsMap.value
    )
    _sequencerLaneAssignments.value = emptyMap()
    _sequencerSections.value = defaults
    _selectedSequencerSectionId.value = defaults.firstOrNull()?.id ?: "sec_01_intro"
    syncSequencerToLyricsMap(defaults, emptyMap())
    persistSequencerState()
    if (context != null) {
      Toast.makeText(context, "Cleared all sequencer lane presets", Toast.LENGTH_SHORT).show()
    }
  }

  fun blendSequencerStackIntoStylePrompt(context: Context? = null) {
    val assignments = _sequencerLaneAssignments.value
    if (assignments.isEmpty()) return
    _sequencerPresetUndoSnapshot.value = SequencerPresetUndoSnapshot(
      presetName = "Style Box Blend",
      targetDescription = "Style Prompt",
      previousSections = _sequencerSections.value,
      previousLaneAssignments = assignments,
      previousStylePrompt = _stylePrompt.value,
      previousLyricsMap = _lyricsMap.value
    )
    val blended = SequencerPresetCatalog.blendLaneAssignmentsIntoStylePrompt(
      currentStylePrompt = _stylePrompt.value,
      laneAssignments = assignments,
      jobType = _jobType.value
    )
    updateStylePrompt(blended)
    if (context != null) {
      Toast.makeText(context, "Blended ${assignments.size} sequencer lanes into Style Box", Toast.LENGTH_SHORT).show()
    }
  }

  fun undoSequencerPresetDrop(context: Context? = null) {
    val snap = _sequencerPresetUndoSnapshot.value ?: return
    _sequencerSections.value = snap.previousSections
    _sequencerLaneAssignments.value = snap.previousLaneAssignments
    _stylePrompt.value = snap.previousStylePrompt
    _lyricsMap.value = snap.previousLyricsMap
    _sequencerPresetUndoSnapshot.value = null
    persistAllCoreState()
    persistSequencerState()
    if (context != null) {
      Toast.makeText(context, "Undid '${snap.presetName}' -> ${snap.targetDescription}", Toast.LENGTH_SHORT).show()
    }
  }

  fun dismissSequencerPresetUndo() {
    _sequencerPresetUndoSnapshot.value = null
  }

  fun resetTrackSequencer(context: Context? = null) {
    val defaults = TrackSequencerEngine.default16Sections()
    _sequencerSections.value = defaults
    _sequencerLaneAssignments.value = emptyMap()
    _sequencerPresetUndoSnapshot.value = null
    _selectedSequencerSectionId.value = defaults.firstOrNull()?.id ?: "sec_01_intro"
    syncSequencerToLyricsMap(defaults, emptyMap())
    persistSequencerState()
    if (context != null) {
      Toast.makeText(context, "Reset 16-section sequencer & synced Lyrics Map", Toast.LENGTH_SHORT).show()
    }
  }

  override fun onCleared() {
    super.onCleared()
    networkCallback?.let { cb ->
      try {
        connectivityManagerRef?.unregisterNetworkCallback(cb)
      } catch (_: Exception) {
      }
    }
    networkCallback = null
    connectivityManagerRef = null
    analysisJob?.cancel()
    aiJob?.cancel()
    transcribeJob?.cancel()
    searchJob?.cancel()
    audioRecorder.stopRecording()
    audioPlayer.release()
  }

  companion object {
    private const val KEY_TAB = "studio_tab"
    private const val KEY_JOB_TYPE = "job_type"
    private const val KEY_LANE = "active_lane"
    private const val KEY_STYLE_PROMPT = "style_prompt"
    private const val KEY_LYRICS_MAP = "lyrics_map"
    private const val KEY_EXCLUDE_TEXT = "exclude_text"
    private const val KEY_VARIETY = "variety"
    private const val KEY_WEIRDNESS = "weirdness"
    private const val KEY_STYLE_INFLUENCE = "style_influence"
    private const val KEY_AUDIO_INFLUENCE = "audio_influence"
    private const val KEY_SIMPLE_PROMPT = "simple_prompt"
    private const val KEY_CURATED_QUERY = "curated_search_query"
    private const val KEY_CURATED_CATEGORY = "curated_category"
    private const val KEY_LIBRARY_QUERY = "library_query"
    private const val KEY_LIBRARY_TRACK = "library_filter_track"
    private const val KEY_LIBRARY_LANE = "library_filter_lane"
    private const val KEY_TEMPLATE_QUERY = "template_search_query"
    private const val KEY_TEMPLATE_CATEGORY = "template_category_filter"
    private const val KEY_TAKE_FILTER = "take_filter_result"
    private const val KEY_HANDOFF_STEPS = "handoff_steps_done"
    private const val KEY_COMPLIANCE_UNDO = "compliance_undo_snapshot"
  }
}


