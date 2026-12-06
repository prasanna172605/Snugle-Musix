package com.snuggle.shared.extensions

import androidx.compose.runtime.snapshotFlow
import com.snuggle.shared.network.createHttpClient
import com.snuggle.shared.settings.Settings
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.encodeURLParameter
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs
import kotlin.time.Clock

@Serializable
data class AddonEndpoint(
    val id: String,
    val name: String,
    val url: String,
    val enabled: Boolean = true,
)

@Serializable
data class AddonSearchResponse(
    val tracks: List<AddonTrack> = emptyList(),
)

@Serializable
data class AddonTrack(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val duration: Int? = null,
    val artworkURL: String? = null,
    val albumArtworkURL: String? = null,
)

@Serializable
data class AddonStreamResponse(
    val url: String = "",
    val format: String = "",
    val quality: String = "",
    val streamQuality: String = "",
    val audioQuality: String = "",
    val codec: String? = null,
) {
    fun resolvedCodecLabel(): String {
        val combined = listOfNotNull(codec, format, quality, streamQuality, audioQuality)
            .joinToString(" ")
            .lowercase()
        return if (combined.contains("flac") || combined.contains("lossless") || combined.contains("alac")) {
            "FLAC"
        } else {
            "EXT 320"
        }
    }
}

@Serializable
data class AddonManifest(
    val id: String = "",
    val name: String = "",
    val version: String = "",
)

/**
 * Pure-Kotlin KMP extension/addon manager ported from Snuggle-Musix-main.
 * Uses Ktor [createHttpClient] with a strict 3500ms per-server timeout.
 */
object SnuggleExtensionManager {
    private const val SERVER_TIMEOUT_MS = 2_000L
    private const val STREAM_CACHE_TTL_MS = 10 * 60 * 1_000L
    private const val MAX_STREAM_CACHE_ENTRIES = 64

    private data class CachedStream(
        val response: AddonStreamResponse,
        val expiresAtMs: Long,
    )

    private val streamCacheMutex = Mutex()
    private val resolvedStreamCache = linkedMapOf<String, CachedStream>()

    private suspend fun getCachedStream(key: String): AddonStreamResponse? {
        val now = Clock.System.now().toEpochMilliseconds()
        return streamCacheMutex.withLock {
            val cached = resolvedStreamCache[key] ?: return@withLock null
            if (cached.expiresAtMs <= now) {
                resolvedStreamCache.remove(key)
                null
            } else {
                cached.response
            }
        }
    }

    private suspend fun putCachedStream(key: String, response: AddonStreamResponse) {
        val now = Clock.System.now().toEpochMilliseconds()
        streamCacheMutex.withLock {
            if (resolvedStreamCache.size >= MAX_STREAM_CACHE_ENTRIES) {
                resolvedStreamCache.keys.firstOrNull()?.let { resolvedStreamCache.remove(it) }
            }
            resolvedStreamCache[key] = CachedStream(response, now + STREAM_CACHE_TTL_MS)
        }
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val httpClient by lazy { createHttpClient() }

    val addonsFlow: Flow<List<AddonEndpoint>>
        get() = snapshotFlow { Settings.shared.extensionAddonsJson }.map { decodeAddons(it) }

    fun getAddons(): List<AddonEndpoint> = decodeAddons(Settings.shared.extensionAddonsJson)

    fun hasEnabledAddons(): Boolean = getAddons().any { it.enabled }

    fun sanitizeUrl(url: String): String {
        var u = url.trim()
        if (!u.startsWith("http://") && !u.startsWith("https://")) {
            u = "https://$u"
        }
        u = u.removeSuffix("/")
        if (u.endsWith("/manifest.json", ignoreCase = true)) {
            u = u.substringBeforeLast("/manifest.json")
        }
        return u.removeSuffix("/")
    }

    private fun decodeAddons(jsonStr: String): List<AddonEndpoint> {
        if (jsonStr.isBlank()) return emptyList()
        return try {
            json.decodeFromString<List<AddonEndpoint>>(jsonStr).map {
                it.copy(url = sanitizeUrl(it.url))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveAddons(addons: List<AddonEndpoint>) {
        Settings.shared.extensionAddonsJson = json.encodeToString(addons)
    }

    suspend fun fetchAddonName(baseUrl: String): String? =
        withContext(Dispatchers.IO) {
            withTimeoutOrNull(SERVER_TIMEOUT_MS) {
                try {
                    val manifestUrl = "${sanitizeUrl(baseUrl)}/manifest.json"
                    val response = httpClient.get(manifestUrl)
                    if (response.status.isSuccess()) {
                        val body = response.bodyAsText()
                        if (body.isNotEmpty()) {
                            val manifest = json.decodeFromString<AddonManifest>(body)
                            if (manifest.name.isNotBlank()) return@withTimeoutOrNull manifest.name
                        }
                    }
                } catch (_: Exception) {
                }
                null
            }
        }

    suspend fun testConnection(baseUrl: String): Result<String> =
        withContext(Dispatchers.IO) {
            val sanitized = sanitizeUrl(baseUrl)
            val result = withTimeoutOrNull(SERVER_TIMEOUT_MS) {
                try {
                    val manifestUrl = "$sanitized/manifest.json"
                    val response = httpClient.get(manifestUrl)
                    if (response.status.isSuccess()) {
                        val body = response.bodyAsText()
                        val manifest = runCatching { json.decodeFromString<AddonManifest>(body) }.getOrNull()
                        val label = manifest?.name?.takeIf { it.isNotBlank() } ?: "Connected"
                        val ver = manifest?.version?.takeIf { it.isNotBlank() }?.let { " v$it" }.orEmpty()
                        Result.success("$label$ver")
                    } else {
                        Result.failure(Exception("HTTP ${response.status.value}"))
                    }
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            result ?: Result.failure(Exception("Timed out after ${SERVER_TIMEOUT_MS}ms"))
        }

    suspend fun addAddon(endpoint: AddonEndpoint) {
        val sanitizedUrl = sanitizeUrl(endpoint.url)
        val resolvedName =
            if (endpoint.name.isBlank()) {
                fetchAddonName(sanitizedUrl) ?: "Custom Addon"
            } else {
                endpoint.name.trim()
            }
        val current = getAddons().toMutableList()
        current.add(endpoint.copy(name = resolvedName, url = sanitizedUrl))
        saveAddons(current)
    }

    fun updateAddon(id: String, name: String, url: String) {
        val sanitizedUrl = sanitizeUrl(url)
        val trimmedName = name.trim().ifBlank { "Custom Addon" }
        val updated = getAddons().map {
            if (it.id == id) it.copy(name = trimmedName, url = sanitizedUrl) else it
        }
        saveAddons(updated)
    }

    fun toggleAddon(id: String, enabled: Boolean) {
        val updated = getAddons().map {
            if (it.id == id) it.copy(enabled = enabled) else it
        }
        saveAddons(updated)
    }

    fun removeAddon(id: String) {
        val updated = getAddons().filter { it.id != id }
        saveAddons(updated)
        if (Settings.shared.preferredAudioAddonId == id) {
            Settings.shared.preferredAudioAddonId = ""
        }
    }

    suspend fun resolveStream(
        title: String?,
        artist: String?,
        durationMs: Long?,
        videoId: String,
        preferredAddonId: String? = Settings.shared.preferredAudioAddonId.takeIf { it.isNotBlank() },
    ): AddonStreamResponse? =
        withContext(Dispatchers.IO) {
            val addons = getAddons().filter { it.enabled }
            val preferredAddon = preferredAddonId?.let { id -> addons.firstOrNull { it.id == id } }
            val selectedAddons = if (preferredAddon == null) addons else listOf(preferredAddon)
            if (selectedAddons.isEmpty()) return@withContext null

            if (videoId.startsWith("addon_")) {
                val directMatch = findAddonForFullId(videoId, selectedAddons)
                if (directMatch != null && directMatch.second.isNotBlank()) {
                    val (targetAddon, trackId) = directMatch
                    val streamUrlReq =
                        "${sanitizeUrl(targetAddon.url)}/stream/${trackId.encodeURLPathPart()}?quality=LOSSLESS"
                    return@withContext withTimeoutOrNull(SERVER_TIMEOUT_MS) {
                        fetchStream(streamUrlReq)
                    }
                } else if (preferredAddonId == null) {
                    return@withContext null
                }
            }

            if (title.isNullOrBlank() || artist.isNullOrBlank()) return@withContext null

            val identities = buildList {
                add(title to artist)
                uploadIdentity(title)?.let { if (it !in this) add(it) }
            }
            val candidates = buildList {
                for ((wantTitle, wantArtist) in identities) {
                    val cleanTitle = cleanTitleForSearch(wantTitle)
                    val primaryArtist =
                        wantArtist.split(",", "&", "•", ";", "/").firstOrNull()?.trim() ?: wantArtist
                    val q1 = "$cleanTitle $primaryArtist".trim()
                    add(Triple(q1, wantTitle, wantArtist))
                    val q2 = "$wantTitle $wantArtist".trim()
                    if (q2 != q1) add(Triple(q2, wantTitle, wantArtist))
                }
            }

            val cacheKey = "${preferredAddonId.orEmpty()}|${title.orEmpty()}|${artist.orEmpty()}|${durationMs ?: 0L}"
            getCachedStream(cacheKey)?.let { return@withContext it }

            val resolvedStream =
                coroutineScope {
                    val jobs =
                        selectedAddons.map { addon ->
                            async {
                                val baseUrl = sanitizeUrl(addon.url)
                                withTimeoutOrNull(SERVER_TIMEOUT_MS) {
                                    val searchBases = buildList {
                                        add(baseUrl)
                                        val hostRoot = stripSourcePrefix(baseUrl)
                                        if (hostRoot != null) {
                                            BASE_ALTERNATIVES.forEach { alternative ->
                                                val candidate = hostRoot + alternative
                                                if (candidate != baseUrl && candidate !in this) add(candidate)
                                            }
                                        }
                                    }

                                    for (searchBase in searchBases) {
                                        var match: AddonTrack? = null
                                        for ((query, wantTitle, wantArtist) in candidates) {
                                            val searchUrl =
                                                "${searchBase.removeSuffix("/")}/search?q=${query.encodeURLParameter()}"
                                            val currentMatch = try {
                                                val response = httpClient.get(searchUrl)
                                                val body = response.bodyAsText()
                                                if (response.status.isSuccess() && body.isNotEmpty()) {
                                                    selectBestMatch(
                                                        json.decodeFromString<AddonSearchResponse>(body).tracks,
                                                        wantTitle,
                                                        wantArtist,
                                                        durationMs,
                                                    )
                                                } else {
                                                    null
                                                }
                                            } catch (_: Exception) {
                                                null
                                            }

                                            if (currentMatch != null) {
                                                match = currentMatch
                                                break
                                            }
                                        }

                                        val matchedTrack = match ?: continue
                                        val streamUrlReq =
                                            "${searchBase.removeSuffix("/")}/stream/${matchedTrack.id.encodeURLPathPart()}?quality=LOSSLESS"
                                        val streamData = fetchStream(streamUrlReq)
                                        if (streamData != null && streamData.url.isNotBlank()) {
                                            return@withTimeoutOrNull streamData
                                        }
                                    }
                                    null
                                }
                            }
                        }.toMutableList()

                    var winner: AddonStreamResponse? = null
                    while (jobs.isNotEmpty()) {
                        val (completed, result) =
                            select {
                                jobs.forEach { job -> job.onAwait { job to it } }
                            }
                        jobs.remove(completed)
                        if (result != null) {
                            winner = result
                            jobs.forEach { it.cancel() }
                            break
                        }
                    }
                    winner
                }
            if (resolvedStream != null) {
                putCachedStream(cacheKey, resolvedStream)
            }
            resolvedStream
        }

    private suspend fun fetchStream(url: String): AddonStreamResponse? =
        try {
            val response = httpClient.get(url)
            val body = response.bodyAsText()
            if (response.status.isSuccess() && body.isNotEmpty()) {
                json.decodeFromString<AddonStreamResponse>(body).takeIf { it.url.isNotBlank() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }

    private fun findAddonForFullId(
        fullId: String,
        addons: List<AddonEndpoint>,
    ): Pair<AddonEndpoint, String>? {
        if (!fullId.startsWith("addon_")) return null
        val rest = fullId.removePrefix("addon_")
        for (addon in addons.sortedByDescending { it.id.length }) {
            if (rest == addon.id) return addon to ""
            if (rest.startsWith(addon.id + "_")) {
                return addon to rest.removePrefix(addon.id + "_")
            }
        }
        return null
    }

    private fun cleanTitleForSearch(title: String): String {
        return title
            .replace(Regex("(?i)\\s*\\((feat\\.|ft\\.|featuring)\\s+[^)]+\\)"), "")
            .replace(Regex("(?i)\\s*\\[(feat\\.|ft\\.|featuring)\\s+[^]]+\\]"), "")
            .replace(
                Regex("(?i)\\s*-\\s*(official\\s+video|official\\s+audio|audio|video|lyric\\s+video)"),
                "",
            )
            .replace(
                Regex("(?i)\\s*\\((official\\s+video|official\\s+audio|audio|video|lyrics?)\\)"),
                "",
            )
            .replace(
                Regex("(?i)\\s*\\[(official\\s+video|official\\s+audio|audio|video|lyrics?)\\]"),
                "",
            )
            .trim()
    }

    private fun uploadIdentity(title: String): Pair<String, String>? {
        val parts = cleanTitleForSearch(title).split(Regex("\\s+[-–—]\\s+"), limit = 2)
        if (parts.size != 2) return null
        val left = parts[0].trim()
        val right = parts[1].trim()
        if (left.isEmpty() || right.isEmpty()) return null
        return right to left
    }

    private fun normalizeForMatch(value: String): String =
        value.lowercase()
            .map { if (it.isLetterOrDigit() || it.isWhitespace()) it else ' ' }
            .joinToString("")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun tokenize(value: String): List<String> =
        normalizeForMatch(value).split(" ").filter { it.isNotBlank() }

    private fun selectBestMatch(
        tracks: List<AddonTrack>,
        title: String,
        artist: String,
        durationMs: Long?,
    ): AddonTrack? {
        if (tracks.isEmpty()) return null
        val wantTokens = tokenize(title)
        if (wantTokens.isEmpty()) return null
        val wantQualifiers = wantTokens.filter { it in QUALIFIER_TOKENS }.toSet()
        val wantBase = wantTokens.filterNot { it in QUALIFIER_TOKENS || it in CREDIT_TOKENS }
        if (wantBase.isEmpty()) return null
        val artistTokens = tokenize(artist)

        var best: AddonTrack? = null
        var bestScore = Int.MIN_VALUE
        for (track in tracks) {
            if (track.id.isBlank() || track.title.isBlank()) continue
            val gotTokens = tokenize(track.title)
            if (gotTokens.isEmpty()) continue
            val gotQualifiers = gotTokens.filter { it in QUALIFIER_TOKENS }.toSet()
            val gotBase = gotTokens.filterNot { it in QUALIFIER_TOKENS || it in CREDIT_TOKENS }
            if (gotBase.isEmpty()) continue
            if (!coversAllTokens(gotBase, wantBase)) continue
            if (!wantQualifiers.all { wanted -> gotQualifiers.any { tokensMatch(it, wanted) } }) {
                continue
            }
            val artistMatched = artistMatches(artistTokens, tokenize(track.artist))
            if (artistTokens.isNotEmpty() && !artistMatched) continue

            var score =
                if (gotBase == wantBase) 100
                else
                    (gotBase.count { got -> wantBase.any { tokensMatch(got, it) } }.toFloat() /
                        maxOf(gotBase.size, wantBase.size) * 60)
                        .toInt()
            if (artistMatched) score += 60
            if (gotQualifiers == wantQualifiers) score += 20
            else if (wantQualifiers.isEmpty()) score -= gotQualifiers.size * 5
            if (durationMs != null && durationMs > 0 && track.duration != null && track.duration > 0) {
                val diffMs = abs(track.duration * 1000L - durationMs)
                if (diffMs <= 8_000L) score += 10 else if (diffMs <= 20_000L) score += 3
            }
            if (score > bestScore) {
                bestScore = score
                best = track
            }
        }
        return best
    }

    private fun artistMatches(want: List<String>, got: List<String>): Boolean {
        val wantSig = want.filter { it.length >= 2 && it !in ARTIST_STOP_TOKENS }
        val gotSig = got.filter { it.length >= 2 && it !in ARTIST_STOP_TOKENS }
        if (wantSig.isEmpty() || gotSig.isEmpty()) return false
        return wantSig.any { it in gotSig }
    }

    private fun coversAllTokens(shorter: List<String>, longer: List<String>): Boolean {
        if (shorter.isEmpty() || longer.isEmpty()) return false
        val (fewer, more) = if (shorter.size <= longer.size) shorter to longer else longer to shorter
        return fewer.all { token -> more.any { tokensMatch(token, it) } }
    }

    private fun tokensMatch(a: String, b: String): Boolean {
        if (a == b) return true
        val shorter = if (a.length <= b.length) a else b
        val longer = if (a.length <= b.length) b else a
        if (shorter.length < MIN_TOKEN_MATCH_LEN) return false
        return longer.startsWith(shorter) && longer.length - shorter.length <= MAX_PREFIX_SUFFIX_LEN
    }

    private fun stripSourcePrefix(baseUrl: String): String? {
        val trimmed = baseUrl.removeSuffix("/")
        val lastSlash = trimmed.lastIndexOf('/')
        if (lastSlash < 0) return null
        val schemeEnd = trimmed.indexOf("://")
        if (schemeEnd >= 0 && lastSlash <= schemeEnd + 2) return null
        val lastSegment = trimmed.substring(lastSlash + 1)
        return if (SOURCE_PREFIXES.contains(lastSegment)) {
            trimmed.substring(0, lastSlash)
        } else {
            null
        }
    }

    private val BASE_ALTERNATIVES = listOf("", "/c", "/a")
    private val SOURCE_PREFIXES = setOf("a", "b", "c")
    private const val MIN_TOKEN_MATCH_LEN = 3
    private const val MAX_PREFIX_SUFFIX_LEN = 4
    private val QUALIFIER_TOKENS = setOf(
        "remix", "rmx", "remaster", "remastered", "live", "instrumental", "acoustic",
        "extended", "radio", "edit", "demo", "deluxe", "version", "sped", "slowed",
        "reverb", "cover", "karaoke", "mix", "unplugged",
    )
    private val CREDIT_TOKENS = setOf("feat", "ft", "featuring", "prod")
    private val ARTIST_STOP_TOKENS = setOf(
        "the", "and", "of", "with", "feat", "ft", "featuring", "prod", "vs",
    )
}
