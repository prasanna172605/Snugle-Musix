package snuggle.musix.shared.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import platform.Foundation.NSDate
import platform.Foundation.NSURL
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIApplication
import snuggle.musix.shared.model.*

actual fun platformName(): String = "iOS (UIKit target configured; packaging requires macOS/Xcode)"

actual fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

actual fun openExternalUrl(url: String) {
  val nsUrl = NSURL.URLWithString(url) ?: return
  UIApplication.sharedApplication.openURL(nsUrl)
}

actual fun shareSnuggleContent(payload: SnuggleSharePayload): Boolean = false

actual fun copyTextToSystemClipboard(text: String): Boolean = false

actual fun createDefaultAudioEngine(): SnuggleAudioEngine = IosPlaceholderAudioEngine()
actual fun createDefaultBackend(): SnuggleBackend = IosPlaceholderBackend()
actual fun createDefaultLocalStore(): SnuggleLocalStore = IosPlaceholderLocalStore()
actual fun createDefaultConnectBridge(): SnuggleConnectBridge = IosPlaceholderConnectBridge()
actual fun createDefaultListenTogetherBridge(): SnuggleListenTogetherBridge = IosPlaceholderListenTogetherBridge()
actual fun createDefaultSpotifyBridge(): SnuggleSpotifyBridge = IosPlaceholderSpotifyBridge()
actual fun applyAppIconVariant(variant: SnuggleIconVariant) {}
actual fun loadAppIconBitmap(variant: SnuggleIconVariant): ImageBitmap? = null
actual suspend fun extractArtworkSeedColor(url: String?): Color? = null

private class IosPlaceholderConnectBridge : SnuggleConnectBridge {
  override val state: StateFlow<SnuggleConnectState> = MutableStateFlow(SnuggleConnectState(statusMessage = "Pending macOS/Xcode build"))
  override fun start(deviceName: String) {}
  override suspend fun generatePairingCode(): Result<Pair<String, Long>> = Result.failure(UnsupportedOperationException("iOS Connect pending Xcode"))
  override suspend fun pairWithPeer(peer: SnuggleConnectPeer, code: String): Result<Unit> = Result.failure(UnsupportedOperationException("iOS Connect pending Xcode"))
  override suspend fun unpair() {}
  override suspend fun syncPlaylists(playlists: List<SnuggleUserPlaylist>): Result<List<SnuggleUserPlaylist>> = Result.success(playlists)
  override suspend fun handoffPlayback(playback: SnugglePlaybackState): Result<Unit> = Result.failure(UnsupportedOperationException("iOS Connect pending Xcode"))
  override fun updateLocalState(playback: SnugglePlaybackState) {}
  override fun setOnIncomingHandoff(listener: (SnuggleTrack?, List<SnuggleTrack>, Long, Boolean) -> Unit) {}
  override fun stop() {}
}

private class IosPlaceholderListenTogetherBridge : SnuggleListenTogetherBridge {
  override val state: StateFlow<SnuggleListenTogetherState> = MutableStateFlow(SnuggleListenTogetherState())
  override fun refreshServers() {}
  override fun setServerUrl(url: String) {}
  override fun createRoom(username: String) {}
  override fun joinRoom(roomCode: String, username: String) {}
  override fun approveJoin(userId: String) {}
  override fun rejectJoin(userId: String, reason: String) {}
  override fun leaveRoom() {}
  override fun requestSync() {}
  override fun sendPlaybackAction(action: String, track: SnuggleTrack?, positionMs: Long) {}
  override fun setOnRemotePlaybackEvent(listener: (String, SnuggleTrack?, Long, Boolean) -> Unit) {}
  override fun release() {}
}

private class IosPlaceholderSpotifyBridge : SnuggleSpotifyBridge {
  override val state: StateFlow<SnuggleSpotifyState> = MutableStateFlow(SnuggleSpotifyState())
  override fun restoreSession(session: SnuggleSpotifySession?) {}
  override suspend fun signInWithPkce(clientId: String): Result<SnuggleSpotifySession> = Result.failure(UnsupportedOperationException("iOS pending Xcode"))
  override suspend fun refreshSession(): Result<SnuggleSpotifySession> = Result.failure(UnsupportedOperationException("iOS pending Xcode"))
  override suspend fun fetchPlaylists(): Result<List<SnugglePlaylistSummary>> = Result.success(emptyList())
  override suspend fun fetchDevices(): Result<List<SnuggleSpotifyDevice>> = Result.success(emptyList())
  override suspend fun transferPlayback(deviceId: String, play: Boolean): Result<Unit> = Result.failure(UnsupportedOperationException("iOS pending Xcode"))
  override suspend fun remoteControl(action: String, positionMs: Long?, volumePercent: Int?): Result<Unit> = Result.failure(UnsupportedOperationException("iOS pending Xcode"))
  override fun signOut() {}
}

private class IosPlaceholderAudioEngine : SnuggleAudioEngine {
  override val playbackState: StateFlow<SnugglePlaybackState> = MutableStateFlow(SnugglePlaybackState())
  override val isAvailable: Boolean = false
  override val unavailableReason: String = "AVPlayer bridge pending macOS/Xcode build."
  override fun loadAndPlay(track: SnuggleTrack, stream: ResolvedAudioStream, initialVolume: Float) {}
  override fun play() {}
  override fun pause() {}
  override fun seekTo(positionMs: Long) {}
  override fun setVolume(volume: Float) {}
  override fun stop() {}
  override fun setOnTrackCompleted(listener: () -> Unit) {}
  override fun release() {}
}

private class IosPlaceholderBackend : SnuggleBackend {
  override suspend fun loadHomeFeed(region: RegionProfile, recentHistory: List<SnuggleTrack>, moodQuery: String?): SnuggleHomeFeed =
    SnuggleHomeFeed(regionCode = region.regionCode)
  override suspend fun search(query: String, filter: SnuggleSearchFilter): SnuggleSearchResults = SnuggleSearchResults(query = query)
  override suspend fun getSearchSuggestions(query: String): List<String> = emptyList()
  override suspend fun getPlaylistDetails(playlistId: String): SnugglePlaylistSummary? = null
  override suspend fun resolveAudioStream(trackId: String): Result<ResolvedAudioStream> =
    Result.failure(UnsupportedOperationException("iOS stream resolver pending macOS/Xcode build"))
  override suspend fun fetchSyncedLyrics(track: SnuggleTrack): List<SnuggleLyricsLine> = emptyList()
  override suspend fun getRelatedTracks(trackId: String): List<SnuggleTrack> = emptyList()
}

private class IosPlaceholderLocalStore : SnuggleLocalStore {
  override suspend fun load(): SnugglePersistedState = SnugglePersistedState()
  override suspend fun save(state: SnugglePersistedState) {}
  override fun storageLocationDescription(): String = "iOS Documents / NSUserDefaults (pending Xcode)"
}

@Composable
actual fun SnuggleRemoteImage(
  url: String?,
  contentDescription: String?,
  modifier: Modifier,
  contentScale: ContentScale,
  fallbackIcon: ImageVector,
  alignment: Alignment,
) {
  Box(
    modifier = modifier.background(Color(0xFF1A1A22)),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = fallbackIcon,
      contentDescription = contentDescription,
      tint = Color(0xFF6B6B7A),
      modifier = Modifier.size(26.dp),
    )
  }
}
