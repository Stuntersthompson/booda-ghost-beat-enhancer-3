package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class LoopRegion(
  val startFraction: Float = 0f,
  val endFraction: Float = 1f,
  val enabled: Boolean = false
)

/**
 * Pure playback progress, formatting, A-B loop region, and seek calculation helpers (JVM-testable).
 */
object PlaybackMath {
  const val MIN_LOOP_SPAN_FRACTION = 0.03f

  fun clampFraction(fraction: Float): Float {
    if (fraction.isNaN() || fraction.isInfinite()) return 0f
    return fraction.coerceIn(0f, 1f)
  }

  fun computeNormalizedProgress(positionMs: Long, durationMs: Long): Float {
    if (durationMs <= 0L) return 0f
    return (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
  }

  fun computeSeekTargetMs(fraction: Float, durationMs: Long): Long {
    if (durationMs <= 0L) return 0L
    val clamped = clampFraction(fraction)
    return (clamped * durationMs.toFloat()).roundToLong().coerceIn(0L, durationMs)
  }

  fun computePcmSampleIndex(fraction: Float, totalSamples: Int): Int {
    if (totalSamples <= 1) return 0
    val clamped = clampFraction(fraction)
    return (clamped * (totalSamples - 1)).roundToInt().coerceIn(0, totalSamples - 1)
  }

  fun normalizeLoopRegion(
    startFraction: Float,
    endFraction: Float,
    enabled: Boolean = true,
    minSpanFraction: Float = MIN_LOOP_SPAN_FRACTION
  ): LoopRegion {
    val safeSpan = minSpanFraction.coerceIn(0.01f, 0.5f)
    var start = clampFraction(startFraction)
    var end = clampFraction(endFraction)
    if (start > end) {
      val tmp = start
      start = end
      end = tmp
    }
    if ((end - start) < safeSpan) {
      if (start + safeSpan <= 1f) {
        end = (start + safeSpan).coerceAtMost(1f)
      } else {
        end = 1f
        start = (1f - safeSpan).coerceAtLeast(0f)
      }
    }
    return LoopRegion(startFraction = start, endFraction = end, enabled = enabled)
  }

  fun shouldLoopJump(
    positionMs: Long,
    durationMs: Long,
    isLooping: Boolean,
    loopRegion: LoopRegion
  ): Boolean {
    if (!isLooping || !loopRegion.enabled || durationMs <= 0L) return false
    val norm = normalizeLoopRegion(loopRegion.startFraction, loopRegion.endFraction, true)
    val endMs = computeSeekTargetMs(norm.endFraction, durationMs)
    return endMs > 0L && positionMs >= endMs
  }

  fun advanceLoopPositionMs(nextMs: Long, durationMs: Long, isLooping: Boolean): Long {
    if (durationMs <= 0L) return 0L
    if (nextMs < 0L) return 0L
    return if (isLooping) nextMs % durationMs else nextMs.coerceIn(0L, durationMs)
  }

  fun advanceLoopPositionInRegionMs(
    nextMs: Long,
    durationMs: Long,
    isLooping: Boolean,
    loopRegion: LoopRegion
  ): Long {
    if (durationMs <= 0L) return 0L
    if (!isLooping || !loopRegion.enabled) {
      return advanceLoopPositionMs(nextMs, durationMs, isLooping)
    }
    val norm = normalizeLoopRegion(loopRegion.startFraction, loopRegion.endFraction, true)
    val startMs = computeSeekTargetMs(norm.startFraction, durationMs)
    val endMs = computeSeekTargetMs(norm.endFraction, durationMs).coerceAtLeast(startMs + 1L)
    if (nextMs < startMs) return startMs
    val span = (endMs - startMs).coerceAtLeast(1L)
    return if (nextMs >= endMs) {
      startMs + ((nextMs - startMs) % span)
    } else {
      nextMs.coerceIn(startMs, endMs)
    }
  }

  /**
   * Snaps a scrub/loop fraction to the nearest beat division ONLY when a real BPM > 0 is known.
   * Returns clamped fraction unchanged when BPM is null or <= 0.
   */
  fun snapFractionToBeatGrid(fraction: Float, durationMs: Long, bpm: Double?): Float {
    val clamped = clampFraction(fraction)
    if (bpm == null || bpm <= 0.0 || bpm.isNaN() || durationMs <= 0L) return clamped
    val beatMs = 60_000.0 / bpm
    if (beatMs <= 0.0) return clamped
    val targetMs = clamped * durationMs.toDouble()
    val snappedMs = (Math.round(targetMs / beatMs) * beatMs).coerceIn(0.0, durationMs.toDouble())
    return (snappedMs / durationMs.toDouble()).toFloat().coerceIn(0f, 1f)
  }

  fun formatDurationMmSs(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSec = safeMs / 1000L
    val minutes = totalSec / 60L
    val seconds = totalSec % 60L
    return "%d:%02d".format(minutes, seconds)
  }

  fun formatDurationMmSsMs(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSec = safeMs / 1000L
    val minutes = totalSec / 60L
    val seconds = totalSec % 60L
    val millis = safeMs % 1000L
    return "%02d:%02d.%03d".format(minutes, seconds, millis)
  }
}

/**
 * Pure JVM-testable drag-scrub state machine that preserves prior play/pause state across scrub drags
 * and handles empty-duration or out-of-range edge cases deterministically.
 */
class ScrubStateController {
  var isScrubbing: Boolean = false
    private set
  var wasPlayingBeforeScrub: Boolean = false
    private set
  var previewFraction: Float = 0f
    private set

  fun startScrub(currentlyPlaying: Boolean, initialFraction: Float, durationMs: Long): Boolean {
    if (durationMs <= 0L) {
      isScrubbing = false
      wasPlayingBeforeScrub = false
      return false
    }
    if (!isScrubbing) {
      wasPlayingBeforeScrub = currentlyPlaying
    }
    isScrubbing = true
    previewFraction = PlaybackMath.clampFraction(initialFraction)
    return true
  }

  fun updateScrub(fraction: Float, durationMs: Long): Float {
    if (durationMs <= 0L) return 0f
    val clamped = PlaybackMath.clampFraction(fraction)
    previewFraction = clamped
    return clamped
  }

  /**
   * Completes the scrub gesture and returns Pair(clampedFraction, shouldResumePlayback).
   */
  fun finishScrub(fraction: Float, durationMs: Long): Pair<Float, Boolean> {
    val shouldResume = wasPlayingBeforeScrub && durationMs > 0L
    val clamped = if (durationMs > 0L) PlaybackMath.clampFraction(fraction) else 0f
    previewFraction = clamped
    isScrubbing = false
    wasPlayingBeforeScrub = false
    return Pair(clamped, shouldResume)
  }

  fun cancelScrub(fallbackFraction: Float, durationMs: Long): Pair<Float, Boolean> {
    return finishScrub(fallbackFraction, durationMs)
  }
}

/**
 * Unified in-app studio playback controller supporting both imported audio files (MediaPlayer via Uri)
 * and freshly recorded microphone captures held in memory (AudioTrack streaming PCM FloatArray).
 * Emits reactive position/progress StateFlows synced at ~60 FPS and supports drag-pause scrubbing.
 */
class StudioAudioPlayer(private val scope: CoroutineScope) {

  private sealed interface AudioSource {
    data class UriSource(val context: Context, val uri: Uri) : AudioSource
    data class PcmSource(val samples: FloatArray, val sampleRate: Int) : AudioSource
  }

  private val engineLock = Any()
  private var loadGeneration: Long = 0L
  private var loadJob: Job? = null

  private var activeSource: AudioSource? = null
  private var mediaPlayer: MediaPlayer? = null
  private var audioTrack: AudioTrack? = null
  private var playbackJob: Job? = null
  private var progressPollJob: Job? = null

  @Volatile private var pcmCursorSample: Int = 0
  private val pcmLock = Any()
  private val scrubController = ScrubStateController()

  private val _isPlaying = MutableStateFlow(false)
  val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

  private val _isLooping = MutableStateFlow(false)
  val isLooping: StateFlow<Boolean> = _isLooping.asStateFlow()

  private val _isScrubbing = MutableStateFlow(false)
  val isScrubbing: StateFlow<Boolean> = _isScrubbing.asStateFlow()

  private val _hasAudio = MutableStateFlow(false)
  val hasAudio: StateFlow<Boolean> = _hasAudio.asStateFlow()

  private val _positionMs = MutableStateFlow(0L)
  val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

  private val _durationMs = MutableStateFlow(0L)
  val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

  private val _progress = MutableStateFlow(0f)
  val progress: StateFlow<Float> = _progress.asStateFlow()

  private val _playbackError = MutableStateFlow<String?>(null)
  val playbackError: StateFlow<String?> = _playbackError.asStateFlow()

  private val _loopRegion = MutableStateFlow(LoopRegion())
  val loopRegion: StateFlow<LoopRegion> = _loopRegion.asStateFlow()

  fun clearPlaybackError() {
    _playbackError.value = null
  }

  fun setLoopRegion(startFraction: Float, endFraction: Float, enabled: Boolean = true) {
    val norm = PlaybackMath.normalizeLoopRegion(startFraction, endFraction, enabled)
    _loopRegion.value = norm
    if (enabled && !_isLooping.value) {
      toggleLoop()
    }
  }

  fun setLoopStartFraction(startFraction: Float) {
    val current = _loopRegion.value
    val targetEnd = if (current.enabled) current.endFraction else 1f
    val clampedStart = PlaybackMath.clampFraction(startFraction).coerceAtMost((targetEnd - PlaybackMath.MIN_LOOP_SPAN_FRACTION).coerceAtLeast(0f))
    _loopRegion.value = PlaybackMath.normalizeLoopRegion(clampedStart, targetEnd, enabled = true)
    if (!_isLooping.value) toggleLoop()
  }

  fun setLoopEndFraction(endFraction: Float) {
    val current = _loopRegion.value
    val targetStart = if (current.enabled) current.startFraction else 0f
    val clampedEnd = PlaybackMath.clampFraction(endFraction).coerceAtLeast((targetStart + PlaybackMath.MIN_LOOP_SPAN_FRACTION).coerceAtMost(1f))
    _loopRegion.value = PlaybackMath.normalizeLoopRegion(targetStart, clampedEnd, enabled = true)
    if (!_isLooping.value) toggleLoop()
  }

  fun toggleLoopRegionEnabled() {
    val current = _loopRegion.value
    val nextEnabled = !current.enabled
    _loopRegion.value = if (nextEnabled) {
      PlaybackMath.normalizeLoopRegion(current.startFraction, current.endFraction, enabled = true)
    } else {
      current.copy(enabled = false)
    }
    if (nextEnabled && !_isLooping.value) {
      toggleLoop()
    }
  }

  fun clearLoopRegion() {
    _loopRegion.value = LoopRegion()
  }

  fun loadUri(context: Context, uri: Uri, fallbackDurationMs: Long = 0L) {
    val myGen = synchronized(engineLock) {
      loadJob?.cancel()
      ++loadGeneration
    }
    releaseActiveEngines()
    _playbackError.value = null
    val appCtx = context.applicationContext
    activeSource = AudioSource.UriSource(appCtx, uri)
    pcmCursorSample = 0
    _loopRegion.value = LoopRegion()
    _positionMs.value = 0L
    _progress.value = 0f
    _durationMs.value = fallbackDurationMs.coerceAtLeast(0L)
    _hasAudio.value = false

    loadJob = scope.launch(Dispatchers.IO) {
      var candidate: MediaPlayer? = null
      try {
        val mp = MediaPlayer().apply {
          setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          )
          setDataSource(appCtx, uri)
          isLooping = _isLooping.value
          setOnCompletionListener {
            if (!_isLooping.value) {
              _isPlaying.value = false
              progressPollJob?.cancel()
              _positionMs.value = 0L
              _progress.value = 0f
              try {
                seekTo(0)
              } catch (_: Exception) {}
            } else {
              _positionMs.value = 0L
              _progress.value = 0f
            }
          }
          setOnPreparedListener { prepared ->
            val current = synchronized(engineLock) { myGen == loadGeneration }
            if (!current) {
              try { prepared.release() } catch (_: Exception) {}
              return@setOnPreparedListener
            }
            mediaPlayer = prepared
            val dur = try { prepared.duration.toLong() } catch (_: Exception) { 0L }
              .let { if (it > 0L) it else fallbackDurationMs }
            _durationMs.value = dur.coerceAtLeast(0L)
            _hasAudio.value = true
          }
          setOnErrorListener { failed, _, _ ->
            val current = synchronized(engineLock) { myGen == loadGeneration }
            try { failed.release() } catch (_: Exception) {}
            if (current) {
              mediaPlayer = null
              _isPlaying.value = false
              _hasAudio.value = false
              _playbackError.value = "Audio preview unavailable for this file."
            }
            true
          }
        }
        candidate = mp
        val stillCurrent = synchronized(engineLock) { myGen == loadGeneration }
        if (!stillCurrent) {
          mp.release()
          return@launch
        }
        mp.prepareAsync()
      } catch (e: Exception) {
        try { candidate?.release() } catch (_: Exception) {}
        val current = synchronized(engineLock) { myGen == loadGeneration }
        if (current) {
          mediaPlayer = null
          _durationMs.value = fallbackDurationMs.coerceAtLeast(0L)
          _hasAudio.value = false
          _playbackError.value = e.localizedMessage ?: "Audio preview unavailable for this file."
        }
      }
    }
  }

  fun loadPcm(samples: FloatArray, sampleRate: Int = 44100) {
    synchronized(engineLock) {
      loadJob?.cancel()
      ++loadGeneration
    }
    releaseActiveEngines()
    _playbackError.value = null
    if (samples.isEmpty()) {
      activeSource = null
      _hasAudio.value = false
      _durationMs.value = 0L
      _positionMs.value = 0L
      _progress.value = 0f
      return
    }
    activeSource = AudioSource.PcmSource(samples.copyOf(), sampleRate)
    pcmCursorSample = 0
    _loopRegion.value = LoopRegion()
    val totalMs = ((samples.size.toDouble() / sampleRate.toDouble()) * 1000.0).roundToLong().coerceAtLeast(100L)
    _durationMs.value = totalMs
    _positionMs.value = 0L
    _progress.value = 0f
    _hasAudio.value = true
  }

  fun togglePlayPause() {
    if (_isPlaying.value) {
      pause()
    } else {
      play()
    }
  }

  fun play() {
    val src = activeSource ?: return
    if (_isPlaying.value || !_hasAudio.value || _durationMs.value <= 0L) return

    val region = _loopRegion.value
    if (_isLooping.value && region.enabled && _durationMs.value > 0L) {
      val startMs = PlaybackMath.computeSeekTargetMs(region.startFraction, _durationMs.value)
      val endMs = PlaybackMath.computeSeekTargetMs(region.endFraction, _durationMs.value)
      val curMs = _positionMs.value
      if (curMs < startMs || curMs >= endMs) {
        seekToFraction(region.startFraction)
      }
    }

    when (src) {
      is AudioSource.UriSource -> {
        val mp = mediaPlayer ?: return
        try {
          mp.isLooping = _isLooping.value
          mp.start()
          _isPlaying.value = true
          startMediaPlayerPolling()
        } catch (e: Exception) {
          e.printStackTrace()
          _isPlaying.value = false
        }
      }

      is AudioSource.PcmSource -> {
        startPcmPlayback(src)
      }
    }
  }

  fun pause() {
    if (!_isPlaying.value) return
    _isPlaying.value = false
    progressPollJob?.cancel()
    playbackJob?.cancel()

    mediaPlayer?.let { mp ->
      try {
        if (mp.isPlaying) {
          mp.pause()
        }
      } catch (_: Exception) {}
    }

    synchronized(pcmLock) {
      audioTrack?.let { track ->
        try {
          track.pause()
          track.flush()
        } catch (_: Exception) {}
      }
    }
  }

  fun stop() {
    scrubController.cancelScrub(0f, _durationMs.value)
    _isScrubbing.value = false
    pause()
    pcmCursorSample = 0
    _positionMs.value = 0L
    _progress.value = 0f
    mediaPlayer?.let { mp ->
      try {
        mp.seekTo(0)
      } catch (_: Exception) {}
    }
  }

  fun beginScrub(initialFraction: Float) {
    val started = scrubController.startScrub(_isPlaying.value, initialFraction, _durationMs.value)
    if (!started || !_hasAudio.value) return
    _isScrubbing.value = true
    if (_isPlaying.value) {
      pause()
    }
    previewScrub(initialFraction)
  }

  fun previewScrub(fraction: Float) {
    val dur = _durationMs.value
    if (dur <= 0L || !_hasAudio.value) return
    val clamped = scrubController.updateScrub(fraction, dur)
    val targetMs = PlaybackMath.computeSeekTargetMs(clamped, dur)
    _progress.value = clamped
    _positionMs.value = targetMs
  }

  fun endScrub(fraction: Float) {
    val dur = _durationMs.value
    val (clamped, shouldResume) = scrubController.finishScrub(fraction, dur)
    _isScrubbing.value = false
    if (dur <= 0L || !_hasAudio.value) return
    seekToFraction(clamped)
    if (shouldResume) {
      play()
    }
  }

  fun seekToFraction(fraction: Float) {
    val dur = _durationMs.value
    if (dur <= 0L || !_hasAudio.value) return
    val clamped = PlaybackMath.clampFraction(fraction)
    val targetMs = PlaybackMath.computeSeekTargetMs(clamped, dur)

    _positionMs.value = targetMs
    _progress.value = clamped

    when (val src = activeSource) {
      is AudioSource.UriSource -> {
        try {
          mediaPlayer?.seekTo(targetMs.toInt())
        } catch (_: Exception) {}
      }

      is AudioSource.PcmSource -> {
        val newSample = PlaybackMath.computePcmSampleIndex(clamped, src.samples.size)
        val wasPlaying = _isPlaying.value
        if (wasPlaying) {
          playbackJob?.cancel()
          synchronized(pcmLock) {
            try {
              audioTrack?.pause()
              audioTrack?.flush()
            } catch (_: Exception) {}
          }
          pcmCursorSample = newSample
          startPcmPlayback(src)
        } else {
          pcmCursorSample = newSample
        }
      }

      null -> Unit
    }
  }

  fun toggleLoop() {
    val next = !_isLooping.value
    _isLooping.value = next
    try {
      mediaPlayer?.isLooping = next
    } catch (_: Exception) {}
  }

  private fun startMediaPlayerPolling() {
    progressPollJob?.cancel()
    progressPollJob = scope.launch(Dispatchers.Main) {
      while (isActive && _isPlaying.value) {
        if (!_isScrubbing.value) {
          val mp = mediaPlayer ?: break
          try {
            val rawPos = mp.currentPosition.toLong().coerceAtLeast(0L)
            val dur = mp.duration.toLong().let { if (it > 0L) it else _durationMs.value }
            if (dur > 0L) {
              val region = _loopRegion.value
              if (PlaybackMath.shouldLoopJump(rawPos, dur, _isLooping.value, region)) {
                val startMs = PlaybackMath.computeSeekTargetMs(region.startFraction, dur)
                try {
                  mp.seekTo(startMs.toInt())
                } catch (_: Exception) {}
                _durationMs.value = dur
                _positionMs.value = startMs
                _progress.value = PlaybackMath.computeNormalizedProgress(startMs, dur)
              } else {
                val safePos = PlaybackMath.advanceLoopPositionInRegionMs(rawPos, dur, _isLooping.value, region)
                _durationMs.value = dur
                _positionMs.value = safePos
                _progress.value = PlaybackMath.computeNormalizedProgress(safePos, dur)
              }
            }
          } catch (_: Exception) {
            break
          }
        }
        delay(16L) // ~60 FPS sync
      }
    }
  }

  private fun startPcmPlayback(src: AudioSource.PcmSource) {
    playbackJob?.cancel()
    val samples = src.samples
    val sampleRate = src.sampleRate
    if (samples.isEmpty()) return

    val minBufBytes = AudioTrack.getMinBufferSize(
      sampleRate,
      AudioFormat.CHANNEL_OUT_MONO,
      AudioFormat.ENCODING_PCM_16BIT
    ).coerceAtLeast(4096)

    synchronized(pcmLock) {
      if (audioTrack == null) {
        audioTrack = AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(minBufBytes * 2)
          .setTransferMode(AudioTrack.MODE_STREAM)
          .build()
      }
      audioTrack?.play()
    }

    _isPlaying.value = true
    playbackJob = scope.launch(Dispatchers.IO) {
      val chunkFloats = 735 // ~16.6ms at 44.1kHz for tight 60 FPS progress reporting
      val shortChunk = ShortArray(chunkFloats)
      try {
        while (isActive && _isPlaying.value) {
          if (_isScrubbing.value) {
            delay(16L)
            continue
          }
          val cursor = pcmCursorSample
          val region = _loopRegion.value
          val activeLoopBound = _isLooping.value && region.enabled
          val loopStartSample = if (activeLoopBound) {
            PlaybackMath.computePcmSampleIndex(region.startFraction, samples.size)
          } else 0
          val loopEndSample = if (activeLoopBound) {
            PlaybackMath.computePcmSampleIndex(region.endFraction, samples.size).coerceAtLeast(loopStartSample + 1)
          } else samples.size

          if (activeLoopBound && (cursor < loopStartSample || cursor >= loopEndSample)) {
            pcmCursorSample = loopStartSample
            val loopStartMs = PlaybackMath.computeSeekTargetMs(region.startFraction, _durationMs.value)
            _positionMs.value = loopStartMs
            _progress.value = region.startFraction
            continue
          }

          if (cursor >= samples.size) {
            if (_isLooping.value) {
              pcmCursorSample = loopStartSample
              val startPosMs = PlaybackMath.computeSeekTargetMs(if (activeLoopBound) region.startFraction else 0f, _durationMs.value)
              _positionMs.value = startPosMs
              _progress.value = if (activeLoopBound) region.startFraction else 0f
              continue
            } else {
              _isPlaying.value = false
              pcmCursorSample = 0
              _positionMs.value = 0L
              _progress.value = 0f
              break
            }
          }

          val maxBound = if (activeLoopBound) loopEndSample else samples.size
          val count = (maxBound - cursor).coerceAtLeast(0).coerceAtMost(chunkFloats)
          if (count <= 0) {
            pcmCursorSample = loopStartSample
            continue
          }
          for (i in 0 until count) {
            val clamped = samples[cursor + i].coerceIn(-1f, 1f)
            shortChunk[i] = (clamped * 32767f).toInt().toShort()
          }

          val written = synchronized(pcmLock) {
            audioTrack?.write(shortChunk, 0, count) ?: -1
          }
          if (written <= 0) break

          pcmCursorSample = cursor + count
          if (!_isScrubbing.value) {
            val durMs = _durationMs.value
            val posMs = ((pcmCursorSample.toDouble() / sampleRate.toDouble()) * 1000.0).roundToLong()
            val safePos = PlaybackMath.advanceLoopPositionInRegionMs(posMs, durMs, _isLooping.value, region)
            _positionMs.value = safePos
            _progress.value = PlaybackMath.computeNormalizedProgress(safePos, durMs)
          }
        }
      } catch (e: Exception) {
        e.printStackTrace()
      }
    }
  }

  private fun releaseActiveEngines() {
    _isPlaying.value = false
    _isScrubbing.value = false
    scrubController.cancelScrub(0f, 0L)
    progressPollJob?.cancel()
    playbackJob?.cancel()
    progressPollJob = null
    playbackJob = null

    try {
      mediaPlayer?.stop()
    } catch (_: Exception) {}
    try {
      mediaPlayer?.release()
    } catch (_: Exception) {}
    mediaPlayer = null

    synchronized(pcmLock) {
      try {
        audioTrack?.stop()
      } catch (_: Exception) {}
      try {
        audioTrack?.release()
      } catch (_: Exception) {}
      audioTrack = null
    }
  }

  fun release() {
    synchronized(engineLock) {
      loadJob?.cancel()
      ++loadGeneration
    }
    releaseActiveEngines()
    activeSource = null
    _loopRegion.value = LoopRegion()
    _hasAudio.value = false
    _positionMs.value = 0L
    _durationMs.value = 0L
    _progress.value = 0f
    _playbackError.value = null
  }
}
