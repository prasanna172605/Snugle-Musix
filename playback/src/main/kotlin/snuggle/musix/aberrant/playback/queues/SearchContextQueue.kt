package snuggle.musix.aberrant.playback.queues

import androidx.media3.common.MediaItem
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.YTItem
import com.music.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_PODCAST_EPISODE
import snuggle.musix.aberrant.db.MusicDatabase
import snuggle.musix.aberrant.extensions.metadata
import snuggle.musix.aberrant.extensions.toMediaItem
import snuggle.musix.aberrant.models.MediaMetadata
import snuggle.musix.aberrant.models.toMediaMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Search results keep their original context even on later recommendation pages.
 * Existing radio metadata transport is reused, but no unmatched item is handed to playback.
 * The explicitly tapped seed is always retained; later candidates are opt-in by evidence.
 */
class SearchContextQueue(
  private val query: String,
  private val seed: MediaMetadata,
  private val candidates: List<MediaMetadata>,
  private val knownArtists: List<SearchContextPolicy.Credit>,
  private val radio: Queue,
  private val facts: suspend (MediaMetadata) -> SearchContextPolicy.Facts,
  private val albumCandidates: suspend () -> List<MediaMetadata> = { emptyList() },
) : Queue {
  override val preloadItem = seed
  override val sourceKey = "$SOURCE_PREFIX${seed.id}"
  private val seen = mutableSetOf<String>()
  private lateinit var intent: SearchContextPolicy.Intent
  private var stopped = true
  private var radioStarted = false

  private suspend fun accept(items: List<MediaItem>, fromSearchResults: Boolean = false, allowContextual: Boolean = false): List<MediaItem> {
    val accepted = mutableListOf<MediaItem>()
    for (item in items.take(MAX_PAGE_ITEMS)) {
      val metadata = item.metadata ?: continue
      if (metadata.id in seen) continue
      val evidence = facts(metadata)
      if (intent.accepts(evidence) || (allowContextual && intent.acceptsContextual(evidence, fromSearchResults))) {
        seen.add(metadata.id)
        accepted += item
      }
    }
    return accepted
  }

  override suspend fun getInitialStatus(): Queue.Status {
    stopped = false
    radioStarted = false
    seen.clear()
    seen.add(seed.id)
    intent = SearchContextPolicy.resolve(query, facts(seed), knownArtists)
    // Prefer verified matches but keep the exact search result candidates if the
    // catalog omitted facts. Explicit conflicts remain rejected.
    val visibleItems = candidates.map { it.toMediaItem() }
    val verified = accept(visibleItems, fromSearchResults = true)
    val visible = verified + accept(visibleItems, fromSearchResults = true, allowContextual = true)
    if (visible.isNotEmpty()) return Queue.Status(query, listOf(seed.toMediaItem()) + visible, 0)
    // A single top result often has no year/language in the search response. A
    // matching album can provide real catalog evidence without unrestricted radio.
    val albumMetadata = withTimeoutOrNull(4_000) {
      try {
        albumCandidates()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        emptyList()
      }
    }.orEmpty()
    intent = SearchContextPolicy.resolve(query, facts(seed), knownArtists)
    val album = accept(albumMetadata.map { it.toMediaItem() }, allowContextual = true)
    if (album.isNotEmpty()) return Queue.Status(query, listOf(seed.toMediaItem()) + album, 0)
    val fetched = try {
      initialRadio(allowContextual = true)
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      stopped = true
      return Queue.Status(query, listOf(seed.toMediaItem()) + visible, 0)
    }
    stopped = !radio.hasNextPage()
    // A one-song preload may not emit another transition until it finishes. Try a
    // bounded continuation here so a matching next song can already be queued.
    val additional = if (visible.isEmpty() && fetched.isEmpty() && hasNextPage()) nextPage() else emptyList()
    return Queue.Status(query, listOf(seed.toMediaItem()) + visible + fetched + additional, 0)
  }

  private suspend fun initialRadio(allowContextual: Boolean): List<MediaItem> {
    radioStarted = true
    val related = radio.getInitialStatus().items
    val strict = accept(related)
    return strict + if (allowContextual && strict.isEmpty()) accept(related, allowContextual = true) else emptyList()
  }

  override fun hasNextPage(): Boolean = ::intent.isInitialized && !stopped && (!radioStarted || radio.hasNextPage())

  override suspend fun nextPage(): List<MediaItem> {
    // Bounded search for a matching continuation; do not degrade to random recommendations.
    repeat(MAX_EMPTY_PAGES) {
      if (!hasNextPage()) return emptyList()
      val matches = try {
        if (!radioStarted) initialRadio(allowContextual = true) else {
          val related = radio.nextPage()
          val strict = accept(related)
          strict + if (strict.isEmpty()) accept(related, allowContextual = true) else emptyList()
        }
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        stopped = true
        return emptyList()
      }
      if (matches.isNotEmpty()) return matches
    }
    stopped = true
    return emptyList()
  }

  companion object {
    const val SOURCE_PREFIX = "search-context:"
    private const val MAX_PAGE_ITEMS = 60
    private const val MAX_EMPTY_PAGES = 2

    private suspend fun catalogFacts(
      metadata: MediaMetadata, database: MusicDatabase, albumYears: Map<String, Int>,
    ): SearchContextPolicy.Facts {
      val stored = try {
        database.getSongById(metadata.id)
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        null
      }
      // Do not use upload dates, search text, title numbers or listening dates as release years.
      val year = listOfNotNull(stored?.song?.year, stored?.album?.year,
        metadata.album?.id?.let(albumYears::get)).firstOrNull { it in 1900..2100 }
      return SearchContextPolicy.Facts(
        id = metadata.id,
        title = metadata.title,
        albumTitle = metadata.album?.title ?: stored?.album?.title,
        albumId = metadata.album?.id ?: stored?.album?.id,
        credits = (metadata.artists.map { SearchContextPolicy.Credit(it.id, it.name) } +
          stored?.artists.orEmpty().map { SearchContextPolicy.Credit(it.id, it.name) }).distinct(),
        releaseYear = year,
        isEpisode = metadata.musicVideoType == MUSIC_VIDEO_TYPE_PODCAST_EPISODE,
      )
    }

    fun fromSearch(
      query: String,
      seed: SongItem,
      visible: List<YTItem>,
      context: List<YTItem>,
      database: MusicDatabase,
    ): Queue {
      val metadata = seed.toMediaMetadata()
      val albumYears = (visible + context).filterIsInstance<AlbumItem>()
        .mapNotNull { album -> album.year?.let { album.id to it } }.toMap().toMutableMap()
      return SearchContextQueue(
        query = query,
        seed = metadata,
        candidates = (visible + context).filterIsInstance<SongItem>().distinctBy { it.id }.take(MAX_PAGE_ITEMS).map { it.toMediaMetadata() },
        knownArtists = (visible + context).filterIsInstance<ArtistItem>()
          .map { SearchContextPolicy.Credit(it.id, it.title) },
        radio = YouTubeQueue.radio(metadata),
        facts = { catalogFacts(it, database, albumYears) },
        albumCandidates = {
          val albumId = metadata.album?.id
          if (albumId.isNullOrBlank()) emptyList()
          else {
            val page = YouTube.album(albumId).getOrNull()
            page?.album?.year?.let { albumYears[albumId] = it }
            page?.songs.orEmpty().map { it.toMediaMetadata() }
          }
        },
      )
    }
  }
}

/** Applies to live and restored queues, without changing ordinary playlist/list behavior. */
fun Queue.keepsSearchContext(): Boolean = sourceKey?.startsWith(SearchContextQueue.SOURCE_PREFIX) == true
