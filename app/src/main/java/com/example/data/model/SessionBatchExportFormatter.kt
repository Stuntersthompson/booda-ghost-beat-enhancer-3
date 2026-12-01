package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Formats one or multiple saved PromptSessionEntity items into a structured Suno v6 batch bundle
 * for SAF .txt export or Android quick-share sheets.
 */
object SessionBatchExportFormatter {

  fun buildBatchFilename(sessionCount: Int): String {
    val safeCount = sessionCount.coerceAtLeast(1)
    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    return if (safeCount == 1) {
      "booda_session_$stamp.txt"
    } else {
      "booda_sessions_batch_${safeCount}_$stamp.txt"
    }
  }

  fun buildSingleShareText(session: PromptSessionEntity): String {
    val mode = session.resolveJobType()
    val modeLabel = if (mode == JobType.PRESERVE) "Preserve (Extend)" else "Original (Create)"
    val bpmPart = session.bpmHint.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
    return buildString {
      appendLine("=== BOODA BEAT ENHANCER · SUNO V6 SESSION ===")
      appendLine("Title: ${session.resolveDisplayTitle()}")
      appendLine("Lane: ${session.activeLane} · Mode: $modeLabel$bpmPart")
      appendLine(
        "Sliders: Variety ${session.variety} | Weirdness ${session.weirdness} | " +
          "Style ${session.styleInfluence} | Audio ${session.audioInfluence}"
      )
      appendLine()
      appendLine("--- STYLE OF MUSIC (${session.stylePrompt.length}/$STYLE_LIMIT chars) ---")
      appendLine(session.stylePrompt.ifBlank { "(empty)" })
      appendLine()
      appendLine("--- LYRICS / STRUCTURE MAP (${session.lyricsMap.length}/$LYRICS_LIMIT chars) ---")
      appendLine(session.lyricsMap.ifBlank { "[End]" })
      appendLine()
      appendLine("--- EXCLUDE STYLES (${session.excludeText.length}/$EXCLUDE_LIMIT chars) ---")
      appendLine(session.excludeText.ifBlank { "(none)" })
      if (session.simplePrompt.isNotBlank()) {
        appendLine()
        appendLine("--- SIMPLE MODE PROMPT (${session.simplePrompt.length}/$SIMPLE_WORKING_LIMIT chars) ---")
        appendLine(session.simplePrompt)
      }
    }.trimEnd()
  }

  fun buildBatchExportText(
    sessions: List<PromptSessionEntity>,
    generatedAtLabel: String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
  ): String {
    if (sessions.isEmpty()) {
      return "BooDa Beat Enhancer — No saved sessions selected."
    }
    return buildString {
      appendLine("============================================================")
      appendLine("BOODA BEAT ENHANCER · SAVED PROMPT SESSIONS BATCH EXPORT")
      appendLine("Exported: $generatedAtLabel · Sessions: ${sessions.size}")
      appendLine("============================================================")
      sessions.forEachIndexed { idx, session ->
        appendLine()
        appendLine("[#${idx + 1}/${sessions.size}]")
        appendLine(buildSingleShareText(session))
        if (idx < sessions.lastIndex) {
          appendLine()
          appendLine("------------------------------------------------------------")
        }
      }
    }.trimEnd()
  }
}
