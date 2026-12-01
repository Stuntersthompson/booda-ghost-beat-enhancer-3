package com.example.data.model

enum class SequencerLaneType(
  val label: String,
  val shortLabel: String,
  val badgeCode: String,
  val subtitle: String
) {
  ARRANGEMENT(
    label = "Arrangement",
    shortLabel = "Struct",
    badgeCode = "STRUCT",
    subtitle = "16-section song skeleton, section order & drop layout"
  ),
  DRUMS(
    label = "Drums & Groove",
    shortLabel = "Drums",
    badgeCode = "DRUMS",
    subtitle = "Kick, snare & hat pocket + rhythmic drum fills"
  ),
  BASS_808(
    label = "Bass & 808",
    shortLabel = "808/Bass",
    badgeCode = "808",
    subtitle = "Sub-bass weight, glides, drop-cuts & halftime low-end"
  ),
  MELODY_FX(
    label = "Melody & FX",
    shortLabel = "Mel/FX",
    badgeCode = "MEL/FX",
    subtitle = "Harmonic color, builds, risers, sweeps & transitions"
  )
}

data class SequencerGenrePreset(
  val id: String,
  val name: String,
  val genreCategory: String,
  val subgenreTag: String,
  val bpm: Int,
  val laneHint: String,
  val structureBlueprintName: String,
  val arrangementOrder: List<String>,
  val mutedSectionIds: Set<String> = emptySet(),
  val sectionFillOverrides: Map<String, Set<DrumFillOption>> = emptyMap(),
  val sectionTransitionOverrides: Map<String, Set<TransitionOption>> = emptyMap(),
  val drumsPreserveCue: String,
  val drumsOriginalCue: String,
  val bassPreserveCue: String,
  val bassOriginalCue: String,
  val melodyFxPreserveCue: String,
  val melodyFxOriginalCue: String,
  val styleTagSnippet: String,
  val excludeHints: String,
  val isCustom: Boolean = false,
  val dbId: Long = 0L
)

data class SequencerPresetApplyResult(
  val sections: List<TrackSequencerSection>,
  val laneAssignments: Map<SequencerLaneType, SequencerGenrePreset>,
  val summary: String
)

data class SequencerPresetUndoSnapshot(
  val presetName: String,
  val targetDescription: String,
  val previousSections: List<TrackSequencerSection>,
  val previousLaneAssignments: Map<SequencerLaneType, SequencerGenrePreset>,
  val previousStylePrompt: String,
  val previousLyricsMap: String
)

object SequencerPresetCatalog {

  val CATEGORIES: List<String> = listOf(
    "All",
    "Custom",
    "Hip-Hop & Trap",
    "Electronic & Dance",
    "R&B, Soul & Jazz",
    "Global & Bounce",
    "Rock & Cinematic"
  )

  val PRESETS: List<SequencerGenrePreset> = listOf(
    SequencerGenrePreset(
      id = "seq_preset_trap",
      name = "Dark Trap 808",
      genreCategory = "Hip-Hop & Trap",
      subgenreTag = "Trap",
      bpm = 140,
      laneHint = "Trap",
      structureBlueprintName = "Double-Drop Tension Map",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_02_intro_riser", "sec_05_build_up_1", "sec_06_drop_1",
        "sec_07_chorus_1", "sec_03_verse_1", "sec_04_pre_chorus_1", "sec_08_post_chorus_1",
        "sec_09_verse_2", "sec_10_pre_chorus_2", "sec_11_build_up_2", "sec_12_chorus_2",
        "sec_13_beat_break", "sec_14_bridge", "sec_15_final_chorus", "sec_16_outro"
      ),
      mutedSectionIds = setOf("sec_08_post_chorus_1"),
      sectionFillOverrides = mapOf(
        "sec_05_build_up_1" to setOf(DrumFillOption.SNARE_ROLL, DrumFillOption.HAT_STUTTER),
        "sec_06_drop_1" to setOf(DrumFillOption.SLIDE_808),
        "sec_15_final_chorus" to setOf(DrumFillOption.SLIDE_808, DrumFillOption.HAT_STUTTER)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_05_build_up_1" to setOf(TransitionOption.DROP_CUT),
        "sec_13_beat_break" to setOf(TransitionOption.FILTER_SWEEP),
        "sec_16_outro" to setOf(TransitionOption.TAPE_STOP)
      ),
      drumsPreserveCue = "canvas rolling 1/32 hi-hats, dry punchy kick and crisp snare on 3 underneath sample",
      drumsOriginalCue = "rolling 1/32 trap hi-hats, crisp snare on 3 and hard dry punchy kick",
      bassPreserveCue = "soft-clipped saturated 808 sub locking under original lead",
      bassOriginalCue = "soft-clipped saturated 808 sub bass with deep octave punches",
      melodyFxPreserveCue = "dark riser swells & subtle tape cutouts without altering sample harmony",
      melodyFxOriginalCue = "ominous dark bell motif, wide atmospheric pads and tension risers",
      styleTagSnippet = "modern dark trap pocket, 140 BPM, rolling 1/32 hats, soft-clipped 808 sub",
      excludeHints = "boomy low-mid mud, phase clash, cheerful pop vocals"
    ),
    SequencerGenrePreset(
      id = "seq_preset_boom_bap",
      name = "90s Vinyl Boom Bap",
      genreCategory = "Hip-Hop & Trap",
      subgenreTag = "Boom Bap",
      bpm = 90,
      laneHint = "Boom bap",
      structureBlueprintName = "Classic 2-Verse Scratch Break",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_03_verse_1", "sec_04_pre_chorus_1", "sec_07_chorus_1",
        "sec_08_post_chorus_1", "sec_09_verse_2", "sec_10_pre_chorus_2", "sec_12_chorus_2",
        "sec_13_beat_break", "sec_14_bridge", "sec_15_final_chorus", "sec_16_outro",
        "sec_02_intro_riser", "sec_05_build_up_1", "sec_06_drop_1", "sec_11_build_up_2"
      ),
      mutedSectionIds = setOf("sec_02_intro_riser", "sec_05_build_up_1", "sec_06_drop_1", "sec_11_build_up_2"),
      sectionFillOverrides = mapOf(
        "sec_04_pre_chorus_1" to setOf(DrumFillOption.TOM_FILL),
        "sec_10_pre_chorus_2" to setOf(DrumFillOption.SNARE_ROLL)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_13_beat_break" to setOf(TransitionOption.DROP_CUT),
        "sec_16_outro" to setOf(TransitionOption.TAPE_STOP)
      ),
      drumsPreserveCue = "60% MPC swung SP-1200 kick and woody dry snare crack on 2 and 4 underneath sample",
      drumsOriginalCue = "60% MPC swung SP-1200 kick, dry woody snare crack on 2 and 4, dusty vinyl groove",
      bassPreserveCue = "warm upright sub-bass pulse tucked cleanly under sample chords",
      bassOriginalCue = "warm upright double bass & dusty analog sub groove",
      melodyFxPreserveCue = "subtle vinyl stop cutouts preserving sample chop untouched",
      melodyFxOriginalCue = "dusty vinyl crackle, chopped jazz Rhodes and brass stabs",
      styleTagSnippet = "classic 90s MPC swung boom bap, 90 BPM, crunchy SP-1200 kick, dry woody snare",
      excludeHints = "modern trap hi-hat rolls, EDM supersaws, sterile digital polish"
    ),
    SequencerGenrePreset(
      id = "seq_preset_uk_drill",
      name = "UK Sliding Drill",
      genreCategory = "Hip-Hop & Trap",
      subgenreTag = "UK Drill",
      bpm = 142,
      laneHint = "UK drill",
      structureBlueprintName = "Cold Glide Drop Architecture",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_02_intro_riser", "sec_05_build_up_1", "sec_06_drop_1",
        "sec_03_verse_1", "sec_07_chorus_1", "sec_09_verse_2", "sec_11_build_up_2",
        "sec_12_chorus_2", "sec_13_beat_break", "sec_14_bridge", "sec_15_final_chorus",
        "sec_16_outro", "sec_04_pre_chorus_1", "sec_08_post_chorus_1", "sec_10_pre_chorus_2"
      ),
      mutedSectionIds = setOf("sec_04_pre_chorus_1", "sec_08_post_chorus_1"),
      sectionFillOverrides = mapOf(
        "sec_06_drop_1" to setOf(DrumFillOption.SLIDE_808, DrumFillOption.HAT_STUTTER),
        "sec_07_chorus_1" to setOf(DrumFillOption.SLIDE_808),
        "sec_12_chorus_2" to setOf(DrumFillOption.SLIDE_808)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_05_build_up_1" to setOf(TransitionOption.DROP_CUT),
        "sec_11_build_up_2" to setOf(TransitionOption.REVERSE_CYMBAL, TransitionOption.DROP_CUT)
      ),
      drumsPreserveCue = "syncopated UK drill offbeat snare on 3 and 4-and with tight triplet hats under sample",
      drumsOriginalCue = "syncopated UK drill snare on 3 and 4-and, crisp triplet hi-hat stutters",
      bassPreserveCue = "pitch-sliding 808 glides weaving cleanly beneath sample lead",
      bassOriginalCue = "heavy pitch-sliding 808 bass glides with sharp portamento bends",
      melodyFxPreserveCue = "1-beat drill drop cutouts leaving sample hauntingly exposed",
      melodyFxOriginalCue = "dark minor choir pad, cold piano hits and reverse cymbal swells",
      styleTagSnippet = "dark UK drill groove, 142 BPM, syncopated offbeat snare, pitch-sliding 808 glides",
      excludeHints = "four-on-the-floor kick, bright tropical marimba, happy major chords"
    ),
    SequencerGenrePreset(
      id = "seq_preset_lofi_jazz",
      name = "Lo-Fi Jazz Rhodes",
      genreCategory = "R&B, Soul & Jazz",
      subgenreTag = "Lo-Fi",
      bpm = 84,
      laneHint = "Jazz rap / lo-fi",
      structureBlueprintName = "Warm Tape Chill Flow",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_03_verse_1", "sec_07_chorus_1", "sec_08_post_chorus_1",
        "sec_09_verse_2", "sec_13_beat_break", "sec_14_bridge", "sec_12_chorus_2",
        "sec_15_final_chorus", "sec_16_outro",
        "sec_02_intro_riser", "sec_04_pre_chorus_1", "sec_05_build_up_1", "sec_06_drop_1", "sec_10_pre_chorus_2", "sec_11_build_up_2"
      ),
      mutedSectionIds = setOf("sec_05_build_up_1", "sec_06_drop_1", "sec_11_build_up_2"),
      sectionFillOverrides = mapOf(
        "sec_08_post_chorus_1" to setOf(DrumFillOption.HAT_STUTTER),
        "sec_14_bridge" to setOf(DrumFillOption.TOM_FILL)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_13_beat_break" to setOf(TransitionOption.FILTER_SWEEP),
        "sec_16_outro" to setOf(TransitionOption.TAPE_STOP)
      ),
      drumsPreserveCue = "soft round kick and brushed lo-fi snare shuffle with gentle swing under sample",
      drumsOriginalCue = "soft round dusty kick, brushed snare shuffle and laid-back swung hats",
      bassPreserveCue = "warm muted upright bass pulse underneath untouched chords",
      bassOriginalCue = "deep warm upright acoustic bass walking cleanly underneath chords",
      melodyFxPreserveCue = "warm low-pass filter sweep & subtle tape flutter preserving sample",
      melodyFxOriginalCue = "warm suitcase Rhodes 9th chords, vinyl dust and mellow tape flutter",
      styleTagSnippet = "late-night lo-fi jazz-hop, 84 BPM, brushed snare shuffle, warm Rhodes chords",
      excludeHints = "harsh clipping, loud festival risers, fast double-time hats"
    ),
    SequencerGenrePreset(
      id = "seq_preset_tech_house",
      name = "Tech House 4-on-Floor",
      genreCategory = "Electronic & Dance",
      subgenreTag = "Tech House",
      bpm = 126,
      laneHint = "Jersey club rap",
      structureBlueprintName = "Club Intro -> 2x Filter Drop",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_02_intro_riser", "sec_04_pre_chorus_1", "sec_05_build_up_1",
        "sec_06_drop_1", "sec_08_post_chorus_1", "sec_13_beat_break", "sec_10_pre_chorus_2",
        "sec_11_build_up_2", "sec_12_chorus_2", "sec_15_final_chorus", "sec_16_outro",
        "sec_03_verse_1", "sec_07_chorus_1", "sec_09_verse_2", "sec_14_bridge"
      ),
      mutedSectionIds = setOf("sec_03_verse_1", "sec_09_verse_2"),
      sectionFillOverrides = mapOf(
        "sec_05_build_up_1" to setOf(DrumFillOption.SNARE_ROLL),
        "sec_11_build_up_2" to setOf(DrumFillOption.SNARE_ROLL, DrumFillOption.HAT_STUTTER)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_02_intro_riser" to setOf(TransitionOption.FILTER_SWEEP),
        "sec_05_build_up_1" to setOf(TransitionOption.RISER_BUILD, TransitionOption.DROP_CUT),
        "sec_13_beat_break" to setOf(TransitionOption.FILTER_SWEEP)
      ),
      drumsPreserveCue = "tight 4-on-the-floor club kick, crisp open offbeat hats and clap on 2 & 4 under sample",
      drumsOriginalCue = "punchy 4-on-the-floor club kick, crisp offbeat open hi-hats, Latin shaker groove",
      bassPreserveCue = "rolling square-sub tech bassline locking tight under sample",
      bassOriginalCue = "rolling percussive tech-house bassline locking tightly to kick",
      melodyFxPreserveCue = "16-bar high-pass filter sweeps & white-noise risers preserving sample hook",
      melodyFxOriginalCue = "hypnotic rhythmic synth stabs, crisp white-noise risers and filter sweeps",
      styleTagSnippet = "driving tech house groove, 126 BPM, 4-on-the-floor kick, rolling club bassline",
      excludeHints = "slow ballad tempo, sloppy unquantized drums, acoustic folk"
    ),
    SequencerGenrePreset(
      id = "seq_preset_edm_anthem",
      name = "EDM / Euphoric Bass Drop",
      genreCategory = "Electronic & Dance",
      subgenreTag = "Euphoric EDM",
      bpm = 150,
      laneHint = "Rage / hypertrap",
      structureBlueprintName = "Anthem Build -> Double Climax",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_02_intro_riser", "sec_03_verse_1", "sec_04_pre_chorus_1",
        "sec_05_build_up_1", "sec_06_drop_1", "sec_07_chorus_1", "sec_13_beat_break",
        "sec_09_verse_2", "sec_10_pre_chorus_2", "sec_11_build_up_2", "sec_12_chorus_2",
        "sec_14_bridge", "sec_15_final_chorus", "sec_08_post_chorus_1", "sec_16_outro"
      ),
      sectionFillOverrides = mapOf(
        "sec_05_build_up_1" to setOf(DrumFillOption.SNARE_ROLL, DrumFillOption.TOM_FILL),
        "sec_11_build_up_2" to setOf(DrumFillOption.SNARE_ROLL, DrumFillOption.HAT_STUTTER),
        "sec_15_final_chorus" to setOf(DrumFillOption.SLIDE_808)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_02_intro_riser" to setOf(TransitionOption.RISER_BUILD),
        "sec_05_build_up_1" to setOf(TransitionOption.RISER_BUILD, TransitionOption.DROP_CUT),
        "sec_11_build_up_2" to setOf(TransitionOption.REVERSE_CYMBAL, TransitionOption.RISER_BUILD)
      ),
      drumsPreserveCue = "massive halftime festival snare, crisp punchy kick and accelerating snare builds under sample",
      drumsOriginalCue = "explosive festival halftime kick-snare stack with accelerating build rolls",
      bassPreserveCue = "wide sidechained sub bass anchoring every drop under untouched lead",
      bassOriginalCue = "massive sidechained euphoric sub & layered synth bass drop",
      melodyFxPreserveCue = "climbing tension risers & 1-beat pre-drop silence letting sample soar",
      melodyFxOriginalCue = "lush detuned supersaw chord swells, vocal-style synth chops and huge risers",
      styleTagSnippet = "cinematic euphoric bass EDM anthem, 150 BPM, snare-roll builds, sidechained sub drop",
      excludeHints = "muddy low end, dry flat mix, sluggish swing"
    ),
    SequencerGenrePreset(
      id = "seq_preset_synthwave",
      name = "Midnight Synthwave",
      genreCategory = "Electronic & Dance",
      subgenreTag = "Synthwave",
      bpm = 112,
      laneHint = "Cloud rap / dreamo",
      structureBlueprintName = "80s Neon Arpeggio Journey",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_02_intro_riser", "sec_03_verse_1", "sec_04_pre_chorus_1",
        "sec_07_chorus_1", "sec_08_post_chorus_1", "sec_09_verse_2", "sec_10_pre_chorus_2",
        "sec_12_chorus_2", "sec_14_bridge", "sec_13_beat_break", "sec_11_build_up_2",
        "sec_15_final_chorus", "sec_16_outro", "sec_05_build_up_1", "sec_06_drop_1"
      ),
      mutedSectionIds = setOf("sec_05_build_up_1", "sec_06_drop_1"),
      sectionFillOverrides = mapOf(
        "sec_04_pre_chorus_1" to setOf(DrumFillOption.TOM_FILL),
        "sec_11_build_up_2" to setOf(DrumFillOption.TOM_FILL, DrumFillOption.SNARE_ROLL)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_10_pre_chorus_2" to setOf(TransitionOption.REVERSE_CYMBAL),
        "sec_13_beat_break" to setOf(TransitionOption.FILTER_SWEEP),
        "sec_16_outro" to setOf(TransitionOption.TAPE_STOP)
      ),
      drumsPreserveCue = "retro gated-reverb snare and tight analog drum-machine kick underneath sample",
      drumsOriginalCue = "80s gated-reverb snare, tight Linn-style analog kick and crisp 16th hats",
      bassPreserveCue = "pulsing analog eighth-note sub arpeggio beneath original melody",
      bassOriginalCue = "pulsing analog Juno eighth-note synth bassline",
      melodyFxPreserveCue = "shimmering analog sweep transitions & tom turnarounds under sample",
      melodyFxOriginalCue = "neon analog synth pads, arpeggiated retro lead and shimmering reverb sweeps",
      styleTagSnippet = "midnight analog synthwave, 112 BPM, gated reverb snare, pulsing Juno bass arp",
      excludeHints = "modern drill glides, acoustic country twang, harsh distortion"
    ),
    SequencerGenrePreset(
      id = "seq_preset_neosoul_rnb",
      name = "Neo-Soul Slow Pocket",
      genreCategory = "R&B, Soul & Jazz",
      subgenreTag = "Neo-Soul",
      bpm = 76,
      laneHint = "Soul-sample hip-hop",
      structureBlueprintName = "Silky Verse -> Bridge Vamp",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_03_verse_1", "sec_04_pre_chorus_1", "sec_07_chorus_1",
        "sec_08_post_chorus_1", "sec_09_verse_2", "sec_10_pre_chorus_2", "sec_12_chorus_2",
        "sec_14_bridge", "sec_13_beat_break", "sec_15_final_chorus", "sec_16_outro",
        "sec_02_intro_riser", "sec_05_build_up_1", "sec_06_drop_1", "sec_11_build_up_2"
      ),
      mutedSectionIds = setOf("sec_02_intro_riser", "sec_05_build_up_1", "sec_06_drop_1"),
      sectionFillOverrides = mapOf(
        "sec_10_pre_chorus_2" to setOf(DrumFillOption.HAT_STUTTER),
        "sec_14_bridge" to setOf(DrumFillOption.TOM_FILL)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_13_beat_break" to setOf(TransitionOption.DROP_CUT),
        "sec_16_outro" to setOf(TransitionOption.FILTER_SWEEP)
      ),
      drumsPreserveCue = "behind-the-beat neo-soul rimshot pocket and warm round kick underneath sample",
      drumsOriginalCue = "humanized behind-the-beat neo-soul pocket with crisp rimshots and warm kick",
      bassPreserveCue = "deep finger-played sub bass gliding gently beneath original vocals",
      bassOriginalCue = "silky deep electric bassline locking behind the kick",
      melodyFxPreserveCue = "gentle filter breaks letting sample harmonies breathe cleanly",
      melodyFxOriginalCue = "warm Rhodes major-9th voicings, subtle guitar licks and lush pads",
      styleTagSnippet = "silky neo-soul R&B pocket, 76 BPM, laid-back rimshots, warm electric sub",
      excludeHints = "aggressive EDM risers, harsh clipping, robotic straight hats"
    ),
    SequencerGenrePreset(
      id = "seq_preset_gospel_trap",
      name = "Gospel Organ Trap",
      genreCategory = "R&B, Soul & Jazz",
      subgenreTag = "Gospel Trap",
      bpm = 128,
      laneHint = "Gospel trap",
      structureBlueprintName = "Sanctuary Build -> Praise Climax",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_02_intro_riser", "sec_03_verse_1", "sec_04_pre_chorus_1",
        "sec_05_build_up_1", "sec_07_chorus_1", "sec_09_verse_2", "sec_10_pre_chorus_2",
        "sec_11_build_up_2", "sec_12_chorus_2", "sec_13_beat_break", "sec_14_bridge",
        "sec_15_final_chorus", "sec_08_post_chorus_1", "sec_16_outro", "sec_06_drop_1"
      ),
      mutedSectionIds = setOf("sec_06_drop_1"),
      sectionFillOverrides = mapOf(
        "sec_05_build_up_1" to setOf(DrumFillOption.SNARE_ROLL, DrumFillOption.TOM_FILL),
        "sec_11_build_up_2" to setOf(DrumFillOption.TOM_FILL),
        "sec_15_final_chorus" to setOf(DrumFillOption.SLIDE_808)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_10_pre_chorus_2" to setOf(TransitionOption.REVERSE_CYMBAL),
        "sec_11_build_up_2" to setOf(TransitionOption.RISER_BUILD)
      ),
      drumsPreserveCue = "chest-thumping gospel kick and layered church clap-snare stack under sample",
      drumsOriginalCue = "triumphant layered church clap stack, live acoustic tom fills and crisp trap hats",
      bassPreserveCue = "warm chest-thumping tuned 808 supporting sample organ/choir harmonies",
      bassOriginalCue = "warm chest-thumping tuned 808 sub locking with grand piano root notes",
      melodyFxPreserveCue = "reverse cymbal choir lifts & dynamic drum dropouts keeping sample center",
      melodyFxOriginalCue = "Hammond B3 Leslie organ swells, wordless choir chords and bright grand piano",
      styleTagSnippet = "triumphant gospel trap, 128 BPM, Hammond B3 swells, layered church clap stack, warm 808",
      excludeHints = "dissonant horror bells, muddy distortion, harsh screeches"
    ),
    SequencerGenrePreset(
      id = "seq_preset_afrobeats",
      name = "Afrobeats Log-Drum",
      genreCategory = "Global & Bounce",
      subgenreTag = "Afrobeats",
      bpm = 112,
      laneHint = "Afro-trap",
      structureBlueprintName = "Polyrhythmic Groove & Dance Break",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_02_intro_riser", "sec_03_verse_1", "sec_04_pre_chorus_1",
        "sec_06_drop_1", "sec_07_chorus_1", "sec_08_post_chorus_1", "sec_09_verse_2",
        "sec_10_pre_chorus_2", "sec_12_chorus_2", "sec_13_beat_break", "sec_14_bridge",
        "sec_15_final_chorus", "sec_16_outro", "sec_05_build_up_1", "sec_11_build_up_2"
      ),
      mutedSectionIds = setOf("sec_05_build_up_1", "sec_11_build_up_2"),
      sectionFillOverrides = mapOf(
        "sec_04_pre_chorus_1" to setOf(DrumFillOption.TOM_FILL),
        "sec_06_drop_1" to setOf(DrumFillOption.SLIDE_808),
        "sec_14_bridge" to setOf(DrumFillOption.HAT_STUTTER)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_02_intro_riser" to setOf(TransitionOption.REVERSE_CYMBAL),
        "sec_13_beat_break" to setOf(TransitionOption.DROP_CUT)
      ),
      drumsPreserveCue = "syncopated Afrobeats shaker, djembe rim bounce and crisp snare under sample",
      drumsOriginalCue = "infectious Afrobeats shaker polyrhythm, djembe taps and crisp rimshot bounce",
      bassPreserveCue = "melodic woody log-drum & warm round sub locking under sample",
      bassOriginalCue = "melodic woody amapiano log-drum hits & warm sub groove",
      melodyFxPreserveCue = "percussive drop-cuts highlighting sample hook cleanly",
      melodyFxOriginalCue = "sun-soaked clean guitar plucks, marimba sparkles and warm pads",
      styleTagSnippet = "infectious Afrobeats Afro-trap, 112 BPM, shaker polyrhythm, melodic log-drum sub",
      excludeHints = "sluggish drag, harsh metal distortion, screechy supersaws"
    ),
    SequencerGenrePreset(
      id = "seq_preset_reggaeton",
      name = "Latin Dembow Perreo",
      genreCategory = "Global & Bounce",
      subgenreTag = "Reggaeton",
      bpm = 94,
      laneHint = "Dancehall-rap",
      structureBlueprintName = "Dembow Hook + Filtered Breakdown",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_02_intro_riser", "sec_03_verse_1", "sec_05_build_up_1",
        "sec_06_drop_1", "sec_07_chorus_1", "sec_09_verse_2", "sec_11_build_up_2",
        "sec_12_chorus_2", "sec_13_beat_break", "sec_14_bridge", "sec_15_final_chorus",
        "sec_16_outro", "sec_04_pre_chorus_1", "sec_08_post_chorus_1", "sec_10_pre_chorus_2"
      ),
      mutedSectionIds = setOf("sec_04_pre_chorus_1", "sec_08_post_chorus_1", "sec_10_pre_chorus_2"),
      sectionFillOverrides = mapOf(
        "sec_05_build_up_1" to setOf(DrumFillOption.SNARE_ROLL),
        "sec_11_build_up_2" to setOf(DrumFillOption.SNARE_ROLL, DrumFillOption.TOM_FILL)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_05_build_up_1" to setOf(TransitionOption.DROP_CUT),
        "sec_13_beat_break" to setOf(TransitionOption.FILTER_SWEEP)
      ),
      drumsPreserveCue = "heavy driving dembow kick-snare syncopation locked underneath sample",
      drumsOriginalCue = "driving reggaeton dembow kick and punchy syncopated snare bounce",
      bassPreserveCue = "deep clean sub-bass bounce locked to dembow downbeat under sample",
      bassOriginalCue = "thick clean sub-bass pulse bouncing tightly with dembow kick",
      melodyFxPreserveCue = "low-pass filtered break transitions keeping original sample melodic hook intact",
      melodyFxOriginalCue = "sleek Latin synth plucks, atmospheric vocal chops and filter sweeps",
      styleTagSnippet = "modern reggaeton dembow, 94 BPM, heavy syncopated dembow pocket, thick clean sub",
      excludeHints = "awkward jazz swing, metal guitars, chaotic fast hi-hats"
    ),
    SequencerGenrePreset(
      id = "seq_preset_drift_phonk",
      name = "Memphis Drift Phonk",
      genreCategory = "Hip-Hop & Trap",
      subgenreTag = "Phonk",
      bpm = 134,
      laneHint = "Drift phonk",
      structureBlueprintName = "Aggressive Cowbell Drop Switch",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_05_build_up_1", "sec_06_drop_1", "sec_07_chorus_1",
        "sec_03_verse_1", "sec_08_post_chorus_1", "sec_11_build_up_2", "sec_12_chorus_2",
        "sec_13_beat_break", "sec_09_verse_2", "sec_15_final_chorus", "sec_16_outro",
        "sec_02_intro_riser", "sec_04_pre_chorus_1", "sec_10_pre_chorus_2", "sec_14_bridge"
      ),
      mutedSectionIds = setOf("sec_04_pre_chorus_1", "sec_10_pre_chorus_2", "sec_14_bridge"),
      sectionFillOverrides = mapOf(
        "sec_05_build_up_1" to setOf(DrumFillOption.HAT_STUTTER),
        "sec_06_drop_1" to setOf(DrumFillOption.SLIDE_808)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_05_build_up_1" to setOf(TransitionOption.DROP_CUT),
        "sec_16_outro" to setOf(TransitionOption.TAPE_STOP)
      ),
      drumsPreserveCue = "gritty cassette-saturated punchy kick, crisp clap and triplet hats under sample",
      drumsOriginalCue = "lo-fi Memphis tape punch kick, sharp claps and relentless triplet hats",
      bassPreserveCue = "overdriven saturated 808 rumble anchored beneath sample",
      bassOriginalCue = "heavy tape-saturated distorted 808 sub bass",
      melodyFxPreserveCue = "analog tape-stop dropouts preserving sample phrase untouched",
      melodyFxOriginalCue = "pitched 808 cowbell melody, cassette tape hiss and dark Memphis textures",
      styleTagSnippet = "dark Memphis drift phonk, 134 BPM, pitched cowbell motif, tape-saturated 808",
      excludeHints = "clean pop gloss, bright major chords, acoustic ballads"
    ),
    SequencerGenrePreset(
      id = "seq_preset_dnb_liquid",
      name = "Liquid Drum & Bass",
      genreCategory = "Electronic & Dance",
      subgenreTag = "Drum & Bass",
      bpm = 174,
      laneHint = "Glitch / experimental",
      structureBlueprintName = "Fast 174 Break + Rolling Switch",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_02_intro_riser", "sec_04_pre_chorus_1", "sec_05_build_up_1",
        "sec_06_drop_1", "sec_03_verse_1", "sec_07_chorus_1", "sec_13_beat_break",
        "sec_14_bridge", "sec_11_build_up_2", "sec_12_chorus_2", "sec_15_final_chorus",
        "sec_16_outro", "sec_08_post_chorus_1", "sec_09_verse_2", "sec_10_pre_chorus_2"
      ),
      mutedSectionIds = setOf("sec_08_post_chorus_1", "sec_09_verse_2"),
      sectionFillOverrides = mapOf(
        "sec_05_build_up_1" to setOf(DrumFillOption.SNARE_ROLL, DrumFillOption.HAT_STUTTER),
        "sec_11_build_up_2" to setOf(DrumFillOption.SNARE_ROLL)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_02_intro_riser" to setOf(TransitionOption.FILTER_SWEEP),
        "sec_05_build_up_1" to setOf(TransitionOption.RISER_BUILD, TransitionOption.DROP_CUT),
        "sec_13_beat_break" to setOf(TransitionOption.REVERSE_CYMBAL)
      ),
      drumsPreserveCue = "fast crisp 174 BPM two-step breakbeat snare and shuffling ghost hats under sample",
      drumsOriginalCue = "crisp 174 BPM liquid breakbeat, fast two-step snare and rolling ghost hats",
      bassPreserveCue = "smooth rolling Reese sub-bass gliding gently beneath sample",
      bassOriginalCue = "warm rolling Reese bass & deep clean sub at 174 BPM",
      melodyFxPreserveCue = "ethereal filter sweeps & reverse crashes letting sample float above break",
      melodyFxOriginalCue = "lush liquid synth pads, warm electric piano chords and sweeping risers",
      styleTagSnippet = "liquid drum and bass, 174 BPM, crisp two-step breakbeat, warm rolling Reese sub",
      excludeHints = "slow halftime drag, muddy low end, harsh screechy dubstep wobble"
    ),
    SequencerGenrePreset(
      id = "seq_preset_pop_rock",
      name = "Pop Rock Live Kit",
      genreCategory = "Rock & Cinematic",
      subgenreTag = "Pop Rock",
      bpm = 122,
      laneHint = "Trap-rock / alt",
      structureBlueprintName = "Verse -> Pre-Lift -> Arena Bridge",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_03_verse_1", "sec_04_pre_chorus_1", "sec_07_chorus_1",
        "sec_09_verse_2", "sec_10_pre_chorus_2", "sec_12_chorus_2", "sec_14_bridge",
        "sec_11_build_up_2", "sec_15_final_chorus", "sec_08_post_chorus_1", "sec_16_outro",
        "sec_02_intro_riser", "sec_05_build_up_1", "sec_06_drop_1", "sec_13_beat_break"
      ),
      mutedSectionIds = setOf("sec_02_intro_riser", "sec_05_build_up_1", "sec_06_drop_1"),
      sectionFillOverrides = mapOf(
        "sec_04_pre_chorus_1" to setOf(DrumFillOption.TOM_FILL),
        "sec_10_pre_chorus_2" to setOf(DrumFillOption.SNARE_ROLL, DrumFillOption.TOM_FILL),
        "sec_11_build_up_2" to setOf(DrumFillOption.TOM_FILL)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_10_pre_chorus_2" to setOf(TransitionOption.REVERSE_CYMBAL),
        "sec_14_bridge" to setOf(TransitionOption.DROP_CUT)
      ),
      drumsPreserveCue = "live acoustic punchy drum kit, energetic tom fills and driving crash accents under sample",
      drumsOriginalCue = "live room acoustic drum kit, driving kick, cracking snare and big tom fills",
      bassPreserveCue = "tight live picked bass guitar locking with kick under original sample",
      bassOriginalCue = "punchy picked bass guitar driving eighth-note momentum",
      melodyFxPreserveCue = "dynamic cymbal swells & stadium bridge cutouts keeping sample intact",
      melodyFxOriginalCue = "bright crunch guitars, shimmer chords and uplifting arena lift",
      styleTagSnippet = "energetic modern pop-rock, 122 BPM, live acoustic drum kit, punchy tom fills",
      excludeHints = "808 trap hi-hats, lo-fi vinyl crackle, robotic quantization"
    ),
    SequencerGenrePreset(
      id = "seq_preset_jersey_club",
      name = "Jersey Club 5-Beat",
      genreCategory = "Global & Bounce",
      subgenreTag = "Jersey Club",
      bpm = 140,
      laneHint = "Jersey club rap",
      structureBlueprintName = "Rapid Triplet Drop + Cutouts",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_02_intro_riser", "sec_06_drop_1", "sec_07_chorus_1",
        "sec_08_post_chorus_1", "sec_03_verse_1", "sec_05_build_up_1", "sec_12_chorus_2",
        "sec_13_beat_break", "sec_14_bridge", "sec_15_final_chorus", "sec_16_outro",
        "sec_04_pre_chorus_1", "sec_09_verse_2", "sec_10_pre_chorus_2", "sec_11_build_up_2"
      ),
      mutedSectionIds = setOf("sec_04_pre_chorus_1", "sec_09_verse_2", "sec_10_pre_chorus_2"),
      sectionFillOverrides = mapOf(
        "sec_06_drop_1" to setOf(DrumFillOption.HAT_STUTTER),
        "sec_08_post_chorus_1" to setOf(DrumFillOption.SNARE_ROLL),
        "sec_15_final_chorus" to setOf(DrumFillOption.HAT_STUTTER, DrumFillOption.SLIDE_808)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_05_build_up_1" to setOf(TransitionOption.DROP_CUT),
        "sec_13_beat_break" to setOf(TransitionOption.DROP_CUT)
      ),
      drumsPreserveCue = "driving 5-beat Jersey club triplet kick pattern and crisp rapid claps under sample",
      drumsOriginalCue = "energetic 5-beat Jersey club triplet kick pattern, crisp claps and squeak accents",
      bassPreserveCue = "clean punchy short sub hits locking to 5-beat kicks under sample",
      bassOriginalCue = "tight punchy short sub hits locking onto triplet kick bounce",
      melodyFxPreserveCue = "staccato stop-start beat cutouts keeping sample chop front and center",
      melodyFxOriginalCue = "bouncy chopped synth stabs, crisp risers and energetic stop-start cutouts",
      styleTagSnippet = "high-energy Jersey club bounce, 140 BPM, 5-beat triplet kick pattern, crisp claps",
      excludeHints = "slow ambient drag, heavy metal guitars, muddy low-mids"
    ),
    SequencerGenrePreset(
      id = "seq_preset_cinematic",
      name = "Cinematic Swell Score",
      genreCategory = "Rock & Cinematic",
      subgenreTag = "Cinematic",
      bpm = 72,
      laneHint = "Cloud rap / dreamo",
      structureBlueprintName = "Slow Tension -> Epic Climax",
      arrangementOrder = listOf(
        "sec_01_intro", "sec_02_intro_riser", "sec_13_beat_break", "sec_03_verse_1",
        "sec_05_build_up_1", "sec_07_chorus_1", "sec_14_bridge", "sec_11_build_up_2",
        "sec_15_final_chorus", "sec_16_outro",
        "sec_04_pre_chorus_1", "sec_06_drop_1", "sec_08_post_chorus_1", "sec_09_verse_2", "sec_10_pre_chorus_2", "sec_12_chorus_2"
      ),
      mutedSectionIds = setOf("sec_06_drop_1", "sec_08_post_chorus_1", "sec_09_verse_2"),
      sectionFillOverrides = mapOf(
        "sec_05_build_up_1" to setOf(DrumFillOption.TOM_FILL),
        "sec_11_build_up_2" to setOf(DrumFillOption.TOM_FILL, DrumFillOption.SNARE_ROLL)
      ),
      sectionTransitionOverrides = mapOf(
        "sec_02_intro_riser" to setOf(TransitionOption.RISER_BUILD),
        "sec_11_build_up_2" to setOf(TransitionOption.REVERSE_CYMBAL, TransitionOption.RISER_BUILD),
        "sec_16_outro" to setOf(TransitionOption.FILTER_SWEEP)
      ),
      drumsPreserveCue = "booming orchestral taiko drums and cinematic snare cadence underneath sample",
      drumsOriginalCue = "booming orchestral taiko impacts, cinematic tom swells and crisp martial snares",
      bassPreserveCue = "deep cinematic sub-braam foundation beneath untouched sample",
      bassOriginalCue = "deep sub-harmonic cinematic synth bass & orchestral low strings",
      melodyFxPreserveCue = "long tension risers and warm filter fades leaving original sample untouched",
      melodyFxOriginalCue = "evolving lush string swells, atmospheric brass pads and sweeping risers",
      styleTagSnippet = "widescreen cinematic orchestral hybrid, 72 BPM, booming taiko impacts, lush sub swells",
      excludeHints = "cheesy trap cowbells, harsh clipping, fast club hats"
    )
  )

  fun filterPresets(
    query: String,
    category: String = "All",
    presets: List<SequencerGenrePreset> = PRESETS
  ): List<SequencerGenrePreset> {
    val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
    return presets.filter { preset ->
      val matchesCat = when {
        category == "All" -> true
        category.equals("Custom", ignoreCase = true) -> preset.isCustom || preset.genreCategory.equals("Custom", ignoreCase = true)
        else -> preset.genreCategory.equals(category, ignoreCase = true)
      }
      val matchesQuery = if (tokens.isEmpty()) {
        true
      } else {
        val haystack = "${preset.name} ${preset.genreCategory} ${preset.subgenreTag} ${preset.bpm} bpm ${preset.structureBlueprintName} ${preset.styleTagSnippet}".lowercase()
        tokens.all { haystack.contains(it) }
      }
      matchesCat && matchesQuery
    }
  }

  fun applyPresetToSequencerLane(
    currentSections: List<TrackSequencerSection>,
    currentLaneAssignments: Map<SequencerLaneType, SequencerGenrePreset>,
    preset: SequencerGenrePreset,
    targetLane: SequencerLaneType,
    jobType: JobType
  ): SequencerPresetApplyResult {
    val baseSections = if (currentSections.isEmpty()) {
      TrackSequencerEngine.default16Sections()
    } else {
      currentSections
    }

    val updatedSections: List<TrackSequencerSection> = when (targetLane) {
      SequencerLaneType.ARRANGEMENT -> {
        val byId = baseSections.associateBy { it.id }
        val ordered = buildList {
          preset.arrangementOrder.forEach { id ->
            byId[id]?.let { add(it) }
          }
          baseSections.forEach { sec ->
            if (sec.id !in preset.arrangementOrder) add(sec)
          }
        }
        val mapped = ordered.map { sec ->
          val nextEnabled = sec.id !in preset.mutedSectionIds
          val nextFills = preset.sectionFillOverrides[sec.id] ?: sec.selectedFills
          val nextTransitions = preset.sectionTransitionOverrides[sec.id] ?: sec.selectedTransitions
          sec.copy(
            isEnabled = nextEnabled,
            selectedFills = nextFills,
            selectedTransitions = nextTransitions
          )
        }
        // Safety guarantee: at least 1 section enabled
        if (mapped.any { it.isEnabled }) mapped else mapped.mapIndexed { idx, s -> if (idx == 0) s.copy(isEnabled = true) else s }
      }

      SequencerLaneType.DRUMS -> {
        baseSections.map { sec ->
          when (sec.role) {
            SequencerSectionRole.VERSE, SequencerSectionRole.CHORUS -> {
              val extraFills = preset.sectionFillOverrides[sec.id] ?: emptySet()
              sec.copy(
                basePreserveCue = preset.drumsPreserveCue,
                baseOriginalCue = preset.drumsOriginalCue,
                selectedFills = (sec.selectedFills + extraFills).take(2).toSet()
              )
            }
            SequencerSectionRole.BUILD -> {
              val buildFills = preset.sectionFillOverrides[sec.id] ?: setOf(DrumFillOption.SNARE_ROLL)
              sec.copy(selectedFills = buildFills)
            }
            else -> sec
          }
        }
      }

      SequencerLaneType.BASS_808 -> {
        baseSections.map { sec ->
          when (sec.role) {
            SequencerSectionRole.CHORUS -> {
              val dropFills = if (sec.id.contains("drop") || sec.id.contains("final")) {
                sec.selectedFills + DrumFillOption.SLIDE_808
              } else {
                sec.selectedFills
              }
              sec.copy(
                basePreserveCue = "${preset.bassPreserveCue} + full canvas pocket",
                baseOriginalCue = "${preset.bassOriginalCue} with heavy chorus impact",
                selectedFills = dropFills
              )
            }
            SequencerSectionRole.BREAKDOWN -> {
              val trans = if (sec.id.contains("break")) {
                sec.selectedTransitions + TransitionOption.DROP_CUT
              } else {
                sec.selectedTransitions
              }
              sec.copy(
                basePreserveCue = "sub & drums thin cleanly before ${preset.subgenreTag} drop returns",
                baseOriginalCue = "sub pulls back into halftime breath before ${preset.subgenreTag} bass drop",
                selectedTransitions = trans
              )
            }
            else -> sec
          }
        }
      }

      SequencerLaneType.MELODY_FX -> {
        baseSections.map { sec ->
          when (sec.role) {
            SequencerSectionRole.INTRO, SequencerSectionRole.OUTRO -> {
              val trans = preset.sectionTransitionOverrides[sec.id]
                ?: if (sec.role == SequencerSectionRole.OUTRO) setOf(TransitionOption.TAPE_STOP) else sec.selectedTransitions
              sec.copy(
                basePreserveCue = preset.melodyFxPreserveCue,
                baseOriginalCue = preset.melodyFxOriginalCue,
                selectedTransitions = trans
              )
            }
            SequencerSectionRole.BUILD -> {
              val trans = preset.sectionTransitionOverrides[sec.id]
                ?: setOf(TransitionOption.RISER_BUILD, TransitionOption.REVERSE_CYMBAL)
              sec.copy(
                basePreserveCue = preset.melodyFxPreserveCue,
                baseOriginalCue = preset.melodyFxOriginalCue,
                selectedTransitions = trans
              )
            }
            SequencerSectionRole.BREAKDOWN -> {
              sec.copy(
                selectedTransitions = sec.selectedTransitions + TransitionOption.FILTER_SWEEP
              )
            }
            else -> sec
          }
        }
      }
    }

    val nextAssignments = currentLaneAssignments.toMutableMap().apply {
      put(targetLane, preset)
    }.toMap()

    val modeWord = if (jobType == JobType.PRESERVE) "Preserve" else "Original"
    return SequencerPresetApplyResult(
      sections = updatedSections,
      laneAssignments = nextAssignments,
      summary = "Loaded '${preset.name}' into ${targetLane.label} ($modeWord)"
    )
  }

  fun applyPresetToAllLanes(
    currentSections: List<TrackSequencerSection>,
    preset: SequencerGenrePreset,
    jobType: JobType
  ): SequencerPresetApplyResult {
    var sections = currentSections
    var assignments = emptyMap<SequencerLaneType, SequencerGenrePreset>()
    SequencerLaneType.entries.forEach { laneType ->
      val step = applyPresetToSequencerLane(
        currentSections = sections,
        currentLaneAssignments = assignments,
        preset = preset,
        targetLane = laneType,
        jobType = jobType
      )
      sections = step.sections
      assignments = step.laneAssignments
    }
    return SequencerPresetApplyResult(
      sections = sections,
      laneAssignments = assignments,
      summary = "Loaded '${preset.name}' across all 4 sequencer lanes"
    )
  }

  fun blendLaneAssignmentsIntoStylePrompt(
    currentStylePrompt: String,
    laneAssignments: Map<SequencerLaneType, SequencerGenrePreset>,
    jobType: JobType
  ): String {
    if (laneAssignments.isEmpty()) return currentStylePrompt
    val snippets = laneAssignments.entries
      .sortedBy { it.key.ordinal }
      .map { (lane, preset) ->
        when (lane) {
          SequencerLaneType.ARRANGEMENT -> "${preset.bpm} BPM ${preset.subgenreTag} structure (${preset.structureBlueprintName})"
          SequencerLaneType.DRUMS -> if (jobType == JobType.PRESERVE) preset.drumsPreserveCue else preset.drumsOriginalCue
          SequencerLaneType.BASS_808 -> if (jobType == JobType.PRESERVE) preset.bassPreserveCue else preset.bassOriginalCue
          SequencerLaneType.MELODY_FX -> if (jobType == JobType.PRESERVE) preset.melodyFxPreserveCue else preset.melodyFxOriginalCue
        }
      }
      .distinct()
      .joinToString("; ")
      .let { SunoComplianceAuditor.stripArtistNames(it) }

    val baseClean = SunoComplianceAuditor.stripArtistNames(currentStylePrompt)
      .replace("$LOCK_LINE. ", "")
      .replace(LOCK_LINE, "")
      .trim()

    val mergedBody = if (baseClean.isBlank()) {
      snippets
    } else {
      val trimmedBase = baseClean.take(360).trimEnd('.', ',', ' ')
      "$trimmedBase. $snippets"
    }

    return if (jobType == JobType.PRESERVE) {
      val prefix = "$LOCK_LINE. "
      val budget = (STYLE_LIMIT - prefix.length).coerceAtLeast(0)
      "$prefix${mergedBody.take(budget).trimEnd()}"
    } else {
      mergedBody.take(STYLE_LIMIT).trimEnd()
    }
  }
}
