package com.example

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.*
import com.example.ui.components.TrackSequencerCard
import com.example.ui.screens.SavedSessionsScreen
import com.example.ui.theme.BooDaBeatTheme
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StudioUpgradeAndPersistenceTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("booda_studio_prefs", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
  }

  @Test
  fun trackSequencer_barLengthControls_durationMath_and_tempoHeader() {
    val initial = TrackSequencerEngine.default16Sections()
    assertEquals(64, TrackSequencerEngine.totalActiveBars(initial))

    val updated = TrackSequencerEngine.setSectionBarLength(initial, "sec_01_intro", 8)
    assertEquals(8, updated.first { it.id == "sec_01_intro" }.barLength)
    assertEquals(68, TrackSequencerEngine.totalActiveBars(updated))

    val secondsAt120 = TrackSequencerEngine.estimateDurationSeconds(updated, bpm = 120)
    assertEquals(136, secondsAt120)
    assertEquals("2:16", TrackSequencerEngine.formatDurationShort(secondsAt120))

    val compiled = TrackSequencerEngine.compileToSunoLyricsMap(
      sections = updated,
      lane = "Trap",
      jobType = JobType.PRESERVE,
      syncedBpm = 140,
      syncedKey = "C minor"
    )
    assertTrue(compiled.contains("[Tempo: 140 BPM · C minor · 68 bars]"))
    assertTrue(compiled.contains("[Intro] (8 bars,"))
    assertTrue(compiled.endsWith("[End]"))
  }

  @Test
  fun sequencerStateSerializer_roundTrips_reorderedSections_bars_and_laneAssignments() {
    val initial = TrackSequencerEngine.default16Sections()
    val modified = initial
      .let { TrackSequencerEngine.reorderSections(it, 0, 2) }
      .let { TrackSequencerEngine.setSectionBarLength(it, "sec_03_verse_1", 16) }
      .let { TrackSequencerEngine.toggleFill(it, "sec_03_verse_1", DrumFillOption.SNARE_ROLL) }
      .let { TrackSequencerEngine.toggleTransition(it, "sec_01_intro", TransitionOption.DROP_CUT) }
      .let { TrackSequencerEngine.toggleSectionEnabled(it, "sec_02_intro_riser") }

    val sectionsJson = SequencerStateSerializer.serializeSections(modified)
    val restoredSections = SequencerStateSerializer.deserializeSections(sectionsJson)

    assertEquals(16, restoredSections.size)
    assertEquals(modified.map { it.id }, restoredSections.map { it.id })
    val restoredVerse = restoredSections.first { it.id == "sec_03_verse_1" }
    assertEquals(16, restoredVerse.barLength)
    assertTrue(restoredVerse.selectedFills.contains(DrumFillOption.SNARE_ROLL))
    assertTrue(restoredSections.first { it.id == "sec_01_intro" }.selectedTransitions.contains(TransitionOption.DROP_CUT))
    assertFalse(restoredSections.first { it.id == "sec_02_intro_riser" }.isEnabled)

    val preset = SequencerPresetCatalog.PRESETS.first()
    val customPreset = preset.copy(
      id = "custom_seq_999",
      name = "My Custom Drill",
      genreCategory = "Custom",
      isCustom = true,
      dbId = 42L
    )
    val lanes = mapOf(
      SequencerLaneType.DRUMS to preset,
      SequencerLaneType.ARRANGEMENT to customPreset
    )
    val lanesJson = SequencerStateSerializer.serializeLaneAssignments(lanes)
    val restoredLanes = SequencerStateSerializer.deserializeLaneAssignments(
      json = lanesJson,
      availablePresets = listOf(customPreset) + SequencerPresetCatalog.PRESETS
    )

    assertEquals(preset.id, restoredLanes[SequencerLaneType.DRUMS]?.id)
    assertEquals("My Custom Drill", restoredLanes[SequencerLaneType.ARRANGEMENT]?.name)
    assertTrue(restoredLanes[SequencerLaneType.ARRANGEMENT]?.isCustom == true)
  }

  @Test
  fun appDatabase_migration6to7_preservesSessions_and_supportsCustomPresets() = runBlocking {
    val dbFile = File(context.cacheDir, "migration_test_${System.nanoTime()}.db")
    try {
      val v6Helper = FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration.builder(context)
          .name(dbFile.absolutePath)
          .callback(object : SupportSQLiteOpenHelper.Callback(6) {
            override fun onCreate(db: SupportSQLiteDatabase) {
              db.execSQL("""
                CREATE TABLE IF NOT EXISTS takes (
                  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                  beatTitle TEXT NOT NULL,
                  bpm REAL NOT NULL,
                  audioFilePath TEXT,
                  analysisMetadata TEXT NOT NULL,
                  name TEXT NOT NULL,
                  lane TEXT NOT NULL,
                  jobType TEXT NOT NULL,
                  style TEXT NOT NULL,
                  excludeText TEXT NOT NULL,
                  lyrics TEXT NOT NULL,
                  settings TEXT NOT NULL,
                  result TEXT NOT NULL,
                  nextChange TEXT NOT NULL,
                  createdAt INTEGER NOT NULL
                )
              """.trimIndent())
              db.execSQL("""
                CREATE TABLE IF NOT EXISTS prompt_sessions (
                  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                  title TEXT NOT NULL,
                  stylePrompt TEXT NOT NULL,
                  lyricsMap TEXT NOT NULL,
                  excludeText TEXT NOT NULL,
                  simplePrompt TEXT NOT NULL,
                  activeLane TEXT NOT NULL,
                  jobType TEXT NOT NULL,
                  variety INTEGER NOT NULL,
                  weirdness INTEGER NOT NULL,
                  styleInfluence INTEGER NOT NULL,
                  audioInfluence INTEGER NOT NULL,
                  bpmHint TEXT NOT NULL,
                  captureSource TEXT NOT NULL,
                  createdAt INTEGER NOT NULL,
                  updatedAt INTEGER NOT NULL
                )
              """.trimIndent())
              db.execSQL("""
                CREATE TABLE IF NOT EXISTS favorite_prompts (
                  id INTEGER NOT NULL PRIMARY KEY,
                  prompt TEXT NOT NULL,
                  category TEXT NOT NULL,
                  subgenre TEXT NOT NULL,
                  bpmHint TEXT NOT NULL,
                  chars INTEGER NOT NULL,
                  savedAt INTEGER NOT NULL
                )
              """.trimIndent())
              db.execSQL("""
                CREATE TABLE IF NOT EXISTS prompt_history (
                  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                  prompt TEXT NOT NULL,
                  source TEXT NOT NULL,
                  lane TEXT NOT NULL,
                  jobType TEXT NOT NULL,
                  bpm INTEGER,
                  chars INTEGER NOT NULL,
                  createdAt INTEGER NOT NULL
                )
              """.trimIndent())
              db.execSQL("""
                CREATE TABLE IF NOT EXISTS prompt_templates (
                  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                  title TEXT NOT NULL,
                  category TEXT NOT NULL,
                  lane TEXT NOT NULL,
                  jobType TEXT NOT NULL,
                  bpmHint TEXT NOT NULL,
                  stylePrompt TEXT NOT NULL,
                  lyricsMap TEXT NOT NULL,
                  excludeText TEXT NOT NULL,
                  variety INTEGER NOT NULL,
                  weirdness INTEGER NOT NULL,
                  styleInfluence INTEGER NOT NULL,
                  audioInfluence INTEGER NOT NULL,
                  useCount INTEGER NOT NULL,
                  isPinned INTEGER NOT NULL,
                  isStarter INTEGER NOT NULL,
                  createdAt INTEGER NOT NULL,
                  lastUsedAt INTEGER NOT NULL
                )
              """.trimIndent())
              db.execSQL("CREATE INDEX IF NOT EXISTS index_prompt_history_createdAt ON prompt_history(createdAt)")
              db.execSQL("CREATE INDEX IF NOT EXISTS index_prompt_templates_category ON prompt_templates(category)")
              db.execSQL("CREATE INDEX IF NOT EXISTS index_prompt_templates_isPinned_useCount_lastUsedAt ON prompt_templates(isPinned, useCount, lastUsedAt)")
              db.execSQL("CREATE INDEX IF NOT EXISTS index_prompt_sessions_updatedAt ON prompt_sessions(updatedAt)")
              db.execSQL("CREATE INDEX IF NOT EXISTS index_prompt_sessions_createdAt ON prompt_sessions(createdAt)")
              db.execSQL("CREATE INDEX IF NOT EXISTS index_prompt_sessions_jobType ON prompt_sessions(jobType)")
              db.execSQL(
                "INSERT INTO prompt_sessions (title, stylePrompt, lyricsMap, excludeText, simplePrompt, activeLane, jobType, variety, weirdness, styleInfluence, audioInfluence, bpmHint, captureSource, createdAt, updatedAt) " +
                  "VALUES ('Legacy Session', 'Trap style', '[Intro]\n[End]', 'none', 'Simple', 'Trap', 'original', 0, 20, 65, 0, '140 BPM', 'Manual', 1000, 1000)"
              )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
          })
          .build()
      )
      v6Helper.writableDatabase.close()
      v6Helper.close()

      val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbFile.absolutePath)
        .addMigrations(AppDatabase.MIGRATION_6_7)
        .allowMainThreadQueries()
        .build()

      val legacySessions = migratedDb.promptSessionDao().getAllSessionsOnce()
      assertEquals(1, legacySessions.size)
      assertEquals("Legacy Session", legacySessions.first().title)

      val presetEntity = CustomSequencerPresetEntity.buildFromWorkspace(
        name = "Midnight Bounce",
        category = "Custom",
        bpm = 138,
        activeLane = "Trap",
        sections = TrackSequencerEngine.default16Sections(),
        laneAssignments = emptyMap(),
        stylePrompt = "Heavy 808 bounce",
        excludeText = "muddy low end"
      )
      val insertedId = migratedDb.customSequencerPresetDao().insertPreset(presetEntity)
      assertTrue(insertedId > 0L)

      val loadedPresets = migratedDb.customSequencerPresetDao().getAllOnce()
      assertEquals(1, loadedPresets.size)
      assertEquals("Midnight Bounce", loadedPresets.first().name)

      migratedDb.close()
    } finally {
      dbFile.delete()
    }
  }

  @Test
  fun mainViewModel_persistsSequencerLayout_lanes_and_syncedBpmKey_acrossColdRestart() {
    val app = context.applicationContext as Application
    val firstVm = MainViewModel(app)

    val preset = SequencerPresetCatalog.PRESETS.first()
    firstVm.setSequencerSectionBarLength("sec_01_intro", 8)
    firstVm.dropPresetIntoSequencerLane(preset, SequencerLaneType.DRUMS)
    firstVm.syncAnalysisBpmAndKey(overrideBpm = 142, overrideKey = "F# minor")

    assertEquals(8, firstVm.sequencerSections.value.first { it.id == "sec_01_intro" }.barLength)
    assertEquals(preset.id, firstVm.sequencerLaneAssignments.value[SequencerLaneType.DRUMS]?.id)
    assertEquals(142, firstVm.syncedBpm.value)
    assertEquals("F# minor", firstVm.syncedKey.value)

    // Simulate cold restart with a fresh ViewModel reading SharedPreferences
    val restartedVm = MainViewModel(app)
    assertEquals(8, restartedVm.sequencerSections.value.first { it.id == "sec_01_intro" }.barLength)
    assertEquals(preset.id, restartedVm.sequencerLaneAssignments.value[SequencerLaneType.DRUMS]?.id)
    assertEquals(142, restartedVm.syncedBpm.value)
    assertEquals("F# minor", restartedVm.syncedKey.value)
  }

  @Test
  fun audioBpmKeySyncHelper_preservesLockLine_stripsArtists_and_supportsUndo() {
    val syncResult = AudioBpmKeySyncHelper.syncIntoPrompts(
      currentStylePrompt = "$LOCK_LINE. Metro Boomin style dark trap beat at 120 BPM",
      currentSimplePrompt = "$LOCK_LINE. dark trap beat at 120 BPM\n[Instrumental]\n[Intro]\n[End]",
      jobType = JobType.PRESERVE,
      bpm = 144,
      keyName = "G minor",
      activeLane = "Trap"
    )
    assertTrue(syncResult.nextStylePrompt.startsWith(LOCK_LINE))
    assertTrue(syncResult.nextStylePrompt.contains("144 BPM"))
    assertTrue(syncResult.nextStylePrompt.contains("G minor"))
    assertFalse(syncResult.nextStylePrompt.contains("Metro Boomin", ignoreCase = true))
    assertTrue(syncResult.nextStylePrompt.length <= STYLE_LIMIT)
    assertTrue(syncResult.nextSimplePrompt.contains("144 BPM"))

    val vm = MainViewModel(context.applicationContext as Application)
    val originalStyle = vm.stylePrompt.value
    vm.syncAnalysisBpmAndKey(overrideBpm = 152, overrideKey = "A minor")
    assertEquals(152, vm.syncedBpm.value)
    assertTrue(vm.stylePrompt.value.contains("152 BPM"))

    vm.undoAudioBpmKeySync()
    assertNull(vm.syncedBpm.value)
    assertEquals(originalStyle, vm.stylePrompt.value)
  }

  @Test
  fun sessionBatchExportFormatter_formatsSingleAndBatchBundles() {
    val s1 = PromptSessionEntity(
      id = 1L,
      title = "Dark UK Flip",
      stylePrompt = "$LOCK_LINE. UK drill drums at 142 BPM",
      lyricsMap = "[Intro]\n[End]",
      excludeText = "pop vocals",
      simplePrompt = "Simple prompt",
      activeLane = "UK drill",
      jobType = JobType.PRESERVE.value,
      bpmHint = "142 BPM"
    )
    val s2 = PromptSessionEntity(
      id = 2L,
      title = "Soul Chop",
      stylePrompt = "Warm soul chops",
      lyricsMap = "[Intro]\n[End]",
      excludeText = "harsh cymbals",
      simplePrompt = "",
      activeLane = "Chipmunk soul",
      jobType = JobType.ORIGINAL.value,
      bpmHint = "88 BPM"
    )

    assertTrue(SessionBatchExportFormatter.buildBatchFilename(1).startsWith("booda_session_"))
    assertTrue(SessionBatchExportFormatter.buildBatchFilename(2).startsWith("booda_sessions_batch_2_"))

    val batchText = SessionBatchExportFormatter.buildBatchExportText(listOf(s1, s2), "2026-11-30 21:00")
    assertTrue(batchText.contains("Sessions: 2"))
    assertTrue(batchText.contains("Dark UK Flip"))
    assertTrue(batchText.contains("Soul Chop"))
    assertTrue(batchText.contains("[#1/2]"))
    assertTrue(batchText.contains("[#2/2]"))
  }

  @Test
  fun savedSessionsScreen_batchModeAndSelectionControlsWork() {
    val vm = MainViewModel(context.applicationContext as Application)
    runBlocking {
      vm.sessionRepo.saveSession(
        title = "Session Alpha",
        stylePrompt = "Trap 808",
        lyricsMap = "[Intro]\n[End]",
        excludeText = "mud",
        simplePrompt = "",
        activeLane = "Trap",
        jobType = JobType.ORIGINAL,
        variety = 0,
        weirdness = 20,
        styleInfluence = 65,
        audioInfluence = 0,
        bpmHint = "140 BPM",
        captureSource = "Manual"
      )
      vm.sessionRepo.saveSession(
        title = "Session Beta",
        stylePrompt = "$LOCK_LINE. Drill bounce",
        lyricsMap = "[Intro]\n[End]",
        excludeText = "vocals",
        simplePrompt = "",
        activeLane = "UK drill",
        jobType = JobType.PRESERVE,
        variety = 0,
        weirdness = 25,
        styleInfluence = 70,
        audioInfluence = 80,
        bpmHint = "142 BPM",
        captureSource = "Manual"
      )
    }

    composeTestRule.setContent {
      BooDaBeatTheme {
        SavedSessionsScreen(viewModel = vm)
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("sessions_batch_toolbar").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("sessions_toggle_batch_mode").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sessions_select_all_filtered").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sessions_batch_export_txt").performScrollTo().assertIsDisplayed().assertIsEnabled()
    composeTestRule.onNodeWithTag("sessions_batch_share").performScrollTo().assertIsDisplayed().assertIsEnabled()
  }

  @Test
  fun trackSequencerCard_barLengthPills_and_customPresetSaveDialogWork() {
    var capturedBars = 4
    var savedPresetName = ""
    var savedPresetBpm: Int? = null

    composeTestRule.setContent {
      BooDaBeatTheme {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          TrackSequencerCard(
            sections = TrackSequencerEngine.default16Sections(),
            selectedSectionId = "sec_01_intro",
            activeLane = "Trap",
            jobType = JobType.PRESERVE,
            compiledCharCount = 320,
            onSelectSection = {},
            onMoveSection = { _, _ -> },
            onToggleFill = { _, _ -> },
            onToggleTransition = { _, _ -> },
            onToggleEnabled = {},
            onClearSectionModifiers = {},
            onResetSequencer = {},
            syncedBpm = 140,
            syncedKey = "C minor",
            onSetBarLength = { _, bars -> capturedBars = bars },
            onSaveCustomPreset = { name, _, bpm ->
              savedPresetName = name
              savedPresetBpm = bpm
            }
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("sequencer_timeline_summary").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("sequencer_synced_bpm_key_badge").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("sequencer_bars_8").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(8, capturedBars)

    composeTestRule.onNodeWithTag("sequencer_open_save_preset").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("custom_preset_name_input").performTextReplacement("Ghost Flip 140")
    composeTestRule.onNodeWithTag("custom_preset_confirm_save").performClick()
    composeTestRule.waitForIdle()
    assertEquals("Ghost Flip 140", savedPresetName)
    assertEquals(140, savedPresetBpm)
  }
}
