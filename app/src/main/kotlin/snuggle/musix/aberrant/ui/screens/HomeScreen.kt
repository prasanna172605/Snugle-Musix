package snuggle.musix.aberrant.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import snuggle.musix.aberrant.utils.hapticScrollEdge
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.models.YTItem
import com.music.innertube.utils.completed
import com.music.innertube.utils.parseCookieString
import snuggle.musix.aberrant.LocalDatabase
import snuggle.musix.aberrant.LocalPlayerAwareWindowInsets
import snuggle.musix.aberrant.LocalPlayerConnection
import snuggle.musix.aberrant.R
import snuggle.musix.aberrant.constants.GridItemSize
import snuggle.musix.aberrant.constants.GridItemsSizeKey
import snuggle.musix.aberrant.constants.GridThumbnailHeight
import snuggle.musix.aberrant.constants.InnerTubeCookieKey
import snuggle.musix.aberrant.constants.ListItemHeight
import snuggle.musix.aberrant.constants.ListThumbnailSize
import snuggle.musix.aberrant.constants.RandomizeHomeOrderKey
import snuggle.musix.aberrant.constants.ShowHomeCommunityKey
import snuggle.musix.aberrant.constants.ShowHomeHeroCarouselKey
import snuggle.musix.aberrant.constants.ShowHomeMoodAndGenresKey
import snuggle.musix.aberrant.constants.ShowSpeedDialKey
import snuggle.musix.aberrant.constants.SmallGridThumbnailHeight
import snuggle.musix.aberrant.constants.ThumbnailCornerRadius
import snuggle.musix.aberrant.db.entities.Album
import snuggle.musix.aberrant.db.entities.Artist
import snuggle.musix.aberrant.db.entities.LocalItem
import snuggle.musix.aberrant.db.entities.Playlist
import snuggle.musix.aberrant.db.entities.PlaylistEntity
import snuggle.musix.aberrant.db.entities.PlaylistSongMap
import snuggle.musix.aberrant.db.entities.Song
import snuggle.musix.aberrant.extensions.toMediaItem
import snuggle.musix.aberrant.models.toMediaMetadata
import snuggle.musix.aberrant.playback.queues.ListQueue
import snuggle.musix.aberrant.playback.queues.YouTubeQueue
import snuggle.musix.aberrant.ui.component.AlbumGridItem
import snuggle.musix.aberrant.ui.component.ArtistGridItem
import snuggle.musix.aberrant.ui.component.ChipsRow
import snuggle.musix.aberrant.ui.component.HomeShortcutTile
import snuggle.musix.aberrant.ui.component.LocalBottomSheetPageState
import snuggle.musix.aberrant.ui.component.LocalMenuState
import snuggle.musix.aberrant.ui.component.NavigationTitle
import snuggle.musix.aberrant.ui.component.NothingStatusPill
import snuggle.musix.aberrant.ui.component.PlaylistGridItem
import snuggle.musix.aberrant.ui.component.SongGridItem
import snuggle.musix.aberrant.ui.component.SongListItem
import snuggle.musix.aberrant.ui.component.LocalGlassEffectConfig
import snuggle.musix.aberrant.ui.component.YouTubeGridItem
import snuggle.musix.aberrant.ui.component.YouTubeListItem
import snuggle.musix.aberrant.ui.component.backdrop.backdrops.layerBackdrop
import snuggle.musix.aberrant.ui.component.backdrop.backdrops.rememberLayerBackdrop
import snuggle.musix.aberrant.ui.component.snuggleGlassSurface
import snuggle.musix.aberrant.ui.component.shimmer.GridItemPlaceHolder
import snuggle.musix.aberrant.ui.component.shimmer.ShimmerHost
import snuggle.musix.aberrant.ui.component.shimmer.TextPlaceholder
import snuggle.musix.aberrant.ui.menu.AlbumMenu
import snuggle.musix.aberrant.ui.menu.ArtistMenu
import snuggle.musix.aberrant.ui.menu.SongMenu
import snuggle.musix.aberrant.ui.menu.YouTubeAlbumMenu
import snuggle.musix.aberrant.ui.menu.YouTubeArtistMenu
import snuggle.musix.aberrant.ui.menu.YouTubePlaylistMenu
import snuggle.musix.aberrant.ui.menu.YouTubeSongMenu
import snuggle.musix.aberrant.ui.theme.NothingRed
import snuggle.musix.aberrant.ui.theme.NothingTextStyles
import snuggle.musix.aberrant.ui.theme.isNothingTheme
import snuggle.musix.aberrant.ui.theme.nothing
import snuggle.musix.aberrant.ui.utils.SnapLayoutInfoProvider
import snuggle.musix.aberrant.ui.utils.resize
import snuggle.musix.aberrant.utils.rememberEnumPreference
import snuggle.musix.aberrant.utils.rememberPreference
import snuggle.musix.aberrant.viewmodels.CommunityPlaylistItem
import snuggle.musix.aberrant.viewmodels.HomeViewModel
import kotlin.math.min
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun NavController.navigateToPlaylistItem(playlist: PlaylistItem) {
  when (val playlistId = playlist.id.removePrefix("VL")) {
    "LM" -> navigate("auto_playlist/liked")
    "SE" -> navigate("auto_playlist/downloaded")
    else -> navigate("online_playlist/$playlistId")
  }
}

private const val HomeShortcutCount = 8
private const val HomeSimilarSectionLimit = 2
/** Songs from which a section of songs shows as a list rather than covers. */
private const val HomeSongListMinSongs = 4

/** YouTube Music sections shown before the personal ones, as at the top of its own Home. */
private const val HomeLeadingYouTubeSections = 3

sealed class HomeSection(val id: String, val baseWeight: Int) {
  data object Shortcuts : HomeSection("shortcuts", 100)

  data object HeroCarousel : HomeSection("hero_carousel", 90)

  data object MadeForYou : HomeSection("made_for_you", 80)

  data object AccountPlaylists : HomeSection("account_playlists", 40)

  data object ForgottenFavorites : HomeSection("forgotten_favorites", 30)

  data object FromTheCommunity : HomeSection("from_the_community", 20)

  data class SimilarRecommendation(val index: Int) :
    HomeSection("similar_recommendation_$index", 10)

  data class HomePageSection(val index: Int) : HomeSection("home_page_section_$index", 10)

  data object MoodAndGenres : HomeSection("mood_and_genres", 5)
}

@Composable
fun CommunityPlaylistCard(
  item: CommunityPlaylistItem,
  onClick: () -> Unit,
  onSongClick: (SongItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val database = LocalDatabase.current
  val playerConnection = LocalPlayerConnection.current
  val scope = rememberCoroutineScope()
  val isNothing = MaterialTheme.isNothingTheme
  val tokens = MaterialTheme.nothing
  val isDark = if (isNothing) tokens.isDark else isSystemInDarkTheme()
  val containerColor =
    when {
      isNothing -> tokens.surface1
      isDark -> MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
      else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }

  val dbPlaylist by database.playlistByBrowseId(item.playlist.id).collectAsState(initial = null)
  val isBookmarked = dbPlaylist?.playlist?.bookmarkedAt != null

  Card(
    modifier = modifier.width(320.dp).height(420.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    shape = RoundedCornerShape(if (isNothing) tokens.cardRadius else 28.dp),
    border = if (isNothing) BorderStroke(1.dp, tokens.border) else null,
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    onClick = onClick,
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Box(modifier = Modifier.size(100.dp).clip(RoundedCornerShape(12.dp))) {
          Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.weight(1f)) {
              AsyncImage(
                model = item.songs.getOrNull(0)?.thumbnail?.resize(544, 544),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.weight(1f).fillMaxSize(),
              )
              AsyncImage(
                model = item.songs.getOrNull(1)?.thumbnail?.resize(544, 544),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.weight(1f).fillMaxSize(),
              )
            }
            Row(modifier = Modifier.weight(1f)) {
              AsyncImage(
                model = item.songs.getOrNull(2)?.thumbnail?.resize(544, 544),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.weight(1f).fillMaxSize(),
              )
              AsyncImage(
                model = item.songs.getOrNull(3)?.thumbnail?.resize(544, 544),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.weight(1f).fillMaxSize(),
              )
            }
          }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
          Text(
            text = item.playlist.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = item.playlist.author?.name ?: "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            maxLines = 1,
          )
        }
      }

      Column(modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp)) {
        item.songs.take(3).forEach { song ->
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(onClick = { onSongClick(song) }),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            AsyncImage(
              model = song.thumbnail.resize(544, 544),
              contentDescription = null,
              modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
              contentScale = ContentScale.Crop,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = song.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
              )
              Text(
                text = song.artists.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
      ) {
        IconButton(
          onClick = {
            item.playlist.playEndpoint?.let { playerConnection?.playQueue(YouTubeQueue(it)) }
          },
          modifier =
            Modifier.size(48.dp).background(MaterialTheme.colorScheme.onSurface, CircleShape),
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_widget_play),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.surface,
            modifier = Modifier.size(24.dp),
          )
        }

        IconButton(
          onClick = {
            item.playlist.radioEndpoint?.let { playerConnection?.playQueue(YouTubeQueue(it)) }
          },
          modifier =
            Modifier.size(48.dp)
              .background(
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                CircleShape,
              ),
        ) {
          Icon(
            painter = painterResource(R.drawable.radio),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(24.dp),
          )
        }

        IconButton(
          onClick = {
            scope.launch(Dispatchers.IO) {
              if (dbPlaylist?.playlist == null) {
                database.transaction {
                  val playlistEntity =
                    PlaylistEntity(
                        name = item.playlist.title,
                        browseId = item.playlist.id,
                        thumbnailUrl = item.playlist.thumbnail,
                        remoteSongCount =
                          item.playlist.songCountText?.split(" ")?.firstOrNull()?.toIntOrNull(),
                        playEndpointParams = item.playlist.playEndpoint?.params,
                        shuffleEndpointParams = item.playlist.shuffleEndpoint?.params,
                        radioEndpointParams = item.playlist.radioEndpoint?.params,
                      )
                      .toggleLike()
                  insert(playlistEntity)
                  scope.launch(Dispatchers.IO) {
                    item.songs
                      .ifEmpty {
                        YouTube.playlist(item.playlist.id).completed().getOrNull()?.songs.orEmpty()
                      }
                      .map { it.toMediaMetadata() }
                      .onEach(::insert)
                      .mapIndexed { index, song ->
                        PlaylistSongMap(
                          songId = song.id,
                          playlistId = playlistEntity.id,
                          position = index,
                          setVideoId = song.setVideoId,
                        )
                      }
                      .forEach(::insert)
                  }
                }
              } else {
                database.transaction {
                  val currentPlaylist = dbPlaylist!!.playlist
                  update(currentPlaylist.toggleLike())
                }
              }
            }
          },
          modifier =
            Modifier.size(48.dp)
              .background(
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                CircleShape,
              ),
        ) {
          Icon(
            painter =
              painterResource(
                if (isBookmarked) R.drawable.library_add_check else R.drawable.library_add,
              ),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(24.dp),
          )
        }
      }
    }
  }
}

@OptIn(
  ExperimentalFoundationApi::class,
  ExperimentalMaterial3Api::class,
  ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun HomeScreen(
  navController: NavController,
  snackbarHostState: SnackbarHostState,
  viewModel: HomeViewModel = hiltViewModel(LocalContext.current as androidx.activity.ComponentActivity),
) {
  val menuState = LocalMenuState.current
  val bottomSheetPageState = LocalBottomSheetPageState.current
  val database = LocalDatabase.current
  val playerConnection = LocalPlayerConnection.current ?: return
  val haptic = LocalHapticFeedback.current

  val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
  val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

  val composeEnterMs = remember { android.os.SystemClock.elapsedRealtime() }
  LaunchedEffect(Unit) {
    android.util.Log.i("HomePerf", "composeHomeShellMs=${android.os.SystemClock.elapsedRealtime() - composeEnterMs}")
  }

  val quickPicks by viewModel.quickPicks.collectAsState()
  val heroSongs by viewModel.heroSongs.collectAsState()
  val aiRecommendedPlaylist by viewModel.aiRecommendedPlaylist.collectAsState()
  val forgottenFavorites by viewModel.forgottenFavorites.collectAsState()
  val similarRecommendations by viewModel.similarRecommendations.collectAsState()
  val accountPlaylists by viewModel.accountPlaylists.collectAsState()
  val homePage by viewModel.homePage.collectAsState()
  val explorePage by viewModel.explorePage.collectAsState()
  val dailyDiscover by viewModel.dailyDiscover.collectAsState()
  val communityPlaylists by viewModel.communityPlaylists.collectAsState()

  val allLocalItems by viewModel.allLocalItems.collectAsState()
  val allYtItems by viewModel.allYtItems.collectAsState()
  val speedDialItems by viewModel.speedDialItems.collectAsState()
  val selectedChip by viewModel.selectedChip.collectAsState()

  val isLoading: Boolean by viewModel.isLoading.collectAsState()
  val isMoodAndGenresLoading = isLoading && explorePage?.moodAndGenres == null
  val isRefreshing by viewModel.isRefreshing.collectAsState()
  val isRandomizing by viewModel.isRandomizing.collectAsState()
  val pullRefreshState = rememberPullToRefreshState()

  val quickPicksLazyGridState = rememberLazyGridState()
  val forgottenFavoritesLazyGridState = rememberLazyGridState()

  val accountName by viewModel.accountName.collectAsState()
  val accountImageUrl by viewModel.accountImageUrl.collectAsState()
  val innerTubeCookie by rememberPreference(InnerTubeCookieKey, "")
  val (randomizeHomeOrder) = rememberPreference(RandomizeHomeOrderKey, false)
  val (showSpeedDial) = rememberPreference(ShowSpeedDialKey, true)
  val (showHeroCarousel) = rememberPreference(ShowHomeHeroCarouselKey, true)
  val (showCommunity) = rememberPreference(ShowHomeCommunityKey, false)
  val (showMoodAndGenres) = rememberPreference(ShowHomeMoodAndGenresKey, false)

  val isLoggedIn = remember(innerTubeCookie) { "SAPISID" in parseCookieString(innerTubeCookie) }
  val url = if (isLoggedIn) accountImageUrl else null

  val scope = rememberCoroutineScope()

  var randomizeJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

  val lazylistState = rememberLazyListState()
  val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)
  val currentGridHeight =
    if (gridItemSize == GridItemSize.BIG) GridThumbnailHeight else SmallGridThumbnailHeight
  val backStackEntry by navController.currentBackStackEntryAsState()
  val scrollToTop =
    backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

  var randomSeed by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }

  LaunchedEffect(isRefreshing) {
    if (isRefreshing) {
      randomSeed = System.currentTimeMillis()
    }
  }

  val foundInSettings = stringResource(R.string.found_in_settings_content)

  LaunchedEffect(scrollToTop?.value) {
    if (scrollToTop?.value == true) {
      lazylistState.animateScrollToItem(0)
      backStackEntry?.savedStateHandle?.set("scrollToTop", false)
    }
  }

  LaunchedEffect(Unit) {
    snapshotFlow { lazylistState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
      .collect { lastVisibleIndex ->
        val len = lazylistState.layoutInfo.totalItemsCount
        if (lastVisibleIndex != null && lastVisibleIndex >= len - 3) {
          viewModel.loadMoreYouTubeItems(homePage?.continuation)
        }
      }
  }

  NetworkReload(onReload = viewModel::refresh)

  if (selectedChip != null) {
    BackHandler { viewModel.toggleChip(selectedChip) }
  }

  val localGridItem: @Composable (LocalItem) -> Unit = {
    when (it) {
      is Song ->
        SongGridItem(
          song = it,
          modifier =
            Modifier.fillMaxWidth()
              .combinedClickable(
                onClick = {
                  if (it.id == mediaMetadata?.id) {
                    playerConnection.togglePlayPause()
                  } else {
                    playerConnection.playQueue(
                      YouTubeQueue.radio(it.toMediaMetadata()),
                    )
                  }
                },
                onLongClick = {
                  haptic.performHapticFeedback(
                    HapticFeedbackType.LongPress,
                  )
                  menuState.show {
                    SongMenu(
                      originalSong = it,
                      navController = navController,
                      onDismiss = menuState::dismiss,
                    )
                  }
                },
              ),
          isActive = it.id == mediaMetadata?.id,
          isPlaying = isPlaying,
        )
      is Album ->
        AlbumGridItem(
          album = it,
          isActive = it.id == mediaMetadata?.album?.id,
          isPlaying = isPlaying,
          coroutineScope = scope,
          modifier =
            Modifier.fillMaxWidth()
              .combinedClickable(
                onClick = { navController.navigate("album/${it.id}") },
                onLongClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  menuState.show {
                    AlbumMenu(
                      originalAlbum = it,
                      navController = navController,
                      onDismiss = menuState::dismiss,
                    )
                  }
                },
              ),
        )
      is Artist ->
        ArtistGridItem(
          artist = it,
          modifier =
            Modifier.fillMaxWidth()
              .combinedClickable(
                onClick = { navController.navigate("artist/${it.id}") },
                onLongClick = {
                  haptic.performHapticFeedback(
                    HapticFeedbackType.LongPress,
                  )
                  menuState.show {
                    ArtistMenu(
                      originalArtist = it,
                      coroutineScope = scope,
                      onDismiss = menuState::dismiss,
                    )
                  }
                },
              ),
        )
      is Playlist -> {}
    }
  }

  val openYtItem: (YTItem) -> Unit = { item ->
    when (item) {
      is SongItem ->
        playerConnection.playQueue(
          YouTubeQueue(item.endpoint ?: WatchEndpoint(videoId = item.id), item.toMediaMetadata()),
        )
      is AlbumItem -> navController.navigate("album/${item.id}")
      is ArtistItem -> navController.navigate("artist/${item.id}")
      is PlaylistItem -> navController.navigateToPlaylistItem(item)
    }
  }

  val showYtItemMenu: (YTItem) -> Unit = { item ->
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    menuState.show {
      when (item) {
        is SongItem ->
          YouTubeSongMenu(
            song = item,
            navController = navController,
            onDismiss = menuState::dismiss,
          )
        is AlbumItem ->
          YouTubeAlbumMenu(
            albumItem = item,
            navController = navController,
            onDismiss = menuState::dismiss,
          )
        is ArtistItem -> YouTubeArtistMenu(artist = item, onDismiss = menuState::dismiss)
        is PlaylistItem ->
          YouTubePlaylistMenu(
            playlist = item,
            coroutineScope = scope,
            onDismiss = menuState::dismiss,
          )
      }
    }
  }

  val surpriseMe: () -> Unit = {
    if (isRandomizing) {
      randomizeJob?.cancel()
    } else {
      randomizeJob = scope.launch { viewModel.getRandomItem()?.let(openYtItem) }
    }
  }

  val ytGridItem: @Composable (YTItem) -> Unit = { item ->
    YouTubeGridItem(
      item = item,
      isActive = item.id in listOf(mediaMetadata?.album?.id, mediaMetadata?.id),
      isPlaying = isPlaying,
      coroutineScope = scope,
      thumbnailRatio = 1f,
      forceCrop = true,
      modifier =
        Modifier.combinedClickable(
          onClick = { openYtItem(item) },
          onLongClick = { showYtItemMenu(item) },
        ),
    )
  }

  val homeSections =
    remember(
      randomizeHomeOrder,
      randomSeed,
      showSpeedDial,
      showHeroCarousel,
      showCommunity,
      showMoodAndGenres,
      speedDialItems,
      heroSongs,
      dailyDiscover,
      accountPlaylists,
      forgottenFavorites,
      communityPlaylists,
      similarRecommendations,
      homePage?.sections,
      explorePage?.moodAndGenres,
      aiRecommendedPlaylist,
      selectedChip,
    ) {
      val list = mutableListOf<HomeSection>()

      // A selected chip shows only that chip's content; the personal sections live on the main
      // Home.
      if (selectedChip == null) {
        if (showHeroCarousel && heroSongs.isNotEmpty()) list.add(HomeSection.HeroCarousel)
        if (
          dailyDiscover?.isNotEmpty() == true || aiRecommendedPlaylist?.second?.isNotEmpty() == true
        )
          list.add(HomeSection.MadeForYou)
        if (accountPlaylists?.isNotEmpty() == true) list.add(HomeSection.AccountPlaylists)
        if (showCommunity && communityPlaylists?.isNotEmpty() == true)
          list.add(HomeSection.FromTheCommunity)
        if (forgottenFavorites?.isNotEmpty() == true) list.add(HomeSection.ForgottenFavorites)

        similarRecommendations?.indices?.take(HomeSimilarSectionLimit)?.forEach { i ->
          list.add(HomeSection.SimilarRecommendation(i))
        }

        if (explorePage?.moodAndGenres?.isNotEmpty() == true)
          list.add(HomeSection.MoodAndGenres)
      }

      homePage?.sections?.indices?.forEach { i ->
        val section = homePage?.sections?.getOrNull(i)
        if (section != null && !section.isStationListenTogether) {
          list.add(HomeSection.HomePageSection(i))
        }
      }

      // Shortcuts and the carousel stay on top, and the YouTube Music sections stay last because
      // they keep loading more as you scroll; only the personal sections in between are ordered.
      val middleOrder =
        if (randomizeHomeOrder) {
          list.associateWith { section ->
            Random(randomSeed + section.id.hashCode()).nextInt(0, 1000)
          }
        } else {
          list.associateWith { section ->
            when (section) {
              HomeSection.MadeForYou -> 900
              HomeSection.AccountPlaylists -> 800
              HomeSection.FromTheCommunity -> 700
              is HomeSection.SimilarRecommendation -> 600 - section.index
              HomeSection.ForgottenFavorites -> 500
              HomeSection.MoodAndGenres -> 400
              else -> 0
            }
          }
        }

      // As on YouTube Music, its first sections ("Listen again", "Quick picks", ...) come right
      // after the shortcuts; the personal sections follow, then the rest of YouTube Music's, which
      // keep loading as you scroll.
      list.sortedByDescending { section ->
        when (section) {
          HomeSection.HeroCarousel -> 20000
          HomeSection.Shortcuts -> 19000
          is HomeSection.HomePageSection ->
            if (section.index < HomeLeadingYouTubeSections) 10000 - section.index
            else -section.index
          else -> 1000 + (middleOrder[section] ?: 0)
        }
      }
    }

  LaunchedEffect(quickPicks) { quickPicksLazyGridState.scrollToItem(0) }

  LaunchedEffect(forgottenFavorites) { forgottenFavoritesLazyGridState.scrollToItem(0) }

  val context = LocalContext.current
  val density = LocalDensity.current
  val isNothing = MaterialTheme.isNothingTheme
  val tokens = MaterialTheme.nothing
  val glassEnabled = !isNothing && LocalGlassEffectConfig.current.globalEnabled
  val pageBackground = if (isNothing) tokens.canvas else MaterialTheme.colorScheme.background
  val isLightTheme = pageBackground.luminance() > 0.5f

  val mainHomeThumbnail =
    remember(heroSongs, quickPicks, homePage) {
      heroSongs.firstOrNull()?.thumbnail
        ?: quickPicks?.firstOrNull()?.thumbnailUrl
        ?: homePage?.sections?.firstOrNull()?.items?.firstOrNull()?.thumbnail
    }
  var topHeaderColor by remember(pageBackground) { mutableStateOf(pageBackground) }
  LaunchedEffect(mainHomeThumbnail, isLightTheme, isNothing, pageBackground) {
    if (isNothing || mainHomeThumbnail.isNullOrBlank()) {
      topHeaderColor = pageBackground
      return@LaunchedEffect
    }
    val extracted =
      kotlinx.coroutines.withContext(Dispatchers.IO) {
        runCatching {
            val req =
              ImageRequest.Builder(context)
                .data(mainHomeThumbnail)
                .size(96, 96)
                .allowHardware(false)
                .build()
            val result = context.imageLoader.execute(req) as? SuccessResult
            val bitmap = result?.image?.toBitmap()
            bitmap?.let { Palette.from(it).generate() }?.let { palette ->
              palette.getVibrantColor(palette.getDominantColor(0))
            }
          }
          .getOrNull()
      }
    if (extracted != null && extracted != 0) {
      val base = Color(extracted)
      topHeaderColor =
        if (isLightTheme) lerp(base, Color.White, 0.85f)
        else lerp(base, Color.Black, 0.72f)
    } else {
      topHeaderColor = pageBackground
    }
  }
  val animatedGlowColor by
    animateColorAsState(
      targetValue = topHeaderColor,
      animationSpec = tween(durationMillis = 500),
      label = "homeTopGlow",
    )

  Box(modifier = Modifier.fillMaxSize().background(pageBackground)) {
  PullToRefreshBox(
    state = pullRefreshState,
    isRefreshing = isRefreshing,
    onRefresh = viewModel::refresh,
    modifier = Modifier.fillMaxSize(),
    indicator = {
      PullToRefreshDefaults.LoadingIndicator(
        state = pullRefreshState,
        isRefreshing = isRefreshing,
        modifier =
          Modifier.align(Alignment.TopCenter)
            .padding(LocalPlayerAwareWindowInsets.current.asPaddingValues()),
      )
    },
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
      val horizontalLazyGridItemWidthFactor = if (maxWidth * 0.475f >= 320.dp) 0.475f else 0.9f
      val horizontalLazyGridItemWidth = maxWidth * horizontalLazyGridItemWidthFactor
      val quickPicksSnapLayoutInfoProvider =
        remember(quickPicksLazyGridState) {
          SnapLayoutInfoProvider(
            lazyGridState = quickPicksLazyGridState,
            positionInLayout = { layoutSize, itemSize ->
              (layoutSize * horizontalLazyGridItemWidthFactor / 2f - itemSize / 2f)
            },
          )
        }
      val forgottenFavoritesSnapLayoutInfoProvider =
        remember(forgottenFavoritesLazyGridState) {
          SnapLayoutInfoProvider(
            lazyGridState = forgottenFavoritesLazyGridState,
            positionInLayout = { layoutSize, itemSize ->
              (layoutSize * horizontalLazyGridItemWidthFactor / 2f - itemSize / 2f)
            },
          )
        }

      LazyColumn(
        state = lazylistState,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
          Modifier.fillMaxSize()
            .drawBehind {
              if (!isNothing && animatedGlowColor != pageBackground) {
                drawRect(
                  brush =
                    Brush.verticalGradient(
                      0f to animatedGlowColor,
                      0.32f to animatedGlowColor.copy(alpha = 0.45f),
                      0.65f to pageBackground,
                    ),
                  size = size.copy(height = (size.height * 0.48f).coerceAtLeast(620f)),
                )
              }
            }
            .hapticScrollEdge(lazylistState),
        contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
      ) {
        item(key = "home_chips") {
          val chips =
            remember(homePage?.chips) {
              homePage
                ?.chips
                ?.filter {
                  !it.title.equals("Uploaded", ignoreCase = true) &&
                    !it.title.contains("podcast", ignoreCase = true)
                }
                .orEmpty()
            }
          val chipBackdrop =
            snuggle.musix.aberrant.ui.component.backdrop.backdrops.rememberCanvasBackdrop {
              drawRect(
                if (animatedGlowColor != pageBackground) animatedGlowColor.copy(alpha = 0.72f)
                else pageBackground,
              )
            }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
              Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 15.dp, vertical = 6.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .then(
                    if (glassEnabled) {
                      Modifier.snuggleGlassSurface(
                        shape = CircleShape,
                        fallbackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        interactive = true,
                        backdrop = chipBackdrop,
                      )
                    } else {
                      Modifier.background(
                        if (isNothing) tokens.surface1
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                      )
                    },
                  )
                  .then(
                    if (isNothing) Modifier.border(1.dp, tokens.border, CircleShape) else Modifier,
                  )
                  .clickable(enabled = !isRandomizing, onClick = surpriseMe),
            ) {
              if (isRandomizing) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              } else {
                Icon(
                  painter = painterResource(R.drawable.shuffle),
                  contentDescription = stringResource(R.string.home_surprise_me),
                  tint = if (isNothing) tokens.textPrimary else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(17.dp),
                )
              }
            }

            if (chips.isNotEmpty()) {
              val isAllSelected = selectedChip == null
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.height(34.dp)
                    .clip(CircleShape)
                    .then(
                      if (glassEnabled) {
                        Modifier.snuggleGlassSurface(
                          shape = CircleShape,
                          fallbackColor =
                            if (isAllSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                          interactive = true,
                          backdrop = chipBackdrop,
                        )
                      } else {
                        Modifier.background(
                          when {
                            isNothing && isAllSelected -> tokens.textPrimary
                            isNothing -> tokens.surface1
                            isAllSelected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                          },
                        )
                      },
                    )
                    .then(
                      if (isNothing) Modifier.border(1.dp, tokens.border, CircleShape)
                      else Modifier,
                    )
                    .clickable { selectedChip?.let { viewModel.toggleChip(it) } }
                    .padding(horizontal = 15.dp),
              ) {
                Text(
                  text = if (isNothing) "ALL" else "All",
                  style =
                    if (isNothing) NothingTextStyles.monoBadge
                    else MaterialTheme.typography.labelLarge,
                  fontWeight = if (isAllSelected) FontWeight.SemiBold else FontWeight.Medium,
                  color =
                    when {
                      isNothing && isAllSelected -> tokens.canvas
                      isNothing -> tokens.textPrimary
                      isAllSelected && !glassEnabled -> MaterialTheme.colorScheme.onPrimary
                      else -> MaterialTheme.colorScheme.onSurface
                    },
                  maxLines = 1,
                )
              }
            }

            chips.forEach { chip ->
              val isSelected = selectedChip == chip
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.height(34.dp)
                    .clip(CircleShape)
                    .then(
                      if (glassEnabled) {
                        Modifier.snuggleGlassSurface(
                          shape = CircleShape,
                          fallbackColor =
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                          interactive = true,
                          backdrop = chipBackdrop,
                        )
                      } else {
                        Modifier.background(
                          when {
                            isNothing && isSelected -> tokens.textPrimary
                            isNothing -> tokens.surface1
                            isSelected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                          },
                        )
                      },
                    )
                    .then(
                      if (isNothing) Modifier.border(1.dp, tokens.border, CircleShape)
                      else Modifier,
                    )
                    .clickable { viewModel.toggleChip(if (isSelected) null else chip) }
                    .padding(horizontal = 15.dp),
              ) {
                Text(
                  text = if (isNothing) chip.title.uppercase() else chip.title,
                  style =
                    if (isNothing) NothingTextStyles.monoBadge
                    else MaterialTheme.typography.labelLarge,
                  fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                  color =
                    when {
                      isNothing && isSelected -> tokens.canvas
                      isNothing -> tokens.textPrimary
                      isSelected -> MaterialTheme.colorScheme.onPrimary
                      else -> MaterialTheme.colorScheme.onSurface
                    },
                  maxLines = 1,
                )
              }
            }
          }
        }

        if (isLoading && homePage?.chips.isNullOrEmpty()) {
          item(key = "chips_shimmer") {
            ShimmerHost {
              Row(
                modifier =
                  Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                repeat(5) {
                  TextPlaceholder(
                    height = 30.dp,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.width(72.dp),
                  )
                }
              }
            }
          }
        }

        homeSections.forEach { section ->
          when (section) {
            HomeSection.Shortcuts -> {
              item(key = "shortcuts") {
                val columns = if (maxWidth >= 600.dp) 4 else 2
                Column(
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                  modifier =
                    Modifier.fillMaxWidth()
                      .windowInsetsPadding(
                        WindowInsets.systemBars.only(WindowInsetsSides.Horizontal),
                      )
                      .padding(horizontal = 12.dp, vertical = 8.dp)
                      .animateItem(),
                ) {
                  speedDialItems.take(HomeShortcutCount).chunked(columns).forEach { rowItems ->
                    Row(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      rowItems.forEach { item ->
                        val isPinned by
                          database.speedDialDao.isPinned(item.id).collectAsState(initial = false)
                        HomeShortcutTile(
                          item = item,
                          isPinned = isPinned,
                          isActive = item.id in listOf(mediaMetadata?.album?.id, mediaMetadata?.id),
                          isPlaying = isPlaying,
                          modifier =
                            Modifier.weight(1f)
                              .clip(RoundedCornerShape(8.dp))
                              .combinedClickable(
                                onClick = { openYtItem(item) },
                                onLongClick = { showYtItemMenu(item) },
                              ),
                        )
                      }
                      repeat(columns - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                  }
                }
              }
            }
            HomeSection.MadeForYou -> {
              val discoverItems =
                dailyDiscover.orEmpty().map { it.recommendation }.distinctBy { it.id }
              val discoverSongs = discoverItems.filterIsInstance<SongItem>()
              val tastePlaylist = aiRecommendedPlaylist?.takeIf { it.second.isNotEmpty() }?.first
                item(key = "made_for_you_title") {
                val title = stringResource(R.string.home_made_for_you)
                SimpHomeSectionHeader(
                  title = title,
                  onPlayAllClick =
                    if (discoverSongs.isNotEmpty()) {
                      {
                        playerConnection.playQueue(
                          ListQueue(
                            title = title,
                            items = discoverSongs.map { it.toMediaMetadata().toMediaItem() },
                          ),
                        )
                      }
                    } else null,
                  modifier = Modifier.animateItem(),
                )
              }
              item(key = "made_for_you_list") {
                LazyRow(
                  contentPadding = PaddingValues(horizontal = 15.dp),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.animateItem(),
                ) {
                  tastePlaylist?.let { playlist ->
                    item(key = "taste_playlist_${playlist.id}") {
                      PlaylistGridItem(
                        playlist = playlist,
                        modifier =
                          Modifier.combinedClickable(
                            onClick = { navController.navigate("local_playlist/${playlist.id}") },
                          ),
                      )
                    }
                  }
                  items(discoverItems, key = { it.id }) { item -> ytGridItem(item) }
                }
              }
            }
            HomeSection.HeroCarousel -> {
              heroSongs
                .takeIf { it.isNotEmpty() }
                ?.let { songs ->
                  item(key = "hero_carousel") {
                    val configuration = LocalConfiguration.current
                    val heroWidth = configuration.screenWidthDp.dp - 32.dp

                    val currentSongs by rememberUpdatedState(songs)
                    val carouselState = rememberCarouselState { currentSongs.size }
                    val songIds = remember(songs) { songs.map { it.id } }
                    LaunchedEffect(carouselState, songIds) {
                      if (carouselState.currentItem >= currentSongs.size) {
                        carouselState.scrollToItem(0)
                      }
                      while (true) {
                        delay(5000)
                        val size = currentSongs.size
                        if (size > 1 && !carouselState.isScrollInProgress) {
                          val nextIndex = (carouselState.currentItem + 1) % size
                          carouselState.animateScrollToItem(nextIndex)
                        }
                      }
                    }

                    HorizontalCenteredHeroCarousel(
                      state = carouselState,
                      maxItemWidth = heroWidth,
                      itemSpacing = 8.dp,
                      contentPadding = PaddingValues(horizontal = 16.dp),
                      modifier = Modifier.fillMaxWidth().height(360.dp).animateItem(),
                    ) { index ->
                      val originalSong =
                        songs.getOrNull(index) ?: return@HorizontalCenteredHeroCarousel
                      val localSong by database.song(originalSong.id).collectAsState(initial = null)
                      val song = localSong?.toMediaMetadata() ?: originalSong.toMediaMetadata()
                      val isActive = song.id == mediaMetadata?.id

                      val isNothing = MaterialTheme.isNothingTheme
                      val tokens = MaterialTheme.nothing
                      val heroShape = RoundedCornerShape(if (isNothing) 22.dp else 28.dp)
                      Box(
                        modifier =
                          Modifier.fillMaxSize()
                            .maskClip(if (isNothing) heroShape else MaterialTheme.shapes.extraLarge)
                            .maskBorder(
                              BorderStroke(
                                1.dp,
                                if (isNothing) tokens.border
                                else MaterialTheme.colorScheme.outlineVariant,
                              ),
                              if (isNothing) heroShape else MaterialTheme.shapes.extraLarge,
                            )
                            .focusable()
                            .combinedClickable(
                              onClick = {
                                if (isActive) {
                                  playerConnection.togglePlayPause()
                                } else if (localSong?.song?.isLocal == true) {
                                  playerConnection.playQueue(
                                    ListQueue(
                                      title = song.title,
                                      items = listOf(song.toMediaItem()),
                                    ),
                                  )
                                } else {
                                  playerConnection.playQueue(
                                    YouTubeQueue.radio(song),
                                  )
                                }
                              },
                              onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                  localSong?.let { savedSong ->
                                    SongMenu(
                                      originalSong = savedSong,
                                      navController = navController,
                                      onDismiss = menuState::dismiss,
                                    )
                                  }
                                    ?: YouTubeSongMenu(
                                      song = originalSong,
                                      navController = navController,
                                      onDismiss = menuState::dismiss,
                                    )
                                }
                              },
                            ),
                      ) {
                        AsyncImage(
                          model =
                            ImageRequest.Builder(LocalContext.current)
                              .data(localSong?.thumbnailUrl ?: song.thumbnailUrl)
                              .crossfade(true)
                              .build(),
                          contentDescription = null,
                          contentScale = ContentScale.Crop,
                          modifier = Modifier.fillMaxSize(),
                        )

                        Box(
                          modifier =
                            Modifier.fillMaxSize()
                              .background(
                                Brush.verticalGradient(
                                  colors =
                                    listOf(
                                      Color.Transparent,
                                      Color.Transparent,
                                      Color.Black.copy(alpha = 0.7f),
                                    ),
                                ),
                              ),
                        )

                        if (isActive && isPlaying) {
                          if (isNothing) {
                            NothingStatusPill(
                              text = "PLAYING",
                              showRedDot = true,
                              containerColor = Color.Black.copy(alpha = 0.85f),
                              borderColor = NothingRed,
                              contentColor = Color.White,
                              modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                            )
                          } else {
                            Box(
                              modifier =
                                Modifier.align(Alignment.TopEnd)
                                  .padding(12.dp)
                                  .size(32.dp)
                                  .background(MaterialTheme.colorScheme.onSurface, CircleShape),
                              contentAlignment = Alignment.Center,
                            ) {
                              Icon(
                                painter = painterResource(R.drawable.volume_up),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp),
                              )
                            }
                          }
                        }

                        Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                          Text(
                            text = if (isNothing) song.title.uppercase() else song.title,
                            style =
                              if (isNothing) NothingTextStyles.screenTitle.copy(fontSize = 18.sp)
                              else
                                MaterialTheme.typography.titleLarge.copy(
                                  fontWeight = FontWeight.Bold,
                                ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Text(
                            text = song.artists.joinToString { it.name },
                            style =
                              if (isNothing) NothingTextStyles.body
                              else MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                  }
                }
            }
            HomeSection.FromTheCommunity -> {
              communityPlaylists
                ?.takeIf { it.isNotEmpty() }
                ?.let { playlists ->
                  item(key = "community_playlists_title") {
                    SimpHomeSectionHeader(
                      title = stringResource(R.string.from_the_community),
                      modifier = Modifier.animateItem(),
                    )
                  }

                  item(key = "community_playlists_content") {
                    LazyRow(
                      contentPadding = PaddingValues(horizontal = 16.dp),
                      horizontalArrangement = Arrangement.spacedBy(16.dp),
                      modifier = Modifier.animateItem(),
                    ) {
                      items(playlists.distinctBy { it.playlist.id }, key = { it.playlist.id }) {
                        item ->
                        CommunityPlaylistCard(
                          item = item,
                          onClick = { navController.navigateToPlaylistItem(item.playlist) },
                          onSongClick = { song ->
                            playerConnection.playQueue(
                              YouTubeQueue(
                                song.endpoint ?: WatchEndpoint(videoId = song.id),
                                song.toMediaMetadata(),
                              ),
                            )
                          },
                        )
                      }
                    }
                  }
                }
            }
            HomeSection.AccountPlaylists -> {
              accountPlaylists
                ?.takeIf { it.isNotEmpty() }
                ?.let { accountPlaylists ->
                  item(key = "account_playlists_title") {
                    SimpHomeSectionHeader(
                      label = stringResource(R.string.your_youtube_playlists),
                      title = accountName,
                      thumbnail = {
                        if (url != null) {
                          AsyncImage(
                            model =
                              ImageRequest.Builder(LocalContext.current)
                                .data(url)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .diskCacheKey(url)
                                .crossfade(false)
                                .build(),
                            placeholder = painterResource(id = R.drawable.person),
                            error = painterResource(id = R.drawable.person),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier =
                              Modifier.size(ListThumbnailSize)
                                .clip(RoundedCornerShape(ThumbnailCornerRadius)),
                          )
                        } else {
                          Icon(
                            painter = painterResource(id = R.drawable.person),
                            contentDescription = null,
                            modifier = Modifier.size(ListThumbnailSize),
                          )
                        }
                      },
                      onClick = { navController.navigate("account") },
                      modifier = Modifier.animateItem(),
                    )
                  }

                  item(key = "account_playlists_list") {
                    LazyRow(
                      contentPadding =
                        WindowInsets.systemBars
                          .only(WindowInsetsSides.Horizontal)
                          .asPaddingValues(),
                      modifier = Modifier.animateItem(),
                    ) {
                      items(
                        items = accountPlaylists.distinctBy { it.id },
                        key = { it.id },
                      ) { item ->
                        ytGridItem(item)
                      }
                    }
                  }
                }
            }
            HomeSection.ForgottenFavorites -> {
              forgottenFavorites
                ?.takeIf { it.isNotEmpty() }
                ?.let { forgottenFavorites ->
                  item(key = "forgotten_favorites_title") {
                    val forgottenFavoritesTitle = stringResource(R.string.forgotten_favorites)
                    SimpHomeSectionHeader(
                      title = forgottenFavoritesTitle,
                      modifier = Modifier.animateItem(),
                      onPlayAllClick = {
                        playerConnection.playQueue(
                          ListQueue(
                            title = forgottenFavoritesTitle,
                            items =
                              forgottenFavorites.distinctBy { it.id }.map { it.toMediaItem() },
                          ),
                        )
                      },
                    )
                  }

                  item(key = "forgotten_favorites_list") {
                    val rows = min(4, forgottenFavorites.size)
                    LazyHorizontalGrid(
                      state = forgottenFavoritesLazyGridState,
                      rows = GridCells.Fixed(rows),
                      contentPadding =
                        WindowInsets.systemBars
                          .only(WindowInsetsSides.Horizontal)
                          .asPaddingValues(),
                      flingBehavior =
                        rememberSnapFlingBehavior(forgottenFavoritesSnapLayoutInfoProvider),
                      modifier =
                        Modifier.fillMaxWidth().height(ListItemHeight * rows).animateItem(),
                    ) {
                      itemsIndexed(
                        items = forgottenFavorites.distinctBy { it.id },
                        key = { _, it -> it.id },
                      ) { index, originalSong ->
                        val song by
                          database.song(originalSong.id).collectAsState(initial = originalSong)

                        SongListItem(
                          song = song!!,
                          showInLibraryIcon = true,
                          isActive = song!!.id == mediaMetadata?.id,
                          isPlaying = isPlaying,
                          isSwipeable = false,
                          color = Color.Transparent,
                          shape = RoundedCornerShape(12.dp),
                          trailingContent = {
                            IconButton(
                              onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                  SongMenu(
                                    originalSong = song!!,
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                  )
                                }
                              },
                            ) {
                              Icon(
                                painter = painterResource(R.drawable.more_vert),
                                contentDescription = null,
                              )
                            }
                          },
                          modifier =
                            Modifier.width(horizontalLazyGridItemWidth)
                              .combinedClickable(
                                onClick = {
                                  if (song!!.id == mediaMetadata?.id) {
                                    playerConnection.togglePlayPause()
                                  } else {
                                    playerConnection.playQueue(
                                      YouTubeQueue.radio(song!!.toMediaMetadata()),
                                    )
                                  }
                                },
                                onLongClick = {
                                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                  menuState.show {
                                    SongMenu(
                                      originalSong = song!!,
                                      navController = navController,
                                      onDismiss = menuState::dismiss,
                                    )
                                  }
                                },
                              ),
                        )
                      }
                    }
                  }
                }
            }
            is HomeSection.SimilarRecommendation -> {
              val recommendation = similarRecommendations?.getOrNull(section.index)
              recommendation?.let {
                item(key = "similar_to_title_${section.index}") {
                  SimpHomeSectionHeader(
                    label = stringResource(R.string.similar_to),
                    title = recommendation.title.title,
                    thumbnail =
                      recommendation.title.thumbnailUrl?.let { thumbnailUrl ->
                        {
                          val shape = RoundedCornerShape(ThumbnailCornerRadius)
                          AsyncImage(
                            model = thumbnailUrl,
                            contentDescription = null,
                            modifier = Modifier.size(ListThumbnailSize).clip(shape),
                          )
                        }
                      },
                    onClick = {
                      val recTitle = recommendation.title
                      when (recTitle) {
                        is Song -> navController.navigate("album/${recTitle.album!!.id}")
                        is Album -> navController.navigate("album/${recTitle.id}")
                        is Artist -> navController.navigate("artist/${recTitle.id}")
                        is Playlist -> {}
                      }
                    },
                    modifier = Modifier.animateItem(),
                  )
                }

                item(key = "similar_to_list_${section.index}") {
                  LazyRow(
                    contentPadding =
                      WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues(),
                    modifier = Modifier.animateItem(),
                  ) {
                    items(recommendation.items.distinctBy { it.id }, key = { it.id }) { item ->
                      ytGridItem(item)
                    }
                  }
                }
              }
            }
            is HomeSection.HomePageSection -> {
              val sectionData = homePage?.sections?.getOrNull(section.index)
              sectionData?.let {
                if (sectionData.isStationListenTogether) return@let
                val rawItems = sectionData.items
                if (rawItems.isEmpty()) return@let

                val sectionSongs = rawItems.filterIsInstance<SongItem>()
                val hasPlayableSongs = sectionSongs.isNotEmpty()

                // A list, as YouTube Music's "Quick picks", only for a section with enough songs to
                // fill it: a single song took a whole row and looked out of place. Fewer songs
                // show as covers, like the other sections.
                val isSongsOnlySection =
                  rawItems.isNotEmpty() &&
                    rawItems.all { it is SongItem } &&
                    sectionSongs.distinctBy { it.id }.size >= HomeSongListMinSongs

                item(key = "home_section_title_${section.index}") {
                  SimpHomeSectionHeader(
                    title = sectionData.title,
                    label = sectionData.label,
                    // A picture beside the title only for a section about someone ("Similar to",
                    // an artist's picks), named by the line above the title: otherwise it was a
                    // copy of the covers right below it.
                    thumbnail =
                      sectionData.thumbnail
                        ?.takeIf { sectionData.label != null }
                        ?.let { thumbnailUrl ->
                          {
                            val shape = RoundedCornerShape(ThumbnailCornerRadius)
                            AsyncImage(
                              model = thumbnailUrl,
                              contentDescription = null,
                              modifier = Modifier.size(ListThumbnailSize).clip(shape),
                            )
                          }
                        },
                    onClick =
                      sectionData.endpoint?.let { endpoint ->
                        {
                          when {
                            endpoint.browseId == "FEmusic_moods_and_genres" ->
                              navController.navigate("mood_and_genres")
                            endpoint.params != null ->
                              navController.navigate(
                                "youtube_browse/${endpoint.browseId}?params=${endpoint.params}",
                              )
                            else -> navController.navigate("browse/${endpoint.browseId}")
                          }
                        }
                      },
                    onPlayAllClick =
                      if (hasPlayableSongs) {
                        {
                          playerConnection.playQueue(
                            ListQueue(
                              title = sectionData.title,
                              items = sectionSongs.map { it.toMediaMetadata().toMediaItem() },
                            ),
                          )
                        }
                      } else null,
                    modifier = Modifier.animateItem(),
                  )
                }

                val isQuickPicksSection =
                  isSongsOnlySection &&
                    sectionData.title.contains("quick pick", ignoreCase = true)

                if (isQuickPicksSection) {

                  item(key = "home_section_list_${section.index}") {
                    val rowCount = min(4, sectionSongs.size).coerceAtLeast(1)
                    LazyHorizontalGrid(
                      state = rememberLazyGridState(),
                      rows = GridCells.Fixed(rowCount),
                      contentPadding =
                        WindowInsets.systemBars
                          .only(WindowInsetsSides.Horizontal)
                          .asPaddingValues(),
                      modifier =
                        Modifier.fillMaxWidth()
                          .height(ListItemHeight * rowCount)
                          .padding(bottom = 4.dp)
                          .animateItem(),
                    ) {
                      itemsIndexed(
                        items = sectionSongs.distinctBy { it.id },
                        key = { _, it -> it.id },
                      ) { index, song ->
                        YouTubeListItem(
                          item = song,
                          isActive = song.id == mediaMetadata?.id,
                          isPlaying = isPlaying,
                          isSwipeable = false,
                          // Rows on the background, as on YouTube Music: a filled block with
                          // dividers made the list heavier than the covers around it.
                          color = Color.Transparent,
                          shape = RoundedCornerShape(12.dp),
                          trailingContent = {
                            IconButton(
                              onClick = {
                                menuState.show {
                                  YouTubeSongMenu(
                                    song = song,
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                  )
                                }
                              },
                            ) {
                              Icon(
                                painter = painterResource(R.drawable.more_vert),
                                contentDescription = null,
                              )
                            }
                          },
                          modifier =
                            Modifier.width(horizontalLazyGridItemWidth)
                              .combinedClickable(
                                onClick = {
                                  if (song.id == mediaMetadata?.id) {
                                    playerConnection.togglePlayPause()
                                  } else {
                                    playerConnection.playQueue(
                                      YouTubeQueue.radio(song.toMediaMetadata()),
                                    )
                                  }
                                },
                                onLongClick = {
                                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                  menuState.show {
                                    YouTubeSongMenu(
                                      song = song,
                                      navController = navController,
                                      onDismiss = menuState::dismiss,
                                    )
                                  }
                                },
                              ),
                        )
                      }
                    }
                  }
                } else {

                  item(key = "home_section_list_${section.index}") {
                    LazyRow(
                      contentPadding =
                        WindowInsets.systemBars
                          .only(WindowInsetsSides.Horizontal)
                          .asPaddingValues(),
                      modifier = Modifier.animateItem(),
                    ) {
                      items(rawItems.distinctBy { it.id }, key = { it.id }) { item ->
                        ytGridItem(item)
                      }
                    }
                  }
                }
              }
            }
            HomeSection.MoodAndGenres -> {
              explorePage?.moodAndGenres?.let { moodAndGenres ->
                item(key = "mood_and_genres_title") {
                  SimpHomeSectionHeader(
                    title = stringResource(R.string.mood_and_genres),
                    label = stringResource(R.string.explore),
                    onClick = { navController.navigate("mood_and_genres") },
                    modifier = Modifier.animateItem(),
                  )
                }
                item(key = "mood_and_genres_list") {
                  LazyHorizontalGrid(
                    rows = GridCells.Fixed(3),
                    contentPadding = PaddingValues(horizontal = 15.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(210.dp).animateItem(),
                  ) {
                    items(moodAndGenres.distinctBy { it.title }, key = { it.title }) { mood ->
                      SimpMoodCard(
                        title = mood.title,
                        stripeColor = mood.stripeColor,
                        onClick = {
                          navController.navigate(
                            "youtube_browse/${mood.endpoint.browseId}?params=${mood.endpoint.params}",
                          )
                        },
                      )
                    }
                  }
                }
              }
            }
          }
        }

        if (
          isLoading || homePage?.continuation != null && homePage?.sections?.isNotEmpty() == true
        ) {
          item(key = "loading_shimmer") {
            ShimmerHost(modifier = Modifier.animateItem()) {
              // 1. Quick Picks Skeleton
              Row(
                modifier =
                  Modifier.horizontalScroll(rememberScrollState())
                    .padding(
                      WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues(),
                    ),
              ) {
                repeat(3) {
                  Spacer(
                    modifier =
                      Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                        .width(300.dp)
                        .height(360.dp)
                        .clip(MaterialTheme.shapes.extraLarge)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                  )
                }
              }

              // 2. Speed Dial Skeleton
              TextPlaceholder(
                height = 36.dp,
                modifier = Modifier.padding(12.dp).width(200.dp),
              )
              Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                repeat(2) {
                  Row(modifier = Modifier.fillMaxWidth()) {
                    repeat(3) {
                      GridItemPlaceHolder(modifier = Modifier.weight(1f), fillMaxWidth = true)
                    }
                  }
                }
              }

              // 3. Generic Row Skeleton
              TextPlaceholder(
                height = 36.dp,
                modifier = Modifier.padding(12.dp).width(250.dp),
              )
              Row(
                modifier =
                  Modifier.horizontalScroll(rememberScrollState())
                    .padding(
                      WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues(),
                    ),
              ) {
                repeat(4) { GridItemPlaceHolder() }
              }
            }
          }
        }

        item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(30.dp)) }
      }
    }
  }
  }
}

@Composable
private fun SimpHomeSectionHeader(
  title: String,
  modifier: Modifier = Modifier,
  label: String? = null,
  thumbnail: (@Composable () -> Unit)? = null,
  onClick: (() -> Unit)? = null,
  onPlayAllClick: (() -> Unit)? = null,
) {
  snuggle.musix.shared.ui.screens.home.SharedSimpHomeSectionHeader(
    title = title,
    modifier = modifier,
    label = label,
    thumbnail = thumbnail,
    onClick = onClick,
    onPlayAllClick = onPlayAllClick,
    playAllLabel = stringResource(R.string.play_all),
    isNothing = MaterialTheme.isNothingTheme,
  )
}

@Composable
private fun SimpMoodCard(
  title: String,
  stripeColor: Long,
  onClick: () -> Unit,
) {
  snuggle.musix.shared.ui.screens.home.SharedSimpMoodCard(
    title = title,
    stripeColor = stripeColor,
    onClick = onClick,
  )
}
