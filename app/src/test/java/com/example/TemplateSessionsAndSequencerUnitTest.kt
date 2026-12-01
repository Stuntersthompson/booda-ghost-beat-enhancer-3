package com.example

import com.example.data.model.*
import com.example.data.repository.PromptSessionRepository
import org.junit.Assert.*
import org.junit.Test

class TemplateSessionsAndSequencerUnitTest {

  @Test
  fun track_sequencer_has_16_sections_and_compiles_compliant_suno_map() {
    val sections = TrackSequencerEngine.default16Sections()
    assertEquals(16, sections.size)
    assertEquals("[Intro]", sections.first().sunoTag)
    assertEquals("[Outro]", sections.last().sunoTag)

    val compiledPreserve = TrackSequencerEngine.compileToSunoLyricsMap(
      sections = sections,
      lane = "Trap",
      jobType = JobType.PRESERVE
    )
    assertTrue(compiledPreserve.startsWith("[Instrumental]"))
    assertTrue(compiledPreserve.endsWith("[End]"))
    assertTrue(compiledPreserve.length <= LYRICS_LIMIT)
    assertTrue(compiledPreserve.contains("uploaded sample plays solo"))
    assertTrue(compiledPreserve.contains("tight 16th-to-32nd snare roll fill"))
    assertTrue(compiledPreserve.contains("1-beat stop-time drum cutout"))
  }

  @Test
  fun track_sequencer_reorder_fills_transitions_and_mute_work_deterministically() {
    val initial = TrackSequencerEngine.default16Sections()
    val reordered = TrackSequencerEngine.reorderSections(initial, fromIndex = 2, toIndex = 4)
    assertEquals("sec_03_verse_1", reordered[4].id)
    assertEquals("sec_04_pre_chorus_1", reordered[2].id)

    val withTomFill = TrackSequencerEngine.toggleFill(reordered, "sec_01_intro", DrumFillOption.TOM_FILL)
    assertTrue(withTomFill.first { it.id == "sec_01_intro" }.selectedFills.contains(DrumFillOption.TOM_FILL))
    val toggledOff = TrackSequencerEngine.toggleFill(withTomFill, "sec_01_intro", DrumFillOption.TOM_FILL)
    assertFalse(toggledOff.first { it.id == "sec_01_intro" }.selectedFills.contains(DrumFillOption.TOM_FILL))

    val withSweep = TrackSequencerEngine.toggleTransition(reordered, "sec_01_intro", TransitionOption.FILTER_SWEEP)
    assertTrue(withSweep.first { it.id == "sec_01_intro" }.selectedTransitions.contains(TransitionOption.FILTER_SWEEP))

    val muted = TrackSequencerEngine.toggleSectionEnabled(withSweep, "sec_02_intro_riser")
    assertFalse(muted.first { it.id == "sec_02_intro_riser" }.isEnabled)
    val compiled = TrackSequencerEngine.compileToSunoLyricsMap(muted, "UK drill", JobType.ORIGINAL)
    assertFalse(compiled.contains("[Intro Riser]"))
    assertTrue(compiled.contains("[Intro]"))
    assertTrue(compiled.endsWith("[End]"))
  }

  @Test
  fun genre_template_catalog_filters_and_resolves_dual_modes_cleanly() {
    val catalog = GenreTemplateCatalog.buildUnifiedCatalog()
    assertTrue(catalog.size >= 14)

    val drillOnly = GenreTemplateCatalog.filterTemplates(
      items = catalog,
      query = "",
      genre = "Drill",
      lane = "All",
      modeFilter = "All"
    )
    assertTrue(drillOnly.isNotEmpty())
    assertTrue(drillOnly.all { it.genre == "Drill" })

    val preserveQuery = GenreTemplateCatalog.filterTemplates(
      items = catalog,
      query = "808",
      genre = "All",
      lane = "All",
      modeFilter = "Preserve"
    )
    assertTrue(preserveQuery.isNotEmpty())
    assertTrue(preserveQuery.all { it.recommendedMode == JobType.PRESERVE })

    val sampleTemplate = catalog.first()
    val preserveStyle = sampleTemplate.resolveStyle(JobType.PRESERVE)
    val originalStyle = sampleTemplate.resolveStyle(JobType.ORIGINAL)
    assertTrue(preserveStyle.contains(LOCK_LINE))
    assertFalse(originalStyle.contains(LOCK_LINE))
    assertTrue(preserveStyle.length <= STYLE_LIMIT)
    assertTrue(originalStyle.length <= STYLE_LIMIT)
    assertTrue(sampleTemplate.resolveLyrics(JobType.PRESERVE).endsWith("[End]"))
    assertTrue(sampleTemplate.resolveSimplePrompt(JobType.ORIGINAL).length <= SIMPLE_WORKING_LIMIT)
  }

  @Test
  fun prompt_session_fallback_title_and_filter_match_expected_formats() {
    assertEquals(
      "UK drill · 142 BPM · Preserve",
      PromptSessionEntity.buildFallbackTitle("UK drill", "142 BPM", JobType.PRESERVE)
    )
    assertEquals(
      "Trap · Original",
      PromptSessionEntity.buildFallbackTitle("Trap", "", JobType.ORIGINAL)
    )

    val s1 = PromptSessionEntity(
      id = 1L,
      title = "Dark Night Flip",
      stylePrompt = "$LOCK_LINE. Add UK drill drums underneath",
      lyricsMap = "[Intro]\n[End]",
      excludeText = "pop vocals",
      simplePrompt = "Simple",
      activeLane = "UK drill",
      jobType = JobType.PRESERVE.value,
      bpmHint = "142 BPM"
    )
    val s2 = PromptSessionEntity(
      id = 2L,
      title = "",
      stylePrompt = "Warm lo-fi Rhodes chords",
      lyricsMap = "[Intro]\n[End]",
      excludeText = "harsh cymbals",
      simplePrompt = "Simple",
      activeLane = "Jazz rap / lo-fi",
      jobType = JobType.ORIGINAL.value,
      bpmHint = "84 BPM"
    )
    val list = listOf(s1, s2)
    assertEquals(listOf(s1), PromptSessionRepository.filterSessions(list, "Night", "All"))
    assertEquals(listOf(s2), PromptSessionRepository.filterSessions(list, "84 BPM", "Original"))
    assertEquals("Jazz rap / lo-fi · 84 BPM · Original", s2.resolveDisplayTitle())
  }
}
