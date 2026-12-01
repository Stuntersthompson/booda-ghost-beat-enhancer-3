package com.example

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.*
import com.example.data.repository.PromptSessionRepository
import com.example.ui.components.TrackSequencerCard
import com.example.ui.screens.SavedSessionsScreen
import com.example.ui.screens.TemplatePickerScreen
import com.example.ui.theme.BooDaBeatTheme
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.StudioTab
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TemplateSessionsAndSequencerRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var app: Application
  private lateinit var context: Context
  private lateinit var database: AppDatabase

  @Before
  fun setUp() {
    app = ApplicationProvider.getApplicationContext()
    context = app
    database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun migration5To6CreatesPromptSessionsAndPreservesExistingV5Tables() {
    val dbName = "migration_5_6_test_${System.nanoTime()}.db"
    val config = SupportSQLiteOpenHelper.Configuration.builder(context)
      .name(dbName)
      .callback(object : SupportSQLiteOpenHelper.Callback(5) {
        override fun onCreate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS prompt_templates (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, category TEXT NOT NULL, lane TEXT NOT NULL, jobType TEXT NOT NULL, bpmHint TEXT NOT NULL, stylePrompt TEXT NOT NULL, lyricsMap TEXT NOT NULL, excludeText TEXT NOT NULL, variety INTEGER NOT NULL, weirdness INTEGER NOT NULL, styleInfluence INTEGER NOT NULL, audioInfluence INTEGER NOT NULL, useCount INTEGER NOT NULL, isPinned INTEGER NOT NULL, isStarter INTEGER NOT NULL, createdAt INTEGER NOT NULL, lastUsedAt INTEGER NOT NULL)"
          )
          db.execSQL(
            "INSERT INTO prompt_templates (title, category, lane, jobType, bpmHint, stylePrompt, lyricsMap, excludeText, variety, weirdness, styleInfluence, audioInfluence, useCount, isPinned, isStarter, createdAt, lastUsedAt) VALUES ('Legacy Preset', 'Trap', 'Trap', 'preserve', '140 BPM', 'Legacy style', '[Intro]\n[End]', 'muddy', 0, 25, 70, 80, 1, 1, 0, 1000, 1000)"
          )
        }

        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
      })
      .build()

    val helper = FrameworkSQLiteOpenHelperFactory().create(config)
    val rawDb = helper.writableDatabase
    AppDatabase.MIGRATION_5_6.migrate(rawDb)

    rawDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='prompt_sessions'").use { cursor ->
      assertTrue("prompt_sessions table must exist after MIGRATION_5_6", cursor.moveToFirst())
    }
    rawDb.query("SELECT title FROM prompt_templates").use { cursor ->
      assertTrue(cursor.moveToFirst())
      assertEquals("Legacy Preset", cursor.getString(0))
    }
    rawDb.close()
    context.deleteDatabase(dbName)
  }

  @Test
  fun promptSessionRepositoryCrudAutoDedupRenameAndDeleteRestoreWork() = runBlocking {
    val repo = PromptSessionRepository(database.promptSessionDao())

    val manualId = repo.saveSession(
      title = "Studio Trap Flip",
      stylePrompt = "$LOCK_LINE. Add Trap drums underneath",
      lyricsMap = "[Intro]\n[End]",
      excludeText = "harsh cymbals",
      simplePrompt = "Simple body",
      activeLane = "Trap",
      jobType = JobType.PRESERVE,
      variety = 0,
      weirdness = 26,
      styleInfluence = 72,
      audioInfluence = 82,
      bpmHint = "140 BPM",
      captureSource = "Manual",
      nowMs = 1000L
    )

    // Auto-capture with identical fields deduplicates by updating existing row instead of duplicating
    val autoCopyId1 = repo.saveSession(
      title = "",
      stylePrompt = "$LOCK_LINE. Add Trap drums underneath",
      lyricsMap = "[Intro]\n[End]",
      excludeText = "harsh cymbals",
      simplePrompt = "Simple body",
      activeLane = "Trap",
      jobType = JobType.PRESERVE,
      variety = 0,
      weirdness = 26,
      styleInfluence = 72,
      audioInfluence = 82,
      bpmHint = "140 BPM",
      captureSource = "Copy",
      nowMs = 2000L
    )
    assertEquals(manualId, autoCopyId1)
    assertEquals(1, repo.allSessions.first().size)

    // Rename & verify display title
    repo.renameSession(manualId, "Renamed Club Master", nowMs = 3000L)
    val renamed = repo.getSessionById(manualId)!!
    assertEquals("Renamed Club Master", renamed.resolveDisplayTitle())
    assertEquals(1000L, renamed.createdAt)
    assertEquals(3000L, renamed.updatedAt)

    // Delete & restore
    repo.deleteSession(manualId)
    assertTrue(repo.allSessions.first().isEmpty())
    val restoredId = repo.restoreSession(renamed)
    assertNotNull(repo.getSessionById(restoredId))
  }

  @Test
  fun viewModelTemplatePickerTargetModesAndUndoRestorePriorState() {
    val vm = MainViewModel(app)
    vm.setJobType(JobType.PRESERVE)
    vm.setLane("Trap")
    vm.updateStylePrompt("Custom Initial Style Prompt")
    vm.updateSimplePrompt("Custom Initial Simple Prompt")
    val initialBuildStyle = vm.stylePrompt.value
    val initialSimple = vm.simplePrompt.value

    val targetItem = GenreTemplateCatalog.CURATED_TEMPLATES.first { it.id == "gt_uk_drill_glide" }

    // Apply to SIMPLE_ONLY leaves Build style intact while updating Simple composer
    vm.applyGenreTemplate(
      item = targetItem,
      modeOverride = JobType.ORIGINAL,
      target = TemplateApplyTarget.SIMPLE_ONLY
    )
    assertEquals(initialBuildStyle, vm.stylePrompt.value)
    assertTrue(vm.simplePrompt.value.contains("UK drill", ignoreCase = true))

    // Undo restores exact prior state
    vm.undoGenreTemplateApply()
    assertEquals(initialBuildStyle, vm.stylePrompt.value)
    assertEquals(initialSimple, vm.simplePrompt.value)

    // Apply to BOTH updates both Build & Simple
    vm.applyGenreTemplate(
      item = targetItem,
      modeOverride = JobType.ORIGINAL,
      target = TemplateApplyTarget.BOTH,
      navigateAfterApply = true
    )
    assertEquals(StudioTab.BUILD, vm.currentTab.value)
    assertEquals("UK drill", vm.activeLane.value)
    assertEquals(JobType.ORIGINAL, vm.jobType.value)
    assertTrue(vm.stylePrompt.value.contains("142 BPM"))
    assertTrue(vm.simplePrompt.value.contains("142 BPM"))
  }

  @Test
  fun viewModelSavedSessionsAutoCaptureOnCopyAndReopenRestoresExactState() {
    val vm = MainViewModel(app)
    vm.setJobType(JobType.ORIGINAL)
    vm.setLane("Gospel trap")
    vm.updateStylePrompt("Triumphant organ gospel trap at 128 BPM")
    vm.updateExcludeText("muddy distortion")
    vm.updateLyricsMap("[Instrumental]\n[Chorus 1]\n[End]")
    vm.updateSimplePrompt("Custom simple session prompt")
    vm.setVariety(12)
    vm.setWeirdness(34)
    vm.setStyleInfluence(76)
    vm.setAudioInfluence(15)

    // Copy triggers auto-capture into Room PromptSessionDao
    vm.copyToClipboard(context, "Style Prompt", vm.stylePrompt.value)
    Thread.sleep(250)

    val sessions = runBlocking { vm.sessionRepo.getAllSessionsSnapshot() }
    assertTrue("Auto-capture on copy must create a saved session", sessions.isNotEmpty())
    val captured = sessions.first()
    assertEquals("Copy", captured.captureSource)
    assertEquals("Gospel trap", captured.activeLane)
    assertEquals(12, captured.variety)
    assertEquals(34, captured.weirdness)
    assertEquals(76, captured.styleInfluence)
    assertEquals(15, captured.audioInfluence)

    // Mutate workstation away
    vm.setJobType(JobType.PRESERVE)
    vm.setLane("Boom bap")
    vm.updateStylePrompt("$LOCK_LINE. Completely different prompt")

    // Reopen repopulates Build + Simple + sliders + lane + mode verbatim
    vm.reopenSavedSession(captured, navigateToBuild = true)
    assertEquals(StudioTab.BUILD, vm.currentTab.value)
    assertEquals("Gospel trap", vm.activeLane.value)
    assertEquals(JobType.ORIGINAL, vm.jobType.value)
    assertEquals("Triumphant organ gospel trap at 128 BPM", vm.stylePrompt.value)
    assertEquals("muddy distortion", vm.excludeText.value)
    assertEquals("[Instrumental]\n[Chorus 1]\n[End]", vm.lyricsMap.value)
    assertEquals("Custom simple session prompt", vm.simplePrompt.value)
    assertEquals(12, vm.variety.value)
    assertEquals(34, vm.weirdness.value)
    assertEquals(76, vm.styleInfluence.value)
    assertEquals(15, vm.audioInfluence.value)
  }

  @Test
  fun templatePickerScreenAndSavedSessionsScreenMeetAccessibilityAndInteraction() {
    val vm = MainViewModel(app)

    composeTestRule.setContent {
      BooDaBeatTheme {
        TemplatePickerScreen(viewModel = vm)
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("template_picker_search").assertIsDisplayed()
    composeTestRule.onNodeWithTag("template_mode_preserve").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    composeTestRule.onNodeWithTag("template_target_both").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    composeTestRule.onNodeWithTag("template_picker_list").performScrollToIndex(1)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("template_live_preview_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("action_apply_selected_template").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("template_picker_undo_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("action_undo_template_apply").assertHeightIsAtLeast(48.dp).performClick()
  }

  @Test
  fun savedSessionsScreenSaveRenameSearchFlowWorksInUi() {
    val vm = MainViewModel(app)

    composeTestRule.setContent {
      BooDaBeatTheme {
        SavedSessionsScreen(viewModel = vm)
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("action_open_save_session_dialog")
      .assertIsDisplayed()
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    composeTestRule.onNodeWithTag("save_session_title_input").performTextInput("My Smoke Test Beat")
    composeTestRule.onNodeWithTag("save_session_confirm_button").performClick()
    Thread.sleep(250)
    composeTestRule.waitForIdle()

    val sessions = runBlocking { vm.sessionRepo.getAllSessionsSnapshot() }
    assertTrue(sessions.any { it.title == "My Smoke Test Beat" })
  }

  @Test
  fun trackSequencerCardReorderAndFillTransitionToggleUpdatesLyricsMapAutomatically() {
    val vm = MainViewModel(app)
    val initialLyrics = vm.lyricsMap.value

    composeTestRule.setContent {
      BooDaBeatTheme {
        val sections by vm.sequencerSections.collectAsStateWithLifecycle()
        val selectedId by vm.selectedSequencerSectionId.collectAsStateWithLifecycle()
        val compiledLyrics by vm.lyricsMap.collectAsStateWithLifecycle()
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          TrackSequencerCard(
            sections = sections,
            selectedSectionId = selectedId,
            activeLane = vm.activeLane.value,
            jobType = vm.jobType.value,
            compiledCharCount = compiledLyrics.length,
            onSelectSection = { vm.selectSequencerSection(it) },
            onMoveSection = { from, to -> vm.moveSequencerSection(from, to) },
            onToggleFill = { id, fill -> vm.toggleSequencerFill(id, fill) },
            onToggleTransition = { id, trans -> vm.toggleSequencerTransition(id, trans) },
            onToggleEnabled = { id -> vm.toggleSequencerSectionEnabled(id) },
            onClearSectionModifiers = { id -> vm.clearSequencerSectionModifiers(id) },
            onResetSequencer = { vm.resetTrackSequencer(context) }
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    // Scroll outer vertical container to bring the 16-section strip & inspector into view, then select Verse 1
    composeTestRule.onNodeWithTag("sequencer_toggle_preset_library").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sequencer_inspector").performScrollTo()
    composeTestRule.onNodeWithTag("sequencer_block_sec_03_verse_1").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("sequencer_fill_snare_roll").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
    composeTestRule.onNodeWithTag("sequencer_transition_tape_stop").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
    composeTestRule.onNodeWithTag("sequencer_move_right").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
    composeTestRule.waitForIdle()

    val updatedLyrics = vm.lyricsMap.value
    assertNotEquals(initialLyrics, updatedLyrics)
    assertTrue(updatedLyrics.contains("tight 16th-to-32nd snare roll fill"))
    assertTrue(updatedLyrics.contains("analog tape-stop deceleration brake"))
    assertTrue(updatedLyrics.endsWith("[End]"))
    assertEquals("sec_03_verse_1", vm.sequencerSections.value[3].id)
  }
}
