package com.snuggle.android.ui.snuggle.compat

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.snuggle.android.LocalMiniPlayerBottomInset
import com.snuggle.android.R
import com.snuggle.android.backup.BackupRestoreManager
import com.snuggle.android.playback.LocalPlayerConnection as AppLocalPlayerConnection
import com.snuggle.android.playback.MusicService
import com.snuggle.android.playback.PlayerConnection
import com.snuggle.android.ui.snuggle.compat.models.SongItem
import com.snuggle.android.update.AppUpdateManager
import com.snuggle.android.utils.AppIcon
import com.snuggle.android.utils.IconUtils as RealIconUtils
import com.snuggle.shared.api.lyrics.AiProviderPresets
import com.snuggle.shared.auth.AuthManager
import com.snuggle.shared.db.MusicDatabase
import com.snuggle.shared.db.entities.ArtistEntity
import com.snuggle.shared.db.entities.Playlist
import com.snuggle.shared.db.entities.PlaylistEntity
import com.snuggle.shared.db.entities.Song
import com.snuggle.shared.db.entities.SongEntity
import com.snuggle.shared.listentogether.ListenTogetherConnectionState
import com.snuggle.shared.listentogether.ListenTogetherJoinRequest
import com.snuggle.shared.listentogether.ListenTogetherLogLevel
import com.snuggle.shared.listentogether.ListenTogetherRoomRole
import com.snuggle.shared.listentogether.network.RoomState
import com.snuggle.shared.listentogether.network.UserInfo
import com.snuggle.shared.model.SearchFilter as SharedSearchFilter
import com.snuggle.shared.scrobble.ScrobbleSessions
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.state.GlobalYouTube
import com.snuggle.shared.state.GlobalYouTubeRepository
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.youtube.playback.PlaybackEventLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.koin.compose.koinInject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// --- ListenTogether Type Aliases ---

typealias ConnectionState = ListenTogetherConnectionState
typealias LogLevel = ListenTogetherLogLevel
typealias RoomRole = ListenTogetherRoomRole

data class LogEntry(
    val timestamp: String,
    val level: LogLevel,
    val message: String,
    val details: String? = null,
)

data class ListenTogetherServer(
    val name: String,
    val url: String,
    val location: String,
    val operator: String,
    val isCustom: Boolean = false,
)

object ListenTogetherServers {
    const val defaultServerUrl: String = "wss://metroserverx.meowery.eu/ws"
    val serversFlow: StateFlow<List<ListenTogetherServer>> =
        MutableStateFlow(
            listOf(
                ListenTogetherServer(
                    name = "MetroServerX",
                    url = defaultServerUrl,
                    location = "Europe",
                    operator = "Meowery",
                ),
            ),
        ).asStateFlow()

    fun findByUrl(url: String): ListenTogetherServer? =
        serversFlow.value.firstOrNull { it.url == url }
}

sealed interface ListenTogetherEvent {
    data class RoomCreated(val roomCode: String) : ListenTogetherEvent
    data class JoinApproved(val roomCode: String) : ListenTogetherEvent
    data class JoinRejected(val reason: String) : ListenTogetherEvent
    data class JoinRequestReceived(val userId: String = "", val username: String) : ListenTogetherEvent
    data class Kicked(val reason: String) : ListenTogetherEvent
    data class ConnectionError(val error: String) : ListenTogetherEvent
    data class ServerError(val message: String) : ListenTogetherEvent
}

// --- Navigation & CompositionLocal Compat ---

class NavDestination(val route: String?)

class NavBackStackEntry(val route: String) {
    val destination: NavDestination get() = NavDestination(route)
}

class NavOptionsBuilder {
    fun popUpTo(route: String, builder: PopUpToBuilder.() -> Unit = {}) {
        PopUpToBuilder().apply(builder)
    }
}

class PopUpToBuilder {
    var inclusive: Boolean = false
}

open class NavController(
    initialRoute: String = "settings",
    private val onExternalRoute: (String) -> Unit = {},
    private val onExitRoot: () -> Unit = {},
) {
    val stack = mutableStateListOf(initialRoute)

    val currentRoute: String
        get() = stack.lastOrNull() ?: "settings"

    val previousBackStackEntry: NavBackStackEntry?
        get() = stack.getOrNull(stack.lastIndex - 1)?.let(::NavBackStackEntry)

    val currentBackStackEntry: NavBackStackEntry?
        get() = stack.lastOrNull()?.let(::NavBackStackEntry)

    open fun navigate(route: String) {
        val cleanBase = route.substringBefore("?")
        when {
            cleanBase in EXTERNAL_ROUTES || cleanBase.startsWith("artist/") -> onExternalRoute(route)
            cleanBase == currentRoute.substringBefore("?") && !route.contains("?") -> Unit
            else -> stack.add(route)
        }
    }

    fun navigate(route: String, builder: NavOptionsBuilder.() -> Unit) {
        NavOptionsBuilder().apply(builder)
        navigate(route)
    }

    open fun navigateUp(): Boolean {
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            return true
        }
        onExitRoot()
        return true
    }

    open fun popBackStack(): Boolean = navigateUp()

    companion object {
        private val EXTERNAL_ROUTES = setOf(
            "wrapped",
            "settings/listening_summary",
            "login",
            "update",
            "recognition",
            "recognition_history",
            "settings/spotify_import",
            "settings/devtools",
            "downloads",
            "listen_together",
        )
    }
}

typealias NavHostController = NavController

sealed class Screens(val route: String) {
    data object Home : Screens("home")
    data object Search : Screens("search")
    data object Library : Screens("library")
    data object ListenTogether : Screens("listen_together")

    companion object {
        val MainScreens = listOf(Home, Search, Library)
    }
}

object Icons {
    object AutoMirrored {
        object Filled {
            val ArrowBack: ImageVector get() = SnuggleIcons.AutoMirrored.Filled.ArrowBack
        }
    }

    object Default {
        val Block: ImageVector get() = SnuggleIcons.Outlined.Block
        val Search: ImageVector get() = SnuggleIcons.Outlined.Search
        val Check: ImageVector get() = SnuggleIcons.Default.Check
    }

    object Filled {
        val Block: ImageVector get() = SnuggleIcons.Outlined.Block
        val Check: ImageVector get() = SnuggleIcons.Default.Check
        val Computer: ImageVector get() = SnuggleIcons.Outlined.Computer
        val PhoneAndroid: ImageVector get() = SnuggleIcons.Outlined.PhoneAndroid
        val Sync: ImageVector get() = SnuggleIcons.Outlined.Sync
    }

    object Rounded {
        val BrightnessAuto: ImageVector get() = SnuggleIcons.Outlined.DarkMode
        val Clear: ImageVector get() = SnuggleIcons.Outlined.Close
        val Contrast: ImageVector get() = SnuggleIcons.Outlined.Palette
        val DarkMode: ImageVector get() = SnuggleIcons.Outlined.DarkMode
        val LightMode: ImageVector get() = SnuggleIcons.Outlined.LightMode
        val Search: ImageVector get() = SnuggleIcons.Outlined.Search
    }
}

object LocalPlayerAwareWindowInsets {
    val current: WindowInsets
        @Composable
        get() = WindowInsets.safeDrawing.add(WindowInsets(top = 64.dp, bottom = LocalMiniPlayerBottomInset.current))
}

class CompatPlayerFacade(private val conn: PlayerConnection) {
    val currentPosition: Long
        get() = conn.currentPosition.value
    val isPlaying: Boolean
        get() = conn.isPlaying.value
}

class CompatCacheFacade(private val dirProvider: () -> File) {
    val cacheSpace: Long
        get() = runCatching {
            dirProvider().walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)

    val keys: Set<String>
        get() = runCatching {
            dirProvider().listFiles()?.map { it.name }?.toSet() ?: emptySet()
        }.getOrDefault(emptySet())

    fun removeResource(key: String) {
        runCatching { File(dirProvider(), key).deleteRecursively() }
    }
}

class CompatServiceFacade(appContext: Context?) {
    val playerCache: CompatCacheFacade = CompatCacheFacade {
        File(appContext?.cacheDir ?: File(System.getProperty("java.io.tmpdir") ?: "/tmp"), "audio_cache")
    }
    val downloadCache: CompatCacheFacade = CompatCacheFacade {
        File(appContext?.filesDir ?: File(System.getProperty("java.io.tmpdir") ?: "/tmp"), "downloads")
    }
}

private val compatConnectionCache = java.util.WeakHashMap<PlayerConnection, CompatServiceFacade>()
private val compatPlayerCache = java.util.WeakHashMap<PlayerConnection, CompatPlayerFacade>()

val PlayerConnection.service: CompatServiceFacade
    get() = compatConnectionCache.getOrPut(this) { CompatServiceFacade(SnuggleCompatAppContext.appContext) }

object SnuggleCompatAppContext {
    @Volatile
    var appContext: Context? = null
}

val PlayerConnection.player: CompatPlayerFacade
    get() = compatPlayerCache.getOrPut(this) { CompatPlayerFacade(this) }

object LocalPlayerConnection {
    val current: PlayerConnection?
        @Composable
        get() = AppLocalPlayerConnection.current
}

object ExoDownloadService : ClassOrMarker()
open class ClassOrMarker

class SnuggleDatabaseCompat(val raw: MusicDatabase) {
    private val dbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun query(block: suspend SnuggleDatabaseCompat.() -> Unit) {
        dbScope.launch {
            runCatching { block() }
        }
    }

    fun transaction(block: SnuggleDatabaseCompat.() -> Unit) {
        dbScope.launch {
            runCatching { block() }
        }
    }

    suspend fun clearListenHistory() {
        raw.dao().clearListenHistory()
    }

    suspend fun clearSearchHistory() {
        raw.dao().clearSearchHistory()
    }

    fun downloadedSongsByNameAsc(): Flow<List<Song>> = raw.dao().downloadedSongsByNameAsc()
    fun playlistsByCreateDateAsc(): Flow<List<Playlist>> = raw.dao().playlistsByCreateDateAsc()
    fun allArtistsByName(): Flow<List<com.snuggle.shared.db.entities.Artist>> = raw.dao().artistsByNameAsc()
    fun dislikedSongs(): Flow<List<Song>> = raw.dao().songsByNameAsc()
    fun song(id: String): Flow<Song?> = raw.dao().song(id)
    fun update(song: SongEntity) {
        dbScope.launch { raw.dao().update(song) }
    }
    suspend fun toggleLike(song: Song) = raw.dao().update(song.song.copy(liked = !song.song.liked))
    fun insert(playlist: PlaylistEntity) {
        dbScope.launch { raw.dao().insert(playlist) }
    }
    fun insert(song: SongEntity) {
        dbScope.launch { raw.dao().insert(song) }
    }
    fun insert(song: MediaMetadata) {
        dbScope.launch { raw.dao().insert(song.toSongEntity()) }
    }
    fun addSongToPlaylist(playlist: Playlist, songIds: List<String>) {
        dbScope.launch { raw.dao().addSongToPlaylist(playlist, songIds) }
    }
}

fun SongEntity.toggleLike(): SongEntity = copy(liked = !liked)

object LocalDatabase {
    val current: SnuggleDatabaseCompat
        @Composable
        get() {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            SnuggleCompatAppContext.appContext = ctx.applicationContext
            return SnuggleDatabaseCompat(koinInject())
        }
}

// --- Theme & Typography Compat ---

val DefaultThemeColor = Color(0xFFED5564)

val GoogleSansFontFamily: FontFamily by lazy {
    runCatching { FontFamily(Font(R.font.google_sans_flex, FontWeight.Normal)) }.getOrDefault(FontFamily.Default)
}
val SansFlexFontFamily: FontFamily by lazy {
    runCatching { FontFamily(Font(R.font.sans_flex, FontWeight.Normal)) }.getOrDefault(FontFamily.Default)
}
val OutfitFontFamily: FontFamily by lazy {
    runCatching { FontFamily(Font(R.font.outfit, FontWeight.Normal)) }.getOrDefault(FontFamily.Default)
}
val PlusJakartaSansFontFamily: FontFamily by lazy {
    runCatching { FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal)) }.getOrDefault(FontFamily.Default)
}

fun Bitmap.extractThemeColor(): Color {
    return runCatching {
        val pixel = getPixel(width / 2, height / 2)
        Color(pixel)
    }.getOrDefault(DefaultThemeColor)
}

object PlayerColorExtractor {
    object Config {
        const val IMAGE_SIZE = 128
    }

    fun extractSeedColor(bitmap: Bitmap): Color = bitmap.extractThemeColor()
}

object PlayerSliderColors {
    @Composable
    fun getSliderColors(
        activeColor: Color,
        playerBackground: PlayerBackgroundStyle,
        useDarkTheme: Boolean,
    ): SliderColors {
        val inactiveTrackColor =
            when (playerBackground) {
                PlayerBackgroundStyle.DEFAULT ->
                    if (useDarkTheme) MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                else -> Color.White.copy(alpha = 0.4f)
            }
        return SliderDefaults.colors(
            activeTrackColor = activeColor,
            activeTickColor = activeColor,
            thumbColor = activeColor,
            inactiveTrackColor = inactiveTrackColor,
            disabledActiveTrackColor = activeColor,
            disabledInactiveTrackColor = inactiveTrackColor,
            disabledThumbColor = activeColor,
        )
    }
}

// --- Core Helpers & Utils ---

inline fun <T> tryOrNull(block: () -> T): T? = try { block() } catch (_: Throwable) { null }

fun listItemShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(24.dp)
    index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(4.dp)
}

data class MediaMetadata(
    val id: String,
    val title: String,
    val artists: List<Artist> = emptyList(),
    val duration: Int = -1,
    val thumbnailUrl: String? = null,
    val explicit: Boolean = false,
) {
    data class Artist(
        val id: String?,
        val name: String,
    )

    fun toSongEntity(): SongEntity = SongEntity(
        id = id,
        title = title,
        duration = duration,
        thumbnailUrl = thumbnailUrl,
        explicit = explicit,
    )
}

fun SongItem.toSongEntity(): SongEntity = SongEntity(
    id = id,
    title = title,
    duration = (duration ?: -1L).toInt(),
    thumbnailUrl = thumbnail,
    explicit = isExplicit,
)

fun SongItem.toMediaMetadata(): MediaMetadata = MediaMetadata(
    id = id,
    title = title,
    artists = artists.map { MediaMetadata.Artist(it.id, it.name) },
    duration = (duration ?: -1L).toInt(),
    thumbnailUrl = thumbnail,
    explicit = isExplicit,
)

data class ItemsPage(
    val items: List<SongItem> = emptyList(),
    val continuation: String? = null,
)

@Serializable
data class AccountData(
    val name: String = "",
    val email: String = "",
    val channelHandle: String = "",
    val cookie: String = "",
    val visitorData: String = "",
    val dataSyncId: String = "",
    val avatarUrl: String = "",
)

object YouTube {
    enum class SearchFilter(val value: String) {
        FILTER_SONG("EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"),
    }

    var cookie: String?
        get() = Settings.shared.innerTubeCookie.ifBlank { null }
        set(value) { Settings.shared.innerTubeCookie = value.orEmpty() }

    var useLoginForBrowse: Boolean
        get() = Settings.shared.useLoginForBrowse
        set(value) { Settings.shared.useLoginForBrowse = value }

    suspend fun search(query: String, filter: SearchFilter = SearchFilter.FILTER_SONG): Result<ItemsPage> = runCatching {
        val result = GlobalYouTubeRepository.instance.searchFiltered(query, SharedSearchFilter.SONG)
        val items = result.items.filterIsInstance<SongItem>()
        ItemsPage(items = items, continuation = result.continuation)
    }

    suspend fun createPlaylist(name: String): String? =
        GlobalYouTubeRepository.instance.createPlaylist(name).getOrNull()
}

object YTPlayerUtils {
    var playbackEngine: PlaybackEngine = PlaybackEngine.AUTO
}

object AudioExportService {
    fun cancelAll(context: Context) = Unit
}

object RingtoneHelper {
    fun isRingtonePermissionGranted(context: Context): Boolean = true
}

// --- Playback Logs ---

enum class PlaybackLogLevel { INFO, WARNING, ERROR, DEBUG, BOT }

data class PlaybackLogEntry(
    val timestamp: String,
    val level: PlaybackLogLevel,
    val message: String,
    val details: String? = null,
)

object PlaybackLogManager {
    private val _logs = MutableStateFlow<List<PlaybackLogEntry>>(emptyList())
    val logs: StateFlow<List<PlaybackLogEntry>> get() = _logs.asStateFlow().also {
        val entries = PlaybackEventLog.events.value
        if (entries.isNotEmpty() && _logs.value.isEmpty()) {
            _logs.value = entries.map { e ->
                PlaybackLogEntry(
                    timestamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(e.timestampMs)),
                    level = when (e.level.name) {
                        "ERROR" -> PlaybackLogLevel.ERROR
                        "WARN" -> PlaybackLogLevel.WARNING
                        else -> PlaybackLogLevel.INFO
                    },
                    message = e.message,
                    details = e.details.entries.takeIf { d -> d.isNotEmpty() }?.joinToString(", ") { kv -> "${kv.key}=${kv.value}" },
                )
            }
        }
    }

    fun clearLogs() {
        PlaybackEventLog.clear()
        _logs.value = emptyList()
    }
}

// --- App Icon Compat ---

enum class AppIconType(val value: Int) {
    DEFAULT(0),
    LEGACY(1),
    STATIC(2),
    CAT(3),
    CRAZY_BLUE(4),
    POOKIE(5),
    SKY(6),
    ECHO_CAT(7),
    BILLIE_EILISH(13),
    SABRINA_CARPENTER(14),
    SABRINA_CARPENTER_2(15),
    CRAFT(16),
    SADIE(17),
    NEON_GLASS(18),
    MILLIE_BOBBY_BROWN(19),
}

object IconUtils {
    fun setIcon(context: Context, iconType: AppIconType) {
        val mapped = when (iconType) {
            AppIconType.STATIC -> AppIcon.STATIC
            else -> AppIcon.ORIGINAL
        }
        RealIconUtils.setIcon(context, mapped)
    }
}

// --- Updater Prefs & Changelog Compat ---

data class ChangelogSection(val title: String, val items: List<String>)

private fun updaterPrefs(context: Context) =
    context.applicationContext.getSharedPreferences("updater_prefs", Context.MODE_PRIVATE)

fun getUpdateAvailableState(context: Context): Boolean =
    Settings.shared.cachedAvailableUpdateJson.isNotBlank() ||
        updaterPrefs(context).getBoolean("update_available", false)

fun saveUpdateAvailableState(context: Context, available: Boolean) {
    updaterPrefs(context).edit { putBoolean("update_available", available) }
}

fun getAutoUpdateCheckSetting(context: Context): Boolean = Settings.shared.updateNotifications
fun saveAutoUpdateCheckSetting(context: Context, enabled: Boolean) {
    Settings.shared.updateNotifications = enabled
    Settings.shared.flush()
}

fun getUpdateNotificationsSetting(context: Context): Boolean = Settings.shared.updateNotifications
fun saveUpdateNotificationsSetting(context: Context, enabled: Boolean) {
    Settings.shared.updateNotifications = enabled
    Settings.shared.flush()
}

fun getBetaUpdatesSetting(context: Context): Boolean = Settings.shared.updateChannel == "beta"
fun saveBetaUpdatesSetting(context: Context, enabled: Boolean) {
    Settings.shared.updateChannel = if (enabled) "beta" else "stable"
    Settings.shared.flush()
}

fun autoClearOldApks(context: Context) {
    runCatching {
        context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)
            ?.listFiles { f -> f.extension.equals("apk", ignoreCase = true) }
            ?.forEach { it.delete() }
    }
}

fun getDownloadedApkCount(context: Context): Int =
    runCatching {
        context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)
            ?.listFiles { f -> f.extension.equals("apk", ignoreCase = true) }
            ?.size ?: 0
    }.getOrDefault(0)

// --- AI & Lyrics Compat ---

object LyricsProviderRegistry {
    fun getDefaultProviderOrder(): List<String> =
        listOf("BetterLyrics", "SimpMusic", "YouLy+", "LrcLib", "KuGou", "Paxsenix", "YouTube")

    fun deserializeProviderOrder(serialized: String): List<String> =
        serialized.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { getDefaultProviderOrder() }

    fun serializeProviderOrder(order: List<String>): String = order.joinToString(",")

    fun getDisplayName(id: String): String = when (id) {
        "BetterLyrics" -> "BetterLyrics"
        "SimpMusic" -> "SimpMusic"
        "YouLy+" -> "YouLy+"
        "LrcLib" -> "LrcLib"
        "KuGou" -> "KuGou"
        "Paxsenix" -> "Paxsenix"
        "YouTube" -> "YouTube Music"
        else -> id
    }
}

object LyricsTranslationHelper {
    fun cancelTranslation() = Unit
    fun resetStatus() = Unit
}

object OpenRouterService {
    fun isUrlSafe(url: String): Boolean =
        url.startsWith("https://", ignoreCase = true) || url.startsWith("http://localhost", ignoreCase = true)

    suspend fun testConnection(
        apiKey: String,
        model: String,
        baseUrl: String = AiProviderPresets.find("OpenRouter")?.endpoint ?: "https://openrouter.ai/api/v1/chat/completions",
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val client = OkHttpClient()
            val payload = """{"model":"$model","messages":[{"role":"user","content":"OK"}],"max_tokens":5}"""
            val req = Request.Builder()
                .url(baseUrl.ifBlank { "https://openrouter.ai/api/v1/chat/completions" })
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) "Connected ($model)" else error("HTTP ${resp.code}")
            }
        }
    }
}

object DeepLService {
    suspend fun testConnection(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val host = if (apiKey.endsWith(":fx")) "api-free.deepl.com" else "api.deepl.com"
            val client = OkHttpClient()
            val req = Request.Builder()
                .url("https://$host/v2/usage")
                .addHeader("Authorization", "DeepL-Auth-Key $apiKey")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) "DeepL connected" else error("HTTP ${resp.code}")
            }
        }
    }
}

object AiRecommendationHelper {
    val isRefreshing = MutableStateFlow(false)
    fun refresh(context: Context, force: Boolean = true) = Unit
    suspend fun generateRecommendations(
        context: Context,
        onLog: suspend (String) -> Unit = {},
    ) {
        onLog("Refreshing recommendations...")
    }
}

class CreateAiPlaylistViewModel : ViewModel() {
    private val generator by lazy {
        val db = runCatching { org.koin.core.context.GlobalContext.get().get<MusicDatabase>() }.getOrNull()
        com.snuggle.shared.ai.SharedAiPlaylistGenerator(db)
    }
    val isGenerating = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    val generationLog = MutableStateFlow<String?>(null)
    val errorLog = MutableStateFlow<String?>(null)

    fun createPlaylist(prompt: String) {
        if (isGenerating.value) return
        viewModelScope.launch {
            isGenerating.value = true
            error.value = null
            errorLog.value = null
            val res = generator.generateFromPrompt(prompt) { log -> generationLog.value = log }
            res.onFailure { err ->
                error.value = err.message ?: "Failed to generate playlist"
                errorLog.value = err.stackTraceToString()
            }
            isGenerating.value = false
        }
    }

    fun generateFromTaste(onCreated: (String) -> Unit) {
        if (isGenerating.value) return
        viewModelScope.launch {
            isGenerating.value = true
            error.value = null
            errorLog.value = null
            val res = generator.generateFromTaste { log -> generationLog.value = log }
            res.onSuccess { id -> onCreated(id) }
            res.onFailure { err ->
                error.value = err.message ?: "Failed to generate from taste"
                errorLog.value = err.stackTraceToString()
            }
            isGenerating.value = false
        }
    }
}

// --- Extensions / Addons Compat ---

@Serializable
data class AddonEndpoint(
    val id: String,
    val name: String,
    val url: String,
    val enabled: Boolean = true,
)

class ExtensionManager(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun getAddons(): List<AddonEndpoint> =
        runCatching { json.decodeFromString<List<AddonEndpoint>>(Settings.shared.extensionAddonsJson) }
            .getOrDefault(emptyList())

    fun addAddon(addon: AddonEndpoint) {
        val next = getAddons() + addon
        Settings.shared.extensionAddonsJson = json.encodeToString(next)
        Settings.shared.flush()
    }

    fun toggleAddon(id: String, enabled: Boolean) {
        val next = getAddons().map { if (it.id == id) it.copy(enabled = enabled) else it }
        Settings.shared.extensionAddonsJson = json.encodeToString(next)
        Settings.shared.flush()
    }

    fun removeAddon(id: String) {
        val next = getAddons().filterNot { it.id == id }
        Settings.shared.extensionAddonsJson = json.encodeToString(next)
        Settings.shared.flush()
    }
}

// --- Scrobbling Compat ---

object LastFM {
    const val DEFAULT_SCROBBLE_DELAY_PERCENT = 0.5f
    const val DEFAULT_SCROBBLE_MIN_SONG_DURATION = 30
    const val DEFAULT_SCROBBLE_DELAY_SECONDS = 180

    var sessionKey: String?
        get() = Settings.shared.lastFmSession.ifBlank { null }
        set(value) {
            Settings.shared.lastFmSession = value.orEmpty()
            Settings.shared.flush()
        }

    data class Session(val key: String = "", val name: String = "")
    data class AuthResponse(val session: Session = Session())

    class LastFmException(override val message: String, val code: Int = 0) : Exception(message)

    suspend fun getMobileSession(username: String, password: String): Result<AuthResponse> =
        runCatching {
            ScrobbleSessions.connectLastFm(username, password)
            AuthResponse(Session(key = Settings.shared.lastFmSession, name = username))
        }.recoverCatching { throw LastFmException(it.message ?: "Last.fm authentication failed") }
}

object ListenBrainzManager {
    fun testToken(token: String) {
        Settings.shared.listenBrainzToken = token
        Settings.shared.listenBrainzEnabled = token.isNotBlank()
        Settings.shared.flush()
    }
}

// --- Discord Compat ---

data class DiscordAuthSession(
    val authUrl: String = "https://discord.com/oauth2/authorize",
    val state: String = "",
)

data class DiscordAccountInfo(
    val id: String = "",
    val username: String = "",
    val globalName: String? = null,
    val displayName: String? = null,
    val avatarUrl: String? = null,
)

object DiscordOAuthRepository {
    fun createAuthorizationSession(): DiscordAuthSession = DiscordAuthSession()
    suspend fun fetchAccount(token: String): DiscordAccountInfo? =
        if (token.isBlank()) null
        else DiscordAccountInfo(
            username = Settings.shared.discordUsername.ifBlank { "Discord User" },
            displayName = Settings.shared.discordName.ifBlank { null },
        )
    suspend fun getValidAccessToken(context: Context): String? = Settings.shared.discordAccessToken.ifBlank { null }
    suspend fun clearSession(context: Context) {
        Settings.shared.discordAccessToken = ""
        Settings.shared.discordUsername = ""
        Settings.shared.discordName = ""
        Settings.shared.flush()
    }
}

object DiscordImageResolver {
    suspend fun resolveImagesForSong(context: Context, song: Song): Pair<String?, String?> =
        song.song.thumbnailUrl to null
}

class DiscordRPC(private val context: Context, private val token: String) {
    fun stopActivity() = Unit
    fun closeRPC() = Unit

    fun updateSong(
        song: Song,
        currentPlaybackTimeMillis: Long = 0L,
        isPaused: Boolean = false,
        nameSource: Any? = null,
        detailsSource: Any? = null,
        stateSource: Any? = null,
        activityType: Any? = null,
        largeImageType: Any? = null,
        largeImageCustomUrl: String = "",
        smallImageType: Any? = null,
        smallImageCustomUrl: String = "",
        button1Label: String = "",
        button1Enabled: Boolean = false,
        button1UrlSource: Any? = null,
        button1CustomUrl: String = "",
        button2Label: String = "",
        button2Enabled: Boolean = false,
        button2UrlSource: Any? = null,
        button2CustomUrl: String = "",
        statusDisplayType: Any? = null,
        detailsFormat: String = "",
        stateFormat: String = "",
        largeImageTextFormat: String = "",
        smallImageTextFormat: String = "",
    ): Result<Unit> = Result.success(Unit)
}

// --- Cloud Repos Compat ---

data class NavidromePlaylist(
    val id: String = "",
    val name: String = "",
    val songCount: Int = 0,
    val coverArt: String? = null,
)
data class JellyfinPlaylist(
    val id: String = "",
    val name: String = "",
    val itemCount: Int = 0,
    val songCount: Int = 0,
    val hasCover: Boolean = false,
)

class NavidromeRepository(val context: Context) {
    private val shared by lazy {
        val db = runCatching { org.koin.core.context.GlobalContext.get().get<MusicDatabase>() }.getOrNull()
        com.snuggle.shared.cloud.SharedNavidromeRepository(db)
    }
    val isLoggedInFlow: StateFlow<Boolean> get() = shared.isLoggedInFlow
    val serverUrlFlow: StateFlow<String?> get() = shared.serverUrlFlow
    val usernameFlow: StateFlow<String?> get() = shared.usernameFlow

    fun isLoggedIn(): Boolean = shared.isLoggedInFlow.value
    suspend fun login(url: String, username: String, password: String): Result<Unit> = shared.login(url, username, password)
    suspend fun getPlaylists(): Result<List<NavidromePlaylist>> = shared.getPlaylists().map { list ->
        list.map { NavidromePlaylist(id = it.id, name = it.name, songCount = it.songCount, coverArt = it.coverArt) }
    }
    suspend fun ping(): Result<String> = shared.ping()
    suspend fun syncPlaylistsAndSongs(): Result<Int> = shared.syncPlaylistsAndSongs()
    suspend fun syncToLocalLibrary(playlistId: String): Result<Int> = shared.syncToLocalLibrary(playlistId)
    fun getCoverArtUrl(coverArt: String): String = shared.getCoverArtUrl(coverArt)
    fun logout() = shared.logout()
}

class JellyfinRepository(val context: Context) {
    private val shared by lazy {
        val db = runCatching { org.koin.core.context.GlobalContext.get().get<MusicDatabase>() }.getOrNull()
        com.snuggle.shared.cloud.SharedJellyfinRepository(db)
    }
    val isLoggedInFlow: StateFlow<Boolean> get() = shared.isLoggedInFlow
    val serverUrlFlow: StateFlow<String?> get() = shared.serverUrlFlow
    val usernameFlow: StateFlow<String?> get() = shared.usernameFlow

    fun isLoggedIn(): Boolean = shared.isLoggedInFlow.value
    suspend fun login(url: String, username: String, password: String): Result<Unit> = shared.login(url, username, password)
    suspend fun getPlaylists(): Result<List<JellyfinPlaylist>> = shared.getPlaylists().map { list ->
        list.map { JellyfinPlaylist(id = it.id, name = it.name, songCount = it.songCount, hasCover = it.hasCover) }
    }
    suspend fun ping(): Result<String> = shared.ping()
    suspend fun syncPlaylistsAndSongs(): Result<Int> = shared.syncPlaylistsAndSongs()
    suspend fun syncToLocalLibrary(playlistId: String): Result<Int> = shared.syncToLocalLibrary(playlistId)
    fun getItemImageUrl(itemId: String): String = shared.getItemImageUrl(itemId)
    fun logout() = shared.logout()
}

// --- ListenTogether Compat ---

class ListenTogetherViewModel(
    private val manager: com.snuggle.shared.listentogether.ListenTogetherManager?,
) : ViewModel() {
    val connectionState: StateFlow<ConnectionState> =
        manager?.connectionState ?: MutableStateFlow(ListenTogetherConnectionState.DISCONNECTED).asStateFlow()
    val roomState: StateFlow<RoomState?> =
        manager?.roomState ?: MutableStateFlow<RoomState?>(null).asStateFlow()
    val role: StateFlow<RoomRole> =
        manager?.role ?: MutableStateFlow(ListenTogetherRoomRole.NONE).asStateFlow()
    val pendingJoinRequests: StateFlow<List<UserInfo>> =
        manager?.pendingJoinRequests
            ?.map { list -> list.map { UserInfo(userId = it.userId, username = it.username, isHost = false, isConnected = true) } }
            ?.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
            ?: MutableStateFlow<List<UserInfo>>(emptyList()).asStateFlow()
    val bufferingUsers: StateFlow<List<String>> =
        MutableStateFlow<List<String>>(emptyList()).asStateFlow()
    val logs: StateFlow<List<LogEntry>> =
        manager?.logs
            ?.map { list -> list.map { LogEntry(timestamp = it.timestamp, level = it.level, message = it.message) } }
            ?.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
            ?: MutableStateFlow<List<LogEntry>>(emptyList()).asStateFlow()
    val blockedUsernames: StateFlow<Set<String>> =
        manager?.blockedUsernames ?: MutableStateFlow<Set<String>>(emptySet()).asStateFlow()
    private val _events = MutableSharedFlow<ListenTogetherEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<ListenTogetherEvent> = _events.asSharedFlow()

    init {
        if (manager != null) {
            viewModelScope.launch {
                manager.events.collect { event ->
                    when (event) {
                        is com.snuggle.shared.listentogether.ListenTogetherEvent.Failure -> {
                            _events.tryEmit(ListenTogetherEvent.ServerError(event.reason ?: event.key.name))
                        }
                        is com.snuggle.shared.listentogether.ListenTogetherEvent.Notice -> {
                            val code = manager.roomState.value?.roomCode
                            if (code != null && event.key.name.contains("CREATED", ignoreCase = true)) {
                                _events.tryEmit(ListenTogetherEvent.RoomCreated(code))
                            }
                        }
                        is com.snuggle.shared.listentogether.ListenTogetherEvent.SuggestionAutoApproved -> Unit
                        else -> Unit
                    }
                }
            }
        }
    }

    fun connect() { manager?.connect() }
    fun disconnect() { manager?.leaveRoom() }
    fun createRoom(username: String) { manager?.createRoom(username) }
    fun joinRoom(roomCode: String, username: String) { manager?.joinRoom(roomCode, username) }
    fun leaveRoom() { manager?.leaveRoom() }
    fun approveJoin(userId: String) { manager?.approveJoin(userId) }
    fun rejectJoin(userId: String, reason: String? = null) { manager?.rejectJoin(userId, reason) }
    fun kickUser(userId: String, reason: String? = null) { manager?.kickUser(userId, reason) }
    fun blockUser(username: String) { manager?.blockUser(username) }
    fun unblockUser(username: String) { manager?.unblockUser(username) }
    fun clearLogs() { manager?.clearLogs() }
    fun exportLogs(): String = logs.value.joinToString("\n") { "${it.timestamp} [${it.level.name}] ${it.message}" }
}

// --- LanSyncManager backed by shared DeviceConnectManager ---

data class LanPeer(val id: String, val name: String, val platform: String, val host: String, val port: Int)

class LanSyncManager private constructor(private val appContext: Context) {
    data class PairingSession(val peer: LanPeer, val code: String, val expiresAtMs: Long, val secondsLeft: Int)
    data class SyncDetails(
        val lastSyncAtMs: Long = 0L,
        val accountStatus: String = "Not synced yet",
        val localPlaylistsStatus: String = "Not synced yet",
        val spotifyPlaylistsStatus: String = "Not synced yet",
        val episodesStatus: String = "Not synced yet",
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val manager get() = com.snuggle.android.deviceconnect.AndroidDeviceConnect.manager

    init {
        scope.launch {
            runCatching { manager.restoreIfEnabled(appContext) }
        }
    }

    val peers: StateFlow<List<LanPeer>> =
        manager.state.map { st ->
            st.peers.map { p ->
                LanPeer(
                    id = p.id,
                    name = p.name,
                    platform = if (p.deviceType.name.contains("ANDROID", ignoreCase = true)) "android" else "desktop",
                    host = p.host,
                    port = p.port,
                )
            }
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val pairedPeerId: StateFlow<String?> =
        manager.state.map { st -> st.pairedDevices.firstOrNull()?.deviceId }
            .stateIn(scope, SharingStarted.Eagerly, null)

    val pairedPeerName: StateFlow<String?> =
        manager.state.map { st -> st.pairedDevices.firstOrNull()?.deviceName }
            .stateIn(scope, SharingStarted.Eagerly, null)

    val activeRemotePeer: StateFlow<LanPeer?> =
        manager.state.map { st ->
            val connected = st.peers.firstOrNull {
                it.state == com.snuggle.shared.deviceconnect.DeviceConnectManager.PeerState.CONNECTED
            }
            connected?.let {
                LanPeer(
                    id = it.id,
                    name = it.name,
                    platform = if (it.deviceType.name.contains("ANDROID", ignoreCase = true)) "android" else "desktop",
                    host = it.host,
                    port = it.port,
                )
            }
        }.stateIn(scope, SharingStarted.Eagerly, null)

    val pairingSession: StateFlow<PairingSession?> =
        manager.state.map { st ->
            val req = st.pairingRequests.firstOrNull() ?: return@map null
            val peer = st.peers.firstOrNull { it.id == req.deviceId }?.let {
                LanPeer(it.id, it.name, if (it.deviceType.name.contains("ANDROID", ignoreCase = true)) "android" else "desktop", it.host, it.port)
            } ?: LanPeer(req.deviceId, req.deviceName, "desktop", "", 0)
            val secs = ((req.expiresAtEpochMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
            PairingSession(peer = peer, code = req.sas, expiresAtMs = req.expiresAtEpochMs, secondsLeft = secs)
        }.stateIn(scope, SharingStarted.Eagerly, null)

    val syncBusy: StateFlow<Boolean> =
        manager.state.map { st ->
            st.peers.any {
                it.state == com.snuggle.shared.deviceconnect.DeviceConnectManager.PeerState.CONNECTING ||
                    it.state == com.snuggle.shared.deviceconnect.DeviceConnectManager.PeerState.HANDSHAKING
            }
        }.stateIn(scope, SharingStarted.Eagerly, false)

    val syncDetails: StateFlow<SyncDetails> =
        manager.state.map { st ->
            val connectedCount = st.peers.count {
                it.state == com.snuggle.shared.deviceconnect.DeviceConnectManager.PeerState.CONNECTED
            }
            SyncDetails(
                lastSyncAtMs = if (connectedCount > 0) System.currentTimeMillis() else 0L,
                accountStatus = if (Settings.shared.innerTubeCookie.isNotBlank()) "Signed in" else "Not signed in",
                localPlaylistsStatus = if (connectedCount > 0) "Ready ($connectedCount connected)" else "Waiting for peer",
                spotifyPlaylistsStatus = if (Settings.shared.spotifySession.isNotBlank()) "Connected" else "Not connected",
                episodesStatus = if (connectedCount > 0) "Ready" else "Waiting for peer",
            )
        }.stateIn(scope, SharingStarted.Eagerly, SyncDetails())

    val syncLogs: StateFlow<List<String>> =
        manager.state.map { st -> st.log.map { "${it.timestamp} [${it.level.name}] ${it.message}" } }
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val statusMessage: StateFlow<String?> =
        manager.state.map { st ->
            when {
                !st.enabled -> "Snuggle Connect disabled"
                st.serverFailed -> "LAN server failed"
                st.discoveryFailed -> "Wi-Fi discovery unavailable"
                st.peers.any { it.state == com.snuggle.shared.deviceconnect.DeviceConnectManager.PeerState.CONNECTED } -> "Connected on Wi-Fi"
                st.peers.isNotEmpty() -> "${st.peers.size} device(s) on Wi-Fi"
                else -> "Scanning Wi-Fi..."
            }
        }.stateIn(scope, SharingStarted.Eagerly, "Ready on Wi-Fi")

    fun startPairing(peer: LanPeer?) {
        val target = peer ?: return
        scope.launch {
            if (!manager.state.value.enabled) {
                manager.enable(appContext)
            }
            manager.pair(target.id)
        }
    }

    fun cancelPairing() {
        val req = manager.state.value.pairingRequests.firstOrNull() ?: return
        manager.rejectPairing(req.requestId)
    }

    fun handoffToPeer(peer: LanPeer?) {
        val target = peer ?: return
        scope.launch { manager.pair(target.id) }
    }

    fun disconnectRemotePeer() {
        scope.launch {
            manager.disable()
            manager.enable(appContext)
        }
    }

    fun continueFromPeer(peer: LanPeer?) {
        val target = peer ?: return
        scope.launch { manager.pair(target.id) }
    }

    fun forceSyncNow(peer: LanPeer?) {
        scope.launch {
            if (!manager.state.value.enabled) {
                manager.enable(appContext)
            }
            manager.rescan()
            peer?.let { manager.pair(it.id) }
        }
    }

    fun unpair(peer: LanPeer?) {
        val id = peer?.id ?: pairedPeerId.value ?: return
        scope.launch { manager.forget(id) }
    }

    companion object {
        @Volatile
        private var inst: LanSyncManager? = null
        fun getInstance(context: Context): LanSyncManager =
            inst ?: synchronized(this) {
                inst ?: LanSyncManager(context.applicationContext).also { inst = it }
            }
    }
}

// --- ViewModel Compats ---

class HomeViewModel : ViewModel() {
    private val _accountName = MutableStateFlow(Settings.shared.accountName)
    val accountName: StateFlow<String> = _accountName.asStateFlow()
    private val _accountImageUrl = MutableStateFlow(Settings.shared.accountThumbnail.ifBlank { null })
    val accountImageUrl: StateFlow<String?> = _accountImageUrl.asStateFlow()

    fun refresh() {
        _accountName.value = Settings.shared.accountName
        _accountImageUrl.value = Settings.shared.accountThumbnail.ifBlank { null }
    }
}

class AccountSettingsViewModel : ViewModel() {
    fun logoutKeepData(context: Context, onCookieChange: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            org.koin.core.context.GlobalContext.get().get<AuthManager>().clearAllCredentials()
            withContext(Dispatchers.Main) { onCookieChange("") }
        }
    }

    fun logoutAndClearSyncedContent(context: Context, onCookieChange: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            org.koin.core.context.GlobalContext.get().get<AuthManager>().clearAllCredentials()
            withContext(Dispatchers.Main) { onCookieChange("") }
        }
    }

    fun saveTokenAndRestart(
        context: Context,
        cookie: String,
        visitorData: String,
        dataSyncId: String,
        accountName: String,
        accountEmail: String,
        accountChannelHandle: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            Settings.shared.innerTubeCookie = cookie
            Settings.shared.visitorData = visitorData
            Settings.shared.dataSyncId = dataSyncId
            Settings.shared.accountName = accountName
            Settings.shared.accountEmail = accountEmail
            Settings.shared.accountChannelHandle = accountChannelHandle
            Settings.shared.flush()
            withContext(Dispatchers.Main) {
                val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                if (intent != null) context.startActivity(intent)
            }
        }
    }
}

data class CsvImportState(
    val previewRows: List<List<String>> = emptyList(),
    val artistColumnIndex: Int = 0,
    val titleColumnIndex: Int = 1,
    val urlColumnIndex: Int = -1,
    val hasHeader: Boolean = true,
)

data class ConvertedSongLog(val title: String, val artists: String)

class BackupRestoreViewModel(
    private val backupManager: BackupRestoreManager,
) : ViewModel() {
    suspend fun backup(context: Context, uri: Uri) {
        val result = backupManager.backup(uri)
        withContext(Dispatchers.Main) {
            val msg = if (result.isSuccess) R.string.backup_create_success else R.string.backup_create_failed
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun restore(context: Context, uri: Uri) {
        val result = backupManager.restore(uri)
        withContext(Dispatchers.Main) {
            if (result.isSuccess) {
                Toast.makeText(context, "Restore completed", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, R.string.restore_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    suspend fun loadM3UOnline(context: Context, uri: Uri): ArrayList<Song> = withContext(Dispatchers.IO) {
        val songs = ArrayList<Song>()
        runCatching {
            context.applicationContext.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader().useLines { linesSeq ->
                    val lines = linesSeq.iterator()
                    if (lines.hasNext() && lines.next().startsWith("#EXTM3U")) {
                        while (lines.hasNext()) {
                            val rawLine = lines.next()
                            if (rawLine.startsWith("#EXTINF:")) {
                                val meta = rawLine.substringAfter("#EXTINF:").substringAfter(',')
                                val artists = meta.substringBefore(" - ").split(';')
                                    .map { it.trim() }.filter { it.isNotEmpty() }
                                val title = meta.substringAfter(" - ", meta).trim()
                                if (title.isNotEmpty()) {
                                    songs.add(
                                        Song(
                                            song = SongEntity(id = "", title = title),
                                            artists = artists.map { ArtistEntity(id = "", name = it) },
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        withContext(Dispatchers.Main) {
            if (songs.isEmpty()) {
                Toast.makeText(
                    context,
                    "No songs found. Invalid file, or perhaps no song matches were found.",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
        songs
    }

    suspend fun previewCsvFile(context: Context, uri: Uri): CsvImportState = withContext(Dispatchers.IO) {
        var csvState = CsvImportState()
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader().useLines { linesSeq ->
                    val rowsRaw = linesSeq.take(6).toList()
                    val previewRows = rowsRaw.map { parseCsvLine(it) }
                    val hasHeader = rowsRaw.isNotEmpty() && rowsRaw[0].contains(",")
                    csvState = CsvImportState(previewRows = previewRows, hasHeader = hasHeader)
                }
            }
        }
        csvState
    }

    suspend fun importPlaylistFromCsv(
        context: Context,
        uri: Uri,
        mappingState: CsvImportState = CsvImportState(),
        onProgress: (Int) -> Unit = {},
        onLogUpdate: (List<ConvertedSongLog>) -> Unit = {},
    ): List<Song> = withContext(Dispatchers.IO) {
        val songs = ArrayList<Song>()
        val recentLogs = mutableListOf<ConvertedSongLog>()
        runCatching {
            val totalLines = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader().useLines { it.count() }
            } ?: 0
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val startIndex = if (mappingState.hasHeader) 1 else 0
                val linesToProcess = (totalLines - startIndex).coerceAtLeast(1)
                stream.bufferedReader().useLines { linesSeq ->
                    linesSeq.drop(startIndex).forEachIndexed { index, line ->
                        val parts = parseCsvLine(line)
                        if (mappingState.artistColumnIndex in parts.indices && mappingState.titleColumnIndex in parts.indices) {
                            val title = parts[mappingState.titleColumnIndex].trim()
                            val artistStr = parts[mappingState.artistColumnIndex].trim()
                            if (title.isNotEmpty() && artistStr.isNotEmpty()) {
                                val artists = artistStr.split(";", ",")
                                    .map { it.trim() }.filter { it.isNotEmpty() }
                                    .map { ArtistEntity(id = "", name = it) }
                                songs.add(Song(song = SongEntity(id = "", title = title), artists = artists))
                                recentLogs.add(0, ConvertedSongLog(title = title, artists = artists.joinToString(", ") { it.name }))
                                if (recentLogs.size > 3) recentLogs.removeAt(recentLogs.lastIndex)
                            }
                        }
                        if (index % 50 == 0 || index == linesToProcess - 1) {
                            val progress = (((index + 1) * 100) / linesToProcess).coerceIn(0, 99)
                            val snapshot = recentLogs.toList()
                            withContext(Dispatchers.Main) {
                                onLogUpdate(snapshot)
                                onProgress(progress)
                            }
                        }
                    }
                }
            }
        }
        withContext(Dispatchers.Main) {
            if (songs.isEmpty()) {
                Toast.makeText(
                    context,
                    "No songs found. Invalid file, or perhaps no song matches were found.",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
        songs
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (char in line) {
            when {
                char == '"' -> inQuotes = !inQuotes
                char == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.setLength(0)
                }
                else -> current.append(char)
            }
        }
        result.add(current.toString())
        return result.map { it.trim().trim('"') }
    }
}

class PlaylistsViewModel : ViewModel() {
    private val database: MusicDatabase? = runCatching {
        org.koin.core.context.GlobalContext.get().get<MusicDatabase>()
    }.getOrNull()

    val allPlaylists: StateFlow<List<Playlist>> =
        database?.dao()?.playlistsByNameAsc()
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
            ?: MutableStateFlow<List<Playlist>>(emptyList()).asStateFlow()
}

@Composable
inline fun <reified T : ViewModel> hiltViewModel(): T {
    val context = androidx.compose.ui.platform.LocalContext.current
    val backupManager: BackupRestoreManager? =
        if (T::class == BackupRestoreViewModel::class) koinInject() else null
    val listenTogetherManager = com.snuggle.android.LocalListenTogetherManager.current
    return remember(T::class.java.name) {
        @Suppress("UNCHECKED_CAST")
        when (T::class) {
            HomeViewModel::class -> HomeViewModel() as T
            AccountSettingsViewModel::class -> AccountSettingsViewModel() as T
            BackupRestoreViewModel::class -> BackupRestoreViewModel(requireNotNull(backupManager)) as T
            ListenTogetherViewModel::class -> ListenTogetherViewModel(listenTogetherManager) as T
            PlaylistsViewModel::class -> PlaylistsViewModel() as T
            CreateAiPlaylistViewModel::class -> CreateAiPlaylistViewModel() as T
            com.snuggle.android.ui.snuggle.settings.ExtensionSettingsViewModel::class ->
                com.snuggle.android.ui.snuggle.settings.ExtensionSettingsViewModel(ExtensionManager(context.applicationContext)) as T
            else -> error("Unsupported ViewModel type: ${T::class.java.name}")
        }
    }
}

// --- Minimal Playlist UI Compats for BackupAndRestore ---

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    initialTextFieldValue: String? = null,
    allowSyncing: Boolean = true,
) {
    var text by remember(initialTextFieldValue) { mutableStateOf(initialTextFieldValue.orEmpty()) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Create playlist", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        enabled = text.isNotBlank(),
                        onClick = {
                            val trimmed = text.trim()
                            if (trimmed.isNotEmpty()) {
                                CoroutineScope(Dispatchers.IO).launch {
                                    runCatching {
                                        org.koin.core.context.GlobalContext.get().get<MusicDatabase>()
                                            .dao().insert(PlaylistEntity(name = trimmed))
                                    }
                                }
                            }
                            onDismiss()
                        },
                    ) { Text("Create") }
                }
            }
        }
    }
}

@Composable
fun <T> SortHeader(
    sortType: T,
    sortDescending: Boolean,
    onSortTypeChange: (T) -> Unit = {},
    onSortDescendingChange: (Boolean) -> Unit = {},
    sortTypeText: @Composable (T) -> Int = { R.string.sort_by_name },
) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Sort", style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun PlaylistListItem(
    playlist: Playlist,
    trailingContent: @Composable () -> Unit = {},
    shape: Shape = RoundedCornerShape(16.dp),
    modifier: Modifier = Modifier,
) {
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(playlist.playlist.name, style = MaterialTheme.typography.titleMedium)
                Text("${playlist.songCount} songs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            trailingContent()
        }
    }
}

@Composable
fun ListItem(
    title: String,
    subtitle: String? = null,
    shape: Shape = RoundedCornerShape(16.dp),
    thumbnailContent: @Composable () -> Unit = {},
    trailingContent: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            thumbnailContent()
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            trailingContent()
        }
    }
}
