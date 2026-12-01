package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PromptExportFormat(
  val label: String,
  val subtitle: String
) {
  SUNO_READY(
    label = "Suno-Ready Sections",
    subtitle = "Clean paste blocks for Style, Exclude & Lyrics"
  ),
  FULL_SESSION(
    label = "Full Session Sheet",
    subtitle = "Adds Lane, Route, Sliders, BPM/Key & Budgets"
  )
}

enum class PromptExportSource(val label: String) {
  BUILD_BOXES("Build Boxes"),
  SIMPLE_COMPOSER("Simple Composer")
}

data class PromptExportSnapshot(
  val jobType: JobType,
  val activeLane: String,
  val stylePrompt: String,
  val excludeText: String,
  val lyricsMap: String,
  val simplePrompt: String,
  val variety: Int,
  val weirdness: Int,
  val styleInfluence: Int,
  val audioInfluence: Int,
  val measuredBpm: Int? = null,
  val measuredKey: String? = null
)

/**
 * Pure JVM-testable formatter and filename builder for exporting finalized Suno v6 prompts as .txt
 * documents and clipboard bundles.
 */
object SunoPromptExportFormatter {

  fun defaultTimestampLabel(nowMs: Long = System.currentTimeMillis()): String {
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(nowMs))
  }

  fun formatDocument(
    snapshot: PromptExportSnapshot,
    source: PromptExportSource,
    format: PromptExportFormat,
    generatedAtLabel: String = defaultTimestampLabel()
  ): String {
    val body = when (source) {
      PromptExportSource.BUILD_BOXES -> buildSunoReadyBody(snapshot)
      PromptExportSource.SIMPLE_COMPOSER -> buildSimpleReadyBody(snapshot)
    }

    if (format == PromptExportFormat.SUNO_READY) {
      return body
    }

    val isPreserve = snapshot.jobType == JobType.PRESERVE
    val routeLabel = if (isPreserve) {
      "PRESERVE (Extend / Upload Leading)"
    } else {
      "ORIGINAL (Create / Standard Instrumental)"
    }
    val bpmLabel = snapshot.measuredBpm?.let { "$it BPM" } ?: "UNREAD"
    val keyLabel = snapshot.measuredKey?.takeIf { it.isNotBlank() && !it.equals("Unread", ignoreCase = true) } ?: "UNREAD"

    val audit = SunoComplianceAuditor.audit(
      jobType = snapshot.jobType,
      stylePrompt = snapshot.stylePrompt,
      lyricsMap = snapshot.lyricsMap,
      excludeText = snapshot.excludeText,
      variety = snapshot.variety,
      audioInfluence = snapshot.audioInfluence
    )
    val complianceLine = if (audit.allPassed && audit.noArtistNames) {
      "PASS (${audit.passedCount}/${audit.totalCount} · 0 Artist Names)"
    } else {
      val artistInfo = if (audit.detectedArtistNames.isNotEmpty()) {
        " · Artist hits: ${audit.detectedArtistNames.joinToString(", ")}"
      } else {
        ""
      }
      "NEEDS FIX (${audit.passedCount}/${audit.totalCount}$artistInfo)"
    }

    val budgetLine = when (source) {
      PromptExportSource.BUILD_BOXES ->
        "Style ${snapshot.stylePrompt.length}/$STYLE_LIMIT · Exclude ${snapshot.excludeText.length}/$EXCLUDE_LIMIT · Lyrics ${snapshot.lyricsMap.length}/$LYRICS_LIMIT"
      PromptExportSource.SIMPLE_COMPOSER ->
        "Simple Header ${extractSimpleStyleHeader(snapshot.simplePrompt).length}/$STYLE_LIMIT · Total ${snapshot.simplePrompt.length}/$SIMPLE_WORKING_LIMIT"
    }

    return buildString {
      appendLine("=== BOODA BEAT ENHANCER · SUNO V6 PROMPT SHEET ===")
      appendLine("Exported: $generatedAtLabel")
      appendLine("Source: ${source.label}")
      appendLine("Route: $routeLabel")
      appendLine("Model: Model v6")
      appendLine("Active Lane: ${snapshot.activeLane.ifBlank { "Trap" }}")
      appendLine("Measured Audio: $bpmLabel · $keyLabel")
      appendLine(
        "Sliders: Variety ${snapshot.variety} | Weirdness ${snapshot.weirdness} | Style Influence ${snapshot.styleInfluence} | Audio Influence ${snapshot.audioInfluence}"
      )
      appendLine("Character Budgets: $budgetLine")
      appendLine("Suno v6 Compliance: $complianceLine")
      appendLine("====================================================")
      appendLine()
      append(body)
    }
  }

  private fun buildSunoReadyBody(snapshot: PromptExportSnapshot): String {
    return buildString {
      appendLine("[STYLE OF MUSIC]")
      appendLine(snapshot.stylePrompt.trim())
      appendLine()
      appendLine("[EXCLUDE STYLES]")
      appendLine(snapshot.excludeText.trim())
      appendLine()
      appendLine("[LYRICS / STRUCTURE MAP]")
      append(snapshot.lyricsMap.trim())
    }
  }

  private fun buildSimpleReadyBody(snapshot: PromptExportSnapshot): String {
    return buildString {
      appendLine("[SIMPLE ALL-IN-ONE PROMPT]")
      append(snapshot.simplePrompt.trim())
    }
  }

  fun extractSimpleStyleHeader(simplePrompt: String): String {
    if (simplePrompt.isBlank()) return ""
    val normalized = simplePrompt.replace("\r\n", "\n").trim()
    val markers = listOf("\n\n[", "\n[Instrumental]", "[Instrumental]")
    var splitIdx = -1
    for (marker in markers) {
      val idx = normalized.indexOf(marker, ignoreCase = true)
      if (idx >= 0 && (splitIdx == -1 || idx < splitIdx)) {
        splitIdx = idx
      }
    }
    val header = if (splitIdx > 0) {
      normalized.substring(0, splitIdx).trim()
    } else if (splitIdx == 0) {
      ""
    } else {
      normalized.lineSequence().firstOrNull()?.trim().orEmpty()
    }
    return header.take(STYLE_LIMIT)
  }

  fun buildSafeFilename(
    activeLane: String,
    jobType: JobType,
    measuredBpm: Int?,
    source: PromptExportSource = PromptExportSource.BUILD_BOXES
  ): String {
    val slug = activeLane
      .lowercase(Locale.US)
      .replace(Regex("[^a-z0-9]+"), "_")
      .trim('_')
      .take(28)
      .ifBlank { "suno_v6_beat" }
    val bpmSegment = measuredBpm?.takeIf { it in 40..240 }?.let { "_${it}bpm" } ?: ""
    val modeSegment = if (jobType == JobType.PRESERVE) "preserve" else "create"
    val sourceSegment = if (source == PromptExportSource.SIMPLE_COMPOSER) "_simple" else ""
    return "${slug}${bpmSegment}_${modeSegment}${sourceSegment}.txt"
  }

  fun ensureTxtExtension(rawName: String, fallback: String): String {
    val cleaned = rawName
      .trim()
      .replace(Regex("""[/\\:*?"<>|]+"""), "_")
      .replace(Regex("\\s+"), "_")
      .trim('_')
    val base = cleaned.ifBlank { fallback }
    val withoutExt = if (base.endsWith(".txt", ignoreCase = true)) {
      base.dropLast(4).trimEnd('_', '.')
    } else {
      base
    }
    val safeStem = withoutExt.ifBlank { fallback.removeSuffix(".txt") }
    return "$safeStem.txt"
  }
}
