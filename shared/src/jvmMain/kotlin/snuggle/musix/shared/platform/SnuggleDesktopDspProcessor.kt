package snuggle.musix.shared.platform

import snuggle.musix.dsp.core.BiquadFilter
import snuggle.musix.dsp.core.models.FilterType
import snuggle.musix.shared.model.SnuggleAudioDspState
import snuggle.musix.shared.model.SnuggleEqualizerState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Real-time stereo PCM DSP processor for Desktop powered by :dsp-core BiquadFilter:
 *  - 10-band graphic/parametric EQ + preamp
 *  - Low-shelf Bass Boost
 *  - True Spatial 8D Rotating Stereo Orbit (equal-power pan + Haas ITD delay)
 *  - Stereo Schroeder/Progenitor Studio Reverb (4 decorrelated combs + 2 allpasses per channel)
 *  - Soft-knee limiter to prevent digital clipping
 */
class SnuggleDesktopDspProcessor(private val sampleRate: Int = 44100) {

  private val eqFreqs = doubleArrayOf(31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)

  @Volatile private var eqState: SnuggleEqualizerState = SnuggleEqualizerState()
  @Volatile private var dspState: SnuggleAudioDspState = SnuggleAudioDspState()
  @Volatile private var eqFilters: Array<BiquadFilter> = emptyArray()
  @Volatile private var bassFilter: BiquadFilter? = null
  @Volatile private var preampLinear: Double = 1.0
  @Volatile private var masterVolume: Double = 0.85

  // 8D orbital phase & Haas ITD delay line (max 32ms ~ 1411 samples @ 44.1kHz)
  private var orbitPhase = 0.0
  private val itdSize = (sampleRate * 0.032).toInt().coerceAtLeast(256)
  private val itdBufL = DoubleArray(itdSize)
  private val itdBufR = DoubleArray(itdSize)
  private var itdPos = 0

  // Stereo reverb (4 parallel combs + 2 series allpasses per channel, prime-ish lengths)
  private val combLengthsL = intArrayOf(1557, 1617, 1491, 1422)
  private val combLengthsR = intArrayOf(1580, 1640, 1514, 1445)
  private val allpassLengthsL = intArrayOf(225, 556)
  private val allpassLengthsR = intArrayOf(248, 579)
  private val combsL = Array(combLengthsL.size) { DoubleArray(combLengthsL[it]) }
  private val combsR = Array(combLengthsR.size) { DoubleArray(combLengthsR[it]) }
  private val combIdxL = IntArray(combLengthsL.size)
  private val combIdxR = IntArray(combLengthsR.size)
  private val combLpL = DoubleArray(combLengthsL.size)
  private val combLpR = DoubleArray(combLengthsR.size)
  private val apL = Array(allpassLengthsL.size) { DoubleArray(allpassLengthsL[it]) }
  private val apR = Array(allpassLengthsR.size) { DoubleArray(allpassLengthsR[it]) }
  private val apIdxL = IntArray(allpassLengthsL.size)
  private val apIdxR = IntArray(allpassLengthsR.size)

  private val configLock = Any()

  fun updateEqualizer(state: SnuggleEqualizerState) = synchronized(configLock) {
    eqState = state
    preampLinear = if (state.enabled) 10.0.pow(state.preampDb.toDouble() / 20.0) else 1.0
    eqFilters = if (state.enabled) {
      Array(eqFreqs.size) { idx ->
        val gain = state.bandsDb.getOrElse(idx) { 0f }.toDouble().coerceIn(-12.0, 12.0)
        val type = when (idx) {
          0 -> FilterType.LSC
          eqFreqs.lastIndex -> FilterType.HSC
          else -> FilterType.PK
        }
        BiquadFilter(sampleRate = sampleRate, frequency = eqFreqs[idx], gain = gain, q = 1.41, filterType = type)
      }
    } else {
      emptyArray()
    }
  }

  fun updateDsp(state: SnuggleAudioDspState) = synchronized(configLock) {
    dspState = state
    bassFilter = if (state.bassBoostDb > 0.1f) {
      BiquadFilter(
        sampleRate = sampleRate,
        frequency = 95.0,
        gain = state.bassBoostDb.toDouble().coerceIn(0.0, 12.0),
        q = 0.85,
        filterType = FilterType.LSC,
      )
    } else {
      null
    }
  }

  fun setVolume(volume: Float) {
    masterVolume = volume.toDouble().coerceIn(0.0, 1.0)
  }

  fun resetBuffers() = synchronized(configLock) {
    itdBufL.fill(0.0)
    itdBufR.fill(0.0)
    itdPos = 0
    combsL.forEach { it.fill(0.0) }
    combsR.forEach { it.fill(0.0) }
    combLpL.fill(0.0)
    combLpR.fill(0.0)
    apL.forEach { it.fill(0.0) }
    apR.forEach { it.fill(0.0) }
    eqFilters.forEach { it.reset() }
    bassFilter?.reset()
  }

  /**
   * Processes interleaved 16-bit signed little-endian stereo PCM bytes IN PLACE.
   */
  fun processPcmS16LE(buffer: ByteArray, length: Int) {
    val eq = eqFilters
    val bass = bassFilter
    val dsp = dspState
    val pre = preampLinear
    val vol = masterVolume
    val hasActiveEq = eq.isNotEmpty() && (abs(pre - 1.0) > 0.005 || eqState.bandsDb.any { abs(it) > 0.05f })
    val do8d = dsp.spatial8dEnabled
    val doReverb = dsp.reverbEnabled && dsp.reverbMix > 0.01f
    val hasBass = bass != null && dsp.bassBoostDb > 0.1f

    // Transparent Flat bypass: zero Biquad / tanh / float-reverb overhead or distortion
    if (!hasActiveEq && !hasBass && !do8d && !doReverb) {
      if (vol >= 0.999) return
      var i = 0
      val end = length - (length % 4)
      while (i < end) {
        val sL = ((buffer[i].toInt() and 0xFF) or (buffer[i + 1].toInt() shl 8)).toShort()
        val sR = ((buffer[i + 2].toInt() and 0xFF) or (buffer[i + 3].toInt() shl 8)).toShort()
        val outL = (sL * vol).toInt().coerceIn(-32768, 32767)
        val outR = (sR * vol).toInt().coerceIn(-32768, 32767)
        buffer[i] = (outL and 0xFF).toByte()
        buffer[i + 1] = ((outL shr 8) and 0xFF).toByte()
        buffer[i + 2] = (outR and 0xFF).toByte()
        buffer[i + 3] = ((outR shr 8) and 0xFF).toByte()
        i += 4
      }
      return
    }

    val orbitStep = (2.0 * PI * dsp.spatial8dSpeedHz.toDouble().coerceIn(0.04, 0.8)) / sampleRate
    val revMix = dsp.reverbMix.toDouble().coerceIn(0.0, 0.85)
    val revFeedback = (0.72 + dsp.reverbRoomSize.toDouble().coerceIn(0.0, 1.0) * 0.22).coerceAtMost(0.94)
    val revDamp = 0.28
    val maxItdSamples = (sampleRate * 0.0012).toInt().coerceAtLeast(12)
    val effectHeadroom = if (hasActiveEq || do8d || doReverb || hasBass) 0.88 else 1.0

    var i = 0
    val end = length - (length % 4)
    while (i < end) {
      val sL = ((buffer[i].toInt() and 0xFF) or (buffer[i + 1].toInt() shl 8)).toShort()
      val sR = ((buffer[i + 2].toInt() and 0xFF) or (buffer[i + 3].toInt() shl 8)).toShort()
      var l = (sL / 32768.0) * pre * effectHeadroom
      var r = (sR / 32768.0) * pre * effectHeadroom

      // 1. :dsp-core 10-band Biquad EQ
      if (hasActiveEq) {
        for (k in eq.indices) {
          val pair = eq[k].processStereo(l, r)
          l = pair.first
          r = pair.second
        }
      }

      // 2. :dsp-core Bass Boost low-shelf
      if (bass != null) {
        val bp = bass.processStereo(l, r)
        l = bp.first
        r = bp.second
      }

      // 3. True Spatial 8D Rotating Stereo Orbit (equal-power pan + Haas ITD delay + subtle front/back warmth)
      if (do8d) {
        itdBufL[itdPos] = l
        itdBufR[itdPos] = r
        val panSin = sin(orbitPhase)         // -1 (left) .. +1 (right)
        val depthCos = cos(orbitPhase)       // +1 (front) .. -1 (back)
        orbitPhase += orbitStep
        if (orbitPhase >= 2.0 * PI) orbitPhase -= 2.0 * PI

        val angle = (panSin + 1.0) * 0.25 * PI // 0..pi/2
        val gainL = cos(angle)
        val gainR = sin(angle)
        val backAtten = 0.84 + 0.16 * (depthCos * 0.5 + 0.5)

        val delayL = ((panSin * 0.5 + 0.5) * maxItdSamples).toInt().coerceIn(0, itdSize - 1)
        val delayR = (((-panSin) * 0.5 + 0.5) * maxItdSamples).toInt().coerceIn(0, itdSize - 1)
        val delL = itdBufL[(itdPos - delayL + itdSize) % itdSize]
        val delR = itdBufR[(itdPos - delayR + itdSize) % itdSize]

        val mono = 0.5 * (delL + delR)
        val stereoWidth = 0.45 * (delL - delR)
        l = ((mono + stereoWidth) * gainL * backAtten) * 1.18
        r = ((mono - stereoWidth) * gainR * backAtten) * 1.18
        itdPos = (itdPos + 1) % itdSize
      }

      // 4. Stereo Progenitor-style Studio Reverb (decorrelated L/R combs + allpasses)
      if (doReverb) {
        val dryInL = l * 0.22
        val dryInR = r * 0.22
        var wetL = 0.0
        var wetR = 0.0
        for (c in combsL.indices) {
          val bufL = combsL[c]
          val idxL = combIdxL[c]
          val outL = bufL[idxL]
          combLpL[c] = outL * (1.0 - revDamp) + combLpL[c] * revDamp
          bufL[idxL] = dryInL + combLpL[c] * revFeedback
          combIdxL[c] = (idxL + 1) % bufL.size
          wetL += outL

          val bufR = combsR[c]
          val idxR = combIdxR[c]
          val outR = bufR[idxR]
          combLpR[c] = outR * (1.0 - revDamp) + combLpR[c] * revDamp
          bufR[idxR] = dryInR + combLpR[c] * revFeedback
          combIdxR[c] = (idxR + 1) % bufR.size
          wetR += outR
        }
        for (a in apL.indices) {
          val bL = apL[a]
          val iL = apIdxL[a]
          val bufOutL = bL[iL]
          bL[iL] = wetL + bufOutL * 0.5
          wetL = bufOutL - wetL
          apIdxL[a] = (iL + 1) % bL.size

          val bR = apR[a]
          val iR = apIdxR[a]
          val bufOutR = bR[iR]
          bR[iR] = wetR + bufOutR * 0.5
          wetR = bufOutR - wetR
          apIdxR[a] = (iR + 1) % bR.size
        }
        val dryMix = 1.0 - revMix * 0.35
        l = l * dryMix + wetL * revMix
        r = r * dryMix + wetR * revMix
      }

      // 5. Master volume + soft-knee limiter (tanh prevents harsh clipping)
      l *= vol
      r *= vol
      if (l > 0.92 || l < -0.92) l = tanh(l)
      if (r > 0.92 || r < -0.92) r = tanh(r)

      val outL = (l * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
      val outR = (r * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
      buffer[i] = (outL.toInt() and 0xFF).toByte()
      buffer[i + 1] = ((outL.toInt() shr 8) and 0xFF).toByte()
      buffer[i + 2] = (outR.toInt() and 0xFF).toByte()
      buffer[i + 3] = ((outR.toInt() shr 8) and 0xFF).toByte()
      i += 4
    }
  }
}
