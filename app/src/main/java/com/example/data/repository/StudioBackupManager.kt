package com.example.data.repository

import com.example.data.model.ComplianceSnapshot
import com.example.data.model.EXCLUDE_LIMIT
import com.example.data.model.FavoritePromptEntity
import com.example.data.model.JobType
import com.example.data.model.LYRICS_LIMIT
import com.example.data.model.PromptHistoryEntity
import com.example.data.model.PromptTemplateEntity
import com.example.data.model.STYLE_LIMIT
import com.example.data.model.StudioLaneLayerState
import com.example.data.model.StudioLayerTag
import com.example.data.model.TakeEntity
import org.json.JSONArray
import org.json.JSONObject

data class LaneMixBackupEntry(
  val laneName: String,
  val isMuted: Boolean,
  val isSoloed: Boolean,
  val level: Float,
  val layerTag: StudioLayerTag
)

data class StudioPreferencesBackup(
  val visualizerSensitivity: Float,
  val peakHoldEnabled: Boolean
)

data class UnifiedStudioBackupPayload(
  val version: Int = 2,
  val formatLabel: String = "v2 Full Studio",
  val activeLane: String? = null,
  val complianceSnapshot: ComplianceSnapshot? = null,
  val templates: List<PromptTemplateEntity> = emptyList(),
  val takes: List<TakeEntity> = emptyList(),
  val history: List<PromptHistoryEntity> = emptyList(),
  val favorites: List<FavoritePromptEntity> = emptyList(),
  val laneMix: List<LaneMixBackupEntry> = emptyList(),
  val preferences: StudioPreferencesBackup? = null,
  val favoriteStructureIds: Set<String> = emptySet(),
  val favoriteStyleIds: Set<String> = emptySet()
)

data class UnifiedBackupValidationResult(
  val isValid: Boolean,
  val formatLabel: String = "",
  val templateCount: Int = 0,
  val takeCount: Int = 0,
  val historyCount: Int = 0,
  val favoriteCount: Int = 0,
  val laneMixCount: Int = 0,
  val hasSnapshot: Boolean = false,
  val hasPreferences: Boolean = false,
  val skippedCount: Int = 0,
  val errorMessage: String? = null,
  val payload: UnifiedStudioBackupPayload? = null
)

/**
 * Pure JVM-testable Unified Full-Studio Backup (v2) serializer & schema validator.
 * Supports exporting/restoring Templates, Takes, History (cap 20), Favorites, 41-Lane Mix Grid,
 * Studio Preferences, and current Compliance Snapshot, plus backward compatibility with v1 backups.
 */
object StudioBackupManager {
  const val FULL_BACKUP_KIND = "booda-full-studio-backup"
  const val FULL_BACKUP_VERSION = 2

  fun exportFullStudioJson(
    activeLane: String,
    complianceSnapshot: ComplianceSnapshot,
    templates: List<PromptTemplateEntity>,
    takes: List<TakeEntity>,
    history: List<PromptHistoryEntity>,
    favorites: List<FavoritePromptEntity>,
    laneMixStates: List<StudioLaneLayerState>,
    visualizerSensitivity: Float,
    peakHoldEnabled: Boolean,
    favoriteStructureIds: Set<String> = emptySet(),
    favoriteStyleIds: Set<String> = emptySet()
  ): String {
    val root = JSONObject().apply {
      put("app", "BooDa Beat Enhancer")
      put("kind", FULL_BACKUP_KIND)
      put("version", FULL_BACKUP_VERSION)
      put("exported_at", System.currentTimeMillis())
      put("activeLane", activeLane)
      put("complianceSnapshot", JSONObject(complianceSnapshot.toJson()))
      put("preferences", JSONObject().apply {
        put("visualizerSensitivity", visualizerSensitivity.toDouble())
        put("peakHoldEnabled", peakHoldEnabled)
      })

      val tplArray = JSONArray()
      for (t in templates) {
        tplArray.put(JSONObject().apply {
          put("title", t.title)
          put("category", t.category)
          put("lane", t.lane)
          put("jobType", t.jobType)
          put("bpmHint", t.bpmHint)
          put("stylePrompt", t.stylePrompt)
          put("lyricsMap", t.lyricsMap)
          put("excludeText", t.excludeText)
          put("variety", t.variety)
          put("weirdness", t.weirdness)
          put("styleInfluence", t.styleInfluence)
          put("audioInfluence", t.audioInfluence)
          put("useCount", t.useCount)
          put("isPinned", t.isPinned)
          put("isStarter", t.isStarter)
          put("createdAt", t.createdAt)
          put("lastUsedAt", t.lastUsedAt)
        })
      }
      put("templates", tplArray)

      val takeArray = JSONArray()
      for (t in takes) {
        takeArray.put(JSONObject().apply {
          put("name", t.name)
          put("beatTitle", t.beatTitle)
          put("lane", t.lane)
          put("bpm", t.bpm)
          put("audioFilePath", t.audioFilePath ?: "")
          put("style", t.style)
          put("lyrics", t.lyrics)
          put("excludeText", t.excludeText)
          put("settings", t.settings)
          put("result", t.result)
          put("nextChange", t.nextChange)
          put("jobType", t.jobType)
          put("createdAt", t.createdAt)
        })
      }
      put("takes", takeArray)

      val histArray = JSONArray()
      for (h in history.take(PromptHistoryRepository.MAX_HISTORY_COUNT)) {
        histArray.put(JSONObject().apply {
          put("prompt", h.prompt)
          put("source", h.source)
          put("lane", h.lane)
          put("jobType", h.jobType)
          if (h.bpm != null) put("bpm", h.bpm)
          put("chars", h.chars)
          put("createdAt", h.createdAt)
        })
      }
      put("history", histArray)

      val favArray = JSONArray()
      for (f in favorites) {
        favArray.put(JSONObject().apply {
          put("id", f.id)
          put("prompt", f.prompt)
          put("category", f.category)
          put("subgenre", f.subgenre)
          put("bpmHint", f.bpmHint)
          put("chars", f.chars)
          put("savedAt", f.savedAt)
        })
      }
      put("favorites", favArray)

      val mixArray = JSONArray()
      for (m in laneMixStates) {
        mixArray.put(JSONObject().apply {
          put("laneName", m.laneName)
          put("isMuted", m.isMuted)
          put("isSoloed", m.isSoloed)
          put("level", m.level.toDouble())
          put("layerTag", m.layerTag.name)
        })
      }
      put("laneMix", mixArray)

      val structFavArray = JSONArray()
      favoriteStructureIds.sorted().forEach { structFavArray.put(it) }
      put("favoriteStructureIds", structFavArray)

      val styleFavArray = JSONArray()
      favoriteStyleIds.sorted().forEach { styleFavArray.put(it) }
      put("favoriteStyleIds", styleFavArray)
    }
    return root.toString(2)
  }

  fun validateBackup(jsonStr: String): UnifiedBackupValidationResult {
    val trimmed = jsonStr.trim()
    if (trimmed.isEmpty()) {
      return UnifiedBackupValidationResult(isValid = false, errorMessage = "Backup JSON is empty.")
    }

    return try {
      if (trimmed.startsWith("[")) {
        // Legacy prompt history JSON array
        val v1 = PromptHistoryRepository.validateSchema(trimmed)
        if (!v1.isValid) {
          return UnifiedBackupValidationResult(isValid = false, errorMessage = v1.errorMessage)
        }
        return UnifiedBackupValidationResult(
          isValid = true,
          formatLabel = "v1 Prompt History",
          historyCount = v1.entryCount,
          skippedCount = v1.skippedCount,
          payload = UnifiedStudioBackupPayload(
            version = 1,
            formatLabel = "v1 Prompt History",
            history = v1.parsedEntries
          )
        )
      }

      if (!trimmed.startsWith("{")) {
        return UnifiedBackupValidationResult(
          isValid = false,
          errorMessage = "Invalid JSON format. Expected a JSON object or array."
        )
      }

      val obj = JSONObject(trimmed)
      val kind = obj.optString("kind", "").trim()

      // Support legacy v1 prompt-history, take-package-backup, or prompt-favorites gracefully
      when {
        kind.equals(PromptHistoryRepository.EXPECTED_BACKUP_KIND, ignoreCase = true) -> {
          val v1 = PromptHistoryRepository.validateSchema(trimmed)
          if (!v1.isValid) {
            return UnifiedBackupValidationResult(isValid = false, errorMessage = v1.errorMessage)
          }
          return UnifiedBackupValidationResult(
            isValid = true,
            formatLabel = "v1 Prompt History",
            historyCount = v1.entryCount,
            hasSnapshot = v1.hasSnapshot,
            skippedCount = v1.skippedCount,
            payload = UnifiedStudioBackupPayload(
              version = 1,
              formatLabel = "v1 Prompt History",
              complianceSnapshot = v1.parsedSnapshot,
              history = v1.parsedEntries
            )
          )
        }
        kind.equals("take-package-backup", ignoreCase = true) -> {
          val parsedTakes = parseTakes(obj.optJSONArray("takes"))
          if (parsedTakes.first.isEmpty()) {
            return UnifiedBackupValidationResult(isValid = false, errorMessage = "No valid takes found in backup.")
          }
          return UnifiedBackupValidationResult(
            isValid = true,
            formatLabel = "v1 Takes Logbook",
            takeCount = parsedTakes.first.size,
            skippedCount = parsedTakes.second,
            payload = UnifiedStudioBackupPayload(
              version = 1,
              formatLabel = "v1 Takes Logbook",
              takes = parsedTakes.first
            )
          )
        }
        kind.equals("prompt-favorites", ignoreCase = true) -> {
          val parsedFavs = parseFavorites(obj.optJSONArray("favorites"))
          if (parsedFavs.first.isEmpty()) {
            return UnifiedBackupValidationResult(isValid = false, errorMessage = "No valid favorites found in backup.")
          }
          return UnifiedBackupValidationResult(
            isValid = true,
            formatLabel = "v1 Favorites",
            favoriteCount = parsedFavs.first.size,
            skippedCount = parsedFavs.second,
            payload = UnifiedStudioBackupPayload(
              version = 1,
              formatLabel = "v1 Favorites",
              favorites = parsedFavs.first
            )
          )
        }
      }

      // Full studio v2 validation
      if (kind.isNotEmpty() && !kind.equals(FULL_BACKUP_KIND, ignoreCase = true)) {
        return UnifiedBackupValidationResult(
          isValid = false,
          errorMessage = "Unsupported backup kind '$kind'."
        )
      }

      if (obj.has("version") && !obj.isNull("version")) {
        val ver = obj.optInt("version", -1)
        if (ver !in 1..FULL_BACKUP_VERSION) {
          return UnifiedBackupValidationResult(
            isValid = false,
            errorMessage = "Unsupported backup version '$ver'."
          )
        }
      }

      var skipped = 0
      val activeLane = obj.optString("activeLane", "").trim().ifBlank { null }

      val snapshot = if (obj.has("complianceSnapshot") && !obj.isNull("complianceSnapshot")) {
        val snapObj = obj.optJSONObject("complianceSnapshot")
          ?: return UnifiedBackupValidationResult(
            isValid = false,
            errorMessage = "Schema error: 'complianceSnapshot' must be a JSON object."
          )
        ComplianceSnapshot.fromJson(snapObj.toString())
      } else null

      val prefs = if (obj.has("preferences") && !obj.isNull("preferences")) {
        val prefObj = obj.optJSONObject("preferences")
        if (prefObj != null) {
          StudioPreferencesBackup(
            visualizerSensitivity = prefObj.optDouble(
              "visualizerSensitivity",
              StudioPreferencesRepository.DEFAULT_SENSITIVITY.toDouble()
            ).toFloat().coerceIn(
              StudioPreferencesRepository.MIN_SENSITIVITY,
              StudioPreferencesRepository.MAX_SENSITIVITY
            ),
            peakHoldEnabled = prefObj.optBoolean("peakHoldEnabled", true)
          )
        } else null
      } else null

      val (templates, skippedTpl) = parseTemplates(obj.optJSONArray("templates"))
      val (takes, skippedTakes) = parseTakes(obj.optJSONArray("takes"))
      val historyArr = obj.optJSONArray("history") ?: obj.optJSONArray("entries")
      val (history, skippedHist) = parseHistory(historyArr)
      val (favorites, skippedFavs) = parseFavorites(obj.optJSONArray("favorites"))
      val (laneMix, skippedMix) = parseLaneMix(obj.optJSONArray("laneMix"))
      skipped += skippedTpl + skippedTakes + skippedHist + skippedFavs + skippedMix

      val favStructSet = parseStringSet(obj.optJSONArray("favoriteStructureIds"))
      val favStyleSet = parseStringSet(obj.optJSONArray("favoriteStyleIds"))

      val totalRecords = templates.size + takes.size + history.size + favorites.size + laneMix.size + favStructSet.size + favStyleSet.size
      if (totalRecords == 0 && snapshot == null && prefs == null) {
        return UnifiedBackupValidationResult(
          isValid = false,
          skippedCount = skipped,
          errorMessage = "Schema error: Backup contains no restorable studio sections."
        )
      }

      UnifiedBackupValidationResult(
        isValid = true,
        formatLabel = "v2 Full Studio",
        templateCount = templates.size,
        takeCount = takes.size,
        historyCount = history.size,
        favoriteCount = favorites.size,
        laneMixCount = laneMix.size,
        hasSnapshot = snapshot != null,
        hasPreferences = prefs != null,
        skippedCount = skipped,
        payload = UnifiedStudioBackupPayload(
          version = FULL_BACKUP_VERSION,
          formatLabel = "v2 Full Studio",
          activeLane = activeLane,
          complianceSnapshot = snapshot,
          templates = templates,
          takes = takes,
          history = history,
          favorites = favorites,
          laneMix = laneMix,
          preferences = prefs,
          favoriteStructureIds = favStructSet,
          favoriteStyleIds = favStyleSet
        )
      )
    } catch (e: Exception) {
      UnifiedBackupValidationResult(
        isValid = false,
        errorMessage = "Malformed JSON: ${e.localizedMessage ?: "parse failed"}"
      )
    }
  }

  private fun parseStringSet(arr: JSONArray?): Set<String> {
    if (arr == null) return emptySet()
    val out = linkedSetOf<String>()
    val max = minOf(arr.length(), 500)
    for (i in 0 until max) {
      val s = arr.optString(i, "").trim()
      if (s.isNotBlank()) out.add(s)
    }
    return out
  }

  private fun parseTemplates(arr: JSONArray?): Pair<List<PromptTemplateEntity>, Int> {
    if (arr == null) return emptyList<PromptTemplateEntity>() to 0
    val out = mutableListOf<PromptTemplateEntity>()
    var skipped = 0
    val now = System.currentTimeMillis()
    val max = minOf(arr.length(), 200)
    for (i in 0 until max) {
      val item = arr.optJSONObject(i)
      if (item == null) {
        skipped++
        continue
      }
      val style = item.optString("stylePrompt", "").trim().take(STYLE_LIMIT)
      val title = item.optString("title", "").trim().take(60)
      if (style.isBlank() || title.isBlank()) {
        skipped++
        continue
      }
      out.add(
        PromptTemplateEntity(
          id = 0,
          title = title,
          category = item.optString("category", "Custom").trim().take(40).ifBlank { "Custom" },
          lane = item.optString("lane", "Trap").trim().take(60).ifBlank { "Trap" },
          jobType = JobType.fromString(item.optString("jobType", "original")).value,
          bpmHint = item.optString("bpmHint", "").trim().take(24),
          stylePrompt = style,
          lyricsMap = item.optString("lyricsMap", "").take(LYRICS_LIMIT),
          excludeText = item.optString("excludeText", "").take(EXCLUDE_LIMIT),
          variety = item.optInt("variety", 0).coerceIn(0, 100),
          weirdness = item.optInt("weirdness", 25).coerceIn(0, 100),
          styleInfluence = item.optInt("styleInfluence", 70).coerceIn(0, 100),
          audioInfluence = item.optInt("audioInfluence", 80).coerceIn(0, 100),
          useCount = item.optInt("useCount", 1).coerceAtLeast(1),
          isPinned = item.optBoolean("isPinned", false),
          isStarter = item.optBoolean("isStarter", false),
          createdAt = item.optLong("createdAt", now).takeIf { it > 0L } ?: now,
          lastUsedAt = item.optLong("lastUsedAt", now).takeIf { it > 0L } ?: now
        )
      )
    }
    return out to skipped
  }

  private fun parseTakes(arr: JSONArray?): Pair<List<TakeEntity>, Int> {
    if (arr == null) return emptyList<TakeEntity>() to 0
    val out = mutableListOf<TakeEntity>()
    var skipped = 0
    val now = System.currentTimeMillis()
    val max = minOf(arr.length(), 250)
    for (i in 0 until max) {
      val item = arr.optJSONObject(i)
      if (item == null) {
        skipped++
        continue
      }
      val style = item.optString("style", "").trim().take(STYLE_LIMIT)
      if (style.isBlank()) {
        skipped++
        continue
      }
      val rawBpm = item.optDouble("bpm", 0.0)
      val safeBpm = if (rawBpm.isNaN() || rawBpm.isInfinite() || rawBpm < 0.0) 0.0 else rawBpm.coerceAtMost(300.0)
      val res = item.optString("result", "pending").trim().lowercase().let {
        if (it in setOf("winner", "miss", "pending")) it else "pending"
      }
      out.add(
        TakeEntity(
          id = 0,
          name = item.optString("name", "Imported Take").trim().take(120).ifBlank { "Imported Take" },
          beatTitle = item.optString("beatTitle", "").trim().take(120),
          lane = item.optString("lane", "Trap").trim().take(80).ifBlank { "Trap" },
          bpm = safeBpm,
          audioFilePath = item.optString("audioFilePath", "").trim().take(260).ifEmpty { null },
          style = style,
          lyrics = item.optString("lyrics", "").take(LYRICS_LIMIT),
          excludeText = item.optString("excludeText", item.optString("exclude", "")).take(EXCLUDE_LIMIT),
          settings = item.optString("settings", "").take(400),
          result = res,
          nextChange = item.optString("nextChange", "").take(400),
          jobType = JobType.fromString(item.optString("jobType", "preserve")).value,
          createdAt = item.optLong("createdAt", now).takeIf { it > 0L } ?: now
        )
      )
    }
    return out to skipped
  }

  private fun parseHistory(arr: JSONArray?): Pair<List<PromptHistoryEntity>, Int> {
    if (arr == null) return emptyList<PromptHistoryEntity>() to 0
    val out = mutableListOf<PromptHistoryEntity>()
    var skipped = 0
    val now = System.currentTimeMillis()
    val max = minOf(arr.length(), 100)
    for (i in 0 until max) {
      val item = arr.optJSONObject(i)
      if (item == null) {
        skipped++
        continue
      }
      val prompt = item.optString("prompt", "").trim().take(STYLE_LIMIT)
      if (prompt.isBlank()) {
        skipped++
        continue
      }
      val bpm = if (item.has("bpm") && !item.isNull("bpm")) item.optInt("bpm", -1).takeIf { it in 30..300 } else null
      out.add(
        PromptHistoryEntity(
          id = 0,
          prompt = prompt,
          source = item.optString("source", "Backup").trim().take(60).ifBlank { "Backup" },
          lane = item.optString("lane", "Trap").trim().take(80).ifBlank { "Trap" },
          jobType = JobType.fromString(item.optString("jobType", "preserve")).value,
          bpm = bpm,
          chars = prompt.length,
          createdAt = item.optLong("createdAt", now + i).takeIf { it > 0L } ?: (now + i)
        )
      )
    }
    return out.sortedBy { it.createdAt }.takeLast(PromptHistoryRepository.MAX_HISTORY_COUNT) to skipped
  }

  private fun parseFavorites(arr: JSONArray?): Pair<List<FavoritePromptEntity>, Int> {
    if (arr == null) return emptyList<FavoritePromptEntity>() to 0
    val out = mutableListOf<FavoritePromptEntity>()
    var skipped = 0
    val now = System.currentTimeMillis()
    val max = minOf(arr.length(), 250)
    for (i in 0 until max) {
      val item = arr.optJSONObject(i)
      if (item == null) {
        skipped++
        continue
      }
      val prompt = item.optString("prompt", "").trim().take(STYLE_LIMIT)
      if (prompt.isBlank()) {
        skipped++
        continue
      }
      out.add(
        FavoritePromptEntity(
          id = item.optLong("id", now + i),
          prompt = prompt,
          category = item.optString("category", "Imported").trim().take(80).ifBlank { "Imported" },
          subgenre = item.optString("subgenre", "Custom").trim().take(80).ifBlank { "Custom" },
          bpmHint = item.optString("bpmHint", "").trim().take(40),
          chars = prompt.length,
          savedAt = item.optLong("savedAt", now).takeIf { it > 0L } ?: now
        )
      )
    }
    return out to skipped
  }

  private fun parseLaneMix(arr: JSONArray?): Pair<List<LaneMixBackupEntry>, Int> {
    if (arr == null) return emptyList<LaneMixBackupEntry>() to 0
    val out = mutableListOf<LaneMixBackupEntry>()
    var skipped = 0
    val max = minOf(arr.length(), 100)
    for (i in 0 until max) {
      val item = arr.optJSONObject(i)
      if (item == null) {
        skipped++
        continue
      }
      val name = item.optString("laneName", "").trim()
      if (name.isBlank()) {
        skipped++
        continue
      }
      val rawTag = item.optString("layerTag", StudioLayerTag.CANVAS_DRUMS.name).trim()
      val tag = StudioLayerTag.entries.firstOrNull { it.name.equals(rawTag, ignoreCase = true) } ?: StudioLayerTag.CANVAS_DRUMS
      val rawLevel = item.optDouble("level", 0.85).toFloat()
      val safeLevel = if (rawLevel.isNaN() || rawLevel.isInfinite()) 0.85f else rawLevel.coerceIn(0f, 1f)
      out.add(
        LaneMixBackupEntry(
          laneName = name,
          isMuted = item.optBoolean("isMuted", false),
          isSoloed = item.optBoolean("isSoloed", false),
          level = safeLevel,
          layerTag = tag
        )
      )
    }
    return out to skipped
  }
}
