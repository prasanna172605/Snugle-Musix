package snuggle.musix.shared.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import snuggle.musix.shared.model.*

object AndroidSnuggleContextHolder {
  var appContext: Context? = null
  var audioEngineOverride: SnuggleAudioEngine? = null
  var backendOverride: SnuggleBackend? = null
  var localStoreOverride: SnuggleLocalStore? = null
  var connectBridgeOverride: SnuggleConnectBridge? = null
}

actual fun platformName(): String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun openExternalUrl(url: String) {
  val ctx = AndroidSnuggleContextHolder.appContext ?: return
  runCatching {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    ctx.startActivity(intent)
  }
}

actual fun shareSnuggleContent(payload: SnuggleSharePayload): Boolean {
  val ctx = AndroidSnuggleContextHolder.appContext ?: return false
  val text = payload.url?.takeIf { it.isNotBlank() } ?: payload.fallbackText
  if (text.isBlank()) return false
  return runCatching {
    val send = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, payload.title)
      putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(send, "Share ${payload.kind}").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    ctx.startActivity(chooser)
    true
  }.getOrDefault(false)
}

actual fun copyTextToSystemClipboard(text: String): Boolean {
  val ctx = AndroidSnuggleContextHolder.appContext ?: return false
  return runCatching {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    cm.setPrimaryClip(android.content.ClipData.newPlainText("Snuggle Musix", text))
    true
  }.getOrDefault(false)
}

actual fun createDefaultAudioEngine(): SnuggleAudioEngine =
  AndroidSnuggleContextHolder.audioEngineOverride ?: NoOpAndroidAudioEngine()

actual fun createDefaultBackend(): SnuggleBackend =
  AndroidSnuggleContextHolder.backendOverride ?: NoOpAndroidBackend()

actual fun createDefaultLocalStore(): SnuggleLocalStore =
  AndroidSnuggleContextHolder.localStoreOverride ?: NoOpAndroidLocalStore()

actual fun createDefaultConnectBridge(): SnuggleConnectBridge =
  AndroidSnuggleContextHolder.connectBridgeOverride ?: NoOpConnectBridge()

actual fun createDefaultListenTogetherBridge(): SnuggleListenTogetherBridge = NoOpListenTogetherBridge()

actual fun createDefaultSpotifyBridge(): SnuggleSpotifyBridge = NoOpSpotifyBridge()

actual fun applyAppIconVariant(variant: SnuggleIconVariant) {}

actual fun loadAppIconBitmap(variant: SnuggleIconVariant): ImageBitmap? = null

actual suspend fun extractArtworkSeedColor(url: String?): Color? = null

private class NoOpConnectBridge : SnuggleConnectBridge {
  override val state: StateFlow<SnuggleConnectState> = MutableStateFlow(SnuggleConnectState(statusMessage = "Managed by Android LanSyncManager"))
  override fun start(deviceName: String) {}
  override suspend fun generatePairingCode(): Result<Pair<String, Long>> = Result.failure(UnsupportedOperationException("Use Android LanSyncManager"))
  override suspend fun pairWithPeer(peer: SnuggleConnectPeer, code: String): Result<Unit> = Result.failure(UnsupportedOperationException("Use Android LanSyncManager"))
  override suspend fun unpair() {}
  override suspend fun syncPlaylists(playlists: List<SnuggleUserPlaylist>): Result<List<SnuggleUserPlaylist>> = Result.success(playlists)
  override suspend fun handoffPlayback(playback: SnugglePlaybackState): Result<Unit> = Result.failure(UnsupportedOperationException("Use Android LanSyncManager"))
  override fun updateLocalState(playback: SnugglePlaybackState) {}
  override fun setOnIncomingHandoff(listener: (SnuggleTrack?, List<SnuggleTrack>, Long, Boolean) -> Unit) {}
  override fun stop() {}
}

private class NoOpListenTogetherBridge : SnuggleListenTogetherBridge {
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

private class NoOpSpotifyBridge : SnuggleSpotifyBridge {
  override val state: StateFlow<SnuggleSpotifyState> = MutableStateFlow(SnuggleSpotifyState())
  override fun restoreSession(session: SnuggleSpotifySession?) {}
  override suspend fun signInWithPkce(clientId: String): Result<SnuggleSpotifySession> = Result.failure(UnsupportedOperationException("Use Android SpotifyAuth"))
  override suspend fun refreshSession(): Result<SnuggleSpotifySession> = Result.failure(UnsupportedOperationException("Use Android SpotifyAuth"))
  override suspend fun fetchPlaylists(): Result<List<SnugglePlaylistSummary>> = Result.success(emptyList())
  override suspend fun fetchDevices(): Result<List<SnuggleSpotifyDevice>> = Result.success(emptyList())
  override suspend fun transferPlayback(deviceId: String, play: Boolean): Result<Unit> = Result.failure(UnsupportedOperationException("Use Android SpotifyAuth"))
  override suspend fun remoteControl(action: String, positionMs: Long?, volumePercent: Int?): Result<Unit> = Result.failure(UnsupportedOperationException("Use Android SpotifyAuth"))
  override fun signOut() {}
}

private class NoOpAndroidAudioEngine : SnuggleAudioEngine {
  override val playbackState: StateFlow<SnugglePlaybackState> = MutableStateFlow(SnugglePlaybackState())
  override val isAvailable: Boolean = false
  override val unavailableReason: String = "Delegate playback to Android MusicService (Media3)."
  override fun loadAndPlay(track: SnuggleTrack, stream: ResolvedAudioStream, initialVolume: Float) {}
  override fun play() {}
  override fun pause() {}
  override fun seekTo(positionMs: Long) {}
  override fun setVolume(volume: Float) {}
  override fun stop() {}
  override fun setOnTrackCompleted(listener: () -> Unit) {}
  override fun release() {}
}

private class NoOpAndroidBackend : SnuggleBackend {
  override suspend fun loadHomeFeed(region: RegionProfile, recentHistory: List<SnuggleTrack>, moodQuery: String?): SnuggleHomeFeed =
    SnuggleHomeFeed(regionCode = region.regionCode)
  override suspend fun search(query: String, filter: SnuggleSearchFilter): SnuggleSearchResults = SnuggleSearchResults(query = query)
  override suspend fun getSearchSuggestions(query: String): List<String> = emptyList()
  override suspend fun getPlaylistDetails(playlistId: String): SnugglePlaylistSummary? = null
  override suspend fun resolveAudioStream(trackId: String): Result<ResolvedAudioStream> =
    Result.failure(UnsupportedOperationException("Use Android YTPlayerUtils / MusicService"))
  override suspend fun fetchSyncedLyrics(track: SnuggleTrack): List<SnuggleLyricsLine> = emptyList()
  override suspend fun getRelatedTracks(trackId: String): List<SnuggleTrack> = emptyList()
}

private class NoOpAndroidLocalStore : SnuggleLocalStore {
  override suspend fun load(): SnugglePersistedState = SnugglePersistedState()
  override suspend fun save(state: SnugglePersistedState) {}
  override fun storageLocationDescription(): String = "Android DataStore / Room MusicDatabase"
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
    if (!url.isNullOrBlank()) {
      AsyncImage(
        model = url,
        contentDescription = contentDescription,
        contentScale = contentScale,
        alignment = alignment,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Icon(
        imageVector = fallbackIcon,
        contentDescription = contentDescription,
        tint = Color(0xFF6B6B7A),
        modifier = Modifier.size(26.dp),
      )
    }
  }
}
