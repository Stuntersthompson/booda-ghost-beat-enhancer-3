package com.example.data.model

enum class TemplateApplyTarget(val label: String, val subtitle: String) {
  BOTH("Both Build & Simple", "Load all 3 Build boxes, sliders & Simple composer"),
  BUILD_ONLY("Build Only", "Update Style, Exclude, Lyrics Map & sliders only"),
  SIMPLE_ONLY("Simple Only", "Load unified Style + Map into Simple composer only")
}

data class GenreTemplateItem(
  val id: String,
  val title: String,
  val genre: String,
  val lane: String,
  val recommendedMode: JobType,
  val supportsDualMode: Boolean,
  val bpmHint: String,
  val stylePreserve: String,
  val styleOriginal: String,
  val excludeText: String,
  val lyricsPreserve: String,
  val lyricsOriginal: String,
  val variety: Int = 0,
  val weirdness: Int = 25,
  val styleInfluence: Int = 70,
  val audioInfluence: Int = 80,
  val sourceLabel: String = "Curated Genre",
  val roomTemplateId: Long? = null
) {
  fun resolveStyle(mode: JobType): String {
    val raw = if (mode == JobType.PRESERVE) stylePreserve else styleOriginal
    val clean = SunoComplianceAuditor.stripArtistNames(raw.trim())
    return if (mode == JobType.PRESERVE && !clean.contains(LOCK_LINE)) {
      val prefix = "$LOCK_LINE. "
      val budget = (STYLE_LIMIT - prefix.length).coerceAtLeast(0)
      if (clean.isBlank()) LOCK_LINE else "$prefix${clean.take(budget).trimEnd()}"
    } else if (mode == JobType.ORIGINAL) {
      clean.replace("$LOCK_LINE. ", "").replace(LOCK_LINE, "").trim().take(STYLE_LIMIT)
    } else {
      clean.take(STYLE_LIMIT)
    }
  }

  fun resolveLyrics(mode: JobType): String {
    val raw = (if (mode == JobType.PRESERVE) lyricsPreserve else lyricsOriginal).trimEnd()
    return if (raw.endsWith("[End]")) {
      raw.take(LYRICS_LIMIT)
    } else {
      val budget = (LYRICS_LIMIT - 6).coerceAtLeast(0)
      val body = raw.take(budget).trimEnd()
      if (body.isBlank()) "[Instrumental]\n[End]" else "$body\n[End]"
    }
  }

  fun resolveSliders(mode: JobType): TemplateSliderValues {
    return if (mode == JobType.PRESERVE) {
      TemplateSliderValues(
        variety = 0,
        weirdness = weirdness.coerceIn(0, 100),
        styleInfluence = styleInfluence.coerceIn(0, 100),
        audioInfluence = audioInfluence.coerceIn(75, 85)
      )
    } else {
      TemplateSliderValues(
        variety = variety.coerceIn(0, 100),
        weirdness = weirdness.coerceIn(0, 100),
        styleInfluence = styleInfluence.coerceIn(0, 100),
        audioInfluence = 0
      )
    }
  }

  fun resolveSimplePrompt(mode: JobType): String {
    val styleHeader = resolveStyle(mode)
    val lyrics = resolveLyrics(mode)
    return "$styleHeader\n\n$lyrics".take(SIMPLE_WORKING_LIMIT)
  }
}

data class TemplateSliderValues(
  val variety: Int,
  val weirdness: Int,
  val styleInfluence: Int,
  val audioInfluence: Int
)

data class TemplateWorkspaceUndoSnapshot(
  val templateTitle: String,
  val target: TemplateApplyTarget,
  val jobType: JobType,
  val activeLane: String,
  val stylePrompt: String,
  val lyricsMap: String,
  val excludeText: String,
  val simplePrompt: String,
  val variety: Int,
  val weirdness: Int,
  val styleInfluence: Int,
  val audioInfluence: Int,
  val appliedTemplateId: Long?
)

object GenreTemplateCatalog {

  private fun preserveMap(laneLabel: String, drumDesc: String): String = """
[Instrumental]
[Intro] (uploaded sample plays solo exactly as performed, canvas drums muted)
[Verse 1] (canvas $laneLabel drums enter underneath — $drumDesc, sample untouched)
[Build-Up] (snare roll & tension riser build under sample)
[Chorus 1] (bar 1 drop — tuned 808 + crisp canvas drums lock under sample lead)
[Breakdown] (all canvas drums out, original sample plays solo)
[Chorus 2] (heaviest canvas drum & 808 pocket, sample untouched)
[Outro] (canvas drums fade out cleanly, sample finishes solo)
[End]""".trimIndent()

  private fun originalMap(laneLabel: String, drumDesc: String): String = """
[Instrumental]
[Intro] (melodic motif sets $laneLabel mood and tempo)
[Verse 1] (full drum pocket enters — $drumDesc, warm sub weight)
[Build-Up] (tight snare roll and riser build into bar 1 drop)
[Chorus 1] (explosive hook drop, peak drum knock and deep 808)
[Breakdown] (drums cut out cleanly leaving harmonic lead exposed)
[Chorus 2] (final heaviest drop with full percussion bounce)
[Outro] (percussion peels away into clean resolution)
[End]""".trimIndent()

  val CURATED_TEMPLATES: List<GenreTemplateItem> = listOf(
    GenreTemplateItem(
      id = "gt_trap_dark_knock",
      title = "Dark Trap Soft-Clipped 808",
      genre = "Trap & Dark",
      lane = "Trap",
      recommendedMode = JobType.ORIGINAL,
      supportsDualMode = true,
      bpmHint = "140 BPM · F# minor",
      stylePreserve = "$LOCK_LINE. Add modern dark trap drums underneath only (rolling 1/32 hats, crisp snare on 3, soft-clipped 808 sub), 140 BPM, spice only, sample stays lead.",
      styleOriginal = "modern dark trap instrumental, 140 BPM, F# minor, ominous bell motif, soft-clipped saturated 808 sub, dry punchy kick, crisp rolling 1/32 hi-hats, clean headroom.",
      excludeText = "boomy low-mid mud, phase cancellation, vocals, acoustic strum, cheerful major chords",
      lyricsPreserve = preserveMap("dark trap", "rolling 1/32 hats and soft-clipped 808"),
      lyricsOriginal = originalMap("dark trap", "punchy kick, crisp snare on 3, rolling hats"),
      variety = 0,
      weirdness = 24,
      styleInfluence = 74,
      audioInfluence = 80
    ),
    GenreTemplateItem(
      id = "gt_boombap_mpc_vinyl",
      title = "MPC-3000 Vinyl Boom Bap",
      genre = "Boom Bap & Soul",
      lane = "Boom bap",
      recommendedMode = JobType.PRESERVE,
      supportsDualMode = true,
      bpmHint = "90 BPM · D minor",
      stylePreserve = "$LOCK_LINE. Add 60% MPC swung boom bap drums underneath only (crunchy SP-1200 kick, dry woody snare crack on 2 and 4, warm upright sub), 90 BPM, sample untouched.",
      styleOriginal = "classic 90s East Coast boom bap instrumental, 90 BPM, D minor, dusty vinyl crackle, crunchy SP-1200 kick, dry woody snare crack on 2 and 4, warm upright double bass, chopped jazz piano.",
      excludeText = "modern trap hi-hat rolls, EDM risers, harsh autotune, vocals, sterile digital polish",
      lyricsPreserve = preserveMap("MPC boom bap", "swung SP-1200 kick and woody snare"),
      lyricsOriginal = originalMap("boom bap", "crunchy kick, dry snare on 2 and 4, warm sub"),
      variety = 0,
      weirdness = 22,
      styleInfluence = 70,
      audioInfluence = 82
    ),
    GenreTemplateItem(
      id = "gt_uk_drill_glide",
      title = "UK Sliding 808 Drill Lock",
      genre = "Drill",
      lane = "UK drill",
      recommendedMode = JobType.PRESERVE,
      supportsDualMode = true,
      bpmHint = "142 BPM · C minor",
      stylePreserve = "$LOCK_LINE. Add UK drill percussion underneath only (pitch-sliding 808 glides, syncopated offbeat snare on 3 and 4-and, tight triplet hats), 142 BPM, sample vocals stay lead.",
      styleOriginal = "dark UK drill instrumental, 142 BPM, C minor, haunting minor choir pad, pitch-sliding 808 bass glides, syncopated offbeat snare on 3 and 4-and, crisp triplet hi-hat stutters.",
      excludeText = "four on the floor kick, bright tropical marimba, pop vocals, muddy 250hz low mids",
      lyricsPreserve = preserveMap("UK drill", "sliding 808 glides and offbeat snare"),
      lyricsOriginal = originalMap("UK drill", "syncopated drill snare and pitch-sliding 808s"),
      variety = 0,
      weirdness = 26,
      styleInfluence = 74,
      audioInfluence = 80
    ),
    GenreTemplateItem(
      id = "gt_ny_sample_drill",
      title = "NY Sample-Chop Drill Pocket",
      genre = "Drill",
      lane = "NY sample drill",
      recommendedMode = JobType.PRESERVE,
      supportsDualMode = true,
      bpmHint = "144 BPM · G minor",
      stylePreserve = "$LOCK_LINE. Add NY sample drill drum pocket underneath only (hard sliding 808 glides, punchy syncopated snare, brisk tight drill hats), 144 BPM, sample stays lead.",
      styleOriginal = "New York sample-chop drill instrumental, 144 BPM, G minor, pitched soul loop chop, heavy sliding 808 glides, crisp gun-cock hi-hats, punchy syncopated snare.",
      excludeText = "slow boom bap swing, EDM build drops, harsh screeches, vocals",
      lyricsPreserve = preserveMap("NY drill", "brisk drill hats and sliding 808 glides"),
      lyricsOriginal = originalMap("NY drill", "tight drill hi-hats and heavy 808 slides"),
      variety = 0,
      weirdness = 25,
      styleInfluence = 72,
      audioInfluence = 82
    ),
    GenreTemplateItem(
      id = "gt_gospel_sanctuary_trap",
      title = "Sanctuary Organ & Choir Trap",
      genre = "Gospel & Choir",
      lane = "Gospel trap",
      recommendedMode = JobType.ORIGINAL,
      supportsDualMode = true,
      bpmHint = "128 BPM · Eb major",
      stylePreserve = "$LOCK_LINE. Add uplifting gospel trap drums underneath only (chest-thumping tuned 808, crisp church clap stack, subtle B3 Leslie pad underneath), 128 BPM, sample stays untouched.",
      styleOriginal = "triumphant gospel trap instrumental, 128 BPM, Eb major, Hammond B3 Leslie organ swells, lush wordless choir chords, grand piano, chest-thumping tuned 808, crisp church clap stack.",
      excludeText = "dissonant horror synths, muddy distortion, harsh screeches, rapping vocals",
      lyricsPreserve = preserveMap("gospel trap", "chest-thumping 808 and church clap stack"),
      lyricsOriginal = originalMap("gospel trap", "triumphant 808 drop and crisp church claps"),
      variety = 0,
      weirdness = 24,
      styleInfluence = 76,
      audioInfluence = 80
    ),
    GenreTemplateItem(
      id = "gt_soul_chop_preserve",
      title = "Vintage Soul Chop Extension",
      genre = "Boom Bap & Soul",
      lane = "Soul-sample hip-hop",
      recommendedMode = JobType.PRESERVE,
      supportsDualMode = true,
      bpmHint = "88 BPM · F minor",
      stylePreserve = "$LOCK_LINE. Add soulful boom-trap drums underneath only (round tuned 808 sub, warm analog kick, crisp rimshot snare on 2 and 4), 88 BPM, carved space for sample vocals.",
      styleOriginal = "warm vintage soul-sample hip-hop instrumental, 88 BPM, F minor, chopped 70s brass & pitched soul harmonies, round analog bass, crisp swung snare on 2 and 4.",
      excludeText = "cold EDM leads, harsh autotune, overcompressed hiss, muddy low-mids",
      lyricsPreserve = preserveMap("soul-chop hip-hop", "round 808 sub and crisp rimshot pocket"),
      lyricsOriginal = originalMap("soul hip-hop", "warm analog bass and swung snare pocket"),
      variety = 0,
      weirdness = 22,
      styleInfluence = 70,
      audioInfluence = 82
    ),
    GenreTemplateItem(
      id = "gt_lofi_jazz_rhodes",
      title = "Late-Night Jazz Rhodes Lo-Fi",
      genre = "Lo-Fi & Jazz",
      lane = "Jazz rap / lo-fi",
      recommendedMode = JobType.ORIGINAL,
      supportsDualMode = true,
      bpmHint = "84 BPM · Bb minor",
      stylePreserve = "$LOCK_LINE. Add dusty lo-fi brushed drums underneath only (soft round kick, brushed snare shuffle, warm upright sub), 84 BPM, subtle tape warmth, sample untouched.",
      styleOriginal = "lush late-night jazz-hop lo-fi instrumental, 84 BPM, Bb minor, warm suitcase Rhodes ninth chords, subtle vinyl crackle, brushed snare shuffle, soft kick, deep round upright bass.",
      excludeText = "harsh clipping, loud festival risers, fast double-time hats, vocals",
      lyricsPreserve = preserveMap("lo-fi jazz", "brushed snare shuffle and soft round kick"),
      lyricsOriginal = originalMap("lo-fi jazz-hop", "brushed snare groove and upright bass"),
      variety = 0,
      weirdness = 23,
      styleInfluence = 72,
      audioInfluence = 80
    ),
    GenreTemplateItem(
      id = "gt_synthwave_cyber",
      title = "Midnight Analog Synthwave",
      genre = "Synthwave & Electronic",
      lane = "Cloud rap / dreamo",
      recommendedMode = JobType.ORIGINAL,
      supportsDualMode = true,
      bpmHint = "112 BPM · A minor",
      stylePreserve = "$LOCK_LINE. Add retro analog synthwave drums underneath only (gated reverb snare, tight analog kick, warm Juno-style sub pulse), 112 BPM, sample untouched.",
      styleOriginal = "cinematic midnight dark synthwave instrumental, 112 BPM, A minor, pulsing Juno analog bass arpeggio, shimmering neon synth pads, punchy gated reverb snare, crisp modern mix.",
      excludeText = "acoustic country guitar, heavy metal distortion, vocals, muddy reverb",
      lyricsPreserve = preserveMap("analog synthwave", "gated snare and analog sub pulse"),
      lyricsOriginal = originalMap("dark synthwave", "driving analog kick and gated snare"),
      variety = 0,
      weirdness = 25,
      styleInfluence = 74,
      audioInfluence = 78
    ),
    GenreTemplateItem(
      id = "gt_afro_trap_bounce",
      title = "Afro-Trap Polyrhythm Pocket",
      genre = "Afro & Bounce",
      lane = "Afro-trap",
      recommendedMode = JobType.ORIGINAL,
      supportsDualMode = true,
      bpmHint = "112 BPM · D minor",
      stylePreserve = "$LOCK_LINE. Add Afro-trap polyrhythmic drums underneath only (shaker and djembe bounce, crisp trap hats, melodic 808 support), 112 BPM, sample untouched.",
      styleOriginal = "high-energy Afro-trap instrumental, 112 BPM, D minor, bright guitar pluck, shaker and djembe polyrhythm, log-drum accents, rolling trap hats, melodic 808 bassline.",
      excludeText = "slow sluggish drag, harsh distorted noise, vocals, screechy supersaws",
      lyricsPreserve = preserveMap("Afro-trap", "shaker polyrhythm and melodic 808"),
      lyricsOriginal = originalMap("Afro-trap", "djembe polyrhythm, log-drum hits, melodic 808"),
      variety = 0,
      weirdness = 24,
      styleInfluence = 72,
      audioInfluence = 80
    ),
    GenreTemplateItem(
      id = "gt_detroit_scam_rush",
      title = "Detroit Up-Tempo Scam Bounce",
      genre = "Trap & Dark",
      lane = "Detroit trap",
      recommendedMode = JobType.ORIGINAL,
      supportsDualMode = true,
      bpmHint = "156 BPM · A minor",
      stylePreserve = "$LOCK_LINE. Add frantic Detroit trap drums underneath only (rushed off-beat hats, crisp forward claps, short clipped 808 stabs), 156 BPM, sample stays lead.",
      styleOriginal = "up-tempo Detroit street trap instrumental, 156 BPM, A minor, eerie staccato minor piano loop, tubular bell accent, frantic off-beat hats, pushed claps, short clipped 808 stabs.",
      excludeText = "washed reverb tails, slow ballad swing, pop vocals, acoustic guitar",
      lyricsPreserve = preserveMap("Detroit trap", "rushed hats, pushed claps, clipped 808 stabs"),
      lyricsOriginal = originalMap("Detroit bounce", "snappy forward claps and staccato 808 punches"),
      variety = 0,
      weirdness = 26,
      styleInfluence = 75,
      audioInfluence = 80
    ),
    GenreTemplateItem(
      id = "gt_memphis_phonk_tape",
      title = "Memphis Phonk Tape Drift",
      genre = "Phonk & Rage",
      lane = "Drift phonk",
      recommendedMode = JobType.ORIGINAL,
      supportsDualMode = true,
      bpmHint = "134 BPM · G minor",
      stylePreserve = "$LOCK_LINE. Add Memphis drift phonk drums underneath only (tape-saturated distorted 808, crisp triplet hats, subtle cowbell accents), 134 BPM, sample stays lead.",
      styleOriginal = "dark Memphis drift phonk instrumental, 134 BPM, G minor, pitched 808 cowbell melody, cassette tape hiss, distorted saturated 808 sub, crisp triplet hi-hats, menacing bounce.",
      excludeText = "clean pop polish, cheerful major chords, bright EDM supersaws, vocals",
      lyricsPreserve = preserveMap("drift phonk", "saturated 808 and triplet hi-hats"),
      lyricsOriginal = originalMap("drift phonk", "distorted 808 sub and pitched cowbell lead"),
      variety = 0,
      weirdness = 28,
      styleInfluence = 76,
      audioInfluence = 78
    ),
    GenreTemplateItem(
      id = "gt_pluggnb_smooth",
      title = "Pluggnb Velvet Keys & 808",
      genre = "West Coast & Plugg",
      lane = "Pluggnb",
      recommendedMode = JobType.ORIGINAL,
      supportsDualMode = true,
      bpmHint = "136 BPM · C minor",
      stylePreserve = "$LOCK_LINE. Add melodic Pluggnb drums underneath only (dry Zaytoven-style crash on bar 1, crisp finger snaps, bouncy short 808), 136 BPM, sample untouched.",
      styleOriginal = "dreamy Pluggnb R&B trap instrumental, 136 BPM, C minor, lush electric piano major-7th chords, shimmering bell sparkle, dry crash on the 1, bouncy melodic 808, crisp snaps.",
      excludeText = "harsh distorted bass, horrorcore bells, noisy rock drums, vocals",
      lyricsPreserve = preserveMap("Pluggnb", "bouncy melodic 808 and crisp snaps"),
      lyricsOriginal = originalMap("Pluggnb", "dry crash accents, crisp snaps, melodic 808"),
      variety = 0,
      weirdness = 22,
      styleInfluence = 70,
      audioInfluence = 80
    ),
    GenreTemplateItem(
      id = "gt_jersey_club_bounce",
      title = "Jersey Club 5-Beat Bounce",
      genre = "Afro & Bounce",
      lane = "Jersey club rap",
      recommendedMode = JobType.PRESERVE,
      supportsDualMode = true,
      bpmHint = "140 BPM · F minor",
      stylePreserve = "$LOCK_LINE. Add Jersey club bounce drums underneath only (driving 5-beat triplet kick pattern, crisp claps, clean sub punch), 140 BPM, sample vocal chop untouched.",
      styleOriginal = "energetic Jersey club rap instrumental, 140 BPM, F minor, driving 5-beat triplet kick pattern, crisp snare/clap bounce, tight sub punch, dynamic stop-start dropouts.",
      excludeText = "slow drag drums, heavy metal guitars, acoustic folk, muddy low-mids",
      lyricsPreserve = preserveMap("Jersey club", "5-beat triplet kick pattern and clean sub"),
      lyricsOriginal = originalMap("Jersey club", "relentless 5-beat kick pattern and clap snaps"),
      variety = 0,
      weirdness = 25,
      styleInfluence = 72,
      audioInfluence = 82
    ),
    GenreTemplateItem(
      id = "gt_west_coast_gfunk",
      title = "West Coast G-Funk Cruisers",
      genre = "West Coast & Plugg",
      lane = "West Coast / G-funk",
      recommendedMode = JobType.ORIGINAL,
      supportsDualMode = true,
      bpmHint = "94 BPM · D minor",
      stylePreserve = "$LOCK_LINE. Add laid-back West Coast G-funk drums underneath only (heavy thumping kick, deep sine wave sub, crisp claps and snaps), 94 BPM, sample stays lead.",
      styleOriginal = "classic West Coast G-funk hip-hop instrumental, 94 BPM, D minor, whistling portamento synth lead, warm Rhodes chords, heavy thumping kick, deep sine wave sub bass, crisp claps.",
      excludeText = "fast UK drill hats, distorted rage synths, vocals, metal guitars",
      lyricsPreserve = preserveMap("G-funk", "heavy thumping kick and deep sine sub"),
      lyricsOriginal = originalMap("G-funk", "thumping West Coast kick, snaps, deep sine sub"),
      variety = 0,
      weirdness = 22,
      styleInfluence = 70,
      audioInfluence = 80
    )
  )

  fun buildUnifiedCatalog(
    roomTemplates: List<PromptTemplateEntity> = emptyList()
  ): List<GenreTemplateItem> {
    val roomMapped = roomTemplates.map { entity ->
      val mode = JobType.fromString(entity.jobType)
      val lane = entity.lane.ifBlank { "Trap" }
      val genreLabel = mapLaneOrCategoryToGenre(lane, entity.category)
      val preserveStyle = if (mode == JobType.PRESERVE) {
        entity.stylePrompt
      } else {
        "$LOCK_LINE. ${entity.stylePrompt}".take(STYLE_LIMIT)
      }
      val originalStyle = entity.stylePrompt
        .replace("$LOCK_LINE. ", "")
        .replace(LOCK_LINE, "")
        .trim()
      val baseLyrics = entity.lyricsMap.ifBlank {
        originalMap(lane, "tight studio drum pocket")
      }
      GenreTemplateItem(
        id = "room_${entity.id}",
        title = entity.title,
        genre = genreLabel,
        lane = lane,
        recommendedMode = mode,
        supportsDualMode = true,
        bpmHint = entity.bpmHint,
        stylePreserve = preserveStyle,
        styleOriginal = originalStyle.ifBlank { "$lane instrumental, crisp modern mix." },
        excludeText = entity.excludeText,
        lyricsPreserve = baseLyrics,
        lyricsOriginal = baseLyrics,
        variety = entity.variety,
        weirdness = entity.weirdness,
        styleInfluence = entity.styleInfluence,
        audioInfluence = entity.audioInfluence,
        sourceLabel = if (entity.isStarter) "Starter Preset" else "My Saved Preset",
        roomTemplateId = entity.id
      )
    }

    val blueprintMapped = SunoEngineeringBlueprintCatalog.ALL_BLUEPRINTS.map { bp ->
      val draftPreserve = SunoEngineeringBlueprintCatalog.defaultDraftFor(bp)
        .copy(jobType = JobType.PRESERVE)
      val draftOriginal = SunoEngineeringBlueprintCatalog.defaultDraftFor(bp)
        .copy(jobType = JobType.ORIGINAL)
      val assembledPreserve = SunoEngineeringBlueprintCatalog.assemble(bp, draftPreserve)
      val assembledOriginal = SunoEngineeringBlueprintCatalog.assemble(bp, draftOriginal)
      GenreTemplateItem(
        id = "bp_${bp.id}",
        title = bp.title,
        genre = mapLaneOrCategoryToGenre(bp.lane, bp.pack.label),
        lane = bp.lane,
        recommendedMode = bp.recommendedJobType,
        supportsDualMode = true,
        bpmHint = "${bp.defaultBpm} BPM · ${bp.defaultKey}",
        stylePreserve = assembledPreserve.stylePrompt,
        styleOriginal = assembledOriginal.stylePrompt,
        excludeText = assembledOriginal.excludeText,
        lyricsPreserve = assembledPreserve.lyricsMap,
        lyricsOriginal = assembledOriginal.lyricsMap,
        variety = bp.variety,
        weirdness = bp.weirdness,
        styleInfluence = bp.styleInfluence,
        audioInfluence = bp.audioInfluence.coerceIn(75, 85),
        sourceLabel = "Blueprint · ${bp.pack.label}",
        roomTemplateId = null
      )
    }

    return (CURATED_TEMPLATES + blueprintMapped + roomMapped)
      .distinctBy { it.id }
  }

  fun filterTemplates(
    items: List<GenreTemplateItem>,
    query: String,
    genre: String = "All",
    lane: String = "All",
    modeFilter: String = "All"
  ): List<GenreTemplateItem> {
    val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
    return items.filter { item ->
      val matchesGenre = genre == "All" || item.genre.equals(genre, ignoreCase = true)
      val matchesLane = lane == "All" || item.lane.equals(lane, ignoreCase = true)
      val matchesMode = when (modeFilter.lowercase()) {
        "preserve" -> item.recommendedMode == JobType.PRESERVE
        "original" -> item.recommendedMode == JobType.ORIGINAL
        else -> true
      }
      val matchesQuery = if (tokens.isEmpty()) {
        true
      } else {
        val haystack = buildString {
          append(item.title)
          append(' ')
          append(item.genre)
          append(' ')
          append(item.lane)
          append(' ')
          append(item.bpmHint)
          append(' ')
          append(item.stylePreserve)
          append(' ')
          append(item.styleOriginal)
          append(' ')
          append(item.excludeText)
          append(' ')
          append(item.sourceLabel)
        }.lowercase()
        tokens.all { haystack.contains(it) }
      }
      matchesGenre && matchesLane && matchesMode && matchesQuery
    }
  }

  fun distinctGenres(items: List<GenreTemplateItem>): List<String> =
    listOf("All") + items.map { it.genre }.filter { it.isNotBlank() }.distinct().sorted()

  fun distinctLanes(items: List<GenreTemplateItem>): List<String> =
    listOf("All") + items.map { it.lane }.filter { it.isNotBlank() }.distinct().sorted()

  private fun mapLaneOrCategoryToGenre(lane: String, category: String): String {
    val combined = "$lane $category".lowercase()
    return when {
      combined.contains("drill") -> "Drill"
      combined.contains("gospel") -> "Gospel & Choir"
      combined.contains("jazz") || combined.contains("lo-fi") || combined.contains("lofi") -> "Lo-Fi & Jazz"
      combined.contains("boom") || combined.contains("soul") -> "Boom Bap & Soul"
      combined.contains("phonk") || combined.contains("rage") || combined.contains("glitch") -> "Phonk & Rage"
      combined.contains("afro") || combined.contains("jersey") || combined.contains("bounce") || combined.contains("amapiano") -> "Afro & Bounce"
      combined.contains("plugg") || combined.contains("west coast") || combined.contains("g-funk") -> "West Coast & Plugg"
      combined.contains("synth") || combined.contains("cloud") -> "Synthwave & Electronic"
      else -> "Trap & Dark"
    }
  }
}
