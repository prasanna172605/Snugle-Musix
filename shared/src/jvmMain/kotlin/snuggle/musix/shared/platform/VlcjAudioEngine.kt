package snuggle.musix.shared.platform

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import snuggle.musix.shared.model.ResolvedAudioStream
import snuggle.musix.shared.model.SnuggleAudioDspState
import snuggle.musix.shared.model.SnuggleEqualizerState
import snuggle.musix.shared.model.SnugglePlaybackState
import snuggle.musix.shared.model.SnuggleTrack
import uk.co.caprica.vlcj.factory.MediaPlayerFactory
import uk.co.caprica.vlcj.factory.discovery.NativeDiscovery
import uk.co.caprica.vlcj.player.base.Equalizer
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter
import uk.co.caprica.vlcj.player.base.callback.AudioCallbackAdapter
import uk.co.caprica.vlcj.player.embedded.EmbeddedMediaPlayer
import uk.co.caprica.vlcj.player.embedded.videosurface.CallbackVideoSurface
import uk.co.caprica.vlcj.player.embedded.videosurface.VideoSurfaceAdapters
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormat
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormatCallback
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.RenderCallback
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.format.RV32BufferFormat
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicLong
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.SourceDataLine
import kotlin.math.abs
import kotlin.math.roundToInt

class VlcjAudioEngine : SnuggleAudioEngine {
  private val _playbackState = MutableStateFlow(SnugglePlaybackState())
  override val playbackState: StateFlow<SnugglePlaybackState> = _playbackState.asStateFlow()

  private val _videoFrame = MutableStateFlow<ImageBitmap?>(null)
  override val videoFrame: StateFlow<ImageBitmap?> = _videoFrame.asStateFlow()

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var tickerJob: Job? = null
  private var onCompleted: (() -> Unit)? = null
  private var onError: ((String) -> Unit)? = null
  private var onVideoError: ((String) -> Unit)? = null
  private var videoTimeoutJob: Job? = null
  @Volatile private var currentPlaybackRate: Float = 1.0f

  private var factory: MediaPlayerFactory? = null
  private var nativePlayer: MediaPlayer? = null
  private var dspPlayer: MediaPlayer? = null
  private var equalizer: Equalizer? = null

  private var videoFactory: MediaPlayerFactory? = null
  private var videoPlayer: EmbeddedMediaPlayer? = null
  private var videoRenderBuf = ByteArray(0)
  @Volatile private var videoWidth = 0
  @Volatile private var videoHeight = 0

  private val sampleRate = 48000
  private val channels = 2
  val dspProcessor = SnuggleDesktopDspProcessor(sampleRate)
  private var audioLine: SourceDataLine? = null
  private var pcmBuffer = ByteArray(16384)
  private val playbackGeneration = AtomicLong(0L)
  @Volatile var underrunCount: Long = 0L
    private set
  var isPcmDspActive: Boolean = false
    private set

  @Volatile private var activeUsesDsp: Boolean = false
  @Volatile private var currentEq: SnuggleEqualizerState = SnuggleEqualizerState()
  @Volatile private var currentDsp: SnuggleAudioDspState = SnuggleAudioDspState()
  @Volatile private var lastLoadedTrack: SnuggleTrack? = null
  @Volatile private var lastLoadedStream: ResolvedAudioStream? = null
  @Volatile private var lastVolume: Float = 0.85f

  private val activePlayer: MediaPlayer?
    get() = if (activeUsesDsp && dspPlayer != null) dspPlayer else nativePlayer

  var resolvedVlcDir: String? = null
    private set
  var isUsingBundledVlc: Boolean = false
    private set

  override val isAvailable: Boolean
  override val unavailableReason: String?

  init {
    var ok = false
    var reason: String? = null
    runCatching {
      val bundledCandidates = buildList {
        System.getProperty("compose.application.resources.dir")?.takeIf { it.isNotBlank() }?.let {
          add(File(it, "vlc"))
        }
        val userDir = System.getProperty("user.dir").orEmpty()
        if (userDir.isNotBlank()) {
          add(File(userDir, "app/resources/vlc"))
          add(File(userDir, "resources/vlc"))
          add(File(userDir, "vlc-natives/windows-x64/vlc"))
          add(File(userDir, "desktopApp/vlc-natives/windows-x64/vlc"))
        }
      }

      val bundledDir = bundledCandidates.firstOrNull { isValidVlcDir(it) }
      val disableSystem = System.getProperty("snuggle.disableSystemVlc") == "true"
      val systemDir = if (!disableSystem) {
        listOf(
          File("C:\\Program Files\\VideoLAN\\VLC"),
          File("C:\\Program Files (x86)\\VideoLAN\\VLC"),
          File("/usr/lib/x86_64-linux-gnu"),
          File("/Applications/VLC.app/Contents/MacOS/lib"),
        ).firstOrNull { isValidVlcDir(it) }
      } else null

      val vlcDir = bundledDir ?: systemDir
      val args = mutableListOf("--no-video", "--quiet", "--network-caching=350", "--http-reconnect")
      if (vlcDir != null) {
        NativeLibrary.addSearchPath("libvlc", vlcDir.absolutePath)
        NativeLibrary.addSearchPath("libvlccore", vlcDir.absolutePath)
        System.setProperty("jna.library.path", vlcDir.absolutePath)
        resolvedVlcDir = vlcDir.absolutePath
        isUsingBundledVlc = (vlcDir == bundledDir)
      } else if (!disableSystem) {
        NativeDiscovery().discover()
      } else {
        error("Bundled LibVLC runtime not found and system VLC fallback is disabled.")
      }

      val mpFactory = MediaPlayerFactory(*args.toTypedArray())
      // 1. Clean native WASAPI/DirectSound player for transparent Flat playback (zero amem clock slip!)
      val natMp = mpFactory.mediaPlayers().newMediaPlayer()
      attachPlayerEvents(natMp, isDsp = false)
      nativePlayer = natMp

      // 2. Custom PCM DSP player (amem -> :dsp-core Biquad EQ + 8D + Reverb -> frame-aligned 341ms SourceDataLine)
      val dMp = mpFactory.mediaPlayers().newMediaPlayer()
      val pcmOk = runCatching {
        val format = AudioFormat(AudioFormat.Encoding.PCM_SIGNED, sampleRate.toFloat(), 16, channels, channels * 2, sampleRate.toFloat(), false)
        val info = DataLine.Info(SourceDataLine::class.java, format)
        val line = (AudioSystem.getLine(info) as SourceDataLine).apply {
          open(format, 65536) // 16384 stereo frames (~341ms @ 48kHz), exact 4-byte frame aligned
          start()
        }
        audioLine = line
        dMp.audio().callback(
          "S16N",
          sampleRate,
          channels,
          object : AudioCallbackAdapter() {
            override fun play(mediaPlayer: MediaPlayer, samples: Pointer, sampleCount: Int, pts: Long) {
              val byteLen = sampleCount * channels * 2
              if (byteLen <= 0) return
              if (pcmBuffer.size < byteLen) {
                pcmBuffer = ByteArray(byteLen)
              }
              samples.read(0L, pcmBuffer, 0, byteLen)
              dspProcessor.processPcmS16LE(pcmBuffer, byteLen)
              runCatching {
                val active = audioLine
                if (active != null && active.isOpen) {
                  if (active.available() >= active.bufferSize - 4) {
                    underrunCount++
                  }
                  active.write(pcmBuffer, 0, byteLen)
                }
              }
            }

            override fun pause(mediaPlayer: MediaPlayer, pts: Long) {
              runCatching { audioLine?.stop() }
            }

            override fun resume(mediaPlayer: MediaPlayer, pts: Long) {
              runCatching { audioLine?.start() }
            }

            override fun flush(mediaPlayer: MediaPlayer, pts: Long) {
              dspProcessor.resetBuffers()
              runCatching { audioLine?.flush() }
            }

            override fun drain(mediaPlayer: MediaPlayer) {
              runCatching { audioLine?.drain() }
            }
          },
          true,
        )
        true
      }.onFailure { err ->
        println("[SnuggleVLC] PCM DSP callback unavailable: ${err.message}")
      }.getOrDefault(false)
      isPcmDspActive = pcmOk
      if (pcmOk) {
        attachPlayerEvents(dMp, isDsp = true)
        dspPlayer = dMp
      } else {
        runCatching { dMp.release() }
        equalizer = runCatching { mpFactory.equalizer().newEqualizer() }.getOrNull()
      }

      factory = mpFactory
      ok = true
      println("[SnuggleVLC] Initialized LibVLC (bundled=$isUsingBundledVlc, nativeWasapi=true, pcmDsp=$isPcmDspActive)")
    }.onFailure { err ->
      ok = false
      reason = "Desktop audio engine unavailable: ${err.message}"
      println("[SnuggleVLC] Failed to initialize: ${err.message}")
    }
    isAvailable = ok
    unavailableReason = reason
  }

  private fun attachPlayerEvents(mp: MediaPlayer, isDsp: Boolean) {
    mp.events().addMediaPlayerEventListener(
      object : MediaPlayerEventAdapter() {
        private val lastSeenGen = AtomicLong(0L)
        private fun isIgnored(): Boolean = (activeUsesDsp != isDsp) || (playbackGeneration.get() != lastSeenGen.get())

        override fun playing(mediaPlayer: MediaPlayer) {
          if (activeUsesDsp != isDsp) return
          lastSeenGen.set(playbackGeneration.get())
          if (isDsp) runCatching { audioLine?.start() }
          _playbackState.update { it.copy(isPlaying = true, isBuffering = false, errorMessage = null) }
          startTicker()
        }
        override fun paused(mediaPlayer: MediaPlayer) {
          if (isIgnored()) return
          _playbackState.update { it.copy(isPlaying = false, isBuffering = false) }
        }
        override fun stopped(mediaPlayer: MediaPlayer) {
          if (isIgnored()) return
          _playbackState.update { it.copy(isPlaying = false, isBuffering = false) }
          stopTicker()
        }
        override fun buffering(mediaPlayer: MediaPlayer, newCache: Float) {
          if (isIgnored()) return
          _playbackState.update { it.copy(isBuffering = newCache < 99f && !it.isPlaying) }
        }
        override fun timeChanged(mediaPlayer: MediaPlayer, newTime: Long) {
          if (isIgnored()) return
          _playbackState.update { it.copy(positionMs = newTime.coerceAtLeast(0L)) }
        }
        override fun lengthChanged(mediaPlayer: MediaPlayer, newLength: Long) {
          if (isIgnored()) return
          if (newLength > 0L) _playbackState.update { it.copy(durationMs = newLength) }
        }
        override fun finished(mediaPlayer: MediaPlayer) {
          if (isIgnored()) return
          _playbackState.update { it.copy(isPlaying = false, isBuffering = false) }
          stopTicker()
          scope.launch(Dispatchers.Main.immediate) { onCompleted?.invoke() }
        }
        override fun error(mediaPlayer: MediaPlayer) {
          if (isIgnored()) return
          val msg = "LibVLC playback error while streaming audio."
          println("[SnuggleVLC] $msg (bundled=$isUsingBundledVlc)")
          _playbackState.update { it.copy(isPlaying = false, isBuffering = false, errorMessage = msg) }
          stopTicker()
          scope.launch(Dispatchers.Main.immediate) { onError?.invoke(msg) }
        }
      },
    )
  }

  private fun isDspEffectRequested(): Boolean {
    val eq = currentEq
    val dsp = currentDsp
    val hasEq = eq.enabled && (abs(eq.preampDb) > 0.05f || eq.bandsDb.any { abs(it) > 0.05f })
    return isPcmDspActive && (hasEq || dsp.spatial8dEnabled || (dsp.reverbEnabled && dsp.reverbMix > 0.01f) || dsp.bassBoostDb > 0.1f)
  }

  private fun isValidVlcDir(dir: File): Boolean =
    dir.isDirectory && File(dir, "libvlc.dll").isFile

  private fun startTicker() {
    tickerJob?.cancel()
    tickerJob = scope.launch {
      while (isActive) {
        val mp = activePlayer ?: break
        val t = runCatching { mp.status().time() }.getOrDefault(-1L)
        val len = runCatching { mp.status().length() }.getOrDefault(-1L)
        if (t >= 0L || len > 0L) {
          _playbackState.update { st ->
            st.copy(
              positionMs = if (t >= 0L) t else st.positionMs,
              durationMs = if (len > 0L) len else st.durationMs,
            )
          }
        }
        delay(250)
      }
    }
  }

  private fun stopTicker() {
    tickerJob?.cancel()
    tickerJob = null
  }

  override fun loadAndPlay(track: SnuggleTrack, stream: ResolvedAudioStream, initialVolume: Float) {
    lastLoadedTrack = track
    lastLoadedStream = stream
    lastVolume = initialVolume
    startStreamOnSelectedPlayer(track, stream, initialVolume, seekMs = 0L)
  }

  private fun startStreamOnSelectedPlayer(
    track: SnuggleTrack,
    stream: ResolvedAudioStream,
    initialVolume: Float,
    seekMs: Long,
  ) {
    val useDsp = isDspEffectRequested()
    val inactive = if (useDsp) nativePlayer else dspPlayer
    runCatching { inactive?.controls()?.stop() }
    activeUsesDsp = useDsp
    val mp = activePlayer ?: return

    playbackGeneration.incrementAndGet()
    stopTicker()
    _videoFrame.value = null
    dspProcessor.resetBuffers()
    dspProcessor.setVolume(initialVolume)
    if (useDsp) {
      runCatching { audioLine?.flush(); audioLine?.start() }
    } else {
      runCatching { audioLine?.stop(); audioLine?.flush() }
    }
    _playbackState.update {
      it.copy(
        currentTrack = track,
        isBuffering = true,
        isPlaying = false,
        positionMs = seekMs,
        durationMs = (track.durationSec ?: 0) * 1000L,
        volume = initialVolume,
        errorMessage = null,
        streamSourceLabel = stream.sourceLabel,
        streamMimeType = stream.mimeType,
        streamBitrateKbps = stream.bitrateKbps,
      )
    }

    val options = mutableListOf<String>()
    val ua = stream.headers["User-Agent"]
    val isLocal = !stream.url.startsWith("http://", ignoreCase = true) && !stream.url.startsWith("https://", ignoreCase = true)
    if (!isLocal) {
      if (!ua.isNullOrBlank()) options.add(":http-user-agent=$ua")
      options.add(":http-reconnect=true")
      options.add(":network-caching=350")
    }
    if (seekMs > 0L) {
      options.add(":start-time=${seekMs / 1000.0}")
    }
    runCatching {
      if (useDsp) {
        mp.audio().setVolume(100)
      } else {
        mp.audio().setVolume((initialVolume.coerceIn(0f, 1f) * 100f).roundToInt().coerceIn(0, 100))
      }
      val started = mp.media().play(stream.url, *options.toTypedArray())
      println("[SnuggleVLC] play('${track.title}') started=$started route=${if (useDsp) "PCM_DSP" else "NATIVE_WASAPI"} source=${stream.sourceLabel} bitrate=${stream.bitrateKbps ?: 0}kbps")
    }.onFailure { err ->
      val msg = "Playback start failed: ${err.message}"
      _playbackState.update { it.copy(isBuffering = false, isPlaying = false, errorMessage = msg) }
      scope.launch(Dispatchers.Main.immediate) { onError?.invoke(msg) }
    }
  }

  private fun switchRouteIfNeeded() {
    val desiredDsp = isDspEffectRequested()
    if (desiredDsp == activeUsesDsp) return
    val tr = lastLoadedTrack ?: return
    val st = lastLoadedStream ?: return
    val curPos = _playbackState.value.positionMs
    val wasPlaying = _playbackState.value.isPlaying
    startStreamOnSelectedPlayer(tr, st, lastVolume, seekMs = curPos)
    if (!wasPlaying) {
      scope.launch {
        delay(120)
        pause()
      }
    }
  }

  override fun play() {
    activePlayer?.let { mp ->
      if (activeUsesDsp) runCatching { audioLine?.start() }
      runCatching { mp.controls().play() }
      runCatching { videoPlayer?.controls()?.play() }
    }
  }

  override fun pause() {
    runCatching { activePlayer?.controls()?.setPause(true) }
    runCatching { videoPlayer?.controls()?.setPause(true) }
  }

  override fun setPlaybackSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.5f, 2.0f)
    currentPlaybackRate = clamped
    runCatching { activePlayer?.controls()?.setRate(clamped) }
    runCatching { videoPlayer?.controls()?.setRate(clamped) }
  }

  override fun seekTo(positionMs: Long) {
    val pos = positionMs.coerceAtLeast(0L)
    dspProcessor.resetBuffers()
    runCatching {
      if (activeUsesDsp) audioLine?.flush()
      activePlayer?.controls()?.setTime(pos)
      videoPlayer?.controls()?.setTime(pos)
    }
    _playbackState.update { it.copy(positionMs = pos) }
  }

  override fun setVolume(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    lastVolume = clamped
    if (activeUsesDsp) {
      dspProcessor.setVolume(clamped)
    } else {
      runCatching { nativePlayer?.audio()?.setVolume((clamped * 100f).roundToInt().coerceIn(0, 100)) }
    }
    _playbackState.update { it.copy(volume = clamped) }
  }

  override fun applyEqualizer(eq: SnuggleEqualizerState) {
    currentEq = eq
    dspProcessor.updateEqualizer(eq)
    switchRouteIfNeeded()
    if (!activeUsesDsp && equalizer != null) {
      runCatching { nativePlayer?.audio()?.setEqualizer(null) }
    }
  }

  override fun applyAudioDsp(dsp: SnuggleAudioDspState) {
    currentDsp = dsp
    dspProcessor.updateDsp(dsp)
    switchRouteIfNeeded()
  }

  override fun attachVideoStream(stream: ResolvedAudioStream, positionMs: Long, isPlaying: Boolean) {
    videoTimeoutJob?.cancel()
    _videoFrame.value = null
    scope.launch {
      runCatching {
        val vf = videoFactory ?: MediaPlayerFactory("--quiet", "--no-audio", "--network-caching=350", "--http-reconnect").also { videoFactory = it }
        val vp = videoPlayer ?: vf.mediaPlayers().newEmbeddedMediaPlayer().also { mp ->
          val surface = CallbackVideoSurface(
            object : BufferFormatCallback {
              override fun getBufferFormat(sourceWidth: Int, sourceHeight: Int): BufferFormat {
                val w = sourceWidth.coerceAtLeast(16)
                val h = sourceHeight.coerceAtLeast(16)
                videoWidth = w
                videoHeight = h
                return RV32BufferFormat(w, h)
              }
              override fun allocatedBuffers(buffers: Array<ByteBuffer>) {}
            },
            object : RenderCallback {
              override fun display(mediaPlayer: MediaPlayer, nativeBuffers: Array<ByteBuffer>, bufferFormat: BufferFormat) {
                val w = bufferFormat.width
                val h = bufferFormat.height
                val buf = nativeBuffers.firstOrNull() ?: return
                val needed = w * h * 4
                buf.rewind()
                if (needed <= 0 || buf.remaining() < needed) return
                if (videoRenderBuf.size != needed) videoRenderBuf = ByteArray(needed)
                buf.get(videoRenderBuf, 0, needed)
                val img = Image.makeRaster(
                  ImageInfo(w, h, ColorType.BGRA_8888, ColorAlphaType.OPAQUE),
                  videoRenderBuf,
                  w * 4,
                )
                videoTimeoutJob?.cancel()
                _videoFrame.value = img.toComposeImageBitmap()
              }
            },
            true,
            VideoSurfaceAdapters.getVideoSurfaceAdapter(),
          )
          mp.videoSurface().set(surface)
          mp.events().addMediaPlayerEventListener(object : MediaPlayerEventAdapter() {
            override fun playing(mediaPlayer: MediaPlayer) {
              scope.launch {
                delay(40)
                runCatching {
                  if (currentPlaybackRate != 1.0f) mediaPlayer.controls().setRate(currentPlaybackRate)
                  val audioPos = _playbackState.value.positionMs
                  val vPos = mediaPlayer.status().time()
                  if (audioPos > 400L && abs(vPos - audioPos) > 450L) {
                    mediaPlayer.controls().setTime(audioPos)
                  }
                }
              }
            }

            override fun error(mediaPlayer: MediaPlayer) {
              videoTimeoutJob?.cancel()
              _videoFrame.value = null
              scope.launch(Dispatchers.Main.immediate) {
                onVideoError?.invoke("Video decoder failed for this track")
              }
            }
          })
          videoPlayer = mp
        }

        val options = mutableListOf<String>()
        stream.headers["User-Agent"]?.takeIf { it.isNotBlank() }?.let { options.add(":http-user-agent=$it") }
        options.add(":http-reconnect=true")
        options.add(":network-caching=350")
        val started = vp.media().play(stream.url, *options.toTypedArray())
        if (!started) {
          onVideoError?.invoke("Unable to start video playback")
          return@launch
        }
        if (!isPlaying) {
          delay(120)
          vp.controls().setPause(true)
        }
        videoTimeoutJob?.cancel()
        videoTimeoutJob = scope.launch {
          delay(8500L)
          if (_videoFrame.value == null) {
            runCatching { videoPlayer?.controls()?.stop() }
            withContext(Dispatchers.Main.immediate) {
              onVideoError?.invoke("Video stream unavailable or timed out")
            }
          }
        }
      }.onFailure { err ->
        println("[SnuggleVLC] Video attach failed: ${err.message}")
        scope.launch(Dispatchers.Main.immediate) {
          onVideoError?.invoke("Video unavailable: ${err.message ?: "decoder error"}")
        }
      }
    }
  }

  override fun detachVideo() {
    videoTimeoutJob?.cancel()
    runCatching { videoPlayer?.controls()?.stop() }
    _videoFrame.value = null
  }

  override fun stop() {
    playbackGeneration.incrementAndGet()
    stopTicker()
    _videoFrame.value = null
    dspProcessor.resetBuffers()
    detachVideo()
    runCatching {
      audioLine?.stop()
      audioLine?.flush()
      nativePlayer?.controls()?.stop()
      dspPlayer?.controls()?.stop()
    }
    _playbackState.update { it.copy(currentTrack = null, isPlaying = false, isBuffering = false, positionMs = 0L) }
  }

  override fun setOnTrackCompleted(listener: () -> Unit) {
    onCompleted = listener
  }

  override fun setOnPlaybackError(listener: (String) -> Unit) {
    onError = listener
  }

  override fun setOnVideoError(listener: (String) -> Unit) {
    onVideoError = listener
  }

  override fun release() {
    stopTicker()
    runCatching {
      videoPlayer?.controls()?.stop()
      videoPlayer?.release()
      videoFactory?.release()
      nativePlayer?.controls()?.stop()
      nativePlayer?.release()
      dspPlayer?.controls()?.stop()
      dspPlayer?.release()
      audioLine?.stop()
      audioLine?.close()
      equalizer = null
      factory?.release()
    }
  }
}
