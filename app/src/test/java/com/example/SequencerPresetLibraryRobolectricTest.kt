package com.example

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.*
import com.example.ui.components.TrackSequencerCard
import com.example.ui.components.findHoveredSequencerLane
import com.example.ui.theme.BooDaBeatTheme
import com.example.viewmodel.MainViewModel
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SequencerPresetLibraryRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var app: Application
  private lateinit var context: Context

  @Before
  fun setUp() {
    app = ApplicationProvider.getApplicationContext()
    context = app
  }

  @Test
  fun catalogHas16ValidMultiGenrePresetsWithCleanSunoCompliance() {
    val presets = SequencerPresetCatalog.PRESETS
    assertTrue("Expected at least 16 genre presets", presets.size >= 16)
    assertEquals(presets.size, presets.map { it.id }.distinct().size)

    val validIds = TrackSequencerEngine.default16Sections().map { it.id }.toSet()
    presets.forEach { preset ->
      assertTrue("Preset ${preset.id} BPM should be realistic", preset.bpm in 55..200)
      assertTrue("Preset ${preset.id} arrangementOrder must contain valid section IDs", preset.arrangementOrder.all { it in validIds })
      val combined = listOf(
        preset.name,
        preset.subgenreTag,
        preset.styleTagSnippet,
        preset.drumsPreserveCue,
        preset.drumsOriginalCue,
        preset.bassPreserveCue,
        preset.bassOriginalCue,
        preset.melodyFxPreserveCue,
        preset.melodyFxOriginalCue
      ).joinToString(" ")
      assertTrue(
        "Preset ${preset.id} must be artist-free (found ${SunoComplianceAuditor.findArtistNamesInStyle(combined)})",
        SunoComplianceAuditor.findArtistNamesInStyle(combined).isEmpty()
      )
    }

    val electronic = SequencerPresetCatalog.filterPresets(query = "", category = "Electronic & Dance")
    assertTrue(electronic.isNotEmpty())
    assertTrue(electronic.all { it.genreCategory == "Electronic & Dance" })

    val drillSearch = SequencerPresetCatalog.filterPresets(query = "drill", category = "All")
    assertTrue(drillSearch.any { it.id == "seq_preset_uk_drill" })
  }

  @Test
  fun multiLaneMixingAndHitTestingBuildComplexCompliantStructures() {
    val base = TrackSequencerEngine.default16Sections()
    val trap = SequencerPresetCatalog.PRESETS.first { it.id == "seq_preset_trap" }
    val gospel = SequencerPresetCatalog.PRESETS.first { it.id == "seq_preset_gospel_trap" }
    val ukDrill = SequencerPresetCatalog.PRESETS.first { it.id == "seq_preset_uk_drill" }

    val step1 = SequencerPresetCatalog.applyPresetToSequencerLane(
      currentSections = base,
      currentLaneAssignments = emptyMap(),
      preset = trap,
      targetLane = SequencerLaneType.ARRANGEMENT,
      jobType = JobType.ORIGINAL
    )
    val step2 = SequencerPresetCatalog.applyPresetToSequencerLane(
      currentSections = step1.sections,
      currentLaneAssignments = step1.laneAssignments,
      preset = ukDrill,
      targetLane = SequencerLaneType.BASS_808,
      jobType = JobType.ORIGINAL
    )
    val step3 = SequencerPresetCatalog.applyPresetToSequencerLane(
      currentSections = step2.sections,
      currentLaneAssignments = step2.laneAssignments,
      preset = gospel,
      targetLane = SequencerLaneType.MELODY_FX,
      jobType = JobType.ORIGINAL
    )

    assertEquals(3, step3.laneAssignments.size)
    // Trap arrangement moves Drop 1 earlier (index 3)
    assertEquals("sec_06_drop_1", step3.sections[3].id)

    val compiled = TrackSequencerEngine.compileToSunoLyricsMap(
      sections = step3.sections,
      lane = "Trap",
      jobType = JobType.ORIGINAL,
      laneAssignments = step3.laneAssignments
    )
    assertTrue(compiled.startsWith("[Instrumental]"))
    assertTrue(compiled.contains("[Lane Stack:"))
    assertTrue(compiled.contains("Struct: Trap (140 BPM)"))
    assertTrue(compiled.contains("808/Bass: UK Drill (142 BPM)"))
    assertTrue(compiled.contains("Mel/FX: Gospel Trap (128 BPM)"))
    assertTrue(compiled.endsWith("[End]"))
    assertTrue(compiled.length <= LYRICS_LIMIT)

    // Preserve mode keeps LOCK_LINE on style blend
    val preserveBlend = SequencerPresetCatalog.blendLaneAssignmentsIntoStylePrompt(
      currentStylePrompt = "Warm atmospheric loop",
      laneAssignments = step3.laneAssignments,
      jobType = JobType.PRESERVE
    )
    assertTrue(preserveBlend.contains(LOCK_LINE))
    assertTrue(preserveBlend.length <= STYLE_LIMIT)

    // Hit testing geometry
    val bounds = mapOf(
      SequencerLaneType.ARRANGEMENT to Rect(0f, 100f, 300f, 160f),
      SequencerLaneType.DRUMS to Rect(0f, 170f, 300f, 230f)
    )
    assertEquals(SequencerLaneType.ARRANGEMENT, findHoveredSequencerLane(Offset(150f, 130f), bounds))
    assertEquals(SequencerLaneType.DRUMS, findHoveredSequencerLane(Offset(150f, 200f), bounds))
    assertNull(findHoveredSequencerLane(Offset(150f, 20f), bounds))
  }

  @Test
  fun viewModelDropPresetToLaneBlendStyleAndUndoRestoreWorkEndToEnd() {
    val vm = MainViewModel(app)
    vm.setJobType(JobType.PRESERVE)
    val initialLyrics = vm.lyricsMap.value
    val initialStyle = vm.stylePrompt.value

    val boomBap = SequencerPresetCatalog.PRESETS.first { it.id == "seq_preset_boom_bap" }
    val afrobeats = SequencerPresetCatalog.PRESETS.first { it.id == "seq_preset_afrobeats" }

    vm.dropPresetIntoSequencerLane(boomBap, SequencerLaneType.ARRANGEMENT)
    vm.dropPresetIntoSequencerLane(afrobeats, SequencerLaneType.DRUMS)

    assertEquals(2, vm.sequencerLaneAssignments.value.size)
    assertEquals(boomBap.id, vm.sequencerLaneAssignments.value[SequencerLaneType.ARRANGEMENT]?.id)
    assertEquals(afrobeats.id, vm.sequencerLaneAssignments.value[SequencerLaneType.DRUMS]?.id)
    assertNotEquals(initialLyrics, vm.lyricsMap.value)
    assertTrue(vm.lyricsMap.value.contains("Struct: Boom Bap (90 BPM)"))
    assertTrue(vm.lyricsMap.value.contains("Drums: Afrobeats (112 BPM)"))

    vm.blendSequencerStackIntoStylePrompt()
    assertTrue(vm.stylePrompt.value.contains(LOCK_LINE))
    assertTrue(vm.stylePrompt.value.length <= STYLE_LIMIT)

    // Undo restores prior style prompt and lane assignments
    vm.undoSequencerPresetDrop()
    assertEquals(initialStyle, vm.stylePrompt.value)

    vm.clearAllSequencerLanes()
    assertTrue(vm.sequencerLaneAssignments.value.isEmpty())
    assertEquals(16, vm.sequencerSections.value.size)
  }

  @Test
  fun trackSequencerPresetLibraryUiSearchFilterQuickDropAndUndoMeetAccessibility() {
    val vm = MainViewModel(app)

    composeTestRule.setContent {
      BooDaBeatTheme {
        val sections by vm.sequencerSections.collectAsStateWithLifecycle()
        val selectedId by vm.selectedSequencerSectionId.collectAsStateWithLifecycle()
        val compiledLyrics by vm.lyricsMap.collectAsStateWithLifecycle()
        val query by vm.sequencerPresetQuery.collectAsStateWithLifecycle()
        val category by vm.sequencerPresetCategory.collectAsStateWithLifecycle()
        val laneAssignments by vm.sequencerLaneAssignments.collectAsStateWithLifecycle()
        val presetUndo by vm.sequencerPresetUndoSnapshot.collectAsStateWithLifecycle()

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
            onResetSequencer = { vm.resetTrackSequencer(context) },
            presetQuery = query,
            presetCategory = category,
            laneAssignments = laneAssignments,
            presetUndoSnapshot = presetUndo,
            onPresetQueryChange = { vm.setSequencerPresetQuery(it) },
            onPresetCategoryChange = { vm.setSequencerPresetCategory(it) },
            onDropPresetToLane = { preset, lane -> vm.dropPresetIntoSequencerLane(preset, lane, context) },
            onApplyPresetToAllLanes = { preset -> vm.applyPresetToAllSequencerLanes(preset, context) },
            onClearLane = { lane -> vm.clearSequencerLane(lane, context) },
            onClearAllLanes = { vm.clearAllSequencerLanes(context) },
            onBlendStackToStyle = { vm.blendSequencerStackIntoStylePrompt(context) },
            onUndoPresetDrop = { vm.undoSequencerPresetDrop(context) },
            onDismissPresetUndo = { vm.dismissSequencerPresetUndo() }
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    // Filter Electronic & Dance + search Tech House
    composeTestRule.onNodeWithTag("sequencer_preset_cat_electronic_dance")
      .performScrollTo()
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    composeTestRule.onNodeWithTag("sequencer_preset_search")
      .performScrollTo()
      .performTextInput("House")
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("sequencer_preset_card_seq_preset_tech_house")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()

    // Drop into Arrangement lane via 48dp quick-drop button
    composeTestRule.onNodeWithTag("sequencer_quick_drop_arrangement")
      .performScrollTo()
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    composeTestRule.waitForIdle()

    assertEquals("seq_preset_tech_house", vm.sequencerLaneAssignments.value[SequencerLaneType.ARRANGEMENT]?.id)
    assertTrue(vm.lyricsMap.value.contains("Tech House (126 BPM)"))

    // Undo banner is displayed and works with >=48dp button
    composeTestRule.onNodeWithTag("sequencer_preset_undo_banner").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("action_undo_sequencer_preset")
      .performScrollTo()
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    composeTestRule.waitForIdle()

    assertTrue(vm.sequencerLaneAssignments.value.isEmpty())
  }
}
