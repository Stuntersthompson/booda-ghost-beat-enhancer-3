package com.example.data.repository

import com.example.data.db.PromptSessionDao
import com.example.data.model.EXCLUDE_LIMIT
import com.example.data.model.JobType
import com.example.data.model.LYRICS_LIMIT
import com.example.data.model.PromptSessionEntity
import com.example.data.model.SIMPLE_WORKING_LIMIT
import com.example.data.model.STYLE_LIMIT
import kotlinx.coroutines.flow.Flow

class PromptSessionRepository(private val dao: PromptSessionDao) {

  val allSessions: Flow<List<PromptSessionEntity>> = dao.observeAllSessions()

  fun observeByMode(jobType: JobType): Flow<List<PromptSessionEntity>> =
    dao.observeSessionsByMode(jobType.value)

  suspend fun saveSession(
    title: String,
    stylePrompt: String,
    lyricsMap: String,
    excludeText: String,
    simplePrompt: String,
    activeLane: String,
    jobType: JobType,
    variety: Int,
    weirdness: Int,
    styleInfluence: Int,
    audioInfluence: Int,
    bpmHint: String = "",
    captureSource: String = "Manual",
    nowMs: Long = System.currentTimeMillis()
  ): Long {
    val cleanStyle = stylePrompt.trim().take(STYLE_LIMIT)
    val cleanLyrics = lyricsMap.take(LYRICS_LIMIT)
    val cleanExclude = excludeText.trim().take(EXCLUDE_LIMIT)
    val cleanSimple = simplePrompt.take(SIMPLE_WORKING_LIMIT)
    val cleanLane = activeLane.trim().ifEmpty { "Trap" }.take(80)
    val cleanTitle = title.trim().take(80)
    val cleanBpm = bpmHint.trim().take(24)

    // Avoid redundant duplicate entries on rapid copy/export captures when state hasn't changed
    if (captureSource != "Manual") {
      val latest = dao.getLatestSession()
      if (latest != null &&
        latest.stylePrompt == cleanStyle &&
        latest.lyricsMap == cleanLyrics &&
        latest.excludeText == cleanExclude &&
        latest.simplePrompt == cleanSimple &&
        latest.activeLane == cleanLane &&
        latest.jobType == jobType.value &&
        latest.variety == variety.coerceIn(0, 100) &&
        latest.weirdness == weirdness.coerceIn(0, 100) &&
        latest.styleInfluence == styleInfluence.coerceIn(0, 100) &&
        latest.audioInfluence == audioInfluence.coerceIn(0, 100)
      ) {
        val bumped = latest.copy(
          captureSource = captureSource,
          updatedAt = nowMs
        )
        dao.updateSession(bumped)
        return latest.id
      }
    }

    val entity = PromptSessionEntity(
      title = cleanTitle,
      stylePrompt = cleanStyle,
      lyricsMap = cleanLyrics,
      excludeText = cleanExclude,
      simplePrompt = cleanSimple,
      activeLane = cleanLane,
      jobType = jobType.value,
      variety = variety.coerceIn(0, 100),
      weirdness = weirdness.coerceIn(0, 100),
      styleInfluence = styleInfluence.coerceIn(0, 100),
      audioInfluence = audioInfluence.coerceIn(0, 100),
      bpmHint = cleanBpm,
      captureSource = captureSource.ifBlank { "Manual" },
      createdAt = nowMs,
      updatedAt = nowMs
    )
    return dao.insertSession(entity)
  }

  suspend fun renameSession(
    id: Long,
    newTitle: String,
    nowMs: Long = System.currentTimeMillis()
  ) {
    val cleanTitle = newTitle.trim().take(80)
    dao.renameSession(id = id, title = cleanTitle, updatedAt = nowMs)
  }

  suspend fun updateSessionSnapshot(
    existing: PromptSessionEntity,
    stylePrompt: String,
    lyricsMap: String,
    excludeText: String,
    simplePrompt: String,
    activeLane: String,
    jobType: JobType,
    variety: Int,
    weirdness: Int,
    styleInfluence: Int,
    audioInfluence: Int,
    bpmHint: String = existing.bpmHint,
    nowMs: Long = System.currentTimeMillis()
  ) {
    dao.updateSession(
      existing.copy(
        stylePrompt = stylePrompt.trim().take(STYLE_LIMIT),
        lyricsMap = lyricsMap.take(LYRICS_LIMIT),
        excludeText = excludeText.trim().take(EXCLUDE_LIMIT),
        simplePrompt = simplePrompt.take(SIMPLE_WORKING_LIMIT),
        activeLane = activeLane.trim().ifEmpty { existing.activeLane }.take(80),
        jobType = jobType.value,
        variety = variety.coerceIn(0, 100),
        weirdness = weirdness.coerceIn(0, 100),
        styleInfluence = styleInfluence.coerceIn(0, 100),
        audioInfluence = audioInfluence.coerceIn(0, 100),
        bpmHint = bpmHint.trim().take(24),
        updatedAt = nowMs
      )
    )
  }

  suspend fun getSessionById(id: Long): PromptSessionEntity? = dao.getById(id)

  suspend fun getAllSessionsSnapshot(): List<PromptSessionEntity> = dao.getAllSessionsOnce()

  suspend fun deleteSession(id: Long) {
    dao.deleteById(id)
  }

  suspend fun restoreSession(session: PromptSessionEntity): Long {
    return dao.insertSession(session.copy(id = 0))
  }

  companion object {
    fun filterSessions(
      sessions: List<PromptSessionEntity>,
      query: String,
      modeFilter: String = "All"
    ): List<PromptSessionEntity> {
      val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
      return sessions.filter { item ->
        val matchesMode = when (modeFilter.lowercase()) {
          "preserve" -> item.resolveJobType() == JobType.PRESERVE
          "original" -> item.resolveJobType() == JobType.ORIGINAL
          else -> true
        }
        val matchesQuery = if (tokens.isEmpty()) {
          true
        } else {
          val haystack = buildString {
            append(item.resolveDisplayTitle())
            append(' ')
            append(item.activeLane)
            append(' ')
            append(item.bpmHint)
            append(' ')
            append(item.captureSource)
            append(' ')
            append(item.stylePrompt)
            append(' ')
            append(item.lyricsMap)
            append(' ')
            append(item.excludeText)
            append(' ')
            append(item.simplePrompt)
          }.lowercase()
          tokens.all { token -> haystack.contains(token) }
        }
        matchesMode && matchesQuery
      }
    }
  }
}
