package com.example.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.util.Log
import com.example.model.EqBand
import com.example.model.EqualizerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/**
 * Bridges ExoPlayer's audioSessionId inside PlaybackService with the UI / EqualizerController.
 */
object PlaybackSessionBridge {
  private val _audioSessionId = MutableStateFlow(0)
  val audioSessionId: StateFlow<Int> = _audioSessionId.asStateFlow()

  fun updateAudioSessionId(sessionId: Int) {
    if (sessionId > 0) {
      _audioSessionId.value = sessionId
    }
  }
}

/**
 * Manages real Android AudioEffect DSP (5-band Equalizer, BassBoost, Virtualizer)
 * bound to ExoPlayer's active audio session ID.
 */
class AudioEqualizerController {
  private var equalizer: Equalizer? = null
  private var bassBoost: BassBoost? = null
  private var virtualizer: Virtualizer? = null
  private var boundSessionId: Int = 0
  private var lastAppliedState: EqualizerState = EqualizerState()

  private val _hardwareAttached = MutableStateFlow(false)
  val hardwareAttached: StateFlow<Boolean> = _hardwareAttached.asStateFlow()

  private val _hardwareBands = MutableStateFlow<List<EqBand>>(emptyList())
  val hardwareBands: StateFlow<List<EqBand>> = _hardwareBands.asStateFlow()

  fun attachToSession(sessionId: Int, currentState: EqualizerState) {
    lastAppliedState = currentState
    if (sessionId <= 0) return
    if (sessionId == boundSessionId && equalizer != null) {
      applyState(currentState)
      return
    }

    release()
    boundSessionId = sessionId

    val eqOk = runCatching {
      Equalizer(0, sessionId).apply {
        enabled = currentState.enabled
      }
    }.onFailure {
      Log.w("AudioEqualizer", "Equalizer unavailable on session $sessionId: ${it.message}")
    }.getOrNull()

    equalizer = eqOk
    _hardwareAttached.value = eqOk != null

    if (eqOk != null) {
      runCatching {
        val count = eqOk.numberOfBands.toInt()
        val bands = (0 until count).map { idx ->
          val hz = (eqOk.getCenterFreq(idx.toShort()) / 1000).coerceAtLeast(1)
          val label = if (hz >= 1000) {
            val k = hz / 1000f
            if (k % 1f == 0f) "${k.toInt()} kHz" else String.format(java.util.Locale.US, "%.1f kHz", k)
          } else {
            "$hz Hz"
          }
          EqBand(
            index = idx,
            label = label,
            centerFreqHz = hz,
            gainDb = currentState.bands.getOrNull(idx)?.gainDb ?: 0f,
          )
        }
        _hardwareBands.value = bands
      }
    }

    bassBoost = runCatching {
      BassBoost(0, sessionId).apply {
        enabled = currentState.enabled && currentState.bassBoostStrength > 0.01f
      }
    }.getOrNull()

    virtualizer = runCatching {
      Virtualizer(0, sessionId).apply {
        enabled = currentState.enabled && currentState.virtualizerStrength > 0.01f
      }
    }.getOrNull()

    applyState(currentState)
  }

  fun applyState(state: EqualizerState) {
    lastAppliedState = state
    val eq = equalizer
    if (eq != null) {
      runCatching {
        eq.enabled = state.enabled
        val range = eq.bandLevelRange
        val minMb = range[0].toInt()
        val maxMb = range[1].toInt()
        val hwBands = eq.numberOfBands.toInt()

        for (i in 0 until hwBands) {
          val sourceIdx = if (hwBands == state.bands.size) {
            i
          } else {
            ((i.toFloat() / (hwBands - 1).coerceAtLeast(1)) * (state.bands.size - 1)).roundToInt()
          }
          val gainDb = state.bands.getOrNull(sourceIdx)?.gainDb ?: 0f
          // Map -12..+12 dB to hardware millibel range (typically -1500..+1500)
          val targetMb = (gainDb * 100f).roundToInt().coerceIn(minMb, maxMb).toShort()
          eq.setBandLevel(i.toShort(), targetMb)
        }
      }.onFailure {
        Log.w("AudioEqualizer", "Failed applying EQ bands: ${it.message}")
      }
    }

    bassBoost?.let { bb ->
      runCatching {
        val active = state.enabled && state.bassBoostStrength > 0.01f
        bb.enabled = active
        if (bb.strengthSupported) {
          val strength = (state.bassBoostStrength * 1000f).roundToInt().coerceIn(0, 1000).toShort()
          bb.setStrength(strength)
        }
      }
    }

    virtualizer?.let { virt ->
      runCatching {
        val active = state.enabled && state.virtualizerStrength > 0.01f
        virt.enabled = active
        if (virt.strengthSupported) {
          val strength = (state.virtualizerStrength * 1000f).roundToInt().coerceIn(0, 1000).toShort()
          virt.setStrength(strength)
        }
      }
    }
  }

  fun release() {
    runCatching { equalizer?.release() }
    runCatching { bassBoost?.release() }
    runCatching { virtualizer?.release() }
    equalizer = null
    bassBoost = null
    virtualizer = null
    boundSessionId = 0
    _hardwareAttached.value = false
  }
}
