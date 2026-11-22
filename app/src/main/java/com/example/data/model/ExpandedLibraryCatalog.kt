package com.example.data.model

enum class StructureArchetype(val label: String) {
  ALL("All"),
  DROPS("Drops"),
  CHOPS("Chops"),
  MINIMAL("Minimal"),
  EXTENDED_ARCS("Extended Arcs"),
  BANK_ORIGINALS("Bank Maps")
}

data class UnifiedStructureItem(
  val id: String,
  val title: String,
  val subtitle: String,
  val mode: JobType,
  val archetype: StructureArchetype,
  val laneOrTopic: String,
  val text: String,
  val isExpandedAddition: Boolean
) {
  val chars: Int get() = text.length
  val endsWithEndTag: Boolean get() = text.trimEnd().endsWith("[End]")
  val withinLimit: Boolean get() = text.length <= LYRICS_LIMIT
}

data class UnifiedStyleBankItem(
  val id: String,
  val legacyId: Int?,
  val trackNumber: Int, // 1=Original, 2=Preserve, 3=Universal, 4=Expanded Dual-Mode
  val trackBadge: String,
  val subgenre: String,
  val family: String,
  val focusLabel: String,
  val originalText: String,
  val preserveText: String,
  val isExpandedAddition: Boolean,
  val isDualMode: Boolean,
  val legacyPrompt: StylePrompt? = null
) {
  fun resolveForMode(jobType: JobType): String {
    return if (jobType == JobType.PRESERVE) preserveText else originalText
  }
}

/**
 * Pure, immutable Suno v6 expansion catalog for song structures (PRESERVE & ORIGINAL)
 * and dual-mode Style Bank prompts across all 41 studio lanes.
 *
 * All 46 existing bank structures, 316 bank style prompts, and 150 curated prompts
 * remain untouched in their original repositories.
 */
object ExpandedLibraryCatalog {

  val EXPANDED_STRUCTURES: List<UnifiedStructureItem> = listOf(
    // ==================== PRESERVE (EXTEND): DROPS (2) ====================
    UnifiedStructureItem(
      id = "exp_struct_preserve_sub_drop",
      title = "Sub-Drop Stutter Flip",
      subtitle = "Sample leads clean, canvas drops out before double 808 impact hooks",
      mode = JobType.PRESERVE,
      archetype = StructureArchetype.DROPS,
      laneOrTopic = "Trap / Drill",
      isExpandedAddition = true,
      text = """[Session Drummer: Preserve Sub-Drop Stutter, canvas drums only, uploaded sample untouched]
[Instrumental]
[Intro]
(8 bars: uploaded sample plays solo exactly as performed, warm air, canvas drums out)
(Bar 8: low-pass reverse swell cues the first kick entry underneath)
[Pre-Drop]
(2 bars: canvas snare roll climbs from quarter notes to crisp 32nd bursts)
(Beat 4 of bar 2: canvas cuts dead for one beat, sample breathes solo)
[Hook]
(8 bars: heavy tuned 808 sub drops on bar 1 under the intact sample melody)
(Crisp half-time clap on beat 3, darting hi-hat triplets ducking behind sample highs)
[Verse 1]
(16 bars: kick and 808 thin out to root hits on 1 and 3, wide pocket for original vocal chops)
(Every 4th bar: brief canvas hi-hat stutter fill underneath only)
[Breakdown]
(4 bars: canvas drums drop out completely, original sample and sampled vocals lead solo)
[Drop]
(8 bars: maximum canvas sub weight and tight punchy kick return on bar 1)
(Last bar: tape-stop drum cut leaves original sample tail ringing clean)
[Outro]
(8 bars: percussion layers fade out one stem at a time while original upload finishes intact)
[End]"""
    ),
    UnifiedStructureItem(
      id = "exp_struct_preserve_halftime_slam",
      title = "Half-Time Canvas Slam",
      subtitle = "Locks sample phrasing while alternating full-pocket bounce and half-time drops",
      mode = JobType.PRESERVE,
      archetype = StructureArchetype.DROPS,
      laneOrTopic = "Southern Trap / Phonk",
      isExpandedAddition = true,
      text = """[Session Drummer: Preserve Half-Time Canvas Slam, sample and sampled vocals untouched]
[Instrumental]
[Intro]
(4 bars: uploaded loop plays solo verbatim with gentle sub harmonic warmth underneath)
[Verse 1]
(16 bars: agile canvas kick and crisp rimshot lock to existing downbeats, sample stays dominant)
(Short canvas hat triplets punctuate bar 8 and bar 16 turnaround)
[Build-Up]
(4 bars: rising sub pulse and muffled snare crescendo underneath original vocal texture)
[Drop]
(8 bars: canvas shifts into wide half-time slam with heavy long-decay 808 under sample)
(Canvas claps crack on beat 3 while original highs stay bright and unobstructed)
[Bridge]
(8 bars: half-time snare drops out, subtle shaker and deep root 808 hold low end cleanly)
[Hook]
(8 bars: full canvas slam + stacked claps on chorus lift, original sample phrasing untouched)
[Outro]
(6 bars: canvas 808 fades gradually so final bars of the uploaded sample close naturally)
[End]"""
    ),

    // ==================== ORIGINAL (CREATE): DROPS (2) ====================
    UnifiedStructureItem(
      id = "exp_struct_original_festival_808",
      title = "Anthem Riser & Double Drop",
      subtitle = "Two-stage hook explosion with tension pre-drop silence and half-time switch",
      mode = JobType.ORIGINAL,
      archetype = StructureArchetype.DROPS,
      laneOrTopic = "Rage / Trap Anthem",
      isExpandedAddition = true,
      text = """[Structure: Original Anthem Double Drop, wide synth tension and hard 808 impact]
[Instrumental]
[Intro]
(8 bars: signature lead motif enters over atmospheric pad shimmer, sparse sub pulse)
[Pre-Drop]
(4 bars: rhythmic snare acceleration stacks with rising sweep into beat-4 silence)
[Drop]
(8 bars: massive distorted 808 and sharp punchy kick land on bar 1 at full stereo width)
(Syncopated counter-hats weave between melodic stabs, hook energy high)
[Verse 1]
(16 bars: arrangement clears midrange space, crisp claps and rolling sub glide carry the groove)
(Bars 13-16: percussion strips to rimshot and sub turnaround)
[Breakdown]
(4 bars: drums step out, isolated chord motif echoes across wide reverb space)
[Drop 2]
(8 bars: half-time switch on first 4 bars, returning to full double-time hats on bars 5-8)
[Outro]
(8 bars: kick and hats strip cleanly layer by layer, leaving resonant synth tail)
[End]"""
    ),
    UnifiedStructureItem(
      id = "exp_struct_original_drill_glide_drop",
      title = "Sliding 808 Hook Drop",
      subtitle = "Syncopated drill drop pocket built around octave 808 glides and ghost snares",
      mode = JobType.ORIGINAL,
      archetype = StructureArchetype.DROPS,
      laneOrTopic = "UK / NY Drill",
      isExpandedAddition = true,
      text = """[Structure: Original Drill Glide Drop, syncopated snare and octave 808 slides]
[Instrumental]
[Intro]
(8 bars: cold minor keys and moody string pluck establish the dark harmonic bed)
(Bars 7-8: reverse cymbal swell and accelerating ghost-hat pick-up)
[Hook]
(8 bars: heavy sliding 808 glides hit immediately on bar 1 with snare locked on beat 3)
(Intricate counter-snare ghost hits bounce between rapid hi-hat triplets)
[Verse 1]
(16 bars: main motif thins to sparse stabs while sub glides drive forward momentum)
(Bar 16: abrupt percussion cut leaves one bar of clean low-pass tension)
[Bridge]
(4 bars: dark atmospheric texture solo with sub swell building into the second drop)
[Drop]
(8 bars: loudest octave-jump 808 pattern and sharp layered rimshot impact)
[Outro]
(8 bars: hi-hats and snare thin out, leaving minor piano chords and dying sub tail)
[End]"""
    ),

    // ==================== PRESERVE (EXTEND): CHOPS (2) ====================
    UnifiedStructureItem(
      id = "exp_struct_preserve_chop_pocket",
      title = "Sample-First Chop Pocket",
      subtitle = "Carves crisp stop-time drum pockets around chopped vocal phrases and horns",
      mode = JobType.PRESERVE,
      archetype = StructureArchetype.CHOPS,
      laneOrTopic = "Soul Chop / Boom Trap",
      isExpandedAddition = true,
      text = """[Session Drummer: Preserve Sample-First Chop Pocket, sample and sampled vocals untouched]
[Instrumental]
[Intro]
(4 bars: uploaded chopped sample loops cleanly untouched while tape air settles)
[Verse 1]
(16 bars: swung kick and crisp dry snare lock around existing chop transients)
(Round warm 808 notes mirror sample root changes without muddying mids)
(Bar 8 & Bar 16: 2-beat canvas drum stop lets sample chop shine solo)
[Break]
(4 bars: canvas hi-hats and kicks drop out, brushed rimshot lightly marks bar counts)
[Hook]
(8 bars: thicker sub weight and rolling 16th hi-hats lift underneath sample chorus)
[Verse 2]
(16 bars: tight pocket returns with syncopated kick kicks synced to vocal chop stabs)
[Breakdown]
(8 bars: all canvas drums step back while uploaded vocal chops carry the bridge)
[Outro]
(8 bars: sub and snare step out gracefully, original sample plays cleanly to completion)
[End]"""
    ),
    UnifiedStructureItem(
      id = "exp_struct_preserve_call_response",
      title = "Chop Call & Drum Response",
      subtitle = "Interactive canvas fills answering natural pauses in the uploaded sample",
      mode = JobType.PRESERVE,
      archetype = StructureArchetype.CHOPS,
      laneOrTopic = "Sample Drill / NY Chop",
      isExpandedAddition = true,
      text = """[Session Drummer: Preserve Call & Response Pocket, original sample untouched]
[Instrumental]
[Intro]
(8 bars: uploaded sample loop plays unobstructed; last bar adds soft reverse shaker riser)
[Verse 1]
(16 bars: punchy canvas snare and crisp hats play tight underneath sample phrases)
(At natural 2-beat sample pauses, canvas tuned 808 glides answer softly)
[Pre-Hook]
(2 bars: canvas snare-roll turnaround builds gently underneath sample lift)
[Hook]
(8 bars: full canvas groove and 808 glide pattern lock cleanly beneath sample hook)
[Verse 2]
(16 bars: sparser kick cadence preserves sample air with crisp ghost-hat movement)
[Breakdown]
(4 bars: canvas percussion strips out completely, leaving sample harmonics exposed)
[Hook]
(8 bars: peak canvas bounce returns cleanly underneath the sample lead)
[Outro]
(6 bars: canvas drums fade progressively so uploaded sample concludes solo)
[End]"""
    ),

    // ==================== ORIGINAL (CREATE): CHOPS (2) ====================
    UnifiedStructureItem(
      id = "exp_struct_original_mpc_chop_loop",
      title = "MPC Stutter Chop Groove",
      subtitle = "60% swung MPC chop sequencing with beat-repeat transitions and warm bassline",
      mode = JobType.ORIGINAL,
      archetype = StructureArchetype.CHOPS,
      laneOrTopic = "Boom Bap / Soul Chop",
      isExpandedAddition = true,
      text = """[Structure: Original MPC Chop Groove, 60% humanized swing and warm vinyl texture]
[Instrumental]
[Intro]
(4 bars: warm vinyl crackle and chopped Rhodes chord stabs introduce rhythmic motif)
[Verse 1]
(16 bars: crunchy acoustic kick and sharp snapping snare on 2 and 4 lock to swung chops)
(Round upright-style bassline locks tightly to kick transients with subtle octave fills)
[Break]
(2 bars: MPC mute-group chop stutter resets groove cleanly before hook)
[Hook]
(8 bars: wider brass stab chops stack with swung open hi-hat accents and deeper sub weight)
[Verse 2]
(16 bars: sparser electric-piano chops open midrange pocket, ghost snare rolls on bar 8)
[Bridge]
(4 bars: filtered chop loop isolates chords underneath subtle percussion shaker)
[Hook]
(8 bars: full MPC groove returns at peak warmth with punchy drum bus glue)
[Outro]
(8 bars: drums mute gradually while chopped chord motif loops out to fade)
[End]"""
    ),
    UnifiedStructureItem(
      id = "exp_struct_original_gospel_chop_flip",
      title = "Gospel Organ & Choir Chop",
      subtitle = "B3 swells and chopped soul horn stabs riding over crisp modern trap drums",
      mode = JobType.ORIGINAL,
      archetype = StructureArchetype.CHOPS,
      laneOrTopic = "Gospel Trap / Soul",
      isExpandedAddition = true,
      text = """[Structure: Original Gospel Chop Flip, B3 organ swells and crisp trap rhythm]
[Instrumental]
[Intro]
(8 bars: warm B3 Hammond organ swell and bright piano turnaround set uplifting chord bed)
[Verse 1]
(16 bars: crisp trap clap on 3, rolling hi-hat triplets, and warm tuned 808 follow bass movement)
(Short brass chop stabs answer bar 4 and bar 8 chord changes)
[Pre-Hook]
(4 bars: sanctuary handclaps and cymbal swell lift energy into the chorus)
[Hook]
(8 bars: triumphant choir-chord chop texture opens wide over heavy punchy 808 drop)
[Breakdown]
(8 bars: drums exit cleanly; soulful Rhodes and soft B3 vibrato sustain solo)
[Hook]
(8 bars: full sanctuary trap drums and warm sub return for triumphant final chorus)
[Outro]
(8 bars: percussion drops away cleanly while organ chord resolves to stillness)
[End]"""
    ),

    // ==================== PRESERVE (EXTEND): MINIMAL (2) ====================
    UnifiedStructureItem(
      id = "exp_struct_preserve_sub_punch_only",
      title = "Stem-Safe Low-End & Transient Lift",
      subtitle = "Ultra-clean 808 sub lock and kick transient reinforcement with zero clutter",
      mode = JobType.PRESERVE,
      archetype = StructureArchetype.MINIMAL,
      laneOrTopic = "Minimal / All Lanes",
      isExpandedAddition = true,
      text = """[Session Drummer: Preserve Stem-Safe Low-End Lift, uploaded sample untouched]
[Instrumental]
[Intro]
(8 bars: uploaded sample and sampled vocals play verbatim, gentle sub swell warms the bottom)
[Verse 1]
(16 bars: clean sub bass follows original root notes cleanly while punchy kick reinforces existing downbeats)
(Sparse closed hats keep timing crisp without crowding high frequencies)
[Hook]
(8 bars: sub bass opens slightly deeper with tight snare snap on backbeat, sample still upfront)
[Verse 2]
(16 bars: minimal sub pulse and soft kick hold steady pocket, leaving wide open vocal air)
[Breakdown]
(4 bars: added sub and kick step back cleanly so original upload carries the transition solo)
[Hook]
(8 bars: steady low-end reinforcement returns seamlessly underneath the uploaded hook)
[Outro]
(8 bars: gentle low-end support exits cleanly while original sample finishes naturally)
[End]"""
    ),
    UnifiedStructureItem(
      id = "exp_struct_preserve_late_night_pocket",
      title = "Spacious Late-Night Pocket",
      subtitle = "Minimal finger-snap, soft kick, and warm sub supporting melodic or R&B samples",
      mode = JobType.PRESERVE,
      archetype = StructureArchetype.MINIMAL,
      laneOrTopic = "Trap Soul / Pluggnb",
      isExpandedAddition = true,
      text = """[Session Drummer: Preserve Spacious Late-Night Pocket, sample and sampled vocals untouched]
[Instrumental]
[Intro]
(8 bars: uploaded sample harmonics and vocal textures lead unobstructed in wide stereo space)
[Verse 1]
(16 bars: soft muted kick and round warm sine 808 support underneath, crisp snap on beat 3)
(Delicate spaced hi-hats tick lightly at low volume, preserving sample dynamics)
[Hook]
(8 bars: warm 808 glide settles smoothly beneath sample hook with understated rimshot accent)
[Verse 2]
(16 bars: ultra-clean minimal groove keeps focus glued to original chords and vocals)
[Outro]
(8 bars: snaps and sub step away softly while uploaded sample sustains clean fade)
[End]"""
    ),

    // ==================== ORIGINAL (CREATE): MINIMAL (2) ====================
    UnifiedStructureItem(
      id = "exp_struct_original_sparse_808_pocket",
      title = "Sparse Space & 808 Pocket",
      subtitle = "Hook-first minimal layout maximizing vocal pocket and punchy sub separation",
      mode = JobType.ORIGINAL,
      archetype = StructureArchetype.MINIMAL,
      laneOrTopic = "Hood Trap / Plugg",
      isExpandedAddition = true,
      text = """[Structure: Original Sparse 808 Pocket, wide open vocal space and tight low end]
[Instrumental]
[Intro]
(4 bars: dry hypnotic bell pattern sets tempo cleanly before low end arrives)
[Hook]
(8 bars: deep tuned 808 and sharp dry clap drop immediately with restrained spaced hats)
[Verse 1]
(16 bars: single counter-melody bell steps out; kick, clap, and minimal 808 carry spacious pocket)
[Break]
(2 bars: crisp cymbal crash cue and isolated bell pattern reset the groove)
[Hook]
(8 bars: heavy 808 return with crisp open-hat accent on phrase endings)
[Verse 2]
(16 bars: stripped-back rhythm leaves generous center pocket for effortless cadence)
[Outro]
(8 bars: 808 and hats exit smoothly, dry bell motif concludes cleanly)
[End]"""
    ),
    UnifiedStructureItem(
      id = "exp_struct_original_lofi_tape_loop",
      title = "Minimal Tape-Dust Groove",
      subtitle = "Low-density swung drums, muted upright sub, and mellow Rhodes breathing room",
      mode = JobType.ORIGINAL,
      archetype = StructureArchetype.MINIMAL,
      laneOrTopic = "Jazz Rap / Lo-Fi",
      isExpandedAddition = true,
      text = """[Structure: Original Minimal Tape-Dust Groove, soft transients and laid-back swing]
[Instrumental]
[Intro]
(4 bars: warm Rhodes chord progression floats over subtle analog tape hiss)
[Verse 1]
(16 bars: brushed snare on 2 and 4, soft round acoustic kick, and warm sub bass enter gently)
(Ride cymbal sustains light swung pulse with minimal fills)
[Bridge]
(4 bars: drums step out cleanly; warm jazzy chord turnaround breathes in wide space)
[Verse 2]
(16 bars: muted shaker layer joins brushed groove while Rhodes voices gently shift octave)
[Outro]
(8 bars: bass and kit dissolve softly, leaving warm solo chords to fade cleanly)
[End]"""
    ),

    // ==================== PRESERVE (EXTEND): EXTENDED ARCS (2) ====================
    UnifiedStructureItem(
      id = "exp_struct_preserve_3verse_dj_arc",
      title = "3-Verse DJ Extend Master Arc",
      subtitle = "Full 3-verse / 3-chorus extend map escalating canvas energy gradually under upload",
      mode = JobType.PRESERVE,
      archetype = StructureArchetype.EXTENDED_ARCS,
      laneOrTopic = "Master DJ Extend",
      isExpandedAddition = true,
      text = """[Session Drummer: Preserve 3-Verse DJ Master Arc, sample and sampled vocals untouched]
[Instrumental]
[Intro]
(8 bars: uploaded sample plays solo untouched; bars 7-8 introduce subtle canvas reverse FX lift)
[Verse 1]
(16 bars: foundation canvas kick, crisp clap, and clean 808 support enter gently under sample)
[Chorus 1]
(8 bars: tight canvas groove deepens sub presence while sample remains clear front-and-center)
[Verse 2]
(16 bars: canvas introduces syncopated hi-hat rolls and light shaker pocket underneath sample)
(Bars 9-10: clean 2-bar canvas dropout spotlights original sample phrase solo)
[Chorus 2]
(8 bars: fuller canvas low-end slam and crisp turnaround fills on bar 8)
[Breakdown]
(8 bars: all canvas drums drop out completely; uploaded sample & vocals shine solo)
[Verse 3]
(16 bars: restrained kick and sub tension build steadily across 16 bars beneath upload)
[Chorus 3]
(8 bars: peak canvas drum punch and deepest tuned 808 weight while sample leads intact)
[Outro]
(8 bars: canvas elements step back layer by layer until uploaded sample ends cleanly solo)
[End]"""
    ),
    UnifiedStructureItem(
      id = "exp_struct_preserve_cinema_flip_arc",
      title = "Cinematic Sample Escalation Arc",
      subtitle = "Dynamic quiet-to-thunderous preserve arc with beat breaks and tension bridges",
      mode = JobType.PRESERVE,
      archetype = StructureArchetype.EXTENDED_ARCS,
      laneOrTopic = "Soul / East Coast / Drill",
      isExpandedAddition = true,
      text = """[Session Drummer: Preserve Cinematic Escalation Arc, original audio untouched]
[Instrumental]
[Intro]
(8 bars: uploaded sample plays untouched; gentle sub-harmonic bloom enters in bar 8)
[Verse 1]
(16 bars: understated boom-trap pocket and crisp dry snare anchor the rhythm underneath)
[Pre-Chorus]
(4 bars: canvas hats accelerate subtly with muted tom fill setting up chorus lift)
[Chorus 1]
(8 bars: wide resonant 808 and punchy kick lift hook energy without masking sample mids)
[Verse 2]
(16 bars: intricate hat ghosting and tight bass rhythm keep momentum agile)
[Bridge]
(8 bars: drums cut completely for 4 bars, followed by rising filtered snare crescendo)
[Drop]
(8 bars: heaviest canvas impact of the session, alternating full bounce and half-time pocket)
[Outro]
(8 bars: all canvas percussion strips down, returning focus to pure original upload tail)
[End]"""
    ),

    // ==================== ORIGINAL (CREATE): EXTENDED ARCS (2) ====================
    UnifiedStructureItem(
      id = "exp_struct_original_cinema_3act",
      title = "Cinematic 3-Act Producer Arc",
      subtitle = "Evolving orchestral-trap narrative moving from intimate keys to peak full-width finale",
      mode = JobType.ORIGINAL,
      archetype = StructureArchetype.EXTENDED_ARCS,
      laneOrTopic = "Cinematic / Gospel Trap",
      isExpandedAddition = true,
      text = """[Structure: Original Cinematic 3-Act Arc, evolving dynamics and dynamic drops]
[Instrumental]
[Intro]
(8 bars: haunting minor piano motif and warm ambient pad establish wide cinematic atmosphere)
[Verse 1]
(16 bars: crisp tight drums and warm sub-bass enter with measured restraint)
(Bars 15-16: subtle snare roll and rising texture sweep into first chorus)
[Chorus 1]
(8 bars: full trap hi-hat momentum, wide chord stacks, and resonant tuned 808 drop)
[Verse 2]
(16 bars: percussion switches groove nuance with syncopated rimshot and sparse open hats)
[Bridge]
(8 bars: drum bus drops out completely; soaring strings and chord modulation swell to tension peak)
[Pre-Drop]
(2 bars: rapid 32nd hi-hat climb into single-beat stop-time air)
[Chorus 2]
(8 bars: explosive full-width drop combining brass weight, rolling hats, and deep sub slides)
[Outro]
(8 bars: drums disassemble cleanly, returning to solitary minor piano motif and soft reverb fade)
[End]"""
    ),
    UnifiedStructureItem(
      id = "exp_struct_original_progressive_beat_tape",
      title = "Beat-Tape Switch & Finale Arc",
      subtitle = "Full 3-verse original layout featuring a rhythmic pocket switch before the closing hook",
      mode = JobType.ORIGINAL,
      archetype = StructureArchetype.EXTENDED_ARCS,
      laneOrTopic = "Boom Trap / Detroit / Hybrid",
      isExpandedAddition = true,
      text = """[Structure: Original Beat-Tape Switch Arc, progressive drums and mid-song pocket shift]
[Instrumental]
[Intro]
(8 bars: core chord progression filters open gradually into punchy drum fill turnaround)
[Verse 1]
(16 bars: tight swung pocket with snapping snare and clean sub groove)
[Hook]
(8 bars: full drum and bass lift with bright counter-melody top layer)
[Verse 2]
(16 bars: beat strips to kick, rim, and bass pulse with agile percussion accents)
[Bridge]
(8 bars: tempo feel pivots into half-time tension with filtered synth arps and heavy kick)
[Verse 3]
(16 bars: full energy hybrid groove blends swung snare with crisp double-time trap hats)
[Hook]
(8 bars: widest drum-and-808 finale locking every melodic motif together)
[Outro]
(8 bars: tape-slow fade strips drums away, leaving warm chord tail to close)
[End]"""
    )
  )

  private data class LaneDualSpec(
    val lane: String,
    val family: String,
    val tempo: String,
    val pocketDrums: String,
    val pocketBass: String,
    val pocketTexture: String,
    val bounceDrums: String,
    val bounceBass: String,
    val bounceTexture: String
  )

  private val ALL_41_LANE_SPECS: List<LaneDualSpec> = listOf(
    LaneDualSpec("Trap", "Trap Core", "130-150 BPM", "crisp clap on beat 3, rolling hi-hat triplets and 32nds", "long tuned 808 as kick and bass in one", "dark minor bells and spacious midrange", "punchy half-time snare, sharp open-hat accents, tight fills", "sliding root-note 808 tails", "atmospheric pad shimmer and crisp transients"),
    LaneDualSpec("Chiraq drill", "Drill & UK", "132-148 BPM", "aggressive hard snare on beat 3, rapid staggered hi-hats", "punchy short-decay 808 pattern", "stark ominous piano and cold bell hits", "driving double-kick bursts and relentless drill hat rolls", "deep aggressive sub weight", "cinematic dark strings and razor-sharp mix"),
    LaneDualSpec("UK drill", "Drill & UK", "136-146 BPM", "syncopated snare on 3 with crisp ghost-rim accents", "long pitch-gliding sliding 808 bass", "chilling minor piano chords and icy pads", "triplet hi-hat stutters, reverse cymbal builds, tight perc rolls", "octave-jump sliding 808", "clean wide stereo width with tight low mids"),
    LaneDualSpec("NY drill", "Drill & UK", "138-152 BPM", "punchy hard snare, crisp syncopated percussion, rapid hat stutters", "heavy sliding 808 glides", "flipped soulful chop feel over dark tension", "aggressive stomp kicks and tight bounce turnarounds", "chest-thumping sub glides", "raw street punch and crisp top end"),
    LaneDualSpec("Boom bap", "Boom Bap & Jazz", "85-96 BPM", "snapping dry snare on 2 and 4, dusty swung kick break", "warm rounded analog bassline", "vinyl warmth and soulful chopped textures", "humanized 58% MPC swing, open hi-hat upbeat accents, brush fills", "deep melodic upright sub", "classic SP-1200 punch and warm tape glue"),
    LaneDualSpec("Boom bap revival / conscious", "Boom Bap & Jazz", "82-95 BPM", "organic swung drums with crisp dry rimshots", "warm deep analog sub bass", "rich dusty electric piano and subtle horn swells", "live-feeling ghost snares, tight hi-hat swing, clean room air", "melodic upright-style bass pocket", "warm tape saturation and generous breathing room"),
    LaneDualSpec("Detroit trap", "Trap Core", "142-168 BPM", "frantic offbeat claps ahead of the grid, fast laser snares", "urgent bending 808 bassline", "eerie minor piano arpeggios and crisp stabs", "double-time percussion clicks, snappy kicks, tight stop-time cuts", "punchy octave-bending 808 hits", "raw upfront mix with relentless forward drive"),
    LaneDualSpec("West Coast / G-funk", "Regional Bounce", "88-102 BPM", "heavy thumping kick on 1, fat handclaps layered on snare 2 and 4", "thick warm melodic sine-wave sub", "high portamento sine whistle and laid-back funk keys", "relaxed California swing, crisp finger snaps, steady shakers", "deep rolling bass groove", "sun-drenched wide analog warmth"),
    LaneDualSpec("Memphis phonk / dark trap", "Phonk & Rage", "120-145 BPM", "gritty lo-fi programmed kick, crisp cowbell rhythm, triplet hats", "saturated distorted 808 slam", "cassette tape hiss and eerie dark bells", "half-time snapping snare, relentless cowbell counter-groove", "heavy overdriven trunk 808", "dark underground tape texture"),
    LaneDualSpec("Gospel trap", "Soul & Gospel", "124-146 BPM", "jubilant trap hats, uplifting handclap builds, crisp snare on 3", "warm triumphant tuned 808 sub", "rich B3 Hammond organ swells and choir chord stacks", "dynamic snare rolls into celebratory drops, tight kick punch", "deep melodic 808 anchoring chord roots", "sanctuary reverb warmth with bright modern clarity"),
    LaneDualSpec("Cloud rap / dreamo", "Soul & Gospel", "114-136 BPM", "whisper-soft trap hats, submerged low-pass snare, gentle kick", "deep slow-attack sine 808", "reverb-drenched ambient synth washes", "spacious delayed claps, airy hat sprinkles, dreamy rhythm", "smooth sustained sub wave", "lush dreamy stereo haze and gentle sidechain breathing"),
    LaneDualSpec("Trap soul", "Soul & Gospel", "96-124 BPM", "laid-back crisp trap hi-hats, sensual finger snaps, warm kick", "round melodic 808 ducking smoothly", "filtered Rhodes chords and nocturnal R&B pads", "intimate ghost-hat patterns, crisp snare on 3, clean breaks", "deep velvet sub bass", "silky late-night atmosphere with ample midrange pocket"),
    LaneDualSpec("Jersey club rap", "Regional Bounce", "136-150 BPM", "signature 5-beat kick pattern, crisp claps, bed-squeak accents", "punchy quick-decay 808 thumps", "energetic rhythmic chop stabs and bright percussion", "fast triplet kick breaks, tight stop-time cutouts, sharp snaps", "bouncing club sub hits", "high-octane dance floor momentum"),
    LaneDualSpec("Plugg", "Trap Core", "128-146 BPM", "sparse crisp hi-hats, dry crash on beat 1, snappy thin snare", "short punchy Zaytoven-style 808 hits", "bubbly dreamy bell melody and soft flute accents", "bouncy understated clap groove, clean open pocket", "melodic short-release 808", "airy minimal mix with crystal top-end clarity"),
    LaneDualSpec("Pluggnb", "Soul & Gospel", "122-144 BPM", "smooth R&B-trap hi-hat rolls, delicate snaps, gentle kick", "bouncy melodic root-note 808", "lush jazzy 7th and 9th electric-piano chords", "fast crisp hat flicks, shimmering chime accents, soft crash", "warm round 808 glides", "romantic glossy haze with crisp low-end control"),
    LaneDualSpec("Rage", "Phonk & Rage", "138-160 BPM", "relentless loud trap drums, hard-hitting clipped kick, fast hats", "intentional hard-clipped distorted 808 wall", "wide detuned supersaw synth leads and bright digital arps", "energetic short repetitive drop loops, punchy snare slam", "blown-out futuristic 808 weight", "hyper-wide modern distortion edge"),
    LaneDualSpec("Horrorcore", "Phonk & Rage", "105-138 BPM", "hard-clipped cinematic drum hits, eerie cavernous cuts, crisp hats", "deep ominous drone 808 tail", "detuned music-box chimes and gothic string swells", "slow menacing half-time snare, sparse aggressive fills", "heavy sub-bass pressure hits", "dark theatrical tension with sharp transients"),
    LaneDualSpec("Soul-sample hip-hop", "Soul & Gospel", "84-98 BPM", "swung MPC drum break, hard snapping snare on 2 and 4", "warm upright-style sub bass", "chopped soul warmth and gentle vinyl crackle", "humanized rimshot groove, subtle shaker swing, clean drops", "deep melodic bassline lock", "golden-era analog warmth and spacious punch"),
    LaneDualSpec("Down South / Southern trap", "Trap Core", "124-146 BPM", "heavy half-time bounce, loud rimshot, wide rolling hi-hats", "trunk-rattling long-decay 808", "bold synth brass stabs and chant-ready hook energy", "stacked layered claps, dramatic snare builds, heavy drops", "booming sustained southern 808", "massive stadium-sized low-end weight"),
    LaneDualSpec("East Coast", "Boom Bap & Jazz", "86-100 BPM", "hard snapping snare on 2 and 4, steady 8th hi-hats, punchy kick", "gritty sampled-style round bass", "dusty jazz and street-level chord chops", "crisp boom-bap fill turnarounds, raw dry drum bus", "solid sub-bass anchor", "winter-cold NY punch and raw analog grit"),
    LaneDualSpec("Jazz rap / lo-fi", "Boom Bap & Jazz", "74-92 BPM", "dusty swung drums, soft transient brush fills, gentle kick", "warm upright double-bass tone", "mellow jazz Rhodes chords and tape crackle", "laid-back off-grid swing, soft ride cymbal, subtle snaps", "rounded gentle sub support", "intimate late-night vinyl warmth"),
    LaneDualSpec("Milwaukee low-end", "Regional Bounce", "94-112 BPM", "clap-heavy backbeat, bouncy midwest kicks, sparse crisp hats", "short punchy 808 stabs", "piano-led dance bounce and bright chord hits", "stacked handclap builds, rhythmic kick stutters, sharp snaps", "snappy bouncing sub accents", "high-energy danceable street clarity"),
    LaneDualSpec("DMV crank", "Regional Bounce", "96-116 BPM", "go-go inspired conga bounce, heavy punchy kick, sharp snare", "short tight 808 hits", "call-response percussion and rhythmic brass hits", "relentless crank tom fills, crisp cowbell accents, hard claps", "punchy bass-kick lock", "live pocket bounce with tight drum separation"),
    LaneDualSpec("Jerk", "Regional Bounce", "90-108 BPM", "pin-drop kick pattern, sharp clap and finger-snap accents", "tight short-release 808 bounce", "playful minimal synth stabs and rhythmic chimes", "choppy stop-and-go drum breaks, snappy rimshots", "clean melodic sub stabs", "airy stripped-back dance bounce"),
    LaneDualSpec("NY sample drill", "Drill & UK", "136-150 BPM", "punchy syncopated drill snare, crisp tight hi-hat triplets", "sliding 808 glides beneath sample", "pitched soulful chop energy with hard drill momentum", "stuttering hat bursts, sharp rim cuts, driving kick", "heavy gliding 808 bassline", "razor-clean separation around vocal chops"),
    LaneDualSpec("Afro-trap", "Slab & Global", "102-122 BPM", "djembe and shaker polyrhythm locked over crisp trap hats", "warm melodic 808 bass support", "bright plucked Afro percussion and warm chord pads", "rolling log-drum touches, crisp clap groove, agile kicks", "syncopated sub bounce", "infectious global rhythm with warm clarity"),
    LaneDualSpec("Hood trap", "Trap Core", "130-148 BPM", "raw sparse trap pocket, half-time snare on 3, crisp clap", "heavy long-sustain 808", "dark minimal piano notes and spacious street tension", "stark delayed hat triplets, punchy kick knocks, clean space", "deep trunk-weight 808", "uncluttered raw mix with maximum sub impact"),
    LaneDualSpec("Detroit scam-rap pocket", "Trap Core", "152-172 BPM", "frantic offbeat hats and crisp claps pushed ahead of the beat", "sparse octave-bending 808", "tense urgent minor piano loops", "rapid-fire percussive clicks, rushed snare turnarounds", "quick punchy bending sub", "sleek hyper-urgent midwest energy"),
    LaneDualSpec("Florida fast", "Trap Core", "146-168 BPM", "rapid hi-hat runs, hard double-kick bursts, sharp snare", "short punchy 808 stabs", "bright electric synth stabs and high-energy leads", "sprint-tempo claps, tight turnaround drum rolls", "aggressive punching sub hits", "explosive fast-paced street bounce"),
    LaneDualSpec("Texas slab", "Slab & Global", "68-86 BPM", "slow heavy laid-back snare behind the beat, sparse hats", "massive slow trunk sub weight", "warm southern soul keys and syrupy guitar swells", "dragged heavy kicks, unhurried clap echoes, deep pocket", "wide sustained low-frequency sub", "rich syrupy Houston trunk depth"),
    LaneDualSpec("Chopped & screwed", "Slab & Global", "62-78 BPM", "slowed dragged drum groove, stutter-chop beat repeats", "deep slowed resonant 808 rumble", "wide echo tails and warm pitched-down chord haze", "syrupy swing turnarounds, delayed snare hits", "long heavy slowed sub", "hypnotic wide stereo syrup atmosphere"),
    LaneDualSpec("Drift phonk", "Phonk & Rage", "122-144 BPM", "crisp cowbell melody as lead rhythm, fast triplet hats, hard kick", "distorted saturated sliding 808", "gritty cassette hiss and moody dark atmosphere", "relentless driving snare, sharp cowbell counter-patterns", "overdriven aggressive 808 glide", "high-velocity underground phonk punch"),
    LaneDualSpec("Dark trap", "Trap Core", "126-144 BPM", "sparse menacing pocket, slow deliberate hat rolls, crisp snare", "heavy distorted 808 impact", "dark atmospheric pads and haunting bell tension", "wide space between hits, subtle shaker textures", "deep sustained sub rumble", "moody nocturnal stereo depth"),
    LaneDualSpec("Boom trap", "Boom Bap & Jazz", "86-104 BPM", "swung break chops paired with crisp un-swung trap hat rolls", "modern rolling 808 sub", "warm dusty sample texture over crisp modern drums", "snapping snare on 2 and 4 with hybrid triplet fills", "deep hybrid 808 glide", "classic grit fused with modern sub punch"),
    LaneDualSpec("Afro-drill", "Drill & UK", "134-148 BPM", "tight drill hats paired with syncopated Afro log-drum percussion", "sliding 808 pitch glides", "dark atmospheric chords with rhythmic shakers", "rolling djembe fills, crisp drill snare on 3", "deep gliding sub + log drum", "sleek cross-continental dark bounce"),
    LaneDualSpec("Latin trap", "Slab & Global", "86-100 BPM", "dembow tresillo 3-3-2 syncopation beneath rolling trap hats", "heavy round tuned 808", "warm Latin guitar plucks and atmospheric chords", "dancing snare-and-rim bounce, crisp percussion fills", "deep sliding sub groove", "warm hypnotic dance pull"),
    LaneDualSpec("Amapiano hip-hop", "Slab & Global", "108-118 BPM", "crisp rolling shaker pocket paired with hip-hop kick and snare", "resonant log-drum bass anchor", "warm jazzy keys and smooth atmospheric chords", "syncopated percussion taps, clean snare lifts, bouncy kicks", "melodic log-drum sub runs", "warm rolling South African groove"),
    LaneDualSpec("Grime", "Drill & UK", "136-144 BPM", "syncopated UK garage-style drums, sharp snappy hi-hats", "sparse gritty square-wave sub stabs", "icy sharp synth stabs with open midrange clarity", "rapid 140 BPM skippy snare patterns, crisp rim cuts", "heavy square bass accents", "lean confrontational UK low-end punch"),
    LaneDualSpec("New Orleans bounce", "Regional Bounce", "96-112 BPM", "fast signature breakbeat, relentless shaker and crisp snare", "heavy bouncing 808 sub drops", "energetic call-response brass stabs and party percussion", "tight triggaman break edits, snappy kick bursts", "punchy sub drop accents", "infectious high-energy bounce clarity"),
    LaneDualSpec("Digicore / glitch trap", "Phonk & Rage", "140-164 BPM", "glitched micro-edited trap kicks, stuttering crisp hi-hats", "bitcrushed heavy 808 impact", "sparkling hyperpop chiptune arps and bright synths", "stutter-edited snare fills, dynamic stop-time cuts", "distorted sub drops", "maximalist crisp digital shimmer"),
    LaneDualSpec("Tread", "Phonk & Rage", "174-192 BPM", "ultra-fast relentless chopped break runs, snappy lo-fi kick and snare", "deep pulsing sub bassline", "icy futuristic synth bells and tense minimal pads", "relentless high-velocity percussion, crisp abrupt breaks", "driving sub-octave pulse", "cold hyper-fast Philadelphia club edge")
  )

  val EXPANDED_STYLE_PROMPTS: List<UnifiedStyleBankItem> = ALL_41_LANE_SPECS.flatMapIndexed { idx, spec ->
    val slug = spec.lane.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

    val origA = buildOriginalPrompt(
      lane = spec.lane,
      tempo = spec.tempo,
      drums = spec.pocketDrums,
      bass = spec.pocketBass,
      texture = spec.pocketTexture,
      angle = "hook-first pocket, crisp headroom"
    )
    val presA = buildPreservePrompt(
      lane = spec.lane,
      tempo = spec.tempo,
      drums = spec.pocketDrums,
      bass = spec.pocketBass,
      angle = "underneath only, clean midrange air"
    )

    val origB = buildOriginalPrompt(
      lane = spec.lane,
      tempo = spec.tempo,
      drums = spec.bounceDrums,
      bass = spec.bounceBass,
      texture = spec.bounceTexture,
      angle = "dynamic verse-to-chorus lift, tight low-end control"
    )
    val presB = buildPreservePrompt(
      lane = spec.lane,
      tempo = spec.tempo,
      drums = spec.bounceDrums,
      bass = spec.bounceBass,
      angle = "canvas percussion spice underneath only, sample leads cleanly"
    )

    listOf(
      UnifiedStyleBankItem(
        id = "exp_style_${idx + 1}_${slug}_a",
        legacyId = null,
        trackNumber = 4,
        trackBadge = "Dual-Mode · Expand",
        subgenre = spec.lane,
        family = spec.family,
        focusLabel = "Pocket & 808",
        originalText = origA,
        preserveText = presA,
        isExpandedAddition = true,
        isDualMode = true
      ),
      UnifiedStyleBankItem(
        id = "exp_style_${idx + 1}_${slug}_b",
        legacyId = null,
        trackNumber = 4,
        trackBadge = "Dual-Mode · Expand",
        subgenre = spec.lane,
        family = spec.family,
        focusLabel = "Bounce & Lift",
        originalText = origB,
        preserveText = presB,
        isExpandedAddition = true,
        isDualMode = true
      )
    )
  }

  private fun buildOriginalPrompt(
    lane: String,
    tempo: String,
    drums: String,
    bass: String,
    texture: String,
    angle: String
  ): String {
    val raw = "$lane instrumental, $tempo pocket, $drums, $bass, $texture, $angle."
    return cleanPromptForLimit(raw, STYLE_LIMIT)
  }

  private fun buildPreservePrompt(
    lane: String,
    tempo: String,
    drums: String,
    bass: String,
    angle: String
  ): String {
    val body = "Add $lane canvas drums ($drums) and $bass at $tempo underneath only, $angle."
    val full = "$LOCK_LINE. $body"
    return cleanPreservePromptForLimit(full, STYLE_LIMIT)
  }

  fun adaptPromptForMode(rawPrompt: String, jobType: JobType): String {
    val clean = SunoComplianceAuditor.stripArtistNames(rawPrompt.trim())
    return if (jobType == JobType.PRESERVE) {
      if (clean.contains(LOCK_LINE)) {
        cleanPreservePromptForLimit(clean, STYLE_LIMIT)
      } else {
        cleanPreservePromptForLimit("$LOCK_LINE. $clean", STYLE_LIMIT)
      }
    } else {
      val strippedLock = clean
        .replace("$LOCK_LINE.", "")
        .replace(LOCK_LINE, "")
        .trimStart(' ', '.', ',')
      cleanPromptForLimit(strippedLock.ifBlank { clean }, STYLE_LIMIT)
    }
  }

  private fun cleanPromptForLimit(raw: String, maxChars: Int): String {
    val noArtists = SunoComplianceAuditor.stripArtistNames(raw)
    return if (noArtists.length <= maxChars) noArtists else noArtists.take(maxChars).trimEnd()
  }

  private fun cleanPreservePromptForLimit(raw: String, maxChars: Int): String {
    val noArtists = SunoComplianceAuditor.stripArtistNames(raw)
    if (noArtists.length <= maxChars) return noArtists
    val body = noArtists
      .replace("$LOCK_LINE. ", "")
      .replace(LOCK_LINE, "")
      .trimStart(' ', '.', ',')
    val prefix = "$LOCK_LINE. "
    val budget = (maxChars - prefix.length).coerceAtLeast(0)
    val cut = if (body.length <= budget) body else body.substring(0, budget).substringBeforeLast(' ', body.take(budget))
    return if (cut.isBlank()) LOCK_LINE else "$prefix$cut"
  }

  fun fromLegacyLyricsTemplate(tpl: LyricsTemplate): UnifiedStructureItem {
    val mode = JobType.fromString(tpl.applicability)
    val modeLabel = if (mode == JobType.PRESERVE) "Preserve" else "Original"
    return UnifiedStructureItem(
      id = "bank_struct_${tpl.id}_${tpl.variant}",
      title = "${tpl.topic} ($modeLabel)",
      subtitle = "Classic Bank Variant ${tpl.variant} · ${tpl.chars}c arrangement",
      mode = mode,
      archetype = StructureArchetype.BANK_ORIGINALS,
      laneOrTopic = tpl.topic,
      text = tpl.text,
      isExpandedAddition = false
    )
  }

  fun fromLegacyStylePrompt(sp: StylePrompt, resolveFamily: (String) -> String): UnifiedStyleBankItem {
    val badge = when (sp.track) {
      1 -> "Track 1 · Original"
      2 -> "Track 2 · Preserve"
      else -> "Track 3 · Universal"
    }
    val preserveVersion = if (sp.text.contains(LOCK_LINE)) {
      sp.text.take(STYLE_LIMIT)
    } else {
      cleanPreservePromptForLimit("$LOCK_LINE. ${sp.text}", STYLE_LIMIT)
    }
    return UnifiedStyleBankItem(
      id = "bank_style_${sp.id}",
      legacyId = sp.id,
      trackNumber = sp.track,
      trackBadge = badge,
      subgenre = sp.subgenre,
      family = resolveFamily(sp.subgenre),
      focusLabel = if (sp.track == 3) "Universal" else if (sp.track == 2) "Preserve" else "Original",
      originalText = sp.text.take(STYLE_LIMIT),
      preserveText = preserveVersion,
      isExpandedAddition = false,
      isDualMode = sp.track == 3,
      legacyPrompt = sp
    )
  }
}
