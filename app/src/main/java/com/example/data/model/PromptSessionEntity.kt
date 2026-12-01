package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "prompt_sessions",
  indices = [
    Index(value = ["updatedAt"]),
    Index(value = ["createdAt"]),
    Index(value = ["jobType"])
  ]
)
data class PromptSessionEntity(
  @PrimaryKey(autoGenerate = true)
  val id: Long = 0,
  val title: String = "",
  val stylePrompt: String,
  val lyricsMap: String,
  val excludeText: String,
  val simplePrompt: String = "",
  val activeLane: String,
  val jobType: String = JobType.PRESERVE.value,
  val variety: Int = 0,
  val weirdness: Int = 25,
  val styleInfluence: Int = 70,
  val audioInfluence: Int = 80,
  val bpmHint: String = "",
  val captureSource: String = "Manual",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis()
) {
  fun resolveJobType(): JobType = JobType.fromString(jobType)

  fun resolveDisplayTitle(): String {
    val cleanTitle = title.trim()
    if (cleanTitle.isNotEmpty()) return cleanTitle
    return buildFallbackTitle(activeLane = activeLane, bpmHint = bpmHint, jobType = resolveJobType())
  }

  companion object {
    fun buildFallbackTitle(
      activeLane: String,
      bpmHint: String,
      jobType: JobType
    ): String {
      val lanePart = activeLane.trim().ifEmpty { "Studio" }
      val modePart = if (jobType == JobType.PRESERVE) "Preserve" else "Original"
      val bpmPart = bpmHint.trim()
      return if (bpmPart.isNotEmpty()) {
        "$lanePart · $bpmPart · $modePart"
      } else {
        "$lanePart · $modePart"
      }
    }
  }
}
