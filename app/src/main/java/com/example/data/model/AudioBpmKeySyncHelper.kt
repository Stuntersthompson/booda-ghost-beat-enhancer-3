package com.example.data.model

data class AudioSyncResult(
  val nextStylePrompt: String,
  val nextSimplePrompt: String,
  val syncedBpm: Int?,
  val syncedKey: String?,
  val summary: String
)

data class AudioSyncUndoSnapshot(
  val previousStylePrompt: String,
  val previousSimplePrompt: String,
  val previousLyricsMap: String,
  val previousSyncedBpm: Int?,
  val previousSyncedKey: String?,
  val summary: String
)

/**
 * Pure helper syncing detected audio BPM & musical key cleanly into Build Style Prompt,
 * Simple Composer, and Track Sequencer without breaking Suno limits or Preserve Lock Line.
 */
object AudioBpmKeySyncHelper {

  private val bpmRegex = Regex("""\b\d{2,3}\s*BPM\b""", RegexOption.IGNORE_CASE)
  private val keyRegex = Regex(
    """\b(?:[A-G](?:#|b)?)\s+(?:major|minor)\b""",
    RegexOption.IGNORE_CASE
  )

  fun syncIntoPrompts(
    currentStylePrompt: String,
    currentSimplePrompt: String,
    jobType: JobType,
    bpm: Int?,
    keyName: String?,
    activeLane: String
  ): AudioSyncResult {
    val cleanBpm = bpm?.takeIf { it in 40..240 }
    val cleanKey = keyName?.trim()
      ?.takeIf { it.isNotEmpty() && !it.equals("Unread", ignoreCase = true) }

    val syncBadge = buildList {
      if (cleanBpm != null) add("$cleanBpm BPM")
      if (cleanKey != null) add(cleanKey)
    }.joinToString(", ")

    if (syncBadge.isEmpty()) {
      return AudioSyncResult(
        nextStylePrompt = currentStylePrompt,
        nextSimplePrompt = currentSimplePrompt,
        syncedBpm = null,
        syncedKey = null,
        summary = "No measured BPM or Key available to sync"
      )
    }

    val updatedStyle = injectBadgeIntoStyle(
      rawStyle = currentStylePrompt,
      badge = syncBadge,
      jobType = jobType,
      activeLane = activeLane
    )

    val updatedSimple = injectBadgeIntoSimple(
      rawSimple = currentSimplePrompt,
      badge = syncBadge,
      jobType = jobType,
      fallbackStyle = updatedStyle
    )

    return AudioSyncResult(
      nextStylePrompt = updatedStyle,
      nextSimplePrompt = updatedSimple,
      syncedBpm = cleanBpm,
      syncedKey = cleanKey,
      summary = "Synced $syncBadge to Sequencer & Style"
    )
  }

  private fun stripExistingTempoAndKey(raw: String): String {
    return raw
      .replace(bpmRegex, "")
      .replace(keyRegex, "")
      .replace(Regex("\\s*,\\s*,+"), ", ")
      .replace(Regex(",\\s*\\."), ".")
      .replace(Regex("\\s{2,}"), " ")
      .trim()
      .trim(',', ' ')
  }

  private fun injectBadgeIntoStyle(
    rawStyle: String,
    badge: String,
    jobType: JobType,
    activeLane: String
  ): String {
    val artistFree = SunoComplianceAuditor.stripArtistNames(rawStyle)
    val withoutLock = artistFree
      .replace("$LOCK_LINE. ", "")
      .replace(LOCK_LINE, "")
      .trim()
    val cleanedBody = stripExistingTempoAndKey(withoutLock)
      .ifBlank { "$activeLane instrumental pocket" }

    val mergedBody = "$badge, $cleanedBody"
      .replace(Regex(",\\s*,"), ",")
      .trim()

    return if (jobType == JobType.PRESERVE) {
      val prefix = "$LOCK_LINE. "
      val budget = (STYLE_LIMIT - prefix.length).coerceAtLeast(0)
      val clipped = mergedBody.take(budget).trimEnd(',', ' ')
      if (clipped.isBlank()) LOCK_LINE else "$prefix$clipped"
    } else {
      mergedBody.take(STYLE_LIMIT).trimEnd(',', ' ')
    }
  }

  private fun injectBadgeIntoSimple(
    rawSimple: String,
    badge: String,
    jobType: JobType,
    fallbackStyle: String
  ): String {
    val lines = rawSimple.lines()
    if (lines.isEmpty() || rawSimple.isBlank()) {
      return """$fallbackStyle
[Instrumental]
[Intro] (groove enters)
[Verse 1] (main pocket)
[Chorus 1] (full hook energy)
[Outro] (clean finish)
[End]""".take(SIMPLE_WORKING_LIMIT)
    }

    val firstLine = lines.first()
    val updatedHeader = injectBadgeIntoStyle(
      rawStyle = firstLine,
      badge = badge,
      jobType = jobType,
      activeLane = "Trap"
    )
    val rest = lines.drop(1).joinToString("\n")
    val combined = if (rest.isBlank()) updatedHeader else "$updatedHeader\n$rest"
    return combined.take(SIMPLE_WORKING_LIMIT)
  }
}
