package snuggle.musix.shared.platform

import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.models.YouTubeClient
import com.music.innertube.models.YouTubeLocale
import com.music.lrclib.LrcLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import snuggle.musix.shared.audio.SnuggleBestPart
import snuggle.musix.shared.model.*
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.net.HttpURLConnection
import java.net.URI

class JvmSnuggleBackend : SnuggleBackend {

  @Volatile private var preferredQuality: String = "MEDIUM"
  private data class CachedStream(val stream: ResolvedAudioStream, val expiresAtMs: Long)
  private val streamCache = java.util.concurrent.ConcurrentHashMap<String, CachedStream>()

  override fun setPreferredAudioQuality(quality: String) {
    preferredQuality = quality.uppercase()
  }

  override suspend fun prefetchAudioStream(trackId: String) {
    val key = "$trackId:$preferredQuality"
    val existing = streamCache[key]
    if (existing != null && System.currentTimeMillis() < existing.expiresAtMs) return
    runCatching { resolveAudioStreamExcluding(trackId, emptySet()) }
  }

  override suspend fun loadHomeFeed(
    region: RegionProfile,
    recentHistory: List<SnuggleTrack>,
    moodQuery: String?,
  ): SnuggleHomeFeed = withContext(Dispatchers.IO) {
    // Configure InnerTube locale to align with Snuggle's regional profile
    val gl = if (region == RegionProfile.GLOBAL) "US" else "IN"
    val hl = "en"
    YouTube.locale = YouTubeLocale(gl = gl, hl = hl)
    if (YouTube.visitorData.isNullOrBlank()) {
      runCatching { YouTube.refreshVisitorData() }
    }

    val sections = mutableListOf<SnuggleHomeSection>()
    val heroCandidates = mutableListOf<SnuggleTrack>()
    val defaultMoodChips = listOf(
      SnuggleHomeChip("energize", "Energize"),
      SnuggleHomeChip("relax", "Relax"),
      SnuggleHomeChip("workout", "Workout"),
      SnuggleHomeChip("focus", "Focus"),
      SnuggleHomeChip("party", "Party"),
      SnuggleHomeChip("commute", "Commute"),
      SnuggleHomeChip("sad", "Sad"),
      SnuggleHomeChip("sleep", "Sleep"),
    )
    val effectiveQuery = if (!moodQuery.isNullOrBlank()) {
      "${region.languageDisplayName} $moodQuery songs"
    } else {
      region.trendingStarterQuery
    }

    coroutineScope {
      // 1. Primary regional trending or active mood songs (Snuggle's own RegionProfile query)
      val trendingDeferred = async {
        runCatching {
          YouTube.search(effectiveQuery, YouTube.SearchFilter.FILTER_SONG).getOrNull()
            ?.items?.filterIsInstance<SongItem>()
            ?.map { it.toSnuggleTrack() }
            .orEmpty()
        }.getOrDefault(emptyList())
      }

      // 2. Personalized shelf from recent listening history (if any)
      val relatedDeferred = async {
        if (!moodQuery.isNullOrBlank()) return@async emptyList<SnuggleTrack>()
        val seed = recentHistory.firstOrNull() ?: return@async emptyList<SnuggleTrack>()
        runCatching {
          YouTube.next(WatchEndpoint(videoId = seed.id)).getOrNull()
            ?.items
            ?.filter { it.id != seed.id }
            ?.take(18)
            ?.map { it.toSnuggleTrack() }
            .orEmpty()
        }.getOrDefault(emptyList())
      }

      // 3. Regional starter / mood playlist shelves
      val playlistQueries = if (!moodQuery.isNullOrBlank()) {
        listOf("${region.languageDisplayName} $moodQuery playlist", "$moodQuery mixes")
      } else {
        region.starterPlaylistQueries.take(3)
      }
      val playlistDeferreds = playlistQueries.map { q ->
        async {
          q to runCatching {
            YouTube.search(q, YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST).getOrNull()
              ?.items?.filterIsInstance<PlaylistItem>()
              ?.take(12)
              ?.map { it.toPlaylistSummary() }
              .orEmpty()
          }.getOrDefault(emptyList())
        }
      }

      // 4. Live YouTube Music home shelves & chips
      val ytHomeDeferred = async {
        if (!moodQuery.isNullOrBlank()) return@async null
        runCatching { YouTube.home().getOrNull() }.getOrNull()
      }

      val trendingSongs = trendingDeferred.await()
      val relatedSongs = relatedDeferred.await()
      val playlistResults = playlistDeferreds.awaitAll()
      val ytHomePage = ytHomeDeferred.await()
      val ytSections = ytHomePage?.sections.orEmpty()

      if (trendingSongs.isNotEmpty()) {
        heroCandidates.addAll(trendingSongs.take(10))
        sections.add(
          SnuggleHomeSection(
            id = if (moodQuery.isNullOrBlank()) "regional_trending_${region.regionCode}" else "mood_${moodQuery.lowercase()}",
            eyebrow = if (moodQuery.isNullOrBlank()) "Your ${region.languageDisplayName} Mix" else moodQuery,
            title = if (moodQuery.isNullOrBlank()) "Quick picks" else "$moodQuery · ${region.languageDisplayName}",
            tracks = trendingSongs.take(24),
          ),
        )
      }

      if (relatedSongs.isNotEmpty()) {
        val seed = recentHistory.first()
        sections.add(
          SnuggleHomeSection(
            id = "based_on_${seed.id}",
            eyebrow = "Made for you",
            title = "More like ${seed.title}",
            tracks = relatedSongs,
          ),
        )
      }

      playlistResults.forEachIndexed { idx, (query, playlists) ->
        if (playlists.isNotEmpty()) {
          sections.add(
            SnuggleHomeSection(
              id = "regional_pl_$idx",
              eyebrow = region.languageDisplayName,
              title = query,
              playlists = playlists,
            ),
          )
        }
      }

      ytSections.take(6).forEachIndexed { idx, sec ->
        val tracks = sec.items.filterIsInstance<SongItem>().map { it.toSnuggleTrack() }
        val playlists = sec.items.filterIsInstance<PlaylistItem>().map { it.toPlaylistSummary() }
        if (tracks.isNotEmpty() || playlists.isNotEmpty()) {
          if (heroCandidates.size < 8 && tracks.isNotEmpty()) {
            heroCandidates.addAll(tracks.take(4))
          }
          sections.add(
            SnuggleHomeSection(
              id = "yt_home_$idx",
              eyebrow = sec.label.orEmpty().ifBlank { "Listen again" },
              title = sec.title,
              tracks = tracks.take(20),
              playlists = playlists.take(14),
            ),
          )
        }
      }

      val liveChips = ytHomePage?.chips
        ?.filter { !it.title.equals("Uploaded", ignoreCase = true) && !it.title.contains("podcast", ignoreCase = true) }
        ?.map { SnuggleHomeChip(id = it.title.lowercase(), title = it.title, params = it.endpoint?.params) }
        .orEmpty()
      val mergedChips = (liveChips + defaultMoodChips).distinctBy { it.title.lowercase() }.take(10)

      SnuggleHomeFeed(
        regionCode = region.regionCode,
        heroCarousel = heroCandidates.distinctBy { it.id }.take(10),
        chips = mergedChips,
        sections = sections,
        updatedAtMillis = System.currentTimeMillis(),
      )
    }
  }

  override suspend fun search(query: String, filter: SnuggleSearchFilter): SnuggleSearchResults = withContext(Dispatchers.IO) {
    coroutineScope {
      val fetchSongs = filter == SnuggleSearchFilter.ALL || filter == SnuggleSearchFilter.SONGS
      val fetchAlbums = filter == SnuggleSearchFilter.ALL || filter == SnuggleSearchFilter.ALBUMS
      val fetchArtists = filter == SnuggleSearchFilter.ALL || filter == SnuggleSearchFilter.ARTISTS
      val fetchCommunityPl = filter == SnuggleSearchFilter.ALL || filter == SnuggleSearchFilter.COMMUNITY_PLAYLISTS
      val fetchFeaturedPl = filter == SnuggleSearchFilter.FEATURED_PLAYLISTS

      val songsDeferred = async {
        if (!fetchSongs) return@async emptyList()
        runCatching {
          YouTube.search(query, YouTube.SearchFilter.FILTER_SONG).getOrNull()
            ?.items?.filterIsInstance<SongItem>()
            ?.map { it.toSnuggleTrack() }
            .orEmpty()
        }.getOrDefault(emptyList())
      }
      val albumsDeferred = async {
        if (!fetchAlbums) return@async emptyList()
        runCatching {
          YouTube.search(query, YouTube.SearchFilter.FILTER_ALBUM).getOrNull()
            ?.items?.filterIsInstance<AlbumItem>()
            ?.take(12)
            ?.map {
              SnuggleAlbumSummary(
                id = it.browseId,
                title = it.title,
                artist = it.artists?.joinToString(", ") { a -> a.name }.orEmpty(),
                year = it.year?.toString(),
                thumbnailUrl = it.thumbnail,
              )
            }
            .orEmpty()
        }.getOrDefault(emptyList())
      }
      val artistsDeferred = async {
        if (!fetchArtists) return@async emptyList()
        runCatching {
          YouTube.search(query, YouTube.SearchFilter.FILTER_ARTIST).getOrNull()
            ?.items?.filterIsInstance<ArtistItem>()
            ?.take(12)
            ?.map {
              SnuggleArtistSummary(
                id = it.id,
                name = it.title,
                subtitle = "Artist",
                thumbnailUrl = it.thumbnail,
              )
            }
            .orEmpty()
        }.getOrDefault(emptyList())
      }
      val playlistsDeferred = async {
        if (!fetchCommunityPl && !fetchFeaturedPl) return@async emptyList()
        val f = if (fetchFeaturedPl) YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST else YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST
        runCatching {
          YouTube.search(query, f).getOrNull()
            ?.items?.filterIsInstance<PlaylistItem>()
            ?.take(14)
            ?.map { it.toPlaylistSummary() }
            .orEmpty()
        }.getOrDefault(emptyList())
      }
      SnuggleSearchResults(
        query = query,
        tracks = songsDeferred.await(),
        albums = albumsDeferred.await(),
        artists = artistsDeferred.await(),
        playlists = playlistsDeferred.await(),
      )
    }
  }

  override suspend fun getSearchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
    runCatching {
      YouTube.searchSuggestions(query).getOrNull()?.queries.orEmpty()
    }.getOrDefault(emptyList())
  }

  override suspend fun getPlaylistDetails(playlistId: String): SnugglePlaylistSummary? =
    withContext(Dispatchers.IO) {
      runCatching {
        val page = YouTube.playlist(playlistId).getOrNull() ?: return@runCatching null
        SnugglePlaylistSummary(
          id = playlistId,
          title = page.playlist.title,
          subtitle = page.playlist.author?.name ?: "${page.songs.size} songs",
          thumbnailUrl = page.playlist.thumbnail,
          isOnline = true,
          tracks = page.songs.map { it.toSnuggleTrack(playlistId) },
        )
      }.getOrNull()
    }

  override suspend fun getArtistDetails(artistId: String): SnuggleArtistDetail? =
    withContext(Dispatchers.IO) {
      if (artistId.isBlank() || artistId.contains(',')) return@withContext null
      runCatching {
        val page = YouTube.artist(artistId).getOrNull() ?: return@runCatching null
        val topSongs = page.sections
          .flatMap { it.items }
          .filterIsInstance<SongItem>()
          .distinctBy { it.id }
          .take(30)
          .map { it.toSnuggleTrack() }
        val albums = page.sections
          .filter { it.title.contains("Album", ignoreCase = true) }
          .flatMap { it.items }
          .filterIsInstance<AlbumItem>()
          .distinctBy { it.browseId }
          .take(18)
          .map {
            SnuggleAlbumSummary(
              it.browseId,
              it.title,
              it.artists?.joinToString(", ") { a -> a.name } ?: page.artist.title,
              it.year?.toString(),
              it.thumbnail,
            )
          }
        val singles = page.sections
          .filter { it.title.contains("Single", ignoreCase = true) || it.title.contains("EP", ignoreCase = true) }
          .flatMap { it.items }
          .filterIsInstance<AlbumItem>()
          .distinctBy { it.browseId }
          .take(18)
          .map {
            SnuggleAlbumSummary(
              it.browseId,
              it.title,
              it.artists?.joinToString(", ") { a -> a.name } ?: page.artist.title,
              it.year?.toString(),
              it.thumbnail,
            )
          }
        val playlists = page.sections
          .flatMap { it.items }
          .filterIsInstance<PlaylistItem>()
          .distinctBy { it.id }
          .take(16)
          .map { it.toPlaylistSummary() }
        val related = page.sections
          .flatMap { it.items }
          .filterIsInstance<ArtistItem>()
          .distinctBy { it.id }
          .take(16)
          .map {
            SnuggleArtistSummary(it.id, it.title, "Artist", it.thumbnail)
          }
        val highResBanner = page.artist.thumbnail?.let { raw ->
          when {
            Regex("=w\\d+-h\\d+").containsMatchIn(raw) ->
              raw.replace(Regex("=w\\d+-h\\d+"), "=w1200-h1200")
            Regex("=s\\d+").containsMatchIn(raw) ->
              raw.replace(Regex("=s\\d+"), "=s1200")
            else -> raw
          }
        }
        SnuggleArtistDetail(
          id = artistId,
          name = page.artist.title,
          thumbnailUrl = highResBanner,
          subscriberCount = page.subscriberCountText,
          monthlyListenerCount = page.monthlyListenerCount,
          description = page.description,
          topSongs = topSongs,
          albums = albums,
          singles = singles,
          playlists = playlists,
          relatedArtists = related,
        )
      }.getOrNull()
    }

  override suspend fun getAlbumDetails(albumId: String): SnuggleAlbumDetail? =
    withContext(Dispatchers.IO) {
      runCatching {
        val page = YouTube.album(albumId).getOrNull() ?: return@runCatching null
        SnuggleAlbumDetail(
          id = albumId,
          title = page.album.title,
          artist = page.album.artists?.joinToString(", ") { it.name }.orEmpty(),
          year = page.album.year?.toString(),
          thumbnailUrl = page.album.thumbnail,
          tracks = page.songs.map { it.toSnuggleTrack() },
        )
      }.getOrNull()
    }

  override suspend fun fetchBestPartStartMs(
    track: SnuggleTrack,
    lyrics: List<SnuggleLyricsLine>,
    durationMs: Long,
  ): Pair<Long, String>? = withContext(Dispatchers.IO) {
    val heat = runCatching {
      val payload = buildJsonObject {
        putJsonObject("context") {
          putJsonObject("client") {
            put("clientName", "WEB")
            put("clientVersion", "2.20250101.00.00")
            put("hl", "en")
            put("gl", "US")
          }
        }
        put("videoId", track.id)
      }.toString()
      val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()
      val req = HttpRequest.newBuilder(URI("https://www.youtube.com/youtubei/v1/next?prettyPrint=false"))
        .timeout(Duration.ofSeconds(7))
        .header("Content-Type", "application/json; charset=utf-8")
        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
        .header("Origin", "https://www.youtube.com")
        .header("Referer", "https://www.youtube.com/")
        .header("X-YouTube-Client-Name", "1")
        .header("X-YouTube-Client-Version", "2.20250101.00.00")
        .POST(HttpRequest.BodyPublishers.ofString(payload))
        .build()
      val resp = client.send(req, HttpResponse.BodyHandlers.ofString())
      if (resp.statusCode() in 200..299) {
        val obj = Json { ignoreUnknownKeys = true }.parseToJsonElement(resp.body()) as? JsonObject
        obj?.let { SnuggleBestPart.parseHeatmap(it) }
      } else null
    }.getOrNull()

    val effectiveDur = if (durationMs > 0L) durationMs else heat?.durationMs ?: ((track.durationSec ?: 0) * 1000L)
    val res = SnuggleBestPart.pick(heat, lyrics, effectiveDur)
    res.startMs to res.source.name
  }

  override suspend fun resolveAudioStream(trackId: String): Result<ResolvedAudioStream> =
    resolveAudioStreamExcluding(trackId, emptySet())

  override suspend fun resolveAudioStreamExcluding(
    trackId: String,
    excludedLabels: Set<String>,
  ): Result<ResolvedAudioStream> =
    withContext(Dispatchers.IO) {
      val quality = preferredQuality
      val cacheKey = "$trackId:$quality"
      if (excludedLabels.isEmpty()) {
        val cached = streamCache[cacheKey]
        if (cached != null && System.currentTimeMillis() < cached.expiresAtMs) {
          return@withContext Result.success(cached.stream)
        }
      }
      if (YouTube.visitorData.isNullOrBlank()) {
        runCatching { YouTube.refreshVisitorData() }.getOrNull()
      }
      val attempts = mutableListOf<String>()

      fun selectFormat(resp: com.music.innertube.models.response.PlayerResponse): com.music.innertube.models.response.PlayerResponse.StreamingData.Format? {
        val rawFormats = resp.streamingData?.adaptiveFormats
          ?.filter { it.mimeType.startsWith("audio/") && !it.url.isNullOrBlank() }
          .orEmpty()
        val ordered = when (quality) {
          "LOW" -> rawFormats.sortedWith(
            compareBy<com.music.innertube.models.response.PlayerResponse.StreamingData.Format> {
              if (it.bitrate in 48_000..96_000) 0 else 1
            }.thenBy { it.bitrate },
          )
          "MEDIUM" -> rawFormats.sortedWith(
            compareBy<com.music.innertube.models.response.PlayerResponse.StreamingData.Format> {
              kotlin.math.abs((it.bitrate / 1000) - 256)
            }.thenByDescending { it.itag == 251 || it.itag == 140 },
          )
          else -> rawFormats.sortedWith(
            compareByDescending<com.music.innertube.models.response.PlayerResponse.StreamingData.Format> {
              it.itag == 251 || it.itag == 140
            }.thenByDescending { it.bitrate },
          )
        }
        return ordered.firstOrNull { fmt ->
          val labelPrefix = fmt.itag
          excludedLabels.none { it.endsWith("/itag$labelPrefix") }
        }
      }

      // Fast parallel race of top 2 low-latency clients with reachability verification
      if (excludedLabels.isEmpty()) {
        val fastClients = listOf(
          "ANDROID_VR_1_65_10" to YouTubeClient.ANDROID_VR_1_65_10,
          "VISIONOS" to YouTubeClient.VISIONOS,
        )
        val raced = coroutineScope {
          fastClients.map { (label, client) ->
            async {
              val resp = runCatching { YouTube.player(videoId = trackId, client = client).getOrNull() }.getOrNull()
              if (resp?.playabilityStatus?.status == "OK") {
                val fmt = selectFormat(resp)
                val url = fmt?.url
                if (fmt != null && url != null && probeStreamUrl(url, client.userAgent)) {
                  ResolvedAudioStream(
                    url = url,
                    headers = mapOf("User-Agent" to client.userAgent),
                    sourceLabel = "$label/itag${fmt.itag}",
                    mimeType = fmt.mimeType,
                    bitrateKbps = fmt.bitrate / 1000,
                  )
                } else null
              } else null
            }
          }.awaitAll().firstOrNull()
        }
        if (raced != null) {
          streamCache[cacheKey] = CachedStream(raced, System.currentTimeMillis() + 20 * 60_000L)
          return@withContext Result.success(raced)
        }
      }

      val clients = listOf(
        "VISIONOS" to YouTubeClient.VISIONOS,
        "ANDROID_VR_1_65_10" to YouTubeClient.ANDROID_VR_1_65_10,
        "TVHTML5" to YouTubeClient.TVHTML5,
        "ANDROID_VR_1_43_32" to YouTubeClient.ANDROID_VR_1_43_32,
        "ANDROID_VR_NO_AUTH" to YouTubeClient.ANDROID_VR_NO_AUTH,
        "ANDROID_NO_SDK" to YouTubeClient.ANDROID_NO_SDK,
        "IPADOS" to YouTubeClient.IPADOS,
        "IOS" to YouTubeClient.IOS,
        "WEB_CREATOR" to YouTubeClient.WEB_CREATOR,
      )

      for ((label, client) in clients) {
        val resp = runCatching {
          YouTube.player(videoId = trackId, client = client).getOrNull()
        }.getOrNull()
        val status = resp?.playabilityStatus?.status
        if (status != "OK") {
          attempts.add("$label:status=${status ?: "null"}")
          continue
        }
        val rawFormats = resp.streamingData?.adaptiveFormats
          ?.filter { it.mimeType.startsWith("audio/") && !it.url.isNullOrBlank() }
          .orEmpty()
        val audioFormats = when (quality) {
          "LOW" -> rawFormats.sortedWith(
            compareBy<com.music.innertube.models.response.PlayerResponse.StreamingData.Format> {
              if (it.bitrate in 48_000..96_000) 0 else 1
            }.thenBy { it.bitrate },
          )
          "MEDIUM" -> rawFormats.sortedWith(
            compareBy<com.music.innertube.models.response.PlayerResponse.StreamingData.Format> {
              kotlin.math.abs((it.bitrate / 1000) - 256)
            }.thenByDescending { it.itag == 251 || it.itag == 140 },
          )
          else -> rawFormats.sortedWith(
            compareByDescending<com.music.innertube.models.response.PlayerResponse.StreamingData.Format> {
              it.itag == 251 || it.itag == 140
            }.thenByDescending { it.bitrate },
          )
        }

        for (fmt in audioFormats.take(4)) {
          val candidateLabel = "$label/itag${fmt.itag}"
          if (candidateLabel in excludedLabels) continue
          val url = fmt.url ?: continue
          if (excludedLabels.isEmpty() || probeStreamUrl(url, client.userAgent)) {
            val resolved = ResolvedAudioStream(
              url = url,
              headers = mapOf("User-Agent" to client.userAgent),
              sourceLabel = candidateLabel,
              mimeType = fmt.mimeType,
              bitrateKbps = fmt.bitrate / 1000,
            )
            streamCache[cacheKey] = CachedStream(resolved, System.currentTimeMillis() + 20 * 60_000L)
            return@withContext Result.success(resolved)
          }
        }
        attempts.add("$label:no-reachable-audio-format")
      }

      // Fallback: NewPipe local signature solver
      if ("NewPipe" !in excludedLabels) {
        val newPipeStream = runCatching {
          val resp = YouTube.player(videoId = trackId, client = YouTubeClient.WEB_REMIX).getOrNull()
          if (resp != null) {
            val resolved = YouTube.newPipePlayer(trackId, resp)
            resolved?.streamingData?.adaptiveFormats
              ?.filter { it.mimeType.startsWith("audio/") && !it.url.isNullOrBlank() }
              ?.maxByOrNull { it.bitrate }
          } else {
            null
          }
        }.getOrNull()

        if (newPipeStream?.url != null && probeStreamUrl(newPipeStream.url!!, YouTubeClient.USER_AGENT_WEB)) {
          return@withContext Result.success(
            ResolvedAudioStream(
              url = newPipeStream.url!!,
              headers = mapOf("User-Agent" to YouTubeClient.USER_AGENT_WEB),
              sourceLabel = "NewPipe",
              mimeType = newPipeStream.mimeType,
              bitrateKbps = newPipeStream.bitrate / 1000,
            ),
          )
        }
        attempts.add("NewPipe:failed")
      }

      Result.failure(
        IllegalStateException("All stream resolvers failed for $trackId (${attempts.joinToString("; ")})"),
      )
    }

  override suspend fun resolveVideoStream(trackId: String, title: String, artist: String): Result<ResolvedAudioStream> =
    withContext(Dispatchers.IO) {
      if (YouTube.visitorData.isNullOrBlank()) {
        runCatching { YouTube.refreshVisitorData() }.getOrNull()
      }
      val clients = listOf(
        "VISIONOS" to YouTubeClient.VISIONOS,
        "ANDROID_VR_1_65_10" to YouTubeClient.ANDROID_VR_1_65_10,
        "TVHTML5" to YouTubeClient.TVHTML5,
        "IOS" to YouTubeClient.IOS,
      )

      suspend fun tryResolveForId(id: String): ResolvedAudioStream? {
        for ((label, client) in clients) {
          val resp = runCatching { YouTube.player(videoId = id, client = client).getOrNull() }.getOrNull()
          if (resp?.playabilityStatus?.status != "OK") continue
          val combined = (resp.streamingData?.adaptiveFormats.orEmpty() + resp.streamingData?.formats.orEmpty())
            .filter { it.mimeType.startsWith("video/") && !it.url.isNullOrBlank() }
          val sorted = combined.sortedWith(
            compareByDescending<com.music.innertube.models.response.PlayerResponse.StreamingData.Format> {
              it.mimeType.contains("mp4", ignoreCase = true)
            }.thenBy {
              val h = it.height ?: 480
              kotlin.math.abs(h - 720)
            },
          )
          for (chosen in sorted.take(3)) {
            val u = chosen.url ?: continue
            if (probeStreamUrl(u, client.userAgent)) {
              return ResolvedAudioStream(
                url = u,
                headers = mapOf("User-Agent" to client.userAgent),
                sourceLabel = "$label/video-itag${chosen.itag}",
                mimeType = chosen.mimeType,
                bitrateKbps = chosen.bitrate / 1000,
              )
            }
          }
        }
        return null
      }

      // Check if trackId itself is an OMV/video or static ATV
      val primaryInfo = runCatching { YouTube.player(videoId = trackId, client = YouTubeClient.VISIONOS).getOrNull() }.getOrNull()
      val mvType = primaryInfo?.videoDetails?.musicVideoType
      val isAtv = mvType == "MUSIC_VIDEO_TYPE_ATV"

      if (!isAtv) {
        tryResolveForId(trackId)?.let { return@withContext Result.success(it) }
      }

      // Mirror Android MusicVideoProvider: search official music video if ATV or direct ID has no video
      if (title.isNotBlank()) {
        val cleanTitle = title
          .replace(Regex("\\s*\\[[^]]*]"), "")
          .replace(Regex("\\s*\\((?:feat\\.?|ft\\.?|featuring|with|official|music|video|mv|lyrics?|audio)[^)]*\\)", RegexOption.IGNORE_CASE), "")
          .trim()
        val cleanArtist = artist.split(Regex("(?:,|&|\\bfeat\\.?\\b|\\bft\\.?\\b)", RegexOption.IGNORE_CASE)).firstOrNull().orEmpty().trim()
        val query = if (cleanArtist.isNotBlank()) "$cleanTitle $cleanArtist official music video" else "$cleanTitle official video"
        val searchRes = runCatching { YouTube.search(query, YouTube.SearchFilter.FILTER_VIDEO).getOrNull() }.getOrNull()
        val items = searchRes?.items?.filterIsInstance<SongItem>().orEmpty()
        val officialId = items.firstOrNull { it.musicVideoType == "MUSIC_VIDEO_TYPE_OMV" }?.id
          ?: items.firstOrNull { it.musicVideoType != "MUSIC_VIDEO_TYPE_ATV" }?.id
        if (!officialId.isNullOrBlank() && officialId != trackId) {
          tryResolveForId(officialId)?.let { return@withContext Result.success(it) }
        }
      }

      if (isAtv) {
        tryResolveForId(trackId)?.let { return@withContext Result.success(it) }
      }

      Result.failure(IllegalStateException("Video unavailable for this track"))
    }

  private fun probeStreamUrl(url: String, userAgent: String): Boolean = runCatching {
    val conn = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"
      connectTimeout = 5000
      readTimeout = 5000
      setRequestProperty("User-Agent", userAgent)
      setRequestProperty("Range", "bytes=0-")
    }
    val code = conn.responseCode
    val ok = (code in 200..299 || code == 206) && runCatching {
      conn.inputStream.use { it.read() >= 0 }
    }.getOrDefault(false)
    conn.disconnect()
    ok
  }.getOrDefault(false)

  override suspend fun fetchSyncedLyrics(track: SnuggleTrack): List<SnuggleLyricsLine> =
    withContext(Dispatchers.IO) {
      val raw = runCatching {
        LrcLib.getLyrics(
          title = track.title,
          artist = track.artist,
          duration = track.durationSec ?: -1,
          album = track.album,
        ).getOrNull()
      }.getOrNull() ?: return@withContext emptyList()

      parseLrcLyrics(raw)
    }

  override suspend fun getRelatedTracks(trackId: String): List<SnuggleTrack> =
    withContext(Dispatchers.IO) {
      runCatching {
        YouTube.next(WatchEndpoint(videoId = trackId)).getOrNull()
          ?.items
          ?.filter { it.id != trackId }
          ?.map { it.toSnuggleTrack() }
          .orEmpty()
      }.getOrDefault(emptyList())
    }

  override suspend fun testExtensionServer(baseUrl: String): String = withContext(Dispatchers.IO) {
    val trimmed = baseUrl.trim()
    if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
      return@withContext "Invalid URL (must start with http:// or https://)"
    }
    runCatching {
      val uri = URI(trimmed)
      val host = uri.host ?: return@withContext "Invalid host"
      val conn = (uri.toURL().openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 5000
        readTimeout = 5000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "SnuggleMusix-Desktop/1.0.5")
      }
      val code = conn.responseCode
      conn.disconnect()
      if (code in 200..399) {
        "Reachable (HTTP $code from $host)"
      } else {
        "Responded HTTP $code from $host"
      }
    }.getOrElse { err ->
      "Unreachable (${err.javaClass.simpleName})"
    }
  }

  private fun parseLrcLyrics(raw: String): List<SnuggleLyricsLine> {
    val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")
    val parsed = raw.lineSequence().mapNotNull { line ->
      val m = regex.matchEntire(line.trim())
      if (m != null) {
        val min = m.groupValues[1].toLongOrNull() ?: 0L
        val sec = m.groupValues[2].toLongOrNull() ?: 0L
        val fracStr = m.groupValues[3]
        val fracMs = when (fracStr.length) {
          0 -> 0L
          1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
          2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
          else -> fracStr.take(3).toLongOrNull() ?: 0L
        }
        val text = m.groupValues[4].trim()
        if (text.isEmpty()) null else SnuggleLyricsLine(min * 60_000L + sec * 1000L + fracMs, text)
      } else {
        null
      }
    }.toList().sortedBy { it.timeMs }

    if (parsed.isNotEmpty()) return parsed

    // Fallback plain lyrics
    return raw.lineSequence()
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .map { SnuggleLyricsLine(-1L, it) }
      .toList()
  }

  override suspend fun fetchSongDna(track: SnuggleTrack): SnuggleSongDnaData? =
    withContext(Dispatchers.IO) {
      val primaryRef = track.resolvedArtistRefs().firstOrNull()
      val primaryName = primaryRef?.name.orEmpty()
      val primaryId = primaryRef?.id?.takeIf { it.isNotBlank() && !it.contains(',') }

      var avatar = track.thumbnailUrl
      var artistBio: String? = null
      var listeners: String? = null
      if (primaryId != null) {
        runCatching {
          YouTube.artist(primaryId).getOrNull()?.let { page ->
            avatar = page.artist.thumbnail ?: avatar
            listeners = page.monthlyListenerCount ?: page.subscriberCountText
            if (!page.description.isNullOrBlank()) artistBio = page.description
          }
        }
      }

      val desc = runCatching { YouTube.getMediaInfo(track.id).getOrNull()?.description }.getOrNull()
      val parsed = parseCreditsFromDescription(desc)

      if (artistBio.isNullOrBlank() && primaryName.isNotBlank()) {
        val wikiArtist = fetchWikipediaSummary(primaryName)
        if (wikiArtist != null && wikiArtist.first.isNotBlank()) {
          artistBio = wikiArtist.first
          if (avatar == track.thumbnailUrl && wikiArtist.second != null) {
            avatar = wikiArtist.second
          }
        }
      }

      val wikiSong = if (track.title.isNotBlank()) {
        fetchWikipediaSummary("${track.title} (song)")
          ?: if (primaryName.isNotBlank()) fetchWikipediaSummary("${track.title} $primaryName") else null
      } else null

      val baseNames = track.resolvedArtistRefs().map { it.name }.filter { it.isNotBlank() }
      SnuggleSongDnaData(
        trackId = track.id,
        trackTitle = track.title,
        albumTitle = track.album,
        albumThumbnailUrl = track.thumbnailUrl,
        releaseDate = parsed.releaseDate,
        performers = (baseNames + parsed.performers).distinct(),
        songwriters = parsed.songwriters.ifEmpty { baseNames }.distinct(),
        producers = parsed.producers.distinct(),
        recordLabel = parsed.recordLabel,
        artistName = primaryName.ifBlank { null },
        artistId = primaryId,
        artistAvatarUrl = avatar,
        artistBio = artistBio,
        artistListenersOrSubs = listeners,
        songStory = wikiSong?.first,
        songStoryTitle = wikiSong?.third ?: "About the Song",
      )
    }

  private fun fetchWikipediaSummary(query: String): Triple<String, String?, String>? = runCatching {
    val encoded = java.net.URLEncoder.encode(query.trim().replace(' ', '_'), "UTF-8")
    val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build()
    val req = HttpRequest.newBuilder(URI("https://en.wikipedia.org/api/rest_v1/page/summary/$encoded"))
      .timeout(Duration.ofSeconds(5))
      .header("User-Agent", "SnuggleMusix-Desktop/1.0.5")
      .GET()
      .build()
    val resp = client.send(req, HttpResponse.BodyHandlers.ofString())
    if (resp.statusCode() !in 200..299) return@runCatching null
    val obj = Json { ignoreUnknownKeys = true }.parseToJsonElement(resp.body()) as? JsonObject ?: return@runCatching null
    val extract = obj["extract"]?.toString()?.trim('"')?.takeIf { it.isNotBlank() } ?: return@runCatching null
    val title = obj["title"]?.toString()?.trim('"') ?: query
    val thumb = (obj["thumbnail"] as? JsonObject)?.get("source")?.toString()?.trim('"')
    Triple(extract, thumb, title)
  }.getOrNull()

  private data class ParsedCredits(
    val songwriters: List<String> = emptyList(),
    val producers: List<String> = emptyList(),
    val performers: List<String> = emptyList(),
    val recordLabel: String? = null,
    val releaseDate: String? = null,
  )

  private fun parseCreditsFromDescription(description: String?): ParsedCredits {
    if (description.isNullOrBlank()) return ParsedCredits()
    val songwriters = mutableListOf<String>()
    val producers = mutableListOf<String>()
    val performers = mutableListOf<String>()
    var label: String? = null
    var releaseDate: String? = null
    for (rawLine in description.lines()) {
      val line = rawLine.trim()
      when {
        line.startsWith("Provided to YouTube by", ignoreCase = true) -> label = line.removePrefix("Provided to YouTube by").trim()
        line.startsWith("Released on:", ignoreCase = true) -> releaseDate = line.removePrefix("Released on:").trim()
        line.startsWith("Composer:", ignoreCase = true) ||
          line.startsWith("Composer, Producer:", ignoreCase = true) ||
          line.startsWith("Composer, Lyricist:", ignoreCase = true) ||
          line.startsWith("Lyricist:", ignoreCase = true) ||
          line.startsWith("Author:", ignoreCase = true) ||
          line.startsWith("Songwriter:", ignoreCase = true) ||
          line.startsWith("Music Director:", ignoreCase = true) -> {
          val names = line.substringAfter(":").trim().split("·", ",", "/", ";").map { it.trim() }.filter { it.isNotBlank() }
          songwriters.addAll(names)
          if (line.startsWith("Composer, Producer:", ignoreCase = true)) producers.addAll(names)
        }
        line.startsWith("Producer:", ignoreCase = true) ||
          line.startsWith("Produced by:", ignoreCase = true) ||
          line.startsWith("Arranger:", ignoreCase = true) -> {
          producers.addAll(line.substringAfter(":").trim().split("·", ",", "/", ";").map { it.trim() }.filter { it.isNotBlank() })
        }
        line.startsWith("Associated Performer:", ignoreCase = true) ||
          line.startsWith("Vocals:", ignoreCase = true) -> {
          performers.addAll(line.substringAfter(":").trim().split("·", ",", "/", ";").map { it.trim() }.filter { it.isNotBlank() })
        }
        line.startsWith("℗") && label == null -> label = line
      }
    }
    return ParsedCredits(songwriters.distinct(), producers.distinct(), performers.distinct(), label, releaseDate)
  }

  private fun SongItem.toSnuggleTrack(playlistId: String? = null): SnuggleTrack {
    val structuredArtists = artists
      .filter { it.name.isNotBlank() }
      .map { SnuggleArtistRef(id = it.id.orEmpty(), name = it.name.trim()) }
    return SnuggleTrack(
      id = id,
      title = title,
      artist = structuredArtists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" },
      artists = structuredArtists,
      album = album?.name,
      albumId = album?.id,
      thumbnailUrl = thumbnail,
      durationSec = duration,
      explicit = explicit,
      playlistId = playlistId,
    )
  }

  private fun PlaylistItem.toPlaylistSummary(): SnugglePlaylistSummary = SnugglePlaylistSummary(
    id = id,
    title = title,
    subtitle = author?.name ?: songCountText.orEmpty(),
    thumbnailUrl = thumbnail,
    isOnline = true,
  )
}
