package com.example.data.model

enum class BlueprintPack(val label: String) {
  ALL("All Packs"),
  PRESERVE_FLIPS("Preserve Flips"),
  BEEF_UP_808("808 Beef-Up"),
  GOSPEL_SOUL("Gospel & Soul"),
  STRUCTURES("Structures")
}

enum class BlueprintInsertMode(val label: String, val subtitle: String) {
  REPLACE("Replace", "Load full Style, Exclude, Lyrics & Sliders"),
  APPEND_TAGS("Append Tags", "Merge groove/BPM/key tags within 1,000c"),
  STRUCTURE_ONLY("Structure Only", "Replace Lyrics Map only, keep current Style")
}

enum class BlueprintDestination(val label: String) {
  BUILD("Build"),
  SIMPLE("Simple")
}

data class BlueprintTokenGroup(
  val id: String,
  val label: String,
  val options: List<String>
)

data class SunoEngineeringBlueprint(
  val id: String,
  val title: String,
  val subtitle: String,
  val pack: BlueprintPack,
  val recommendedJobType: JobType,
  val lane: String,
  val defaultBpm: Int,
  val defaultKey: String,
  val baseStyleTokens: List<String>,
  val excludeTokens: List<String>,
  val structureMapLines: List<String>,
  val tokenGroups: List<BlueprintTokenGroup>,
  val variety: Int,
  val weirdness: Int,
  val styleInfluence: Int,
  val audioInfluence: Int
)

data class BlueprintCustomizationDraft(
  val blueprintId: String,
  val jobType: JobType,
  val bpm: Int,
  val keySignature: String,
  val selectedTokensByGroup: Map<String, String>,
  val insertMode: BlueprintInsertMode = BlueprintInsertMode.REPLACE,
  val destination: BlueprintDestination = BlueprintDestination.BUILD
)

data class AssembledBlueprintPrompt(
  val stylePrompt: String,
  val lyricsMap: String,
  val excludeText: String,
  val variety: Int,
  val weirdness: Int,
  val styleInfluence: Int,
  val audioInfluence: Int,
  val auditReport: ComplianceAuditReport
)

data class BlueprintWorkspaceMergeResult(
  val jobType: JobType,
  val activeLane: String,
  val stylePrompt: String,
  val lyricsMap: String,
  val excludeText: String,
  val simplePrompt: String,
  val variety: Int,
  val weirdness: Int,
  val styleInfluence: Int,
  val audioInfluence: Int
)

/**
 * Curated, Suno v6-compliant engineering blueprints for beat generation & sample flipping.
 * Completely independent of the immutable 316 Style Bank prompts and 14 Slot templates.
 */
object SunoEngineeringBlueprintCatalog {

  val DEFAULT_KEYS = listOf(
    "C minor",
    "F# minor",
    "G minor",
    "A minor",
    "D minor",
    "Bb minor",
    "F minor",
    "Eb major",
    "Ab major"
  )

  val ALL_BLUEPRINTS: List<SunoEngineeringBlueprint> = listOf(
    // --- PACK 1: PRESERVE FLIPS ---
    SunoEngineeringBlueprint(
      id = "bp_preserve_soul_pocket",
      title = "Sample-Locked Soul Trap Flip",
      subtitle = "Extend upload without touching original vocal chops; adds tuned 808 + crisp snare underneath.",
      pack = BlueprintPack.PRESERVE_FLIPS,
      recommendedJobType = JobType.PRESERVE,
      lane = "Soul chop trap",
      defaultBpm = 88,
      defaultKey = "F minor",
      baseStyleTokens = listOf(
        "soulful sample-locked hip-hop instrumental",
        "drums underneath only",
        "warm analog saturation"
      ),
      excludeTokens = listOf(
        "re-harmonized melody",
        "harsh autotune",
        "busy edm risers",
        "muddy low-mid buildup",
        "off-key vocals"
      ),
      structureMapLines = listOf(
        "[Instrumental]",
        "[Intro] (uploaded sample plays solo exactly as performed)",
        "[Verse 1] (tight kick and warm sub enter underneath)",
        "[Build-Up] (filtered hat lift into stop-time beat)",
        "[Chorus 1] (full tuned 808 and crisp snare pocket)",
        "[Breakdown] (drums drop out, sample & vocal phrases solo)",
        "[Chorus 2] (final heaviest drop, sample stays lead)",
        "[Outro] (drums fade, sample tails out solo)",
        "[End]"
      ),
      tokenGroups = listOf(
        BlueprintTokenGroup(
          id = "sub",
          label = "808 / Low-End",
          options = listOf(
            "round tuned 808 sub",
            "warm analog bassline",
            "punchy short-decay 808 glide"
          )
        ),
        BlueprintTokenGroup(
          id = "pocket",
          label = "Drum Pocket",
          options = listOf(
            "spacious boom-trap swing",
            "crisp snare on 2 and 4",
            "lazy laid-back MPC pocket"
          )
        ),
        BlueprintTokenGroup(
          id = "space",
          label = "Sample Separation",
          options = listOf(
            "sidechain kick ducking under 808",
            "carved low-mid space for vocal",
            "subtle tape dust overhead"
          )
        )
      ),
      variety = 0,
      weirdness = 22,
      styleInfluence = 72,
      audioInfluence = 82
    ),
    SunoEngineeringBlueprint(
      id = "bp_preserve_dusty_mpc",
      title = "SP-404 / MPC Vinyl Flip Lock",
      subtitle = "Gritty boom-bap drum reinforcement over sampled breaks without repainting sample harmonies.",
      pack = BlueprintPack.PRESERVE_FLIPS,
      recommendedJobType = JobType.PRESERVE,
      lane = "Boom bap",
      defaultBpm = 90,
      defaultKey = "D minor",
      baseStyleTokens = listOf(
        "dusty SP-404 vinyl hip-hop drums",
        "sample melody untouched",
        "punchy transient glue"
      ),
      excludeTokens = listOf(
        "digital synth leads",
        "modern trap hi-hat rolls",
        "heavy reverb wash",
        "sung chorus vocals"
      ),
      structureMapLines = listOf(
        "[Instrumental]",
        "[Intro] (raw sampled loop solo, light vinyl noise floor)",
        "[Verse 1] (dry woody snare & swinging kick underneath)",
        "[Hook] (heavier low-pass bass anchor locking pocket)",
        "[Breakdown] (one-bar drum mute, bare sample chop)",
        "[Verse 2] (percussion ghost notes enter cleanly)",
        "[Outro] (clean sample decay)",
        "[End]"
      ),
      tokenGroups = listOf(
        BlueprintTokenGroup(
          id = "sub",
          label = "Low End",
          options = listOf(
            "deep muted upright bass",
            "filtered Moog sub pulse",
            "warm tape bass weight"
          )
        ),
        BlueprintTokenGroup(
          id = "pocket",
          label = "Drum Swing",
          options = listOf(
            "62% MPC swing ghost snares",
            "dry rimshot boom bap groove",
            "crisp shaker and open hat lifts"
          )
        )
      ),
      variety = 0,
      weirdness = 20,
      styleInfluence = 68,
      audioInfluence = 84
    ),
    SunoEngineeringBlueprint(
      id = "bp_preserve_drill_flip",
      title = "UK Drill Sample Lock Flip",
      subtitle = "Locks melodic choir/vocal sample while injecting sliding 808 glides and offbeat drill snares.",
      pack = BlueprintPack.PRESERVE_FLIPS,
      recommendedJobType = JobType.PRESERVE,
      lane = "UK drill",
      defaultBpm = 142,
      defaultKey = "C minor",
      baseStyleTokens = listOf(
        "dark UK drill percussion bed",
        "sliding 808 glides under sample",
        "sample vocal untouched"
      ),
      excludeTokens = listOf(
        "four on the floor kick",
        "bright tropical marimba",
        "new lead melodies",
        "muddy 250hz low mids"
      ),
      structureMapLines = listOf(
        "[Instrumental]",
        "[Intro] (filtered sample solo + riser sweep)",
        "[Drop] (sliding 808 & syncopated offbeat snare enter)",
        "[Verse 1] (triplet hi-hat stutters, clean sample lead)",
        "[Breakdown] (808 cut out for 2 bars, vocal sample exposed)",
        "[Drop 2] (octave 808 slides + counter snare hit)",
        "[Outro] (sample echo tail)",
        "[End]"
      ),
      tokenGroups = listOf(
        BlueprintTokenGroup(
          id = "sub",
          label = "808 Glide",
          options = listOf(
            "aggressive pitch-sliding 808",
            "clean sine octave 808 glides",
            "saturated crunch-edge drill 808"
          )
        ),
        BlueprintTokenGroup(
          id = "pocket",
          label = "Percussion",
          options = listOf(
            "syncopated snare on 3 and 4-and",
            "tight gun-cock hat stutters",
            "punchy ghost counter-snare"
          )
        )
      ),
      variety = 0,
      weirdness = 26,
      styleInfluence = 74,
      audioInfluence = 80
    ),

    // --- PACK 2: 808 BEEF-UP ---
    SunoEngineeringBlueprint(
      id = "bp_808_softclip_knock",
      title = "Soft-Clipped 808 & Kick Separation",
      subtitle = "Eliminates low-end mud by ducking saturated 808 sub sharply underneath a dry transient kick.",
      pack = BlueprintPack.BEEF_UP_808,
      recommendedJobType = JobType.ORIGINAL,
      lane = "Trap",
      defaultBpm = 140,
      defaultKey = "F# minor",
      baseStyleTokens = listOf(
        "modern trap instrumental",
        "surgical sub separation",
        "loud clean master headroom"
      ),
      excludeTokens = listOf(
        "boomy sub mud",
        "phase cancellation",
        "muddy reverb on bass",
        "vocals"
      ),
      structureMapLines = listOf(
        "[Instrumental]",
        "[Intro] (sparse ominous bell & sub swell)",
        "[Pre-Drop] (tight snare roll into beat pause)",
        "[Drop] (soft-clipped 808 ducking under crisp kick)",
        "[Verse] (halftime bounce, spacious midrange)",
        "[Chorus] (full 808 knock + crisp hi-hat rolls)",
        "[Outro] (isolated bell & sub decay)",
        "[End]"
      ),
      tokenGroups = listOf(
        BlueprintTokenGroup(
          id = "sub",
          label = "808 Tone",
          options = listOf(
            "soft-clipped saturated 808 sub",
            "long-sustain Spinz-style clean 808",
            "distorted overdrive harmonic 808"
          )
        ),
        BlueprintTokenGroup(
          id = "kick",
          label = "Kick Transient",
          options = listOf(
            "short dry punchy kick transient",
            "sharp mid-knock trap kick",
            "sidechained thump kick"
          )
        ),
        BlueprintTokenGroup(
          id = "top",
          label = "Hats & Percussion",
          options = listOf(
            "crisp rolling 1/32 trap hats",
            "minimal open-hat & clap pocket",
            "metallic rimshot counter-rhythm"
          )
        )
      ),
      variety = 16,
      weirdness = 26,
      styleInfluence = 78,
      audioInfluence = 0
    ),
    SunoEngineeringBlueprint(
      id = "bp_808_detroit_bounce",
      title = "Up-Tempo Detroit / Midwest 808 Punch",
      subtitle = "Rapid-fire clipped 808 stabs, snappy claps, and eerie piano stabs at high tempo.",
      pack = BlueprintPack.BEEF_UP_808,
      recommendedJobType = JobType.ORIGINAL,
      lane = "Detroit",
      defaultBpm = 152,
      defaultKey = "A minor",
      baseStyleTokens = listOf(
        "up-tempo Midwest street bounce instrumental",
        "tight staccato bass stabs",
        "dry mix clarity"
      ),
      excludeTokens = listOf(
        "washed reverb tails",
        "slow ballad swing",
        "pop vocals",
        "acoustic strum"
      ),
      structureMapLines = listOf(
        "[Instrumental]",
        "[Intro] (low piano chord & tubular bell)",
        "[Drop] (staccato 808 punches + fast slap claps)",
        "[Verse 1] (bounce pocket stays urgent and dry)",
        "[Breakdown] (piano riff solo)",
        "[Final Drop] (double-kick stutters & sub hit)",
        "[Outro] (abrupt cold cut)",
        "[End]"
      ),
      tokenGroups = listOf(
        BlueprintTokenGroup(
          id = "sub",
          label = "808 Character",
          options = listOf(
            "short punching clipped 808 stabs",
            "booming Zay-style thump 808",
            "double-hit staccato sub bass"
          )
        ),
        BlueprintTokenGroup(
          id = "melody",
          label = "Lead Motif",
          options = listOf(
            "minor key staccato dark piano",
            "tubular bell & eerie synth bass",
            "orchestral brass stab accents"
          )
        )
      ),
      variety = 20,
      weirdness = 30,
      styleInfluence = 80,
      audioInfluence = 0
    ),
    SunoEngineeringBlueprint(
      id = "bp_808_memphis_cowbell",
      title = "Memphis Phonk Tape-Saturated Low End",
      subtitle = "Lo-fi cassette saturation with blown-out sub weight and metallic cowbell drive.",
      pack = BlueprintPack.BEEF_UP_808,
      recommendedJobType = JobType.ORIGINAL,
      lane = "Memphis phonk / dark trap",
      defaultBpm = 132,
      defaultKey = "G minor",
      baseStyleTokens = listOf(
        "dark Memphis phonk instrumental",
        "cassette tape warmth",
        "menacing underground groove"
      ),
      excludeTokens = listOf(
        "clean pop polish",
        "cheerful major chords",
        "bright EDM supersaws",
        "singing"
      ),
      structureMapLines = listOf(
        "[Instrumental]",
        "[Intro] (tape hiss & ominous horror synth)",
        "[Drop] (heavy distorted 808 + 808 cowbell riff)",
        "[Verse] (rolling crisp snare & tape wobble)",
        "[Breakdown] (filtered cowbell echo)",
        "[Drop 2] (maximum sub weight + crispy hats)",
        "[Outro] (tape slowdown stop)",
        "[End]"
      ),
      tokenGroups = listOf(
        BlueprintTokenGroup(
          id = "sub",
          label = "Sub Texture",
          options = listOf(
            "tape-crushed distorted 808 sub",
            "gritty analog fuzz bassline",
            "deep booming sub rumble"
          )
        ),
        BlueprintTokenGroup(
          id = "hook",
          label = "Phonk Hook",
          options = listOf(
            "pitched 808 cowbell melody",
            "eerie detuned horror bell",
            "chopped dark brass swells"
          )
        )
      ),
      variety = 22,
      weirdness = 34,
      styleInfluence = 82,
      audioInfluence = 0
    ),

    // --- PACK 3: GOSPEL & SOUL ---
    SunoEngineeringBlueprint(
      id = "bp_gospel_sanctuary_trap",
      title = "Sanctuary Organ & Choir Trap",
      subtitle = "Uplifting B3 Leslie organ swells, lush gospel choir voicings, and chest-thumping modern 808s.",
      pack = BlueprintPack.GOSPEL_SOUL,
      recommendedJobType = JobType.ORIGINAL,
      lane = "Gospel trap",
      defaultBpm = 128,
      defaultKey = "Eb major",
      baseStyleTokens = listOf(
        "triumphant gospel trap instrumental",
        "spacious stadium warmth",
        "soulful modern hip-hop punch"
      ),
      excludeTokens = listOf(
        "dissonant horror synths",
        "muddy distortion",
        "harsh screeches",
        "rapping vocals"
      ),
      structureMapLines = listOf(
        "[Instrumental]",
        "[Intro] (warm B3 Leslie organ swell & gentle Rhodes)",
        "[Build-Up] (rolling church snare lift & choir hum)",
        "[Chorus 1] (thunderous tuned 808 + triumphant organ chords)",
        "[Verse] (stripped-back piano & finger snaps with sub)",
        "[Bridge] (full sanctuary choir chord resolution)",
        "[Chorus 2] (peak 808 bounce + cymbal crash energy)",
        "[Outro] (organ fade into warm room reverb)",
        "[End]"
      ),
      tokenGroups = listOf(
        BlueprintTokenGroup(
          id = "keys",
          label = "Sanctuary Keys",
          options = listOf(
            "Hammond B3 organ with Leslie rotary",
            "warm Gospel grand piano & Rhodes",
            "rich brass section & cathedral keys"
          )
        ),
        BlueprintTokenGroup(
          id = "choir",
          label = "Harmonic Pad",
          options = listOf(
            "lush wordless gospel choir harmonies",
            "soulful humming vocal stack pads",
            "warm analog string swells"
          )
        ),
        BlueprintTokenGroup(
          id = "drums",
          label = "Drum Weight",
          options = listOf(
            "chest-thumping 808 & snapping trap snare",
            "punchy half-time gospel stomp",
            "crisp snare roll fills & heavy sub"
          )
        )
      ),
      variety = 18,
      weirdness = 24,
      styleInfluence = 76,
      audioInfluence = 0
    ),
    SunoEngineeringBlueprint(
      id = "bp_gospel_chipmunk_soul",
      title = "Pitched Vintage Soul & Praise Chop",
      subtitle = "Warm pitched vocal soul stabs layered over crisp 808s and shuffling snare pocket.",
      pack = BlueprintPack.GOSPEL_SOUL,
      recommendedJobType = JobType.PRESERVE,
      lane = "Soul chop trap",
      defaultBpm = 86,
      defaultKey = "Ab major",
      baseStyleTokens = listOf(
        "pitched vintage soul chop beat",
        "warm 70s horn & bass warmth",
        "sample vocal chop stays lead"
      ),
      excludeTokens = listOf(
        "cold EDM leads",
        "overcompressed hiss",
        "busy counter-melodies"
      ),
      structureMapLines = listOf(
        "[Instrumental]",
        "[Intro] (pitched soul chop plays solo, warm vinyl patina)",
        "[Verse 1] (warm round 808 & snapping rim snare enter)",
        "[Chorus] (full church clap stack & soulful sub)",
        "[Breakdown] (solo vocal chop phrase, drums drop)",
        "[Outro] (clean sample resolution)",
        "[End]"
      ),
      tokenGroups = listOf(
        BlueprintTokenGroup(
          id = "chop",
          label = "Chop Feel",
          options = listOf(
            "pitched-up warm vocal chops",
            "70s analog horn stab chops",
            "sweeping lush string chops"
          )
        ),
        BlueprintTokenGroup(
          id = "pocket",
          label = "Percussion",
          options = listOf(
            "crisp layered church claps",
            "swinging crisp trap hat lifts",
            "warm round sub with subtle glide"
          )
        )
      ),
      variety = 0,
      weirdness = 22,
      styleInfluence = 70,
      audioInfluence = 82
    ),
    SunoEngineeringBlueprint(
      id = "bp_soul_lofi_rhodes",
      title = "Late-Night Jazzy Rhodes & Sub Pocket",
      subtitle = "Lush extended ninth chords, brushed snare shuffle, and warm upright/sub blend.",
      pack = BlueprintPack.GOSPEL_SOUL,
      recommendedJobType = JobType.ORIGINAL,
      lane = "Jazz rap / lo-fi",
      defaultBpm = 84,
      defaultKey = "Bb minor",
      baseStyleTokens = listOf(
        "lush jazz-hop lo-fi instrumental",
        "warm Rhodes seventh chords",
        "intimate analog headroom"
      ),
      excludeTokens = listOf(
        "harsh clipping",
        "loud festival risers",
        "fast double-time hats",
        "vocals"
      ),
      structureMapLines = listOf(
        "[Instrumental]",
        "[Intro] (rain texture & warm electric piano chords)",
        "[Verse 1] (brushed snare shuffle & soft kick pocket)",
        "[Chorus] (deep round bass note movement)",
        "[Bridge] (solo electric piano Rhodes turnaround)",
        "[Outro] (vinyl crackle fade)",
        "[End]"
      ),
      tokenGroups = listOf(
        BlueprintTokenGroup(
          id = "harmony",
          label = "Chord Color",
          options = listOf(
            "warm suitcase Rhodes extended chords",
            "muted jazz trumpet & upright keys",
            "nylon guitar & tape Wurlitzer"
          )
        ),
        BlueprintTokenGroup(
          id = "texture",
          label = "Tape Texture",
          options = listOf(
            "subtle vinyl crackle & tape wow",
            "clean studio room microphone warmth",
            "dusty cassette saturation"
          )
        )
      ),
      variety = 18,
      weirdness = 24,
      styleInfluence = 74,
      audioInfluence = 0
    ),

    // --- PACK 4: STRUCTURES (SECTION MAPS) ---
    SunoEngineeringBlueprint(
      id = "bp_struct_stoptime_drop",
      title = "16-Bar Stop-Time Silence Drop Map",
      subtitle = "Precision tension-release Lyrics Map featuring 1-beat stop-time cutout before Chorus 1 & 2 drops.",
      pack = BlueprintPack.STRUCTURES,
      recommendedJobType = JobType.PRESERVE,
      lane = "Trap",
      defaultBpm = 138,
      defaultKey = "C minor",
      baseStyleTokens = listOf(
        "dynamic arrangement transitions",
        "tight stop-time drum cutouts",
        "punchy impact drops"
      ),
      excludeTokens = listOf(
        "flat monotonous loop",
        "abrupt clipping glitches",
        "long ambient drift"
      ),
      structureMapLines = listOf(
        "[Instrumental]",
        "[Intro] (4 bars: sample or motif exposed alone)",
        "[Verse 1] (8 bars: stripped kick, hats, tight snare)",
        "[Pre-Drop] (3 bars rising tension, final bar: drums cut for one beat — stop-time silence)",
        "[Chorus 1] (8 bars: full heavy 808 + crisp drums explode on downbeat)",
        "[Verse 2] (8 bars: halftime bounce space for flow)",
        "[Breakdown] (4 bars: bass & drums exit, core melody solo)",
        "[Build-Up] (4 bars: crisp snare roll + reverse swell)",
        "[Chorus 2] (8 bars: final heaviest drop + open hat energy)",
        "[Outro] (4 bars: percussion fades out cleanly)",
        "[End]"
      ),
      tokenGroups = listOf(
        BlueprintTokenGroup(
          id = "transition",
          label = "Pre-Drop Cue",
          options = listOf(
            "one-beat stop-time silence before drop",
            "snare roll & crash riser build",
            "808 reverse suction sweep into downbeat"
          )
        ),
        BlueprintTokenGroup(
          id = "outro",
          label = "Ending Tag",
          options = listOf(
            "clean percussive fade into [End]",
            "abrupt tape-stop cutoff at [End]",
            "solo melody resolve before [End]"
          )
        )
      ),
      variety = 0,
      weirdness = 24,
      styleInfluence = 70,
      audioInfluence = 80
    ),
    SunoEngineeringBlueprint(
      id = "bp_struct_beat_switch",
      title = "Dual-Section Halftime Beat-Switch Map",
      subtitle = "Structured arrangement transitioning smoothly into a heavy half-time breakdown pocket in Section B.",
      pack = BlueprintPack.STRUCTURES,
      recommendedJobType = JobType.ORIGINAL,
      lane = "Dark trap",
      defaultBpm = 144,
      defaultKey = "F minor",
      baseStyleTokens = listOf(
        "cinematic two-act hip-hop arrangement",
        "seamless halftime tempo shift feel",
        "wide stereo depth"
      ),
      excludeTokens = listOf(
        "abrupt key clash",
        "random screechy noises",
        "rushed fadeout"
      ),
      structureMapLines = listOf(
        "[Instrumental]",
        "[Intro] (moody atmospheric pad & distant bell)",
        "[Act I - Verse] (driving hi-hats & tight trap 808 groove)",
        "[Transition] (low-pass filter sweep + beat pause)",
        "[Act II - Beat Switch] (heavy halftime feel, deeper sub sustain, sparse menacing piano)",
        "[Final Drop] (combined counter-hats & massive sub weight)",
        "[Outro] (reverb pad tail to clean finish)",
        "[End]"
      ),
      tokenGroups = listOf(
        BlueprintTokenGroup(
          id = "switch",
          label = "Switch Style",
          options = listOf(
            "low-pass filter halftime switch",
            "tape-stop dark bass switch",
            "ambient choir swell transition"
          )
        ),
        BlueprintTokenGroup(
          id = "density",
          label = "Verse Pocket",
          options = listOf(
            "wide open midrange for vocals",
            "layered counter-melody hooks",
            "minimal hard percussion focus"
          )
        )
      ),
      variety = 22,
      weirdness = 30,
      styleInfluence = 78,
      audioInfluence = 0
    ),
    SunoEngineeringBlueprint(
      id = "bp_struct_freestyle_cypher",
      title = "Clean 32-Bar Vocalist Cypher Arrangement",
      subtitle = "Minimal clutter structure keeping the midrange wide open across two extended 16-bar verse pockets.",
      pack = BlueprintPack.STRUCTURES,
      recommendedJobType = JobType.ORIGINAL,
      lane = "Boom bap",
      defaultBpm = 94,
      defaultKey = "D minor",
      baseStyleTokens = listOf(
        "vocalist-ready open midrange beat",
        "steady hypnotic pocket",
        "clean punchy open knock"
      ),
      excludeTokens = listOf(
        "busy lead solos over verses",
        "excessive FX risers",
        "lead vocals",
        "crowd noise"
      ),
      structureMapLines = listOf(
        "[Instrumental]",
        "[Intro] (4 bars: clean open groove preview)",
        "[Verse 1 - 16 Bars] (steady kick/snare/bass pocket, open midrange)",
        "[Turnaround] (2-bar drum fill & crash)",
        "[Verse 2 - 16 Bars] (subtle percussive variation, consistent knock)",
        "[Hook Instrumental] (4 bars: fuller texture + octave bass lift)",
        "[Outro] (4 bars: steady drum groove fade)",
        "[End]"
      ),
      tokenGroups = listOf(
        BlueprintTokenGroup(
          id = "pocket",
          label = "Cypher Groove",
          options = listOf(
            "hard head-nod boom bap drums",
            "clean minimal trap pocket",
            "West Coast bouncy synth bass"
          )
        ),
        BlueprintTokenGroup(
          id = "space",
          label = "Midrange Space",
          options = listOf(
            "open frequency carve for vocals",
            "dry punchy snare focus",
            "warm subtle pad behind drums"
          )
        )
      ),
      variety = 14,
      weirdness = 20,
      styleInfluence = 74,
      audioInfluence = 0
    )
  )

  fun filterBlueprints(
    pack: BlueprintPack,
    query: String,
    modeFilter: String = "All"
  ): List<SunoEngineeringBlueprint> {
    val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
    return ALL_BLUEPRINTS.filter { bp ->
      val matchesPack = pack == BlueprintPack.ALL || bp.pack == pack
      val matchesMode = when (modeFilter) {
        "Preserve" -> bp.recommendedJobType == JobType.PRESERVE
        "Original" -> bp.recommendedJobType == JobType.ORIGINAL
        else -> true
      }
      val matchesQuery = if (tokens.isEmpty()) {
        true
      } else {
        val haystack = "${bp.title} ${bp.subtitle} ${bp.pack.label} ${bp.lane} ${bp.baseStyleTokens.joinToString(" ")}".lowercase()
        tokens.all { haystack.contains(it) }
      }
      matchesPack && matchesMode && matchesQuery
    }
  }

  fun defaultDraftFor(
    blueprint: SunoEngineeringBlueprint,
    measuredBpm: Int? = null,
    measuredKey: String? = null,
    destination: BlueprintDestination = BlueprintDestination.BUILD
  ): BlueprintCustomizationDraft {
    val initialSelections = blueprint.tokenGroups.associate { group ->
      group.id to (group.options.firstOrNull() ?: "")
    }.filterValues { it.isNotBlank() }

    return BlueprintCustomizationDraft(
      blueprintId = blueprint.id,
      jobType = blueprint.recommendedJobType,
      bpm = (measuredBpm ?: blueprint.defaultBpm).coerceIn(55, 200),
      keySignature = measuredKey?.takeIf { it.isNotBlank() } ?: blueprint.defaultKey,
      selectedTokensByGroup = initialSelections,
      insertMode = BlueprintInsertMode.REPLACE,
      destination = destination
    )
  }

  fun assemble(
    blueprint: SunoEngineeringBlueprint,
    draft: BlueprintCustomizationDraft
  ): AssembledBlueprintPrompt {
    val isPreserve = draft.jobType == JobType.PRESERVE
    val chosenTokens = blueprint.tokenGroups.mapNotNull { group ->
      draft.selectedTokensByGroup[group.id]?.trim()?.takeIf { it.isNotEmpty() }
    }
    val rawDescriptorParts = (blueprint.baseStyleTokens + chosenTokens + listOf("${draft.bpm.coerceIn(55, 200)} BPM", draft.keySignature.trim()))
      .filter { it.isNotBlank() }
      .distinctBy { it.lowercase() }

    val descriptorBody = SunoComplianceAuditor.stripArtistNames(rawDescriptorParts.joinToString(", "))
    val stylePrompt = if (isPreserve) {
      val prefix = "$LOCK_LINE. "
      val budget = (STYLE_LIMIT - prefix.length).coerceAtLeast(0)
      val body = descriptorBody.take(budget).trimEnd(',', ' ')
      if (body.isBlank()) LOCK_LINE else "$prefix$body"
    } else {
      descriptorBody.take(STYLE_LIMIT).trimEnd(',', ' ')
    }

    val lyricsLines = blueprint.structureMapLines.toMutableList()
    if (lyricsLines.none { it.trim().equals("[End]", ignoreCase = true) }) {
      lyricsLines.add("[End]")
    }
    val lyricsMap = lyricsLines.joinToString("\n").take(LYRICS_LIMIT)
    val excludeText = blueprint.excludeTokens.joinToString(", ").take(EXCLUDE_LIMIT)

    val resolvedVariety = if (isPreserve) 0 else blueprint.variety.coerceIn(0, 100)
    val resolvedWeirdness = blueprint.weirdness.coerceIn(0, 100)
    val resolvedStyleInf = blueprint.styleInfluence.coerceIn(0, 100)
    val resolvedAudioInf = if (isPreserve) blueprint.audioInfluence.coerceIn(75, 85) else 0

    val auditReport = SunoComplianceAuditor.audit(
      jobType = draft.jobType,
      stylePrompt = stylePrompt,
      lyricsMap = lyricsMap,
      excludeText = excludeText,
      variety = resolvedVariety,
      audioInfluence = resolvedAudioInf
    )

    return AssembledBlueprintPrompt(
      stylePrompt = stylePrompt,
      lyricsMap = lyricsMap,
      excludeText = excludeText,
      variety = resolvedVariety,
      weirdness = resolvedWeirdness,
      styleInfluence = resolvedStyleInf,
      audioInfluence = resolvedAudioInf,
      auditReport = auditReport
    )
  }

  fun applyToWorkspace(
    blueprint: SunoEngineeringBlueprint,
    draft: BlueprintCustomizationDraft,
    currentStyle: String,
    currentLyrics: String,
    currentExclude: String,
    currentVariety: Int,
    currentWeirdness: Int,
    currentStyleInfluence: Int,
    currentAudioInfluence: Int
  ): BlueprintWorkspaceMergeResult {
    val assembled = assemble(blueprint, draft)
    val isPreserve = draft.jobType == JobType.PRESERVE

    val mergedStyle: String
    val mergedLyrics: String
    val mergedExclude: String
    val mergedVariety: Int
    val mergedWeirdness: Int
    val mergedStyleInf: Int
    val mergedAudioInf: Int

    when (draft.insertMode) {
      BlueprintInsertMode.REPLACE -> {
        mergedStyle = assembled.stylePrompt
        mergedLyrics = assembled.lyricsMap
        mergedExclude = assembled.excludeText
        mergedVariety = assembled.variety
        mergedWeirdness = assembled.weirdness
        mergedStyleInf = assembled.styleInfluence
        mergedAudioInf = assembled.audioInfluence
      }

      BlueprintInsertMode.APPEND_TAGS -> {
        val currentClean = SunoComplianceAuditor.stripArtistNames(
          currentStyle.replace("$LOCK_LINE. ", "").replace(LOCK_LINE, "").trim(',', ' ')
        )
        val assembledBody = SunoComplianceAuditor.stripArtistNames(
          assembled.stylePrompt.replace("$LOCK_LINE. ", "").replace(LOCK_LINE, "").trim(',', ' ')
        )
        val currentTags = currentClean.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val newTags = assembledBody.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val deduped = (currentTags + newTags).distinctBy { it.lowercase() }
        val combinedBody = deduped.joinToString(", ")

        mergedStyle = if (isPreserve) {
          val prefix = "$LOCK_LINE. "
          val budget = (STYLE_LIMIT - prefix.length).coerceAtLeast(0)
          val fitted = trimAtWordBoundary(combinedBody, budget)
          if (fitted.isBlank()) LOCK_LINE else "$prefix$fitted"
        } else {
          trimAtWordBoundary(combinedBody, STYLE_LIMIT)
        }

        mergedLyrics = currentLyrics.ifBlank { assembled.lyricsMap }.let { raw ->
          val trimmed = raw.trimEnd()
          if (trimmed.endsWith("[End]")) trimmed.take(LYRICS_LIMIT)
          else (trimAtWordBoundary(trimmed, (LYRICS_LIMIT - 6).coerceAtLeast(0)) + "\n[End]")
        }

        val curExcl = currentExclude.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val newExcl = assembled.excludeText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        mergedExclude = trimAtWordBoundary((curExcl + newExcl).distinctBy { it.lowercase() }.joinToString(", "), EXCLUDE_LIMIT)

        mergedVariety = if (isPreserve) 0 else currentVariety
        mergedWeirdness = currentWeirdness
        mergedStyleInf = currentStyleInfluence
        mergedAudioInf = if (isPreserve) currentAudioInfluence.coerceIn(75, 85) else currentAudioInfluence
      }

      BlueprintInsertMode.STRUCTURE_ONLY -> {
        mergedStyle = if (isPreserve && !currentStyle.contains(LOCK_LINE)) {
          val prefix = "$LOCK_LINE. "
          val body = SunoComplianceAuditor.stripArtistNames(currentStyle).trim(',', ' ')
          val fitted = trimAtWordBoundary(body, (STYLE_LIMIT - prefix.length).coerceAtLeast(0))
          if (fitted.isBlank()) LOCK_LINE else "$prefix$fitted"
        } else {
          SunoComplianceAuditor.stripArtistNames(currentStyle).take(STYLE_LIMIT)
        }
        mergedLyrics = assembled.lyricsMap
        mergedExclude = currentExclude.take(EXCLUDE_LIMIT)
        mergedVariety = if (isPreserve) 0 else currentVariety
        mergedWeirdness = currentWeirdness
        mergedStyleInf = currentStyleInfluence
        mergedAudioInf = if (isPreserve) currentAudioInfluence.coerceIn(75, 85) else currentAudioInfluence
      }
    }

    val styleHeaderForSimple = trimAtWordBoundary(mergedStyle, STYLE_LIMIT)
    val simpleCombined = "$styleHeaderForSimple\n\n$mergedLyrics".take(SIMPLE_WORKING_LIMIT)

    return BlueprintWorkspaceMergeResult(
      jobType = draft.jobType,
      activeLane = blueprint.lane,
      stylePrompt = mergedStyle.take(STYLE_LIMIT),
      lyricsMap = mergedLyrics.take(LYRICS_LIMIT),
      excludeText = mergedExclude.take(EXCLUDE_LIMIT),
      simplePrompt = simpleCombined,
      variety = mergedVariety,
      weirdness = mergedWeirdness,
      styleInfluence = mergedStyleInf,
      audioInfluence = mergedAudioInf
    )
  }

  private fun trimAtWordBoundary(text: String, maxChars: Int): String {
    if (maxChars <= 0) return ""
    if (text.length <= maxChars) return text
    val cut = text.substring(0, maxChars)
    val lastComma = cut.lastIndexOf(',')
    val lastSpace = cut.lastIndexOf(' ')
    return when {
      lastComma > (maxChars * 0.65).toInt() -> cut.substring(0, lastComma).trimEnd(',', ' ')
      lastSpace > (maxChars * 0.65).toInt() -> cut.substring(0, lastSpace).trimEnd(',', ' ')
      else -> cut.trimEnd(',', ' ')
    }
  }
}
