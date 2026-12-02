package com.abberant.snugglemusix.podcast

import com.music.innertube.NewPipeExtractor
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import com.music.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_OMV
import com.music.innertube.models.YouTubeClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

data class VideoTrackOption(
  val label: String, // e.g. "1080p", "720p", "480p", "360p"
  val height: Int,
  val videoUrl: String,
  val audioUrl: String? = null,
  val isMuxed: Boolean = true,
)

object PodcastVideoProvider {
  private const val TAG = "PodcastVideoProvider"
  private val verifiedVideoCache = java.util.concurrent.ConcurrentHashMap<String, String>()
  private val blockedTerms = listOf(
    "cover", "reprise", "unplugged", "karaoke", "instrumental",
    "slowed", "reverb", "lofi", "lo-fi", "8d", "mashup", "remix",
    "status", "whatsapp", "reaction", "fan made", "acoustic version",
    "piano version", "guitar version", "concert", "live performance"
  )
  private val labelKeywords = listOf(
    "music", "vevo", "sony", "think music", "sun tv", "lahari",
    "t-series", "saregama", "zee", "yrf"
  )

  suspend fun findOfficialMusicVideoId(
    title: String,
    artist: String,
    expectedDurationSec: Int? = null,
    album: String? = null,
  ): String? =
    withContext(Dispatchers.IO) {
      if (title.isBlank()) return@withContext null
      val cacheKey = "${title.trim().lowercase()}|${artist.trim().lowercase()}"
      verifiedVideoCache[cacheKey]?.let { return@withContext it }
      try {
        val cleanTitle = cleanSongTitle(title)
        val cleanArtist = cleanArtistName(artist)
        val rawTitleLower = title.lowercase()
        val albumClean = album?.trim().orEmpty()
        val queries =
          listOfNotNull(
              listOf(cleanTitle, cleanArtist, albumClean, "Official Video Song")
                .filter { it.isNotBlank() }
                .joinToString(" "),
              if (cleanArtist.isNotBlank()) "$cleanTitle $cleanArtist official music video"
              else "$cleanTitle official video",
            )
            .distinct()

        var bestId: String? = null
        var bestScore = Int.MIN_VALUE

        for (query in queries) {
          val result = YouTube.search(query, YouTube.SearchFilter.FILTER_VIDEO).getOrNull()
          val items = result?.items?.filterIsInstance<SongItem>().orEmpty()
          for (item in items) {
            if (item.musicVideoType == MUSIC_VIDEO_TYPE_ATV) continue
            val candTitle = item.title.lowercase()
            val candChannel = item.artists.joinToString(" ") { it.name }.lowercase()

            val hasBlockedTerm = blockedTerms.any { term ->
              !rawTitleLower.contains(term) &&
                (candTitle.contains(term) || candChannel.contains(term))
            }
            if (hasBlockedTerm) continue

            var score = 0
            if (item.musicVideoType == MUSIC_VIDEO_TYPE_OMV) score += 60
            if (candTitle.contains("official video") || candTitle.contains("full video song") || candTitle.contains("video song")) {
              score += 45
            }
            if (candTitle.contains("lyrical") || candTitle.contains("audio")) {
              score -= 25
            }
            if (labelKeywords.any { candChannel.contains(it) } ||
              (cleanArtist.isNotBlank() && candChannel.contains(cleanArtist.lowercase()))) {
              score += 40
            }
            if (candTitle.contains(cleanTitle.lowercase()) || cleanTitle.lowercase().contains(candTitle)) {
              score += 25
            }
            if (expectedDurationSec != null && expectedDurationSec > 0 && item.duration != null) {
              val diff = kotlin.math.abs(item.duration!! - expectedDurationSec)
              score += when {
                diff <= 15 -> 50
                diff <= 30 -> 20
                diff > 45 -> -150
                else -> 0
              }
            }

            if (score > bestScore) {
              bestScore = score
              bestId = item.id
            }
          }
          if (bestId != null && bestScore >= 60) break
        }
        if (bestId != null) {
          verifiedVideoCache[cacheKey] = bestId
          Timber.tag(TAG).d("Verified official video match ($bestScore): $bestId for $title")
        }
        bestId
      } catch (e: Exception) {
        Timber.tag(TAG).w(e, "Failed to find official music video for $title by $artist")
        null
      }
    }

  private fun cleanSongTitle(raw: String): String {
    return raw
      .replace(Regex("\\s*\\[[^]]*]"), "")
      .replace(
        Regex("\\s*\\((?:feat\\.?|ft\\.?|featuring|with)\\b[^)]*\\)", RegexOption.IGNORE_CASE),
        "",
      )
      .replace(
        Regex(
          "\\s*\\((?:official\\s*)?(?:music\\s*)?(?:video|mv|lyrics?|audio|visualizer|live|remaster(?:ed)?|version|edit|mix|remix)[^)]*\\)",
          RegexOption.IGNORE_CASE,
        ),
        "",
      )
      .replace(
        Regex(
          "\\s*-\\s*(?:official\\s*)?(?:music\\s*)?(?:video|mv|lyrics?|audio|visualizer|live|remaster(?:ed)?|version|edit|mix|remix)\\b.*$",
          RegexOption.IGNORE_CASE,
        ),
        "",
      )
      .trim('-', ' ', '(', ')')
      .replace(Regex("\\s+"), " ")
      .trim()
  }

  private fun cleanArtistName(raw: String): String {
    return raw
      .split(
        Regex(
          "(?:\\s*,\\s*|\\s*&\\s*|\\s+×\\s+|\\s+x\\s+|\\bfeat\\.?\\b|\\bft\\.?\\b|\\bfeaturing\\b|\\bwith\\b)",
          RegexOption.IGNORE_CASE,
        ),
        limit = 2,
      )
      .firstOrNull()
      .orEmpty()
      .replace(Regex("\\s+"), " ")
      .trim()
  }

  suspend fun resolveVideoTracks(videoId: String): List<VideoTrackOption> =
    withContext(Dispatchers.IO) {
      val results = mutableListOf<VideoTrackOption>()

      // 1. Try InnerTube direct player clients (VISIONOS first, then TVHTML5)
      val clients =
        listOf(
          YouTubeClient.VISIONOS,
          YouTubeClient.TVHTML5,
          YouTubeClient.ANDROID_VR_1_65_10,
        )

      for (client in clients) {
        try {
          val response = YouTube.player(videoId = videoId, client = client).getOrNull()
          val streamingData = response?.streamingData ?: continue

          val bestAudio =
            streamingData.adaptiveFormats
              .filter { it.mimeType.startsWith("audio/") && !it.url.isNullOrBlank() }
              .maxByOrNull { it.bitrate ?: 0 }
              ?.url

          // Muxed formats (audio + video combined)
          for (f in streamingData.formats.orEmpty()) {
            val url = f.url ?: continue
            val h = f.height ?: continue
            if (h >= 144) {
              results.add(
                VideoTrackOption(
                  label = "${h}p",
                  height = h,
                  videoUrl = url,
                  audioUrl = null,
                  isMuxed = true,
                ),
              )
            }
          }

          // Adaptive video formats (1080p, 720p, 480p, 360p, etc.)
          for (f in
            streamingData.adaptiveFormats.filter {
              (it.width != null || it.mimeType.startsWith("video/")) && !it.url.isNullOrBlank()
            }) {
            val url = f.url ?: continue
            val h = f.height ?: continue
            if (h >= 144) {
              results.add(
                VideoTrackOption(
                  label = "${h}p",
                  height = h,
                  videoUrl = url,
                  audioUrl = bestAudio,
                  isMuxed = false,
                ),
              )
            }
          }

          if (results.any { it.height >= 720 && (it.isMuxed || !it.audioUrl.isNullOrBlank()) }) {
            Timber.tag(TAG)
              .d("Resolved ${results.size} HD video streams via InnerTube ${client.clientName}")
            break
          }
        } catch (e: Exception) {
          Timber.tag(TAG).w(e, "InnerTube failed to resolve video tracks for $videoId")
        }
      }

      // 2. Fall back to NewPipe Extractor whenever HD (720p+) streams weren't resolved by InnerTube
      if (results.none { it.height >= 720 && (it.isMuxed || !it.audioUrl.isNullOrBlank()) }) {
        try {
          val npTracks = NewPipeExtractor.getVideoTracks(videoId)
          for (t in npTracks) {
            results.add(
              VideoTrackOption(
                label = t.label,
                height = t.height,
                videoUrl = t.videoUrl,
                audioUrl = t.audioUrl,
                isMuxed = t.isMuxed,
              ),
            )
          }
        } catch (e: Exception) {
          Timber.tag(TAG).w(e, "NewPipe failed to resolve video tracks for $videoId")
        }
      }

      // Deduplicate by resolution height (cap strictly at <= 1080p) and pick best stream
      val distinctTracks =
        results
          .filter { it.height in 144..1080 && (it.isMuxed || !it.audioUrl.isNullOrBlank()) }
          .groupBy { it.height }
          .mapNotNull { (_, tracks) ->
            // Prefer MP4/muxed if available, or first valid
            tracks.firstOrNull { it.videoUrl.contains("mp4", ignoreCase = true) && it.isMuxed }
              ?: tracks.firstOrNull { it.videoUrl.contains("mp4", ignoreCase = true) }
              ?: tracks.firstOrNull()
          }
          .sortedByDescending { it.height }

      distinctTracks
    }
}
