package snuggle.musix.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import snuggle.musix.shared.model.*

interface SnuggleAudioEngine {
  val playbackState: StateFlow<SnugglePlaybackState>
  val videoFrame: StateFlow<ImageBitmap?>
    get() = MutableStateFlow(null)
  val isAvailable: Boolean
  val unavailableReason: String?

  fun loadAndPlay(track: SnuggleTrack, stream: ResolvedAudioStream, initialVolume: Float)
  fun play()
  fun pause()
  fun seekTo(positionMs: Long)
  fun setVolume(volume: Float)
  fun setPlaybackSpeed(speed: Float) {}
  fun applyEqualizer(eq: SnuggleEqualizerState) {}
  fun applyAudioDsp(dsp: SnuggleAudioDspState) {}
  fun attachVideoStream(stream: ResolvedAudioStream, positionMs: Long, isPlaying: Boolean) {}
  fun detachVideo() {}
  fun stop()
  fun setOnTrackCompleted(listener: () -> Unit)
  fun setOnPlaybackError(listener: (String) -> Unit) {}
  fun setOnVideoError(listener: (String) -> Unit) {}
  fun release()
}

interface SnuggleBackend {
  suspend fun loadHomeFeed(region: RegionProfile, recentHistory: List<SnuggleTrack>, moodQuery: String? = null): SnuggleHomeFeed
  suspend fun search(query: String, filter: SnuggleSearchFilter = SnuggleSearchFilter.ALL): SnuggleSearchResults
  suspend fun getSearchSuggestions(query: String): List<String>
  suspend fun getPlaylistDetails(playlistId: String): SnugglePlaylistSummary?
  suspend fun getArtistDetails(artistId: String): SnuggleArtistDetail? = null
  suspend fun getAlbumDetails(albumId: String): SnuggleAlbumDetail? = null
  suspend fun fetchBestPartStartMs(track: SnuggleTrack, lyrics: List<SnuggleLyricsLine>, durationMs: Long): Pair<Long, String>? = null
  suspend fun resolveAudioStream(trackId: String): Result<ResolvedAudioStream>
  suspend fun resolveAudioStreamExcluding(trackId: String, excludedLabels: Set<String>): Result<ResolvedAudioStream> =
    resolveAudioStream(trackId)
  suspend fun resolveVideoStream(trackId: String, title: String = "", artist: String = ""): Result<ResolvedAudioStream> =
    Result.failure(UnsupportedOperationException("Video playback not supported"))
  fun setPreferredAudioQuality(quality: String) {}
  suspend fun prefetchAudioStream(trackId: String) {}
  suspend fun fetchSyncedLyrics(track: SnuggleTrack): List<SnuggleLyricsLine>
  suspend fun getRelatedTracks(trackId: String): List<SnuggleTrack>
  suspend fun testExtensionServer(baseUrl: String): String = "Reachability check unavailable"
  suspend fun fetchSongDna(track: SnuggleTrack): SnuggleSongDnaData? = null
}

interface SnuggleLocalStore {
  suspend fun load(): SnugglePersistedState
  suspend fun save(state: SnugglePersistedState)
  fun storageLocationDescription(): String
  fun storageSizeBytes(): Long = 0L
  fun openDataFolder() {}
  fun clearImageCache() {}
  suspend fun exportBackup(state: SnugglePersistedState): Result<String> =
    Result.failure(UnsupportedOperationException("Backup export not supported"))
  suspend fun importBackup(): Result<SnugglePersistedState> =
    Result.failure(UnsupportedOperationException("Backup import not supported"))
}

interface SnuggleConnectBridge {
  val state: StateFlow<SnuggleConnectState>
  fun start(deviceName: String)
  fun refreshDiscovery() {}
  suspend fun connectByIp(host: String, port: Int = 45870): Result<SnuggleConnectPeer> =
    Result.failure(UnsupportedOperationException("Manual IP connect not supported"))
  suspend fun generatePairingCode(): Result<Pair<String, Long>>
  suspend fun pairWithPeer(peer: SnuggleConnectPeer, code: String): Result<Unit>
  suspend fun unpair()
  suspend fun syncPlaylists(playlists: List<SnuggleUserPlaylist>): Result<List<SnuggleUserPlaylist>>
  suspend fun handoffPlayback(playback: SnugglePlaybackState): Result<Unit>
  suspend fun sendRemoteControl(action: String, positionMs: Long? = null, volume: Float? = null): Result<Unit> =
    Result.failure(UnsupportedOperationException("Remote control not supported"))
  fun setOutputRemote(remote: Boolean) {}
  fun updateLocalState(playback: SnugglePlaybackState)
  fun setOnIncomingHandoff(listener: (SnuggleTrack?, List<SnuggleTrack>, Long, Boolean) -> Unit)
  fun setOnRemoteControl(listener: (action: String, positionMs: Long?, volume: Float?) -> Unit) {}
  fun stop()
}

interface SnuggleListenTogetherBridge {
  val state: StateFlow<SnuggleListenTogetherState>
  fun refreshServers()
  fun setServerUrl(url: String)
  fun createRoom(username: String)
  fun joinRoom(roomCode: String, username: String)
  fun approveJoin(userId: String)
  fun rejectJoin(userId: String, reason: String = "Declined by host")
  fun leaveRoom()
  fun requestSync()
  fun sendPlaybackAction(action: String, track: SnuggleTrack? = null, positionMs: Long = 0L)
  fun setOnRemotePlaybackEvent(listener: (action: String, track: SnuggleTrack?, positionMs: Long, isPlaying: Boolean) -> Unit)
  fun release()
}

interface SnuggleSpotifyBridge {
  val state: StateFlow<SnuggleSpotifyState>
  fun restoreSession(session: SnuggleSpotifySession?)
  suspend fun signInWithPkce(clientId: String): Result<SnuggleSpotifySession>
  suspend fun refreshSession(): Result<SnuggleSpotifySession>
  suspend fun fetchPlaylists(): Result<List<SnugglePlaylistSummary>>
  suspend fun fetchDevices(): Result<List<SnuggleSpotifyDevice>>
  suspend fun transferPlayback(deviceId: String, play: Boolean = true): Result<Unit>
  suspend fun remoteControl(action: String, positionMs: Long? = null, volumePercent: Int? = null): Result<Unit>
  fun signOut()
}

expect fun platformName(): String
expect fun currentTimeMillis(): Long
expect fun openExternalUrl(url: String)
expect fun shareSnuggleContent(payload: SnuggleSharePayload): Boolean
expect fun copyTextToSystemClipboard(text: String): Boolean
expect fun createDefaultAudioEngine(): SnuggleAudioEngine
expect fun createDefaultBackend(): SnuggleBackend
expect fun createDefaultLocalStore(): SnuggleLocalStore
expect fun createDefaultConnectBridge(): SnuggleConnectBridge
expect fun createDefaultListenTogetherBridge(): SnuggleListenTogetherBridge
expect fun createDefaultSpotifyBridge(): SnuggleSpotifyBridge
expect fun applyAppIconVariant(variant: SnuggleIconVariant)
expect fun loadAppIconBitmap(variant: SnuggleIconVariant): ImageBitmap?
expect suspend fun extractArtworkSeedColor(url: String?): Color?

@Composable
expect fun SnuggleRemoteImage(
  url: String?,
  contentDescription: String?,
  modifier: Modifier,
  contentScale: ContentScale,
  fallbackIcon: ImageVector,
  alignment: Alignment = Alignment.Center,
)
