package com.snuggle.shared.cloud

import com.snuggle.shared.db.MusicDatabase
import com.snuggle.shared.db.entities.ArtistEntity
import com.snuggle.shared.db.entities.PlaylistEntity
import com.snuggle.shared.db.entities.PlaylistSongMap
import com.snuggle.shared.db.entities.SongArtistMap
import com.snuggle.shared.db.entities.SongEntity
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.utils.md5Hex
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private class SubsonicApiException(val code: Int, message: String) : Exception(message)

private val cloudJson = Json { ignoreUnknownKeys = true }

class NavidromeApiClient(
    private val httpClient: HttpClient = HttpClient(),
) {
    companion object {
        private const val API_VERSION = "1.16.1"
        private const val CLIENT_ID = "SnuggleMusix"
    }

    suspend fun ping(credentials: NavidromeCredentials): Result<NavidromeCredentials> =
        withContext(Dispatchers.IO) {
            val (res, methodUsed) = executeWithFallback(credentials, "ping")
            res.map { credentials.copy(authMethod = methodUsed) }
        }

    suspend fun getPlaylists(credentials: NavidromeCredentials): Result<List<NavidromePlaylist>> =
        withContext(Dispatchers.IO) {
            val (res, _) = executeWithFallback(credentials, "getPlaylists")
            res.map { json ->
                val playlists = json["subsonic-response"]?.jsonObject
                    ?.get("playlists")?.jsonObject
                    ?.get("playlist")?.jsonArray
                    ?: JsonArray(emptyList())
                playlists.mapNotNull { elem ->
                    val obj = elem.jsonObject
                    val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    NavidromePlaylist(
                        id = id,
                        name = obj["name"]?.jsonPrimitive?.contentOrNull ?: "Unknown Playlist",
                        songCount = obj["songCount"]?.jsonPrimitive?.intOrNull ?: 0,
                        duration = obj["duration"]?.jsonPrimitive?.longOrNull ?: 0L,
                        coverArt = obj["coverArt"]?.jsonPrimitive?.contentOrNull,
                    )
                }
            }
        }

    suspend fun getPlaylistSongs(
        credentials: NavidromeCredentials,
        playlistId: String,
    ): Result<List<NavidromeSong>> =
        withContext(Dispatchers.IO) {
            val (res, _) = executeWithFallback(credentials, "getPlaylist", mapOf("id" to playlistId))
            res.map { json ->
                val entries = json["subsonic-response"]?.jsonObject
                    ?.get("playlist")?.jsonObject
                    ?.get("entry")?.jsonArray
                parseSongs(entries)
            }
        }

    fun getStreamUrl(credentials: NavidromeCredentials, songId: String): String {
        val salt = randomSalt()
        val auth = authParams(credentials.password, credentials.authMethod, salt)
            .entries.joinToString("&") { "${it.key}=${it.value.encodeURLParameter()}" }
        return "${credentials.serverUrl.trim().trimEnd('/')}/rest/stream.view" +
            "?id=${songId.encodeURLParameter()}&u=${credentials.username.encodeURLParameter()}" +
            "&v=$API_VERSION&c=$CLIENT_ID&$auth"
    }

    fun getCoverArtUrl(credentials: NavidromeCredentials, coverArtId: String): String {
        val salt = randomSalt()
        val auth = authParams(credentials.password, credentials.authMethod, salt)
            .entries.joinToString("&") { "${it.key}=${it.value.encodeURLParameter()}" }
        return "${credentials.serverUrl.trim().trimEnd('/')}/rest/getCoverArt.view" +
            "?id=${coverArtId.encodeURLParameter()}&u=${credentials.username.encodeURLParameter()}" +
            "&v=$API_VERSION&c=$CLIENT_ID&size=500&$auth"
    }

    private fun parseSongs(entries: JsonArray?): List<NavidromeSong> {
        if (entries == null) return emptyList()
        return entries.mapNotNull { elem ->
            val obj = elem.jsonObject
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            NavidromeSong(
                id = id,
                title = obj["title"]?.jsonPrimitive?.contentOrNull ?: "Unknown Track",
                artist = obj["artist"]?.jsonPrimitive?.contentOrNull ?: "Unknown Artist",
                album = obj["album"]?.jsonPrimitive?.contentOrNull ?: "",
                duration = obj["duration"]?.jsonPrimitive?.longOrNull ?: 0L,
                bitRate = obj["bitRate"]?.jsonPrimitive?.intOrNull,
                mimeType = obj["contentType"]?.jsonPrimitive?.contentOrNull,
                suffix = obj["suffix"]?.jsonPrimitive?.contentOrNull,
                coverArt = obj["coverArt"]?.jsonPrimitive?.contentOrNull,
                year = obj["year"]?.jsonPrimitive?.intOrNull,
                track = obj["track"]?.jsonPrimitive?.intOrNull,
            )
        }
    }

    private suspend fun executeWithFallback(
        credentials: NavidromeCredentials,
        endpoint: String,
        extraParams: Map<String, String> = emptyMap(),
    ): Pair<Result<JsonObject>, NavidromeAuthMethod> {
        var method = credentials.authMethod
        val first = request(credentials, endpoint, method, extraParams)
        if (first.isSuccess) return first to method
        val err = first.exceptionOrNull()
        if (method == NavidromeAuthMethod.TOKEN && err is SubsonicApiException && err.code == 41) {
            method = NavidromeAuthMethod.PASSWORD
            return request(credentials, endpoint, method, extraParams) to method
        }
        return first to method
    }

    private suspend fun request(
        credentials: NavidromeCredentials,
        endpoint: String,
        method: NavidromeAuthMethod,
        extraParams: Map<String, String>,
    ): Result<JsonObject> = runCatching {
        val salt = randomSalt()
        val auth = authParams(credentials.password, method, salt)
        val url = "${credentials.serverUrl.trim().trimEnd('/')}/rest/$endpoint.view"
        val response = httpClient.get(url) {
            parameter("u", credentials.username)
            parameter("v", API_VERSION)
            parameter("c", CLIENT_ID)
            parameter("f", "json")
            auth.forEach { (k, v) -> parameter(k, v) }
            extraParams.forEach { (k, v) -> parameter(k, v) }
        }
        if (!response.status.isSuccess()) {
            error("HTTP ${response.status.value}: ${response.status.description}")
        }
        val json = cloudJson.parseToJsonElement(response.bodyAsText()).jsonObject
        val sub = json["subsonic-response"]?.jsonObject
        val status = sub?.get("status")?.jsonPrimitive?.contentOrNull
        if (status == "ok") {
            json
        } else {
            val errObj = sub?.get("error")?.jsonObject
            val code = errObj?.get("code")?.jsonPrimitive?.intOrNull ?: -1
            val msg = errObj?.get("message")?.jsonPrimitive?.contentOrNull ?: "Subsonic API error"
            throw SubsonicApiException(code, msg)
        }
    }

    private fun authParams(
        password: String,
        method: NavidromeAuthMethod,
        salt: String,
    ): Map<String, String> =
        when (method) {
            NavidromeAuthMethod.TOKEN -> mapOf("t" to md5Hex(password + salt), "s" to salt)
            NavidromeAuthMethod.PASSWORD -> mapOf("p" to password)
        }

    @OptIn(ExperimentalUuidApi::class)
    private fun randomSalt(): String = Uuid.random().toString().take(6)
}

class SharedNavidromeRepository(
    private val database: MusicDatabase?,
    private val api: NavidromeApiClient = NavidromeApiClient(),
) {
    private val _isLoggedInFlow = MutableStateFlow(false)
    val isLoggedInFlow: StateFlow<Boolean> = _isLoggedInFlow.asStateFlow()

    private val _serverUrlFlow = MutableStateFlow<String?>(null)
    val serverUrlFlow: StateFlow<String?> = _serverUrlFlow.asStateFlow()

    private val _usernameFlow = MutableStateFlow<String?>(null)
    val usernameFlow: StateFlow<String?> = _usernameFlow.asStateFlow()

    init {
        refreshFlows()
    }

    private fun refreshFlows() {
        val creds = getCredentials()
        _isLoggedInFlow.value = creds?.isValid == true
        _serverUrlFlow.value = creds?.serverUrl
        _usernameFlow.value = creds?.username
    }

    fun getCredentials(): NavidromeCredentials? {
        val raw = Settings.shared.cloudNavidromeJson
        if (raw.isBlank()) return null
        return runCatching { cloudJson.decodeFromString<NavidromeCredentials>(raw) }.getOrNull()
    }

    suspend fun login(serverUrl: String, username: String, password: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val initial = NavidromeCredentials(
                serverUrl = serverUrl.trim().trimEnd('/'),
                username = username.trim(),
                password = password,
                authMethod = NavidromeAuthMethod.TOKEN,
            )
            api.ping(initial).map { verified ->
                Settings.shared.cloudNavidromeJson = cloudJson.encodeToString(verified)
                Settings.shared.flush()
                refreshFlows()
            }
        }

    suspend fun ping(): Result<String> {
        val creds = getCredentials() ?: return Result.failure(IllegalStateException("Not signed in"))
        return api.ping(creds).map { "Connected" }
    }

    suspend fun getPlaylists(): Result<List<NavidromePlaylist>> {
        val creds = getCredentials() ?: return Result.failure(IllegalStateException("Not signed in"))
        return api.getPlaylists(creds)
    }

    suspend fun syncPlaylistsAndSongs(): Result<Int> =
        withContext(Dispatchers.IO) {
            val playlists = getPlaylists().getOrElse { return@withContext Result.failure(it) }
            var total = 0
            for (pl in playlists) {
                total += syncToLocalLibrary(pl.id).getOrDefault(0)
            }
            Result.success(total)
        }

    suspend fun syncToLocalLibrary(playlistId: String): Result<Int> =
        withContext(Dispatchers.IO) {
            val db = database ?: return@withContext Result.failure(IllegalStateException("Database unavailable"))
            val creds = getCredentials() ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
            val playlistMeta = api.getPlaylists(creds).getOrNull()?.firstOrNull { it.id == playlistId }
            val songs = api.getPlaylistSongs(creds, playlistId).getOrElse { return@withContext Result.failure(it) }
            val localPlaylistId = "navidrome_$playlistId"
            db.dao().insert(
                PlaylistEntity(
                    id = localPlaylistId,
                    name = playlistMeta?.name ?: "Navidrome Playlist",
                    browseId = localPlaylistId,
                    isEditable = false,
                ),
            )
            songs.forEachIndexed { idx, s ->
                val songId = "nd_${s.id}"
                val artistId = "nd_art_${md5Hex(s.artist).take(12)}"
                db.dao().upsert(ArtistEntity(id = artistId, name = s.artist))
                db.dao().insert(
                    SongEntity(
                        id = songId,
                        title = s.title,
                        duration = s.duration.toInt(),
                        thumbnailUrl = s.coverArt?.let { api.getCoverArtUrl(creds, it) },
                        albumName = s.album.ifBlank { null },
                    ),
                )
                db.dao().upsert(SongArtistMap(songId = songId, artistId = artistId, position = 0))
                db.dao().insert(PlaylistSongMap(playlistId = localPlaylistId, songId = songId, position = idx))
            }
            Result.success(songs.size)
        }

    fun getCoverArtUrl(coverArt: String): String {
        val creds = getCredentials() ?: return ""
        return api.getCoverArtUrl(creds, coverArt)
    }

    fun logout() {
        Settings.shared.cloudNavidromeJson = ""
        Settings.shared.flush()
        refreshFlows()
    }
}

class JellyfinApiClient(
    private val httpClient: HttpClient = HttpClient(),
) {
    private fun authHeader(token: String? = null): String {
        val base = """MediaBrowser Client="SnuggleMusix", Device="KMP", DeviceId="snuggle-kmp", Version="1.0""""
        return if (!token.isNullOrBlank()) """$base, Token="$token"""" else base
    }

    suspend fun authenticate(
        serverUrl: String,
        username: String,
        password: String,
    ): Result<JellyfinCredentials> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = serverUrl.trim().trimEnd('/')
                val body = buildJsonObject {
                    put("Username", username.trim())
                    put("Pw", password)
                }
                val response = httpClient.post("$base/Users/AuthenticateByName") {
                    header("X-Emby-Authorization", authHeader())
                    header("Authorization", authHeader())
                    contentType(ContentType.Application.Json)
                    setBody(body.toString())
                }
                if (!response.status.isSuccess()) {
                    error("HTTP ${response.status.value}: ${response.status.description}")
                }
                val json = cloudJson.parseToJsonElement(response.bodyAsText()).jsonObject
                val token = json["AccessToken"]?.jsonPrimitive?.contentOrNull ?: error("Missing access token")
                val userObj = json["User"]?.jsonObject
                val userId = userObj?.get("Id")?.jsonPrimitive?.contentOrNull
                val serverId = json["ServerId"]?.jsonPrimitive?.contentOrNull
                JellyfinCredentials(
                    serverUrl = base,
                    username = username.trim(),
                    accessToken = token,
                    userId = userId,
                    serverId = serverId,
                )
            }
        }

    suspend fun ping(credentials: JellyfinCredentials): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = httpClient.get("${credentials.serverUrl}/System/Info") {
                    header("Authorization", authHeader(credentials.accessToken))
                }
                if (!response.status.isSuccess()) {
                    error("HTTP ${response.status.value}: ${response.status.description}")
                }
                val json = cloudJson.parseToJsonElement(response.bodyAsText()).jsonObject
                val name = json["ServerName"]?.jsonPrimitive?.contentOrNull ?: "Jellyfin Server"
                val version = json["Version"]?.jsonPrimitive?.contentOrNull ?: ""
                "$name (v$version)"
            }
        }

    suspend fun getPlaylists(credentials: JellyfinCredentials): Result<List<JellyfinPlaylist>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val userId = credentials.userId ?: error("Missing User ID")
                val response = httpClient.get("${credentials.serverUrl}/Users/$userId/Items") {
                    header("Authorization", authHeader(credentials.accessToken))
                    parameter("includeItemTypes", "Playlist")
                    parameter("recursive", "true")
                }
                if (!response.status.isSuccess()) {
                    error("HTTP ${response.status.value}: ${response.status.description}")
                }
                val json = cloudJson.parseToJsonElement(response.bodyAsText()).jsonObject
                val items = json["Items"]?.jsonArray ?: JsonArray(emptyList())
                items.mapNotNull { elem ->
                    val obj = elem.jsonObject
                    val id = obj["Id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    JellyfinPlaylist(
                        id = id,
                        name = obj["Name"]?.jsonPrimitive?.contentOrNull ?: "Unknown Playlist",
                        songCount = obj["ChildCount"]?.jsonPrimitive?.intOrNull ?: 0,
                        hasCover = obj["ImageTags"]?.jsonObject?.containsKey("Primary") == true,
                    )
                }
            }
        }

    suspend fun getPlaylistSongs(
        credentials: JellyfinCredentials,
        playlistId: String,
    ): Result<List<JellyfinSong>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val userId = credentials.userId ?: error("Missing User ID")
                val response = httpClient.get("${credentials.serverUrl}/Playlists/$playlistId/Items") {
                    header("Authorization", authHeader(credentials.accessToken))
                    parameter("userId", userId)
                    parameter("fields", "MediaSources,RunTimeTicks")
                }
                if (!response.status.isSuccess()) {
                    error("HTTP ${response.status.value}: ${response.status.description}")
                }
                val json = cloudJson.parseToJsonElement(response.bodyAsText()).jsonObject
                parseSongs(json["Items"]?.jsonArray)
            }
        }

    fun getItemImageUrl(credentials: JellyfinCredentials, itemId: String): String =
        "${credentials.serverUrl}/Items/$itemId/Images/Primary?maxWidth=500"

    private fun parseSongs(items: JsonArray?): List<JellyfinSong> {
        if (items == null) return emptyList()
        return items.mapNotNull { elem ->
            val obj = elem.jsonObject
            val id = obj["Id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val ticks = obj["RunTimeTicks"]?.jsonPrimitive?.longOrNull ?: 0L
            val artistsArr = obj["Artists"]?.jsonArray
            val artist = artistsArr?.firstOrNull()?.jsonPrimitive?.contentOrNull
                ?: obj["AlbumArtist"]?.jsonPrimitive?.contentOrNull
                ?: "Unknown Artist"
            JellyfinSong(
                id = id,
                title = obj["Name"]?.jsonPrimitive?.contentOrNull ?: "Unknown Track",
                artist = artist,
                album = obj["Album"]?.jsonPrimitive?.contentOrNull ?: "",
                durationMs = ticks / 10_000L,
                hasCover = obj["ImageTags"]?.jsonObject?.containsKey("Primary") == true,
                year = obj["ProductionYear"]?.jsonPrimitive?.intOrNull,
            )
        }
    }
}

class SharedJellyfinRepository(
    private val database: MusicDatabase?,
    private val api: JellyfinApiClient = JellyfinApiClient(),
) {
    private val _isLoggedInFlow = MutableStateFlow(false)
    val isLoggedInFlow: StateFlow<Boolean> = _isLoggedInFlow.asStateFlow()

    private val _serverUrlFlow = MutableStateFlow<String?>(null)
    val serverUrlFlow: StateFlow<String?> = _serverUrlFlow.asStateFlow()

    private val _usernameFlow = MutableStateFlow<String?>(null)
    val usernameFlow: StateFlow<String?> = _usernameFlow.asStateFlow()

    init {
        refreshFlows()
    }

    private fun refreshFlows() {
        val creds = getCredentials()
        _isLoggedInFlow.value = creds?.isValid == true
        _serverUrlFlow.value = creds?.serverUrl
        _usernameFlow.value = creds?.username
    }

    fun getCredentials(): JellyfinCredentials? {
        val raw = Settings.shared.cloudJellyfinJson
        if (raw.isBlank()) return null
        return runCatching { cloudJson.decodeFromString<JellyfinCredentials>(raw) }.getOrNull()
    }

    suspend fun login(serverUrl: String, username: String, password: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            api.authenticate(serverUrl, username, password).map { creds ->
                Settings.shared.cloudJellyfinJson = cloudJson.encodeToString(creds)
                Settings.shared.flush()
                refreshFlows()
            }
        }

    suspend fun ping(): Result<String> {
        val creds = getCredentials() ?: return Result.failure(IllegalStateException("Not signed in"))
        return api.ping(creds)
    }

    suspend fun getPlaylists(): Result<List<JellyfinPlaylist>> {
        val creds = getCredentials() ?: return Result.failure(IllegalStateException("Not signed in"))
        return api.getPlaylists(creds)
    }

    suspend fun syncPlaylistsAndSongs(): Result<Int> =
        withContext(Dispatchers.IO) {
            val playlists = getPlaylists().getOrElse { return@withContext Result.failure(it) }
            var total = 0
            for (pl in playlists) {
                total += syncToLocalLibrary(pl.id).getOrDefault(0)
            }
            Result.success(total)
        }

    suspend fun syncToLocalLibrary(playlistId: String): Result<Int> =
        withContext(Dispatchers.IO) {
            val db = database ?: return@withContext Result.failure(IllegalStateException("Database unavailable"))
            val creds = getCredentials() ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
            val playlistMeta = api.getPlaylists(creds).getOrNull()?.firstOrNull { it.id == playlistId }
            val songs = api.getPlaylistSongs(creds, playlistId).getOrElse { return@withContext Result.failure(it) }
            val localPlaylistId = "jellyfin_$playlistId"
            db.dao().insert(
                PlaylistEntity(
                    id = localPlaylistId,
                    name = playlistMeta?.name ?: "Jellyfin Playlist",
                    browseId = localPlaylistId,
                    isEditable = false,
                ),
            )
            songs.forEachIndexed { idx, s ->
                val songId = "jf_${s.id}"
                val artistId = "jf_art_${md5Hex(s.artist).take(12)}"
                db.dao().upsert(ArtistEntity(id = artistId, name = s.artist))
                db.dao().insert(
                    SongEntity(
                        id = songId,
                        title = s.title,
                        duration = (s.durationMs / 1000L).toInt(),
                        thumbnailUrl = if (s.hasCover) api.getItemImageUrl(creds, s.id) else null,
                        albumName = s.album.ifBlank { null },
                    ),
                )
                db.dao().upsert(SongArtistMap(songId = songId, artistId = artistId, position = 0))
                db.dao().insert(PlaylistSongMap(playlistId = localPlaylistId, songId = songId, position = idx))
            }
            Result.success(songs.size)
        }

    fun getItemImageUrl(itemId: String): String {
        val creds = getCredentials() ?: return ""
        return api.getItemImageUrl(creds, itemId)
    }

    fun logout() {
        Settings.shared.cloudJellyfinJson = ""
        Settings.shared.flush()
        refreshFlows()
    }
}
