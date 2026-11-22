package com.example.audio

import kotlin.math.roundToInt

enum class TapTempoConfidence(val label: String) {
  UNREAD("NEED 3+ TAPS"),
  ESTIMATE("ESTIMATE"),
  LOCKED("LOCKED")
}

data class TapTempoState(
  val tapCount: Int = 0,
  val measuredBpm: Double? = null,
  val confidence: TapTempoConfidence = TapTempoConfidence.UNREAD,
  val lastTapTimestampMs: Long = 0L
)

/**
 * Honest timestamp-based Tap Tempo calculator.
 * Never invents BPM before 3 valid intervals/taps exist.
 */
class TapTempoTracker(
  private val maxTapsWindow: Int = 8,
  private val resetGapMs: Long = 2600L
) {
  private val timestamps = mutableListOf<Long>()

  fun recordTap(nowMs: Long = System.currentTimeMillis()): TapTempoState {
    if (timestamps.isNotEmpty() && (nowMs - timestamps.last()) > resetGapMs) {
      timestamps.clear()
    }
    timestamps.add(nowMs)
    if (timestamps.size > maxTapsWindow) {
      timestamps.removeAt(0)
    }
    return currentState()
  }

  fun reset(): TapTempoState {
    timestamps.clear()
    return TapTempoState()
  }

  fun currentState(): TapTempoState {
    val count = timestamps.size
    if (count < 3) {
      return TapTempoState(
        tapCount = count,
        measuredBpm = null,
        confidence = TapTempoConfidence.UNREAD,
        lastTapTimestampMs = timestamps.lastOrNull() ?: 0L
      )
    }

    val intervals = mutableListOf<Long>()
    for (i in 1 until count) {
      val delta = timestamps[i] - timestamps[i - 1]
      if (delta in 240L..2500L) {
        intervals.add(delta)
      }
    }

    if (intervals.size < 2) {
      return TapTempoState(
        tapCount = count,
        measuredBpm = null,
        confidence = TapTempoConfidence.UNREAD,
        lastTapTimestampMs = timestamps.last()
      )
    }

    val avgIntervalMs = intervals.average()
    val rawBpm = (60_000.0 / avgIntervalMs).coerceIn(40.0, 240.0)
    val roundedBpm = (rawBpm * 10.0).roundToInt() / 10.0
    val confidence = if (count >= 5) TapTempoConfidence.LOCKED else TapTempoConfidence.ESTIMATE

    return TapTempoState(
      tapCount = count,
      measuredBpm = roundedBpm,
      confidence = confidence,
      lastTapTimestampMs = timestamps.last()
    )
  }
}
