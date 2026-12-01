package com.example

import com.example.audio.AudioAnalysisResult
import com.example.audio.BeatIntensityCalculator
import com.example.data.model.BlueprintCustomizationDraft
import com.example.data.model.BlueprintDestination
import com.example.data.model.BlueprintInsertMode
import com.example.data.model.BlueprintPack
import com.example.data.model.ComplianceRuleId
import com.example.data.model.ComplianceSnapshot
import com.example.data.model.EXCLUDE_LIMIT
import com.example.data.model.ExpandedLibraryCatalog
import com.example.data.model.JobType
import com.example.data.model.LOCK_LINE
import com.example.data.model.LYRICS_LIMIT
import com.example.data.model.PromptExportFormat
import com.example.data.model.PromptExportSnapshot
import com.example.data.model.PromptExportSource
import com.example.data.model.STYLE_LIMIT
import com.example.data.model.StructureArchetype
import com.example.data.model.SunoComplianceAuditor
import com.example.data.model.SunoEngineeringBlueprintCatalog
import com.example.data.model.SunoPromptExportFormatter
import org.junit.Assert.*
import org.junit.Test

class FullAuditUpgradeUnitTest {

  @Test
  fun beat_meter_reports_honest_parameter_estimate_when_audio_unmeasured() {
    val unreadAudio = AudioAnalysisResult(
      fileName = "corrupt.wav",
      durationSec = 0.0,
      bpm = null,
      bpmConfidence = "unread",
      keyName = null,
      keyClear = false,
      rmsDb = -80.0,
      peakDb = -80.0,
      lowShare = 0.0,
      centroidHz = 0.0,
      onsetRate = 0.0,
      suggestedLane = "Trap",
      pocketLabel = "Unread · No decodable audio",
      promptPreserve = "$LOCK_LINE. Add Trap drums.",
      promptOriginal = "Trap instrumental.",
      isAudioMeasured = false,
      isSpectralMeasured = false,
      measuredSpectrumBands = emptyList(),
      analysisNote = "Decode failed"
    )

    val snapshot = BeatIntensityCalculator.compute(
      variety = 0,
      weirdness = 25,
      styleInfluence = 70,
      audioInfluence = 80,
      stylePrompt = "$LOCK_LINE. Add Trap drums.",
      lyricsMap = "[Intro]\n[End]",
      excludeText = "no vocals",
      activeLane = "Trap",
      jobType = JobType.PRESERVE,
      audioAnalysis = unreadAudio
    )

    assertFalse(snapshot.audioDriven)
    assertFalse(snapshot.isMeasuredAudioSpectrum)
    assertTrue(snapshot.summaryText.contains("parameter estimate"))
    assertTrue(snapshot.summaryText.contains("no audio measured"))
  }

  @Test
  fun beat_meter_uses_real_12_band_fft_spectrum_when_measured() {
    val realSpectrum = listOf(0.92f, 0.84f, 0.71f, 0.50f, 0.44f, 0.39f, 0.36f, 0.31f, 0.25f, 0.20f, 0.14f, 0.10f)
    val measured = AudioAnalysisResult(
      fileName = "real_fft.wav",
      durationSec = 10.0,
      bpm = 136.0,
      bpmConfidence = "high",
      keyName = "G minor",
      keyClear = true,
      rmsDb = -11.0,
      peakDb = -0.4,
      lowShare = 0.55,
      centroidHz = 2600.0,
      onsetRate = 3.5,
      suggestedLane = "Trap",
      pocketLabel = "136 BPM · Balanced · Sub-heavy",
      promptPreserve = "$LOCK_LINE. Add Trap drums.",
      promptOriginal = "Trap instrumental, 136 BPM.",
      isAudioMeasured = true,
      isSpectralMeasured = true,
      measuredSpectrumBands = realSpectrum
    )

    val snapshot = BeatIntensityCalculator.compute(
      variety = 0,
      weirdness = 25,
      styleInfluence = 70,
      audioInfluence = 80,
      stylePrompt = "$LOCK_LINE. Add Trap drums.",
      lyricsMap = "[Intro]\n[End]",
      excludeText = "",
      activeLane = "Trap",
      jobType = JobType.PRESERVE,
      audioAnalysis = measured
    )

    assertTrue(snapshot.audioDriven)
    assertTrue(snapshot.isMeasuredAudioSpectrum)
    assertTrue(snapshot.summaryText.contains("FFT spectrum"))
    assertEquals(12, snapshot.bandTargets.size)
    assertTrue("Sub 32Hz band should reflect high FFT energy", snapshot.bandTargets[0] > 0.75f)
    assertTrue("Sub 32Hz energy should exceed 16kHz air band", snapshot.bandTargets[0] > snapshot.bandTargets[11])
  }

  @Test
  fun suno_compliance_auditor_detects_and_strips_artist_names_while_keeping_5_rule_contract() {
    val dirtyStyle = "Metro Boomin type beat in the style of Travis Scott with heavy distorted 808 and dark bells"
    val detected = SunoComplianceAuditor.findArtistNamesInStyle(dirtyStyle)
    assertTrue(detected.any { it.equals("Metro Boomin", ignoreCase = true) })
    assertTrue(detected.any { it.equals("Travis Scott", ignoreCase = true) })

    val cleaned = SunoComplianceAuditor.stripArtistNames(dirtyStyle)
    assertTrue(SunoComplianceAuditor.findArtistNamesInStyle(cleaned).isEmpty())
    assertFalse(cleaned.contains("type beat", ignoreCase = true))
    assertFalse(cleaned.contains("in the style of", ignoreCase = true))
    assertTrue("Sonic descriptors should stay intact: $cleaned", cleaned.contains("808") && cleaned.contains("dark bells"))

    val report = SunoComplianceAuditor.audit(
      jobType = JobType.PRESERVE,
      stylePrompt = dirtyStyle,
      lyricsMap = "[Intro]\n[End]",
      excludeText = "muddy mix",
      variety = 0,
      audioInfluence = 80
    )
    assertEquals("Core rule count contract must remain 5", 5, report.totalCount)
    assertFalse(report.noArtistNames)
    assertFalse(report.allPassed)

    val fixed = SunoComplianceAuditor.autoFixAll(
      snapshot = ComplianceSnapshot(
        jobType = JobType.PRESERVE,
        stylePrompt = dirtyStyle,
        lyricsMap = "[Intro]",
        excludeText = "muddy",
        variety = 20,
        weirdness = 25,
        styleInfluence = 70,
        audioInfluence = 40
      ),
      activeLane = "Dark trap"
    )

    val postReport = SunoComplianceAuditor.audit(
      jobType = fixed.jobType,
      stylePrompt = fixed.stylePrompt,
      lyricsMap = fixed.lyricsMap,
      excludeText = fixed.excludeText,
      variety = fixed.variety,
      audioInfluence = fixed.audioInfluence
    )
    assertEquals(5, postReport.passedCount)
    assertEquals(5, postReport.totalCount)
    assertTrue(postReport.allPassed)
    assertTrue(postReport.noArtistNames)
    assertTrue(fixed.stylePrompt.startsWith(LOCK_LINE))
    assertTrue(fixed.lyricsMap.endsWith("[End]"))
    assertTrue(fixed.stylePrompt.length <= STYLE_LIMIT)
    assertTrue(fixed.lyricsMap.length <= LYRICS_LIMIT)
    assertTrue(fixed.excludeText.length <= EXCLUDE_LIMIT)
    assertEquals(1000, STYLE_LIMIT)
    assertEquals(5000, LYRICS_LIMIT)
    assertEquals(1000, EXCLUDE_LIMIT)
  }

  @Test
  fun suno_compliance_individual_rule_enum_count_matches_auditor_checks() {
    val report = SunoComplianceAuditor.audit(
      jobType = JobType.ORIGINAL,
      stylePrompt = "Crisp boom bap vinyl drums",
      lyricsMap = "[Intro]\n[End]",
      excludeText = "",
      variety = 0,
      audioInfluence = 0
    )
    assertEquals(ComplianceRuleId.entries.size, report.checks.size)
    assertEquals(5, report.passedCount)
    assertTrue(report.allPassed)
  }

  @Test
  fun expanded_structures_cover_both_modes_and_archetypes_with_zero_lyrics_and_end_tag() {
    val expanded = ExpandedLibraryCatalog.EXPANDED_STRUCTURES
    assertEquals("Should provide 16 expanded song structures", 16, expanded.size)
    assertEquals(8, expanded.count { it.mode == JobType.PRESERVE })
    assertEquals(8, expanded.count { it.mode == JobType.ORIGINAL })

    val expectedArchetypes = listOf(
      StructureArchetype.DROPS,
      StructureArchetype.CHOPS,
      StructureArchetype.MINIMAL,
      StructureArchetype.EXTENDED_ARCS
    )
    expectedArchetypes.forEach { arch ->
      assertEquals(2, expanded.count { it.mode == JobType.PRESERVE && it.archetype == arch })
      assertEquals(2, expanded.count { it.mode == JobType.ORIGINAL && it.archetype == arch })
    }

    val lyricMarkers = listOf("[Chorus:", "insert lyrics", "la la", "yeah yeah", "placeholder")
    expanded.forEach { item ->
      assertTrue("${item.id} exceeds 5000 chars", item.chars <= LYRICS_LIMIT)
      assertTrue("${item.id} must end with [End]", item.endsWithEndTag)
      assertTrue("${item.id} must contain [Instrumental]", item.text.contains("[Instrumental]"))
      // Every non-empty line must be either a [Tag] or parenthetical (directive)
      item.text.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
        assertTrue(
          "${item.id} has non-tag/directive line: '$line'",
          line.startsWith("[") || line.startsWith("(")
        )
      }
      lyricMarkers.forEach { bad ->
        assertFalse("${item.id} should not contain '$bad'", item.text.contains(bad, ignoreCase = true))
      }
    }
  }

  @Test
  fun expanded_style_bank_prompts_cover_41_lanes_dual_mode_within_1000_chars_and_zero_artists() {
    val expandedStyles = ExpandedLibraryCatalog.EXPANDED_STYLE_PROMPTS
    assertEquals("82 dual-mode prompts across 41 lanes", 82, expandedStyles.size)
    val distinctLanes = expandedStyles.map { it.subgenre }.distinct()
    assertEquals("All 41 studio lanes must be covered", 41, distinctLanes.size)

    expandedStyles.forEach { entry ->
      assertTrue(entry.isDualMode)
      assertTrue(entry.isExpandedAddition)
      assertTrue("${entry.id} original exceeds 1000c", entry.originalText.length <= STYLE_LIMIT)
      assertTrue("${entry.id} preserve exceeds 1000c", entry.preserveText.length <= STYLE_LIMIT)
      assertTrue(
        "${entry.id} preserve must contain exact LOCK_LINE",
        entry.preserveText.startsWith(LOCK_LINE)
      )
      assertTrue(
        "${entry.id} original has artist names",
        SunoComplianceAuditor.findArtistNamesInStyle(entry.originalText).isEmpty()
      )
      assertTrue(
        "${entry.id} preserve has artist names",
        SunoComplianceAuditor.findArtistNamesInStyle(entry.preserveText).isEmpty()
      )
      assertTrue(
        "${entry.id} original triggered negative directive check",
        SunoComplianceAuditor.findNegativeTermsInStyle(entry.originalText).isEmpty()
      )
      assertTrue(
        "${entry.id} preserve triggered negative directive check",
        SunoComplianceAuditor.findNegativeTermsInStyle(entry.preserveText).isEmpty()
      )
    }
  }

  @Test
  fun suno_engineering_blueprints_12_entries_obey_all_suno_rules_and_insert_modes() {
    val all = SunoEngineeringBlueprintCatalog.ALL_BLUEPRINTS
    assertEquals(12, all.size)
    assertEquals(3, all.count { it.pack == BlueprintPack.PRESERVE_FLIPS })
    assertEquals(3, all.count { it.pack == BlueprintPack.BEEF_UP_808 })
    assertEquals(3, all.count { it.pack == BlueprintPack.GOSPEL_SOUL })
    assertEquals(3, all.count { it.pack == BlueprintPack.STRUCTURES })

    all.forEach { bp ->
      val draftPreserve = SunoEngineeringBlueprintCatalog.defaultDraftFor(bp, measuredBpm = 128, measuredKey = "F minor")
        .copy(jobType = JobType.PRESERVE)
      val assembledP = SunoEngineeringBlueprintCatalog.assemble(bp, draftPreserve)
      assertTrue(assembledP.stylePrompt.contains(LOCK_LINE))
      assertTrue(assembledP.stylePrompt.length <= STYLE_LIMIT)
      assertTrue(assembledP.lyricsMap.length <= LYRICS_LIMIT)
      assertTrue(assembledP.excludeText.length <= EXCLUDE_LIMIT)
      assertTrue(assembledP.lyricsMap.trimEnd().endsWith("[End]"))
      assertTrue(assembledP.auditReport.allPassed)
      assertTrue(assembledP.auditReport.noArtistNames)

      val draftOriginal = draftPreserve.copy(jobType = JobType.ORIGINAL)
      val assembledO = SunoEngineeringBlueprintCatalog.assemble(bp, draftOriginal)
      assertFalse(assembledO.stylePrompt.contains(LOCK_LINE))
      assertTrue(assembledO.stylePrompt.length <= STYLE_LIMIT)
      assertTrue(assembledO.auditReport.allPassed)
    }

    val targetBp = all.first()
    val structOnlyDraft = BlueprintCustomizationDraft(
      blueprintId = targetBp.id,
      jobType = JobType.ORIGINAL,
      bpm = 96,
      keySignature = "A minor",
      selectedTokensByGroup = emptyMap(),
      insertMode = BlueprintInsertMode.STRUCTURE_ONLY,
      destination = BlueprintDestination.BUILD
    )
    val mergedStruct = SunoEngineeringBlueprintCatalog.applyToWorkspace(
      blueprint = targetBp,
      draft = structOnlyDraft,
      currentStyle = "Kept custom trap sound",
      currentLyrics = "[Intro]\n[End]",
      currentExclude = "muddy mids",
      currentVariety = 5,
      currentWeirdness = 30,
      currentStyleInfluence = 75,
      currentAudioInfluence = 0
    )
    assertEquals("Kept custom trap sound", mergedStruct.stylePrompt)
    assertTrue(mergedStruct.lyricsMap.trimEnd().endsWith("[End]"))
  }

  @Test
  fun suno_prompt_export_formatter_builds_suno_ready_and_full_session_txt_and_safe_filenames() {
    val snapshot = PromptExportSnapshot(
      jobType = JobType.PRESERVE,
      activeLane = "Memphis phonk / dark trap",
      stylePrompt = "$LOCK_LINE. Dark cowbell phonk bounce, saturated 808 sub, 132 BPM.",
      excludeText = "pop vocals, clean acoustic guitars",
      lyricsMap = "[Instrumental]\n[Intro]\n[Drop]\n[Outro]\n[End]",
      simplePrompt = "$LOCK_LINE. Dark cowbell phonk bounce, 132 BPM.\n\n[Instrumental]\n[Intro]\n[Drop]\n[End]",
      variety = 0,
      weirdness = 24,
      styleInfluence = 72,
      audioInfluence = 82,
      measuredBpm = 132,
      measuredKey = "G minor"
    )

    val sunoReadyBuild = SunoPromptExportFormatter.formatDocument(
      snapshot = snapshot,
      source = PromptExportSource.BUILD_BOXES,
      format = PromptExportFormat.SUNO_READY,
      generatedAtLabel = "2026-11-21 17:15"
    )
    assertTrue(sunoReadyBuild.contains("[STYLE OF MUSIC]"))
    assertTrue(sunoReadyBuild.contains("[EXCLUDE STYLES]"))
    assertTrue(sunoReadyBuild.contains("[LYRICS / STRUCTURE MAP]"))
    assertTrue(sunoReadyBuild.contains(LOCK_LINE))
    assertFalse(sunoReadyBuild.contains("Sliders:"))

    val fullSessionBuild = SunoPromptExportFormatter.formatDocument(
      snapshot = snapshot,
      source = PromptExportSource.BUILD_BOXES,
      format = PromptExportFormat.FULL_SESSION,
      generatedAtLabel = "2026-11-21 17:15"
    )
    assertTrue(fullSessionBuild.contains("Model: Model v6"))
    assertTrue(fullSessionBuild.contains("Measured Audio: 132 BPM · G minor"))
    assertTrue(fullSessionBuild.contains("Variety 0 | Weirdness 24 | Style Influence 72 | Audio Influence 82"))
    assertTrue(fullSessionBuild.contains("Suno v6 Compliance: PASS"))
    assertTrue(fullSessionBuild.contains("[STYLE OF MUSIC]"))

    val simpleReady = SunoPromptExportFormatter.formatDocument(
      snapshot = snapshot,
      source = PromptExportSource.SIMPLE_COMPOSER,
      format = PromptExportFormat.SUNO_READY,
      generatedAtLabel = "2026-11-21 17:15"
    )
    assertTrue(simpleReady.contains("[SIMPLE ALL-IN-ONE PROMPT]"))
    assertTrue(simpleReady.contains("[End]"))

    val extractedHeader = SunoPromptExportFormatter.extractSimpleStyleHeader(snapshot.simplePrompt)
    assertEquals("$LOCK_LINE. Dark cowbell phonk bounce, 132 BPM.", extractedHeader)

    val buildFilename = SunoPromptExportFormatter.buildSafeFilename(
      activeLane = snapshot.activeLane,
      jobType = JobType.PRESERVE,
      measuredBpm = 132,
      source = PromptExportSource.BUILD_BOXES
    )
    assertEquals("memphis_phonk_dark_trap_132bpm_preserve.txt", buildFilename)

    val simpleFilename = SunoPromptExportFormatter.buildSafeFilename(
      activeLane = "Trap",
      jobType = JobType.ORIGINAL,
      measuredBpm = null,
      source = PromptExportSource.SIMPLE_COMPOSER
    )
    assertEquals("trap_create_simple.txt", simpleFilename)

    assertEquals(
      "my_custom_beat.txt",
      SunoPromptExportFormatter.ensureTxtExtension("my/custom:beat", "fallback.txt")
    )
    assertEquals(
      "custom_take.txt",
      SunoPromptExportFormatter.ensureTxtExtension("custom_take.TXT", "fallback.txt")
    )
  }
}
