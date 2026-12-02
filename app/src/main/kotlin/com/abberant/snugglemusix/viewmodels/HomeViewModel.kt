package com.abberant.snugglemusix.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abberant.snugglemusix.spotify.LoadSpotifyRecommendationsUseCase
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.Artist
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.BrowseEndpoint
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.models.YTItem
import com.music.innertube.models.filterExplicit
import com.music.innertube.models.filterPodcasts
import com.music.innertube.models.filterVideoSongs
import com.music.innertube.models.filterYoutubeShorts
import com.music.innertube.pages.ExplorePage
import com.music.innertube.pages.HomePage
import com.music.innertube.utils.completed
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.abberant.snugglemusix.R
import com.abberant.snugglemusix.constants.BlockedArtistsKey
import com.abberant.snugglemusix.constants.DislikedSongsKey
import com.abberant.snugglemusix.constants.HideExplicitKey
import com.abberant.snugglemusix.constants.HideVideoSongsKey
import com.abberant.snugglemusix.constants.HideYoutubeShortsKey
import com.abberant.snugglemusix.constants.InnerTubeCookieKey
import com.abberant.snugglemusix.constants.QuickPicks
import com.abberant.snugglemusix.constants.QuickPicksKey
import com.abberant.snugglemusix.constants.RecommendationSource
import com.abberant.snugglemusix.constants.RecommendationSourceKey
import com.abberant.snugglemusix.constants.ShowHomeCommunityKey
import com.abberant.snugglemusix.constants.ShowHomeHeroCarouselKey
import com.abberant.snugglemusix.constants.SongSortType
import com.abberant.snugglemusix.db.MusicDatabase
import com.abberant.snugglemusix.db.entities.Album
import com.abberant.snugglemusix.db.entities.LocalItem
import com.abberant.snugglemusix.db.entities.Song
import com.abberant.snugglemusix.db.entities.SpeedDialItem
import com.abberant.snugglemusix.extensions.filterVideoSongs
import com.abberant.snugglemusix.extensions.toEnum
import com.abberant.snugglemusix.models.SimilarRecommendation
import com.abberant.snugglemusix.personalization.MusicLanguage
import com.abberant.snugglemusix.personalization.MusicLanguageClassifier
import com.abberant.snugglemusix.personalization.RecommendationScorer
import com.abberant.snugglemusix.personalization.RegionProfile
import com.abberant.snugglemusix.personalization.RegionalPreferenceManager
import com.abberant.snugglemusix.personalization.TasteProfile
import com.abberant.snugglemusix.personalization.TasteProfileEngine
import com.abberant.snugglemusix.utils.PodcastProgress
import com.abberant.snugglemusix.utils.SyncUtils
import com.abberant.snugglemusix.utils.dataStore
import com.abberant.snugglemusix.utils.filterQuickPickSongs
import com.abberant.snugglemusix.utils.get
import com.abberant.snugglemusix.utils.reportException
import com.abberant.snugglemusix.utils.selectHeroCarouselSongs
import com.abberant.snugglemusix.utils.toCarouselSong
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull

data class DailyDiscoverItem(
  val seed: Song,
  val recommendation: YTItem,
  val relatedEndpoint: BrowseEndpoint?,
)

data class CommunityPlaylistItem(val playlist: PlaylistItem, val songs: List<SongItem>)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel
@Inject
constructor(
  @ApplicationContext val context: Context,
  val database: MusicDatabase,
  val syncUtils: SyncUtils,
  val loadSpotifyRecommendationsUseCase: LoadSpotifyRecommendationsUseCase,
  val regionalPreferenceManager: RegionalPreferenceManager,
  val tasteProfileEngine: TasteProfileEngine,
  val recommendationScorer: RecommendationScorer,
) : ViewModel() {
  val isRefreshing = MutableStateFlow(false)
  val isLoading = MutableStateFlow(false)
  val isRandomizing = MutableStateFlow(false)

  private val quickPicksEnum =
    context.dataStore.data
      .map {
        (try {
            it[QuickPicksKey]
          } catch (e: Exception) {
            null
          })
          .toEnum(QuickPicks.QUICK_PICKS)
      }
      .distinctUntilChanged()

  private val quickPicksSource = MutableStateFlow<List<Song>?>(null)
  val dailyDiscover = MutableStateFlow<List<DailyDiscoverItem>?>(null)
  val forgottenFavorites = MutableStateFlow<List<Song>?>(null)
  val keepListening = MutableStateFlow<List<LocalItem>?>(null)
  val similarRecommendations = MutableStateFlow<List<SimilarRecommendation>?>(null)
  val accountPlaylists = MutableStateFlow<List<PlaylistItem>?>(null)
  val homePage = MutableStateFlow<HomePage?>(null)
  val explorePage = MutableStateFlow<ExplorePage?>(null)
  val communityPlaylists = MutableStateFlow<List<CommunityPlaylistItem>?>(null)
  val selectedChip = MutableStateFlow<HomePage.Chip?>(null)
  private val previousHomePage = MutableStateFlow<HomePage?>(null)

  private val carouselAccountSongs = MutableStateFlow<List<SongItem>>(emptyList())
  private val accountPlaylistMutex = Mutex()
  private val carouselRadioSongs = MutableStateFlow<List<SongItem>>(emptyList())
  private val carouselShuffleSeed = MutableStateFlow(Random.nextInt())
  private val carouselLibrary =
    combine(database.carouselLibrarySongs(), carouselAccountSongs, carouselShuffleSeed) {
      local,
      account,
      seed ->
      local.map { it.toCarouselSong() }.shuffled(Random(seed)) to account.shuffled(Random(seed))
    }
  private val carouselFilters =
    combine(context.dataStore.data, database.hiddenFromQuickPicksSongIds()) { preferences, hidden ->
      preferences to hidden.toSet()
    }
  val quickPicks: StateFlow<List<Song>?> =
    combine(quickPicksSource, carouselFilters) { songs, filters ->
        val (preferences, hidden) = filters
        val disliked =
          preferences[DislikedSongsKey].orEmpty().map { it.substringBefore("||") }.toSet()
        songs?.let {
          filterQuickPickSongs(
            it,
            hidden + disliked,
            preferences[BlockedArtistsKey].orEmpty(),
            preferences[HideExplicitKey] ?: true,
            preferences[HideVideoSongsKey] ?: false,
          )
        }
      }
      .stateIn(viewModelScope, SharingStarted.Eagerly, null)
  private val carouselRecommendations =
    combine(carouselRadioSongs, similarRecommendations, dailyDiscover, homePage) {
      radio,
      similar,
      discover,
      home ->
      (radio +
          similar.orEmpty().flatMap { it.items }.filterIsInstance<SongItem>() +
          discover.orEmpty().mapNotNull { it.recommendation as? SongItem } +
          home?.sections.orEmpty().flatMap { it.items }.filterIsInstance<SongItem>())
        .distinctBy { it.id }
    }

  val heroSongs: StateFlow<List<SongItem>> =
    combine(
        database.recentlyPlayedSongs(),
        carouselLibrary,
        carouselRecommendations,
        carouselFilters,
      ) { recent, library, recommendations, filters ->
        val (preferences, hidden) = filters
        val disliked =
          preferences[DislikedSongsKey].orEmpty().map { it.substringBefore("||") }.toSet()
        selectHeroCarouselSongs(
          recentlyPlayed = recent.map { it.toCarouselSong() },
          library = library.first,
          account = library.second,
          excludedSongIds = hidden + disliked,
          blockedArtists = preferences[BlockedArtistsKey] ?: emptySet(),
          recommendations = recommendations,
          hideExplicit = preferences[HideExplicitKey] ?: true,
          hideVideoSongs = preferences[HideVideoSongsKey] ?: false,
        )
      }
      .flowOn(Dispatchers.IO)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val aiRecommendedPlaylist =
    database
      .playlistsByNameAsc()
      .map { playlists -> playlists.find { it.playlist.name == "From your taste by Snuggle Musix" } }
      .flatMapLatest { playlist ->
        if (playlist != null && playlist.songCount > 0) {
          database.playlistSongs(playlist.playlist.id).map { playlistSongs ->
            playlist to playlistSongs.map { it.song }
          }
        } else {
          flowOf(null)
        }
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, null)

  val allLocalItems = MutableStateFlow<List<LocalItem>>(emptyList())
  val allYtItems = MutableStateFlow<List<YTItem>>(emptyList())

  val speedDialItems: StateFlow<List<YTItem>> =
    combine(database.speedDialDao.getAll(), keepListening, quickPicks) {
        pinned,
        keepListening,
        quick ->
        val pinnedItems = pinned.map { it.toYTItem() }
        val filled = pinnedItems.toMutableList()
        val targetSize = 27

        if (filled.size < targetSize) {

          keepListening?.let { k ->
            val needed = targetSize - filled.size
            val available =
              k.filter { item -> filled.none { p -> p.id == item.id } }
                .mapNotNull { item ->
                  when (item) {
                    is Song ->
                      SongItem(
                        id = item.id,
                        title = item.title,
                        artists = item.artists.map { Artist(name = it.name, id = it.id) },
                        thumbnail = item.thumbnailUrl ?: "",
                        explicit = false,
                      )
                    is Album ->
                      AlbumItem(
                        browseId = item.id,
                        playlistId = item.album.playlistId ?: "",
                        title = item.title,
                        artists = item.artists.map { Artist(name = it.name, id = it.id) },
                        year = item.album.year,
                        thumbnail = item.thumbnailUrl ?: "",
                      )
                    else -> null
                  }
                }
            filled.addAll(available.take(needed))
          }
        }

        if (filled.size < targetSize) {

          quick?.let { q ->
            val needed = targetSize - filled.size
            val available =
              q.filter { song -> filled.none { p -> p.id == song.id } }
                .map { song ->
                  SongItem(
                    id = song.id,
                    title = song.title,
                    artists = song.artists.map { Artist(name = it.name, id = it.id) },
                    thumbnail = song.thumbnailUrl ?: "",
                    explicit = false,
                  )
                }
            filled.addAll(available.take(needed))
          }
        }

        filled.take(targetSize)
      }
      .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  suspend fun getRandomItem(): YTItem? {
    try {
      isRandomizing.value = true

      kotlinx.coroutines.delay(1000)

      val userSongs = mutableListOf<YTItem>()
      val otherSources = mutableListOf<YTItem>()

      quickPicks.value?.let { songs ->
        userSongs.addAll(
          songs.map { song ->
            SongItem(
              id = song.id,
              title = song.title,
              artists = song.artists.map { Artist(name = it.name, id = it.id) },
              thumbnail = song.thumbnailUrl ?: "",
              explicit = false,
            )
          },
        )
      }

      keepListening.value?.let { items ->
        items.forEach { item ->
          when (item) {
            is Song ->
              userSongs.add(
                SongItem(
                  id = item.id,
                  title = item.title,
                  artists = item.artists.map { Artist(name = it.name, id = it.id) },
                  thumbnail = item.thumbnailUrl ?: "",
                  explicit = false,
                ),
              )
            is Album ->
              otherSources.add(
                AlbumItem(
                  browseId = item.id,
                  playlistId = item.album.playlistId ?: "",
                  title = item.title,
                  artists = item.artists.map { Artist(name = it.name, id = it.id) },
                  year = item.album.year,
                  thumbnail = item.thumbnailUrl ?: "",
                ),
              )
            else -> {}
          }
        }
      }

      otherSources.addAll(allYtItems.value)

      val item =
        if (userSongs.isNotEmpty() && (otherSources.isEmpty() || Random.nextFloat() < 0.8f)) {
          userSongs.distinctBy { it.id }.shuffled().firstOrNull()
        } else {
          otherSources.distinctBy { it.id }.shuffled().firstOrNull()
        } ?: userSongs.firstOrNull() ?: otherSources.firstOrNull()

      return item
    } finally {
      isRandomizing.value = false
    }
  }

  val accountName = MutableStateFlow("Guest")

  /**
   * YouTube Music's "Listen again", recognized in any language by the account's name it carries
   * above its title. It is left out of Home: it mostly held podcast episodes, which Home keeps
   * apart, so it showed one or two songs.
   */
  private fun isListenAgain(section: com.music.innertube.pages.HomePage.Section): Boolean {
    val label = section.label?.trim().orEmpty()
    if (label.isEmpty()) return false
    val name = context.dataStore.get(com.abberant.snugglemusix.constants.AccountNameKey, "").trim()
    return name.isNotEmpty() && label.equals(name, ignoreCase = true)
  }

  val accountImageUrl = MutableStateFlow<String?>(null)

  fun togglePin(item: YTItem) {
    viewModelScope.launch(Dispatchers.IO) {
      val speedDialItem = SpeedDialItem.fromYTItem(item)
      val isPinned = database.speedDialDao.isPinned(speedDialItem.id).first()
      if (isPinned) {
        database.speedDialDao.delete(speedDialItem.id)
      } else {
        database.speedDialDao.insert(speedDialItem)
      }
    }
  }

  private suspend fun resolveUserContext(): Triple<RegionProfile, TasteProfile, Boolean> {
    val regionProfile = regionalPreferenceManager.getActiveRegion()
    val tasteProfile = tasteProfileEngine.computeTasteProfile()
    val recentCount = database.recentlyPlayedSongs().first().size
    val isColdStart = recentCount < 10 && tasteProfile.totalPlays < 10
    return Triple(regionProfile, tasteProfile, isColdStart)
  }

  private fun resolveAllowedLanguages(
    regionProfile: RegionProfile,
    tasteProfile: TasteProfile,
    isColdStart: Boolean,
  ): Set<MusicLanguage> {
    if (isColdStart) {
      if (regionProfile == RegionProfile.GLOBAL) {
        return setOf(MusicLanguage.ENGLISH, MusicLanguage.GLOBAL)
      }
      val primary =
        regionProfile.primaryLanguages.filterValues { it >= 0.50f }.keys
      return primary.ifEmpty {
        setOfNotNull(MusicLanguage.fromNameOrNull(regionProfile.languageDisplayName))
          .ifEmpty { setOf(MusicLanguage.TAMIL) }
      }
    }

    val regionalAffinities =
      tasteProfile.languageAffinities.filterKeys {
        it != MusicLanguage.GLOBAL && it != MusicLanguage.ENGLISH
      }
    val topRegional = regionalAffinities.maxByOrNull { it.value }
    val selected =
      regionalAffinities.filterValues { it >= 0.15f }.keys.toMutableSet()

    val englishAffinity = tasteProfile.languageAffinities[MusicLanguage.ENGLISH] ?: 0f
    // Include English only if the listener genuinely consumes mostly English or Global is selected
    if (
      regionProfile == RegionProfile.GLOBAL ||
        (englishAffinity >= 0.55f && (topRegional == null || topRegional.value < 0.45f))
    ) {
      selected.add(MusicLanguage.ENGLISH)
    }

    if (selected.isEmpty()) {
      if (topRegional != null && topRegional.value > 0f) {
        selected.add(topRegional.key)
      } else if (regionProfile == RegionProfile.GLOBAL || englishAffinity >= 0.50f) {
        selected.add(MusicLanguage.ENGLISH)
      } else {
        selected.addAll(regionProfile.primaryLanguages.filterValues { it >= 0.50f }.keys)
      }
    }

    return selected.ifEmpty { setOf(MusicLanguage.TAMIL) }
  }

  private fun isDisallowedCrossLanguageText(
    combinedLower: String,
    allowedLanguages: Set<MusicLanguage>,
  ): Boolean {
    if (MusicLanguage.HINDI !in allowedLanguages) {
      val hindiMarkers =
        listOf(
          "bollywood",
          "hindi",
          "desi hits",
          "old is gold",
          "indipop",
          "bhojpuri",
          "arijit singh",
          "pritam",
          "badshah",
          "neha kakkar",
          "jubin nautiyal",
          "vishal mishra",
          "t-series",
          "tseries",
          "zee music",
          "tips official",
          "sonu nigam",
          "udit narayan",
          "alka yagnik",
          "lata mangeshkar",
          "kishore kumar",
        )
      if (hindiMarkers.any { combinedLower.contains(it) }) return true
    }
    if (MusicLanguage.PUNJABI !in allowedLanguages) {
      val punjabiMarkers =
        listOf("punjabi", "diljit dosanjh", "karan aujla", "sidhu moose", "ap dhillon", "b praak")
      if (punjabiMarkers.any { combinedLower.contains(it) }) return true
    }
    if (MusicLanguage.ENGLISH !in allowedLanguages) {
      val englishMarkers =
        listOf(
          "english",
          "pop hits",
          "global top",
          "billboard",
          "dancing on your own",
          "trending community",
          "rap caviar",
          "taylor swift",
          "sabrina carpenter",
          "billie eilish",
          "drake",
          "ed sheeran",
          "coldplay",
          "the weeknd",
          "ariana grande",
          "dua lipa",
          "post malone",
          "eminem",
          "bruno mars",
          "hip hop",
          "chill hits",
          "workout hits",
          "today's top hits",
        )
      if (englishMarkers.any { combinedLower.contains(it) }) return true
    }
    return false
  }

  private fun matchesUserTopArtist(item: YTItem, tasteProfile: TasteProfile): Boolean {
    if (tasteProfile.topArtistNames.isEmpty()) return false
    val names =
      when (item) {
        is SongItem -> item.artists.map { it.name.lowercase() }
        is AlbumItem -> item.artists?.map { it.name.lowercase() }.orEmpty()
        is ArtistItem -> listOf(item.title.lowercase())
        is PlaylistItem -> listOfNotNull(item.author?.name?.lowercase())
      }
    return names.any { name ->
      tasteProfile.topArtistNames.any { top -> name.contains(top) || top.contains(name) }
    }
  }

  private fun passesLanguageGate(
    item: YTItem,
    allowedLanguages: Set<MusicLanguage>,
    tasteProfile: TasteProfile,
    regionProfile: RegionProfile,
    fromTargetedQuery: Boolean,
  ): Boolean {
    val combinedLower =
      when (item) {
        is SongItem -> "${item.title} ${item.artists.joinToString(" ") { it.name }}"
        is AlbumItem -> "${item.title} ${item.artists?.joinToString(" ") { it.name }.orEmpty()}"
        is ArtistItem -> item.title
        is PlaylistItem -> "${item.title} ${item.author?.name.orEmpty()}"
      }.lowercase()

    val isTopArtist = matchesUserTopArtist(item, tasteProfile)
    if (!isTopArtist && isDisallowedCrossLanguageText(combinedLower, allowedLanguages)) {
      return false
    }

    val detected = MusicLanguageClassifier.classify(item)
    if (detected != MusicLanguage.GLOBAL && detected != MusicLanguage.ENGLISH) {
      return detected in allowedLanguages || isTopArtist
    }

    // Detected == ENGLISH (also the Latin-script fallback in MusicLanguageClassifier)
    if (MusicLanguage.ENGLISH in allowedLanguages || isTopArtist) {
      return true
    }

    if (fromTargetedQuery) {
      if (item is PlaylistItem) {
        val langKeywords =
          allowedLanguages.flatMap { it.searchKeywords + listOf(it.displayName.lowercase()) }
        val regionalTag = regionProfile.languageDisplayName.lowercase()
        val hasLangSignal =
          combinedLower.contains(regionalTag) || langKeywords.any { combinedLower.contains(it) }
        return hasLangSignal
      }
      return true
    }

    return false
  }

  private fun <T : YTItem> List<T>.filterForUser(
    hideExplicit: Boolean,
    hideVideoSongs: Boolean,
    hideYoutubeShorts: Boolean,
    allowedLanguages: Set<MusicLanguage>,
    tasteProfile: TasteProfile,
    regionProfile: RegionProfile,
    fromTargetedQuery: Boolean,
  ): List<T> =
    this.filterPodcasts()
      .filterExplicit(hideExplicit)
      .filterVideoSongs(hideVideoSongs)
      .filterYoutubeShorts(hideYoutubeShorts)
      .filter {
        passesLanguageGate(
          item = it,
          allowedLanguages = allowedLanguages,
          tasteProfile = tasteProfile,
          regionProfile = regionProfile,
          fromTargetedQuery = fromTargetedQuery,
        )
      }

  private suspend fun getDailyDiscover(
    precomputedContext: Triple<RegionProfile, TasteProfile, Boolean>? = null,
    precomputedLanguages: Set<MusicLanguage>? = null,
  ) {
    val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
    val likedSongs = database.likedSongsByCreateDateAsc().first()
    if (likedSongs.isEmpty()) {
      dailyDiscover.value = emptyList()
      return
    }
    val (regionProfile, tasteProfile, isColdStart) = precomputedContext ?: resolveUserContext()
    val allowedLanguages =
      precomputedLanguages ?: resolveAllowedLanguages(regionProfile, tasteProfile, isColdStart)

    val languageFilteredSeeds =
      likedSongs.filter { song ->
        val lang = MusicLanguageClassifier.classify(song)
        lang == MusicLanguage.GLOBAL ||
          lang == MusicLanguage.ENGLISH ||
          lang in allowedLanguages
      }
    val seeds = (languageFilteredSeeds.ifEmpty { likedSongs }).shuffled().distinctBy { it.id }.take(5)

    val items = java.util.Collections.synchronizedList(mutableListOf<DailyDiscoverItem>())

    kotlinx.coroutines.coroutineScope {
      seeds
        .map { seed ->
          launch(Dispatchers.IO) {
            val endpoint =
              YouTube.next(WatchEndpoint(videoId = seed.id)).getOrNull()?.relatedEndpoint
            if (endpoint != null) {
              YouTube.related(endpoint).onSuccess { page ->
                val recommendations =
                  page.songs
                    .filter { item ->
                      if (hideVideoSongs && item.isVideoSong) return@filter false
                      if (item.explicit) return@filter false
                      passesLanguageGate(
                        item = item,
                        allowedLanguages = allowedLanguages,
                        tasteProfile = tasteProfile,
                        regionProfile = regionProfile,
                        fromTargetedQuery = true,
                      )
                    }
                    .shuffled()

                val recommendation = recommendations.firstOrNull { rec -> rec.id != seed.id }

                if (recommendation != null) {
                  items.add(
                    DailyDiscoverItem(
                      seed = seed,
                      recommendation = recommendation,
                      relatedEndpoint = endpoint,
                    ),
                  )
                }
              }
            }
          }
        }
        .forEach { it.join() }
    }

    dailyDiscover.value = items.toList().distinctBy { it.recommendation.id }.shuffled()
  }

  private suspend fun getQuickPicks() {
    val preferences = context.dataStore.data.first()
    val hideVideoSongs = preferences[HideVideoSongsKey] ?: false
    val hidden = database.hiddenFromQuickPicksSongIds().first().toSet()
    fun List<Song>.eligible() =
      filterQuickPickSongs(
        this,
        hidden,
        preferences[BlockedArtistsKey].orEmpty(),
        preferences[HideExplicitKey] ?: true,
        hideVideoSongs,
      )
    when (quickPicksEnum.first()) {
      QuickPicks.QUICK_PICKS -> {
        val relatedSongs = database.quickPicks().first().eligible()
        val forgotten = database.forgottenFavorites().first().eligible().take(8)

        val recentSong = database.events().first().firstOrNull()?.song
        val ytSimilarSongs = mutableListOf<Song>()

        if (recentSong != null) {
          val endpoint =
            YouTube.next(WatchEndpoint(videoId = recentSong.id)).getOrNull()?.relatedEndpoint
          if (endpoint != null) {
            YouTube.related(endpoint).onSuccess { page ->
              page.songs.take(10).forEach { ytSong ->
                database.song(ytSong.id).first()?.let { localSong ->
                  if (!hideVideoSongs || !localSong.song.isVideo) {
                    ytSimilarSongs.add(localSong)
                  }
                }
              }
            }
          }
        }

        val combined = (relatedSongs + forgotten + ytSimilarSongs).eligible().shuffled().take(20)

        quickPicksSource.value =
          combined
            .ifEmpty { relatedSongs.shuffled().take(20) }
            .ifEmpty {
              database.songs(SongSortType.CREATE_DATE, true).first().eligible().shuffled().take(20)
            }
      }
      QuickPicks.LAST_LISTEN -> {
        val song = database.events().first().firstOrNull()?.song
        if (song != null && database.hasRelatedSongs(song.id)) {
          quickPicksSource.value =
            database.getRelatedSongs(song.id).first().eligible().shuffled().take(20)
        } else {
          val fallbackSongs = database.quickPicks().first().eligible()
          quickPicksSource.value =
            fallbackSongs.shuffled().take(20).ifEmpty {
              database.songs(SongSortType.CREATE_DATE, true).first().eligible().shuffled().take(20)
            }
        }
      }
    }
  }

  private suspend fun getCommunityPlaylists(
    precomputedContext: Triple<RegionProfile, TasteProfile, Boolean>? = null,
    precomputedLanguages: Set<MusicLanguage>? = null,
  ) {
    val (regionProfile, tasteProfile, isColdStart) = precomputedContext ?: resolveUserContext()
    val allowedLanguages =
      precomputedLanguages ?: resolveAllowedLanguages(regionProfile, tasteProfile, isColdStart)
    val fromTimeStamp = System.currentTimeMillis() - 86400000L * 7 * 4
    val artistSeeds =
      database
        .mostPlayedArtists(fromTimeStamp, limit = 10)
        .first()
        .filter { it.artist.isYouTubeArtist }
        .shuffled()
        .take(3)
    val songSeeds = database.mostPlayedSongs(fromTimeStamp, limit = 5).first().shuffled().take(2)

    val candidatePlaylists = java.util.Collections.synchronizedList(mutableListOf<PlaylistItem>())

    kotlinx.coroutines.coroutineScope {
      artistSeeds.map { seed ->
        launch(Dispatchers.IO) {
          YouTube.artist(seed.id).onSuccess { page ->
            page.sections.forEach { section ->
              section.items.filterIsInstance<PlaylistItem>().forEach { playlist ->
                if (
                  playlist.author?.name != "YouTube Music" &&
                    playlist.author?.name != "YouTube" &&
                    playlist.author?.name != "Playlist" &&
                    playlist.author?.name != seed.artist.name &&
                    !playlist.id.startsWith("RD") &&
                    !playlist.id.startsWith("OLAK") &&
                    passesLanguageGate(
                      item = playlist,
                      allowedLanguages = allowedLanguages,
                      tasteProfile = tasteProfile,
                      regionProfile = regionProfile,
                      fromTargetedQuery = true,
                    )
                ) {
                  candidatePlaylists.add(playlist)
                }
              }
            }
          }
        }
      }

      songSeeds.map { seed ->
        launch(Dispatchers.IO) {
          val endpoint = YouTube.next(WatchEndpoint(videoId = seed.id)).getOrNull()?.relatedEndpoint
          if (endpoint != null) {
            YouTube.related(endpoint).onSuccess { page ->
              page.playlists.forEach { playlist ->
                if (
                  playlist.author?.name != "YouTube Music" &&
                    playlist.author?.name != "YouTube" &&
                    playlist.author?.name != "Playlist" &&
                    !playlist.id.startsWith("RD") &&
                    !playlist.id.startsWith("OLAK") &&
                    passesLanguageGate(
                      item = playlist,
                      allowedLanguages = allowedLanguages,
                      tasteProfile = tasteProfile,
                      regionProfile = regionProfile,
                      fromTargetedQuery = false,
                    )
                ) {
                  candidatePlaylists.add(playlist)
                }
              }
            }
          }
        }
      }
    }

    val uniqueCandidates = candidatePlaylists.distinctBy { it.id }.shuffled().take(5)

    val playlists = java.util.Collections.synchronizedList(mutableListOf<CommunityPlaylistItem>())

    kotlinx.coroutines.coroutineScope {
      uniqueCandidates
        .map { playlist ->
          launch(Dispatchers.IO) {
            YouTube.playlist(playlist.id).onSuccess { page ->
              val songs =
                page.songs
                  .filter {
                    passesLanguageGate(
                      item = it,
                      allowedLanguages = allowedLanguages,
                      tasteProfile = tasteProfile,
                      regionProfile = regionProfile,
                      fromTargetedQuery = true,
                    )
                  }
                  .take(10)
              if (songs.isNotEmpty()) {

                val songCountText = page.playlist.songCountText ?: playlist.songCountText
                val updatedPlaylist = playlist.copy(songCountText = songCountText)
                playlists.add(CommunityPlaylistItem(updatedPlaylist, songs))
              }
            }
          }
        }
        .forEach { it.join() }
    }

    communityPlaylists.value = playlists.shuffled()
  }

  private suspend fun loadLocalDataPhase() {
    val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)

    getQuickPicks()

    forgottenFavorites.value =
      database.forgottenFavorites().first().filterVideoSongs(hideVideoSongs).shuffled().take(20)

    val fromTimeStamp = System.currentTimeMillis() - 86400000L * 7 * 2
    val keepListeningSongs =
      database
        .mostPlayedSongs(fromTimeStamp, limit = 15, offset = 5)
        .first()
        .filterVideoSongs(hideVideoSongs)
        .shuffled()
        .take(10)
    val keepListeningAlbums =
      database
        .mostPlayedAlbums(fromTimeStamp, limit = 8, offset = 2)
        .first()
        .filter { it.album.thumbnailUrl != null }
        .shuffled()
        .take(5)
    val keepListeningArtists =
      database
        .mostPlayedArtists(fromTimeStamp)
        .first()
        .filter { it.artist.isYouTubeArtist && it.artist.thumbnailUrl != null }
        .shuffled()
        .take(5)
    keepListening.value =
      (keepListeningSongs + keepListeningAlbums + keepListeningArtists).shuffled()

    allLocalItems.value =
      (quickPicks.value.orEmpty() +
          forgottenFavorites.value.orEmpty() +
          keepListening.value.orEmpty())
        .filter { it is Song || it is Album }
  }

  private suspend fun loadSimilarRecommendations(
    precomputedContext: Triple<RegionProfile, TasteProfile, Boolean>? = null,
    precomputedLanguages: Set<MusicLanguage>? = null,
  ) {
    val hideExplicit = context.dataStore.get(HideExplicitKey, true)
    val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
    val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, true)
    val fromTimeStamp = System.currentTimeMillis() - 86400000L * 7 * 2

    val (regionProfile, tasteProfile, isColdStart) = precomputedContext ?: resolveUserContext()
    val allowedLanguages =
      precomputedLanguages ?: resolveAllowedLanguages(regionProfile, tasteProfile, isColdStart)

    val recommendationSource =
      context.dataStore.data.first()[RecommendationSourceKey].toEnum(RecommendationSource.YOUTUBE)

    if (recommendationSource == RecommendationSource.SPOTIFY) {
      val spotifyRecs =
        try {
          loadSpotifyRecommendationsUseCase(
            hideExplicit = hideExplicit,
            fromTimeStamp = fromTimeStamp,
          )
        } catch (e: Exception) {
          null
        }

      if (!spotifyRecs.isNullOrEmpty()) {
        similarRecommendations.value =
          spotifyRecs
            .mapNotNull { rec ->
              val filtered =
                rec.items.filterForUser(
                  hideExplicit = hideExplicit,
                  hideVideoSongs = hideVideoSongs,
                  hideYoutubeShorts = hideYoutubeShorts,
                  allowedLanguages = allowedLanguages,
                  tasteProfile = tasteProfile,
                  regionProfile = regionProfile,
                  fromTargetedQuery = false,
                )
              if (filtered.isEmpty()) null else rec.copy(items = filtered)
            }
            .shuffled()
        return
      }
    }

    coroutineScope {
      val artistDeferreds =
        database
          .mostPlayedArtists(fromTimeStamp, limit = 15)
          .first()
          .filter { it.artist.isYouTubeArtist }
          .shuffled()
          .take(4)
          .map { artist ->
            async(Dispatchers.IO) {
              val items = mutableListOf<YTItem>()
              YouTube.artist(artist.id).onSuccess { page ->
                page.sections.takeLast(3).forEach { section -> items += section.items }
              }
              SimilarRecommendation(
                title = artist,
                items =
                  items
                    .distinctBy { item -> item.id }
                    .filterForUser(
                      hideExplicit = hideExplicit,
                      hideVideoSongs = hideVideoSongs,
                      hideYoutubeShorts = hideYoutubeShorts,
                      allowedLanguages = allowedLanguages,
                      tasteProfile = tasteProfile,
                      regionProfile = regionProfile,
                      fromTargetedQuery = true,
                    )
                    .shuffled()
                    .take(12)
                    .ifEmpty {
                      return@async null
                    },
              )
            }
          }

      val songDeferreds =
        database
          .mostPlayedSongs(fromTimeStamp, limit = 15)
          .first()
          .filter { it.album != null }
          .shuffled()
          .take(3)
          .map { song ->
            async(Dispatchers.IO) {
              val endpoint =
                YouTube.next(WatchEndpoint(videoId = song.id)).getOrNull()?.relatedEndpoint
                  ?: return@async null
              val page = YouTube.related(endpoint).getOrNull() ?: return@async null
              SimilarRecommendation(
                title = song,
                items =
                  (page.songs.shuffled().take(10) +
                      page.albums.shuffled().take(5) +
                      page.artists.shuffled().take(3) +
                      page.playlists.shuffled().take(3))
                    .distinctBy { it.id }
                    .filterForUser(
                      hideExplicit = hideExplicit,
                      hideVideoSongs = hideVideoSongs,
                      hideYoutubeShorts = hideYoutubeShorts,
                      allowedLanguages = allowedLanguages,
                      tasteProfile = tasteProfile,
                      regionProfile = regionProfile,
                      fromTargetedQuery = true,
                    )
                    .shuffled()
                    .ifEmpty {
                      return@async null
                    },
              )
            }
          }

      val albumDeferreds =
        database
          .mostPlayedAlbums(fromTimeStamp, limit = 10)
          .first()
          .filter { it.album.thumbnailUrl != null }
          .shuffled()
          .take(2)
          .map { album ->
            async(Dispatchers.IO) {
              val items = mutableListOf<YTItem>()
              YouTube.album(album.id).onSuccess { page -> page.otherVersions.let { items += it } }
              album.artists.firstOrNull()?.id?.let { artistId ->
                YouTube.artist(artistId).onSuccess { page ->
                  page.sections.lastOrNull()?.items?.let { items += it }
                }
              }
              SimilarRecommendation(
                title = album,
                items =
                  items
                    .distinctBy { it.id }
                    .filterForUser(
                      hideExplicit = hideExplicit,
                      hideVideoSongs = hideVideoSongs,
                      hideYoutubeShorts = hideYoutubeShorts,
                      allowedLanguages = allowedLanguages,
                      tasteProfile = tasteProfile,
                      regionProfile = regionProfile,
                      fromTargetedQuery = true,
                    )
                    .shuffled()
                    .take(10)
                    .ifEmpty {
                      return@async null
                    },
              )
            }
          }

      val results = (artistDeferreds + songDeferreds + albumDeferreds).awaitAll()
      similarRecommendations.value = results.filterNotNull().shuffled()
    }
  }

  private fun topArtistsQueryFor(language: MusicLanguage, regionProfile: RegionProfile): String =
    when (language) {
      MusicLanguage.TAMIL -> "Kollywood Top Artists"
      MusicLanguage.MALAYALAM -> "Mollywood Top Artists"
      MusicLanguage.TELUGU -> "Tollywood Top Artists"
      MusicLanguage.KANNADA -> "Sandalwood Top Artists"
      MusicLanguage.HINDI -> "Bollywood Top Artists"
      MusicLanguage.ENGLISH ->
        if (regionProfile == RegionProfile.GLOBAL) "Global Top Pop Artists"
        else "Top English Artists"
      MusicLanguage.GLOBAL -> "Top Music Artists"
      else -> "${language.displayName} Top Artists"
    }

  private suspend fun fetchFilteredSearchSection(
    title: String,
    label: String?,
    query: String,
    filter: YouTube.SearchFilter,
    limit: Int,
    hideExplicit: Boolean,
    hideVideoSongs: Boolean,
    hideYoutubeShorts: Boolean,
    allowedLanguages: Set<MusicLanguage>,
    tasteProfile: TasteProfile,
    regionProfile: RegionProfile,
  ): HomePage.Section? {
    val result = YouTube.search(query, filter).getOrNull() ?: return null
    val filtered =
      result.items
        .distinctBy { it.id }
        .filterForUser(
          hideExplicit = hideExplicit,
          hideVideoSongs = if (filter == YouTube.SearchFilter.FILTER_VIDEO) false else hideVideoSongs,
          hideYoutubeShorts = hideYoutubeShorts,
          allowedLanguages = allowedLanguages,
          tasteProfile = tasteProfile,
          regionProfile = regionProfile,
          fromTargetedQuery = true,
        )
    if (filtered.isEmpty()) return null
    val ranked =
      recommendationScorer.rankAndDiversify(
        items = filtered,
        region = regionProfile,
        tasteProfile = tasteProfile,
      )
    return HomePage.Section(
      title = title,
      label = label,
      thumbnail = null,
      endpoint = null,
      items = ranked.take(limit),
    )
  }

  private suspend fun buildColdStartSections(
    regionProfile: RegionProfile,
    tasteProfile: TasteProfile,
    allowedLanguages: Set<MusicLanguage>,
    hideExplicit: Boolean,
    hideVideoSongs: Boolean,
    hideYoutubeShorts: Boolean,
  ): List<HomePage.Section> = coroutineScope {
    val langName = regionProfile.languageDisplayName
    val primaryLang =
      allowedLanguages.firstOrNull { it != MusicLanguage.GLOBAL }
        ?: MusicLanguage.fromNameOrNull(langName)
        ?: MusicLanguage.TAMIL

    val topSongsDeferred = async(Dispatchers.IO) {
      fetchFilteredSearchSection(
        title = "Top $langName Songs",
        label = regionProfile.displayName,
        query = "Latest $langName Hits",
        filter = YouTube.SearchFilter.FILTER_SONG,
        limit = 16,
        hideExplicit = hideExplicit,
        hideVideoSongs = hideVideoSongs,
        hideYoutubeShorts = hideYoutubeShorts,
        allowedLanguages = allowedLanguages,
        tasteProfile = tasteProfile,
        regionProfile = regionProfile,
      ) ?: fetchFilteredSearchSection(
        title = "Top $langName Songs",
        label = regionProfile.displayName,
        query = regionProfile.trendingStarterQuery,
        filter = YouTube.SearchFilter.FILTER_SONG,
        limit = 16,
        hideExplicit = hideExplicit,
        hideVideoSongs = hideVideoSongs,
        hideYoutubeShorts = hideYoutubeShorts,
        allowedLanguages = allowedLanguages,
        tasteProfile = tasteProfile,
        regionProfile = regionProfile,
      )
    }

    val melodyDeferred = async(Dispatchers.IO) {
      val query =
        if (regionProfile == RegionProfile.GLOBAL) "Today's Top Pop Hits"
        else "$langName Melody Hits"
      fetchFilteredSearchSection(
        title = if (regionProfile == RegionProfile.GLOBAL) "Today's Pop Hits" else "$langName Melody Hits",
        label = "Curated for You",
        query = query,
        filter = YouTube.SearchFilter.FILTER_SONG,
        limit = 16,
        hideExplicit = hideExplicit,
        hideVideoSongs = hideVideoSongs,
        hideYoutubeShorts = hideYoutubeShorts,
        allowedLanguages = allowedLanguages,
        tasteProfile = tasteProfile,
        regionProfile = regionProfile,
      )
    }

    val playlistsDeferred = async(Dispatchers.IO) {
      val plQuery = regionProfile.starterPlaylistQueries.firstOrNull() ?: "$langName Hits Playlist"
      fetchFilteredSearchSection(
        title = "Top $langName Playlists",
        label = null,
        query = plQuery,
        filter = YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST,
        limit = 12,
        hideExplicit = hideExplicit,
        hideVideoSongs = hideVideoSongs,
        hideYoutubeShorts = hideYoutubeShorts,
        allowedLanguages = allowedLanguages,
        tasteProfile = tasteProfile,
        regionProfile = regionProfile,
      )
    }

    val artistsDeferred = async(Dispatchers.IO) {
      fetchFilteredSearchSection(
        title = "$langName Top Artists",
        label = null,
        query = topArtistsQueryFor(primaryLang, regionProfile),
        filter = YouTube.SearchFilter.FILTER_ARTIST,
        limit = 12,
        hideExplicit = hideExplicit,
        hideVideoSongs = hideVideoSongs,
        hideYoutubeShorts = hideYoutubeShorts,
        allowedLanguages = allowedLanguages,
        tasteProfile = tasteProfile,
        regionProfile = regionProfile,
      )
    }

    val newReleasesDeferred = async(Dispatchers.IO) {
      fetchFilteredSearchSection(
        title = "$langName New Releases",
        label = null,
        query = "$langName New Releases",
        filter = YouTube.SearchFilter.FILTER_ALBUM,
        limit = 12,
        hideExplicit = hideExplicit,
        hideVideoSongs = hideVideoSongs,
        hideYoutubeShorts = hideYoutubeShorts,
        allowedLanguages = allowedLanguages,
        tasteProfile = tasteProfile,
        regionProfile = regionProfile,
      )
    }

    val videosDeferred =
      if (!hideVideoSongs) {
        async(Dispatchers.IO) {
          fetchFilteredSearchSection(
            title = "$langName Music Videos",
            label = null,
            query = "$langName Video Songs",
            filter = YouTube.SearchFilter.FILTER_VIDEO,
            limit = 12,
            hideExplicit = hideExplicit,
            hideVideoSongs = false,
            hideYoutubeShorts = hideYoutubeShorts,
            allowedLanguages = allowedLanguages,
            tasteProfile = tasteProfile,
            regionProfile = regionProfile,
          )
        }
      } else null

    listOfNotNull(
      topSongsDeferred.await(),
      playlistsDeferred.await(),
      artistsDeferred.await(),
      melodyDeferred.await(),
      newReleasesDeferred.await(),
      videosDeferred?.await(),
    )
  }

  private suspend fun buildHabitDrivenSections(
    regionProfile: RegionProfile,
    tasteProfile: TasteProfile,
    allowedLanguages: Set<MusicLanguage>,
    hideExplicit: Boolean,
    hideVideoSongs: Boolean,
    hideYoutubeShorts: Boolean,
  ): List<HomePage.Section> = coroutineScope {
    val dominantLang =
      allowedLanguages.firstOrNull { it != MusicLanguage.GLOBAL }
        ?: MusicLanguage.fromNameOrNull(regionProfile.languageDisplayName)
        ?: MusicLanguage.TAMIL
    val langName = dominantLang.displayName
    val fromTimeStamp = System.currentTimeMillis() - 86400000L * 30
    val topArtists =
      database.mostPlayedArtists(fromTimeStamp, limit = 8).first().ifEmpty {
        database.mostPlayedArtists(0L, limit = 8).first()
      }

    val artistMixDeferreds =
      topArtists.take(2).map { artist ->
        async(Dispatchers.IO) {
          val artistName = artist.artist.name
          fetchFilteredSearchSection(
            title = "More from $artistName",
            label = "Based on your listening",
            query = "$artistName $langName hits",
            filter = YouTube.SearchFilter.FILTER_SONG,
            limit = 16,
            hideExplicit = hideExplicit,
            hideVideoSongs = hideVideoSongs,
            hideYoutubeShorts = hideYoutubeShorts,
            allowedLanguages = allowedLanguages,
            tasteProfile = tasteProfile,
            regionProfile = regionProfile,
          )
        }
      }

    val topHitsDeferred = async(Dispatchers.IO) {
      fetchFilteredSearchSection(
        title = "$langName Hits For You",
        label = "Your ${langName} Mix",
        query = "Latest $langName Hits",
        filter = YouTube.SearchFilter.FILTER_SONG,
        limit = 16,
        hideExplicit = hideExplicit,
        hideVideoSongs = hideVideoSongs,
        hideYoutubeShorts = hideYoutubeShorts,
        allowedLanguages = allowedLanguages,
        tasteProfile = tasteProfile,
        regionProfile = regionProfile,
      )
    }

    val playlistsDeferred = async(Dispatchers.IO) {
      val artistHint = topArtists.firstOrNull()?.artist?.name
      val query =
        if (!artistHint.isNullOrBlank()) "$artistHint $langName playlist"
        else "Top $langName Hits Playlist"
      fetchFilteredSearchSection(
        title = "$langName Playlists For You",
        label = null,
        query = query,
        filter = YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST,
        limit = 12,
        hideExplicit = hideExplicit,
        hideVideoSongs = hideVideoSongs,
        hideYoutubeShorts = hideYoutubeShorts,
        allowedLanguages = allowedLanguages,
        tasteProfile = tasteProfile,
        regionProfile = regionProfile,
      )
    }

    val newReleasesDeferred = async(Dispatchers.IO) {
      fetchFilteredSearchSection(
        title = "$langName New Releases",
        label = null,
        query = "$langName New Releases",
        filter = YouTube.SearchFilter.FILTER_ALBUM,
        limit = 12,
        hideExplicit = hideExplicit,
        hideVideoSongs = hideVideoSongs,
        hideYoutubeShorts = hideYoutubeShorts,
        allowedLanguages = allowedLanguages,
        tasteProfile = tasteProfile,
        regionProfile = regionProfile,
      )
    }

    val artistsDeferred = async(Dispatchers.IO) {
      fetchFilteredSearchSection(
        title = "Popular $langName Artists",
        label = null,
        query = topArtistsQueryFor(dominantLang, regionProfile),
        filter = YouTube.SearchFilter.FILTER_ARTIST,
        limit = 12,
        hideExplicit = hideExplicit,
        hideVideoSongs = hideVideoSongs,
        hideYoutubeShorts = hideYoutubeShorts,
        allowedLanguages = allowedLanguages,
        tasteProfile = tasteProfile,
        regionProfile = regionProfile,
      )
    }

    val videosDeferred =
      if (!hideVideoSongs) {
        async(Dispatchers.IO) {
          fetchFilteredSearchSection(
            title = "$langName Video Songs",
            label = null,
            query = "$langName Video Songs",
            filter = YouTube.SearchFilter.FILTER_VIDEO,
            limit = 12,
            hideExplicit = hideExplicit,
            hideVideoSongs = false,
            hideYoutubeShorts = hideYoutubeShorts,
            allowedLanguages = allowedLanguages,
            tasteProfile = tasteProfile,
            regionProfile = regionProfile,
          )
        }
      } else null

    val built =
      artistMixDeferreds.mapNotNull { it.await() } +
        listOfNotNull(
          topHitsDeferred.await(),
          playlistsDeferred.await(),
          newReleasesDeferred.await(),
          artistsDeferred.await(),
          videosDeferred?.await(),
        )
    built.distinctBy { it.title }
  }

  private suspend fun loadNetworkDataPhase() {
    val hideExplicit = context.dataStore.get(HideExplicitKey, true)
    val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
    val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, true)
    val userContext = resolveUserContext()
    val (regionProfile, tasteProfile, isColdStart) = userContext
    val allowedLanguages = resolveAllowedLanguages(regionProfile, tasteProfile, isColdStart)

    coroutineScope {
      // Optional sections only cost network calls while they are turned on.
      if (context.dataStore.get(ShowHomeHeroCarouselKey, true)) {
        launch(Dispatchers.IO) { loadCarouselRadioSongs(userContext, allowedLanguages) }
      }
      launch(Dispatchers.IO) { getDailyDiscover(userContext, allowedLanguages) }
      if (context.dataStore.get(ShowHomeCommunityKey, false)) {
        launch(Dispatchers.IO) { getCommunityPlaylists(userContext, allowedLanguages) }
      }
      launch(Dispatchers.IO) { loadSimilarRecommendations(userContext, allowedLanguages) }
      launch(Dispatchers.IO) {
        // Strictly replace unfiltered YouTube.home() (GL=IN Hindi/English leaks) with
        // Region-First (Cold Start) -> Habit-Driven (Existing User) shelves gated by MusicLanguageClassifier.
        val sections =
          if (isColdStart) {
            buildColdStartSections(
              regionProfile = regionProfile,
              tasteProfile = tasteProfile,
              allowedLanguages = allowedLanguages,
              hideExplicit = hideExplicit,
              hideVideoSongs = hideVideoSongs,
              hideYoutubeShorts = hideYoutubeShorts,
            )
          } else {
            buildHabitDrivenSections(
              regionProfile = regionProfile,
              tasteProfile = tasteProfile,
              allowedLanguages = allowedLanguages,
              hideExplicit = hideExplicit,
              hideVideoSongs = hideVideoSongs,
              hideYoutubeShorts = hideYoutubeShorts,
            )
          }
        homePage.value = HomePage(chips = emptyList(), sections = sections, continuation = null)

        // Ensure Hero Carousel stays stocked with language-gated songs even if radio seeds were sparse
        if (carouselRadioSongs.value.isEmpty() && context.dataStore.get(ShowHomeHeroCarouselKey, true)) {
          val sectionSongs =
            sections
              .flatMap { it.items.filterIsInstance<SongItem>() }
              .filter {
                passesLanguageGate(
                  item = it,
                  allowedLanguages = allowedLanguages,
                  tasteProfile = tasteProfile,
                  regionProfile = regionProfile,
                  fromTargetedQuery = true,
                )
              }
              .distinctBy { it.id }
              .take(15)
          if (sectionSongs.isNotEmpty()) {
            carouselRadioSongs.value = sectionSongs
          }
        }
      }
      launch(Dispatchers.IO) {
        YouTube.explore()
          .onSuccess { page ->
            val gatedReleases =
              page.newReleaseAlbums.filterForUser(
                hideExplicit = hideExplicit,
                hideVideoSongs = hideVideoSongs,
                hideYoutubeShorts = hideYoutubeShorts,
                allowedLanguages = allowedLanguages,
                tasteProfile = tasteProfile,
                regionProfile = regionProfile,
                fromTargetedQuery = false,
              )
            explorePage.value = page.copy(newReleaseAlbums = gatedReleases)
          }
          .onFailure { reportException(it) }
      }
      if (YouTube.cookie != null) {
        launch(Dispatchers.IO) { loadAccountPlaylists() }
      }
    }

    allYtItems.value =
      similarRecommendations.value?.flatMap { it.items }.orEmpty() +
        homePage.value?.sections?.flatMap { it.items }.orEmpty()
  }

  private suspend fun load() {
    isLoading.value = true

    loadLocalDataPhase()

    loadNetworkDataPhase()

    isLoading.value = false
  }

  private val _isLoadingMore = MutableStateFlow(false)

  fun loadMoreYouTubeItems(continuation: String?) {
    // Unfiltered YouTube.home() continuations are disabled to prevent GL=IN Hindi/English leaks.
    if (continuation == null || _isLoadingMore.value) return
  }

  fun toggleChip(chip: HomePage.Chip?) {
    if (chip == null || chip == selectedChip.value && previousHomePage.value != null) {
      homePage.value = previousHomePage.value
      previousHomePage.value = null
      selectedChip.value = null
      return
    }

    if (selectedChip.value == null) {
      previousHomePage.value = homePage.value
    }

    viewModelScope.launch(Dispatchers.IO) { loadChip(chip) }
  }

  private suspend fun loadChip(chip: HomePage.Chip) {
    val hideExplicit = context.dataStore.get(HideExplicitKey, true)
    val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
    val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, true)
    val (regionProfile, tasteProfile, isColdStart) = resolveUserContext()
    val allowedLanguages = resolveAllowedLanguages(regionProfile, tasteProfile, isColdStart)
    val browseId = chip.endpoint?.browseId ?: "FEmusic_home"
    val nextSections =
      YouTube.home(browseId = browseId, params = chip.endpoint?.params).getOrNull() ?: return

    val isPodcastChip = chip.title.contains("podcast", ignoreCase = true)

    homePage.value =
      nextSections.copy(
        chips = homePage.value?.chips,
        sections =
          PodcastProgress.withoutContinueShelf(
              nextSections.sections,
              context.getString(R.string.continue_listening),
            )
            .filterNot { it.isStationListenTogether || isListenAgain(it) }
            .mapNotNull { section ->
              val filteredItems =
                section.items
                  .let { items ->
                    if (isPodcastChip) {
                      items.filter {
                        (it is SongItem && it.isPodcastEpisode) ||
                          (it is PlaylistItem && it.isPodcast)
                      }
                    } else {
                      items.filterForUser(
                        hideExplicit = hideExplicit,
                        hideVideoSongs = hideVideoSongs,
                        hideYoutubeShorts = hideYoutubeShorts,
                        allowedLanguages = allowedLanguages,
                        tasteProfile = tasteProfile,
                        regionProfile = regionProfile,
                        fromTargetedQuery = false,
                      )
                    }
                  }
              if (filteredItems.isEmpty()) null else section.copy(items = filteredItems)
            },
      )
    selectedChip.value = chip
  }

  private suspend fun loadAccountPlaylists() = accountPlaylistMutex.withLock {
    fetchAccountPlaylists()
  }

  private suspend fun fetchAccountPlaylists() {
    val cookie = YouTube.cookie ?: return
    val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, true)
    YouTube.library("FEmusic_liked_playlists")
      .completed()
      .onSuccess {
        if (YouTube.cookie != cookie) return@onSuccess
        accountPlaylists.value =
          it.items
            .filterIsInstance<PlaylistItem>()
            .filterNot { it.id == "SE" }
            .filterYoutubeShorts(hideYoutubeShorts)
      }
      .onFailure { reportException(it) }

    if (YouTube.cookie != cookie) return
    // The songs of the account's playlists only feed the featured carousel: with it off they
    // are not downloaded. Turning it on loads them (see the observer in init).
    if (!context.dataStore.get(ShowHomeHeroCarouselKey, true)) return
    val playlists = accountPlaylists.value.orEmpty()
    val semaphore = Semaphore(3)
    val songs = coroutineScope {
      val library = async {
        val result =
          withTimeoutOrNull(15000) {
              YouTube.library("FEmusic_liked_videos")
                .completed()
                .getOrNull()
                ?.items
                .orEmpty()
                .filterIsInstance<SongItem>()
            }
            .orEmpty()
        addCarouselAccountSongs(cookie, result)
        result
      }
      val playlistSongs =
        (listOf("LM") + playlists.map { it.id })
          .distinct()
          .filterNot { it == "SE" || (hideYoutubeShorts && it.startsWith("SS")) }
          .map { id ->
            async {
              semaphore.withPermit {
                var firstSongs = emptyList<SongItem>()
                withTimeoutOrNull(15000) {
                  val page = YouTube.playlist(id)
                  firstSongs = page.getOrNull()?.songs.orEmpty()
                  addCarouselAccountSongs(cookie, firstSongs)
                  val allSongs = page.completed().getOrNull()?.songs ?: firstSongs
                  addCarouselAccountSongs(cookie, allSongs)
                  allSongs
                } ?: firstSongs
              }
            }
          }
          .awaitAll()
      library.await() + playlistSongs.flatten()
    }
    if (YouTube.cookie == cookie) {
      carouselAccountSongs.update { current -> (current + songs).distinctBy { it.id } }
      if (
        carouselRadioSongs.value.isEmpty() &&
          songs.isNotEmpty() &&
          context.dataStore.get(ShowHomeHeroCarouselKey, true)
      ) {
        loadCarouselRadioSongs()
      }
    }
  }

  private fun addCarouselAccountSongs(cookie: String, songs: List<SongItem>) {
    if (YouTube.cookie == cookie) {
      carouselAccountSongs.update { current -> (current + songs).distinctBy { it.id } }
    }
  }

  private suspend fun loadCarouselRadioSongs(
    precomputedContext: Triple<RegionProfile, TasteProfile, Boolean>? = null,
    precomputedLanguages: Set<MusicLanguage>? = null,
  ) {
    val hideExplicit = context.dataStore.get(HideExplicitKey, true)
    val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
    val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, true)
    val (regionProfile, tasteProfile, isColdStart) = precomputedContext ?: resolveUserContext()
    val allowedLanguages =
      precomputedLanguages ?: resolveAllowedLanguages(regionProfile, tasteProfile, isColdStart)
    val disliked =
      context.dataStore.get(DislikedSongsKey, emptySet()).map { it.substringBefore("||") }.toSet()
    val seeds =
      selectHeroCarouselSongs(
        recentlyPlayed =
          database
            .recentlyPlayedSongs()
            .first()
            .filterNot { it.song.isLocal }
            .map { it.toCarouselSong() },
        library =
          database
            .carouselLibrarySongs()
            .first()
            .filterNot { it.song.isLocal }
            .map { it.toCarouselSong() },
        account = carouselAccountSongs.value,
        excludedSongIds = database.hiddenFromQuickPicksSongIds().first().toSet() + disliked,
        blockedArtists = context.dataStore.get(BlockedArtistsKey, emptySet()),
        recommendations = emptyList(),
        hideExplicit = hideExplicit,
        hideVideoSongs = hideVideoSongs,
        limit = 3,
      )
    if (seeds.isEmpty() || isColdStart) {
      val query =
        if (regionProfile == RegionProfile.GLOBAL) regionProfile.trendingStarterQuery
        else "Latest ${regionProfile.languageDisplayName} Hits"
      val regSongs =
        YouTube.search(query, YouTube.SearchFilter.FILTER_SONG)
          .getOrNull()
          ?.items
          ?.filterIsInstance<SongItem>()
          .orEmpty()
          .filterForUser(
            hideExplicit = hideExplicit,
            hideVideoSongs = hideVideoSongs,
            hideYoutubeShorts = hideYoutubeShorts,
            allowedLanguages = allowedLanguages,
            tasteProfile = tasteProfile,
            regionProfile = regionProfile,
            fromTargetedQuery = true,
          )
      if (regSongs.isNotEmpty()) {
        carouselRadioSongs.value = regSongs.distinctBy { it.id }.take(12)
        return
      }
    }
    carouselRadioSongs.value = coroutineScope {
      seeds
        .map { seed ->
          async {
            withTimeoutOrNull(15000) {
                val next = YouTube.next(WatchEndpoint(videoId = seed.id)).getOrNull()
                val related = next?.relatedEndpoint?.let { YouTube.related(it).getOrNull()?.songs }
                (related.orEmpty() + next?.items.orEmpty())
                  .filterNot { it.id == seed.id }
                  .filterForUser(
                    hideExplicit = hideExplicit,
                    hideVideoSongs = hideVideoSongs,
                    hideYoutubeShorts = hideYoutubeShorts,
                    allowedLanguages = allowedLanguages,
                    tasteProfile = tasteProfile,
                    regionProfile = regionProfile,
                    fromTargetedQuery = true,
                  )
              }
              .orEmpty()
          }
        }
        .awaitAll()
        .flatten()
        .distinctBy { it.id }
    }
  }

  fun refresh() {
    if (isRefreshing.value) return
    carouselShuffleSeed.value = Random.nextInt()
    viewModelScope.launch(Dispatchers.IO) {
      try {
        isRefreshing.value = true
        // load() rebuilds the main Home; a selected chip keeps showing its own page.
        val chip = selectedChip.value
        load()
        if (chip != null) {
          previousHomePage.value = homePage.value
          loadChip(chip)
        }
      } finally {
        isRefreshing.value = false
      }
    }
  }

  init {

    // The optional sections follow their settings at once: turned on, they load without a
    // refresh of Home; turned off, their data is dropped.
    viewModelScope.launch(Dispatchers.IO) {
      context.dataStore.data
        .map { it[ShowHomeCommunityKey] ?: false }
        .distinctUntilChanged()
        .drop(1)
        .collect { enabled ->
          if (enabled) getCommunityPlaylists() else communityPlaylists.value = null
        }
    }
    viewModelScope.launch(Dispatchers.IO) {
      context.dataStore.data
        .map { it[ShowHomeHeroCarouselKey] ?: true }
        .distinctUntilChanged()
        .drop(1)
        .collect { enabled ->
          if (enabled) {
            loadAccountPlaylists()
            loadCarouselRadioSongs()
          } else {
            carouselRadioSongs.value = emptyList()
          }
        }
    }

    viewModelScope.launch(Dispatchers.IO) {
      context.dataStore.data
        .map {
          (try {
            it[InnerTubeCookieKey]
          } catch (e: Exception) {
            null
          })
        }
        .distinctUntilChanged()
        .first()

      load()
    }

    viewModelScope.launch(Dispatchers.IO) {
      regionalPreferenceManager.selectedRegionFlow
        .drop(1)
        .collectLatest { refresh() }
    }

    viewModelScope.launch(Dispatchers.IO) { syncUtils.tryAutoSync() }

    viewModelScope.launch(Dispatchers.IO) {
      context.dataStore.data
        .map {
          (try {
            it[InnerTubeCookieKey]
          } catch (e: Exception) {
            null
          })
        }
        .distinctUntilChanged()
        .collectLatest { cookie ->
          carouselAccountSongs.value = emptyList()
          accountPlaylists.value = null
          if (!cookie.isNullOrEmpty()) {
            YouTube.cookie = cookie
            YouTube.accountInfo()
              .onSuccess { info ->
                accountName.value = info.name
                accountImageUrl.value = info.thumbnailUrl
              }
              .onFailure { reportException(it) }
            loadAccountPlaylists()
          } else {
            YouTube.cookie = null
            accountName.value = "Guest"
            accountImageUrl.value = null
          }
        }
    }

    viewModelScope.launch(Dispatchers.IO) {
      context.dataStore.data
        .map {
          (try {
            it[HideYoutubeShortsKey]
          } catch (e: Exception) {
            null
          }) ?: false
        }
        .distinctUntilChanged()
        .collect {
          if (YouTube.cookie != null && accountPlaylists.value != null) {
            loadAccountPlaylists()
          }
        }
    }
  }
}
