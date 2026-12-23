package snuggle.musix.shared.state

import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import snuggle.musix.shared.model.*
import snuggle.musix.shared.platform.*
import kotlin.random.Random

data class SnuggleUiState(
  val destination: SnuggleDestination = SnuggleDestination.Home,
  val backStack: List<SnuggleDestination> = emptyList(),
  val isFullPlayerOpen: Boolean = false,
  val isLoadingHome: Boolean = true,
  val isRefreshingHome: Boolean = false,
  val homeRefreshCount: Int = 0,
  val lastHomeRefreshAtMs: Long = 0L,
  val homeError: String? = null,
  val activeHomeMood: String? = null,
  val homeFeed: SnuggleHomeFeed = SnuggleHomeFeed(),
  val searchQuery: String = "",
  val searchFilter: SnuggleSearchFilter = SnuggleSearchFilter.ALL,
  val searchHistory: List<String> = emptyList(),
  val isSearching: Boolean = false,
  val searchError: String? = null,
  val searchResults: SnuggleSearchResults = SnuggleSearchResults(),
  val isLoadingPlaylist: Boolean = false,
  val isLoadingArtist: Boolean = false,
  val artistError: String? = null,
  val activeArtistDetail: SnuggleArtistDetail? = null,
  val pendingArtistPickerArtists: List<SnuggleArtistRef> = emptyList(),
  val isLoadingAlbum: Boolean = false,
  val activeAlbumDetail: SnuggleAlbumDetail? = null,
  val songDetailTrack: SnuggleTrack? = null,
  val songDnaTrack: SnuggleTrack? = null,
  val isLoadingSongDna: Boolean = false,
  val songDnaData: SnuggleSongDnaData? = null,
  val shareTarget: SnuggleSharePayload? = null,
  val playlistPickerTrack: SnuggleTrack? = null,
  val customLyricsEditorTrack: SnuggleTrack? = null,
  val showSpeedPitchDialog: Boolean = false,
  val showSleepTimerDialog: Boolean = false,
  val showShortcutsDialog: Boolean = false,
  val searchFocusNonce: Int = 0,
  val sleepTimerRemainingSec: Int = 0,
  val downloadedTracks: List<SnuggleTrack> = emptyList(),
  val customLyrics: Map<String, String> = emptyMap(),
  val miniPlayerDismissed: Boolean = false,
  val likedSongs: List<SnuggleTrack> = emptyList(),
  val dislikedSongs: List<SnuggleTrack> = emptyList(),
  val blockedArtists: List<SnuggleBlockedArtist> = emptyList(),
  val followedArtists: List<SnuggleArtistSummary> = emptyList(),
  val sidebarHistoryArtists: List<SnuggleArtistSummary> = emptyList(),
  val userPlaylists: List<SnuggleUserPlaylist> = emptyList(),
  val history: List<SnuggleTrack> = emptyList(),
  val settings: SnuggleSettingsState = SnuggleSettingsState(),
  val playback: SnugglePlaybackState = SnugglePlaybackState(),
  val lyrics: List<SnuggleLyricsLine> = emptyList(),
  val isLoadingLyrics: Boolean = false,
  val videoModeEnabled: Boolean = false,
  val bestPartStartMs: Long? = null,
  val bestPartSource: String? = null,
  val artworkSeedColor: Color? = null,
  val pageAmbientColor: Color? = null,
  val connect: SnuggleConnectState = SnuggleConnectState(),
  val listenTogether: SnuggleListenTogetherState = SnuggleListenTogetherState(),
  val spotify: SnuggleSpotifyState = SnuggleSpotifyState(),
  val storageSizeBytes: Long = 0L,
  val statusBanner: String? = null,
  val engineUnavailableReason: String? = null,
) {
  val activeRegion: RegionProfile
    get() = RegionProfile.fromCode(settings.regionCode)

  fun isLiked(trackId: String): Boolean = likedSongs.any { it.id == trackId }
  fun isDisliked(trackId: String): Boolean = dislikedSongs.any { it.id == trackId }
  fun isArtistBlocked(nameOrId: String): Boolean = blockedArtists.any {
    it.id.equals(nameOrId, ignoreCase = true) || nameOrId.contains(it.name, ignoreCase = true)
  }
  fun isArtistFollowed(artistId: String): Boolean = followedArtists.any { it.id == artistId }
  fun isDownloaded(trackId: String): Boolean = downloadedTracks.any { it.id == trackId }
}

class SnuggleAppController(
  private val backend: SnuggleBackend = createDefaultBackend(),
  private val audioEngine: SnuggleAudioEngine = createDefaultAudioEngine(),
  private val localStore: SnuggleLocalStore = createDefaultLocalStore(),
  private val connectBridge: SnuggleConnectBridge = createDefaultConnectBridge(),
  private val listenTogetherBridge: SnuggleListenTogetherBridge = createDefaultListenTogetherBridge(),
  private val spotifyBridge: SnuggleSpotifyBridge = createDefaultSpotifyBridge(),
  private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) {
  private val _uiState = MutableStateFlow(
    SnuggleUiState(engineUnavailableReason = audioEngine.unavailableReason),
  )
  val uiState: StateFlow<SnuggleUiState> = _uiState.asStateFlow()
  val videoFrame = audioEngine.videoFrame

  private var homeJob: Job? = null
  private var searchJob: Job? = null
  private var suggestJob: Job? = null
  private var playJob: Job? = null
  private var videoJob: Job? = null
  private var lyricsJob: Job? = null
  private var seedJob: Job? = null
  private var playlistJob: Job? = null
  private var bannerJob: Job? = null
  private var sidebarArtistsJob: Job? = null
  private var songDnaJob: Job? = null
  private var sleepTimerJob: Job? = null
  private val artistProfileCache = linkedMapOf<String, SnuggleArtistSummary>()

  private var currentQueue: List<SnuggleTrack> = emptyList()
  private var unshuffledQueue: List<SnuggleTrack> = emptyList()
  private var currentIndex: Int = -1
  private var shuffleEnabled: Boolean = false
  private var repeatMode: SnuggleRepeatMode = SnuggleRepeatMode.OFF
  private var currentVolume: Float = 0.85f
  private var pendingResumeSeekMs: Long = 0L
  private var lastPositionPersistMs: Long = 0L
  private val triedStreamLabels = mutableSetOf<String>()
  private var lastConnectPushMs: Long = 0L
  private var isApplyingListenTogetherSync: Boolean = false
  private var persistedSpotifySession: SnuggleSpotifySession? = null

  init {
    audioEngine.setOnTrackCompleted { handleTrackCompleted() }
    audioEngine.setOnVideoError { errMsg ->
      scope.launch(Dispatchers.Main.immediate) {
        audioEngine.detachVideo()
        _uiState.update { it.copy(videoModeEnabled = false) }
        showBanner(errMsg)
      }
    }
    audioEngine.setOnPlaybackError { errMsg ->
      val track = currentQueue.getOrNull(currentIndex)
      val currentSource = _uiState.value.playback.streamSourceLabel
      if (track != null && currentSource != null && triedStreamLabels.size < 4) {
        triedStreamLabels.add(currentSource)
        playJob?.cancel()
        playJob = scope.launch {
          val retry = backend.resolveAudioStreamExcluding(track.id, triedStreamLabels.toSet())
          retry.onSuccess { stream ->
            println("[SnugglePlayback] Retrying '${track.title}' via fallback ${stream.sourceLabel}")
            audioEngine.loadAndPlay(track, stream, currentVolume)
          }.onFailure {
            showBanner(errMsg)
          }
        }
      } else {
        showBanner(errMsg)
      }
    }
    scope.launch {
      audioEngine.playbackState.collect { engineState ->
        val expectedTrack = currentQueue.getOrNull(currentIndex)
        if (engineState.currentTrack != null && expectedTrack != null && engineState.currentTrack.id != expectedTrack.id) {
          // Ignore stale events from an outgoing track during atomic transitions
          return@collect
        }
        if (engineState.currentTrack == null && expectedTrack != null && _uiState.value.playback.isBuffering) {
          return@collect
        }
        val merged = engineState.copy(
          queue = currentQueue,
          currentIndex = currentIndex,
          shuffleEnabled = shuffleEnabled,
          repeatMode = repeatMode,
          volume = currentVolume,
          currentTrack = engineState.currentTrack ?: expectedTrack,
        )
        _uiState.update { state -> state.copy(playback = merged) }
        val now = currentTimeMillis()
        if (now - lastConnectPushMs > 1200L) {
          lastConnectPushMs = now
          connectBridge.updateLocalState(merged)
        }
        if (merged.currentTrack != null && merged.isPlaying && now - lastPositionPersistMs > 4500L) {
          lastPositionPersistMs = now
          persist()
        }
      }
    }
    scope.launch {
      connectBridge.state.collect { cState ->
        _uiState.update { it.copy(connect = cState) }
      }
    }
    connectBridge.setOnRemoteControl { action, posMs, vol ->
      scope.launch(Dispatchers.Main.immediate) {
        when (action) {
          "play" -> audioEngine.play()
          "pause" -> audioEngine.pause()
          "toggle" -> togglePlayPause()
          "next" -> skipNext()
          "previous" -> skipPrevious()
          "seek" -> if (posMs != null) seekTo(posMs)
          "volume" -> if (vol != null) setVolume(vol)
        }
      }
    }
    scope.launch {
      listenTogetherBridge.state.collect { ltState ->
        _uiState.update { it.copy(listenTogether = ltState) }
      }
    }
    scope.launch {
      spotifyBridge.state.collect { spState ->
        _uiState.update { it.copy(spotify = spState) }
      }
    }
    listenTogetherBridge.setOnRemotePlaybackEvent { action, track, posMs, shouldPlay ->
      if (isApplyingListenTogetherSync) return@setOnRemotePlaybackEvent
      isApplyingListenTogetherSync = true
      try {
        val currentId = _uiState.value.playback.currentTrack?.id
        when {
          track != null && (track.id != currentId || action == "change_track" || action == "sync_state") -> {
            if (track.id != currentId) {
              playTrack(track, listOf(track))
            }
            if (posMs > 0L) seekTo(posMs)
            if (!shouldPlay && _uiState.value.playback.isPlaying) audioEngine.pause()
          }
          action == "play" -> {
            if (kotlin.math.abs(_uiState.value.playback.positionMs - posMs) > 2000L) seekTo(posMs)
            if (!_uiState.value.playback.isPlaying) audioEngine.play()
          }
          action == "pause" -> {
            if (_uiState.value.playback.isPlaying) audioEngine.pause()
            if (kotlin.math.abs(_uiState.value.playback.positionMs - posMs) > 2000L) seekTo(posMs)
          }
          action == "seek" -> seekTo(posMs)
        }
      } finally {
        isApplyingListenTogetherSync = false
      }
    }
    connectBridge.setOnIncomingHandoff { current, queue, posMs, shouldPlay ->
      if (current != null) {
        val safeQueue = if (queue.any { it.id == current.id }) queue else listOf(current) + queue
        currentQueue = safeQueue
        currentIndex = safeQueue.indexOfFirst { it.id == current.id }.coerceAtLeast(0)
        playCurrentIndex(startPositionMs = posMs, autoPlay = shouldPlay)
        showBanner("Playback handed off to this device: ${current.title}")
      }
    }
    bootstrap()
  }

  private fun bootstrap() {
    scope.launch {
      val persisted = runCatching { localStore.load() }.getOrDefault(SnugglePersistedState())
      shuffleEnabled = persisted.settings.shuffleEnabled
      repeatMode = persisted.settings.repeatMode
      currentVolume = persisted.settings.volume.coerceIn(0f, 1f)
      audioEngine.setVolume(currentVolume)
      audioEngine.applyEqualizer(persisted.settings.equalizer)
      audioEngine.applyAudioDsp(persisted.settings.audioDsp)
      backend.setPreferredAudioQuality(persisted.settings.audioQuality)
      persistedSpotifySession = persisted.spotifySession
      spotifyBridge.restoreSession(persisted.spotifySession)
      if (persisted.spotifySession?.accessToken?.isNotBlank() == true) {
        scope.launch { spotifyBridge.fetchPlaylists() }
      }
      applyAppIconVariant(persisted.settings.iconVariant)
      connectBridge.start(persisted.settings.displayName.ifBlank { "Snuggle Desktop" })

      val bytes = runCatching { localStore.storageSizeBytes() }.getOrDefault(0L)
      val retained = if (!persisted.miniPlayerDismissed) persisted.retainedPlayback else null
      if (retained != null) {
        val q = retained.queue.ifEmpty { listOf(retained.track) }
        currentQueue = q
        currentIndex = q.indexOfFirst { it.id == retained.track.id }.coerceAtLeast(0)
        pendingResumeSeekMs = retained.positionMs.coerceAtLeast(0L)
      }
      audioEngine.setPlaybackSpeed(persisted.settings.playbackSpeed)
      _uiState.update {
        it.copy(
          likedSongs = persisted.likedSongs,
          dislikedSongs = persisted.dislikedSongs,
          downloadedTracks = persisted.downloadedTracks,
          customLyrics = persisted.customLyrics,
          miniPlayerDismissed = persisted.miniPlayerDismissed,
          blockedArtists = persisted.blockedArtists,
          followedArtists = persisted.followedArtists,
          userPlaylists = persisted.playlists,
          history = persisted.history,
          searchHistory = persisted.searchHistory,
          settings = persisted.settings,
          showShortcutsDialog = !persisted.settings.shortcutsGuideSeen,
          storageSizeBytes = bytes,
          homeFeed = persisted.cachedHomeFeed ?: SnuggleHomeFeed(regionCode = persisted.settings.regionCode),
          isLoadingHome = persisted.cachedHomeFeed == null || persisted.cachedHomeFeed.sections.isEmpty(),
          playback = it.playback.copy(
            currentTrack = retained?.track,
            queue = if (retained != null) currentQueue else emptyList(),
            currentIndex = if (retained != null) currentIndex else -1,
            positionMs = pendingResumeSeekMs,
            durationMs = retained?.track?.durationSec?.let { d -> d * 1000L } ?: 0L,
            isPlaying = false,
            isBuffering = false,
            volume = currentVolume,
            shuffleEnabled = shuffleEnabled,
            repeatMode = repeatMode,
          ),
        )
      }
      refreshHome(forceSpinner = persisted.cachedHomeFeed == null, trigger = "bootstrap")
      syncSidebarHistoryArtists(persisted.history)
      retained?.track?.let { t ->
        scope.launch {
          val seed = runCatching { extractArtworkSeedColor(t.thumbnailUrl) }.getOrNull()
          if (_uiState.value.playback.currentTrack?.id == t.id) {
            _uiState.update { st -> st.copy(artworkSeedColor = seed) }
          }
        }
      }
    }
  }

  fun storageLocation(): String = localStore.storageLocationDescription()

  fun refreshStorageSize() {
    val bytes = runCatching { localStore.storageSizeBytes() }.getOrDefault(0L)
    _uiState.update { it.copy(storageSizeBytes = bytes) }
  }

  fun openDataFolder() {
    localStore.openDataFolder()
  }

  fun clearArtworkCache() {
    localStore.clearImageCache()
    showBanner("Artwork cache cleared")
  }

  fun exportBackup() {
    scope.launch {
      val s = _uiState.value
      val payload = SnugglePersistedState(
        likedSongs = s.likedSongs,
        playlists = s.userPlaylists,
        history = s.history,
        settings = s.settings,
        cachedHomeFeed = null,
      )
      localStore.exportBackup(payload).onSuccess { path ->
        showBanner("Backup saved to $path")
      }.onFailure { err ->
        showBanner("Backup export failed: ${err.message}")
      }
    }
  }

  fun importBackup() {
    scope.launch {
      localStore.importBackup().onSuccess { imported ->
        _uiState.update { cur ->
          val mergedLiked = (imported.likedSongs + cur.likedSongs).distinctBy { it.id }
          val mergedPlaylists = mergePlaylists(cur.userPlaylists, imported.playlists)
          val mergedHistory = (imported.history + cur.history).distinctBy { it.id }.take(200)
          cur.copy(
            likedSongs = mergedLiked,
            userPlaylists = mergedPlaylists,
            history = mergedHistory,
          )
        }
        persist()
        refreshStorageSize()
        syncSidebarHistoryArtists(_uiState.value.history)
        showBanner("Imported backup (${imported.likedSongs.size} liked, ${imported.playlists.size} playlists)")
      }.onFailure { err ->
        if (err.message != "Import cancelled") {
          showBanner("Backup import failed: ${err.message}")
        }
      }
    }
  }

  private fun mergePlaylists(
    existing: List<SnuggleUserPlaylist>,
    incoming: List<SnuggleUserPlaylist>,
  ): List<SnuggleUserPlaylist> {
    val byKey = linkedMapOf<String, SnuggleUserPlaylist>()
    existing.forEach { byKey[it.name.lowercase()] = it }
    incoming.forEach { pl ->
      val key = pl.name.lowercase()
      val prev = byKey[key]
      byKey[key] = if (prev == null) {
        pl
      } else {
        prev.copy(tracks = (prev.tracks + pl.tracks).distinctBy { it.id })
      }
    }
    return byKey.values.toList()
  }

  private fun isTopLevelRoot(destination: SnuggleDestination): Boolean = when (destination) {
    SnuggleDestination.Home,
    SnuggleDestination.Search,
    SnuggleDestination.Library,
    SnuggleDestination.History,
    SnuggleDestination.Settings,
    -> true
    else -> false
  }

  fun navigate(destination: SnuggleDestination) {
    _uiState.update { state ->
      if (state.destination == destination) {
        state
      } else if (isTopLevelRoot(destination)) {
        // Single-top sidebar root semantics: switching roots never builds a sequential Back chain.
        // Right-side Now Playing panel stays open smoothly across navigation!
        state.copy(
          destination = destination,
          backStack = emptyList(),
        )
      } else {
        state.copy(
          destination = destination,
          backStack = (state.backStack + state.destination).takeLast(12),
        )
      }
    }
    if (destination is SnuggleDestination.SettingsSubpage && destination.id == "storage") {
      refreshStorageSize()
    }
    refreshPageAmbientColor(destination)
  }

  private var pageAmbientJob: Job? = null

  private fun refreshPageAmbientColor(destination: SnuggleDestination) {
    pageAmbientJob?.cancel()
    val heroUrl = when (destination) {
      is SnuggleDestination.ArtistDetail -> _uiState.value.activeArtistDetail?.takeIf { it.id == destination.artistId }?.thumbnailUrl ?: destination.thumbnailUrl
      is SnuggleDestination.AlbumDetail -> _uiState.value.activeAlbumDetail?.takeIf { it.id == destination.albumId }?.thumbnailUrl ?: destination.thumbnailUrl
      is SnuggleDestination.PlaylistDetail -> destination.playlist.thumbnailUrl ?: destination.playlist.tracks.firstOrNull()?.thumbnailUrl
      else -> null
    }
    if (heroUrl.isNullOrBlank()) {
      _uiState.update { it.copy(pageAmbientColor = null) }
      return
    }
    pageAmbientJob = scope.launch {
      val color = runCatching { extractArtworkSeedColor(heroUrl) }.getOrNull()
      _uiState.update { it.copy(pageAmbientColor = color) }
    }
  }

  fun navigateBack(): Boolean {
    val state = _uiState.value
    if (state.backStack.isEmpty()) return false
    val prev = state.backStack.last()
    _uiState.update { it.copy(destination = prev, backStack = it.backStack.dropLast(1)) }
    refreshPageAmbientColor(prev)
    return true
  }

  fun closeMiniPlayerAndStop() {
    playJob?.cancel()
    lyricsJob?.cancel()
    seedJob?.cancel()
    audioEngine.stop()
    currentQueue = emptyList()
    currentIndex = -1
    pendingResumeSeekMs = 0L
    _uiState.update {
      it.copy(
        isFullPlayerOpen = false,
        miniPlayerDismissed = true,
        artworkSeedColor = null,
        lyrics = emptyList(),
        isLoadingLyrics = false,
        playback = it.playback.copy(
          currentTrack = null,
          queue = emptyList(),
          currentIndex = -1,
          positionMs = 0L,
          durationMs = 0L,
          isPlaying = false,
          isBuffering = false,
          errorMessage = null,
          streamSourceLabel = null,
        ),
      )
    }
    persist()
  }

  fun refreshHomeIfIdle(trigger: String = "manual") {
    if (_uiState.value.isRefreshingHome) {
      println("[SnuggleHomeRefresh] SKIP duplicate request trigger=$trigger")
      return
    }
    refreshHome(forceSpinner = false, trigger = trigger)
  }

  fun refreshHomeFromHeader() {
    refreshHomeIfIdle(trigger = "header_button")
  }

  fun refreshHomeFromSidebarDoubleClick() {
    if (_uiState.value.destination != SnuggleDestination.Home) {
      navigate(SnuggleDestination.Home)
    }
    refreshHomeIfIdle(trigger = "sidebar_double_click")
  }

  fun setSidebarSortAlphabetical(alphabetical: Boolean) {
    _uiState.update { it.copy(settings = it.settings.copy(sidebarSortAlphabetical = alphabetical)) }
    persist()
  }

  fun setSidebarCollapsed(collapsed: Boolean) {
    _uiState.update { it.copy(settings = it.settings.copy(sidebarCollapsed = collapsed)) }
    persist()
  }

  private fun syncSidebarHistoryArtists(history: List<SnuggleTrack>) {
    sidebarArtistsJob?.cancel()
    if (history.isEmpty()) {
      _uiState.update { it.copy(sidebarHistoryArtists = emptyList()) }
      return
    }
    sidebarArtistsJob = scope.launch {
      // Deduplicate by canonical artist ID (preserving latest listening activity order).
      val ordered = linkedMapOf<String, SnuggleArtistSummary>()
      val legacyNames = linkedSetOf<String>()
      val followedById = _uiState.value.followedArtists.associateBy { it.id }

      history.forEach { track ->
        val structured = track.artists.filter { it.id.isNotBlank() && !it.id.contains(',') && it.name.isNotBlank() }
        if (structured.isNotEmpty()) {
          structured.forEach { ref ->
            if (!ordered.containsKey(ref.id)) {
              val cached = artistProfileCache[ref.id] ?: followedById[ref.id]
              ordered[ref.id] = cached ?: SnuggleArtistSummary(id = ref.id, name = ref.name, subtitle = "Artist", thumbnailUrl = null)
            }
          }
        } else {
          // Legacy track saved before structured artist IDs were persisted — collect primary name to resolve legitimately.
          val primaryName = track.artist.substringBefore(',').trim()
          if (primaryName.isNotBlank() && !primaryName.equals("Unknown Artist", ignoreCase = true)) {
            legacyNames.add(primaryName)
          }
        }
      }

      // Immediately publish known entries so UI never flashes empty.
      _uiState.update { it.copy(sidebarHistoryArtists = ordered.values.toList()) }

      // Lazily resolve missing artist IDs (legacy history) and photos from provider.
      var changed = false
      for (name in legacyNames.take(12)) {
        val existingMatch = ordered.values.firstOrNull { it.name.equals(name, ignoreCase = true) }
        if (existingMatch != null) continue
        val resolved = runCatching {
          backend.search(name, SnuggleSearchFilter.ARTISTS).artists.firstOrNull {
            it.name.equals(name, ignoreCase = true)
          } ?: backend.search(name, SnuggleSearchFilter.ARTISTS).artists.firstOrNull()
        }.getOrNull()
        if (resolved != null && resolved.id.isNotBlank() && !ordered.containsKey(resolved.id)) {
          artistProfileCache[resolved.id] = resolved
          ordered[resolved.id] = resolved
          changed = true
        }
      }
      if (changed) {
        _uiState.update { it.copy(sidebarHistoryArtists = ordered.values.toList()) }
      }

      // Fetch real artist portraits for entries that don't have one yet.
      val missingPhotos = ordered.values.filter { it.thumbnailUrl.isNullOrBlank() && it.id.isNotBlank() }.take(12)
      for (entry in missingPhotos) {
        val detail = runCatching { backend.getArtistDetails(entry.id) }.getOrNull()
        val thumb = detail?.thumbnailUrl?.takeIf { it.isNotBlank() }
        if (thumb != null) {
          val updated = entry.copy(name = detail.name.ifBlank { entry.name }, thumbnailUrl = thumb)
          artistProfileCache[entry.id] = updated
          ordered[entry.id] = updated
          _uiState.update { it.copy(sidebarHistoryArtists = ordered.values.toList()) }
        }
      }
    }
  }

  fun setFullPlayerOpen(open: Boolean) {
    _uiState.update { it.copy(isFullPlayerOpen = open) }
  }

  fun selectHomeMood(mood: String?) {
    val next = if (mood == null || mood.equals(_uiState.value.activeHomeMood, ignoreCase = true)) null else mood
    _uiState.update { it.copy(activeHomeMood = next) }
    refreshHome(forceSpinner = true)
  }

  fun surpriseMe() {
    val pool = (_uiState.value.homeFeed.heroCarousel + _uiState.value.homeFeed.sections.flatMap { it.tracks }).distinctBy { it.id }
    if (pool.isNotEmpty()) {
      val pick = pool.random()
      playTrack(pick, pool)
      showBanner("Playing random pick: ${pick.title}")
    }
  }

  fun refreshHome(forceSpinner: Boolean = false, trigger: String = "auto") {
    homeJob?.cancel()
    homeJob = scope.launch {
      val snapshot = _uiState.value
      val region = snapshot.activeRegion
      val mood = snapshot.activeHomeMood
      val hasContent = snapshot.homeFeed.sections.isNotEmpty() || snapshot.homeFeed.heroCarousel.isNotEmpty()
      println("[SnuggleHomeRefresh] START trigger=$trigger region=${region.regionCode} mood=${mood ?: "ALL"} hasCached=$hasContent")
      _uiState.update {
        it.copy(
          isLoadingHome = forceSpinner && !hasContent,
          isRefreshingHome = true,
          homeError = null,
        )
      }
      val result = runCatching {
        backend.loadHomeFeed(region, snapshot.history, moodQuery = mood)
      }
      result.onSuccess { feed ->
        val snap = _uiState.value
        val filtered = feed.copy(
          heroCarousel = feed.heroCarousel.filterNot {
            (snap.settings.hideExplicit && it.explicit) || snap.isDisliked(it.id) || snap.isArtistBlocked(it.artist)
          },
          sections = feed.sections.map { sec ->
            sec.copy(
              tracks = sec.tracks.filterNot {
                (snap.settings.hideExplicit && it.explicit) || snap.isDisliked(it.id) || snap.isArtistBlocked(it.artist)
              },
            )
          },
        )
        val now = currentTimeMillis()
        val nextCount = snap.homeRefreshCount + 1
        println("[SnuggleHomeRefresh] OK trigger=$trigger count=$nextCount hero=${filtered.heroCarousel.size} sections=${filtered.sections.size}")
        _uiState.update {
          it.copy(
            homeFeed = if (filtered.sections.isNotEmpty() || filtered.heroCarousel.isNotEmpty()) filtered else it.homeFeed,
            isLoadingHome = false,
            isRefreshingHome = false,
            homeRefreshCount = nextCount,
            lastHomeRefreshAtMs = now,
            homeError = if (filtered.sections.isEmpty() && filtered.heroCarousel.isEmpty() && !hasContent) {
              "No recommendations returned right now. Check your network and try again."
            } else {
              null
            },
          )
        }
        persist()
      }.onFailure { err ->
        println("[SnuggleHomeRefresh] FAIL trigger=$trigger err=${err.message}")
        _uiState.update {
          it.copy(
            isLoadingHome = false,
            isRefreshingHome = false,
            homeError = if (!hasContent) err.message ?: "Failed to load recommendations" else null,
          )
        }
        if (hasContent && (trigger == "header_button" || trigger == "sidebar_double_click")) {
          showBanner("Refresh failed — keeping cached feed")
        }
      }
    }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query, searchError = null) }
    suggestJob?.cancel()
    if (query.isBlank()) {
      _uiState.update { it.copy(searchResults = SnuggleSearchResults()) }
      return
    }
    suggestJob = scope.launch {
      delay(220)
      val suggestions = runCatching { backend.getSearchSuggestions(query) }.getOrDefault(emptyList())
      _uiState.update { state ->
        if (state.searchQuery == query) {
          state.copy(searchResults = state.searchResults.copy(suggestions = suggestions))
        } else {
          state
        }
      }
    }
  }

  fun setSearchFilter(filter: SnuggleSearchFilter) {
    if (_uiState.value.searchFilter == filter) return
    _uiState.update { it.copy(searchFilter = filter) }
    if (_uiState.value.searchQuery.isNotBlank() && _uiState.value.searchResults.query.isNotBlank()) {
      submitSearch(_uiState.value.searchQuery, filterOverride = filter)
    }
  }

  fun removeSearchHistoryItem(item: String) {
    _uiState.update { it.copy(searchHistory = it.searchHistory.filterNot { q -> q == item }) }
    persist()
  }

  fun clearSearchHistory() {
    _uiState.update { it.copy(searchHistory = emptyList()) }
    persist()
  }

  fun submitSearch(queryOverride: String? = null, filterOverride: SnuggleSearchFilter? = null) {
    val query = (queryOverride ?: _uiState.value.searchQuery).trim()
    val filter = filterOverride ?: _uiState.value.searchFilter
    if (query.isEmpty()) return
    searchJob?.cancel()
    _uiState.update {
      val nextHist = if (it.settings.pauseHistory) {
        it.searchHistory
      } else {
        (listOf(query) + it.searchHistory.filterNot { q -> q.equals(query, ignoreCase = true) }).take(15)
      }
      it.copy(
        searchQuery = query,
        searchFilter = filter,
        searchHistory = nextHist,
        isSearching = true,
        searchError = null,
      )
    }
    persist()
    searchJob = scope.launch {
      val result = runCatching { backend.search(query, filter) }
      result.onSuccess { res ->
        val filteredTracks = if (_uiState.value.settings.hideExplicit) {
          res.tracks.filterNot { it.explicit }
        } else {
          res.tracks
        }
        _uiState.update {
          it.copy(
            isSearching = false,
            searchResults = res.copy(tracks = filteredTracks, suggestions = it.searchResults.suggestions),
          )
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isSearching = false,
            searchError = err.message ?: "Search failed",
          )
        }
      }
    }
  }

  fun openPlaylist(summary: SnugglePlaylistSummary) {
    navigate(SnuggleDestination.PlaylistDetail(summary))
    if (!summary.isOnline || summary.tracks.isNotEmpty()) return
    playlistJob?.cancel()
    _uiState.update { it.copy(isLoadingPlaylist = true) }
    playlistJob = scope.launch {
      val details = runCatching { backend.getPlaylistDetails(summary.id) }.getOrNull()
      _uiState.update { state ->
        val currentDest = state.destination
        if (currentDest is SnuggleDestination.PlaylistDetail && currentDest.playlist.id == summary.id && details != null) {
          state.copy(
            destination = SnuggleDestination.PlaylistDetail(details),
            isLoadingPlaylist = false,
          )
        } else {
          state.copy(isLoadingPlaylist = false)
        }
      }
    }
  }

  fun openArtist(artistId: String, name: String, thumbnailUrl: String? = null) {
    val cleanId = artistId.trim()
    val cleanName = name.trim()
    if (cleanId.isBlank() || cleanId.contains(',')) {
      resolveAndOpenArtist(null, cleanName)
      return
    }
    navigate(SnuggleDestination.ArtistDetail(cleanId, cleanName, thumbnailUrl))
    _uiState.update { it.copy(isLoadingArtist = true, artistError = null, activeArtistDetail = null) }
    scope.launch {
      val result = runCatching { backend.getArtistDetails(cleanId) }
      val details = result.getOrNull()
      val errMsg = when {
        result.isFailure -> result.exceptionOrNull()?.message ?: "Could not load artist page."
        details == null -> "No artist data returned for $cleanName."
        else -> null
      }
      _uiState.update { st ->
        if ((st.destination as? SnuggleDestination.ArtistDetail)?.artistId == cleanId) {
          st.copy(isLoadingArtist = false, activeArtistDetail = details, artistError = errMsg)
        } else {
          st.copy(isLoadingArtist = false)
        }
      }
    }
  }

  fun retryActiveArtist() {
    val dest = _uiState.value.destination as? SnuggleDestination.ArtistDetail ?: return
    openArtist(dest.artistId, dest.name, dest.thumbnailUrl)
  }

  /**
   * Opens a specific artist directly when canonical provider ID is known;
   * otherwise resolves legitimately via artist search — never opens a fake page
   * with a comma-separated combined artist string.
   */
  fun resolveAndOpenArtist(ref: SnuggleArtistRef?, fallbackName: String = "") {
    val cleanId = ref?.id?.trim().orEmpty()
    val cleanName = (ref?.name?.ifBlank { fallbackName } ?: fallbackName).trim()
    if (cleanId.isNotBlank() && !cleanId.contains(',')) {
      openArtist(cleanId, cleanName.ifBlank { "Artist" })
      return
    }
    if (cleanName.isBlank()) {
      showBanner("Artist metadata unavailable for this track.")
      return
    }
    // Never guess IDs from a comma-joined display string: search legitimately using the first name only if needed,
    // or show the picker when the caller provides structured refs.
    val queryName = cleanName.substringBefore(',').trim()
    if (queryName.isBlank()) {
      showBanner("Artist metadata unavailable for this track.")
      return
    }
    showBanner("Resolving $queryName...")
    scope.launch {
      val results = runCatching { backend.search(queryName, SnuggleSearchFilter.ARTISTS) }.getOrNull()
      val artists = results?.artists.orEmpty()
      val match = artists.firstOrNull { it.name.equals(queryName, ignoreCase = true) }
        ?: artists.firstOrNull { it.name.contains(queryName, ignoreCase = true) || queryName.contains(it.name, ignoreCase = true) }
        ?: artists.firstOrNull()
      if (match != null && match.id.isNotBlank()) {
        dismissBanner()
        openArtist(match.id, match.name, match.thumbnailUrl)
      } else {
        showBanner("Couldn't find an artist page for \"$queryName\".")
      }
    }
  }

  /**
   * Reuses Android `PlayerMenu` "Go to Artist" behavior:
   * - 1 artist -> navigate directly (resolving canonical ID if missing).
   * - >1 artists -> open Android-style artist picker dialog.
   */
  fun openArtistForTrack(track: SnuggleTrack) {
    val refs = track.resolvedArtistRefs()
    when {
      refs.size > 1 -> _uiState.update { it.copy(pendingArtistPickerArtists = refs) }
      refs.size == 1 -> resolveAndOpenArtist(refs.first(), refs.first().name)
      else -> showBanner("No artist information available for this track.")
    }
  }

  fun dismissArtistPicker() {
    _uiState.update { it.copy(pendingArtistPickerArtists = emptyList()) }
  }

  fun openAlbum(albumId: String, title: String, artist: String = "", thumbnailUrl: String? = null) {
    navigate(SnuggleDestination.AlbumDetail(albumId, title, artist, thumbnailUrl))
    _uiState.update { it.copy(isLoadingAlbum = true, activeAlbumDetail = null) }
    scope.launch {
      val details = runCatching { backend.getAlbumDetails(albumId) }.getOrNull()
      _uiState.update { st ->
        if ((st.destination as? SnuggleDestination.AlbumDetail)?.albumId == albumId) {
          st.copy(isLoadingAlbum = false, activeAlbumDetail = details)
        } else st.copy(isLoadingAlbum = false)
      }
    }
  }

  fun openSongDetail(track: SnuggleTrack) {
    _uiState.update { it.copy(songDetailTrack = track) }
  }

  fun closeSongDetail() {
    _uiState.update { it.copy(songDetailTrack = null) }
  }

  fun toggleFollowArtist(artist: SnuggleArtistSummary) {
    _uiState.update { st ->
      val exists = st.followedArtists.any { it.id == artist.id }
      val next = if (exists) st.followedArtists.filterNot { it.id == artist.id } else listOf(artist) + st.followedArtists
      st.copy(followedArtists = next)
    }
    persist()
    val followed = _uiState.value.isArtistFollowed(artist.id)
    showBanner(if (followed) "Following ${artist.name}" else "Unfollowed ${artist.name}")
  }

  fun blockArtist(id: String, name: String) {
    val cleanName = name.trim().ifBlank { "Artist" }
    val cleanId = id.trim().ifBlank { "artist_${cleanName.lowercase().hashCode()}" }
    _uiState.update { st ->
      if (st.blockedArtists.any { it.name.equals(cleanName, ignoreCase = true) }) st
      else st.copy(blockedArtists = st.blockedArtists + SnuggleBlockedArtist(cleanId, cleanName))
    }
    persist()
    showBanner("Blocked $cleanName — hidden from Home & autoplay")
  }

  fun unblockArtist(entry: SnuggleBlockedArtist) {
    _uiState.update { st -> st.copy(blockedArtists = st.blockedArtists.filterNot { it.id == entry.id && it.name == entry.name }) }
    persist()
    showBanner("Unblocked ${entry.name}")
  }

  fun toggleDislike(track: SnuggleTrack) {
    val willDislike = !_uiState.value.isDisliked(track.id)
    _uiState.update { st ->
      val nextDisliked = if (willDislike) listOf(track) + st.dislikedSongs.filterNot { it.id == track.id }
        else st.dislikedSongs.filterNot { it.id == track.id }
      val nextLiked = if (willDislike) st.likedSongs.filterNot { it.id == track.id } else st.likedSongs
      st.copy(dislikedSongs = nextDisliked, likedSongs = nextLiked)
    }
    persist()
    showBanner(if (willDislike) "Disliked \"${track.title}\" — will skip in feed" else "Removed dislike for \"${track.title}\"")
    if (willDislike && _uiState.value.playback.currentTrack?.id == track.id) {
      skipNext()
    }
  }

  fun setVideoMode(enabled: Boolean) {
    videoJob?.cancel()
    if (!enabled) {
      audioEngine.detachVideo()
      _uiState.update { it.copy(videoModeEnabled = false) }
      return
    }
    val pb = _uiState.value.playback
    val track = pb.currentTrack
    if (track == null) {
      showBanner("Play a song first to switch to Video mode")
      return
    }
    _uiState.update { it.copy(videoModeEnabled = true) }
    videoJob = scope.launch {
      backend.resolveVideoStream(track.id, track.title, track.artist).onSuccess { vStream ->
        if (_uiState.value.videoModeEnabled && _uiState.value.playback.currentTrack?.id == track.id) {
          val latestPb = _uiState.value.playback
          audioEngine.attachVideoStream(vStream, latestPb.positionMs, latestPb.isPlaying)
        }
      }.onFailure { err ->
        _uiState.update { it.copy(videoModeEnabled = false) }
        showBanner(err.message ?: "Video unavailable for this track")
      }
    }
  }

  fun jumpToBestPart() {
    val pb = _uiState.value.playback
    val track = pb.currentTrack ?: return
    val cachedMs = _uiState.value.bestPartStartMs
    if (cachedMs != null) {
      seekTo(cachedMs)
      showBanner("Jumped to Best Part (${formatMillis(cachedMs)} · ${_uiState.value.bestPartSource ?: "HEATMAP"})")
      return
    }
    scope.launch {
      showBanner("Finding best part...")
      val found = runCatching {
        backend.fetchBestPartStartMs(track, _uiState.value.lyrics, pb.durationMs)
      }.getOrNull()
      if (found != null) {
        _uiState.update { it.copy(bestPartStartMs = found.first, bestPartSource = found.second) }
        seekTo(found.first)
        showBanner("Best Part: ${formatMillis(found.first)} (${found.second})")
      } else {
        val fallback = (pb.durationMs * 0.30).toLong().coerceAtLeast(15_000L)
        seekTo(fallback)
        showBanner("Best Part: ${formatMillis(fallback)} (ESTIMATE)")
      }
    }
  }

  // Queue Management
  fun playNext(track: SnuggleTrack) {
    val nextIdx = (currentIndex + 1).coerceIn(0, currentQueue.size)
    currentQueue = currentQueue.toMutableList().apply { add(nextIdx, track) }
    syncQueueToState()
    showBanner("Playing next: ${track.title}")
  }

  fun addToQueue(track: SnuggleTrack) {
    currentQueue = currentQueue + track
    syncQueueToState()
    showBanner("Added to queue: ${track.title}")
  }

  fun removeFromQueue(index: Int) {
    if (index !in currentQueue.indices) return
    val mutable = currentQueue.toMutableList()
    mutable.removeAt(index)
    currentQueue = mutable
    if (index < currentIndex) currentIndex -= 1
    else if (index == currentIndex && currentQueue.isNotEmpty()) {
      currentIndex = currentIndex.coerceIn(0, currentQueue.lastIndex)
    } else if (currentQueue.isEmpty()) currentIndex = -1
    syncQueueToState()
  }

  fun moveQueueItem(from: Int, to: Int) {
    if (from !in currentQueue.indices || to !in currentQueue.indices || from == to) return
    val mutable = currentQueue.toMutableList()
    val item = mutable.removeAt(from)
    mutable.add(to, item)
    currentIndex = when {
      currentIndex == from -> to
      from < currentIndex && to >= currentIndex -> currentIndex - 1
      from > currentIndex && to <= currentIndex -> currentIndex + 1
      else -> currentIndex
    }
    currentQueue = mutable
    syncQueueToState()
  }

  fun shuffleQueue() {
    if (currentQueue.size <= 1) return
    val current = currentQueue.getOrNull(currentIndex)
    val rest = currentQueue.filterIndexed { i, _ -> i != currentIndex }.shuffled()
    currentQueue = if (current != null) listOf(current) + rest else rest
    currentIndex = if (current != null) 0 else -1
    syncQueueToState()
    showBanner("Queue shuffled")
  }

  fun clearQueue() {
    val current = currentQueue.getOrNull(currentIndex)
    currentQueue = if (current != null) listOf(current) else emptyList()
    currentIndex = if (current != null) 0 else -1
    syncQueueToState()
    showBanner("Cleared upcoming queue")
  }

  fun saveQueueAsPlaylist(name: String) {
    val clean = name.trim().ifBlank { "Queue ${currentTimeMillis() % 1000}" }
    if (currentQueue.isEmpty()) return
    val pl = SnuggleUserPlaylist(id = "local_${currentTimeMillis()}_${Random.nextInt(1000, 9999)}", name = clean, tracks = currentQueue, createdAtMillis = currentTimeMillis())
    _uiState.update { it.copy(userPlaylists = listOf(pl) + it.userPlaylists) }
    persist()
    showBanner("Saved ${currentQueue.size} tracks to \"$clean\"")
  }

  private fun syncQueueToState() {
    _uiState.update { it.copy(playback = it.playback.copy(queue = currentQueue, currentIndex = currentIndex)) }
  }

  fun playTrack(track: SnuggleTrack, queue: List<SnuggleTrack> = listOf(track)) {
    val safeQueue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue
    unshuffledQueue = safeQueue
    if (shuffleEnabled && safeQueue.size > 1) {
      val rest = safeQueue.filter { it.id != track.id }.shuffled()
      currentQueue = listOf(track) + rest
      currentIndex = 0
    } else {
      currentQueue = safeQueue
      currentIndex = safeQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
    }
    pendingResumeSeekMs = 0L
    _uiState.update { it.copy(miniPlayerDismissed = false) }
    playCurrentIndex()
  }

  fun playAll(tracks: List<SnuggleTrack>, shuffle: Boolean = false) {
    if (tracks.isEmpty()) return
    unshuffledQueue = tracks
    shuffleEnabled = shuffle
    currentQueue = if (shuffle) tracks.shuffled() else tracks
    currentIndex = 0
    pendingResumeSeekMs = 0L
    _uiState.update { it.copy(miniPlayerDismissed = false) }
    if (shuffle) {
      shuffleEnabled = true
      _uiState.update { it.copy(settings = it.settings.copy(shuffleEnabled = true)) }
    }
    playCurrentIndex()
  }

  private fun playCurrentIndex(startPositionMs: Long = 0L, autoPlay: Boolean = true) {
    val track = currentQueue.getOrNull(currentIndex) ?: return
    playJob?.cancel()
    videoJob?.cancel()
    lyricsJob?.cancel()
    seedJob?.cancel()
    triedStreamLabels.clear()
    audioEngine.stop()

    _uiState.update { state ->
      val updatedHistory = if (state.settings.pauseHistory) {
        state.history
      } else {
        (listOf(track) + state.history.filterNot { it.id == track.id }).take(200)
      }
      state.copy(
        history = updatedHistory,
        lyrics = emptyList(),
        isLoadingLyrics = true,
        bestPartStartMs = null,
        bestPartSource = null,
        playback = state.playback.copy(
          currentTrack = track,
          isBuffering = true,
          isPlaying = false,
          positionMs = startPositionMs,
          durationMs = (track.durationSec ?: 0) * 1000L,
          queue = currentQueue,
          currentIndex = currentIndex,
          errorMessage = null,
          streamSourceLabel = "Resolving stream...",
          streamMimeType = null,
          streamBitrateKbps = null,
        ),
      )
    }
    persist()
    syncSidebarHistoryArtists(_uiState.value.history)

    seedJob = scope.launch {
      val seed = runCatching { extractArtworkSeedColor(track.thumbnailUrl) }.getOrNull()
      if (_uiState.value.playback.currentTrack?.id == track.id) {
        _uiState.update { it.copy(artworkSeedColor = seed) }
      }
    }

    playJob = scope.launch {
      if (!audioEngine.isAvailable) {
        val reason = audioEngine.unavailableReason ?: "Audio playback engine unavailable"
        _uiState.update {
          it.copy(
            playback = it.playback.copy(
              isBuffering = false,
              isPlaying = false,
              errorMessage = reason,
            ),
          )
        }
        showBanner(reason)
        return@launch
      }

      val streamResult = backend.resolveAudioStreamExcluding(track.id, triedStreamLabels.toSet())
      streamResult.onSuccess { stream ->
        triedStreamLabels.add(stream.sourceLabel)
        println("[SnugglePlayback] Resolved '${track.title}' via ${stream.sourceLabel} bitrate=${stream.bitrateKbps ?: -1}kbps")
        audioEngine.loadAndPlay(track, stream, currentVolume)
        audioEngine.applyEqualizer(_uiState.value.settings.equalizer)
        audioEngine.applyAudioDsp(_uiState.value.settings.audioDsp)
        if (startPositionMs > 0L) {
          delay(250)
          audioEngine.seekTo(startPositionMs)
        }
        if (!autoPlay) {
          audioEngine.pause()
        } else {
          if (!isApplyingListenTogetherSync && _uiState.value.listenTogether.isHost) {
            listenTogetherBridge.sendPlaybackAction("change_track", track, startPositionMs)
          }
          currentQueue.getOrNull(currentIndex + 1)?.let { nextTrack ->
            scope.launch(Dispatchers.Default) { backend.prefetchAudioStream(nextTrack.id) }
          }
          if (_uiState.value.videoModeEnabled) {
            setVideoMode(true)
          }
        }
      }.onFailure { err ->
        val msg = err.message ?: "Could not resolve audio stream for ${track.title}"
        println("[SnugglePlayback] Stream error for '${track.title}' (${track.id}): $msg")
        _uiState.update {
          it.copy(
            playback = it.playback.copy(
              isBuffering = false,
              isPlaying = false,
              errorMessage = msg,
              streamSourceLabel = null,
            ),
          )
        }
        showBanner(msg)
      }
    }

    lyricsJob = scope.launch {
      val customRaw = _uiState.value.customLyrics[track.id]
      val lines = if (!customRaw.isNullOrBlank()) {
        customRaw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.map { SnuggleLyricsLine(-1L, it) }.toList()
      } else {
        runCatching { backend.fetchSyncedLyrics(track) }.getOrDefault(emptyList())
      }
      _uiState.update { state ->
        if (state.playback.currentTrack?.id == track.id) {
          state.copy(lyrics = lines, isLoadingLyrics = false)
        } else {
          state
        }
      }
    }
  }

  fun openShareSheet(payload: SnuggleSharePayload) {
    _uiState.update { it.copy(shareTarget = payload) }
  }

  fun dismissShareSheet() {
    _uiState.update { it.copy(shareTarget = null) }
  }

  fun notifyShareFeedback(message: String) {
    showBanner(message)
  }

  fun openShortcutsDialog() {
    _uiState.update { it.copy(showShortcutsDialog = true) }
  }

  fun dismissShortcutsDialog() {
    val alreadySeen = _uiState.value.settings.shortcutsGuideSeen
    _uiState.update {
      it.copy(
        showShortcutsDialog = false,
        settings = it.settings.copy(shortcutsGuideSeen = true),
      )
    }
    if (!alreadySeen) {
      persist()
    }
  }

  fun focusSearchScreen() {
    navigate(SnuggleDestination.Search)
    _uiState.update { it.copy(searchFocusNonce = it.searchFocusNonce + 1) }
  }

  fun seekBy(deltaMs: Long) {
    val pb = _uiState.value.playback
    if (pb.currentTrack == null) return
    seekTo(pb.positionMs + deltaMs)
  }

  fun adjustVolume(delta: Float) {
    setVolume(currentVolume + delta)
  }

  fun togglePlayPause() {
    val pb = _uiState.value.playback
    val track = pb.currentTrack
    if (track == null) {
      val first = _uiState.value.homeFeed.heroCarousel.firstOrNull()
        ?: _uiState.value.homeFeed.sections.firstOrNull { it.tracks.isNotEmpty() }?.tracks?.firstOrNull()
      if (first != null) {
        playTrack(first, _uiState.value.homeFeed.heroCarousel.ifEmpty { listOf(first) })
      }
      return
    }
    if (_uiState.value.connect.activeOutputIsRemote) {
      scope.launch { connectBridge.sendRemoteControl("toggle") }
      return
    }
    if (pb.isPlaying) {
      audioEngine.pause()
      if (!isApplyingListenTogetherSync && _uiState.value.listenTogether.isHost) {
        listenTogetherBridge.sendPlaybackAction("pause", pb.currentTrack, pb.positionMs)
      }
      persist()
    } else if (audioEngine.playbackState.value.currentTrack == null) {
      // Restored session ready to resume at saved position without autoplay!
      val resumeAt = pendingResumeSeekMs.coerceAtLeast(pb.positionMs)
      pendingResumeSeekMs = 0L
      playCurrentIndex(startPositionMs = resumeAt, autoPlay = true)
    } else {
      audioEngine.play()
      if (!isApplyingListenTogetherSync && _uiState.value.listenTogether.isHost) {
        listenTogetherBridge.sendPlaybackAction("play", pb.currentTrack, pb.positionMs)
      }
    }
  }

  fun seekTo(positionMs: Long) {
    val duration = _uiState.value.playback.durationMs
    val clamped = if (duration > 0L) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
    if (_uiState.value.connect.activeOutputIsRemote) {
      _uiState.update { it.copy(playback = it.playback.copy(positionMs = clamped)) }
      scope.launch { connectBridge.sendRemoteControl("seek", positionMs = clamped) }
      return
    }
    if (audioEngine.playbackState.value.currentTrack == null) {
      pendingResumeSeekMs = clamped
      _uiState.update { it.copy(playback = it.playback.copy(positionMs = clamped)) }
      persist()
    } else {
      audioEngine.seekTo(clamped)
      if (!isApplyingListenTogetherSync && _uiState.value.listenTogether.isHost) {
        listenTogetherBridge.sendPlaybackAction("seek", _uiState.value.playback.currentTrack, clamped)
      }
    }
  }

  fun setVolume(volume: Float) {
    val v = volume.coerceIn(0f, 1f)
    currentVolume = v
    if (_uiState.value.connect.activeOutputIsRemote) {
      _uiState.update { it.copy(playback = it.playback.copy(volume = v)) }
      scope.launch { connectBridge.sendRemoteControl("volume", volume = v) }
      return
    }
    audioEngine.setVolume(v)
    _uiState.update {
      it.copy(
        settings = it.settings.copy(volume = v),
        playback = it.playback.copy(volume = v),
      )
    }
    persist()
  }

  fun skipNext() {
    if (_uiState.value.connect.activeOutputIsRemote) {
      scope.launch { connectBridge.sendRemoteControl("next") }
      return
    }
    if (currentQueue.isEmpty()) return
    when {
      currentIndex + 1 < currentQueue.size -> {
        currentIndex += 1
        playCurrentIndex()
      }
      repeatMode == SnuggleRepeatMode.ALL -> {
        currentIndex = 0
        playCurrentIndex()
      }
      _uiState.value.settings.autoplayRelated -> {
        val currentId = currentQueue.getOrNull(currentIndex)?.id ?: return
        scope.launch {
          val related = runCatching { backend.getRelatedTracks(currentId) }.getOrDefault(emptyList())
          val fresh = related.filterNot { r -> currentQueue.any { it.id == r.id } }
          if (fresh.isNotEmpty()) {
            currentQueue = currentQueue + fresh
            currentIndex += 1
            playCurrentIndex()
          }
        }
      }
    }
  }

  fun skipPrevious() {
    if (_uiState.value.connect.activeOutputIsRemote) {
      scope.launch { connectBridge.sendRemoteControl("previous") }
      return
    }
    if (currentQueue.isEmpty()) return
    if (_uiState.value.playback.positionMs > 4_000L) {
      seekTo(0L)
      return
    }
    if (currentIndex > 0) {
      currentIndex -= 1
      playCurrentIndex()
    } else if (repeatMode == SnuggleRepeatMode.ALL) {
      currentIndex = currentQueue.lastIndex
      playCurrentIndex()
    } else {
      seekTo(0L)
    }
  }

  private fun handleTrackCompleted() {
    if (repeatMode == SnuggleRepeatMode.ONE) {
      seekTo(0L)
      audioEngine.play()
    } else {
      skipNext()
    }
  }

  fun toggleShuffle() {
    shuffleEnabled = !shuffleEnabled
    val current = currentQueue.getOrNull(currentIndex)
    if (shuffleEnabled) {
      if (unshuffledQueue.isEmpty()) unshuffledQueue = currentQueue
      if (currentQueue.size > 1 && current != null) {
        val rest = currentQueue.filterIndexed { i, _ -> i != currentIndex }.shuffled()
        currentQueue = listOf(current) + rest
        currentIndex = 0
      }
    } else {
      val restored = unshuffledQueue.ifEmpty { currentQueue }
      currentQueue = restored
      currentIndex = if (current != null) restored.indexOfFirst { it.id == current.id }.coerceAtLeast(0) else 0
    }
    _uiState.update {
      it.copy(
        settings = it.settings.copy(shuffleEnabled = shuffleEnabled),
        playback = it.playback.copy(
          shuffleEnabled = shuffleEnabled,
          queue = currentQueue,
          currentIndex = currentIndex,
        ),
      )
    }
    persist()
  }

  fun cycleRepeatMode() {
    repeatMode = when (repeatMode) {
      SnuggleRepeatMode.OFF -> SnuggleRepeatMode.ALL
      SnuggleRepeatMode.ALL -> SnuggleRepeatMode.ONE
      SnuggleRepeatMode.ONE -> SnuggleRepeatMode.OFF
    }
    _uiState.update {
      it.copy(
        settings = it.settings.copy(repeatMode = repeatMode),
        playback = it.playback.copy(repeatMode = repeatMode),
      )
    }
    persist()
  }

  fun toggleLike(track: SnuggleTrack) {
    _uiState.update { state ->
      val exists = state.likedSongs.any { it.id == track.id }
      val next = if (exists) {
        state.likedSongs.filterNot { it.id == track.id }
      } else {
        listOf(track) + state.likedSongs
      }
      state.copy(likedSongs = next)
    }
    persist()
  }

  fun createPlaylist(name: String) {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return
    val id = "local_${currentTimeMillis()}_${Random.nextInt(1000, 9999)}"
    val pl = SnuggleUserPlaylist(id = id, name = trimmed, createdAtMillis = currentTimeMillis())
    _uiState.update { it.copy(userPlaylists = listOf(pl) + it.userPlaylists) }
    persist()
    showBanner("Created playlist \"$trimmed\"")
  }

  fun deletePlaylist(playlistId: String) {
    _uiState.update { it.copy(userPlaylists = it.userPlaylists.filterNot { p -> p.id == playlistId }) }
    persist()
  }

  fun addTrackToPlaylist(playlistId: String, track: SnuggleTrack) {
    _uiState.update { state ->
      state.copy(
        userPlaylists = state.userPlaylists.map { pl ->
          if (pl.id == playlistId && pl.tracks.none { it.id == track.id }) {
            pl.copy(tracks = pl.tracks + track)
          } else {
            pl
          }
        },
      )
    }
    persist()
    showBanner("Added \"${track.title}\" to playlist")
  }

  fun setRegion(region: RegionProfile) {
    if (_uiState.value.settings.regionCode == region.regionCode) return
    _uiState.update { it.copy(settings = it.settings.copy(regionCode = region.regionCode)) }
    persist()
    showBanner("Region switched to ${region.displayName}")
    refreshHome(forceSpinner = true)
  }

  fun setDisplayName(name: String) {
    val trimmed = name.trim().ifBlank { "Snuggle Listener" }
    _uiState.update { it.copy(settings = it.settings.copy(displayName = trimmed)) }
    persist()
  }

  fun setPauseHistory(enabled: Boolean) {
    _uiState.update { it.copy(settings = it.settings.copy(pauseHistory = enabled)) }
    persist()
  }

  fun setAutoplayRelated(enabled: Boolean) {
    _uiState.update { it.copy(settings = it.settings.copy(autoplayRelated = enabled)) }
    persist()
  }

  fun setHideExplicit(enabled: Boolean) {
    _uiState.update { it.copy(settings = it.settings.copy(hideExplicit = enabled)) }
    persist()
    refreshHome(forceSpinner = false)
  }

  fun setAudioQuality(quality: String) {
    _uiState.update { it.copy(settings = it.settings.copy(audioQuality = quality)) }
    persist()
  }

  fun updateSettings(transform: (SnuggleSettingsState) -> SnuggleSettingsState) {
    _uiState.update { it.copy(settings = transform(it.settings)) }
    backend.setPreferredAudioQuality(_uiState.value.settings.audioQuality)
    persist()
  }

  fun setThemeStyle(style: SnuggleThemeStyle) {
    _uiState.update {
      it.copy(
        settings = it.settings.copy(
          themeStyle = style,
          isNothingTheme = style == SnuggleThemeStyle.NOTHING,
          pureBlack = if (style == SnuggleThemeStyle.PURE_BLACK) true else it.settings.pureBlack,
          liquidGlassEnabled = if (style == SnuggleThemeStyle.LIQUID_GLASS) true else it.settings.liquidGlassEnabled,
        ),
      )
    }
    persist()
  }

  fun setDarkMode(mode: String) {
    _uiState.update { it.copy(settings = it.settings.copy(darkMode = mode)) }
    persist()
  }

  fun setNothingTheme(enabled: Boolean) {
    _uiState.update {
      it.copy(
        settings = it.settings.copy(
          isNothingTheme = enabled,
          themeStyle = if (enabled) SnuggleThemeStyle.NOTHING else if (it.settings.themeStyle == SnuggleThemeStyle.NOTHING) SnuggleThemeStyle.DEFAULT else it.settings.themeStyle,
        ),
      )
    }
    persist()
  }

  fun setMonochromeTheme(enabled: Boolean) {
    _uiState.update { it.copy(settings = it.settings.copy(isMonochromeTheme = enabled)) }
    persist()
  }

  fun setSelectedThemeColorArgb(argb: Int) {
    _uiState.update { it.copy(settings = it.settings.copy(selectedThemeColorArgb = argb)) }
    persist()
  }

  fun setIconVariant(variant: SnuggleIconVariant) {
    _uiState.update { it.copy(settings = it.settings.copy(iconVariant = variant)) }
    applyAppIconVariant(variant)
    persist()
    showBanner("App icon set to ${variant.displayName}")
  }

  fun setPlayerStyle(style: String) {
    _uiState.update { it.copy(settings = it.settings.copy(playerStyle = style)) }
    persist()
  }

  fun setPureBlack(enabled: Boolean) {
    _uiState.update { it.copy(settings = it.settings.copy(pureBlack = enabled)) }
    persist()
  }

  fun setLiquidGlassEnabled(enabled: Boolean) {
    _uiState.update {
      it.copy(
        settings = it.settings.copy(
          liquidGlassEnabled = enabled,
          liquidGlassShrink = if (!enabled) false else it.settings.liquidGlassShrink,
        ),
      )
    }
    persist()
  }

  fun setLiquidGlassShrink(enabled: Boolean) {
    _uiState.update {
      val allow = enabled && it.settings.liquidGlassEnabled
      it.copy(settings = it.settings.copy(liquidGlassShrink = allow))
    }
    persist()
  }

  fun setShowHomeHeroCarousel(enabled: Boolean) {
    _uiState.update { it.copy(settings = it.settings.copy(showHomeHeroCarousel = enabled)) }
    persist()
  }

  fun setLyricsFontSize(sizeSp: Int) {
    _uiState.update { it.copy(settings = it.settings.copy(lyricsFontSizeSp = sizeSp.coerceIn(14, 34))) }
    persist()
  }

  fun setHideVideoSongs(enabled: Boolean) {
    _uiState.update { it.copy(settings = it.settings.copy(hideVideoSongs = enabled)) }
    persist()
  }

  fun setGaplessPlayback(enabled: Boolean) {
    _uiState.update { it.copy(settings = it.settings.copy(gaplessPlayback = enabled)) }
    persist()
  }

  fun setAudioNormalization(enabled: Boolean) {
    _uiState.update { it.copy(settings = it.settings.copy(audioNormalization = enabled)) }
    persist()
  }

  fun setCrossfadeSec(sec: Int) {
    _uiState.update { it.copy(settings = it.settings.copy(crossfadeSec = sec.coerceIn(0, 12))) }
    persist()
  }

  fun setEqualizer(eq: SnuggleEqualizerState) {
    audioEngine.applyEqualizer(eq)
    _uiState.update { it.copy(settings = it.settings.copy(equalizer = eq)) }
    persist()
  }

  fun setAudioDsp(dsp: SnuggleAudioDspState) {
    audioEngine.applyAudioDsp(dsp)
    _uiState.update { it.copy(settings = it.settings.copy(audioDsp = dsp)) }
    persist()
  }

  fun setGlassSettings(glass: SnuggleGlassSettings) {
    _uiState.update { it.copy(settings = it.settings.copy(glass = glass)) }
    persist()
  }

  fun addAudioExtension(name: String, baseUrl: String, formatHint: String) {
    val cleanName = name.trim()
    val cleanUrl = baseUrl.trim()
    if (cleanName.isEmpty() || cleanUrl.isEmpty()) return
    val ext = SnuggleAudioExtension(
      id = "ext_${currentTimeMillis()}_${Random.nextInt(100, 999)}",
      name = cleanName,
      baseUrl = cleanUrl,
      enabled = true,
      formatHint = formatHint.ifBlank { "AAC / FLAC" },
      lastStatus = "Not tested",
    )
    _uiState.update {
      it.copy(settings = it.settings.copy(audioExtensions = it.settings.audioExtensions + ext))
    }
    persist()
    showBanner("Added extension \"$cleanName\"")
  }

  fun toggleAudioExtension(id: String, enabled: Boolean) {
    _uiState.update {
      it.copy(
        settings = it.settings.copy(
          audioExtensions = it.settings.audioExtensions.map { e ->
            if (e.id == id) e.copy(enabled = enabled) else e
          },
        ),
      )
    }
    persist()
  }

  fun removeAudioExtension(id: String) {
    _uiState.update {
      it.copy(
        settings = it.settings.copy(
          audioExtensions = it.settings.audioExtensions.filterNot { e -> e.id == id },
        ),
      )
    }
    persist()
  }

  fun testAudioExtension(id: String) {
    val ext = _uiState.value.settings.audioExtensions.firstOrNull { it.id == id } ?: return
    scope.launch {
      _uiState.update {
        it.copy(
          settings = it.settings.copy(
            audioExtensions = it.settings.audioExtensions.map { e ->
              if (e.id == id) e.copy(lastStatus = "Testing...") else e
            },
          ),
        )
      }
      val result = backend.testExtensionServer(ext.baseUrl)
      _uiState.update {
        it.copy(
          settings = it.settings.copy(
            audioExtensions = it.settings.audioExtensions.map { e ->
              if (e.id == id) e.copy(lastStatus = result) else e
            },
          ),
        )
      }
      persist()
    }
  }

  // Snuggle Connect actions
  fun refreshConnectDiscovery() {
    connectBridge.refreshDiscovery()
    showBanner("Scanning local Wi-Fi for Snuggle devices...")
  }

  fun connectPeerByIp(host: String, port: Int = 45870) {
    scope.launch {
      connectBridge.connectByIp(host, port).onSuccess { peer ->
        showBanner("Found ${peer.name} at ${peer.host}:${peer.port}")
      }.onFailure { err ->
        showBanner(err.message ?: "Could not reach device at $host")
      }
    }
  }

  fun sendConnectRemoteControl(action: String) {
    scope.launch {
      connectBridge.sendRemoteControl(action).onFailure { err ->
        showBanner(err.message ?: "Remote control failed")
      }
    }
  }

  fun generatePairingCode() {
    scope.launch {
      connectBridge.generatePairingCode().onFailure { err ->
        showBanner("Failed to generate code: ${err.message}")
      }
    }
  }

  fun pairWithPeer(peer: SnuggleConnectPeer, code: String) {
    scope.launch {
      connectBridge.pairWithPeer(peer, code).onSuccess {
        showBanner("Paired with ${peer.name}")
      }.onFailure { err ->
        showBanner("Pairing failed: ${err.message}")
      }
    }
  }

  fun unpairConnect() {
    scope.launch {
      connectBridge.unpair()
      showBanner("Unpaired & revoked LAN token")
    }
  }

  fun syncPlaylistsWithPeer() {
    scope.launch {
      val current = _uiState.value.userPlaylists
      connectBridge.syncPlaylists(current).onSuccess { merged ->
        _uiState.update { it.copy(userPlaylists = mergePlaylists(it.userPlaylists, merged)) }
        persist()
        showBanner("Synced ${merged.size} playlist(s) with paired device")
      }.onFailure { err ->
        showBanner("Playlist sync failed: ${err.message}")
      }
    }
  }

  fun handoffToPairedPeer() {
    val pb = _uiState.value.playback
    if (!_uiState.value.connect.paired) {
      showBanner("Pair a device in Snuggle Connect first")
      return
    }
    scope.launch {
      connectBridge.handoffPlayback(pb).onSuccess {
        audioEngine.pause()
        showBanner("Handed off playback to ${_uiState.value.connect.pairedPeerName}")
      }.onFailure { err ->
        showBanner("Handoff failed: ${err.message}")
      }
    }
  }

  fun switchOutputToLocal() {
    if (_uiState.value.connect.activeOutputIsRemote) {
      connectBridge.setOutputRemote(false)
      audioEngine.play()
      _uiState.update { it.copy(connect = it.connect.copy(activeOutputIsRemote = false)) }
      showBanner("Playing on this Desktop")
    }
  }

  // Listen Together actions (same WebSocket/Protobuf backend as Android)
  fun setListenTogetherServer(url: String) = listenTogetherBridge.setServerUrl(url)
  fun refreshListenTogetherServers() = listenTogetherBridge.refreshServers()
  fun createListenTogetherRoom(username: String) = listenTogetherBridge.createRoom(username)
  fun joinListenTogetherRoom(code: String, username: String) = listenTogetherBridge.joinRoom(code, username)
  fun approveListenTogetherJoin(userId: String) = listenTogetherBridge.approveJoin(userId)
  fun rejectListenTogetherJoin(userId: String) = listenTogetherBridge.rejectJoin(userId)
  fun leaveListenTogetherRoom() = listenTogetherBridge.leaveRoom()
  fun requestListenTogetherSync() = listenTogetherBridge.requestSync()

  // Spotify Login (OAuth 2.0 PKCE) & Spotify Connect actions
  fun signInSpotifyWithPkce(clientId: String) {
    scope.launch {
      spotifyBridge.signInWithPkce(clientId).onSuccess { session ->
        persistedSpotifySession = session
        persist()
        spotifyBridge.fetchPlaylists()
        spotifyBridge.fetchDevices()
        showBanner("Signed in to Spotify as ${session.displayName}")
      }.onFailure { err ->
        showBanner(err.message ?: "Spotify login failed")
      }
    }
  }

  fun signOutSpotify() {
    spotifyBridge.signOut()
    persistedSpotifySession = null
    persist()
    showBanner("Signed out of Spotify")
  }

  fun refreshSpotifyPlaylists() {
    scope.launch { spotifyBridge.fetchPlaylists() }
  }

  fun refreshSpotifyDevices() {
    scope.launch { spotifyBridge.fetchDevices() }
  }

  fun transferSpotifyPlayback(deviceId: String) {
    scope.launch {
      spotifyBridge.transferPlayback(deviceId).onSuccess {
        showBanner("Transferred Spotify playback")
      }.onFailure { err ->
        showBanner(err.message ?: "Spotify Connect error")
      }
    }
  }

  fun controlSpotifyConnect(action: String) {
    scope.launch {
      spotifyBridge.remoteControl(action).onFailure { err ->
        showBanner(err.message ?: "Spotify Connect error")
      }
    }
  }

  fun toggleDownload(track: SnuggleTrack) {
    _uiState.update { st ->
      val exists = st.downloadedTracks.any { it.id == track.id }
      val next = if (exists) st.downloadedTracks.filterNot { it.id == track.id } else listOf(track) + st.downloadedTracks
      st.copy(downloadedTracks = next)
    }
    persist()
    val isNowDownloaded = _uiState.value.isDownloaded(track.id)
    showBanner(if (isNowDownloaded) "Added \"${track.title}\" to Downloads" else "Removed from Downloads")
  }

  fun openPlaylistPicker(track: SnuggleTrack) {
    _uiState.update { it.copy(playlistPickerTrack = track) }
  }

  fun dismissPlaylistPicker() {
    _uiState.update { it.copy(playlistPickerTrack = null) }
  }

  fun openAlbumForTrack(track: SnuggleTrack) {
    val aid = track.albumId?.takeIf { it.isNotBlank() }
    if (aid != null) {
      openAlbum(aid, track.album ?: "Album", track.artist, track.thumbnailUrl)
      return
    }
    val albumName = track.album?.takeIf { it.isNotBlank() }
    if (albumName == null) {
      showBanner("Album unavailable for \"${track.title}\"")
      return
    }
    showBanner("Finding album \"$albumName\"...")
    scope.launch {
      val match = runCatching {
        backend.search("$albumName ${track.resolvedArtistRefs().firstOrNull()?.name.orEmpty()}", SnuggleSearchFilter.ALBUMS)
          .albums.firstOrNull()
      }.getOrNull()
      if (match != null) {
        dismissBanner()
        openAlbum(match.id, match.title, match.artist, match.thumbnailUrl)
      } else {
        showBanner("Album unavailable for \"${track.title}\"")
      }
    }
  }

  fun startRadio(track: SnuggleTrack) {
    showBanner("Starting radio from \"${track.title}\"...")
    scope.launch {
      val related = runCatching { backend.getRelatedTracks(track.id) }.getOrDefault(emptyList())
      val radioQueue = (listOf(track) + related).distinctBy { it.id }
      playTrack(track, radioQueue)
      showBanner("Radio started · ${radioQueue.size} tracks")
    }
  }

  fun cycleLyricsProvider() {
    val providers = listOf("LrcLib", "SimpMusic", "BetterLyrics", "KuGou", "YouLy+")
    val cur = _uiState.value.settings.mainLyricsProvider
    val idx = providers.indexOfFirst { it.equals(cur, ignoreCase = true) }
    val next = providers[(idx + 1) % providers.size]
    _uiState.update { it.copy(settings = it.settings.copy(mainLyricsProvider = next)) }
    persist()
    showBanner("Main Lyrics Provider: $next")
  }

  fun openCustomLyricsEditor(track: SnuggleTrack) {
    _uiState.update { it.copy(customLyricsEditorTrack = track) }
  }

  fun dismissCustomLyricsEditor() {
    _uiState.update { it.copy(customLyricsEditorTrack = null) }
  }

  fun saveCustomLyrics(trackId: String, rawText: String) {
    val clean = rawText.trim()
    _uiState.update { st ->
      val nextMap = if (clean.isEmpty()) st.customLyrics - trackId else st.customLyrics + (trackId to clean)
      val nextLines = if (st.playback.currentTrack?.id == trackId && clean.isNotEmpty()) {
        clean.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.map { SnuggleLyricsLine(-1L, it) }.toList()
      } else st.lyrics
      st.copy(customLyrics = nextMap, customLyricsEditorTrack = null, lyrics = nextLines)
    }
    persist()
    showBanner(if (clean.isEmpty()) "Custom lyrics cleared" else "Custom lyrics saved")
  }

  fun openSleepTimerDialog() {
    _uiState.update { it.copy(showSleepTimerDialog = true) }
  }

  fun dismissSleepTimerDialog() {
    _uiState.update { it.copy(showSleepTimerDialog = false) }
  }

  fun setSleepTimerMinutes(minutes: Int) {
    sleepTimerJob?.cancel()
    _uiState.update { it.copy(showSleepTimerDialog = false) }
    if (minutes <= 0) {
      _uiState.update { it.copy(sleepTimerRemainingSec = 0) }
      showBanner("Sleep timer turned off")
      return
    }
    val totalSec = minutes * 60
    _uiState.update { it.copy(sleepTimerRemainingSec = totalSec) }
    showBanner("Sleep timer set for $minutes min")
    sleepTimerJob = scope.launch {
      var rem = totalSec
      while (rem > 0) {
        delay(1000L)
        rem--
        _uiState.update { it.copy(sleepTimerRemainingSec = rem) }
      }
      audioEngine.pause()
      showBanner("Sleep timer ended — playback paused")
    }
  }

  fun openSpeedPitchDialog() {
    _uiState.update { it.copy(showSpeedPitchDialog = true) }
  }

  fun dismissSpeedPitchDialog() {
    _uiState.update { it.copy(showSpeedPitchDialog = false) }
  }

  fun setPlaybackSpeedAndPitch(speed: Float, pitch: Float) {
    val sp = speed.coerceIn(0.5f, 2.0f)
    val pt = pitch.coerceIn(0.5f, 2.0f)
    audioEngine.setPlaybackSpeed(sp)
    _uiState.update {
      it.copy(settings = it.settings.copy(playbackSpeed = sp, playbackPitch = pt))
    }
    persist()
  }

  fun openSongDna(track: SnuggleTrack) {
    songDnaJob?.cancel()
    _uiState.update {
      it.copy(
        songDetailTrack = null,
        songDnaTrack = track,
        isLoadingSongDna = true,
        songDnaData = SnuggleSongDnaData(
          trackId = track.id,
          trackTitle = track.title,
          albumTitle = track.album,
          albumThumbnailUrl = track.thumbnailUrl,
          performers = track.resolvedArtistRefs().map { it.name },
          artistName = track.resolvedArtistRefs().firstOrNull()?.name,
          artistId = track.resolvedArtistRefs().firstOrNull()?.id?.takeIf { id -> id.isNotBlank() && !id.contains(',') },
        ),
      )
    }
    songDnaJob = scope.launch {
      val data = runCatching { backend.fetchSongDna(track) }.getOrNull()
      _uiState.update { st ->
        if (st.songDnaTrack?.id == track.id) {
          st.copy(isLoadingSongDna = false, songDnaData = data ?: st.songDnaData)
        } else {
          st
        }
      }
    }
  }

  fun closeSongDna() {
    songDnaJob?.cancel()
    _uiState.update { it.copy(songDnaTrack = null, isLoadingSongDna = false) }
  }

  fun clearHistory() {
    _uiState.update { it.copy(history = emptyList(), sidebarHistoryArtists = emptyList()) }
    persist()
    showBanner("Listening history cleared")
  }

  private fun showBanner(message: String) {
    bannerJob?.cancel()
    _uiState.update { it.copy(statusBanner = message) }
    bannerJob = scope.launch {
      delay(3500)
      _uiState.update { state -> if (state.statusBanner == message) state.copy(statusBanner = null) else state }
    }
  }

  fun dismissBanner() {
    _uiState.update { it.copy(statusBanner = null) }
  }

  private fun buildPersistedPayload(): SnugglePersistedState {
    val s = _uiState.value
    val retained = if (!s.miniPlayerDismissed && s.playback.currentTrack != null) {
      SnugglePersistedPlayback(
        track = s.playback.currentTrack,
        queue = s.playback.queue.take(50),
        positionMs = s.playback.positionMs.coerceAtLeast(0L),
      )
    } else null
    return SnugglePersistedState(
      likedSongs = s.likedSongs,
      dislikedSongs = s.dislikedSongs,
      downloadedTracks = s.downloadedTracks,
      blockedArtists = s.blockedArtists,
      followedArtists = s.followedArtists,
      playlists = s.userPlaylists,
      history = s.history,
      searchHistory = s.searchHistory,
      customLyrics = s.customLyrics,
      settings = s.settings,
      cachedHomeFeed = if (s.homeFeed.sections.isNotEmpty() && s.activeHomeMood == null) s.homeFeed else null,
      retainedPlayback = retained,
      miniPlayerDismissed = s.miniPlayerDismissed,
      spotifySession = persistedSpotifySession,
    )
  }

  private fun persist() {
    val payload = buildPersistedPayload()
    scope.launch(Dispatchers.Default) {
      runCatching { localStore.save(payload) }
    }
  }

  fun release() {
    runCatching {
      val payload = buildPersistedPayload()
      runBlocking(Dispatchers.Default) { localStore.save(payload) }
    }
    connectBridge.stop()
    listenTogetherBridge.release()
    audioEngine.release()
  }
}
