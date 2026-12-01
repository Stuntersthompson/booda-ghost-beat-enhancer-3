package com.example.data.model

enum class SequencerSectionRole(val label: String, val shortCode: String) {
  INTRO("Intro", "INT"),
  BUILD("Build / Lift", "BLD"),
  VERSE("Verse Groove", "VRS"),
  CHORUS("Hook / Drop", "CHR"),
  BREAKDOWN("Break / Bridge", "BRK"),
  OUTRO("Outro", "OUT")
}

enum class DrumFillOption(val label: String, val sunoDirective: String) {
  SNARE_ROLL("Snare Roll", "tight 16th-to-32nd snare roll fill"),
  HAT_STUTTER("Hat Stutter", "triplet hi-hat stutter accent"),
  TOM_FILL("Tom Fill", "punchy acoustic-trap tom turnaround fill"),
  SLIDE_808("808 Slide", "octave 808 pitch-slide turnaround")
}

enum class TransitionOption(val label: String, val sunoDirective: String) {
  REVERSE_CYMBAL("Reverse Cymbal", "reverse cymbal swell into next bar"),
  DROP_CUT("Drop Cut", "1-beat stop-time drum cutout before downbeat"),
  FILTER_SWEEP("Filter Sweep", "warm low-pass filter sweep transition"),
  TAPE_STOP("Tape Stop", "analog tape-stop deceleration brake"),
  RISER_BUILD("Riser Build", "climbing tension riser into impact")
}

data class TrackSequencerSection(
  val id: String,
  val barOrderLabel: String,
  val sunoTag: String,
  val shortLabel: String,
  val role: SequencerSectionRole,
  val basePreserveCue: String,
  val baseOriginalCue: String,
  val selectedFills: Set<DrumFillOption> = emptySet(),
  val selectedTransitions: Set<TransitionOption> = emptySet(),
  val isEnabled: Boolean = true,
  val barLength: Int = DEFAULT_BAR_LENGTH
) {
  companion object {
    const val DEFAULT_BAR_LENGTH = 4
  }
}

object TrackSequencerEngine {

  const val SECTION_COUNT = 16
  const val DEFAULT_BAR_LENGTH = TrackSequencerSection.DEFAULT_BAR_LENGTH
  const val DEFAULT_BPM = 120
  val VALID_BAR_LENGTHS: List<Int> = listOf(2, 4, 8, 16)

  fun default16Sections(): List<TrackSequencerSection> = listOf(
    TrackSequencerSection(
      id = "sec_01_intro",
      barOrderLabel = "01",
      sunoTag = "[Intro]",
      shortLabel = "Intro",
      role = SequencerSectionRole.INTRO,
      basePreserveCue = "uploaded sample plays solo exactly as performed, canvas drums muted",
      baseOriginalCue = "4-bar atmospheric melodic motif sets tempo and mood",
      selectedTransitions = emptySet()
    ),
    TrackSequencerSection(
      id = "sec_02_intro_riser",
      barOrderLabel = "02",
      sunoTag = "[Intro Riser]",
      shortLabel = "Intro Riser",
      role = SequencerSectionRole.BUILD,
      basePreserveCue = "subtle percussion pickup underneath sample without altering melody",
      baseOriginalCue = "subtle rim clicks and sub swell introduce pocket tension",
      selectedTransitions = setOf(TransitionOption.RISER_BUILD)
    ),
    TrackSequencerSection(
      id = "sec_03_verse_1",
      barOrderLabel = "03",
      sunoTag = "[Verse 1]",
      shortLabel = "Verse 1",
      role = SequencerSectionRole.VERSE,
      basePreserveCue = "canvas kick and crisp snare pocket enter underneath sample, clean midrange",
      baseOriginalCue = "full drum groove and warm sub lock into open verse pocket",
      selectedFills = emptySet()
    ),
    TrackSequencerSection(
      id = "sec_04_pre_chorus_1",
      barOrderLabel = "04",
      sunoTag = "[Pre-Chorus 1]",
      shortLabel = "Pre-Hook 1",
      role = SequencerSectionRole.BUILD,
      basePreserveCue = "canvas hats tighten slightly underneath while sample phrase lifts",
      baseOriginalCue = "percussion layers tighten as harmonic tension climbs",
      selectedFills = setOf(DrumFillOption.HAT_STUTTER)
    ),
    TrackSequencerSection(
      id = "sec_05_build_up_1",
      barOrderLabel = "05",
      sunoTag = "[Build-Up 1]",
      shortLabel = "Build-Up 1",
      role = SequencerSectionRole.BUILD,
      basePreserveCue = "canvas tension lift underneath sample leading into main drop",
      baseOriginalCue = "energetic pre-drop climb building into bar 1 impact",
      selectedFills = setOf(DrumFillOption.SNARE_ROLL),
      selectedTransitions = setOf(TransitionOption.DROP_CUT)
    ),
    TrackSequencerSection(
      id = "sec_06_drop_1",
      barOrderLabel = "06",
      sunoTag = "[Drop 1]",
      shortLabel = "Drop 1",
      role = SequencerSectionRole.CHORUS,
      basePreserveCue = "hard bar-1 canvas kick & tuned 808 punch underneath sample lead",
      baseOriginalCue = "explosive downbeat impact with punchy kick and deep tuned 808",
      selectedFills = emptySet()
    ),
    TrackSequencerSection(
      id = "sec_07_chorus_1",
      barOrderLabel = "07",
      sunoTag = "[Chorus 1]",
      shortLabel = "Chorus 1",
      role = SequencerSectionRole.CHORUS,
      basePreserveCue = "full canvas drum pocket + 808 spice at peak weight, sample untouched",
      baseOriginalCue = "peak hook energy with full drums, heavy sub, and crisp stereo tops",
      selectedFills = setOf(DrumFillOption.SLIDE_808)
    ),
    TrackSequencerSection(
      id = "sec_08_post_chorus_1",
      barOrderLabel = "08",
      sunoTag = "[Post-Chorus 1]",
      shortLabel = "Post-Hook 1",
      role = SequencerSectionRole.VERSE,
      basePreserveCue = "canvas hats coast smoothly underneath sample tail",
      baseOriginalCue = "bouncy post-hook pocket rides sub momentum with open space"
    ),
    TrackSequencerSection(
      id = "sec_09_verse_2",
      barOrderLabel = "09",
      sunoTag = "[Verse 2]",
      shortLabel = "Verse 2",
      role = SequencerSectionRole.VERSE,
      basePreserveCue = "stripped-back canvas kick/snare pocket gives sample room to breathe",
      baseOriginalCue = "fresh verse pocket with varied hi-hat accents and punchy groove"
    ),
    TrackSequencerSection(
      id = "sec_10_pre_chorus_2",
      barOrderLabel = "10",
      sunoTag = "[Pre-Chorus 2]",
      shortLabel = "Pre-Hook 2",
      role = SequencerSectionRole.BUILD,
      basePreserveCue = "syncopated canvas percussion lifts underneath sample phrasing",
      baseOriginalCue = "rising counter-rhythm sets up second pre-drop lift",
      selectedTransitions = setOf(TransitionOption.REVERSE_CYMBAL)
    ),
    TrackSequencerSection(
      id = "sec_11_build_up_2",
      barOrderLabel = "11",
      sunoTag = "[Build-Up 2]",
      shortLabel = "Build-Up 2",
      role = SequencerSectionRole.BUILD,
      basePreserveCue = "tight canvas turnaround fill before second chorus drop",
      baseOriginalCue = "rapid drum turnaround builds tension before Chorus 2",
      selectedFills = setOf(DrumFillOption.SNARE_ROLL, DrumFillOption.TOM_FILL),
      selectedTransitions = setOf(TransitionOption.RISER_BUILD)
    ),
    TrackSequencerSection(
      id = "sec_12_chorus_2",
      barOrderLabel = "12",
      sunoTag = "[Chorus 2]",
      shortLabel = "Chorus 2",
      role = SequencerSectionRole.CHORUS,
      basePreserveCue = "heaviest canvas drum & 808 bounce locking underneath original lead",
      baseOriginalCue = "fullest chorus weight with driving kick, heavy 808, and open hats"
    ),
    TrackSequencerSection(
      id = "sec_13_beat_break",
      barOrderLabel = "13",
      sunoTag = "[Beat Break]",
      shortLabel = "Beat Break",
      role = SequencerSectionRole.BREAKDOWN,
      basePreserveCue = "all canvas drums and 808 drop out — uploaded sample solo untouched",
      baseOriginalCue = "all drums cut out leaving core melodic motif exposed",
      selectedTransitions = setOf(TransitionOption.FILTER_SWEEP)
    ),
    TrackSequencerSection(
      id = "sec_14_bridge",
      barOrderLabel = "14",
      sunoTag = "[Bridge]",
      shortLabel = "Bridge",
      role = SequencerSectionRole.BREAKDOWN,
      basePreserveCue = "sparse halftime rimshots and light hats re-enter under sample",
      baseOriginalCue = "halftime tension bridge with deep sub swell and spacious rimshots",
      selectedFills = setOf(DrumFillOption.HAT_STUTTER)
    ),
    TrackSequencerSection(
      id = "sec_15_final_chorus",
      barOrderLabel = "15",
      sunoTag = "[Final Chorus]",
      shortLabel = "Final Chorus",
      role = SequencerSectionRole.CHORUS,
      basePreserveCue = "maximum climax canvas drums + 808 lock underneath untouched sample",
      baseOriginalCue = "climax final chorus with full percussion stack and maximum sub impact",
      selectedFills = setOf(DrumFillOption.SLIDE_808)
    ),
    TrackSequencerSection(
      id = "sec_16_outro",
      barOrderLabel = "16",
      sunoTag = "[Outro]",
      shortLabel = "Outro",
      role = SequencerSectionRole.OUTRO,
      basePreserveCue = "canvas drums strip back cleanly so original sample finishes solo",
      baseOriginalCue = "drums peel away layer by layer into clean melodic fade",
      selectedTransitions = setOf(TransitionOption.TAPE_STOP)
    )
  )

  fun reorderSections(
    sections: List<TrackSequencerSection>,
    fromIndex: Int,
    toIndex: Int
  ): List<TrackSequencerSection> {
    if (sections.isEmpty()) return sections
    val safeFrom = fromIndex.coerceIn(0, sections.lastIndex)
    val safeTo = toIndex.coerceIn(0, sections.lastIndex)
    if (safeFrom == safeTo) return sections
    val mutable = sections.toMutableList()
    val moved = mutable.removeAt(safeFrom)
    mutable.add(safeTo, moved)
    return mutable
  }

  fun toggleFill(
    sections: List<TrackSequencerSection>,
    sectionId: String,
    fill: DrumFillOption
  ): List<TrackSequencerSection> = sections.map { section ->
    if (section.id != sectionId) {
      section
    } else {
      val next = if (section.selectedFills.contains(fill)) {
        section.selectedFills - fill
      } else {
        section.selectedFills + fill
      }
      section.copy(selectedFills = next)
    }
  }

  fun toggleTransition(
    sections: List<TrackSequencerSection>,
    sectionId: String,
    transition: TransitionOption
  ): List<TrackSequencerSection> = sections.map { section ->
    if (section.id != sectionId) {
      section
    } else {
      val next = if (section.selectedTransitions.contains(transition)) {
        section.selectedTransitions - transition
      } else {
        section.selectedTransitions + transition
      }
      section.copy(selectedTransitions = next)
    }
  }

  fun toggleSectionEnabled(
    sections: List<TrackSequencerSection>,
    sectionId: String
  ): List<TrackSequencerSection> {
    val activeCount = sections.count { it.isEnabled }
    return sections.map { section ->
      if (section.id != sectionId) {
        section
      } else if (section.isEnabled && activeCount <= 1) {
        // Keep at least one active section so [Instrumental] + section + [End] stays Suno-valid
        section
      } else {
        section.copy(isEnabled = !section.isEnabled)
      }
    }
  }

  fun setSectionBarLength(
    sections: List<TrackSequencerSection>,
    sectionId: String,
    barLength: Int
  ): List<TrackSequencerSection> {
    val safeBars = barLength.coerceIn(2, 16)
    return sections.map { section ->
      if (section.id == sectionId) {
        section.copy(barLength = safeBars)
      } else {
        section
      }
    }
  }

  fun totalActiveBars(sections: List<TrackSequencerSection>): Int =
    sections.filter { it.isEnabled }.sumOf { it.barLength.coerceIn(2, 16) }

  fun estimateDurationSeconds(sections: List<TrackSequencerSection>, bpm: Int): Int {
    val totalBars = totalActiveBars(sections)
    if (totalBars <= 0) return 0
    val safeBpm = bpm.coerceIn(40, 240)
    return ((totalBars * 240.0) / safeBpm).toInt().coerceAtLeast(1)
  }

  fun formatDurationShort(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
  }

  fun resolveEffectiveBpm(
    syncedBpm: Int?,
    laneAssignments: Map<SequencerLaneType, SequencerGenrePreset>
  ): Int {
    if (syncedBpm != null && syncedBpm in 40..240) return syncedBpm
    return laneAssignments[SequencerLaneType.ARRANGEMENT]?.bpm
      ?: laneAssignments.values.firstOrNull()?.bpm
      ?: DEFAULT_BPM
  }

  fun clearSectionModifiers(
    sections: List<TrackSequencerSection>,
    sectionId: String
  ): List<TrackSequencerSection> = sections.map { section ->
    if (section.id == sectionId) {
      section.copy(selectedFills = emptySet(), selectedTransitions = emptySet())
    } else {
      section
    }
  }

  fun compileSectionCue(
    section: TrackSequencerSection,
    lane: String,
    jobType: JobType
  ): String {
    val base = if (jobType == JobType.PRESERVE) {
      section.basePreserveCue
    } else {
      section.baseOriginalCue
    }
    val fillDirectives = section.selectedFills.map { it.sunoDirective }
    val transitionDirectives = section.selectedTransitions.map { it.sunoDirective }
    val extras = (fillDirectives + transitionDirectives)
    val cleanLane = lane.trim().take(40)
    val laneFlavor = if (section.role == SequencerSectionRole.CHORUS && cleanLane.isNotEmpty()) {
      "$cleanLane pocket"
    } else {
      null
    }
    val barTag = if (section.barLength != DEFAULT_BAR_LENGTH) "${section.barLength} bars" else null
    val allParts = buildList {
      if (barTag != null) add(barTag)
      add(base)
      if (laneFlavor != null && !base.contains(cleanLane, ignoreCase = true)) {
        add(laneFlavor)
      }
      addAll(extras)
    }
    return SunoComplianceAuditor.stripArtistNames(allParts.joinToString(", "))
  }

  fun compileToSunoLyricsMap(
    sections: List<TrackSequencerSection>,
    lane: String,
    jobType: JobType,
    maxChars: Int = LYRICS_LIMIT,
    laneAssignments: Map<SequencerLaneType, SequencerGenrePreset> = emptyMap(),
    syncedBpm: Int? = null,
    syncedKey: String? = null
  ): String {
    val enabled = sections.filter { it.isEnabled }
    val lines = mutableListOf("[Instrumental]")
    val cleanKey = syncedKey?.trim()?.takeIf { it.isNotEmpty() && !it.equals("Unread", ignoreCase = true) }
    val cleanBpm = syncedBpm?.takeIf { it in 40..240 }
    if (cleanBpm != null || cleanKey != null) {
      val tempoParts = buildList {
        if (cleanBpm != null) add("$cleanBpm BPM")
        if (cleanKey != null) add(cleanKey)
        add("${totalActiveBars(sections)} bars")
      }
      lines.add("[Tempo: ${tempoParts.joinToString(" · ")}]")
    }
    if (laneAssignments.isNotEmpty()) {
      val stackSummary = laneAssignments.entries
        .sortedBy { it.key.ordinal }
        .joinToString(" | ") { (laneType, preset) ->
          "${laneType.shortLabel}: ${preset.subgenreTag} (${preset.bpm} BPM)"
        }
      val safeSummary = SunoComplianceAuditor.stripArtistNames(stackSummary)
      lines.add("[Lane Stack: $safeSummary]")
    }
    enabled.forEach { section ->
      val cue = compileSectionCue(section, lane, jobType)
      lines.add("${section.sunoTag} ($cue)")
    }
    lines.add("[End]")

    val joined = lines.joinToString("\n")
    if (joined.length <= maxChars) return joined
    val bodyBudget = (maxChars - 6).coerceAtLeast(0)
    val truncatedBody = joined.removeSuffix("[End]").trimEnd().take(bodyBudget).trimEnd()
    return if (truncatedBody.isBlank()) "[End]" else "$truncatedBody\n[End]"
  }
}
