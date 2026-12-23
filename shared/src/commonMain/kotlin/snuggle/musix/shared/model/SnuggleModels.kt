package snuggle.musix.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class SnuggleIconVariant(val key: String, val displayName: String, val resourceName: String) {
  DEFAULT("default", "Default (Light Liquid Glass)", "icons/default.png"),
  DARK_GLASS("dark_glass", "Dark Liquid Glass", "icons/dark_glass.png"),
  POOKIE_PINK("pookie_pink", "Pookie Pink", "icons/pookie_pink.png"),
  PEARL_FROST("pearl_frost", "Pearl Frost", "icons/pearl_frost.png"),
  CYBER_TECH("cyber_tech", "Cyber Tech", "icons/cyber_tech.png"),
  SUNSET_VIBES("sunset_vibes", "Sunset Vibes", "icons/sunset_vibes.png"),
  OG_LOGO("og_logo", "OG Logo", "icons/og_logo.png");

  companion object {
    fun fromKey(key: String?): SnuggleIconVariant =
      entries.firstOrNull { it.key.equals(key, ignoreCase = true) || it.name.equals(key, ignoreCase = true) }
        ?: DEFAULT
  }
}

@Serializable
enum class SnuggleThemeStyle(val displayName: String, val description: String) {
  DYNAMIC_ARTWORK("Dynamic (Material You)", "Derives tonal M3 color roles from playing artwork & system"),
  DEFAULT("Snuggle Classic", "Dark surfaces with Snuggle signature accents"),
  PURE_BLACK("Pure Black (OLED)", "True #000000 canvas for OLED panels"),
  NOTHING("Nothing UI", "Minimal monochrome high-contrast surface styling"),
  LIQUID_GLASS("Liquid Glass", "Translucent glass cards, pills & floating mini-player"),
}

@Serializable
data class SnuggleAudioDspState(
  val spatial8dEnabled: Boolean = false,
  val spatial8dSpeedHz: Float = 0.14f,
  val reverbEnabled: Boolean = false,
  val reverbMix: Float = 0.30f,
  val reverbRoomSize: Float = 0.55f,
  val bassBoostDb: Float = 0f,
)

@Serializable
data class SnuggleGlassSettings(
  val blurRadiusDp: Float = 22f,
  val tintOpacity: Float = 0.42f,
  val refractionAmountDp: Float = 26f,
  val chromaticAberration: Float = 0.10f,
  val vibrancy: Float = 1.42f,
  val lensHeight: Float = 0.5f,
  val depthEffect: Boolean = false,
  val playerEnabled: Boolean = true,
  val miniPlayerEnabled: Boolean = true,
  val navBarEnabled: Boolean = true,
)

@Serializable
data class SnuggleBlockedArtist(
  val id: String,
  val name: String,
)

@Serializable
data class SnuggleArtistRef(
  val id: String,
  val name: String,
)

@Serializable
data class SnuggleArtistDetail(
  val id: String,
  val name: String,
  val thumbnailUrl: String? = null,
  val subscriberCount: String? = null,
  val monthlyListenerCount: String? = null,
  val description: String? = null,
  val topSongs: List<SnuggleTrack> = emptyList(),
  val albums: List<SnuggleAlbumSummary> = emptyList(),
  val singles: List<SnuggleAlbumSummary> = emptyList(),
  val playlists: List<SnugglePlaylistSummary> = emptyList(),
  val relatedArtists: List<SnuggleArtistSummary> = emptyList(),
)

@Serializable
data class SnuggleAlbumDetail(
  val id: String,
  val title: String,
  val artist: String = "",
  val year: String? = null,
  val thumbnailUrl: String? = null,
  val tracks: List<SnuggleTrack> = emptyList(),
)

@Serializable
data class SnuggleEqualizerState(
  val enabled: Boolean = false,
  val presetName: String = "Flat",
  val preampDb: Float = 0f,
  // 10 bands: 31Hz, 62Hz, 125Hz, 250Hz, 500Hz, 1kHz, 2kHz, 4kHz, 8kHz, 16kHz (-12..+12 dB)
  val bandsDb: List<Float> = List(10) { 0f },
) {
  companion object {
    val FREQ_LABELS = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
    val PRESETS: Map<String, Pair<Float, List<Float>>> = linkedMapOf(
      "Flat" to (0f to listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
      "Snuggle Signature" to (1.5f to listOf(4.5f, 3.5f, 2f, 0f, -0.5f, 0.5f, 1.5f, 2.5f, 3.5f, 4f)),
      "Bass Boost" to (2f to listOf(7f, 6f, 4.5f, 2f, 0f, 0f, 0f, 0f, 0f, 0f)),
      "Vocal" to (0.5f to listOf(-2f, -1.5f, -1f, 1f, 4f, 4.5f, 3.5f, 1.5f, 0f, -1f)),
      "Rock" to (1f to listOf(4f, 3f, 1.5f, -1f, -1.5f, 0.5f, 2.5f, 3.5f, 4f, 3.5f)),
      "Pop" to (0.5f to listOf(-1f, 1f, 3f, 3.5f, 2f, 0f, -0.5f, 1f, 2.5f, 3f)),
      "Classical" to (0f to listOf(3.5f, 3f, 2f, 1f, -0.5f, -0.5f, 0f, 2f, 3f, 3.5f)),
      "Electronic" to (1.5f to listOf(5.5f, 4.5f, 1.5f, 0f, -1.5f, 1.5f, 0.5f, 2.5f, 4.5f, 5f)),
      "Jazz" to (0.5f to listOf(3f, 2.5f, 1f, 1.5f, -1f, -1f, 0f, 1.5f, 2.5f, 3f)),
    )
  }
}

@Serializable
data class SnuggleAudioExtension(
  val id: String,
  val name: String,
  val baseUrl: String,
  val enabled: Boolean = true,
  val formatHint: String = "AAC / FLAC",
  val lastStatus: String = "Not tested",
)

@Serializable
data class SnuggleConnectPeer(
  val id: String,
  val name: String,
  val platform: String,
  val host: String,
  val port: Int,
  val lastSeenMs: Long = 0L,
)

@Serializable
data class SnuggleConnectState(
  val adapterRunning: Boolean = false,
  val deviceId: String = "",
  val deviceName: String = "",
  val lanPort: Int = 0,
  val localIps: List<String> = emptyList(),
  val pairingCode: String = "",
  val pairingExpiresAtMs: Long = 0L,
  val paired: Boolean = false,
  val pairedPeerId: String = "",
  val pairedPeerName: String = "",
  val pairedPeerHost: String = "",
  val pairedPeerPort: Int = 0,
  val activeOutputIsRemote: Boolean = false,
  val peers: List<SnuggleConnectPeer> = emptyList(),
  val statusMessage: String = "Starting LAN adapter...",
)

@Serializable
data class SnuggleTrack(
  val id: String,
  val title: String,
  val artist: String,
  val artists: List<SnuggleArtistRef> = emptyList(),
  val album: String? = null,
  val albumId: String? = null,
  val thumbnailUrl: String? = null,
  val durationSec: Int? = null,
  val explicit: Boolean = false,
  val playlistId: String? = null,
) {
  /**
   * Returns individual structured artist entries when available; falls back to a single
   * unnamed-ID entry only when no structured metadata exists (never guesses IDs from commas).
   */
  fun resolvedArtistRefs(): List<SnuggleArtistRef> =
    if (artists.isNotEmpty()) {
      artists.filter { it.name.isNotBlank() }
    } else if (artist.isNotBlank()) {
      listOf(SnuggleArtistRef(id = "", name = artist))
    } else {
      emptyList()
    }
}

@Serializable
data class SnugglePlaylistSummary(
  val id: String,
  val title: String,
  val subtitle: String = "",
  val thumbnailUrl: String? = null,
  val isOnline: Boolean = true,
  val tracks: List<SnuggleTrack> = emptyList(),
)

@Serializable
data class SnuggleHomeSection(
  val id: String,
  val eyebrow: String,
  val title: String,
  val tracks: List<SnuggleTrack> = emptyList(),
  val playlists: List<SnugglePlaylistSummary> = emptyList(),
)

@Serializable
data class SnuggleAlbumSummary(
  val id: String,
  val title: String,
  val artist: String = "",
  val year: String? = null,
  val thumbnailUrl: String? = null,
)

@Serializable
data class SnuggleArtistSummary(
  val id: String,
  val name: String,
  val subtitle: String = "",
  val thumbnailUrl: String? = null,
)

@Serializable
data class SnuggleHomeChip(
  val id: String,
  val title: String,
  val params: String? = null,
)

@Serializable
data class SnuggleHomeFeed(
  val regionCode: String = RegionProfile.TAMIL_NADU.regionCode,
  val heroCarousel: List<SnuggleTrack> = emptyList(),
  val chips: List<SnuggleHomeChip> = emptyList(),
  val sections: List<SnuggleHomeSection> = emptyList(),
  val updatedAtMillis: Long = 0L,
)

@Serializable
data class SnuggleSearchResults(
  val query: String = "",
  val tracks: List<SnuggleTrack> = emptyList(),
  val albums: List<SnuggleAlbumSummary> = emptyList(),
  val artists: List<SnuggleArtistSummary> = emptyList(),
  val playlists: List<SnugglePlaylistSummary> = emptyList(),
  val suggestions: List<String> = emptyList(),
)

enum class SnuggleSearchFilter(val label: String) {
  ALL("All"),
  SONGS("Songs"),
  ALBUMS("Albums"),
  ARTISTS("Artists"),
  COMMUNITY_PLAYLISTS("Community playlists"),
  FEATURED_PLAYLISTS("Featured playlists"),
}

enum class SnuggleLibraryFilter(val label: String) {
  LIBRARY("Library"),
  PLAYLISTS("Playlists"),
  SONGS("Songs"),
  ALBUMS("Albums"),
  ARTISTS("Artists"),
  LOCAL("Local"),
}

enum class SnuggleLibrarySourceTab(val label: String) {
  IN_APP("In App Library"),
  SPOTIFY("Spotify"),
}

enum class SnuggleMixSortType(val label: String) {
  CREATE_DATE("Create date"),
  LAST_UPDATED("Last updated"),
  NAME("Name"),
}

@Serializable
data class SnuggleLyricsLine(
  val timeMs: Long,
  val text: String,
)

@Serializable
enum class SnuggleRepeatMode {
  OFF,
  ALL,
  ONE,
}

data class SnugglePlaybackState(
  val currentTrack: SnuggleTrack? = null,
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val volume: Float = 0.85f,
  val shuffleEnabled: Boolean = false,
  val repeatMode: SnuggleRepeatMode = SnuggleRepeatMode.OFF,
  val queue: List<SnuggleTrack> = emptyList(),
  val currentIndex: Int = -1,
  val errorMessage: String? = null,
  val streamSourceLabel: String? = null,
  val streamMimeType: String? = null,
  val streamBitrateKbps: Int? = null,
)

@Serializable
data class SnuggleUserPlaylist(
  val id: String,
  val name: String,
  val tracks: List<SnuggleTrack> = emptyList(),
  val createdAtMillis: Long = 0L,
)

@Serializable
data class SnuggleSettingsState(
  val displayName: String = "Snuggle Listener",
  val regionCode: String = RegionProfile.TAMIL_NADU.regionCode,
  val volume: Float = 0.85f,
  val shuffleEnabled: Boolean = false,
  val repeatMode: SnuggleRepeatMode = SnuggleRepeatMode.OFF,
  val autoplayRelated: Boolean = true,
  val hideExplicit: Boolean = false,
  val hideVideoSongs: Boolean = false,
  val pauseHistory: Boolean = false,
  val audioQuality: String = "MEDIUM",
  // Appearance (SimpMusic cyan-blue default + Album Art recoloring ON + circular Desktop icon)
  val themeStyle: SnuggleThemeStyle = SnuggleThemeStyle.DEFAULT,
  val darkMode: String = "ON", // ON, OFF, AUTO
  val isNothingTheme: Boolean = false,
  val isMonochromeTheme: Boolean = false,
  val selectedThemeColorArgb: Int = 0xFF8ECAE6.toInt(),
  val albumArtThemeRecoloring: Boolean = true,
  val enableHighRefreshRate: Boolean = true,
  val appFont: String = "system",
  val pureBlack: Boolean = false,
  val liquidGlassEnabled: Boolean = true,
  val liquidGlassShrink: Boolean = false,
  val iconVariant: SnuggleIconVariant = SnuggleIconVariant.DEFAULT,
  val showHomeHeroCarousel: Boolean = true,
  val lyricsFontSizeSp: Int = 22,
  val playerStyle: String = "APPLE_INSPIRED",
  // Detailed Android Appearance preferences
  val miniPlayerBgStyle: String = "DEFAULT",
  val playerBgStyle: String = "APPLE_MUSIC",
  val playerButtonsStyle: String = "DEFAULT",
  val sliderStyle: String = "DEFAULT",
  val squigglySlider: Boolean = false,
  val wavyPlayPause: Boolean = false,
  val hideVolumeSlider: Boolean = false,
  val thumbnailCornerRadiusDp: Float = 12f,
  val cropAlbumArt: Boolean = false,
  val hidePlayerThumbnail: Boolean = false,
  val rotatingThumbnail: Boolean = false,
  val showSeekButtons: Boolean = false,
  val lyricsPosition: String = "LEFT",
  val lyricsAnimationStyle: String = "GLOW",
  val lyricsGlowEffect: Boolean = true,
  val appleMusicLyricsBlur: Boolean = true,
  val lyricsClick: Boolean = true,
  val lyricsScroll: Boolean = true,
  val swipeLyrics: Boolean = true,
  val enableLyricsThumbnailPlayPause: Boolean = true,
  val defaultOpenTab: String = "HOME",
  val defaultLibraryChip: String = "LIBRARY",
  val listenTogetherInTopBar: Boolean = true,
  val gridItemSize: String = "BIG",
  val densityScale: Float = 1.0f,
  val showLikedPlaylist: Boolean = true,
  val showDownloadedPlaylist: Boolean = true,
  val showExportedPlaylist: Boolean = false,
  val showTopPlaylist: Boolean = true,
  val showBottomPlaylist: Boolean = false,
  val showCachedPlaylist: Boolean = true,
  val swipeThumbnail: Boolean = true,
  val swipeSensitivity: Float = 0.73f,
  val swipeToSong: Boolean = false,
  val swipeToRemoveSong: Boolean = false,
  // Desktop sidebar & player preferences
  val sidebarSortAlphabetical: Boolean = false,
  val sidebarCollapsed: Boolean = false,
  val shortcutsGuideSeen: Boolean = false,
  val mainLyricsProvider: String = "LrcLib",
  val playbackSpeed: Float = 1.0f,
  val playbackPitch: Float = 1.0f,
  // Audio DSP
  val gaplessPlayback: Boolean = true,
  val audioNormalization: Boolean = false,
  val crossfadeSec: Int = 0,
  val equalizer: SnuggleEqualizerState = SnuggleEqualizerState(),
  val audioDsp: SnuggleAudioDspState = SnuggleAudioDspState(),
  val glass: SnuggleGlassSettings = SnuggleGlassSettings(),
  // Authorized Audio Addon Servers
  val audioExtensions: List<SnuggleAudioExtension> = emptyList(),
)

@Serializable
data class SnugglePersistedPlayback(
  val track: SnuggleTrack,
  val queue: List<SnuggleTrack> = emptyList(),
  val positionMs: Long = 0L,
)

@Serializable
data class SnugglePersistedState(
  val likedSongs: List<SnuggleTrack> = emptyList(),
  val dislikedSongs: List<SnuggleTrack> = emptyList(),
  val downloadedTracks: List<SnuggleTrack> = emptyList(),
  val blockedArtists: List<SnuggleBlockedArtist> = emptyList(),
  val followedArtists: List<SnuggleArtistSummary> = emptyList(),
  val playlists: List<SnuggleUserPlaylist> = emptyList(),
  val history: List<SnuggleTrack> = emptyList(),
  val searchHistory: List<String> = emptyList(),
  val customLyrics: Map<String, String> = emptyMap(),
  val settings: SnuggleSettingsState = SnuggleSettingsState(),
  val cachedHomeFeed: SnuggleHomeFeed? = null,
  val retainedPlayback: SnugglePersistedPlayback? = null,
  val miniPlayerDismissed: Boolean = false,
  val spotifySession: SnuggleSpotifySession? = null,
)

@Serializable
data class SnuggleSpotifySession(
  val clientId: String = "",
  val accessToken: String = "",
  val refreshToken: String = "",
  val expiresAtMs: Long = 0L,
  val displayName: String = "",
  val email: String = "",
  val productType: String = "",
)

data class SnuggleSpotifyDevice(
  val id: String,
  val name: String,
  val type: String,
  val isActive: Boolean = false,
  val volumePercent: Int? = null,
  val isRestricted: Boolean = false,
)

data class SnuggleSpotifyState(
  val clientId: String = "",
  val isLoggedIn: Boolean = false,
  val isLoggingIn: Boolean = false,
  val displayName: String = "",
  val email: String = "",
  val productType: String = "",
  val playlists: List<SnugglePlaylistSummary> = emptyList(),
  val devices: List<SnuggleSpotifyDevice> = emptyList(),
  val activeDeviceId: String? = null,
  val isLoading: Boolean = false,
  val statusMessage: String = "Not signed in to Spotify",
  val errorMessage: String? = null,
)

data class SnuggleListenTogetherServer(
  val name: String,
  val url: String,
  val location: String,
)

data class SnuggleListenTogetherUser(
  val userId: String,
  val username: String,
  val isHost: Boolean = false,
  val isConnected: Boolean = true,
)

data class SnuggleListenTogetherJoinRequest(
  val userId: String,
  val username: String,
)

data class SnuggleListenTogetherState(
  val connectionState: String = "DISCONNECTED",
  val serverUrl: String = "wss://devilmi-vivi-music-listen-together.hf.space",
  val availableServers: List<SnuggleListenTogetherServer> = emptyList(),
  val roomCode: String = "",
  val userId: String = "",
  val hostId: String = "",
  val isHost: Boolean = false,
  val allowParticipantControl: Boolean = false,
  val users: List<SnuggleListenTogetherUser> = emptyList(),
  val pendingJoinRequests: List<SnuggleListenTogetherJoinRequest> = emptyList(),
  val currentTrack: SnuggleTrack? = null,
  val isPlaying: Boolean = false,
  val positionMs: Long = 0L,
  val statusMessage: String = "Disconnected",
  val errorMessage: String? = null,
)

data class SnuggleSongDnaData(
  val trackId: String,
  val trackTitle: String,
  val albumTitle: String? = null,
  val albumThumbnailUrl: String? = null,
  val releaseDate: String? = null,
  val performers: List<String> = emptyList(),
  val songwriters: List<String> = emptyList(),
  val producers: List<String> = emptyList(),
  val recordLabel: String? = null,
  val artistName: String? = null,
  val artistId: String? = null,
  val artistAvatarUrl: String? = null,
  val artistBio: String? = null,
  val artistListenersOrSubs: String? = null,
  val songStory: String? = null,
  val songStoryTitle: String? = null,
)

sealed interface SnuggleDestination {
  data object Home : SnuggleDestination
  data object Search : SnuggleDestination
  data object Library : SnuggleDestination
  data object History : SnuggleDestination
  data object Stats : SnuggleDestination
  data object ListenTogether : SnuggleDestination
  data class PlaylistDetail(val playlist: SnugglePlaylistSummary) : SnuggleDestination
  data class ArtistDetail(val artistId: String, val name: String, val thumbnailUrl: String? = null) : SnuggleDestination
  data class AlbumDetail(val albumId: String, val title: String, val artist: String = "", val thumbnailUrl: String? = null) : SnuggleDestination
  data object Settings : SnuggleDestination
  data class SettingsSubpage(val id: String, val title: String) : SnuggleDestination
  data object About : SnuggleDestination
}

data class ResolvedAudioStream(
  val url: String,
  val headers: Map<String, String> = emptyMap(),
  val sourceLabel: String = "InnerTube",
  val mimeType: String? = null,
  val bitrateKbps: Int? = null,
)

data class SnuggleSharePayload(
  val kind: String,
  val title: String,
  val subtitle: String? = null,
  val url: String? = null,
  val imageUrl: String? = null,
  val fallbackText: String = listOfNotNull(
    title.takeIf { it.isNotBlank() },
    subtitle?.takeIf { it.isNotBlank() },
    url?.takeIf { it.isNotBlank() },
  ).joinToString("\n"),
)

fun formatMillis(ms: Long): String {
  val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
  val min = totalSec / 60
  val sec = totalSec % 60
  return "$min:${sec.toString().padStart(2, '0')}"
}
